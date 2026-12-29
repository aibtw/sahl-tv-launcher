#!/usr/bin/env python3
"""Print an allowlisted, read-only Android TV compatibility snapshot as JSON."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
from local_config import local_settings

ROOT = Path(__file__).resolve().parents[1]
PROPERTIES = (
    "ro.product.manufacturer", "ro.product.model", "ro.product.device",
    "ro.product.board", "ro.board.platform", "ro.build.version.release",
    "ro.build.version.sdk", "ro.build.id", "ro.build.display.id",
    "ro.build.version.incremental", "ro.build.version.security_patch",
    "ro.build.fingerprint", "ro.product.cpu.abilist",
)
PACKAGES = ("home.tv.majlis", "com.android.tv.settings")


def main():
    settings = local_settings()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", default=settings.get("ADB_DEVICE"))
    parser.add_argument("--package", action="append", default=[], help="Optional package whose version should be included; repeatable")
    args = parser.parse_args()
    if any(not re.fullmatch(r"[A-Za-z0-9_]+(?:\.[A-Za-z0-9_]+)+", package) for package in args.package):
        parser.error("Invalid package name")
    if not args.device:
        parser.error("Supply --device TV_IP:DEBUG_PORT or ADB_DEVICE in .env")
    tools = Path(settings.get("TV_LAUNCHER_TOOLCHAIN") or ROOT / ".tools")
    adb = tools / "android-sdk/platform-tools/adb"
    if not adb.exists():
        adb = tools / "platform-tools/adb"
    env = dict(os.environ, ANDROID_USER_HOME=str(ROOT / ".private/android-user"))

    def run(*arguments):
        return subprocess.check_output([str(adb), "-s", args.device, "shell", *arguments],
                                       text=True, env=env, timeout=20).strip()

    report = {"properties": {key: run("getprop", key) for key in PROPERTIES}}
    report["kernel"] = run("uname", "-r")
    report["display_size"] = run("wm", "size").splitlines()
    report["display_density"] = run("wm", "density").splitlines()
    report["tv_features"] = [line.removeprefix("feature:") for line in run("pm", "list", "features").splitlines()
                             if line in {"feature:android.hardware.type.television", "feature:android.software.leanback", "feature:android.software.leanback_only"}]
    report["applications"] = {}
    for package in dict.fromkeys([*PACKAGES, *args.package]):
        dump = run("dumpsys", "package", package)
        values = {}
        for key in ("versionCode", "versionName", "minSdk", "targetSdk"):
            match = re.search(r"\b" + key + r"=([^\s]+)", dump)
            if match:
                values[key] = match.group(1)
        report["applications"][package] = values or {"status": "not found"}
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()

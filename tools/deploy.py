#!/usr/bin/env python3
"""Install TV Launcher on one explicitly selected Android TV device and select/restore Home."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
from local_config import local_settings

ROOT = Path(__file__).resolve().parents[1]
COMPONENT = "home.tv.majlis/.MainActivity"
COMPONENT_PATTERN = re.compile(r"^[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+$")
STOCK_HOME_PACKAGES = ("com.google.android.apps.tv.launcherx", "com.google.android.tungsten.setupwraith")



def same_component(left, right):
    def normalized(value):
        package, sep, activity = value.partition("/")
        return package + "/" + (package + activity if activity.startswith(".") else activity) if sep else value
    return normalized(left) == normalized(right)


def main():
    settings = local_settings()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", default=settings.get("ADB_DEVICE"))
    parser.add_argument("--expected-model", default=settings.get("ADB_EXPECTED_MODEL"))
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--restore-home", action="store_true")
    group.add_argument("--install-only", action="store_true")
    parser.add_argument("--replace-stock-home", action="store_true", help="If normal selection is ignored, disable Google's Home and recovery-Home packages for user 0; both remain installed and rollback restores them")
    args = parser.parse_args()
    if not args.device:
        parser.error("Supply --device TV_IP:CONNECTION_PORT (or ADB_DEVICE in .env)")
    if not args.expected_model:
        parser.error("Supply --expected-model MODEL (or ADB_EXPECTED_MODEL in .env)")
    tools = Path(settings.get("TV_LAUNCHER_TOOLCHAIN") or ROOT / ".tools")
    adb = tools / "android-sdk/platform-tools/adb"
    if not adb.exists():
        adb = tools / "platform-tools/adb"
    if not adb.exists():
        parser.error("ADB missing; prepare platform-tools or set TV_LAUNCHER_TOOLCHAIN")
    env = dict(os.environ, ANDROID_USER_HOME=str(ROOT / ".private/android-user"))

    def run(*arguments):
        return subprocess.check_output([str(adb), "-s", args.device, *arguments], env=env, text=True, timeout=60).strip()

    def current_home():
        output = run("shell", "cmd", "package", "resolve-activity", "--brief", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.HOME")
        matches = [line for line in output.splitlines() if COMPONENT_PATTERN.fullmatch(line.strip())]
        if len(matches) != 1:
            raise RuntimeError("Could not identify one current Home activity")
        return matches[0].strip()

    model = run("shell", "getprop", "ro.product.model")
    if model != args.expected_model:
        raise RuntimeError(f"Unexpected device model: {model!r}; expected {args.expected_model!r}")
    serial = run("shell", "getprop", "ro.serialno")
    if not serial:
        raise RuntimeError("Device identity unavailable")
    private = ROOT / ".private"
    private.mkdir(mode=0o700, exist_ok=True)
    state_path = private / "deployment.json"
    state = json.loads(state_path.read_text()) if state_path.exists() else {}
    if args.restore_home:
        previous = state.get("previous_home", "")
        if state.get("serial") != serial or not COMPONENT_PATTERN.fullmatch(previous):
            raise RuntimeError("No matching device rollback state")
        for package, original in state.get("disabled_home_packages", {}).items():
            if package not in STOCK_HOME_PACKAGES or original not in (0, 1):
                raise RuntimeError("Unexpected rollback package/state")
            print(run("shell", "pm", "default-state" if original == 0 else "enable", "--user", "0", package))
        print(run("shell", "cmd", "package", "set-home-activity", "--user", "0", previous))
        if not same_component(current_home(), previous):
            raise RuntimeError("Previous Home was not restored")
        run("shell", "input", "keyevent", "KEYCODE_HOME")
        print("Previous Home restored.")
        return
    apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    if not apk.exists():
        raise RuntimeError("Build app-debug.apk first")
    before = current_home()
    if not same_component(before, COMPONENT) and not (state.get("serial") == serial and state.get("disabled_home_packages")):
        state = {"serial": serial, "previous_home": before}
        state_path.write_text(json.dumps(state, indent=2) + "\n")
        state_path.chmod(0o600)
    print(run("install", "--no-streaming", "-r", str(apk)))
    if args.install_only:
        run("shell", "am", "start", "-n", COMPONENT)
        print("Launcher installed and opened; Home selection unchanged.")
        return
    print(run("shell", "cmd", "package", "set-home-activity", "--user", "0", COMPONENT))
    if not same_component(current_home(), COMPONENT):
        if not args.replace_stock_home:
            raise RuntimeError("Firmware prioritizes stock Home. Re-run with --replace-stock-home to disable its Home and recovery-Home packages for user 0; rollback is saved.")
        if model != "Google TV Streamer":
            raise RuntimeError("Stock Home fallback is verified only for Google TV Streamer")
        state.pop("disabled_home_components", None)
        state.setdefault("disabled_home_packages", {})
        try:
            for package in STOCK_HOME_PACKAGES:
                if package not in state["disabled_home_packages"]:
                    info=run("shell", "dumpsys", "package", package)
                    match=re.search(r"User 0:.*?\benabled=(\d+)", info)
                    if not match or int(match.group(1)) not in (0, 1):
                        raise RuntimeError("Unexpected original package state")
                    state["disabled_home_packages"][package]=int(match.group(1))
                state_path.write_text(json.dumps(state, indent=2)+"\n")
                state_path.chmod(0o600)
                print(run("shell", "pm", "disable-user", "--user", "0", package))
            print(run("shell", "cmd", "package", "set-home-activity", "--user", "0", COMPONENT))
            if not same_component(current_home(), COMPONENT):
                raise RuntimeError("TV Launcher did not become Home")
        except Exception:
            for package, original in state["disabled_home_packages"].items():
                try: run("shell", "pm", "default-state" if original == 0 else "enable", "--user", "0", package)
                except Exception: print("Rollback needs manual attention for",package)
            try: run("shell", "cmd", "package", "set-home-activity", "--user", "0", state["previous_home"])
            except Exception: print("Restore the saved Home component manually")
            raise
    run("shell", "input", "keyevent", "KEYCODE_HOME")
    print("TV Launcher installed and selected as Home. Test the physical Home button.")


if __name__ == "__main__":
    main()

"""Literal, allowlisted developer settings; never sourced or bundled into the APK."""
from pathlib import Path
import os

ROOT = Path(__file__).resolve().parents[1]
KEYS = {"TV_LAUNCHER_TOOLCHAIN", "TV_LAUNCHER_GRADLE_CACHE", "ADB_DEVICE", "ADB_EXPECTED_MODEL"}


def local_settings(root=ROOT, environment=None):
    values = {}
    env_file = Path(root) / ".env"
    if env_file.is_file():
        for line in env_file.read_text().splitlines():
            key, sep, value = line.partition("=")
            if sep and key.strip() in KEYS:
                values[key.strip()] = value.strip()
    env = os.environ if environment is None else environment
    values.update({key: value for key, value in env.items() if key in KEYS})
    return values

"""Launch the local Gradle toolchain without executing .env contents."""
import os
from pathlib import Path
import sys
from local_config import ROOT, local_settings


def main():
    settings = local_settings()
    tools = Path(settings.get("TV_LAUNCHER_TOOLCHAIN") or ROOT / ".tools")
    env = dict(os.environ)
    env.update(JAVA_HOME=str(tools / "jdk"), ANDROID_HOME=str(tools / "android-sdk"),
               ANDROID_SDK_ROOT=str(tools / "android-sdk"),
               ANDROID_USER_HOME=str(ROOT / ".private/android-user"),
               GRADLE_USER_HOME=str(settings.get("TV_LAUNCHER_GRADLE_CACHE") or ROOT / ".tools/gradle-user"))
    env["PATH"] = str(tools / "jdk/bin") + os.pathsep + env.get("PATH", "")
    Path(env["ANDROID_USER_HOME"]).mkdir(parents=True, exist_ok=True, mode=0o700)
    Path(env["GRADLE_USER_HOME"]).mkdir(parents=True, exist_ok=True)
    os.chdir(ROOT)
    gradle = str(tools / "gradle-8.13/bin/gradle")
    os.execve(gradle, [gradle, "--no-daemon", *sys.argv[1:]], env)


if __name__ == "__main__":
    main()

> **Disclaimer** — An AI agent built this app. No human has verified the code. I take no responsibility for its use.

# Sahl TV Launcher

A small Android TV home screen with an Arabic interface, a dim sand/olive palette and Najdi-inspired triangular bands. No recommendation feed or advertisements in the launcher.

Three app tiles are chosen by the user. A fourth, permanent **More / المزيد** tile lists installed applications and provides **Launcher settings / إعدادات الواجهة**, **TV settings / إعدادات التلفزيون**, and About. There are no required destination apps, predefined personal app choices or bundled camera integrations.

## First use and preferences

Fresh installations start with three **Choose app** tiles, no saved city, no live favourites, and weather, prayers and YouTube quick access disabled. The interface is always Arabic, with digits `1 2 3`, a 12-hour clock with literal `AM`/`PM`, and Celsius temperatures. These are fixed product conventions, not settings. The clock timezone follows the TV.

1. Open an empty tile to choose any enabled, launchable installed app. To change or remove a pin later, use More → Launcher settings → App tile 1, 2 or 3. Icons and names come from Android. A removed/unavailable app can always be replaced through settings.
2. In Launcher settings, search for a city and select the matching region/country. City search supplies coordinates and timezone; no GPS/location permission is used. Enable weather and/or prayers separately. Removing the city also disables these widgets.
3. Prayer times come directly from the Saudi Umm al-Qura calendar service (KACST). Choose the city and enable the widget; there are no calculation-method or madhhab controls. Times mark the start of prayer, not a mosque's iqama schedule.
4. If the official TV YouTube app is pinned, optionally enable its quick-access page and select favourites from the verified official Makkah, Madinah, Al Arabiya and Saudi Al Ekhbariya catalogue. No channels are selected by default. **Open YouTube** resumes the installed app normally. Account/profile choices, playback and ads remain controlled by YouTube.

Preferences and public-data caches are stored in this app's private storage on each TV. They are not build-time `.env` values, do not travel in the APK, and are not shared between installations. An external camera viewer is pinned exactly like any other app; its credentials and network connections are managed by that separate app.

More discovers enabled apps with TV or regular launch activities whenever opened, merges by package and excludes background services without a launch screen. Installing/removing apps is managed by Android or Play Store. The permanent More tile keeps settings accessible even with empty or unavailable pins.

## Platform and tested device

This is an **Android TV launcher / home-screen replacement**. Google TV is built on Android TV OS; the app is not inherently limited to Google hardware. Only the Google TV Streamer (4K) has been physically tested so far.

The launcher declares Android 8.0+ (API 26). Pinned applications have their own independent requirements. The Home-button workaround is specific to the tested Streamer firmware, not a universal Android TV installation procedure.

- [Compatibility and platform limits](docs/COMPATIBILITY.md)
- [Exact tested device, firmware, security patch, display and app versions](docs/TESTED_DEVICE.md)
- [Hardware verification and remaining limits](docs/VALIDATION.md)

## Remote

- Arrows move the clear outlined focus; OK opens the selected item.
- Back returns from YouTube shortcuts or More to the four home tiles.
- Home returns here from other apps after this launcher is selected as the Home app.
- More includes separate launcher and TV settings buttons. Microphone and media buttons continue to be handled by Android and the active app.

## Prayer times and weather

Weather and prayer location is the city selected in launcher settings; data dates use that city's timezone. The clock follows the TV timezone independently.

- Five daily prayer times directly from the [Saudi Umm al-Qura calendar (KACST)](https://www.ummulqura.org.sa/ar/prayer-times). The next prayer and remaining time are highlighted; tomorrow's Fajr is used after Isha when a verified next-day schedule is cached.
- Current temperature/conditions and seven daily high/low forecasts from [Open-Meteo](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)). City search uses Open-Meteo's [GeoNames-based geocoding service](https://open-meteo.com/en/docs/geocoding-api). City searches send the entered city name; enabled data requests send the selected city's coordinates to the relevant provider.
- Data refreshes approximately every 30 minutes while visible. Current-day prayer schedules remain available offline. An old schedule is never presented as today's. Saved weather is dated after two hours or a date change. Changing city or widget enablement discards the previous cache; outstanding responses for previous settings are ignored.

Weather and prayer features use the internet. The launcher requires no computer service, account, API key, accessibility service or root. All widgets can remain off.

## Build

Linux x86-64; Python 3.12+ for the optional tool bootstrap. Tools are local and ignored by Git:

```bash
python3 tools/bootstrap.py
export JAVA_HOME="$PWD/.tools/jdk"
export ANDROID_HOME="$PWD/.tools/android-sdk"
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" --licenses
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" "platforms;android-36" "build-tools;35.0.0" "platform-tools"
bash build.sh :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Review and accept the Android SDK licenses yourself. Python 3 is also used by the build wrapper to parse local configuration safely. Alternatively, configure an existing compatible toolchain as described in [Development](docs/DEVELOPMENT.md). The APK is `app/build/outputs/apk/debug/app-debug.apk`.

Developer-tool tests: `python3 -m unittest discover -s tools -p 'test_*.py'`.

## Install on a Streamer

Enable Developer options and wireless debugging. Pair from this computer using the pairing address/code shown by the TV; the pairing port and connection port are different.

```bash
.tools/android-sdk/platform-tools/adb pair TV_IP:PAIRING_PORT
.tools/android-sdk/platform-tools/adb connect TV_IP:CONNECTION_PORT
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "EXACT_MODEL"
```

The installer verifies the explicitly supplied model (or `ADB_EXPECTED_MODEL` from `.env`), installs the APK, records the previous Home component privately, selects Sahl TV Launcher as Home and presses Home. Check the exact model using `adb shell getprop ro.product.model`. No device address or model is preselected in the public example.

Some Google TV firmware gives Google's Home and recovery-Home activities higher priority even after normal Home selection. This Streamer required the explicit fallback below:

```bash
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "EXACT_MODEL" --replace-stock-home
```

This disables `com.google.android.apps.tv.launcherx` and `com.google.android.tungsten.setupwraith` **for user 0**, after recording their original enabled states. Both packages and their data stay installed. Google's stock Home, recommendations and recovery-Home behavior remain unavailable until restored. Android's ADB shell does not permit disabling these activities individually. The fallback is opt-in and verified only on Google TV Streamer. It does not disable TV settings or other applications. If Home selection fails, the tool attempts to restore the original state. If wireless ADB disconnects during this operation, reconnect before verification or rollback.

To install and open without changing Home, add `--install-only`.

To restore the previous Home app:

```bash
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "EXACT_MODEL" --restore-home
```

The equivalent manual recovery for this Streamer's original default states is:

```bash
adb -s TV_IP:CONNECTION_PORT shell pm default-state --user 0 com.google.android.apps.tv.launcherx
adb -s TV_IP:CONNECTION_PORT shell pm default-state --user 0 com.google.android.tungsten.setupwraith
adb -s TV_IP:CONNECTION_PORT shell cmd package set-home-activity --user 0 com.google.android.apps.tv.launcherx/.home.HomeActivity
adb -s TV_IP:CONNECTION_PORT shell input keyevent KEYCODE_HOME
```

If the TV is offline, wake it and reconnect ADB first. The installer keeps device-specific rollback data in ignored `.private/deployment.json`; preserve that file locally.

Updates preserve saved launcher preferences when installed with `-r` and the original signing key. Uninstalling or clearing app data resets personal preferences. Updates use the same install command and original signing key. Keep `.private/android-user/debug.keystore` securely: a fresh checkout creates a different development key and cannot update an installed APK signed with the old one. Do not uninstall to solve a key mismatch without understanding the effect on preferences.

See [Development](docs/DEVELOPMENT.md) for architecture, dependencies, official-channel verification and limitations. `AGENTS.md` contains maintenance constraints.

## Local configuration and publication

Copy `.env.example` to `.env` for optional developer-only toolchain/cache paths and the target ADB endpoint/expected model. Values are literal `KEY=value` entries; no shell expansion or execution. Process environment overrides the file. Real values belong only in ignored `.env`; signing keys, rollback files and screenshots belong in ignored `.private/` or `qa/`. Keep the original signing key outside public distribution.

Public source has no personal default app packages or city coordinates. SDK versions, provider endpoints, the verified channel catalogue, fixed display conventions, theme design and the stable application ID are implementation constants. See [configuration architecture](docs/CONFIGURATION.md) and [publication checks](docs/PUBLISHING.md).

## License

Sahl TV Launcher is available under the [MIT License](LICENSE).

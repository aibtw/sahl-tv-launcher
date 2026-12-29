> **Disclaimer** — An AI agent built this app. No human has verified the code. I take no responsibility for its use.

# Sahl TV Launcher

Sahl is an Arabic home screen for Android TV and Google TV. Pin three apps, add optional prayer times and weather, and navigate with the remote. A thick olive outline shows which tile **OK** will open. The fourth tile, **المزيد (More)**, always leads to the full app list and settings. Sahl shows no ads or recommendation feed.

## Table of contents

- **Explore** · [Screenshots](#screenshots) · [First use](#first-use-and-preferences) · [Remote](#remote) · [Prayer times and weather](#prayer-times-and-weather)
- **Set up** · [Compatibility](#platform-and-tested-device) · [Build](#build) · [Install](#install-on-a-streamer) · [Home button](#home-button-workaround) · [Restore Home](#restore-the-previous-home-app)
- **Project** · [Configuration](#local-configuration-and-publication) · [Development](docs/DEVELOPMENT.md) · [License](#license)

## Screenshots

![Arabic home screen with YouTube selected, Play Games, Play Store, More, a seven-day forecast and five prayer times with Isha highlighted](docs/screenshots/home.png)

*Home with both widgets enabled. The next prayer is highlighted on the right. The forecast runs from right to left.*

| YouTube shortcuts | More |
| --- | --- |
| [![Four official live channels and a button to open YouTube](docs/screenshots/youtube.png)](docs/screenshots/youtube.png) | [![App grid with separate buttons for Sahl settings and Android TV settings](docs/screenshots/more.png)](docs/screenshots/more.png) |
| **Launcher settings** | **First use** |
| [![Settings for the three app tiles, the selected city and the weather widget](docs/screenshots/settings.png)](docs/screenshots/settings.png) | [![Three empty slots with the first slot selected and More in the lower left](docs/screenshots/first-use.png)](docs/screenshots/first-use.png) |

These screenshots show Sahl 0.2.2 rendered on a Google TV Streamer in an isolated demo. The demo uses Riyadh for the widgets and a sample set of apps. Select any thumbnail to open it at full size.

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

The launcher declares Android 8.0+ (API 26). Pinned applications have their own independent requirements. On the tested Streamer, pressing Home still opened Google TV after selecting Sahl. See the [Home button workaround](#home-button-workaround) if this happens on your Streamer.

- [Compatibility and platform limits](docs/COMPATIBILITY.md)
- [Exact tested device, firmware, security patch, display and app versions](docs/TESTED_DEVICE.md)
- [Hardware verification and remaining limits](docs/VALIDATION.md)

## Remote

- Arrows move the clear outlined focus; OK opens the selected item.
- Back returns from YouTube shortcuts or More to the four home tiles.
- Home returns here from other apps after this launcher is selected as the Home app.
- In **المزيد (More)**, choose **إعدادات الواجهة** to change Sahl or **إعدادات التلفزيون** to open Android TV settings. Microphone and media buttons continue to be handled by Android and the active app.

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

Enable Developer options and Wireless debugging on the TV. Replace the address and port placeholders with the values shown on the TV. Pairing and connecting use different ports.

```bash
export PATH="$PWD/.tools/android-sdk/platform-tools:$PATH"
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb -s TV_IP:CONNECTION_PORT shell getprop ro.product.model
```

Use the exact model printed above in place of `EXACT_MODEL`. To try Sahl while keeping your current Home app, run this command.

```bash
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "EXACT_MODEL" --install-only
```

To make Sahl the default, run the installer without `--install-only`. It checks the model, saves the previous Home app in `.private/deployment.json`, installs Sahl and asks Android to select it. Keep the rollback file on this computer.

```bash
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "EXACT_MODEL"
```

After installation, open another app and press **Home** on the remote. If Sahl appears, setup is complete.

## Home button workaround

On the [tested Google TV Streamer firmware](docs/COMPATIBILITY.md#home-button-installation), Android accepted Sahl as the default but still gave priority to Google's home screen and its backup Home app. The remote sends the usual Home command. The workaround changes which app Android opens.

**Use this only if normal selection fails on a Google TV Streamer.** The installer checks the model and tries normal selection first. If Android still chooses the stock launcher, the installer saves the original package states and disables two packages for Android user 0.

| Package | What becomes unavailable |
| --- | --- |
| `com.google.android.apps.tv.launcherx` | Google's home screen and recommendation feed |
| `com.google.android.tungsten.setupwraith` | Google's backup Home handler |

Both packages and their data remain installed. You can still reach Android TV settings through **المزيد → إعدادات التلفزيون**. Keep ADB available in case Sahl fails to open. [Restore the previous Home app](#restore-the-previous-home-app) before uninstalling Sahl.

```bash
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "Google TV Streamer" --replace-stock-home
```

## Restore the previous Home app

Reconnect ADB if needed. From the same project folder, run the following command. The installer checks that the saved rollback file matches the device, restores the packages to their previous states and selects the previous Home app.

```bash
python3 tools/deploy.py --device TV_IP:CONNECTION_PORT --expected-model "EXACT_MODEL" --restore-home
```

<details>
<summary>Manual recovery for the tested Streamer with both packages originally in their default state</summary>

```bash
adb -s TV_IP:CONNECTION_PORT shell pm default-state --user 0 com.google.android.apps.tv.launcherx
adb -s TV_IP:CONNECTION_PORT shell pm default-state --user 0 com.google.android.tungsten.setupwraith
adb -s TV_IP:CONNECTION_PORT shell cmd package set-home-activity --user 0 com.google.android.apps.tv.launcherx/.home.HomeActivity
adb -s TV_IP:CONNECTION_PORT shell input keyevent KEYCODE_HOME
```

</details>

### Updates

Run the installer with `--install-only` to update Sahl without changing Home. Keep the original signing key in `.private/android-user/debug.keystore` secure. A fresh checkout creates a different key and cannot update the existing APK. Uninstalling or clearing app data removes your preferences.

See [Development](docs/DEVELOPMENT.md) for architecture, dependencies, official-channel verification and limitations. `AGENTS.md` contains maintenance constraints.

## Local configuration and publication

Copy `.env.example` to `.env` for optional developer-only toolchain/cache paths and the target ADB endpoint/expected model. Values are literal `KEY=value` entries; no shell expansion or execution. Process environment overrides the file. Real values belong only in ignored `.env`; signing keys, rollback files and private screenshots belong in ignored `.private/` or `qa/`. Keep the original signing key outside public distribution.

Public source has no personal default app packages or city coordinates. SDK versions, provider endpoints, the verified channel catalogue, fixed display conventions, theme design and the stable application ID are implementation constants. See [configuration architecture](docs/CONFIGURATION.md) and [publication checks](docs/PUBLISHING.md).

## License

Sahl TV Launcher is available under the [MIT License](LICENSE).

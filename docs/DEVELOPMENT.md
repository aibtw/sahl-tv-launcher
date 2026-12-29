# Development

## Stack and source map

Native Android Java Views; no WebView, runtime JavaScript, third-party playback engine or background desktop service. The installed application ID is `home.tv.majlis`. This is a legacy technical identity retained for compatible updates; it is not the project name. Renaming the product does not require changing this ID. Minimum API 26, target API 34, compile SDK 36, JDK 21 / Java 17 source, Gradle 8.13 and AGP 8.13.2. The only application permission is INTERNET. JUnit 4.13.2 is a test-only dependency.

- `MainActivity.java`: full-screen home, optional widgets, installed-app drawer, focus and Android intents.
- `UserSettings.java`, `Place.java`, `LauncherPreferences.java`: per-TV preferences, validated city identity and owner settings/pickers.
- `res/values/`: Arabic strings and arrays for every installation.
- `DisplayFormat.java`: fixed Arabic dates with `0–9` digits and 12-hour `AM`/`PM` times, independently of system locale. Celsius is fixed in the weather request and display.
- `OnlineData.java`: bounded HTTPS requests to Open-Meteo, the Saudi KACST Umm al-Qura service and the four official YouTube live pages. Background requests, timeouts, explicit host allowlist, normal certificate verification.
- `LauncherLogic.java`: JSON object boundary extraction for YouTube, pinned owner/canonical/live validation, weather mapping, prayer timing and home navigation.
- `app/src/test/`: official-channel rejection cases, escaping, next-prayer/date and remote-navigation tests.
- `tools/bootstrap.py`: checksummed official toolchain downloads.
- `tools/deploy.py`: device verification, installation, Home selection and rollback.
- `tools/device_info.py`: allowlisted public compatibility snapshot.
- `tools/local_config.py`, `tools/build.py`: shared literal `.env` parsing and build environment.
- `tools/test_local_config.py`: allowlist, overrides and non-execution tests.

More queries MAIN/LEANBACK_LAUNCHER and MAIN/LAUNCHER activities using scoped manifest queries, merges by package, and excludes the launcher itself. It does not request QUERY_ALL_PACKAGES. Package-change broadcasts refresh an open drawer; returning to it also rebuilds its list.

## Local build tools

`build.sh` delegates to the Python build wrapper and uses `.tools/` by default. It also reads recognized, non-executable `KEY=value` entries from ignored `.env`; existing process environment values win. Paths are literal, without shell quotes or expansion. Set `TV_LAUNCHER_TOOLCHAIN` to an existing directory containing `jdk/`, `android-sdk/` and `gradle-8.13/`, and optionally `TV_LAUNCHER_GRADLE_CACHE` for a prepared Gradle cache. No local settings enter the APK.

```bash
cp .env.example .env
# Edit the optional local values, then:
bash build.sh :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The isolated signing key is `.private/android-user/debug.keystore`. Preserve it for compatible updates. ADB uses an explicitly supplied endpoint and project-local Android user settings; pairing may be required on a different computer.

## Official live streams

The channel identities were verified against their broadcaster pages and verified YouTube owners. The launcher resolves the active broadcast when selected; it does not freeze a watch ID or search for third-party copies.

| Destination | Official entry point | Pinned YouTube channel ID |
| --- | --- | --- |
| Makkah | https://www.youtube.com/user/SaudiQuranTv/live | `UCos52azQNBgW63_9uDJoPDA` |
| Madinah | https://www.youtube.com/user/SaudiSunnahTv/live | `UCROKYPep-UuODNwyipe6JMw` |
| Al Arabiya | https://www.youtube.com/@AlArabiya/live | `UCahpxixMCwoANAftn6IxkTg` |
| Al Ekhbariya | https://www.youtube.com/@SaudiNewsTV/live | `UCV01ajGl6nt09h40iDoHDNg` |

Read the page's initial player response and require its videoDetails owner to match the pinned channel ID, its liveBroadcastDetails to say isLiveNow, and its canonical watch ID to match the player ID. Then send an ACTION_VIEW watch URL explicitly to the installed TV YouTube package. A failure opens the original official channel entry point with a clear message; it never selects a search result or unrelated video. This public page format is undocumented and may change. No YouTube API key, scraping service or access-control bypass is used. Account requirements, ads and playback remain YouTube's responsibility.

## Data and lifecycle

Public forecasts and today's/tomorrow's date-checked prayer responses are cached in app-private preferences. A cache fingerprint includes city coordinates/timezone, unit, prayer source identity and widget enablement. Changing it clears cache and increments a request generation; stale responses cannot repopulate it. A prefetched next-day schedule is promoted at midnight. The user selects a city and enables prayers. City coordinates/timezone come from app-private preferences. Display conventions are fixed; calculation controls are not exposed. No device-location permission or destination-app credentials are used. The clock follows the TV timezone separately. All networking runs off the UI thread with bounded response size and connection/read deadlines. UI callbacks use an activity/page generation token so an old live request cannot open YouTube after the user leaves the page. Requests are not started when the launcher is paused. Clock and next prayer update every 30 seconds while visible.

Weather source: [Open-Meteo documentation](https://open-meteo.com/en/docs), licensed [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); attribution remains in README and the app's More/About screen. Prayer source: [Saudi Umm al-Qura calendar / KACST](https://www.ummulqura.org.sa/ar/prayer-times). The calendar website uses `https://umqserv.kacst.gov.sa/api/v1/Prayer/GetPrayers` with Gregorian `yg`, `mg`, `dg`, coordinates `lat`, `lon`, numeric UTC offset `zone`, `format=24` and `lang=en`. It accepts anonymous GET requests; no key, HMAC secret, account or browser session is used by this app. The endpoint was identified in the website's public prayer-service client, not guessed. The website's internal service is not a documented stability guarantee for third-party clients. Responses are bounded, date-checked and validated before conversion to the internal `{date, timings, source}` cache format. `PrayerSchedule` validates the five 24-hour times independently of Android. Invalid/unavailable responses leave a connection/unavailable state, without substituting another provider or stale-day schedule. Geometric decoration is inspired by triangular bands described by [Saudi Architecture](https://architsaudi.dasc.gov.sa/central-najdi-architecture), and is not labeled as a Hijazi roshan. Installed app icons are loaded from Android PackageManager.

## Verification and limits

Run assembleDebug, testDebugUnitTest and lintDebug. Also run `python3 -m unittest discover -s tools -p 'test_*.py'`. Verify on TV: fresh empty slots with widgets off; app selection/removal; Arabic RTL focus/navigation and `0–9`/12-hour `AM`/`PM`/Celsius formatting; city search and widget toggles; favourites subsets; ordinary app resume; More/TV settings; Home from another app; live data and Wi-Fi recovery. Unit tests cannot establish actual playback or firmware Home-button behavior.

Deployment first sets the normal Android Home activity and records rollback state in `.private/deployment.json`. This Streamer firmware still prioritizes Google's two Home handlers. The explicit `--replace-stock-home` fallback disables `com.google.android.apps.tv.launcherx` and `com.google.android.tungsten.setupwraith` for user 0 while keeping their installed APKs/data, and records original enabled states. Stock Home/recommendations and recovery-Home behavior remain unavailable until restored. Per-activity changes are refused by Android's shell permission rules; no attempt is made to bypass those rules. The restore command returns the packages to their original states and selects the saved Home component. A Wi-Fi disconnect can interrupt verification/rollback; reconnect ADB and run the restore command if needed.

The launcher does not modify YouTube's internal focus border or user interface. Forecast availability and calculated prayer times depend on upstream services. Source is ready for review but does not include a production Play Store signing/release pipeline.

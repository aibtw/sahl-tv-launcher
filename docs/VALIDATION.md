# Verification and limits

## Version 0.2.2 build checks

`bash build.sh :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` passed. Nineteen JUnit tests passed, including live-owner/canonical/live-status rejection, escaped JSON, RTL/LTR and partial-grid navigation, timezone/DST prayer countdowns and invalid city input. The Saudi schedule tests also reject wrong dates, incomplete schedules, 12-hour provider strings and invalid times. Display-format tests cover midnight/noon/evening AM/PM, Arabic date names with `0–9` digits and independence from the default system locale. Android lint completed with zero errors and 25 warnings (development target, deprecated APIs, compatibility, allocation/style and touch-listener analysis).

`python3 -m unittest discover -s tools -p 'test_*.py'` passed all four developer configuration tests: missing optional file, allowlisted keys, environment overrides (including empty values) and treating shell expressions as literal data.

## Checks on the physical Streamer

Verified with authorized ADB D-pad/pointer input on Google TV Streamer / Android TV 14:

- Fresh state: three empty Choose app tiles, permanent More, no city and no weather/prayer data requests. Empty tiles open the installed-app picker.
- An app selected through the picker keeps its package pin; the home label and icon come from Android.
- More includes separate launcher preferences and native TV settings. The native settings component is `com.android.tv.settings/.MainSettings`.
- Fixed Arabic/RTL interface, outlined focus, single-tap controls, D-pad home navigation and settings scrolling. Version 0.2.2 removes language, clock-format and unit controls, and retires their saved keys. The TV screen was checked for `0–9` digits, literal `AM`/`PM` on clock/prayer times, Celsius and preserved app/city preferences.
- City search returns region/country-disambiguated results. A temporary non-Saudi city produced live weather and valid current/next-day prayer schedules.
- Version 0.2.1 introduced direct Saudi schedules; version 0.2.2 retains this source. The launcher reads current and next-day schedules directly from `umqserv.kacst.gov.sa`; the TV cache identifies both as `kacst-umm-al-qura`. Calculation/madhhab controls and their saved preference keys were removed. The prayer UI requires only a selected city and an on/off switch. The provider/cache identity change discarded the previous provider cache, while retaining all app, city and other user preferences.
- Optional YouTube menus with zero, one and three selected catalogue entries each show exactly those entries plus Open YouTube. Original personal preferences were restored privately after testing; a clean installation does not inherit them.
- Compatible update installation retained the existing Home selection. No stock-Home state change or destination-app data reset was performed by this release.

Screenshots, preferences, test profiles and the prior APK/source backup remain in ignored local storage. They are not public fixtures or source defaults.

## Earlier hardware observations

Before the configurable release, all four catalogue live destinations resolved their pinned official broadcasters and played in the official YouTube TV app. The live-owner/canonical/live-status verification remains in place. Actual playback, accounts and ads remain YouTube's responsibility.

The previous release was verified with the Google remote and HDMI-CEC input, and opened as Home after a power-cycle. The Streamer's normal Home selection was ignored until the explicitly approved, firmware-specific stock-Home fallback was applied. Its original states remain in the private rollback file. A full rollback/redeployment cycle and another physical power-cycle were not repeated for version 0.2.2.

## Publication review

The source candidate was enumerated using a temporary Git index outside the project with its actual ignore rules. No private folders, environment values, personal destination package defaults, local device address markers, previous personal coordinates or local home paths were found in that candidate. The built APK was checked for those personal configuration markers too. All launcher strings are now in the base Arabic resources, including the system-visible application label. These automated checks covered the files prepared for the initial commit. They do not constitute a human code review.

## Remaining limits

Only the documented physical Streamer firmware has been tested. Long-duration operation, older Android releases, other manufacturers, high-latitude prayer coverage from the Saudi service and an exhaustive lifecycle/network-race stress test are not established. The public YouTube page format and the calendar website's prayer-service endpoint can change. Calculated prayer times are not a mosque's iqama schedule. The app has no production Play Store signing/release pipeline.

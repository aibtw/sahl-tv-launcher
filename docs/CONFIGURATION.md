# Configuration architecture

## Per-TV application settings

`UserSettings` uses Android private SharedPreferences (`launcher-settings`). These preferences contain three optional app package pins, selected city name/coordinates/timezone, weather/prayer enablement, YouTube-menu enablement and a set of selected official channel identities. No selection is compiled into the APK or taken from a developer `.env`.

Fresh defaults: empty pins; no city; widgets and YouTube menu off; no favourite channels; Arabic interface; digits `1 2 3`; 12-hour time with literal `AM`/`PM`; Celsius. The clock reads the system timezone at runtime. Weather/prayer data use the selected city's timezone. No location permission is requested. Arabic strings are the base resources. The activity uses an Arabic configuration independently of the system language; dates use Arabic names and standard `0–9` digits. Time labels use the fixed English `AM`/`PM` markers. Display preferences are not exposed.

An empty tile opens the installed-app picker. More always remains available, including both launcher preferences and TV settings. Pins retain their package identity when an app is temporarily unavailable; users can replace/remove them in settings. App labels/icons come from Android. Destination apps are independently installed and configured.

## Prayer times

The launcher reads daily prayer schedules directly from the Saudi KACST Umm al-Qura service used by the public calendar website. Selecting a city and enabling prayers is sufficient. There are no madhhab or calculation-method preferences, and no alternate calculated-data fallback.

Version 0.2.1 removes the retired calculation preference keys and changes the cache identity so an old provider's schedule cannot appear as the new source's data. Existing pins, city and enabled widgets remain saved on the TV. Version 0.2.2 also retires saved language, clock-format and temperature-unit keys; they cannot override the fixed product conventions.

## Public catalogue and implementation constants

The optional YouTube menu uses a small verified broadcaster catalogue. Preferences choose which catalogue entries appear; a channel is not a personal default. Verification still requires the expected broadcaster, current live status and matching canonical video ID. Arbitrary unverified custom channels are not implemented. A favourite subset can be empty, leaving only Open YouTube. YouTube is otherwise an ordinary optional pin.

SDK/build versions, HTTPS provider host allowlists, request limits, weather protocol codes, display conventions, design palette/layout and the installed application identity remain source constants. The stock-Home workaround is an explicitly gated firmware operation; it must never become a generic instruction for arbitrary TVs.

## Caches and lifecycle

`public-data` contains only data for the current configuration fingerprint. The fingerprint changes with source identity, coordinates, timezone, fixed Celsius unit or enabled widgets. Configuration changes discard old cached responses. Background requests capture an immutable snapshot and a generation token; results from previous settings are discarded. UI page/live-request tokens also prevent a delayed request from opening YouTube after leaving the menu.

## Developer environment and keys

`.env.example` documents optional local toolchain/cache paths and ADB endpoint/expected model. `.env` is ignored, read as literal allowlisted values, never evaluated as shell code and never bundled in the APK. Environment variables override file values, including empty values. CLI arguments override defaults for deployment.

Signing keys and ADB user files remain under ignored `.private/android-user/`. Rollback state, private captures and upgrade backups also remain ignored. Keep the same signing key to update an installed application without losing its preferences. A different developer's key signs that developer's builds; it does not become the original installation's key.

## Existing customized installations

Version 0.2.0 does not embed legacy personal choices as migration defaults. An existing TV can be configured in the owner settings UI; a locally managed upgrade may preserve its choices privately before installation. Such personal migration/provisioning files belong only in ignored local storage. They must not become public seed data, resources or build constants.

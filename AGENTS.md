# Sahl TV Launcher

Native Java Android TV launcher. Read README.md and docs/DEVELOPMENT.md.

- Keep three user-selected app tiles and one permanent More tile. Fresh installs have empty app slots and optional widgets/YouTube menu disabled. Never bake a developer's pins or city into source, build variables or defaults. More includes both launcher preferences and Android TV settings.
- More discovers enabled launchable apps dynamically, merges Leanback and regular launcher activities, and deduplicates by package. Do not request QUERY_ALL_PACKAGES.
- Preserve clear focus, Arabic resources and RTL remote navigation, Back to home, physical Home behavior, and normal app task resumption.
- Keep the existing installed application ID and original signing key for upgrades (see docs/DEVELOPMENT.md). Never overwrite the camera app.
- Optional YouTube favourites use only the verified official channel catalogue in OnlineData. No favourites are selected by default. Verify the current live video owner and live status before opening. Do not search arbitrary rebroadcasts or cache old watch IDs as fallbacks.
- Display conventions are fixed by product choice: Arabic UI, digits `1 2 3`, 12-hour time with literal `AM`/`PM`, and Celsius. Do not add language, number-style, clock-format or unit settings. App pins/city remain runtime preferences, never personal source defaults.
- Prayer schedules come directly from the Saudi KACST Umm al-Qura service. City selection and widget enablement are the only prayer controls; do not reintroduce madhhab/calculation settings or a calculated-provider fallback. Validate date and all five times before displaying.
- Use HTTPS, bounded background requests, the selected city timezone for data, the TV timezone for the clock, real date-checked prayer schedules and dated weather caches. Invalidate caches on data preference changes and reject responses from previous settings. Never present sample data or yesterday's prayer schedule as current. No desktop server is required.
- Keep device addresses, signing keys, captures and downloaded build tools in ignored local files. Public documentation uses placeholders and project-relative paths. Never publish without a request.
- Build and verify with `bash build.sh :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`. Hardware verification is required for focus, app launching, official live playback and the Home button.
- Deploy only to an explicitly identified Android TV device with an expected-model check. Save the previous Home component before changing it, and provide a rollback path. Prefer normal Home selection over disabling stock packages.

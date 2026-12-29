# Device and platform compatibility

## What this application is

A native **Android TV launcher**: an Android home-screen replacement which opens other installed applications. Its MAIN/HOME/DEFAULT intent filter makes it eligible to handle the system Home action; its LEANBACK_LAUNCHER filter also makes it visible as a TV app. It is not a replacement operating system or a firmware image.

Google TV is a user experience built on Android TV OS. The same launcher architecture can be used on Android TV and Google TV televisions or external streaming devices. See [Google's platform explanation](https://tv.google/) and [Android's TV app documentation](https://developer.android.com/training/tv/get-started/create).

## Compatibility status

| Device/platform | Status |
| --- | --- |
| Google TV Streamer (4K), firmware below | Tested on physical hardware: app navigation, remote input, Home, installed apps, live shortcuts, data fetching and startup after power-cycle. |
| Other Google TV / Android TV devices, Android 8.0+ (API 26+) | Intended platform range declared by the APK. Not yet tested on other hardware or older Android versions. Installation, Settings intents, fonts, available apps and Home-button replacement require verification. |
| Chromecast **with Google TV** | An Android TV OS device and a candidate for testing. No physical verification yet. Do not confuse it with casting-only Chromecast models. |
| Generic Android boxes, Fire TV, phones/tablets | Not established as supported. A device having an Android-derived OS alone is insufficient; the APK requires the Leanback TV feature and expects Android TV navigation/app packages. |
| TVs running Samsung Tizen, LG webOS, Roku OS, or Apple tvOS | Cannot run this Android APK directly. An external compatible Android TV device can supply the interface over HDMI. |
| Original casting-only Chromecast / Chromecast Ultra | Cannot install/run this Android launcher APK. |

The launcher contains Java/Android code and resources, without native `.so` libraries. It has no native-code ABI restriction, but that does not establish compatibility with untested firmware.

## Launcher support versus the complete setup

- **Launcher APK:** minimum Android 8.0 / API 26, target API 34, compile SDK 36. The minimum is a build declaration, not evidence of an Android 8 device test.
- **Pinned apps:** any installed, enabled app with a TV or regular launch activity; no Seen or camera viewer is required or bundled. Each selected app has its own compatibility, region/account and network requirements.
- **Optional YouTube quick access:** integrates with the installed official TV YouTube package `com.google.android.youtube.tv`. Other variants still work as ordinary pinned apps, but do not receive the official shortcut menu.
- **More:** discovers enabled TV/regular launchable activities dynamically; no manually maintained drawer list.
- **Data widgets:** optional, configured by city on the TV; Celsius is fixed. Prayer schedules are supplied directly by the Saudi KACST Umm al-Qura service. City search and live data need internet. No location hardware is required.
- **Language/input:** Always Arabic/RTL, with `1 2 3` digits, 12-hour `AM`/`PM` time and Celsius, independently of the TV's display preferences. Physical remote input, TV settings access and Home replacement still require hardware verification.

## Home-button installation

Running an APK and making it the default Home are separate compatibility questions. Manufacturer firmware may prioritize or restrict its own launcher even when Android reports another Home role holder.

On the tested Streamer, normal Home-role selection succeeded but Google's Home (priority 2) and recovery-Home (priority 1) still outranked the replacement (priority 0). The explicit installer fallback disables the two stock Home packages for user 0 after recording rollback state. Both APKs/data remain installed. This fallback is specific to the tested Google TV Streamer setup; **do not reuse those package names as generic instructions for other manufacturers**.

The deployment helper verifies the device model. `--expected-model` allows deliberate installation-only tests on another model; the stock-Home fallback still refuses non-Streamer models. Follow the normal Home selection mechanism provided by each device, and preserve a working Settings/recovery path.

## Adding another tested device

Record its model, Android release/API, full firmware build and security patch, reported ABIs, display configuration and destination-app versions. Then verify physical D-pad navigation, Home from another app, More/Settings, restart behavior, installed destinations, live playback and network recovery. Mark it as tested only after those checks. A successful APK installation alone is insufficient.

See [the exact tested-device snapshot](TESTED_DEVICE.md) and [hardware verification notes](VALIDATION.md).

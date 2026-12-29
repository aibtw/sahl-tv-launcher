# Tested device and software snapshot

Read directly from the physical device over authorized ADB on **2026-11-03**. This records one tested configuration, not the latest available firmware or a compatibility guarantee for other units.

## Hardware and Android TV OS

| Field | Observed value |
| --- | --- |
| Product | Google TV Streamer (4K) |
| `ro.product.manufacturer` | `Google` |
| `ro.product.model` | `Google TV Streamer` |
| Device codename / board | `kirkwood` / `kirkwood` |
| Platform identifier | `mt8696` |
| Android release / SDK | `14` / API `34` |
| Build ID / display ID | `UTTK.260317.003` / `UTTK.260317.003` |
| Incremental build | `15205007` |
| Android security patch | `2026-04-01` |
| Build fingerprint | `google/kirkwood/kirkwood:14/UTTK.260317.003/15205007:user/release-keys` |
| Kernel release | `5.15.180-android14-11-gf55c0c36ffcd-ab13512086` |
| Reported application ABIs | `armeabi-v7a,armeabi` |
| TV features | `android.hardware.type.television`, `android.software.leanback`, `android.software.leanback_only` |

The reported ABI list describes this firmware's application environment; no native libraries are included in the launcher APK.

## Display and controls

| Field | Observed value |
| --- | --- |
| Android physical display size | `3840×2160` |
| Active logical size override | `1920×1080` |
| Reported display density | `320 dpi` |
| Layout | Landscape; Arabic, RTL |
| Input tested | Google TV Remote over Bluetooth, Samsung remote over HDMI-CEC, authorized ADB key injection |

These display values are the tested setup's current configuration. The screen-size override is not a launcher requirement, and the launcher does not set it. A 4K display specification alone is not evidence of native 4K camera rendering; destination video apps have independent rendering limits.

## Installed software at inspection

| Application | Package | Version / version code | Reported minimum / target SDK |
| --- | --- | --- | --- |
| Google TV stock Home | `com.google.android.apps.tv.launcherx` | `1.0.1002449598` / `835645` | `32` / `36` |
| Google TV recovery Home | `com.google.android.tungsten.setupwraith` | `1.0.993403918` / `2018124228` | `28` / `36` |
| YouTube for TV | `com.google.android.youtube.tv` | `5.30.340` / `530340320` | `24` / `34` |
| TV Settings | `com.android.tv.settings` | `1.0` / `1` | `34` / `34` |

Application versions can update independently of the OS. The configurable launcher release is `0.2.2` (version code `5`); its build toolchain is documented in [Development](DEVELOPMENT.md).

## Reproducing a snapshot

Use the read-only, allowlisted report helper:

```bash
python3 tools/device_info.py --device TV_IP:DEBUG_PORT
```

It records model/build/API/display and launcher/TV-settings version fields. To include a specific destination app, add `--package PACKAGE_NAME` (repeatable). It deliberately excludes device serial numbers, MAC addresses, account names, Wi-Fi names, local IPs and credentials from the report. Do not replace it with an unreviewed full `getprop`/system-log dump when preparing a public compatibility report.

For one field manually:

```bash
adb -s TV_IP:DEBUG_PORT shell getprop ro.build.version.release
adb -s TV_IP:DEBUG_PORT shell getprop ro.build.version.sdk
adb -s TV_IP:DEBUG_PORT shell getprop ro.build.id
adb -s TV_IP:DEBUG_PORT shell getprop ro.build.version.security_patch
```

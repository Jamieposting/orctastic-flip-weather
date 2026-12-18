# Orctastic Flip Weather v0.2.2-beta

- Fixes the handset-reported HONOR rendering failure in 0.2.1. The launcher now receives one bitmap, not individually formatted text views. Bundled Roboto outlines paint the time, date and AM/PM.
- Add the Fixed Font widget first, then choose **Start clock updates**. The user-enabled service updates the clock separately from Settings and weather. Screen-off pauses updates until wake.
- Earlier app data is untouched by the separately installed Fixed Font test build. Android and manufacturer restrictions can still halt background work; physical HONOR testing remains pending.

---

# Orctastic Flip Weather v0.2.1-beta

- Fixes a frozen clock after closing the settings app by moving time updates into the Android launcher. Split-flap styling, clock skins, AM/PM placement and weather settings remain available.
- Removes the exact-alarm permission and the Settings shortcut for enabling it.
- Weather refresh is separate from timekeeping. The existing network-constrained 30-minute job remains subject to Android power management, and manual weather refresh is still available.
- Android 15 disables the widget after an explicit **Force stop** until the app is reopened. Closing or swiping away the settings app is different.

Android 8+ is required. In-place installation requires the same signing certificate as the installed version; a differently signed APK cannot replace an existing install without removing it and resetting settings. See the delivery note for verification of the distributed APK.

---

# Orctastic Flip Weather v0.2-beta

A little nostalgia. No adverts. Just a clock.

- Choose Celsius (default), Fahrenheit, both units or Jamie Mode. Jamie Mode uses Fahrenheit from 1 May through 31 October and Celsius otherwise, following your local date.
- Customise glossy panels and numerals separately with RGB sliders or six-digit hex colours. Preview, reset and apply changes without losing the original five presets.
- Convert cached Open-Meteo temperatures locally, including readings saved by Beta 0.1.

Install the signed APK over the official Beta 0.1 release to keep your settings. Both versions share the same application ID and signing certificate. Android 8+ is required. Allow Alarms & reminders on Android 12+ for precise updates.

Five host tests passed. Physical installation and MagicOS behaviour remain untested for this build.

SHA-256 for `Orctastic-Flip-Weather-Beta-0.2.apk`

```
735ec91909b853c0443d9da18c950fc1bde015ceaff1b43204f33d6bc02be5da
```

Orctastic Studios — Independent Software Division

---

# Orctastic Flip Weather v0.1-beta

A little nostalgia. No adverts. Just a clock.

A native Android 8+ split-flap widget with five skins, bundled Roboto, adjustable AM/PM placement and weather from [Open-Meteo](https://open-meteo.com/) with [GeoNames](https://www.geonames.org/) town search ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)). Temperatures are rounded and conditions mapped to icons and labels.

Install the signed APK, open Orctastic Flip Weather and add the widget. On Android 12+, enable **Alarms & reminders** for precise updates. Battery restrictions may delay clock or weather updates. Cached weather is marked stale after two hours. The beta settings screen names the data providers. Full attribution and licence links appear in the project notices.

SHA-256 for `Orctastic-Flip-Weather-Beta-0.1.apk`

```
5f82957585adaa3b0a5d43d25b0bd0ce8fa0429ca5801bba8162c643c2260417
```

Orctastic Studios — Independent Software Division

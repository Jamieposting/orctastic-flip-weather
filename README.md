# Orctastic Flip Weather

**Keep your handwriting font. Your clock has its own.**

Orctastic Flip Weather is an open-source **Android flip clock and weather widget that doesn’t use your system font**. Its split-flap clock paints the time, date and AM/PM in bundled Roboto, so the digits stay readable when you choose a custom handwriting font for the rest of your phone.

The Fixed Font beta was tested on an HONOR 400 Smart running MagicOS (Android 15), with a handwriting font enabled. The clock kept ticking after the settings app was closed. It also has adjustable panel and digit colours, local weather, and no ads or accounts.

A little nostalgia from Orctastic Studios, inspired by classic HTC Sense clocks. Not affiliated with HTC.

## Beta 0.2.2

- Paints all four digits, the date and AM/PM from bundled Roboto outlines. Launchers cannot replace or clip individual clock labels.
- Uses a user-enabled Android service for minute updates even after closing the settings window. No alarm permission or wake lock is required.
- Weather refresh still runs separately and may be delayed by power or network restrictions.

## Beta 0.2

- Celsius, Fahrenheit, both units, or Jamie Mode (Fahrenheit 1 May–31 October; Celsius otherwise).
- Custom skin: independent panel and digit colours using RGB sliders or `#RRGGBB` input, with live preview.
- Existing Beta 0.1 settings and skins are preserved; Celsius remains the default.
- Use Reset followed by Apply to restore either custom colour.

## Included since Beta 0.1

- Five skins: Stella Red, Emerald Green, Royal Blue, Classic White and Gloss Black.
- Static split-flap panels, 12-hour time, a colon and selectable left/right AM/PM (right by default).
- Embedded Roboto typography, independent of the device's custom system font.
- Transparent, resizable 4×2 widget with adjustable top offset.
- Town search and current weather, with cached conditions and a stale-data indicator.
- No advertising, subscriptions, accounts, analytics SDKs or external widget engine.

## Install

1. Install the supplied Beta 0.2.2 APK on Android 8.0 (API 26) or later.
2. Open the app and tap **Add to home screen**. Or find it in your launcher's widget picker.
3. Tap the widget to open its Settings, then tap **Start clock updates**. You can now close Settings normally.
4. The separately labelled **Orctastic Flip Weather Fixed Font** test APK installs alongside older builds. It has its own settings; you don't need to uninstall anything.

On Android 15, explicitly choosing **Force stop** in system settings disables app widgets until you reopen the app. Ordinary closing or swiping away the settings app is not Force stop. See the [technical guide](docs/TECHNICAL.md).

## Build from source

Install JDK 17, Gradle 8.9, Android SDK platform 35 and build tools 35.0.0. From the project root:

```sh
gradle :app:assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`. The included GitHub Actions workflow also builds a debug APK. An internet connection is needed to fetch build dependencies. Both Roboto fonts are included locally.

## Privacy and credits

The widget stores settings and weather cache on-device. It makes HTTPS requests to Open-Meteo for current weather (selected town coordinates) and town search (your search text). The provider receives ordinary network metadata, including your IP address. No GPS permission is requested. See [technical guide](docs/TECHNICAL.md) for details.

Weather data: [Open-Meteo](https://open-meteo.com/), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Location search: [GeoNames](https://www.geonames.org/) via Open-Meteo, CC BY 4.0. Temperatures are rounded and weather codes converted to labels and original artwork. The hosted free API is for non-commercial use and subject to [service terms](https://open-meteo.com/en/terms), including rate limits. Font: [Roboto](https://github.com/googlefonts/roboto-2), with upstream licence included in the APK. These third-party terms are separate from any licence applied to the application code.

## Status

Android updates preserve existing settings and widget placement when the APK has the same package and signing certificate as the installed version. Debug or independently signed builds cannot replace the official release in place. The separately labelled **Fixed Font** APK leaves earlier installations and their settings untouched.

Project code is licensed under the [MIT licence](LICENSE). See [third-party notices](THIRD_PARTY_NOTICES.md) and [release notes](docs/RELEASE.md).

Orctastic Studios — Independent Software Division · Arte et Labore

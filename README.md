# Orctastic Flip Weather

**A little nostalgia. No adverts. Just a clock.**

Orctastic Flip Weather is an independent, native Android home-screen widget inspired by the split-flap weather clocks of the early smartphone era. Built by Orctastic Studios for people who miss the look of HTC Sense but not the baggage of modern widget apps. Not affiliated with HTC.

## Beta 0.2.1

- The home-screen launcher keeps the time ticking when the settings app is closed. The widget still uses its bundled Roboto fonts, not the phone’s chosen font.
- No **Alarms & reminders** permission is needed. Weather is refreshed separately and may still be delayed by Android battery restrictions or network availability.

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

1. Open the supplied Beta 0.2.1 APK on an Android 8.0 (API 26) or later device.
2. Follow Android's installation prompts. If necessary, temporarily allow installation from the app you used to open the APK.
3. Open **Orctastic Flip Weather**, select your town and skin, or keep your existing settings if Android installs the build as an update.
4. Tap **Add to home screen**, or long-press your launcher and select **Widgets → Orctastic Flip Weather**. Resize to suit your layout. Tap the widget to change settings.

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

Android updates preserve existing settings and widget placement when the APK has the same package and signing certificate as the installed version. Debug or independently signed builds cannot replace the official release in place. If you receive the separately labelled **Orctastic Flip Weather Preview** build, it installs alongside the official app. Add the Preview widget separately and reselect your preferred settings there. You don’t need to uninstall the original.

Project code is licensed under the [MIT licence](LICENSE). See [third-party notices](THIRD_PARTY_NOTICES.md) and [release notes](docs/RELEASE.md).

Orctastic Studios — Independent Software Division · Arte et Labore

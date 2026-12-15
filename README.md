# Orctastic Flip Weather

**A little nostalgia. No adverts. Just a clock.**

Orctastic Flip Weather is an independent, native Android home-screen widget inspired by the split-flap weather clocks of the early smartphone era. Built by Orctastic Studios for people who miss the look of HTC Sense but not the baggage of modern widget apps. Not affiliated with HTC.

## Beta 0.2 (development)

- Celsius, Fahrenheit, both units, or Jamie Mode (Fahrenheit 1 June–30 September; Celsius otherwise).
- Custom skin: independent panel and digit colours using RGB sliders or `#RRGGBB` input, with live preview.
- Existing Beta 0.1 settings and skins are preserved; Celsius remains the default.
- The installation link below still points to the stable Beta 0.1 APK until the new build is tested.

## Beta 0.1

- Five skins: Stella Red, Emerald Green, Royal Blue, Classic White and Gloss Black.
- Static split-flap panels, 12-hour time, a colon and selectable left/right AM/PM (right by default).
- Embedded Roboto typography, independent of the device's custom system font.
- Transparent, resizable 4×2 widget with adjustable top offset.
- Town search and current weather in Celsius, with cached conditions and a stale-data indicator.
- No advertising, subscriptions, accounts, analytics SDKs or external widget engine.

## Install

1. [Download the Beta 0.1 APK](https://github.com/Jamieposting/orctastic-flip-weather/releases/download/v0.1-beta/Orctastic-Flip-Weather-Beta-0.1.apk). Android 8.0 (API 26) or later is required.
2. Open the APK and follow Android's installation prompts. If necessary, temporarily allow installation from the app you used to open the APK.
3. Open **Orctastic Flip Weather**, select your town and skin, and enable precise clock updates if prompted.
4. Tap **Add to home screen**, or long-press your launcher and select **Widgets → Orctastic Flip Weather**. Resize to suit your layout. Tap the widget to change settings.

On Android 12+, allow **Alarms & reminders** for accurate minute-boundary updates. Manufacturer battery restrictions may delay updates; see [technical guide](docs/TECHNICAL.md).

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

Beta software. The compiled APK has been used on the developer's HONOR phone. Wider device testing and a source-to-binary reproducibility audit remain outstanding. The Java and XML sources match the beta build inputs. The project now bundles the exact fonts and licence from the APK.

Project code is licensed under the [MIT licence](LICENSE). See [third-party notices](THIRD_PARTY_NOTICES.md) and [release notes](docs/RELEASE.md).

Orctastic Studios — Independent Software Division · Arte et Labore

# Technical guide — Beta 0.2.2

## Architecture

| Component | Responsibility |
| --- | --- |
| `ClockArt.java` | Renders the full split-flap artwork, bundled Roboto vector glyphs and cached weather graphics with Android Canvas. |
| `FlipWidget.java` | AppWidgetProvider; publishes one clock bitmap via RemoteViews and schedules weather separately. |
| `ClockUpdateService.java` | User-started service, minute-boundary redraw while interactive, relock/wake handling. |
| `SettingsActivity.java` | Theme, AM/PM placement, top offset, town search and widget placement. |
| `WeatherJob.java` | HTTPS requests through HttpURLConnection, weather-code mapping and local cache. |

Native Java; no third-party application libraries declared. Android Gradle Plugin 8.7.3, Gradle 8.9, Java 17, compile SDK 35, target SDK 34, minimum SDK 26. The project includes Roboto Regular and Bold and their upstream licence. The widget uses shared preferences across widget instances. Weather jobs target a 30-minute interval; Android may defer them. A widget redraw marks cached readings over two hours old as stale.

## Temperature and colours

Temperature.display reads unrounded Celsius from temperature_c and falls back to the original rounded temperature string. The widget converts locally before rounding each unit. Jamie Mode uses the device calendar and selects Fahrenheit from 1 May through 31 October inclusive. Changing units needs no network request.

The Custom skin saves separate opaque RGB values for panels and numerals. Six hexadecimal digits with an optional leading # and three sliders share a preview. Apply saves the change and refreshes widgets. Reset stages the default for that colour. ClockColors derives four gradient stops and chooses the AM/PM backing by luminance.

## Permissions

- `INTERNET`: weather and town search.
- `ACCESS_NETWORK_STATE`: network availability for weather jobs.
- `RECEIVE_BOOT_COMPLETED`: restores scheduling after restart for installed widgets.
- `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_SPECIAL_USE`: user-enabled fixed-font clock updates.

The app paints the complete clock, date and AM/PM before sending the image to the launcher. This avoids OEM launcher font substitution and clipping as seen on HONOR. **Start clock updates** enables an Android foreground service which posts a low-importance notification, updates near the minute boundary while the screen is interactive, and catches up after waking, setting the time or moving time zone. It does not hold a wake lock, request exact alarm access or poll weather. The service stops when disabled or when its last widget is removed. Android or manufacturer restrictions can still stop the service; reopen Settings to restart it.

Weather uses the separate network-constrained 30-minute job or **Refresh weather**. A best-effort framework refresh redraws stale data offline.

On Android 15, an explicit system **Force stop** disables the widget until the app opens again. This is [Android’s stopped-state behaviour](https://developer.android.com/about/versions/15/behavior-changes-all#stopped-state), not an ordinary swipe out of Recents.

## Releasing and verifying

Historical Beta 0.2 APK SHA-256 (not the 0.2.1 build):

```
735ec91909b853c0443d9da18c950fc1bde015ceaff1b43204f33d6bc02be5da
```

Verify the downloaded APK with `sha256sum Orctastic-Flip-Weather-Beta-0.2.apk` and `apksigner verify --verbose --print-certs Orctastic-Flip-Weather-Beta-0.2.apk`. The beta certificate SHA-256 fingerprint is `b6dc65e8749bce8faf15c6b88b41f4b79e8eb1d388e1bdd130eb9da155edbf3a`.

The original beta used AAPT2, javac, D8, zipalign and apksigner directly with JDK 17 and Android Build Tools 35.0.0. The Gradle project pins those build tools and packages the same font files and licence locally. Beta 0.2 uses Gradle :app:assembleRelease and apksigner with the original release key. The application ID remains studio.orctastic.flipweather and versionCode increases from 1 to 2. The Actions workflow and local Gradle command produce debug APKs with different signing keys. Switching certificates requires uninstalling first, which clears settings and removes widgets. Signing keys stay outside this repository.

For device testing, check both AM/PM positions, noon and midnight, resizing, lock and unlock, restart, town changes, and offline cache behaviour.

## Host checks

Run `gradle :app:testDebugUnitTest :app:lintDebug` with JDK 17. JUnit and Robolectric are test-only. API 35 native graphics tests write 24 widget samples to app/build/test-images. The suite covers seasonal boundaries across a leap year, conversion, legacy cache fallback, hex validation, RGB synchronisation, reset and saved preferences after activity recreation. These checks do not exercise installation or an actual launcher.

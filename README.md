# DEVKAZZU Standby

**Your phone. A smart display.**

A native Android ambient-display app built with Kotlin, Jetpack Compose and Material 3. It provides a dark, glanceable Standby experience inside a normal Android activity, with persistent settings, optional media-session controls, Photo Picker slideshows, battery status and configurable widgets.

> **Platform note:** Android does not allow an ordinary app to guarantee unrestricted, system-level Always-On Display behavior. Standby keeps the display awake only while its activity is visible and only when the user enables that option. Device policy, battery saver and OEM behavior can still turn it off.

## Features

- Fullscreen, AMOLED-friendly clock page with digital, minimal, flip, analog, world/time-zone, gradient, neon and large-type treatments.
- 12/24-hour formats, seconds/date visibility, system fonts, adjustable clock scale and five clock-color palettes.
- Swipeable Clock, Widgets, Photos and Music pages; configurable widget selection, order and size.
- Calendar date, battery/charging status, next system alarm, custom text, photo frame, weather and active media widgets.
- Photo slideshow using Android Photo Picker. URI access is local and images are never uploaded by this app.
- Media controls through Android `MediaSession` / `MediaController`. Android notification-listener access is opt-in and must be granted by the user in system settings.
- Optional OpenWeather current conditions. The user supplies the API key; the latest result is cached for offline display.
- Scheduled night palette, per-window brightness, keep-screen-on, orientation, immersive mode and periodic subtle burn-in layout shifts.
- DataStore-backed settings, skippable onboarding, in-app privacy policy and reset flow.
- No account, ads or analytics SDK.

## Project

- Package: `com.devkazzu.standby`
- Minimum SDK: Android 8.0 / API 26
- Compile/target SDK: API 36
- Language/UI: Kotlin, Jetpack Compose, Material 3
- Persistence: Preferences DataStore
- Architecture: domain settings model, repository/data sources, lifecycle-scoped settings ViewModel and Compose feature screens

## Build

Requirements: JDK 17, Android SDK Platform 36, Android Build Tools 36.0.0, and the Android SDK command-line tools.

```bash
./gradlew testDebugUnitTest lint
./gradlew assembleDebug assembleRelease bundleRelease
```

The debug APK is signed with the standard Android debug key and uses the requested application ID. `assembleRelease` and `bundleRelease` work without private credentials, but their outputs are **unsigned** by default. For a production release, create a private signing key and configure `DEVKAZZU_STORE_FILE`, `DEVKAZZU_STORE_PASSWORD`, `DEVKAZZU_KEY_ALIAS`, and `DEVKAZZU_KEY_PASSWORD` in your local environment (or the matching GitHub Actions secrets). Never commit a keystore or its passwords.

Install a debug APK on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### GitHub Actions

`.github/workflows/android.yml` runs unit tests and lint, builds debug/release APKs and an AAB, verifies the package ID, and uploads the outputs and reports as the `DEVKAZZU-STANDBY-v1.0-android` workflow artifact. The installable debug APK is staged as `DEVKAZZU-STANDBY-v1.0.apk`; the release APK/AAB are unsigned unless signing secrets are configured. Compose instrumentation tests are available through **Run workflow → Run Compose instrumentation tests**; this option is off by default because the hosted emulator in the initial verification runs did not boot before timeout.

To sign CI release outputs, add these repository secrets:

- `ANDROID_KEYSTORE_BASE64` — base64-encoded private `.jks`/`.keystore`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

When a workflow artifact exists, download it from the successful Actions run. No APK or AAB is checked into the repository.

## Optional setup

### Weather

In **Settings → Weather**, enter a city (or request approximate last-known location) and your own OpenWeather API key. The app does not contain a bundled key. Weather requests go directly from the device to OpenWeather over HTTPS. Current conditions, humidity and high/low temperatures are cached locally.

### Music

In **Settings → Advanced → Media controls**, open Android's notification access settings and enable DEVKAZZU Standby. This access is optional. The app then reads active media-session metadata and sends supported play, pause, previous, next and seek actions through the session. It does not bypass another app's security or read message notifications.

### Charging shortcut

Enable **Settings → General → Charging shortcut notification** and grant notification permission if Android asks. When a power-connected broadcast is received, Standby posts a tap-to-open notification; Android background-launch restrictions mean it does not force the app over another app.

## Permissions and privacy

Only `INTERNET`, optional `ACCESS_COARSE_LOCATION`, and runtime `POST_NOTIFICATIONS` (only for the charging shortcut) are declared. Photo selection uses Android Photo Picker and does not request broad media-library access. Media-session access is an explicit user-controlled special access in Android settings. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Known limitations

- A third-party app cannot guarantee OEM-level always-on display, prevent system screen-off policies, or write global brightness without special system access. Standby changes brightness only for its own window.
- Charging auto-start is a notification shortcut rather than a background activity launch, in line with Android restrictions.
- Weather requires the user's own API key and network access for refresh. Approximate location uses only an already available last-known location; it does not request continuous or background location.
- Music information is available only when a compatible media session is active and the user has enabled notification-listener access.
- The calendar widget shows the local date/month; it does not read private calendar events or request calendar permission.
- Release builds are unsigned until the developer configures their own private signing key.

## Repository documents

- [Privacy policy](PRIVACY_POLICY.md)
- [Test report](TEST_REPORT.md)
- [CI workflow](.github/workflows/android.yml)

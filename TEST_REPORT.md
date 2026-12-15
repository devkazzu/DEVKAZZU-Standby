# DEVKAZZU Standby — Test Report

**Report date:** December 14, 2026
**Branch:** `arena/eefa6541-devkazzu-standby`
**Version:** 1.0
**Successful CI run:** [49326313953](https://github.com/devkazzu/DEVKAZZU-Standby/actions/runs/49326313953) on commit `5d57319`

## Results

The sandbox itself has no JDK, Gradle installation, Android SDK, emulator or connected Android device, so no local build/test/install is claimed. GitHub-hosted CI provided a JDK and Android SDK. The latest CI run **completed successfully** (1 minute, with emulator tests intentionally skipped):

| Check | Result | Notes |
|---|---|---|
| `testDebugUnitTest` | **Passed** | Clock-format and night-window unit tests ran successfully. |
| `lint` | **Passed** | Android Lint completed without blocking errors. |
| `assembleDebug` | **Passed** | Debug APK built and staged. |
| `assembleRelease` | **Passed** | Release APK built; unsigned because no production signing secrets were configured. |
| `bundleRelease` | **Passed** | AAB built; unsigned because no production signing secrets were configured. |
| Package identity | **Passed** | `aapt` verified `com.devkazzu.standby` in the debug APK. |
| Artifact upload | **Passed** | APKs, AAB, unit-test/lint reports and Gradle build logs uploaded. Artifact size: 23,498,414 bytes. |
| Compose UI emulator smoke test | **Skipped in the successful run** | UI instrumentation is opt-in. An earlier API 30 attempt failed because the hosted emulator did not boot before its 900-second timeout; the test itself did not start and no UI-test pass is claimed. |
| Device installation / launch | **Not tested** | No emulator completed boot and no physical device is attached. |

The Android instrumentation test source remains in `app/src/androidTest`. Run **GitHub Actions → Run workflow → `run_ui_tests: true`** on a runner with a working Android emulator to execute it. The previous emulator failure is recorded rather than reported as a passing test.

## Automated coverage

### JVM unit tests (`app/src/test`)

- 12-hour and 24-hour clock formatting, seconds and AM/PM
- Date formatting
- Night windows crossing midnight and equal start/end behavior
- Night mode respecting the enabled preference

### Instrumentation smoke test (`app/src/androidTest`)

- First launch displays the skippable onboarding controls

## Artifacts and logs

- [Download the `DEVKAZZU-STANDBY-v1.0-android` artifact](https://github.com/devkazzu/DEVKAZZU-Standby/actions/runs/49326313953/artifacts/16774234216)
- [Open the successful CI run and build logs](https://github.com/devkazzu/DEVKAZZU-Standby/actions/runs/49326313953)

The artifact contains `DEVKAZZU-STANDBY-v1.0.apk` (debug-signed and installable), `DEVKAZZU-STANDBY-v1.0-release-unsigned.apk`, `DEVKAZZU-STANDBY-v1.0.aab` (unsigned), test/lint reports and Gradle logs. Retention is 30 days. A production-signed release requires developer-provided signing secrets.

## Manual/device QA still recommended

- Confirm behavior on API 26 and current Android devices, in portrait and landscape.
- Exercise notification-listener access with multiple media apps and confirm supported transport controls per session.
- Test persistent Photo Picker grants, slideshow crop/fit and revocation behavior on device.
- Configure a valid OpenWeather key and verify current conditions, offline cache and API-key failure states.
- Validate charging shortcut notifications after granting notification permission.
- Check brightness, screen-off policy and subtle burn-in movement on representative OEM devices.

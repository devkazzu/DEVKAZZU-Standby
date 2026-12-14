# DEVKAZZU Standby — Test Report

**Report date:** December 14, 2026
**Branch:** `arena/eefa6541-devkazzu-standby`
**Build:** version 1.0
**CI run:** [49319707142](https://github.com/devkazzu/DEVKAZZU-Standby/actions/runs/49319707142) on commit `4febdfc`

## Results

The sandbox itself has no JDK, Gradle installation, Android SDK, emulator or connected Android device, so no local build/test/install is claimed. GitHub-hosted CI did provide a JDK and SDK and produced the following results:

| Check | Result | Notes |
|---|---|---|
| `testDebugUnitTest` | **Passed** | Clock-format and night-window unit tests ran successfully. |
| `lint` | **Passed** | Android Lint completed with no blocking errors after resolving the API 26 theme issue. |
| `assembleDebug` | **Passed** | Debug APK built and staged. |
| `assembleRelease` | **Passed** | Release APK built; unsigned because no production signing secrets were configured. |
| `bundleRelease` | **Passed** | AAB built; unsigned because no production signing secrets were configured. |
| Package identity | **Passed** | `aapt` verified `com.devkazzu.standby` in the installable debug APK. |
| Artifact upload | **Passed** | APKs, AAB, unit-test/lint reports and Gradle build logs uploaded. Artifact size: 23,498,860 bytes. |
| Compose UI emulator smoke test | **Not run to completion** | API 30 hosted emulator failed to boot before the 900-second timeout. A prior API 35 attempt timed out as well. The instrumentation test source exists, but no UI-test pass is claimed. |
| Device installation / launch | **Not tested** | No emulator completed boot and no physical device is attached. |

The overall Actions run is marked **failed only at the emulator UI-test step**; the preceding unit tests, lint, package builds, package-ID check and artifact upload succeeded. Emulator UI tests are therefore opt-in for future manual workflow dispatches (`run_ui_tests: true`) instead of blocking regular builds.

## Automated coverage

### JVM unit tests (`app/src/test`)

- 12-hour and 24-hour clock formatting, seconds and AM/PM
- Date formatting
- Night windows crossing midnight and equal start/end behavior
- Night mode respecting the enabled preference

### Instrumentation smoke test (`app/src/androidTest`)

- First launch displays the skippable onboarding controls

## Artifacts and logs

- [Download the `DEVKAZZU-STANDBY-v1.0-android` artifact](https://github.com/devkazzu/DEVKAZZU-Standby/actions/runs/49319707142/artifacts/16771845536)
- [Open the CI run and build logs](https://github.com/devkazzu/DEVKAZZU-Standby/actions/runs/49319707142)

The artifact contains `DEVKAZZU-STANDBY-v1.0.apk` (debug-signed and installable), `DEVKAZZU-STANDBY-v1.0-release-unsigned.apk`, `DEVKAZZU-STANDBY-v1.0.aab` (unsigned), test/lint reports and the Gradle logs. Retention is 30 days. A production-signed release requires developer-provided signing secrets.

## Manual/device QA still recommended

- Confirm behavior on API 26 and current Android devices, in portrait and landscape.
- Exercise notification-listener access with multiple media apps and confirm supported transport controls per session.
- Test persistent Photo Picker grants, slideshow crop/fit and revocation behavior on device.
- Configure a valid OpenWeather key and verify current conditions, offline cache and API-key failure states.
- Validate the charging shortcut after granting notification permission.
- Check brightness, screen-off policy and subtle burn-in movement on representative OEM devices.

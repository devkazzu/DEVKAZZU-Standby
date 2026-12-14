# DEVKAZZU Standby — Test Report

**Report date:** December 14, 2026
**Source:** branch `arena/eefa6541-devkazzu-standby`
**Version:** 1.0

## Verification status

This sandbox does not contain a JDK, Gradle installation, Android SDK, emulator or connected Android device. Therefore **no Gradle build, APK verification, unit test, lint run, UI test, install or launch is claimed as passed locally**.

A GitHub Actions workflow is configured at `.github/workflows/android.yml`. It will run:

1. `testDebugUnitTest`
2. `lint`
3. `assembleDebug`, `assembleRelease` and `bundleRelease`
4. A Compose first-launch smoke test on an Android API 35 emulator
5. A package-ID check for `com.devkazzu.standby`
6. SHA-256 checksums and artifact upload

The authoritative results are the run logs and test reports attached to the workflow run. This document should be updated after CI runs; a configured workflow is not evidence that a test has passed.

## Automated test coverage in source

### JVM unit tests (`app/src/test`)

- 12-hour / 24-hour clock formatting, including seconds and meridiem
- Date formatting
- Night-mode windows crossing midnight and equal start/end behavior
- Respect for the night-mode enabled preference

### Instrumentation smoke test (`app/src/androidTest`)

- First launch eventually displays the skippable onboarding controls

## Manual/device QA still recommended

- Confirm behavior on API 26, current Android, portrait and landscape devices.
- Exercise real notification-listener access with multiple media apps and confirm transport-control support per session.
- Test photo URI persistence against the device's Photo Picker/provider and exercise slideshow crop/fit modes.
- Configure a valid OpenWeather key and verify response, offline cache and API-key failure states.
- Validate charging shortcut notifications after granting notification access.
- Test display brightness, screen-off policy and burn-in movement on representative OEM devices.

## Build artifacts

The CI workflow stages an installable debug APK named `DEVKAZZU-STANDBY-v1.0.apk`, an unsigned release APK unless signing secrets are configured, and an AAB. Download outputs only from a successful run; no artifact is included in this repository until the workflow has actually produced it.

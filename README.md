# Life Tracker for Android

A native Android app (Kotlin, Jetpack Compose) that does what `Life Tracker 7.xlsx` does. It runs entirely on the phone and has no internet permission.

- `LifeTracker-1.12.4.apk`: the current version, for Android 8.0 or newer. It installs over every earlier version and keeps the data.
- `LifeTracker-1.12.3.apk`, `LifeTracker-1.12.2.apk`, `LifeTracker-1.12.1.apk`, `LifeTracker-1.12.apk`, `LifeTracker-1.11.10.apk`, `LifeTracker-1.11.9.apk`, `LifeTracker-1.11.8.apk`, `LifeTracker-1.11.7.apk`, `LifeTracker-1.11.6.apk`, `LifeTracker-1.11.4.apk`, `LifeTracker-1.11.3.apk`, `LifeTracker-1.11.2.apk`, `LifeTracker-1.11.1.apk`, `LifeTracker-1.11.apk`, `LifeTracker-1.10.apk`, `LifeTracker-1.9.apk`, `LifeTracker-1.8.apk`, `LifeTracker-1.7.3.apk`, `LifeTracker-1.7.2.apk`, `LifeTracker-1.7.1.apk`, `LifeTracker-1.7.apk`, `LifeTracker-1.5.apk`, `LifeTracker-1.4.apk`, `LifeTracker-1.3.apk`, `LifeTracker-1.2.apk`, `LifeTracker-1.1.apk`, `LifeTracker-1.0.apk`: earlier versions.
- `ios/`: the iPhone app. `ios/README.md` says how to put it on a phone.
- `PLAN.md`: the build plan and where each workbook tab went.
- `tools/icons.mjs`: draws the 28 app icons and writes their launcher entries. Run it with Node after changing a design.
- `keystore/`: the signing key. Keep a copy. Without it, a new version can't install over the old one and the data on the phone would have to be moved with a backup. Don't share it.

## Build it again

Needs JDK 21, the Android SDK (platform 36) and Gradle 8.14.3.

    gradle :app:testDebugUnitTest :app:assembleRelease

The APK appears in `app/build/outputs/apk/release/`. Raise `versionCode` in `app/build.gradle.kts` before each new version.

© 2026 Iustinian Stefanescu. All rights reserved.

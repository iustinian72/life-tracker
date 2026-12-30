# For developers

[Back to the front page](../README.md)

## Build and test

You need JDK 21, the Android SDK (platform 36) and Gradle 8.14.3.

```sh
git clone https://github.com/iustinian72/life-tracker.git
cd life-tracker
gradle :app:testDebugUnitTest   # run the tests
gradle :app:assembleDebug       # build the app
```

Set `ANDROID_HOME` to your Android SDK folder first. The app appears in `app/build/outputs/apk/debug/`. A version you build has a different signature, so it can't install over the one from Releases.

GitHub runs the same two commands after every push. The tests cover scoring rules, budgets and bank statements, a full simulated year, the pace of achievements, the Versus exchange, recaps, both languages and backups.

## How the code is organised

- **The engine has no Android code.** It takes the logged data and a date, and returns everything the screens show. That makes it testable on any computer.
- **One immutable snapshot.** After each edit the engine calculates a new `Snap`, and every screen reads from it, so two pages can't disagree.
- **Simple storage.** Three SQLite tables (`days`, `tx`, `docs`) hold JSON, so new fields rarely need a database change.
- **Few dependencies.** Jetpack Compose, Material 3, Activity and Health Connect. No analytics, network or chart libraries: the charts are drawn in Compose.

| Path | Contents |
|---|---|
| [`app/.../engine/`](../app/src/main/java/com/lifetracker/app/engine) | All calculations. Start with `Engine.kt` (scores), `Laws.kt` and `Covariance.kt` (correlations), `Forecast.kt` and `Plan.kt` (money) |
| [`app/.../data/`](../app/src/main/java/com/lifetracker/app/data) | Storage, backup, Health Connect, screen time, notifications and Bluetooth |
| [`app/.../ui/`](../app/src/main/java/com/lifetracker/app/ui) | Screens, themes and animations |
| [`app/src/test/`](../app/src/test/java/com/lifetracker/app) | The unit tests |
| [`tools/`](../tools) | Scripts that draw the app icons and these pictures |
| [`PLAN.md`](../PLAN.md) | Design decisions and notes for each version |

**Built with:** Kotlin 2.2.21, Compose BOM 2025.10.01, Health Connect 1.1.0, Gradle 8.14.3. Minimum SDK 26, target SDK 36.

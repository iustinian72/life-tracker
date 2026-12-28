<img src="ios/App/LifeTracker/Assets.xcassets/PulseSpectrum.appiconset/icon.png" width="96" alt="Life Tracker icon">

# Life Tracker

A private Android app for logging your days: sleep, food, study, mood, screen time, habits and money. It scores each day from 0 to 100 and shows what your good days have in common.

**[Download the latest version](https://github.com/iustinian72/life-tracker/releases/latest)** for Android 8.0 or newer, in English and Romanian.

> **Logging opens on 1 January 2027.** Until then you can set your goals, pick a theme and look around with sample data.

<p>
<img src="docs/home.png" width="19%" alt="Home with the score map">
<img src="docs/log.png" width="19%" alt="Logging a workout">
<img src="docs/compare.png" width="19%" alt="Two months compared">
<img src="docs/achievements.png" width="19%" alt="Achievements">
<img src="docs/pico.png" width="19%" alt="The Pico edition">
</p>

The screenshots show made-up sample data.

## Install it

1. On your phone, open the [latest release](https://github.com/iustinian72/life-tracker/releases/latest) and tap the `.apk` file.
2. If Android asks, allow your browser to install apps.
3. Open the app and turn on automatic backup in Settings. Your data is only on your phone, so nobody else can restore it for you.

**Updating:** install the new version over the old one. Don't uninstall first, because that deletes your data.

## What it does

- **Four editions, same data:** Pico (one page), Lite (large text, no sliders), Core (the standard app) and Ace (every number). Switch whenever you like.
- **Seven categories:** health, nutrition, productivity, mood, screen time, habits and finances. Turn off the ones you don't need.
- **Insights:** trends, forecasts, alerts, and which habits go with your better days.
- **Journal:** notes with tags and search, and letters to yourself that open on a day you choose.
- **Over 100 sports,** each with its own history.
- **524 achievements,** some of them secret.
- **Versus:** compare stats with a friend in the same room, over Bluetooth, using a 6-digit code.
- **Recaps:** weekly, monthly and yearly, which you can share as pictures.
- **Look:** 7 one-colour themes and 12 seasonal ones in light and dark, 28 app icons and 15 kinds of widget.

It can also read steps, sleep and food from Health Connect, and screen time from Android, if you allow it.

## Privacy

There is no account, no ads and no tracking. The Android app doesn't have permission to use the internet. Data leaves your phone only when you share or export it, save a backup somewhere else, or accept a Versus battle.

## Other versions

- **iPhone:** version 1.0 is in [`ios/`](ios/README.md). It has fewer features than the Android app, and you need a Mac to build it. It hasn't been tested on an iPhone yet.
- **Windows:** just started in `desktop/`. There is nothing to install yet.

## Build it yourself

You need JDK 21, the Android SDK (platform 36) and Gradle 8.14.3.

```
gradle :app:testDebugUnitTest :app:assembleDebug
```

The app appears in `app/build/outputs/apk/debug/`. A version you build has a different signature, so it can't install over the one from Releases.

| Folder | What's in it |
|---|---|
| `app/` | The Android app. `engine/` holds all the calculations, `ui/` the screens |
| `ios/` | The iPhone app, made from the same code |
| `desktop/` | The Windows app, in progress |
| `tools/` | Draws the app icons |
| `PLAN.md` | Design notes and what changed in each version |

## Copyright

© 2026 Iustinian Stefanescu. All rights reserved. You're welcome to read the code and use the app. Please ask before copying or redistributing either.

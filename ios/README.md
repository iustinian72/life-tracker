# Life Tracker for iPhone, version 1.0

The same app as on Android: one engine, the same screens, both languages. What Apple does its own way (files, notifications, Face ID, Apple Health, Bluetooth, sharing) is in `shared/src/iosMain`.

## Put it on your iPhone (about 15 minutes, most of it waiting)

1. **Mac:** install Xcode from the App Store and open it once, so it finishes installing. Copy this whole `ios` folder to the Mac.
2. **Java:** install Java 17 or newer, for example the macOS installer from adoptium.net. (Android Studio brings its own; then skip this.)
3. **iPhone:** connect it with a cable and tap Trust. Once Xcode has seen the phone, Settings, Privacy & Security shows **Developer Mode** near the bottom: switch it on. The phone restarts.
4. Open `App/LifeTracker.xcodeproj` in Xcode. In Xcode, Settings, Accounts, add your Apple ID.
5. Click **LifeTracker** at the top of the left column, then **Signing & Capabilities**, and choose your name under **Team**. If Xcode says the identifier is taken, add a few letters to **Bundle Identifier**.
6. Pick your iPhone at the top and press the play button. The first build downloads a lot and takes several minutes.
7. The first time, the iPhone blocks the app: Settings, General, VPN & Device Management, your Apple ID, **Trust**.

With a free Apple ID the app stops opening after 7 days. Press play in Xcode again and it works for another 7. **Don't delete the app in between, or its data goes too.** Save a backup now and then (More, Backup).

## Different from Android

- Screen time: Apple gives it to no other app. Type it in, or import StayFree's CSV from Android.
- Widgets, quick settings and the timer's notification need Swift parts and come later.
- Notifications are planned two weeks ahead each time you open the app.

## For later changes

- Screens and engine are made from the Android files: change them there, then run `python port.py`. Don't edit files that start with "Made by ios/port.py".
- `gradlew :shared:desktopTest` opens the real screens on any computer, taps through them and saves pictures in `shared/build/shots`.
- `gradlew :shared:compileKotlinIosArm64` checks the iPhone code, also on Windows. Only the last step needs a Mac.

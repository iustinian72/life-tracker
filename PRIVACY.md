# Privacy policy of Life Tracker

Last changed: 30 December 2026, for version 2.2.3.

Life Tracker is a free personal project by Iustinian Stefanescu, reachable at hello@lifetracker.dev. It has no account, no ads, no analytics and no server. Whatever you log stays on your phone.

## What the app keeps, and where

Everything you type (sleep, food, mood, money, notes, habits, your own trackers and so on) is kept in the app's private storage on your phone. Android's cloud backup is switched off for it.

- **Backups** are files that you save where you choose. Without a password they are plain text, so anyone who has the file can read it. With a password they are encrypted (AES-256-GCM, key from PBKDF2). A forgotten password can't be recovered.
- **Automatic copies** stay inside the app's private storage. If you leave the switch on during setup, or turn it on later under *Backup*, one more copy goes to *Documents/Life Tracker* every day you use the app, so that it survives if you delete the app (Android 10 and newer). It is encrypted if you set a backup password. Without one, another app that you gave access to all your files could read it.
- **Phone time by app** is a separate file: for each day which apps were open, for how long and at what hours, and how often the phone was unlocked. It exists only if you allow usage access, stays on this phone, is never synced, and is in no backup. *Phone time* has a button that deletes it. Only the total of a day goes into your log.
- **Errors** are written to a small file in the same place: the time, the version and where in the code it happened. Nothing sends it.

## What leaves the phone

Nothing, unless you do it yourself:

- **Sharing or exporting** a picture, a file or a backup.
- **Google Drive, if you connect it.** Android's file window asks for the account and the place. From then on the app writes one backup file there, through Android, every day you use it. The app itself has no access to your Google account. Without a backup password, Google could read that file.
- **Your friend card, if you send it.** A text with your name, level, streaks and medals and, if you choose so, averages of the last 30 days. Whoever has the text can read it.
- **A computer you connect.** If you pair Life Tracker Studio on your own PC, both keep the same data over your home network, encrypted. This is what the internet permission is for.
- **Help and versions.** *Look for a new version*, *Report a problem* and *Life Tracker on Windows* open a GitHub page in your browser. The report is shown to you first and only goes there if you paste it. The page is public.
- **Versus.** When you and a friend both accept a battle, the phones swap averages, records and streaks over Bluetooth, encrypted, with a new code each time. Notes, purchases, weight, partner time, the addiction counter and your own trackers are never part of it.

## Permissions, all optional

| Permission | What it is for |
|---|---|
| Health Connect (steps, sleep, nutrition, hydration, and if you turn them on, workouts, weight and resting heart rate) | Fills in values so you type less. The app only reads. The values are never sent to anyone, sold, or used for ads |
| Usage access | Your phone time for the day |
| Notification access | Notices payments. Android then lets the app see every notification; it looks only for payments and keeps the sum, the shop and the app's name until you confirm or dismiss them |
| Notifications | One evening reminder at most, and one for each habit you gave a time |
| Bluetooth (location on Android 11 and older) | Finding a friend's phone for Versus, only while that page is open |
| Fingerprint or face | The app lock. Android checks it, the app only learns yes or no |
| Internet and network state | Only the connection to your own computer |

## Deleting your data

Settings, Reset the whole app, deletes everything the app keeps. So does uninstalling it. Files you saved elsewhere are yours to delete.

## Not medical advice

The app describes your own numbers. It doesn't diagnose anything and doesn't replace a professional.

## Questions

Write to hello@lifetracker.dev or [open an issue](https://github.com/iustinian72/life-tracker/issues). Issues are public, so please don't post personal data there.

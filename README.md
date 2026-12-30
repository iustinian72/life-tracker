<p align="center"><img src="docs/hero.png" alt="Life Tracker: See what your good days have in common"></p>

<p align="center"><b>A free Android app that turns your days into a score from 0 to 100<br>and finds what your good days have in common.</b></p>

<p align="center">
<a href="https://github.com/iustinian72/life-tracker/releases/latest"><img src="https://img.shields.io/badge/Download_for_Android-APK-0B8A4D?style=for-the-badge&logo=android&logoColor=white" alt="Download for Android" height="42"></a>
<a href="https://github.com/iustinian72/life-tracker-studio/releases/latest"><img src="https://img.shields.io/badge/Download_for_Windows-Studio-276DF9?style=for-the-badge" alt="Download for Windows" height="42"></a>
<a href="https://github.com/iustinian72/life-tracker-studio#linux"><img src="https://img.shields.io/badge/Get_it_for_Linux-Studio-B8860B?style=for-the-badge&logo=linux&logoColor=white" alt="Get it for Linux" height="42"></a>
</p>

<p align="center">
<img src="https://img.shields.io/github/v/release/iustinian72/life-tracker?label=version&color=555" alt="Latest version">
<img src="https://img.shields.io/badge/Android-8.0%2B-555" alt="Android 8.0 or newer">
<img src="https://img.shields.io/badge/languages-English%20%7C%20Rom%C3%A2n%C4%83-555" alt="English and Romanian">
</p>

<p align="center">
<a href="#install">Install</a> &nbsp;•&nbsp; <a href="#if-android-blocks-it">If Android blocks it</a> &nbsp;•&nbsp; <a href="#what-you-can-do-with-it">What it does</a> &nbsp;•&nbsp; <a href="#privacy">Privacy</a> &nbsp;•&nbsp; <a href="#help">Help</a>
</p>

Log your sleep, food, study, mood, screen time, habits and money in a minute or two. There are no ads, no subscription and no account, and your data stays on your phone.

> [!IMPORTANT]
> **Days count from 1 January 2027.** If you install it earlier, you can set goals, pick a theme and look around with sample data.

## Install

1. **Download.** On your phone, open the [latest release](https://github.com/iustinian72/life-tracker/releases/latest) and tap `LifeTracker-….apk`.
2. **Open it.** Android asks if your browser may install apps. Tap *Settings*, turn on *Allow from this source*, go back and tap *Install*.
3. **Turn on the copy.** In the app, go to *Settings, Backup*. Your days exist only on your phone, so nobody else can bring them back.

**Updating:** install the new version over the old one. Don't uninstall first, because that deletes your data. The app doesn't look for updates by itself; *Settings, Help and versions* has a button for it.

**Coming from another app?** *Bring your past* reads files from Daylio, Loop Habit Tracker, StayFree or a table of your own.

## If Android blocks it

Android is careful with every app that doesn't come from Google Play, and this one doesn't. A warning doesn't mean that something was found. Only continue if you downloaded the file from this page.

<details>
<summary><b>"Your phone isn't allowed to install unknown apps from this source"</b></summary>

Normal the first time. Tap *Settings* in that message, turn on *Allow from this source*, then go back and tap *Install*. You can turn it off again afterwards.
</details>

<details>
<summary><b>Play Protect hasn't seen this app before, or wants to scan it</b></summary>

Play Protect is Google's virus scanner, and it doesn't know small apps. Let it scan the app, then tap *Install*. If you only see a warning, *More details* shows *Install anyway*.
</details>

<details>
<summary><b>"App blocked to protect your device", with no way to continue</b></summary>

In some countries, Play Protect stops every app from a browser, messenger or file manager that is *able* to read notifications. Life Tracker is, because it can spot purchases in your bank's notifications. That feature is off until you turn it on, but the block doesn't look at that.

**Take the other file.** The [latest release](https://github.com/iustinian72/life-tracker/releases/latest) has a second one with `no-notifications` in its name. It's the same app without that feature, so there is nothing for this block to find. You can switch between the two later by installing one over the other, and your data stays.

I haven't been able to try it in a country with this block. If it doesn't work for you, please [tell me](https://github.com/iustinian72/life-tracker/issues/new/choose) and say which country you're in.
</details>

<details>
<summary><b>Android says the developer isn't verified</b></summary>

Google is introducing this check country by country. You need to allow it once, and it takes a day:

1. Turn on developer options: *Settings, About phone*, then tap *Build number* seven times.
2. Go to *Settings, System, Developer options* and turn on *Allow apps from unverified developers*.
3. Follow the steps and wait 24 hours. Then choose seven days or no time limit.
4. Open the file again and tap *Install anyway*.

If somebody on the phone or in a chat is pushing you to do this for some app, stop. That's how scams work. More from [Google](https://support.google.com/android/answer/17588095).
</details>

<details>
<summary><b>Samsung: Auto Blocker stops it</b></summary>

Newer Galaxy phones come with it switched on. Go to *Settings, Security and privacy, Auto Blocker*, turn it off, install the app and turn it on again. More from [Samsung](https://www.samsung.com/au/support/mobile-devices/protect-your-galaxy-device-with-the-new-auto-blocker-feature/).
</details>

<details>
<summary><b>It's installed, but a switch for screen time or bank notifications is grey</b></summary>

Android locks sensitive permissions for apps from outside the store. Open *Settings, Apps, Life Tracker*, tap the three dots at the top and choose *Allow restricted settings*. If you don't see it, tap the grey switch once and look again. Both features are optional. More from [Google](https://support.google.com/android/answer/12623953).
</details>

<details>
<summary><b>"App not installed"</b></summary>

Your phone needs Android 8.0 or newer. If you have a version that you built yourself, it has a different signature: save a backup, uninstall it and install this one.
</details>

**Want to be sure it's the right file?** GitHub shows a SHA-256 code next to every download. The names of menus can differ a little from phone to phone.

## What you can do with it

### Log a day in a few taps

Pick from the values you usually log, or write the day in one sentence: *"slept 7, 35 lunch, gym an hour, mood 7"*. Steps, sleep, workouts and screen time can come from your phone. Blank fields are fine.

<p align="center">
<img src="docs/shots/home.webp" width="30%" alt="Home with your week as lines, the next step, safe to spend and a card for every category">
&nbsp;&nbsp;
<img src="docs/shots/log.webp" width="30%" alt="Logging a day in a few taps, with values from your own last weeks">
</p>

### See what goes with your good days

Trends shows how things are going and what moves together. The app stays quiet until your own days are clear enough, which usually takes two or three months. It says "goes with", never "causes".

<p align="center">
<img src="docs/shots/trends.webp" width="30%" alt="Trends with the last 30 days and what goes with them">
&nbsp;&nbsp;
<img src="docs/shots/phone-time.webp" width="30%" alt="Phone time by kind of app">
</p>

### Test one change on yourself

Does no phone after 22:00 help you sleep? Chance picks the days, Home tells you each morning which kind of day it is, and at the end you open an envelope with the answer.

<p align="center">
<img src="docs/shots/try.webp" width="30%" alt="Try something: two weeks, one answer">
&nbsp;&nbsp;
<img src="docs/shots/lab.webp" width="30%" alt="The Experiment Lab with a running experiment">
</p>

### Know what you can still spend

Plan the month, see what's safe to spend today, and ask "Can I afford it?" before you buy. Subscriptions log themselves and warn you before a free trial ends. 36 currencies to choose from. The app never connects to your bank and can't move money.

<p align="center">
<img src="docs/shots/money.webp" width="30%" alt="Safe to spend today and the money ahead">
&nbsp;&nbsp;
<img src="docs/shots/plan.webp" width="30%" alt="Planning the month with sliders">
&nbsp;&nbsp;
<img src="docs/shots/bills.webp" width="30%" alt="Subscriptions and bills">
</p>

### Fly to the Moon

A Moonshot is one personal goal for a few weeks or months. Each of the 18 missions has a tree of 31 focuses, and you hold one at a time. A flight can fail, and then you see why.

<p align="center">
<img src="docs/shots/flight.webp" width="30%" alt="A flight with the focus of the day">
&nbsp;&nbsp;
<img src="docs/shots/tree.webp" width="30%" alt="The focus tree">
&nbsp;&nbsp;
<img src="docs/shots/stars.webp" width="30%" alt="The star map with every ending">
</p>

### Focus, and get reminded

Focus rounds with a bell, whose minutes count as study time. One reminder in the evening, only if you haven't logged, and one for each habit that needs it.

<p align="center">
<img src="docs/shots/focus.webp" width="30%" alt="Focus rounds with a timer">
&nbsp;&nbsp;
<img src="docs/shots/reminders.webp" width="30%" alt="Reminders with a test">
</p>

### Write it down

A journal with a book for every month, and letters to yourself that open on a day you choose.

<p align="center">
<img src="docs/shots/journal.webp" width="30%" alt="The Journal with a shelf of months">
&nbsp;&nbsp;
<img src="docs/shots/letters.webp" width="30%" alt="First lines for a letter to yourself">
</p>

### Make it yours

55 pixel characters, scenes for your profile and over 35 themes that follow the seasons, in light and dark.

<p align="center">
<img src="docs/shots/profile.webp" width="30%" alt="A profile with a pixel city behind it">
&nbsp;&nbsp;
<img src="docs/shots/cast.webp" width="30%" alt="Some of the 55 pixel characters">
</p>

<p align="center">
<img src="docs/shots/t-spring.webp" width="22%" alt="The Spring theme">
<img src="docs/shots/t-lagoon.webp" width="22%" alt="The Lagoon theme">
<img src="docs/shots/t-halloween.webp" width="22%" alt="The Halloween theme">
<img src="docs/shots/t-christmas.webp" width="22%" alt="The Christmas theme">
</p>

### Come back, alone or with a friend

Streaks wait while you're sick or away. There are 648 achievements, a Versus battle with a friend in the same room, and a Wrapped at the end of the year.

<p align="center">
<img src="docs/shots/streaks.webp" width="30%" alt="Streaks">
&nbsp;&nbsp;
<img src="docs/shots/versus.webp" width="30%" alt="A Versus battle, category by category">
&nbsp;&nbsp;
<img src="docs/shots/wrapped.webp" width="30%" alt="The yearly Wrapped">
</p>

### Meet Tsar and Jenica

A borzoi who quotes studies, and a cat who tells hard truths and sometimes turns into bread. They live on Home and can be hidden.

<p align="center"><img src="docs/pets.png" width="80%" alt="Tsar, a black and white borzoi, and Jenica, a white and orange cat, in several poses"></p>

**That's not all of it:** [every feature, in one list](docs/features.md).

## Pick how much you want to see

There are four editions with the same data. You can switch at any time, and nothing is deleted.

<table>
<tr>
<td width="25%" align="center" valign="top"><b>Pico</b><br><img src="docs/shots/pico.webp" width="100%" alt="The Pico edition"><br>One page, black on white</td>
<td width="25%" align="center" valign="top"><b>Lite</b><br><img src="docs/shots/lite.webp" width="100%" alt="The Lite edition"><br>The essentials, and results that say what to do</td>
<td width="25%" align="center" valign="top"><b>Core</b><br><img src="docs/shots/core.webp" width="100%" alt="The Core edition"><br>For most people: Trends, themes, widgets, one experiment, a two-week flight</td>
<td width="25%" align="center" valign="top"><b>Ace</b><br><img src="docs/shots/ace.webp" width="100%" alt="The Ace edition"><br>Everything, with the full lab and every mission</td>
</tr>
</table>

## On your PC too

[Life Tracker Studio](https://github.com/iustinian72/life-tracker-studio) shows the same days on a big screen and stays in step with your phone over your own Wi-Fi. It's free as well, for Windows and [for Linux](https://github.com/iustinian72/life-tracker-studio#linux).

<a href="https://github.com/iustinian72/life-tracker-studio"><img src="https://raw.githubusercontent.com/iustinian72/life-tracker-studio/main/docs/today.png" alt="Life Tracker Studio on Windows"></a>

## Privacy

- **Your data stays on your phone.** The app contacts only a computer that you connect yourself, encrypted, over your own Wi-Fi.
- **Nothing is collected:** no account, no ads, no analytics.
- **Reading notifications is off** until you turn it on. It only looks for payments, and you confirm each one.
- **You decide about copies.** Backups are files that you save where you like, with a password if you want.

Every permission and what it's for: [PRIVACY.md](PRIVACY.md).

> [!NOTE]
> Life Tracker is for self-reflection. It isn't a medical or psychological tool and can't diagnose anything. If tracking makes you feel worse, hide that category or take a break. If you're struggling, please talk to someone you trust or a professional.

## Help

**Something doesn't work?** *Settings, Help and versions, Report a problem* writes a text without anything you logged. Paste it into a [new issue](https://github.com/iustinian72/life-tracker/issues/new/choose).

**Not tested yet:** real phones. So far it was tested on virtual ones, with automatic tests and tens of thousands of random taps. If you try it on yours, I'd love to hear how it went.

**Want to know more?**

- [How it works](docs/how-it-works.md): the score, the statistics, their limits and the studies behind it
- [For developers](docs/developers.md): how the code is organised, and how to build it
- [Next to five bank apps](docs/money-compared.md)

## About

I'm a student, and this is a personal project. It began as a spreadsheet that outgrew itself. I decide what the app should be, and [Claude](https://claude.com/claude-code), an AI assistant by Anthropic, writes the code with me. This isn't an Anthropic product.

© 2026 Iustinian Stefanescu. The app is free to download and use, and the code is open to read. Please ask before you republish either ([LICENSE](LICENSE)).

<sub>All screenshots show made-up data. Ana and Mia aren't real people.</sub>

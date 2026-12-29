<p align="center"><img src="docs/hero.png" alt="Life Tracker: See what your good days have in common"></p>

<p align="center">
<a href="https://github.com/iustinian72/life-tracker/releases/latest"><img src="https://img.shields.io/github/v/release/iustinian72/life-tracker?label=download&color=0B8A4D" alt="Latest release"></a>
<img src="https://img.shields.io/badge/price-100%25%20free-276DF9" alt="100% free">
<img src="https://img.shields.io/badge/Android-8.0%2B-12883D" alt="Android 8.0 or newer">
<img src="https://img.shields.io/badge/Kotlin-2.2-8B4DF0" alt="Kotlin 2.2">
<img src="https://img.shields.io/badge/tests-255-D46E00" alt="255 tests">
<img src="https://img.shields.io/badge/network-your%20own%20computer%20only-CC1F42" alt="Network: your own computer only">
</p>

Life Tracker is an Android app for logging your days: sleep, food, study, mood, screen time, habits and money. It turns each day into a score from 0 to 100, then looks for patterns in your own data. Everything is calculated on your phone.

**It is 100% free:** no ads, no subscription and no account. It's a personal project by a student, made with [Claude](https://claude.com/claude-code).

> [!IMPORTANT]
> **Days count from 1 January 2027.** If you install it earlier, you can set goals, choose a theme and explore the app with sample data.

**On Windows too:** [Life Tracker Studio](https://github.com/iustinian72/life-tracker-studio) shows the same days on a big screen and keeps in step with your phone over your own Wi-Fi.

<a href="https://github.com/iustinian72/life-tracker-studio"><img src="https://raw.githubusercontent.com/iustinian72/life-tracker-studio/main/docs/today.png" alt="Life Tracker Studio on Windows: a year as a wheel of days and today's conclusion as a dot chart" width="720"></a>

## Contents

- [Try it on yourself](#try-it-on-yourself)
- [Install](#install)
- [Features](#features)
- [How it works](#how-it-works)
- [Architecture](#architecture)
- [Privacy](#privacy)
- [Build and test](#build-and-test)
- [Project status](#project-status)
- [About](#about)

## Try it on yourself

Anyone is welcome to use this app to understand themselves a little better. You don't need to be sporty, organised or good with numbers.

A simple way to start:

1. **Pick two or three categories** you're curious about and turn off the rest.
2. **Log for 30 days.** It takes a minute or two each evening. Blank fields are fine.
3. **Open Trends.** After two or three months the app can start to show what goes with your better days.
4. **Test one thing** in the Experiment Lab, or fly one Moonshot. Both are in Ace, the version with everything in it.

**Why it may help.** Across 138 experiments, people who were prompted to monitor their progress were more likely to reach their goals ([Harkin et al., 2016](https://doi.org/10.1037/bul0000025)). In a study of new habits, missing a single day made no real difference ([Lally et al., 2010](https://doi.org/10.1002/ejsp.674)). The app includes 36 studies in plain words, with their sources.

> [!NOTE]
> Life Tracker is for self-reflection. It isn't a medical or psychological tool, it can't diagnose anything, and it hasn't been tested in a study itself. If tracking makes you feel worse, hide that category or take a break. If you're struggling, please talk to someone you trust or a professional.

## Install

1. On your Android phone, open the [latest release](https://github.com/iustinian72/life-tracker/releases/latest) and tap the `.apk` file.
2. If Android asks, allow your browser to install apps.
3. Open the app and turn on automatic backup in Settings. Your data exists only on your phone, so nobody else can restore it.

Android may warn you, because the app doesn't come from Google Play. Each release lists the SHA-256 of its file, so you can check that it's the one from here.

**To update,** install the new version over the old one. Don't uninstall first, because that deletes your data. *Settings, Help and versions* has a button that opens the page with new versions. The app doesn't look by itself, because it never goes online.

**Something doesn't work?** *Settings, Help and versions, Report a problem* shows a text without anything you logged. Paste it into a [new issue](https://github.com/iustinian72/life-tracker/issues/new/choose).

## Features

### Log, look back and write

<img src="docs/daily.png" alt="Home with a line for every category, logging a day in a few taps, Trends with one line for the last 30 days, and the You page with the profile">

| | |
|---|---|
| **Categories** | Health, nutrition, productivity, mood, screen time, habits and finances. Each can be turned off |
| **A day in a few taps** | The round plus opens a line with a few stops: only what you usually log, with values from your own last weeks. Every field, saved meals, a timer and over 100 sports are one tab further |
| **One sentence** (Core, Ace) | "Slept 7, 35 lunch, gym an hour, mood 7", typed or said to your keyboard, in English or Romanian. You see what was understood before it is saved. No internet, no AI service |
| **Comebacks** | Returning after empty days counts, with how long you usually need |
| **First domino** (in Ace) | The habit that pulls the others along, tested against luck |
| **Your own trackers** | Coffee, headaches or anything else, as a count, a number, a rating, a time or yes/no. They never change your score, and the app looks for what goes with them |
| **One thing a day** | Pick it in the morning, tick it in the evening |
| **Trends** | One thing at a time: how it goes, what goes with it and what tomorrow looks like. History, links and forecasts are one tap deeper |
| **Ask your days** | "How is my mood on days with 7 hours of sleep or more?" Two averages, every day as a dot, and how likely it is to be luck |
| **Goal dates** | When you are likely to reach a goal, with a range that is meant to hold 8 times out of 10. No clear trend, no date |
| **Experiment Lab** (in Ace) | "Does no phone after 22:00 help my sleep?" Chance picks the days. You see beforehand what your plan can find, the answer waits in a sealed envelope, and at the end you watch chance try to do the same |
| **Finishing a day** | Slide to finish, and every category lights up a note higher, runs into your score and shows what was special about the day |
| **Profile and friends** | In the corner of every page. Over 130 pictures, frames, backgrounds, titles, three numbers of your choice, a shelf for medals, and eleven cards to share as a picture. Friends swap a short code in any messenger: no account, no messages |
| **Tsar and Jenica** | A borzoi and a cat who live on Home. They quote studies, tell hard truths, and can be thrown |
| **Colours of the season** | Over 25 themes in light and dark. They can follow the season and the holidays |
| **Lock in** | A black, sharp look, and a screen with nothing but the clock and your one thing |
| **Moonshot** (in Ace) | One personal focus, flown to the space station (2 to 3 weeks), the Moon (1 to 3 months) or Mars (4 to 6 months). 18 missions in four groups, each with its own tree of stages, ready-made objectives and three tiers that open one after the other. A flight can fail: only 85% on the last day is a landing, and a debrief shows why it fell short. With a log of every change and what came after, and its own journal |
| **Icarus** | The alerts: they say something before you fly too close to the sun |
| **Levels** | 24 tiers, a level for every category, three quests a week, and the formulas with your own numbers in them |
| **Journal** | Tags, search, mood by tag, and letters to yourself that open on a day you choose |
| **Search** | Finds pages, numbers, notes and purchases, with or without accents |
| **Sounds** | A small sound for water, money, timers, breathing and medals; soft, usual, loud or off |
| **Reminder** | At most one a day, and it can wait an hour |
| **Phone time** | What your screen time is made of: kinds of apps, single apps, hours of the day, unlocks. The list of apps never leaves the phone, not even in a backup |
| **From your phone** | Steps, sleep, food and water from Health Connect, and screen time from Android. All optional |

<img src="docs/moonshot.png" alt="Moonshot: choosing a mission in groups, the climb and what holds you back, the star map with three tiers for each mission, a debrief of a failed mission, and the warning before turning back">

<img src="docs/lab-phone.png" alt="The Experiment Lab with a running experiment, the days falling into place, the verdict It helps you, and phone time by kind of app and by hour">

### Plan your money

<img src="docs/money.png" alt="Safe to spend today, the plan for the month, subscriptions and bills, and the answer to Can I afford it">

| | |
|---|---|
| **On the 1st of the month** | Type your balances, look at your bills and plan the month. You see how much money went missing. Can be turned off |
| **Subscriptions and bills** | Log themselves on their day, with a warning before a free trial ends, price rises and the cost per use |
| **Budgets** | Every leu gets a job. Leftovers can carry over, and money can move between budgets |
| **Looking ahead** | Safe to spend today, "Can I afford it?" and your expected balance for the next five weeks |
| **Your bank** | Import a CSV statement, or let the app notice purchases from your bank's notifications. You confirm each one |
| **Also** | Savings pots, round-ups, a wish list with a waiting time, split bills and who owes whom |

The app doesn't connect to your bank account and can't move money. Bank notifications and statements were tested with made-up examples, not yet with real ones. How this compares with five bank apps: [docs/money-compared.md](docs/money-compared.md).

### Four editions, one set of data

<img src="docs/editions.png" alt="The Pico, Lite, Core and Ace editions">

| Edition | For | What you see |
|---|---|---|
| **Pico** | The bare minimum | One page with a few numbers |
| **Lite** | Calm and simple | A day in a few taps, large text, number boxes, no animations |
| **Core** | Most people | The standard app: one sentence for a day, sliders, themes, widgets, achievements, Trends |
| **Ace** | Curious people | Everything in Core, plus Moonshot, the Experiment Lab, your first domino, confidence intervals and p-values |

You can switch at any time. Nothing is deleted.

### Reasons to come back

<img src="docs/play.png" alt="Streaks, an achievement, a Versus battle and the yearly Wrapped">

- **Streaks that wait** while you are sick or away, and a quick catch-up after a few empty days.
- **621 achievements** in five rarities, many of them secret.
- **Versus:** compare stats with a friend in the same room, using a 6-digit code over Bluetooth. The code changes for every battle and everything between the phones is encrypted.
- **Recaps** of every week, month and year, which you can share as pictures.
- **16 home screen widgets, one with Tsar or Jenica** and 28 app icons.

### Tsar and Jenica

<img src="docs/pets.png" alt="Tsar, a black and white borzoi, and Jenica, a white and orange cat, in several poses, one of them as a loaf of bread">

Choose who keeps you company. **Tsar** is a borzoi with a very long nose who quotes studies. **Jenica** is a cat who tells you hard truths and sometimes turns into bread. They live on Home, sit in the corner of most pages with something that belongs there, and can be hidden.

### Themes

<img src="docs/themes.png" alt="Classic dark, Purple, Halloween, Christmas, Fall and Spring themes">

Classic, 7 one-colour and 12 seasonal themes, all in light and dark. The app is in English and Romanian.

## How it works

These are the default settings. Goals, weights and most limits can be changed in the app.

### From a day to a score

1. **Each value is scored from 0 to 100** against the goal you had on that day. Steps, for example, score `min(100, 100 × steps / goal)`. Calories and macros score 100 within 5% of the target and fall to 0 at 50% off.
2. **Each category is a weighted average** of its values. At least half of the category's weight has to be logged, otherwise it stays blank instead of guessing.
3. **The Life Score** combines the categories and gives the weakest one extra influence, so one strong area can't hide a neglected one:

$$\text{Life Score} = 0.8 \cdot \frac{\sum_c w_c\, s_c}{\sum_c w_c} + 0.2 \cdot \min_c s_c$$

Here $s_c$ is the score of a category and $w_c$ its weight. A blank value is skipped, and a 0 counts as a real zero. A new goal applies from its own date, so earlier days keep the goal they had.

People who start in Lite or Pico get a simpler rule: whatever they log counts, even if it's less than half.

### Finding patterns

| Step | Method |
|---|---|
| Remove the weekly rhythm | Subtract the average for that weekday, so "Saturdays are different" isn't mistaken for a pattern |
| Remove the seasons | From 90 days on, compare every value with the three weeks before and after it. Steps and mood both rise in spring, and without this step 200 of 200 simulated people were shown a link that only came from the calendar |
| Measure the link | Pearson correlation, for the same day and for the next day |
| Count independent days | Neighbouring days resemble each other, so $T$ days are worth $T_e = T \cdot \frac{1-ab}{1+ab}$, where $a$ and $b$ are the day-to-day correlations of the two values |
| Filter out chance | $z = \sqrt{T_e - 9} \cdot \mathrm{artanh}(r)$ gives a p-value, and the Benjamini-Hochberg rule at 5% decides, given how many links were checked |
| Call it a "personal law" | It passes the filter, from at least 30 days, and \|r\| ≥ 0.30 |
| Show the uncertainty (Ace) | 95% confidence interval by Fisher transformation, and a two-sided p-value |

Most people see no personal law in the first two months. That's on purpose: the app stays quiet instead of guessing.

- **Habit groups** (Core and Ace) are habits joined by positive links that pass the same filter, from 60 days.
- **Behind the ups and downs** splits the Life Score $L$ into one part per category and one for the weakest category. The share of a part $A$ is $\mathrm{Cov}(A, L) / \mathrm{Var}(L)$, and the shares add up to 100%.

In simulations, 0.7 to 4.3% of people with unrelated habits were shown a false pair. The method follows a proposal by Andrei Pana, who also reviewed version 1.15 and suggested many of the safety fixes in 1.16.

**Limits:** a correlation isn't a cause, so the app says "goes with" and never "causes". About 1 in 20 links shown can still be chance. The numbers above come from simulated people, not real ones.

## How a Moonshot counts

**Altitude = 50% engines + 30% stages + 20% good burns.**

- **Engines** are the numbers you chose. Each counts how far it came from your usual value before the start (30 days) to your target, measured over the last ten days.
- **Stages** are ideas you held on enough days. The app works out how many a perfect pilot could finish in the time you chose, and never asks for more.
- **A good burn** is a day on which at least half of your engines reached their line. The line starts where you were and moves to the target over the first two thirds, so it never asks for everything at once.

| | Stages | Targets | A missed day | A good burn needs | Moon, 45 days |
|---|---|---|---|---|---|
| **Tier I** | 5 to 21 days | your best fifth | costs time | half of the engines | 570 points |
| **Tier II** | a quarter longer, one more | your best tenth | two in a row start the stage over | three out of five | 1,440 points |
| **Tier III** | half as long again, two more | your best twentieth | a single one starts it over | three out of four | 3,100 points |

Your rocket starts bare and gains a visible part with every stage, 16 mission patches mark what you reached, a flight report sums up every week, and you can refit names, targets and the length on the way. You can add stages of your own.

40% is an orbit around the Earth, 65% one around the Moon, and 85% lands on it. **Only a landing is a success** and opens the next tier. Between 65% and 85% you get a third of the points, below that the mission has failed, and turning back early brings none. The debrief lists what cost most height, taken from your own days. For every change you write down, the app compares the ten days before with the days since. That shows what came after, not what caused it. To find out what causes something, use the laboratory.

### Testing one change

The Experiment Lab splits the days into pairs and lets chance decide which half of each pair is "on". Good weeks and weekends can't lean on one side. Results stay hidden until the end. Then the app replays the experiment: it picks the days again, 4,000 times, and counts how often chance alone makes a difference at least as large ($p \le 0.05$). This is a randomisation test for a single person. Before the start, the same is done with your past days, which shows how large a change the plan would find 8 times out of 10.

Repeating an experiment until it works would always work in the end, so all tries at the same question are also weighed together. In simulations, 2.3 to 7% of experiments without any effect still "found" one, around the 5% the test allows. Plans that promised to find a change 8 times out of 10 found it in 78% of cases.

### When a goal will be reached

| Goal | Method |
|---|---|
| Something you drift towards: weight, average steps, sleep, screen time | A trend line over 60 days that trusts recent days more. Its uncertainty, widened because a pace changes by itself, gives the range of dates |
| Something you add up: kilometres this month, a savings pot | 1,000 possible futures, put together from stretches of your own past |

A goal you drift towards gets a date only when the direction is at least 90% certain. In simulations the range held in 76 to 100% of cases, depending on how much the pace itself kept changing.

### Forecasting tomorrow

Four models compete on your last 60 days, and the one with the smallest error (RMSE) makes the forecast:

| Model | Idea |
|---|---|
| Weekday baseline | The average of recent days with the same weekday |
| Trend line | Least squares over the last 28 days |
| Smoothing | Holt's method with a damped trend |
| Regression | Yesterday's value plus sleep or screen time |

Forecasts are shown with an 80% range and a confidence level. The range is measured for each of the next seven days separately, so it grows with the distance, and it gets wider by itself when fewer than 8 in 10 real values landed inside. The app shows how often it was right.

## Architecture

```mermaid
flowchart LR
    subgraph Input["What goes in"]
        L["Log page and widgets"]
        H["Health Connect"]
        U["Android screen time"]
        N["Bank statements and notifications"]
    end
    subgraph Storage["data/"]
        S[("SQLite on the phone")]
        B["Backup file, JSON"]
    end
    subgraph Core["engine/ pure Kotlin"]
        E["Scores and streaks"]
        I["Correlations"]
        F["Forecasts"]
        A["Alerts and achievements"]
    end
    UI["ui/ Jetpack Compose"]
    L --> S
    H --> S
    U --> S
    N --> S
    S <--> B
    S --> E
    E --> I
    E --> F
    E --> A
    I --> UI
    F --> UI
    A --> UI
    E --> UI
```

- **The engine has no Android code.** It takes the logged data and a date, and returns everything the screens show. That makes it testable on any computer.
- **One immutable snapshot.** After each edit the engine calculates a new `Snap`, and every screen reads from it, so two pages can't disagree.
- **Simple storage.** Three SQLite tables (`days`, `tx`, `docs`) hold JSON, so new fields rarely need a database change.
- **Few dependencies.** Jetpack Compose, Material 3, Activity and Health Connect. No analytics, network or chart libraries: the charts are drawn in Compose.

| Path | Contents |
|---|---|
| [`app/.../engine/`](app/src/main/java/com/lifetracker/app/engine) | All calculations. Start with `Engine.kt` (scores), `Laws.kt` and `Covariance.kt` (correlations), `Forecast.kt` and `Plan.kt` (money) |
| [`app/.../data/`](app/src/main/java/com/lifetracker/app/data) | Storage, backup, Health Connect, screen time, notifications and Bluetooth |
| [`app/.../ui/`](app/src/main/java/com/lifetracker/app/ui) | Screens, themes and animations |
| [`app/src/test/`](app/src/test/java/com/lifetracker/app) | 201 unit tests |
| [`tools/`](tools) | Scripts that draw the app icons and these pictures |
| [`PLAN.md`](PLAN.md) | Design decisions and notes for each version |

**Built with:** Kotlin 2.2.21, Compose BOM 2025.10.01, Health Connect 1.1.0, Gradle 8.14.3. Minimum SDK 26, target SDK 36.

## Privacy

- **The Android app contacts one thing only: a computer you connect yourself.** Since 1.13 it can share its data with Life Tracker Studio on your PC, encrypted, over the home Wi-Fi. Android asks for the internet permission even for that. Without a connected computer the app contacts nothing. The code is in [`data/Computer.kt`](app/src/main/java/com/lifetracker/app/data/Computer.kt) and [`sync/`](app/src/main/java/com/lifetracker/app/sync).
- **Reading notifications is off** until you turn it on and allow it in Android's settings. Android then lets the app see every notification. It looks only for payments, keeps the sum, the shop and the app's name on the phone, and adds nothing to your log until you say yes. The code is in [`data/Catch.kt`](app/src/main/java/com/lifetracker/app/data/Catch.kt).
- **Android's cloud backup is switched off** for the app. Backups are files that you save where you choose. If you connect Google Drive, Android's own file service puts a copy into your account. The app never sees that account or its password.
- **Friends work without a server.** Your card is a short text you send yourself. It never holds notes, purchases, weight or habit names.
- **Data leaves the app only when you do it:** by sharing or exporting, saving a backup elsewhere, or accepting a Versus battle.
- **Versus never sends** notes, purchases, weight, partner time, the addiction counter or your own trackers.
- **Backups can have a password.** Without one they are plain text.
- **App lock** with fingerprint or PIN is available.
- **Errors** are noted in one small file on the phone. Nothing sends it; you can read it and decide.

The whole policy, with every permission: [PRIVACY.md](PRIVACY.md).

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

## Project status

| Platform | Version | Status |
|---|---|---|
| **Android** | 2.1 | Ready to use. Tested on virtual phones, also with 60,000 random inputs, sudden kills, wrong clocks, huge letters and other languages. Not yet systematically on real phones |
| **Windows** | [Life Tracker Studio 5.1](https://github.com/iustinian72/life-tracker-studio) | Ready to use. Syncs with Android 2.1 over your own Wi-Fi. Tested with this app in an emulator, not yet with real phones |

Found a bug or have an idea? [Open an issue](https://github.com/iustinian72/life-tracker/issues). Please don't post personal data from your logs. Reports from real phones are especially useful.

## About

I'm a student, and this is a personal project. It began as a spreadsheet that outgrew itself. I decide what the app should be, and [Claude](https://claude.com/claude-code), an AI assistant by Anthropic, writes the code with me. This isn't an Anthropic product.

If the idea speaks to you, use the app, read how it works, or build a tracker of your own.

© 2026 Iustinian Stefanescu. All rights reserved. The app is free to download and use. Please ask before republishing the app or reusing its code ([LICENSE](LICENSE)).

<sub>All screenshots show made-up data. Ana and Mia aren't real people.</sub>

# Life Tracker for Android: build plan

Source: `Life Tracker document 7.docx` (design) and `Life Tracker 7.xlsx` (22 tabs, about 453,000 formulas, 112 charts).
Goal: everything the workbook does, as a native Android app that runs entirely on the phone.

## 1. Ground rules

| Decision | Choice | Why |
|---|---|---|
| Platform | Native Android, Kotlin + Jetpack Compose, Android 8.0 or newer | Smooth gestures, one APK, no server |
| Data | SQLite database on the phone | Survives restarts; one edit writes one row |
| Network | No internet permission at all | Same privacy promise as the workbook |
| Calculations | One pure Kotlin engine that ports the workbook's formulas | Testable, and can be compared with Excel cell by cell |
| Moving phones | Backup file (JSON) and CSV export, saved wherever you choose | You own the data |
| Formats | English, DD/MM/YYYY, 24-hour, kg, km, ml, kcal, lei, weeks start Monday | Section 15.1 of the document |

## 2. Look and feel (inspired by Transit)

- **Category = transit line.** Each category owns a solid colour and a round "line bullet" icon used everywhere.
- **Home = map on top, lines below.** The header draws the last days of your category scores as a transit map. Below it, full-width coloured rows show a big name on the left and a big number on the right.
- **Swipe a row** to change what it shows: today, 7 days, 30 days, tomorrow's forecast. This is how Transit switches direction.
- **Very rounded:** 28 to 32 dp cards, pill buttons, floating pill navigation bar.
- **Big "+" button** in the middle of the bar, always one tap from logging.
- Category colours mark surfaces; the red-to-blue progress scale marks results only, always with an arrow or label for colour-blind readers.
- Light and dark theme.

## 3. Navigation

| Bottom bar | Holds |
|---|---|
| Home | Dashboard |
| Categories | Seven swipeable tabs: Health, Nutrition, Productivity, Mood, Screen, Habits, Finances |
| + | Log the day, tick habits, add a purchase |
| Insights | Alerts, Trends, Laws, Forecasts, Charts, Records |
| More | Goals, Events and experiments, Lists, Guide, Backup, Settings |

## 4. Where every workbook tab goes

| Workbook tab | In the app |
|---|---|
| Start here | Welcome setup and the first page of the Guide |
| Dashboard | Home |
| Daily Log | Log screen: one card per category, any past day |
| Habits | Habits tab and the Log screen |
| Finances | Finances tab: Money Log, budgets, pots, wallet, net worth, subscriptions |
| Money Dashboard | Finances tab: overview, laws, charts |
| Health, Nutrition, Productivity, Mood, Screen | One tab each |
| Trends | Insights > Trends |
| Charts | Insights > Charts and each category tab |
| Goals | More > Goals |
| Correlations | Insights > Laws |
| Events | More > Events |
| Alerts | Insights > Alerts, the most important one on Home with a count of the rest |
| Forecasts | Insights > Forecasts, summary on Home |
| Guide | More > Guide |
| Lists | More > Lists; new types are also remembered when typed |
| Engine, Forecast engine | The Kotlin engine (no screen) |

## 5. Build steps

### Step 1. Data layer
1. Records: day, transaction, event, goal change, budget change, pot, subscription, balance snapshot, habit name change, lists, weights, thresholds.
2. Carry-over rules: calorie and macro targets, habit names and budgets apply from the day they change until the next change.
3. SQLite store, backup, restore, CSV export.

### Step 2. Scoring engine
1. Day flags: logged, event day, counts in stats.
2. Goal in force on each date.
3. All metric scores: sleep (duration 60%, timing 25%, consistency 15%), workout and rest-day rule (step goal hit, at most 4 a week), steps, exercise, monthly run pace, weight, macros, water, study, focus, ratings, partner time, counter, screen, habits, four finance metrics.
4. Category score needs half its weight logged. Life Score = 80% weighted average + 20% lowest category.
5. Streaks (17), sleep debt, data checker, macro check, run speed and pace from any two values.

### Step 3. Analysis engine
1. Trends: 7, 30 day and all-time averages, best, day/week/month pulse, momentum, consistency, weekday profile, weekly/monthly/yearly tables, bounce-back time.
2. Laws: same-day and next-day correlations with weekday adjustment, correlation grid, habit laws, anchor habits, habit pairs, 8 sweet spots, 144 two-factor combinations, best-day recipe and warning signs, workout-type comparison, mood stability and what steadies it.
3. Forecasts: weekday baseline, trend line, Holt smoothing, next-day regression, analog days, 60-day backtest, 80% ranges, confidence, risk radar, 7-day outlook, month and year end, accuracy tracker.
4. Money: safe to spend, work-days price, joy per 100 lei, regret, impulse radar, 22 money laws, 6 purchase laws, 8 records, pot dates, budget runway, untracked money.
5. Alerts: all 24 rules in three levels with editable thresholds.
6. Events: before/during/after, bounce-back, usual effect per type, experiments with a verdict.

### Step 4. Design system
Colours, type, cards, pills, line bullets, progress bars, number pads, time and duration pickers, rating sliders, charts (bar, line, stacked, donut, radar, sleep window, heatmap, Year in Pixels, calendar).

### Step 5. Screens
1. Log (input first, because everything depends on it)
2. Home
3. Five metric categories
4. Habits
5. Finances
6. Insights
7. Goals, Events, Lists, Guide, Settings, Backup
8. First-run setup

### Step 6. Phone extras
Optional evening reminder, app icon, separate demo mode with sample data that never touches real data.

### Step 7. Checks
1. Unit tests for scoring rules, using the worked examples in the document.
2. Compare the engine with the workbook on the same sample data.
3. Run every screen on an emulated phone, empty and with 200 days of data.
4. Signed release APK, installed and restarted to confirm data survives.

## 6. Rules kept from the workbook

- Blank is skipped, 0 means zero.
- Sleep belongs to the day you wake up.
- A new goal applies from its date; past days keep the old goal.
- Nothing is called a law before 30 days; provisional until day 44.
- Wording is always "goes with", never "causes".
- No streak freezes.
- Excluded on purpose, as in the document: wishlist cooldown, future-value lens, cost per use, levels and XP.

## 7. Not in this version

The 12 "version 2" ideas in section 14.2 of the document (CUSUM shift detector, social jetlag, habit strength index and so on). They are not in the workbook either, and the engine is laid out so each can be added on its own.

## 8. Version 1.1

- **Colour.** Seven stronger category colours that all carry white text. Finances moved from mustard to teal, because white text is not readable on mustard. Pale surfaces carry a deep version of their own colour. The document's scale (red, orange, yellow, light green, green, blue) now colours every value that has a goal, with a matching arrow, check or star.
- **Good and bad.** Laws, trends and changes are green when they help and red when they hurt, based on whether higher or lower is better for that stat.
- **Symbols.** One icon for every stat, habit, expense category, setting, alert and streak, picked from its name.
- **Insights, Everything.** One switch per category opens every workbook insight about it: averages and records, trends, weekdays, goals and streaks, weekly, monthly and yearly history, laws, forecasts with accuracy, top 10 and charts. Chips choose which kinds show.
- **Categories on or off** in Settings. A hidden category keeps its data and leaves the screens, alerts and Life Score.
- **Alerts.** "All good" in green when a rule is quiet, grouped into act now, watch and good news.
- **Clear a day** with or without its purchases, with undo. **Reset the whole app** behind two confirmations.
- **Motion.** Trains on the score map, rolling numbers, filling rings and water, growing bars, page transitions, confetti for a full day or all habits. Settings has a calm mode.
- **Everyday extras.** Quick add on Home, by holding the plus button and from the app icon; undo; yesterday's and usual values as one-tap suggestions; copy yesterday; day completion; search in the Money Log; journal; the week as cards; backup reminder.

## 9. Version 1.2

- **Simple first.** Home, every category and Insights open on "In short": a few plain conclusions built from the same engine (`engine/Briefs.kt`). Detail sits in the other tabs or in an "Advanced" drawer that remembers if it was open.
- **Setup.** First start: categories, goals with sliders, habits, start date, or restore a backup. Settings uses the same category tiles.
- **Sliders.** One slider for the log, goals, weights and the reminder (`Slide`, `SlideRow`, `NightSlide` in `ui/Fun.kt`). Tapping the value still opens the number pad.
- **Today.** "Biggest wins left today" and "What if?" recalculate the real Life Score.
- **Studies.** 36 published studies, one a day on Home, with source and limits (`engine/Studies.kt`).
- **Completion effects.** Small banner for a goal, full screen for all habits, a complete day and logging streaks.
- **Backup.** Automatic daily file in a chosen folder (newest seven), copies inside the app (newest eight, one before each update and restore), send to yourself, and warnings when the data has no recent backup.
- **Announced as coming soon:** Romanian, and Google Drive backup with an email account. Drive needs internet access and a Google sign-in, which the app does not have today.

## 10. Version 1.3

- **Tour.** Five cards to play with on the first open, with Skip always visible. It can be replayed from Settings (`ui/TourUi.kt`).
- **Name.** Asked in the setup, changed in Settings, saved in the backup. It appears in greetings, some headlines, rewards, notifications and Wrapped (`called` in `engine/Briefs.kt`).
- **Locked until 1 January 2027.** Until then the app shows a countdown, a guess for each category, goals, habits, studies, backup, settings and a preview with sample data. Logging opens at midnight (`LOCK` in `engine/Sleep.kt`).
- **Notifications.** One a day at most, chosen in this order: Wrapped, monthly recap, weekly recap, evening reminder. No reminder after a logged day, and fewer when the app is left alone (`engine/Notes.kt`).
- **Recaps.** Weeks, months and years as full-screen cards (`engine/Recap.kt`, `ui/WrapUi.kt`). A year needs 10 logged days, a month 5, a week 3.
- **Wrapped.** Up to 18 cards with guesses before the reveal, one picture to share without money or notes. On Home from 1 to 15 January, first in January 2028. Always under More, Recaps.
- **Steps and sleep from the phone.** Read from Health Connect after permission, for up to 28 days back. A value typed by hand always wins, and imported values alone don't count as a logged day (`data/Phone.kt`).
- **More to slide.** One-finger log and Rewind on Home, drag along the score map, slide to finish a day, amounts and budgets.

## 11. Version 1.4

- **Barebones start.** Two setup questions (name, categories), no tour, no sample data on the way in. Home shows the score, Log today and the categories. The intro and sample data moved to Settings, Advanced. An update from 1.3 also starts this way, with all data kept.
- **Curiosity Program.** Replaces Insights in the bottom bar. 14 instruments in four phases, each with a question, a method, the data it needs and a first reading. All are off at first; switching one on adds its card to Home or its page to the Program (`engine/Program.kt`, `ui/ProgramUi.kt`). Home ends with one open question a day. The tone is that of a lab sheet: measurements, samples and limits, no praise.
- **Exact entry.** Run time and pace to the second, distance to 10 m; two of the three give the third (`engine/Track.kt`, `ui/Exact.kt`). Weight and workout time use minus and plus, macros use the number pad. Sliders stay for what people estimate.
- **Addiction counter.** Off by default, switched on in Settings. While off it leaves every screen, score, law and alert. Values are kept.
- **Sensors.** Food from MyNetDiary (and water) through Health Connect. Phone time from Android's usage log, with apps that can be left out. StayFree has no way to share data directly, so its CSV export can be imported for older days (`data/Phone.kt`, `data/Usage.kt`, `ui/SensorUi.kt`). Still no internet permission.
- **App icon.** 7 designs in 4 colourings, chosen in Settings. The main activity is now `AppActivity`; the launcher entry `.MainActivity` keeps its name so icons already on a home screen survive the update.

## 12. Version 1.5

- **The 1.3 design is back:** tour, setup, lock screen, full Home and Insights. The barebones Home and the instrument switches of 1.4 are gone; the questions and readings live on as the last Insights tab, Curiosity. Kept from 1.4: exact runs, addiction counter switch, sensors, icons, copyright.
- **Sliders:** moving the finger away while dragging gives fine steps; passing the goal sparks and vibrates (`Slide` in `ui/Fun.kt`).
- **New:** hold a category on Home to log it, timer (`ui/Timer.kt`), one-minute breathing, challenge of the day, On this day, search in More, Edit Home, home screen widget (`Widget.kt`), accent colours and pure black (`LookScreen`), snow and a ten-second countdown before 1 January, three kinds of confetti.
- **Speed:** slow scenery redraws about 20 times a second (`loop` in `ui/Motion.kt`), animation clocks are read only while drawing, one shared `Ctx` per calculation, startup profile (`baseline-prof.txt`). Measured on the test emulator, idle Home needs about a third of the drawing time of 1.3.

## 13. Version 1.7 (1.6 was folded into it)

- **Themes** (`ui/Schemes.kt`): Classic, seven one-colour themes and six special ones, each light and dark, with drawn scenery behind Home. "Follow the seasons" switches by date (`engine/Seasons.kt`, Orthodox Easter). Category colours are read through `Cat.c`, so a theme can change them.
- **Streaks** (`ui/StreakUi.kt`): flame levels, milestones, 12-week calendar, longest runs, every goal and habit streak with its history.
- **Versus** (`engine/Versus.kt`, `engine/Link.kt`, `data/Nfc.kt`, `ui/VersusUi.kt`): two phones take turns as NFC reader and card (Android Beam no longer exists). Only name, version and account code cross before both accept. Same version needed. People are known by account code; meeting again updates them. Notes, purchases, weight, partner time and the addiction counter are never sent. A card file works without NFC.
- **Achievements** (`engine/Feats.kt`, `ui/FeatUi.kt`): 250 in five rarities, secrets included. Two a day and two to four a week at most; the rest wait wrapped. `FeatTest` plays through 400 days to keep the pace steady. Can be switched off in the setup and in Settings.
- **Widgets** (`Widgets.kt`): 15 kinds, drawn as pictures by the app in the current theme, sizes adapt. Buttons change the day without opening the app. Quick settings tiles in `Tiles.kt`.
- **Romanian** (`engine/Lang.kt`, `assets/ro.json`): English stays in the code; the dictionary maps it, gaps `{0}` included. New texts need an entry in `ro.json`; `LangTest` lists what is missing.
- **Odd conditions**: rotation and split screen keep the page, short windows get a slim bar, wide ones a centred column, large text fits, slow phones start with lighter effects.

## 14. Version 1.8

- **Recap pictures** (`engine/Shots.kt`, `ui/ShareUi.kt`, `data/Share.kt`): a share button on every card of a week, month or year opens a page with up to nine pictures (summary, day map, character, streak, steps, sleep, study, water, habit). 9:16 for stories or 4:5 for posts, 1080 pixels wide, six colours, name and habit can be left off. Preview and file are the same drawing.
- **Where they go.** Installed apps such as Instagram and WhatsApp directly, the gallery (Android 10 or newer), or Android's own list. Instagram's documented Stories link needs a registered Facebook app ID, so its Story entry is looked up on the phone instead, with its normal share page as the fallback.
- **Never on a picture:** money, notes, weight, partner time and the addiction counter. `ShareTest` checks this. Sample data is labelled.

## 15. Version 1.9

- **Introduction** (`ui/Intro.kt`) replaces the old tour and setup: language, "Are you ready to transform your life?", name, a short overview you can try out (the plus, the score, the five buttons, what you get back, themes, achievements), categories. After an update it plays once with your own values filled in and can be skipped. `INTRO` decides who sees it again.
- **Waiting page.** Every goal of the chosen categories, one category at a time (`GoalPicker`, `GoalRoom`), instead of the guesses for 2027. Goals set before 1 January apply from the start. Then the balloons, whose total is kept. From 1 January on, a new user picks goals inside the introduction.
- **Achievements:** 323. `engine/Odd.kt` holds the very particular ones; `OddTest` builds a day that earns each. Sorted by rarity; from Epic on, and for secret ones, only name and rarity show until earned (`Feat.hidden`). Before 1 January balloon achievements open at once and nothing earned then counts against the first week.
- **Sample data** has a striped banner on every page that leads back (`Stage`, `SampleStrip`).
- **Settings** in order of importance, language first, with headings.

## 16. Version 1.10

- **Versus by code** (`data/Air.kt`, `engine/Link.kt`, `versusCode` in `engine/Versus.kt`): six digits worked out from the account, so they never change. While the Versus page is open the phone advertises a Bluetooth number that ends in its digits; a friend who types them connects, both accept, both get the other's card. NFC and shaking are gone. `VERSUS` is the version of the messages, separate from the app's own, so Android and iPhone can meet. The 16-character account id behind the code still decides who someone is.
- **Every day:** saved meals (`engine/Meals.kt`), own glass size (`cup`), app lock through Android (`data/Lock.kt`), vibration switch, notes up to 2,000 characters.
- **Waiting page:** the bubbles of 1.8 are back, with only a small number. Their achievements are secret.
- **What's new** (`ui/NewsUi.kt`, list in `ui/Gate.kt`): once after an update, never on a first install. Every release adds an entry to `NEWS`.
- **Clear achievements** in Settings, with undo.
- `ui/Gate.kt` holds what only Android does. Every other screen is shared with the iPhone app.

## 17. iPhone 1.0 (`ios/`)

Not part of this repository since 28 December 2026.

- Kotlin Multiplatform and Compose Multiplatform. `port.py` copies the engine and 31 screens and swaps the few Java and Android names; `os/Shims.kt` has stand-ins with the same names. Apple's side is in `iosMain` (files, notifications, Face ID, Apple Health, CoreBluetooth, sharing).
- Compiles for iPhone on Windows. `:shared:desktopTest` opens the real screens on a computer and taps through them. Linking and signing need a Mac with Xcode.
- One JSON file holds the data, the same format as an Android backup, so a backup moves between both.

## 18. Version 1.11 and its small updates

- **Lite version** (`ui/LiteUi.kt`, `LocalPlain`): asked right after the name, first switch in Settings (`ui.lite`). Own Home, More, waiting page, bottom bar and a one-page introduction. `Slide`, `SlideRow`, `Rating`, `NightSlide`, `SlideTo`, `DurSheet` and `ClockSheet` turn into number boxes by themselves. `Extra { }` hides fields behind "More fields" unless they have a value. No motion, Classic colours, text 12% larger, no achievement shows. Nothing stored changes, so it can be switched any time.
- **Easy scoring** (`AppData.easy`): for people who start in Lite, whatever is logged counts. Everyone else keeps the rule that half of a category has to be there.
- **Yesterday is empty** card on Home, and one-tap repeats of frequent purchases (`usuals`).
- **1.11.1** names for screen readers. **1.11.2** question after midnight, habit order (`habitSlots`). **1.11.3** undo for events, habits, rivals, lists and restore; a backup shows the days it covers.
- Every version, however small, needs an entry in `NEWS`; `LiteTest` compares it with the version in `build.gradle.kts`.
- The iPhone app is still at the state of 1.10. For the next port `rememberHour` and the Lite wiring of `AppActivity` have to be added to the iPhone's `Gate.kt` and `Root.kt`.

## 19. Versions 1.11.4 to 1.11.9

- **Four editions** (`ui/Editions.kt`, `Edition`, pref `edition`; `lite` is still written for older code): Pico is one page (`PicoHome`), Lite as before, Core is the standard app, Ace opens every "Advanced" drawer (`Fold`), starts Insights on the full table, uses technical words (`term`, applied in `say`) and adds statistics (`engine/Stats.kt`: spread, interval, p-value). Same data and scores in all of them. `Edition.plain` is true for Pico and Lite.
- **Apply** (`ui/Pending.kt`): goals, weights, thresholds, target scores, glass size and reminder time wait in `Pending` until Apply is pressed. The bar stays visible on every page, so nothing is lost quietly. New important sliders must go through `Pending.put`.
- **What's new** lists everything since the version the person had (pref `news`, else `hadVersion`). **Changelog** in Settings shows all of `NEWS`.
- **Default icon** is Pulse Spectrum under the old component `.MainActivity`. `.icon.PulseSpectrum` stays in the manifest, switched off, for phones where it is in use. Written by `tools/icons.mjs`.
- **Alerts:** the red number counts only alerts not yet looked at (`Store.unseen`, `see`); one that ends and returns counts again. The evening notification may name one alert from `LOUD`, once, after recaps and before the daily reminder.
- **Backup warning** on Home, Lite, Pico and the waiting page while automatic backup is off.
- **Themes:** New Year, Valentine, Martisor, Midsummer, Halloween, November (`Fx`, `season`, `seasonOf`).
- **Achievements:** third batch in `engine/Wild.kt`, `WildTest` proves each can be earned.
- **Versus:** achievements are two more rounds. The card carries up to 60 ids, never those about money, hard days or notes (`Feat.quiet`). Older versions ignore the new fields, so `VERSUS` stays "2". Health bars, combos, hits and trophy cabinets in the show.
- **1.11.7, plain pages in Lite and Pico:** Goals has no tabs and lists only goals `inLite` keeps, with "Show all goals" when some are hidden. The goal sheet is just a number and Apply. Notification kinds, Google Drive and CSV export are hidden there.
- **1.11.8, large text and Romanian numbers:** `Fit` (`ui/Parts.kt`) is one line that shrinks before it gets cut; `BigButton` and Lite's bottom bar use it. `CatPicker` has one column in plain editions and with large text. `Lang.numbers` writes 5.374 and 62,5 in Romanian, leaving version numbers alone. `assets/ro.json` is now edited directly: add new texts there.
- **1.11.9, large text in Core and Ace:** one-line `Txt` shrinks to 70% when `bigText()`. `SlideRow` puts its suggestions on their own line on narrow screens or with large text. The "about 30 days" messages only show below 30 logged days.

## 20. Version 1.11.10

- **Conclusions for Lite and Pico** (`engine/Calm.kt`, `ui/CalmUi.kt`): averages for 7, 30 and 90 days next to the period before, goals met and a few plain sentences. Pico also has a note and things to tick off.
- **Journal** (`engine/Diary.kt`, `ui/DiaryUi.kt`): full page, saved as you type, questions, #tags, search, mood by tag, a year ago today. A question that isn't answered isn't saved.
- **Sports** (`engine/Sports.kt`, `ui/SportUi.kt`): over 100 with icons, several a day, list edited on the log page (`EditChoice`, also for money categories and income sources).
- **Weights** (`ui/WeightsUi.kt`, `rebalance`): always 100% together. The others keep their proportions while one is dragged.
- **Rating goals** for mood, sociability and productivity. **Partner time** is off by default (`partnerOn`); values are kept.
- Scores are identical to 1.11.9 with partner time on (126,400 values compared).
- Known: in Romanian the card title "Training" and the switch "Workout" are both "Antrenament".

## 21. Proposal for 1.12: less, better organised (not started, waiting for the user)

- Home: at most one card of advice at a time; one quick-log card instead of two; "Advanced" goes, its content is in Insights.
- Insights: 9 tabs become 4 (Summary, Trends, Connections, Alerts). Records join Streaks, Forecasts join Summary, Curiosity goes.
- Settings: only settings. Links that are in More go. Goals: Ladder and Changes behind one button.
- Finances: overview with 4 numbers and the calendar; the rest under Budgets.
- Guide: short how-to. The statistics essay, 38 terms, 48 references and names of pages that don't exist go.
- One place each for tomorrow's forecast, studies and "log more days" messages.

### 1.12
The first step of the clean-up from section 21. Home: score, map, Log today, one quick card and one tip at a time. Insights: Summary, Trends, Connections, Alerts. Records and top 10 are under Streaks, the events chart under Events, the tables at the end of each category's Numbers. Curiosity is gone. Stats never logged share one small card.

### 1.12.1
Finances: Overview (safe to spend, add a purchase, 4 numbers, calendar) replaces In short and Overview. Budgets holds this month's forecast, income, impulse share, no-spend days, records and each category next to last month. The net worth chart is only under Net worth.

### 1.12.2
Goals, Settings and Guide say each thing once. A goal shows how often it was met and can be raised in place; changes to goals sit at the bottom of Goals; the Guide is a four-part how-to. Checked: 118 tests, update from 1.12.1 keeps all data, 250 random taps in each edition, Core/Ace/Lite/Pico, Romanian, large text.

### 1.12.3
141 more achievements: 80 for sport and 61 for the journal, 524 in total. Rare ones no longer wait behind the easy ones.

### 1.12.4
Joins what was planned as 1.12.4 to 1.12.8, as the user asked. Sport details and usual length per sport; journal: random page, save as text, numbers, letters that open on a chosen day (also shown in Lite and Pico); achievement search and Still to get; compare two weeks, months or years; workdays and weekends; money metric scores in Budgets; repeated forecast removed. Fixed: Romanian texts that begin with a space, label of search fields for screen readers. 140 tests pass, update from 1.12.3 keeps all data, 1,000 random taps without crashes. Not tried on a real phone.

### 1.13
Shares its data with Life Tracker Studio (Windows) over the home Wi-Fi. `sync/Lan.kt` is the encrypted line, `sync/Sync.kt` the rules for merging; the desktop compiles both from here. Every piece of data has an edit time in the new `sync` table (database version 2). `data/Computer.kt` finds and calls the computer: when the app opens, four seconds after an edit and when it closes. The page is `ui/ComputerUi.kt`. New permission: internet, used for nothing else. The iPhone port copies only `engine/`, so it is unchanged.

### 1.14
Money. `engine/Plan.kt` holds the plan, the balance ahead, "Can I afford it?" and the check-in; `engine/Bank.kt` reads CSV statements; screens in `ui/PlanUi.kt`, `ui/SubUi.kt`, `ui/BankUi.kt`.
- **Check-in on the 1st** (`checkinDue`): balances, what went missing, bills, plan. Opens by itself once a month on Home, stays as a card until the 10th, off switch in Settings. The first one sets the starting balances. Not in Pico; Lite has two steps.
- **Subscriptions, bills, regular income**: `Sub` with type, trial, price history, uses. With `auto` on, `renew` writes payments with the id `sub-<id>-<day>`, so nothing is logged twice and a deleted one stays deleted. They don't count as a logged day and don't spoil a no-spend day.
- **Plan**: income (`*income`) and saving (`*save`) sit next to the budgets and carry over the same way. `+Category` moves money for one month. `roll:Category` carries over leftovers and overspending. Bills in a category without a budget count as planned.
- **Safe to spend** = the tighter of budget and wallet, minus bills on their way and saving still to do.
- New rows in the Money Log: Transfer, Withdraw, Adjust. None is spending or income. Loans change the balance, not the net worth.
- `SYNC` is 2: Life Tracker Studio 1.0 refuses to sync until it is rebuilt from this engine, because it would drop the new fields.

### 1.14.1
Compared with what banks offer (Revolut: category budgets, safe to spend with upcoming payments; George: budgets, round-ups). Closed the gaps: purchases noticed from payment notifications (`data/Catch.kt`, reading in `engine/Caught.kt`), spare change, shops, a warning at 80% of a budget, categories from the note. The listener is off until the user turns it on and allows it in Android; it keeps only sum, shop and app in its own small file (`caught`), never in backups or sync, and nothing enters the log without a yes. Notification texts were guessed, not taken from real bank apps. ING statements: the shop is on the lines under each payment ("Terminal:", "Beneficiar:"), as two open-source readers of that export show.

### 1.15
Implements "Covariance maths for Life Tracker" by Andrei Pana (28 December 2026) in `engine/Covariance.kt`.
- **Chance filter.** T days count as T(1-ab)/(1+ab) independent ones, z = sqrt(Teff - 9) artanh(r), and Benjamini-Hochberg at 5% decides over everything that was checked together. Same-day and next-day links are one family.
- **Decided by the owner:** no early hints, so "Provisional law" and its threshold are gone, and it is fine to have no law in the first two months. Habit groups only in Core and Ace.
- **Wider than the proposal,** which names personal laws and habit pairs: habit laws, anchors, combinations, steadier moods, money laws and the impulse radar pass the same filter. Weekday averages stay in for money, because some of its conditions are weekdays. Purchase comparisons that fail stay visible as "Could be chance". Sweet spots, best-day recipe and weekday averages only describe and aren't tested.
- **Habit pairs use every logged day,** as in the proposal. A logged day without any tick counts as a day the habits weren't done; before, such days were left out.
- **Behind the ups and downs:** exact split of the Life Score's variance, from 30 complete days. **Habit groups** from 60 days.
- Simulated in `ChanceTest`: false habit pair shown to 0.7 to 4.3% of 300 people, false law to 0.5 to 1% of 200; both planted groups exactly right for 83.5% (strong, 90 days) and 78% (moderate, 180 days). Not done yet: step 4, asking 5 to 10 real people.

### 1.16
The owner confirmed a list after a look at eight other apps, then added Andrei Pana's "Notes on Life Tracker 1.15" and goal dates. Left out on purpose: the 10-second log and the feelings grid (owner), new achievements and themes (Andrei).

**Layout.** Tutorial of six pages with one practice day; the rest is explained by `Hint` when a page opens for the first time (only for people who start with 1.16 or ask for it). Home: score, today, one thing, experiment, all categories in a grid (`ui/TodayUi.kt`). More: Journal first, then six tiles, then what you track, then setup. The order of categories is the preference `order` in the data, so `cats` follows everywhere and scores never change. Pages that are still on the stack keep their scroll position.

**Trackers** (`engine/Own.kt`): `Tracker` with five kinds, values in `DayLog.own`. They make a logged day but no score. Links go through the same chance filter as one family.

**Experiment Lab** (`engine/Lab.kt`): pairs of on and off stretches, order from a stored seed, result hidden until the end, one at a time. Judged with `linkOf` (3 degrees of freedom lost) at 5%. Old experiments under Events stay readable.

**One thing** : `DayLog.plan` and `planDone`; a plan alone is not a logged day.

**Breaks**: an event pauses streaks (`Event.pauses`): on by default for sickness, holidays and travel. A paused day keeps the streak where it was.

**Goal dates** (`engine/Eta.kt`): a trend with recency weights for goals you drift towards, resampled past for goals you add up. In `EtaTest` the 8-in-10 range held in 100% (steady pace), 86% (changing) and 76% (restless); data without a trend got a date in 6 to 8% of cases.

**From Andrei's notes.** 1.1: `engine/Rescue.kt` reads each row on its own; bad rows go to `files/damaged/rows.json` with their original text; Android's habit of deleting a corrupt database is switched off; the error screen restores a copy or saves the raw data. 1.2: checked on a virtual phone by crossing midnight; the real phone is the owner's to try. 2.1: `BACKUP` = 2, newer files are refused. 2.2: `.github/workflows/tests.yml`. Later list: Versus is encrypted with fresh keys and a new code per battle (`VERSUS` = 3, `sync/Seal.kt`), backups can have a password, LICENSE and PRIVACY.md. Not done: developer verification, Google Play and real testers (owner), breaking up long lines (separate change, needs a formatter).

`SYNC` is 3: Life Tracker Studio has to be rebuilt from this engine before it syncs with 1.16.

### 1.16.1
Small gaps closed before the first announcement. `ui/HelpUi.kt`: new versions, a problem report, the Windows app and the libraries (`assets/licences.txt`). `data/Trouble.kt` writes the last errors to `files/problems.txt`. `Store.renew` waits for an answer (`jump`, `JumpSheet`) when more than 60 days passed since the last use, because a wrong clock used to write years of payments. `engine/Plain.kt` replaces Kotlin's `format`, which follows the device's language: with Arabic digits the app could not read its own text back. `xml/data_rules.xml` says that nothing goes to Google's cloud. The key `seen` belongs to alerts already looked at; the last day of use is `daySeen`.

### 1.17
Together with Studio 4.0. `engine/Bench.kt` is the shared maths of the lab: the randomisation test, what a plan can find, hunches, ranks, and four things from the design document (which of two things comes first, change that would have come by itself, published values next to goals, calories that keep the weight). `engine/Pets.kt` holds Tsar and Jenica: every pose as rows of letters, their tricks and what they say; it is generated, so change the drawings there only by hand and by whole rows. `engine/Apps.kt` takes phone time apart; the days are kept in `phone_use.json` on the phone, outside of the database, backups and sync. Logging happens only on the log page: `logPlace` in `ui/App.kt` turns every shortcut into a place on it. Finances is first in `USUAL`. The features in the guide are `LESSONS` in `ui/MoreUi.kt`: a new feature is finished when it stands there, in the README and in `NEWS`. No change to the sync format.

Later the same night: `AskUi.kt` and `engine/Ask.kt` (questions to your own days, shared with Studio), a widget with the pet that only says what strangers may read (`aloud`), forecasts whose range is measured for each of the next seven days and that count how often they were right, and events ahead that count with what their kind did before. The timer pill no longer animates: it redrew every page about 54 times a second. `Money.known` keeps the safe amount quiet until there is a budget or a balance.

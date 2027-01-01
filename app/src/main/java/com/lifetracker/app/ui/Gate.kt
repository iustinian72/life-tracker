package com.lifetracker.app.ui

import android.app.*
import android.content.*
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lifetracker.app.*
import com.lifetracker.app.R
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*

// What Android does in its own way. The iPhone app has its own version of this file (ios/); every other screen is the same on both.

/** How many pages show themes to choose from. They stay in colour, or nobody could see the others from inside the black and white one. */
private val showing = mutableIntStateOf(0)
@Composable fun InColour() { DisposableEffect(Unit) { showing.intValue++; onDispose { showing.intValue-- } } }
/** Takes the colour out of the whole window while the black and white theme is on: pictures, flames and all. Every sheet and dialog is a window of its own and asks for itself. */
@Composable fun Drained() { val v = androidx.compose.ui.platform.LocalView.current; val on = NOCOLOUR.value > 0 && showing.intValue == 0
    DisposableEffect(v, on) { val r = v.rootView; if (on) r.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, android.graphics.Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply { setSaturation(0f) }) }) else if (r.layerType != android.view.View.LAYER_TYPE_NONE) r.setLayerType(android.view.View.LAYER_TYPE_NONE, null); onDispose {} } }

/** How many dark screens are open. The clock turns dark again only when the last one is gone. */
private var nights = 0
/** White clock and battery while a dark or coloured screen is open. */
@Composable fun LightBars(on: Boolean = true) { val v = androidx.compose.ui.platform.LocalView.current; val dark = pal.dark; val k = remember(v) { (v.context as? Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, v) } }
    DisposableEffect(v, dark, on) { if (on) nights++; k?.isAppearanceLightStatusBars = nights == 0 && !dark; onDispose { if (on) nights--; k?.isAppearanceLightStatusBars = nights == 0 && !dark } }
    LaunchedEffect(v, dark, on) { withFrameNanos {}; k?.isAppearanceLightStatusBars = nights == 0 && !dark } } // once more after the window has set its own colours at the start

/** The hour of the day, looked up again each time the app comes back, so an evening never starts with "Good morning". */
@Composable fun rememberHour(): Int { var h by remember { mutableIntStateOf(java.time.LocalTime.now().hour) }; LifecycleResumeEffect(Unit) { h = java.time.LocalTime.now().hour; onPauseOrDispose {} }; return h }

/** A picture ready for a file. */
typealias Pic = android.graphics.Bitmap
fun ImageBitmap.pic(): Pic = asAndroidBitmap()
fun shareText(c: Context, text: String, title: String) { runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), title)) } }

/** The time in the notification shade. Android counts it by itself, so nothing runs in the background. */
fun shade(c: Context, k: Clock?, from: Long) { val nm = c.getSystemService(NotificationManager::class.java); if (k == null) { nm.cancel(7); return }; if (!Reminder.allowed(c)) return
    nm.createNotificationChannel(NotificationChannel("timer", "Running timer", NotificationManager.IMPORTANCE_LOW))
    nm.notify(7, Notification.Builder(c, "timer").setSmallIcon(R.drawable.ic_fg).setColor(k.cat.color.toInt()).setContentTitle(tr(k.label)).setUsesChronometer(true).setWhen(from).setShowWhen(true).setOngoing(true).setContentIntent(PendingIntent.getActivity(c, 7, Intent(c, AppActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)).build()) }

/** Connects steps and sleep. The same card is used in the setup and in Settings. */
@Composable fun AskPhone(store: Store, say: (String) -> Unit) { val c = LocalContext.current; val st = remember { Phone.state(c) }; var ok by remember { mutableStateOf(store.phoneOn) }
    val l = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { g -> if (g.any { it in Phone.WANT }) { store.setPref("hc", "1"); ok = true; store.phoneSync() } else say("Not connected. You can do it later in Settings") }
    if (st == Phone.State.NONE) AskCard(Icons.AutoMirrored.Rounded.DirectionsWalk, Cat.HEALTH.c, "Steps and sleep", "This phone doesn't support Health Connect, so you'll slide them in yourself.", false, "OK") {}
    else AskCard(Icons.AutoMirrored.Rounded.DirectionsWalk, Cat.HEALTH.c, "Steps and sleep", if (ok) "Connected. They fill in by themselves when your phone has them." else if (st == Phone.State.INSTALL) "Your phone needs Google's free Health Connect app first." else "Let the app read them from Health Connect, so you type less. The app only reads. They stay on your phone and on a PC you connect yourself.", ok, if (st == Phone.State.INSTALL) "Get Health Connect" else "Connect") { runCatching { if (st == Phone.State.INSTALL) c.startActivity(Phone.installIntent()) else l.launch(Phone.WANT) }.onFailure { say("Health Connect could not be opened") } } }

/** Turns on only after the phone has checked that it is you. */
@Composable fun LockToggle(ctx: Ctx) { val c = LocalContext.current; val a = c as? Activity; Panel { Toggle("Lock the app", ctx.store.pref("lock") == "1", sub = "Your fingerprint, face or PIN opens it. Widgets stay visible", icon = Icons.Rounded.Fingerprint) { on -> if (!Lock.can(c)) ctx.say(if (Build.VERSION.SDK_INT < 29) "This needs Android 10 or newer" else "Set a screen lock on your phone first") else if (a != null) Lock.ask(a, if (on) "Turn the lock on" else "Turn the lock off", { ctx.say("The phone didn't answer. Try again") }) { ctx.store.setPref("lock", if (on) "1" else "") } } } }

// ---------- Versus ----------
/** Whether phones can find each other right now, and what is missing if not. */
class AirGate(val has: Boolean, val ready: Boolean, val why: String, val button: String, val unlock: () -> Unit)
@Composable fun rememberAirGate(blocked: Boolean, say: (String) -> Unit): AirGate { val c = LocalContext.current; var seen by remember { mutableIntStateOf(0) }; LifecycleResumeEffect(Unit) { seen++; onPauseOrDispose {} }
    val has = remember { Versus.has(c) }; val may = remember(seen) { Versus.allowed(c) }; val on = remember(seen) { may && Versus.enabled(c) }; val placed = remember(seen) { Versus.placed(c) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { g -> seen++; if (!g.values.all { it }) say("Without it phones can't find each other. You can still swap a card file") }; val sys = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { seen++ }
    return AirGate(has, has && may && on && placed && !blocked, if (!may) "Phones find each other over Bluetooth, only while this page is open." else if (!on) "Bluetooth is off." else "On this Android version phones only see each other while location is on.", if (!may) "Allow" else if (!on) "Turn on Bluetooth" else "Turn on location") {
        if (!may) perm.launch(Versus.needs) else runCatching { sys.launch(Intent(if (!on) android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE else Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } } }
private var front: java.lang.ref.WeakReference<Activity>? = null
/** Keeps the display on while phones look for each other. */
fun awake(on: Boolean) { front?.get()?.window?.let { val f = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON; if (on) it.addFlags(f) else it.clearFlags(f) } }
fun openAir(me: Side) { front?.get()?.let { Versus.open(it, me) } }
/** The activity in front, for the few calls that need one. */
fun inFront(a: Activity) { front = java.lang.ref.WeakReference(a) }

/** What each version brought, newest first. Every release adds its own entry. */
val NEWS: List<Pair<String, List<News>>> by lazy { listOf(
    "3.2.1" to listOf(News(Icons.Rounded.NightsStay, Cat.MOOD, "A new logo", "The pulse on the Moon is the app's icon now. The old one is still there, under App icon, and if you chose another one, it stays.")),
    "3.2" to listOf(
        News(Icons.Rounded.RocketLaunch, Cat.PROD, "A window to the Moon", "Your ship flies across Home now, and the Moon grows the closer you get. Below it: your day in one number, your week as seven lines, and what is still to go."),
        News(Icons.Rounded.Palette, Cat.SCREEN, "30 themes with their own view", "In many of them you don't fly to the Moon, but to a peach, a rose or a disco ball. If you miss it, switch on Always show the Moon. Under Look and icon."),
        News(Icons.Rounded.TouchApp, Cat.PROD, "The log in blocks", "Sliders, scales and dials you can read at a glance. Every field is still there."),
        News(Icons.Rounded.Savings, Cat.FIN, "What can I still spend?", "Money starts with that one question. Then the month against your plan, where it went, and what is coming."),
        News(Icons.Rounded.Widgets, Cat.PROD, "New widgets", "Your flight, your water, your day as a circle. They follow your theme, and a larger one shows more."),
        News(Icons.Rounded.NightsStay, Cat.MOOD, "One sky for every page", "Trends, habits, goals, the journal, the lab and your profile share one look now. Nothing was removed."),
        News(Icons.Rounded.MusicNote, Cat.SCREEN, "Sounds on time", "Some came almost two seconds late. Now they start at once.")),
    "3.1" to listOf(
        News(Icons.Rounded.Bedtime, Cat.HABITS, "Not today", "A habit can have a day off. It doesn't count that day, and its row stays whole. The button is under your habits in the log."),
        News(Icons.Rounded.VerifiedUser, Cat.PROD, "Backups that prove themselves", "Every automatic copy is opened again and checked. Under Backup you see when, and what it would bring back."),
        News(Icons.Rounded.MedicalServices, Cat.HEALTH, "One page for your doctor", "Your sleep, mood and days of the last weeks on one sheet, with your own questions on top. As a PDF, under Trends."),
        News(Icons.Rounded.RocketLaunch, Cat.PROD, "24 new ships", "Every ship has its own shape now, from a folded paper rocket to a black hole with a ring. Turn them with a finger. They are drawn in the same pixels as Tsar."),
        News(Icons.Rounded.WavingHand, Cat.MOOD, "A simple start", "Three pages instead of eight. For the first days Home only asks how your day was, with the answers right there."),
        News(Icons.Rounded.Savings, Cat.FIN, "One budget for everything", "Say how much you can spend this month, and see what is left. On Home, under Money. Budgets for single categories still work."),
        News(Icons.Rounded.Palette, Cat.SCREEN, "Black, dark blue, orange", "The app starts in the dark now, and every icon, medal and face is drawn in the pixels of the ships. Other themes are under Look and icon."),
        News(Icons.Rounded.TouchApp, Cat.PROD, "A calm Home", "Home shows, and the + writes. Everything you log is in one place."),
        News(Icons.Rounded.Star, Cat.MOOD, "Your best day", "Your profile shows the best day of every month and what set it apart. All 24 ships have a show of their own there, too."),
        News(Icons.Rounded.History, Cat.PROD, "When did I last\u2026?", "Every sport, habit, purchase and tag, how long ago it was, and how often it usually happens. Under Ask your days."),
        News(Icons.Rounded.AutoMode, Cat.HEALTH, "Goals that adjust themselves", "Steps, exercise, study and phone time can move by themselves every two weeks, a tenth at most. Switch it on inside a goal. Food, weight and sleep never do that.")),
    "3.0" to listOf(
        News(Icons.Rounded.RocketLaunch, Cat.HABITS, "Your days fly a ship", "Moonshot is now the heart of the app. Home shows how far it is, what today asks for and when it counts. All 647 tasks have a goal of their own."),
        News(Icons.Rounded.Spa, Cat.MOOD, "Hard days are part of the flight", "A smaller version is enough on a hard day, and days in reserve step in by themselves. If you do more than you had to, that counts too."),
        News(Icons.Rounded.Diamond, Cat.FIN, "A ship that grows with you", "Flight hours take the place of levels and points. They never go down, and 24 hulls lead from Paper to Singularity. You can turn the ship with a finger."),
        News(Icons.Rounded.NotificationsActive, Cat.HEALTH, "Reminders at the right moment", "Half an hour before lights off, in the hour your phone usually wins, on the morning you can land. You choose how many, and see them before they come."),
        News(Icons.Rounded.Pets, Cat.MOOD, "Tsar moves on board", "He reads your log and tells you what he sees in it. Jenica stays in the pictures of everybody who chose her."),
        News(Icons.Rounded.Widgets, Cat.NUTR, "Five new widgets", "The flight with its button, its numbers as rings, the day as a circle, your ship, and Tsar."),
        News(Icons.Rounded.NightsStay, Cat.SCREEN, "Tonight's real stars", "The brightest stars stand where they really are at this hour, as seen from Romania, and the Moon has tonight's phase. The new look is called Night; the seasons are still under Look."),
        News(Icons.Rounded.Palette, Cat.HABITS, "Six themes with a character", "Night, City Lines, Deep Water, Olive Grove, Fig, and Newsprint in black and white. Or Through the Year, which changes with every season and holiday."),
        News(Icons.Rounded.AccountTree, Cat.HABITS, "Trees with shapes of their own", "All 21 focus trees are drawn anew, three of them for new missions. Coloured areas and a red OR show where you choose, and a plus shows which branches belong together."),
        News(Icons.Rounded.RocketLaunch, Cat.HABITS, "A first flight that fits", "After 30 logged days, Home offers one Moonshot once: the mission your own days say you'd gain the most from, with the reason. In Core and Ace.")),
    "2.3" to listOf(
        News(Icons.Rounded.CurrencyExchange, Cat.FIN, "Your own currency", "36 to choose from, under Settings. It shows everywhere, also on your computer. Sums you already logged keep their numbers."),
        News(Icons.Rounded.Spa, Cat.NUTR, "Lite, from scratch", "Only the essentials: how the day went, and results in plain sentences that say what to do. One quiet colour that follows the season."),
        News(Icons.Rounded.FiberManualRecord, Cat.PROD, "Pico, from scratch", "One page, black on white. Tap a line, type a number, and read in two sentences how it's going."),
        News(Icons.Rounded.Sync, Cat.HEALTH, "Workouts from phone and PC both stay", "If you added one on each before they met, only the newer one was kept. Now both are.")),
    "2.2.2" to listOf(
        News(Icons.Rounded.Sync, Cat.PROD, "Nothing gets lost between phone and PC", "Ticks you made on both sides before they met all stay now. If both had begun a flight or an experiment, the one that began first goes on.")),
    "2.2.1" to listOf(
        News(Icons.Rounded.AccountTree, Cat.HABITS, "Focus trees for Moonshot", "Each of the 18 missions has a tree of 31 focuses: one at a time, two paths that shut each other out, effects that last as long as you keep them, and endings to collect on a real star map. In Ace; Core has a short flight of two weeks."),
        News(Icons.Rounded.Biotech, Cat.PROD, "The lab grew up", "Every answer lands in your own tier list, from S to F. The x-ray shows where a change begins in the body and what studies say, and each report says how solid your experiment was. In Ace."),
        News(Icons.Rounded.Science, Cat.MOOD, "An answer in two weeks", "Try something: pick one small change, and Home tells you each morning if today is a day with it or without it. After two weeks the envelope opens. One in Core, as many as you like in Ace."),
        News(Icons.Rounded.MoveToInbox, Cat.PROD, "Bring your past", "Days from Daylio, Loop Habit Tracker, StayFree or a table of your own. The file is read on the phone, and only empty fields are filled."),
        News(Icons.Rounded.NotificationsActive, Cat.HEALTH, "Reminders that arrive", "Send yourself a test. If your phone holds them back, the app notices and shows the way out. Habits can have a time of their own."),
        News(Icons.Rounded.TaskAlt, Cat.HABITS, "Habits that tick themselves", "8,000 steps, seven hours of sleep, two litres of water: link a habit to a number, and it ticks once the number is there."),
        News(Icons.Rounded.Timelapse, Cat.SCREEN, "Focus in rounds", "25 and 5, or a pace of your own, with a bell at the end of each round. It stands right on Home, next to Breathe, and the minutes go into your day."),
        News(Icons.Rounded.Face, Cat.MOOD, "55 faces, pixel by pixel", "Foxes, wizards, a cactus: a whole cast in the style of Tsar and Jenica. Your profile also has pixel scenes, a year in squares, and a name for every month."),
        News(Icons.Rounded.RemoveRedEye, Cat.SCREEN, "Colours you can tell apart", "Orange to blue instead of red to green, for colour blindness. Next to it: words instead of scores. Both stand under Look."),
        News(Icons.Rounded.SaveAlt, Cat.FIN, "A copy that survives", "One switch under Backup, and a copy goes to Documents, Life Tracker, every day you use the app. It stays there even if you delete the app.")),
    "2.1" to listOf(
        News(Icons.Rounded.Bolt, Cat.PROD, "A day in a few taps", "The log opens as a line with a few stops: only what you usually log, with values from your own last weeks. Tap what fits, skip the rest. Every field is still there, one tab further."),
        News(Icons.Rounded.Mic, Cat.MOOD, "Or in one sentence", "Type or say: slept 7, 35 lunch, gym an hour, mood 7. You see what was understood before anything is saved. In Core and Ace, in English and Romanian, without the internet."),
        News(Icons.Rounded.Route, Cat.HEALTH, "Your lines are back on top", "Home shows the map of your days right under today, and every category as a line of its own."),
        News(Icons.Rounded.Replay, Cat.SCREEN, "Comebacks count", "After a few empty days the app says how long you usually need, and that you were quicker. Streaks keeps the number."),
        News(Icons.Rounded.SwipeRightAlt, Cat.HABITS, "Your first domino", "The one habit that pulls the others along, with falling stones and the numbers behind it. In Ace, under Habits.")),
    "2.0" to listOf(
        News(Icons.Rounded.DashboardCustomize, Cat.PROD, "A new layout", "Home, Moonshot, Trends and You. Everything the app can do is one or two taps away, and nothing hides under More."),
        News(Icons.Rounded.RocketLaunch, Cat.HABITS, "Moonshot", "One goal and a focus tree. Hop to the space station, land on the Moon or fly to Mars. 18 missions, each with its own tree and objectives to take as they are. In Ace."),
        News(Icons.Rounded.WorkspacePremium, Cat.FIN, "Three tiers, and flights that can fail", "Land a mission and its next tier opens, up to thousands of points. Fall short and a debrief shows the reasons, day by day."),
        News(Icons.Rounded.AccountCircle, Cat.MOOD, "Your profile, everywhere", "Your picture is in the corner of every main page. Over 130 pictures, 12 frames, 12 backgrounds, 24 colours, titles in groups, and three numbers of your choice under your name."),
        News(Icons.Rounded.IosShare, Cat.FIN, "Eleven cards to share", "Your level, streak, moonshot, year, skills, medals and more as a picture. They never show money, notes or weight."),
        News(Icons.AutoMirrored.Rounded.TrendingUp, Cat.HEALTH, "One page for Trends", "Pick one thing and see how it goes, what goes with it and what tomorrow looks like. The rest waits one tap deeper."),
        News(Icons.Rounded.CenterFocusStrong, Cat.PROD, "Lock in", "A darker, sharper look for everyone who hasn't chosen a theme, and a screen with nothing but the clock and your one thing. Seasons and all other themes are under Look."),
        News(Icons.Rounded.NotificationsActive, Cat.FIN, "Icarus", "The alerts have a name now. Under Trends, and only when something needs a look."),
        News(Icons.Rounded.Science, Cat.PROD, "Experiments moved to Ace", "Ace is the version with everything in it. Nothing you had is lost: switch under Settings, and it is all there."),
        News(Icons.Rounded.Diamond, Cat.HABITS, "24 tiers", "From Paper to Singularity, each with its own stone. Under You, your profile."),
        News(Icons.Rounded.Assignment, Cat.PROD, "Weekly quests", "Three small tasks every Monday, from what you track. They count themselves."),
        News(Icons.Rounded.Star, Cat.HEALTH, "Skills", "Every category has its own level now, and grows by its own days."),
        News(Icons.Rounded.Functions, Cat.SCREEN, "The formulas", "Exactly how your level is made, with your own numbers in it. Move two sliders and see what other days would bring."),
        News(Icons.Rounded.Speed, Cat.MOOD, "Form, Steadiness, Balance", "Three numbers that say more than one good day.")),
    "1.18.1" to listOf(
        News(Icons.Rounded.MusicNote, Cat.MOOD, "Many more sounds", "Water drops, coins, switches, a timer that starts, a breath you can follow with your eyes closed, and pets with a voice. Choose how loud under Look."),
        News(Icons.Rounded.Search, Cat.PROD, "Search finds your own words", "It looks through your notes and purchases too, and you can leave out the accents."),
        News(Icons.Rounded.Calculate, Cat.FIN, "The number pad adds up", "Tap the plus between two amounts. Hold delete to start over."),
        News(Icons.Rounded.Snooze, Cat.HABITS, "Remind me in an hour", "A button on the evening reminder, which now also follows you to another time zone."),
        News(Icons.Rounded.Pets, Cat.NUTR, "Scroll past your pet", "A quick swipe moves the page. Hold for a moment, or pull sideways, to pick them up.")),
    "1.18" to listOf(
        News(Icons.Rounded.AccountCircle, Cat.HABITS, "Your profile", "A level that grows with your days, your scores as a web, a shelf for your best medals and a picture. Under You, at the top."),
        News(Icons.Rounded.Groups, Cat.SCREEN, "Friends", "Swap a short code in any messenger and see how the other one is doing. No account and no messages in the app."),
        News(Icons.Rounded.Celebration, Cat.MOOD, "A finished day feels like one", "Slide to finish and see the whole day light up. With sound, unless your phone is on silent."),
        News(Icons.Rounded.CloudUpload, Cat.PROD, "Google Drive", "Connect your own Drive once, under Backup, and a fresh copy goes there every day you use the app."),
        News(Icons.Rounded.RocketLaunch, Cat.NUTR, "Tsar and Jenica can fly", "Drag and let go. They are bigger too, and have far more to say."),
        News(Icons.Rounded.Palette, Cat.HEALTH, "Colours follow the season", "By themselves, holidays included, unless you chose a theme. Eight new themes are waiting under Look."),
        News(Icons.Rounded.VisibilityOff, Cat.SCREEN, "Tidy the log where you are", "Turn a category off or remove a tracker right on the page. The three dots and the crosses do it."),
        News(Icons.Rounded.Widgets, Cat.FIN, "Four new widgets", "Your level, the year in colours, days until your next event, and the achievement you are closest to."),
        News(Icons.Rounded.EmojiEvents, Cat.HABITS, "More than 60 new achievements", "For levels, friends, experiments, the full moon and throwing a cat."),
        News(Icons.Rounded.Science, Cat.PROD, "Back stays in the app", "With sample data on, going back now closes the sample instead of the app.")),
    "1.17" to listOf(
        News(Icons.Rounded.Pets, Cat.MOOD, "Tsar and Jenica", "A borzoi who reads, or a cat who tells you hard truths and sometimes turns into bread. Choose one under Settings, Company."),
        News(Icons.Rounded.DonutLarge, Cat.SCREEN, "What phone time is made of", "Which apps, which hours, how many unlocks. The list never leaves your phone. On the Screen page."),
        News(Icons.Rounded.Science, Cat.HABITS, "A new Experiment Lab", "See what your plan can find before you start, then open the sealed answer and watch chance try to do the same."),
        News(Icons.Rounded.QuestionAnswer, Cat.PROD, "Ask your days", "How is my mood on days with more sleep? Build a question and see if the answer could be luck. Under Insights, Connections."),
        News(Icons.Rounded.Widgets, Cat.NUTR, "A widget with a face", "Tsar or Jenica on your home screen, with something new to say every half hour."),
        News(Icons.Rounded.EditNote, Cat.HEALTH, "One place to log", "Everything goes in through the round plus. Hold it to add a purchase. Other pages only lead there."),
        News(Icons.Rounded.Payments, Cat.FIN, "Money comes first", "What you can still spend today stands on Home, with budgets, bills and pots one tap away. Finances is the first category. Change the order under Edit Home."),
        News(Icons.Rounded.School, Cat.PROD, "A guide to everything", "Every feature in a few lines, with a button that goes there. Under More.")),
    "1.16.1" to listOf(
        News(Icons.Rounded.Update, Cat.HEALTH, "Help and versions", "Look for a new version, report a problem and see whose work is inside. At the end of Settings. The app still never goes online by itself."),
        News(Icons.Rounded.Event, Cat.FIN, "Safe from a wrong clock", "After a long gap the app asks if the date is right before it writes down subscriptions and bills."),
        News(Icons.Rounded.Computer, Cat.PROD, "Get it on your computer", "Connect a computer now has a link to Life Tracker Studio for Windows that you can send yourself.")),
    "1.16" to listOf(
        News(Icons.Rounded.Home, Cat.PROD, "A new Home", "Your score, today and every category fit on the first screen. Put them in your own order under Edit Home."),
        News(Icons.Rounded.PlaylistAdd, Cat.NUTR, "Your own trackers", "Coffee, headaches, pages, whatever you're curious about. The app looks for what goes with them. Tap Trackers on Home."),
        News(Icons.Rounded.Science, Cat.HABITS, "The Experiment Lab", "Does no phone after 22:00 really help you sleep? The app picks on and off days by chance and gives you an honest answer. Under More."),
        News(Icons.Rounded.EventAvailable, Cat.HEALTH, "Better goal dates", "See when you'll reach a goal, how sure that is and what it takes. Move the slider of a goal and the date moves too. Under Goals."),
        News(Icons.Rounded.Flag, Cat.HEALTH, "One thing for today", "Pick it in the morning, tick it in the evening. Off switch under Edit Home."),
        News(Icons.Rounded.PauseCircle, Cat.SCREEN, "Breaks", "Sick or away? Your streaks wait for you. And after a few empty days you can catch up with one tap each."),
        News(Icons.Rounded.Lock, Cat.FIN, "Safer data", "A damaged entry no longer blocks the app, and backups can have a password."),
        News(Icons.Rounded.Bolt, Cat.MOOD, "Versus with a new code each time", "Everything between the two phones is encrypted now. Both need version 1.16.")),
    "1.15" to listOf(News(Icons.Rounded.Casino, Cat.PROD, "No more lucky patterns", "Every link now has to pass a test before you see it. Most need two or three months, and some that you saw before may be gone. They were probably chance."), News(Icons.Rounded.PieChart, Cat.HEALTH, "Behind the ups and downs", "How much of the change in your Life Score comes from each category. Under Insights, from 30 complete days."), News(Icons.Rounded.JoinInner, Cat.HABITS, "Habits that go together", "The app finds the ones that come and go as a group. Under Habits, from 60 days.")),
    "1.14.1" to listOf(News(Icons.Rounded.NotificationsActive, Cat.FIN, "It notices your purchases", "If you allow it, the app reads the notification your bank shows when you pay. One tap adds it. Under Finances, Money Log, Connect my bank."), News(Icons.Rounded.Savings, Cat.HEALTH, "Spare change", "Round card purchases up and put the difference in a savings pot. Under Pots."), News(Icons.Rounded.Storefront, Cat.PROD, "Where it goes", "Your shops of the last 30 days, next to the month before. Under Budgets."), News(Icons.Rounded.AutoAwesome, Cat.NUTR, "Categories fill themselves in", "Type what you bought and the category follows. The app learns from what you did before."), News(Icons.Rounded.AccountBalance, Cat.SCREEN, "ING statements with shop names", "ING writes the shop under each payment. Now the app reads it there.")),
    "1.14" to listOf(News(Icons.Rounded.AccountBalanceWallet, Cat.FIN, "The first of the month", "Type what you have, check your bills and plan the month in a minute. If something went missing, you see how much. You can switch it off."), News(Icons.Rounded.Autorenew, Cat.HEALTH, "Subscriptions that log themselves", "Subscriptions, bills and regular income go into the Money Log on their day. You get a warning before a free trial ends, and see what got more expensive or isn't used."), News(Icons.Rounded.AccountBalance, Cat.NUTR, "Import from your bank", "Choose the CSV statement your bank gives you. The app sorts it into categories and skips what is already there. The file never leaves the phone."), News(Icons.Rounded.PieChart, Cat.PROD, "A plan for every leu", "Split your income between saving and budgets. The app suggests amounts from your own months. Leftovers can carry over, and money can move from one budget to another."), News(Icons.Rounded.QuestionAnswer, Cat.SCREEN, "Can I afford it?", "Type a price and get an answer with its reasons, for today and for the bills ahead."), News(Icons.Rounded.AutoGraph, Cat.MOOD, "Money ahead", "Your balance over the next five weeks, day by day, with the lowest point marked."), News(Icons.Rounded.Star, Cat.HABITS, "Wish list, loans and split bills", "Wait a few days before buying. Keep track of who owes whom, and count only your part of a shared bill.")),
    "1.13" to listOf(News(Icons.Rounded.Computer, Cat.PROD, "Your days on a computer", "Life Tracker Studio for Windows shows your years on one timeline. Connect it once, under Settings, and both stay the same over your home Wi-Fi."), News(Icons.Rounded.Lock, Cat.HEALTH, "A new permission, and why", "Android asks for internet access even on a home network. The app only talks to the computer you connect yourself, encrypted. Without one it contacts nothing.")),
    "1.12.4" to listOf(News(Icons.Rounded.SportsHandball, Cat.HEALTH, "Your sports", "Every sport has its own details: days, hours, usual length, longest session and how those days went. Under Health, Numbers."), News(Icons.Rounded.Timer, Cat.HEALTH, "It knows how long football takes", "Pick a sport and its usual length is one tap away. The sports you do most come first."), News(Icons.Rounded.Mail, Cat.MOOD, "Letters to yourself", "Write one in the Journal and choose when it opens. Home tells you when it arrives."), News(Icons.Rounded.Shuffle, Cat.MOOD, "A random page", "Open any old note from the Journal and see what you were thinking."), News(Icons.Rounded.Share, Cat.MOOD, "Your journal as text", "Save all your notes, or only the ones you searched for, as a text file."), News(Icons.Rounded.AutoStories, Cat.MOOD, "Your journal in numbers", "Words, the longest note, the longest run and the day you write most."), News(Icons.Rounded.Search, Cat.PROD, "Find an achievement", "Search all of them by name or by what they ask for, or see only the ones you can still get."), News(Icons.Rounded.Grade, Cat.FIN, "What makes your money score", "Budgets now shows the score of each part: spending pace, savings, impulse buys and no-spend days."), News(Icons.Rounded.SwapVert, Cat.PROD, "Compare any two months", "Or weeks, or years. Tap one under Insights, Trends, Over time and pick the other."), News(Icons.Rounded.Bedtime, Cat.HEALTH, "Workdays and weekends", "How far your weekend nights drift from the rest. Under Health, Numbers.")),
    "1.12.3" to listOf(News(Icons.Rounded.SportsHandball, Cat.HEALTH, "80 achievements for sport", "For every kind of sport, for trying new ones and for a few things nobody plans."), News(Icons.Rounded.AutoStories, Cat.MOOD, "And 61 for your journal", "For writing often, writing a lot and writing odd things. Nobody else ever sees these, not even in Versus."), News(Icons.Rounded.EmojiEvents, Cat.PROD, "Rare ones sooner", "A rare achievement no longer waits behind the easy ones.")),
    "1.12.2" to listOf(News(Icons.AutoMirrored.Rounded.MenuBook, Cat.PROD, "A guide you can read", "Five minutes instead of an hour. How scores work, when results show up and how to read them."), News(Icons.Rounded.Flag, Cat.HEALTH, "Goals that tell you", "A goal you keep meeting says it is ready to go up. Tap it to raise it."), News(Icons.Rounded.Settings, Cat.HABITS, "Shorter settings", "Only settings. Everything else is under More.")),
    "1.12.1" to listOf(News(Icons.Rounded.AccountBalanceWallet, Cat.FIN, "Finances on one page", "What you can spend, four numbers and the calendar. A new purchase is one tap away."), News(Icons.Rounded.PieChart, Cat.PROD, "The rest under Budgets", "Forecast, income, impulse buys, records and each category next to last month.")),
    "1.12" to listOf(News(Icons.Rounded.Home, Cat.PROD, "A calmer Home", "Your score, today's log and one tip at a time. Tap Next tip for another."), News(Icons.Rounded.Insights, Cat.HEALTH, "Insights in four tabs", "Summary, Trends, Connections and Alerts. Every number now has one place."), News(Icons.Rounded.EmojiEvents, Cat.HABITS, "Records and top 10", "They moved to Streaks."), News(Icons.Rounded.TableChart, Cat.FIN, "Tables in each category", "Open Side by side at the end of Numbers.")),
    "1.11.10" to listOf(News(Icons.Rounded.SportsTennis, Cat.HEALTH, "More than 100 sports", "Each has its own symbol, and a day can have several. Add and remove them right on the log page."), News(Icons.Rounded.EditNote, Cat.MOOD, "A better journal", "A full page to write on, questions when you're stuck, #tags, filters and a look back."), News(Icons.Rounded.Insights, Cat.PROD, "Conclusions in Lite and Pico", "Averages of your week and what they mean, in plain words."), News(Icons.Rounded.Flag, Cat.HABITS, "Goals for mood, sociability and productivity", "Choose what counts as a good rating. It was always 7."), News(Icons.Rounded.Balance, Cat.FIN, "Weights always add up to 100", "Move one and the others make room."), News(Icons.Rounded.Favorite, Cat.SCREEN, "Partner time is optional", "It's off now. Switch it on in Settings and everything you logged is back.")),
    "1.11.9" to listOf(News(Icons.Rounded.TextIncrease, Cat.HEALTH, "Logging with large text", "Field names stay readable, and suggestions move to their own line.")),
    "1.11.8" to listOf(News(Icons.Rounded.FormatSize, Cat.PROD, "Easier to read with large text", "Buttons and names shrink to fit instead of getting cut off.")),
    "1.11.7" to listOf(News(Icons.Rounded.Spa, Cat.HEALTH, "Simpler pages in Lite and Pico", "Goals, notifications and backup show only what you need.")),
    "1.11.6" to listOf(News(Icons.Rounded.Celebration, Cat.SCREEN, "Six more themes", "New Year, Valentine, Martisor, Midsummer, Halloween and November. Follow the seasons picks them by itself."), News(Icons.Rounded.EmojiEvents, Cat.HABITS, "New achievements", "Dozens more. Most of them hide."), News(Icons.Rounded.Bolt, Cat.MOOD, "Versus hits harder", "Health bars, combos and your trophy cabinets side by side.")),
    "1.11.5" to listOf(News(Icons.Rounded.TouchApp, Cat.HEALTH, "Apply before it counts", "Goals, weights, thresholds and other important sliders change only when you press Apply."), News(Icons.Rounded.History, Cat.PROD, "Changelog", "Every version in one list, in Settings. After an update you see everything since the version you had."), News(Icons.Rounded.NotificationImportant, Cat.MOOD, "Important alerts", "The evening notification can tell you about one. The red number on Insights goes away once you've seen it."), News(Icons.Rounded.SdCardAlert, Cat.FIN, "Backup reminder", "A clear warning while automatic backup is off.")),
    "1.11.4" to listOf(News(Icons.Rounded.Layers, Cat.PROD, "Four versions of the app", "Pico is one page. Lite is calm. Core is the one you know. Ace shows everything, with statistics. Pick one at the top of Settings."), News(Icons.Rounded.MonitorHeart, Cat.SCREEN, "New default icon", "A rainbow pulse on black. The old one is still under App icon.")),
    "1.11.3" to listOf(News(Icons.AutoMirrored.Rounded.Undo, Cat.HABITS, "Undo in more places", "Removed an event, habit, rival or list entry by mistake? Tap Undo."), News(Icons.Rounded.SettingsBackupRestore, Cat.FIN, "Safer restore", "It shows which days a backup covers, and you can take it back.")),
    "1.11.2" to listOf(News(Icons.Rounded.DarkMode, Cat.HEALTH, "Logging after midnight", "The app asks if you mean the day that just ended."), News(Icons.Rounded.SwapVert, Cat.HABITS, "Habits in your order", "Move them up or down under Habits. Streaks stay.")),
    "1.11.1" to listOf(News(Icons.Rounded.RecordVoiceOver, Cat.PROD, "Better with a screen reader", "Every switch, table and heading now has a name.")),
    "1.11" to listOf(News(Icons.Rounded.Spa, Cat.HEALTH, "Lite version", "Simple pages, number boxes instead of sliders and larger text."), News(Icons.Rounded.EventBusy, Cat.SCREEN, "Forgot yesterday?", "Home tells you when yesterday is empty and opens it with one tap."), News(Icons.Rounded.ShoppingBag, Cat.FIN, "What you often buy", "Fills in a new purchase with one tap.")),
    "1.10" to listOf(News(Icons.Rounded.Bolt, Cat.MOOD, "Versus with a code", "Everyone has six digits. Type a friend's and battle over Bluetooth. iPhones too, once their app is out."), News(Icons.Rounded.Restaurant, Cat.NUTR, "Saved meals", "Save what you eat often and add it with one tap."), News(Icons.Rounded.LocalDrink, Cat.PROD, "Your own glass", "Choose how much one tap of water adds."), News(Icons.Rounded.Fingerprint, Cat.FIN, "Lock the app", "With your fingerprint, face or PIN. It's in Settings."), News(Icons.Rounded.EmojiEvents, Cat.HABITS, "Start achievements over", "Clear them in Settings and earn them again."), News(Icons.Rounded.Vibration, Cat.SCREEN, "Vibration switch", "Turn off the small taps under your finger.")),
    "1.9" to listOf(News(Icons.Rounded.Flag, Cat.HEALTH, "Pick every goal", "One category at a time, while you wait for January."), News(Icons.Rounded.QuestionMark, Cat.HABITS, "73 new achievements", "Very odd ones. The rarest only tell you their name."), News(Icons.Rounded.Tune, Cat.PROD, "Tidier settings", "Sorted by what matters most.")),
    "1.8" to listOf(News(Icons.Rounded.Share, Cat.SCREEN, "Share your recaps", "As a picture, for stories, chats or posts.")),
    "1.7" to listOf(News(Icons.Rounded.EmojiEvents, Cat.HABITS, "Achievements", "250 of them, in five rarities."), News(Icons.Rounded.Palette, Cat.SCREEN, "Themes", "Seven colours and six seasons, light and dark."), News(Icons.Rounded.Bolt, Cat.MOOD, "Versus", "Compare your life with a friend's."), News(Icons.Rounded.Widgets, Cat.PROD, "Widgets and tiles", "15 kinds for the home screen."), News(Icons.Rounded.Translate, Cat.FIN, "Romanian", "The whole app in two languages.")),
    "1.5" to listOf(News(Icons.Rounded.Timer, Cat.PROD, "Timer", "For study, workouts and runs."), News(Icons.Rounded.SelfImprovement, Cat.HEALTH, "Breathe", "One calm minute."), News(Icons.Rounded.Search, Cat.SCREEN, "Find anything", "Search at the top of More.")),
    "1.4" to listOf(News(Icons.Rounded.DirectionsRun, Cat.HEALTH, "Runs to the second", "Time, distance and pace fill each other in."), News(Icons.Rounded.Sensors, Cat.NUTR, "Food and screen time", "Read from the phone if you allow it."), News(Icons.Rounded.Apps, Cat.SCREEN, "App icons", "Seven designs in four colourings.")),
    "1.3" to listOf(News(Icons.Rounded.AutoAwesome, Cat.HABITS, "Recaps and Wrapped", "Weeks, months and years as cards."), News(Icons.Rounded.LockClock, Cat.PROD, "Countdown to 2027", "Logging opens on 1 January."), News(Icons.Rounded.NotificationsActive, Cat.MOOD, "One notification a day", "Never more than that.")),
    "1.2" to listOf(News(Icons.Rounded.Tune, Cat.HEALTH, "Sliders", "Log a day without typing."), News(Icons.Rounded.Lightbulb, Cat.PROD, "Plain conclusions", "Every page starts in short."), News(Icons.Rounded.SaveAlt, Cat.FIN, "Automatic backup", "A daily copy in a folder you choose.")),
    "1.1" to listOf(News(Icons.Rounded.Palette, Cat.MOOD, "Colours with a meaning", "Green helps, red hurts."), News(Icons.Rounded.ToggleOn, Cat.HABITS, "Hide a category", "Follow only what you care about.")),
    "1.0" to listOf(News(Icons.Rounded.RocketLaunch, Cat.HEALTH, "The first version", "Seven categories, one Life Score."))) }

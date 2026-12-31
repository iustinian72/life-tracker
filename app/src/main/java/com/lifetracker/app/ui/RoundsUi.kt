package com.lifetracker.app.ui

import android.content.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lifetracker.app.Reminder
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*
import com.lifetracker.app.*
import android.app.*

/*
 * Focus rounds on the phone, the row of tools on Home, and pointers to parts of the app that are easy to miss.
 */

val Store.rounds: Rounds? get() = Rounds.of(pref("rounds"))
/** Orange and teal, or the theme's own two where it has a scene of its own. */ private val FOCUS_C get() = if (OWNED.value) CATS.value[4] else Color(0xFFC2410C); private val REST_C get() = if (OWNED.value) CATS.value[1] else Color(0xFF0F766E)

/** Rings when a part is over, also while the app is closed. Android may bring it a little late, so the notification counts down by itself. */
object RoundBell { const val ACTION = "com.lifetracker.app.ROUND"
    private fun pi(c: Context) = PendingIntent.getBroadcast(c, 8, Intent(c, ReminderReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun read(c: Context) = Rounds.of(c.getSharedPreferences("app", Context.MODE_PRIVATE).getString("ui.rounds", "")!!)
    fun set(c: Context, r: Rounds?) { val am = c.getSystemService(AlarmManager::class.java); val now = System.currentTimeMillis(); val at = r?.next(now); if (at == null) am.cancel(pi(c)) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + 300, pi(c)); show(c, r, false) }
    fun ring(c: Context) { com.lifetracker.app.data.Words.ready(c); val r = read(c) ?: return; val at = r.next(System.currentTimeMillis()); if (at != null) c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + 300, pi(c)); show(c, r, true) }
    private fun show(c: Context, r: Rounds?, loud: Boolean) { val nm = c.getSystemService(NotificationManager::class.java); if (r == null) { nm.cancel(8); nm.cancel(9); return }; if (!Reminder.allowed(c)) return
        nm.createNotificationChannel(NotificationChannel("rounds", tr("Focus rounds"), NotificationManager.IMPORTANCE_LOW)); nm.createNotificationChannel(NotificationChannel("bell", tr("End of a round"), NotificationManager.IMPORTANCE_HIGH))
        val now = System.currentTimeMillis(); val x = r.at(now); val name = if (x.lap == Lap.DONE) "All rounds done" else if (x.lap == Lap.REST) "Break" else "Round ${x.round} of ${r.n}"; val go = PendingIntent.getActivity(c, 8, Intent(c, AppActivity::class.java).putExtra("go", "rounds").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (x.lap == Lap.DONE) nm.cancel(8) else nm.notify(8, Notification.Builder(c, "rounds").setSmallIcon(com.lifetracker.app.R.drawable.ic_fg).setColor((if (x.lap == Lap.WORK) FOCUS_C else REST_C).hashCodeColor()).setContentTitle(tr(name)).setOngoing(true).setContentIntent(go).also { b -> if (r.paused == 0L) b.setUsesChronometer(true).setChronometerCountDown(true).setWhen(now + x.left).setShowWhen(true) else b.setContentText(tr("Paused")) }.build())
        if (loud) nm.notify(9, Notification.Builder(c, "bell").setSmallIcon(com.lifetracker.app.R.drawable.ic_fg).setContentTitle(tr(if (x.lap == Lap.DONE) "All rounds done" else if (x.lap == Lap.REST) "Time for a break" else "Next round")).setContentText(tr(if (x.lap == Lap.DONE) "Tap to add the minutes to your day." else if (x.lap == Lap.REST) "Look out of the window for a moment." else "One thing, until the bell.")).setAutoCancel(true).setTimeoutAfter(120_000).setContentIntent(go).build()) }
    private fun Color.hashCodeColor() = toArgb() }

@Composable private fun clock(run: Boolean): Long { var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(run) { now = System.currentTimeMillis(); while (run) { delay(1000 - System.currentTimeMillis() % 1000); now = System.currentTimeMillis() } }; return now }

/** The rounds as a line with stops: long for work, short for a break. */
@Composable private fun LapLine(n: Int, work: Int, rest: Int, at: Double, m: Modifier = Modifier, on: Color = Color.White) = Canvas(m.fillMaxWidth().height(20.dp).quiet()) { val whole = (n * work + (n - 1) * rest).toFloat(); val r = 7.dp.toPx(); val L = size.width - 2 * r; val y = center.y; val w = 5.dp.toPx(); var t = 0f; fun x(v: Float) = r + L * v / whole
    for (i in 0 until n) { drawLine(on.copy(alpha = .3f), Offset(x(t), y), Offset(x(t + work), y), w, StrokeCap.Round); t += work; if (i < n - 1) { drawLine(on.copy(alpha = .3f), Offset(x(t), y), Offset(x(t + rest), y), w * .4f); t += rest } }
    if (at > 0) drawLine(on, Offset(x(0f), y), Offset(x(whole * at.toFloat()), y), w, StrokeCap.Round); t = 0f; for (i in 0 until n) { drawCircle(on, r * .72f, Offset(x(t), y)); t += work + rest }; drawCircle(on, r * .72f, Offset(x(whole), y)); if (at > 0 && at < 1) drawCircle(on, r, Offset(x(whole * at.toFloat()), y)) }

@Composable fun RoundsScreen() { val ctx = LocalCtx.current; val c = LocalContext.current; val st = ctx.store; val r = st.rounds; val now = clock(r != null && r.paused == 0L); val x = r?.at(now); var ask by remember { mutableStateOf(false) }; val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    var work by rememberSaveable { mutableIntStateOf(st.pref("rd.w").toIntOrNull() ?: 25) }; var rest by rememberSaveable { mutableIntStateOf(st.pref("rd.r").toIntOrNull() ?: 5) }; var n by rememberSaveable { mutableIntStateOf(st.pref("rd.n").toIntOrNull() ?: 4) }
    fun set(v: Rounds?) { st.setPref("rounds", v?.text() ?: ""); RoundBell.set(c, v) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { st.rounds?.let { RoundBell.set(c, it) } }
    LaunchedEffect(x?.lap, x?.round) { if (r != null && r.paused == 0L && x != null && x.at > 1500) { Sound.of(if (x.lap == Lap.WORK) Snd.GO else Snd.REST); hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); if (x.lap == Lap.DONE) ask = true } else if (x?.lap == Lap.DONE) ask = true }
    PageList("Focus") {
        item { val lap = x?.lap; val tint by animateColorAsState(if (lap == Lap.REST) REST_C else FOCUS_C, tween(700), label = "")
            Column(Modifier.rise().fillMaxWidth().clip(R28).background(Brush.linearGradient(listOf(lerp(tint, Color.White, .08f), lerp(tint, Color.Black, .35f)))).padding(20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) { CompositionLocalProvider(LocalContentColor provides Color.White) {
                Txt(if (r == null) "One thing, until the bell" else if (lap == Lap.DONE) "All rounds done" else if (r.paused > 0) "Paused" else if (lap == Lap.REST) "Break" else "Round ${x!!.round} of ${r.n}", T.h2, Color.White)
                Ring(if (x == null) 1.0 else 1 - x.share, Color.White, 230.dp, Color.White.copy(alpha = .22f), 12.dp) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (x == null) "$work:00" else mmss(x.left), T.giant, Color.White, raw = true); Txt(if (r == null) "${n} rounds, ${Fmt.dur((n * work + (n - 1) * rest) / 60.0)} in all" else "${r.worked(now)} min of work", T.small, Color.White, Modifier.widthIn(max = 164.dp), align = TextAlign.Center) } }
                LapLine(r?.n ?: n, r?.work ?: work, r?.rest ?: rest, if (r == null || x == null) 0.0 else x.at.toDouble() / r.whole)
                if (r == null) BigButton("Start", Color.White, tint, icon = Icons.Rounded.PlayArrow) { st.setPref("rd.w", "$work"); st.setPref("rd.r", "$rest"); st.setPref("rd.n", "$n"); set(Rounds(System.currentTimeMillis(), work, rest, n)); Sound.of(Snd.GO); if (!Reminder.allowed(c)) perm.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                else { if (lap == Lap.REST) BigButton("Breathe for a minute", Color.White, tint, icon = Icons.Rounded.Air) { ctx.quick("Breathe") }
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { if (lap == Lap.DONE) BigButton("Finish", Color.White, tint, Modifier.weight(1f), Icons.Rounded.Check) { ask = true } else { BigButton(if (r.paused > 0) "Go on" else "Pause", Color.White.copy(alpha = .2f), Color.White, Modifier.weight(1f), if (r.paused > 0) Icons.Rounded.PlayArrow else Icons.Rounded.Pause) { val t = System.currentTimeMillis(); set(if (r.paused > 0) r.go(t) else r.pause(t)) }
                        if (lap == Lap.REST) BigButton("Skip it", Color.White.copy(alpha = .2f), Color.White, Modifier.weight(1f), Icons.Rounded.SkipNext) { set(r.skip(System.currentTimeMillis())) } else BigButton("Stop", Color.White.copy(alpha = .2f), Color.White, Modifier.weight(1f), Icons.Rounded.Stop) { ask = true } } } } } } }
        if (r == null) { item { @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { PACES.forEach { p -> Pill(p.label, work == p.work && rest == p.rest && n == p.n, FOCUS_C, icon = null) { work = p.work; rest = p.rest; n = p.n; Sound.of(Snd.TICK) } } }; PACES.firstOrNull { it.work == work && it.rest == rest && it.n == n }?.let { Txt(it.text, T.small, pal.dim, Modifier.padding(8.dp)) } }
            item { Panel(pad = 16.dp) { SlideRow("Work", work.toDouble(), 90.0, 5.0, FOCUS_C, { "${Fmt.n0(it)} min" }, 5.0, icon = Icons.Rounded.MenuBook) { work = it.toInt() }; Spacer(Modifier.height(12.dp)); SlideRow("Break", rest.toDouble(), 30.0, 1.0, REST_C, { "${Fmt.n0(it)} min" }, 1.0, icon = Icons.Rounded.Coffee) { rest = it.toInt() }; Spacer(Modifier.height(12.dp)); SlideRow("Rounds", n.toDouble(), 8.0, 1.0, FOCUS_C, { Fmt.n0(it) }, 1.0, icon = Icons.Rounded.Repeat) { n = it.toInt() } } } }
        item { Panel(pad = 8.dp) { LinkRow("Breathe", "Six slow breaths, one minute", Icons.Rounded.Air, REST_C) { ctx.quick("Breathe") }; LinkRow("Lock in", "Only the clock and your one thing", Icons.Rounded.CenterFocusStrong, Color(0xFF2458FF)) { ctx.lockIn() }; LinkRow("Stopwatch", "For study, workouts and runs", Icons.Rounded.Timer, Cat.HEALTH.c) { ctx.quick("Timer") } } }
    }
    if (ask && r != null) { val min = r.worked(System.currentTimeMillis()); Sheet(if (x?.lap == Lap.DONE) "Well done" else "Stop here?", { ask = false }, Icons.Rounded.CheckCircle) { Txt(if (min == 1) "1 minute" else "$min minutes", T.giant); val on = Cat.PROD in ctx.cats && min >= 1; Txt(if (on) "Where should they go?" else "Nothing is logged, because Productivity is switched off.".takeIf { min >= 1 } ?: "Too short to count.", T.body, pal.dim)
        fun end() { (min / r.work).let { if (it > 0) st.mark("round", it) }; ask = false; set(null) }
        if (on) { listOf(Clock.SCHOOL to "School study", Clock.OUTSIDE to "Study outside school").forEach { (k, t) -> BigButton(t, Cat.PROD.c, Cat.PROD.on, icon = Icons.Rounded.Add) { val ms = min * 60_000L; end(); st.mark("timer"); ctx.undoable("$t: ${Fmt.dur(min / 60.0)} added") { ctx.log(ctx.today) { k.add(it, ms) ?: it } } } }; BigButton("Only finish", pal.sunk, pal.ink, icon = null) { end() } } else BigButton("Finish", icon = Icons.Rounded.Check) { end() }
        if (x?.lap != Lap.DONE) TextButton({ ask = false }, Modifier.fillMaxWidth()) { Txt("Keep going", T.h3, pal.go) } } } }

// ---------- tools on Home ----------
/** The things people look for and don't find: focus rounds, a minute of breathing, a question, the big screen. */
@Composable fun ToolRow(ctx: Ctx) { if (!ctx.home("tools") || ctx.store.edition == Edition.PICO) return; val r = ctx.store.rounds; val now = clock(r != null && r.paused == 0L); val x = r?.at(now)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        Tool(if (x == null) "Focus" else if (x.lap == Lap.DONE) "Done" else mmss(x.left), Icons.Rounded.Timelapse, if (x?.lap == Lap.REST) REST_C else FOCUS_C, x != null) { ctx.nav.go(Page.Sub("Focus")) }
        Tool("Breathe", Icons.Rounded.Air, REST_C) { ctx.quick("Breathe") }
        if (Cat.FIN in ctx.cats && ctx.snap.money.known) Tool("Can I afford it?", Icons.Rounded.ShoppingCart, Cat.FIN.c) { ctx.quick("Afford") }
        Tool("Ask", Icons.Rounded.QuestionAnswer, if (OWNED.value) Cat.HEALTH.c else Color(0xFF6D2FC0)) { ctx.nav.go(Page.Sub("Ask your days")) }
        if (!ctx.store.demo && !Computer.paired(ctx.store)) Tool("On your PC", Icons.Rounded.Computer, if (OWNED.value) Cat.PROD.c else Color(0xFF2468D8)) { ctx.nav.go(Page.Sub("Connect a computer")) }
    } }
@Composable private fun Tool(t: String, i: ImageVector, c: Color, on: Boolean = false, go: () -> Unit) = Row(Modifier.heightIn(min = 48.dp).tap(CircleShape, give = .93f, onClick = go).background(if (on) c else pal.card).semantics(true) { role = Role.Button }.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) Color.White.copy(alpha = .22f) else c), Alignment.Center) { Icon(i, null, Modifier.size(20.dp), tint = Color.White) }; Txt(t, T.h3, if (on) Color.White else pal.ink, Modifier.padding(start = 8.dp), 1) }

// ---------- pointers ----------
private class Pointer(val key: String, val title: String, val text: String, val button: String, val icon: ImageVector, val c: Color, val now: Boolean, val go: () -> Unit)
/** One part of the app at a time, when it is useful, and never twice. At most one every two days. */
@Composable fun PointerCard(ctx: Ctx) { val st = ctx.store; if (st.demo || !ctx.home("pointers") || st.edition == Edition.PICO) return; val n = ctx.e.daysLogged; val day = st.day(ctx.today); val last = st.pref("ptr.at").toIntOrNull() ?: 0; val open = st.pref("ptr.on")
    val l = listOf(
        Pointer("breathe", "A minute for yourself?", "Six slow breaths. The circle shows you when.", "Breathe", Icons.Rounded.Air, REST_C, (day.mood ?: 10.0) <= 4) { ctx.quick("Breathe") },
        Pointer("widgets", "Log without opening the app", "Mood, water and habits work right on your home screen.", "See the widgets", Icons.Rounded.Widgets, Cat.PROD.c, n >= 3) { ctx.nav.go(Page.Sub("Widgets")) },
        Pointer("pc", "Your days on a big screen", "Life Tracker Studio for Windows and Linux is free. Years on one line, charts for everything, a laboratory. It stays in step with this phone over your own Wi-Fi.", "Show me", Icons.Rounded.Computer, Color(0xFF2468D8), n >= 5 && !Computer.paired(st)) { ctx.nav.go(Page.Sub("Connect a computer")) },
        Pointer("rounds", "Studying today?", "Focus in rounds with breaks. The minutes go into your day by themselves.", "Open Focus", Icons.Rounded.Timelapse, FOCUS_C, n >= 2 && Cat.PROD in ctx.cats) { ctx.nav.go(Page.Sub("Focus")) },
        Pointer("face", "This could be your face", "Over 50 pixel characters, frames and backgrounds wait for your profile.", "Choose one", Icons.Rounded.Face, Color(0xFF8B3FD6), n >= 4 && ctx.data.prefs["pf.face"].isNullOrEmpty()) { ctx.nav.go(Page.Sub("Customize")) },
        Pointer("ask", "Ask your own days", "How is my mood after a good night? Two averages, every day as a dot.", "Ask something", Icons.Rounded.QuestionAnswer, Color(0xFF6D2FC0), n >= 14) { ctx.nav.go(Page.Sub("Ask your days")) },
        Pointer("letters", "Write to yourself", "A letter that stays closed until the day you choose.", "Write one", Icons.Rounded.MarkunreadMailbox, Color(0xFF3A4C8F), n >= 10) { ctx.nav.go(Page.Sub("Letters")) },
        Pointer("auto", "Let the phone fill it in", "Steps, sleep and screen time can arrive by themselves.", "Connect", Icons.Rounded.Sensors, Cat.HEALTH.c, n >= 2 && !st.phoneOn && !st.usageOn) { ctx.nav.go(Page.Sub("Sensors")) },
        Pointer("self", "Habits that tick themselves", "8,000 steps, in bed by 23:00: the app can see that and tick it for you.", "Set one up", Icons.Rounded.AutoMode, Cat.HABITS.c, n >= 6 && ctx.data.habitSlots(ctx.today).isNotEmpty()) { ctx.nav.go(Page.Sub("Habits")) },
    )
    val p = l.firstOrNull { it.key == open && st.pref("ptr.${it.key}") != "1" } ?: if (ctx.today - last < 2) null else l.firstOrNull { it.now && st.pref("ptr.${it.key}") != "1" }; if (p == null) return
    LaunchedEffect(p.key) { if (open != p.key) { st.setPref("ptr.on", p.key); st.setPref("ptr.at", "${ctx.today}") } }
    Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).clip(CircleShape).background(p.c), Alignment.Center) { Icon(p.icon, null, Modifier.pop().size(27.dp), tint = Color.White) }; Txt(p.title, T.h2, m = Modifier.weight(1f).padding(horizontal = 12.dp)); RoundBtn(Icons.Rounded.Close, "Hide", Color.Transparent, pal.dim, 40.dp) { st.setPref("ptr.${p.key}", "1") } }
        Txt(p.text, T.body, pal.dim, Modifier.padding(top = 8.dp, bottom = 12.dp)); BigButton(p.button, p.c, icon = Icons.AutoMirrored.Rounded.ArrowForward) { st.setPref("ptr.${p.key}", "1"); p.go() } } }

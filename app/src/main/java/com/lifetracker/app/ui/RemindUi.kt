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

/*
 * Reminders in one place: the evening one, one for each habit, a try that shows whether they get through, and what to do on
 * phones that hold them back to save power.
 */

/** What to change on phones that stop apps in the background. The names of the menus differ a little between versions. */
private fun batteryHelp(): Pair<String, String> { val m = android.os.Build.MANUFACTURER.lowercase()
    return when { "samsung" in m -> "Samsung" to "Settings, Battery, Background usage limits, Never auto sleeping apps: add Life Tracker."
        listOf("xiaomi", "redmi", "poco").any { it in m } -> "Xiaomi" to "On the app's info page turn on Autostart, and set Battery saver to No restrictions."
        listOf("huawei", "honor").any { it in m } -> "Huawei" to "Settings, Battery, App launch: switch Life Tracker to manual and allow all three."
        listOf("oneplus", "oppo", "realme").any { it in m } -> "OnePlus, Oppo and Realme" to "On the app's info page open Battery usage and allow background activity."
        "vivo" in m -> "Vivo" to "Settings, Battery, Background power use: allow Life Tracker."
        else -> "Most phones" to "On the app's info page open Battery and choose Unrestricted." } }
private fun openInfo(c: Context) = c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", c.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
private fun saving(c: Context) = !c.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

@Composable fun RemindersScreen() {
    val ctx = LocalCtx.current; val c = LocalContext.current; var rem by remember { mutableIntStateOf(Reminder.minutes(c)) }; var clock by remember { mutableStateOf(false) }; var ed by remember { mutableStateOf<Int?>(null) }
    var seen by remember { mutableIntStateOf(0) }; LifecycleResumeEffect(Unit) { seen++; onPauseOrDispose {} }
    var then by remember { mutableStateOf<(() -> Unit)?>(null) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) then?.invoke() else ctx.say("Allow notifications in Android settings to use reminders"); then = null }
    fun allowed(f: () -> Unit) { if (Reminder.allowed(c)) f() else { then = f; perm.launch(android.Manifest.permission.POST_NOTIFICATIONS) } }
    fun remind(m: Int) { rem = m; Reminder.set(c, m) }
    var nudges by remember { mutableStateOf(Reminder.habits(c)) }; val slots = ctx.data.habitSlots(ctx.today)
    val plain = LocalPlain.current; var flies by remember { mutableStateOf(!plain && com.lifetracker.app.Cues.voices(c) != Voices.OFF) }
    PageList("Reminders") {
        if (Reminder.missed(c) > 0) item { MissedNote(ctx) { seen++ } }
        if (!plain) item { VoicePanel(ctx, rem >= 0) { v -> Pending.all.remove("remind"); if (v == Voices.OFF) { com.lifetracker.app.Cues.setVoices(c, v); flies = false; ctx.store.replan() } else allowed { com.lifetracker.app.Cues.setVoices(c, v); flies = true; if (rem < 0) remind(Reminder.USUAL); ctx.store.replan() } } }
        item { Panel {
            if (!flies) Toggle("Evening reminder", rem >= 0, sub = "One a day at most, and none once you've logged", icon = Icons.Rounded.NotificationsActive) { on -> Pending.all.remove("remind"); if (!on) remind(-1) else allowed { remind(Reminder.USUAL) } } else { Txt("In the evening", T.h2); Txt(if (rem == Reminder.USUAL) "Comes a little after the time you usually write the day down." else "Comes at the time you set.", T.small, pal.dim) }
            if (rem >= 0) { SlideRow("Time", Pending.value("remind", rem.toDouble()), 1435.0, 5.0, pal.btn, { Fmt.clock(it / 60) }, 960.0, icon = Icons.Rounded.Alarm, exact = { clock = true }) { x -> Pending.put("remind", x, rem.toDouble(), false) { remind(x.toInt()) } }
                if (!LocalPlain.current) { Spacer(Modifier.height(12.dp)); Txt("What it may tell you", T.h3, pal.dim); Spacer(Modifier.height(8.dp)); var no by remember { mutableStateOf(Reminder.off(c)) }
                    @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { NOTE_KINDS.forEach { (k, l) -> Pill(l, k !in no, icon = if (k in no) Icons.Rounded.Close else Icons.Rounded.Check) { no = if (k in no) no - k else no + k; Reminder.setOff(c, no) } } } } }
        } }
        if (Cat.HABITS in ctx.cats && slots.isNotEmpty()) item { Panel(pad = 14.dp) {
            Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) { Bullet(Cat.HABITS, 34.dp); Column(Modifier.padding(start = 12.dp)) { Txt("One habit at a time", T.h2); Txt("Only comes when it isn't ticked yet", T.small, pal.dim) } }
            slots.forEach { h -> val n = nudges.firstOrNull { it.slot == h }; val name = ctx.data.habitName(h, ctx.today)
                Row(Modifier.fillMaxWidth().tap(R20, give = .98f) { ed = h }.semantics(true) { role = Role.Button }.padding(horizontal = 4.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconFor(name) ?: Icons.Rounded.Grade, null, Modifier.size(24.dp), tint = Cat.HABITS.mark); Txt(name, T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp), max = 1)
                    if (n == null) Txt("Off", T.small, pal.dim) else Txt(Fmt.clock(n.min / 60.0), T.h3, Cat.HABITS.mark); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } }
        } }
        item { TryPanel(ctx, seen) { allowed(it) } }
        item { val (who, what) = batteryHelp(); val tight = remember(seen) { runCatching { saving(c) }.getOrDefault(false) }
            Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.BatterySaver, size = 42.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt("If they come late or never", T.h2); Txt(if (tight) "This phone may hold them back to save power." else "This phone lets the app work in the background.", T.small, pal.dim) } }
                Spacer(Modifier.height(10.dp)); Txt(who, T.h3); Txt(what, T.body, pal.dim); Spacer(Modifier.height(12.dp)); BigButton("Open the app's info page", pal.sunk, pal.ink, icon = Icons.Rounded.Settings) { runCatching { openInfo(c) }.onFailure { ctx.say("Open Android settings and look for Life Tracker under Apps") } } } }
    }
    if (clock) ClockSheet("Reminder time", rem, clear = false, onClose = { clock = false }) { it?.let { m -> remind(m) }; clock = false }
    ed?.let { h -> val now = nudges.firstOrNull { it.slot == h }; ClockSheet(ctx.data.habitName(h, ctx.today), now?.min ?: (18 * 60), Cat.HABITS.c, Cat.HABITS.on, clear = now != null, onClose = { ed = null }) { m -> ed = null; if (m == null) { Reminder.habit(c, h, null); nudges = Reminder.habits(c) } else allowed { Reminder.habit(c, h, m); nudges = Reminder.habits(c); ctx.say("Every day at ${Fmt.clock(m / 60.0)}, unless it's ticked") } } }
}

/** A real one, sent in a minute. It shows whether this phone lets them through. */
@Composable private fun TryPanel(ctx: Ctx, seen: Int, allow: (() -> Unit) -> Unit) { val c = LocalContext.current; var k by remember { mutableIntStateOf(0) }; val (asked, came) = remember(k, seen) { Reminder.trial(c) }; var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val waits = asked > 0 && came == 0L && now - asked < 180_000; LaunchedEffect(asked, came) { while (Reminder.trial(c).let { it.first > 0 && it.second == 0L } && System.currentTimeMillis() - asked < 185_000) { delay(1000); now = System.currentTimeMillis(); k++ }; now = System.currentTimeMillis() }
    val lost = asked > 0 && came == 0L && !waits; val t = if (came > 0) tone(5) else if (lost) tone(1) else null
    Panel(color = t?.soft ?: pal.card, on = t?.text ?: pal.ink) { Row(verticalAlignment = Alignment.CenterVertically) { if (waits) Ring(((now - asked) / 60_000.0).coerceIn(0.0, 1.0), pal.go, 42.dp, w = 5.dp) { Icon(Icons.Rounded.HourglassTop, null, Modifier.size(20.dp), tint = pal.go) } else Icon(if (came > 0) Icons.Rounded.MarkEmailRead else if (lost) Icons.Rounded.NotificationsOff else Icons.Rounded.Send, null, Modifier.pop(came).size(38.dp), tint = t?.text ?: pal.go)
            Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(if (waits) "On its way" else if (came > 0) "Reminders get through" else if (lost) "It didn't arrive" else "Try it", T.h2); Txt(if (waits) "Lock the phone and wait a minute." else if (came > 0) "The last try came after ${max(1, ((came - asked) / 60_000.0).roundToInt())} min." else if (lost) "This phone held it back. The note below helps." else "One reminder in a minute, sent like the real ones.", T.small) } }
        if (!waits) { Spacer(Modifier.height(12.dp)); BigButton(if (asked > 0) "Try again" else "Send one in a minute", if (t == null) pal.btn else t.text, if (t != null && pal.dark) pal.card else Color.White, icon = Icons.Rounded.Send) { allow { Reminder.test(c); k++; now = System.currentTimeMillis() } } } } }

/** The phone kept an evening reminder back. Shown once on Home, and here until somebody looked. */
@Composable fun MissedNote(ctx: Ctx, home: Boolean = false, done: () -> Unit = {}) { val c = LocalContext.current; var n by remember { mutableIntStateOf(Reminder.missed(c)) }; if (n == 0 || ctx.store.demo) return; val t = tone(2)
    Panel(color = t.soft, on = t.text, pad = 14.dp, onClick = if (home) ({ ctx.nav.go(Page.Sub("Reminders")) }) else null) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.NotificationsOff, null, Modifier.pop().size(34.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Your reminder didn't come", T.h2); Txt(if (n == 1) "Your phone held the last one back. There is a way to stop that." else "Your phone held $n of them back. There is a way to stop that.", T.small) }; RoundBtn(Icons.Rounded.Close, "Hide", Color.Transparent, t.text, 42.dp) { Reminder.forgive(c); n = 0; done() } } } }

/** How much may come, and what it would really say to you. */
@Composable private fun VoicePanel(ctx: Ctx, on: Boolean, set: (Voices) -> Unit) { val c = LocalContext.current; var now by remember(on) { mutableStateOf(com.lifetracker.app.Cues.voices(c)) }; var live by remember { mutableStateOf(ctx.store.pref("live") == "1") }
    Panel { Txt("From your flight", T.h2); Txt("Never at night, never because of a missed day alone, and never more than this.", T.small, pal.dim); Spacer(Modifier.height(12.dp)); Voices.entries.forEach { v -> val x = v == now; Row(Modifier.fillMaxWidth().tap(R16, give = .98f) { now = v; set(v) }.background(if (x) pal.sunk else Color.Transparent).semantics(true) { role = Role.RadioButton; selected = x }.padding(12.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(18.dp).border(1.5.dp, if (x) pal.go else pal.line, CircleShape), Alignment.Center) { if (x) Box(Modifier.size(9.dp).background(pal.go, CircleShape)) }; Column(Modifier.padding(start = 12.dp)) { Txt(v.label, T.h3); Txt(v.text, T.small, pal.dim) } } }
        val l = remember(ctx.snap, now) { plan3(ctx.snap, CueSetup(now)).filter { it.day <= ctx.today + 1 }.take(4) }; if (l.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Txt("The next ones, just as they will come", T.small, pal.dim); l.forEach { q -> Column(Modifier.fillMaxWidth().padding(top = 8.dp).background(pal.sunk, R16).padding(13.dp)) { Row { Txt(if (q.day == ctx.today) "Today" else "Tomorrow", T.tiny, pal.dim, Modifier.weight(1f)); Txt(Fmt.clock(q.min / 60.0), T.tiny, pal.dim) }; Txt(q.title, T.h3); Txt(q.text, T.small, pal.dim); if (q.part >= 0) { val b = remember(q) { com.lifetracker.app.Cues.course(q.part, q.sub, q.marks) }; Image(b.asImageBitmap(), null, Modifier.fillMaxWidth().padding(top = 9.dp)) } } } }
        if (ctx.data.conquest() != null && now != Voices.OFF) { Spacer(Modifier.height(12.dp)); Toggle("The flight on the lock screen", live, sub = "A quiet card that stays: how far you are and what today asks", icon = Icons.Rounded.RocketLaunch) { live = it; ctx.store.setPref("live", if (it) "1" else ""); ctx.store.replan() } } } }

/** Asked once, on Home, when a flight has begun and nobody has said yet how much may come. */
@Composable fun VoiceAsk(ctx: Ctx) { val c = LocalContext.current; if (ctx.store.demo || ctx.store.pref("voiceask").isNotEmpty() || com.lifetracker.app.Cues.chosen(c)) return
    fun yes() { com.lifetracker.app.Cues.setVoices(c, Voices.NORMAL); if (Reminder.minutes(c) < 0) Reminder.set(c, Reminder.USUAL); ctx.store.setPref("voiceask", "1"); ctx.store.replan(); ctx.say("You can change it under Reminders") }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) yes() else ctx.store.setPref("voiceask", "0") }
    Panel(pad = 16.dp) { Txt("May the flight speak up?", T.h2); Txt("In the morning what today asks for, in the evening how it went. Never at night, and never to make you feel bad.", T.body, pal.dim, Modifier.padding(top = 4.dp, bottom = 12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BigButton("Not now", pal.sunk, pal.ink, Modifier.weight(1f), null) { ctx.store.setPref("voiceask", "0") }; BigButton("Yes, please", m = Modifier.weight(1f), icon = null) { if (Reminder.allowed(c)) yes() else perm.launch(android.Manifest.permission.POST_NOTIFICATIONS) } } } }

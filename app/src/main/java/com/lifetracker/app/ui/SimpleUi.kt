package com.lifetracker.app.ui

import android.net.Uri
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Store
import com.lifetracker.app.data.SafeCopy
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

// ---------- what a change just achieved ----------
/** Compares a day before and after a change. Returns the biggest thing that was finished by it, if any. */
fun win(ctx: Ctx, day: Int, a: DayLog, b: DayLog): Cheer? { val d = ctx.data; val cats = ctx.cats; fun g(k: String) = d.goal(k, day)?.takeIf { it > 0 }
    val names = (0 until HABIT_SLOTS).filter { d.habitName(it, day).isNotBlank() }
    fun full(l: DayLog): Boolean { val t = cats.map { filled(l, it, names.size, d) }; return t.sumOf { it.second } > 0 && t.all { it.first == it.second } }
    fun cross(goal: Double?, x: (DayLog) -> Double?) = goal != null && (x(b) ?: 0.0) >= goal - 1e-9 && (x(a) ?: 0.0) < goal - 1e-9
    if (full(b) && !full(a)) return Cheer(called("Day complete", d.name), "Every field is filled in. That's all it takes.", Icons.Rounded.EmojiEvents, YES, true, if (day == ctx.today) logStreak(ctx) else 0, whole = true)
    if (Cat.HABITS in cats && names.any { it in b.habits } && b.habits.size > a.habits.size && names.all { it in b.habits || it in b.off } && !names.all { it in a.habits || it in a.off }) return Cheer(called("All habits done", d.name), if (names.size == 1) "One for one." else "${names.size} out of ${names.size}.", Icons.Rounded.CheckCircle, Cat.HABITS.c, true)
    fun ex(l: DayLog) = if (l.workoutMin == null && l.runMinutes == null) null else (l.workoutMin ?: 0) + (l.runMinutes ?: 0.0)
    fun st(l: DayLog) = if (l.school == null && l.outside == null) null else ((l.school ?: 0) + (l.outside ?: 0)).toDouble()
    val sg = ((g(G.SCHOOL) ?: 0.0) + (g(G.OUTSIDE) ?: 0.0)).takeIf { it > 0 }
    if (cross(g(G.STEPS)) { it.steps }) return Cheer("Step goal reached", "${Fmt.n0(b.steps!!)} steps", Icons.AutoMirrored.Rounded.DirectionsWalk, Cat.HEALTH.c)
    if (cross(g(G.EXER)?.times(60), ::ex)) return Cheer("Exercise goal reached", Fmt.dur(ex(b)!! / 60) + " of movement", Icons.Rounded.FitnessCenter, Cat.HEALTH.c)
    if (cross(g(G.WATER)) { it.water }) return Cheer("Water goal reached", "${Fmt.n0(b.water!!)} ml", Icons.Rounded.WaterDrop, Cat.PROD.c)
    if (cross(sg?.times(60), ::st)) return Cheer("Study goal reached", Fmt.dur(st(b)!! / 60) + " of study", Icons.AutoMirrored.Rounded.MenuBook, Cat.PROD.c)
    if (cross(g(G.FOCUS)) { it.focus }) return Cheer("Focus goal reached", "${Fmt.n0(b.focus!!)}% focused", Icons.Rounded.CenterFocusStrong, Cat.PROD.c)
    fun slept(l: DayLog) = if (l.bed != null && l.wake != null) Night.slept(day, l.bed, l.wake) else null
    val lo = g(G.SLEEP_MIN); val hi = g(G.SLEEP_MAX); fun good(l: DayLog) = slept(l)?.let { lo != null && it >= lo && (hi == null || it <= hi) } == true
    if (good(b) && !good(a)) return Cheer("Good night's sleep", Fmt.dur(slept(b)!!), Icons.Rounded.Bedtime, Cat.HEALTH.c)
    if (b.counter == 0 && a.counter != 0) return Cheer("Clean day", "Zero times. Well done.", Icons.Rounded.VerifiedUser, YES)
    // a whole category just got filled in
    cats.firstOrNull { c -> val (x, n) = filled(b, c, names.size, d); n > 1 && x == n && filled(a, c, names.size, d).first < n }?.let { return Cheer("${it.label} done", "Every field filled in", it.icon, it.c) }
    return null }
/** Logging streak including today, even while the numbers are still being worked out. */
fun logStreak(ctx: Ctx) = ctx.e.streakNow(Streak.LOG) + if (ctx.e.logged[ctx.e.ti]) 0 else 1

// ---------- today, what would help ----------
@Composable fun BoostCard(ctx: Ctx, l: List<Boost>) { var play by remember { mutableStateOf(false) }
    if (l.isNotEmpty()) Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Biggest wins left today", T.h3, pal.dim, Modifier.weight(1f).padding(start = 4.dp)); InfoDot("Biggest wins") }
        l.forEach { b -> Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Sym(iconFor(b.key) ?: b.cat.icon, b.cat.mark, 38.dp); Txt(b.text, T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp)); LevelTag("+${Fmt.n1(b.gain)}", 5, T.h3, "") } }
        Spacer(Modifier.height(8.dp)); BigButton("Try it with sliders", pal.sunk, pal.ink, icon = Icons.Rounded.Tune) { play = true; ctx.store.mark("whatif") } }
    if (play) PlaySheet(ctx) { play = false } }

/** Move the day around and watch the score. Nothing is saved. */
@Composable fun PlaySheet(ctx: Ctx, close: () -> Unit) { val real = ctx.store.day(ctx.today); var l by remember { mutableStateOf(real) }; val a = ctx.data; val e = ctx.e; val cur = e[S.LIFE][e.ti]; var v by remember { mutableDoubleStateOf(cur) }; fun g(k: String) = a.goal(k, ctx.today)
    LaunchedEffect(l) { v = withContext(Dispatchers.Default) { whatIf(a, ctx.today, l) } }
    val d = v - cur; val lv = Level.score(v, e.target(null))
    Sheet("What if?", close, Icons.Rounded.Tune) { Row(verticalAlignment = Alignment.CenterVertically) { Ring(v / 100, if (lv > 0) tone(lv).fill else pal.line, 96.dp, w = 9.dp) { Count(v, T.huge) }; Column(Modifier.padding(start = 16.dp)) { Txt(if (!d.ok || abs(d) < .5) "Your day as it is" else if (d > 0) "${Fmt.n0(d)} points more" else "${Fmt.n0(-d)} points less", T.h2, if (d.ok && d >= .5) tone(5).text else if (d.ok && d <= -.5) tone(1).text else pal.ink); Txt("Slide and see. Nothing is saved.", T.small, pal.dim) } }
        val h = Cat.HEALTH; if (h in ctx.cats) CompositionLocalProvider(LocalTint provides h.mark) { SlideRow("Steps", l.steps, 20000.0, 250.0, h.c, { Fmt.n0(it) }, level = { Level.higher(it, g(G.STEPS) ?: NA) }, goal = g(G.STEPS)) { x -> l = l.copy(steps = x) }
            SlideRow("Exercise", l.workoutMin?.toDouble(), 180.0, 5.0, h.c, { Fmt.dur(it / 60) }, goal = g(G.EXER)?.times(60)) { x -> l = l.copy(workout = true, workoutMin = x.toInt()) } }
        if (Cat.NUTR in ctx.cats) CompositionLocalProvider(LocalTint provides Cat.PROD.mark) { SlideRow("Water", l.water, 4000.0, 50.0, Cat.PROD.c, { Fmt.n0(it) + " ml" }, level = { Level.higher(it, g(G.WATER) ?: NA) }, goal = g(G.WATER)) { x -> l = l.copy(water = x) } }
        if (Cat.PROD in ctx.cats) CompositionLocalProvider(LocalTint provides Cat.PROD.mark) { SlideRow("Study", if (l.school == null && l.outside == null) null else ((l.school ?: 0) + (l.outside ?: 0)).toDouble(), 480.0, 5.0, Cat.PROD.c, { Fmt.dur(it / 60) }) { x -> l = l.copy(school = null, outside = x.toInt()) }; SlideRow("Focus", l.focus, 100.0, 5.0, Cat.PROD.c, { Fmt.n0(it) + "%" }, level = { Level.higher(it, g(G.FOCUS) ?: NA) }, goal = g(G.FOCUS)) { x -> l = l.copy(focus = x) } }
        if (Cat.SCREEN in ctx.cats) CompositionLocalProvider(LocalTint provides Cat.SCREEN.mark) { SlideRow("Phone", l.phone?.toDouble(), 600.0, 5.0, Cat.SCREEN.c, { Fmt.dur(it / 60) }, level = { Level.lower(it / 60, g(G.PHONE) ?: NA) }, goal = g(G.PHONE)?.times(60)) { x -> l = l.copy(phone = x.toInt()) } }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { BigButton("Start over", pal.sunk, pal.ink, Modifier.weight(1f), Icons.Rounded.RestartAlt) { l = real }; BigButton("Close", m = Modifier.weight(1f), icon = Icons.Rounded.Check) { close() } } } }

// ---------- studies ----------
@Composable fun StudyOfDay(s: Study, head: String, action: String? = null, onAction: () -> Unit = {}) { var open by rememberSaveable(s.title) { mutableStateOf(false) }; val c = s.cat?.c ?: pal.btn; val k = s.cat?.mark ?: pal.go
    Panel(pad = 0.dp, onClick = { open = !open }) { Row(Modifier.fillMaxWidth().background(c).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Science, null, Modifier.size(28.dp), tint = Color.White); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(head, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), Color.White); Txt(s.title, T.h2, Color.White) } }
        Column(Modifier.padding(16.dp).animateContentSize(spring(.85f, 380f)), Arrangement.spacedBy(12.dp)) { Txt(s.found, T.body)
            Row(Modifier.fillMaxWidth().clip(R20).background(k.copy(alpha = if (pal.dark) .2f else .1f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Lightbulb, null, Modifier.size(24.dp), tint = k); Txt(s.todo, T.h3, m = Modifier.padding(start = 12.dp)) }
            if (open) { if (s.limit.isNotEmpty()) Txt("Good to know: ${s.limit}", T.small, pal.dim); Txt("Source: ${s.source}", T.small, pal.dim) }
            Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (open) "Show less" else "Source and limits", T.small, k, Modifier.weight(1f)); if (action != null) Row(Modifier.tap(CircleShape, give = .9f, onClick = onAction).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(action, T.h3, k); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = k) } } } } }

@Composable fun StudiesScreen() { val ctx = LocalCtx.current; var f by rememberSaveable { mutableStateOf("All") }; val opts = listOf("All", "Tracking") + ctx.cats.map { it.short }; val today = studyOf(ctx.today, ctx.cats)
    val l = studiesFor(ctx.cats).filter { f == "All" || (if (f == "Tracking") it.cat == null else it.cat?.short == f) }
    PageList("Studies") { item { Txt("From real published research. Each says what was found, what to try and where the limits are.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        item { Tabs(opts, f) { f = it } }; val cat = ctx.cats.firstOrNull { it.short == f }; if (cat != null || f == "Tracking") item(key = "why$f") { Panel(color = pal.sunk, pad = 16.dp) { Row { Icon(Icons.Rounded.School, null, Modifier.size(22.dp), tint = cat?.mark ?: pal.go); Column(Modifier.padding(start = 12.dp)) { Txt("Why it matters", T.h3); Txt(WHY.getValue(cat).let { if (ctx.data.counterOn) it else it.substringBefore(" The counter records") }, T.small, pal.dim) } } } }
        items(l.sortedByDescending { it == today }, key = { it.title }) { StudyOfDay(it, if (it == today) "Study of the day" else it.cat?.label ?: "Tracking and goals") } } }

// ---------- short versions ----------
/** First tab of a category: conclusions, then each stat. */
fun LazyListScope.catShort(ctx: Ctx, c: Cat, open: (S) -> Unit) { val e = ctx.e; val cards = !ctx.store.lite && c != Cat.HABITS && c != Cat.FIN
    item(key = "brief") { if (ctx.store.lite) LiteSays(c) else BriefCard(ctx.snap.say.of(c), title = "In short") }
    if (c != Cat.HABITS && !cards) item(key = "lines") { Panel(pad = 14.dp) { Txt(if (e.li == e.ti) "Today" else "Yesterday", T.h3, pal.dim, Modifier.padding(start = 4.dp)); ctx.mets(c).filter { e[it][e.li].ok || it in listOf(S.SLEEP, S.STEPS, S.KCAL, S.WATER, S.STUDY, S.FOCUS, S.MOOD, S.SOCIAL, S.SCREEN, S.COUNTER, S.SPENT) }.forEach { s -> val v = e[s][e.li]; KV(s.label, if (s == S.WORKOUT || s == S.PARTNER) (if (v > 0) "Yes" else "No") else Fmt.stat(s, v), goalText(ctx, s).takeIf { it.isNotEmpty() && it != "not set" }?.let { "Goal: $it" }, e.level(s, v, e.li)) { open(s) } } } }
    item(key = "log") { BigButton(if (e.logged[e.ti]) "Update today" else "Log today", c.c, icon = Icons.Rounded.EditNote) { ctx.nav.go(Page.Log(ctx.today)) } }
    if (!cards) return; val (used, rest) = ctx.mets(c).partition { ctx.snap.ins.trends[it.ordinal].days > 0 }; items(used, key = { "m" + it.name }) { s -> MetricCard(ctx, s, c) { open(s) } }
    if (rest.isNotEmpty()) item(key = "unused") { Panel(color = pal.sunk, pad = 16.dp) { Txt("Not logged yet", T.h3); @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.padding(top = 8.dp), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(8.dp)) { rest.forEach { s -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(iconFor(s.label) ?: Icons.Rounded.Tag, null, Modifier.size(18.dp), tint = c.mark); Txt(s.label, T.small, pal.dim, Modifier.padding(start = 6.dp)) } } } } } }

// ---------- goals with sliders ----------
class GoalRange(val from: Double, val to: Double, val step: Double)
fun goalRange(g: GoalDef) = when (g.key) { G.SLEEP_MIN, G.SLEEP_MAX -> GoalRange(5.0, 12.0, .25); G.BED -> GoalRange(1200.0, 1620.0, 5.0); G.WAKE -> GoalRange(240.0, 720.0, 5.0); G.STEPS -> GoalRange(1000.0, 25000.0, 500.0); G.EXER -> GoalRange(0.0, 4.0, .25); G.RUN -> GoalRange(0.0, 200.0, 5.0); G.WEIGHT -> GoalRange(40.0, 120.0, .5)
    G.KCAL -> GoalRange(1000.0, 5000.0, 25.0); G.CARBS -> GoalRange(0.0, 600.0, 5.0); G.PROTEIN, G.FATS -> GoalRange(0.0, 300.0, 5.0); G.WATER -> GoalRange(500.0, 5000.0, 100.0); G.FOCUS -> GoalRange(10.0, 100.0, 5.0); G.PROD, G.MOOD, G.SOCIAL -> GoalRange(2.0, 10.0, 1.0); G.SAVINGS, G.IMPULSE -> GoalRange(0.0, 1.0, .01); G.NOSPEND -> GoalRange(0.0, 7.0, 1.0); G.SCHOOL, G.OUTSIDE -> GoalRange(0.0, 8.0, .25); else -> GoalRange(0.0, 12.0, .25) }
/** Slider for any goal. Bedtime runs across midnight. */
@Composable fun GoalSlide(g: GoalDef, v: Double?, label: String = "Goal", exact: (() -> Unit)? = null, onDone: (Double) -> Unit) { val r = goalRange(g); val late = g.key == G.BED; val x = if (late && v != null && v < 720) v + 1440 else v
    CompositionLocalProvider(LocalTint provides g.cat.mark) { SlideRow(label, x, r.to, r.step, g.cat.c, { goalValue(g, if (late) it % 1440 else it) }, r.from, icon = iconFor(g.label), exact = exact) { onDone(if (late) it % 1440 else it) } } }

// ---------- backup ----------
class BackupState(val level: Int, val title: String, val text: String)
fun backupState(ctx: Ctx): BackupState { val age = ctx.store.backupAge; val auto = ctx.store.copying; val ago = if (age == null) "" else if (age <= 0) "today" else if (age == 1) "yesterday" else "$age days ago"
    return when { ctx.store.folderFailed -> BackupState(1, "Automatic backup stopped", if (ctx.store.shelf && ctx.store.folder.isEmpty()) "The last copy could not be saved. Is the phone full?" else "The folder can't be reached. Choose it again."); ctx.store.cloudFailed -> BackupState(3, "The cloud copy is waiting", "The last try didn't arrive. The app tries again when you leave it."); auto && age == null -> BackupState(5, "Automatic backup is on", "The first copy is saved when you leave the app."); auto -> BackupState(5, called("You're covered", ctx.data.name), ctx.store.proof?.let { proofLine(it, ctx.today) } ?: "Saved automatically, last time $ago.")
        age == null -> BackupState(if (ctx.e.daysLogged >= 14) 1 else 2, "No backup yet", if (ctx.e.daysLogged == 0) "Set it up once and forget about it." else "${ctx.e.daysLogged} logged ${if (ctx.e.daysLogged == 1) "day lives" else "days live"} only on this phone."); age <= 7 -> BackupState(5, "Backed up $ago", "Turn on automatic backup and it stays that way."); age <= 30 -> BackupState(3, "Last backup $ago", "A fresh copy takes one tap."); else -> BackupState(1, "Last backup $ago", "Everything since then lives only on this phone.") } }

/** One file in the person's own Google Drive. Android's file window does the signing in, so the app never sees an account or a password. */
@Composable private fun CloudCard(ctx: Ctx) { val st = ctx.store; var how by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf(false) }; val on = st.cloud.isNotEmpty(); val make = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> if (u != null) runCatching { st.setCloud(u) }.onSuccess { if (st.cloudIsDrive) ctx.cheer(Cheer("Connected to Google Drive", "Your data has a second home now", Icons.Rounded.CloudDone, YES)) else ctx.say("Saved, but that place is not Google Drive") }.onFailure { ctx.say("That place can't keep a copy. Try another one") } }
    fun go() { if (st.demo) ctx.say("Turn sample data off first") else runCatching { make.launch("life-tracker-cloud.json") }.onFailure { ctx.say("This phone has no file window") } }
    Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(if (st.cloudFailed) Icons.Rounded.CloudOff else if (on) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload, Cat.PROD.mark, 44.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Google Drive", T.h2); Txt(if (!on) "A copy in your own Drive, every day you use the app" else if (st.cloudFailed) "The last copy didn't arrive. Is the phone online?" else (if (st.cloudIsDrive) "Connected. " else "In the place you chose. ") + (st.cloudDay?.let { d -> if (d == ctx.today) "Last copy today" else "Last copy on ${Fmt.date(d)}" } ?: "The first copy is on its way"), T.small, pal.dim) } }; Spacer(Modifier.height(12.dp))
        if (!on) BigButton("Connect Google Drive", icon = Icons.Rounded.AddToDrive) { how = true } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BigButton(if (busy) "One moment" else "Back up now", m = Modifier.weight(1f), icon = Icons.Rounded.CloudUpload, enabled = !busy) { busy = true; st.touchCloud(); st.cloudBackup { ok -> busy = false; ctx.say(if (ok) "The copy is in the cloud" else "It didn't arrive. Is the phone online?") } }; BigButton("Disconnect", pal.sunk, pal.ink, Modifier.weight(1f), Icons.Rounded.LinkOff) { st.setCloud(null); ctx.say("Disconnected. The file stays in your Drive") } }
        if (!st.hasPassword) Txt("Tip: set a password for backups, and not even Google can read it.", T.small, pal.dim, Modifier.padding(top = 12.dp)) }
    if (how) Sheet("Connect Google Drive", { how = false }, Icons.Rounded.AddToDrive) { listOf("Android opens its file window. Tap the menu at the top left.", "Choose Drive and the account you want.", "Pick a folder and tap Save. That's all: from now on the app keeps this file fresh.").forEachIndexed { i, s -> Row(Modifier.padding(vertical = 6.dp)) { Txt("${i + 1}", T.h2, pal.go, Modifier.width(30.dp), raw = true); Txt(s, T.body) } }; Txt("To bring it back on a new phone: Restore, Choose a file, and pick it from Drive.", T.small, pal.dim, Modifier.padding(vertical = 8.dp)); BigButton("Open the file window", icon = Icons.Rounded.FolderOpen) { how = false; go() } } }

/** Card on Home. Shows up when data is at risk and can be put off for a few days. */
@Composable fun BackupWarn(ctx: Ctx) { val st = ctx.store; val age = st.backupAge; if (st.demo) return; val due = st.folderFailed || (!st.copying && (ctx.e.daysLogged >= 1 || st.pref("goalsdone").isNotEmpty())); if (!due || ctx.today < (st.pref("backupLater").toIntOrNull() ?: 0)) return; val b = backupState(ctx); val t = tone(if (b.level == 1) 1 else 2)
    Panel(color = t.soft, on = t.text, pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.SdCardAlert, null, Modifier.pop().size(38.dp)); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(if (st.folderFailed) b.title else "Automatic backup is off", T.h2); Txt(if (st.folderFailed) b.text else if (age == null) "If this phone breaks or gets lost, everything in here goes with it." else "Your last copy is ${if (age <= 0) "from today" else if (age == 1) "from yesterday" else "$age days old"}. Automatic backup keeps it fresh.", T.small) } }
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) { BigButton("Later", pal.card, pal.ink, Modifier.weight(.7f), Icons.Rounded.Snooze) { st.setPref("backupLater", "${ctx.today + if (age != null && age <= 7) 7 else 3}") }; BigButton("Turn it on", YES, Color.White, Modifier.weight(1f), Icons.Rounded.SaveAlt) { if (SafeCopy.works && !st.folderFailed) { st.setShelf(true); ctx.cheer(Cheer("Automatic backup is on", "A copy every day in ${SafeCopy.PLACE}", Icons.Rounded.VerifiedUser, YES)) } else ctx.nav.go(Page.Sub("Backup")) } } } }


@Composable fun BackupScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; val scope = rememberCoroutineScope(); var pend by remember { mutableStateOf<String?>(null) }; var info by remember { mutableStateOf("") }; var span by remember { mutableStateOf("") }; var copies by remember { mutableStateOf<List<java.io.File>?>(null) }; val demo = st.demo
    fun save(u: Uri?, ok: String, done: () -> Unit = {}, text: () -> String) { if (u == null) return; val t = text(); scope.launch { val r = runCatching { withContext(Dispatchers.IO) { (c.contentResolver.openOutputStream(u, "wt") ?: error("the file could not be opened")).use { it.write(t.toByteArray()) } } }; r.onSuccess { done() }; ctx.say(r.fold({ ok }, { "Not saved: ${it.message}" })) } }
    var bad by remember { mutableIntStateOf(0) }; val open = rememberOpener({ ctx.say(it) }) { t, l -> info = count(l.data); span = spanOf(l.data); bad = l.bad.size; pend = t }
    val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> save(u, "Backup saved", { st.mark("backup"); if (!demo) st.setPref("backup", "${ctx.today}") }) { st.backup() } }
    val csv1 = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { save(it, "Daily data exported") { st.csvDays() } }; val csv2 = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { save(it, "Money Log exported") { st.csvMoney() } }
    val dir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u -> if (u != null) runCatching { st.setFolder(u) }.onSuccess { ctx.cheer(Cheer("Automatic backup is on", "Your data looks after itself now", Icons.Rounded.VerifiedUser, YES)) }.onFailure { ctx.say("That folder can't be used. Try another one") } }
    fun pickDir() { if (demo) ctx.say("Turn sample data off first") else runCatching { dir.launch(null) }.onFailure { ctx.say("This phone has no folder picker") } }
    val stamp = ctx.today.date().toString(); val b = backupState(ctx); val t = tone(b.level); val auto = st.folder.isNotEmpty() || st.shelf
    PageList("Backup") {
        item { Panel(color = if (b.level == 5) pal.btn else t.soft, on = if (b.level == 5) Color.White else t.text) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (b.level == 5) Icons.Rounded.VerifiedUser else Icons.Rounded.SdCardAlert, null, Modifier.pop(b.level).size(46.dp)); Column(Modifier.padding(start = 16.dp)) { Txt(b.title, T.h1); Txt(b.text, T.body) } } } }
        item { Panel { Toggle("Automatic backup", auto, sub = if (st.folder.isNotEmpty()) "A fresh copy in your folder each day you use the app. The newest seven are kept." else if (auto) "A fresh copy in ${SafeCopy.PLACE}, each day you use the app. The newest seven are kept, and they stay if you remove the app." else if (SafeCopy.works) "A copy every day you use the app, in ${SafeCopy.PLACE}." else "Pick a folder once. The app saves a copy there every day you use it.", icon = Icons.Rounded.Autorenew) { on -> if (demo) ctx.say("Turn sample data off first") else if (on) { if (SafeCopy.works) { st.setShelf(true); ctx.cheer(Cheer("Automatic backup is on", "Your data looks after itself now", Icons.Rounded.VerifiedUser, YES)) } else pickDir() } else { if (st.folder.isNotEmpty()) st.setFolder(null); st.setShelf(false); ctx.say("Automatic backup is off. Saved files stay") } }; if (auto && !st.hasPassword) Txt("Without a password, apps that may read all your files could open it.", T.small, pal.dim, Modifier.padding(top = 8.dp)); if (auto) { Spacer(Modifier.height(8.dp)); BigButton(if (st.folder.isEmpty()) "Use another folder" else "Change folder", pal.sunk, pal.ink, icon = Icons.Rounded.Folder) { pickDir() } } } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ActionTile("Save a file", Icons.Rounded.SaveAlt, if (MONO) pal.btn else YES, Modifier.weight(1f)) { out.launch("life-tracker-$stamp.json") }; ActionTile("Send to myself", Icons.AutoMirrored.Rounded.Send, Cat.PROD.c, Modifier.weight(1f)) { if (demo) ctx.say("Turn sample data off first") else scope.launch { runCatching { val i = withContext(Dispatchers.IO) { st.shareIntent() }; c.startActivity(i) }.onFailure { ctx.say("Nothing on this phone can send files") } } }; ActionTile("Restore", Icons.Rounded.SettingsBackupRestore, Cat.SCREEN.c, Modifier.weight(1f)) { copies = st.copyList() } } }
        item { PasswordCard(ctx) }
        item { Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.SystemUpdate, size = 42.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt("New versions keep your data", T.h3); Txt("Install the new one over the old one, without uninstalling. The app also puts a copy aside before it opens your data with a new version.", T.small, pal.dim) } } } }
        item { CloudCard(ctx) }
        if (!st.lite) item { Fold(ctx, "csv", "Advanced", "Export to Excel or Google Sheets") { BigButton("Daily data", pal.card, pal.ink) { csv1.launch("life-tracker-days-$stamp.csv") }; BigButton("Money Log", pal.card, pal.ink) { csv2.launch("life-tracker-money-$stamp.csv") } } } }
    copies?.let { l -> Sheet("Restore a backup", { copies = null }, Icons.Rounded.SettingsBackupRestore) { BigButton("Choose a file", icon = Icons.Rounded.Folder) { copies = null; open.file() }
        if (l.isNotEmpty() && !demo) { Txt("Or a copy kept inside the app", T.h3, pal.dim); l.forEach { f -> CopyRow(f) { copies = null; open.read { f.readText() } } } } } }
    pend?.let { x -> Ask("Replace everything?", "The backup has $info. " + (if (bad > 0) "$bad damaged ${if (bad == 1) "entry" else "entries"} can't be read and will be left out. " else "") + (if (span.isEmpty()) "" else "$span ") + "It replaces what is in the app now (${count(ctx.data)}). A copy of what you have now is kept under Restore.", "Replace", true, { pend = null }) { pend = null; val old = st.data; st.restore(x); ctx.show(Msg("Backup restored") { st.putBack(old) }) } } }

/** The days a backup covers, so nobody restores the wrong one. */
fun spanOf(a: AppData): String { val d = a.days.filterValues { !it.isEmpty }.keys + a.txs.map { it.date }; return if (d.isEmpty()) "" else if (d.min() == d.max()) "It covers ${Fmt.date(d.min())}." else "It covers ${Fmt.date(d.min())} to ${Fmt.date(d.max())}." }

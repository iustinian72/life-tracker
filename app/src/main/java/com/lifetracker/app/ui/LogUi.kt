package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.*
import com.lifetracker.app.engine.*

/** Which inputs of a day are filled, per category. */
fun filled(l: DayLog, c: Cat, habits: Int, d: AppData): Pair<Int, Int> { val f = when (c) {
    Cat.HEALTH -> listOf(l.bed != null, l.wake != null, l.steps != null); Cat.NUTR -> listOf(l.kcal != null, l.protein != null, l.carbs != null, l.fats != null, l.water != null); Cat.PROD -> listOf(l.school != null || l.outside != null, l.focus != null, l.prod != null)
    Cat.MOOD -> listOfNotNull(l.mood != null, l.social != null, if (d.partnerOn) l.partner != null else null); Cat.SCREEN -> listOfNotNull(l.pc != null, l.phone != null, if (d.counterOn) l.counter != null else null); Cat.HABITS -> if (habits == 0) emptyList() else listOf(l.habits.isNotEmpty()); Cat.FIN -> emptyList() }
    return f.count { it } to f.size }

@Composable
fun LogScreen(day: Int, at: String = "") {
    val ctx = LocalCtx.current; val st = ctx.store; val today = ctx.today; val l = st.day(day); var cal by remember { mutableStateOf(false) }; var quick by rememberSaveable(day) { mutableStateOf(at.isEmpty() && st.pref("logall") != "1") }; var clear by remember { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    fun set(f: (DayLog) -> DayLog) = ctx.log(day, f = f)
    fun go(d: Int) { if (d <= today) ctx.nav.replace(Page.Log(d)) }
    val late = rememberHour() < 4 && day == today && l.isEmpty && day - 1 >= ctx.data.start && st.day(day - 1).isEmpty
    val plain = LocalPlain.current; val list = rememberLazyListState(); val names = (0 until HABIT_SLOTS).count { ctx.data.habitName(it, day).isNotBlank() }; val cats = ctx.cats
    val pw = ctx.data.days.filterKeys { it < day }.maxByOrNull { if (it.value.weight != null) it.key else -1 }?.value?.weight; val chk = Engine.checks(l, pw ?: NA); val y = st.day(day - 1)
    val parts = cats.flatMap { c -> if (c == Cat.HEALTH) listOf(c to 0, c to 1) else listOf(c to 0) }; val base = 4 + (if (ctx.hint("log")) 1 else 0) + (if (late) 1 else 0) + (if (chk.isNotEmpty()) 1 else 0); val total = cats.map { filled(l, it, names, ctx.data) }; val done = total.sumOf { it.first }; val all = total.sumOf { it.second }
    var away by remember { mutableStateOf<Cat?>(null) }; val hidden = Cat.entries.filter { it !in cats }
    val full = cats.filterIndexed { k, _ -> total[k].let { it.second > 0 && it.first == it.second } }.toSet()
    var add by rememberSaveable { mutableStateOf(if (at.startsWith("+")) at.drop(1) else "") }; val own = if (ctx.data.live.isNotEmpty()) 1 else 0
    LaunchedEffect(Unit) { val to = when { at.isEmpty() -> -1; at == "trackers" -> parts.size; at == "plan" -> parts.size + own; at == "note" -> parts.size + own + if (!plain && (l.plan.isNotBlank() || day == today)) 1 else 0; else -> parts.indexOfFirst { it.first.name == if (at.startsWith("+")) Cat.FIN.name else at } }; if (to >= 0) list.scrollToItem(base - (if (plain) 1 else 0) + to) }
    away?.let { c -> Sheet(c.label, { away = null }, c.icon) { Txt(if (cats.size < 2) "This is the only category left, so it stays." else "Don't follow it any more? It leaves the log, the other pages and your score. What you logged is kept, and you can bring it back at the end of this page.", T.body); Spacer(Modifier.height(14.dp)); if (cats.size > 1) { BigButton("Turn it off", tone(1).text, if (pal.dark) pal.card else Color.White, icon = Icons.Rounded.VisibilityOff) { away = null; ctx.undoable("${c.label} is off") { st.edit { it.follow(c, false) } } }; Spacer(Modifier.height(8.dp)) }; BigButton("Keep it", pal.sunk, pal.ink, icon = Icons.Rounded.Check) { away = null } } }
    CompositionLocalProvider(LocalFull provides full, LocalOff provides { c -> away = c }) { LazyColumn(Modifier.fillMaxSize().statusBarsPadding().imePadding(), list, PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back") { ctx.nav.back() }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(if (day == today) "Today" else if (day == today - 1) "Yesterday" else Fmt.WDL[Fmt.wd(day) - 1], T.h1, max = 1); Txt(Fmt.date(day), T.small, pal.dim) }
            if (!l.blank || ctx.data.txs.any { it.date == day }) { RoundBtn(Icons.Rounded.DeleteSweep, "Clear this day", fg = tone(1).text) { clear = true }; Spacer(Modifier.width(8.dp)) }
            RoundBtn(Icons.Rounded.CalendarMonth, "Choose a day") { cal = true } }
            if (day == today) { if (!quick) Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { if (Cat.FIN in cats) Pill("Purchase", true, Cat.FIN.c, Cat.FIN.on, Icons.Rounded.ShoppingBag) { add = "Expense" }; Pill("Lock in", icon = Icons.Rounded.CenterFocusStrong) { ctx.lockIn() }; if (Cat.NUTR in cats) Pill("+${ctx.data.cup} ml", icon = Icons.Rounded.WaterDrop) { ctx.addWater(ctx.data.cup.toDouble()) }; Pill("Timer", icon = Icons.Rounded.Timer) { ctx.quick("Timer") }; if (Cat.FIN in cats) Pill("Can I afford it?", icon = Icons.Rounded.QuestionAnswer) { ctx.quick("Afford") } }; Box(Modifier.padding(top = 10.dp)) { BackCard(ctx) } } }
        if (late) item { Panel(color = tone(6).soft, on = tone(6).text, pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.DarkMode, null, Modifier.size(32.dp)); Column(Modifier.padding(start = 12.dp)) { Txt("It's past midnight", T.h2); Txt("Do you mean the day that just ended?", T.body) } }; Spacer(Modifier.height(12.dp)); BigButton("Log yesterday", tone(6).text, if (pal.dark) pal.card else Color.White, icon = Icons.AutoMirrored.Rounded.ArrowBack) { go(day - 1) } } }
        item { Tabs(listOf(true, false), quick, label = { if (it) "In a few taps" else "Every field" }, icon = { if (it) Icons.Rounded.Bolt else Icons.Rounded.Checklist }) { quick = it; if (day == today) st.setPref("logall", if (it) "" else "1") } }
        if (quick) { if (!plain) item { SentenceBox(ctx, day) }; if (plain) item { DaySteps(day, today, ::go) }; quickLine(ctx, day, stops(ctx.data, day), { add = "Expense" }) } else {
        if (plain) item { DaySteps(day, today, ::go) } else item { val mon = day - Fmt.wd(day) + 1; Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { RoundBtn(Icons.Rounded.ChevronLeft, "Week before", size = 40.dp) { go(day - 7) }
            for (d in mon..mon + 6) { val sel = d == day; val k = ctx.e.idx(d); val sc = if (k in 0 until ctx.e.n) ctx.e[S.LIFE][k] else NA; val has = ctx.data.days[d]?.let { !it.isEmpty || it.auto.isNotEmpty() } == true || ctx.data.txs.any { it.date == d }; val lv = Level.score(sc, ctx.e.target(null))
                Column(Modifier.weight(1f).padding(horizontal = 2.dp).height(64.dp).tap(CircleShape, d <= today, .88f) { go(d) }.background(if (sel) pal.btn else pal.card).semantics { selected = sel; spoken = Fmt.wdm(d) + if (has) ", logged" else "" }, Arrangement.Center, Alignment.CenterHorizontally) {
                    val f = if (sel) Color.White else if (d > today) pal.line else pal.ink; Txt(Fmt.WD[Fmt.wd(d) - 1].take(2), T.tiny, f, max = 1); Txt("${d.date().dayOfMonth}", T.h3, f); Box(Modifier.size(8.dp).clip(CircleShape).background(if (!has) Color.Transparent else if (sel) Color.White else if (lv > 0) LEVELS[lv] else GREY)) } }
            RoundBtn(Icons.Rounded.ChevronRight, "Week after", size = 40.dp) { go(minOf(day + 7, today)) } } }
        val i = ctx.e.idx(day); val sc = if (i in 0 until ctx.e.n) ctx.e[S.LIFE][i] else NA; val lv = Level.score(sc, ctx.e.target(null))
        if (!plain) item { val gap = cats.firstOrNull { c -> filled(l, c, names, ctx.data).let { it.first < it.second } }; Panel(pad = 14.dp, onClick = if (gap == null) null else ({ scope.launch { list.animateScrollToItem(base + parts.indexOfFirst { it.first == gap }) } })) { Row(verticalAlignment = Alignment.CenterVertically) { Ring(sc / 100, if (lv > 0) tone(lv).fill else pal.line, 74.dp, w = 7.dp) { Count(sc, T.h1) }; Column(Modifier.padding(start = 14.dp).weight(1f)) { Txt("Life Score for this day", T.h3); Txt(if (done == all) "All $all fields filled. Nice." else "$done of $all fields filled. Tap for the next empty one.", T.small, pal.dim); Spacer(Modifier.height(7.dp)); Bar(done.toDouble() / maxOf(1, all), tone(if (done == all) 5 else 3).fill, h = 7.dp) } }
            Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(4.dp)) { cats.forEach { c -> val v = if (i in 0 until ctx.e.n) ctx.e[S.of(c)][i] else NA; val (a, b) = filled(l, c, names, ctx.data); Column(Modifier.weight(1f).tap(R16, give = .86f) { scope.launch { list.animateScrollToItem(base + parts.indexOfFirst { it.first == c }) } }.semantics { spoken = "Go to ${c.label}, score ${Fmt.n0(v)}" }, horizontalAlignment = Alignment.CenterHorizontally) { Ring(if (b == 0) (if (v.ok) 1.0 else 0.0) else a.toDouble() / b, c.mark, 44.dp, w = 3.dp) { Bullet(c, 32.dp) }; Txt(Fmt.n0(v), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), if (v.ok) tone(Level.score(v, ctx.e.target(c))).text else pal.dim) } } } } }
        if (ctx.hint("log")) item { Hint(ctx, "log") }
        if (chk.isNotEmpty()) item { Panel(color = tone(2).soft, on = tone(2).text, pad = 14.dp) { Row { Icon(Icons.Rounded.FactCheck, null); Column(Modifier.padding(start = 10.dp)) { Txt("Worth a second look", T.h3); chk.forEach { Txt(it, T.small) } } } } }
        parts.forEach { (c, k) -> item(key = "$c$k") { when (c) { Cat.HEALTH -> if (k == 0) SleepCard(l, day, ::set) else TrainCard(l, day, ::set); Cat.NUTR -> FoodCard(l, day, ::set); Cat.PROD -> StudyCard(l, day, ::set); Cat.MOOD -> MoodCard(l, day, ::set); Cat.SCREEN -> ScreenCard(l, day, ::set); Cat.HABITS -> Section(Cat.HABITS) { HabitTicks(day) }; Cat.FIN -> MoneyCard(day) } } }
        if (ctx.data.live.isNotEmpty()) item { TrackersCard(ctx, day) }
        if (!plain && (l.plan.isNotBlank() || day == today)) item { OneThing(ctx, day, day == today) }
        item { NoteCard(ctx, day) } }
        item { fun fin() { val n = logStreak(ctx); if (day == today && !l.isEmpty && !plain && (st.demo || st.pref("fire") != "$today")) { /* sample data must not use up the show of the real day */ if (!st.demo) st.setPref("fire", "$today"); if (!st.demo && n in MILES) st.setPref("mile", "$n"); ctx.nav.back(); ctx.finale(day); return }; if (day == today && !l.blank && n in MILES && st.pref("mile") != "$n") { st.setPref("mile", "$n"); ctx.cheer(Cheer(if (n == 7) "One week" else if (n == 66) "66 days" else "$n days", if (n == 66) "About as long as a new habit needs to stick." else "You keep showing up. That's the hard part.", Icons.Rounded.LocalFireDepartment, Cat.SCREEN.c, true, n)) } else if (day == today && !l.isEmpty && st.pref("fire") != "$today") { st.setPref("fire", "$today"); ctx.cheer(Cheer(if (n > 1) "$n days in a row" else "Day one", (nextStep(n) - n).let { "$it more until ${nextStep(n)}" }, Icons.Rounded.LocalFireDepartment, fireColor(n), true, 0, week = true)) }
            else if (!l.blank) ctx.cheer(Cheer(if (done == all) "Day complete" else "Day saved", if (day == today && n > 1) "$n days in a row" else "$done of $all fields filled", Icons.Rounded.CheckCircle, YES)); ctx.nav.back() }
            if (day == today && !plain) { GiftHint(ctx); if (min(ctx.snap.wins.waiting.size, ctx.snap.wins.today) > 0) Spacer(Modifier.height(10.dp)) }
            if (l.blank) BigButton("Close", pal.card, pal.ink) { ctx.nav.back() } else if (plain) BigButton("Done", icon = Icons.Rounded.Check) { ctx.nav.back() } else SlideTo("Slide to finish", icon = Icons.Rounded.DoneAll) { fin() } }
        if (!quick && hidden.isNotEmpty()) item { Panel(pad = 14.dp, color = pal.sunk) { Txt("Turned off. Tap one to bring it back", T.small, pal.dim); @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { hidden.forEach { c -> Pill(c.label, icon = Icons.Rounded.Add) { st.edit { it.follow(c, true) }; ctx.say("${c.label} is back") } } } } }
        if (!plain && !quick) item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!y.isEmpty && done < all) BigButton("Copy yesterday", pal.card, pal.ink, Modifier.weight(1f)) { ctx.undoable("Blanks filled from yesterday") { st.day(day).let { d -> st.setDay(day, d.copy(bed = d.bed ?: y.bed, wake = d.wake ?: y.wake, kcal = d.kcal ?: y.kcal, carbs = d.carbs ?: y.carbs, fats = d.fats ?: y.fats, protein = d.protein ?: y.protein, water = d.water ?: y.water, school = d.school ?: y.school, outside = d.outside ?: y.outside, pc = d.pc ?: y.pc, phone = d.phone ?: y.phone)) } } }
            if (!l.blank) BigButton("Clear day", tone(1).soft, tone(1).text, Modifier.weight(1f)) { clear = true } } }
    } }
    if (add.isNotEmpty()) { val t = remember(add) { Tx(date = day, type = add) }; TxSheet(t) { add = "" } }
    if (cal) DateDialog(day, today, onClose = { cal = false }) { cal = false; go(it) }
    if (clear) ClearDay(ctx, day) { clear = false }
}

/** Empties a day, with or without its purchases. Undo stays on screen for a few seconds. */
@Composable fun ClearDay(ctx: Ctx, day: Int, close: () -> Unit) { val l = ctx.store.day(day); val tx = ctx.data.txs.filter { it.date == day }
    Sheet("Clear ${Fmt.wdm(day)}", close, Icons.Rounded.DeleteSweep) {
        if (l.blank && tx.isEmpty()) Txt("Nothing is logged on this day.", color = pal.dim) else { Txt("Every value, rating, habit tick and note of this day goes" + if (tx.isEmpty()) "." else ", and so do its ${tx.size} money ${if (tx.size == 1) "entry" else "entries"} (${Fmt.trim(tx.sumOf { it.amount })} lei) if you choose everything.", color = pal.dim)
            BigButton("Clear everything", NO, icon = Icons.Rounded.DeleteForever) { close(); ctx.undoable("Day cleared") { ctx.store.clearDay(day, true) } }
            if (tx.isNotEmpty() && !l.blank) BigButton("Clear, keep the money", pal.sunk, pal.ink, icon = Icons.Rounded.AccountBalanceWallet) { close(); ctx.undoable("Day cleared, money kept") { ctx.store.clearDay(day, false) } } }
        BigButton("Cancel", pal.sunk, pal.ink, icon = null) { close() } } }
/** Logging streaks that get a full-screen moment. */
val MILES = setOf(3, 7, 14, 30, 50, 66, 100, 150, 200, 250, 300, 365, 500, 730)
val YES = Color(0xFF0B8A4D); val NO = Color(0xFFCF3339)

@Composable fun Section(c: Cat, title: String = c.label, /** In Lite: there are fields behind "More". */ more: Boolean = false, content: @Composable ColumnScope.() -> Unit) { val plain = LocalPlain.current; var open by rememberSaveable(c, title) { mutableStateOf(false) }; CompositionLocalProvider(LocalTint provides c.mark, LocalMore provides (!plain || open)) { Panel(pad = 0.dp) {
    Row(Modifier.fillMaxWidth().hero(c.c).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(c.icon, null, tint = mark(c.c)); Txt(title, T.h2, c.on, Modifier.weight(1f).padding(start = 10.dp).semantics { heading() }); androidx.compose.animation.AnimatedVisibility(c in LocalFull.current, enter = androidx.compose.animation.scaleIn(androidx.compose.animation.core.spring(.4f, 400f)), exit = androidx.compose.animation.scaleOut()) { Icon(Icons.Rounded.CheckCircle, "All filled in", tint = c.on) }; if (!plain) InfoDot(title, true); LocalOff.current?.let { off -> Box(Modifier.size(44.dp).tap(CircleShape, give = .86f) { off(c) }.semantics { spoken = "More for ${c.label}"; role = Role.Button }, Alignment.Center) { Icon(Icons.Rounded.MoreVert, null, tint = c.on) } } }
    Column(Modifier.padding(14.dp), Arrangement.spacedBy(if (plain) 18.dp else 12.dp)) { content(); if (plain && more) TextButton({ open = !open }, Modifier.fillMaxWidth()) { Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = pal.go); Txt(if (open) "Fewer fields" else "More fields", T.h3, pal.go, Modifier.padding(start = 6.dp)) } } } } }

/** Asks about turning a category off. Only the log offers that. */
val LocalOff = compositionLocalOf<((Cat) -> Unit)?> { null }
/** Categories that are completely filled in on the open day. */
val LocalFull = compositionLocalOf<kotlin.collections.Set<Cat>> { emptySet() }
/** Yesterday's value and the usual one of the last 30 days. */
@Composable private fun <A : Any> hints(day: Int, f: (DayLog) -> A?, v: (A) -> Double, back: (Double) -> A): List<Pair<String, A>> { val d = LocalCtx.current.data.days; return remember(d, day) { val y = d[day - 1]?.let(f); val u = (day - 30 until day).mapNotNull { d[it]?.let(f)?.let(v) }.takeIf { it.size >= 5 }?.let { median(it) }?.let(back); listOfNotNull(y?.let { "Yesterday" to it }, u?.takeIf { it != y }?.let { "Usual" to it }) } }
private typealias Set = ((DayLog) -> DayLog) -> Unit
@Composable private fun Two(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }

@Composable private fun NumTile(label: String, v: Double?, unit: String, c: Cat, m: Modifier, level: Int = 0, max: Double, quick: List<Double> = emptyList(), one: Boolean = false, hint: List<Pair<String, Double>> = emptyList(), onSet: (Double?) -> Unit) { var o by remember { mutableStateOf(false) }
    Tile(label, if (v == null) "–" else (if (one) Fmt.trim(v) else Fmt.n0(v)) + (if (unit.isEmpty()) "" else if (unit == "%") "%" else " $unit"), m, level) { o = true }
    if (o) NumSheet(label, unit, v, quick, c.c, c.on, max, hints = hint, onClose = { o = false }) { onSet(it); o = false } }
/** Number on a slider. Tap the value to type it. */
@Composable private fun NumSlide(label: String, v: Double?, unit: String, c: Cat, to: Double, step: Double, max: Double, goal: Double = NA, from: Double = 0.0, level: (Double) -> Int = { 0 }, quick: List<Double> = emptyList(), one: Boolean = false, hint: List<Pair<String, Double>> = emptyList(), onSet: (Double?) -> Unit) { var o by remember { mutableStateOf(false) }
    SlideRow(label, v, to, step, c.c, { (if (one) Fmt.trim(it) else Fmt.n0(it)) + (if (unit.isEmpty()) "" else if (unit == "%") "%" else " $unit") }, from, level, hint.lastOrNull()?.second, goal.orNull(), hints = hint, exact = { o = true }, fine = if (step >= 5) step / 5 else step) { onSet(it) }
    if (o) NumSheet(label, unit, v, quick, c.c, c.on, max, hints = hint, onClose = { o = false }) { onSet(it); o = false } }
@Composable private fun DurSlide(label: String, v: Int?, c: Cat, toH: Double, goal: Double = NA, level: (Double) -> Int = { 0 }, maxH: Int = 12, hint: List<Pair<String, Int>> = emptyList(), onSet: (Int?) -> Unit) { var o by remember { mutableStateOf(false) }
    SlideRow(label, v?.toDouble(), toH * 60, 5.0, c.c, { Fmt.dur(it / 60) }, 0.0, { level(it / 60) }, hint.lastOrNull()?.second?.toDouble(), goal.orNull()?.times(60), hints = hint.map { it.first to it.second.toDouble() }, exact = { o = true }, fine = 1.0) { onSet(it.toInt()) }
    if (o) DurSheet(label, v, maxH, c = c.c, on = c.on, hints = hint, onClose = { o = false }) { onSet(it); o = false } }
@Composable private fun DurTile(label: String, v: Int?, c: Cat, m: Modifier, level: Int = 0, maxH: Int = 12, hint: List<Pair<String, Int>> = emptyList(), onSet: (Int?) -> Unit) { var o by remember { mutableStateOf(false) }
    Tile(label, v?.let { Fmt.dur(it / 60.0) } ?: "–", m, level) { o = true }; if (o) DurSheet(label, v, maxH, c = c.c, on = c.on, hints = hint, onClose = { o = false }) { onSet(it); o = false } }
@Composable private fun ClockTile(label: String, v: Int?, c: Cat, m: Modifier, level: Int, def: Int, hint: List<Pair<String, Int>> = emptyList(), onSet: (Int?) -> Unit) { var o by remember { mutableStateOf(false) }
    Tile(label, v?.let { Fmt.clock(it / 60.0) } ?: "–", m, level) { o = true }; if (o) ClockSheet(label, v ?: def, c.c, c.on, hints = hint, onClose = { o = false }) { onSet(it); o = false } }

@Composable private fun g(k: String, d: Int) = LocalCtx.current.data.goal(k, d) ?: NA

@Composable private fun SleepCard(l: DayLog, d: Int, set: Set) = Section(Cat.HEALTH, "Sleep and body", true) { val c = Cat.HEALTH; val gb = g(G.BED, d); val gw = g(G.WAKE, d); val gs = g(G.STEPS, d); val ctx = LocalCtx.current
    fun nb(m: Double) = if (m < 720) m + 1440 else m
    Two({ ClockTile("Went to bed", l.bed, c, it, l.bed?.let { b -> Level.late((nb(b.toDouble()) - nb(gb)) / 60) } ?: 0, 1380, hints(d, { it.bed }, { nb(it.toDouble()) }, { Math.floorMod(Math.round(it / 5).toInt() * 5, 1440) })) { v -> set { x -> x.copy(bed = v) } } }, { ClockTile("Woke up", l.wake, c, it, l.wake?.let { w -> if (w < 240) 3 else Level.late((w - gw) / 60) } ?: 0, 420, hints(d, { it.wake }, { it.toDouble() }, { Math.round(it / 5).toInt() * 5 })) { v -> set { x -> x.copy(wake = v) } } })
    if (l.bed != null && l.wake != null) { val h = Night.slept(d, l.bed, l.wake); val jump = Night.shift(d, l.bed, l.wake); Row(verticalAlignment = Alignment.CenterVertically) { LevelTag("Slept ${Fmt.dur(h)}", Level.sleep(h, g(G.SLEEP_MIN, d), g(G.SLEEP_MAX, d))) }; if (jump != 0.0) Txt(if (jump < 0) "The clocks went forward, so this night was an hour shorter than it looks." else "The clocks went back, so this night was an hour longer than it looks.", T.small, pal.dim) }
    else Extra { Row(verticalAlignment = Alignment.CenterVertically) { if (LocalPlain.current) Spacer(Modifier.weight(1f)) else Txt("The night that ends on this morning. Drag the moon and the sun.", T.small, pal.dim, Modifier.weight(1f)); Pill("No sleep", icon = Icons.Rounded.LocalCafe, pad = 12.dp) { set { x -> x.copy(bed = 420, wake = 420) } } } }
    NightSlide(l.bed, l.wake, gb.orNull()?.toInt() ?: 1380, gw.orNull()?.toInt() ?: 420, c.c) { b, w -> set { x -> x.copy(bed = b ?: x.bed, wake = w ?: x.wake) } }
    if ("sleep" in l.auto || "steps" in l.auto) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.PhoneAndroid, null, Modifier.size(16.dp), tint = pal.dim); Txt((if ("sleep" in l.auto && "steps" in l.auto) "Sleep and steps" else if ("sleep" in l.auto) "Sleep" else "Steps") + " came from your phone. Change a value and it stays yours.", T.small, pal.dim, Modifier.padding(start = 6.dp)) }
    NumSlide("Steps", l.steps, "", c, max(20000.0, 1.5 * (g(G.STEPS, d).orNull() ?: 0.0)), 250.0, 100000.0, g(G.STEPS, d), level = { x -> Level.higher(x, gs) }, quick = listOf(500.0, 1000.0, 5000.0), hint = hints(d, { it.steps }, { it }, { Math.round(it / 100.0) * 100.0 })) { v -> set { x -> x.copy(steps = v) } }
    Extra(l.weight != null) { val wh = hints(d, { it.weight }, { it }, { Math.round(it / 0.1) * 0.1 }); val mid = wh.lastOrNull()?.second ?: ctx.e.lastWeight.getOrNull(ctx.e.ti)?.orNull(); if (mid == null) NumTile("Weight", l.weight, "kg", c, Modifier.fillMaxWidth(), ctx.e.level(S.WEIGHT, l.weight.na(), ctx.e.idx(d)), 300.0, one = true) { v -> set { x -> x.copy(weight = v) } } else NumSlide("Weight", l.weight, "kg", c, floor(mid) + 5, .1, 300.0, from = floor(mid) - 4, level = { ctx.e.level(S.WEIGHT, it, ctx.e.idx(d)) }, one = true, hint = wh) { v -> set { x -> x.copy(weight = v?.let { Math.round(it * 10) / 10.0 }) } } } }

@Composable private fun FromPhone(what: String) = Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.PhoneAndroid, null, Modifier.size(16.dp), tint = pal.dim); Txt("$what came from your phone. Change a value and it stays yours.", T.small, pal.dim, Modifier.padding(start = 6.dp)) }
@Composable private fun TrainCard(l: DayLog, d: Int, set: Set) = Section(Cat.HEALTH, "Training", true) { val c = Cat.HEALTH; val ctx = LocalCtx.current; 
    Toggle("Workout", l.workout, c.c) { on -> set { it.copy(workout = on) } }
    if (l.workout || l.workoutMin != null || l.workoutType.isNotEmpty()) { Extra(l.workoutType.isNotEmpty()) { WorkoutPick(ctx, l, set) }
        val own = remember(ctx.data.days, d, l.workoutType) { usualMinutes(ctx.data.days, d, l.workouts) }
        DurSlide("Workout time", l.workoutMin, c, 3.0, maxH = 4, hint = hints(d, { it.workoutMin }, { it.toDouble() }, { Math.round(it / 5).toInt() * 5 }).let { h -> if (own == null) h else h.filter { it.first != "Usual" && it.second != own } + ("Usual" to own) }) { v -> set { x -> x.copy(workoutMin = v) } } }
    Extra(l.run) { Toggle("Run", l.run, c.c) { on -> set { it.copy(run = on) } } }
    if (l.run || l.runMin != null || l.runKm != null || l.runSpeed != null) RunFields(l, c.mark, set)
    val ex = listOfNotNull(l.workoutMin?.toDouble(), l.runMinutes); if (ex.isNotEmpty()) LevelTag("Exercise ${Fmt.dur(ex.sum() / 60)}", Level.higher(ex.sum() / 60, g(G.EXER, d))) }

@Composable fun TextSheet(title: String, hint: String, onClose: () -> Unit, start: String = "", onSave: (String) -> Unit) { var t by remember { mutableStateOf(start) }; Sheet(title, onClose) { Field(t, hint) { t = it.take(60) }; BigButton("Save", enabled = t.isNotBlank()) { onSave(t.trim()) } } }

/** Meals you saved: a tap adds one to the day, holding it changes it. */
@OptIn(ExperimentalLayoutApi::class) @Composable private fun Meals(ctx: Ctx, l: DayLog, set: Set) { val c = Cat.NUTR; val ms = ctx.data.meals; var ed by remember { mutableStateOf<Int?>(null) }; var pops by remember { mutableIntStateOf(0) }; var last by remember { mutableIntStateOf(-1) }; val h = androidx.compose.ui.platform.LocalHapticFeedback.current
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { ms.forEachIndexed { i, m -> Row(Modifier.burst(if (last == i) pops else 0, c.c).heightIn(min = 46.dp).tap(CircleShape, give = .9f, onLong = { h.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); ed = i }) { h.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); last = i; pops++; set { it.eat(m) }; ctx.show(Msg("${m.name} added") { set { x -> x.copy(kcal = l.kcal, protein = l.protein, carbs = l.carbs, fats = l.fats) } }) }.background(c.c.copy(alpha = if (pal.dark) .3f else .14f)).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = c.mark); Txt(m.name, T.h3, m = Modifier.padding(start = 5.dp), max = 1, raw = true); m.kcal?.let { Txt("${Fmt.n0(it)} kcal", T.small, pal.dim, Modifier.padding(start = 7.dp), 1) } } }
        Pill(if (ms.isEmpty()) "Save a meal you eat often" else "New meal", icon = Icons.Rounded.BookmarkAdd) { ed = -1 } }
    ed?.let { i -> val old = ms.getOrNull(i); var m by remember(i) { mutableStateOf(old ?: Meal("", l.kcal.takeIf { ms.isEmpty() }, l.protein.takeIf { ms.isEmpty() }, l.carbs.takeIf { ms.isEmpty() }, l.fats.takeIf { ms.isEmpty() })) }
        Sheet(if (old == null) "New meal" else "Change this meal", { ed = null }, Icons.Rounded.Restaurant) { Field(m.name, "Name, such as oats with banana") { m = m.copy(name = it.take(30).replace("\n", "")) }; Two({ NumTile("Calories", m.kcal, "", c, it, 0, 10000.0) { v -> m = m.copy(kcal = v) } }, { NumTile("Protein", m.protein, "g", c, it, 0, 1000.0) { v -> m = m.copy(protein = v) } }); Two({ NumTile("Carbs", m.carbs, "g", c, it, 0, 1000.0) { v -> m = m.copy(carbs = v) } }, { NumTile("Fats", m.fats, "g", c, it, 0, 1000.0) { v -> m = m.copy(fats = v) } })
            Txt("Leave out what you don't know. Hold a meal later to change it.", T.small, pal.dim); BigButton("Save", c.c, icon = Icons.Rounded.Check, enabled = m.name.isNotBlank() && !m.empty) { val x = m.copy(name = m.name.trim()); ctx.store.edit { a -> a.withMeals(if (old == null) a.meals + x else a.meals.mapIndexed { k, y -> if (k == i) x else y }) }; ed = null }; if (old != null) TextButton({ ctx.undoable("Meal removed") { ctx.store.edit { a -> a.withMeals(a.meals.filterIndexed { k, _ -> k != i }) } }; ed = null }, Modifier.fillMaxWidth()) { Txt("Remove this meal", T.h3, LEVELS[1]) } } } }

@Composable private fun FoodCard(l: DayLog, d: Int, set: Set) = Section(Cat.NUTR, more = true) { val c = Cat.NUTR; val ctx = LocalCtx.current; val tk = g(G.KCAL, d); val tp = g(G.PROTEIN, d); val tc = g(G.CARBS, d); val tf = g(G.FATS, d); var targets by remember { mutableStateOf(false) }
    Extra(ctx.data.meals.isNotEmpty()) { Meals(ctx, l, set) }
    NumSlide("Calories", l.kcal, "", c, max(4000.0, 1.5 * (tk.orNull() ?: 0.0)), 25.0, 10000.0, tk, level = { Level.target(it, tk) }, quick = listOf(100.0, 250.0, 500.0), hint = hints(d, { it.kcal }, { it }, { Math.round(it / 10.0) * 10.0 })) { v -> set { x -> x.copy(kcal = v) } }
    Extra(l.protein != null || l.carbs != null || l.fats != null) {
    NumSlide("Protein", l.protein, "g", c, max(200.0, 1.5 * (tp.orNull() ?: 0.0)), 5.0, 1000.0, tp, level = { Level.target(it, tp) }, quick = listOf(10.0, 20.0, 30.0), hint = hints(d, { it.protein }, { it }, { Math.round(it / 1.0) * 1.0 })) { v -> set { x -> x.copy(protein = v) } }
    Two({ NumTile("Carbs", l.carbs, "g", c, it, Level.target(l.carbs.na(), tc), 1000.0, listOf(10.0, 25.0, 50.0), hint = hints(d, { it.carbs }, { it }, { Math.round(it / 1.0) * 1.0 })) { v -> set { x -> x.copy(carbs = v) } } }, { NumTile("Fats", l.fats, "g", c, it, Level.target(l.fats.na(), tf), 1000.0, listOf(5.0, 10.0, 20.0), hint = hints(d, { it.fats }, { it }, { Math.round(it / 1.0) * 1.0 })) { v -> set { x -> x.copy(fats = v) } } })
    }
    if ("food" in l.auto || "water" in l.auto) FromPhone(if ("food" in l.auto) "Food" else "Water")
    val w = l.water; var wo by remember { mutableStateOf(false) }; val gw = g(G.WATER, d); val wl = Level.higher(w.na(), gw); val blue = Cat.PROD.mark
    if (LocalPlain.current) NumberRow("Water", w, 0.0, 10000.0, ctx.data.cup.toDouble(), ctx.data.cup.toDouble(), { "${Fmt.n0(it)} ml" }, { Level.higher(it, gw) }, exact = { wo = true }) { v -> set { x -> x.copy(water = v) } } else {
    Row(Modifier.fillMaxWidth().tap(R20, give = .98f) { wo = true }.background(pal.sunk).water((w ?: 0.0) / (gw.orNull() ?: 2500.0), Cat.PROD.c).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.WaterDrop, null, Modifier.size(17.dp), tint = blue); Txt("Water", T.small, pal.dim, Modifier.padding(start = 6.dp)) }; Row(verticalAlignment = Alignment.CenterVertically) { Roll(if (w == null) "–" else Fmt.n0(w) + " ml", T.h2); if (wl > 0) { Spacer(Modifier.width(8.dp)); LevelDot(wl, 24.dp) } } }
        ctx.data.cup.let { listOf(it.toDouble() to Icons.Rounded.LocalDrink, it * 2.0 to Icons.Rounded.WaterDrop) }.forEach { (q, ic) -> Row(Modifier.padding(start = 8.dp).heightIn(min = 46.dp).tap(CircleShape, give = .86f) { set { x -> x.copy(water = minOf(10000.0, (x.water ?: 0.0) + q)) } }.background(Cat.PROD.c).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(ic, null, Modifier.size(18.dp), tint = Color.White); Txt("+${q.toInt()}", T.h3, Color.White, Modifier.padding(start = 4.dp)) } } }
    Slide(w, 0.0, max(4000.0, 1.5 * (gw.orNull() ?: 0.0)), 50.0, Cat.PROD.c, icon = Icons.Rounded.WaterDrop, goal = gw.orNull(), label = "Water", say = { Fmt.n0(it) + " ml" }, fine = 10.0) { v -> set { x -> x.copy(water = v) } }
    }
    if (wo) NumSheet("Water", "ml", w, listOf(ctx.data.cup.toDouble(), 330.0, 500.0).distinct().sorted(), Cat.PROD.c, max = 10000.0, hints = hints(d, { it.water }, { it }, { Math.round(it / 50.0) * 50.0 }), onClose = { wo = false }) { v -> set { x -> x.copy(water = v) }; wo = false }
    if (l.carbs != null && l.fats != null && l.protein != null) { val t = 4 * (l.carbs + l.protein) + 9 * l.fats; if (t > 0) { val off = Engine.macroOff(l); val good = !off.ok || off <= .1; Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (good) Icons.Rounded.CheckCircle else Icons.Rounded.Warning, null, Modifier.size(18.dp), tint = tone(if (good) 5 else 2).text); Txt("Carbs ${Fmt.pct(4 * l.carbs / t)}, fats ${Fmt.pct(9 * l.fats / t)}, protein ${Fmt.pct(4 * l.protein / t)}. " + if (off.ok) (if (off <= .1) "Macros match the calories." else "Macros are off by ${Fmt.pct(off)}.") else "", T.small, if (good) pal.dim else tone(2).text, Modifier.padding(start = 6.dp)) } } }
    Extra { Row(Modifier.fillMaxWidth().clip(R20).clickable { targets = true }.padding(4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(if (tk.ok) "Targets: ${Fmt.n0(tk)} kcal, ${Fmt.n0(tp)} g protein, ${Fmt.n0(tc)} g carbs, ${Fmt.n0(tf)} g fats" else "Set your daily targets to get a score", T.small, pal.dim, Modifier.weight(1f)); Txt("Change", T.h3, c.mark, Modifier.padding(8.dp)) } }
    if (targets) Sheet("Targets from ${Fmt.date(d)}", { targets = false }) { Txt("They apply from this day until you change them again. Earlier days keep their old targets.", T.small, pal.dim)
        listOf(G.KCAL to "Calories", G.PROTEIN to "Protein (g)", G.CARBS to "Carbs (g)", G.FATS to "Fats (g)").chunked(2).forEach { r -> Two({ m -> NumTile(r[0].second, ctx.data.goal(r[0].first, d), "", c, m, 0, 10000.0) { v -> ctx.store.setGoal(r[0].first, v, d) } }, { m -> NumTile(r[1].second, ctx.data.goal(r[1].first, d), "", c, m, 0, 10000.0) { v -> ctx.store.setGoal(r[1].first, v, d) } }) }
        BigButton("Done", c.c, c.on) { targets = false } } }

@Composable private fun StudyCard(l: DayLog, d: Int, set: Set) = Section(Cat.PROD, more = true) { val c = Cat.PROD; val gs = g(G.SCHOOL, d); val go = g(G.OUTSIDE, d); val gf = g(G.FOCUS, d)
    Extra(l.school != null || l.outside != null) {
    DurSlide("School study", l.school, c, 8.0, gs, { Level.higher(it, gs) }, hint = hints(d, { it.school }, { it.toDouble() }, { Math.round(it / 5).toInt() * 5 })) { v -> set { x -> x.copy(school = v) } }
    DurSlide("Outside school", l.outside, c, 8.0, go, { Level.higher(it, go) }, hint = hints(d, { it.outside }, { it.toDouble() }, { Math.round(it / 5).toInt() * 5 })) { v -> set { x -> x.copy(outside = v) } }
    }
    Extra(l.focus != null || !LocalCtx.current.data.easy) { NumSlide("Focus", l.focus, "%", c, 100.0, 5.0, 100.0, gf, level = { Level.higher(it, gf) }, hint = hints(d, { it.focus }, { it }, { Math.round(it / 5) * 5.0 })) { v -> set { x -> x.copy(focus = v) } } }
    Rating("Productivity", l.prod?.toInt(), c.c, c.on, listOf("1: nothing useful got done", "5: only the necessary things", "10: everything planned, with full focus", "1 nothing useful, 5 the necessary things, 10 everything planned with full focus"), goal = g(G.PROD, d), face = { faceOf(it / 10.0) }) { v -> set { it.copy(prod = v?.toDouble()) } } }

@Composable private fun MoodCard(l: DayLog, d: Int, set: Set) = Section(Cat.MOOD, more = LocalCtx.current.data.partnerOn) { MoodRatings(l, d, set) }
@Composable fun MoodRatings(l: DayLog, d: Int, set: ((DayLog) -> DayLog) -> Unit) { val c = Cat.MOOD
    Rating("Mood", l.mood?.toInt(), c.c, c.on, listOf("1: one of the worst days", "5: an ordinary day", "10: an exceptional day", "1 one of the worst days, 5 ordinary, 10 exceptional"), goal = g(G.MOOD, d), face = { faceOf(it / 10.0) }) { v -> set { it.copy(mood = v?.toDouble()) } }
    Rating("Sociability", l.social?.toInt(), c.c, c.on, listOf("1: no meaningful contact", "5: a few ordinary conversations", "10: lots of warm, meaningful time", "1 no meaningful contact, 5 a few ordinary conversations, 10 lots of warm time"), goal = g(G.SOCIAL, d), face = { faceOf(it / 10.0) }) { v -> set { it.copy(social = v?.toDouble()) } }
    if (LocalCtx.current.data.partnerOn) Extra(l.partner != null) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon(Icons.Rounded.Favorite, null, Modifier.size(20.dp), tint = LocalTint.current ?: pal.go); Txt("Time with partner", T.h3, m = Modifier.weight(1f)); listOf(true to "Yes", false to "No").forEach { (b, t) -> Pill(t, l.partner == b, if (b) YES else NO) { set { it.copy(partner = if (it.partner == b) null else b) } } } } } }

@Composable private fun ScreenCard(l: DayLog, d: Int, set: Set) = Section(Cat.SCREEN) { val c = Cat.SCREEN; val lp = g(G.PC, d); val lf = g(G.PHONE, d)
    DurSlide("PC, without study", l.pc, c, 10.0, lp, { Level.lower(it, lp) }, hint = hints(d, { it.pc }, { it.toDouble() }, { Math.round(it / 5).toInt() * 5 })) { v -> set { x -> x.copy(pc = v) } }
    DurSlide("Phone", l.phone, c, 10.0, lf, { Level.lower(it, lf) }, hint = hints(d, { it.phone }, { it.toDouble() }, { Math.round(it / 5).toInt() * 5 })) { v -> set { x -> x.copy(phone = v) } }
    if (l.pc != null || l.phone != null) { val t = ((l.pc ?: 0) + (l.phone ?: 0)) / 60.0; LevelTag("Total ${Fmt.dur(t)}, limit ${Fmt.dur((lp.orNull() ?: 0.0) + (lf.orNull() ?: 0.0))}", Level.lower(t, (lp.orNull() ?: 0.0) + (lf.orNull() ?: 0.0))) }
    if ("phone" in l.auto) FromPhone("Phone time")
    if (LocalCtx.current.data.counterOn) Rating("Addiction counter", l.counter, c.c, c.on, listOf("0: none today", "1", "2", "3 or more", "How many times today. 0 is a clean day"), 3, 0, level = { if (it == 0) 5 else 4 - it }, face = { faceOf(1 - it / 3.0) }) { v -> set { it.copy(counter = v) } } }

/** Today's habits at a glance. Ticking them happens in the log. */
@Composable fun HabitLink(ctx: Ctx) { val l = ctx.store.day(ctx.today); val hs = ctx.data.habitSlots(ctx.today); val c = Cat.HABITS; val n = hs.count { it in l.habits }; if (hs.isEmpty()) { Empty("No habits yet. Pick a few small things you want to do most days."); return }
    Panel(onClick = { ctx.nav.go(Page.Log(ctx.today, c.name)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("$n of ${hs.size} done today", T.h2, m = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }; Spacer(Modifier.height(10.dp)); Bar(n.toDouble() / hs.size, c.c); Spacer(Modifier.height(10.dp)); @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { hs.forEach { h -> val on = h in l.habits; Row(Modifier.clip(CircleShape).background(if (on) c.c else pal.sunk).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (on) Icons.Rounded.Check else Icons.Rounded.RadioButtonUnchecked, if (on) "Done" else "Not yet", Modifier.size(16.dp), tint = if (on) c.on else pal.dim); Txt(ctx.data.habitName(h, ctx.today), T.small, if (on) c.on else pal.ink, Modifier.padding(start = 6.dp), 1, raw = true) } } }; Spacer(Modifier.height(14.dp)); BigButton("Tick them in the log", c.c, c.on, icon = Icons.Rounded.EditNote) { ctx.nav.go(Page.Log(ctx.today, c.name)) } } }
@Composable fun HabitTicks(day: Int) { val ctx = LocalCtx.current; val l = ctx.store.day(day); val c = Cat.HABITS; val hs = ctx.data.habitSlots(day); val e = ctx.e
    if (hs.isEmpty()) { Txt("No habits yet. Add up to 20, from this day on.", T.small, pal.dim); BigButton("Add habits", c.c, c.on) { ctx.nav.go(Page.Sub("Habits")) }; return }
    val n = hs.count { it in l.habits }; Row(verticalAlignment = Alignment.CenterVertically) { Txt("$n of ${hs.size} done", T.h3, m = Modifier.weight(1f)); LevelTag(Fmt.pct(n.toDouble() / hs.size), Level.higher(n.toDouble(), hs.size.toDouble())) }; Bar(n.toDouble() / hs.size, tone(Level.higher(n.toDouble(), hs.size.toDouble())).fill)
    val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    hs.forEach { h -> val on = h in l.habits; val bg by androidx.compose.animation.animateColorAsState(if (on) c.c else pal.sunk, label = ""); val name = ctx.data.habitName(h, day); var sparks by remember { mutableIntStateOf(0) }
        Row(Modifier.fillMaxWidth().tap(R20) { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); if (!on) sparks++; ctx.log(day) { x -> x.copy(habits = if (on) x.habits - h else x.habits + h) } }.semantics { selected = on; role = Role.Checkbox }.background(bg).padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        if (on) Icon(Icons.Rounded.CheckCircle, null, Modifier.burst(sparks, c.c).pop(), tint = c.on) else Icon(Icons.Rounded.RadioButtonUnchecked, null, tint = pal.dim); Icon(iconFor(name) ?: Icons.Rounded.Grade, null, Modifier.padding(start = 10.dp).size(20.dp), tint = if (on) c.on else c.mark); Txt(name, T.h3, if (on) c.on else pal.ink, Modifier.weight(1f).padding(start = 8.dp)); if (day == ctx.today) { val s = e.habitNow(h); if (s > 0) { Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(16.dp), tint = if (on) c.on else LEVELS[2]); Txt("$s", T.h3, if (on) c.on else pal.dim) } } } } }

@Composable private fun MoneyCard(day: Int) = Section(Cat.FIN) { val ctx = LocalCtx.current; val c = Cat.FIN; var edit by remember { mutableStateOf<Tx?>(null) }; val xs = ctx.data.txs.filter { it.date == day }
    if (day == ctx.today) CaughtCard(ctx, true)
    if (xs.isEmpty()) Txt("Nothing logged. A logged day without purchases counts as a no-spend day.", T.small, pal.dim); xs.forEach { TxRow(it) { edit = it } }
    MoneyAdd(pal.sunk) { edit = Tx(date = day, type = it) }
    edit?.let { TxSheet(it) { edit = null } } }

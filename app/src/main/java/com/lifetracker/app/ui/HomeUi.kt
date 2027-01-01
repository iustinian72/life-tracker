package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

/*
 * Home only shows. A tap on anything opens its page, and what is missing leads to the log. Nothing is typed, ticked or confirmed here.
 */

/** Minutes since midnight, looked up again every minute and whenever the app comes back. */
@Composable fun rememberMinute(): Int { fun now() = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        var m by remember { mutableIntStateOf(now()) }; androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { m = now(); onPauseOrDispose {} }; LaunchedEffect(Unit) { while (true) { delay(60_000); m = now() } }; return m }
/** How many fields of today are filled in, and how many there are. */
private fun putIn(ctx: Ctx): Pair<Int, Int> { val l = ctx.store.day(ctx.today); val n = ctx.data.habitSlots(ctx.today).size; val f = ctx.cats.map { filled(l, it, n, ctx.data) }; return f.sumOf { it.first } to f.sumOf { it.second } }

@Composable fun HomeScreen() { val ctx = LocalCtx.current; val sn = ctx.snap; val list = rememberLazyListState(); val again = ctx.nav.again; LaunchedEffect(again) { if (again > 0) list.animateScrollToItem(0) }
    val g = remember(sn) { if (flies(ctx.store.edition)) sn.campaign() else null }; val minute = rememberMinute(); val (put, all) = remember(ctx.data, ctx.today, ctx.cats) { putIn(ctx) }; val x = remember(sn, minute / 15, put, all) { Glance(sn, minute, put, all) }
    val first = g == null && young(ctx); if (pal.dark) LightBars()
    val cards = if (first) emptyList() else homeCards(ctx, x, g); val order = cards.associateBy { it.key }.let { m -> cardOrder(ctx.store.pref("homeOrder")).mapNotNull { m[it] } }; val rows = pairs(order, LocalDensity.current.fontScale < 1.3f)
    Box(Modifier.fillMaxSize()) { LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(bottom = 130.dp)) {
        item(key = "window") { Column { ShipWindow(ctx, g, x.part == DayPart.DONE); if (g != null && !g.due) Box(Modifier.fillMaxWidth().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { ctx.nav.go(Page.Moon) }.padding(horizontal = 20.dp)) { RouteLine(g.ground.toFloat(), stops(g), say = "${Fmt.pct(g.ground)} ${g.c.goal.way}") } } }
        if (first) { item(key = "first") { FirstDays(ctx) }; return@LazyColumn }
        item(key = "score") { ScoreRow(ctx, x) }
        if (ctx.home("map")) item(key = "week") { WeekLines(ctx, x, Modifier.padding(horizontal = 20.dp)) }
        item(key = "tonight") { Box(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().height(1.dp).background(pal.line)); TonightRow(ctx, x, g) }
        item(key = "dials") { DialRow(ctx, x) }
        item(key = "now") { Column(Modifier.padding(horizontal = 12.dp).padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { BreakCard(ctx); LetterHere(ctx); CheckinCard(ctx); CaughtCard(ctx) } }
        items(rows, key = { r -> r.joinToString("+") { it.key } }) { r -> if (r.size == 1) Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) { r[0].body(Modifier.fillMaxWidth()) } else Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) { r.forEach { it.body(Modifier.weight(1f).fillMaxHeight()) } } }
        item(key = "sometimes") { Sometimes(ctx, g) }
        item(key = "end") { Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) { EditHome(ctx) } } }
        // the distance stays in sight while the page moves under it
        val gone by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }; AnimatedVisibility(gone, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) { SmallWindow(g, Modifier) } } }

/** Named places on the way, and every day on which a part of the tree was finished. */
private fun stops(g: Campaign): List<Float> = listOf(.4f, .65f) + g.tree.filter { it.stand == Stand.DONE && it.end != null && !it.skipped }.map { q -> g.history.getOrElse(q.end!! - g.c.start) { 0.0 }.toFloat() }.filter { it in .03f.. .97f }

// ---------- the day in one number ----------
/** One number, one sentence, and the row of days. On a hard day the sentence comes first, and the number only when somebody asks for it. */
@Composable private fun ScoreRow(ctx: Ctx, x: Glance) { val e = ctx.e; val mute = ctx.store.pref("words") == "1"; val lv = Level.score(x.score, e.target(null)); val soft = !x.before && lv in 1..2 && !mute && ctx.store.pref("soft") != "${ctx.today}"; var open by rememberSaveable { mutableStateOf(false) }; val n = logStreak(ctx).let { if (e.logged[e.ti]) it else it - 1 }; val big = LocalDensity.current.fontScale >= 1.3f
    val quiet = mute || soft; val a = if (quiet) ctx.snap.say.headline else x.line; val b = if (soft) "Hard days count too" else if (mute) "Scores are hidden" else x.more
    @Composable fun streak(m: Modifier) { if (n >= 1) Txt("$n in a row", T.h3, pal.go, m.tap(R16, give = .94f) { ctx.nav.go(Page.Sub("Streaks")) }.semantics { spoken = if (n == 1) "1 day in a row. Open streaks" else "$n days in a row. Open streaks"; role = Role.Button }.padding(6.dp), max = 1) }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).tap(R16, give = .98f) { if (soft) ctx.store.setPref("soft", "${ctx.today}") else open = true }.semantics(true) { role = Role.Button }, verticalAlignment = Alignment.CenterVertically) {
            if (quiet) Box(Modifier.height(58.dp), Alignment.Center) { Icon(Icons.Rounded.Favorite, if (soft) "A hard day. Tap for the number" else null, Modifier.size(38.dp), tint = pal.dim) } else if (x.before) Txt(if (x.score.ok) Fmt.n0(x.score) else "–", T.giant, pal.dim, max = 1) else Count(x.score, T.giant)
            Column(Modifier.padding(start = 14.dp)) { Txt(a, T.h3, if (!quiet && x.good) good else if (!quiet && !x.before && x.score.ok) pal.ink else pal.dim, max = 2); if (b.isNotEmpty()) Txt(b, T.small, pal.dim, max = 2); if (big) streak(Modifier.offset(x = (-6).dp)) } }
        if (!big) streak(Modifier) }
    if (open) Sheet("Life Score", { open = false }, Icons.Rounded.Grade) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(ctx.snap.say.headline, T.h3, m = Modifier.weight(1f)); InfoDot("Life Score") }; if (x.at >= 0) Column { Breakdown(ctx, x.at) } else Txt("Log more of the day to see the breakdown.", T.small, pal.dim); if (x.at >= 0) BigButton(if (x.before) "Open that day" else "Open today", pal.sunk, pal.ink, icon = null) { open = false; ctx.nav.go(Page.Log(ctx.e.date(x.at))) } } }

// ---------- the week ----------
/** Seven days, one line for each area, each with its name. A touch on a name keeps only that line bright, a touch on a day opens it. */
@Composable private fun WeekLines(ctx: Ctx, x: Glance, m: Modifier) { val dn = LocalDensity.current; val week = x.week.filter { it.last >= 0 }; var pick by rememberSaveable { mutableStateOf("") }; val grow by grow(ctx.today, 1100); val ink = pal.ink; val cs = x.week.associate { it.cat to it.cat.line }
    val all = week.flatMap { s -> s.v.filter { it.ok } }; val mid = if (all.isEmpty()) 50.0 else (all.min() + all.max()) / 2; val span = if (all.isEmpty()) 60.0 else max(30.0, all.max() - all.min()); val lo = mid - span / 2
    val gapD = with(dn) { (T.small.lineHeight.toPx() * .95f).toDp() }; val high = max(CELL * 74, gapD * max(1, week.size)); val side = min(84.dp * dn.fontScale.coerceAtMost(1.5f), 130.dp)
    if (x.days < 2) { Txt(if (x.days == 0) "Every area draws a line here, as soon as you log." else "From tomorrow on, every area draws a line here.", T.small, pal.dim, m.padding(vertical = 14.dp)); return }
    Column(m.padding(top = 8.dp)) { BoxWithConstraints(Modifier.fillMaxWidth().height(high)) { val wide = maxWidth - side; val step = (wide - 16.dp) / 6; val hpx = with(dn) { high.toPx() }.toDouble(); val gpx = with(dn) { gapD.toPx() }.toDouble(); fun y(v: Double) = (1 - (v - lo) / span) * (hpx - with(dn) { grid(4) }) + with(dn) { grid(2) }
            val ys = remember(x, high) { spread(week.map { y(it.v[it.last]) - gpx / 2 }, gpx, hpx - gpx) }
            Canvas(Modifier.width(wide + 14.dp).fillMaxHeight().semantics { spoken = "Your areas over the last seven days. Higher is better." }.pointerInput(x.from) { detectTapGestures { o -> val k = ((o.x - 8.dp.toPx()) / step.toPx()).roundToInt().coerceIn(0, 6); ctx.nav.go(Page.Log(x.from + k)) } }) { val g = grid(); val x0 = 8.dp.toPx(); val st = step.toPx(); val end = size.width; fun snapped(v: Double) = (floor(v / g) * g).toFloat()
                (week.filter { it.cat.name != pick } + week.filter { it.cat.name == pick }).forEach { s -> val c = cs.getValue(s.cat).copy(alpha = if (pick.isEmpty() || pick == s.cat.name) 1f else .16f); var q = -1; val lim = x0 + st * 6 * grow
                    for (k in 0..6) { if (!s.v[k].ok) continue; if (q >= 0) { val xa = x0 + st * q; val xb = x0 + st * k; val ya = y(s.v[q]); val yb = y(s.v[k]); var px = xa; var last = ya; while (px < xb && px <= lim) { val now = ya + (yb - ya) * ((px + g - xa) / (xb - xa)).coerceAtMost(1f); val t = snapped(min(last, now)); val b = snapped(max(last, now)); drawRect(c, Offset(px, t - g), Size(g + .5f, b - t + 2 * g)); last = now; px += g } } else if (k == s.last || (k < 6 && !s.v[k + 1].ok)) drawRect(c, Offset(x0 + st * k - g, snapped(y(s.v[k])) - g), Size(3 * g, 3 * g)); q = k }
                    if (grow >= 1f) { val xe = x0 + st * s.last; val ye = y(s.v[s.last]); drawRect(c, Offset(xe - g, snapped(ye) - 2 * g), Size(4 * g, 4 * g)); val to = ys[week.indexOf(s)] + gpx / 2; var px = xe + 5 * g; while (px < end) { drawRect(c.copy(alpha = c.alpha * .6f), Offset(px, snapped(ye + (to - ye) * (px - xe - 5 * g) / (end - xe - 5 * g))), Size(g, g)); px += 2 * g } } } }
            week.forEachIndexed { i, s -> val on = pick == s.cat.name; val v = Fmt.n0(s.v[s.last]); Box(Modifier.offset(x = wide + 18.dp, y = with(dn) { ys[i].toFloat().toDp() }).width(side - 18.dp).height(gapD).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { pick = if (on) "" else s.cat.name }.clearAndSetSemantics { contentDescription = tr(s.cat.area) + ", " + v; role = Role.Button; selected = on; onClick { pick = if (on) "" else s.cat.name; true } }, Alignment.CenterStart) { Fit(s.cat.area, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), clear(cs.getValue(s.cat), pal).copy(alpha = if (pick.isEmpty() || on) 1f else .35f)) } } }
        Box(Modifier.fillMaxWidth().height(20.dp * dn.fontScale.coerceAtMost(1.6f)).padding(top = 2.dp)) { BoxWithConstraints { val step = (maxWidth - side - 16.dp) / 6; for (k in 0..6) Txt(tr(Fmt.WD[Fmt.wd(x.from + k) - 1]).take(1).uppercase(), if (k == 6) T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) else T.small, if (k == 6) ink else pal.dim, Modifier.offset(x = 8.dp + step * k - 12.dp).width(24.dp), 1, TextAlign.Center, raw = true) } } } }

// ---------- tonight ----------
/** What the flight asks of this evening, and how much of the day is still open. */
@Composable private fun TonightRow(ctx: Ctx, x: Glance, g: Campaign?) { var open by rememberSaveable { mutableStateOf(false) }; val l = ctx.store.day(ctx.today); val held = g?.now?.held == true; val q = g?.goal
    val near = g?.takeIf { !it.due }?.let { c -> val a = c.moves.lastOrNull()?.takeIf { it.day == ctx.today }?.ground ?: return@let 0.0; val b = c.moves.getOrNull(c.moves.size - 2)?.ground ?: 0.0; (a - b) * c.c.goal.km } ?: 0.0
    val (a, b, win) = when { g == null -> if (l.plan.isNotBlank()) Triple("One thing for today", l.plan, l.planDone == true) else Triple("Today", if (x.part == DayPart.DONE) "Everything is in" else if (x.put == 0) "Nothing is in yet" else "${x.put} of ${x.all} are in", false)
        g.due -> Triple("The time is up", "See how far you came", false); g.signal != null -> Triple("Something to decide", g.signal!!.signal.title, false); g.arrived -> Triple(g.c.name, "You can land", false)
        x.part == DayPart.DONE && near >= 1 -> Triple(g.c.name, "+${way(near)} closer today", true); q == null -> Triple(g.c.name, "What comes next is up to you", false)
        held -> Triple("Held today", g.aimText(q)?.takeIf { !g.c.strict } ?: q.title, true); else -> Triple("Tonight", g.aimText(q)?.takeIf { !g.c.strict } ?: q.title, false) }
    fun go() { when { g == null -> ctx.nav.go(Page.Log(ctx.today, if (l.plan.isNotBlank()) "plan" else "")); g.due || g.arrived -> ctx.nav.go(Page.Moon); else -> open = true } }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).tap(R16, give = .98f) { go() }.semantics(true) { role = Role.Button }) { Txt(a, T.small, pal.dim, max = 1, raw = g != null && a == g.c.name); Txt(b, T.h3, if (win) good else pal.ink, max = 5, raw = g == null && b == l.plan) }
        if (x.part == DayPart.DONE) { if (win) GoodWord("Done", Modifier.padding(start = 12.dp, end = 6.dp)) } else if (x.part == DayPart.DAY && x.toGo > 0) Row(Modifier.padding(start = 12.dp).tap(R16, give = .94f) { ctx.nav.go(Page.Log(ctx.today)) }.semantics(true) { role = Role.Button; spoken = "${x.toGo} still to go. Opens the log" }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${x.toGo} to go", T.h3, pal.go, max = 1); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) } }
    // confirming belongs to the log. Until that page is redesigned, the card of the flight opens from here
    if (open) Sheet(g?.c?.name ?: "Tonight", { open = false }, Icons.Rounded.RocketLaunch) { FocusCard(ctx, home = true); BigButton("Open the flight", pal.sunk, pal.ink, icon = null) { open = false; ctx.nav.go(Page.Moon) } } }

// ---------- the dials ----------
@Composable private fun DialRow(ctx: Ctx, x: Glance) { val l = x.dials(ctx.store.pref("dials").split(",")); if (l.isEmpty()) return; val two = LocalDensity.current.fontScale >= 1.5f; fun go(q: Gauge) { if (q.known == Known.IN) { if (q.stat == S.HABITN) ctx.nav.go(Page.Sub("Habits")) else openCat(ctx, q.cat) } else ctx.nav.go(Page.Log(ctx.today, q.cat.name)) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp)) { val per = if (two) 2 else 4; val d = min(if (two) 120.dp else CELL * 52, maxWidth / per - 6.dp); Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { l.chunked(per).forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { q -> Dial(q, d, Modifier.weight(1f)) { go(q) } }; repeat(per - r.size) { Spacer(Modifier.weight(1f)) } } } } } }

// ---------- the cards ----------
/** One card of Home. [half]: two of them share a row. */
class HomeCard(val key: String, val half: Boolean = false, val body: @Composable (Modifier) -> Unit)
/** Every card, in the order everybody starts with, and what it is called in "Edit Home". */
val CARDS: List<Pair<String, String>> = listOf("habits" to "Habits", "timer" to "Timer", "money" to "Safe to spend", "ship" to "Next ship", "lab" to "Lab", "moves" to "What moves you", "past" to "A year ago", "flight" to "Numbers of the flight", "tsar" to "Tsar or Jenica", "areas" to "All areas", "tools" to "Tools: focus, breathe, ask", "doors" to "Doors to every part")
/** The order somebody chose. Cards that came later stand where they belong, and nothing is lost when a name is unknown. */
fun cardOrder(saved: String): List<String> { val all = CARDS.map { it.first }; val had = saved.split(",").filter { it in all }.distinct(); if (had.isEmpty()) return all; val out = had.toMutableList(); all.forEachIndexed { i, k -> if (k !in out) { val before = all.take(i).lastOrNull { it in out }; out.add(if (before == null) 0 else out.indexOf(before) + 1, k) } }; return out }
/** Puts half cards side by side. One that is left alone takes the whole row. */
fun pairs(l: List<HomeCard>, side: Boolean): List<List<HomeCard>> { val out = ArrayList<List<HomeCard>>(); var wait: HomeCard? = null; for (c in l) { if (!c.half || !side) { wait?.let { out += listOf(it) }; wait = null; out += listOf(c) } else if (wait == null) wait = c else { out += listOf(wait, c); wait = null } }; wait?.let { out += listOf(it) }; return out }

@Composable private fun homeCards(ctx: Ctx, x: Glance, g: Campaign?): List<HomeCard> { val e = ctx.e; val sn = ctx.snap; val slots = ctx.data.habitSlots(ctx.today); val trial = ctx.data.trialOn(ctx.today); val law = remember(sn) { sn.ins.topLaws.firstOrNull() }; val mem = remember(sn) { memoryOf(e) }; val can = ctx.store.edition == Edition.CORE || ctx.store.edition == Edition.ACE
    return buildList { if (Cat.HABITS in ctx.cats && slots.isNotEmpty()) add(HomeCard("habits") { HabitsCard(ctx, x, it) }); if (Cat.PROD in ctx.cats) add(HomeCard("timer", true) { TimerCard(ctx, x, it) }); if (Cat.FIN in ctx.cats) add(HomeCard("money", true) { SafeCard(ctx, x, it) }); add(HomeCard("ship", true) { NextShip(ctx, it) }); if (can && trial != null && trial.on(ctx.today) != null) add(HomeCard("lab", true) { LabCard(ctx, trial, it) })
        if (law != null) add(HomeCard("moves") { MovesCard(ctx, law, it) }); if (mem != null) add(HomeCard("past") { PastCard(ctx, mem, it) }); if (g != null && !g.due && !g.arrived && g.fronts.isNotEmpty()) add(HomeCard("flight") { m -> Column(m, Arrangement.spacedBy(8.dp)) { ClusterRow(ctx, g); if (g.aloft > 0 || g.store > 0) Txt(listOfNotNull(if (g.aloft > 0) "${g.aloft} ${if (g.aloft == 1) "day in the air" else "days in the air"}" else null, if (g.store > 0) "${g.store} ${if (g.store == 1) "day in reserve" else "days in reserve"}" else null).joinToString(", "), T.small, pal.dim, Modifier.padding(horizontal = 8.dp)) } })
        add(HomeCard("tsar") { TsarOnBoard(ctx, it) }); add(HomeCard("areas") { Box(it) { CatList(ctx) } }); add(HomeCard("tools") { Box(it) { ToolRow(ctx) } }); if (e.daysLogged >= 4 || ctx.store.demo) add(HomeCard("doors") { Box(it) { Doors(ctx, homeDoors(ctx)) } }) }.filter { ctx.home(it.key) } }

@Composable private fun Title(s: String, right: String = "", c: Color = pal.dim) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Txt(s, T.h3, m = Modifier.weight(1f), max = 1); if (right.isNotEmpty()) Txt(right, T.h3, c, max = 1) }

@Composable private fun HabitsCard(ctx: Ctx, x: Glance, m: Modifier) { val e = ctx.e; val day = ctx.store.day(ctx.today); val l = ctx.data.habitSlots(ctx.today).filter { it !in day.off || it in day.habits }; val n = l.count { it in day.habits }; val whole = n == l.size; val one = LocalDensity.current.fontScale >= 1.3f
    Block(m, say = if (whole) "Open your habits" else "Open the log", onClick = { if (whole || x.part == DayPart.MORNING) ctx.nav.go(Page.Sub("Habits")) else ctx.nav.go(Page.Log(ctx.today, Cat.HABITS.name)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Habits", T.h3, m = Modifier.weight(1f)); if (whole) GoodWord("$n of ${l.size}") else Txt("$n of ${l.size}", T.h3, if (n > 0) good else pal.dim) }; Spacer(Modifier.height(10.dp))
        val top = l.take(8); top.chunked(if (one) 1 else 2).forEach { r -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), Arrangement.spacedBy(8.dp)) { r.forEach { i -> val on = i in day.habits; Row(Modifier.weight(1f).semantics(true) { spokenState = if (on) "done" else "not yet" }, verticalAlignment = Alignment.CenterVertically) { TickBlock(on, 21.dp); Txt(ctx.data.habitName(i, ctx.today), T.body, if (on) pal.ink else pal.dim, Modifier.padding(start = 10.dp), 1) } }; if (r.size == 1 && !one) Spacer(Modifier.weight(1f)) } }
        if (l.size > top.size) Txt("and ${l.size - top.size} more", T.small, pal.dim, Modifier.padding(top = 4.dp)) } }

@Composable private fun TimerCard(ctx: Ctx, x: Glance, m: Modifier) { val v = ctx.e[S.STUDY][ctx.e.ti]; val goal = listOf(G.SCHOOL, G.OUTSIDE).mapNotNull { ctx.data.goal(it, ctx.today) }.sum(); val u = x.usually(S.STUDY)
    Block(m, say = "Open the timer", onClick = { ctx.nav.go(Page.Sub("Focus")) }) { Title("Timer"); Fit(if (v.ok) Fmt.dur(v) else "0 min", T.h1, if (v.ok) pal.ink else pal.dim); Txt(if (goal > 0) "goal ${Fmt.dur(goal)}" else if (u.ok) "usual ${Fmt.dur(u)}" else "studied today", T.small, pal.dim, max = 2); Spacer(Modifier.height(12.dp)); Spacer(Modifier.weight(1f)); BlockBar(if (!v.ok) 0.0 else if (goal > 0) v / goal else if (u.ok && u > 0) v / u else 1.0, Cat.PROD.line) } }

@Composable private fun SafeCard(ctx: Ctx, x: Glance, m: Modifier) { val y = ctx.snap.money; val u = x.usually(S.SPENT); val now = ctx.e[S.SPENT][ctx.e.ti].let { if (it.ok) it else 0.0 }
    Block(m, say = "Open money", onClick = { openFin(ctx, "Overview") }) { Title("Safe to spend"); if (y.known) { Fit("${Fmt.n0(y.safeToSpend)} lei", T.h1, pal.ink); Txt(if (now > 0) "${Fmt.n0(now)} lei spent today" else if (u.ok) "usual ${Fmt.n0(u)} lei" else "nothing spent today", T.small, pal.dim, max = 2); Spacer(Modifier.height(12.dp)); Spacer(Modifier.weight(1f)); BlockBar(y.safeToSpend / max(1e-9, y.safeToSpend + now), Cat.FIN.line) } else { Fit(if (y.now.spent > 0) "${Fmt.n0(y.now.spent)} lei" else "–", T.h1, pal.ink); Txt(if (y.now.spent > 0) "spent this month" else "Set a budget, and this becomes a real number", T.small, pal.dim) } } }

@Composable private fun NextShip(ctx: Ctx, m: Modifier) { val h = remember(ctx.snap) { Hours(ctx.snap) }; val n = h.next
    Block(m, say = "See all ships", onClick = { ctx.nav.go(Page.Sub("Ships")) }) { Title(if (n == null) "Your ship" else "Next ship"); HullPic(min(23, h.at + 1), Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp).size(76.dp, 84.dp)); Txt(if (n == null) h.hull.label else "${n.label}, ${Fmt.n0(h.left.toDouble())} hours to go", T.small, pal.ink, Modifier.align(Alignment.CenterHorizontally), 2, TextAlign.Center); h.eta?.let { Txt(if (it == 1) "maybe tomorrow" else "about ${Fmt.dm(ctx.today + it)}", T.small, pal.dim, Modifier.align(Alignment.CenterHorizontally), 1) }; Spacer(Modifier.height(10.dp)); Spacer(Modifier.weight(1f)); BlockBar(h.part, pal.go) } }

/** The experiment that is running. Its result stays closed until the last day. */
@Composable private fun LabCard(ctx: Ctx, t: Trial, m: Modifier) { var open by rememberSaveable { mutableStateOf(false) }; val day = ctx.today - t.start + 1; val on = t.on(ctx.today) == true; val miss = ctx.today in t.missed
    Block(m, say = "Open the experiment", onClick = { open = true }) { Title("Lab"); Txt(t.what, T.small, pal.dim, Modifier.padding(top = 2.dp), 2); Spacer(Modifier.height(10.dp)); Spacer(Modifier.weight(1f)); DayBlocks(day, t.days, Cat.HEALTH.line); Txt("day $day of ${t.days}", T.small, pal.dim, Modifier.padding(top = 10.dp), 1); Txt(if (miss) "Left out today" else if (on) "Today with it" else "Today without it", T.small, pal.ink, max = 1) }
    if (open) Sheet("Lab", { open = false }, Icons.Rounded.Science) { TrialCard(ctx); if (ctx.store.edition == Edition.ACE) BigButton("Open the lab", pal.sunk, pal.ink, icon = null) { open = false; ctx.nav.go(Page.Sub("Experiment Lab")) } } }

@Composable private fun MovesCard(ctx: Ctx, law: Law, m: Modifier) { val v = remember(law) { law.steps() }; Block(m, say = "See what moves you", onClick = { ctx.nav.go(Page.Insight("Laws")) }) { Row(verticalAlignment = Alignment.Bottom) { Column(Modifier.weight(1f).padding(end = 12.dp)) { Txt("What moves you", T.h3); Txt(law.text, T.body, pal.dim, Modifier.padding(top = 4.dp), 4) }; if (v.isNotEmpty()) StepBars(v, if (law.good > 0) good else law.about.lastOrNull()?.cat?.line ?: pal.go, Modifier.size(CELL * 62, CELL * 36)) } } }

@Composable private fun PastCard(ctx: Ctx, p: Memory, m: Modifier) = Block(m, say = "Open that day", onClick = { ctx.nav.go(Page.Log(p.day)) }) { Title(p.ago, if (p.score.ok && ctx.store.pref("words") != "1") Fmt.n0(p.score) else ""); if (p.note.isNotEmpty()) Txt("\u201C${p.note}\u201D", T.body, pal.dim, Modifier.padding(top = 4.dp), 4, raw = true) else Txt(Fmt.wdm(p.day), T.body, pal.dim, Modifier.padding(top = 4.dp)) }

/** What only matters now and then. Each one decides for itself whether it has something to say. */
@Composable private fun Sometimes(ctx: Ctx, g: Campaign?) { val e = ctx.e; val sn = ctx.snap; val nav = ctx.nav
    Column(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(12.dp)) { if (g != null) VoiceAsk(ctx); if (g == null) { OneThing(ctx, link = true); MoonInvite(ctx) }; if (ctx.data.trialOn(ctx.today) == null) TrialCard(ctx); if (g == null) FirstTrialCard(ctx); if (e.gap() < 2) Missed(ctx); FirstSteps(ctx); MonthCards(ctx)
        val rl = remember(sn) { RecapList(sn, ctx.store.demo) }; rl.onHome?.let { WrappedCard(ctx, it, "Play your year") }
        rl.months.firstOrNull()?.takeIf { ctx.today.date().dayOfMonth <= 3 && it == ctx.today.date().withDayOfMonth(1).minusMonths(1).ep() && rl.onHome == null }?.let { m -> RecapHint("Your month is ready", "A few quick cards about the last one") { nav.go(Page.Sub("recap:month:$m")) } }
        rl.weeks.firstOrNull()?.takeIf { Fmt.wd(ctx.today) == 1 && it == ctx.today - 7 }?.let { x -> RecapHint("Your week is ready", "A few quick cards about the last seven days") { nav.go(Page.Sub("recap:week:$x")) } }
        BackupWarn(ctx) } }
@Composable private fun RecapHint(t: String, s: String, go: () -> Unit) = Block(onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(28.dp), tint = pal.go); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(t, T.h3); Txt(s, T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } }

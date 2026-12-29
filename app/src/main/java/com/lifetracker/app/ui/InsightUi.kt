package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

/** Where the tabs of earlier versions went. */
fun insightTab(s: String) = when (s) { "Alerts" -> "Alerts"; "Laws", "Connections" -> "Connections"; "Trends", "Charts", "Everything" -> "Trends"; else -> "Summary" }

/** Four tabs: what it comes down to, how it moves, what goes with what, and what needs attention. Each number has one place in the app. */
@Composable
fun InsightScreen(start: String) {
    val ctx = LocalCtx.current; var tab by rememberSaveable(start) { mutableStateOf(insightTab(start)) }; val st = rememberLazyListState(); LaunchedEffect(tab) { st.scrollToItem(0) }; val open = ctx.snap.w.open; LaunchedEffect(tab, open) { if (tab == "Alerts") ctx.store.see(open.map { it.no }) }
    var law by remember { mutableStateOf<Law?>(null) }; var stat by remember { mutableStateOf<S?>(null) }; var pick by rememberSaveable { mutableStateOf(S.LIFE) }; var per by rememberSaveable { mutableStateOf("Weeks") }; var kind by rememberSaveable { mutableStateOf("In words") }; var year by rememberSaveable { mutableIntStateOf(ctx.today.date().year) }; var long by rememberSaveable { mutableStateOf(false) }
    PageList("Insights", false, { Tabs(listOf("Summary", "Trends", "Connections", "Alerts"), tab, label = { if (it == "Alerts") "Icarus" else it }) { tab = it } }, st) {
        if (ctx.hint("insight")) item { Hint(ctx, "insight") }
        when (tab) { "Summary" -> summary(ctx, pick, { pick = it }) { stat = it }; "Trends" -> trends(ctx, pick, { pick = it }, year, { year = it }, per, { per = it }, long, { long = it }) { stat = it }; "Connections" -> { item { AskLink(ctx) }; laws(ctx, kind, { kind = it }) { law = it } }; else -> alertsTab(ctx) }
    }
    law?.let { l -> Sheet("Personal law", { law = null }) { Txt(l.text, T.h2); if (l.x != null) Scatter(l, if (l.good > 0) tone(5).text else if (l.good < 0) tone(1).text else pal.go); Panel(color = pal.sunk) { KV("Correlation (r)", l.value, "From -1 to +1, weekday pattern removed", if (l.good > 0) 5 else if (l.good < 0) 1 else 0, ""); KV("Days together", "${l.days}"); if (l.test != null) KV("Chance alone", if (l.test.p < .001) "under 1 in 1,000" else "about 1 in ${Fmt.n0(1 / l.test.p)}", "How often unrelated days would look like this", icon = Icons.Rounded.Casino); KV("Status", l.status); if (LocalEdition.current == Edition.ACE) Certainty(l) }; Txt("A law shows two things that move together. It does not prove that one causes the other. An experiment can tell you more.", T.small, pal.dim); if (LocalEdition.current == Edition.ACE) l.about.getOrNull(1)?.takeIf { it in TRIAL_STATS }?.let { s -> BigButton("Test it in the Experiment Lab", pal.sunk, pal.ink, icon = Icons.Rounded.Science) { law = null; ctx.nav.go(Page.Sub("Experiment Lab:" + s.name)) } } } }
    stat?.let { StatSheet(ctx, it) { stat = null } }
}

private fun LazyListScope.alertsTab(ctx: Ctx) { val w = ctx.snap.w; val none = ctx.e.daysLogged == 0; val act = w.open.count { it.level == 1 }; val watch = w.open.count { it.level == 2 }; val good = w.open.count { it.level == 3 }
    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(Triple("Act now", act, if (act == 0) 5 else 1), Triple("Watch", watch, if (watch == 0) 5 else 2), Triple("Good news", good, if (good == 0) 0 else 6)).forEach { (l, n, k) -> Stat(l, "$n", Modifier.weight(1f), level = k, mark = false, icon = when (l) { "Act now" -> Icons.Rounded.PriorityHigh; "Watch" -> Icons.Rounded.Visibility; else -> Icons.Rounded.Celebration }) } } }
    if (act + watch == 0) item { Panel(color = pal.btn, on = Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.VerifiedUser, null, Modifier.pop().size(40.dp)); Column(Modifier.padding(start = 14.dp)) { Txt(called("All good", ctx.data.name), T.h1); Txt("Nothing needs your attention. ${w.alerts.size} rules are checked after every change.", T.small) } } } }
    items(w.open) { AlertCard(it) }
    item { Head(if (w.open.isEmpty()) "All ${w.alerts.size} rules" else "The other ${w.alerts.size - w.open.size} rules", "They clear by themselves when the condition ends", icon = Icons.Rounded.FactCheck) }
    listOf(1 to "Act now", 2 to "Watch", 3 to "Good news").forEach { (lv, t) -> item { Panel { val k = tone(if (lv == 3) 6 else lv); Row(verticalAlignment = Alignment.CenterVertically) { Sym(when (lv) { 1 -> Icons.Rounded.PriorityHigh; 2 -> Icons.Rounded.Visibility; else -> Icons.Rounded.Celebration }, k.text, 30.dp); Txt(t, T.h2, m = Modifier.padding(start = 10.dp)) }
        w.alerts.filter { it.level == lv && !it.on }.forEach { a -> KV(a.name, if (none) "No data yet" else if (lv == 3) "Not yet" else "All good", a.rule, if (none || lv == 3) 0 else 5) } } } }
    item { Head("Thresholds", "Change when each alert fires") }; item { Panel { SETTINGS.filter { it.first.startsWith("a_") }.forEach { NumRow(ctx, it.first, it.second) } } } }

/** Editable number with its default. Fractions show as percent. */
@Composable fun NumRow(ctx: Ctx, key: String, label: String, pct: Boolean = key in setOf("a_screen", "a_ladder", "a_impulse", "a_risk", "moneyMin", "shareAvg", "shareMin"), max: Double = if (key == "a_lawr") 1.0 else 1000.0) { var o by remember { mutableStateOf(false) }; val now = ctx.data.num(key); val v = Pending.num(ctx, key)
    fun put(x: Double) = Pending.put("num:$key", x, now) { ctx.store.setNum(key, x) }
    if (pct || max == 100.0 || max == 1.0) { val k = if (pct) 100.0 else 1.0; SlideRow(label, v * k, max * (if (pct && max != 100.0) .1 else 1.0), if (max == 1.0) .05 else 1.0, pal.btn, { if (pct) Fmt.n0(it) + "%" else if (max == 1.0) String.format(java.util.Locale.US, "%.2f", it) else Fmt.trim(it) }, exact = { o = true }) { x -> put(x / k) } } else KV(label, if (pct) Fmt.pct(v) else if (key == "a_lawr") String.format(java.util.Locale.US, "%.2f", v) else Fmt.trim(v)) { o = true }
    if (o) NumSheet(label, if (pct) "%" else "", if (pct) round(v * 1000) / 10 else v, clear = false, max = if (pct) 100.0 else max, ok = "Done", onClose = { o = false }) { x -> if (x != null) put(if (pct) x / 100 else x); o = false } }

private fun LazyListScope.summary(ctx: Ctx, pick0: S, set: (S) -> Unit, open: (S) -> Unit) { val e = ctx.e; val sn = ctx.snap; val ins = sn.ins
    item { Panel(color = pal.btn, on = Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.pop().size(36.dp)); Txt(sn.say.headline, T.h1, m = Modifier.padding(start = 14.dp)) }
        Spacer(Modifier.height(14.dp)); Row(Modifier.fillMaxWidth().clip(R20).background(Color.White.copy(alpha = .16f)).padding(vertical = 9.dp)) { listOf("7 days" to e.mean(S.LIFE, 7), "30 days" to e.mean(S.LIFE, 30), "Year" to (ins.years.lastOrNull()?.avgs?.get(0) ?: NA), "Target" to e.target(null)).forEach { (l, x) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Count(x, T.h1); Txt(l, T.tiny, max = 1) } } } } }
    if (sn.say.home.isNotEmpty()) item { BriefCard(sn.say.home, { b -> b.cat?.let { ctx.nav.go(Page.Line(it)) } }) }
    val up = ins.improved.filter { it.s.cat == null || it.s.cat in ctx.cats }; val down = ins.slipping.filter { it.s.cat == null || it.s.cat in ctx.cats }
    if (up.isNotEmpty() || down.isNotEmpty()) { item { Head("What changed this month", "Last 30 days against the 30 before. Tap one for its history", icon = Icons.Rounded.SwapVert) }; item { Panel { up.forEach { KV(it.s.label, Fmt.pct(abs(it.change)) + " better", level = 5) { open(it.s) } }; down.forEach { KV(it.s.label, Fmt.pct(abs(it.change)) + " worse", level = 1) { open(it.s) } } } } }
    item { Head("What moves your score", "Points each category adds, and what it leaves out", icon = Icons.Rounded.PieChart) }; item { Panel { Breakdown(ctx, e.li) } }
    if (ins.split.shares.isNotEmpty()) item { SwingCard(ctx) }
    forecasts(ctx, pick0, set)
}

/** What the ups and downs of the Life Score come from. The parts add up to all of them. */
@Composable private fun SwingCard(ctx: Ctx) { val s = ctx.snap.ins.split; val l = s.shares; val top = l.maxOf { it.share }; Panel { Txt("Behind the ups and downs", T.h2); Txt(s.text ?: "", T.body, m = Modifier.padding(top = 4.dp)); l.forEach { x -> val n = x.cat?.label ?: "Weakest category"; val c = x.cat?.mark ?: pal.dim; Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { if (x.cat != null) Bullet(x.cat, 28.dp) else Sym(Icons.Rounded.Balance, pal.dim, 28.dp); Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Txt(n, T.small); Bar(max(0.0, x.share) / top, c, h = 8.dp) }; Txt(Fmt.pct(x.share), T.h3, if (x.share < -.005) pal.dim else pal.ink) } }
    Txt("From ${s.days.size} complete days. The weakest category of each day counts extra in the score, so it has a line of its own." + if (l.any { it.share < -.005 }) " A minus means it tends to rise when the rest falls." else "", T.small, pal.dim, Modifier.padding(top = 12.dp)) } }

private fun LazyListScope.trends(ctx: Ctx, pick0: S, set: (S) -> Unit, year: Int, setYear: (Int) -> Unit, per: String, setPer: (String) -> Unit, long: Boolean, setLong: (Boolean) -> Unit, open: (S) -> Unit) { val e = ctx.e; val ins = ctx.snap.ins; fun ch(f: @Composable () -> Unit) = item { f() }
    item { Head("Last 7 days", "Tap a square to open that day", icon = Icons.Rounded.DateRange) }; item { Week(ctx) }; item { RewindCard(ctx) }
    val opts = listOf(S.LIFE) + ctx.cats.map { S.of(it) } + S.MOOD; val pick = if (pick0 in opts) pick0 else S.LIFE; val y0 = e.first.date().year; val y1 = ctx.today.date().year
    item { Head("The whole year", "One square a day", icon = Icons.Rounded.CalendarMonth) }; item { Tabs(opts, pick, label = { it.label }, onPick = set) }; if (y1 > y0) item { Tabs((y0..y1).toList(), year, onPick = setYear) }; ch { YearPixels(e, pick, year) { ctx.nav.go(Page.Log(it)) } }
    lifeCharts(ctx)
    val all = when (per) { "Weeks" -> ins.weeks; "Months" -> ins.months; else -> ins.years }.reversed(); val ps = all.take(if (long) 26 else 5)
    item { Head("Over time", if (all.size > 1) "Tap one to compare it with another" else null) }; item { Tabs(listOf("Weeks", "Months", "Years"), per, onPick = setPer) }
    item { val q = all.take(12).reversed(); Plot("Life Score by ${per.lowercase().dropLast(1)}", q.map { if (per == "Weeks") it.start.date().let { d -> "${d.dayOfMonth}/${d.monthValue}" } else if (per == "Months") it.label.take(3) else it.label }, listOf(Ser("Life Score", q.map { it.avgs[0] }, pal.go)), 100.0, fmt = { Fmt.n1(it) }, full = q.map { it.label }, level = { v, _ -> e.level(S.LIFE, v) }) }
    items(ps, key = { "p$per${it.start}" }) { p -> var cmp by remember { mutableStateOf(false) }; if (cmp) CompareSheet(ctx, p, all) { cmp = false }; Panel(pad = 16.dp, onClick = if (all.size > 1) ({ cmp = true }) else null) { Row { Column(Modifier.weight(1f)) { Txt(p.label, T.h3); Txt("${p.days} days logged", T.small, pal.dim) }; LevelTag(Fmt.n0(p.avgs[0]), e.level(S.LIFE, p.avgs[0]), T.h1) }; Row(Modifier.padding(top = 10.dp)) { ctx.cats.forEach { c -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { val v = p.avgs[S.of(c).ordinal]; Bullet(c, 26.dp); Txt(Fmt.n0(v), T.h3, if (v.ok) tone(e.level(S.of(c), v)).text else pal.dim) } } } } }
    if (all.size > 5) item { Pill(if (long) "Show fewer" else "Show more", icon = if (long) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore, m = Modifier.fillMaxWidth()) { setLong(!long) } }
    item { Head("Time so far", icon = Icons.Rounded.HourglassEmpty) }; item { TimeSoFar(ctx) }
    item { Fold(ctx, "tables", "Side by side", "Every score in one table: trends and weekdays") { Tables(ctx, null, open) } } }

/** How far the week, month and year are, and how much has been recorded. */
/** One week, month or year next to any other. */
@Composable private fun CompareSheet(ctx: Ctx, a: Period, all: List<Period>, close: () -> Unit) { val e = ctx.e; val others = all.filter { it.start != a.start }; var b by remember { mutableStateOf(others.firstOrNull { it.start < a.start } ?: others.first()) }; val rows = remember(b) { compare(a, b, listOf(S.LIFE) + ctx.cats.map { S.of(it) } + ctx.cats.flatMap { ctx.mets(it) }) }; val (scores, rest) = rows.partition { it.s == S.LIFE || it.s.cat?.let { c -> S.of(c) == it.s } == true }
    Sheet(a.label, close, Icons.Rounded.SwapVert) { Txt("Compared with", T.h3); Tabs(others.take(24), b, label = { it.label }, icon = { null }) { b = it }
        @Composable fun part(t: String, l: List<Pairing>) { if (l.isNotEmpty()) Panel(color = pal.sunk) { Txt(t, T.h3); l.forEach { c -> KV(if (c.s == S.LIFE) "Life Score" else c.s.cat?.takeIf { S.of(it) == c.s }?.label ?: c.s.label, "${Fmt.stat(c.s, c.now)} (${Fmt.stat(c.s, c.then)})", if (c.s.dir == 0) null else if (abs(c.better) < .02) "about the same" else if (abs(c.better) > 9.99) (if (c.better > 0) "much better" else "much worse") else Fmt.pct(abs(c.better)) + (if (c.better > 0) " better" else " worse"), if (c.s.dir == 0 || abs(c.better) < .02) 0 else if (c.better > 0) 5 else 1) } } }
        part("Scores", scores); part("Averages per day", rest); if (rows.isEmpty()) Empty("These two have nothing logged in common.") else Txt("The number in brackets is ${b.label}. Days logged: ${a.days} and ${b.days}.", T.small, pal.dim) } }

@Composable private fun TimeSoFar(ctx: Ctx) { val e = ctx.e; val d = ctx.today.date(); val end = d.withDayOfYear(1).plusYears(1).ep(); val (n, k) = remember(ctx.snap) { observations(e) }
    Panel { listOf(Triple("Week", Fmt.wd(ctx.today) / 7.0, "day ${Fmt.wd(ctx.today)} of 7"), Triple("Month", d.dayOfMonth.toDouble() / d.lengthOfMonth(), "day ${d.dayOfMonth} of ${d.lengthOfMonth()}"), Triple("Year", d.dayOfYear.toDouble() / d.lengthOfYear(), "${end - ctx.today - 1} days left"), Triple("Days logged", e.daysLogged.toDouble() / e.n, "${e.daysLogged} of ${e.n}")).forEach { (l, p, s) -> Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Txt(l, T.h3, m = Modifier.width(100.dp)); Bar(p, pal.go, Modifier.weight(1f)); Txt(s, T.small, pal.dim, Modifier.width(104.dp).padding(start = 10.dp)) } }
        if (n > 0) KV("Numbers recorded", Fmt.n0(n.toDouble()), "$k different things"); if (ctx.snap.ins.bounceBack.ok) KV("Bounce-back time", Fmt.n1(ctx.snap.ins.bounceBack) + " days", "to recover from a bad stretch") } }

private fun LazyListScope.laws(ctx: Ctx, kind: String, set: (String) -> Unit, open: (Law) -> Unit) { val ins = ctx.snap.ins; val need = ctx.data.num("a_lawn").toInt(); fun list(t: String, s: String, l: List<Law>, e: String) { item { Head(t, s) }; if (l.isEmpty()) item { Empty(e) } else items(l) { x -> LawCard(x, onClick = if (x.x != null) ({ open(x) }) else null) } }
    if (ctx.e.daysLogged < 20) { item { Panel { Txt("What goes with what", T.h2); Txt("Give it two or three months. A pattern only shows up here once it is very unlikely to be luck.", T.body, pal.dim, Modifier.padding(top = 4.dp)); Spacer(Modifier.height(12.dp)); Bar(ctx.e.daysLogged / 60.0, pal.go); Txt("${ctx.e.daysLogged} of about 60 days", T.small, pal.dim, Modifier.padding(top = 6.dp)) } }; return }
    item { Tabs(listOf("In words", "Same day", "Next day", "Habits") + (if (ctx.data.live.isEmpty() && ins.own.laws.isEmpty()) emptyList() else listOf("Trackers")) + listOf("Combinations", "Sweet spots", "Grid"), kind, onPick = set) }
    when (kind) {
        "In words" -> { val say = ctx.snap.say; if (say.helps.isEmpty() && say.hurts.isEmpty()) item { Empty("Nothing is certain yet. Real patterns often need two or three months, and the app doesn't guess.") }
            listOf(Triple("What goes with your better days", say.helps, 1), Triple("What goes with your worse days", say.hurts, -1)).forEach { (t, l, m) -> if (l.isNotEmpty()) { item { Head(t, icon = if (m > 0) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbDown) }; item { BriefCard(l.take(6).map { Brief(it.first, m, it.second.about.first().label) }) } } } }
        "Same day" -> list("Same-day laws", "Things that move together on the same day", ins.sameDay.take(20), "No link has passed the test yet. It starts at $need logged days, and you have ${ctx.e.daysLogged}.")
        "Next day" -> list("Next-day laws", "What today goes with tomorrow", ins.nextDay.take(20), "No link has passed the test yet. It needs $need pairs of days in a row.")
        "Habits" -> { list("Habit laws", "Days with a habit against days without it", ins.habitLaws, "No habit has passed the test yet."); list("Anchor habits", "Habits that pull others along", ins.anchors, "No habit pulls the others along for certain yet."); list("Habit pairs", "Habits that come together", ins.habitPairs, "No pair has passed the test yet.") }
        "Trackers" -> list("Your trackers", "Coffee, headaches and whatever else you count", ins.own.laws.map { it.law }, "No link has passed the test yet.")
        "Combinations" -> { list("Winning combinations", "Two conditions that together beat either one alone", ins.winning, "None has passed the test yet."); list("Danger combinations", "Pairs that go with your weaker days", ins.danger, "None found so far."); item { Head("Best-day recipe") }; val r = ins.recipe; if (r == null) item { Empty("Needs 20 logged days.") } else { ins.recipeText?.let { x -> item { Panel { Txt(x); ins.warningText?.let { Spacer(Modifier.height(8.dp)); Txt(it, color = pal.dim) } } } }; item { Panel { r.forEach { KV(it.s.label, Fmt.stat(it.s, it.best), "usual ${Fmt.stat(it.s, it.usual)}, worst days ${Fmt.stat(it.s, it.worst)}", ctx.e.level(it.s, it.best)) } } } } }
        "Sweet spots" -> { item { Head("Sweet spots", "The range that goes with your best average") }; items(ins.sweetSpots) { s -> if (s.avgs.none { it.ok }) Empty("${s.title}: needs 30 days, with at least 5 in two ranges.") else SpotPlot(s) } }
        else -> { item { Head("Correlation grid", "Same day. Blue rises together, red moves apart. Tap a cell") }; item { var t by remember { mutableStateOf("") }; Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { val g = Insights.GRID.indices.filter { ctx.data.shows(Insights.GRID[it]) }; val n = g.map { Insights.GRID[it] }; Matrix(n.map { it.label }, n.map { it.cat?.takeIf { c -> S.of(c) == it }?.short ?: it.label }, g.map { a -> g.map { b -> ins.grid[a][b] }.toDoubleArray() }.toTypedArray()) { i, j -> t = "${n[i].label} and ${n[j].label}: r ${Fmt.signed2(ins.grid[g[i]][g[j]])}" }; if (t.isNotEmpty()) Panel { Txt(t, T.h3) } } }
            item { Head("Next-day grid", "Rows today, columns tomorrow") }; item { val g = Insights.INPUTS.indices.filter { ctx.data.shows(Insights.INPUTS[it]) }; Matrix(g.map { Insights.INPUTS[it].label }, Insights.OUT.map { it.label }, g.map { ins.nextGrid[it] }.toTypedArray()) { _, _ -> } } } } }

private fun LazyListScope.forecasts(ctx: Ctx, pick0: S, set: (S) -> Unit) { val fc = ctx.snap.fc; val e = ctx.e; item { Head("Tomorrow", "Most likely score, the range for 8 in 10 outcomes and the chance of a red day", icon = Icons.Rounded.AutoGraph) }
    if (!fc.hasEnough) { item { Empty("Forecasts start after 14 logged days. You have ${e.daysLogged}.") }; return }
    item { Panel { fc.all.values.filter { x -> x.s == S.LIFE || x.s.cat?.let { it in ctx.cats && x.s == S.of(it) } == true }.filter { it.value.ok }.forEach { x -> val red = fc.risks.firstOrNull { it.s == x.s }?.pRed ?: NA; KV(x.s.cat?.label ?: x.s.name2, Fmt.stat(x.s, x.value), "${Fmt.stat(x.s, x.lo)} to ${Fmt.stat(x.s, x.hi)}" + if (red.ok && red >= .05) ", ${Fmt.pct(red)} red" else "", e.level(x.s, x.value)) } } }
    item { Fold(ctx, "fc", "Look further ahead", "Any stat: next 7 days, month, year and how it's worked out") { val pick = if (pick0 in fc.series) pick0 else S.LIFE; val f = fc[pick]
        Tabs(fc.series.filter { it.cat == null || it.cat in ctx.cats }, pick, label = { it.name2 }, onPick = set)
        val o = fc.outlook(pick); Plot("Next 7 days", o.map { Fmt.WD[Fmt.wd(it.date) - 1] }, listOf(Ser("Likely", o.map { it.value }, pick.cat?.mark ?: pal.go), Ser("Low end", o.map { it.lo }, pal.dim, "line"), Ser("High end", o.map { it.hi }, pal.dim, "line")), fmt = { Fmt.stat(pick, it) }, full = o.map { Fmt.wdm(it.date) + (it.event?.let { v -> " (${v.name})" } ?: "") })
        o.filter { it.shift != 0.0 && it.event != null }.distinctBy { it.event!!.id }.forEach { x -> Note("${x.event!!.name.ifBlank { x.event.type }}: ${if (x.shift < 0) "usually lower" else "usually higher"} by about ${Fmt.stat(pick, kotlin.math.abs(x.shift))}. That is counted in.") }
        Panel { Txt("${pick.label}: where it is heading", T.h3); KV("This month so far", Fmt.stat(pick, f.monthSoFar), level = e.level(pick, f.monthSoFar)); KV("Month-end average, likely", Fmt.stat(pick, f.monthEnd), level = e.level(pick, f.monthEnd)); KV("This year so far", Fmt.stat(pick, f.yearSoFar), level = e.level(pick, f.yearSoFar)); KV("Year-end average, likely", Fmt.stat(pick, f.yearEnd), level = e.level(pick, f.yearEnd)); if (f.level.ok) KV("On 31 December if the trend holds", Fmt.stat(pick, f.level), level = e.level(pick, f.level)); if (f.reach.isNotEmpty()) KV("Reaches the target", f.reach, level = if (f.reach == "Already there") 5 else if (f.reach.startsWith("Not")) 1 else 3) }
        Panel { Txt("How it was made", T.h3); KV("Model in use", f.model, if (f.skill.ok && f.skill > 0) "${Fmt.pct(f.skill)} more accurate than the baseline" else "No other model beats it"); KV("Confidence", f.conf, "Tested on ${f.n} days"); KV("Average miss", Fmt.stat(pick, f.miss)); if (f.tried >= 10) KV("Landed inside the range", "${f.hit} of ${f.tried} days", if (f.hit < .7 * f.tried) "Fewer than promised, so the range has grown" else "8 in 10 is what it promises"); f.candidates.forEach { (n, v, r) -> KV(n, Fmt.stat(pick, v), if (r.ok) "typical error ${Fmt.stat(pick, r)}" else "needs more days") }; if (f.analog.ok) KV("After days like this one", Fmt.stat(pick, f.analog)); if (f.driver.isNotBlank()) Txt(f.driver, T.small, pal.dim) }
        val b = f.back.takeLast(14); Plot("Forecast against actual, last 14 days", b.map { Fmt.WD[Fmt.wd(it.first) - 1] }, listOf(Ser("Actual", b.map { it.third }, pick.cat?.mark ?: pal.go), Ser("Forecast", b.map { it.second }, pal.ink, "line")), fmt = { Fmt.stat(pick, it) }, full = b.map { Fmt.wdm(it.first) }) } } }

/** Charts about the whole picture rather than one category. */
private fun LazyListScope.lifeCharts(ctx: Ctx) { val e = ctx.e; val ins = ctx.snap.ins; val L = labels(e, 30); val F = labelsFull(e, 30); val mo = ins.months.takeLast(12); val ml = mo.map { it.label.take(3) }; val mf = mo.map { it.label }; fun ch(f: @Composable () -> Unit) = item { f() }
    item { Head("Life Score") }
    ch { Plot("Life Score, last 30 days", L, listOf(Ser("Daily", e.last(e[S.LIFE], 30), pal.go), Ser("7-day average", e.last(e.ls7, 30), pal.ink, "line"), Ser("Target", L.map { e.target(null) }, pal.dim, "line")), 100.0, fmt = { Fmt.n0(it) }, full = F, level = { v, _ -> e.level(S.LIFE, v) }) }
    val axes = ctx.cats.map { Triple(it.short, e.mean(S.of(it), 30), e.target(it)) }.filter { it.second.ok }; if (axes.size > 2) ch { Radar("Balance", axes, pal.go) }
    ch { val wt = Cat.entries.associateWith { ctx.data.num("l_" + it.name) }; Plot("What the Life Score is made of, by month", ml, Cat.entries.map { c -> Ser(c.short, mo.map { m -> val tot = Cat.entries.filter { m.avgs[S.of(it).ordinal].ok }.sumOf { wt.getValue(it) }; m.avgs[S.of(c).ordinal] * wt.getValue(c) / tot }, c.c, "stack") }, 100.0, fmt = { Fmt.n1(it) }, h = 220.dp, full = mf) }
    ch { Plot("Life Score by weekday", Fmt.WD, listOf(Ser("Life Score", e.weekdayMeans[0].toList(), pal.go)), 100.0, fmt = { Fmt.n1(it) }, level = { v, _ -> e.level(S.LIFE, v) }) }
    item { Head("Where your time goes", icon = Icons.Rounded.Schedule) }; ch { TimeMap(ctx) }
    ch { val k = 14; val ix = (max(0, e.ti - k + 1)..e.ti); fun g(s: S) = ix.map { e[s][it] }
val a = listOf(Ser("Sleep", g(S.SLEEP), Color(0xFF8B4DF0), "stack"), Ser("Study", g(S.STUDY), Color(0xFF276DF9), "stack"), Ser("Exercise", g(S.EXER), Color(0xFF12883D), "stack"), Ser("Screen", g(S.SCREEN), Color(0xFFD46E00), "stack")); Plot("Time map, last 14 days", labels(e, k), a, 24.0, fmt = { Fmt.dur(it) }, full = labelsFull(e, k), h = 210.dp) }
    ch { HBars("Goals met, last 30 days", ctx.snap.w.goalsMet.filter { it.second in ctx.cats }.map { Triple(it.first, it.third, LEVELS[Level.higher(it.third, 1.0)]) }, 1.0, { Fmt.pct(it) }) } }

/** A day as a ring: sleep, study, exercise, screens and what is left. */
@Composable private fun TimeMap(ctx: Ctx) { val e = ctx.e; val i = e.li; var week by remember { mutableStateOf(true) }; val a = listOf(S.SLEEP, S.STUDY, S.EXER, S.SCREEN).map { (if (week) e.mean(it, 7) else e[it][i]).orNull() ?: 0.0 }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Tabs(listOf(true, false), week, label = { if (it) "7-day average" else if (i == e.ti) "Today" else "Yesterday" }) { week = it }
        Parts("Time map", if (a.sum() == 0.0) emptyList() else listOf(Triple("Sleep", a[0], Color(0xFF8B4DF0)), Triple("Study", a[1], Color(0xFF276DF9)), Triple("Exercise", a[2], Color(0xFF12883D)), Triple("Screen", a[3], Color(0xFFD46E00)), Triple("Everything else", max(0.0, 24 - a.sum()), Color(0xFF9AA8A6))), { Fmt.dur(it) }) } }

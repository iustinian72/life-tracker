// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

@Composable
fun InsightScreen(start: String) {
    val ctx = LocalCtx.current; var tab by rememberSaveable(start) { mutableStateOf(start) }; val st = rememberLazyListState(); LaunchedEffect(tab) { st.scrollToItem(0) }
    val more = remember { mutableStateMapOf<String, Boolean>() }; var law by remember { mutableStateOf<Law?>(null) }; var stat by remember { mutableStateOf<S?>(null) }; var pick by rememberSaveable { mutableStateOf(S.LIFE) }; var per by rememberSaveable { mutableStateOf("Weeks") }; var kind by rememberSaveable { mutableStateOf("Same day") }; var year by rememberSaveable { mutableIntStateOf(ctx.today.date().year) }; var all by rememberSaveable { mutableStateOf(false) }
    PageList("Insights", false, { Tabs(listOf("In short", "Alerts", "Everything", "Trends", "Laws", "Forecasts", "Charts", "Records", "Curiosity"), tab) { tab = it } }, st) {
        when (tab) { "In short" -> insightsShort(ctx) { tab = it }; "Everything" -> everything(ctx, more, { law = it }) { stat = it }; "Alerts" -> alertsTab(ctx); "Trends" -> trends(ctx, per, { per = it }) { stat = it }; "Laws" -> laws(ctx, kind, { kind = it }) { law = it }; "Forecasts" -> forecasts(ctx, pick) { pick = it }; "Charts" -> charts(ctx, pick, year, { pick = it }, { year = it }); "Records" -> records(ctx, all) { all = it }; "Curiosity" -> curiosity(ctx) { tab = it } }
    }
    law?.let { l -> Sheet("Personal law", { law = null }) { Txt(l.text, T.h2); if (l.x != null) Scatter(l, if (l.good > 0) tone(5).text else if (l.good < 0) tone(1).text else pal.go); Panel(color = pal.sunk) { KV("Correlation (r)", l.value, "From -1 to +1, weekday pattern removed", if (l.good > 0) 5 else if (l.good < 0) 1 else 0, ""); KV("Days together", "${l.days}"); KV("Status", l.status) }; Txt("A law shows two things that move together. It does not prove that one causes the other. To test it, run an experiment under More.", T.small, pal.dim) } }
    stat?.let { StatSheet(ctx, it) { stat = null } }
}

private fun LazyListScope.alertsTab(ctx: Ctx) { val w = ctx.snap.w; val none = ctx.e.daysLogged == 0; val act = w.open.count { it.level == 1 }; val watch = w.open.count { it.level == 2 }; val good = w.open.count { it.level == 3 }
    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(Triple("Act now", act, if (act == 0) 5 else 1), Triple("Watch", watch, if (watch == 0) 5 else 2), Triple("Good news", good, if (good == 0) 0 else 6)).forEach { (l, n, k) -> Stat(l, "$n", Modifier.weight(1f), level = k, mark = false, icon = when (l) { "Act now" -> Icons.Rounded.PriorityHigh; "Watch" -> Icons.Rounded.Visibility; else -> Icons.Rounded.Celebration }) } } }
    if (act + watch == 0) item { Panel(color = pal.btn, on = Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.VerifiedUser, null, Modifier.pop().size(40.dp)); Column(Modifier.padding(start = 14.dp)) { Txt(called("All good", ctx.data.name), T.h1); Txt("Nothing needs your attention. ${w.alerts.size} rules are checked after every change.", T.small) } } } }
    items(w.open) { AlertCard(it) }
    item { Head("All ${w.alerts.size} rules", "They clear by themselves when the condition ends", icon = Icons.Rounded.FactCheck) }
    listOf(1 to "Act now", 2 to "Watch", 3 to "Good news").forEach { (lv, t) -> item { Panel { val k = tone(if (lv == 3) 6 else lv); Row(verticalAlignment = Alignment.CenterVertically) { Sym(when (lv) { 1 -> Icons.Rounded.PriorityHigh; 2 -> Icons.Rounded.Visibility; else -> Icons.Rounded.Celebration }, k.text, 30.dp); Txt(t, T.h2, m = Modifier.padding(start = 10.dp)) }
        w.alerts.filter { it.level == lv }.forEach { a -> if (a.on) KV(a.name, alertWord(a), a.detail, alertLevel(a), "") else KV(a.name, if (none) "No data yet" else if (lv == 3) "Not yet" else "All good", a.rule, if (none || lv == 3) 0 else 5) } } } }
    item { Head("Thresholds", "Change when each alert fires") }; item { Panel { SETTINGS.filter { it.first.startsWith("a_") }.forEach { NumRow(ctx, it.first, it.second) } } } }

/** Editable number with its default. Fractions show as percent. */
@Composable fun NumRow(ctx: Ctx, key: String, label: String, pct: Boolean = key in setOf("a_screen", "a_ladder", "a_impulse", "a_risk", "moneyMin", "shareAvg", "shareMin"), max: Double = if (key == "a_lawr") 1.0 else 1000.0) { var o by remember { mutableStateOf(false) }; val v = ctx.data.num(key)
    if (pct || max == 100.0 || max == 1.0) { val k = if (pct) 100.0 else 1.0; SlideRow(label, v * k, max * (if (pct && max != 100.0) .1 else 1.0), if (max == 1.0) .05 else 1.0, pal.btn, { if (pct) Fmt.n0(it) + "%" else if (max == 1.0) fixed(it, 2, false) else Fmt.trim(it) }, exact = { o = true }) { x -> ctx.undoable("$label changed") { ctx.store.setNum(key, x / k) } } } else KV(label, if (pct) Fmt.pct(v) else if (key == "a_lawr") fixed(v, 2, false, false) else Fmt.trim(v)) { o = true }
    if (o) NumSheet(label, if (pct) "%" else "", if (pct) round(v * 1000) / 10 else v, clear = false, max = if (pct) 100.0 else max, onClose = { o = false }) { x -> if (x != null) ctx.store.setNum(key, if (pct) x / 100 else x); o = false } }

private fun LazyListScope.trends(ctx: Ctx, per: String, setPer: (String) -> Unit, open: (S) -> Unit) { val ins = ctx.snap.ins; val ps = when (per) { "Weeks" -> ins.weeks; "Months" -> ins.months; else -> ins.years }.reversed().take(26)
    item { Duo(listOf("Bounce-back time" to if (ins.bounceBack.ok) Fmt.n1(ins.bounceBack) + " days" else "–", "Days logged" to "${ctx.e.daysLogged} of ${ctx.e.n}")) { (l, v), m -> Stat(l, v, m, if (l.startsWith("B")) "to recover from a bad stretch" else null) } }
    if (ins.improved.isNotEmpty() || ins.slipping.isNotEmpty()) { item { Head("Most improved and slipping") }; item { Panel { ins.improved.forEach { KV(it.s.label, Fmt.pct(abs(it.change)) + " better", level = 5) { open(it.s) } }; ins.slipping.forEach { KV(it.s.label, Fmt.pct(abs(it.change)) + " worse", level = 1) { open(it.s) } } } } }
    item { Head("Stat board", "Tap a stat for its history. Arrows compare this week with last week") }
    (listOf<Cat?>(null) + ctx.cats).forEach { c -> item(key = "sb$c") { Panel(pad = 16.dp) { if (c != null) Row(verticalAlignment = Alignment.CenterVertically) { Bullet(c, 28.dp); Txt(c.label, T.h3, m = Modifier.padding(start = 10.dp)) }
        ins.trends.filter { it.s.cat == c && ctx.data.shows(it.s) }.forEach { t -> val p = t.weekPulse; val good = if (!p.ok) 0 else if (abs(p) <= .05) 3 else if (t.s.dir == 0) 0 else if ((p > 0) == (t.s.dir > 0)) 5 else 1
            KV(t.s.name2, Fmt.stat(t.s, t.d7), listOfNotNull("30 days ${Fmt.stat(t.s, t.d30)}", if (p.ok && abs(p) > .05) "week ${if (p > 0) "up" else "down"} ${Fmt.pct(abs(p))}" else null, t.momentumWord.takeIf { it.isNotEmpty() }).joinToString(", "), good, if (!p.ok) "" else if (abs(p) <= .05) "→" else if (p > 0) "↑" else "↓") { open(t.s) } } } } }
    item { Head("Over time") }; item { Tabs(listOf("Weeks", "Months", "Years"), per, onPick = setPer) }
    item { val q = ps.reversed().takeLast(12); Plot("Life Score by ${per.lowercase().dropLast(1)}", q.map { if (per == "Weeks") it.start.date().let { d -> "${d.dayOfMonth}/${d.monthValue}" } else if (per == "Months") it.label.take(3) else it.label }, listOf(Ser("Life Score", q.map { it.avgs[0] }, pal.go)), 100.0, fmt = { Fmt.n1(it) }, full = q.map { it.label }, level = { v, _ -> ctx.e.level(S.LIFE, v) }) }
    items(ps, key = { "p$per${it.start}" }) { p -> Panel(pad = 16.dp) { Row { Column(Modifier.weight(1f)) { Txt(p.label, T.h3); Txt("${p.days} days logged", T.small, pal.dim) }; LevelTag(Fmt.n0(p.avgs[0]), ctx.e.level(S.LIFE, p.avgs[0]), T.h1) }; Row(Modifier.padding(top = 10.dp)) { ctx.cats.forEach { c -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { val v = p.avgs[S.of(c).ordinal]; Bullet(c, 26.dp); Txt(Fmt.n0(v), T.h3, if (v.ok) tone(ctx.e.level(S.of(c), v)).text else pal.dim) } } } } } }

private fun LazyListScope.laws(ctx: Ctx, kind: String, set: (String) -> Unit, open: (Law) -> Unit) { val ins = ctx.snap.ins; val need = ctx.data.num("a_lawn").toInt(); fun list(t: String, s: String, l: List<Law>, e: String) { item { Head(t, s) }; if (l.isEmpty()) item { Empty(e) } else items(l) { x -> LawCard(x, onClick = if (x.x != null) ({ open(x) }) else null) } }
    item { Tabs(listOf("Same day", "Next day", "Habits", "Combinations", "Sweet spots", "Grid"), kind, onPick = set) }
    when (kind) {
        "Same day" -> list("Same-day laws", "Things that move together on the same day", ins.sameDay.take(20), "Laws appear after $need logged days together. You have ${ctx.e.daysLogged}.")
        "Next day" -> list("Next-day laws", "What today goes with tomorrow", ins.nextDay.take(20), "Needs $need pairs of days in a row.")
        "Habits" -> { list("Habit laws", "Days with a habit against days without it", ins.habitLaws, "Needs 5 days with and 5 days without a habit."); list("Anchor habits", "Habits that pull others along", ins.anchors, "No habit pulls the others by 10 points yet."); list("Habit pairs", "Habits that come together", ins.habitPairs, "No pair stands out yet.") }
        "Combinations" -> { list("Winning combinations", "Two conditions that together beat either one alone", ins.winning, "Needs 8 days with both conditions."); list("Danger combinations", "Pairs that go with your weaker days", ins.danger, "None found so far."); item { Head("Best-day recipe") }; val r = ins.recipe; if (r == null) item { Empty("Needs 20 logged days.") } else { ins.recipeText?.let { x -> item { Panel { Txt(x); ins.warningText?.let { Spacer(Modifier.height(8.dp)); Txt(it, color = pal.dim) } } } }; item { Panel { r.forEach { KV(it.s.label, Fmt.stat(it.s, it.best), "usual ${Fmt.stat(it.s, it.usual)}, worst days ${Fmt.stat(it.s, it.worst)}", ctx.e.level(it.s, it.best)) } } } } }
        "Sweet spots" -> { item { Head("Sweet spots", "The range that goes with your best average") }; items(ins.sweetSpots) { s -> if (s.avgs.none { it.ok }) Empty("${s.title}: needs 5 days in at least two ranges.") else SpotPlot(s) } }
        else -> { item { Head("Correlation grid", "Same day. Blue rises together, red moves apart. Tap a cell") }; item { var t by remember { mutableStateOf("") }; Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { val g = Insights.GRID.indices.filter { ctx.data.shows(Insights.GRID[it]) }; val n = g.map { Insights.GRID[it] }; Matrix(n.map { it.label }, n.map { it.cat?.takeIf { c -> S.of(c) == it }?.short ?: it.label }, g.map { a -> g.map { b -> ins.grid[a][b] }.toDoubleArray() }.toTypedArray()) { i, j -> t = "${n[i].label} and ${n[j].label}: r ${Fmt.signed2(ins.grid[g[i]][g[j]])}" }; if (t.isNotEmpty()) Panel { Txt(t, T.h3) } } }
            item { Head("Next-day grid", "Rows today, columns tomorrow") }; item { val g = Insights.INPUTS.indices.filter { ctx.data.shows(Insights.INPUTS[it]) }; Matrix(g.map { Insights.INPUTS[it].label }, Insights.OUT.map { it.label }, g.map { ins.nextGrid[it] }.toTypedArray()) { _, _ -> } } } } }

private fun LazyListScope.forecasts(ctx: Ctx, pick0: S, set: (S) -> Unit) { val fc = ctx.snap.fc; val e = ctx.e; if (!fc.hasEnough) { item { Empty("Forecasts start after 14 logged days. You have ${e.daysLogged}.") }; return }; val pick = if (pick0 in fc.series) pick0 else S.LIFE; val f = fc[pick]
    item { Head("Tomorrow", "Most likely value and the range for 8 in 10 outcomes") }
    item { Panel { fc.all.values.filter { it.s.cat == null || it.s.cat in ctx.cats }.forEach { x -> KV(x.s.name2, Fmt.stat(x.s, x.value), "${Fmt.stat(x.s, x.lo)} to ${Fmt.stat(x.s, x.hi)}, ${x.conf.lowercase()} confidence", e.level(x.s, x.value)) { set(x.s) } } } }
    item { Head("Look closer") }; item { Tabs(fc.series.filter { it.cat == null || it.cat in ctx.cats }, pick, label = { it.name2 }, onPick = set) }
    item { val o = fc.outlook(pick); Plot("Next 7 days", o.map { Fmt.WD[Fmt.wd(it.date) - 1] }, listOf(Ser("Likely", o.map { it.value }, pick.cat?.mark ?: pal.go), Ser("Low end", o.map { it.lo }, pal.dim, "line"), Ser("High end", o.map { it.hi }, pal.dim, "line")), fmt = { Fmt.stat(pick, it) }, full = o.map { Fmt.wdm(it.date) + (it.event?.let { v -> " (${v.name})" } ?: "") }) }
    item { Panel { Txt("${pick.label}: where it is heading", T.h3); KV("This month so far", Fmt.stat(pick, f.monthSoFar), level = e.level(pick, f.monthSoFar)); KV("Month-end average, likely", Fmt.stat(pick, f.monthEnd), level = e.level(pick, f.monthEnd)); KV("This year so far", Fmt.stat(pick, f.yearSoFar), level = e.level(pick, f.yearSoFar)); KV("Year-end average, likely", Fmt.stat(pick, f.yearEnd), level = e.level(pick, f.yearEnd)); if (f.level.ok) KV("On 31 December if the trend holds", Fmt.stat(pick, f.level), level = e.level(pick, f.level)); if (f.reach.isNotEmpty()) KV("Reaches the target", f.reach, level = if (f.reach == "Already there") 5 else if (f.reach.startsWith("Not")) 1 else 3) } }
    item { Panel { Txt("How it was made", T.h3); KV("Model in use", f.model, if (f.skill.ok && f.skill > 0) "${Fmt.pct(f.skill)} more accurate than the baseline" else "No other model beats it"); KV("Average miss", Fmt.stat(pick, f.rmse)); f.candidates.forEach { (n, v, r) -> KV(n, Fmt.stat(pick, v), if (r.ok) "typical error ${Fmt.stat(pick, r)}" else "needs more days") }; if (f.analog.ok) KV("After days like this one", Fmt.stat(pick, f.analog)); if (f.driver.isNotBlank()) Txt(f.driver, T.small, pal.dim) } }
    item { Head("Risk radar", "Chance of a red day tomorrow (score under 40)") }; item { HBars("Risk by category", fc.risks.filter { it.s.cat == null || it.s.cat in ctx.cats }.map { Triple(it.s.label, it.pRed, if (!it.pRed.ok || it.pRed < .15) LEVELS[5] else if (it.pRed >= .5) LEVELS[1] else LEVELS[2]) }, 1.0, { Fmt.pct(it) }) }
    item { val b = f.back.takeLast(14); Plot("Forecast against actual, last 14 days", b.map { Fmt.WD[Fmt.wd(it.first) - 1] }, listOf(Ser("Actual", b.map { it.third }, pick.cat?.mark ?: pal.go), Ser("Forecast", b.map { it.second }, pal.ink, "line")), fmt = { Fmt.stat(pick, it) }, full = b.map { Fmt.wdm(it.first) }) }
    val up = ctx.data.events.filter { it.start > ctx.today }.sortedBy { it.start }; item { Head("Upcoming events") }; if (up.isEmpty()) item { Empty("None planned. Add trips and exams under More.") } else item { Panel { up.take(8).forEach { KV(it.name, Fmt.dm(it.start), "in ${it.start - ctx.today} days") } } } }

private fun LazyListScope.charts(ctx: Ctx, pick0: S, year: Int, set: (S) -> Unit, setYear: (Int) -> Unit) { val e = ctx.e; val ins = ctx.snap.ins; val L = labels(e, 30); val F = labelsFull(e, 30); val opts = listOf(S.LIFE) + ctx.cats.map { S.of(it) } + S.MOOD; val pick = if (pick0 in opts) pick0 else S.LIFE; val mo = ins.months.takeLast(12); val ml = mo.map { it.label.take(3) }; val mf = mo.map { it.label }; fun ch(f: @Composable () -> Unit) = item { f() }
    item { Tabs(opts, pick, label = { it.label }, onPick = set) }; ch { YearPixels(e, pick, year) { ctx.nav.go(Page.Log(it)) } }
    val y0 = e.first.date().year; val y1 = ctx.today.date().year; if (y1 > y0) item { Tabs((y0..y1).toList(), year, onPick = setYear) }
    lifeCharts(ctx)
    ctx.cats.forEach { c -> item(key = "h$c") { Row(Modifier.padding(top = 12.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) { Bullet(c); Txt(c.label, T.h2, m = Modifier.padding(start = 10.dp)) } }; if (c == Cat.FIN) moneyTabs(ctx, "Charts") {} else catCharts(ctx, c, false) } }

/** Charts about the whole picture rather than one category. */
fun LazyListScope.lifeCharts(ctx: Ctx) { val e = ctx.e; val ins = ctx.snap.ins; val L = labels(e, 30); val F = labelsFull(e, 30); val mo = ins.months.takeLast(12); val ml = mo.map { it.label.take(3) }; val mf = mo.map { it.label }; fun ch(f: @Composable () -> Unit) = item { f() }
    item { Head("Life Score") }
    ch { Plot("Life Score, last 30 days", L, listOf(Ser("Daily", e.last(e[S.LIFE], 30), pal.go), Ser("7-day average", e.last(e.ls7, 30), pal.ink, "line"), Ser("Target", L.map { e.target(null) }, pal.dim, "line")), 100.0, fmt = { Fmt.n0(it) }, full = F, level = { v, _ -> e.level(S.LIFE, v) }) }
    ch { Radar("Balance", ctx.cats.map { Triple(it.short, e.mean(S.of(it), 30), e.target(it)) }, pal.go) }
    ch { val wt = Cat.entries.associateWith { ctx.data.num("l_" + it.name) }; Plot("What the Life Score is made of, by month", ml, Cat.entries.map { c -> Ser(c.short, mo.map { m -> val tot = Cat.entries.filter { m.avgs[S.of(it).ordinal].ok }.sumOf { wt.getValue(it) }; m.avgs[S.of(c).ordinal] * wt.getValue(c) / tot }, c.c, "stack") }, 100.0, fmt = { Fmt.n1(it) }, h = 220.dp, full = mf) }
    ch { Plot("Life Score by weekday", Fmt.WD, listOf(Ser("Life Score", e.weekdayMeans[0].toList(), pal.go)), 100.0, fmt = { Fmt.n1(it) }, level = { v, _ -> e.level(S.LIFE, v) }) }
    ch { val k = 14; val ix = (max(0, e.ti - k + 1)..e.ti); fun g(s: S) = ix.map { e[s][it] }
val a = listOf(Ser("Sleep", g(S.SLEEP), Color(0xFF8B4DF0), "stack"), Ser("Study", g(S.STUDY), Color(0xFF276DF9), "stack"), Ser("Exercise", g(S.EXER), Color(0xFF12883D), "stack"), Ser("Screen", g(S.SCREEN), Color(0xFFD46E00), "stack")); Plot("Time map, last 14 days", labels(e, k), a, 24.0, fmt = { Fmt.dur(it) }, full = labelsFull(e, k), h = 210.dp) }
    ch { val v = ctx.snap.w.events.filter { it.during.ok }.sortedBy { it.ev.start }.takeLast(8); Plot("Events: Life Score before, during and after", v.map { it.ev.name.take(9) }, listOf(Ser("Before", v.map { it.before }, Color(0xFF276DF9)), Ser("During", v.map { it.during }, Color(0xFFCC1F42)), Ser("After", v.map { it.after }, Color(0xFF12883D))), 100.0, fmt = { Fmt.n0(it) }, full = v.map { it.ev.name }) }
    ch { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { var c by remember { mutableStateOf(ctx.cats.first()) }; Txt("Category scores by month", T.h2, m = Modifier.padding(start = 6.dp, top = 10.dp)); Tabs(ctx.cats, c, c.c, c.on, { it.short }, { it.icon }) { c = it }; Plot(c.label, ml, listOf(Ser(c.label, mo.map { it.avgs[S.of(c).ordinal] }, c.mark)), 100.0, fmt = { Fmt.n1(it) }, full = mf, level = { v, _ -> e.level(S.of(c), v) }) } }
    ch { HBars("Goals met, last 30 days", ctx.snap.w.goalsMet.filter { it.second in ctx.cats }.map { Triple(it.first, it.third, LEVELS[Level.higher(it.third, 1.0)]) }, 1.0, { Fmt.pct(it) }) }
    ch { val s = Streak.entries.filter { e.streakBest(it) > 0 }; HBars("Streaks: current against best", s.map { Triple(it.label, e.streakNow(it).toDouble(), pal.go) }, fmt = { "${Fmt.n0(it)} days" }, marks = s.map { e.streakBest(it).toDouble() }, markName = "your best") } }

private fun LazyListScope.records(ctx: Ctx, all: Boolean, setAll: (Boolean) -> Unit) { val e = ctx.e
    item { Head("Personal records") }; item { Duo(ctx.snap.w.records) { r, m -> Stat(r.label, r.value, m, r.detail) } }
    item { Head("Streaks", "No freezes: a missed day starts again") }
    item { Panel { Streak.entries.forEach { s -> val n = e.streakNow(s); val next = listOf(7, 30, 66, 100, 365, 730).firstOrNull { it > n } ?: 1000; Column(Modifier.padding(vertical = 7.dp)) { Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { Flame(n, 22.dp); Txt(s.label, T.h3, m = Modifier.weight(1f).padding(start = 8.dp)); LevelTag("$n", if (n == 0) 0 else if (n >= e.streakBest(s)) 6 else 5) }; Bar(n.toDouble() / next, LEVELS[2], h = 8.dp); Txt("Next milestone $next, best ${e.streakBest(s)}", T.small, pal.dim) } } } }
    item { Head("Top 10", "Days, weeks and months with at least 3 logged days") }
    item { val opts = if (all) S.entries.filter { it != S.WORKOUT && it != S.PARTNER && (it.cat == null || it.cat in ctx.cats) && ctx.data.shows(it) } else listOf(S.LIFE) + ctx.cats.map { S.of(it) }; Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { TopTen(ctx, opts); Pill(if (all) "Only scores" else "All stats", icon = if (all) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore) { setAll(!all) } } } }

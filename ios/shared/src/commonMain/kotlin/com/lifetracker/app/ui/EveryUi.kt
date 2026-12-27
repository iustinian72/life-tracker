// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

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
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

/** Kinds of insight that can be shown or hidden for every open category at once. */
val SECS = listOf("Averages", "Trends", "Weekdays", "Goals", "History", "Laws", "Forecast", "Top 10", "Charts")
private val WHY = mapOf(
    null to "The Life Score blends the weighted average of your categories with the lowest one, so a strong day in one area cannot hide a neglected one.",
    Cat.HEALTH to "Sleep loss adds up: two weeks at 6 hours a night produced deficits comparable to two nights without sleep, while people felt only slightly sleepy (Van Dongen et al., 2003). In adults under 60, mortality risk fell with daily steps up to about 8,000 to 10,000 (Paluch et al., 2022). Regular sleep matters alongside long sleep (Okano et al., 2019).",
    Cat.NUTR to "Consistent food logging is one of the strongest predictors of successful weight management (Burke et al., 2011). Macros also allow a check: protein and carbs give about 4 kcal per gram and fat about 9, so days that do not add up are flagged.",
    Cat.PROD to "Accumulated time on task is the foundation of skill (Ericsson et al., 1993). Focus asks whether that time was really spent: attention had drifted in 46.9% of sampled moments (Killingsworth and Gilbert, 2010).",
    Cat.MOOD to "Mood is where most other metrics meet, so it is the main outcome in the laws. All of the happiest people in Diener and Seligman (2002) had strong relationships.",
    Cat.SCREEN to "People used their phones about twice as much as they estimated (Andrews et al., 2015), and problematic use is linked with anxiety and depression (Elhai et al., 2017). The counter records lapses of control, which minutes cannot show.",
    Cat.HABITS to "Repeating a behaviour in the same setting makes it automatic. In Lally et al. (2010) that took 66 days on average, which is why the habit bars fill at 66.",
    Cat.FIN to "Impulse buying often works as mood regulation (Verplanken and Sato, 2011), and how money is spent matters as much as how much (Dunn, Aknin and Norton, 2008). Each purchase is linked to its price in days of work and the joy it returned.")

private fun lawsOf(l: List<Law>, c: Cat?) = l.filter { x -> if (c == null) S.LIFE in x.about else x.about.any { it.cat == c } }

/** Every insight of the workbook, filed by category. A switch opens a category; the chips choose which kinds of insight show. */
fun LazyListScope.everything(ctx: Ctx, more: SnapshotStateMap<String, Boolean>, openLaw: (Law) -> Unit, openStat: (S) -> Unit) {
    val st = ctx.store; val keys = listOf<Cat?>(null) + ctx.cats; fun id(c: Cat?) = c?.name ?: "LIFE"
    val on = st.pref("every").ifEmpty { "LIFE" }.split(",").toSet(); val hide = st.pref("everyOff").split(",").toSet(); fun has(s: String) = s !in hide
    fun set(l: Collection<String>) = st.setPref("every", if (l.isEmpty()) "none" else l.joinToString(","))
    item(key = "evtop") { Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.AutoAwesome, size = 42.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Every insight, by category", T.h2); Txt("Switch a category on to unfold it", T.small, pal.dim) } }
        Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { val all = keys.all { id(it) in on }; Pill("Open all", all, icon = Icons.Rounded.UnfoldMore, m = Modifier.weight(1f)) { set(keys.map { id(it) }) }; Pill("Close all", icon = Icons.Rounded.UnfoldLess, m = Modifier.weight(1f)) { set(emptyList()) } }
        Spacer(Modifier.height(10.dp)); Txt("Show in each category", T.small, pal.dim); Spacer(Modifier.height(6.dp)); @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { SECS.forEach { s -> Pill(s, has(s), pad = 12.dp) { st.setPref("everyOff", (if (has(s)) hide + s else hide - s).filter { it.isNotEmpty() }.joinToString(",")) } } } } }
    keys.forEach { c -> val k = id(c); val open = k in on
        item(key = "ev$k") { CatSwitch(ctx, c, open) { set(if (open) on - k - "none" else on - "none" + k) } }
        if (open) body(ctx, c, ::has, more, openLaw, openStat)
    }
}

/** Big coloured row: score, change on last week and a switch. */
@Composable private fun CatSwitch(ctx: Ctx, c: Cat?, open: Boolean, flip: () -> Unit) { val e = ctx.e; val s = if (c == null) S.LIFE else S.of(c); val v = e[s][e.li]; val p = ctx.snap.ins.trends[s.ordinal].weekPulse; val bg = c?.c ?: pal.btn; val lv = Level.score(v, e.target(c))
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, label = "")
    Row(Modifier.rise().fillMaxWidth().tap(R28, give = .97f, onClick = flip).background(bg).semantics { role = Role.Switch; selected = open }.padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) { CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(c?.icon ?: Icons.Rounded.Route, null, Modifier.size(26.dp), tint = bg) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c?.label ?: "Life Score", T.h2, max = 1); Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (!p.ok || abs(p) <= .05) Icons.AutoMirrored.Rounded.TrendingFlat else if (p > 0) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown, null, Modifier.size(16.dp)); Txt(if (!p.ok) "No trend yet" else pulse(p, "last week"), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), m = Modifier.padding(start = 5.dp), max = 1) } }
        markIcon(levelMark(lv))?.let { Icon(it, LEVEL_NAMES[lv], Modifier.size(20.dp)) }; Count(v, T.h1, m = Modifier.padding(start = 4.dp, end = 10.dp)); Icon(Icons.Rounded.ExpandMore, if (open) "Close" else "Open", Modifier.rotate(turn))
    } } }

private fun LazyListScope.body(ctx: Ctx, c: Cat?, has: (String) -> Boolean, more: SnapshotStateMap<String, Boolean>, openLaw: (Law) -> Unit, openStat: (S) -> Unit) {
    val e = ctx.e; val ins = ctx.snap.ins; val fc = ctx.snap.fc; val w = ctx.snap.w; val sc = if (c == null) S.LIFE else S.of(c); val stats = if (c == null) listOf(S.LIFE) + ctx.cats.map { S.of(it) } else listOf(sc) + ctx.mets(c)
    fun tint(f: @Composable () -> Unit) = item { CompositionLocalProvider(LocalTint provides c?.mark) { f() } }
    fun head(t: String, s: String? = null) = tint { Head(t, s) }
    fun row(s: S, cells: List<Cell>) = TRow(if (s == sc && c != null) "Score" else s.label, cells, if (s.cat != null && s == S.of(s.cat)) s.cat.icon else iconFor(s.label), if (c == null) s.cat?.c else null) { openStat(s) }
    fun cell(s: S, v: Double) = Cell(Fmt.stat(s, v), e.level(s, v))
fun pc(s: S, p: Double) = Cell(if (!p.ok) "–" else (if (p > 0) "+" else "") + Fmt.pct(p), s.change(p))
    fun laws(id: String, t: String, sub: String, l: List<Law>, empty: String? = null) { if (l.isEmpty()) { if (empty != null) { head(t, sub); item { Empty(empty) } }; return }; val k = "$id$c"; val all = more[k] == true; head(t, "$sub, ${l.size} found")
        (if (all) l else l.take(4)).forEach { x -> tint { LawCard(x, onClick = if (x.x != null) ({ openLaw(x) }) else null) } }; if (l.size > 4) item { Pill(if (all) "Show fewer" else "Show all ${l.size}", icon = if (all) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore, m = Modifier.fillMaxWidth()) { more[k] = !all } } }

    tint { Panel(color = pal.sunk, pad = 16.dp) { Row { Icon(Icons.Rounded.School, null, Modifier.size(22.dp), tint = c?.mark ?: pal.go); Column(Modifier.padding(start = 12.dp)) { Txt("Why it matters", T.h3); Txt(WHY.getValue(c).let { if (ctx.data.counterOn) it else it.substringBefore(" The counter records") }, T.small, pal.dim) } } } }
    if (has("Averages")) { head("Averages and records", "Tap a row for its history")
        tint { val y = ins.years.lastOrNull(); Grid(listOf("Today", "7 days", "30 days", "This year", "All time", "Best", "Days logged"), stats.map { s -> val t = ins.trends[s.ordinal]; row(s, listOf(cell(s, t.today), cell(s, t.d7), cell(s, t.d30), cell(s, y?.avgs?.get(s.ordinal) ?: NA), cell(s, t.all), Cell(Fmt.stat(s, t.best), if (t.best.ok) 6 else 0), Cell("${t.days}"))) }) }
        if (c != null) tint { val ms = M.entries.filter { it.cat == c && (it != M.COUNTER || ctx.data.counterOn) }; Grid(listOf("Now", "30 days", "Weight"), ms.map { m -> val v = e[m][e.li]; val a = e.mean(e[m], 30); TRow("${m.label} score", listOf(Cell(Fmt.n0(v), Level.higher(v, 100.0)), Cell(Fmt.n0(a), Level.higher(a, 100.0)), Cell(Fmt.trim(ctx.data.num(m.weight))))) }) }
        if (c == null) { tint { Panel { Breakdown(ctx, e.li) } }; tint { Week(ctx) }; head("Personal records"); tint { Duo(w.records) { r, m -> Stat(r.label, r.value, m, r.detail) } } }
        if (c == Cat.FIN) { val m = ctx.snap.money; tint { Panel { KV("Safe to spend today", Fmt.n0(m.safeToSpend) + " lei", level = if (m.safeToSpend > 0) 5 else 1); KV("Month-end forecast", Fmt.n0(m.monthEnd) + " lei", "${Fmt.n0(m.monthLo)} to ${Fmt.n0(m.monthHi)}", if (m.totalBudget.ok) Level.lower(m.monthEnd, m.totalBudget) else 0); KV("Net worth", Fmt.n0(m.net) + " lei", level = if (m.net > 0) 5 else 1); KV("Savings rate this month", Fmt.pct(m.now.savingsRate)); KV("Impulse share this month", Fmt.pct(m.now.impulseShare)) } } }
    }
    if (has("Trends")) { head("Trends", "Green moves the right way, red the wrong way")
        tint { Grid(listOf("Day", "Week", "Month", "Momentum", "Per week", "Steadiness", "Best day"), stats.map { s -> val t = ins.trends[s.ordinal]; val md = if (t.momentumWord.isEmpty() || t.momentumWord == "steady" || s.dir == 0) 0 else if ((t.momentum > 0) == (s.dir > 0)) 5 else 1
            row(s, listOf(pc(s, t.dayPulse), pc(s, t.weekPulse), pc(s, t.monthPulse), Cell(t.momentumWord.ifEmpty { "–" }, md), Cell(if (t.momentum.ok) Fmt.signed(t.momentum) else "–", md), Cell(Fmt.n0(t.consistency), Level.higher(t.consistency, 80.0)), Cell(t.bestWeekday?.let { Fmt.WD[it] } ?: "–"))) }, 84.dp) }
        if (c == null) { if (ins.bounceBack.ok) tint { Panel { KV("Bounce-back time", Fmt.n1(ins.bounceBack) + " days", "to recover from a bad stretch") } }
            if (ins.improved.isNotEmpty() || ins.slipping.isNotEmpty()) tint { Panel { Txt("Most improved and slipping", T.h3); ins.improved.forEach { KV(it.s.label, Fmt.pct(abs(it.change)) + " better", level = 5) { openStat(it.s) } }; ins.slipping.forEach { KV(it.s.label, Fmt.pct(abs(it.change)) + " worse", level = 1) { openStat(it.s) } } } } }
        else extras(ctx, c)
    }
    if (has("Weekdays")) { head("Your week by weekday", "Average for each day of the week"); tint { Grid(Fmt.WD, stats.map { s -> row(s, ins.trends[s.ordinal].weekday.map { cell(s, it) }) }, 70.dp) } }
    if (has("Goals")) { val gm = w.goalsMet.filter { if (c == null) it.second in ctx.cats else it.second == c }; if (gm.isNotEmpty()) tint { HBars("Goals met, last 30 days", gm.map { Triple(it.first, it.third, LEVELS[Level.higher(it.third, 1.0)]) }, 1.0, { Fmt.pct(it) }) }
        val sk = if (c == null) listOf(Streak.LOG) else if (c == Cat.FIN) listOf(Streak.NOSPEND) else ctx.mets(c).mapNotNull { STREAKS[it] }
        if (sk.isNotEmpty()) tint { Panel { Txt("Streaks", T.h3); sk.forEach { s -> val n = e.streakNow(s); Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Flame(n, 24.dp); Txt(s.label, T.h3, m = Modifier.weight(1f).padding(start = 10.dp)); LevelTag("$n ${if (n == 1) "day" else "days"}", if (n == 0) 0 else if (n >= e.streakBest(s)) 6 else 5, T.h3); Txt("best ${e.streakBest(s)}", T.small, pal.dim, Modifier.padding(start = 8.dp)) } } } }
        if (c == Cat.HABITS) { val hs = (0 until HABIT_SLOTS).filter { e.habitNames[it][e.ti].isNotBlank() }; if (hs.isNotEmpty()) tint { Grid(listOf("Streak", "Best", "30 days"), hs.map { h -> val d = (max(0, e.ti - 29)..e.ti).filter { e.logged[it] && e.habitNames[h][it].isNotBlank() }; val r = if (d.isEmpty()) NA else d.count { e.habitDone[h][it] }.toDouble() / d.size; TRow(e.habitNames[h][e.ti], listOf(Cell("${e.habitNow(h)}", if (e.habitNow(h) > 0) 5 else 0), Cell("${e.habitBest(h)}"), Cell(Fmt.pct(r), Level.higher(r, 1.0)))) }) } }
        val ld = w.ladder.filter { c != null && it.g.cat == c }; if (ld.isNotEmpty()) tint { Panel { Txt("Goal ladder", T.h3); ld.forEach { l -> KV(l.g.label, Fmt.pct(l.met), l.suggestion?.let { "Ready to go up to ${goalValue(l.g, it)}" } ?: "Now ${goalValue(l.g, l.current.orNull())}", Level.higher(l.met, ctx.data.num("a_ladder"))) } } } }
    if (has("History")) { fun hist(t: String, ps: List<Period>, name: (Period) -> String) { if (ps.isEmpty()) return; head(t, "Newest first"); tint { Grid(ps.map(name), stats.map { s -> row(s, ps.map { cell(s, it.avgs[s.ordinal]) }) }) } }
        hist("Week by week", ins.weeks.takeLast(12).reversed()) { Fmt.dm(it.start) }; hist("Month by month", ins.months.takeLast(12).reversed()) { it.label }; hist("Year by year", ins.years.reversed()) { it.label } }
    if (has("Laws")) { val need = ctx.data.num("a_lawn").toInt(); laws("sd", "Same day", "Things that move together", if (c == null) ins.topLaws else lawsOf(ins.sameDay, c), "Laws appear after $need logged days together. You have ${e.daysLogged}."); laws("nd", "Next day", "What today goes with tomorrow", lawsOf(ins.nextDay, c))
        if (c == null || c == Cat.HABITS || c == Cat.MOOD) laws("hl", "Habit laws", "Days with a habit against days without", lawsOf(ins.habitLaws, c)); if (c == Cat.HABITS) { laws("an", "Anchor habits", "They pull others along", ins.anchors); laws("hp", "Habit pairs", "They come together", ins.habitPairs) }
        if (c == null) { laws("wi", "Winning combinations", "Two conditions that beat either alone", ins.winning); laws("da", "Danger combinations", "Pairs that go with weaker days", ins.danger)
            ins.recipe?.let { r -> head("Best-day recipe", ins.recipeText); tint { Grid(listOf("Best days", "Usual", "Worst days"), r.map { x -> TRow(x.s.label, listOf(cell(x.s, x.best), cell(x.s, x.usual), cell(x.s, x.worst))) { openStat(x.s) } }, 90.dp) } } }
        if (c == Cat.FIN) { laws("ml", "Money laws", "How spending moves with your days", ctx.snap.money.laws); laws("pl", "Purchase laws", "What your purchases have in common", ctx.snap.money.purchaseLaws) }
        val sp = ins.sweetSpots.filter { s -> s.avgs.any { it.ok } && (c != null && c in SPOTCAT[ins.sweetSpots.indexOf(s)]) }; if (sp.isNotEmpty()) { head("Sweet spots", "The range that goes with your best average"); sp.forEach { s -> tint { SpotPlot(s) } } } }
    if (has("Forecast")) { val fs = fc.series.filter { if (c == null) it == S.LIFE || it.cat in ctx.cats && it == S.of(it.cat!!) else it.cat == c }; head("Forecast", "Most likely value, with the range for 8 in 10 outcomes")
        if (!fc.hasEnough) item { Empty("Forecasts start after 14 logged days. You have ${e.daysLogged}.") } else {
            tint { Grid(listOf("Tomorrow", "Low", "High", "Month end", "Year end", "On 31 Dec", "Red risk"), fs.map { s -> val f = fc[s]; row(s, listOf(cell(s, f.value), cell(s, f.lo), cell(s, f.hi), cell(s, f.monthEnd), cell(s, f.yearEnd), cell(s, f.level), Cell(Fmt.pct(f.pRed), if (!f.pRed.ok) 0 else if (f.pRed >= ctx.data.num("a_risk")) 1 else if (f.pRed >= .15) 2 else 5))) }) }
            head("Next seven days"); tint { Grid((1..7).map { Fmt.WD[Fmt.wd(e.today + it) - 1] + "\n" + Fmt.dm(e.today + it) }, fs.map { s -> row(s, fc.outlook(s).map { cell(s, it.value) }) }, 66.dp) }
            head("How accurate it is", "Tested on the last 60 days"); tint { Grid(listOf("Typical error", "Baseline error", "Better by", "Days tested", "Confidence", "Model"), fs.map { s -> val f = fc[s]; row(s, listOf(Cell(Fmt.n1(f.rmse)), Cell(Fmt.n1(f.candidates.first().third)), Cell(if (f.skill.ok) Fmt.pct(f.skill) else "–", if (!f.skill.ok) 0 else if (f.skill > .005) 5 else 3), Cell("${f.n}"), Cell(f.conf, when (f.conf) { "High" -> 5; "Medium" -> 3; else -> 2 }), Cell(f.model.substringBefore(" ")))) }, 86.dp) }
            val f = fc[sc]; tint { Panel { if (f.reach.isNotEmpty()) KV("Reaches the target", f.reach, level = if (f.reach == "Already there") 5 else if (f.reach.startsWith("Not")) 1 else 3); if (f.analog.ok) KV("After days like this one", Fmt.stat(sc, f.analog), "average of the ten most similar days", e.level(sc, f.analog)); if (f.driver.isNotBlank()) KV("What drives it", f.model, f.driver); if (f.reach.isEmpty() && !f.analog.ok && f.driver.isBlank()) Txt("No target date for this score yet.", T.small, pal.dim) } } } }
    if (has("Top 10")) { head("Top 10", "Days, weeks and months with at least 3 logged days"); tint { TopTen(ctx, stats.filter { it != S.WORKOUT && it != S.PARTNER }) } }
    if (has("Charts")) { head("Charts"); tint { var y by rememberSaveable { mutableIntStateOf(ctx.today.date().year) }; val y0 = e.first.date().year; val y1 = ctx.today.date().year; Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { if (y1 > y0) Tabs((y0..y1).toList(), y) { y = it }; YearPixels(e, sc, y) { ctx.nav.go(Page.Log(it)) } } }
        if (c == null) lifeCharts(ctx) else if (c == Cat.FIN) moneyTabs(ctx, "Charts") {} else catCharts(ctx, c) }
    item { Spacer(Modifier.height(8.dp)) }
}
/** Categories each sweet spot belongs to, in the order the engine lists them. */
private val SPOTCAT = listOf(listOf(Cat.HEALTH, Cat.MOOD), listOf(Cat.HEALTH), listOf(Cat.HEALTH), listOf(Cat.SCREEN), listOf(Cat.HEALTH, Cat.MOOD), listOf(Cat.PROD), listOf(Cat.HEALTH, Cat.MOOD), listOf(Cat.SCREEN, Cat.MOOD))
@Composable fun SpotPlot(s: SweetSpot) = Plot(s.title, s.ranges, listOf(Ser("Average", s.avgs, pal.go)), fmt = { Fmt.n1(it) }, colorAt = { if (it == s.best) LEVELS[5] else LEVELS[0] }, sub = s.text)

/** Best days, weeks and months of any stat. */
@Composable fun TopTen(ctx: Ctx, stats: List<S>) { val e = ctx.e; val ins = ctx.snap.ins; var pick by rememberSaveable(stats.first()) { mutableStateOf(stats.first()) }; var per by rememberSaveable { mutableStateOf("Days") }
    fun List<Pair<String, Double>>.top() = (if (pick.dir < 0) sortedBy { it.second } else sortedByDescending { it.second }).take(10)
fun ps(l: List<Period>) = l.filter { it.days >= 3 && it.avgs[pick.ordinal].ok }.map { it.label to it.avgs[pick.ordinal] }.top()
    val l = when (per) { "Days" -> e.used(e[pick]).map { Fmt.wdm(e.date(it)) + " " + e.date(it).date().year to e[pick][it] }.top(); "Weeks" -> ps(ins.weeks); else -> ps(ins.months) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { if (stats.size > 1) Tabs(stats, pick, label = { it.name2 }) { pick = it }; Tabs(listOf("Days", "Weeks", "Months"), per) { per = it }
        Panel(pad = 16.dp) { if (l.isEmpty()) Txt("Fills in as you log.", T.small, pal.dim); l.forEachIndexed { i, (n, v) -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Medal(i); Txt(n, T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp), max = 1); LevelTag(Fmt.stat(pick, v), e.level(pick, v)) } } } } }
/** Gold, silver and bronze for the first three places. */
@Composable fun Medal(i: Int) = if (i < 3) Box(Modifier.pop().size(30.dp).clip(CircleShape).background(listOf(Color(0xFF9A6B00), Color(0xFF66747A), Color(0xFF9C5424))[i]), Alignment.Center) { Icon(Icons.Rounded.EmojiEvents, "Place ${i + 1}", Modifier.size(18.dp), tint = Color.White) } else Box(Modifier.size(30.dp).clip(CircleShape).background(pal.sunk), Alignment.Center) { Txt("${i + 1}", T.small, pal.dim) }

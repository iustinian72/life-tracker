package com.lifetracker.app.ui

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

/** Why each part of life is worth tracking. Shown on the Studies page. */
val WHY = mapOf(
    null to "The Life Score blends the weighted average of your categories with the lowest one, so a strong day in one area cannot hide a neglected one.",
    Cat.HEALTH to "Sleep loss adds up: two weeks at 6 hours a night produced deficits comparable to two nights without sleep, while people felt only slightly sleepy (Van Dongen et al., 2003). In adults under 60, mortality risk fell with daily steps up to about 8,000 to 10,000 (Paluch et al., 2022). Regular sleep matters alongside long sleep (Okano et al., 2019).",
    Cat.NUTR to "Consistent food logging is one of the strongest predictors of successful weight management (Burke et al., 2011). Macros also allow a check: protein and carbs give about 4 kcal per gram and fat about 9, so days that do not add up are flagged.",
    Cat.PROD to "Accumulated time on task is the foundation of skill (Ericsson et al., 1993). Focus asks whether that time was really spent: attention had drifted in 46.9% of sampled moments (Killingsworth and Gilbert, 2010).",
    Cat.MOOD to "Mood is where most other metrics meet, so it is the main outcome in the laws. All of the happiest people in Diener and Seligman (2002) had strong relationships.",
    Cat.SCREEN to "People used their phones about twice as much as they estimated (Andrews et al., 2015), and problematic use is linked with anxiety and depression (Elhai et al., 2017). The counter records lapses of control, which minutes cannot show.",
    Cat.HABITS to "Repeating a behaviour in the same setting makes it automatic. In Lally et al. (2010) that took 66 days on average, which is why the habit bars fill at 66.",
    Cat.FIN to "Impulse buying often works as mood regulation (Verplanken and Sato, 2011), and how money is spent matters as much as how much (Dunn, Aknin and Norton, 2008). Each purchase is linked to its price in days of work and the joy it returned.")

/** The same numbers next to each other: how they move, how weekdays differ and every week, month and year. Without a category it compares the scores. */
@Composable fun ColumnScope.Tables(ctx: Ctx, c: Cat?, open: (S) -> Unit) {
    val e = ctx.e; val ins = ctx.snap.ins; val sc = if (c == null) S.LIFE else S.of(c); val stats = if (c == null) listOf(S.LIFE) + ctx.cats.map { S.of(it) } else listOf(sc) + ctx.mets(c)
    fun row(s: S, cells: List<Cell>) = TRow(if (s == sc && c != null) "Score" else s.label, cells, if (s.cat != null && s == S.of(s.cat)) s.cat.icon else iconFor(s.label), if (c == null) s.cat?.c else null) { open(s) }
    fun cell(s: S, v: Double) = Cell(Fmt.stat(s, v), e.level(s, v))
    fun pc(s: S, p: Double) = Cell(if (!p.ok) "–" else (if (p > 0) "+" else "") + Fmt.pct(p), s.change(p))
    CompositionLocalProvider(LocalTint provides c?.mark) {
        Head("All time", "Tap a row for its history"); Grid(listOf("Average", "Best", "Days logged"), stats.map { s -> val t = ins.trends[s.ordinal]; row(s, listOf(cell(s, t.all), Cell(Fmt.stat(s, t.best), if (t.best.ok) 6 else 0), Cell("${t.days}"))) }, 96.dp)
        Head("Trends", "Green moves the right way, red the wrong way"); Grid(listOf("Day", "Week", "Month", "Momentum", "Per week", "Steadiness", "Best day"), stats.map { s -> val t = ins.trends[s.ordinal]; val md = if (t.momentumWord.isEmpty() || t.momentumWord == "steady" || s.dir == 0) 0 else if ((t.momentum > 0) == (s.dir > 0)) 5 else 1
            row(s, listOf(pc(s, t.dayPulse), pc(s, t.weekPulse), pc(s, t.monthPulse), Cell(t.momentumWord.ifEmpty { "–" }, md), Cell(if (t.momentum.ok) Fmt.signed(t.momentum) else "–", md), Cell(Fmt.n0(t.consistency), Level.higher(t.consistency, 80.0)), Cell(t.bestWeekday?.let { Fmt.WD[it] } ?: "–"))) }, 84.dp)
        Head("Your week by weekday", "Average for each day of the week"); Grid(Fmt.WD, stats.map { s -> row(s, ins.trends[s.ordinal].weekday.map { cell(s, it) }) }, 70.dp)
        if (c != null) { var per by rememberSaveable { mutableStateOf("Weeks") }; val ps = when (per) { "Weeks" -> ins.weeks.takeLast(12); "Months" -> ins.months.takeLast(12); else -> ins.years }.reversed(); Head("Over time", "Newest first"); Tabs(listOf("Weeks", "Months", "Years"), per) { per = it }
            Grid(ps.map { if (per == "Weeks") Fmt.dm(it.start) else it.label }, stats.map { s -> row(s, ps.map { cell(s, it.avgs[s.ordinal]) }) }) } } }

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

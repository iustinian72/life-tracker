package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlinx.coroutines.launch
import kotlin.math.*

/** Seven category tabs: tap a bullet or swipe. */
@Composable
fun LineScreen(start: Cat) {
    if (LocalPlain.current) { LiteLine(start) { LinePage(start, rememberLazyListState(), 0.dp) }; return }
    val ctx = LocalCtx.current; val cats = ctx.cats; val at = max(0, cats.indexOf(start)); val pager = rememberPagerState(at) { cats.size }; val cur = cats[pager.currentPage.coerceIn(cats.indices)]; val scope = rememberCoroutineScope()
    LaunchedEffect(start) { if (pager.currentPage != at) pager.scrollToPage(at) }
    LaunchedEffect(pager.settledPage) { val c = cats[pager.settledPage.coerceIn(cats.indices)]; if (ctx.store.pref("line") != c.name) ctx.store.setPref("line", c.name); if (ctx.nav.top != Page.Line(c) && ctx.nav.top is Page.Line) ctx.nav.replace(Page.Line(c)) }
    val lists = cats.map { key(it) { rememberLazyListState() } }; val g = flightNow(ctx); var high by remember { mutableIntStateOf(0) }; val room = with(androidx.compose.ui.platform.LocalDensity.current) { high.toDp() }
    // the sky and the areas go up with the page that is on, and come along while a finger moves between two of them
    fun up(i: Int) = lists[i.coerceIn(lists.indices)].let { if (it.firstVisibleItemIndex > 0) high else min(high, it.firstVisibleItemScrollOffset) }
    fun lift(): Int { val f = pager.currentPageOffsetFraction; val n = pager.currentPage; return (up(n) * (1 - abs(f)) + up(n + sign(f).toInt()) * abs(f)).roundToInt() }
    val small by remember(lists) { derivedStateOf { high > 0 && lift() > high * .62f } }; val list = lists[pager.currentPage.coerceIn(cats.indices)]; val m = ctx.snap.money; val v = ctx.e[S.of(cur)][ctx.e.li]
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 0) { k -> val c = cats[k.coerceIn(cats.indices)]; Box(Modifier.graphicsLayer { val o = (pager.currentPage - k + pager.currentPageOffsetFraction).coerceIn(-1f, 1f); val z = 1 - .1f * abs(o); scaleX = z; scaleY = z; alpha = 1 - .4f * abs(o) }) { CompositionLocalProvider(LocalTint provides c.mark) { LinePage(c, lists[k.coerceIn(cats.indices)], room) } } }
        Column(Modifier.offset { androidx.compose.ui.unit.IntOffset(0, -lift()) }.onSizeChanged { high = it.height }.scrollable(list, androidx.compose.foundation.gestures.Orientation.Vertical, reverseDirection = true)) { SkyHead(cur.short, if (cur == Cat.FIN) "${MONTHS[ctx.today.date().monthValue - 1]}, day ${m.dom} of ${m.dim}" else if (v.ok) (if (ctx.e.li == ctx.e.ti) "${Fmt.n0(v)} points today" else "${Fmt.n0(v)} points yesterday") else "Not scored yet", g); AreaTabs(ctx, cats, cur) { scope.launchPage(pager, it) } }
        androidx.compose.animation.AnimatedVisibility(small, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) { if (cur == Cat.FIN && m.known) SmallHead(Fmt.n0(m.safeToSpend) + " lei", "left today", g, cur.line) else SmallHead(if (v.ok && cur != Cat.FIN) Fmt.n0(v) else cur.short, if (v.ok && cur != Cat.FIN) cur.short else "", g, cur.line) }
    }
}
private fun kotlinx.coroutines.CoroutineScope.launchPage(p: PagerState, i: Int) { launch { p.animateScrollToPage(i) } }

val METS = mapOf(
    Cat.HEALTH to listOf(S.SLEEP, S.BED, S.WAKE, S.WORKOUT, S.STEPS, S.EXER, S.RUN, S.WEIGHT), Cat.NUTR to listOf(S.KCAL, S.PROTEIN, S.CARBS, S.FATS, S.WATER), Cat.PROD to listOf(S.STUDY, S.SCHOOL, S.OUTSIDE, S.FOCUS, S.PROD),
    Cat.MOOD to listOf(S.MOOD, S.SOCIAL, S.PARTNER), Cat.SCREEN to listOf(S.SCREEN, S.PC, S.PHONE, S.COUNTER), Cat.HABITS to listOf(S.HABITN), Cat.FIN to listOf(S.SPENT, S.IMPULSE, S.INCOME, S.SAVED))
/** Stats of a category that are in use. */
fun Ctx.mets(c: Cat) = METS.getValue(c).filter { data.shows(it) }
val STREAKS = mapOf(S.SLEEP to Streak.SLEEP, S.BED to Streak.BED, S.WORKOUT to Streak.WORKOUT, S.STEPS to Streak.STEPS, S.EXER to Streak.EXER, S.KCAL to Streak.KCAL, S.PROTEIN to Streak.PROTEIN, S.WATER to Streak.WATER, S.STUDY to Streak.STUDY, S.FOCUS to Streak.FOCUS, S.PROD to Streak.PROD, S.MOOD to Streak.MOOD, S.SOCIAL to Streak.SOCIAL, S.SCREEN to Streak.SCREEN, S.COUNTER to Streak.COUNTER)
fun goalText(ctx: Ctx, s: S): String { fun g(k: String) = ctx.data.goal(k, ctx.today) ?: NA
fun h(k: String) = Fmt.dur(g(k))
return when (s) {
    S.SLEEP -> "${h(G.SLEEP_MIN)} to ${h(G.SLEEP_MAX)}"; S.BED -> "by " + Fmt.clock(g(G.BED) / 60); S.WAKE -> "by " + Fmt.clock(g(G.WAKE) / 60); S.WORKOUT -> "one rest day per week"; S.STEPS -> Fmt.n0(g(G.STEPS)); S.EXER -> h(G.EXER); S.RUN -> g(G.RUN).let { if (it.ok) "${Fmt.trim(it)} km a month" else "not set" }; S.WEIGHT -> g(G.WEIGHT).let { if (it.ok) "${Fmt.trim(it)} kg" else "not set" }
    S.KCAL -> tgt(g(G.KCAL), "kcal"); S.CARBS -> tgt(g(G.CARBS), "g"); S.FATS -> tgt(g(G.FATS), "g"); S.PROTEIN -> tgt(g(G.PROTEIN), "g"); S.WATER -> "${Fmt.n0(g(G.WATER))} ml"; S.STUDY -> ((ctx.data.goal(G.SCHOOL, ctx.today) ?: 0.0) + (ctx.data.goal(G.OUTSIDE, ctx.today) ?: 0.0)).let { if (it > 0) Fmt.dur(it) else "not set" }; S.SCHOOL -> h(G.SCHOOL).replace("–", "not set"); S.OUTSIDE -> h(G.OUTSIDE).replace("–", "not set"); S.FOCUS -> "${Fmt.n0(g(G.FOCUS))}%"
    S.PROD -> "${Fmt.trim(g(G.PROD))} or more"; S.MOOD -> "${Fmt.trim(g(G.MOOD))} or more"; S.SOCIAL -> "${Fmt.trim(g(G.SOCIAL))} or more"; S.PC -> "under ${h(G.PC)}"; S.PHONE -> "under ${h(G.PHONE)}"; S.SCREEN -> "under ${Fmt.dur(g(G.PC) + g(G.PHONE))}"; S.COUNTER -> "0"; S.HABITN -> "all done"; else -> "" } }
private fun tgt(v: Double, u: String) = if (v.ok) "${Fmt.n0(v)} $u" else "not set"

@Composable
private fun LinePage(c: Cat, list: LazyListState, room: androidx.compose.ui.unit.Dp) {
    val ctx = LocalCtx.current; var tab by rememberSaveable(c) { mutableStateOf(if (c == Cat.HABITS) "Today" else if (c == Cat.FIN && !ctx.store.lite) "Overview" else if (ctx.store.edition == Edition.ACE) "Numbers" else "In short") }; var tx by remember { mutableStateOf<Tx?>(null) }; var m by remember { mutableStateOf<S?>(null) }; var find by rememberSaveable { mutableStateOf("") }; var type by rememberSaveable { mutableStateOf("All") }; if (c == Cat.FIN) LaunchedEffect(finTab) { if (finTab.isNotEmpty()) { tab = finTab; finTab = "" } }
    val plain = LocalPlain.current; val tabs = when (c) { Cat.FIN -> listOf("Overview", "Money Log", "Budgets", "Subscriptions", "Pots", "Net worth", "Laws", "Charts"); Cat.HABITS -> listOf("Today", "Streaks", "Charts", "Days"); else -> if (ctx.store.edition == Edition.ACE) listOf("Numbers", "Charts", "Days") else listOf("In short", "Numbers", "Charts", "Days") }.let { l -> if (!LocalPlain.current) l else if (c == Cat.FIN) listOf("In short", "Money Log", "Budgets", "Subscriptions") else l.take(1) }
    LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(start = 10.dp, end = 10.dp, top = if (room > 0.dp) 0.dp else 10.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!plain) item(key = "room") { Spacer(Modifier.height(room)) }
        if (ctx.hint("line")) item { Hint(ctx, "line") }
        if (!ctx.store.lite && !young(ctx) && c != Cat.FIN) item { ScoreHead(ctx, c) }
        if (tabs.size > 1) item { Tabs(tabs, tab, c.c, c.on) { tab = it } }
        when {
            tab == "In short" && ctx.store.lite && c == Cat.FIN -> liteMoney(ctx)
            tab == "In short" -> catShort(ctx, c) { m = it }
            c == Cat.FIN -> moneyTabs(ctx, tab, { tab = it }, find, { find = it }, type, { type = it }) { tx = it }
            tab == "Charts" -> catCharts(ctx, c)
            tab == "Days" -> days(ctx, c)
            c == Cat.HABITS -> habitTabs(ctx, tab)
            else -> { item { MetricScores(ctx, c) }
                extras(ctx, c); item { Fold(ctx, "tables", "Side by side", "Every stat in one table: trends, weekdays, weeks, months and years") { Tables(ctx, c) { m = it } } } }
        }
        if (tab == "Charts" && (c == Cat.FIN || c == Cat.HABITS)) item { Fold(ctx, "tables", "Side by side", "Every stat in one table: trends, weekdays, weeks, months and years") { Tables(ctx, c) { m = it } } }
    }
    tx?.let { TxSheet(it) { tx = null } }; m?.let { StatSheet(ctx, it) { m = null } }
}

/** What each metric of a category scored, and how much it counts. */
@Composable fun MetricScores(ctx: Ctx, c: Cat) = Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.Grade); Txt("Metric scores", T.h2, m = Modifier.padding(start = 12.dp)) }; Txt("How each metric feeds this category, last day and 30 days", T.small, pal.dim); M.entries.filter { it.cat == c && ctx.data.shows(it) }.forEach { x -> val v = ctx.e[x][ctx.e.li]; val lv = Level.higher(v, 100.0); Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(4.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { iconFor(x.label)?.let { Icon(it, null, Modifier.size(20.dp), tint = c.mark); Spacer(Modifier.width(8.dp)) }; Column(Modifier.weight(1f)) { Txt(x.label, T.h3); Txt("30 days ${Fmt.n0(ctx.e.mean(ctx.e[x], 30))}, weight ${Fmt.trim(ctx.data.num(x.weight))}", T.small, pal.dim) }; LevelTag(Fmt.n0(v), lv) }; Bar(v / 100, if (lv > 0) tone(lv).fill else pal.line, h = 8.dp) } } }

@Composable fun ScoreHead(ctx: Ctx, c: Cat) { val e = ctx.e; val s = S.of(c); val t = ctx.snap.ins.trends.first { it.s == s }; val v = e[s][e.li]; val lv = Level.score(v, e.target(c)); val bold = T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    val word = if (lv > 0) tone(lv).text else pal.dim; val nums = ctx.store.pref("words") != "1"
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { if (nums) Count(v, T.giant) else Icon(c.icon, null, Modifier.size(52.dp), tint = c.line)
            Column(Modifier.weight(1f).padding(start = 16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { if (lv > 0) { Icon(markIcon(levelMark(lv))!!, null, Modifier.size(18.dp), tint = word); Txt(LEVEL_NAMES[lv], T.h3, word, Modifier.padding(start = 4.dp), 1) } else Txt("Not scored yet", T.h3, word, max = 1) }; if (t.weekPulse.ok) Txt(pulse(t.weekPulse, "last week"), T.small, pal.dim, max = 2) }; InfoDot(c.short); CatShare(ctx, c) }
        BlockBar(v / 100, c.line, Modifier.padding(top = 10.dp), mark = e.target(c) / 100)
        if (nums) Row(Modifier.fillMaxWidth().padding(top = 10.dp)) { listOf("7 days" to e.mean(s, 7), "30 days" to e.mean(s, 30), "Year" to (ctx.snap.ins.years.lastOrNull()?.avgs?.get(s.ordinal) ?: NA), "Target" to e.target(c)).forEach { (l, x) -> Column(Modifier.weight(1f)) { Count(x, T.h2); Txt(l, T.small, pal.dim, max = 1) } } } } }
fun pulse(p: Double, than: String) = if (abs(p) <= .05) "About the same as $than" else "${if (p > 0) "Up" else "Down"} ${Fmt.pct(abs(p))} on $than"

@Composable fun MetricCard(ctx: Ctx, s: S, c: Cat, onClick: () -> Unit) { val e = ctx.e; val t = ctx.snap.ins.trends[s.ordinal]; val v = e[s][e.li]; val g = goalText(ctx, s); val lv = e.level(s, v, e.li)
    Panel(pad = 16.dp, onClick = onClick) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(iconFor(s.label) ?: Icons.Rounded.Tag, c.mark, 44.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(s.label, T.h3, max = 1); if (g.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Flag, "Goal", Modifier.size(13.dp), tint = pal.dim); Txt(g, T.small, pal.dim, Modifier.padding(start = 4.dp), 1) } }; LevelTag(Fmt.stat(s, v), lv, T.h2) }
        Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("7 days" to t.d7, "30 days" to t.d30, "All" to t.all, "Best" to t.best).filter { it.first != "Best" || t.best.ok }.forEach { (l, x) -> val q = tone(e.level(s, x)); val on = e.level(s, x) > 0; Column(Modifier.weight(1f).clip(R16).background(if (on) q.soft else pal.sunk).padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(Fmt.stat(s, x), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), if (on) q.text else pal.ink, max = 1); Txt(l, T.tiny, if (on) q.text else pal.dim) } } }
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { @Composable fun bit(i: androidx.compose.ui.graphics.vector.ImageVector, x: String, k: Color = pal.dim) = Row(verticalAlignment = Alignment.CenterVertically) { Icon(i, null, Modifier.size(16.dp), tint = k); Txt(x, T.small, k, Modifier.padding(start = 4.dp), 1) }
            if (t.momentumWord.isNotEmpty()) { val good = if (t.momentumWord == "steady" || s.dir == 0) 0 else if ((t.momentum > 0) == (s.dir > 0)) 5 else 1; bit(if (t.momentumWord == "rising") Icons.AutoMirrored.Rounded.TrendingUp else if (t.momentumWord == "falling") Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingFlat, t.momentumWord.replaceFirstChar { it.uppercase() }, if (good > 0) tone(good).text else pal.dim) }
            t.bestWeekday?.let { bit(Icons.Rounded.EmojiEvents, "${Fmt.WDL[it]}s") }; STREAKS[s]?.let { val k = e.streakNow(it); Row(verticalAlignment = Alignment.CenterVertically) { Flame(k, 17.dp); Txt("$k, best ${e.streakBest(it)}", T.small, pal.dim, Modifier.padding(start = 4.dp)) } }; if (t.momentumWord.isEmpty()) bit(Icons.Rounded.HourglassEmpty, "Trend shows after 5 logged days") } } }

/** Everything about one stat, opened by tapping it anywhere. */
@Composable fun StatSheet(ctx: Ctx, s: S, onClose: () -> Unit) { val e = ctx.e; val t = ctx.snap.ins.trends[s.ordinal]; val c = s.cat?.mark ?: pal.go; Sheet(s.label, onClose) { infoFor(s.label)?.let { Txt(it, T.body, pal.dim) }
    var k by remember { mutableIntStateOf(30) }; Tabs(listOf(30, 90, 365), k, label = { "$it days" }) { k = it }
    val lvOk = (0 until e.n).any { e.level(s, e[s][it], it) > 0 }; val i0 = max(0, e.ti - k + 1); Plot(s.label, labels(e, k), listOf(Ser(s.label, e.last(e[s], k).map { if (s == S.BED && it.ok && it < 12) it + 24 else it }, c, if (s == S.WEIGHT || s == S.BED || s == S.WAKE || k > 90) "line" else "bar")), if (s.f == "0") 100.0 else null, if (s == S.WEIGHT) e[s].toList().valid().minOrNull()?.let { floor(it - 1) } else if (s == S.BED) 18.0 else null, { Fmt.stat(s, it) }, full = labelsFull(e, k), level = if (lvOk && s !in listOf(S.WEIGHT, S.BED, S.WAKE) && k <= 90) ({ v, i -> e.level(s, v, i0 + i) }) else null)
    Plot("By weekday", Fmt.WD, listOf(Ser(s.label, t.weekday.toList(), c)), fmt = { Fmt.stat(s, it) }, level = if (lvOk) ({ v, _ -> e.level(s, v) }) else null)
    Panel(color = pal.sunk) { KV("7-day average", Fmt.stat(s, t.d7), pulse(t.weekPulse, "the week before").takeIf { t.weekPulse.ok }, e.level(s, t.d7)); KV("30-day average", Fmt.stat(s, t.d30), pulse(t.monthPulse, "the month before").takeIf { t.monthPulse.ok }, e.level(s, t.d30)); KV("All-time average", Fmt.stat(s, t.all), level = e.level(s, t.all), icon = Icons.Rounded.AllInclusive); if (t.best.ok) KV("Personal best", Fmt.stat(s, t.best), t.bestOn?.let { Fmt.date(it) }, 6, icon = Icons.Rounded.EmojiEvents); if (t.consistency.ok) KV("Consistency", Fmt.n0(t.consistency), "100 means every day is alike"); KV("Momentum", if (t.momentum.ok) (if (t.momentum >= 0) "+" else "-") + Fmt.stat(s, abs(t.momentum)).replace("%", " points") else "–", if (t.momentum.ok) "per week, ${t.momentumWord}" else null); KV("Days counted", "${t.days}") }; if (LocalEdition.current == Edition.ACE) Distribution(ctx, s, k) } }

private fun LazyListScope.days(ctx: Ctx, c: Cat) { val e = ctx.e; val ms = if (c == Cat.HABITS) emptyList() else ctx.mets(c)
    item { Txt("Last 30 days. Tap a day to edit it.", T.small, pal.dim, Modifier.padding(start = 6.dp)) }
    items((0 until min(30, e.n)).map { e.ti - it }) { i -> Panel(pad = 14.dp, onClick = { ctx.nav.go(Page.Log(e.date(i))) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.wdm(e.date(i)), T.h3, m = Modifier.weight(1f)); val v = e[S.of(c)][i]; LevelTag(Fmt.n0(v), Level.score(v, e.target(c)), T.h2) }
        val ok = ms.filter { e[it][i].ok }; if (ok.isNotEmpty()) @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.padding(top = 8.dp), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { ok.forEach { x -> val lv = e.level(x, e[x][i], i); val t = tone(lv); Row(Modifier.clip(BLOB).background(if (lv > 0) t.soft else pal.sunk).padding(horizontal = 8.dp, vertical = 4.dp).semantics(true) { spoken = x.label }, verticalAlignment = Alignment.CenterVertically) { Icon(iconFor(x.label) ?: Icons.Rounded.Tag, null, Modifier.size(15.dp), tint = if (lv > 0) t.text else pal.dim); Txt(if (x == S.WORKOUT || x == S.PARTNER) (if (e[x][i] > 0) "yes" else "no") else Fmt.stat(x, e[x][i]), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), if (lv > 0) t.text else pal.ink, Modifier.padding(start = 4.dp), 1) } } }
        else Txt(if (c != Cat.HABITS) "Not logged" else "${(0 until HABIT_SLOTS).count { e.habitDone[it][i] }} of ${e.habitTotal[i]} habits", T.small, pal.dim) } } }

private fun LazyListScope.extras(ctx: Ctx, c: Cat) { val e = ctx.e; val ins = ctx.snap.ins
    if (c == Cat.HEALTH) {
        item { Head("Sleep debt", "Hours short of your goal") }; item { fun debt(k: Int) = e.last(e.sleepDebt, k).valid().let { if (it.isEmpty()) NA else it.sum() }
Duo(listOf("Last 7 nights" to debt(7), "Last 14 nights" to debt(14))) { (l, v), m -> Stat(l, Fmt.dur(v), m, if (v.ok && l.contains("7") && v > ctx.data.num("a_debt")) "Above your alert limit" else null, level = if (!v.ok) 0 else (if (l.contains("7")) v else v / 2).let { d -> if (d < 1) 5 else if (d < 2.5) 4 else if (d < ctx.data.num("a_debt")) 3 else if (d < 8) 2 else 1 }) } }
        item { Head("Workdays and weekends", "The middle of your night, last 60 days", icon = Icons.Rounded.Bedtime) }; val rh = rhythm(e); if (rh == null) item { Empty("Needs bedtimes and wake times for 8 workdays and 3 weekend days.") } else item { Duo(listOf("Workdays" to rh.work, "Weekends" to rh.free)) { (l, v), m -> Stat(l, Fmt.clock((v + 24) % 24), m) } }
        if (rh != null) item { Txt(if (abs(rh.gap) < .5) "Your weekends keep the same rhythm as your workdays." else "Weekend nights sit ${Fmt.dur(abs(rh.gap))} ${if (rh.gap > 0) "later" else "earlier"} than the others." + if (rh.gap >= 1) " That is like changing time zones every Friday." else "", T.small, pal.dim, Modifier.padding(start = 6.dp)) }
        item { Head("Your sports", "Tap one for its details") }; item { SportList(ctx) }
        item { EtaPanel(ctx, Cat.HEALTH) }
    }
    if (c == Cat.SCREEN) item { PhoneTeaser(ctx) }
    if (c == Cat.MOOD) {
        item { Head("Mood stability", "Average change from one day to the next") }; item { Panel { ins.stability.forEach { KV(it.label, if (it.avgChange.ok) Fmt.n1(it.avgChange) else "–", listOfNotNull(it.word.takeIf { w -> w.isNotEmpty() }, if (it.sd.ok) "spread ${Fmt.n1(it.sd)}" else null, if (it.swing.ok) "largest swing ${Fmt.n0(it.swing)}" else null).joinToString(", ").ifEmpty { null }, when (it.word) { "Very steady" -> 6; "Steady" -> 5; "Up and down" -> 3; "Big swings" -> 1; else -> 0 }) } } }
        item { Head("Steadier days", "What goes with smaller mood changes") }; if (ins.steadier.isEmpty()) item { Empty("Needs 5 days with and 5 without each factor.") } else items(ins.steadier) { LawCard(it, c.mark) }
    } }

// ---------- habits ----------
private fun LazyListScope.habitTabs(ctx: Ctx, tab: String) { val e = ctx.e; val c = Cat.HABITS; val hs = ctx.data.habitSlots(ctx.today)
    if (tab == "Today") { if (hs.isEmpty()) item { HabitLink(ctx) } else { item(key = "planets") { Planets(ctx, hs, Modifier.padding(horizontal = 4.dp)) }; items(hs, key = { "h$it" }) { HabitRow(ctx, it, hs.indexOf(it)) }; item { BigButton("Tick them in the log", icon = Icons.Rounded.Edit) { ctx.nav.go(Page.Log(ctx.today, c.name)) } } }; catShort(ctx, c) {}; item { BigButton("Edit habits", pal.card, pal.ink) { ctx.nav.go(Page.Sub("Habits")) } }
        if (ctx.store.edition == Edition.ACE) item { DominoCard(ctx) }
        if (!ctx.store.lite && ctx.snap.ins.groups.isNotEmpty()) item { GroupCard(ctx) }
        if (hs.isNotEmpty()) item { HabitGrid(ctx, hs) } }
    else { if (hs.isEmpty()) item { Empty("Add habits to see their streaks.") }
        items(hs) { h -> val now = e.habitNow(h); val ds = (max(0, e.ti - 29)..e.ti).filter { e.logged[it] && e.habitNames[h][it] == e.habitNames[h][e.ti] }; val rate = if (ds.isEmpty()) NA else ds.count { e.habitDone[h][it] }.toDouble() / ds.size
            val all = e.habitDone[h].indices.count { e.habitDone[h][it] && e.habitNames[h][it] == e.habitNames[h][e.ti] }
            Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(iconFor(e.habitNames[h][e.ti]) ?: Icons.Rounded.Grade, c.mark, 44.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(e.habitNames[h][e.ti], T.h2, max = 1); Txt("Best ${e.habitBest(h)}, done $all times", T.small, pal.dim); Spacer(Modifier.height(4.dp)); LevelTag("${Fmt.pct(rate)} in 30 days", Level.higher(rate, 1.0), T.small) }; Flame(now, 30.dp); Count(now.toDouble(), T.huge) }; Spacer(Modifier.height(12.dp)); Bar(now / 66.0, c.c); Txt(if (now >= 66) "Day $now. About as long as a habit takes to stick" else "Day $now of 66", T.small, pal.dim) } } } }

/** Habits that come and go together. Only in Core and Ace. */
@Composable private fun GroupCard(ctx: Ctx) { val c = Cat.HABITS; val ace = LocalEdition.current == Edition.ACE; Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.JoinInner, c.mark); Txt("Habits that go together", T.h2, m = Modifier.padding(start = 12.dp)) }
    ctx.snap.ins.groups.forEach { g -> Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(R20).background(pal.sunk).padding(16.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { g.names.take(6).forEachIndexed { i, n -> if (i > 0) Icon(Icons.Rounded.Link, null, Modifier.size(16.dp), tint = pal.dim); Sym(iconFor(n) ?: Icons.Rounded.Grade, c.mark, 38.dp) } }; Txt(g.text, T.body, m = Modifier.padding(top = 8.dp)); if (ace) Txt((if (g.names.size > 2) "r ${Fmt.signed2(g.low)} to ${Fmt.signed2(g.high)}" else "r ${Fmt.signed2(g.low)}") + ", n = ${g.days}", T.small, pal.dim, Modifier.padding(top = 4.dp)) } }
    Txt("If one of them is hard to keep, start with the easiest in its group. They come together, but one doesn't cause the other.", T.small, pal.dim, Modifier.padding(top = 12.dp)) } }

/** Six weeks of ticks per habit. */
@Composable fun HabitGrid(ctx: Ctx, hs: List<Int>) { val e = ctx.e; val k = min(42, e.n); val scroll = rememberScrollState(Int.MAX_VALUE); Panel(pad = 14.dp) { Txt("Last ${k} days", T.h3); Spacer(Modifier.height(8.dp)); Row { Column(Modifier.width(96.dp)) { Spacer(Modifier.height(20.dp)); hs.forEach { Box(Modifier.height(28.dp), Alignment.CenterStart) { Txt(e.habitNames[it][e.ti], T.tiny, max = 2) } } }
    Row(Modifier.horizontalScroll(scroll)) { for (i in e.ti - k + 1..e.ti) Column(Modifier.width(26.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt("${e.date(i).date().dayOfMonth}", T.tiny, pal.dim, Modifier.height(18.dp)); hs.forEach { h -> val on = e.habitDone[h][i]; Box(Modifier.size(28.dp).clickable { val d = e.date(i); val l = ctx.store.day(d); ctx.store.setDay(d, l.copy(habits = if (on) l.habits - h else l.habits + h)) }.semantics { selected = on; spoken = e.habitNames[h][e.ti] + ", " + Fmt.dm(e.date(i)) }.padding(2.dp).clip(TINY).background(if (on) Cat.HABITS.c else pal.sunk)) } } } } } }

// ---------- charts ----------
/** Every category chart from the workbook, keyed so the Charts tab can reuse them. */
fun LazyListScope.catCharts(ctx: Ctx, c: Cat, basics: Boolean = true) { val e = ctx.e; val s = S.of(c); val ins = ctx.snap.ins; val L = labels(e, 30); val F = labelsFull(e, 30); val mo = ins.months.takeLast(12); fun ch(f: @Composable () -> Unit) = item { f() }
    fun last(x: S, k: Int = 30) = e.last(e[x], k)
fun wk(x: S) = e.weekdayMeans[x.ordinal].toList()
fun goal(k: String, n: Int = 30) = (max(0, e.ti - n + 1)..e.ti).map { ctx.data.goal(k, e.date(it)) ?: NA }
    fun lvl(x: S, k: Int = 30): (Double, Int) -> Int = { v, i -> e.level(x, v, max(0, e.ti - k + 1) + i) }
    if (basics) { ch { Plot("${c.label} score, last 30 days", L, listOf(Ser("Score", last(s), c.mark), Ser("Target", L.map { e.target(c) }, pal.ink, "line")), 100.0, fmt = { Fmt.n0(it) }, full = F, level = lvl(s)) }
        ch { Plot("${c.label} score by month", mo.map { it.label.take(3) }, listOf(Ser("Score", mo.map { it.avgs[s.ordinal] }, c.mark)), 100.0, fmt = { Fmt.n0(it) }, full = mo.map { it.label }) }
        ch { Plot("${c.label} score by weekday", Fmt.WD, listOf(Ser("Score", wk(s), c.mark)), 100.0, fmt = { Fmt.n0(it) }, level = { v, _ -> e.level(s, v) }) } }
    when (c) {
        Cat.HEALTH -> { ch { val b = last(S.BED, 14).map { if (it.isNaN()) NA else (it + 6) % 24 }; val sl = last(S.SLEEP, 14); Plot("Sleep window", labels(e, 14), listOf(Ser("Fell asleep", b, Color.Transparent, "stack"), Ser("Time asleep", sl.indices.map { if (b[it].ok) sl[it] else NA }, c.mark, "stack")), sub = "Hours after 18:00. The bar is the time asleep.", fmt = { Fmt.dur(it) }, full = labelsFull(e, 14)) }
            ch { Plot("Sleep length, last 90 nights", labels(e, 90), listOf(Ser("Sleep", last(S.SLEEP, 90), c.mark), Ser("Goal", goal(G.SLEEP_MIN, 90), pal.ink, "line")), fmt = { Fmt.dur(it) }, full = labelsFull(e, 90), level = lvl(S.SLEEP, 90)) }
            ch { Plot("Steps, last 30 days", L, listOf(Ser("Steps", last(S.STEPS), c.mark), Ser("Goal", goal(G.STEPS), pal.ink, "line")), fmt = { Fmt.n0(it) }, full = F, level = lvl(S.STEPS)) }
            ch { val w = (max(0, e.ti - 89)..e.ti).map { e.lastWeight[it] }; Plot("Weight trend, last 90 days", labels(e, 90), listOf(Ser("Weight", w, c.mark, "line"), Ser("Goal", goal(G.WEIGHT, 90), pal.ink, "line")), min = (w + goal(G.WEIGHT, 90)).valid().minOrNull()?.let { floor(it - 1) }, max = (w + goal(G.WEIGHT, 90)).valid().maxOrNull()?.let { ceil(it + 1) }, sub = "The last weigh-in carries forward", fmt = { Fmt.n1(it) + " kg" }, full = labelsFull(e, 90)) }
            ch { val km = mo.map { m -> (0 until e.n).filter { e.date(it).date().withDayOfMonth(1).ep() == m.start }.map { e[S.RUN][it] }.valid().let { if (it.isEmpty()) NA else it.sum() } }; Plot("Run distance by month", mo.map { it.label.take(3) }, listOf(Ser("Distance", km, c.mark), Ser("Goal", mo.map { ctx.data.goal(G.RUN, min(ctx.today, it.start.date().plusMonths(1).ep() - 1)) ?: NA }, pal.ink, "line")), fmt = { Fmt.n1(it) + " km" }, full = mo.map { it.label }) }
            ch { val w = ins.weeks.takeLast(12); Plot("Average steps by week", w.map { it.start.date().let { d -> "${d.dayOfMonth}/${d.monthValue}" } }, listOf(Ser("Steps", w.map { it.avgs[S.STEPS.ordinal] }, c.mark)), fmt = { Fmt.n0(it) }, full = w.map { it.label }) } }
        Cat.NUTR -> { ch { val q = e.mean(S.CARBS, 30) * 4; val f = e.mean(S.FATS, 30) * 9; val p = e.mean(S.PROTEIN, 30) * 4; Parts("Where the calories come from, last 30 days", listOf(Triple("Carbs", q, Old.c12883D), Triple("Fats", f, Old.cD46E00), Triple("Protein", p, Old.c276DF9)), { Fmt.n0(it) + " kcal" }) }
            ch { Plot("Calories against target, last 30 days", L, listOf(Ser("Calories", last(S.KCAL), c.mark), Ser("Target", goal(G.KCAL), pal.ink, "line")), fmt = { Fmt.n0(it) + " kcal" }, full = F, level = lvl(S.KCAL)) }
            ch { Plot("Water, last 30 days", L, listOf(Ser("Water", last(S.WATER), c.mark), Ser("Goal", goal(G.WATER), pal.ink, "line")), fmt = { Fmt.n0(it) + " ml" }, full = F, level = lvl(S.WATER)) } }
        Cat.PROD -> { ch { Plot("Study hours, last 30 days", L, listOf(Ser("School", last(S.SCHOOL), Old.c276DF9, "stack"), Ser("Outside school", last(S.OUTSIDE), Old.cD46E00, "stack")), fmt = { Fmt.dur(it) }, full = F) }
            ch { Plot("Focus and productivity, last 30 days", L, listOf(Ser("Focus %", last(S.FOCUS), Old.c276DF9), Ser("Productivity x10", last(S.PROD).map { it * 10 }, Old.cD46E00)), 100.0, fmt = { Fmt.n0(it) }, full = F) }
            ch { Plot("Study hours by weekday", Fmt.WD, listOf(Ser("Study", wk(S.STUDY), c.mark)), fmt = { Fmt.dur(it) }) }; ch { Plot("Productivity rating by weekday", Fmt.WD, listOf(Ser("Productivity", wk(S.PROD), c.mark)), 10.0, fmt = { Fmt.n1(it) }) } }
        Cat.MOOD -> { val a = Old.cCC1F42; val b = Old.c276DF9
            ch { val r = 1..10; fun cnt(x: S) = r.map { k -> last(x, 90).count { it == k.toDouble() }.toDouble() }
Plot("Mood and sociability ratings, last 90 days", r.map { "$it" }, listOf(Ser("Mood", cnt(S.MOOD), a), Ser("Sociability", cnt(S.SOCIAL), b)), sub = "Number of days with each rating", fmt = { Fmt.n0(it) }) }
            ch { Plot("Mood and sociability, last 30 days", L, listOf(Ser("Mood", last(S.MOOD), a), Ser("Sociability", last(S.SOCIAL), b)), 10.0, fmt = { Fmt.trim(it) }, full = F) }; ch { Plot("Mood and sociability by weekday", Fmt.WD, listOf(Ser("Mood", wk(S.MOOD), a), Ser("Sociability", wk(S.SOCIAL), b)), 10.0, fmt = { Fmt.n1(it) }) }
            ch { Plot("Mood change from the day before", L, listOf(Ser("Change", e.last(e.moodChg, 30), c.mark)), fmt = { Fmt.trim(it) }, full = F) }
            if (ctx.data.partnerOn) ch { val v = last(S.PARTNER).valid(); Parts("Days with partner time, last 30", listOf(Triple("With partner", v.count { it > 0 }.toDouble(), c.c), Triple("Without", v.count { it == 0.0 }.toDouble(), Old.c9AA8A6)), { Fmt.n0(it) + " days" }) } }
        Cat.SCREEN -> { ch { Plot("Screen time against the limit", L, listOf(Ser("Screen", last(S.SCREEN), c.mark), Ser("Limit", (max(0, e.ti - 29)..e.ti).map { e.screenLimit[it] }, pal.ink, "line")), fmt = { Fmt.dur(it) }, full = F, level = lvl(S.SCREEN)) }
            ch { Plot("PC and phone hours, last 30 days", L, listOf(Ser("PC", last(S.PC), Old.c276DF9, "stack"), Ser("Phone", last(S.PHONE), Old.cD46E00, "stack")), fmt = { Fmt.dur(it) }, full = F) }
            if (ctx.data.counterOn) ch { Plot("Addiction counter, last 30 days", L, listOf(Ser("Counter", last(S.COUNTER), c.mark)), 3.0, fmt = { Fmt.n0(it) }, full = F, level = lvl(S.COUNTER)) }; ch { Plot("Screen time by weekday", Fmt.WD, listOf(Ser("Screen", wk(S.SCREEN), c.mark)), fmt = { Fmt.dur(it) }, level = { v, _ -> e.level(S.SCREEN, v) }) } }
        Cat.HABITS -> { ch { Plot("Share of habits done each day", L, listOf(Ser("Done", last(S.HABITN), c.mark)), 1.0, fmt = { Fmt.pct(it) }, full = F, level = lvl(S.HABITN)) } }
        Cat.FIN -> {}
    } }

package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*
import kotlin.math.*

/** Four ways to use the same data. Changing it never touches what is stored. */
enum class Edition(val label: String, val icon: ImageVector, val short: String, val text: String, val points: List<String>) {
    PICO("Pico", Icons.Rounded.FiberManualRecord, "One page", "The bare minimum. One number for each part of life, and that's it.", listOf("One page, no menus", "One number per category", "Averages of your week in plain words")),
    LITE("Lite", Icons.Rounded.Spa, "Calm and simple", "Type a few numbers. Larger text, and nothing moves.", listOf("Number boxes, no sliders", "Few fields on each page", "One plain look")),
    CORE("Core", Icons.Rounded.AutoAwesome, "The standard one", "The full app, with the detail tucked away until you want it.", listOf("Sliders, themes and widgets", "Achievements and recaps", "Plain words first, numbers behind")),
    ACE("Ace", Icons.Rounded.Science, "Everything, all at once", "Nothing is hidden. Technical terms and real statistics.", listOf("Every table and chart open", "Standard deviations, intervals, p-values", "For people who like data")) ;
    /** Number boxes, no motion, few fields. */ val plain get() = this <= LITE }
val LocalEdition = staticCompositionLocalOf { Edition.CORE }
val Store.edition: Edition get() = pref("edition").let { e -> Edition.entries.firstOrNull { it.name == e } ?: if (pref("lite") == "1") Edition.LITE else Edition.CORE }
fun Store.choose(e: Edition) { setPref("edition", e.name); setPref("lite", if (e.plain) "1" else ""); mark("ed${e.name}") }

/** Full explanation of each, for the introduction. */
@Composable fun VersionChoice(now: Edition, set: (Edition) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Edition.entries.forEach { v -> val s = v == now; val fg = if (s) Color.White else pal.ink
    Column(Modifier.fillMaxWidth().tap(R28, give = .97f) { set(v) }.background(if (s) pal.btn else pal.card).semantics(true) { selected = s; role = Role.RadioButton }.padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(v.icon, null, Modifier.size(34.dp), tint = if (s) Color.White else pal.go); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(v.label, T.h1, fg, raw = true); if (v == Edition.CORE) Box(Modifier.padding(start = 10.dp).clip(R16).background(if (s) Color.White.copy(alpha = .25f) else pal.sunk).padding(horizontal = 9.dp, vertical = 3.dp)) { Txt("Recommended", T.tiny, fg) } }; Txt(v.text, T.body, fg) }; Icon(if (s) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.size(28.dp), tint = fg) }
        if (s) Column(Modifier.padding(top = 10.dp, start = 46.dp), Arrangement.spacedBy(4.dp)) { v.points.forEach { p -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = fg); Txt(p, T.small, fg, Modifier.padding(start = 6.dp)) } } } } } }
/** The first thing in Settings: four tiles and what the chosen one means. */
@Composable fun EditionCard(ctx: Ctx) { val now = ctx.store.edition; Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.Layers); Column(Modifier.padding(start = 10.dp)) { Txt("Version of the app", T.h2, m = Modifier.semantics { heading() }); Txt("Your data stays the same in all of them", T.small, pal.dim) } }; Spacer(Modifier.height(12.dp))
    Edition.entries.chunked(2).forEach { r -> Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) { r.forEach { v -> val s = v == now; val fg = if (s) Color.White else pal.ink; Row(Modifier.weight(1f).heightIn(min = 62.dp).tap(R20, give = .95f) { ctx.store.choose(v) }.background(if (s) pal.btn else pal.sunk).semantics(true) { selected = s; role = Role.RadioButton }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(v.icon, null, Modifier.size(26.dp), tint = if (s) Color.White else pal.go); Column(Modifier.padding(start = 10.dp)) { Txt(v.label, T.h2, fg, raw = true); Txt(v.short, T.tiny, fg) } } } } }
    Txt(now.text, T.small, pal.dim, Modifier.padding(top = 2.dp)) } }

// ---------- Ace: the same things under their technical names ----------
private val TERMS = mapOf("In short" to "Summary", "Laws" to "Correlations", "Connections" to "Correlations", "Trends" to "Time series", "Charts" to "Plots", "Records" to "Extremes", "Side by side" to "Full table", "Look further ahead" to "Forecast models", "In words" to "Plain text", "Life Score" to "Composite score", "Life Score, today" to "Composite score, today", "Life Score, yesterday" to "Composite score, yesterday", "Life Score for this day" to "Composite score for this day",
    "Your lines" to "Category indices", "Where your time goes" to "Time allocation", "What moves your score" to "Score decomposition", "Points each category adds, and what it leaves out" to "Contribution of each category, and the shortfall", "Tomorrow" to "Point forecasts", "Biggest wins left today" to "Highest marginal gains today", "Rewind" to "Historical scrub", "Challenge of the day" to "Daily intervention",
    "What goes with your better days" to "Positive correlates", "What goes with your worse days" to "Negative correlates", "What changed this month" to "30-day deltas", "Numbers" to "Metrics", "Weights" to "Weighting", "Targets" to "Setpoints", "Ladder" to "Progressive overload", "Thresholds" to "Alert thresholds", "7-day average" to "7-day mean", "30-day average" to "30-day mean", "All-time average" to "Overall mean", "Personal best" to "Extreme value", "Consistency" to "Consistency index", "Momentum" to "Trend slope", "Days counted" to "Sample size (n)", "By weekday" to "Weekday profile", "Personal law" to "Correlation detail", "Metric scores" to "Normalised metric scores",
    "Slide back through your days" to "Scrub through the record")
/** The word this edition uses. */
fun term(s: String, e: Edition) = if (e == Edition.ACE) TERMS[s] ?: s else s
val ACE_WORDS get() = TERMS.values.toSet()
/** Titles of what other editions fold away under "Advanced". */
fun openTitle(key: String, title: String) = when (key) { "set" -> "Model parameters"; "csv" -> "Data export"; else -> title }

/** Descriptive statistics of one stat over the last days. */
@Composable fun Distribution(ctx: Ctx, s: S, days: Int) { val e = ctx.e; val d = remember(ctx.snap, s, days) { spreadOf(e.last(e[s], days).map { if (s == S.BED && it.ok && it < 12) it + 24 else it }) } ?: return
    fun f(v: Double) = if (!v.ok) "–" else Fmt.stat(s, if (s == S.BED && v >= 24) v - 24 else v)
    // a spread of 0.77 h says little, 46 min does
    val hours = Fmt.stat(s, 1.5).let { "h" in it && "min" !in it }; fun small(v: Double) = if (hours) "${Fmt.n1(v * 60)} min" else Fmt.signed2(v).trimStart('+')
    Panel(color = pal.sunk) { Txt("Distribution, last $days days", T.h3, pal.dim); KV("n", "${d.n}", icon = null); KV("Mean", f(d.mean), if (d.se.ok && s.f != "clock") "Standard error ${small(d.se)}" else null, icon = null); if (s.f != "clock") KV("Standard deviation", small(d.sd), if (d.cv.ok) "Coefficient of variation ${Fmt.pct(d.cv)}" else null, icon = null); KV("Median", f(d.median), "Interquartile range ${f(d.q1)} to ${f(d.q3)}", icon = null); KV("Range", "${f(d.min)} to ${f(d.max)}", icon = null); if (d.slope.ok && s.f != "clock") KV("Slope per day", (if (d.slope > 0) "+" else "") + small(d.slope), "Least squares over the days shown", icon = null); if (d.lag1.ok) KV("Lag-1 autocorrelation", Fmt.signed2(d.lag1), "How much a day resembles the one before", icon = null) } }
/** r with its interval and p-value. */
@Composable fun Certainty(l: Law) { val r = l.value.replace("+", "").toDoubleOrNull() ?: return; val t = l.test; val s = (if (t != null) sureOf(r, t.eff, LOST) else sureOf(r, l.days)) ?: return; Txt("95% CI ${Fmt.signed2(s.lo)} to ${Fmt.signed2(s.hi)}, n = ${l.days}, ${s.pText}" + if (t != null && t.eff < l.days - .5) ". Worth ${Fmt.n0(t.eff)} independent days" else "", T.small, pal.dim, Modifier.padding(top = 2.dp)) }

// ---------- Pico ----------
/** The whole app on one page: a day, one number for each category, the score and the last week. */
@Composable fun PicoHome() { val ctx = LocalCtx.current; val st = ctx.store; var back by rememberSaveable { mutableIntStateOf(0) }; val day = ctx.today - back; val l = st.day(day); val e = ctx.e; val i = e.idx(day); fun set(f: (DayLog) -> DayLog) = ctx.log(day, f)
    var o by remember { mutableStateOf("") }; val wait = !st.demo && ctx.today < LOCK
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 60.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (wait) "Life Tracker" else if (back == 0) "Today" else if (back == 1) "Yesterday" else Fmt.WDL[Fmt.wd(day) - 1], T.huge); Txt(Fmt.date(day), T.h3, pal.dim) }; RoundBtn(Icons.Rounded.Settings, "Settings", pal.card, size = 54.dp) { ctx.nav.go(Page.Sub("Settings")) } } }
        if (wait) { item { Panel { Txt("Logging opens on 1 January 2027.", T.h2); Txt("There is nothing to do until then.", T.body, pal.dim, Modifier.padding(top = 4.dp)) } }; return@LazyColumn }
        if (!st.demo && Letter.ready(ctx.data.letters(), ctx.today).isNotEmpty()) item { LetterHere(ctx) }
        item { DaySteps(day, ctx.today) { d -> if (d >= ctx.data.start || d < day && ctx.data.days.containsKey(d)) back = ctx.today - d } }
        ctx.cats.forEach { c -> item(key = c.name) { CompositionLocalProvider(LocalTint provides c.mark) { when (c) {
            Cat.HEALTH -> NumberRow("Steps", l.steps, 0.0, 100000.0, 500.0, 5000.0, { Fmt.n0(it) }) { v -> set { it.copy(steps = v) } }
            Cat.NUTR -> NumberRow("Water", l.water, 0.0, 10000.0, ctx.data.cup.toDouble(), ctx.data.cup.toDouble(), { "${Fmt.n0(it)} ml" }) { v -> set { it.copy(water = v) } }
            Cat.PROD -> Rating("Productivity", l.prod?.toInt(), c.c, c.on, emptyList()) { v -> set { it.copy(prod = v?.toDouble()) } }
            Cat.MOOD -> Rating("Mood", l.mood?.toInt(), c.c, c.on, emptyList()) { v -> set { it.copy(mood = v?.toDouble()) } }
            Cat.SCREEN -> { NumberRow("Phone", l.phone?.toDouble(), 0.0, 1439.0, 15.0, 60.0, { Fmt.dur(it / 60) }, exact = { o = "phone" }) { v -> set { it.copy(phone = v.toInt()) } } }
            Cat.HABITS -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { val some = ctx.data.habitSlots(day).isNotEmpty(); if (some) { Txt("Tick off", T.h3); HabitTicks(day) } else Txt("Something to do every day? It can be medicine, a walk or calling someone.", T.body, pal.dim); Pill(if (some) "Change the list" else "Add something to tick off", icon = if (some) Icons.Rounded.Edit else Icons.Rounded.Add) { ctx.nav.go(Page.Sub("Habits")) } }
            Cat.FIN -> { val s = ctx.data.txs.filter { it.date == day && it.type == "Expense" }.sumOf { it.amount }; Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.ShoppingBag, null, Modifier.size(22.dp), tint = c.mark); Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Txt("Spent", T.h3); Txt("${Fmt.trim(s)} lei", T.h1) }; Pill("Add", true, c.c, icon = Icons.Rounded.Add) { o = "spend" } } } } } } }
        item { val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; Panel(rise = false) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Score", T.h2, m = Modifier.weight(1f)); Txt(if (v.ok) "${Fmt.n0(v)} of 100" else "–", T.h1, tone(Level.score(v, e.target(null))).text) }
            Row(Modifier.padding(top = 14.dp).fillMaxWidth()) { for (k in 6 downTo 0) { val x = ctx.today - k; val j = e.idx(x); val w = if (j in 0 until e.n) e[S.LIFE][j] else NA; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt(tr(Fmt.WD[Fmt.wd(x) - 1]).take(2), T.small, pal.dim, raw = true); Txt(Fmt.n0(w), T.h3, if (w.ok) pal.ink else pal.dim) } } } } }
        if (e.daysLogged > 0) item { CalmCard(ctx, setOf(S.STEPS, S.WATER, S.PROD, S.MOOD, S.PHONE, S.HABITN, S.SPENT)) }
        item { NoteCard(ctx, day) }
        item { BackupWarn(ctx) } }
    when (o) { "phone" -> PlainDuration("Phone", l.phone, Cat.SCREEN.c, { o = "" }) { v -> set { it.copy(phone = v) }; o = "" }
        "spend" -> NumSheet("How much did you spend?", "lei", null, c = Cat.FIN.c, clear = false, onClose = { o = "" }) { v -> o = ""; if ((v ?: 0.0) > 0) st.saveTx(Tx(date = day, amount = v!!, category = ctx.data.categories.last())) } } }

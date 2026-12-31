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
    PICO("Pico", Icons.Rounded.FiberManualRecord, "One page", "The bare minimum: one page, black on white.", listOf("Tap a line, type a number", "How the day and the week went, in two sentences", "No pictures, no colours")),
    LITE("Lite", Icons.Rounded.Spa, "Calm and simple", "Only the essentials, in plain sentences. Nothing moves.", listOf("A day in a few taps", "Results that say what to do", "One quiet colour that follows the season")),
    CORE("Core", Icons.Rounded.AutoAwesome, "The standard one", "The full app, with the detail tucked away until you want it.", listOf("A whole day in one sentence", "Themes, widgets, achievements and recaps", "Plain words first, numbers behind")),
    ACE("Ace", Icons.Rounded.Science, "Everything, all at once", "Nothing is hidden. Technical terms and real statistics.", listOf("Every table and chart open", "Standard deviations, intervals, p-values", "Moonshot, the Experiment Lab and your first domino")) ;
    /** Number boxes, no motion, few fields. */ val plain get() = this <= LITE }
val LocalEdition = staticCompositionLocalOf { Edition.CORE }
val Store.edition: Edition get() = pref("edition").let { e -> Edition.entries.firstOrNull { it.name == e } ?: if (pref("lite") == "1") Edition.LITE else Edition.CORE }
fun Store.choose(e: Edition) { setPref("edition", e.name); setPref("lite", if (e.plain) "1" else ""); mark("ed${e.name}") }

/** Full explanation of each, for the introduction. */
@Composable fun VersionChoice(now: Edition, set: (Edition) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Edition.entries.forEach { v -> val s = v == now; val fg = if (s) Color.White else pal.ink
    Column(Modifier.fillMaxWidth().tap(R28, give = .97f) { set(v) }.background(if (s) pal.btn else pal.card).semantics(true) { selected = s; role = Role.RadioButton }.padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(v.icon, null, Modifier.size(34.dp), tint = if (s) Color.White else pal.go); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(v.label, T.h1, fg, raw = true); if (v == Edition.CORE) Box(Modifier.padding(start = 12.dp).clip(R16).background(if (s) Color.White.copy(alpha = .25f) else pal.sunk).padding(horizontal = 8.dp, vertical = 4.dp)) { Txt("Recommended", T.tiny, fg) } }; Txt(v.text, T.body, fg) }; Icon(if (s) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.size(28.dp), tint = fg) }
        if (s) Column(Modifier.padding(top = 12.dp, start = 46.dp), Arrangement.spacedBy(4.dp)) { v.points.forEach { p -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = fg); Txt(p, T.small, fg, Modifier.padding(start = 6.dp)) } } } } } }
/** The first thing in Settings: four tiles and what the chosen one means. */
@Composable fun EditionCard(ctx: Ctx) { val now = ctx.store.edition; Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.Layers); Column(Modifier.padding(start = 12.dp)) { Txt("Version of the app", T.h2, m = Modifier.semantics { heading() }); Txt("Your data stays the same in all of them", T.small, pal.dim) } }; Spacer(Modifier.height(12.dp))
    Edition.entries.chunked(2).forEach { r -> Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) { r.forEach { v -> val s = v == now; val fg = if (s) Color.White else pal.ink; Row(Modifier.weight(1f).heightIn(min = 62.dp).tap(R20, give = .95f) { ctx.store.choose(v) }.background(if (s) pal.btn else pal.sunk).semantics(true) { selected = s; role = Role.RadioButton }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(v.icon, null, Modifier.size(26.dp), tint = if (s) Color.White else pal.go); Column(Modifier.padding(start = 12.dp)) { Txt(v.label, T.h2, fg, raw = true); Txt(v.short, T.tiny, fg) } } } } }
    Txt(now.text, T.small, pal.dim, Modifier.padding(top = 2.dp)) } }

// ---------- Ace: the same things under their technical names ----------
private val TERMS = mapOf("In short" to "Summary", "Laws" to "Correlations", "Connections" to "Correlations", "Charts" to "Plots", "Side by side" to "Full table", "Look further ahead" to "Forecast models", "In words" to "Plain text", "Where your time goes" to "Time allocation", "What moves your score" to "Score decomposition", "Points each category adds, and what it leaves out" to "Contribution of each category, and the shortfall", "Tomorrow" to "Point forecasts", "Biggest wins left today" to "Highest marginal gains today", "Rewind" to "Historical scrub", "Challenge of the day" to "Daily intervention",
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
/** One line of the day: a name and its value. A tap changes it. */
@Composable private fun Line1(name: String, value: String?, raw: Boolean = false, f: () -> Unit) = Column(Modifier.fillMaxWidth().tap(androidx.compose.ui.graphics.RectangleShape, give = 1f, onClick = f).semantics { role = Role.Button }) { Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(name, T.h2, m = Modifier.weight(1f), raw = raw); if (value == null) Icon(Icons.Rounded.Add, "Not filled in", tint = pal.dim) else Txt(value, T.h2) }; Rule() }
@Composable private fun Rule() = Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))

/** The whole app on one page: a line for each part of the day, and below it what it comes to. No pictures, no colours, no other pages. */
@Composable fun PicoHome() { val ctx = LocalCtx.current; val st = ctx.store; var back by rememberSaveable { mutableIntStateOf(0) }; val day = ctx.today - back; val l = st.day(day); val e = ctx.e; val i = e.idx(day); fun set(f: (DayLog) -> DayLog) = ctx.log(day, f = f)
    var o by remember { mutableStateOf("") }; val wait = !st.demo && ctx.today < LOCK; val p = remember(ctx.snap) { Plainly(ctx.snap) }
    fun can(d: Int) = d <= ctx.today && (d >= ctx.data.start || d < day && ctx.data.days.containsKey(d))
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 60.dp)) {
        item { Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (wait) "Life Tracker" else if (back == 0) "Today" else if (back == 1) "Yesterday" else Fmt.WDL[Fmt.wd(day) - 1], T.huge, m = Modifier.semantics { heading() }); Txt(Fmt.date(day), T.body, pal.dim) }
            if (!wait) { RoundBtn(Icons.Rounded.ChevronLeft, "Day before", Color.Transparent, if (can(day - 1)) pal.ink else pal.line, 54.dp) { if (can(day - 1)) back++ }; RoundBtn(Icons.Rounded.ChevronRight, "Day after", Color.Transparent, if (back > 0) pal.ink else pal.line, 54.dp) { if (back > 0) back-- } } } }
        if (wait) { item { Txt("Logging opens on 1 January 2027. There is nothing to do until then.", T.body); Spacer(Modifier.height(20.dp)); Rule(); Line1("Settings", "") { ctx.nav.go(Page.Sub("Settings")) } }; return@LazyColumn }
        ctx.cats.forEach { c -> item(key = c.name) { when (c) {
            Cat.HEALTH -> Line1("Steps", l.steps?.let { Fmt.n0(it) }) { o = "steps" }
            Cat.NUTR -> Line1("Water", l.water?.let { "${Fmt.n0(it)} ml" }) { o = "water" }
            Cat.PROD -> Line1("Productivity", l.prod?.let { "${Fmt.trim(it)} of 10" }) { o = "prod" }
            Cat.MOOD -> Line1("Mood", l.mood?.let { "${Fmt.trim(it)} of 10" }) { o = "mood" }
            Cat.SCREEN -> Line1("Phone time", l.phone?.let { Fmt.dur(it / 60.0) }) { o = "phone" }
            Cat.HABITS -> Column { ctx.data.habitSlots(day).forEach { h -> val on = h in l.habits; Column(Modifier.fillMaxWidth().tap(androidx.compose.ui.graphics.RectangleShape, give = 1f) { set { x -> x.copy(habits = if (on) x.habits - h else x.habits + h) } }.semantics { selected = on; role = Role.Checkbox }) { Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(ctx.data.habitName(h, day), T.h2, m = Modifier.weight(1f)); Icon(if (on) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, null, tint = if (on) pal.ink else pal.dim) }; Rule() } } }
            Cat.FIN -> Line1("Spent", ctx.data.txs.filter { it.date == day && it.type == "Expense" }.sumOf { it.amount }.let { if (it > 0) "${Fmt.trim(it)} lei" else null }) { o = "spend" } } } }
        item { Line1("Note", l.note.replace("\n", " ").trim().let { if (it.isEmpty()) null else if (it.length > 18) it.take(17).trim() + "\u2026" else it }) { ctx.nav.go(Page.Sub("note:$day")) } }
        // what it comes to: the day, the week, and one thing to do
        item { val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; Column(Modifier.padding(top = 24.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
            Txt(if (!v.ok) "Fill in a line, and this day gets a score." else "${Plainly.word(v, e.target(null))} day: ${Fmt.n0(v)} of 100.", T.h1)
            if (p.weekWord != null) { Txt("${p.weekWord}: ${Fmt.n0(p.weekScore!!)} on average." + (p.weekThan?.let { " $it" } ?: ""), T.body); p.first?.let { Txt("${it.fact} ${it.next}", T.body) } } else Txt("After three days, this tells you how your week is going.", T.body, pal.dim) } }
        if (!st.demo && Letter.ready(ctx.data.letters(), ctx.today).isNotEmpty()) item { LetterHere(ctx) }
        item { BackupWarn(ctx) }
        item { Rule(); if (Cat.HABITS in ctx.cats) Line1("Edit the list of habits", "") { ctx.nav.go(Page.Sub("Habits")) }; Line1("Settings", "") { ctx.nav.go(Page.Sub("Settings")) } } }
    fun num(title: String, unit: String, v: Double?, max: Double, put: (DayLog, Double?) -> DayLog) = @Composable { NumSheet(title, unit, v, max = max, onClose = { o = "" }) { x -> o = ""; set { put(it, x) } } }
    when (o) { "steps" -> num("Steps", "", l.steps, 100000.0) { d, x -> d.copy(steps = x) }(); "water" -> num("Water", "ml", l.water, 10000.0) { d, x -> d.copy(water = x) }(); "prod" -> num("Productivity", "of 10", l.prod, 10.0) { d, x -> d.copy(prod = x) }(); "mood" -> num("Mood", "of 10", l.mood, 10.0) { d, x -> d.copy(mood = x) }()
        "phone" -> PlainDuration("Phone time", l.phone, pal.btn, { o = "" }) { v -> set { it.copy(phone = v) }; o = "" }
        "spend" -> NumSheet("How much did you spend?", "lei", null, clear = false, onClose = { o = "" }) { v -> o = ""; if ((v ?: 0.0) > 0) st.saveTx(Tx(date = day, amount = v!!, category = ctx.data.categories.last())) } } }

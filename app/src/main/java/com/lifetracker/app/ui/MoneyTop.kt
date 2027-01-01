package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The first page of Money: one question on top, what is left today, then the month, where it went, and what comes. Everything else is one tap away.
 */

private fun lei(v: Double) = Fmt.n0(v) + " lei"
/** What the last weeks say about a weekday: the average of a day with everything that was bought on it. Monday first. Eight weeks, or fewer when there are fewer. */
fun Money.weekdays(): List<Double> { val to = e.today; val from = max(to - 55, max(e.first, exp.minOfOrNull { it.date } ?: to)); val sum = DoubleArray(7); val n = IntArray(7); for (d in from..to) n[Fmt.wd(d) - 1]++; exp.filter { it.date in from..to && !isBill(it) }.forEach { sum[Fmt.wd(it.date) - 1] += it.amount }; return List(7) { if (n[it] == 0) NA else sum[it] / n[it] } }

@Composable private fun Top(t: String, right: String = "", c: Color = pal.dim, go: Boolean = false) = Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t, T.h3, m = Modifier.weight(1f), max = 2); if (right.isNotEmpty()) Txt(right, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), c, max = 1); if (go) Icon(Icons.Rounded.ChevronRight, null, Modifier.size(16.dp), tint = c) }

fun LazyListScope.moneyTop(ctx: Ctx, tab: (String) -> Unit, edit: (Tx) -> Unit) { val m = ctx.snap.money; val p = ctx.snap.plan; val n = m.now; val tb = m.totalBudget; val today = ctx.e[S.SPENT][ctx.e.ti].let { if (it.ok) it else 0.0 }
    item(key = "safe") { var why by remember { mutableStateOf(false) }; if (why) SafeSheet(ctx) { why = false }; val big = LocalDensity.current.fontScale >= 1.3f
        Column(Modifier.fillMaxWidth().tap(R20, give = .99f) { why = true }.semantics(true) { role = Role.Button }.padding(horizontal = 8.dp, vertical = 6.dp)) { Txt("Safe to spend today", T.body, pal.dim)
            @Composable fun side(m0: Modifier, end: Boolean) = Column(m0, horizontalAlignment = if (end) Alignment.End else Alignment.Start) { if (m.usualDaily > 0) Txt("usual day ${lei(m.usualDaily)}", T.body, max = 1); if (m.known && m.billsLeft > 0) Txt("${lei(m.billsLeft)} kept for bills", T.small, pal.dim, max = 2); Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Why?", T.h3, pal.go); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) } }
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { if (m.known) Count(m.safeToSpend, T.giant, fmt = ::lei) else Txt("–", T.giant, pal.dim) }; if (!big) side(Modifier, true) }; if (big) side(Modifier, false)
            if (m.known) { BlockBar(m.safeToSpend / max(1e-9, m.safeToSpend + today), FC_LINE, Modifier.padding(top = 10.dp)); Txt(if (today > 0) "${lei(today)} spent today, ${lei(m.safeToSpend)} left" else "nothing spent today", T.small, pal.dim, Modifier.padding(top = 6.dp)) } else Txt("Set a budget or your balance, and this becomes a real number.", T.body, pal.dim) } }
    if (!ctx.store.demo && ctx.data.checkinDue(ctx.today)) item { CheckinCard(ctx) } else if (!m.walletSet) item { Block(onClick = { ctx.nav.go(Page.Sub("Money check-in")) }) { Top("Type your balances once so this number is right.", go = true) } }
    item(key = "add") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BigButton("Add a purchase", pal.btn, pal.on, Modifier.weight(1.3f), null) { ctx.quick("Expense") }; BigButton("Can I afford it?", pal.sunk, pal.ink, Modifier.weight(1f), null) { ctx.quick("Afford") } } }
    item { CaughtCard(ctx) }
    // the month
    item(key = "month") { MonthBlock(ctx, m) }
    val last = m.tx.sortedByDescending { it.date }.take(5); if (last.isNotEmpty()) item(key = "last") { Block(say = "Open the money log", onClick = { tab("Money Log") }) { Top("Latest", "All", pal.go, true); val pie = remember(m) { monthShares(ctx, m) }; val rest = pal.dim; val tint = pie.associate { it.name to it.tint() }; last.forEach { t -> Row(Modifier.fillMaxWidth().tap(R16, give = .99f) { edit(t) }.semantics(true) { role = Role.Button }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(CELL * 7).background(if (t.type == "Expense") tint[t.category] ?: rest else txColor(t))); Txt(t.note.ifBlank { when (t.type) { "Income" -> t.source; "Expense" -> t.category; "Transfer" -> "Moved"; else -> t.pot }.ifBlank { t.type } }, T.body, m = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp), max = 1, raw = t.note.isNotBlank()); Txt(if (t.date == ctx.today) "Today" else if (t.date == ctx.today - 1) "Yesterday" else Fmt.dm(t.date), T.small, pal.dim, max = 1); Txt((if (t.type == "Income") "+" else "") + lei(t.amount), T.h3, if (t.type == "Income") good else pal.ink, Modifier.widthIn(min = 72.dp).padding(start = 8.dp), 1, TextAlign.End) } } } }
    val due = m.coming.filter { !it.income }.take(5); if (due.isNotEmpty() || p.ready) item(key = "coming") { Block(say = "Open money ahead", onClick = { ctx.nav.go(Page.Sub("Money ahead")) }) { Top("Coming up", if (m.billsLeft > 0) "${lei(m.billsLeft)} kept" else "", FC_TEXT, true); if (due.isNotEmpty()) DueLine(ctx, due); Txt(p.flowText, T.small, if (p.dry != null) tone(1).text else pal.dim, Modifier.padding(top = if (due.isEmpty()) 0.dp else 12.dp)) } }
    val wd = m.weekdays(); val top = wd.indices.filter { wd[it].ok }.maxByOrNull { wd[it] }; if (top != null && wd[top] > 0 && wd.all { it.ok }) item(key = "week") { Block(say = "See it in charts", onClick = { tab("Charts") }) { Top("A usual week", "${Fmt.WDL[top]} costs most"); WeekBars(wd, top) } }
    val cells = m.pots.filter { it.pot.target != null }.take(3).map { q -> Triple(q.pot.name, "${Fmt.n0(q.saved)} of ${lei(q.pot.target!!)}", q.saved / max(1e-9, q.pot.target)) }
    cells.chunked(2).forEachIndexed { k, r -> item(key = "pots$k") { Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) { r.forEach { (a, b, v) -> Block(Modifier.weight(1f).fillMaxHeight(), onClick = { tab("Pots") }) { Txt(a, T.h3, max = 1, raw = true); Txt(b, T.small, pal.dim, max = 2); Spacer(Modifier.height(10.dp)); Spacer(Modifier.weight(1f)); BlockBar(v, FC_LINE) } }; if (r.size == 1) { val i = n.impulseShare; val was = m.prev?.impulseShare ?: NA; Block(Modifier.weight(1f).fillMaxHeight(), onClick = { tab("Laws") }) { Txt("Impulse buys", T.h3, max = 1); Txt(if (i.ok) Fmt.pct(i) else "–", T.h1); if (was.ok) Txt("${Fmt.pct(was)} last month", T.small, pal.dim, max = 2) } } } } }
    // the rest of the first page, as it was
    item(key = "numbers") { Block { Top("In numbers"); KV("Spent this month", lei(n.spent), level = if (tb.ok) Level.lower(n.spent, tb * m.dom / m.dim) else 0, icon = null); KV("Budget left", if (tb.ok) lei(tb - n.spent) else "No budget", level = if (tb.ok) (if (n.spent > tb) 1 else if (m.monthEnd > tb) 2 else 5) else 0, icon = null); KV("A day until the month ends", if (tb.ok) lei(max(0.0, (tb - n.spent) / (m.daysLeft + 1))) else "No budget", icon = null); KV("Net worth", lei(m.net), level = if (m.net > 0) 5 else 1, icon = null) { tab("Net worth") } } }
    if (!ctx.store.lite && !young(ctx)) item(key = "points") { ScoreHead(ctx, Cat.FIN) }
    item { SpendCalendar(ctx) }
    item { BriefCard(ctx.snap.say.of(Cat.FIN).filter { "mpulse" !in it.text && "avings rate" !in it.text }, title = "In short") } }
private val FC_LINE: Color @Composable get() = Cat.FIN.line
private val FC_TEXT: Color @Composable get() = Cat.FIN.mark

/** The month against the plan as one line, and below it the pie with its names. */
@Composable private fun MonthBlock(ctx: Ctx, m: Money) { val p = remember(m) { MonthPace(m) }; val a = p.ahead
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) { Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(pal.line)); Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt("The month so far", T.h3, m = Modifier.weight(1f)); if (a.ok && p.budget.ok) { if (a >= 1) GoodWord("${lei(a)} under plan") else Txt(if (a > -1) "on plan" else "${lei(-a)} over plan", T.h3, if (a > -1) pal.dim else tone(2).text) } }
        if (p.spent > 0) MonthLine(p) else Txt("The first purchase of the month starts the line.", T.body, pal.dim, Modifier.padding(top = 6.dp)); MonthPie(ctx, m) } }

/** What was spent up to each day, and the plan as a dotted line. [end]: also where the month is heading. */
@Composable fun MonthLine(p: MonthPace, end: Boolean = false) { val plan = if (p.budget.ok) listOf(0.0, p.budget) else p.before.toList(); val v = listOf(0.0) + p.now.toList() + List(p.dim - p.dom) { NA }
    StepLine(v, FC_LINE, Modifier.fillMaxWidth().height(if (end) 150.dp else 110.dp).padding(top = 8.dp), tr("Spent ${lei(p.spent)}") + if (p.budget.ok) ", " + tr("budget ${lei(p.budget)}") else "", true, plan, false, end = if (end && p.dom < p.dim && p.end.ok) p.lo to p.hi else null); Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
    Row(Modifier.padding(top = 4.dp)) { Txt("1", T.small, pal.dim, Modifier.weight(1f), raw = true); Txt("${lei(p.spent)} spent", T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), FC_TEXT); Txt("${p.dim}", T.small, pal.dim, Modifier.weight(1f), align = TextAlign.End, raw = true) } }
private fun monthShares(ctx: Ctx, m: Money) = shares(m.exp.filter { it.date >= m.mStart }.groupBy { it.category.ifBlank { "Other" } }.mapValues { (_, v) -> v.sumOf { it.amount } }, ctx.data.categories)
/** The month as a pie with its names. A tap on a slice or a name pulls it out. */
@Composable fun MonthPie(ctx: Ctx, m: Money, share: Boolean = false) { val l = remember(m) { monthShares(ctx, m) }; var hot by remember(l) { mutableIntStateOf(0) }; val col = l.map { it.tint() }; if (l.isEmpty()) return
    Column(Modifier.fillMaxWidth()) { val say = l.joinToString(", ") { "${tr(it.name)} ${Fmt.pct(it.part)}" }; val wide = LocalDensity.current.fontScale < 1.3f
            @Composable fun names(mm: Modifier) = Column(mm) { l.forEachIndexed { i, s -> Row(Modifier.fillMaxWidth().tap(R16, give = .985f) { hot = if (hot == i) -1 else i }.semantics(true) { selected = hot == i }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(CELL * 7).background(col[i])); Txt(s.name, if (hot == i) T.h3 else T.body, m = Modifier.weight(1f).padding(horizontal = 8.dp), max = 2); Column(horizontalAlignment = Alignment.End) { Txt(lei(s.sum), if (hot == i) T.h3 else T.body, max = 1); if (share) Txt(Fmt.pct(s.part), T.small, pal.dim, max = 1) } } } }
            val pick = { i: Int -> hot = if (i == hot) -1 else i }; if (wide) Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) { Pie(l.map { it.part }, col, hot, Modifier.width(CELL * 104).height(CELL * 74), say, pick); names(Modifier.weight(1f).padding(start = 14.dp)) } else { Pie(l.map { it.part }, col, hot, Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally).width(CELL * 128).height(CELL * 90), say, pick); names(Modifier.fillMaxWidth().padding(top = 8.dp)) } } }

/** The next bills on one line, the nearest the largest. */
@Composable private fun DueLine(ctx: Ctx, l: List<Due>) { val line = pal.line; val c = FC_LINE; val far = pal.dim; Box { Canvas(Modifier.fillMaxWidth().height(CELL * 14)) { val g = grid(); val y = size.height / 2; drawRect(line, Offset(0f, y - g), Size(size.width, 2 * g)); l.indices.forEach { i -> val x = size.width * (i + .5f) / l.size; val r = if (i == 0) 6 * g else 3 * g; drawRect(if (i == 0) c else far, Offset(x - r, y - r + g), Size(2 * r, 2 * r - 2 * g)); drawRect(if (i == 0) c else far, Offset(x - r + g, y - r), Size(2 * r - 2 * g, 2 * r)) } } }
    Row(Modifier.padding(top = 4.dp)) { l.forEach { d -> Column(Modifier.weight(1f).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) { Fit(if (d.date == ctx.today) "Today" else Fmt.dm(d.date), T.small, pal.dim); Fit(lei(d.amount), T.h3, pal.ink); Txt(d.name, T.tiny, pal.dim, max = 1, align = TextAlign.Center, raw = true) } } } }

/** Seven bars made of slices, the dearest day in orange. */
@Composable private fun WeekBars(v: List<Double>, top: Int) { val c = FC_LINE; val hot = pal.go; val hi = v.max().coerceAtLeast(1.0); Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) { v.forEachIndexed { i, x -> Column(Modifier.weight(1f).semantics(true) {}, horizontalAlignment = Alignment.CenterHorizontally) { Fit(Fmt.n0(x), if (i == top) T.h3 else T.small, if (i == top) pal.ink else pal.dim); Canvas(Modifier.padding(vertical = 4.dp).fillMaxWidth(.62f).height(96.dp * (x / hi).toFloat().coerceAtLeast(.04f))) { val g = grid(); var y = size.height; while (y > g) { drawRect(if (i == top) hot else c, Offset(0f, y - 2 * g), Size(size.width, 2 * g)); y -= 3 * g } }; Txt(tr(Fmt.WD[i]).take(1).uppercase(), T.small, if (i == top) pal.ink else pal.dim, raw = true) } } } }

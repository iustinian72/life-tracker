package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

private fun lei(v: Double) = Fmt.n0(v) + " lei"
/** Seven colours that stay apart, also for colour-blind eyes, one set for each ground. Checked with a script, not by eye. */
private val SLICE_DARK = listOf(0xFF338CED, 0xFFE76624, 0xFF00A888, 0xFFD28E05, 0xFFE24D8B, 0xFF0AAC23, 0xFF9887EF).map { Color(it) }
private val SLICE_LIGHT = listOf(0xFF257DE0, 0xFFF47230, 0xFF00B894, 0xFFF2A600, 0xFFEE7FAC, 0xFF008A17, 0xFF6A4CE2).map { Color(it) }
@Composable private fun SpentShare.tint(): Color = if (slot < 0) pal.dim.copy(alpha = .55f) else (if (pal.dark) SLICE_DARK else SLICE_LIGHT)[slot]

/** Budgets: where the money went, whether the month holds, and what is left in each. Nothing else until it is asked for. */
fun LazyListScope.budgetPage(ctx: Ctx, more: @Composable ColumnScope.() -> Unit) { val m = ctx.snap.money; val started = ctx.snap.plan.started
    item { AllBudget(ctx) }
    if (!started && !young(ctx)) item { PlanCard(ctx) }
    item { SpendRing(ctx, m) }
    item { PaceCard(ctx, m) }
    val (set, none) = m.budgets.partition { it.budget.ok }; val rows = set.sortedWith(compareBy({ healthLevel(m.health(it)).let { l -> if (l == 0) 9 else l } }, { -(it.used.orNull() ?: 0.0) })) + none.filter { it.spent > 0 }.sortedByDescending { it.spent }
    if (rows.isNotEmpty()) item { Panel(pad = 8.dp) { Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) { Txt("What is left", T.h2); Txt("The tick shows how much of the month is gone", T.small, pal.dim) }; rows.forEach { BudgetLine(ctx, it) }; if (started) LinkRow("Change the plan", if (m.totalBudget.ok) "${lei(m.totalBudget)} a month in all" else "Income, saving and every budget", Icons.Rounded.Tune, Cat.FIN.c) { ctx.nav.go(Page.Sub("Plan the month")) } } }
    item { var open by remember { mutableStateOf(false) }; Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { BigButton(if (open) "Fewer numbers" else "More numbers", pal.card, pal.ink, icon = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore) { open = !open }; if (open) more() } } }

/** This month's spending as a ring. A tap on a share, or on its name, reads it in the middle. */
@Composable private fun SpendRing(ctx: Ctx, m: Money) { val l = remember(m) { shares(m.exp.filter { it.date >= m.mStart }.groupBy { it.category.ifBlank { "Other" } }.mapValues { (_, v) -> v.sumOf { it.amount } }, ctx.data.categories) }; var hot by remember(l) { mutableStateOf<Int?>(null) }; val sum = l.sumOf { it.sum }; val calm = LocalCalm.current; val k = remember(l.size) { Animatable(if (calm) 1f else 0f) }; LaunchedEffect(l.size) { k.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }; val col = l.map { it.tint() }
    Panel(pad = 16.dp) { Txt("Where it went", T.h2); Txt(Fmt.month(ctx.today), T.small, pal.dim)
        if (l.isEmpty()) { Txt("The first purchase of the month starts the ring.", T.body, pal.dim, Modifier.padding(top = 12.dp)); return@Panel }
        val say = l.joinToString(", ") { "${tr(it.name)} ${Fmt.pct(it.part)}" }; val line = pal.line
        Box(Modifier.padding(vertical = 16.dp).align(Alignment.CenterHorizontally).size(208.dp).semantics { contentDescription = say }.pointerInput(l) { detectTapGestures { p -> val c = Offset(size.width / 2f, size.height / 2f); val r = (p - c).getDistance(); if (r < size.width * .28f) { hot = null; return@detectTapGestures }; var a = Math.toDegrees(atan2(p.x - c.x, c.y - p.y).toDouble()); if (a < 0) a += 360; var x = 0.0; l.forEachIndexed { i, s -> val q = s.part * 360; if (a >= x && a < x + q) hot = if (hot == i) null else i; x += q } } }, Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { val w = 26.dp.toPx(); val gap = if (l.size > 1) Math.toDegrees(2.dp.toPx() / (size.width / 2 - w / 2).toDouble()).toFloat() else 0f; val o = Offset(w / 2, w / 2); val z = Size(size.width - w, size.height - w); drawArc(line, 0f, 360f, false, o, z, style = Stroke(w)); drawCircle(col[0].copy(alpha = 0f)); var a = -90f; l.forEachIndexed { i, s -> val q = (s.part * 360).toFloat() * k.value; drawArc(col[i], a + gap / 2, max(.6f, q - gap), false, o, z, alpha = if (hot != null && hot != i) .28f else 1f, style = Stroke(if (hot == i) w * 1.12f else w)); a += q } }
            val s = hot?.let { l.getOrNull(it) }; Column(Modifier.widthIn(max = 136.dp), horizontalAlignment = Alignment.CenterHorizontally) { Fit(lei(s?.sum ?: sum), T.huge, pal.ink); Txt(s?.let { "${tr(it.name)}, ${Fmt.pct(it.part)}" } ?: "spent", T.small, pal.dim, align = TextAlign.Center, max = 2) } }
        l.forEachIndexed { i, s -> Row(Modifier.fillMaxWidth().tap(R16, give = .985f) { hot = if (hot == i) null else i }.background(if (hot == i) pal.sunk else Color.Transparent).padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(12.dp).background(col[i], CircleShape)); Txt(s.name, T.body, m = Modifier.weight(1f).padding(horizontal = 12.dp), max = 1); Txt(lei(s.sum), T.h3, max = 1); Txt(Fmt.pct(s.part), T.small, pal.dim, Modifier.width(48.dp), align = TextAlign.End, max = 1) } } } }

/** One line for the month against one line for the plan. */
@Composable private fun PaceCard(ctx: Ctx, m: Money) { val p = remember(m) { MonthPace(m) }; if (p.spent <= 0) return; val a = p.ahead; val over = a.ok && a < -.5; val good = tone(5); val bad = tone(2); val ink = pal.ink; val dim = pal.dim; val line = pal.line; val card = pal.card; val k by grow(p.dom, 1100)
    Panel(pad = 16.dp) { Txt("The month so far", T.h2); Txt(if (!a.ok) "Set a budget, and this line gets something to aim for." else if (abs(a) < 1) "Right on pace." else if (p.budget.ok) (if (over) "${lei(-a)} ahead of the plan. ${lei(max(0.0, (p.budget - p.spent) / (p.dim - p.dom + 1)))} a day keeps it whole." else "${lei(a)} under the plan so far.") else if (over) "${lei(-a)} more than last month at this point." else "${lei(a)} less than last month at this point.", T.body, if (over) bad.text else if (a.ok) good.text else pal.dim, Modifier.padding(top = 2.dp))
        val say = tr("Spent ${lei(p.spent)}") + (if (p.budget.ok) ", " + tr("budget ${lei(p.budget)}") else ""); Canvas(Modifier.padding(top = 16.dp).fillMaxWidth().height(150.dp).semantics { contentDescription = say }) { val h = size.height - 4.dp.toPx(); val w = size.width - 8.dp.toPx(); fun x(d: Double) = 2.dp.toPx() + w * (d / p.dim).toFloat()
            fun y(v: Double) = 4.dp.toPx() + (h - 4.dp.toPx()) * (1 - (v / p.top).toFloat())
            drawLine(line, Offset(0f, h), Offset(size.width, h), 1.dp.toPx())
            val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())); if (p.budget.ok) { drawLine(dim, Offset(x(0.0), y(0.0)), Offset(x(p.dim.toDouble()), y(p.budget)), 1.5.dp.toPx(), pathEffect = dash) } else if (p.before.isNotEmpty()) { val q = Path(); q.moveTo(x(0.0), y(0.0)); p.before.forEachIndexed { i, v -> q.lineTo(x(min(p.dim, i + 1).toDouble()), y(v)) }; drawPath(q, dim, style = Stroke(1.5.dp.toPx(), pathEffect = dash)) }
            val n = (p.dom * k).roundToInt().coerceIn(1, p.dom); if (n == p.dom && p.dom < p.dim && p.end.ok) { val f = Path().apply { moveTo(x(p.dom.toDouble()), y(p.spent)); lineTo(x(p.dim.toDouble()), y(min(p.top, p.hi))); lineTo(x(p.dim.toDouble()), y(p.lo)); close() }; drawPath(f, ink.copy(alpha = .10f)); drawLine(ink.copy(alpha = .55f), Offset(x(p.dom.toDouble()), y(p.spent)), Offset(x(p.dim.toDouble()), y(p.end)), 1.5.dp.toPx()) }
            val q = Path(); q.moveTo(x(0.0), y(0.0)); for (i in 0 until n) q.lineTo(x(i + 1.0), y(p.now[i])); drawPath(q, if (over) bad.fill else good.fill, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); val o = Offset(x(n.toDouble()), y(p.now[n - 1])); drawCircle(card, 7.dp.toPx(), o); drawCircle(if (over) bad.fill else good.fill, 5.dp.toPx(), o) }
        Row(Modifier.padding(top = 6.dp)) { Txt("1", T.tiny, pal.dim, raw = true); Spacer(Modifier.weight(1f)); Txt("${p.dim}", T.tiny, pal.dim, raw = true) }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { @Composable fun one(a: String, b: String) = Column(Modifier.weight(1f)) { Fit(a, T.h1, pal.ink); Txt(b, T.tiny, pal.dim, max = 2) }
            one(lei(p.spent), "spent"); if (p.budget.ok) one(lei(abs(p.budget - p.spent)), if (p.spent <= p.budget) "left" else "over"); if (p.end.ok && p.dom < p.dim) one(lei(p.end), "likely at the end") } } }

/** One budget: its name, what is left, and a thin bar. */
@Composable private fun BudgetLine(ctx: Ctx, b: BudgetRow) { val m = ctx.snap.money; val lv = healthLevel(m.health(b)); var o by remember { mutableStateOf(false) }; val gone = m.dom.toDouble() / m.dim; val bad = lv in 1..2
    Column(Modifier.fillMaxWidth().tap(R16, give = .985f) { o = true }.semantics(true) { role = Role.Button }.padding(horizontal = 8.dp, vertical = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(iconFor(b.cat) ?: Icons.Rounded.ShoppingBag, null, Modifier.size(22.dp), tint = if (bad) tone(lv).text else pal.dim); Txt(b.cat, T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp), max = 1); Txt(if (!b.budget.ok) "${lei(b.spent)} spent" else if (b.left >= 0) "${lei(b.left)} left" else "${lei(-b.left)} over", T.h3, if (bad) tone(lv).text else pal.ink, max = 1) }
        if (b.budget.ok) { Spacer(Modifier.height(8.dp)); Bar(b.used.orNull() ?: if (b.spent > 0) 1.0 else 0.0, if (lv > 0) tone(lv).fill else Cat.FIN.c, h = 7.dp, mark = gone); val soon = b.runsOut?.takeIf { it < ctx.today + m.daysLeft - 1 && ctx.snap.plan.perDay(b) >= 1 }; if (b.spent > b.budget || soon != null || b.due > 0) Txt(if (b.spent > b.budget) "of ${lei(b.budget)}" else if (soon != null) "Runs out around ${Fmt.dm(soon)}. ${lei(ctx.snap.plan.perDay(b))} a day would last." else "${lei(b.due)} of bills still to come", T.small, pal.dim, Modifier.padding(top = 4.dp)) } else Txt("Tap to give it a budget", T.small, pal.dim) }
    if (o) BudgetSheet(ctx, b) { o = false } }

/** The goals nobody should meet first: each in plain words, and a tap to change it. */
@Composable fun MoneyGoals(ctx: Ctx) { var ed by remember { mutableStateOf<GoalDef?>(null) }; Panel(pad = 8.dp) { Column(Modifier.padding(8.dp)) { Txt("Money goals, if you want them", T.h2); Txt("They count a little towards your Finances score. Tap one to change it.", T.small, pal.dim) }
    moneyGoals(ctx.snap).forEach { q -> Row(Modifier.fillMaxWidth().tap(R16, give = .985f) { ed = GOALS.first { it.key == q.key } }.semantics(true) { role = Role.Button }.padding(8.dp, 12.dp)) { Column(Modifier.weight(1f).padding(end = 12.dp)) { Txt(q.title, T.h3); Txt(q.text, T.small, pal.dim) }; Column(horizontalAlignment = Alignment.End) { Txt(q.now, T.h3, if (q.level > 0) tone(q.level).text else pal.ink, max = 1); Txt(q.goal, T.tiny, pal.dim, max = 1) } } } }; ed?.let { GoalSheet(ctx, it) { ed = null } } }

/** Asks for one amount for the whole month. */
@Composable fun BudgetSheet(ctx: Ctx, close: () -> Unit) { val m = ctx.snap.money; val was = ctx.data.budget(EVERYTHING, ctx.today); val last = m.prev?.spent?.takeIf { it > 0 }; NumSheet("How much can you spend this month?", "lei", was, c = Cat.FIN.c, on = Cat.FIN.on, clear = was != null, hints = listOfNotNull(last?.let { "Last month" to Math.round(it).toDouble() }), onClose = close) { v -> ctx.budget(EVERYTHING, v?.takeIf { it > 0 }); ctx.say(if (v != null && v > 0) "Budget saved" else "Budget removed"); close() } }
/** The month as one number: what is left, and how much that is a day. */
@Composable private fun AllBudget(ctx: Ctx) { val m = ctx.snap.money; val tb = m.totalBudget; var ask by remember { mutableStateOf(false) }; if (ask) BudgetSheet(ctx) { ask = false }
    if (!tb.ok) { Panel(pad = 18.dp) { Txt("How much can you spend this month?", T.h1); Txt("One amount for everything. You'll always see what is left.", T.body, pal.dim, Modifier.padding(top = 6.dp, bottom = 16.dp)); BigButton("Set a budget", icon = Icons.Rounded.Savings) { ask = true } }; return }
    if (ctx.data.budget(EVERYTHING, ctx.today) == null) return; val left = tb - m.now.spent; val days = m.dim - m.dom + 1
    Panel(pad = 18.dp) { Txt(if (left >= 0) "Left this month" else "Over the budget", T.h3, pal.dim); Txt("${Fmt.n0(kotlin.math.abs(left))} lei", T.huge, if (left < 0) tone(1).text else pal.ink); Bar(m.now.spent / tb, if (left < 0) tone(1).fill else Cat.FIN.mark, h = 10.dp, mark = m.dom.toDouble() / m.dim); Txt("${Fmt.n0(m.now.spent)} of ${Fmt.n0(tb)} lei this month", T.small, pal.dim, Modifier.padding(top = 8.dp)); if (left > 0) Txt("That's ${Fmt.n0(left / days)} lei a day until the month ends.", T.body, m = Modifier.padding(top = 2.dp)); BigButton("Change", pal.sunk, pal.ink, Modifier.padding(top = 16.dp), Icons.Rounded.Edit) { ask = true } } }

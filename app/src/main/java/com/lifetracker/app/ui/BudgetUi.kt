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
@Composable fun SpentShare.tint(): Color = if (slot < 0) pal.dim.copy(alpha = .55f) else (if (pal.dark) SLICE_DARK else SLICE_LIGHT)[slot]

/** Budgets: where the money went, whether the month holds, and what is left in each. Nothing else until it is asked for. */
fun LazyListScope.budgetPage(ctx: Ctx, more: @Composable ColumnScope.() -> Unit) { val m = ctx.snap.money; val started = ctx.snap.plan.started
    item { AllBudget(ctx) }
    if (!started && !young(ctx)) item { PlanCard(ctx) }
    item { SpendPie(ctx, m) }
    item { PaceCard(ctx, m) }
    val (set, none) = m.budgets.partition { it.budget.ok }; val rows = set.sortedWith(compareBy({ healthLevel(m.health(it)).let { l -> if (l == 0) 9 else l } }, { -(it.used.orNull() ?: 0.0) })) + none.filter { it.spent > 0 }.sortedByDescending { it.spent }
    if (rows.isNotEmpty()) item { Panel(pad = 8.dp) { Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) { Txt("What is left", T.h2); Txt("The tick shows how much of the month is gone", T.small, pal.dim) }; rows.forEach { BudgetLine(ctx, it) }; if (started) LinkRow("Change the plan", if (m.totalBudget.ok) "${lei(m.totalBudget)} a month in all" else "Income, saving and every budget", Icons.Rounded.Tune, Cat.FIN.c) { ctx.nav.go(Page.Sub("Plan the month")) } } }
    item { var open by remember { mutableStateOf(false) }; Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { BigButton(if (open) "Fewer numbers" else "More numbers", pal.card, pal.ink, icon = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore) { open = !open }; if (open) more() } } }

/** Where the money of this month went. */
@Composable private fun SpendPie(ctx: Ctx, m: Money) = Block { Txt("Where it went", T.h2); Txt(Fmt.month(ctx.today), T.small, pal.dim); if (m.now.spent <= 0) Txt("The first purchase of the month starts the pie.", T.body, pal.dim, Modifier.padding(top = 12.dp)) else MonthPie(ctx, m, true) }

/** One line for the month against one line for the plan. */
@Composable private fun PaceCard(ctx: Ctx, m: Money) { val p = remember(m) { MonthPace(m) }; if (p.spent <= 0) return; val a = p.ahead; val over = a.ok && a < -.5
    Block { Txt("The month so far", T.h2); Txt(if (!a.ok) "Set a budget, and this line gets something to aim for." else if (abs(a) < 1) "Right on pace." else if (p.budget.ok) (if (over) "${lei(-a)} ahead of the plan. ${lei(max(0.0, (p.budget - p.spent) / (p.dim - p.dom + 1)))} a day keeps it whole." else "${lei(a)} under the plan so far.") else if (over) "${lei(-a)} more than last month at this point." else "${lei(a)} less than last month at this point.", T.body, if (over) tone(2).text else pal.dim, Modifier.padding(top = 2.dp)); MonthLine(p, true)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { @Composable fun one(a: String, b: String) = Column(Modifier.weight(1f)) { Fit(a, T.h1, pal.ink); Txt(b, T.small, pal.dim, max = 2) }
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

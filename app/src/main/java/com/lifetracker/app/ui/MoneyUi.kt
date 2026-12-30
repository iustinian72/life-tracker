@file:OptIn(ExperimentalLayoutApi::class)
package com.lifetracker.app.ui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

private val FC = Cat.FIN
private class Quad(val label: String, val value: String, val share: Double, val level: Int)
val KIND = mapOf("Need" to Color(0xFF276DF9), "Planned want" to Color(0xFF12883D), "Impulse" to Color(0xFFCC1F42))
/** Fixed colour per expense category; from the eighth on, categories fold into Other. */
private val CATC get() = if (MONO) List(7) { Cat.FIN.c.copy(alpha = 1f - it * .11f) } else CATC7; private val CATC7 = listOf(0xFF12883D, 0xFFCC1F42, 0xFF276DF9, 0xFFD46E00, 0xFF8B4DF0, 0xFF007781, 0xFFE6399F).map { Color(it) }; private val OTHER = Color(0xFF9AA8A6)

fun txColor(t: Tx) = when (t.type) { "Income" -> LEVELS[5]; "Saving" -> LEVELS[6]; else -> KIND[t.kind] ?: GREY }
@Composable fun TxRow(t: Tx, showDate: Boolean = false, bg: Color = pal.sunk, onClick: () -> Unit) { val name = when (t.type) { "Expense" -> t.category; "Income" -> t.source; "Transfer" -> if (t.pay == "Card") "Card to cash" else "Cash to card"; "Adjust" -> "Balance corrected"; "Withdraw" -> "Out of ${t.pot}"; else -> t.pot }.ifBlank { t.type }; val lv = when (t.type) { "Income" -> 5; "Saving" -> 6; "Adjust" -> if (t.amount > 0) 5 else 0; else -> 0 }
    Row(Modifier.rise().fillMaxWidth().tap(if (showDate) R28 else R20, give = .97f, onClick = onClick).background(bg).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(txColor(t)), Alignment.Center) { Icon(when (t.type) { "Saving", "Withdraw" -> Icons.Rounded.Savings; "Transfer" -> Icons.Rounded.SwapHoriz; "Adjust" -> Icons.Rounded.Balance; else -> if (t.auto) Icons.Rounded.Autorenew else null } ?: iconFor(name) ?: Icons.Rounded.ShoppingBag, t.kind.ifBlank { t.type }, Modifier.size(23.dp), tint = Color.White) }
    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(t.note.ifBlank { name }, T.h3, max = 1)
        Txt(listOf(if (showDate) Fmt.wdm(t.date) else "", if (t.note.isNotBlank()) name else "", t.kind, if (t.type == "Transfer") "" else t.pay, if (t.auto) "by itself" else "").filter { it.isNotBlank() }.joinToString(", "), T.small, pal.dim, max = 1) }
    if (t.joy != null) { Icon(faceOf(t.joy / 5.0), "joy ${t.joy}", Modifier.size(20.dp), tint = tone(Level.higher(t.joy.toDouble(), 4.0)).text); Spacer(Modifier.width(4.dp)) }; if (t.worth != null) { Icon(if (t.worth) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbDown, if (t.worth) "worth it" else "not worth it", Modifier.size(17.dp), tint = tone(if (t.worth) 5 else 1).text); Spacer(Modifier.width(8.dp)) }
    Txt((if (t.type == "Income") "+" else if (t.type == "Expense") "-" else "") + Fmt.sum(t.amount), T.h3, if (lv > 0) tone(lv).text else pal.ink) } }
/** Three ways to add money. */
@Composable fun MoneyAdd(bg: Color = pal.card, on: (String) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ActionTile("Expense", Icons.Rounded.ShoppingBag, KIND.getValue("Impulse"), Modifier.weight(1f), bg) { on("Expense") }; ActionTile("Income", Icons.Rounded.Payments, YES, Modifier.weight(1f), bg) { on("Income") }; ActionTile("Saving", Icons.Rounded.Savings, Color(0xFF276DF9), Modifier.weight(1f), bg) { on("Saving") } }

@Composable
fun TxSheet(t0: Tx, onClose: () -> Unit) {
    val ctx = LocalCtx.current; var t by remember { mutableStateOf(t0) }; val isNew = ctx.data.txs.none { it.id == t0.id }; var num by remember { mutableStateOf(isNew && t0.amount == 0.0) }; var add by remember { mutableStateOf("") }; var del by remember { mutableStateOf(false) }
    if (t.type == "Adjust" || t.type == "Withdraw") { Sheet(if (t.type == "Adjust") "Balance corrected" else "Out of ${t.pot}", onClose, if (t.type == "Adjust") Icons.Rounded.Balance else Icons.Rounded.Savings) { Txt("${Fmt.sum(t.amount)} lei", T.huge); Txt(if (t.type == "Adjust") "Set by the check-in on ${Fmt.date(t.date)}, so the ${tr(t.pay.lowercase())} balance is right from that day on. It is neither spending nor income." else "Moved back to your ${tr(t.pay.lowercase())} on ${Fmt.date(t.date)}.", T.body, pal.dim); BigButton("Delete", pal.sunk, tone(1).text, icon = Icons.Rounded.Delete) { ctx.undoable("Entry deleted") { ctx.store.deleteTx(t.id) }; onClose() } }; return }
    var guessed by remember { mutableStateOf(false) }; var split by remember { mutableIntStateOf(1) }; var who by remember { mutableStateOf("") }; val share = round(t.amount / split * 100) / 100
    if (num) { NumSheet(when (t.type) { "Expense" -> "How much did you spend?"; "Income" -> "How much came in?"; "Transfer" -> "How much did you move?"; else -> "How much did you save?" }, "lei", t.amount.takeIf { it > 0 }, c = FC.c, on = FC.on, clear = false, onClose = { num = false; if (t.amount == 0.0) onClose() }) { v -> if ((v ?: 0.0) > 0) { t = t.copy(amount = v!!); num = false } }; return }
    Sheet(if (isNew) "New ${t.type.lowercase()}" else "Edit ${t.type.lowercase()}", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) { Txt("${Fmt.sum(t.amount)} lei", T.huge, m = Modifier.weight(1f)); Pill("Change", icon = Icons.Rounded.Edit) { num = true } }
        val roof = remember(num) { Coins.about(50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10000.0).firstOrNull { it >= t.amount * 1.5 } ?: ceil(t.amount * 1.5) }; Slide(t.amount, 0.0, roof, Coins.about(if (roof <= Coins.about(200.0)) 1.0 else if (roof <= Coins.about(1000.0)) 5.0 else 10.0), FC.c, icon = Icons.Rounded.Payments, label = "Amount", say = { Fmt.trim(it) + " lei" }, onLive = { it?.let { x -> if (x > 0) t = t.copy(amount = x) } }) { if (it > 0) t = t.copy(amount = it) }
        if (t.type == "Expense") { val w = ctx.snap.money.workDays(t.amount); val left = ctx.snap.money.safeToSpend; if (ctx.snap.money.known) Row(verticalAlignment = Alignment.CenterVertically) { val lv = if (t.amount <= left) 5 else if (t.amount <= left * 2) 3 else 1; LevelTag(if (t.amount <= left) "Within today\u2019s safe amount" else "${Fmt.n0(t.amount - left)} lei over today\u2019s safe amount", lv, T.small) }; if (w.ok) Txt("Costs ${Fmt.n1(w)} days of income at your current rate.", T.small, pal.dim) }
        Choice(listOf("Expense", "Income", "Saving", "Transfer"), t.type) { t = t.copy(type = it) }
        when (t.type) {
            "Expense" -> { val often = remember(ctx.data.txs.size) { usuals(ctx.data.txs, ctx.today) }; if (isNew && often.isNotEmpty()) { Txt("What you often buy", T.h3); @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { often.forEach { o -> val n = o.note.ifBlank { tr(o.category) }; Row(Modifier.heightIn(min = 44.dp).tap(CircleShape, give = .92f) { t = t.copy(category = o.category, kind = o.kind, note = o.note, pay = o.pay) }.background(pal.sunk).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(iconFor(o.category) ?: Icons.Rounded.ShoppingBag, null, Modifier.size(18.dp), tint = FC.mark); Txt(n, T.h3, m = Modifier.padding(start = 6.dp), max = 1, raw = true) } } } }; Txt("Category", T.h3); EditChoice(ctx.data.categories, listOf(t.category), FC, "New", { add = "cat" }, { l -> ctx.store.edit { it.copy(categories = l) } }, keep = { n -> val u = ctx.data.txs.count { it.category == n }; if (u > 0) "$n is used $u ${if (u == 1) "time" else "times"} in your data, so it can't be removed." else if (!ctx.data.budgets[n].isNullOrEmpty()) "$n has a budget, so it can't be removed." else if (ctx.data.categories.size == 1) "A list needs at least one entry." else null }) { guessed = false; t = t.copy(category = it) }
                Txt("Kind", T.h3); Choice(KIND.keys.toList(), t.kind, KIND[t.kind] ?: FC.c, FC.on) { t = t.copy(kind = if (t.kind == it) "" else it) }
                Rating("Joy", t.joy, FC.c, FC.on, listOf("1: none", "3: some", "5: a lot", "How much joy it brought, 1 to 5"), 5, level = { Level.higher(it.toDouble(), 4.0) }, face = { faceOf(it / 5.0) }) { t = t.copy(joy = it) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Column(Modifier.weight(1f)) { Txt("Worth it?", T.h3); Txt("Best answered a day later", T.small, pal.dim) }; listOf(true to "Yes", false to "No").forEach { (b, s) -> Pill(s, t.worth == b, if (b) YES else NO) { t = t.copy(worth = if (t.worth == b) null else b) } } } }
            "Income" -> { Txt("Source", T.h3); EditChoice(ctx.data.sources, listOf(t.source), FC, "New", { add = "src" }, { l -> ctx.store.edit { it.copy(sources = l) } }, keep = { n -> val u = ctx.data.txs.count { it.source == n }; if (u > 0) "$n is used $u ${if (u == 1) "time" else "times"} in your data, so it can't be removed." else if (ctx.data.sources.size == 1) "A list needs at least one entry." else null }) { t = t.copy(source = it) } }
            "Transfer" -> Txt("Such as cash from an ATM. It moves between your balances and isn't spending.", T.small, pal.dim)
            else -> { Txt("Savings pot", T.h3); if (ctx.data.pots.isEmpty()) Txt("No pots yet. Name one to save towards it.", T.small, pal.dim); Choice(ctx.data.pots.map { it.name } + "New", t.pot, FC.c, FC.on) { if (it == "New") add = "pot" else t = t.copy(pot = it) } }
        }
        Txt(when (t.type) { "Expense" -> "Paid with"; "Transfer" -> "Direction"; else -> "Money in" }, T.h3); Choice(listOf("Card", "Cash"), t.pay, FC.c, FC.on, { if (t.type != "Transfer") it else if (it == "Card") "Card to cash" else "Cash to card" }) { t = t.copy(pay = it) }
        if (isNew && t.type == "Expense" && !LocalPlain.current) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Split with others", T.h3); Txt(if (split == 1) "You paid for everyone? Count only your part" else "Your part is ${Fmt.sum(share)} lei. ${Fmt.sum(t.amount - share)} lei come back to you", T.small, pal.dim) }; RoundBtn(Icons.Rounded.Remove, "Fewer people", pal.sunk, size = 44.dp) { split = max(1, split - 1) }; Txt("$split", T.h2, m = Modifier.padding(horizontal = 12.dp)); RoundBtn(Icons.Rounded.Add, "More people", pal.sunk, size = 44.dp) { split = min(20, split + 1) } }; if (split > 1) Field(who, "Who owes you the rest?") { who = it.take(30).replace("\n", "") } }
        DateBtn("Date", t.date, ctx.today, today = ctx.today, m = Modifier.fillMaxWidth()) { t = t.copy(date = it) }
        Field(t.note, "What was it?") { n -> t = t.copy(note = n.take(120)); if (isNew && t.type == "Expense" && (t.category.isBlank() || guessed) && n.trim().length >= 3) { val g = guessCat(n, ctx.data); if (g != "Other" && g != ctx.data.categories.last()) { t = t.copy(category = g); guessed = true } else if (guessed) { t = t.copy(category = ""); guessed = false } } }
        if (guessed && t.type == "Expense") Txt("Goes under ${tr(t.category)}", T.small, FC.mark)
        val miss = t.type == "Expense" && t.category.isBlank()
        BigButton(if (isNew) "Save ${t.type.lowercase()}" else "Save changes", FC.c, FC.on, enabled = !miss) { val x = when (t.type) { "Expense" -> t.copy(source = "", pot = "", amount = if (split > 1) share else t.amount); "Transfer" -> t.copy(category = "", source = "", pot = "", kind = "", joy = null, worth = null); "Income" -> t.copy(category = "", pot = "", kind = "", joy = null, worth = null); else -> t.copy(category = "", source = "", kind = "", joy = null, worth = null) }; if (split > 1 && t.type == "Expense") { ctx.store.all { a -> a.copy(txs = a.txs + x, owes = a.owes + Owe(who = who.trim().ifEmpty { tr("Friends") }, amount = t.amount - share, date = x.date, pay = x.pay, note = x.note.ifBlank { tr(x.category) })) }; ctx.store.mark("split") } else ctx.store.saveTx(x); ctx.say("Saved"); onClose() }
        if (miss) Txt("Choose a category to save.", T.small, pal.dim)
        if (!isNew) TextButton({ del = true }, Modifier.fillMaxWidth()) { Txt("Delete", T.h3, LEVELS[1]) }
    }
    if (add.isNotEmpty()) TextSheet(when (add) { "cat" -> "New category"; "src" -> "New source"; else -> "New savings pot" }, "Name", { add = "" }) { n -> when (add) { "cat" -> { ctx.store.edit { it.copy(categories = (it.categories + n).distinct()) }; t = t.copy(category = n) }; "src" -> { ctx.store.edit { it.copy(sources = (it.sources + n).distinct()) }; t = t.copy(source = n) }; else -> { ctx.store.edit { a -> if (a.pots.any { it.name == n }) a else a.copy(pots = a.pots + Pot(name = n)) }; t = t.copy(pot = n) } }; add = "" }
    if (del) Ask("Delete this ${t0.type.lowercase()}?", "${Fmt.sum(t0.amount)} lei on ${Fmt.date(t0.date)}. You can undo it for a few seconds.", "Delete", true, { del = false }) { ctx.undoable("Entry deleted") { ctx.store.deleteTx(t0.id) }; onClose() }
}

private fun q0(find: String, type: String) = find.isBlank() && type == "All"
/** Text box with a magnifier and a clear button. */
@Composable fun Search(v: String, hint: String, on: (String) -> Unit) = Row(Modifier.fillMaxWidth().clip(CircleShape).background(pal.card).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Search, null, tint = LocalTint.current ?: pal.go); Box(Modifier.weight(1f).padding(vertical = 14.dp, horizontal = 10.dp)) { if (v.isEmpty()) Txt(hint, T.body, pal.dim, max = 1); androidx.compose.foundation.text.BasicTextField(v, on, Modifier.fillMaxWidth().semantics { contentDescription = tr(hint) }, textStyle = T.body.copy(color = pal.ink), singleLine = true, cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.go)) }; if (v.isNotEmpty()) RoundBtn(Icons.Rounded.Close, "Clear search", Color.Transparent, pal.dim, 40.dp) { on("") } }

fun LazyListScope.moneyTabs(ctx: Ctx, tab: String, find: String = "", setFind: (String) -> Unit = {}, type: String = "All", setType: (String) -> Unit = {}, edit: (Tx) -> Unit) { when (tab) { "Overview" -> overview(ctx, edit); "Money Log" -> moneyLog(ctx, find, setFind, type, setType, edit); "Budgets" -> budgets(ctx); "Subscriptions" -> subsTab(ctx); "Pots" -> pots(ctx); "Net worth" -> worth(ctx); "Laws" -> moneyLaws(ctx); "Charts" -> moneyCharts(ctx) } }

/** A number with its level and how far along it is. */
@Composable private fun QuadTile(q: Quad, m: Modifier) { val t = tone(q.level); Panel(m, if (q.level > 0) t.soft else pal.card, if (q.level > 0) t.text else pal.ink, 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { iconFor(q.label)?.let { Icon(it, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }; Txt(q.label, T.small, m = Modifier.weight(1f), max = 1); markIcon(levelMark(q.level))?.let { Icon(it, LEVEL_NAMES[q.level], Modifier.size(16.dp)) } }; Roll(q.value, T.h2); Spacer(Modifier.height(6.dp)); Bar(q.share, if (q.level > 0) t.fill else FC.c, h = 8.dp, bg = if (q.level > 0) t.text.copy(alpha = .16f) else pal.line) } }

/** What is left to spend, four numbers and the calendar. The rest is under Budgets. */
private fun LazyListScope.overview(ctx: Ctx, edit: (Tx) -> Unit) {
    val m = ctx.snap.money; val n = m.now; val goalS = ctx.data.goal(G.SAVINGS, ctx.today) ?: .2; val tb = m.totalBudget
    item { var why by remember { mutableStateOf(false) }; if (why) SafeSheet(ctx) { why = false }; Panel(color = FC.c, on = FC.on, onClick = { why = true }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.VerifiedUser, null); Txt("Safe to spend today", T.h3, m = Modifier.padding(start = 8.dp).weight(1f)); Txt("Why?", T.small) }; if (m.known) Count(m.safeToSpend, T.giant, fmt = { Fmt.n0(it) + " lei" }) else Txt("–", T.giant); Txt(if (!m.known) "Set a budget or your balance, and this becomes a real number." else "${m.daysLeft + 1} days left this month. Usual day: ${Fmt.n0(m.usualDaily)} lei." + if (m.billsLeft > 0) " ${Fmt.n0(m.billsLeft)} lei are kept for bills." else "", T.small) } }
    if (!ctx.store.demo && ctx.data.checkinDue(ctx.today)) item { CheckinCard(ctx) } else if (!m.walletSet) item { Panel(pad = 14.dp, onClick = { ctx.nav.go(Page.Sub("Money check-in")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.AccountBalanceWallet, FC.mark); Txt("Type your balances once so this number is right.", T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp)); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } } }
    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BigButton("Add a purchase", FC.c, FC.on, Modifier.weight(1f), Icons.Rounded.Add) { ctx.quick("Expense") }; BigButton("Can I afford it?", pal.card, pal.ink, Modifier.weight(1f), Icons.Rounded.QuestionAnswer) { ctx.quick("Afford") } } }
    item { CaughtCard(ctx) }
    item { ComingCard(ctx) }
    item { Duo(listOf(Quad("Spent this month", Fmt.n0(n.spent) + " lei", if (tb.ok) n.spent / tb else NA, if (tb.ok) Level.lower(n.spent, tb * m.dom / m.dim) else 0), Quad("Budget left", if (tb.ok) Fmt.n0(tb - n.spent) + " lei" else "No budget", if (tb.ok) 1 - n.spent / tb else NA, if (tb.ok) (if (n.spent > tb) 1 else if (m.monthEnd > tb) 2 else 5) else 0),
        Quad("Savings rate", if (n.savingsRate.ok) Fmt.pct(n.savingsRate) else "No income yet", n.savingsRate / goalS, Level.higher(n.savingsRate, goalS)), Quad("Net worth", Fmt.n0(m.net) + " lei", m.inPots / m.net, if (m.net > 0) 5 else 1))) { q, mod -> QuadTile(q, mod) } }
    item { SpendCalendar(ctx) }
    item { BriefCard(ctx.snap.say.of(Cat.FIN), title = "In short") }
}

@Composable private fun SpendCalendar(ctx: Ctx) { val e = ctx.e; val m = ctx.snap.money; var back by remember { mutableIntStateOf(0) }; val d0 = ctx.today.date().withDayOfMonth(1).minusMonths(back.toLong()); val b = e.totalBudget(d0.ep()) / d0.lengthOfMonth()
    Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { RoundBtn(Icons.Rounded.ChevronLeft, "Month before", pal.sunk, size = 44.dp) { back++ }; Txt("Spending, ${Fmt.month(d0.ep())}", T.h3, m = Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center); RoundBtn(Icons.Rounded.ChevronRight, "Month after", pal.sunk, size = 44.dp) { back = max(0, back - 1) } }
        Row(Modifier.padding(vertical = 6.dp)) { Fmt.WD.forEach { Txt(it, T.tiny, pal.dim, Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center) } }
        val off = d0.dayOfWeek.value - 1; val n = d0.lengthOfMonth(); for (w in 0 until (off + n + 6) / 7) Row(Modifier.padding(bottom = 4.dp)) { for (k in 0..6) { val x = w * 7 + k - off + 1; if (x !in 1..n) { Spacer(Modifier.weight(1f)); continue }; val d = d0.ep() + x - 1; val i = e.idx(d); val v = if (i in 0 until e.n) e[S.SPENT][i] else NA
            val lv = if (!v.ok) 0 else if (v == 0.0) 6 else if (b <= 0) 5 else if (v <= b) 5 else if (v <= 1.5 * b) 3 else if (v <= 2.5 * b) 2 else 1
            Column(Modifier.weight(1f).padding(horizontal = 2.dp).height(50.dp).tap(R16, d <= ctx.today, .86f) { ctx.nav.go(Page.Log(d)) }.background(if (lv == 0) pal.sunk else tone(lv).soft).semantics(true) { spoken = if (!v.ok) "${Fmt.wdm(d)}, not logged" else if (v == 0.0) "${Fmt.wdm(d)}, no spend" else "${Fmt.wdm(d)}, ${Fmt.n0(v)} lei" }, Arrangement.Center, Alignment.CenterHorizontally) { val f = if (lv == 0) pal.dim else tone(lv).text; Txt("$x", T.tiny, f); if (v.ok) Txt(Fmt.n0(v), T.small, f, max = 1) } } }
        Legend(listOf("No spend" to LEVELS[6], "Within daily budget" to LEVELS[5], "Up to 1.5x" to LEVELS[3], "Up to 2.5x" to LEVELS[2], "More" to LEVELS[1])) } }

private fun LazyListScope.moneyLog(ctx: Ctx, find: String, setFind: (String) -> Unit, type: String, setType: (String) -> Unit, edit: (Tx) -> Unit) {
    item { MoneyAdd { edit(Tx(date = ctx.today, type = it)) } }
    item { Row(Modifier.fillMaxWidth().tap(R28, give = .98f) { ctx.nav.go(Page.Sub("Bank statement")) }.background(pal.card).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.FileOpen, null, tint = FC.mark); Txt("Connect my bank", T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp)); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } }
    item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Search(find, "Search notes, categories, amounts") { setFind(it) }; Tabs(listOf("All", "Expense", "Income", "Saving", "Impulse", "Not worth it"), type, FC.c) { setType(it) } } }
    val open = ctx.data.txs.filter { it.type == "Expense" && it.worth == null && it.date in ctx.today - 14..ctx.today - 1 }
    if (open.isNotEmpty() && q0(find, type)) { item { Head("Was it worth it?", "Bought more than a day ago") }; items(open.takeLast(5), key = { "w" + it.id }) { t -> Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Column(Modifier.weight(1f)) { Txt(t.note.ifBlank { t.category }, T.h3, max = 1); Txt("${Fmt.sum(t.amount)} lei, ${Fmt.wdm(t.date)}", T.small, pal.dim) }; Pill("Yes", true, YES) { ctx.store.saveTx(t.copy(worth = true)) }; Pill("No", true, NO) { ctx.store.saveTx(t.copy(worth = false)) } } } } }
    val q = bare(find.trim()); val all = ctx.data.txs.filter { t -> (when (type) { "All" -> true; "Impulse" -> t.kind == "Impulse"; "Not worth it" -> t.worth == false; else -> t.type == type }) && (q.isEmpty() || listOf(t.note, t.category, t.source, t.pot, t.kind, t.pay, Fmt.sum(t.amount)).any { q in bare(it) }) }.sortedByDescending { it.date }; if (all.isEmpty()) item { Empty(if (ctx.data.txs.isEmpty()) "No purchases, income or savings yet. Start with the buttons above." else "Nothing matches. Try another word or filter.") }
    all.groupBy { it.date.date().withDayOfMonth(1).ep() }.forEach { (mo, l) -> item(key = "m$mo") { Head(Fmt.month(mo), "${Fmt.n0(l.filter { it.type == "Expense" }.sumOf { it.amount })} lei spent, ${Fmt.n0(l.filter { it.type == "Income" }.sumOf { it.amount })} in") }; items(l, key = { it.id }) { t -> TxRow(t, true, pal.card) { edit(t) } } }
}

private fun LazyListScope.budgets(ctx: Ctx) {
    val m = ctx.snap.money; val gone = m.dom.toDouble() / m.dim
    item { PlanCard(ctx) }
    item { val n = m.now; val tb = m.totalBudget; Panel { Txt("This month", T.h2); Txt(m.sentence, T.small, pal.dim, Modifier.padding(bottom = 4.dp)); if (tb.ok) KV("Total budget", Fmt.n0(tb) + " lei"); KV("Month-end forecast", Fmt.n0(m.monthEnd) + " lei", "${Fmt.n0(m.monthLo)} to ${Fmt.n0(m.monthHi)} lei in 8 of 10 months like this one", if (tb.ok) Level.lower(m.monthEnd, tb) else 0)
        KV("Income", Fmt.n0(n.income) + " lei", if (n.dailyRate.ok) "${Fmt.n0(n.dailyRate)} lei a day" else null, if (n.income > 0) 5 else 0, ""); KV("Saved", Fmt.n0(n.saved) + " lei", level = if (n.saved > 0) 6 else 0, mark = ""); if (n.workDays.ok) KV("This month cost", Fmt.n1(n.workDays) + " days of income")
        val gi = ctx.data.goal(G.IMPULSE, ctx.today) ?: .1; val ns = max(1.0, (ctx.data.goal(G.NOSPEND, ctx.today) ?: 2.0) * m.dim / 7); KV("Impulse share", Fmt.pct(n.impulseShare), "Goal: at most ${Fmt.pct(gi)}", Level.lower(n.impulseShare, gi)); KV("No-spend days", "${n.noSpend}", "Goal: ${Fmt.n0(ns)} this month", Level.higher(n.noSpend.toDouble(), max(1.0, ns * m.dom / m.dim))) } }
    item { Head("Budget by category", "The dark tick shows how much of the month is gone: ${Fmt.pct(gone)}") }
    val (set, none) = m.budgets.partition { it.budget.ok }; items(set.sortedBy { healthLevel(m.health(it)) }, key = { it.cat }) { BudgetCard(ctx, it) }; items(none.filter { it.spent > 0 || set.isEmpty() }, key = { it.cat }) { BudgetCard(ctx, it) }
    if (set.isNotEmpty() && none.any { it.spent <= 0 }) item { BigButton("More categories", pal.card, pal.ink, icon = Icons.Rounded.Add) { ctx.nav.go(Page.Sub("Plan the month")) } }
    item { ShopsBlock(ctx) }
    item { Head("Records") }; item { Duo(m.records) { r, mod -> Stat(r.label, r.value, mod, r.detail) } }
    item { Head("Month by month") }
    items(m.months.reversed(), key = { "mm" + it.start }) { r -> Panel(pad = 16.dp) { Row { Txt(Fmt.month(r.start), T.h3, m = Modifier.weight(1f)); LevelTag("${Fmt.n0(r.spent)} lei", if (r.budget.ok) Level.lower(r.spent, r.budget) else 0) }; Txt(listOfNotNull("Income ${Fmt.n0(r.income)}", "saved ${Fmt.n0(r.saved)}", if (r.savingsRate.ok) "savings rate ${Fmt.pct(r.savingsRate)}" else null, if (r.impulseShare.ok) "impulse ${Fmt.pct(r.impulseShare)}" else null, "${r.noSpend} no-spend days", if (r.budget.ok) "budget ${Fmt.n0(r.budget)}" else null, if (r.workDays.ok) "${Fmt.n1(r.workDays)} days of income" else null).joinToString(", "), T.small, pal.dim) } }
    item { MetricScores(ctx, Cat.FIN) }
}

private fun LazyListScope.pots(ctx: Ctx) {
    val m = ctx.snap.money
    item { PotEditor(ctx) }
    items(m.pots, key = { it.pot.id }) { p -> var o by remember { mutableStateOf(false) }; Panel(onClick = { o = true }) { Row { Txt(p.pot.name, T.h2, m = Modifier.weight(1f)); Txt("${Fmt.n0(p.saved)}${p.pot.target?.let { " / " + Fmt.n0(it) } ?: ""} lei", T.h3) }; Spacer(Modifier.height(8.dp)); if (p.pot.target != null) Bar(p.saved / p.pot.target, FC.c, h = 14.dp)
        if (p.eta != null) { Spacer(Modifier.height(8.dp)); EtaBody(ctx, p.eta, false) }; if (p.perMonth > 0) Txt("${Fmt.n0(p.perMonth)} lei a month lately", T.small, pal.dim, Modifier.padding(top = 4.dp)) }
        if (o) PotSheet(ctx, p.pot, p.saved) { o = false } }
    if (!ctx.store.lite) item { SpareCard(ctx) }
    item { WishBlock(ctx) }
}
@Composable private fun PotEditor(ctx: Ctx) { var o by remember { mutableStateOf(false) }; Row(verticalAlignment = Alignment.CenterVertically) { Txt("Savings pots", T.h2, m = Modifier.weight(1f)); Pill("New pot", true, FC.c, FC.on, Icons.Rounded.Add) { o = true } }; if (o) PotSheet(ctx, Pot(name = "")) { o = false }; if (ctx.data.pots.isEmpty()) Empty("Name something you save for. Add money to it from the Money Log with Saving.") }
@Composable private fun PotSheet(ctx: Ctx, p0: Pot, saved: Double = 0.0, close: () -> Unit) { var p by remember { mutableStateOf(p0) }; var n by remember { mutableStateOf(false) }; var del by remember { mutableStateOf(false) }; var out by remember { mutableStateOf(false) }; val new = ctx.data.pots.none { it.id == p0.id }
    if (out) { NumSheet("Take out of ${p0.name}", "lei", saved, c = FC.c, on = FC.on, max = saved, clear = false, ok = "Take out", onClose = { out = false }) { v -> if ((v ?: 0.0) > 0) { ctx.undoable("${Fmt.sum(v!!)} lei are back on your card") { ctx.store.saveTx(Tx(date = ctx.today, type = "Withdraw", amount = v, pot = p0.name)) }; close() } }; return }
    Sheet(if (new) "New pot" else p0.name, close) { Field(p.name, "Name") { p = p.copy(name = it.take(40)) }; Tile("Target", p.target?.let { Fmt.n0(it) + " lei" } ?: "Not set", Modifier.fillMaxWidth()) { n = true }; DateBtn("Target date", p.by, minDay = ctx.today, today = ctx.today, m = Modifier.fillMaxWidth()) { p = p.copy(by = it) }
        val dup = ctx.data.pots.any { it.id != p0.id && it.name == p.name.trim() }; if (dup) Txt("Another pot already has this name.", T.small, LEVELS[1])
        BigButton("Save pot", FC.c, FC.on, enabled = p.name.isNotBlank() && !dup) { val q = p.copy(name = p.name.trim()); if (!new && q.name != p0.name) ctx.data.txs.filter { it.pot == p0.name }.forEach { ctx.store.saveTx(it.copy(pot = q.name)) }; ctx.store.edit { a -> a.copy(pots = if (new) a.pots + q else a.pots.map { if (it.id == q.id) q else it }) }; close() }; if (!new && saved >= 1) BigButton("Take money out", pal.sunk, pal.ink, icon = Icons.Rounded.Output) { out = true }; if (!new) TextButton({ del = true }, Modifier.fillMaxWidth()) { Txt("Delete pot", T.h3, LEVELS[1]) } }
    if (n) NumSheet("Target", "lei", p.target, c = FC.c, on = FC.on, onClose = { n = false }) { p = p.copy(target = it); n = false }; if (del) Ask("Delete ${p0.name}?", "The savings you logged stay in the Money Log.", "Delete", true, { del = false }) { ctx.store.edit { a -> a.copy(pots = a.pots.filter { it.id != p0.id }) }; close() } }

private fun LazyListScope.worth(ctx: Ctx) {
    val m = ctx.snap.money
    item { Panel(color = FC.c, on = FC.on) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AccountBalance, null); Txt("Net worth", T.h3, m = Modifier.padding(start = 8.dp)) }; Count(m.net, T.giant, fmt = { Fmt.n0(it) + " lei" }); Txt("Cash ${Fmt.n0(m.cash)}, card ${Fmt.n0(m.card)}, savings pots ${Fmt.n0(m.inPots)}" + (if (m.owedToMe > 0) ", owed to you ${Fmt.n0(m.owedToMe)}" else "") + (if (m.iOwe > 0) ", you owe ${Fmt.n0(m.iOwe)}" else ""), T.small) } }
    item { BigButton(if (m.walletSet) "Check my balances" else "Type my balances", FC.c, FC.on, icon = Icons.Rounded.FactCheck) { ctx.nav.go(Page.Sub("Money check-in")) } }
    item { OweBlock(ctx) }
    item { Panel { Txt("Starting balances", T.h2); Txt("What you had when you began logging money.", T.small, pal.dim); Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf("startCash" to "Cash", "startCard" to "Card").forEach { (k, l) -> var o by remember { mutableStateOf(false) }; Tile(l, Fmt.n0(ctx.data.num(k)) + " lei", Modifier.weight(1f)) { o = true }; if (o) NumSheet("$l at the start", "lei", ctx.data.num(k), c = FC.c, on = FC.on, onClose = { o = false }) { ctx.store.setNum(k, it ?: 0.0); o = false } } }; Spacer(Modifier.height(10.dp)); DateBtn("Balances as of", ctx.data.balanceDate, today = ctx.today, m = Modifier.fillMaxWidth()) { d -> ctx.store.edit { it.copy(balanceDate = d) } } } }
    item { SnapBlock(ctx) }
    item { val r = m.netRows; Plot("Net worth on the 1st: real against calculated", r.map { Fmt.MON[it.month.date().monthValue - 1] }, listOf(Ser("Real", r.map { it.real }, FC.mark), Ser("Calculated", r.map { it.calc }, pal.dim)), fmt = { Fmt.n0(it) + " lei" }) }
}
@Composable private fun SnapBlock(ctx: Ctx) { var ed by remember { mutableStateOf<Snapshot?>(null) }; if (ctx.data.snaps.isEmpty()) return; Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Real balances", T.h2); Txt("From your check-ins on the 1st, next to what the app expected.", T.small, pal.dim) } }
    ctx.snap.money.netRows.reversed().forEach { r -> Panel(pad = 16.dp, onClick = { ed = ctx.data.snaps.first { it.month == r.month } }) { KV(Fmt.month(r.month), Fmt.n0(r.real) + " lei", if (r.calc.ok) "Calculated ${Fmt.n0(r.calc)}, untracked ${Fmt.n0(r.untracked)} lei" else "Before your starting balances") } }
    ed?.let { s0 -> var s by remember(s0.month) { mutableStateOf(s0) }; var f by remember { mutableStateOf("") }; Sheet("Balances, ${Fmt.month(s.month)}", { ed = null }) { Duo(listOf("Cash" to s.cash, "Card" to s.card, "Savings" to s.savings, "Other" to s.other)) { (l, v), m -> Tile(l, v?.let { Fmt.n0(it) + " lei" } ?: "–", m) { f = l } }; BigButton("Save balances", FC.c, FC.on) { ctx.store.edit { a -> a.copy(snaps = a.snaps.filter { it.month != s.month } + listOfNotNull(s.takeIf { it.total != null })) }; ed = null } }
        if (f.isNotEmpty()) NumSheet(f, "lei", when (f) { "Cash" -> s.cash; "Card" -> s.card; "Savings" -> s.savings; else -> s.other }, c = FC.c, on = FC.on, onClose = { f = "" }) { v -> s = when (f) { "Cash" -> s.copy(cash = v); "Card" -> s.copy(card = v); "Savings" -> s.copy(savings = v); else -> s.copy(other = v) }; f = "" } } } }

private fun LazyListScope.moneyLaws(ctx: Ctx) {
    val m = ctx.snap.money
    item { Head("What moves your spending", "Average spending on days with a condition against all other days") }
    if (m.laws.isEmpty()) item { Empty("No money law has passed the test yet. Spending jumps around, so this can take a few months.") } else items(m.laws) { LawCard(it, FC.mark) }
    item { Head("Impulse radar", "Impulse spending per logged day") }; item { Panel { Txt(m.radarText, T.h3) } }
    item { HBars("On those days (tick: other days)", m.radar.filter { it.on.ok }.map { Triple("${it.name} (${it.days})", it.on, KIND.getValue("Impulse")) }, marks = m.radar.filter { it.on.ok }.map { it.off }, fmt = { Fmt.n1(it) + " lei" }) }
    item { Head("Purchase laws", "What you buy and how it feels") }; items(m.purchaseLaws) { LawCard(it, FC.mark) }
    item { Head("Joy and regret by category") }; items(m.byCategory, key = { "c" + it.cat }) { c -> Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(iconFor(c.cat) ?: Icons.Rounded.ShoppingBag); Txt(c.cat, T.h3, m = Modifier.weight(1f).padding(start = 10.dp)); if (c.joy.ok) { Icon(faceOf(c.joy / 5), "average joy", Modifier.size(24.dp), tint = tone(Level.higher(c.joy, 4.0)).text); Spacer(Modifier.width(6.dp)) }; if (c.regret.ok) { LevelTag(Fmt.pct(c.regret), if (c.regret <= .1) 5 else if (c.regret <= .25) 3 else 1, T.small, ""); Spacer(Modifier.width(6.dp)) }; Txt("${Fmt.n0(c.total)} lei", T.h3) }; Txt("${c.count} ${if (c.count == 1) "purchase" else "purchases"}, average ${Fmt.n0(c.avg)} lei. Joy ${Fmt.n1(c.joy)}, ${Fmt.n1(c.joyPer100)} per 100 lei. Not worth it: ${Fmt.pct(c.regret)}.", T.small, pal.dim) } }
    item { Head("Best value purchases", "Joy per 100 lei") }; items(m.bestValue, key = { "b" + it.id }) { t -> Panel(pad = 16.dp) { KV(t.note.ifBlank { t.category }, Fmt.n1(t.joy!! / t.amount * Coins.about(100.0)), "${Fmt.sum(t.amount)} lei, joy ${t.joy}, ${Fmt.date(t.date)}") } }
    item { Note("Money laws describe your own data and are not proof of cause. A difference can come from something both sides share, such as exam weeks or paydays.") }
}

private fun LazyListScope.moneyCharts(ctx: Ctx) {
    val m = ctx.snap.money; val e = ctx.e; val d = ctx.data; val ms = m.months.takeLast(12); val ml = ms.map { Fmt.MON[it.start.date().monthValue - 1] }; val lei: (Double) -> String = { Fmt.n0(it) + " lei" }; val pc: (Double) -> String = { Fmt.pct(it) }; val full = ms.map { Fmt.month(it.start) }
    val dl = (1..m.dim).map { "$it" }; fun g(k: String, at: Int) = d.goal(k, at) ?: NA
    val daily = (1..m.dim).map { k -> if (k > m.dom) NA else m.exp.filter { it.date == m.mStart + k - 1 }.sumOf { it.amount } }; val db = m.totalBudget / m.dim
    fun ch(f: @Composable () -> Unit) = item { f() }
    item { Head("This month") }
    ch { Plot("Daily spending against the daily budget", dl, listOf(Ser("Spent", daily, FC.mark), Ser("Daily budget", List(m.dim) { db }, pal.ink, "line")), fmt = lei, level = if (db.ok) ({ v, _ -> Level.lower(v, db) }) else null) }
    ch { var a = 0.0; val cum = daily.map { if (it.isNaN()) NA else { a += it; a } }; Plot("The month so far against the budget pace", dl, listOf(Ser("Spent so far", cum, FC.mark), Ser("Budget pace", List(m.dim) { m.totalBudget * (it + 1) / m.dim }, pal.ink, "line"), Ser("Forecast", List(m.dim) { if (it + 1 >= m.dom) m.now.spent + m.usualDaily * (it + 1 - m.dom) else NA }, LEVELS[2], "line")), fmt = lei) }
    ch { val b = m.budgets.filter { it.budget.ok && it.budget > 0 }; HBars("Share of each budget used", b.map { Triple(it.cat, it.used, if (it.used > 1) LEVELS[1] else FC.c) }, fmt = pc, marks = b.map { m.dom.toDouble() / m.dim }, markName = "share of the month gone") }
    ch { Parts("Needs, planned wants and impulse buys", listOf(Triple("Need", m.now.need, KIND.getValue("Need")), Triple("Planned want", m.now.want, KIND.getValue("Planned want")), Triple("Impulse", m.now.impulse, KIND.getValue("Impulse"))), lei, "This month") }
    ch { Parts("Cash and card", listOf(Triple("Card", m.now.card, KIND.getValue("Need")), Triple("Cash", m.now.cash, FC.c)), lei, "This month") }
    ch { Parts("Spending by category", foldCats(m.now.cats), lei, "This month") }
    item { Head("Month by month") }
    ch { Plot("Income, spending and saving", ml, listOf(Ser("Income", ms.map { it.income }, KIND.getValue("Planned want")), Ser("Spent", ms.map { it.spent }, KIND.getValue("Impulse")), Ser("Saved", ms.map { it.saved }, KIND.getValue("Need"))), fmt = lei, full = full) }
    ch { Plot("Savings rate against the goal", ml, listOf(Ser("Savings rate", ms.map { it.savingsRate }, FC.mark), Ser("Goal", ms.map { g(G.SAVINGS, it.start) }, pal.ink, "line")), fmt = pc, full = full, level = { v, i -> Level.higher(v, g(G.SAVINGS, ms[i].start)) }) }
    ch { val s6 = ms.takeLast(6); val top = m.byCategory.map { it.cat }; val shown = d.categories.filter { it in top }.sortedBy { top.indexOf(it) }.take(7).sortedBy { d.categories.indexOf(it) }; Plot("Spending by category, last 6 months", s6.map { Fmt.MON[it.start.date().monthValue - 1] }, shown.mapIndexed { k, c -> Ser(c, s6.map { it.cats[c] ?: 0.0 }, CATC[k], "stack") } + Ser("Other", s6.map { r -> r.cats.filterKeys { it !in shown }.values.sum() }, OTHER, "stack"), fmt = lei, h = 210.dp) }
    ch { Plot("Impulse share against the limit", ml, listOf(Ser("Impulse share", ms.map { it.impulseShare }, KIND.getValue("Impulse")), Ser("Limit", ms.map { g(G.IMPULSE, it.start) }, pal.ink, "line")), fmt = pc, full = full, level = { v, i -> Level.lower(v, g(G.IMPULSE, ms[i].start)) }) }
    ch { Plot("Cash and card spending", ml, listOf(Ser("Card", ms.map { it.card }, KIND.getValue("Need"), "stack"), Ser("Cash", ms.map { it.cash }, FC.c, "stack")), fmt = lei, full = full) }
    ch { Plot("No-spend days against the goal", ml, listOf(Ser("No-spend days", ms.map { it.noSpend.toDouble() }, FC.mark), Ser("Goal", ms.map { g(G.NOSPEND, it.start) * it.start.date().lengthOfMonth() / 7 }, pal.ink, "line")), fmt = { Fmt.trim(it) }, full = full) }
    ch { Plot("What each month cost in days of income", ml, listOf(Ser("Days", ms.map { it.workDays }, FC.mark)), fmt = { Fmt.n1(it) + " days" }, full = full) }
    ch { Plot("Cash and card at the end of each month", ml, listOf(Ser("Card", ms.map { max(0.0, it.cardEnd) }, KIND.getValue("Need"), "stack"), Ser("Cash", ms.map { max(0.0, it.cashEnd) }, FC.c, "stack")), fmt = lei, full = full) }
    ch { Plot("Needs, planned wants and impulse buys", ml, listOf(Ser("Need", ms.map { it.need }, KIND.getValue("Need"), "stack"), Ser("Planned want", ms.map { it.want }, KIND.getValue("Planned want"), "stack"), Ser("Impulse", ms.map { it.impulse }, KIND.getValue("Impulse"), "stack")), fmt = lei, full = full) }
    ch { Plot("Finance score by month", ml, listOf(Ser("Score", ms.map { it.finScore }, FC.mark), Ser("Target", ms.map { e.target(FC) }, pal.ink, "line")), 100.0, fmt = { Fmt.n0(it) }, full = full, level = { v, _ -> Level.score(v, e.target(FC)) }) }
    ch { Plot("Income minus spending", ml, listOf(Ser("Left over", ms.map { it.income - it.spent }, FC.mark)), fmt = lei, colorAt = { if (ms[it].income >= ms[it].spent) LEVELS[5] else LEVELS[1] }, full = full) }
    ch { Plot("Average purchase size", ml, listOf(Ser("Average", ms.map { if (it.count > 0) it.spent / it.count else NA }, FC.mark)), fmt = lei, full = full) }
    ch { Plot("Spending against budget", ml, listOf(Ser("Spent", ms.map { it.spent }, FC.mark), Ser("Budget", ms.map { it.budget }, pal.dim)), fmt = lei, full = full) }
    item { Head("Patterns", "Average per logged day, event days left out") }
    fun pat(t: String, g: List<Triple<String, Double, Double>>) = item { Plot(t, g.map { it.first }, listOf(Ser("All spending", g.map { it.second }, FC.mark), Ser("Impulse", g.map { it.third }, KIND.getValue("Impulse"))), fmt = lei) }
    pat("By weekday", m.groups(Fmt.WD) { e.wd[it] - 1 }); pat("By part of the month", m.groups(listOf("1-7", "8-14", "15-21", "22-31")) { min(3, (e.date(it).date().dayOfMonth - 1) / 7) })
    pat("By days since income arrived", m.groups(listOf("0-6", "7-13", "14-20", "21+")) { i -> e.sinceIncome[i].orNull()?.let { min(3, (it / 7).toInt()) } }); pat("By mood", m.groups(listOf("1-4", "5-6", "7-8", "9-10"), m.bins(S.MOOD, doubleArrayOf(5.0, 7.0, 9.0))))
    pat("By the night's sleep", m.groups(listOf("<6 h", "6-7", "7-8", "8 h+"), m.bins(S.SLEEP, doubleArrayOf(6.0, 7.0, 8.0)))); pat("By screen time", m.groups(listOf("<3 h", "3-5", "5-7", "7 h+"), m.bins(S.SCREEN, doubleArrayOf(3.0, 5.0, 7.0))))
    ch { val cut = Coins.about(20.0, 50.0, 100.0, 200.0, 500.0); val nm = listOf("<${Fmt.n0(cut[0])}") + cut.zipWithNext { a, b -> "${Fmt.n0(a)}-${Fmt.n0(b - 1)}" } + "${Fmt.n0(cut.last())}+"; Plot("How big your purchases are", nm, listOf(Ser("Purchases", nm.indices.map { k -> m.exp.count { t -> cut.count { t.amount >= it } == k }.toDouble() }, FC.mark)), fmt = { Fmt.n0(it) + " purchases" }) }
    ch { Plot("Joy ratings of your purchases", (1..5).map { "$it" }, listOf(Ser("Purchases", (1..5).map { k -> m.exp.count { it.joy == k }.toDouble() }, FC.mark)), fmt = { Fmt.n0(it) + " purchases" }) }
    item { Head("What you buy") }
    ch { HBars("Top 10 categories, all time", m.byCategory.take(10).map { Triple(it.cat, it.total, FC.c) }, fmt = lei) }
    ch { val s = m.inc.groupBy { it.source.ifBlank { "Other" } }.mapValues { it.value.sumOf { t -> t.amount } }; Parts("Income by source, all time", s.entries.sortedByDescending { it.value }.take(7).mapIndexed { k, x -> Triple(x.key, x.value, CATC[max(0, d.sources.indexOf(x.key)) % 7].let { c -> if (k < 7) c else OTHER }) }, lei) }
    ch { HBars("Most joy for the money", m.byCategory.filter { it.joyPer100.ok }.sortedByDescending { it.joyPer100 }.take(8).map { Triple(it.cat, it.joyPer100, FC.c) }, fmt = { Fmt.n1(it) }, sub = "Joy per 100 lei") }
    ch { HBars("Regret rate by category", m.byCategory.filter { it.regret.ok }.sortedByDescending { it.regret }.take(8).map { Triple(it.cat, it.regret, KIND.getValue("Impulse")) }, 1.0, pc, sub = "Share answered not worth it") }
    ch { HBars("Average joy by kind", m.byKind.map { Triple(it.first, it.second, KIND.getValue(it.first)) }, 5.0, { Fmt.n1(it) }) }; ch { HBars("Regret rate by kind", m.byKind.map { Triple(it.first, it.third, KIND.getValue(it.first)) }, 1.0, pc) }
    ch { HBars("Savings pots", m.pots.map { Triple("${it.pot.name}: ${Fmt.n0(it.left)} lei to go", if (it.pot.target != null) it.saved / it.pot.target else NA, FC.c) }, 1.0, pc) }
    ch { HBars("Subscriptions, cost per month", m.subs.filter { it.perMonth > 0 }.map { Triple(it.sub.name, it.perMonth, FC.c) }, fmt = lei) }
    item { Head("Day by day") }
    ch { val sp = e.last(e[S.SPENT], 60); Plot("Daily spending, last 60 days", labels(e, 60), listOf(Ser("Spent", sp, FC.mark), Ser("7-day average", (max(0, e.ti - 59)..e.ti).map { i -> avg((max(0, i - 6)..i).map { e[S.SPENT][it] }) }, pal.ink, "line")), fmt = lei, full = labelsFull(e, 60)) }
    ch { val im = e.last(e[S.IMPULSE], 30); val a = avg(im); Plot("Impulse spending, last 30 days", labels(e, 30), listOf(Ser("Impulse", im, KIND.getValue("Impulse")), Ser("30-day average", im.map { a }, pal.ink, "line")), fmt = lei, full = labelsFull(e, 30)) }
    ch { Plot("Finance score, last 30 days", labels(e, 30), listOf(Ser("Score", e.last(e[S.FIN], 30), FC.mark), Ser("Target", List(min(30, e.n)) { e.target(FC) }, pal.ink, "line")), 100.0, fmt = { Fmt.n0(it) }, full = labelsFull(e, 30), level = { v, _ -> Level.score(v, e.target(FC)) }) }
    ch { val w = (11 downTo 0).map { ctx.today - Fmt.wd(ctx.today) + 1 - 7 * it }.filter { it + 6 >= e.first }; Plot("No-spend days per week", w.map { "${it.date().dayOfMonth}/${it.date().monthValue}" }, listOf(Ser("No-spend days", w.map { s -> (s..s + 6).count { k -> e.idx(k).let { it in 0 until e.n && e.nospend[it] == 1.0 } }.toDouble() }, FC.mark), Ser("Goal", w.map { g(G.NOSPEND, it) }, pal.ink, "line")), 7.0, fmt = { Fmt.trim(it) }) }
}
private fun foldCats(m: Map<String, Double>): List<Triple<String, Double, Color>> { val s = m.entries.sortedByDescending { it.value }; return s.take(7).mapIndexed { i, x -> Triple(x.key.ifBlank { "Uncategorised" }, x.value, CATC[i]) } + listOf(Triple("Other categories", s.drop(7).sumOf { it.value }, OTHER)) }

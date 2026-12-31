@file:OptIn(ExperimentalLayoutApi::class)
package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

private val F = Cat.FIN
/** Names people type most. Only names: the price is different for everyone. */
private val KNOWN = mapOf("" to listOf("Spotify", "Netflix", "YouTube Premium", "HBO Max", "Disney+", "Apple Music", "iCloud", "Google One", "PlayStation Plus", "Xbox Game Pass", "ChatGPT", "Claude", "Duolingo", "Gym"), "Bill" to listOf("Rent", "Phone plan", "Internet", "Electricity", "Gas", "Water bill", "Transport pass", "Insurance", "Loan"), "Income" to listOf("Allowance", "Salary", "Scholarship", "Side job"))
private val TYPES = listOf("" to "Subscription", "Bill" to "Bill", "Income" to "Income")
private val EVERY = listOf("Weekly", "Monthly", "Every 3 months", "Yearly")
private fun subColor(s: Sub) = if (MONO) Cat.FIN.c else if (s.income) LEVELS[5] else if (s.type == "Bill") Color(0xFF276DF9) else Color(0xFF8B4DF0)
private fun subIcon(s: Sub) = if (s.income) Icons.Rounded.Payments else iconFor(s.name).takeIf { it != Icons.Rounded.AccountBalanceWallet } ?: if (s.type == "Bill") Icons.AutoMirrored.Rounded.ReceiptLong else Icons.Rounded.Autorenew
private fun perWord(e: String) = when (e) { "Weekly" -> "a week"; "Every 3 months" -> "every 3 months"; "Yearly" -> "a year"; else -> "a month" }

/** How many days until something, in a few words. */
fun daysTo(n: Int) = when { n <= 0 -> "today"; n == 1 -> "tomorrow"; else -> "in $n days" }

@Composable private fun SubLine(ctx: Ctx, r: SubRow, open: (Sub) -> Unit) { val s = r.sub; val p = ctx.snap.plan; val n = r.next?.let { it - ctx.today }; val up = p.rise(s); val off = !s.active
    Row(Modifier.fillMaxWidth().tap(R20, give = .97f) { open(s) }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (off) GREY else subColor(s)), Alignment.Center) { Icon(subIcon(s), null, Modifier.size(24.dp), tint = Color.White) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(s.name, T.h3, if (off) pal.dim else pal.ink, max = 1, raw = true)
            Txt(if (off) (s.ended?.let { "Cancelled on ${Fmt.date(it)}" } ?: "Paused") else if (n == null) "Add the first payment date" else if (s.trial == r.next) "Free until ${Fmt.dm(r.next!!)}" else "${Fmt.dm(r.next!!)}, ${daysTo(n)}", T.small, if (!off && n != null && n <= 3 && !s.income) tone(2).text else pal.dim)
            if (!off && (p.idle(s) || (up ?: 0.0) >= .01)) Txt(if (p.idle(s)) "Not used for ${ctx.today - s.used.max()} days" else "Up ${Fmt.pct(up!!)} since you started", T.small, tone(2).text) }
        Column(horizontalAlignment = Alignment.End) { Txt("${if (s.income) "+" else ""}${Fmt.sum(s.amount)} lei", T.h3, if (s.income && !off) tone(5).text else if (off) pal.dim else pal.ink); Txt(perWord(s.every), T.tiny, pal.dim) } } }

/** Everything that comes back by itself: subscriptions, bills and regular income. */
fun LazyListScope.subsTab(ctx: Ctx) { val m = ctx.snap.money; val p = ctx.snap.plan; val live = m.subs.filter { it.sub.active }; val gone = (m.subs + m.incomes).filter { !it.sub.active }
    item { var ed by remember { mutableStateOf<Sub?>(null) }; Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(color = F.c, on = F.on) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Autorenew, null); Txt("Subscriptions and bills", T.h3, m = Modifier.padding(start = 8.dp)) }; Count(m.subsMonthly, T.giant, fmt = { Fmt.n0(it) + " lei" })
            Txt(if (live.isEmpty()) "Add what you pay for regularly. The app reminds you, writes it down and plans around it." else "a month, ${Fmt.n0(m.subsMonthly * 12)} lei a year" + (m.workDays(m.subsMonthly).let { if (it.ok) ". That is ${Fmt.n1(it)} days of income every month." else "." }), T.small) }
        BigButton("Add one", F.c, F.on, icon = Icons.Rounded.Add) { ed = Sub(name = "", amount = 0.0, auto = true) } }
        ed?.let { SubSheet(ctx, it) { ed = null } } }
    val found = subsIn(ctx.data, ctx.today); if (found.isNotEmpty()) item { var ed by remember { mutableStateOf<Sub?>(null) }; Panel(color = tone(6).soft, on = tone(6).text) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.TravelExplore, null); Txt("Is this a subscription?", T.h2, m = Modifier.padding(start = 12.dp)) }
        found.take(3).forEach { f -> Column(Modifier.padding(top = 12.dp)) { Txt("${f.name}: ${Fmt.sum(f.amount)} lei, ${f.times} times about a month apart", T.body); Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) { Pill("Add it", true, F.c, F.on, Icons.Rounded.Add) { ed = Sub(name = f.name, amount = f.amount, first = f.last.date().plusMonths(1).ep(), pay = f.pay.ifBlank { "Card" }, cat = f.cat, auto = true) }; Pill("It isn't", icon = Icons.Rounded.Close) { ctx.undoable("Won't ask again") { ctx.store.edit { a -> a.copy(prefs = a.prefs + ("notsub" to ((a.prefs["notsub"] ?: "") + "\n" + f.name.trim().lowercase()).trim())) } } } } } } }; ed?.let { SubSheet(ctx, it) { ed = null } } }
    fun group(t: String, sub: String, l: List<SubRow>) { if (l.isNotEmpty()) item(key = "g$t") { var ed by remember { mutableStateOf<Sub?>(null) }; Panel(pad = 12.dp) { Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t, T.h2, m = Modifier.weight(1f)); Txt(sub, T.small, pal.dim) }; l.forEach { SubLine(ctx, it) { s -> ed = s } } }; ed?.let { SubSheet(ctx, it) { ed = null } } } }
    fun sum(l: List<SubRow>) = "${Fmt.n0(l.sumOf { it.perMonth })} lei a month"
    live.filter { it.sub.type != "Bill" }.let { group("Subscriptions", sum(it), it) }; live.filter { it.sub.type == "Bill" }.let { group("Bills", sum(it), it) }; m.incomes.filter { it.sub.active }.let { group("Money coming in", sum(it), it) }
    if (live.size >= 2) item { HBars("What each one costs a year", live.sortedByDescending { it.perMonth }.take(8).map { Triple(it.sub.name, it.perMonth * 12, subColor(it.sub)) }, fmt = { Fmt.n0(it) + " lei" }) }
    group("No longer paying", if (p.spared >= 1) "${Fmt.n0(p.spared)} lei kept so far" else "", gone) }

/** One subscription, bill or income: what it costs, when it comes and what the app does about it. */
@Composable fun SubSheet(ctx: Ctx, s0: Sub, onClose: () -> Unit) { val old = ctx.data.subs.firstOrNull { it.id == s0.id }; val new = old == null; var s by remember(s0.id) { mutableStateOf(s0) }; var num by remember { mutableStateOf(false) }; var more by remember { mutableStateOf(!new) }; var del by remember { mutableStateOf(false) }; val p = ctx.snap.plan; val t = ctx.today; val plain = LocalPlain.current; val c = subColor(s)
    fun put(x: Sub) = ctx.store.edit { a -> a.copy(subs = if (a.subs.any { it.id == x.id }) a.subs.map { if (it.id == x.id) x else it } else a.subs + x) }
    if (num) { NumSheet("How much each time?", "lei", s.amount.takeIf { it > 0 }, c = F.c, on = F.on, clear = false, onClose = { num = false }) { v -> if ((v ?: 0.0) > 0) s = s.copy(amount = v!!); num = false }; return }
    Sheet(if (new) "What comes back?" else s0.name, onClose, subIcon(s)) {
        if (!new && s.active) { val r = (ctx.snap.money.subs + ctx.snap.money.incomes).firstOrNull { it.sub.id == s0.id }; Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Stat("A year", "${Fmt.n0(p.yearly(s))} lei", Modifier.weight(1f), color = pal.sunk, icon = Icons.Rounded.CalendarToday); Stat("Next", r?.next?.let { Fmt.dm(it) } ?: "–", Modifier.weight(1f), r?.next?.let { daysTo(it - t) }, pal.sunk, icon = Icons.Rounded.Event) }
            if (s.type == "" && !plain) { val n = p.uses(s); Panel(color = pal.sunk, pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (n == null) "Do you use it?" else if (n == 0) "Not used in 30 days" else "$n ${if (n == 1) "use" else "uses"} in 30 days", T.h3); Txt(p.perUse(s)?.let { "${Fmt.sum(it)} lei each time" } ?: "Tap when you use it and see what one use costs.", T.small, pal.dim) }
                val did = t in s.used; Pill(if (did) "Used today" else "I used it", did, YES, icon = if (did) Icons.Rounded.Check else Icons.Rounded.TouchApp) { s = s.copy(used = if (did) s.used - t else (s.used + t).takeLast(200)); put((ctx.data.subs.first { it.id == s.id }).copy(used = s.used)) } } } } }
        if (new) { Choice(TYPES, TYPES.first { it.first == s.type }, F.c, F.on, { it.second }) { s = s.copy(type = it.first, cat = "") }; if (s.name.isBlank()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { KNOWN.getValue(s.type).filter { n -> ctx.data.subs.none { it.name.equals(n, true) } }.take(if (plain) 6 else 14).forEach { n -> Pill(n, icon = null) { s = s.copy(name = tr(n)) } } } }
        Field(s.name, "Name") { s = s.copy(name = it.take(40).replace("\n", "")) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Tile("Amount", if (s.amount > 0) "${Fmt.sum(s.amount)} lei" else "–", Modifier.weight(1f), icon = Icons.Rounded.Payments) { num = true }; DateBtn(if (s.trial != null) "First payment" else if (s.first != null && s.first!! < t) "Since" else "Next payment", s.first, today = t, m = Modifier.weight(1f)) { s = s.copy(first = it, trial = if (s.trial != null) it else null) } }
        Choice(EVERY, s.every, F.c, F.on) { s = s.copy(every = it) }
        if (s.first == null) Txt("Pick a day it was paid or will be paid. The rest follows from it.", T.small, pal.dim) else if (s.every != "Weekly" && s.first!!.date().dayOfMonth > 28) Txt("In shorter months it lands on the last day.", T.small, pal.dim)
        Toggle(if (s.income) "Add it to the log by itself" else "Log each payment by itself", s.auto, F.c, if (s.auto) "On the day it is due. You never type it again" else if (s.income) "You add it yourself" else "You get a reminder and add it yourself", Icons.Rounded.Bolt) { s = s.copy(auto = it) }
        if (!s.income) Toggle("It's a free trial", s.trial != null, F.c, "A warning comes before the first payment", Icons.Rounded.HourglassTop) { on -> s = s.copy(trial = if (on) max(t, s.first ?: (t + 30)) else null).let { x -> if (on) x.copy(first = x.trial) else x } }
        if (more || !plain && !new) { Txt(if (s.income) "Source" else "Category", T.h3); Choice(if (s.income) ctx.data.sources else ctx.data.categories, ctx.data.catOf(s), F.c, F.on) { s = s.copy(cat = it) }; Txt(if (s.income) "Arrives on" else "Paid with", T.h3); Choice(listOf("Card", "Cash"), s.pay, F.c, F.on) { s = s.copy(pay = it) } } else Pill("Category and card", icon = Icons.Rounded.Tune) { more = true }
        if (s.prices.size > 1) Panel(color = pal.sunk, pad = 14.dp) { Txt("Price over time", T.h3); s.prices.forEach { x -> KV(if (x.date <= (s.first ?: 0)) "At the start" else "Since ${Fmt.dm(x.date)} ${x.date.date().year}", "${Fmt.sum(x.value ?: 0.0)} lei", icon = null) } }
        val dup = new && ctx.data.subs.any { it.active && it.name.equals(s.name.trim(), true) }; if (dup) Txt("You already have one called that.", T.small, tone(2).text)
        BigButton(if (new) "Add it" else "Save changes", F.c, F.on, icon = Icons.Rounded.Check, enabled = s.name.isNotBlank() && s.amount > 0 && s.first != null && (new || s != ctx.data.subs.firstOrNull { it.id == s.id })) { val base = s.copy(name = s.name.trim()); val x = (if (old != null && old.amount != base.amount) base.copy(amount = old.amount).priced(base.amount, t) else base).let { if (it.auto && (old == null || !old.auto || !old.active)) it.copy(paid = t - 1) else it }; put(x); ctx.store.renew(); ctx.say(if (new) "${x.name} added" else "Saved"); if (new) ctx.store.mark("sub"); onClose() }
        if (!new) { if (s0.active) BigButton(if (s0.income) "It stopped coming" else "I cancelled it", pal.sunk, pal.ink, icon = Icons.Rounded.Cancel) { val y = p.yearly(s0); ctx.undoable(if (s0.income) "Stopped" else "Cancelled. ${Fmt.n0(y)} lei a year stay with you") { put(old!!.copy(active = false, ended = t)) }; if (!s0.income) ctx.store.mark("cancel"); onClose() } else BigButton("Start it again", pal.sunk, pal.ink, icon = Icons.Rounded.PlayArrow) { put(old!!.copy(active = true, ended = null, paid = t - 1)); ctx.store.renew(); onClose() }
            TextButton({ del = true }, Modifier.fillMaxWidth()) { Txt("Delete", T.h3, tone(1).text) } } }
    if (del) Ask("Delete ${s0.name}?", "Payments already in the Money Log stay there. If you only stopped paying, choose I cancelled it instead.", "Delete", true, { del = false }) { ctx.undoable("${s0.name} deleted") { ctx.store.edit { a -> a.copy(subs = a.subs.filter { it.id != s0.id }) } }; onClose() } }

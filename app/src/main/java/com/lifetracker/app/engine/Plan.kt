package com.lifetracker.app.engine

import kotlin.math.*

/** Two rows of the plan that are not categories. They live next to the budgets, so they carry over from month to month the same way. */
const val INCOME = "*income"; const val SAVE = "*save"

/** Where the payments of a subscription are filed. */
fun AppData.catOf(s: Sub): String = if (s.income) s.cat.ifBlank { sources.first() } else s.cat.ifBlank { categories.firstOrNull { it == "Subscriptions" } ?: categories.last() }

/** Bills in categories without a budget. They are certain, so they count as planned; otherwise the rent would eat the budget for food. */
fun AppData.unplanned(d: Int): Double { val end = d.date().withDayOfMonth(1).plusMonths(1).ep(); return subs.filter { it.active && !it.income && it.first != null && it.first < end }.sumOf { s -> if (limit(catOf(s), d) == null) s.perMonth else 0.0 } }

/** Payments that fell due since the last look, as rows for the Money Log, and the subscriptions with the new date in them. */
fun AppData.renew(today: Int): Pair<List<Tx>, List<Sub>> { val out = ArrayList<Tx>(); val have = txs.map { it.id }.toSet()
    val l = subs.map { s -> if (!s.active || !s.auto || s.first == null) return@map s; val from = max(LOCK, (s.paid ?: (today - 1)) + 1); if (from > today) return@map s
        s.dates(from, today).takeLast(60).forEach { d -> val t = s.pay(d, catOf(s)); if (t.id !in have && txs.none { it.type == t.type && abs(it.date - d) <= 2 && it.note.equals(s.name, true) && abs(it.amount - s.amount) < .01 }) out += t }; val last = s.dates(from, today).lastOrNull() ?: if (s.paid == null) today else return@map s; s.copy(paid = last) }
    return out to l }

/** A new price keeps the old one, so the app can tell how much something went up. */
fun Sub.priced(v: Double, today: Int): Sub = if (abs(v - amount) < .005 || amount <= 0) copy(amount = v) else copy(amount = v, prices = (if (prices.isEmpty()) listOf(Change(min(first ?: today, today), amount)) else prices).filter { it.date < today } + Change(today, v))

/** Purchases in the log that look like a subscription nobody has added: the same thing for about the same price, a month apart. */
data class Found(val name: String, val amount: Double, val last: Int, val cat: String, val pay: String, val times: Int)
fun subsIn(a: AppData, today: Int): List<Found> { val known = a.subs.map { it.name.trim().lowercase() }.toSet(); val no = (a.prefs["notsub"] ?: "").split("\n").toSet()
    return a.txs.filter { it.type == "Expense" && !it.auto && it.note.isNotBlank() && it.date in today - 200..today }.groupBy { it.note.trim().lowercase() }.filter { (k, v) -> k !in known && k !in no && v.size >= 2 }.mapNotNull { (_, l0) -> val l = l0.sortedBy { it.date }; val gaps = l.zipWithNext { x, y -> y.date - x.date }; val m = avg(l.map { it.amount })
        if (gaps.all { it in 26..35 } && l.all { abs(it.amount - m) <= .12 * m } && today - l.last().date <= 40) l.last().let { Found(it.note.trim(), it.amount, it.date, it.category, it.pay, l.size) } else null }.sortedByDescending { it.amount } }

/** One line of the answer to "Can I afford it?". */
data class Point(val label: String, val value: String, val level: Int)
class Afford(val level: Int, val title: String, val text: String, val points: List<Point>)

/** The plan for the month and what the coming weeks look like. */
class Plan(val m: Money) {
    private val d = m.e.data; private val today = m.e.today
    private val full = m.months.dropLast(1).filter { it.count > 0 }.takeLast(3)

    // ---------- every leu has a job ----------
    /** Income to plan with: what was typed, else what comes in by itself, else a usual month. */
    val typedIncome = d.budget(INCOME, today)
    val usualIncome: Double by lazy { val r = m.incomes.sumOf { it.perMonth }; if (r > 0) r else avg(full.map { it.income }.filter { it > 0 }).orNull() ?: m.now.income }
    val income: Double by lazy { typedIncome ?: usualIncome }
    val save: Double = d.budget(SAVE, today) ?: 0.0
    val given: Double by lazy { m.budgets.filter { it.budget.ok }.sumOf { it.base }.let { if (it > 0) it + d.unplanned(today) else 0.0 } }
    /** Not planned yet. Negative when the plan is bigger than the income. */
    val left: Double by lazy { income - save - given }
    val started get() = given > 0

    /** Subscriptions and bills of a category in a month. */
    fun bills(cat: String) = m.subs.filter { it.perMonth > 0 && d.catOf(it.sub) == cat }.sumOf { it.perMonth }
    /** A usual month: the middle one of the last three, and never less than the bills in it. */
    fun usual(cat: String): Double? { val l = full.map { it.cats[cat] ?: 0.0 }.sorted(); val b = bills(cat); val v = if (l.isEmpty()) null else if (l.size % 2 == 1) l[l.size / 2] else (l[l.size / 2 - 1] + l[l.size / 2]) / 2; val w = if (v == 0.0) l.average() else v // clothes aren't bought every month
        return if (w == null) b.takeIf { it > 0 } else max(w, b).takeIf { it > 0 } }
    private fun tidy(v: Double) = if (v < 100) ceil(v / 5) * 5 else ceil(v / 10) * 10
    fun suggest(cat: String): Double? = usual(cat)?.let(::tidy)
    /** The plan your own spending suggests. Empty until a full month is logged. */
    fun fromHabit(): Map<String, Double> = if (full.isEmpty()) emptyMap() else d.categories.mapNotNull { c -> suggest(c)?.let { c to it } }.toMap()
    /** A first plan without any history: about half for needs, a third for fun, a fifth put aside. */
    fun starter(inc: Double = income): Map<String, Double> { if (inc <= 0) return emptyMap(); val w = d.categories.mapNotNull { c -> START[c]?.let { c to it } }.toMap(); val b = d.categories.associateWith { bills(it) }; val sum = w.values.sum(); if (sum == 0.0) return emptyMap()
        return d.categories.mapNotNull { c -> val v = max((w[c] ?: 0.0) / sum * .8 * inc, b.getValue(c)); if (v <= 0) null else c to floor(v / 5) * 5 + if (v < b.getValue(c) + 5 && b.getValue(c) > floor(v / 5) * 5) 5.0 else 0.0 }.toMap() }
    /** Shrinks what isn't needed until the plan fits [room]. Needs and bills are never touched, so it can still come out too big. */
    fun fit(p: Map<String, Double>, room: Double): Map<String, Double> { val over = p.values.sum() - room; if (over <= 0) return p; val soft = p.mapValues { (c, v) -> if (needy(c)) 0.0 else max(0.0, v - bills(c)) }; val s = soft.values.sum(); if (s <= 0) return p; val k = min(1.0, over / s)
        return p.mapValues { (c, v) -> val x = soft.getValue(c); if (x == 0.0) v else max(0.0, floor((v - x * k) / 5) * 5).let { max(it, ceil(bills(c) / 5) * 5) } } }
    /** A category you mostly need. Decided by what you logged, and by its name when there is nothing yet. */
    fun needy(cat: String): Boolean { val x = m.exp.filter { it.category == cat && it.kind.isNotBlank() }; return if (x.size >= 5) x.filter { it.kind == "Need" }.sumOf { it.amount } > .5 * x.sumOf { it.amount } else cat in NEEDS }

    // ---------- this month, category by category ----------
    /** What a category can spend a day from now on. */
    fun perDay(b: BudgetRow) = max(0.0, b.left - b.due) / (m.daysLeft + 1)
    /** Budgets with something to spare, the fullest first, with what they can give without running short themselves. */
    fun givers(to: String): List<Pair<BudgetRow, Double>> = m.budgets.filter { it.cat != to && it.budget.ok }.map { it to floor(max(0.0, it.budget - max(it.forecast, it.spent + it.due))) }.filter { it.second >= 1 }.sortedByDescending { it.second }
    /** Last month against its plan. */
    val lastMonth: List<Triple<String, Double, Double>> by lazy { val p = m.prev ?: return@lazy emptyList(); d.categories.mapNotNull { c -> val b = d.limit(c, p.start) ?: return@mapNotNull null; Triple(c, p.cats[c] ?: 0.0, b) } }

    // ---------- the coming weeks ----------
    /** A normal day without bills. Needs a week of money in the log, or a budget to go by. */
    val daily: Double by lazy { val from = m.tx.filter { !it.silent }.minOfOrNull { it.date }; val n = if (from == null) 0 else min(30, today - from + 1); val x = m.exp.filter { it.date > today - 30 && !m.isBill(it) }.sumOf { it.amount }
        if (n >= 7) x / n else if (m.totalBudget.ok) max(0.0, m.totalBudget - d.categories.sumOf { bills(it) }) / m.dim else NA }
    val ready get() = m.walletSet && daily.ok
    /** Cash and card at the end of each of the next days; the first is today. */
    val flow: List<Double> by lazy { if (!ready) emptyList() else { var v = m.cash + m.card; val by = m.coming.groupBy { it.date }; (0..DAYS).map { k -> (by[today + k] ?: emptyList()).forEach { v += if (it.income) it.amount else -it.amount }; if (k > 0) v -= daily; v } } }
    /** The lowest point ahead: days from now and the balance. */
    val low: Pair<Int, Double>? by lazy { flow.withIndex().minByOrNull { it.value }?.let { it.index to it.value } }
    /** The first day below zero. */
    val dry: Int? by lazy { flow.indexOfFirst { it < 0 }.takeIf { it >= 0 }?.let { today + it } }
    val flowText: String by lazy { val l = low; val dr = dry; when { l == null -> if (!m.walletSet) "Type your balances once and the next five weeks show up here." else "A week of purchases is enough to look ahead."; dr != null -> if (dr == today) "You are below zero right now." else "At this pace the money runs out around ${Fmt.dm(dr)}."
        l.first == 0 -> "It only goes up from here in the next five weeks."; else -> "The lowest point is around ${Fmt.dm(today + l.first)}, with about ${Fmt.n0(l.second)} lei." } }

    // ---------- can I afford it ----------
    fun afford(v: Double, cat: String = ""): Afford { val n = m.daysLeft + 1; val pool = m.pool; val after = pool - v; val p = ArrayList<Point>(); val known = m.totalBudget.ok || m.walletSet
        if (!known) return Afford(0, "Not enough to go on yet", "Type your balances or set a budget first, then this becomes a real answer.", if (m.workDays(v).ok) listOf(Point("Days of income", Fmt.n1(m.workDays(v)), 0)) else emptyList())
        p += Point("Per day after it", "${Fmt.n0(max(0.0, after) / n)} lei", if (after <= 0) 1 else if (after / n >= .7 * pool / n) 5 else if (after / n >= .4 * pool / n) 3 else 2)
        val b = m.budgets.firstOrNull { it.cat == cat && it.budget.ok }; if (b != null) (b.left - b.due - v).let { x -> p += Point("$cat budget", if (x >= 0) "${Fmt.n0(x)} lei left" else "${Fmt.n0(-x)} lei over", if (x >= 0) 5 else 1) }
        low?.let { (k, x) -> p += Point("Lowest balance ahead", "${Fmt.n0(x - v)} lei", if (x - v < 0) 1 else if (x - v < daily * 7) 3 else 5) }
        m.pots.filter { it.pot.target != null && it.left > 0 && it.perMonth > 0 }.maxByOrNull { it.perMonth }?.let { x -> val days = ceil(v / x.perMonth * 30.4).toInt(); p += Point("${x.pot.name} waits", "$days ${if (days == 1) "day" else "days"} longer", 0) }
        m.workDays(v).let { if (it.ok) p += Point("Days of income", Fmt.n1(it), 0) }
        val dip = low?.let { it.second >= 0 && it.second - v < 0 } == true
        return when { after < 0 -> Afford(1, "Not this month", "It is ${Fmt.n0(-after)} lei more than what is free until the month ends.", p); dip -> Afford(2, "It fits, then it pinches", "There is enough today, but the bills ahead would push you below zero.", p)
            v <= m.safeToSpend -> Afford(5, "Yes, easily", "It fits into what you can spend today.", p); b != null && b.left - b.due < v -> Afford(3, "Yes, but not from this budget", "$cat can't cover it alone. You would have to move money from another budget.", p)
            v <= .35 * pool -> Afford(5, "Yes", "It takes ${Fmt.pct(v / pool)} of what is free this month.", p); else -> Afford(3, "Possible, but tight", "It takes ${Fmt.pct(v / pool)} of what is free, and ${m.daysLeft} days are left.", p) } }

    // ---------- subscriptions ----------
    fun yearly(s: Sub) = s.perMonth * 12
    /** How much the price rose since the first one known, as a share. */
    fun rise(s: Sub): Double? = s.prices.firstOrNull()?.value?.takeIf { it > 0 }?.let { s.amount / it - 1 }?.takeIf { abs(it) >= .01 }
    /** Uses in the last 30 days, or null when nobody ever marked one. */
    fun uses(s: Sub): Int? = if (s.used.isEmpty()) null else s.used.count { it > today - 30 }
    fun perUse(s: Sub): Double? = uses(s)?.takeIf { it > 0 }?.let { s.perMonth / it }
    /** Marked as used once, and not in the last six weeks. */
    fun idle(s: Sub) = s.active && s.type == "" && s.used.isNotEmpty() && today - s.used.max() > 42
    val trials by lazy { m.subs.filter { it.sub.active && it.sub.trial != null && it.sub.trial >= today }.sortedBy { it.sub.trial } }
    val idles by lazy { m.subs.map { it.sub }.filter(::idle) }
    /** What cancelled subscriptions would have cost since. */
    val spared by lazy { m.subs.map { it.sub }.filter { !it.active && it.ended != null }.sumOf { it.perMonth * (today - it.ended!!) / 30.4 } }

    companion object { const val DAYS = 35; val NEEDS = setOf("Food & groceries", "Transport", "School", "Health & sport")
        private val START = mapOf("Food & groceries" to 25.0, "Transport" to 8.0, "School" to 7.0, "Health & sport" to 5.0, "Eating out" to 9.0, "Fun & going out" to 11.0, "Clothes" to 6.0, "Subscriptions" to 3.0, "Gifts" to 3.0, "Tech" to 3.0) }
}

// ---------- the monthly check-in ----------
/** What was typed on the 1st. Balances are set right from today on, and what nobody logged is either named as spending or just noted. */
fun AppData.checkIn(m: Money, today: Int, cash: Double?, card: Double?, savings: Double?, asSpending: Boolean): AppData { val mo = today.date().withDayOfMonth(1).ep(); val pays = listOf("Cash" to cash, "Card" to card)
    val snap = { g: Double? -> snaps.filter { it.month != mo } + Snapshot(mo, cash, card, savings, snaps.firstOrNull { it.month == mo }?.other, g) }
    if (!m.walletSet) { fun start(p: String, v: Double?) = (v ?: 0.0) - (m.wallet(p, today) - m.wallet(p, today - 1)) // what was logged today is already gone from the balance
        return copy(balanceDate = today, nums = nums + mapOf("startCash" to start("Cash", cash), "startCard" to start("Card", card)), snaps = snap(null)) }
    val gap = pays.sumOf { (p, v) -> if (v == null) 0.0 else v - m.wallet(p, today) }; val old = snaps.firstOrNull { it.month == mo }?.gap ?: 0.0; val lost = asSpending && gap < -.5; var l = txs
    pays.forEach { (p, v) -> if (v == null) return@forEach; val x = v - m.wallet(p, today); val id = "chk-$mo-$p"; val had = l.firstOrNull { it.id == id }; if (abs(x) < .005) return@forEach
        // the same row is used when somebody corrects the check-in later in the month
        if (lost && x < 0) l = l + Tx("chk-$mo-$p-${newId().take(4)}", today, "Expense", -x, p, categories.firstOrNull { it == "Other" } ?: categories.last(), note = "Not logged") else l = l.filter { it.id != id } + Tx(id, had?.date ?: today, "Adjust", x + (had?.amount ?: 0.0), p, note = "Check-in") }
    return copy(txs = l, snaps = snap(old + gap)) }
/** Cash and card together against what the app expected. */
fun Money.gapOf(cash: Double?, card: Double?) = (if (cash == null) 0.0 else cash - this.cash) + (if (card == null) 0.0 else card - this.card)

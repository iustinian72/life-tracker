package com.lifetracker.app.engine

import kotlin.math.*

data class BudgetRow(val cat: String, val budget: Double, val spent: Double, val last: Double, val forecast: Double, val runsOut: Int?, val status: String, /** The plan before anything was moved or carried over. */ val base: Double = budget, val moved: Double = 0.0, val carried: Double = 0.0, /** Subscriptions and bills still to come this month. */ val due: Double = 0.0) { val used get() = if (budget > 0) spent / budget else NA; val left get() = budget - spent }
data class MonthRow(val start: Int, val income: Double, val spent: Double, val saved: Double, val impulse: Double, val need: Double, val want: Double, val cash: Double, val card: Double,
                    val savingsRate: Double, val impulseShare: Double, val dailyRate: Double, val workDays: Double, val noSpend: Int, val budget: Double, val count: Int, val finScore: Double, val cats: Map<String, Double>, val cashEnd: Double, val cardEnd: Double)
data class PotRow(val pot: Pot, val saved: Double, val left: Double, val perMonth: Double, /** When it will be full. Null without a target. */ val eta: Eta?)
data class SubRow(val sub: Sub, val perMonth: Double, val next: Int?, val status: String)
data class CatStat(val cat: String, val count: Int, val total: Double, val joy: Double, val avg: Double, val joyPer100: Double, val regret: Double)
data class NetRow(val month: Int, val real: Double, val calc: Double) { val untracked get() = real - calc }
/** A payment or income that is on its way. */
data class Due(val date: Int, val name: String, val amount: Double, val income: Boolean, val cat: String, val sub: Sub)
data class Cond(val name: String, val on: Double, val off: Double, val gap: Double, val days: Int, /** More than chance, given how many conditions were checked. */ val real: Boolean = true)
data class Rec(val label: String, val value: String, val detail: String)

/** Port of the Finances and Money Dashboard tabs. */
class Money(val e: Engine) {
    private val d = e.data; private val today = e.today; private val dt = today.date()
    val tx = d.txs.filter { it.date <= today }
    val exp = tx.filter { it.type == "Expense" }; val inc = tx.filter { it.type == "Income" }; val sav = tx.filter { it.type == "Saving" }
    val mStart = dt.withDayOfMonth(1).ep(); val dim = dt.lengthOfMonth(); val dom = dt.dayOfMonth; val daysLeft = dim - dom
    private fun List<Tx>.sum() = sumOf { it.amount }
    private fun List<Tx>.between(a: Int, b: Int) = filter { it.date in a..b }

    val months: List<MonthRow> by lazy {
        val firstMonth = listOf(e.first, today).min().date().withDayOfMonth(1); val out = ArrayList<MonthRow>(); var m = firstMonth; val rates = ArrayList<Double>(); var prevOwn = NA
        while (m.ep() <= today) {
            val a = m.ep(); val b = m.plusMonths(1).ep() - 1; val x = exp.between(a, b); val i = inc.between(a, b).sum(); val s = sav.between(a, b).sum(); val sp = x.sum(); val im = x.filter { it.kind == "Impulse" }.sum()
            // Daily income: last month's, else the average of the last three months with income; the very first month uses its own.
            val own = if (i > 0) i / m.lengthOfMonth() else NA
            val rate = if (prevOwn.ok) prevOwn else if (rates.isEmpty()) own else avg(rates.takeLast(3))
            prevOwn = own; if (own.ok) rates += own
            val ix = (max(a, e.first)..min(b, today)).map { e.idx(it) }
            out += MonthRow(a, i, sp, s, im, x.filter { it.kind == "Need" }.sum(), x.filter { it.kind == "Planned want" }.sum(), x.filter { it.pay == "Cash" }.sum(), x.filter { it.pay == "Card" }.sum(),
                if (i > 0) s / i else NA, if (sp > 0) im / sp else NA, rate, if (rate.ok && rate > 0) sp / rate else NA, ix.count { e.nospend[it] == 1.0 }, e.totalBudget(a).let { if (it > 0) it else NA }, x.size,
                avg(ix.map { e[S.FIN][it] }), x.groupBy { it.category }.mapValues { it.value.sum() }, wallet("Cash", min(b, today)), wallet("Card", min(b, today)))
            m = m.plusMonths(1)
        }; out
    }
    val now by lazy { months.last() }
    val prev by lazy { months.getOrNull(months.size - 2) }

    private val moves = tx.filter { it.type == "Transfer" }; private val back = tx.filter { it.type == "Withdraw" }; private val fixes = tx.filter { it.type == "Adjust" }
    fun wallet(pay: String, until: Int): Double { val a = d.balanceDate; fun f(l: List<Tx>, p: String = pay) = l.filter { it.pay == p && it.date in a..until }.sum()
        val other = if (pay == "Cash") "Card" else "Cash"
        val lent = d.owes.filter { it.pay == pay }.sumOf { o -> val s = if (o.mine) o.amount else -o.amount; (if (o.date in a..until) s else 0.0) - (if (o.settled != null && o.settled in a..until) s else 0.0) }
        return d.num(if (pay == "Cash") "startCash" else "startCard") + f(inc) - f(exp) - f(sav) + f(back) + f(fixes) - f(moves) + f(moves, other) + lent }
    /** Open loans: what others owe you, and what you owe. */
    val owedToMe by lazy { d.owes.filter { !it.mine && it.settled == null && it.date <= today }.sumOf { it.amount } }; val iOwe by lazy { d.owes.filter { it.mine && it.settled == null && it.date <= today }.sumOf { it.amount } }
    val cash by lazy { wallet("Cash", today) }; val card by lazy { wallet("Card", today) }; val inPots by lazy { sav.sum() - back.sum() }; val net by lazy { cash + card + inPots + owedToMe - iOwe }

    /** How many of the last 30 days there are purchases to count: fewer than 30 in the first month. Dividing by days that were never logged made everything look cheap. */
    val span: Int by lazy { exp.filter { !isBill(it) }.minOfOrNull { it.date }?.let { (today - it + 1).coerceIn(7, 30) } ?: 30 }
    val budgets: List<BudgetRow> by lazy {
        d.categories.map { c ->
            val x = exp.filter { it.category == c }; val sp = x.between(mStart, today).sum(); val b = d.limit(c, today).na(); val bills = dueNow.filter { !it.income && it.cat == c }.sumOf { it.amount }; val r30 = x.filter { !it.auto && !isBill(it) }.between(today - 29, today).sum() / span; val fc = sp + r30 * daysLeft + bills
            val status = if (!b.ok) "No budget" else if (sp > b) "Over budget" else if (fc <= b || r30 <= 0 && bills <= 0) "On track" else "Runs out early"
            // corrected against the workbook, which divides by 30 twice here
            BudgetRow(c, b, sp, x.between(dt.minusMonths(1).withDayOfMonth(1).ep(), mStart - 1).sum(), fc, if (status == "Runs out early") (if (r30 > 0) today + ((b - sp - bills) / r30).toInt().coerceIn(0, daysLeft) else mStart + dim - 1) else null, status, d.budget(c, today) ?: 0.0, d.moved(c, today), if (d.budget(c, today) != null) d.carried(c, today) else 0.0, bills)
        }
    }
    /** Status words of the Money Dashboard. */
    fun health(b: BudgetRow): String { if (!b.budget.ok) return "No budget"; val gone = dom.toDouble() / dim; val u = if (b.budget > 0) b.used else if (b.spent > 0) 9.0 else 0.0
        return if (b.spent > b.budget) "Over" else if (u > gone + .1) "Ahead of pace" else if (b.forecast > b.budget) "Watch" else "On track" }
    val totalBudget by lazy { e.totalBudget(today).let { if (it > 0) it else NA } }
    /** Bills come on top: they have their own dates. */
    val usualDaily by lazy { exp.filter { !isBill(it) }.between(today - 29, today).sum() / span }
    /** What may still go this month: the tighter of budget and wallet, without the bills that are on their way and the saving you planned. */
    val pool: Double by lazy { val w = cash + card - saveLeft; (if (totalBudget.ok) (if (walletSet) min(totalBudget - now.spent, w) else totalBudget - now.spent) else w) - billsLeft }
    val safeToSpend: Double by lazy { max(0.0, pool) / (daysLeft + 1) }
    /** Payments and income from today on that are not in the log yet. */
    val coming: List<Due> by lazy { d.subs.filter { it.active }.flatMap { s -> s.dates(today, today + 62).filter { x -> x > (s.paid ?: -1) || !s.auto }.filter { x -> x > today || tx.none { it.date == today && (it.id == "sub-${s.id}-$x" || it.note.equals(s.name, true)) } }.map { Due(it, s.name, s.amount, s.income, d.catOf(s), s) } }.sortedWith(compareBy({ it.date }, { !it.income })) }
    val dueNow by lazy { coming.filter { it.date < mStart + dim } }
    val billsLeft by lazy { dueNow.filter { !it.income }.sumOf { it.amount } }
    /** The part of the monthly saving plan not put aside yet. */
    val saveLeft by lazy { max(0.0, (d.budget(SAVE, today) ?: 0.0) - (now.saved)) }
    private val billNames = d.subs.filter { !it.income }.map { it.name.trim().lowercase() }.toSet()
    /** Rent, a phone plan or a subscription, logged by itself or by hand. */
    fun isBill(t: Tx) = t.auto || t.note.isNotBlank() && t.note.trim().lowercase() in billNames
    /** Without starting balances the wallet can go negative and hide the budget. */
    /** Whether there is anything to work out a safe amount from. */ val known by lazy { totalBudget.ok || walletSet }
    val walletSet by lazy { d.nums.containsKey("startCash") || d.nums.containsKey("startCard") }
    val monthEnd by lazy { now.spent + usualDaily * daysLeft + billsLeft }
    private val sd30 by lazy { sd(e.last(e[S.SPENT], 30)).orNull() ?: 0.0 }
    val monthLo by lazy { max(now.spent, monthEnd - 1.2816 * sd30 * sqrt(daysLeft.toDouble())) }; val monthHi by lazy { monthEnd + 1.2816 * sd30 * sqrt(daysLeft.toDouble()) }
    fun workDays(amount: Double) = now.dailyRate.let { if (it.ok && it > 0) amount / it else NA }

    val pots: List<PotRow> by lazy { d.pots.map { p ->
        val s = sav.filter { it.pot == p.name }; val got = s.sum() - back.filter { it.pot == p.name }.sum(); val left = (p.target ?: got) - got; val pm = s.between(today - 89, today).sum() / ((today - (s.minOfOrNull { it.date } ?: (today - 89)) + 1).coerceIn(30, 90) / 30.0)
        val moves = d.txs.filter { it.pot == p.name && it.date <= today && it.type in setOf("Saving", "Withdraw") }.map { it.date to if (it.type == "Saving") it.amount else -it.amount }
        PotRow(p, got, max(0.0, left), pm, Etas(e).pot(p, got, moves)) } }
    val subs: List<SubRow> by lazy { rows(d.subs.filter { !it.income }) }; val incomes: List<SubRow> by lazy { rows(d.subs.filter { it.income }) }
    private fun rows(l: List<Sub>): List<SubRow> = l.map { s ->
        val pm = if (s.active) s.perMonth else 0.0
        val nx = if (!s.active || s.first == null) null else s.dates(if (s.auto && (s.paid ?: -1) >= today) today + 1 else today, max(today, s.first) + 370).firstOrNull()
        SubRow(s, pm, nx, if (!s.active) (if (s.ended != null) "Cancelled" else "Paused") else if (nx == null) "Add the first payment date" else when (nx - today) { 0 -> "Renews today"; 1 -> "Renews tomorrow"; else -> "In ${nx - today} days" }) }.sortedBy { it.next ?: Int.MAX_VALUE }
    val subsMonthly by lazy { subs.sumOf { it.perMonth } }

    val netRows: List<NetRow> by lazy { d.snaps.filter { it.total != null }.sortedBy { it.month }.map { s ->
        NetRow(s.month, s.total!!, if (s.gap != null) s.total!! - s.gap else if (s.month < d.balanceDate) NA else d.num("startCash") + d.num("startCard") + inc.between(d.balanceDate, s.month - 1).sum() - exp.between(d.balanceDate, s.month - 1).sum()) } }

    val byCategory: List<CatStat> by lazy { (d.categories + exp.map { it.category }).distinct().filter { it.isNotBlank() }.map { c -> val x = exp.filter { it.category == c }
        val j = avg(x.map { it.joy?.toDouble().na() }); val a = avg(x.map { it.amount }); val ans = x.filter { it.worth != null }
        CatStat(c, x.size, x.sum(), j, a, if (j.ok && a.ok && a > 0) j / a * Coins.about(100.0) else NA, if (ans.isEmpty()) NA else ans.count { it.worth == false }.toDouble() / ans.size) }.filter { it.count > 0 }.sortedByDescending { it.total } }
    val byKind: List<Triple<String, Double, Double>> by lazy { listOf("Need", "Planned want", "Impulse").map { k -> val x = exp.filter { it.kind == k }; val ans = x.filter { it.worth != null }
        Triple(k, avg(x.map { it.joy?.toDouble().na() }), if (ans.isEmpty()) NA else ans.count { it.worth == false }.toDouble() / ans.size) } }
    val bestValue by lazy { exp.filter { (it.joy ?: 0) > 0 && it.amount > 0 }.sortedByDescending { it.joy!! / it.amount }.take(10) }

    private fun split(a: DoubleArray, lag: Int = 0, f: (Int) -> Boolean?): Pair<List<Double>, List<Double>> { val on = ArrayList<Double>(); val off = ArrayList<Double>()
        for (i in lag until e.n) if (e.use[i] && a[i].ok) { val x = f(i - lag) ?: continue; (if (x) on else off).add(a[i]) }; return on to off }
    private fun DoubleArray.t(i: Int, f: (Double) -> Boolean): Boolean? = this[i].let { if (it.isNaN()) null else f(it) }

    /** Impulse radar: impulse spending per logged day under 12 conditions. */
    /** A condition as 1 and 0 next to a stat, tested. Weekday averages stay in, because some of the conditions are weekdays. */
    private fun test(a: DoubleArray, lag: Int = 0, f: (Int) -> Boolean?): Tested? = linkOf(unseason(DoubleArray(e.n) { i -> if (e.logged[i]) f(i)?.let { if (it) 1.0 else 0.0 }.na() else NA }), unseason(DoubleArray(e.n) { if (e.use[it] && e.logged[it]) a[it] else NA }), lag, lost = LOST_RAW)?.takeIf { it.n >= lawN }
    val radar: List<Cond> by lazy {
        val ps = HashMap<String, Double>()
        val c = listOf<Pair<String, (Int) -> Boolean?>>("Mood 4 or lower" to { i -> e[S.MOOD].t(i) { it <= 4 } }, "Sleep under goal" to { i -> e.sleepDebt.t(i) { it > 0 } }, "Screen time over limit" to { i -> e[M.SCREEN].t(i) { it < 100 } },
            "Addiction counter 2 or more" to { i -> e[S.COUNTER].t(i) { it >= 2 } }, "Event days" to { i -> e.event[i] }) + Fmt.WDL.mapIndexed { w, s -> (s + "s") to { i: Int -> e.wd[i] == w + 1 } }
        c.map { (n, f) -> val on = ArrayList<Double>(); val off = ArrayList<Double>(); for (i in 0 until e.n) if (e.logged[i] && e[S.IMPULSE][i].ok) { val x = f(i) ?: continue; (if (x) on else off).add(e[S.IMPULSE][i]) }; test(e[S.IMPULSE], 0, f)?.let { ps[n] = it.p }
            val p = avg(on); val q = avg(off); Cond(n, p, q, if (p.ok && q.ok && q > 0) p / q - 1 else NA, on.size) }.let { l -> val k = cutoff(ps.values.toList()); l.map { it.copy(real = (ps[it.name] ?: 1.0) <= k) } }
    }
    val radarText: String by lazy { val g = radar.filter { it.gap.ok && it.real }.maxByOrNull { it.gap }
        if (e.daysLogged < 30) "The impulse radar names your biggest trigger once it is more than chance. It starts looking after 30 logged days." else if (exp.none { it.kind == "Impulse" }) "No impulse purchases logged yet." else if (g == null || g.gap <= .2) "No clear impulse trigger yet." else {
            val nm = if (g.name in Fmt.WDL.map { it + "s" }) "on " + g.name else "on days with " + g.name.replaceFirstChar { it.lowercase() }.replace("event days", "an event"); "You spend ${Fmt.pct(g.gap)} more on impulse buys $nm (${Fmt.n0(g.on)} against ${Fmt.n0(g.off)} lei a day)." } }

    /** Twice the average spending day. */
    private val bigDay by lazy { avg(e.used(e[S.SPENT]).map { e[S.SPENT][it] }.filter { it > 0 }).orNull()?.times(2) ?: Double.MAX_VALUE }
    private val lawN by lazy { d.num("a_lawn").toInt() }; private val minDiff = d.num("moneyMin")
    val laws: List<Law> by lazy {
        fun s(s: S, f: (Double) -> Boolean): (Int) -> Boolean? = { i -> e[s].t(i, f) }
        val same = listOf<Pair<String, (Int) -> Boolean?>>("On days when your mood is 4 or lower" to s(S.MOOD) { it <= 4 }, "On days when your mood is 8 or higher" to s(S.MOOD) { it >= 8 }, "After a night under your sleep goal" to { i -> e.sleepDebt.t(i) { it > 0 } },
            "After a late bedtime" to { i -> e.subBed.t(i) { it < 100 } }, "On days when screen time is over your limit" to { i -> e[M.SCREEN].t(i) { it < 100 } }, "On days when the addiction counter is 2 or more" to s(S.COUNTER) { it >= 2 }, "On workout days" to { i -> e.trained[i] },
            "On days with partner time" to s(S.PARTNER) { it == 1.0 }, "On days when sociability is 7 or higher" to s(S.SOCIAL) { it >= 7 }, "On days when productivity is 7 or higher" to s(S.PROD) { it >= 7 }, "On days with 3 or more hours of study" to s(S.STUDY) { it >= 3 },
            "On weekends" to { i -> e.wd[i] >= 6 }, "In the week after income arrives" to { i -> e.sinceIncome.t(i) { it <= 6 } }, "In the first week of the month" to { i -> e.date(i).date().dayOfMonth <= 7 }, "From the 22nd to the end of the month" to { i -> e.date(i).date().dayOfMonth >= 22 })
        val next = listOf<Pair<String, (Int) -> Boolean?>>("The day after a low-mood day (4 or lower)" to s(S.MOOD) { it <= 4 }, "The day after a no-spend day" to { i -> e.nospend.t(i) { it == 1.0 } }, "The day after a big spending day" to s(S.SPENT) { it > bigDay }, "The day after a workout" to { i -> e.trained[i] },
            "The day after the addiction counter hit 2 or more" to s(S.COUNTER) { it >= 2 }, "The day after a productive day (7 or higher)" to s(S.PROD) { it >= 7 }, "The day after a night under your sleep goal" to { i -> e.sleepDebt.t(i) { it > 0 } })
        val ps = ArrayList<Double>(); (same.map { Triple(it.first, it.second, 0) } + next.map { Triple(it.first, it.second, 1) }).mapNotNull { (t, f, lag) ->
            val q = test(e[S.SPENT], lag, f) ?: return@mapNotNull null; ps += q.p; val (on, off) = split(e[S.SPENT], lag, f); if (on.size < 5 || off.size < 5 || on.size + off.size < lawN) return@mapNotNull null
            val a = avg(on); val b = avg(off); if (b <= 0) return@mapNotNull null; val x = a / b - 1
            val (io, inn) = split(e[S.IMPULSE], lag, f); val (no, nn) = split(e.nospend, lag, f); val i1 = avg(io); val i2 = avg(inn)
            val imp = if (i1.ok && i2.ok && i2 > 0) "; impulse spending ${if (i1 >= i2) "rises" else "falls"} ${Fmt.pct(abs(i1 / i2 - 1))}" else if (i1.ok && i1 > 0) "; impulse buys appear only on these days" else ""
            Law("$t, you spend ${Fmt.pct(abs(x))} ${if (x > 0) "more" else "less"} (${Fmt.n0(a)} against ${Fmt.n0(b)} lei a day)$imp; no-spend chance ${Fmt.pct(avg(no))} against ${Fmt.pct(avg(nn))}.", abs(x), on.size + off.size,
                if (abs(x) < minDiff) "Weak link" else "Personal law", (if (x > 0) "+" else "-") + Fmt.pct(abs(x)), good = if (abs(x) < minDiff) 0 else if (x > 0) -1 else 1, about = listOf(S.SPENT), test = q)
        }.let { l -> val c = cutoff(ps); l.filter { it.test!!.p <= c } }.sortedByDescending { it.strength }
    }
    val purchaseLaws: List<Law> by lazy {
        fun row(a: List<Double>, b: List<Double>, f: (Double, Double) -> String): Law { val ok = a.size >= 10 && b.size >= 10; val x = if (ok && avg(b) > 0) avg(a) / avg(b) - 1 else NA
            return Law(if (ok) f(avg(a), avg(b)) else "Needs 10 purchases on each side (now ${a.size} and ${b.size}).", abs(x.orNull() ?: 0.0), a.size + b.size, if (!x.ok) "" else if (abs(x) < minDiff) "Weak link" else "Personal law", if (x.ok) (if (x >= 0) "+" else "-") + Fmt.pct(abs(x)) else "–", test = if (!x.ok) null else pearson(a.map { 1.0 } + b.map { 0.0 }, a + b).let { r -> if (!r.ok) null else (a.size + b.size).let { n -> Tested(r, n, n.toDouble(), chanceOf(r, n.toDouble(), LOST_RAW)) } }) }
        val c = exp.filter { it.pay == "Card" }; val k = exp.filter { it.pay == "Cash" }; val im = exp.filter { it.kind == "Impulse" }; val w = exp.filter { it.kind == "Planned want" }
        fun joy(l: List<Tx>) = l.mapNotNull { it.joy?.toDouble() }
 fun bad(l: List<Tx>) = l.filter { it.worth != null }.map { if (it.worth == false) 1.0 else 0.0 }
 fun isImp(l: List<Tx>) = l.map { if (it.kind == "Impulse") 1.0 else 0.0 }
        listOf(row(c.map { it.amount }, k.map { it.amount }) { a, b -> "Card purchases average ${Fmt.n0(a)} lei against ${Fmt.n0(b)} lei in cash." },
            row(isImp(c), isImp(k)) { a, b -> "${Fmt.pct(a)} of card purchases are impulse buys, against ${Fmt.pct(b)} of cash purchases." },
            row(joy(im), joy(w)) { a, b -> "Impulse buys bring an average joy of ${Fmt.n1(a)} out of 5, against ${Fmt.n1(b)} for planned wants." },
            row(bad(im), bad(w)) { a, b -> "${Fmt.pct(a)} of impulse buys were not worth it, against ${Fmt.pct(b)} of planned wants." },
            row(joy(exp.filter { it.amount >= Coins.about(200.0) }), joy(exp.filter { it.amount < Coins.about(200.0) })) { a, b -> "Purchases of 200 lei or more bring an average joy of ${Fmt.n1(a)}, against ${Fmt.n1(b)} for smaller ones." },
            row(exp.filter { Fmt.wd(it.date) > 5 }.map { it.amount }, exp.filter { Fmt.wd(it.date) <= 5 }.map { it.amount }) { a, b -> "Weekend purchases average ${Fmt.n0(a)} lei against ${Fmt.n0(b)} lei on weekdays." }).let { l -> val c = cutoff(l.mapNotNull { it.test?.p }); l.map { if (it.test == null && it.value == "–" || (it.test?.p ?: 1.0) <= c) it else it.copy(status = "Could be chance") } }
    }
    val records: List<Rec> by lazy {
        val full = months.dropLast(1).filter { it.count > 0 }; val big = exp.maxByOrNull { it.amount }; val bv = bestValue.firstOrNull(); val ns = e.streakBest(Streak.NOSPEND)
        listOf(Rec("No-spend record", if (ns > 0) "$ns days" else "–", "in a row"), months.maxByOrNull { it.noSpend }.let { Rec("Best no-spend month", if ((it?.noSpend ?: 0) > 0) "${it!!.noSpend} days" else "–", if (it != null) Fmt.month(it.start) else "") },
            full.minByOrNull { it.spent }.let { Rec("Cheapest month", if (it != null) Fmt.n0(it.spent) + " lei" else "–", if (it != null) Fmt.month(it.start) else "After one full month") },
            months.filter { it.savingsRate.ok }.maxByOrNull { it.savingsRate }.let { Rec("Best savings rate", if (it != null) Fmt.pct(it.savingsRate) else "–", if (it != null) Fmt.month(it.start) else "") },
            Rec("Biggest purchase", if (big != null) Fmt.n0(big.amount) + " lei" else "–", big?.let { listOf(it.note.ifBlank { it.category }, Fmt.dm(it.date)).joinToString(", ") } ?: ""),
            Rec("Best value", if (bv != null) Fmt.n1(bv.joy!! / bv.amount * Coins.about(100.0)) + " joy" else "–", bv?.let { "per 100 lei, " + it.note.ifBlank { it.category } } ?: ""),
            Rec("Saved in total", Fmt.n0(sav.sum()) + " lei", "${sav.size} ${if (sav.size == 1) "transfer" else "transfers"}"), Rec("Spent in total", Fmt.n0(exp.sum()) + " lei", "${exp.size} ${if (exp.size == 1) "purchase" else "purchases"}"))
    }
    val sentence: String by lazy { if (now.spent == 0.0) "No spending logged this month yet. Add each purchase and this line will say where the money went." else {
        val top = now.cats.maxByOrNull { it.value }; "You have spent ${Fmt.n0(now.spent)} lei so far this month" + (if (totalBudget.ok) ", ${Fmt.pct(now.spent / totalBudget)} of your budget with ${Fmt.pct(dom.toDouble() / dim)} of the month gone" else "") + ". The biggest category is ${top!!.key.ifBlank { "uncategorised" }} (${Fmt.n0(top.value)} lei)." } }

    /** Average spending and impulse spending per logged day in groups. */
    fun groups(names: List<String>, f: (Int) -> Int?): List<Triple<String, Double, Double>> { val a = Array(names.size) { ArrayList<Double>() }; val b = Array(names.size) { ArrayList<Double>() }
        for (i in 0 until e.n) if (e.use[i] && e[S.SPENT][i].ok) { val g = f(i) ?: continue; a[g].add(e[S.SPENT][i]); b[g].add(e[S.IMPULSE][i]) }; return names.indices.map { Triple(names[it], avg(a[it]), avg(b[it])) } }
    fun bins(s: S, cut: DoubleArray): (Int) -> Int? = { i -> if (e[s][i].ok) cut.count { c -> e[s][i] >= c } else null }
}

/** Purchases that keep coming back: same category and note, at least twice in two months, most frequent first. */
fun usuals(txs: List<Tx>, today: Int): List<Tx> = txs.filter { it.type == "Expense" && it.date in today - 60..today && it.category.isNotBlank() }.groupBy { it.category to it.note.trim().lowercase() }.values.filter { it.size >= 2 }.sortedByDescending { it.size }.take(4).map { l -> l.maxBy { it.date } }

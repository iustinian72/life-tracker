package com.lifetracker.app.engine

import kotlin.math.*

/** A share of what was spent. [slot]: its colour, or -1 for everything else. */ class SpentShare(val name: String, val sum: Double, val part: Double, val slot: Int)
/** The biggest categories of [spent] and one rest. A category keeps its colour for as long as your list stays the same; only when two of the shown ones would look alike the smaller one moves on. */
fun shares(spent: Map<String, Double>, list: List<String>, most: Int = 5, slots: Int = 7): List<SpentShare> { val l = spent.entries.filter { it.value > 0 }.sortedByDescending { it.value }; val all = l.sumOf { it.value }; if (all <= 0) return emptyList(); val top = l.take(if (l.size == most + 1) most + 1 else most).take(slots); val used = HashSet<Int>()
    return top.map { (k, v) -> val at = list.indexOf(k).let { if (it < 0) list.size else it }; val s = (0 until slots).map { (at + it) % slots }.first { it !in used }; used += s; SpentShare(k, v, v / all, s) } + l.drop(top.size).sumOf { it.value }.let { if (it > 0) listOf(SpentShare("Everything else", it, it / all, -1)) else emptyList() } }

/** The month as one line: what was spent up to each day, where it should be, and where it is heading. */
class MonthPace(m: Money) { val dom = m.dom; val dim = m.dim; val budget = m.totalBudget
    /** Spent up to the end of day 1, 2, ... today. */ val now: DoubleArray = run { val d = DoubleArray(dom); m.exp.filter { it.date in m.mStart..m.mStart + dom - 1 }.forEach { d[it.date - m.mStart] += it.amount }; for (i in 1 until dom) d[i] += d[i - 1]; d }
    /** The same for the month before, to its last day. */ val before: DoubleArray = run { val s = (m.mStart).date().minusMonths(1).ep(); val n = m.mStart - s; val d = DoubleArray(n); m.exp.filter { it.date in s until m.mStart }.forEach { d[it.date - s] += it.amount }; for (i in 1 until n) d[i] += d[i - 1]; d }
    val spent get() = now.last(); val end = m.monthEnd; val lo = m.monthLo; val hi = m.monthHi
    /** Above zero: less spent than the day of the month allows. */ val ahead: Double get() = if (budget.ok) budget * dom / dim - spent else if (before.isNotEmpty() && before.last() > 0) before[min(dom, before.size) - 1] - spent else NA
    val top: Double get() = listOf(spent, end.takeIf { it.ok } ?: 0.0, if (budget.ok) budget else before.lastOrNull() ?: 0.0).max().coerceAtLeast(1.0) * 1.06 }

/** Money goals that need a word of explanation. They stand deep in Budgets, and nowhere on the first pages. */ val NICHE = setOf(G.SAVINGS, G.IMPULSE, G.NOSPEND)
val EVERYDAY: List<GoalDef> by lazy { GOALS.filter { it.key !in NICHE } }
class MoneyGoal(val key: String, val title: String, val text: String, val now: String, val goal: String, /** -1 when nothing can be said yet. */ val level: Int)
/** The three of them in plain words, with where they stand this month. */
fun moneyGoals(sn: Snap): List<MoneyGoal> { val m = sn.money; val n = m.now; val a = sn.data; val t = sn.today; val s = a.goal(G.SAVINGS, t); val i = a.goal(G.IMPULSE, t); val d = a.goal(G.NOSPEND, t)?.let { it * m.dim / 7 }
    return listOf(MoneyGoal(G.SAVINGS, "Money you put aside", "How much of what comes in this month you keep instead of spending.", if (n.savingsRate.ok) Fmt.pct(n.savingsRate) else "No income yet", s?.let { "Goal: ${Fmt.pct(it)}" } ?: "No goal", if (n.savingsRate.ok && s != null) Level.higher(n.savingsRate, s) else -1),
        MoneyGoal(G.IMPULSE, "Bought without planning", "The part of your spending that you marked as an impulse. Some of it is fine.", if (n.impulseShare.ok) Fmt.pct(n.impulseShare) else "Nothing spent yet", i?.let { "Goal: at most ${Fmt.pct(it)}" } ?: "No goal", if (n.impulseShare.ok && i != null) Level.lower(n.impulseShare, i) else -1),
        MoneyGoal(G.NOSPEND, "Days you bought nothing", "Whole days without a single purchase, this month so far.", "${n.noSpend}", d?.let { "Goal: ${Fmt.n0(it)} this month" } ?: "No goal", if (d != null && d > 0) Level.higher(n.noSpend.toDouble(), kotlin.math.max(1.0, d * m.dom / m.dim)) else -1)) }

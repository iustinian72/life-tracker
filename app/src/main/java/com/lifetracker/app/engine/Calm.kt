package com.lifetracker.app.engine

import kotlin.math.*

/** The average of one stat over the last days, next to the same number of days before them. */
class Mean(val s: S, val now: Double, val before: Double, val level: Int, val days: Int) {
    val change get() = if (now.ok && before.ok && abs(before) > 1e-9) (now - before) / abs(before) else NA
    /** 1 better, -1 worse, 0 about the same, or no direction. */
    val way get() = change.let { if (!it.ok || abs(it) <= .05 || s.dir == 0) 0 else if (it * s.dir > 0) 1 else -1 }
}
/** How often a goal was met. */
class Met(val label: String, val hit: Int, val of: Int, val cat: Cat)

/** Averages and conclusions for the simple versions: whole sentences, no statistics, nothing said without the data for it. */
class Calm(val sn: Snap, val days: Int) {
    private val e = sn.e; private val to = e.li; private val from = max(0, to - days + 1)
    private fun mean(a: DoubleArray, lo: Int, hi: Int): Double { var s = 0.0; var c = 0; for (i in max(0, lo)..hi) if (e.use[i] && a[i].ok) { s += a[i]; c++ }; return if (c > 0) s / c else NA }
    private fun count(a: DoubleArray, lo: Int, hi: Int) = (max(0, lo)..hi).count { e.use[it] && a[it].ok }
    /** Days with something in them. */
    val logged = (from..to).count { e.logged[it] }
    val enough get() = logged >= 2
    private fun of(s: S): Mean? { val a = e[s]; val n = count(a, from, to); if (n < min(2, days)) return null; val v = mean(a, from, to); return Mean(s, v, if (count(a, from - days, from - 1) >= max(2, min(n, days / 3))) mean(a, from - days, from - 1) else NA, if (s == S.HABITN) Level.higher(v, .8) else e.level(s, v), n) }

    val score: Mean? by lazy { of(S.LIFE) }
    /** The everyday numbers of the followed categories, in the order of the log. */
    val means: List<Mean> by lazy { ORDER.filter { it.cat in e.cats && e.data.shows(it) }.mapNotNull(::of) }

    /** Goals and the days they were met. */
    val met: List<Met> by lazy { GOAL_OF.filter { it.first.cat in e.cats }.mapNotNull { (m, t, label) -> val ix = (from..to).filter { e.use[it] && e[m][it].ok }; if (ix.size < 2) null else Met(label, ix.count { e[m][it] >= t - 1e-9 }, ix.size, m.cat) } }

    /** The weekday that usually goes best, once four weeks are there and it really stands out. */
    val bestDay: String? by lazy { val by = (0..to).filter { e.use[it] && e[S.LIFE][it].ok }.takeLast(120).groupBy { e.wd[it] }.filter { it.value.size >= 3 }; if (by.size < 5) null else { val m = by.mapValues { (_, l) -> l.sumOf { e[S.LIFE][it] } / l.size }; val top = m.maxByOrNull { it.value }!!; if (top.value - m.values.average() < 2) null else Fmt.WDL[top.key - 1] } }

    /** What the numbers say, best news first. */
    val lines: List<Brief> by lazy { buildList { if (!enough) return@buildList
        val w = if (days == 7) "this week" else "over the last $days days"
        score?.let { x -> val c = x.now - x.before; add(Brief("Your score averaged ${Fmt.n0(x.now)} $w." + (if (!c.ok) "" else if (abs(c) < 1.5) " That's the same as before." else if (c > 0) " That's ${Fmt.n0(c)} points better than before." else " That's ${Fmt.n0(-c)} points lower than before."), if (!c.ok || abs(c) < 1.5) 0 else if (c > 0) 1 else -1, "Life Score")) }
        val moved = means.filter { it.way != 0 }.sortedByDescending { abs(it.change) }
        moved.firstOrNull { it.way > 0 }?.let { add(Brief("${it.s.label}: ${say(it.s, it.now)} on average, ${if (it.change > 0) "up" else "down"} from ${say(it.s, it.before)}. Good.", 1, it.s.label, it.s.cat)) }
        moved.firstOrNull { it.way < 0 }?.let { add(Brief("${it.s.label}: ${say(it.s, it.now)} on average, ${if (it.change > 0) "up" else "down"} from ${say(it.s, it.before)}.", -1, it.s.label, it.s.cat)) }
        val g = met.filter { it.of >= 3 }; g.filter { it.hit * 10 >= it.of * 7 }.maxByOrNull { it.hit.toDouble() / it.of }?.let { add(Brief("${it.label}: goal met on ${it.hit} of ${it.of} days. Well done.", 1, it.label, it.cat)) }
        g.filter { it.hit * 10 <= it.of * 3 }.minByOrNull { it.hit.toDouble() / it.of }?.let { add(Brief("${it.label}: goal met on ${it.hit} of ${it.of} days. If that keeps happening, a smaller goal is fine.", -1, it.label, it.cat)) }
        sn.say.helps.firstOrNull()?.let { add(Brief(it.first, 1, "Personal law")) }
        sn.say.hurts.firstOrNull()?.let { add(Brief(it.first, -1, "Personal law")) }
        bestDay?.let { add(Brief("$it is usually your best day.", 0, "Weekday")) } } }

    companion object {
        private val ORDER = listOf(S.SLEEP, S.STEPS, S.EXER, S.WATER, S.KCAL, S.PROTEIN, S.STUDY, S.PROD, S.MOOD, S.SOCIAL, S.PHONE, S.PC, S.HABITN, S.SPENT)
        private val GOAL_OF = listOf(Triple(M.SLEEP, 85.0, "Sleep"), Triple(M.STEPS, 100.0, "Steps"), Triple(M.WATER, 100.0, "Water"), Triple(M.STUDY, 100.0, "Study"), Triple(M.PROD, 85.0, "Productivity"), Triple(M.MOOD, 85.0, "Mood"), Triple(M.SOCIAL, 85.0, "Sociability"), Triple(M.SCREEN, 100.0, "Screen time"), Triple(M.HABITS, 100.0, "Habits"))
        /** A value the way you would say it. */
        fun say(s: S, v: Double): String = when (s) { S.HABITN -> Fmt.pct(v); S.PROD, S.MOOD, S.SOCIAL -> "${Fmt.n1(v)} of 10"; S.SPENT -> "${Fmt.n0(v)} lei"; S.STEPS -> Fmt.n0(v); S.WATER -> "${Fmt.n0(v)} ml"; else -> Fmt.stat(s, v) }
    }
}

/** Shares that always add up to 100. Setting one makes the others give way in proportion; whole numbers, nothing lost to rounding. */
fun rebalance(l: List<Double>, i: Int, x: Double): List<Double> { val v = x.coerceIn(0.0, 100.0).roundToInt(); if (l.size < 2) return listOf(100.0); val rest = l.filterIndexed { k, _ -> k != i }; val sum = rest.sumOf { max(0.0, it) }; val left = 100 - v
    val raw = rest.map { if (sum > 0) left * max(0.0, it) / sum else left.toDouble() / rest.size }; val out = raw.map { floor(it + 1e-9) }.toMutableList(); var miss = left - out.sum().roundToInt()
    raw.indices.sortedByDescending { raw[it] - floor(raw[it] + 1e-9) }.forEach { if (miss > 0) { out[it] += 1.0; miss-- } }; return out.toMutableList().also { it.add(i, v.toDouble()) } }
/** The same proportions as whole shares of 100. */
fun shares(l: List<Double>): List<Double> { val s = l.sumOf { max(0.0, it) }; if (l.isEmpty()) return l; if (s <= 0) return rebalance(l.map { 1.0 }, 0, floor(100.0 / l.size)); val raw = l.map { 100 * max(0.0, it) / s }; val out = raw.map { floor(it + 1e-9) }.toMutableList(); var miss = 100 - out.sum().roundToInt(); raw.indices.sortedByDescending { raw[it] - out[it] }.forEach { if (miss > 0) { out[it] += 1.0; miss-- } }; return out }

/** Values recorded by hand or by the phone, and how many different variables they cover. Scores are derived, so they don't count. */
fun observations(e: Engine): Pair<Int, Int> { val c = S.entries.filter { it.f != "0" && it !in setOf(S.WORKOUT, S.STUDY, S.SCREEN, S.EXER) }.map { s -> e[s].count { it.ok } }; return c.sum() to c.count { it > 0 } }

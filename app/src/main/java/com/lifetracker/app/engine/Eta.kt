package com.lifetracker.app.engine

import java.util.Random
import kotlin.math.*

/*
 * When a goal will be reached.
 *
 * Goals you drift towards (weight, or the average of your steps) get a trend line that trusts recent days more. How sure that
 * line is decides how wide the dates are. Goals you add up (kilometres this month, money in a pot) are played forward many
 * times with stretches of your own past. Without a clear direction there is no date.
 */

/** [early] and [late] hold 8 in 10 outcomes. No [late]: at the slow end it may not happen at all. */
class Eta(
    val key: String, val name: String, val state: State, val now: Double, val goal: Double,
    val likely: Int? = null, val early: Int? = null, val late: Int? = null,
    /** The day it should be done by, and how likely that is. */ val by: Int? = null, val chance: Double = NA,
    /** What it takes from here, in words. */ val need: String = "", val cat: Cat? = null,
) {
    enum class State { REACHED, DATED, FLAT, AWAY, FEW, FAR }

    val title: String get() = when (state) {
        State.REACHED -> "Reached"; State.DATED -> "Around ${near(likely!!)}"; State.FLAT -> "No clear trend yet"
        State.AWAY -> "Moving away"; State.FEW -> "Not enough days yet"; State.FAR -> "More than two years away"
    }
    val text: String get() = when (state) {
        State.DATED -> if (late != null) (if (early == late) "" else "8 in 10 chance between ${near(early!!)} and ${near(late)}.") else "${near(early!!)} at the earliest. At the slow end it may take very long."
        State.FLAT -> "Your last weeks go up and down without a direction."; State.AWAY -> "The last weeks go the other way."
        State.FEW -> "A date needs at least two weeks of values."; State.FAR -> "At this pace. A smaller goal in between may help."; State.REACHED -> ""
    }
    /** Under half: worth a word before it is too late. */
    val behind get() = by != null && chance.ok && chance < .5 && state != State.REACHED
    private fun near(d: Int) = if (abs(d - today) < 300) Fmt.dm(d) else Fmt.date(d)
    internal var today = 0
}

class Etas(private val e: Engine, private val money: Money? = null) {
    private val d = e.data; private val t = e.today
    private class Way(val s: S, val dir: Int, val scale: Double = 1.0, val night: Boolean = false)
    private val ways = mapOf(
        G.STEPS to Way(S.STEPS, 1), G.EXER to Way(S.EXER, 1), G.WATER to Way(S.WATER, 1), G.FOCUS to Way(S.FOCUS, 1), G.PROD to Way(S.PROD, 1), G.MOOD to Way(S.MOOD, 1), G.SOCIAL to Way(S.SOCIAL, 1),
        G.SLEEP_MIN to Way(S.SLEEP, 1), G.SCHOOL to Way(S.SCHOOL, 1), G.OUTSIDE to Way(S.OUTSIDE, 1), G.PC to Way(S.PC, -1), G.PHONE to Way(S.PHONE, -1), G.BED to Way(S.BED, -1, 60.0, true), G.WAKE to Way(S.WAKE, -1, 60.0),
    )

    /** For one goal, at the value it has or at one you are only thinking about. Null for goals without a date, such as calories. */
    fun of(g: GoalDef, value: Double? = d.goal(g.key, t)): Eta? {
        val v = value?.takeIf { it > 0 } ?: return null
        return (if (g.key == G.RUN) run(g, v) else if (g.key == G.WEIGHT) level(g, e[S.WEIGHT], v, 0, 6) else ways[g.key]?.let { w -> level(g, e.flatKeepLevel(w.s), v / w.scale + if (w.night && v < 720) 24 else 0, w.dir, 14) })?.also { it.today = t }
    }
    /** Goals that are set and followed, nearest date first. */
    val all: List<Eta> by lazy { GOALS.filter { d.on(it.cat) }.mapNotNull { of(it) }.sortedWith(compareBy({ it.state.ordinal.let { o -> if (o == 0) 9 else o } }, { it.likely ?: Int.MAX_VALUE })) }

    /** The average without its weekday pattern, so a weekend at the end doesn't look like a trend. */
    private fun Engine.flatKeepLevel(s: S): DoubleArray { val used = DoubleArray(n) { if (use[it]) this[s][it] else NA }; val m = avg(used.toList()); val f = flat(used); return DoubleArray(n) { f[it] + m } }

    // ---------- drifting towards something ----------
    private fun level(g: GoalDef, all: DoubleArray, goal: Double, dir0: Int, least: Int): Eta {
        val from = max(0, e.ti - WINDOW + 1); val at = (from..e.ti).filter { all[it].ok }
        fun out(s: Eta.State, now: Double, a: Int? = null, b: Int? = null, c: Int? = null) = Eta(g.key, g.label, s, now, goal, b, a, c, cat = g.cat)
        if (at.size < least || at.last() - at.first() < 13) return out(Eta.State.FEW, at.lastOrNull()?.let { all[it] } ?: NA)
        val line = Drift.fit(at.map { (it - e.ti).toDouble() }, at.map { all[it] }) ?: return out(Eta.State.FEW, NA)
        val now = line.at(0.0); val dir = if (dir0 != 0) dir0 else if (goal > now) 1 else -1
        if ((goal - now) * dir <= (if (dir0 == 0) .5 else 1e-6)) return out(Eta.State.REACHED, now)
        val r = Random(goal.toBits() xor at.size.toLong()); val days = DoubleArray(DRAWS) { line.draw(r).let { (level, slope) -> val left = (goal - level) * dir; val pace = slope * dir; if (left <= 0) 0.0 else if (pace <= 0) Double.POSITIVE_INFINITY else left / pace } }.also { it.sort() }
        val there = days.count { it.isFinite() }.toDouble() / DRAWS
        if (there < .1) return out(Eta.State.AWAY, now); if (there < .9) return out(Eta.State.FLAT, now)
        fun q(p: Double) = days[(p * (DRAWS - 1)).roundToInt()].takeIf { it <= HORIZON }?.let { t + max(1, ceil(it).toInt()) }
        return q(.5)?.let { out(Eta.State.DATED, now, q(.1), it, q(.9)) } ?: out(Eta.State.FAR, now)
    }

    // ---------- adding up ----------
    private fun run(g: GoalDef, goal: Double): Eta {
        val km = e.kmMtd[e.ti]; val dt = t.date(); val end = dt.withDayOfMonth(dt.lengthOfMonth()).ep(); val left = goal - km
        // today still counts as long as nothing was run
        val open = if (e[S.RUN][e.ti].ok) 0 else 1; val days = end - t + open
        val need = if (left <= 0) "" else if (days <= 0) "" else "${Fmt.n1(left / days * min(7, days))} km ${if (days >= 7) "a week" else "in the $days ${if (days == 1) "day" else "days"} left"} gets you there."
        fun out(s: Eta.State, a: Int? = null, b: Int? = null, c: Int? = null, p: Double = NA) = Eta(g.key, g.label, s, km, goal, b, a, c, end, p, need, g.cat)
        if (left <= 0) return out(Eta.State.REACHED)
        val past = (max(0, e.ti - WINDOW + 1) until e.ti + 1 - open).map { e[S.RUN][it].orNull() ?: 0.0 }; if (past.size < 14) return out(Eta.State.FEW)
        val first = t + 1 - open; val r = play(past, left, 7, first, goal.toBits()); val p = r.count { it <= end }.toDouble() / r.size
        return dated(r, { a, b, c -> out(Eta.State.DATED, a, b, c, p) }) { out(if (past.sum() == 0.0) Eta.State.FLAT else Eta.State.FAR, p = p) }
    }

    fun pot(p: Pot, saved: Double, moves: List<Pair<Int, Double>>): Eta? {
        val goal = p.target ?: return null; val left = goal - saved
        val need = if (left <= 0 || p.by == null || p.by <= t) "" else "${Fmt.n0(ceil(left / max(1.0, (p.by - t) / 30.4)))} lei a month gets you there by ${Fmt.date(p.by)}."
        fun out(s: Eta.State, a: Int? = null, b: Int? = null, c: Int? = null, x: Double = NA) = Eta("pot:" + p.id, p.name, s, saved, goal, b, a, c, p.by, x, need, Cat.FIN).also { it.today = t }
        if (left <= 0) return out(Eta.State.REACHED)
        val start = moves.minOfOrNull { it.first } ?: return out(Eta.State.FLAT); val from = max(start, t - 179); val n = t - from + 1; if (n < 14) return out(Eta.State.FEW)
        // whole months of the past, so one deposit a month stays one deposit a month
        val len = max(n, 30); val by = DoubleArray(len); moves.forEach { (d, a) -> if (d in from..t) by[d - from + len - n] += a }
        if (by.sum() <= 0) return out(Eta.State.FLAT)
        val r = play(by.toList(), left, 30, t + 1, goal.toBits()); return dated(r, { a, b, c -> out(Eta.State.DATED, a, b, c, p.by?.let { x -> r.count { it <= x }.toDouble() / r.size } ?: NA) }) { out(Eta.State.FAR) }
    }

    /** Plays the future many times with stretches of [block] days from the past, and says on which day each one arrives. */
    private fun play(past: List<Double>, left: Double, block: Int, first: Int, seed: Long): IntArray {
        val r = Random(seed); val spots = max(1, past.size - block + 1)
        return IntArray(DRAWS) { var sum = 0.0; var day = 0; while (sum < left - 1e-9 && day <= HORIZON) { val at = r.nextInt(spots); for (k in 0 until min(block, past.size)) { sum += past[at + k]; if (sum >= left - 1e-9) break; day++ } }; if (day > HORIZON) Int.MAX_VALUE else first + day }.also { it.sort() }
    }
    private fun dated(r: IntArray, yes: (Int, Int, Int?) -> Eta, no: () -> Eta): Eta {
        fun q(p: Double) = r[(p * (r.size - 1)).roundToInt()].takeIf { it != Int.MAX_VALUE }
        val b = q(.5) ?: return no()
        return yes(q(.1)!!, b, q(.9))
    }

    companion object { const val WINDOW = 60; const val DRAWS = 1000; const val HORIZON = 730 }
}

/** A trend that trusts recent days more: a day counts half as much as one 25 days later. */
class Drift private constructor(private val mid: Double, private val mean: Double, val slope: Double, private val sdMean: Double, private val sdSlope: Double) {
    fun at(x: Double) = mean + slope * (x - mid)
    /** One plausible trend: today's level and its change per day. */
    fun draw(r: Random): Pair<Double, Double> { val b = slope + sdSlope * r.nextGaussian(); return mean + sdMean * r.nextGaussian() - b * mid to b }

    companion object {
        fun fit(x: List<Double>, y: List<Double>): Drift? {
            val w = x.map { .5.pow(-it / 25) }; val sum = w.sum(); val mx = x.indices.sumOf { w[it] * x[it] } / sum; val my = y.indices.sumOf { w[it] * y[it] } / sum
            val sxx = x.indices.sumOf { w[it] * (x[it] - mx).pow(2) }; if (sxx <= 0) return null
            val b = x.indices.sumOf { w[it] * (x[it] - mx) * (y[it] - my) } / sxx; val res = x.indices.map { y[it] - my - b * (x[it] - mx) }
            val eff = sum * sum / w.sumOf { it * it }; if (eff <= 3) return null; val noise = x.indices.sumOf { w[it] * res[it].pow(2) } / sum * eff / (eff - 2)
            // days that resemble the one before tell less than they seem to
            val near = x.indices.filter { it > 0 && x[it] - x[it - 1] <= 3 }; val rho = if (near.size < 8) .2 else pearson(near.map { res[it - 1] }, near.map { res[it] }).let { if (it.ok) (it + .05).coerceIn(0.0, .85) else 0.0 }
            val more = (1 + rho) / (1 - rho)
            // a pace also changes by itself, so the future is less certain than the fit
            return Drift(mx, my, b, sqrt(noise / eff * more), sqrt(noise * more * x.indices.sumOf { w[it].pow(2) * (x[it] - mx).pow(2) } / (sxx * sxx) + (LIFE * b).pow(2)))
        }
        private const val LIFE = .3
    }
}

// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

data class Fc(val s: S, val value: Double, val lo: Double, val hi: Double, val model: String, val conf: String, val pRed: Double, val rmse: Double, val skill: Double, val n: Int,
              val candidates: List<Triple<String, Double, Double>>, val analog: Double, val driver: String, val back: List<Triple<Int, Double, Double>>, val monthSoFar: Double, val monthEnd: Double, val yearSoFar: Double, val yearEnd: Double, val level: Double, val reach: String, val steps: List<Double>)
data class Outlook(val date: Int, val value: Double, val lo: Double, val hi: Double, val event: Event?)

/** Port of the Forecasts tab: four models tested on the last 60 days, the most accurate one is used. */
class Forecasts(val e: Engine) {
    private val days = DoubleArray(e.n) { it.toDouble() }
    val series = listOf(S.LIFE) + Cat.entries.map { S.of(it) } + listOf(S.MOOD, S.PROD, S.SLEEP)
    val all: Map<S, Fc> by lazy { series.associateWith { make(it) } }
    operator fun get(s: S) = all.getValue(s)

    private class Reg(val a: Double, val b1: Double, val b2: Double)
    private fun fit(x1: DoubleArray, x2: DoubleArray, y: DoubleArray, until: Int): Reg? { // rows i -> y[i+1]
        val r = (0 until min(until, e.n - 1)).filter { x1[it].ok && x2[it].ok && y[it + 1].ok }; val n = r.size.toDouble(); if (n < 20) return null
        val s1 = r.sumOf { x1[it] }; val s2 = r.sumOf { x2[it] }; val sy = r.sumOf { y[it + 1] }
        val c11 = r.sumOf { x1[it] * x1[it] } - s1 * s1 / n; val c22 = r.sumOf { x2[it] * x2[it] } - s2 * s2 / n; val c12 = r.sumOf { x1[it] * x2[it] } - s1 * s2 / n
        val c1y = r.sumOf { x1[it] * y[it + 1] } - s1 * sy / n; val c2y = r.sumOf { x2[it] * y[it + 1] } - s2 * sy / n
        val det = c11 * c22 - c12 * c12; if (abs(det) <= 1e-9) return null
        val b1 = (c1y * c22 - c2y * c12) / det; val b2 = (c2y * c11 - c1y * c12) / det; return Reg((sy - b1 * s1 - b2 * s2) / n, b1, b2)
    }

    private fun make(s: S): Fc {
        val (lo, hi) = when (s) { S.MOOD, S.PROD -> 1.0 to 10.0; S.SLEEP -> 0.0 to 24.0; else -> 0.0 to 100.0 }
        fun c(v: Double) = clamp(v, lo, hi)
        val y = DoubleArray(e.n) { if (e.logged[it]) e[s][it] else NA }; val n = e.n
        val lev = DoubleArray(n + 1) { NA }; val tr = DoubleArray(n + 1) { NA }
        for (i in 0 until n) {
            val pl = if (i > 0) lev[i - 1] else NA; val pt = if (i > 0) tr[i - 1] else NA
            if (pl.ok) { if (y[i].ok) { lev[i] = .3 * y[i] + .7 * (pl + .9 * pt); tr[i] = .1 * (lev[i] - pl) + .9 * .9 * pt } else { lev[i] = pl; tr[i] = pt } }
            else if (y[i].ok) { lev[i] = y[i]; tr[i] = 0.0 }
        }
        fun slice(i: Int, k: Int) = (max(0, i - k) until i)
        fun base(i: Int, w: Int = Fmt.wd(e.first + i)): Double { val r = slice(i, 56).filter { y[it].ok }; if (r.size < 3) return NA
            return avg(r.filter { e.wd[it] == w }.map { y[it] }).orNull() ?: avg(slice(i, 28).map { y[it] }) }
        fun trend(i: Int, at: Int = i): Double { val r = slice(i, 28).filter { y[it].ok }; if (r.size < 7) return NA; val f = slope(r.map { days[it] }, r.map { y[it] }) ?: return NA; return c(f.first * at + f.second) }
        fun holt(i: Int) = if (i > 0 && lev[i - 1].ok) c(lev[i - 1] + .9 * tr[i - 1]) else NA
        val x1 = if (s == S.SLEEP) e[S.SCREEN] else e[S.SLEEP]
        val useReg = s in listOf(S.LIFE, S.MOOD, S.PROD, S.SLEEP)
        val rt = if (useReg) fit(x1, y, y, e.ti - 60) else null; val rf = if (useReg) fit(x1, y, y, n) else null
        fun reg(i: Int, r: Reg?) = if (r != null && i > 0 && x1[i - 1].ok && y[i - 1].ok) c(r.a + r.b1 * x1[i - 1] + r.b2 * y[i - 1]) else NA
        val names = listOf("Weekday baseline", "Trend line", "Smoothing", "Regression")
        val win = max(0, n - 60) until n
        val preds = listOf<(Int) -> Double>({ base(it) }, { trend(it) }, { holt(it) }, { reg(it, rt) }).map { f -> win.associateWith { if (y[it].ok) f(it) else NA } }
        val errs = preds.map { p -> win.mapNotNull { i -> p.getValue(i).orNull()?.let { y[i] - it } } }
        val rm = errs.map { if (it.size < 5) NA else sqrt(it.sumOf { q -> q * q } / it.size) }
        val best = (0..3).filter { rm[it].ok && errs[it].size >= 10 }.minByOrNull { rm[it] } ?: 0
        val next = listOf(base(n), trend(n), holt(n), reg(n, rf))
        val v = next[best].orNull() ?: next[2].orNull() ?: next[0]
        val rmse = rm[best].orNull() ?: sd(y.asIterable())
        val skill = if (rm[0].ok && rm[0] > 0 && rmse.ok) 1 - rmse / rm[0] else NA
        val cnt = y.count { it.ok }; val ne = errs[best].size
        val conf = if (cnt < 14) "Low" else if (ne >= 30 && (skill.orNull() ?: 0.0) >= .1) "High" else if (ne >= 14) "Medium" else "Low"
        val red = when (s) { S.MOOD, S.PROD -> 2.5; S.SLEEP -> (e.data.goal(G.SLEEP_MIN, e.today) ?: 8.0) - 2.25; else -> .5 * e.data.num("t_" + if (s == S.LIFE) "LIFE" else s.cat!!.name) }
        // analog days
        var analog = NA
        if ((s == S.LIFE || s == S.MOOD) && y[e.ti].ok) {
            val sy = sd(y.asIterable()); val sl = e[S.SLEEP]; val sc = e[S.SCREEN]; val ssl = sd(sl.asIterable()); val ssc = sd(sc.asIterable())
            if (sy.ok && sy > 0) { fun q(a: DoubleArray, i: Int, sdv: Double) = if (a[i].ok && a[e.ti].ok && sdv.ok && sdv > 0) ((a[i] - a[e.ti]) / sdv).pow(2) else 1.0
                val l = (0 until e.ti).filter { y[it].ok && y[it + 1].ok }.map { sqrt(((y[it] - y[e.ti]) / sy).pow(2) + q(sl, it, ssl) + q(sc, it, ssc)) to y[it + 1] }.sortedBy { it.first }
                if (l.size >= 10) analog = c(avg(l.take(10).map { it.second })) }
        }
        val driver = if (rf == null) "" else if (s == S.SLEEP) "Each extra hour of screen time today goes with ${Fmt.signed(rf.b1 * 60)} min of sleep tomorrow." else "Each extra hour of sleep today goes with ${Fmt.signed(rf.b1)} ${if (s == S.LIFE) "points" else ""} tomorrow.".replace("  ", " ")
        // projections
        val t = e.today.date(); val dimLeft = t.lengthOfMonth() - t.dayOfMonth; val yearLeft = t.lengthOfYear() - t.dayOfYear
        fun sofar(k: Int) = (max(0, n - k) until n).filter { e.use[it] && e[s][it].ok }.map { e[s][it] }
        fun proj(k: Int, left: Int, rest: Double): Double { val r = sofar(k); return if (r.isEmpty()) NA else (r.sum() + (rest.orNull() ?: avg(r)) * left) / (r.size + left) }
        val l30 = (max(0, n - 30) until n).filter { e[s][it].ok }
        val lvl = if (l30.size < 10) NA else slope(l30.map { days[it] }, l30.map { e[s][it] })?.let { c(it.second + it.first * (n - 1 + yearLeft)) } ?: NA
        val tg = if (s == S.LIFE || (s.cat != null && s == S.of(s.cat))) e.data.num("t_" + if (s == S.LIFE) "LIFE" else s.cat!!.name) else NA
        val reach = if (!tg.ok || !lev[n - 1].ok) "" else if (lev[n - 1] >= tg) "Already there" else if (tr[n - 1] <= .01) "Not on current trend" else ((tg - lev[n - 1]) / tr[n - 1]).let { if (it > 730) "Over 2 years" else Fmt.date(e.today + it.toInt()) }
        val steps = (1..7).map { k -> when (best) {
            0 -> avg(slice(n, 56).filter { e.wd[it] == Fmt.wd(e.today + k) }.map { y[it] }).orNull() ?: next[0]
            1 -> trend(n, n - 1 + k)
            else -> if (k == 1) v else if (lev[n - 1].ok) c(lev[n - 1] + tr[n - 1] * .9 * (1 - .9.pow(k)) / .1) else NA } }
        return Fc(s, v, if (rmse.ok) c(v - 1.2816 * rmse) else NA, if (rmse.ok) c(v + 1.2816 * rmse) else NA, names[best], conf, if (v.ok && rmse.ok && rmse > 0) normCdf(red, v, rmse) else NA, rmse, skill, ne,
            names.indices.filter { it < 3 || useReg }.map { Triple(names[it], next[it], rm[it]) }, analog, driver,
            win.filter { y[it].ok && preds[best].getValue(it).ok }.map { Triple(e.date(it), preds[best].getValue(it), y[it]) }, avg(sofar(t.dayOfMonth)), proj(t.dayOfMonth, dimLeft, v), avg(sofar(t.dayOfYear)), proj(t.dayOfYear, yearLeft, avg(l30.map { e[s][it] })), lvl, reach, steps)
    }

    val hasEnough get() = e.daysLogged >= 14
    /** Next seven days from the chosen model (smoothing carries regression past day one). */
    fun outlook(s: S): List<Outlook> {
        val f = this[s]; val mx = if (s == S.MOOD || s == S.PROD) 10.0 else if (s == S.SLEEP) 24.0 else 100.0; val r = 1.2816 * f.rmse
        return f.steps.mapIndexed { k, v -> val d = e.today + k + 1
            Outlook(d, v, clamp(v - r, 0.0, mx), clamp(v + r, 0.0, mx), e.data.events.firstOrNull { it.start <= d && (it.end ?: Int.MAX_VALUE) >= d }) }
    }
    val risks by lazy { (listOf(S.LIFE) + Cat.entries.map { S.of(it) }).map { this[it] } }
}

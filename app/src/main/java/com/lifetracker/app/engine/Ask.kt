package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Questions to your own days: how is one thing on days when another one is at least this much? Two averages, and whether chance could do the same.
 */

/** Days split in two by one thing, and what another thing was like in each half. [dots]: both values and the day. */
class Reply(val dots: List<Triple<Double, Double, Int>>, val cut: Double, val yes: Double, val no: Double, val nYes: Int, val nNo: Int, val p: Double, /** How many different splits were tried on this question. */ val looks: Int = 1) {
    val diff get() = yes - no
    val solid get() = p <= bar(looks)
    val few get() = min(nYes, nNo) < 8
}
/** Whoever moves the split until it fits finds something sooner or later, so every further try raises the bar. Neighbouring splits share most of their days, so the bar rises with the root. */
fun bar(looks: Int) = .05 / sqrt(looks.coerceAtLeast(1).toDouble()) / (if (looks > 3) 1.5 else 1.0)
/**
 * Null when one side of the split is empty. [a] and [b] hold a value for each day of the engine; [lag] 1 looks at the day after; [days]: 0 all, 1 weekdays, 2 weekends.
 * Weekdays and seasons are taken out before chance is asked, so weekends and springs can't fake an answer.
 */
fun Engine.ask(a: DoubleArray, b: DoubleArray, cut: Double, lag: Int = 0, range: IntRange = first..today, days: Int = 0, looks: Int = 1): Reply? {
    fun fits(d: Int) = d in range && (days == 0 || (Fmt.wd(d) > 5) == (days == 2))
    val i = (0 until n - lag).filter { use[it] && use[it + lag] && fits(date(it)) && a[it].ok && b[it + lag].ok }; val dots = i.map { Triple(a[it], b[it + lag], date(it)) }
    val (y, z) = dots.partition { it.first >= cut - 1e-9 }; if (y.isEmpty() || z.isEmpty()) return null
    val x = DoubleArray(n) { NA }; val v = DoubleArray(n) { NA }; i.forEach { x[it] = if (a[it] >= cut - 1e-9) 1.0 else 0.0; v[it + lag] = b[it + lag] }
    val t = if (y.size < 3 || z.size < 3) null else linkOf(unseason(x), calm(v), lag)
    return Reply(dots, cut, avg(y.map { it.second }), avg(z.map { it.second }), y.size, z.size, t?.p ?: 1.0, looks)
}

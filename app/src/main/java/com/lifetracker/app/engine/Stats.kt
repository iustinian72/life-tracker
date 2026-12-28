package com.lifetracker.app.engine

import kotlin.math.*

/** What a statistician would ask about a column of numbers. */
class Spread(val n: Int, val mean: Double, val sd: Double, val median: Double, val q1: Double, val q3: Double, val min: Double, val max: Double, /** Change per day over the values given, by least squares. */ val slope: Double, /** How much a day resembles the one before, -1 to 1. */ val lag1: Double) { val cv get() = if (mean == 0.0) NA else sd / abs(mean); val se get() = if (n < 2) NA else sd / sqrt(n.toDouble()) }
fun spreadOf(a: List<Double>): Spread? { val v = a.filter { it.ok }; if (v.size < 3) return null; val m = avg(v); val s = sqrt(v.sumOf { (it - m) * (it - m) } / (v.size - 1)); val at = a.indices.filter { a[it].ok }
    val pairs = at.filter { it > 0 && a[it - 1].ok }.map { a[it - 1] to a[it] }; val lag = if (pairs.size < 8) NA else pearson(pairs.map { it.first }, pairs.map { it.second })
    return Spread(v.size, m, s, pctl(v, .5), pctl(v, .25), pctl(v, .75), v.min(), v.max(), slope(at.map { it.toDouble() }, at.map { a[it] })?.first ?: NA, lag) }
fun pearson(x: List<Double>, y: List<Double>): Double { val a = avg(x); val b = avg(y); var p = 0.0; var q = 0.0; var r = 0.0; for (i in x.indices) { val u = x[i] - a; val w = y[i] - b; p += u * w; q += u * u; r += w * w }; return if (q <= 0 || r <= 0) NA else (p / sqrt(q * r)).coerceIn(-1.0, 1.0) }

/** How sure a correlation is: its 95% interval (Fisher) and the two-sided p-value, one test at a time. Days that follow each other are not fully independent, so the real p is somewhat larger. */
class Sure(val lo: Double, val hi: Double, val p: Double) { val pText get() = if (p < .001) "p < 0.001" else "p = " + ((p * 1000).roundToInt() / 1000.0).toString().padEnd(5, '0') }
fun sureOf(r: Double, n: Int): Sure? = sureOf(r, n.toDouble(), LOST_RAW)
/** The same with fewer independent days than were logged. */
fun sureOf(r: Double, eff: Double, lost: Double): Sure? { if (!r.ok || eff - lost < 1) return null; val c = r.coerceIn(-.9999, .9999); val z = .5 * ln((1 + c) / (1 - c)); val e = 1 / sqrt(eff - lost); fun back(q: Double) = tanh(q)
    return Sure(back(z - 1.96 * e), back(z + 1.96 * e), (2 * (1 - phi(abs(z) / e))).coerceIn(0.0, 1.0)) }
/** Area under the normal curve up to x. */
fun phi(x: Double): Double { val t = 1 / (1 + .2316419 * abs(x)); val d = .3989422804014327 * exp(-x * x / 2); val q = d * t * (.319381530 + t * (-.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429)))); return if (x >= 0) 1 - q else q }

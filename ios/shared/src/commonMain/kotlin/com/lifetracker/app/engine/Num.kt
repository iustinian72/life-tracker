// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

const val NA = Double.NaN
val Double.ok get() = !isNaN()
fun Double.orNull() = if (isNaN()) null else this
fun Double?.na() = this ?: NA
fun clamp(v: Double, lo: Double = 0.0, hi: Double = 100.0) = if (v.isNaN()) NA else max(lo, min(hi, v))

fun Iterable<Double>.valid() = filter { !it.isNaN() }
fun avg(l: Iterable<Double>): Double { var s = 0.0; var n = 0; for (v in l) if (!v.isNaN()) { s += v; n++ }; return if (n == 0) NA else s / n }
fun avg(vararg v: Double) = avg(v.asIterable())
fun sd(l: Iterable<Double>): Double {
    val v = l.valid(); if (v.size < 2) return NA
    val m = v.sum() / v.size; return sqrt(v.sumOf { (it - m) * (it - m) } / (v.size - 1))
}
fun slope(x: List<Double>, y: List<Double>): Pair<Double, Double>? { // slope, intercept
    val p = x.zip(y).filter { it.first.ok && it.second.ok }; if (p.size < 2) return null
    val mx = p.sumOf { it.first } / p.size; val my = p.sumOf { it.second } / p.size
    val sxx = p.sumOf { (it.first - mx).pow(2) }; if (sxx == 0.0) return null
    val b = p.sumOf { (it.first - mx) * (it.second - my) } / sxx; return b to my - b * mx
}
fun corr(x: DoubleArray, y: DoubleArray, lag: Int = 0): Pair<Double, Int> {
    var n = 0; var sx = 0.0; var sy = 0.0; var sxx = 0.0; var syy = 0.0; var sxy = 0.0
    for (i in 0 until x.size - lag) { val a = x[i]; val b = y[i + lag]; if (a.isNaN() || b.isNaN()) continue
        n++; sx += a; sy += b; sxx += a * a; syy += b * b; sxy += a * b }
    if (n < 3) return NA to n
    val d = sqrt(max(0.0, n * sxx - sx * sx)) * sqrt(max(0.0, n * syy - sy * sy))
    return (if (d < 1e-9) NA else (n * sxy - sx * sy) / d) to n
}
/** Excel PERCENTILE.INC */
fun pctl(l: List<Double>, p: Double): Double {
    val s = l.valid().sorted(); if (s.isEmpty()) return NA
    val k = p * (s.size - 1); val i = floor(k).toInt(); return if (i + 1 < s.size) s[i] + (k - i) * (s[i + 1] - s[i]) else s[i]
}
fun median(l: List<Double>) = pctl(l, .5)
fun normCdf(x: Double, m: Double, s: Double): Double {
    val z = (x - m) / s / sqrt(2.0); val t = 1 / (1 + 0.5 * abs(z))
    val r = t * exp(-z * z - 1.26551223 + t * (1.00002368 + t * (.37409196 + t * (.09678418 + t * (-.18628806 + t * (.27886807 + t * (-1.13520398 + t * (1.48851587 + t * (-.82215223 + t * .17087277)))))))))
    return if (z >= 0) 1 - r / 2 else r / 2
}

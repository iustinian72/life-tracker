package com.lifetracker.app.engine

import kotlin.math.*

/** The middle of the night on workdays and on free days, in hours after midnight, over the last 60 days. */
class Rhythm(val work: Double, val free: Double, val nights: Int) { /** Hours the free nights sit later than the others. */ val gap get() = free - work }

/** Null until there are 8 workday nights and 3 weekend nights. A night belongs to the day it ends on. */
fun rhythm(e: Engine): Rhythm? { val mid = (max(0, e.ti - 59)..e.ti).mapNotNull { i -> val w = e[S.WAKE][i]; val s = e[S.SLEEP][i]; if (!w.ok || !s.ok || s <= 0) null else i to (w - s / 2).let { if (it > 12) it - 24 else it } }
    val (f, w) = mid.partition { e.wd[it.first] >= 6 }; return if (w.size < 8 || f.size < 3) null else Rhythm(w.map { it.second }.average(), f.map { it.second }.average(), mid.size) }

/** Two periods side by side: only what both of them have, biggest change for the better first. */
class Pairing(val s: S, val now: Double, val then: Double, /** Share, counted so that up is better. */ val better: Double)
fun compare(a: Period, b: Period, stats: List<S>): List<Pairing> = stats.mapNotNull { s -> val x = a.avgs[s.ordinal]; val y = b.avgs[s.ordinal]; if (!x.ok || !y.ok) null else Pairing(s, x, y, if (s.dir == 0) 0.0 else if (x == y) 0.0 else s.dir * (x - y) / max(abs(y), 1e-9)) }.sortedByDescending { it.better }

package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Goals that adjust themselves. Every two weeks such a goal moves towards what you reach on every second day, a tenth at most, up or down.
 * Food, weight and sleep are left out on purpose: nobody should be pushed down there by a program.
 */
/** Goals that can do it, with the step they move in, the lowest and the highest they go, and whether less is better. */
class FlexRule(val key: String, val step: Double, val low: Double, val high: Double, val less: Boolean, val of: (DayLog) -> Double?)
val FLEX = listOf(
    FlexRule(G.STEPS, 500.0, 2000.0, 20000.0, false) { it.steps },
    FlexRule(G.EXER, .25, .25, 2.0, false) { d -> if (d.isEmpty) null else ((d.workoutMin ?: 0) + (d.runMin ?: 0.0)) / 60 },
    FlexRule(G.SCHOOL, .25, .25, 6.0, false) { d -> d.school?.let { it / 60.0 } },
    FlexRule(G.OUTSIDE, .25, .25, 6.0, false) { d -> d.outside?.let { it / 60.0 } },
    FlexRule(G.PHONE, .25, .5, 8.0, true) { d -> d.phone?.let { it / 60.0 } })
const val FLEX_DAYS = 14
fun flexRule(k: String) = FLEX.firstOrNull { it.key == k }
fun AppData.flexes(k: String) = nums["flex_$k"] == 1.0

/** What [k] should be from today on, or null while it stays. Needs ten known days since four weeks ago, and two weeks since the last change. */
fun AppData.flexed(r: FlexRule, today: Int): Double? { val cur = goal(r.key, today) ?: return null; val since = goals[r.key]?.filter { it.date <= today }?.maxOfOrNull { it.date } ?: 0
    if (today - since < FLEX_DAYS) return null; val v = (today - 28 until today).mapNotNull { d -> days[d]?.let(r.of) }.sorted(); if (v.size < 10) return null
    val mid = if (v.size % 2 == 1) v[v.size / 2] else (v[v.size / 2 - 1] + v[v.size / 2]) / 2; val way = max(cur * .1, r.step); fun near(x: Double) = round(x / r.step) * r.step
    val to = near(mid.coerceIn(cur - way, cur + way)).coerceIn(min(r.low, cur), max(r.high, cur)); return to.takeIf { abs(it - cur) >= r.step * .99 } }

/** All goals that move today, as they are kept. The same days give the same goals on the phone and on the PC. */
fun AppData.flex(today: Int): Map<String, Double> = FLEX.filter { flexes(it.key) && on(GOALS.first { g -> g.key == it.key }.cat) }.mapNotNull { r -> flexed(r, today)?.let { r.key to it } }.toMap()

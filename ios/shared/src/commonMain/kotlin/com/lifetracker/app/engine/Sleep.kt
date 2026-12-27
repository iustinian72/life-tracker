// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

/** The app opens for real on this day. */
val LOCK = day(2027, 1, 1)

/** What the phone knows about one day. Bed and wake are minutes after midnight. */
data class PhoneDay(val steps: Double? = null, val bed: Int? = null, val wake: Int? = null, val kcal: Double? = null, val protein: Double? = null, val carbs: Double? = null, val fats: Double? = null, val water: Double? = null, /** Minutes with an app in front. */ val phone: Int? = null)

/** Fills blanks and refreshes earlier imports. A value typed by hand always wins. */
fun merge(l: DayLog, p: PhoneDay): DayLog { var r = l
    if (p.steps != null && p.steps > 0 && (l.steps == null || "steps" in l.auto)) r = r.copy(steps = p.steps, auto = r.auto + "steps")
    if (p.bed != null && p.wake != null && (l.bed == null && l.wake == null || "sleep" in l.auto)) r = r.copy(bed = p.bed, wake = p.wake, auto = r.auto + "sleep")
    if (listOfNotNull(p.kcal, p.protein, p.carbs, p.fats).any { it > 0 } && (l.kcal == null && l.protein == null && l.carbs == null && l.fats == null || "food" in l.auto)) r = r.copy(kcal = p.kcal, protein = p.protein, carbs = p.carbs, fats = p.fats, auto = r.auto + "food")
    if (p.water != null && p.water > 0 && (l.water == null || "water" in l.auto)) r = r.copy(water = p.water, auto = r.auto + "water")
    if (p.phone != null && (l.phone == null || "phone" in l.auto)) r = r.copy(phone = p.phone, auto = r.auto + "phone")
    return r }

/** Sleep sessions to nights. Times are local minutes since the epoch day 0. Pieces less than 90 minutes apart are one sleep, the longest one that ends on a day is its night, and naps are left out. */
fun nights(s: List<Pair<Long, Long>>): Map<Int, Pair<Int, Int>> { val runs = ArrayList<LongArray>()
    s.filter { it.second > it.first }.sortedBy { it.first }.forEach { (a, b) -> val l = runs.lastOrNull(); if (l != null && a - l[1] < 90) l[1] = max(l[1], b) else runs += longArrayOf(a, b) }
    fun five(x: Long) = floorMod((x / 5.0).roundToLong() * 5, 1440L).toInt()
    return runs.filter { it[1] - it[0] in 120..960 }.groupBy { floorDiv(it[1], 1440L).toInt() }.mapValues { (_, l) -> l.maxByOrNull { it[1] - it[0] }!!.let { five(it[0]) to five(it[1]) } } }

package com.lifetracker.app.engine

import kotlin.math.*

/** The app opens for real on this day. */
val LOCK = day(2027, 1, 1)

/** What the phone knows about one day. Bed and wake are minutes after midnight. */
data class PhoneDay(val steps: Double? = null, val bed: Int? = null, val wake: Int? = null, val kcal: Double? = null, val protein: Double? = null, val carbs: Double? = null, val fats: Double? = null, val water: Double? = null, /** Kilograms. */ val weight: Double? = null, /** Workouts of the day and their minutes together. */ val sport: List<String> = emptyList(), val sportMin: Int? = null, /** Minutes with an app in front. */ val phone: Int? = null, /** Beats a minute at rest. */ val heart: Double? = null)
/** Resting heart rate lives in a tracker of this name, so it has a history and links without a place in any score. */
const val HEART = "restheart"
fun heartTracker(today: Int) = Tracker(HEART, "Resting heart rate", "number", "bpm", 0, false, 3, today)

/** Fills blanks and refreshes earlier imports. A value typed by hand always wins. */
fun merge(l: DayLog, p: PhoneDay): DayLog { var r = l
    if (p.steps != null && p.steps > 0 && (l.steps == null || "steps" in l.auto)) r = r.copy(steps = p.steps, auto = r.auto + "steps")
    if (p.bed != null && p.wake != null && (l.bed == null && l.wake == null || "sleep" in l.auto)) r = r.copy(bed = p.bed, wake = p.wake, auto = r.auto + "sleep")
    if (listOfNotNull(p.kcal, p.protein, p.carbs, p.fats).any { it > 0 } && (l.kcal == null && l.protein == null && l.carbs == null && l.fats == null || "food" in l.auto)) r = r.copy(kcal = p.kcal, protein = p.protein, carbs = p.carbs, fats = p.fats, auto = r.auto + "food")
    if (p.water != null && p.water > 0 && (l.water == null || "water" in l.auto)) r = r.copy(water = p.water, auto = r.auto + "water")
    if (p.weight != null && p.weight > 0 && (l.weight == null || "weight" in l.auto)) r = r.copy(weight = p.weight, auto = r.auto + "weight")
    if (p.sportMin != null && p.sportMin > 0 && (!l.workout && l.workoutType.isBlank() && l.workoutMin == null || "sport" in l.auto)) r = r.copy(workout = true, workoutType = p.sport.distinct().take(4).joinToString(" + "), workoutMin = p.sportMin.coerceAtMost(1439), auto = r.auto + "sport")
    if (p.phone != null && (l.phone == null || "phone" in l.auto)) r = r.copy(phone = p.phone, auto = r.auto + "phone")
    if (p.heart != null && p.heart in 25.0..150.0 && (HEART !in l.own || "heart" in l.auto)) r = r.copy(own = r.own + (HEART to p.heart), auto = r.auto + "heart")
    return r }

/** Sleep sessions to nights. Times are local minutes since the epoch day 0. Pieces less than 90 minutes apart are one sleep, the longest one that ends on a day is its night, and naps are left out. */
fun nights(s: List<Pair<Long, Long>>): Map<Int, Pair<Int, Int>> { val runs = ArrayList<LongArray>()
    s.filter { it.second > it.first }.sortedBy { it.first }.forEach { (a, b) -> val l = runs.lastOrNull(); if (l != null && a - l[1] < 90) l[1] = max(l[1], b) else runs += longArrayOf(a, b) }
    fun five(x: Long) = Math.floorMod((x / 5.0).roundToLong() * 5, 1440L).toInt()
    return runs.filter { it[1] - it[0] in 120..960 }.groupBy { Math.floorDiv(it[1], 1440L).toInt() }.mapValues { (_, l) -> l.maxByOrNull { it[1] - it[0] }!!.let { five(it[0]) to five(it[1]) } } }

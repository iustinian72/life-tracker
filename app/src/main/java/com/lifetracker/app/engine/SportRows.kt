package com.lifetracker.app.engine

import kotlin.math.*

/** One sport over everything logged. Minutes of a day with several sports are shared equally between them. */
class SportRow(val name: String, val days: Int, val min: Int, val usual: Int?, val longest: Int?, val last: Int, val last30: Int, /** 1 to 7, once a sport has five days. */ val weekday: Int?)

fun sportRows(e: Engine): List<SportRow> { val by = LinkedHashMap<String, ArrayList<Int>>(); for (i in 0 until e.n) e.data.days[e.date(i)]?.workouts?.distinct()?.forEach { by.getOrPut(it) { ArrayList() } += i }
    return by.map { (t, ix) -> fun l(i: Int) = e.data.days.getValue(e.date(i))
        val alone = ix.filter { l(it).workouts.distinct().size == 1 }.mapNotNull { l(it).workoutMin?.takeIf { m -> m > 0 } }
        SportRow(t, ix.size, ix.sumOf { (l(it).workoutMin ?: 0).toDouble() / l(it).workouts.distinct().size }.roundToInt(), if (alone.isEmpty()) null else median(alone.map { it.toDouble() }).roundToInt(), alone.maxOrNull(), e.date(ix.last()), ix.count { it > e.ti - 30 }, if (ix.size < 5) null else ix.groupingBy { e.wd[it] }.eachCount().maxWithOrNull(compareBy({ it.value }, { -it.key }))?.key) }
        .sortedWith(compareByDescending<SportRow> { it.days }.thenByDescending { it.last }) }

/** How long these sports usually take: the middle of the last 12 days with exactly them, in steps of 5 minutes. Needs two such days. */
fun usualMinutes(days: Map<Int, DayLog>, day: Int, sports: List<String>): Int? { val s = sports.toSet(); if (s.isEmpty()) return null; val l = (day - 1 downTo day - 365).asSequence().mapNotNull { days[it] }.filter { it.workouts.toSet() == s }.mapNotNull { it.workoutMin?.takeIf { m -> m > 0 } }.take(12).map { it.toDouble() }.toList(); return if (l.size < 2) null else maxOf(5, (median(l) / 5).roundToInt() * 5) }

/** The list with what was done most in the last 60 days first. Everything else keeps its place. */
fun byUse(list: List<String>, days: Map<Int, DayLog>, today: Int): List<String> { val n = (today - 59..today).mapNotNull { days[it] }.flatMap { it.workouts }.groupingBy { it }.eachCount(); return list.sortedByDescending { n[it] ?: 0 } }

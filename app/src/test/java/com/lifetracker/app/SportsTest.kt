package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class SportsTest {
    private fun w(s: String, m: Int?) = DayLog(workout = true, workoutType = s, workoutMin = m)
    private val d = LOCK + 40
    @Test fun rowsAddUp() { val days = mapOf(d - 40 to w("Yoga", 60), d - 7 to w("Yoga", 30), d - 3 to w("Yoga + Tennis", 90), d to w("Tennis", null)); val r = sportRows(Engine(AppData(start = LOCK, days = days), d)).associateBy { it.name }
        r.getValue("Yoga").let { assertEquals(3, it.days); assertEquals(135, it.min); assertEquals(45, it.usual); assertEquals(60, it.longest); assertEquals(d - 3, it.last); assertEquals(2, it.last30); assertNull(it.weekday) }
        r.getValue("Tennis").let { assertEquals(2, it.days); assertEquals(45, it.min); assertNull(it.usual); assertNull(it.longest) }
        assertEquals("time is never counted twice", 180, r.values.sumOf { it.min }) }
    @Test fun weekdayNeedsFiveDays() { fun r(n: Int) = sportRows(Engine(AppData(start = LOCK, days = (0 until n).associate { LOCK + it * 7 to w("Football", 90) }), LOCK + 60))[0].weekday
        assertNull(r(4)); assertEquals(Fmt.wd(LOCK), r(5)) }
    @Test fun usualIsPerSport() { val days = mapOf(d - 1 to w("Football", 93), d - 2 to w("Yoga", 20), d - 3 to w("Football", 91), d - 4 to w("Yoga + Football", 200)); assertEquals(90, usualMinutes(days, d, listOf("Football"))); assertNull("one day is not a habit", usualMinutes(days, d, listOf("Yoga"))); assertNull(usualMinutes(days, d, emptyList())); assertNull(usualMinutes(days, d - 3, listOf("Football"))) }
    @Test fun mostUsedFirst() { val l = listOf("Yoga", "Tennis", "Football", "Judo"); val x = byUse(l, mapOf(d to w("Judo", 1), d - 1 to w("Judo", 1), d - 2 to w("Football", 1), d - 90 to w("Yoga", 1)), d); assertEquals(listOf("Judo", "Football", "Yoga", "Tennis"), x) }
    @Test fun emptyIsFine() { assertTrue(sportRows(Engine(AppData(start = LOCK), d)).isEmpty()) }
}

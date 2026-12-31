package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import org.junit.Assert.*
import org.junit.Test

/** A habit can have a day off: the day isn't marked down and the row stays whole. */
class DayOffTest {
    private val t = day(2027, 5, 20)
    private val two = AppData(start = t - 10, habitNames = listOf(NameChange(t - 10, 0, "Read"), NameChange(t - 10, 1, "Stretch")))
    private fun with(f: (Int) -> DayLog) = two.copy(days = (t - 9..t).associateWith(f))

    @Test fun rowStaysWhole() { val all = setOf(0, 1); val a = with { if (it == t - 3) DayLog(mood = 7.0, habits = setOf(0), off = setOf(1)) else DayLog(mood = 7.0, habits = all) }; val e = Engine(a, t)
        assertEquals(10, e.habitStreak[0][e.ti]); assertEquals(9, e.habitStreak[1][e.ti]); assertEquals(1.0, e[S.HABITN][e.ti - 3], 1e-9); assertEquals(1, e.habitTotal[e.ti - 3])
        val b = with { if (it == t - 3) DayLog(mood = 7.0, habits = setOf(0)) else DayLog(mood = 7.0, habits = all) }; val g = Engine(b, t); assertEquals(3, g.habitStreak[1][g.ti]); assertEquals(.5, g[S.HABITN][g.ti - 3], 1e-9) }
    @Test fun aTickWins() { val l = DayLog(mood = 5.0, habits = setOf(1), off = setOf(0, 1)); assertEquals(listOf(1), two.habitsDue(t, l)); val e = Engine(two.copy(days = mapOf(t to l)), t); assertEquals(1.0, e[S.HABITN][e.ti], 1e-9) }
    @Test fun allOff() { val e = Engine(two.copy(days = mapOf(t to DayLog(mood = 5.0, off = setOf(0, 1)))), t); assertTrue(e[S.HABITN][e.ti].isNaN()); assertEquals(0, e.habitTotal[e.ti]) }
    @Test fun isKept() { val l = DayLog(off = setOf(1)); assertTrue(l.isEmpty); assertFalse(l.blank); assertEquals(l, DayLog.of(l.json())); val a = two.copy(days = mapOf(t to l)); assertEquals(a.days, AppData.restore(AppData.backup(a)).days) }
}

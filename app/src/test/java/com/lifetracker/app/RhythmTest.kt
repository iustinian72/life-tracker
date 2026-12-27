package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class RhythmTest {
    private fun e(n: Int, f: (Int) -> DayLog) = Engine(AppData(start = LOCK, days = (0 until n).associate { LOCK + it to f(LOCK + it) }), LOCK + n - 1)
    @Test fun lateWeekendsShow() { val r = rhythm(e(28) { if (Fmt.wd(it) >= 6) DayLog(bed = 120, wake = 600) else DayLog(bed = 1380, wake = 420) })!!; assertEquals(3.0, r.work, .01); assertEquals(6.0, r.free, .01); assertEquals(3.0, r.gap, .01); assertEquals(28, r.nights) }
    @Test fun daySleepersStayNearMidnight() { val r = rhythm(e(28) { DayLog(bed = 1200, wake = 180) })!!; assertEquals(-.5, r.work, .01); assertEquals(0.0, r.gap, .01) }
    @Test fun waitsForEnoughNights() { assertNull(rhythm(e(9) { DayLog(bed = 1380, wake = 420) })); assertNull(rhythm(e(28) { DayLog() })) }
    @Test fun lessScreenIsBetter() { fun p(vararg v: Pair<S, Double>) = Period(0, "", DoubleArray(S.entries.size) { NA }.also { a -> v.forEach { a[it.first.ordinal] = it.second } }, 5)
        val c = compare(p(S.SCREEN to 2.0, S.STEPS to 9000.0, S.MOOD to 7.0), p(S.SCREEN to 4.0, S.STEPS to 10000.0), listOf(S.SCREEN, S.STEPS, S.MOOD)); assertEquals(listOf(S.SCREEN, S.STEPS), c.map { it.s }); assertEquals(.5, c[0].better, .001); assertEquals(-.1, c[1].better, .001) }
}

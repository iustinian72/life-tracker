package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** Focus in rounds: where it stands has to be right however long the app was closed. */
class RoundsTest {
    private val m = 60_000L; private val r = Rounds(1_000_000, 25, 5, 4)
    @Test fun followsTheClock() { fun at(min: Long) = r.at(1_000_000 + min * m).let { Triple(it.lap, it.round, it.left / m) }
        assertEquals(Triple(Lap.WORK, 1, 25L), at(0)); assertEquals(Triple(Lap.WORK, 1, 1L), at(24)); assertEquals(Triple(Lap.REST, 1, 5L), at(25)); assertEquals(Triple(Lap.WORK, 2, 25L), at(30)); assertEquals(Triple(Lap.WORK, 4, 5L), at(110)); assertEquals(Triple(Lap.DONE, 4, 0L), at(115)); assertEquals(Triple(Lap.DONE, 4, 0L), at(9999)); assertEquals(Triple(Lap.WORK, 1, 25L), at(-5)) }
    @Test fun countsOnlyWork() { fun w(min: Long) = r.worked(1_000_000 + min * m)
        assertEquals(0, w(0)); assertEquals(10, w(10)); assertEquals(25, w(27)); assertEquals(26, w(31)); assertEquals(100, w(115)); assertEquals(100, w(500)) }
    @Test fun waitsWhilePaused() { val p = r.pause(1_000_000 + 10 * m); assertEquals(15L, p.at(1_000_000 + 500 * m).left / m); assertNull(p.next(1_000_000 + 500 * m)); val g = p.go(1_000_000 + 40 * m); assertEquals(15L, g.at(1_000_000 + 40 * m).left / m); assertEquals(1_000_000 + 55 * m, g.next(1_000_000 + 40 * m)); assertEquals(p.text(), p.pause(5).text()) }
    @Test fun aBreakCanBeSkipped() { val now = 1_000_000 + 26 * m; val s = r.skip(now); assertEquals(Lap.WORK, s.at(now).lap); assertEquals(2, s.at(now).round); assertEquals(25, s.worked(now)); assertEquals("work can't", r.text(), r.skip(1_000_000 + 3 * m).text()) }
    @Test fun isKept() { assertEquals(r.text(), Rounds.of(r.text())!!.text()); for (x in listOf("", "a|b", "1|2|3", "1|0|5|4|0", "1|25|5|99|0")) assertNull(x, Rounds.of(x)) }
    @Test fun looksLikeAClock() { assertEquals("25:00", mmss(25 * m)); assertEquals("24:59", mmss(25 * m - 1000)); assertEquals("00:00", mmss(0)); assertEquals("1:30:00", mmss(90 * m)); for (p in PACES) assertTrue(p.work in 5..90 && p.rest in 1..30 && p.n in 1..8) }
}

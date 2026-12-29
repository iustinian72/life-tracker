package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** The small things of 1.18.1. */
class SmallTest {
    @Test fun accentsDoNotMatter() {
        assertEquals("paine cu tarate", bare("P\u00e2ine cu t\u0103r\u00e2\u021be")); assertEquals("scoala", bare("\u0218coala")); assertEquals("cafe", bare("CAF\u00c9")); assertEquals("", bare(""))
        val l = listOf("P\u00e2ine", "Lapte"); assertEquals(listOf("P\u00e2ine"), find("paine", l) { it }); assertEquals(listOf("P\u00e2ine"), find("p\u00e2ine", l) { it }); assertTrue(find("", l) { it }.isEmpty())
    }
    /** Nobody should have to wait: short things stay short, and only breathing and the last chord are long. */
    @Test fun soundsFitTheirMoment() {
        fun len(s: Snd, n: Int = 0) = Tones.make(s, n).size / 44100.0
        for (s in listOf(Snd.ON, Snd.OFF, Snd.TICK, Snd.BACK, Snd.HIT, Snd.WOOF, Snd.DROP)) assertTrue("$s lasts ${len(s)}", len(s) <= .55)
        assertEquals(4.0, len(Snd.IN), .01); assertEquals(6.0, len(Snd.OUT), .01); assertTrue(len(Snd.BEEP, 3) < len(Snd.BEEP, 0))
        assertFalse(Tones.make(Snd.ON, 0).contentEquals(Tones.make(Snd.OFF, 0)))
    }
}

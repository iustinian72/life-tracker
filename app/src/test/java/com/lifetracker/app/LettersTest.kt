package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class LettersTest {
    private val a = AppData(start = LOCK, prefs = mapOf("name" to "Ana"))
    @Test fun staysClosedUntilItsDay() { val d = a.send(LOCK, LOCK + 90, " Hello:\nme "); val l = d.letters().single(); assertEquals("Hello:\nme", l.text); assertEquals(LOCK, l.written); assertTrue(Letter.ready(d.letters(), LOCK + 89).isEmpty()); assertEquals(1, Letter.ready(d.letters(), LOCK + 90).size)
        val r = d.open(l); assertTrue(r.letters().single().read); assertTrue(Letter.ready(r.letters(), LOCK + 90).isEmpty()); assertEquals(a.prefs, r.drop(r.letters().single()).prefs) }
    @Test fun nothingIsLost() { val d = a.send(LOCK, LOCK + 9, "one").send(LOCK, LOCK + 9, "two").send(LOCK, LOCK + 5, "three"); assertEquals(listOf("three", "one\n\ntwo"), d.letters().map { it.text }); assertSame(a, a.send(LOCK, LOCK + 1, "  ")); assertSame(a, a.send(LOCK, LOCK, "too soon")) }
    @Test fun choicesAreAhead() { for (d in LOCK until LOCK + 366) assertTrue(Letter.choices(d).all { it.second > d } && Letter.choices(d).size >= 3) }
}

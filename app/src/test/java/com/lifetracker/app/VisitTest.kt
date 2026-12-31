package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** The page for a doctor: right numbers, nothing private, and nothing said about days nobody wrote down. */
class VisitTest {
    private val t = day(2027, 6, 30)
    private fun with(n: Int, f: (Int) -> DayLog) = Snap(AppData(start = t - 100, days = (t - n + 1..t).associateWith(f)), t)

    @Test fun averagesAndCounts() { val s = with(60) { d -> DayLog(bed = if (t - d < 10) 120 else 0, wake = 420, mood = if (t - d < 5) 2.0 else 7.0, steps = 8000.0) }; val v = Visit(s, 30); assertEquals(30, v.logged); assertEquals(30, v.span)
        val mood = v.rows.first { it.key == "MOOD" }; assertEquals(30, mood.counted); assertEquals(Fmt.n1((5 * 2 + 25 * 7) / 30.0), mood.usual); assertEquals(Fmt.n1(7.0), mood.before); assertEquals("Nights under 6 hours: 10 of 30", v.facts[0]); assertEquals("Days with a mood of 3 or lower: 5 of 30", v.facts[1]) }
    @Test fun gapsStayGaps() { val v = Visit(with(30) { d -> if (d % 3 == 0) DayLog(mood = 5.0) else DayLog() }, 30); val r = v.rows.single(); assertEquals(10, r.counted); assertEquals(20, r.v.count { it.isNaN() }); assertEquals("", r.before) }
    @Test fun nothingPrivate() { val s = Snap(Demo.make(t), t); val v = Visit(s, 90); assertTrue(v.rows.size >= 6); assertTrue(v.rows.none { it.key in setOf("SPENT", "SAVED", "INCOME", "LIFE") }); val no = Visit(s, 90, setOf("MOOD")); assertTrue(no.rows.none { it.key == "MOOD" }); assertTrue(no.facts.none { "mood" in it }) }
    @Test fun tooEarly() { assertFalse(Visit(with(2) { DayLog(mood = 5.0) }, 30).enough) }
    @Test fun pdfIsWhole() { val j = byteArrayOf(-1, -40, 1, 2, 3, -1, -39); val b = pdfPage(j, 10, 14, "Zi ț"); val s = String(b, Charsets.ISO_8859_1); assertTrue(s.startsWith("%PDF-1.4")); assertTrue(s.endsWith("%%EOF\n")); val x = s.substringAfter("startxref\n").substringBefore("\n").toInt(); assertTrue(s.substring(x).startsWith("xref")); Regex("(\\d{10}) 00000 n").findAll(s).forEachIndexed { i, m -> assertTrue(s.substring(m.groupValues[1].toInt()).startsWith("${i + 1} 0 obj")) } }
    @Test fun unitsAndYesNo() { val a = AppData(start = t - 40, trackers = listOf(Tracker("h", "Headache", "yes")), days = (t - 29..t).associateWith { d -> DayLog(water = 1500.0 + 10 * (t - d)).track("h", if (d % 3 == 0) 1.0 else 0.0) }); val v = Visit(Snap(a, t), 30); val w = v.rows.first { it.key == "WATER" }; assertTrue(w.range, w.range.count { it == 'm' } == 1 && w.range.endsWith(" ml")); val h = v.rows.first { it.key == "own:h" }; assertEquals("10 of 30 days", h.usual); assertEquals("", h.range) }
}

package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** A flight: numbers, corrections and notes, all worked out from the days. The map itself is in VoyageTest. */
class ConquestTest {
    private val t = java.time.LocalDate.of(2027, 9, 15).toEpochDay().toInt()
    private fun c(days: Int = 30, start: Int = t - 9) = Conquest("x", "Test", "sleep", start, days, listOf(Front("STEPS", 10000.0), Front("MOOD", 8.0)))
    private fun a(c: Conquest, steps: (Int) -> Double = { 10000.0 }) = AppData(start = t - 60, days = (t - 60..t).associateWith { DayLog(steps = if (it < c.start) 5000.0 else steps(it), mood = if (it < c.start) 6.0 else 8.0, bed = 1380, wake = 420) }).put(c)
    @Test fun survivesTheText() { val x = c().copy(name = "A \"B\" | c", vow = "\u0218i eu", over = t); assertEquals(x, Conquest.of("x", x.json().toString())); assertNull(Conquest.of("x", "{}")); assertNull(Conquest.of("x", "nonsense")); val d = a(x); assertEquals(listOf(x), AppData.of(d.days, d.txs, d.docsForTest()).conquests()) }
    private fun AppData.docsForTest() = mapOf("prefs" to org.json.JSONObject().also { o -> prefs.forEach { (k, v) -> o.put(k, v) } })
    @Test fun theLineMovesSlowly() { val x = c(); val g = Campaign(Snap(a(x), t), x); val f = g.fronts.first { it.front.key == "STEPS" }; assertTrue(g.line(f, 0) < 5500); assertEquals(10000.0, g.line(f, 25), 1e-6); assertTrue((0..28).all { g.line(f, it + 1) >= g.line(f, it) }) }
    @Test fun earlierIsBetterForBed() { val x = c().copy(fronts = listOf(Front("BED", 22.0))); val g = Campaign(Snap(a(x), t), x); assertFalse(g.fronts.single().up) }
    @Test fun changesTellWhatCameAfter() { val x = c(days = 30, start = t - 20); var d = a(x) { if (it < t - 8) 6000.0 else 9000.0 }; d = d.decree("x", t - 8, "  A walk | after lunch  "); val g = Campaign(Snap(d, t), x); val q = g.decrees.single(); assertEquals("A walk | after lunch", q.text); val e = g.echo(q).first { it.front.front.key == "STEPS" }; assertEquals(6000.0, e.before, 1.0); assertEquals(9000.0, e.after, 1.0); assertTrue(e.good); assertEquals(d.prefs.size - 1, d.repeal(q).prefs.size); assertEquals(d, d.decree("x", t, "   ")) }
    @Test fun notesHaveOnePerDay() { var d = a(c()); d = d.fieldNote("x", t, 4, "Good"); d = d.fieldNote("x", t, 2, "Not so good"); assertEquals(1, d.fieldNotes("x").size); assertEquals(2, d.fieldNotes("x")[0].morale); d = d.fieldNote("x", t, 0, " "); assertTrue(d.fieldNotes("x").isEmpty()) }
    @Test fun nothingBreaksWhenAFrontDisappears() { val x = c().copy(fronts = listOf(Front("own:gone", 5.0), Front("NOPE", 1.0), Front("habit:99", 1.0))); val g = Campaign(Snap(a(x), t), x); assertTrue(g.fronts.isEmpty()); assertTrue(g.ground < .3); assertEquals(0, g.run) }
    private val PLOT_SIZE = 10
    @Test fun historyEndsWhereItStands() { val s = Snap(Demo.make(t, 200), t); val g = s.campaign()!!; assertEquals(g.day, g.history.size); assertEquals(g.ground, g.history.last(), 1e-9); assertTrue(g.history.all { it in 0.0..1.0 }); val old = Campaign(s, g.c, g.c.start + 4); assertEquals(5, old.day); assertTrue(old.ground in 0.0..1.0); assertTrue(g.ahead.ok && g.ahead >= g.ground - 1e-9 && g.ahead <= 1.0) }
    @Test fun reportsCoverWholeWeeks() { val g = Snap(Demo.make(t, 200), t).campaign()!!; assertEquals(4, g.reports.size); assertEquals(listOf(4, 3, 2, 1), g.reports.map { it.n }); g.reports.forEach { assertTrue(it.full in 0..7); assertEquals(6, it.to - it.from) }; assertEquals(g.history[27], g.reports[0].ground, 1e-9); assertEquals(g.history[27] - g.history[20], g.reports[0].gain, 1e-9) }
    @Test fun aLongFlightIsStillQuick() { val x = Conquest("x", "Long", "free", t - 89, 90, listOf(Front("STEPS", 10000.0), Front("MOOD", 8.0), Front("BED", 22.5), Front("SLEEP", 9.0), Front("LIFE", 80.0))); val s = Snap(AppData(start = t - 700, days = (t - 700..t).associateWith { DayLog(steps = 4000.0 + it % 9 * 900, mood = 5.0 + it % 5, bed = 1350 + it % 60, wake = 420) }).put(x), t); val from = System.nanoTime(); val g = Campaign(s, x); g.history; g.patches; g.reports; g.ahead; val ms = (System.nanoTime() - from) / 1_000_000; assertTrue("$ms ms", ms < 2500) }
    @Test fun wordsForEveryState() { for (d in listOf(1, 3, 8, 20, 44, 46)) { val x = c(days = 45, start = t - d + 1); val g = Campaign(Snap(a(x) { q -> if (q % 3 == 0) 2000.0 else 11000.0 }, t), x); g.next; g.ahead; g.bestChange; g.spirit; g.reports; assertTrue(g.act == Act.OVER || g.act.text.isNotBlank()) } }
}

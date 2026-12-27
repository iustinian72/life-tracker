package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/** The four versions of the app, and the statistics Ace shows. */
class EditionTest {
    @Test fun spreadMatchesTheTextbook() { val s = spreadOf(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))!!; assertEquals(8, s.n); assertEquals(5.0, s.mean, 1e-9); assertEquals(2.13809, s.sd, 1e-4); assertEquals(4.5, s.median, 1e-9); assertEquals(2.0, s.min, 0.0); assertEquals(9.0, s.max, 0.0); assertTrue(s.slope > 0); assertEquals(2.0, spreadOf(listOf(1.0, NA, 5.0, 7.0))!!.slope, 1e-9); assertNull(spreadOf(listOf(1.0, NA, 2.0))); assertEquals(1.0, spreadOf((1..20).map { it.toDouble() })!!.lag1, 1e-9) }
    @Test fun certaintyMatchesTheTextbook() { val a = sureOf(.5, 30)!!; assertEquals(.17, a.lo, .01); assertEquals(.73, a.hi, .01); assertEquals(.0043, a.p, .0005); val b = sureOf(0.0, 50)!!; assertEquals(1.0, b.p, 1e-6); assertTrue(b.lo < 0 && b.hi > 0); assertEquals("p < 0.001", sureOf(.6, 200)!!.pText); assertNull(sureOf(.5, 3)); assertEquals(.975, phi(1.96), 1e-4); assertEquals(.5, phi(0.0), 1e-6); assertTrue(sureOf(1.0, 10)!!.let { it.hi <= 1.0 && it.p < .001 }) }
    @Test fun pearsonAgreesWithTheEngine() { val r = java.util.Random(4); val x = List(200) { r.nextGaussian() }; val y = x.map { .6 * it + .8 * r.nextGaussian() }; assertEquals(.6, pearson(x, y), .12); assertEquals(-1.0, pearson(x, x.map { -it }), 1e-9); assertFalse(pearson(x, x.map { 1.0 }).ok) }
    @Test fun onlyAceSpeaksTechnical() { assertEquals("Correlations", term("Laws", Edition.ACE)); listOf(Edition.PICO, Edition.LITE, Edition.CORE).forEach { assertEquals("Laws", term("Laws", it)) }; assertEquals("Breakfast", term("Breakfast", Edition.ACE)); val ro = org.json.JSONObject(java.io.File("src/main/assets/ro.json").readText()); val miss = ACE_WORDS.filter { !ro.has(it) }; assertTrue("$miss", miss.isEmpty()); assertTrue(Edition.PICO.plain && Edition.LITE.plain && !Edition.CORE.plain && !Edition.ACE.plain) }
    @Test fun picoNumbersAreEnoughForAScore() { val d = LOCK + 5; val a = AppData(start = LOCK, nums = mapOf("easy" to 1.0), days = mapOf(d to DayLog(steps = 7000.0, water = 1500.0, prod = 6.0, mood = 7.0, phone = 100))); val e = Engine(a, d); listOf(Cat.HEALTH, Cat.NUTR, Cat.PROD, Cat.MOOD, Cat.SCREEN).forEach { assertTrue("$it", e[S.of(it)][e.ti].ok) }; assertTrue(e[S.LIFE][e.ti].ok) }
    private val al = Triple(9, "Goal off pace", "Run: 0 km so far this month.")
    @Test fun anAlertIsToldOnceAndAfterRecaps() { val d = LOCK + 40; assertEquals("alert", noteFor(d, NoteState(days = setOf(d, d - 1), alert = al))!!.kind); assertEquals("alerts", noteFor(d, NoteState(alert = al))!!.open); assertNull(noteFor(d, NoteState(last = d, alert = al))); assertNotEquals("alert", noteFor(d, NoteState(alert = al, off = setOf("alert")))?.kind); assertNull(noteFor(LOCK - 1, NoteState(alert = al))); val first = java.time.LocalDate.of(2027, 3, 1).ep(); assertEquals("month", noteFor(first, NoteState(days = (first - 28 until first).toSet(), alert = al))!!.kind) }
    @Test fun newsCoversEverythingSinceTheOldVersion() { assertEquals("1.0", NEWS.last().first); NEWS.zipWithNext().forEach { (a, b) -> assertTrue("${a.first} ${b.first}", newer(a.first, b.first)) }; val l = newsSince("1.9").map { it.first }; assertTrue("1.10" in l && "1.11" in l && "1.9" !in l); assertTrue(newsSince(NEWS[0].first).isEmpty()) }
    @Test fun waitingChangesOnlyCountWhenApplied() { var v = 5.0; Pending.all.clear(); Pending.put("num:x", 7.0, 5.0) { v = 7.0 }; assertEquals(5.0, v, 0.0); assertEquals(7.0, Pending.value("num:x", 5.0)!!, 0.0); Pending.put("num:x", 5.0, 5.0) { v = 5.0 }; assertTrue(Pending.all.isEmpty()); Pending.put("goal:G", null, 5.0) { }; assertNull(Pending.value("goal:G", 5.0)); Pending.of(true); assertTrue(Pending.all.isEmpty()); Pending.of(false) }
    @Test fun liteShowsTheUsualGoalsFirst() { val few = GOALS.filter { inLite(it, it.preset) }; assertTrue("${few.size} of ${GOALS.size}", few.size in 8 until GOALS.size); GOALS.forEach { assertTrue(it.key, inLite(it, 5.0)) }; assertTrue(GOALS.any { !inLite(it, null) }) }
}

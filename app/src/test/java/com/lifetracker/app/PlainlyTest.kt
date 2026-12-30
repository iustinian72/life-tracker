package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** The conclusions of Lite and Pico: true, next to a goal, and with one thing to do. */
class PlainlyTest {
    private val t = day(2027, 5, 20)
    private fun of(n: Int = 14, goals: Map<String, Double?> = emptyMap(), f: (Int) -> DayLog) = Plainly(Snap(AppData(start = t - 60, days = (0 until n).associate { t - it to f(it) }, goals = goals.mapValues { listOf(Change(BASE, it.value)) }, habitNames = listOf(NameChange(BASE, 0, "Read"), NameChange(BASE, 1, "Walk")), nums = mapOf("easy" to 1.0)), t))
    private fun Plainly.about(c: Cat) = all.filter { it.cat == c }

    @Test fun quietUntilThreeDays() { val p = of(2) { DayLog(steps = 3000.0, mood = 6.0) }; assertFalse(p.enough); assertTrue(p.all.isEmpty()); assertNull(p.weekWord); assertNotNull(p.dayWord); assertTrue(of(3) { DayLog(steps = 3000.0) }.enough) }
    @Test fun sleepSaysHowMuchEarlier() { val f = of { DayLog(bed = 0, wake = 420) }.about(Cat.HEALTH).first(); assertEquals("You slept 7 h a night. Your goal is 8 h.", f.fact); assertEquals("Going to bed 1 h earlier would do it.", f.next); assertEquals(-1, f.way)
        val ok = of { DayLog(bed = 1380, wake = 420) }.about(Cat.HEALTH).first(); assertEquals("You slept 8 h a night. That's enough for your goal.", ok.fact); assertEquals("", ok.next); assertEquals("Start with half an hour more.", of { DayLog(bed = 120, wake = 420) }.about(Cat.HEALTH).first().next) }
    @Test fun stepsBecomeMinutes() { val f = of { DayLog(steps = 8000.0) }.about(Cat.HEALTH).first(); assertEquals("You walked 8,000 steps a day. Your goal is 10,000.", f.fact); assertEquals("About 20 more minutes of walking a day would do it.", f.next); assertEquals("Start with 15 more minutes of walking a day.", of { DayLog(steps = 2000.0) }.about(Cat.HEALTH).first().next) }
    @Test fun waterBecomesGlasses() { assertEquals("One more glass a day would do it.", of { DayLog(water = 2250.0) }.about(Cat.NUTR).first().next); assertEquals("2 more glasses a day would do it.", of { DayLog(water = 2000.0) }.about(Cat.NUTR).first().next) }
    @Test fun aLimitIsALimit() { val f = of { DayLog(phone = 240) }.about(Cat.SCREEN).single(); assertEquals("You were on your phone for 4 h a day. Your limit is 3 h.", f.fact); assertEquals(1, of { DayLog(phone = 90) }.about(Cat.SCREEN).single().way) }
    @Test fun noGoalNoVerdict() { assertTrue(of(goals = mapOf(G.STEPS to null)) { DayLog(steps = 100.0) }.about(Cat.HEALTH).isEmpty()); for (p in listOf(of { DayLog(kcal = 5000.0, weight = 120.0, steps = 100.0) })) assertTrue("food and weight are never judged", p.all.none { "kcal" in it.fact || "kg" in it.fact || "calor" in it.fact.lowercase() }) }
    @Test fun habitsByName() { val l = of { DayLog(mood = 7.0, habits = if (it % 7 < 2) setOf(0, 1) else setOf(1)) }.about(Cat.HABITS); assertEquals("\u201CRead\u201D: done on 2 of 7 days.", l.first { it.way < 0 }.fact); assertEquals("\u201CWalk\u201D: done on 7 of 7 days.", l.first { it.way > 0 }.fact) }
    @Test fun moneyNextToTheWeekBefore() { val a = AppData(start = t - 60, days = (0..20).associate { t - it to DayLog(mood = 7.0) }, txs = listOf(Tx(date = t - 1, amount = 320.0), Tx(date = t - 9, amount = 360.0))); val f = Plainly(Snap(a, t)).all.first { it.cat == Cat.FIN }; assertEquals("You spent 320 lei, 40 lei less than the week before.", f.fact); assertEquals("", f.next); assertEquals(1, f.way) }
    @Test fun theLargestStepComesFirst() { val p = of { DayLog(steps = 9000.0, water = 300.0, habits = setOf(0, 1)) }; assertEquals(Cat.NUTR, p.first!!.cat); assertTrue(p.all.dropWhile { it.way < 0 }.none { it.way < 0 }) }
    @Test fun wordsMatchTheScore() { assertEquals("A great", Plainly.word(95.0, 80.0)); assertEquals("A good", Plainly.word(82.0, 80.0)); assertEquals("A decent", Plainly.word(70.0, 80.0)); assertEquals("A hard", Plainly.word(20.0, 80.0)) }
    @Test fun nothingBreaksAndAllOfItIsTranslated() { for (seed in 1L..12L) { val a = Demo.make(t, 120, seed); for (n in listOf(7, 30)) { val p = Plainly(Snap(a, t), n); assertTrue(p.all.isNotEmpty()); p.all.forEach { f -> assertTrue(f.fact, f.fact.endsWith(".") && "NaN" !in f.fact && "\u2013" !in f.fact); if (f.way > 0) assertTrue(f.next.isEmpty() || f.cat == Cat.FIN) } } } }
}

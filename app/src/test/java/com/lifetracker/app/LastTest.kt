package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** When did I last…? */
class LastTest {
    private val t = LOCK + 60
    @Test fun knowsTheDayAndTheRhythm() { val gym = listOf(40, 33, 26, 19).associate { t - it to DayLog(workout = true, workoutType = "Gym Push") }; val a = AppData(start = LOCK, days = gym + (t - 1 to DayLog(mood = 9.0, note = "Saw #Friends at last")) + (t + 5 to DayLog(workout = true, workoutType = "Gym Push")), txs = listOf(Tx(date = t - 3, amount = 20.0, category = "Eating out"), Tx(id = "sub-1", date = t, amount = 9.0, category = "Subscriptions")))
        val l = lasts(a, t).associateBy { it.key }; val g = l.getValue("sport:Gym Push"); assertEquals(19, g.ago); assertEquals(7, g.usual); assertEquals("Usually every 7 days", g.usualText); assertTrue(g.late > 1.3)
        assertEquals("Yesterday", l.getValue("tag:friends").whenText); assertEquals("Yesterday", l.getValue("best").whenText); assertEquals(3, l.getValue("buy:Eating out").ago); assertNull(l.getValue("buy:Eating out").usual); assertFalse("a subscription is not something you did", "buy:Subscriptions" in l); assertEquals("what is late comes first", "sport:Gym Push", lasts(a, t).first().key) }
    @Test fun aRenamedHabitKeepsItsOwnDays() { val a = AppData(start = LOCK, days = mapOf(t - 20 to DayLog(habits = setOf(0)), t - 2 to DayLog(habits = setOf(0))), habitNames = listOf(NameChange(LOCK, 0, "Stretch"), NameChange(t - 10, 0, "Read"))); val l = lasts(a, t); assertEquals(20, l.first { it.label == "Stretch" }.ago); assertEquals(2, l.first { it.label == "Read" }.ago) }
    @Test fun aHiddenPartOfLifeStaysHidden() { val a = AppData(start = LOCK, days = mapOf(t - 2 to DayLog(workout = true, workoutType = "Gym Push")), nums = mapOf("off_HEALTH" to 1.0)); assertTrue(lasts(a, t).isEmpty()); assertTrue(lasts(AppData(), t).isEmpty()) }
    @Test fun theSampleHasAnswersFast() { val a = Demo.make(t + 400, 380); val s = System.nanoTime(); val l = lasts(a, t + 400); assertTrue("${l.size}", l.size > 12); assertTrue("${(System.nanoTime() - s) / 1e6} ms", System.nanoTime() - s < 1_500_000_000); assertTrue(l.all { it.ago >= 0 }) }
}

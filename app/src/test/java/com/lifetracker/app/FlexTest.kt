package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** Goals that adjust themselves. */
class FlexTest {
    private val t = LOCK + 90
    private fun walks(steps: Double, days: Int = 28, on: Boolean = true, goals: Map<String, List<Change>> = emptyMap()) = AppData(start = LOCK, days = (1..days).associate { t - it to DayLog(steps = steps) }, nums = if (on) mapOf("flex_steps" to 1.0) else emptyMap(), goals = goals)
    @Test fun movesATenthAtMostEitherWay() { assertEquals(9000.0, walks(4000.0).flex(t)["steps"]!!, .01); assertEquals(11000.0, walks(16000.0).flex(t)["steps"]!!, .01); assertEquals(9500.0, walks(9400.0).flex(t)["steps"]!!, .01) }
    @Test fun staysWhenItShould() { assertTrue("switched off", walks(4000.0, on = false).flex(t).isEmpty()); assertTrue("too few days", walks(4000.0, 9).flex(t).isEmpty()); assertTrue("right already", walks(10100.0).flex(t).isEmpty()); assertTrue("changed last week", walks(4000.0, goals = mapOf("steps" to listOf(Change(t - 7, 10000.0)))).flex(t).isEmpty()); assertTrue("no goal there", walks(4000.0, goals = mapOf("steps" to listOf(Change(t - 60, null)))).flex(t).isEmpty()) }
    @Test fun neverSinksToNothing() { var a = walks(100.0); var day = t; repeat(60) { a.flex(day)["steps"]?.let { v -> a = a.copy(goals = mapOf("steps" to listOf(Change(day, v)))) }; day += 14; a = a.copy(days = (1..28).associate { day - it to DayLog(steps = 100.0) }) }; assertEquals(2000.0, a.goal("steps", day)!!, .01) }
    @Test fun lessPhoneComesDownToo() { val a = AppData(start = LOCK, days = (1..20).associate { t - it to DayLog(phone = 120) }, nums = mapOf("flex_phone" to 1.0)); assertEquals(2.75, a.flex(t)["phone"]!!, .01) }
    @Test fun foodWeightAndSleepAreNeverTouched() { assertTrue(FLEX.none { it.key in setOf(G.KCAL, G.CARBS, G.FATS, G.PROTEIN, G.WEIGHT, G.SLEEP_MIN, G.SLEEP_MAX, G.BED, G.WAKE) }) }
}

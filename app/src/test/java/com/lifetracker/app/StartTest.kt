package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** The first days: what is asked first, and one budget for everything. */
class StartTest {
    private val t = day(2027, 6, 12)
    @Test fun moodAndSleepComeFirst() { val l = firstStops(AppData(start = t), t); assertEquals(listOf("mood", "sleep"), l.take(2).map { it.key }); assertTrue(l.size in 3..5); assertTrue(l.none { it.key == "prod" }) }
    @Test fun onlyWhatWasChosenIsAsked() { val a = Cat.entries.filter { it != Cat.MOOD && it != Cat.FIN }.fold(AppData(start = t)) { x, c -> x.follow(c, false) }; assertEquals(listOf("mood"), firstStops(a, t).map { it.key }) }
    @Test fun nobodyHasToKnowAPushDay() { val w = firstStops(AppData(start = t), t).first { it.key == "workout" }; assertEquals(listOf("Walking", "Outdoor running"), w.picks.map { it.label }); assertEquals(30, w.picks[0].set(DayLog()).workoutMin) }
    @Test fun oneBudgetForEverything() { val a = AppData(start = t - 30, txs = listOf(Tx(date = t - 1, amount = 120.0, category = "Eating out")), budgets = mapOf(EVERYTHING to listOf(Change(day(2027, 6, 1), 500.0)))); val m = Snap(a, t).money; assertEquals(500.0, m.totalBudget, .01); assertTrue(m.known); assertEquals(380.0 / 19, m.safeToSpend, .01); assertEquals("next month too", 500.0, Engine(a, day(2027, 7, 3)).totalBudget(day(2027, 7, 3)), .01); assertEquals("not before", 0.0, Engine(a, t).totalBudget(day(2027, 5, 20)), .01) }
    @Test fun itGoesBeforeTheCategoriesAndCanGoAway() { val both = AppData(start = t - 30, budgets = mapOf(EVERYTHING to listOf(Change(day(2027, 6, 1), 500.0)), "Transport" to listOf(Change(day(2027, 6, 1), 80.0)))); assertEquals(500.0, Engine(both, t).totalBudget(t), .01); val gone = both.copy(budgets = both.budgets + (EVERYTHING to listOf(Change(day(2027, 6, 1), null)))); assertEquals(80.0, Engine(gone, t).totalBudget(t), .01) }
    @Test fun aBackupKeepsIt() { val a = AppData(start = t, budgets = mapOf(EVERYTHING to listOf(Change(day(2027, 6, 1), 500.0)))); assertEquals(a.budgets, AppData.restore(AppData.backup(a)).budgets) }
}

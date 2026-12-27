package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private val t0 = day(2027, 3, 1)
    private fun all(a: AppData, today: Int): Snap { val s = Snap(a, today); val i = s.ins; val m = s.money; val w = s.w
        listOf(i.trends, i.improved, i.slipping, i.weeks, i.months, i.years, i.bounceBack, i.sameDay, i.nextDay, i.grid, i.nextGrid, i.habitLaws, i.anchors, i.habitPairs, i.sweetSpots, i.recipe, i.recipeText, i.warningText, i.workoutTypes, i.winning, i.danger, i.stability, i.steadier, i.topLaws, i.newLaw,
            s.fc.all, s.fc.risks, s.fc.series.map { s.fc.outlook(it) }, m.months, m.budgets.map { m.health(it) }, m.pots, m.subs, m.netRows, m.byCategory, m.byKind, m.bestValue, m.radar, m.radarText, m.laws, m.purchaseLaws, m.records, m.sentence, m.workDays(10.0), w.events, w.ladder, w.runPace, w.weightPace, w.alerts, w.open, w.records, w.goalsMet); return s }
    private fun one(l: DayLog, goals: Map<String, List<Change>> = emptyMap()) = Engine(AppData(days = mapOf(t0 to l), start = t0, goals = goals, nums = mapOf("counter" to 1.0)), t0)

    @Test fun nothingCrashesWithLittleData() { all(AppData(start = t0), t0); all(AppData(), day(2026, 12, 26)); all(AppData(days = mapOf(t0 to DayLog(mood = 7.0)), start = t0), t0)
        for (n in listOf(2, 7, 14, 31, 60)) all(Demo.make(t0 + n - 1, n, start = t0), t0 + n - 1); val d = Demo.make(t0); all(d.copy(start = t0 + 5), t0); all(d.copy(habitNames = emptyList(), budgets = emptyMap(), goals = emptyMap()), t0) }
    @Test fun blankIsNotZero() { val e = one(DayLog(mood = 7.0)); assertTrue(e[S.STEPS][0].isNaN()); assertTrue(e[S.LIFE][0].isNaN()); assertEquals(0, e.streakNow(Streak.STEPS)); assertFalse(Engine(AppData(start = t0), t0).logged[0]) }
    @Test fun scoringRules() {
        assertEquals(50.0, one(DayLog(steps = 5000.0))[M.STEPS][0], 1e-9); assertEquals(100.0, one(DayLog(steps = 25000.0))[M.STEPS][0], 1e-9)
        assertEquals(85.0, one(DayLog(mood = 7.0))[M.MOOD][0], 1e-9); assertEquals(100.0, one(DayLog(mood = 10.0))[M.MOOD][0], 1e-9); assertEquals(0.0, one(DayLog(mood = 1.0))[M.MOOD][0], 1e-9)
        assertEquals(100.0, one(DayLog(pc = 240, phone = 180))[M.SCREEN][0], 1e-9); assertEquals(0.0, one(DayLog(pc = 480, phone = 360))[M.SCREEN][0], 1e-9); assertEquals(100.0, one(DayLog(counter = 0))[M.COUNTER][0], 1e-9)
        val k = mapOf(G.KCAL to listOf(Change(t0, 2000.0))); assertEquals(100.0, one(DayLog(kcal = 2080.0), k)[M.KCAL][0], 1e-9); assertEquals(0.0, one(DayLog(kcal = 1000.0), k)[M.KCAL][0], 1e-6)
        assertEquals(8.0, one(DayLog(bed = 23 * 60, wake = 7 * 60))[S.SLEEP][0], 1e-9); assertEquals(100.0, one(DayLog(bed = 23 * 60, wake = 7 * 60)).subDur[0], 1e-9) }
    @Test fun goalChangesKeepThePast() { val a = AppData(days = mapOf(t0 to DayLog(steps = 5000.0), t0 + 1 to DayLog(steps = 5000.0)), start = t0, goals = mapOf(G.STEPS to listOf(Change(t0 + 1, 5000.0)))); val e = Engine(a, t0 + 1); assertEquals(50.0, e[M.STEPS][0], 1e-9); assertEquals(100.0, e[M.STEPS][1], 1e-9) }
    @Test fun backupRoundTrip() { val a = Demo.make(t0).copy(prefs = mapOf("theme" to "dark")); val b = AppData.restore(AppData.backup(a)); assertEquals(a.days, b.days); assertEquals(a.txs.toSet(), b.txs.toSet()); assertEquals(a.copy(days = emptyMap(), txs = emptyList()), b.copy(days = emptyMap(), txs = emptyList()))
        assertThrows(Exception::class.java) { AppData.restore("{\"x\":1}") } }
    @Test fun wallet() { val a = AppData(start = t0, balanceDate = t0, nums = mapOf("startCash" to 100.0, "startCard" to 1000.0), txs = listOf(Tx(date = t0, type = "Expense", amount = 30.0, pay = "Cash", category = "Other"), Tx(date = t0, type = "Income", amount = 200.0, pay = "Card"), Tx(date = t0, type = "Saving", amount = 50.0, pay = "Card", pot = "A")))
        val m = Money(Engine(a, t0)); assertEquals(70.0, m.cash, 1e-9); assertEquals(1150.0, m.card, 1e-9); assertEquals(50.0, m.inPots, 1e-9); assertEquals(1270.0, m.net, 1e-9) }
}

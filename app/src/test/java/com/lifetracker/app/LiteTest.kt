package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test

/** The Lite version asks for less, so less has to be enough. */
class LiteTest {
    private val d = LOCK + 20
    /** What Lite shows without opening "More fields". */
    private val few = DayLog(bed = 1380, wake = 420, steps = 6000.0, kcal = 2000.0, water = 1500.0, focus = 70.0, prod = 7.0, mood = 7.0, social = 6.0, pc = 60, phone = 90, habits = setOf(0))
    private fun engine(l: DayLog, easy: Boolean, more: Map<String, Double> = emptyMap()) = Engine(AppData(start = LOCK, days = mapOf(d to l), nums = more + if (easy) mapOf("easy" to 1.0) else emptyMap(), habitNames = listOf(NameChange(BASE, 0, "Walk"))), d)

    @Test fun aFewNumbersGiveEveryScore() { val e = engine(few, true); (Cat.entries - Cat.FIN).forEach { c -> assertTrue(c.name, e[S.of(c)][e.ti].let { it.ok && it in 0.0..100.0 }) }; assertTrue(e[S.LIFE][e.ti].ok) }
    @Test fun evenOneNumberIsEnough() { listOf(DayLog(water = 2500.0) to S.of(Cat.NUTR), DayLog(prod = 8.0) to S.of(Cat.PROD), DayLog(mood = 9.0) to S.of(Cat.MOOD), DayLog(phone = 30) to S.of(Cat.SCREEN)).forEach { (l, s) -> val e = engine(l, true); assertTrue("$s", e[s][e.ti].ok); assertTrue("$s life", e[S.LIFE][e.ti].ok) }; val none = engine(DayLog(note = "hm"), true); assertFalse(none[S.of(Cat.NUTR)][none.ti].ok) }
    @Test fun nobodyElseChanges() { val w = engine(DayLog(water = 2500.0), false); assertFalse(w[S.of(Cat.NUTR)][w.ti].ok); val t = day(2027, 7, 1); val a = Demo.make(t); assertFalse(a.easy); val x = Engine(a, t); val y = Engine(a.copy(nums = a.nums + ("easy" to 1.0)), t); for (i in 0 until x.n) if (x[S.LIFE][i].ok && Cat.entries.all { c -> x[S.of(c)][i].ok }) assertEquals(x[S.LIFE][i], y[S.LIFE][i], 1e-9) }
    @Test fun backupKeepsTheRule() { assertTrue(AppData.restore(AppData.backup(AppData(nums = mapOf("easy" to 1.0)))).easy) }
    @Test fun oftenBought() { fun b(c: String, n: String, back: Int, x: Double = 10.0) = Tx(date = d - back, category = c, note = n, amount = x)
        val l = listOf(b("Food", "Bread", 1), b("Food", "bread ", 5), b("Food", "Bread", 9), b("Transport", "", 2), b("Transport", "", 3), b("Tech", "Phone", 4), b("Food", "Old", 80), b("Food", "Old", 90), Tx(date = d, type = "Income", amount = 5.0), Tx(date = d, type = "Income", amount = 5.0)); val u = usuals(l, d); assertEquals(listOf("Bread", ""), u.map { it.note }); assertEquals(d - 1, u[0].date); assertTrue(usuals(emptyList(), d).isEmpty()) }
    @Test fun newsForThisVersion() { assertEquals("1.11", newsSince("1.10").last().first); assertTrue(newsSince(NEWS[0].first).isEmpty()); assertTrue(java.io.File("build.gradle.kts").readText().contains("versionName = \"${NEWS[0].first}\"")) }
    @Test fun habitsKeepTheirHistoryWhenMoved() { val names = listOf("Read", "Walk", "Floss").mapIndexed { i, n -> NameChange(BASE, i, n) }; var a = AppData(start = LOCK, habitNames = names, days = mapOf(d to DayLog(habits = setOf(2)))); assertEquals(listOf(0, 1, 2), a.habitSlots(d)); a = a.moveHabit(2, -1, d); assertEquals(listOf(0, 2, 1), a.habitSlots(d)); a = a.moveHabit(2, -1, d).moveHabit(2, -1, d); assertEquals(listOf(2, 0, 1), a.habitSlots(d)); assertEquals("Floss", a.habitName(2, d)); assertEquals(setOf(2), a.days.getValue(d).habits)
        val more = a.copy(habitNames = a.habitNames + NameChange(BASE, 5, "New")); assertEquals(listOf(2, 0, 1, 5), more.habitSlots(d)); val gone = a.copy(habitNames = a.habitNames + NameChange(d, 0, "")); assertEquals(listOf(2, 1), gone.habitSlots(d)); assertEquals(listOf(2, 0, 1), AppData.restore(AppData.backup(a)).habitSlots(d)); assertEquals(a.habitSlots(d), a.moveHabit(9, 1, d).habitSlots(d)) }
    @Test fun aBackupSaysWhatItCovers() { assertEquals("", spanOf(AppData())); assertEquals("It covers 21/01/2027.", spanOf(AppData(days = mapOf(d to DayLog(mood = 5.0), d - 1 to DayLog(auto = setOf("steps"), steps = 5.0))))); assertEquals("It covers 11/01/2027 to 21/01/2027.", spanOf(AppData(days = mapOf(d to DayLog(mood = 5.0)), txs = listOf(Tx(date = d - 10, amount = 1.0))))) }
    @Test fun helpInLiteOnlyKnowsWhatIsThere() { assertTrue(com.lifetracker.app.ui.LESSON_NAMES.containsAll(com.lifetracker.app.ui.PLAIN_HELP)); assertTrue(com.lifetracker.app.ui.PLAIN_HELP.none { it in com.lifetracker.app.ui.ACE_ONLY }) }
}

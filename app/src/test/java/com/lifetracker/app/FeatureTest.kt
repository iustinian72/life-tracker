package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/** What version 1.1 added: hidden categories, progress levels and the direction of laws. */
class FeatureTest {
    private val today = day(2027, 7, 1)
    private val demo = Demo.make(today)

    @Test fun hiddenCategoryLeavesTheLifeScore() {
        val a = Engine(demo, today); val b = Engine(demo.copy(nums = demo.nums + ("off_SCREEN" to 1.0)), today)
        assertEquals(6, b.cats.size); assertFalse(Cat.SCREEN in b.cats)
        assertArrayEquals("its own score stays", a[S.SCREENC], b[S.SCREENC], 1e-9)
        var checked = 0
        for (i in 0 until b.n) { val on = b.cats.filter { b[S.of(it)][i].ok }; if (on.isEmpty() || !b[S.LIFE][i].ok) continue
            val w = on.sumOf { demo.num("l_" + it.name) }; val v = demo.num("shareAvg") * on.sumOf { demo.num("l_" + it.name) * b[S.of(it)][i] } / w + demo.num("shareMin") * on.minOf { b[S.of(it)][i] }
            assertEquals("day $i", v, b[S.LIFE][i], 1e-6); checked++ }
        assertTrue(checked > 100)
        val c = Engine(demo.copy(nums = demo.nums + ("off_SCREEN" to 0.0)), today); assertArrayEquals("switching it back restores everything", a[S.LIFE], c[S.LIFE], 1e-9)
        assertFalse(Snap(demo.copy(nums = demo.nums + ("off_SCREEN" to 1.0)), today).w.open.any { "Screen Time" in (it.detail ?: "") && it.name in listOf("Risk radar", "Balance alert") })
    }
    @Test fun oneCategoryIsEnough() { val e = Engine(demo.copy(nums = demo.nums + Cat.entries.drop(1).associate { "off_" + it.name to 1.0 }), today)
        for (i in 0 until e.n) if (e[S.LIFE][i].ok) assertEquals(e[S.HEALTH][i], e[S.LIFE][i], 1e-6) }
    @Test fun hiddenCategoriesSurviveBackup() { val d = demo.copy(nums = demo.nums + ("off_FIN" to 1.0)); assertEquals(d.cats, AppData.restore(AppData.backup(d)).cats) }

    @Test fun levelsFollowTheDocument() { val e = Engine(demo, today); val g = demo.goal(G.STEPS, today)!!
        assertEquals(listOf(1, 2, 3, 4, 5, 6), listOf(.3, .6, .75, .9, 1.0, 1.2).map { e.level(S.STEPS, g * it) })
        val lim = e.screenLimit[e.ti]; assertTrue(e.level(S.SCREEN, lim * .5) == 6 && e.level(S.SCREEN, lim * 3) == 1)
        assertEquals(0, e.level(S.STEPS, NA)); assertEquals(5, e.level(S.COUNTER, 0.0)); assertEquals(1, e.level(S.COUNTER, 3.0)); assertEquals(5, e.level(S.MOOD, 7.0)); assertEquals(1, e.level(S.MOOD, 2.0))
        assertEquals("late bedtime is red, on time is green", listOf(5, 1), (demo.goal(G.BED, today)!! / 60).let { b -> val t = if (b < 12) b + 24 else b; listOf(e.level(S.BED, t), e.level(S.BED, t + 4)) })
        for (s in S.entries) for (i in 0 until e.n) assertTrue(e.level(s, e[s][i], i) in 0..6) }
    @Test fun changesAreGreenWhenTheyHelp() { assertEquals(5, S.STEPS.change(.2)); assertEquals(1, S.STEPS.change(-.2)); assertEquals(5, S.SCREEN.change(-.2)); assertEquals(1, S.SPENT.change(.2)); assertEquals(3, S.MOOD.change(.03)); assertEquals(0, S.MOOD.change(NA)) }
    @Test fun lawsKnowTheirDirection() { val ins = Insights(Engine(demo, today)); val l = ins.sameDay + ins.nextDay; assertTrue(l.isNotEmpty())
        l.forEach { x -> val y = x.about[1]; assertEquals(2, x.about.size); if (y.dir == 0) assertEquals(0, x.good) else assertTrue(x.text, x.good == 1 || x.good == -1) }
        l.filter { it.about[1] == S.SCREEN }.forEach { assertEquals(it.text, if ("lower" in it.text) 1 else -1, it.good) }
        l.filter { it.about[1] == S.LIFE || it.about[1] == S.MOOD }.forEach { assertEquals(it.text, if (it.text.substringAfter(", ").contains("higher")) 1 else -1, it.good) }
        ins.winning.forEach { assertEquals(1, it.good) }; ins.danger.forEach { assertEquals(-1, it.good) } }
    @Test fun exportKeepsPracticeDays() { val d = AppData(start = day(2027, 1, 1), days = mapOf(day(2026, 12, 26) to DayLog(water = 500.0)), txs = listOf(Tx(date = day(2026, 12, 24), amount = 10.0)))
        val e = Engine(exportable(d), day(2026, 12, 26)); assertEquals(day(2026, 12, 24), e.first); assertEquals(500.0, e[S.WATER][e.idx(day(2026, 12, 26))], 0.0)
        val later = Engine(exportable(d), day(2027, 2, 1)); assertEquals("still there after the start date", 500.0, later[S.WATER][later.idx(day(2026, 12, 26))], 0.0)
        assertEquals("no data, nothing to move", day(2027, 1, 1), exportable(AppData(start = day(2027, 1, 1))).start) }
}

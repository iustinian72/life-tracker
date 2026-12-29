package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Random
import kotlin.math.*

/** The lab has to be right about people whose truth is known, because they are made up. */
class BenchTest {
    private val today = 21300
    /** Mood with a memory, a weekday pattern and, on days that are on, [effect] more. */
    private fun person(seed: Long, effect: Double, block: Int, pairs: Int, before: Int = 90, memory: Double = .4): Pair<Engine, Trial> {
        val r = Random(seed); val days = 2 * block * pairs; val t = Trial("x", "a", "MOOD", today - days, block, pairs, false, seed * 131 + 5); var s = 0.0
        val l = (today - days - before until today).associateWith { d -> s = memory * s + r.nextGaussian(); DayLog(mood = (6 + s + (if (Math.floorMod(d, 7) > 4) .5 else 0.0) + (if (t.on(d) == true) effect else 0.0)).coerceIn(1.0, 10.0)) }
        return Engine(AppData(days = l, start = today - days - before).setTrial(t), today) to t
    }
    @Test fun chanceIsCaughtAsChance() {
        for ((block, pairs) in listOf(1 to 14, 2 to 7, 3 to 7, 7 to 6)) { val k = (1L..300L).count { val (e, t) = person(it, 0.0, block, pairs); e.labReport(t)!!.real }; println("block $block, $pairs pairs: false answers $k of 300"); assertTrue("$block $pairs: $k", k <= 25) }
    }
    @Test fun theRangeHoldsTheTruth() { var inside = 0; for (i in 1L..300L) { val (e, t) = person(i, .8, 1, 14); val r = e.labReport(t)!!; if (.8 in r.low..r.high) inside++ }; println("truth inside the range: $inside of 300"); assertTrue("$inside", inside in 270..300) }
    @Test fun thePlanSaysWhatItCanFind() {
        val (e, _) = person(3, 0.0, 1, 14, before = 170); val p = e.labPlan("MOOD", false, 1, 14)!!; assertEquals(.8, p.power(p.finds), .02); assertTrue(p.power(0.0) < .06)
        val hit = (1L..200L).count { val (x, t) = person(it + 900, p.finds, 1, 14); x.labReport(t)!!.real } / 200.0; println("promised 80 percent, found ${(hit * 100).roundToInt()}"); assertTrue("$hit", hit in .62..0.95)
        val longer = e.labPlan("MOOD", false, 1, 28)!!; assertTrue(longer.finds < p.finds); assertNull(Engine(AppData(start = today - 5), today).labPlan("MOOD", false, 1, 14))
    }
    @Test fun aReportIsComplete() { val (e, t) = person(8, 1.6, 1, 14); val r = e.labReport(t)!!; assertTrue(r.real); assertEquals(1, r.better); assertTrue(r.sure > .97); assertEquals(28, r.points.size); assertEquals(14, r.pairs.size); assertEquals(r.diff, r.path.last().second, 1e-9); assertEquals(r.p, e.labReport(t)!!.p, 0.0); assertTrue(r.chance.toList() == r.chance.sorted()); assertNull(e.labReport(t.copy(metric = "own:gone"))); val a = e.answer(t)!!; assertEquals(r.on, a.on, 0.0); assertTrue(abs(a.test!!.r) < 1) }
    @Test fun shortOnesDoNotPromise() { val (e, t) = person(2, 2.0, 7, 3); val r = e.labReport(t)!!; assertFalse(r.exact); assertTrue(r.p in 0.0..1.0) }
    @Test fun leadsKnowsWhoComesFirst() {
        fun two(seed: Long, way: Int): Leads { val r = Random(seed); var a = 0.0; var b = 0.0; val l = (0 until 200).associate { i -> val a1 = .3 * a + r.nextGaussian() + (if (way < 0) .6 * b else 0.0); val b1 = .3 * b + r.nextGaussian() + (if (way > 0) .6 * a else 0.0); a = a1; b = b1; today - 200 + i to DayLog(mood = 5.5 + a.coerceIn(-4.0, 4.0), social = 5.5 + b.coerceIn(-4.0, 4.0)) }; return Engine(AppData(days = l, start = today - 200), today).leads(S.MOOD, S.SOCIAL)!! }
        assertTrue((1L..40L).count { two(it, 1).way == 1 } >= 34); assertTrue((1L..40L).count { two(it, -1).way == -1 } >= 34); assertTrue((1L..60L).count { two(it, 0).way == 0 } >= 48); assertNull(Engine(AppData(start = today - 9), today).leads(S.MOOD, S.SOCIAL))
    }
    @Test fun aBadStretchReboundsByItself() { val r = Random(4); fun e(low: Boolean) = Engine(AppData(days = (0 until 160).associate { today - 160 + it to DayLog(mood = (6.5 + r.nextGaussian() * .8 - if (low && it >= 146) 2.2 else 0.0)) }, start = today - 160), today)
        val x = e(true).rebound(S.MOOD, today)!!; assertTrue(x.far < -1.3 && x.came > .5); assertNull(e(false).rebound(S.MOOD, today)); assertNull(e(true).rebound(S.MOOD, today - 150)) }
    @Test fun upkeepFindsTheTruth() { val r = Random(6); for (eat in listOf(2100.0, 2500.0, 2900.0)) { val l = (0 until 56).associate { i -> today - 56 + i to DayLog(kcal = eat + r.nextGaussian() * 150, weight = if (i % 2 == 0) 75 + (eat - 2500) / 7700 * i + r.nextGaussian() * .35 else null) }; val u = Engine(AppData(days = l, start = today - 56), today).upkeep()!!; println("eats $eat, needs ${u.kcal.roundToInt()} (${u.low.roundToInt()} to ${u.high.roundToInt()})"); assertTrue(2500.0 in u.low - 60..u.high + 60); assertEquals(2500.0, u.kcal, 260.0) }; assertNull(Engine(AppData(start = today - 60), today).upkeep()) }
    @Test fun ranksAndGuesses() { val a = AppData(start = today - 60).setTrial(Trial("t", "a", "MOOD", today - 40, 1, 14)); assertEquals("Field researcher", a.labRank(today).title); assertEquals(0, AppData().labRank(today).level); val g = a.guessed(a.trials[0], -1); assertEquals(-1, g.guess(a.trials[0])); assertFalse(g.opened(a.trials[0])); assertTrue(g.open(a.trials[0]).opened(a.trials[0])); assertEquals(g.nums, AppData.restore(AppData.backup(g)).nums); assertNull(g.guessed(a.trials[0], null).guess(a.trials[0])) }
    @Test fun hunchesAndReferences() { val t = day(2028, 6, 1); val s = Snap(Demo.make(t, 300), t); val h = hunches(s); assertTrue(h.isNotEmpty()); h.forEach { assertTrue(it.metric in TRIAL_STATS); assertTrue(it.what.isNotBlank()) }; assertNotNull(s.e.reference(G.SLEEP_MIN)); assertNull(s.e.reference(G.MOOD)); println(h.joinToString { "${it.what} -> ${it.metric}" }) }
}

package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** Levels are worked out, never stored, so the same days must always give the same answer. */
class LevelsTest {
    private val t = java.time.LocalDate.of(2027, 9, 15).toEpochDay().toInt()
    private val demo = Snap(Demo.make(t, 200), t)
    @Test fun levelsBeginWhereTheySay() { for (l in 1..998) { assertTrue("$l", Xp.start(l + 1) > Xp.start(l)); assertEquals(l, Xp.level(Xp.start(l), Xp::start)); assertEquals(l, Xp.level(Xp.start(l + 1) - 1, Xp::start)); assertTrue(Xp.skillStart(l + 1) > Xp.skillStart(l)) }; assertEquals(1, Xp.level(0, Xp::start)); assertEquals(999, Xp.level(Int.MAX_VALUE, Xp::start)) }
    @Test fun aDayIsWorthWhatTheFormulaSays() { assertEquals(12, Xp.day(NA, 1)); assertEquals(30, Xp.day(100.0, 1)); assertTrue(Xp.day(100.0, 5000) <= 45); assertTrue(Xp.day(100.0, 5000) >= 44); for (s in 0..99) assertTrue(Xp.base(s + 1.0) > Xp.base(s.toDouble())); for (r in 1..200) assertTrue(Xp.boost(r + 1) > Xp.boost(r)); assertEquals(1.0, Xp.boost(0), 1e-9) }
    @Test fun everythingAddsUp() { val v = demo.levels; assertEquals(v.points.all, v.sum.last()); assertEquals(v.points.all, v.points.parts.sumOf { it.second }); assertTrue(v.level > 5); assertEquals(v.level, v.ups.last().first); assertEquals((2..v.level).toList(), v.ups.map { it.first }); assertTrue(v.ups.zipWithNext().all { (a, b) -> a.second <= b.second }); assertTrue(v.sum.toList().zipWithNext().all { (a, b) -> b >= a }) }
    @Test fun numbersStayInTheirRange() { val v = demo.levels; for (x in listOf(v.formNow, v.steady, v.balance)) assertTrue("$x", x in 0.0..100.0001); assertEquals(demo.e.cats.size, v.skills.size); v.skills.forEach { assertTrue(it.level >= 1 && it.into in 0 until it.size) }; assertTrue(v.formulas().size >= 6); v.formulas().forEach { assertTrue(it.name, it.why.isNotBlank() && it.rule.isNotBlank()) }; assertTrue(v.daysTo()!! >= 1) }
    @Test fun questsAreTheSameForEveryone() { val all = Cat.entries.toList(); for (m in 0 until 200) { val mon = 20822 + m * 7; val a = aimsOf(mon, all); assertEquals(3, a.map { it.id }.toSet().size); assertEquals(a.map { it.id }, aimsOf(mon, all.reversed()).map { it.id }); aimsOf(mon, listOf(Cat.MOOD)).forEach { assertTrue(it.cat == null || it.cat == Cat.MOOD) } }; assertTrue((0 until 60).flatMap { aimsOf(20822 + it * 7, all) }.map { it.id }.toSet().size >= 13) }
    @Test fun aWeekIsCountedOnce() { val w = demo.levels.week(); val mon = t - (Fmt.wd(t) - 1); for (d in mon..t) assertEquals(w.map { it.aim.id to it.have }, demo.levels.week(d).map { it.aim.id to it.have }); w.forEach { assertTrue(it.have in 0..it.aim.need); assertEquals(it.done, it.have == it.aim.need) } }
    @Test fun anEmptyAppIsLevelOne() { val v = Snap(AppData(), t).levels; assertEquals(1, v.level); assertEquals(0, v.points.all); assertNull(v.daysTo()); assertTrue(v.ups.isEmpty()); assertFalse(v.steady.ok); assertTrue(v.formulas().isNotEmpty()); val early = Snap(AppData(), LOCK - 30).levels; assertEquals(1, early.level) }
    @Test fun tiersCoverEveryLevel() { assertEquals(Tier.PAPER, Tier.of(1)); assertEquals(Tier.SINGULARITY, Tier.of(500)); assertTrue(Tier.entries.zipWithNext().all { (a, b) -> a.from < b.from }); assertNull(Tier.SINGULARITY.next) }
}

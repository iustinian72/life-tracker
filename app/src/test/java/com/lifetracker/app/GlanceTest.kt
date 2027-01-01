package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/** What Home shows, for every hour and for people with many, few and no days. */
class GlanceTest {
    private val t = day(2027, 3, 18); private val full = Demo.make(t, 120)
    private fun day(y: Int, m: Int, d: Int) = java.time.LocalDate.of(y, m, d).toEpochDay().toInt()
    private fun at(a: AppData, h: Int, put: Int = 5, all: Int = 18, d: Int = t) = Glance(Snap(a, d), h * 60, put, all)
    private fun with(l: DayLog?) = full.copy(days = if (l == null) full.days - t else full.days + (t to l))

    @Test fun theMorningShowsYesterdayAndMissesNothing() { for (l in listOf(null, DayLog(bed = 1380, wake = 420))) { val x = at(with(l), 7, 2); assertEquals(DayPart.MORNING, x.part); assertTrue(x.before); assertEquals("yesterday", x.line); assertEquals(Snap(with(l), t).e.let { it[S.LIFE][it.ti - 1] }, x.score, 1e-9); val g = x.dials(emptyList()); assertEquals(4, g.size); assertTrue(g.none { it.known == Known.MISSING }); if (l != null) assertEquals(Known.IN, g[0].known); assertTrue(x.week.all { !it.v[6].ok }) } }
    @Test fun whatThePhoneFillsInByItselfIsNotAStart() { val x = at(with(DayLog(bed = 1380, wake = 420, steps = 300.0, phone = 20, auto = setOf("sleep", "steps", "phone"))), 8, 3); assertEquals(DayPart.MORNING, x.part) }
    @Test fun duringTheDayTheRestSaysAdd() { val x = at(with(DayLog(bed = 1380, wake = 420, kcal = 1800.0, school = 200)), 14, 5); assertEquals(DayPart.DAY, x.part); assertFalse(x.before); val g = x.dials(emptyList()); assertEquals(listOf(Known.IN, Known.IN, Known.IN, Known.MISSING), g.map { it.known }); assertEquals(13, x.toGo); assertTrue(x.more.endsWith("is your best today")) }
    @Test fun anEmptyAfternoonStillShowsTheLastDay() { val x = at(with(null), 15, 0); assertEquals(DayPart.DAY, x.part); assertTrue(x.before && x.score.ok); assertTrue(x.dials(emptyList()).all { it.known == Known.MISSING }) }
    @Test fun inTheEveningEverythingIsIn() { val x = at(full, 21, 18); assertEquals(DayPart.DONE, x.part); assertEquals("Everything is in", x.more); assertEquals(0, x.toGo); assertTrue(x.week.any { it.v[6].ok }) }
    /** Good news has a plus in front of it, and a weaker day is said without a colour. */
    @Test fun theSentenceFitsTheNumber() { var up = 0; var down = 0; for (d in t - 60..t) { val s = Snap(full.copy(days = full.days.filterKeys { it <= d }), d); val x = Glance(s, 1300, 9, 9); val o = x.over ?: continue; if (x.before) continue; if (o > 0) { up++; assertTrue(x.good && x.line.startsWith("+")) } else assertFalse(x.good); if (o < 0) { down++; assertEquals("${-o} below your usual", x.line) }; assertTrue(x.score in 0.0..100.0) }; assertTrue("$up $down", up > 5 && down > 5) }

    @Test fun aNewInstallHasNothingAndSaysSo() { for (h in listOf(0, 7, 13, 22)) { val x = at(AppData(start = t), h, 0); assertEquals(-1, x.at); assertFalse(x.score.ok); assertNull(x.over); assertEquals(0, x.days); assertTrue(x.week.all { it.last == -1 }); assertTrue(x.dials(emptyList()).isNotEmpty()); assertTrue(x.line.isNotBlank()) } }
    @Test fun littleDataIsEnough() { for (n in 1..6) { val a = full.copy(start = t - n + 1, days = full.days.filterKeys { it > t - n }, txs = emptyList()); val x = at(a, 20); assertTrue(x.score.ok); assertEquals(n, x.days.coerceAtMost(n)); if (n < 6) { assertNull(x.over); assertEquals("today", x.line) } } }
    @Test fun areasThatAreOffDontShowUp() { val a = full.copy(nums = full.nums + Cat.entries.filter { it != Cat.MOOD }.associate { "off_" + it.name to 1.0 }); val x = at(a, 14); val on = a.cats; assertEquals(on, x.week.map { it.cat }); assertTrue(x.dials(emptyList()).all { it.cat in on }) }

    @Test fun theChosenDialsComeFirst() { val x = at(full, 21, 18); assertEquals(listOf(S.STEPS, S.WATER), x.dials(listOf("STEPS", "nonsense", "WATER")).map { it.stat }.take(2)); assertEquals(4, x.dials(listOf("STEPS")).size); Glance.DIALS.keys.forEach { s -> val g = x.gauge(s); assertTrue("$s ${g.part}", g.part in 0.0..1.0); assertTrue("$s ${g.text}", g.text.length <= 9) } }

    @Test fun blocksAreHonest() { assertEquals(0, blocks(0.0, 17)); assertEquals(0, blocks(NA, 17)); assertEquals(1, blocks(.001, 17)); assertEquals(16, blocks(.999, 17)); assertEquals(17, blocks(1.0, 17)); assertEquals(17, blocks(3.0, 17)); assertEquals(1, blocks(.5, 1)); var was = 0; for (i in 0..100) { val n = blocks(i / 100.0, 20); assertTrue(n >= was); was = n } }
    @Test fun namesNeverTouch() { val r = java.util.Random(4); repeat(400) { val l = List(1 + r.nextInt(7)) { r.nextDouble() * 120 }; val y = spread(l, 15.0, 120.0); val s = l.indices.sortedBy { l[it] }; for (i in 1 until s.size) assertTrue(y[s[i]] - y[s[i - 1]] >= 15 - 1e-9); assertTrue(y.all { it >= -1e-9 && it <= 120 + 1e-9 }) }; assertEquals(listOf(10.0, 60.0), spread(listOf(10.0, 60.0), 15.0, 120.0)) }

    @Test fun noCardGetsLost() { val all = CARDS.map { it.first }; assertEquals(all, cardOrder("")); assertEquals(all, cardOrder("rubbish,,")); val mine = listOf("past", "money", "habits"); val l = cardOrder(mine.joinToString(",")); assertEquals(all.toSet(), l.toSet()); assertEquals(all.size, l.size); assertEquals(mine, l.filter { it in mine }) }
    @Test fun halfCardsStandInPairs() { fun c(k: String, h: Boolean) = HomeCard(k, h) {}
        fun p(side: Boolean, vararg x: HomeCard) = pairs(x.toList(), side).map { r -> r.joinToString("") { it.key } }
        assertEquals(listOf("a", "bc", "d"), p(true, c("a", false), c("b", true), c("c", true), c("d", true))); assertEquals(listOf("b", "a", "c"), p(true, c("b", true), c("a", false), c("c", true))); assertEquals(listOf("b", "c"), p(false, c("b", true), c("c", true))) }

    /** The goal grows with every step of the way and never gets in the way of the numbers on top. */
    @Test fun theMoonOnlyGrows() { var was = 0; for (i in 0..100) { val r = goalSize(i / 100f); assertTrue(r >= was); was = r }; assertEquals(52, goalSize(.611f)); val sky = intArrayOf(-16776000, -16775000, -16774000, -16773000); for (g in listOf(null, Goal.ORBIT, Goal.MOON, Goal.MARS)) for (k in listOf(0f, .6f, 1f)) { val w = 256; val h = 222; val p = windowPixels(w, h, sky, intArrayOf(-1, -7697720), -7693600, Vista(g, k)); assertEquals(w * h, p.size); assertTrue(p.all { it ushr 24 == 255 }); var bright = 0; for (y in 0 until 60) for (x in 0 until 150) { val c = p[y * w + x]; if ((c shr 16 and 255) + (c shr 8 and 255) + (c and 255) > 300) bright++ }; assertEquals("$g $k: light behind the words", 0, bright) } }
    @Test fun aLinkBecomesBars() { val x = DoubleArray(60) { it.toDouble() }; val y = DoubleArray(60) { it * .1 + abs(it % 3) * .01 }; val v = Law("", 1.0, 60, "", "", x, y).steps(); assertEquals(6, v.size); assertEquals(v.sorted(), v); assertTrue(Law("", 1.0, 5, "", "").steps().isEmpty()) }
}

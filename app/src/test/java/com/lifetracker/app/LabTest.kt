package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/** The science around an experiment, checked on days where the truth is known because it was put there. */
class LabTest {
    private val t = day(2028, 3, 10); @After fun off() = Lang.off()
    /** An experiment that ended yesterday. [effect]: what an on day adds, by how far along it is from 0 to 1. */
    private fun world(seed: Long, effect: (Double) -> Double, metric: S = S.MOOD, pairs: Int = 20): Pair<Engine, Trial> { val r = java.util.Random(seed); val x = Trial("t", "Something", metric.name, t - 2 * pairs, 1, pairs, seed = seed * 31 + 7); val s = t - 130
        val days = (s..t).associateWith { d -> val e = if (x.on(d) == true) effect((d - x.start).toDouble() / x.days) else 0.0; DayLog(bed = 1380, wake = 400 + r.nextInt(80), mood = if (metric == S.MOOD) (6 + r.nextGaussian() + e) else 6 + r.nextGaussian(), phone = (150 + 30 * r.nextGaussian() + if (metric == S.PHONE) 30 * e else 0.0).toInt().coerceAtLeast(1), steps = 7000 + 1500 * r.nextGaussian()) }
        return Snap(AppData(start = s, days = days, trials = listOf(x)), t).e to x }

    @Test fun aBigEffectIsAnS() { var n = 0; for (k in 1L..20) { val (e, x) = world(k, { 1.6 }); if (markOf(e.labReport(x)!!, 1) == Mark.S) n++ }; assertTrue("$n of 20", n >= 18) }
    @Test fun nothingIsHardlyEverProven() { var n = 0; for (k in 1L..60) { val (e, x) = world(k, { 0.0 }); if (markOf(e.labReport(x)!!, 1) in listOf(Mark.S, Mark.A, Mark.F)) n++ }; assertTrue("$n of 60", n <= 8) }
    @Test fun worseIsAnF() { val (e, x) = world(3, { -1.8 }); assertEquals(Mark.F, markOf(e.labReport(x)!!, 1)) }
    @Test fun lessPhoneIsBetter() { val (e, x) = world(5, { -1.6 }, S.PHONE); val r = e.labReport(x)!!; val g = e.wayOf(x); assertEquals(-1, g); assertEquals("${r.diff} p=${r.p}", 1, r.better); assertTrue("${belief(r, g).helps}", belief(r, g).helps > .97); assertTrue("${beats(r, g)}", beats(r, g) > .75); val row = LabRow(x, r, markOf(r, g), 1, 80, g); assertTrue("better is to the right ${row.d} ${row.low}", row.d > 0 && row.low < row.high) }
    /** When the belief says 80 percent, it should be right about 80 times out of 100. */
    @Test fun theBeliefKeepsItsPromise() { val rnd = java.util.Random(1); var sure = 0.0; var right = 0; var n = 0; for (k in 1L..160) { val truth = rnd.nextGaussian() * .4; val (e, x) = world(k, { truth }, pairs = 14); val b = belief(e.labReport(x)!!, 1); val p = maxOf(b.helps, 1 - b.helps); sure += p; if ((b.helps >= .5) == (truth >= 0)) right++; n++ }; assertEquals(sure / n, right.toDouble() / n, .09) }
    @Test fun itIsCarefulWithBigClaims() { val (e, x) = world(8, { .9 }); val r = e.labReport(x)!!; val b = belief(r, 1); assertTrue("pulled towards zero", abs(b.mean) < abs(r.diff)); assertTrue(b.matters < b.helps); assertTrue(b.helps in 0.0..1.0) }
    @Test fun aCoinBeatsHalfTheTime() { var s = 0.0; for (k in 1L..30) { val (e, x) = world(k, { 0.0 }); s += beats(e.labReport(x)!!, 1) }; assertEquals(.5, s / 30, .05) }
    @Test fun wearingOffIsSeen() { var n = 0; var no = 0; for (k in 1L..20) { val (e, x) = world(k, { if (it < .5) 3.0 else 0.0 }); if (halves(e.labReport(x)!!).fade == Fade.FADES) n++; val (f, y) = world(k, { 1.5 }); if (halves(f.labReport(y)!!).fade == Fade.HOLDS) no++ }; assertTrue("$n", n >= 17); assertTrue("$no", no >= 16); val (e, x) = world(2, { 1.0 }, pairs = 8); assertEquals(Fade.OPEN, halves(e.labReport(x)!!).fade) }
    @Test fun chanceDealsFairly() { var out = 0; var all = 0; for (k in 1L..40) { val (e, x) = world(k, { 1.0 }); e.fairness(x).forEach { all++; if (!it.even) out++ } }; assertTrue("$out of $all", all > 150 && out < all * .11) }
    @Test fun rigorGoesUpWithCare() { val (e, x) = world(4, { 1.0 }); val good = e.rigor(x); assertTrue("${good.score}", good.score in 75..95); assertEquals(100, good.checks.sumOf { it.of }); val lazy = x.copy(missed = (x.start until x.start + 24).toSet()); val f = Snap(e.data.copy(trials = listOf(lazy)), t).e; assertTrue(f.rigor(lazy).score < good.score - 15); assertTrue(good.checks.all { it.has in 0..it.of }) }
    @Test fun everyIdeaHasItsScience() { for (i in TRIAL_IDEAS) { val m = mechOf(i.what); assertNotNull(i.what, m); assertEquals(i.what, 2, m!!.steps.size); if (m.proof != Proof.NONE) assertTrue("${i.what} has a source", sourceOf(i.what).isNotEmpty()) else assertTrue("${i.what} promises no study", i.study.isEmpty()) }; assertNull(mechOf("Something of my own")); assertEquals("", sourceOf("Something of my own")) }
    @Test fun aReadyIdeaStarts() { val i = TRIAL_IDEAS.first { it.what == "No phone after 22:00" }; val a = AppData(start = t - 5).startIdea(i, t + 1, expect = 1); val x = a.trials.single(); assertEquals("SLEEP" to true, x.metric to x.next); assertEquals(t + 1, x.start); assertEquals(28, x.days); assertEquals(1, a.guess(x)); assertNotNull(mechOf(x.what)); assertEquals("one at a time", a, a.startIdea(TRIAL_IDEAS[1], t + 3)); assertEquals(2, a.startIdea(TRIAL_IDEAS[1], x.shows(x.end) + 1).trials.size) }
    @Test fun theSampleHasAWholeShelf() { val sn = Snap(Demo.make(t, days = 380, start = t - 379), t); val b = labBoard(sn); println(); println(b.joinToString("\n") { "${it.mark} ${it.trial.what} d=${it.d} ${it.low}..${it.high} rigor ${it.rigor}" }); assertTrue("${b.size}", b.size >= 4); assertTrue(b.map { it.mark }.toSet().size >= 3); assertEquals(b.map { it.mark.ordinal }.sorted(), b.map { it.mark.ordinal }); assertTrue(untested(sn).none { u -> b.any { it.trial.what == u.what } }); assertTrue(untested(sn).size > 10); assertNotNull(sn.data.trialOn(t)) }
    @Test fun itSpeaksRomanian() { val f = java.io.File("src/main/assets/ro.json").takeIf { it.exists() } ?: return; Lang.load(f.readText()); val l = TRIAL_IDEAS.flatMap { listOf(it.what) + mechOf(it.what)!!.steps + mechOf(it.what)!!.size } + Proof.entries.flatMap { listOf(it.label, it.text) } + Organ.entries.map { it.label } + Fade.entries.flatMap { listOf(it.label, it.text) } + Mark.entries.flatMap { listOf(it.label, it.text) } + IDEA_GROUPS.map { it.first }; assertEquals(emptyList<String>(), l.filter { it.isNotEmpty() && tr(it) == it }.distinct()); assertNotNull("found in Romanian too", ideaOf(tr("Grey screen all day"))) }
}

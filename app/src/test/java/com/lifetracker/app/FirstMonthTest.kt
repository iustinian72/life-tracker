package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** What the first month brings before there are any links: a memory, a letter, one more part of life and an experiment of two weeks. */
class FirstMonthTest {
    private val t = day(2028, 3, 12) // a Sunday
    @After fun off() = Lang.off()
    private fun data(days: Map<Int, DayLog>, start: Int = days.keys.min()) = AppData(start = start, days = days)

    // ---------- the best day so far ----------
    @Test fun aMemoryOfTheBestDay() {
        val a = data(mapOf(t - 3 to DayLog(mood = 5.0, steps = 3000.0, bed = 0, wake = 360), t - 2 to DayLog(mood = 9.0, steps = 11000.0, bed = 1380, wake = 450), t - 1 to DayLog(mood = 6.0, steps = 4000.0, bed = 30, wake = 390)))
        val g = glimpse(Snap(a, t))!!; assertEquals(t - 2, g.day); assertEquals("Mood 9, your best day so far", g.head); assertEquals(2, g.facts.size); assertTrue(g.facts.any { "11,000 steps" in it }); assertTrue(g.facts.any { "slept" in it }) }
    @Test fun noMemoryFromNothing() {
        assertNull("two days", glimpse(Snap(data(mapOf(t - 2 to DayLog(mood = 5.0, steps = 3000.0), t - 1 to DayLog(mood = 9.0, steps = 9000.0))), t)))
        assertNull("all the same", glimpse(Snap(data((1..6).associate { t - it to DayLog(mood = 7.0, steps = 5000.0) }), t)))
        assertNull("only the mood", glimpse(Snap(data(mapOf(t - 3 to DayLog(mood = 5.0), t - 2 to DayLog(mood = 9.0), t - 1 to DayLog(mood = 6.0))), t))) }

    // ---------- the letter ----------
    @Test fun aLetterSaysWhatMoved() {
        val from = t - 6; val days = (0..13).associate { i -> from - 7 + i to DayLog(mood = if (i < 7) 5.0 + i % 2 else 8.0 + i % 2, bed = if (i < 7) 1380 else 60, wake = 420, steps = 6000.0 + 100 * (i % 3)) }
        val w = weekLetter(Snap(data(days), t), from)!!; assertEquals("You wrote down all seven days.", w.lines[0]); assertEquals(S.MOOD, w.good); assertEquals(S.SLEEP, w.bad); assertTrue(w.lines.any { it.startsWith("What went well: mood.") && it.endsWith("3.1 more than the week before.") }); assertTrue(w.lines.toString(), w.lines.any { it.startsWith("What slipped: sleep. 6 h on average, 2 h less") }); assertEquals("What kept you up?", w.ask) }
    @Test fun aFirstWeekHasNothingToCompare() { val w = weekLetter(Snap(data((0..4).associate { t - it to DayLog(mood = 6.0 + it % 3) }), t), t - 6)!!; assertTrue(w.lines.any { "no week before it" in it }); assertNull(w.good); assertNull(w.bad); assertNull("two days are no week", weekLetter(Snap(data(mapOf(t to DayLog(mood = 5.0), t - 1 to DayLog(mood = 6.0))), t), t - 6)) }
    @Test fun lettersOfAYear() { val a = Demo.make(t, days = 380, start = t - 379); for (k in 1..30) { val now = t - k * 7; val w = weekLetter(Snap(a, now), now - 6) ?: continue; assertTrue(w.lines.size in 2..7); assertTrue(w.ask.endsWith("?")); for (l in w.lines) { assertFalse(l, "NaN" in l || "–" in l || "null" in l || "  " in l); assertTrue(l, l.last() in ".!?") } } }

    // ---------- one more part of life ----------
    @Test fun offersComeSlowly() { val two = Cat.entries.filter { it != Cat.MOOD && it != Cat.HEALTH }.fold(AppData(start = t)) { a, c -> a.follow(c, false) }; assertEquals(listOf(Cat.HEALTH, Cat.MOOD), two.cats.sortedBy { it.name })
        assertNull(offer(two, 3, emptySet(), 0)); assertEquals(Cat.HABITS, offer(two, 4, emptySet(), 0)); assertNull("not two in a row", offer(two, 6, emptySet(), 4)); assertEquals(Cat.FIN, offer(two, 8, setOf("HABITS"), 4)); assertNull(offer(AppData(start = t), 40, emptySet(), 0)); assertEquals(Cat.entries.toSet(), OFFER_LINE.keys); assertEquals(Cat.entries.toSet(), OFFERS.toSet()) }

    // ---------- two weeks ----------
    @Test fun twoWeeksAreAnHonestTest() { assertTrue(FIRST_PAIRS >= LEAST_PAIRS); assertTrue(FIRST_IDEAS.all { it.metric.cat != null }); val all = firstIdeas(AppData(start = t)); assertEquals(FIRST_IDEAS.size, all.size); assertTrue(firstIdeas(Cat.entries.filter { it != Cat.MOOD && it != Cat.HEALTH }.fold(AppData(start = t)) { a, c -> a.follow(c, false) }).size >= 3)
        val r = java.util.Random(3); var hit = 0; var luck = 0; repeat(120) { k -> for (big in listOf(true, false)) { val x = Trial(what = "Walk", metric = "MOOD", start = t - 20, pairs = FIRST_PAIRS, seed = k * 7L + 1); val a = data((0 until x.days).associate { i -> val d = x.start + i; d to DayLog(mood = (5.5 + r.nextGaussian() + if (big && x.on(d) == true) 2.0 else 0.0).coerceIn(1.0, 10.0)) }, t - 20).setTrial(x); val q = Engine(a, t).labReport(x)!!; if (q.real) { if (big) hit++ else luck++ } } }
        assertTrue("found $hit of 120 large ones", hit > 90); assertTrue("found $luck of 120 that aren't there", luck <= 14) }
    @Test fun answersInPlainWords() { val x = Trial(what = "Walk", metric = "MOOD", start = t - 20, pairs = FIRST_PAIRS, seed = 5); val a = data((0 until x.days).associate { i -> val d = x.start + i; d to DayLog(mood = if (x.on(d) == true) 8.0 + i % 2 * .5 else 5.0 + i % 2 * .5) }, t - 20).setTrial(x); val r = Engine(a, t).labReport(x)!!; val (one, two) = plainAnswer(r, "Walk", S.MOOD); assertTrue(one, one.startsWith("Mood: 3") && one.endsWith(" more on the days with it.")); assertTrue("worth keeping" in two) }

    // ---------- Romanian ----------
    @Test fun bestDayOfEachMonth() { val a = Demo.make(t, days = 200, start = t - 199); val sn = Snap(a, t); val l = bestDays(sn); assertTrue(l.size >= 6); assertEquals(l.map { it.month }.sortedDescending(), l.map { it.month })
        l.forEach { b -> val m = b.day.date(); assertEquals(b.month, m.withDayOfMonth(1).ep()); val i = sn.e.idx(b.day); assertTrue((0 until sn.e.n).filter { sn.e.logged[it] && sn.e.use[it] && sn.e.date(it).date().withDayOfMonth(1) == m.withDayOfMonth(1) && sn.e[S.LIFE][it].ok }.all { sn.e[S.LIFE][it] <= sn.e[S.LIFE][i] }); assertTrue(b.facts.size <= 2) }
        assertTrue("four days are too few", bestDays(Snap(data((0..3).associate { t - it to DayLog(mood = 5.0 + it) }), t)).size <= 1); assertTrue(bestDays(Snap(AppData(), t)).isEmpty()) }
    @Test fun speaksRomanian() { val out = LinkedHashSet<String>(); val a = Demo.make(t, days = 380, start = t - 379); for (k in 1..50) { val now = t - k * 7; weekLetter(Snap(a, now), now - 6)?.let { out += it.lines; out += it.hello; out += it.ask } }; val young = (3..12).mapNotNull { n -> glimpse(Snap(a.copy(start = t - n, days = a.days.filterKeys { it > t - n }), t)) }; young.forEach { out += it.head; out += it.facts }
        out += OFFER_LINE.values; out += FIRST_IDEAS.map { it.what }; for (k in 0 until 40) nextStep(Snap(a, t - k))?.let { out += it.text; out += it.why }
        val json = File("src/main/assets/ro.json").takeIf { it.exists() }?.readText() ?: return; try { Lang.load(json); val miss = java.util.TreeSet<String>(); Lang.missing = miss; val left = out.filter { tr(it) == it && it.any(Char::isLetter) } + miss; assertTrue("missing: ${left.toSet().take(40)}", left.isEmpty()) } finally { Lang.missing = null; Lang.off() } }

    // ---------- drawn pictures ----------
    @Test fun theCastIsComplete() { assertTrue(PORTRAITS.size >= 50); assertEquals(PORTRAITS.size, PORTRAITS.map { it.id }.toSet().size); for (x in PORTRAITS) { assertTrue(x.id, "art:${x.id}" in FACES); assertEquals(x.id, Portrait.SIDE, x.rows.size); assertTrue(x.id, x.rows.all { it.length == Portrait.SIDE }); assertTrue(x.id, x.rows.joinToString("").all { it == '.' || it in x.colors }); assertTrue(x.id, x.rows.sumOf { r -> r.count { it != '.' } } > 150) }
        val l = Look(face = "art:fox"); assertEquals("fox", l.pic); assertNull(l.sign); assertNull(faceArt("art:fox")); assertEquals("art:fox", Look.of(l.json()).face) }

    // ---------- workouts and weight from the phone ----------
    @Test fun theWatchFillsInTheWorkout() { val p = PhoneDay(weight = 71.4, sport = listOf("Cycling", "Cycling", "Yoga"), sportMin = 95); val l = merge(DayLog(), p); assertEquals("Cycling + Yoga", l.workoutType); assertEquals(95, l.workoutMin); assertEquals(71.4, l.weight!!, 0.0); assertTrue(l.isEmpty); assertFalse(l.blank)
        assertEquals("what you typed stays", 40, merge(DayLog(workout = true, workoutMin = 40), p).workoutMin); assertEquals(70.0, merge(DayLog(weight = 70.0), p).weight!!, 0.0); val mine = l.copy(workoutMin = 60).owned(l); assertFalse("sport" in mine.auto); assertEquals(60, merge(mine, p).workoutMin); assertEquals("refreshed", 120, merge(l, p.copy(sportMin = 120)).workoutMin); assertEquals(l, DayLog.of(l.json())) }

    /** Once, and only for somebody with a month of days who never flew. */
    @Test fun aFirstFlightAfterAMonth() { fun a(n: Int) = AppData(start = t - n, days = (t - n + 1..t).associateWith { DayLog(steps = 2500.0, bed = 1380, wake = 420, mood = 7.0, phone = 90) })
        assertNull(firstFlight(Snap(a(29), t), true)); val x = firstFlight(Snap(a(31), t), true)!!; assertEquals("body", x.plan.id); assertTrue(x.why, "Steps" in x.why && "30" in x.why); assertEquals(Goal.ORBIT, x.goal)
        assertTrue(firstFlight(Snap(a(31), t), false)!!.plan.care.isEmpty()); val c = Conquest("a", "A", "sleep", t - 20, 14, listOf(Front("STEPS", 9000.0)), over = t - 7); assertNull("somebody who flew knows it", firstFlight(Snap(a(31).put(c), t), true)) }
}

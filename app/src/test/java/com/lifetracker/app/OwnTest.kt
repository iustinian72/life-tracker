package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

/** What version 1.16 added: trackers, experiments, the plan of a day, breaks and the order of categories. */
class OwnTest {
    private val today = day(2027, 7, 19)
    private val demo by lazy { Demo.make(today) }
    private fun bare(days: Int, f: (Int) -> DayLog) = AppData(start = today - days + 1, days = (0 until days).associate { (today - days + 1 + it) to f(it) })

    // ---------- trackers ----------
    @Test fun trackersKeepTheirValuesEverywhere() {
        val t = Tracker("t1", "Coffee", "count", "cups", since = today - 5); val a = demo.setTracker(t).let { d -> d.copy(days = d.days + (today to d.days.getValue(today).track("t1", 3.0))) }
        assertEquals(3.0, AppData.restore(AppData.backup(a)).days.getValue(today).own.getValue("t1"), 0.0)
        assertEquals(a.trackers, AppData.restore(AppData.backup(a)).trackers)
        val w = whole(flat(a), a); assertEquals(a.days.getValue(today), w.days.getValue(today)); assertEquals(a.trackers, w.trackers); assertEquals(a.trials, w.trials)
        // two devices can each add their own cup of something without losing the other
        val c = changes(a, a.copy(days = a.days + (today to a.days.getValue(today).track("t2", 1.0)))); assertEquals(setOf("day/$today/own/t2"), c.keys)
    }
    @Test fun anEmptyDayIsZeroOnlyWhereItShouldBe() {
        val cup = Tracker("c", "Coffee", since = today - 3); val mood = Tracker("s", "Stress", "scale", zero = false)
        val a = bare(10) { DayLog(mood = 7.0) }.setTracker(cup).setTracker(mood); val e = Engine(a, today)
        assertEquals(4, e.own(cup).toList().valid().size); assertEquals(0, e.own(mood).toList().valid().size); assertEquals(0.0, e.own(cup)[e.ti], 0.0)
    }
    @Test fun aTrackerMakesALoggedDayAndNeverAScore() {
        val t = Tracker("c", "Coffee"); val a = bare(3) { DayLog() }.copy(days = mapOf(today to DayLog().track("c", 2.0)), trackers = listOf(t)); val e = Engine(a, today)
        assertTrue(e.logged[e.ti]); assertFalse(e[S.LIFE][e.ti].ok)
        val d = Engine(demo, today); val with = Engine(demo.setTracker(t).let { x -> x.copy(days = x.days.mapValues { it.value.track("c", 5.0) }) }, today)
        assertArrayEquals(d[S.LIFE], with[S.LIFE], 0.0)
    }
    @Test fun aRealLinkIsFoundAndChanceIsNot() {
        fun world(seed: Long, real: Boolean): AppData { val r = Random(seed); val cups = List(150) { r.nextInt(5) }
            return bare(150) { i -> val was = if (i > 0) cups[i - 1] else 2; val sleep = 460 + 30 * r.nextGaussian() - if (real) 14.0 * (was - 2) else 0.0
                DayLog(bed = 0, wake = sleep.toInt(), mood = (6.5 + r.nextGaussian()).coerceIn(1.0, 10.0)).track("c", cups[i].toDouble()) }.setTracker(Tracker("c", "Coffee")) }
        val l = OwnStats(Engine(world(3, true), today)).laws; assertTrue(l.any { it.id == "c" && it.law.about == listOf(S.SLEEP) && it.law.value.startsWith("-") && "shorter the next day" in it.law.text })
        println(l.first().law.text)
        val lucky = (0L until 150).count { OwnStats(Engine(world(100 + it, false), today)).laws.isNotEmpty() }; println("chance: $lucky of 150"); assertTrue("$lucky of 150", lucky <= 15)
    }

    // ---------- experiments ----------
    @Test fun onAndOffDaysAreBalanced() {
        for (seed in 1L..200L) for (block in 1..3) { val t = Trial("x", "No phone", "MOOD", today, block, 7, seed = seed); val l = (0 until t.days).map { t.on(today + it)!! }
            assertEquals(t.days / 2, l.count { it }); l.chunked(2 * block).forEach { p -> assertEquals(block, p.count { it }) }; assertNull(t.on(today - 1)); assertNull(t.on(t.end + 1)) }
        val first = (1L..2000L).count { Trial("x", "a", "MOOD", today, seed = it * 7919).on(today)!! }; assertTrue("$first of 2000 start on", first in 850..1150)
        val t = Trial("x", "a", "MOOD", today, seed = 5, missed = setOf(today + 2)); assertEquals(t, Trial.of(JSONObject(t.json().toString())))
    }
    private fun tried(seed: Long, effect: Double, pairs: Int = 14, next: Boolean = false, drift: Boolean = false): TrialAnswer? { val r = Random(seed); val t = Trial("x", "a", "MOOD", today - 2 * pairs, 1, pairs, next, seed * 31 + 7); var slow = 0.0
        val a = bare(60) { i -> val d = today - 59 + i; if (drift) slow = .8 * slow + .6 * r.nextGaussian(); val on = t.on(if (next) d - 1 else d) == true; DayLog(mood = 6 + (if (on) effect else 0.0) + (if (drift) slow else r.nextGaussian())) }
        return Engine(a.setTrial(t), today).answer(t) }
    @Test fun experimentsRarelySeeWhatIsNotThere() {
        for ((name, next, drift) in listOf(Triple("plain", false, false), Triple("next day", true, false), Triple("slow moods", false, true))) { val k = (1L..600L).count { tried(it, 0.0, next = next, drift = drift)!!.real }; println("$name: false answers $k of 600"); assertTrue("$name $k", k <= 45) }
    }
    @Test fun experimentsFindRealEffects() {
        val big = (1L..300L).count { tried(it, 1.5)!!.let { a -> a.real && a.better == 1 } }; val more = (1L..300L).count { tried(it, 1.0, 21)!!.real }; println("effect 1.5 sd in 28 days: $big of 300; 1 sd in 42 days: $more of 300"); assertTrue("$big", big > 260); assertTrue("$more", more > 230)
        assertEquals(-1, tried(4, -2.0)!!.better); val a = tried(9, 0.0)!!; assertTrue(a.least in .4..1.4); assertNull(tried(1, 1.0, 4))
    }
    @Test fun missedDaysAreLeftOut() { val t = Trial("x", "a", "MOOD", today - 27, 1, 14, seed = 3); val a = bare(28) { DayLog(mood = if (t.on(today - 27 + it)!!) 8.0 else 6.0 + it % 2) }
        val all = Engine(a, today).answer(t)!!; assertEquals(28, all.daysOn + all.daysOff); val less = Engine(a, today).answer(t.copy(missed = setOf(today - 5, today - 6)))!!; assertEquals(26, less.daysOn + less.daysOff); assertTrue(t.running(today)); assertTrue(t.done(today + 1)); assertEquals(t, a.setTrial(t).trialOn(today)); assertNull(a.setTrial(t).trialOn(today + 1)) }

    // ---------- the plan of a day ----------
    @Test fun aPlanIsNotALoggedDay() { val l = DayLog(plan = "Finish the essay"); assertTrue(l.isEmpty); assertFalse(l.blank); val a = bare(5) { if (it == 4) l else DayLog(plan = "Thing $it", planDone = it % 2 == 0, mood = 6.0) }; val e = Engine(a, today)
        assertFalse(e.logged[e.ti]); val p = Plans(e); assertEquals(2 to 4, p.kept()); assertEquals("Thing 3", p.open); assertEquals(listOf("Thing 3", "Thing 2", "Thing 1", "Thing 0"), p.recent); assertEquals(l, DayLog.of(JSONObject(l.json().toString()))); assertEquals(false, DayLog.of(JSONObject(l.copy(planDone = false).json().toString())).planDone) }

    // ---------- breaks ----------
    @Test fun aBreakPausesAStreak() {
        val a = bare(20) { if (it in 10..13) DayLog() else DayLog(mood = 8.0, habits = setOf(0)) }.let { it.copy(days = it.days.filterValues { l -> !l.isEmpty }, habitNames = listOf(NameChange(BASE, 0, "Read"))) }; val from = today - 9
        val cold = Engine(a, today); assertEquals(6, cold.streakNow(Streak.LOG)); val e = Engine(a.rest("Sick", from, from + 3), today); assertEquals(16, e.streakNow(Streak.LOG)); assertEquals(16, e.habitNow(0)); assertEquals(16, e.streakNow(Streak.MOOD))
        assertEquals(10, e[Streak.LOG][e.idx(from + 2)]); runs(e[Streak.LOG]).single().let { assertEquals(16, it.days); assertEquals(0, it.from); assertEquals(19, it.to) }
        assertEquals("exams don't pause anything", 6, Engine(a.rest("Exams", from, from + 3), today).streakNow(Streak.LOG))
        assertFalse(Event(type = "Sick", start = 1, pause = false).pauses); assertTrue(Event(type = "Exams", start = 1, pause = true).pauses); assertEquals(true, Event.of(Event(type = "Exams", start = 1, pause = true).json()).pause)
    }
    @Test fun comingBackEndsABreak() { val a = AppData().rest("Sick", today - 3, null); assertNotNull(a.breakOn(today)); val b = a.back(today); assertNull(b.breakOn(today)); assertEquals(today - 1, b.events.single().end); assertTrue(AppData().rest("Sick", today, null).back(today).events.isEmpty()) }
    @Test fun theGapIsCounted() { val a = bare(20) { DayLog(mood = 7.0) }.let { d -> d.copy(days = d.days.filterKeys { it < today - 4 }) }; assertEquals(4, Engine(a, today).gap()); assertEquals(0, Engine(a.rest("Vacation", today - 4, today - 1), today).gap()); assertEquals(0, Engine(AppData(start = today - 9), today).gap()); assertEquals(0, Engine(demo, today).gap()) }
    @Test fun noReminderWhileAway() { val s = NoteState(days = (LOCK..LOCK + 10).toSet(), streak = 11); assertNotNull(noteFor(LOCK + 11, s)); assertNull(noteFor(LOCK + 11, s.copy(rest = true))); assertTrue("Essay" in noteFor(LOCK + 11, s.copy(plan = "Essay"))!!.text) }

    // ---------- order ----------
    @Test fun categoriesFollowYourOrder() { val a = AppData(prefs = mapOf("order" to "MOOD,FIN,nonsense,MOOD"), nums = mapOf("off_FIN" to 1.0)); assertEquals(listOf(Cat.MOOD, Cat.FIN), a.order.take(2)); assertEquals(7, a.order.size); assertEquals(Cat.MOOD, a.cats[0]); assertEquals(6, a.cats.size); assertEquals("money first until you say otherwise", listOf(Cat.FIN) + (Cat.entries - Cat.FIN), AppData().order)
        assertArrayEquals("the order never changes a score", Engine(demo, today)[S.LIFE], Engine(demo.copy(prefs = demo.prefs + ("order" to "FIN,HABITS,SCREEN")), today)[S.LIFE], 1e-9) }
}

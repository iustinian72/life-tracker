package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class CalmTest {
    private val t = day(2027, 7, 1); private val demo = Demo.make(t)
    private fun snap(a: AppData, d: Int = t) = Snap(a, d)

    @Test fun sharesAlwaysMakeAHundred() { val r = java.util.Random(4); repeat(3000) { val n = 1 + r.nextInt(8); val l = List(n) { if (r.nextInt(5) == 0) 0.0 else r.nextInt(101).toDouble() }; val s = shares(l); assertEquals("$l", 100.0, s.sum(), 1e-9); val i = r.nextInt(n); val x = r.nextInt(101).toDouble(); val b = rebalance(s, i, x)
            assertEquals("$s $i $x", 100.0, b.sum(), 1e-9); assertTrue(b.all { it in 0.0..100.0 && it == Math.floor(it) }); if (n > 1) assertEquals(x, b[i], 0.0) }
        assertEquals(listOf(50.0, 30.0, 20.0), rebalance(listOf(40.0, 36.0, 24.0), 0, 50.0)); assertEquals(listOf(0.0, 50.0, 50.0), rebalance(listOf(100.0, 0.0, 0.0), 0, 0.0)) }

    @Test fun lifeScoreStaysWithinAHundred() { listOf(emptyMap(), mapOf("shareAvg" to 1.0, "shareMin" to 1.0), mapOf("shareAvg" to 0.0, "shareMin" to 0.0), mapOf("l_HEALTH" to 900.0, "w_sleep" to 700.0)).forEach { m -> val e = Engine(demo.copy(nums = demo.nums + m), t); (listOf(S.LIFE) + Cat.entries.map { S.of(it) }).forEach { s -> for (i in 0 until e.n) { val v = e[s][i]; if (v.ok) assertTrue("$m $s $v", v in -1e-9..100.0 + 1e-9) } } } }

    @Test fun partnerTimeIsOffUntilAskedFor() { assertFalse(AppData().partnerOn); val a = demo.copy(nums = demo.nums - "partner"); val off = Engine(a, t); val on = Engine(a.copy(nums = a.nums + ("partner" to 1.0)), t)
        assertTrue((0 until off.n).none { off[S.PARTNER][it].ok }); assertTrue((0 until on.n).any { on[S.PARTNER][it].ok }); assertFalse(a.shows(S.PARTNER)); assertEquals(a.days, a.copy(nums = a.nums + ("partner" to 1.0)).days) }

    @Test fun ratingGoalsMoveTheScore() { assertEquals(85.0, (0..0).map { val a = AppData(days = mapOf(t to DayLog(mood = 7.0))); Engine(a, t)[M.MOOD].last() }[0], 1e-6)
        val hard = AppData(days = mapOf(t to DayLog(mood = 7.0))).let { it.copy(goals = it.goals + (G.MOOD to listOf(Change(t, 9.0)))) }; assertTrue(Engine(hard, t)[M.MOOD].last() < 85); val easy = AppData(days = mapOf(t to DayLog(mood = 7.0))).let { it.copy(goals = it.goals + (G.MOOD to listOf(Change(t, 5.0)))) }; assertTrue(Engine(easy, t)[M.MOOD].last() > 85)
        listOf(G.MOOD, G.SOCIAL, G.PROD).forEach { k -> assertTrue(k, GOALS.any { it.key == k }) } }

    @Test fun aDayCanHoldSeveralWorkouts() { val l = DayLog().flip("Tennis").flip("Yoga"); assertEquals(listOf("Tennis", "Yoga"), l.workouts); assertTrue(l.workout == true); assertEquals(listOf("Yoga"), l.flip("Tennis").workouts); assertTrue(ALL_SPORTS.none { " + " in it }); assertEquals(ALL_SPORTS.size, ALL_SPORTS.distinct().size); assertTrue(ALL_SPORTS.size >= 100)
        assertEquals(l.workouts, DayLog.of(l.json()).workouts) }
    @Test fun everySportHasASymbol() { val m = com.lifetracker.app.ui.SPORT_ICONS; assertEquals(emptyList<String>(), ALL_SPORTS.filter { it !in m }); assertTrue(AppData().workoutTypes.all { com.lifetracker.app.ui.iconFor(it) != null }) }

    @Test fun conclusionsAreThereAndTrue() { val k = Calm(snap(demo), 7); assertTrue(k.enough); assertTrue(k.lines.size >= 2); assertTrue(k.means.size >= 5); k.met.forEach { assertTrue(it.hit in 0..it.of && it.of <= 7) }
        k.lines.forEach { assertFalse(it.text, "NaN" in it.text || "–" in it.text || it.text.contains("  ")) }
        val e = k.sn.e; val m = k.means.first { it.s == S.STEPS }; assertEquals((e.li - 6..e.li).map { e[S.STEPS][it] }.filter { it.ok }.average(), m.now, 1e-6)
        listOf(7, 30, 90).forEach { d -> val x = Calm(k.sn, d); assertTrue(x.logged <= d); x.lines.forEach { assertFalse(it.text, "NaN" in it.text) } } }
    @Test fun nothingIsConcludedFromNothing() { val k = Calm(snap(AppData()), 7); assertFalse(k.enough); assertTrue(k.lines.isEmpty() && k.means.isEmpty() && k.met.isEmpty()); val one = Calm(snap(AppData(days = mapOf(t to DayLog(steps = 4000.0)))), 7); assertFalse(one.enough); assertTrue(one.lines.isEmpty()) }
    @Test fun oneCategoryIsEnoughForConclusions() { val a = AppData(days = (0..9).associate { (t - it) to DayLog(steps = if (it < 7) 9000.0 else 4000.0) }, nums = (Cat.entries - Cat.HEALTH).associate { "off_" + it.name to 1.0 }); val k = Calm(snap(a), 7); assertTrue(k.enough); assertEquals(listOf(S.STEPS), k.means.map { it.s }); assertTrue(k.lines.any { "Steps" in it.text }) }

    @Test fun tagsAndQuestions() { assertEquals(listOf("family", "școală", "gym_day"), Diary.tags("Good #Family day, #școală and #gym_day. #family again, not a#b, #12, issue #7")); assertEquals(4, Diary.words("It's a good day.")); assertEquals(0, Diary.words(" ... "))
        val e = Engine(demo, t); (0..40).forEach { k -> val q = Diary.ask(e, t - k); assertEquals(3, q.size); assertEquals(3, q.distinct().size) }; assertNotEquals(Diary.ask(e, t, 1), Diary.ask(e, t, 2))
        val low = Engine(AppData(days = mapOf(t to DayLog(mood = 2.0, bed = 180, wake = 420))), t); assertEquals("What weighed on you today?", Diary.ask(low, t)[0]) }
    @Test fun entriesStreaksAndLookingBack() { val a = AppData(days = mapOf(t to DayLog(note = "#sea fun", mood = 9.0), t - 1 to DayLog(note = "#sea", mood = 8.0), t - 2 to DayLog(note = "x #sea", mood = 7.0), t - 4 to DayLog(note = "y"), t - 5 to DayLog(note = "  "), t.date().minusYears(1).ep() to DayLog(note = "old"))); val l = Diary.entries(a); assertEquals(5, l.size); assertEquals(t, l[0].day)
        assertEquals(3, Diary.streak(l, t)); assertEquals(3, Diary.streak(l, t + 1)); assertEquals(0, Diary.streak(l, t + 2)); assertEquals("old", Diary.back(l, t)!!.second.text); val s = Diary.themes(l).single(); assertEquals(3, s.n); assertEquals(8.0, s.mood, 1e-9) }
}

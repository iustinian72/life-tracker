package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** The page of one thing: the same numbers as everywhere else, and with few days it says what is missing. */
class MetricPageTest {
    private val t = day(2027, 7, 20); private val sn = Snap(Demo.make(t), t); private val m = sn.drives()
    private fun page(k: String) = sn.metricPage(k, m)!!

    @Test fun everythingHasAPage() { for (k in S.entries.filter { sn.data.shows(it) }.map { it.name } + m.things.map { it.key }) { val p = page(k); assertEquals(k, p.of.key); assertTrue(k, p.title.isNotBlank()); if (p.of.v.isEmpty()) { assertTrue(k, p.last90.isEmpty() && p.now == null && (p.since.isNotEmpty() || p.missing.isNotEmpty())); continue }
            assertEquals(k, 90, p.last90.size); assertEquals(t, p.last90.last().day); assertTrue(k, p.year.isNotEmpty() && p.year.all { (it.level == 0) == !it.value.ok && it.level in 0..5 }); p.often?.let { o -> assertEquals(k, o.days, o.bins.sumOf { it.days }); assertTrue(k, o.bins.size in 1..14) }; (p.drivers + p.driven + p.together).forEach { assertTrue(it.from.key == k || it.to.key == k) } }
        assertNull(sn.metricPage("nothing", m)); assertNull("partner time is off", sn.metricPage("PARTNER", m)) }
    @Test fun sameNumbersAsTrends() { for (r in sn.ins.trends.filter { it.days > 30 && sn.data.shows(it.s) }) { val p = page(r.s.name); assertEquals(r.s.name, r.d30, p.now!!.usual, 1e-9); assertEquals(r.s.name, r.days, p.days); if (r.s.dir != 0 && p.now!!.best != null) assertEquals(r.best, p.now!!.best!!.first, 1e-9); p.week?.let { w -> (0..6).forEach { if (w.mean[it].ok) assertEquals(r.weekday[it], w.mean[it], 1e-9) } } }
        val s = page("STEPS"); assertEquals(sn.e.streakNow(Streak.STEPS), s.now!!.row); val g = s.now!!.goal!!; assertEquals(sn.w.goalsMet.first { it.first == "Steps" }.third, g.first.toDouble() / g.second, 1e-9); assertEquals(8.0, page("SLEEP").last90.last().goal, 0.0) }
    @Test fun foodAndWeightAreNeverJudged() { for (k in listOf("WEIGHT", "KCAL", "CARBS", "FATS", "PROTEIN")) { val p = page(k); assertNull(k, p.now!!.best); assertEquals(k, 0, p.now!!.good); assertNull(k, p.week?.stands); assertTrue(k, p.todo == null || p.todo!!.what == Do.LOG) } }
    @Test fun fewDaysSayWhatIsMissing() { val a = AppData(start = LOCK, days = (0..2).associate { LOCK + it to DayLog(mood = 6.0 + it, bed = 1380, wake = 420) }); val s = Snap(a, LOCK + 2); val p = s.metricPage("MOOD")!!; assertEquals(3, p.days); assertEquals(8.0, p.now!!.value, 0.0); assertFalse(p.now!!.usual.ok); assertFalse(p.now!!.change.ok); assertNull(p.often); assertNull(p.week); assertNull(p.now!!.best); assertTrue(p.drivers.isEmpty() && p.rules.isNotEmpty())
        assertEquals(listOf("2 more days for your usual.", "11 more days for how often.", "18 more days for the weekdays.", "27 more days for what goes with it."), p.missing); assertEquals(Do.LOG, p.todo!!.what)
        val none = Snap(AppData(start = LOCK), LOCK).metricPage("WATER")!!; assertNull(none.now); assertEquals(0, none.days); assertEquals("5 more days for your usual.", none.missing[0]); assertEquals("Log it today", none.todo!!.text)
        try { Lang.load(File("src/main/assets/ro.json").readText()); assertEquals("Încă 2 zile ca să vezi ce e obișnuit la tine.", s.metricPage("MOOD")!!.missing[0]); assertEquals("Notează azi", none.todo.let { s.metricPage("WATER")!!.todo!!.text }) } finally { Lang.off() } }
    @Test fun anEmptyDayChangesNothing() { val b = sn.data.copy(days = sn.data.days + (t + 1 to DayLog())); val s = Snap(b, t + 1); val p = s.metricPage("MOOD")!!; assertEquals(1, p.now!!.ago); assertFalse(p.last90.last().value.ok); assertEquals(page("MOOD").days, p.days) }
    @Test fun aHabitHasNoRecord() { val p = page("habit:0"); assertNull(p.now!!.best); assertNull(p.often); assertEquals(sn.e.habitNow(0), p.now!!.row); assertEquals(30, p.now!!.goal!!.second.coerceAtLeast(30)) }
    @Test fun totalsPointToTheirParts() { assertEquals(listOf("PC", "PHONE"), page("SCREEN").parts); assertEquals(Do.LINKS, page("SCREEN").todo!!.what); assertTrue(page("LIFE").parts.contains("HEALTH")); assertTrue(page("HEALTH").parts.contains("SLEEP")) }
    @Test fun aGoodWeekdayHasToStandOut() { val r = java.util.Random(3); fun of(lift: Double) = Snap(AppData(start = LOCK, days = (0 until 140).associate { LOCK + it to DayLog(steps = 8000 + 1500 * r.nextGaussian() + if (Fmt.wd(LOCK + it) == 7) lift else 0.0) }), LOCK + 139).metricPage("STEPS")!!.week!!.stands
        assertEquals(7, of(3000.0)); assertTrue((1..20).count { of(0.0) != null } <= 3) }
    @Test fun whatToDoIsReadyToUse() { val l = m.things.map { page(it.key) }.mapNotNull { p -> p.todo?.let { p.title to it } }; l.forEach { println("   ${it.first}: ${it.second.text} | ${it.second.why}") }; assertTrue(l.isNotEmpty() && l.none { it.second.what == Do.LAB && it.second.idea == null }) }
}

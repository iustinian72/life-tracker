package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class TouchesTest {
    private val t = day(2027, 5, 5)
    @Test fun aBestIsMeasuredAgainstTheDaysBefore() { val e = Snap(Demo.make(t, 200), t).e; val l = chases(e); assertTrue(l.size >= 3)
        l.forEach { x -> val a = e[x.stat!!]; assertEquals(x.now, a[e.idx(x.day)], 1e-9); assertTrue(x.day > t - 7); assertTrue(x.share in 0.0..1.0); assertEquals(x.best, e.used(a).filter { it < e.ti - 6 }.maxOf { a[it] }, 1e-9); assertTrue(x.text(x.best).isNotBlank()) }
        assertEquals(l.map { it.beaten }.sortedDescending(), l.map { it.beaten }) }
    @Test fun noRecordsInTheFirstWeeks() { val d = LOCK + 9; assertTrue(chases(Snap(Demo.make(d, days = 10, start = LOCK), d).e).isEmpty()) }
    @Test fun everyNoteStandsInOneBook() { val all = Diary.entries(Demo.make(t, 200)); val b = books(all); assertEquals(all.size, b.sumOf { it.notes }); assertEquals(b.map { it.month }.sorted(), b.map { it.month }); assertTrue(b.all { it.month.date().dayOfMonth == 1 && it.words > 0 }); assertTrue(b.size > 3); assertTrue(books(emptyList()).isEmpty()) }
    @Test fun activityWatchBecomesHoursADay() { val z = java.time.ZoneId.systemDefault(); fun at(d: Int, h: Int, m: Int = 0) = d.date().atTime(h, m).atZone(z).toOffsetDateTime().toString()
        fun ev(w: String, s: Double, st: String) = """{"id":1,"timestamp":"$w","duration":$s,"data":{"status":"$st"}}"""
        val j = """{"buckets":{"aw-watcher-afk_pc":{"type":"afkstatus","client":"aw-watcher-afk","events":[${ev(at(t - 1, 10), 7200.0, "not-afk")},${ev(at(t - 1, 12), 3600.0, "afk")},${ev(at(t - 1, 23), 7200.0, "not-afk")},${ev("nonsense", 60.0, "not-afk")}]},
            "aw-watcher-window_pc":{"type":"currentwindow","client":"aw-watcher-window","events":[{"timestamp":"${at(t - 1, 10)}","duration":999,"data":{"app":"secret"}}]},"aw-watcher-android-test":{"type":"currentwindow","client":"aw-android","events":[{"timestamp":"${at(t - 2, 9)}","duration":1800,"data":{"app":"x"}}]}}}"""
        val p = past(j.toByteArray(), t); assertEquals("ActivityWatch", p.from); assertEquals(setOf(t - 2, t - 1, t), p.all); assertEquals(180, p.days.getValue(t - 1).pc); assertEquals(60, p.days.getValue(t).pc); assertEquals(30, p.days.getValue(t - 2).phone); assertNull(p.days.getValue(t - 2).pc); assertEquals(1, p.lost.size)
        assertEquals(180, AppData(start = t).bring(p, t).days.getValue(t - 1).pc) }
    @Test fun otherJsonIsRefusedInWords() { for (x in listOf("{}", "{\"buckets\":{}}", "{broken")) assertTrue(runCatching { past(x.toByteArray(), t) }.exceptionOrNull() is IllegalArgumentException) }
    @Test fun whatCameByItself() { assertEquals(0 to 0, byItself(DayLog())); val l = DayLog(steps = 5000.0, bed = 1400, wake = 400, mood = 7.0, water = 500.0, habits = setOf(1, 2), auto = setOf("steps", "sleep", "h2")); assertEquals(3 to 6, byItself(l)) }
    @Test fun noTwoMonthsInARowAreTheSame() { val s = Snap(Demo.make(t, 390), t); var d = t; val l = ArrayList<String>(); repeat(11) { character(s, d)?.let { l.add(it.id) }; d = d.date().withDayOfMonth(1).minusDays(1).ep() }; assertTrue(l.size > 8); assertTrue("$l", l.zipWithNext().count { (a, b) -> a == b } <= 1) }
    /** A flight as 2.1 wrote it, with its stages and one of its own: nothing breaks, the notes stay, and it goes on with the new tree. */
    @Test fun aFlightFromTheVersionBefore() { val s = t - 30; fun days(a: Int, n: Int) = (0 until n).joinToString(",") { "${s + a + it}" }
        val old = mapOf("cq:war1" to """{"n":"Win back the night","p":"sleep","s":$s,"d":60,"v":"I wake up before the alarm","f":[["SLEEP",8.5],["BED",22.75],["own:energy",7.5],["habit:3",0.85]]}""", "cqi:war1:a" to "$s|${days(0, 5)}", "cqi:war1:b" to "${s + 5}|${days(5, 10)}", "cqi:war1:oabc" to "${s + 16}|${days(16, 3)}", "cqo:war1:abc" to "5|A stage of my own", "cqd:war1:1" to "$s|Lights out at 22:45", "cqn:war1:${s + 1}" to "3|Bad night.")
        val a = Demo.make(t, 200).let { d -> d.copy(prefs = d.prefs.filterKeys { !it.startsWith("cq") } + old) }; val sn = Snap(a, t); val c = a.conquests().single(); val g = Campaign(sn, c); assertTrue(g.ground in 0.0..1.0); assertEquals(1, a.decrees("war1").size); assertEquals(1, a.fieldNotes("war1").size); assertNotNull(g.route); assertNotNull(wins(sn)); assertTrue(sn.levels.points.all > 0)
        val later = Snap(a, t + 40); Campaign(later, c).let { x -> assertTrue(x.ground in 0.0..1.0); x.debrief().forEach { q -> assertTrue(q.title.isNotEmpty()) } }; assertEquals(a.prefs, AppData.restore(AppData.backup(a)).prefs) }
    /** Resting heart rate fills itself in, doesn't count as a day you logged, moves no score, and a number you typed stays. */
    @Test fun theHeartStaysOutOfTheScore() { val l = merge(DayLog(), PhoneDay(heart = 58.0)); assertEquals(58.0, l.own[HEART]!!, 0.0); assertTrue(l.isEmpty); assertFalse(l.hasDaily); assertEquals(1 to 1, byItself(l)); assertEquals(61.0, merge(l, PhoneDay(heart = 61.0)).own[HEART]!!, 0.0); val mine = l.track(HEART, 70.0).owned(l); assertEquals(70.0, merge(mine, PhoneDay(heart = 61.0)).own[HEART]!!, 0.0); assertTrue(mine.hasDaily); assertEquals(DayLog(), merge(DayLog(), PhoneDay(heart = 999.0)))
        val a = Demo.make(t, 60); val b = a.copy(trackers = a.trackers + heartTracker(t - 60), days = a.days.mapValues { (_, d) -> merge(d, PhoneDay(heart = 60.0)) }); val x = Snap(a, t).e[S.LIFE]; val y = Snap(b, t).e[S.LIFE]; x.indices.forEach { i -> assertTrue(x[i].isNaN() && y[i].isNaN() || x[i] == y[i]) }; assertEquals(b.days, AppData.restore(AppData.backup(b)).days) }
}

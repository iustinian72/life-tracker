package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import kotlin.math.abs

/** What version 1.3 added: recaps, Wrapped, one notification a day, the lock and phone data. */
class YearTest {
    private val jan = day(2028, 1, 10)
    private val full by lazy { Demo.make(jan, days = 380, start = LOCK) }
    private val sn by lazy { Snap(full, jan) }

    @Test fun wrappedMatchesTheDays() { val r = Recap.year(sn, 2027); val ds = full.days.filterKeys { it in LOCK..day(2027, 12, 31) }; assertEquals(365, r.days)
        assertEquals(ds.values.sumOf { it.steps ?: 0.0 }, r.sum(S.STEPS), .01); assertEquals(ds.values.sumOf { (it.water ?: 0.0) }, r.sum(S.WATER), .01); assertEquals(ds.values.sumOf { ((it.pc ?: 0) + (it.phone ?: 0)) / 60.0 }, r.sum(S.SCREEN), .01)
        assertEquals(ds.values.sumOf { if (it.bed != null && it.wake != null) Math.floorMod(it.wake!! - it.bed!!, 1440) / 60.0 else 0.0 }, r.sum(S.SLEEP), .01)
        val tx = full.txs.filter { it.date in LOCK..day(2027, 12, 31) && it.type == "Expense" }; assertEquals(tx.sumOf { it.amount }, r.spends.sumOf { it.amount }, .001); assertEquals(tx.groupBy { it.category }.maxOf { (_, l) -> l.sumOf { it.amount } }, r.topSpend!!.value, .001)
        val e = sn.e; assertEquals((LOCK..day(2027, 12, 31)).map { e[S.LIFE][e.idx(it)] }.filter { it.ok }.max(), e[S.LIFE][r.best!!], 1e-9); assertEquals(12, r.months(S.LIFE).size); assertTrue(r.streaks.all { it.second <= 365 }); assertTrue(r.persona.name.isNotEmpty() && "NaN" !in r.persona.text) }
    @Test fun streaksDoNotLeakIn() { val all = AppData(start = LOCK, days = (LOCK..LOCK + 40).associateWith { DayLog(steps = 20000.0) }); val s = Snap(all, LOCK + 40); assertEquals(10, Recap(s, LOCK + 20, LOCK + 29).streaks.first { it.first == Streak.STEPS }.second); assertEquals(41, s.e.streakNow(Streak.STEPS)) }
    @Test fun wrappedShowsOnlyInJanuary() { assertEquals(2027, RecapList(sn, false).onHome); fun home(d: Int, a: AppData = full) = RecapList(Snap(a.copy(days = a.days.filterKeys { it <= d }), d), false)
        assertEquals(2027, home(day(2028, 1, 1)).onHome); assertEquals(2027, home(day(2028, 1, 15), full).onHome); assertNull(home(day(2028, 1, 16)).onHome); assertNull(home(day(2027, 12, 31)).onHome); assertTrue(2027 !in home(day(2027, 12, 31)).years)
        val old = Demo.make(day(2027, 1, 5)); val l = RecapList(Snap(old, day(2027, 1, 5)), false); assertNull(l.onHome); assertTrue(2026 !in l.years); assertTrue(RecapList(Snap(old, day(2027, 1, 5)), true).years.isNotEmpty()) }
    @Test fun smallAndEmptyPeriodsAreSafe() { val a = AppData(start = LOCK, days = (LOCK..LOCK + 2).associateWith { DayLog(mood = 7.0) }); val s = Snap(a, LOCK + 8); val l = RecapList(s, false); assertTrue(l.years.isEmpty() && l.months.isEmpty()); l.weeks.forEach { val r = Recap.week(s, it); assertFalse("NaN" in r.persona.text) }; assertTrue(RecapList(Snap(AppData(), LOCK), false).weeks.isEmpty()) }

    @Test fun neverTwoNotesInADay() { val days = HashSet<Int>(); val years = HashMap<Int, Int>(); val seen = HashSet<Int>(); var last = 0; val kinds = HashMap<String, Int>(); val rnd = java.util.Random(4)
        for (d in day(2026, 12, 20)..day(2028, 2, 10)) { var shown = 0
            for (turn in 0..3) { val n = noteFor(d, NoteState("Ana", days.toSet(), years, 0, last, seen.toSet(), null, true)); if (n != null) { shown++; last = d; kinds.merge(n.kind, 1, Int::plus); if (n.kind == "year") seen += n.open.substringAfter(":").toInt(); assertFalse(n.title, "  " in n.title || n.title.isBlank()); assertTrue(d >= LOCK) }
                if (turn == 1 && rnd.nextInt(10) < 6 && d >= LOCK) { days += d; years.merge(d.date().year, 1, Int::plus) } }
            assertTrue(shown <= 1) }
        assertEquals(1, kinds["year"]); assertEquals(1, kinds["open"]); assertTrue(kinds["month"]!! in 11..13); assertTrue(kinds["week"]!! > 30); println(kinds) }
    @Test fun notesStayQuiet() { val d = day(2027, 3, 10); fun s(vararg x: Int, last: Int = 0, streak: Int = 0, off: Set<String> = emptySet()) = NoteState(days = x.toSet(), last = last, streak = streak, off = off, autoBackup = true)
        assertNull(noteFor(d, s(d, d - 1))); assertNull(noteFor(d, s(d - 1, last = d))); assertNull(noteFor(d, s(d - 1, off = setOf("log")))); assertNotNull(noteFor(d, s(d - 1))); assertNull(noteFor(d, s(d - 5))); assertNotNull(noteFor(d, s(d - 7)))
        for (k in 0..11) noteFor(d + k, s(d + k - 2, streak = 40))?.let { assertFalse(it.title + it.text, "40" in it.title + it.text) } ; assertNull(noteFor(LOCK - 1, s(LOCK - 2))) }
    @Test fun alarmTimes() { val t = 20 * 60 + 30; assertEquals(LocalDateTime.of(2027, 3, 10, 20, 30), Reminder.next(LocalDateTime.of(2027, 3, 10, 9, 0), t)); assertEquals(LocalDateTime.of(2027, 3, 11, 20, 30), Reminder.next(LocalDateTime.of(2027, 3, 10, 20, 30), t))
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), Reminder.next(LocalDateTime.of(2026, 12, 31, 21, 0), t)); assertEquals(LocalDateTime.of(2027, 5, 1, 11, 0), Reminder.next(LocalDateTime.of(2027, 4, 30, 23, 0), t)) }

    @Test fun yourValuesBeatThePhone() { val p = PhoneDay(8000.0, 1380, 420); val a = merge(DayLog(), p); assertEquals(setOf("steps", "sleep"), a.auto); assertTrue(a.isEmpty); assertFalse(a.blank); assertEquals(9000.0, merge(a, p.copy(steps = 9000.0)).steps!!, .0)
        val mine = a.copy(steps = 5000.0).owned(a); assertEquals(5000.0, merge(mine, p).steps!!, .0); assertEquals(setOf("sleep"), mine.auto); assertFalse(mine.isEmpty); assertEquals(6.0, merge(DayLog(steps = 6.0), p).steps!!, .0); assertEquals(a, DayLog.of(a.json()))
        val e = Engine(AppData(start = LOCK, days = mapOf(LOCK to a, LOCK + 1 to DayLog(mood = 7.0))), LOCK + 1); assertFalse(e.logged[e.idx(LOCK)]); assertEquals(8000.0, e[S.STEPS][e.idx(LOCK)], .0); assertEquals(1, e.streakNow(Streak.LOG)) }
    @Test fun sleepPiecesJoin() { val d = LOCK.toLong() * 1440; val n = nights(listOf(d - 60 to d + 180, d + 200 to d + 421, d + 840 to d + 880)); assertEquals(mapOf(LOCK to (1380 to 420)), n); assertTrue(nights(listOf(d + 5 to d + 5)).isEmpty()) }
    @Test fun nameIsGentle() { assertEquals("All good, Ana", called("All good", "Ana")); assertEquals("Good day, Ana. Keep going.", called("Good day. Keep going.", "Ana")); assertEquals("All good", called("All good", "")); val k = (0..29).count { called("Hi", "Ana", it) == "Hi" }; assertTrue("$k", k in 5..15)
        val a = AppData(prefs = mapOf("name" to "Ana")); assertEquals("Ana", AppData.restore(AppData.backup(a)).name) }
}

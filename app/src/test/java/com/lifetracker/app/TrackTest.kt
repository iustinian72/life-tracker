package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import com.lifetracker.app.engine.Clock
import java.time.*

/** What version 1.4 added: runs to the second, the optional counter, food and phone time, StayFree files and the Curiosity Program. */
class TrackTest {
    private val today = day(2027, 7, 1); private val demo = Demo.make(today)

    @Test fun runsKeepTheirSeconds() { val l = DayLog().runTime(25.5).runDistance(5.0); assertEquals("25:30", hms(l.runMinutes!!)); assertEquals("5:06", hms(paceOf(l.speed!!))); assertEquals("1:02:05", hms(62 + 5 / 60.0)); assertEquals(l, DayLog.of(JSONObject(l.json().toString())))
        assertEquals("whole minutes saved by 1.3", 30.0, DayLog.of(JSONObject("""{"rm":30}""")).runMin!!, .0)
        for (s in 150..900) assertEquals(hms(s / 60.0), hms(paceOf(DayLog().runPace(s / 60.0).speed!!))) }
    @Test fun runFieldsNeverContradict() { val l = DayLog().runTime(30.0).runDistance(5.0).runPace(5.0); assertNull(l.runMin); assertEquals(25.0, l.runMinutes!!, 1e-9); assertEquals(5.0, l.distance!!, .0)
        val t = l.runTime(20.0); assertNull(t.runSpeed); assertEquals(15.0, t.speed!!, 1e-9); val k = DayLog().runTime(30.0).runPace(6.0); assertEquals(5.0, k.distance!!, 1e-9); assertEquals(12.0, k.runDistance(6.0).speed!!, 1e-9); assertNull(k.runPace(null).speed) }

    @Test fun counterIsOffUntilAsked() { assertFalse(demo.counterOn); val a = Engine(demo, today); assertTrue(a[S.COUNTER].all { it.isNaN() }); assertTrue(a[M.COUNTER].all { it.isNaN() }); val on = demo.copy(nums = demo.nums + ("counter" to 1.0)); val b = Engine(on, today); assertTrue(b[S.COUNTER].any { it.ok })
        for (i in 0 until a.n) if (a[M.SCREEN][i].ok) assertEquals("screen time is the whole score", a[M.SCREEN][i], a[S.SCREENC][i], 1e-9)
        val s = Snap(demo, today); assertTrue(s.w.alerts.none { "counter" in it.name.lowercase() }); val texts = (s.ins.sameDay + s.ins.nextDay + s.ins.winning + s.ins.danger + s.money.laws).map { it.text } + s.say.home.map { it.text } + listOfNotNull(s.ins.recipeText, s.ins.warningText); assertTrue(texts.none { "counter" in it.lowercase() }); assertEquals(28, Snap(on, today).w.alerts.size)
        assertEquals("nothing is lost", demo.days, AppData.restore(AppData.backup(demo)).days) }

    @Test fun foodAndPhoneRespectYou() { val p = PhoneDay(kcal = 2100.0, protein = 120.0, carbs = 210.0, fats = 80.0, water = 1500.0, phone = 95); val a = merge(DayLog(), p); assertEquals(setOf("food", "water", "phone"), a.auto); assertTrue(a.isEmpty); assertEquals(a, DayLog.of(a.json()))
        assertEquals(2300.0, merge(a, p.copy(kcal = 2300.0)).kcal!!, .0); val mine = a.copy(protein = 130.0).owned(a); val m = merge(mine, p.copy(kcal = 9.0, phone = 100)); assertEquals(130.0, m.protein!!, .0); assertEquals(2100.0, m.kcal!!, .0); assertEquals(100, m.phone); assertFalse(mine.isEmpty)
        assertEquals(40, merge(DayLog(phone = 40), p).phone); assertNull(merge(DayLog(kcal = 500.0), p).protein); assertEquals(DayLog(), merge(DayLog(), PhoneDay(kcal = 0.0)))
        assertEquals("com.x.mynetdiary.ad", foodSource(mapOf("other" to 3000.0, "com.x.mynetdiary.ad" to 1800.0))); assertEquals("b", foodSource(mapOf("a" to 1.0, "b" to 2.0))) }

    @Test fun phoneTimeCountsOneAppAtATime() { val z = ZoneId.of("Europe/Bucharest"); val d = day(2027, 3, 10); val t = d.date().atStartOfDay(z).toInstant().toEpochMilli(); val m = 60000L; fun at(x: Long) = t + x * m
        val log = listOf(Use(at(10), "a", "1", 1), Use(at(20), "a", "1", 2), Use(at(20), "a", "2", 1), Use(at(21), "a", "1", 2), Use(at(30), "b", "1", 1), Use(at(31), "a", "2", 2), Use(at(40), "", "", 0), Use(at(50), "home", "1", 1), Use(at(60), "b", "1", 1), Use(at(65), "b", "1", 2), Use(at(1430), "a", "1", 1), Use(at(1450), "a", "1", 2), Use(at(1500), "b", "1", 1))
        val r = foreground(log, at(1507), z, setOf("home")); assertEquals(mapOf("a" to 30 * m, "b" to 15 * m), r[d]); assertEquals(mapOf("a" to 10 * m, "b" to 7 * m), r[d + 1])
        val dst = day(2027, 3, 28); val s = dst.date().atStartOfDay(z).toInstant().toEpochMilli(); assertEquals("a 23-hour day", 23 * 60 * m, foreground(listOf(Use(s - m, "a", "1", 1)), s + 30 * 60 * m, z)[dst]!!["a"]) }

    @Test fun stayFreeFiles() { val a = day(2027, 1, 3); val b = day(2027, 1, 4); val want = mapOf(a to 75, b to 31)
        assertEquals(want, stayFree("\uFEFFApp,Device,\"January 3, 2027\",\"January 4, 2027\"\nYouTube,Phone,1h 5m 10s,30m\n\"Maps, Go\",Phone,9m 50s,45s\nTotal Usage,,1h 15m,30m 45s\n"))
        assertEquals(want, stayFree("Date;App;Usage\n03/01/2027;YouTube;01:05:10\n03/01/2027;Maps;00:09:50\n04/01/2027;YouTube;00:30:45\n")); assertEquals(want, stayFree("Date,Total usage\n2027-01-03,1h 15m\n2027-01-04,31 min\n"))
        assertEquals("month first when it has to be", setOf(day(2027, 1, 4), day(2027, 1, 25)), stayFree("Date,Total\n1/4/2027,5m\n1/25/2027,6m\n").keys)
        for (bad in listOf("", "hello", "Date,Total\n2027-01-03,lots\n", "Date,Total\n2027-01-03,25h\n")) assertTrue(bad, runCatching { stayFree(bad) }.exceptionOrNull() is IllegalArgumentException)
        assertNull(seconds("5 apples")); assertNull(seconds("Maps")); assertEquals(3723L, seconds("1 hr 2 mins 3 secs")); assertEquals(0L, seconds("0s")) }

    @Test fun observationsCount() { val (n, k) = observations(Snap(demo, today).e); assertTrue("$n", n > 0); assertTrue("$k", k in 1..S.entries.size) }

    @Test fun daresVary() { for (c in listOf(Cat.entries.toList(), listOf(Cat.MOOD), listOf(Cat.FIN, Cat.HABITS))) { val ok = DARES.filter { it.cat == null || it.cat in c }; val l = (0 until ok.size).map { dareFor(today + it, c) }; assertEquals("each comes round once", ok.toSet(), l.toSet()); (0..400).forEach { assertNotSame(dareFor(today + it, c), dareFor(today + it + 1, c)); assertNotSame(dareFor(today + it, c), dareFor(today + it, c, 1)) } }
        val a = AppData().dared(5, true).dared(6, true).dared(5, false); assertEquals(setOf(6), a.dares); assertEquals(setOf(6), AppData.restore(AppData.backup(a)).dares) }
    @Test fun memoriesPreferNotes() { val t = LOCK + 200; val m = (t.date().minusMonths(1)).ep(); val q = (t.date().minusMonths(3)).ep(); val a = AppData(start = LOCK, days = mapOf(m to DayLog(mood = 8.0, note = "Sea trip"), q to DayLog(mood = 5.0))); assertEquals("Sea trip", memoryOf(Engine(a, t))!!.note); assertNull(memoryOf(Engine(AppData(start = LOCK), t))); assertNotNull(memoryOf(Engine(demo, today))) }
    @Test fun timersAdd() { assertEquals(75, Clock.SCHOOL.add(DayLog(school = 30), 45 * 60000L)!!.school); assertNull(Clock.WORKOUT.add(DayLog(), 20000)); assertTrue(Clock.WORKOUT.add(DayLog(), 60000)!!.workout); assertEquals("25:37", hms(Clock.RUN.add(DayLog(), (25 * 60 + 37) * 1000L)!!.runMin!!)); assertEquals(1439, Clock.OUTSIDE.add(DayLog(), 90L * 3600000)!!.outside) }
    @Test fun searchFinds() { val l = listOf("Guide", "Total sleep", "Sleep", "Look and icon theme dark"); assertEquals(listOf("Sleep", "Total sleep"), find("slee", l) { it }); assertEquals(1, find("dark look", l) { it }.size); assertTrue(find("  ", l) { it }.isEmpty()) }
    @Test fun calculationIsQuick() { val d = Demo.make(day(2028, 1, 10), days = 370, start = LOCK); repeat(3) { Snap(d, day(2028, 1, 10)).let { it.w.open; it.ins.topLaws } }; fun ms(f: () -> Unit) = (0..4).minOf { val t = System.nanoTime(); f(); (System.nanoTime() - t) / 1000000 }
        println("engine ${ms { Engine(d, day(2028, 1, 10)) }} ms, snap ${ms { Snap(d, day(2028, 1, 10)).let { it.w.open; it.ins.topLaws } }} ms, laws ${ms { Insights(Engine(d, day(2028, 1, 10))).topLaws }} ms, forecasts ${ms { Forecasts(Engine(d, day(2028, 1, 10))).risks }} ms") }
}

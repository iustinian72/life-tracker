package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.util.Random
import kotlin.math.*

/** Rare days and easy ways to fool oneself. */
class NicheTest {
    @After fun back() { Night.zone = null }
    /** Days that calendars get wrong: leap days, the 53rd week, the last and the first day of a year, and months of four weeks. */
    @Test fun everyOddDateWorks() { val full = Demo.make(day(2029, 1, 10), 760); for (d in listOf(day(2028, 2, 28), day(2028, 2, 29), day(2028, 3, 1), day(2027, 12, 31), day(2028, 1, 1), day(2028, 12, 31), day(2029, 1, 1), day(2027, 2, 28), day(2027, 3, 28), day(2027, 10, 31))) { val a = full.copy(days = full.days.filterKeys { it <= d }, txs = full.txs.filter { it.date <= d }); val s = Snap(a, d); val all = s.say.home.map { it.text } + s.w.alerts.mapNotNull { it.detail } + s.ins.sameDay.map { it.text } + PETS.flatMap { barks(it, s, true, 12) }.map { it.text } + Diary.entries(a).let { l -> listOfNotNull(Diary.back(l, d)?.first) } + listOfNotNull(memoryOf(s.e)?.ago); all.forEach { assertFalse("${Fmt.date(d)}: $it", "NaN" in it || "null" in it || "Infinity" in it) }; s.money.safeToSpend.let { assertTrue(it.isFinite() && it >= 0) }; s.plan.toString() } }
    /** Flying west at night: the phone's date goes back while tomorrow is already logged. */
    @Test fun tomorrowMayAlreadyBeLogged() { val t = day(2028, 5, 10); val a = Demo.make(t, 120); for (back in 1..3) { val s = Snap(a, t - back); assertEquals(t - back, s.e.today); assertEquals(Snap(a.copy(days = a.days.filterKeys { it <= t - back }, txs = a.txs.filter { it.date <= t - back }), t - back).e[S.LIFE].toList(), s.e[S.LIFE].toList()); s.w.alerts.size; s.say.home.size; barks(JENICA, s, false, 9).size } }
    /** The sums of a month don't depend on how long it is, and a year has all of its days. */
    @Test fun yearsHaveAllTheirDays() { val a = Demo.make(day(2029, 1, 10), 760); val e = Engine(a, day(2028, 12, 31)); assertEquals(366, (day(2028, 1, 1)..day(2028, 12, 31)).count { it in e.first..e.today }); val m = Money(Engine(a, day(2028, 2, 29))); assertEquals(29, m.dim); assertEquals(0, m.daysLeft); assertEquals(28, Money(Engine(a, day(2027, 2, 27))).dim) }
    /** On the home screen anyone can read along. */
    @Test fun theWidgetKeepsSecrets() { val t = day(2028, 3, 10); val d = Demo.make(t, 200).let { it.copy(nums = it.nums + ("counter" to 1.0), days = it.days.mapValues { (_, l) -> l.copy(counter = 2, partner = true, note = "secretnote", mood = 2.0) }) }; for (p in PETS) { val all = aloud(p, d, t); assertTrue(all.size > 30); all.forEach { assertFalse(it.text, listOf("counter", "partner", "secretnote", "lei for", "your days show").any { w -> w in (it.text + it.title).lowercase() } || Regex("\\d+ (kcal|kg)").containsMatchIn(it.text)) } } }
    /** No "-0 lei", no "1 h 60", no endless numbers. */
    @Test fun numbersAtTheEdge() {
        assertEquals("0", Fmt.n0(-.3)); assertEquals("0.0", Fmt.n1(-.04)); assertEquals("0.0", Fmt.signed(-.04)); assertEquals("0.0", Fmt.signed(.04)); assertEquals("-0.1", Fmt.signed(-.06)); assertEquals("0", Fmt.sum(-.004)); assertEquals("0", Fmt.trim(-.01)); assertEquals("2 h", Fmt.dur(1.9999)); assertEquals("1 h", Fmt.dur(59.6 / 60)); assertEquals("0 min", Fmt.dur(-.001)); assertEquals("00:00", Fmt.clock(23.9999)); assertEquals("23:59", Fmt.clock(-1 / 60.0))
        listOf(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN).forEach { v -> listOf(Fmt.n0(v), Fmt.n1(v), Fmt.pct(v), Fmt.dur(v), Fmt.clock(v), Fmt.signed(v)).forEach { assertEquals("–", it) } }
        val r = Random(5); repeat(20000) { val v = (r.nextDouble() - .5) * 10.0.pow(r.nextInt(7) - 2); (listOf(Fmt.n0(v), Fmt.n1(v), Fmt.trim(v), Fmt.sum(v), Fmt.signed(v), Fmt.dur(v), Fmt.pct(v)) + S.entries.map { Fmt.stat(it, v) }).forEach { t -> assertFalse("$v gives $t", Regex("^[-+]0([.,]0+)?($|[^\\d.,])").containsMatchIn(t) || " 60" == t.takeLast(3)) } }
    }
    private val ro = ZoneId.of("Europe/Bucharest")
    @Test fun theNightTheClocksChange() {
        Night.zone = ro; val spring = day(2027, 3, 28); val autumn = day(2027, 10, 31)
        assertEquals(7.0, Night.slept(spring, 1380, 420), 1e-9); assertEquals(9.0, Night.slept(autumn, 1380, 420), 1e-9); assertEquals(8.0, Night.slept(spring + 1, 1380, 420), 1e-9); assertEquals(8.0, Night.slept(spring - 1, 1380, 420), 1e-9)
        assertEquals("to bed after the jump", 3.5, Night.slept(spring, 270, 480), 1e-9); assertEquals("up before the jump", 3.0, Night.slept(spring, 1380, 120), 1e-9); assertEquals("in bed after midnight", 6.0, Night.slept(spring, 60, 480), 1e-9)
        for (z in listOf("UTC", "Asia/Tokyo", "Asia/Kathmandu")) { Night.zone = ZoneId.of(z); for (d in spring - 400..spring + 400 step 7) assertEquals(z, 0.0, Night.shift(d, 1380, 420), 0.0) }
        Night.zone = ZoneId.of("Australia/Lord_Howe"); val all = (spring - 200..spring + 200).map { Night.shift(it, 1380, 420) }.filter { it != 0.0 }; assertEquals("half an hour, twice a year", setOf(.5, -.5), all.toSet())
        Night.zone = ro; for (y in 2027..2040) assertEquals("$y", 0.0, (day(y, 1, 1)..day(y, 12, 31)).sumOf { Night.shift(it, 1380, 420) }, 1e-9)
        val e = Engine(AppData(start = spring - 3, days = (spring - 3..spring).associateWith { DayLog(bed = 1380, wake = 420) }), spring); assertEquals(listOf(8.0, 8.0, 8.0, 7.0), e[S.SLEEP].toList())
    }
    private fun two(seed: Long, n: Int, push: Double, drift: Double, now: Double = 0.0): Engine { val r = Random(seed); val t = day(2028, 6, 1); var m = 0.0; var s = 0.0; val ph = r.nextDouble() * 6; val days = HashMap<Int, DayLog>()
        for (i in 0 until n) { val was = m; val slow = drift * sin(i / 34.0 + ph); m = .3 * was + r.nextGaussian(); s = .3 * s + push * was + now * m + r.nextGaussian(); days[t - n + 1 + i] = DayLog(steps = 9000 + 1500 * (m + slow), water = 1800 + 300 * (s + slow)) }; return Engine(AppData(start = t - n + 1, days = days), t) }
    /** Two things that only share the seasons must not seem to lead each other. */
    @Test fun seasonsLeadNobody() {
        fun false1(drift: Double, half: Int = 21) = (1L..200).count { two(it, 200, 0.0, drift).leads(S.STEPS, S.WATER, half)!!.way != 0 }
            println("before: ${false1(1.5, 9999)} of 200 with seasons")
            val calm = false1(0.0); val season = false1(1.5); println("false leads of 200: $calm without seasons, $season with them"); assertTrue("$calm", calm <= 22); assertTrue("$season", season <= 22)
        val real = (1L..60).map { two(500 + it, 200, .5, 1.5).leads(S.STEPS, S.WATER)!!.way }; val right = real.count { it == 1 }; println("a real one is found in $right of 60, the wrong way round in ${real.count { it == -1 }}"); assertTrue("$right", right >= 50); assertTrue(real.none { it == -1 })
    }
    /** The older links, asked the same: both things only follow the seasons, or only a slow trend. */
    @Test fun seasonsMakeNoLaws() {
        fun share(n: Int, drift: Double, fix: (DoubleArray) -> DoubleArray) = (1L..200).count { val e = two(900 + it, n, 0.0, drift); (linkOf(fix(e.adj(S.STEPS)), fix(e.adj(S.WATER)))?.p ?: 1.0) <= .05 }
        // through the whole app, not only the formula
        for (n in listOf(60, 200, 360)) { val k = (1L..60).count { val e = two(1900 + it, n, 0.0, 1.5); Insights(e).sameDay.any { l -> S.STEPS in l.about && S.WATER in l.about } }; println("$n days with seasons: $k of 60 people are shown a link that isn't there"); assertTrue("$k", k <= 7) }
        val yes = (1L..60).count { val e = two(2900 + it, 200, 0.0, 1.5, .5); Insights(e).sameDay.any { l -> S.STEPS in l.about && S.WATER in l.about } }; println("a real one is still found by $yes of 60"); assertTrue("$yes", yes >= 54)
        for (n in listOf(60, 200, 360)) println("$n days: same-day links by chance ${share(n, 0.0) { it }} of 200, with seasons ${share(n, 1.5) { it }}, with seasons taken out ${share(n, 1.5) { quick(it) }}, mild seasons ${share(n, .5) { it }} and ${share(n, .5) { quick(it) }}")
    }
    private fun lab(seed: Long, tries: Int, effect: Double): Engine { val r = Random(seed); val t = day(2028, 6, 1); val from = t - tries * 30; val l = (0 until tries).map { k -> Trial("t$k", if (k % 2 == 0) "A walk" else "a walk ", S.MOOD.name, from + k * 30, 1, 14, seed = r.nextLong()) }
        return Engine(AppData(start = from - 5, trials = l, days = (from - 5..t).associateWith { d -> DayLog(mood = (6 + r.nextGaussian() * 1.5 + if (l.any { it.on(d) == true }) effect else 0.0).coerceIn(1.0, 10.0)) }), t) }
    /** Whoever repeats a useless experiment five times finds "it helps" in one of them far too often. Weighed together it stays honest. */
    @Test fun repeatingDoesNotMakeItTrue() {
        var single = 0; var joint = 0; for (s in 1L..150) { val e = lab(s, 5, 0.0); if (e.data.trials.any { e.labReport(it)!!.real }) single++; if (e.labTogether(e.data.trials[0])!!.real) joint++ }; println("of 150 people who repeat it five times, $single see it work once, $joint are told so when all tries count"); assertTrue("$single", single > 20); assertTrue("$joint", joint <= 15)
        val e = lab(3, 3, .8); val a = e.labTogether(e.data.trials[1])!!; assertEquals(3, e.labTries(e.data.trials[0]).size); assertEquals(84, a.points.size); assertEquals(42, a.pairs.size); assertTrue(a.high - a.low < e.data.trials.minOf { e.labReport(it)!!.let { r -> r.high - r.low } }); assertNull(lab(4, 1, 0.0).let { it.labTogether(it.data.trials[0]) })
    }
    /** A range that promises 8 in 10 has to catch about 8 in 10, for tomorrow and for a week from now, on calm people, jumpy ones and ones with rare bad days. */
    @Test fun forecastsKeepTheirPromise() { val t = day(2028, 5, 20); for (kind in 0..2) { var one = 0; var seven = 0; var oldSeven = 0; var n = 0; var said = 0; var tried = 0
        for (seed in 1..140) { val r = java.util.Random(seed * 77L + kind); val first = t - 170; var lvl = 6.0; val v = DoubleArray(178) { i -> lvl = 6 + (if (kind == 1) .3 else .75) * (lvl - 6) + r.nextGaussian() * (if (kind == 0) .6 else 1.0); val q = lvl + (if (Fmt.wd(first + i) >= 6) .6 else 0.0) - (if (kind == 2 && r.nextInt(12) == 0) 3.0 else 0.0); (q.coerceIn(1.0, 10.0) * 10).roundToInt() / 10.0 }
            val a = AppData(start = first, days = (0..170).associate { first + it to DayLog(mood = v[it], bed = 1380, wake = 400 + r.nextInt(90)) }); val f = Forecasts(Engine(a, t)); val fc = f[S.MOOD]; val o = f.outlook(S.MOOD); assertEquals(7, o.size); assertTrue(fc.wide.zipWithNext().all { (x, y) -> y >= x }); n++
            if (v[171] in o[0].lo - 1e-9..o[0].hi + 1e-9) one++; if (v[177] in o[6].lo - 1e-9..o[6].hi + 1e-9) seven++; if (abs(v[177] - o[6].value) <= 1.2816 * fc.rmse) oldSeven++; said += fc.hit; tried += fc.tried }
        println("kind $kind: tomorrow $one, in a week $seven (before: $oldSeven) of $n; tracked ${100 * said / tried}%"); assertTrue("$one", one in (n * .70).toInt()..(n * .93).toInt()); assertTrue("$seven", seven in (n * .70).toInt()..(n * .95).toInt()) } }
    /** Exams that took two points of mood last time are expected to do so again. Ones that did nothing change nothing. */
    @Test fun eventsAheadCount() { val t = day(2028, 5, 20); fun f(drop: Double, seed: Long): Pair<Forecasts, Forecasts> { val r = java.util.Random(seed); val was = listOf(t - 120 to t - 113, t - 60 to t - 53); val days = (t - 200..t).associateWith { d -> DayLog(mood = (7 + r.nextGaussian() * .7 - if (was.any { d in it.first..it.second }) drop else 0.0).coerceIn(1.0, 10.0)) }; val past = was.map { Event(type = "Exams", name = "Old", start = it.first, end = it.second) }
            return Forecasts(Engine(AppData(start = t - 200, days = days, events = past), t)) to Forecasts(Engine(AppData(start = t - 200, days = days, events = past + Event(type = "Exams", name = "June", start = t + 3, end = t + 5)), t)) }
        val (a, b) = f(2.0, 5); val x = a.outlook(S.MOOD); val y = b.outlook(S.MOOD); for (k in 0..6) if (k + 1 in 3..5) { assertTrue("${y[k].shift}", y[k].shift in -2.8..-1.2); assertEquals(x[k].value + y[k].shift, y[k].value, .01) } else assertEquals(x[k].value, y[k].value, 1e-9)
        val none = (1L..60L).map { abs(f(0.0, it).second.outlook(S.MOOD)[3].shift) }; println("events that do nothing: ${none.count { it > .5 }} of 60 moved the forecast by half a point, on average ${none.average()}"); assertTrue(none.count { it > .5 } <= 3) }
    /** The first weeks of everyone: nothing is "usual", "best" or "lower than last week" before there is something to compare. And later: noise has a lowest weekday and a best range too. */
    @Test fun noConclusionsFromAHandfulOfDays() { fun year(n: Int, seed: Long, trap: Double = 0.0, sweet: Double = 0.0): Snap { val r = Random(seed); val t = LOCK + n - 1; return Snap(AppData(days = (LOCK..t).associateWith { d -> val h = 5.5 + r.nextInt(5); DayLog(bed = 1380, wake = ((h * 60).toInt() + 1380) % 1440, mood = (6.5 + r.nextGaussian() * 1.2 - (if (Fmt.wd(d) == 1) trap else 0.0) + (if (h in 7.0..8.0) sweet else 0.0)).coerceIn(1.0, 10.0), social = 6.0) }), t) }
        fun says(s: Snap, w: String) = s.w.open.any { w in (it.detail ?: "") } || s.say.home.any { w in it.text } || s.ins.sweetSpots.any { w in it.text }
        for (n in 1..13) for (seed in 1L..8L) { val s = year(n, seed); listOf("usually your lowest", "goes with").forEach { w -> assertFalse("$w on day $n", says(s, w)) }; if (n < 10) assertFalse("last week on day $n", says(s, "last week")) }
        var low = 0; var best = 0; var real = 0; var found = 0; val k = 150; for (seed in 1L..k) { year(120, seed).let { s -> if (s.e.lowWeekday(S.MOOD) != null) low++; if (s.ins.sweetSpots[0].best != null) best++ }; year(120, seed, 1.5, 1.5).let { s -> if (s.e.lowWeekday(S.MOOD) == 1) real++; if (s.ins.sweetSpots[0].best == 2) found++ } }
        println("noise: a lowest weekday for $low, a best range for $best of $k; real ones found: $real and $found"); assertTrue("$low", low <= k * .12); assertTrue("$best", best <= k * .12); assertTrue("$found", found >= k * .7); assertTrue("$real", real >= k * .7) }
    /** Somebody who spends 50 lei a day, from the first day on. The forecast has to know after ten days what it knows after a year. */
    @Test fun theFirstMonthOfMoney() { fun at(n: Int, imp: Double = 0.0): Snap { val t = LOCK + n - 1; return Snap(AppData(days = (LOCK..t).associateWith { DayLog(mood = 6.0) }, txs = (LOCK..t).map { Tx(id = "t$it", date = it, amount = 50.0, category = "Food & groceries", kind = "Need") } + (if (imp > 0) (LOCK..t step 3).map { Tx(id = "i$it", date = it, amount = imp, category = "Clothes", kind = "Impulse") } else emptyList()), budgets = mapOf("Food & groceries" to listOf(Change(LOCK, 1200.0)))), t) }
        for (n in listOf(7, 10, 15, 25, 31)) { val m = at(n).money; assertEquals("day $n", 50.0, m.usualDaily, .01); assertEquals("day $n", 1550.0, m.monthEnd, 1.0); assertNotNull("1550 is more than 1200, on day $n", if (n < 24) m.budgets.first { it.cat == "Food & groceries" }.runsOut else 0) }; assertTrue(at(3).money.usualDaily in 15.0..50.0); assertEquals(50.0, at(200).money.usualDaily, .01)
        for (n in 1..45) assertFalse("steady impulse spending is no spike, day $n", at(n, 30.0).w.open.any { it.name == "Impulse spike" }) }
    /** Payments land on the right day of every month, however rarely the app is opened. */
    @Test fun billsAcrossShortMonths() { val end = day(2027, 5, 31); val want = mapOf("Rent" to listOf("31/1", "28/2", "31/3", "30/4", "31/5"), "Insurance" to listOf("31/1", "30/4")); for (step in listOf(1, 2, 5, 9, 27, 60)) { var a = AppData(subs = listOf(Sub("r", "Rent", 900.0, first = day(2027, 1, 31), auto = true, type = "Bill"), Sub("q", "Insurance", 120.0, every = "Every 3 months", first = day(2027, 1, 31), auto = true, type = "Bill"), Sub("g", "Gym", 25.0, every = "Weekly", first = day(2027, 1, 4), auto = true)), balanceDate = LOCK); var t = LOCK; while (true) { a = a.renew(t).let { (x, s) -> a.copy(txs = a.txs + x, subs = s) }; if (t == end) break; t = min(t + step, end) }
        want.forEach { (n, l) -> assertEquals("$n, looked every $step days", l, a.txs.filter { it.note == n }.map { it.date.date() }.sorted().map { "${it.dayOfMonth}/${it.monthValue}" }) }; assertEquals(22, a.txs.count { it.note == "Gym" }) } }
}

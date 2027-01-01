package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.*

/** The map "What drives what", tried on people who don't exist: luck must not draw lines, and a real connection has to be found. */
class DrivesTest {
    private fun people(n: Int, f: (Long) -> Boolean) = (0L until n).toList().parallelStream().filter { f(it) }.count() * 100.0 / n

    /** Somebody whose days resemble each other, with weekends and seasons, but where nothing has to do with anything else. [change] builds a connection in. */
    private class Life(val days: Int, seed: Long, val keep: Double = .4) {
        private val r = Random(seed * 7919 + 11); val end = LOCK + days - 1
        private fun flow(): DoubleArray { val a = DoubleArray(days); var z = r.nextGaussian(); val week = DoubleArray(7) { .4 * r.nextGaussian() }; val tide = r.nextDouble() * 6.28; val high = .5 * r.nextDouble(); for (i in 0 until days) { z = keep * z + sqrt(1 - keep * keep) * r.nextGaussian(); a[i] = z + week[(i + 4) % 7] + high * sin(i / 58.0 + tide) }; return a }
        val z = (0 until 20).associateWith { flow() }
        operator fun get(k: Int) = z.getValue(k)
        /** 0 sleep, 1 bedtime, 2 steps, 3 workout, 4 kcal, 5 protein, 6 water, 7 study, 8 focus, 9 productivity, 10 mood, 11 people, 12 phone, 13 PC, 14 coffee, 15 stress. */
        fun data(habits: Int = 6, extra: (AppData) -> AppData = { it }): AppData { val tick = List(habits) { .25 + .5 * r.nextDouble() }
            val map = (0 until days).associate { i -> fun v(k: Int, m: Double, s: Double, lo: Double, hi: Double) = (m + s * z.getValue(k)[i]).coerceIn(lo, hi)
                val bed = v(1, 1400.0, 35.0, 1200.0, 1600.0).toInt(); val sleep = v(0, 450.0, 50.0, 200.0, 700.0).toInt()
                LOCK + i to DayLog(bed = bed % 1440, wake = (bed + sleep) % 1440, steps = v(2, 8000.0, 2500.0, 200.0, 30000.0), workoutMin = v(3, 50.0, 20.0, 0.0, 200.0).toInt(), kcal = v(4, 2200.0, 300.0, 900.0, 5000.0), protein = v(5, 110.0, 25.0, 10.0, 300.0), water = v(6, 2000.0, 500.0, 0.0, 6000.0), school = v(7, 200.0, 60.0, 0.0, 700.0).toInt(),
                    focus = v(8, 65.0, 12.0, 0.0, 100.0), prod = v(9, 6.0, 1.5, 1.0, 10.0), mood = v(10, 6.0, 1.5, 1.0, 10.0), social = v(11, 6.0, 1.5, 1.0, 10.0), phone = v(12, 200.0, 60.0, 0.0, 900.0).toInt(), pc = v(13, 150.0, 60.0, 0.0, 900.0).toInt(), own = mapOf("c" to round(v(14, 3.0, 1.0, 0.0, 9.0)), "s" to round(v(15, 5.0, 1.5, 1.0, 10.0))), habits = (0 until habits).filter { r.nextDouble() < tick[it] }.toSet()) }
            val tx = (0 until days).flatMap { i -> List(r.nextInt(3)) { k -> Tx("t$i-$k", LOCK + i, amount = 10 + r.nextInt(60).toDouble(), category = listOf("Food & groceries", "Eating out", "Transport")[r.nextInt(3)], kind = if (r.nextInt(4) == 0) "Impulse" else "Need") } }
            return extra(AppData(start = LOCK, days = map, txs = tx, habitNames = (0 until habits).map { NameChange(BASE, it, "Habit $it") }, trackers = listOf(Tracker("c", "Coffee", "count", "cups", zero = false), Tracker("s", "Stress", "scale", "", -1, false)))) }
        fun map(extra: (AppData) -> AppData = { it }) = Drives(Snap(data(extra = extra), end))
    }
    private fun List<Tie>.has(a: String, b: String) = any { it.from.key == a && it.to.key == b }

    @Test fun luckDrawsNoLines() { for (d in listOf(60, 120, 365)) { var n = 0; val f = people(300) { s -> Life(d, s).map().lines.filter { it.basis == Basis.DAYS && !it.sum }.onEach { println("   luck: $d days, ${it.from.key} ${it.to.key} ${it.lag} p=${it.p}") }.isNotEmpty() }; Life(d, 1).map().let { it.lines; n = it.tried }; println("map: $d random days, $n pairs, a false line for $f%"); assertTrue("$d days: $f%", f <= 5) } }
    @Test fun luckDrawsNoLinesOnDaysThatDrag() { val f = people(200) { s -> Life(200, s + 900, keep = .7).map().lines.any { it.basis == Basis.DAYS && !it.sum } }; println("map: 200 dragging days, a false line for $f%"); assertTrue("$f%", f <= 5) }
    @Test fun luckMovesNothingForAFlight() { fun fly(a: AppData) = a.put(Conquest("f1", "Night Flight", "sleep", LOCK + 90, 60, listOf(Front("SLEEP", 8.0)))).copy(events = listOf(Event("x", "Exams", start = LOCK + 40, end = LOCK + 54, include = true)))
        val f = people(600) { s -> Life(160, s + 300).map(::fly).lines.any { it.basis == Basis.SINCE } }; println("map: a flight and exams that change nothing, a false line for $f%"); assertTrue("$f%", f <= 5) }

    @Test fun aBuiltInConnectionIsFound() {
        fun found(d: Int, mix: (Life) -> Unit, a: String, b: String, ok: (Tie) -> Boolean) = people(100) { s -> val l = Life(d, s + 50); mix(l); l.map().lines.firstOrNull { it.from.key == a && it.to.key == b || it.way != Way.FIRST && it.from.key == b && it.to.key == a }?.let(ok) == true }
        fun Life.blend(from: Int, to: Int, k: Double, lag: Int = 0) { val x = this[from].clone(); val y = this[to]; val rest = sqrt(1 - k * k); for (i in lag until days) y[i] = rest * y[i] + k * x[i - lag] }
        val night = found(180, { it.blend(0, 10, .5) }, "SLEEP", "MOOD") { it.way == Way.FIRST && it.diff > 0 && it.good == 1 && it.lag == 0 }
        val after = found(180, { it.blend(12, 0, -.5, 1) }, "PHONE", "SLEEP") { it.way == Way.FIRST && it.diff < 0 && it.good == -1 && it.lag == 1 }
        val same = found(180, { it.blend(11, 10, .5) }, "SOCIAL", "MOOD") { it.diff > 0 }
        val own = found(180, { it.blend(14, 0, -.5, 1) }, "own:c", "SLEEP") { it.diff < 0 && it.lag == 1 }
        val next = found(365, { it.blend(2, 9, .6, 1) }, "STEPS", "PROD") { it.way == Way.FIRST && it.from.key == "STEPS" && it.diff > 0 }
        println("map: found night to day $night%, day to night $after%, same day $same%, a tracker $own%, next day $next%"); listOf(night, after, same, own, next).forEach { assertTrue("$it%", it >= 90) } }
    @Test fun theUnitIsReal() { // 60 minutes more sleep on half of the days lift the mood by one point
        val r = Random(4); val a = AppData(start = LOCK, days = (0 until 200).associate { i -> val long = r.nextBoolean(); LOCK + i to DayLog(bed = 1380, wake = if (long) 480 else 420, mood = (if (long) 7.0 else 6.0) + .5 * r.nextGaussian(), steps = 8000 + 1000 * r.nextGaussian()) }); val l = Drives(Snap(a, LOCK + 199)).lines.single { it.from.key == "SLEEP" && it.to.key == "MOOD" }
        assertEquals(1.0, l.diff, .25); assertEquals("After more sleep than usual, your mood was ${Fmt.n1(l.diff)} higher.", l.text); assertEquals("They went together. No proof.", l.note); assertEquals("+${Fmt.n1(l.diff)}", l.short); assertTrue(l.luck, l.luck.contains("10,000")) }

    /** A line may be missing where another page shows a link, because the map asks more at once. It may never say something else. */
    @Test fun noPageContradictsAnother() { val t = day(2027, 7, 20); val sn = Snap(Demo.make(t), t); val m = sn.drives(); assertSame(m, sn.drives()); val laws = sn.ins.sameDay.map { it to 0 } + sn.ins.nextDay.map { it to 1 }; var both = 0
        for (l in m.lines.filter { it.basis == Basis.DAYS && it.from.stat != null && it.to.stat != null }) { val x = l.from.stat!!; val y = l.to.stat!!; val law = laws.firstOrNull { (w, lag) -> lag == l.lag && (w.about == listOf(x, y) || lag == 0 && w.about == listOf(y, x)) }?.first
            if (law == null) { assertTrue("$x $y", l.sum || x !in Insights.INPUTS || y !in Insights.INPUTS && y !in Insights.OUT || l.lag == 1 && y !in Insights.OUT); continue }
            both++; assertEquals(law.strength, l.strength, 1e-12); assertEquals(law.test!!.p, l.p, 1e-12); assertEquals(law.test!!.n, l.days); assertEquals("$x $y", law.value.startsWith("+"), l.diff > 0) }
        println("sample: ${m.things.size} circles, ${m.lines.size} lines of ${m.tried} pairs, $both of them on the page of links too"); m.lines.take(40).forEach { println("   ${it.basis} ${it.way} ${it.from.name} > ${it.to.name} ${it.short}  ${it.text} ${it.luck}") }; println("   moves: " + m.moves().joinToString { it.name + " " + "%.2f".format(m.weight[it.key]) }); assertTrue(both >= 1) }

    // ---------- rules ----------
    @Test fun everyRuleHasASource() { assertEquals(18, RULES.size); assertEquals(18, RULES.map { it.id }.toSet().size); assertEquals(18, RULES.map { it.doi }.toSet().size); assertEquals(18, RULES.map { it.from to it.to }.toSet().size)
        for (r in RULES) { assertTrue(r.id, Regex("10\\.\\d{4,5}/\\S+").matches(r.doi) && r.year in 2000..2026 && r.authors.isNotBlank() && r.journal.isNotBlank() && abs(r.way) == 1); listOf(r.text, r.people, r.but).forEach { assertTrue(r.id, it.length in 8..230) } }
        try { Lang.load(File("src/main/assets/ro.json").readText()); RULES.forEach { r -> ill(r.text + r.but); assertTrue(r.text, Regex("[ăâîșț]").containsMatchIn(r.text + r.but + r.people)) } } finally { Lang.off() }; RULES.forEach { ill(it.text + it.but) } }
    private fun ill(s: String) = assertFalse(s, Regex("depres|anxi|therap|terap|treat|trata|heal|vindec|cure|disorder|tulbur|should|trebuie să", RegexOption.IGNORE_CASE).containsMatchIn(s))
    @Test fun theMapBeginsWithRules() { val m = Drives(Snap(AppData(start = LOCK, categories = AppData().categories), LOCK)); assertTrue(m.lines.isEmpty() && m.early); assertEquals(15, m.rules.size); assertTrue(m.rules.all { it.agree == Agree.OPEN && it.own == null }); assertEquals(15, m.shown().size); assertEquals(0, m.shown(rules = false).size); assertTrue(m.weight.values.max() == 1.0 && m.weight.getValue("SLEEP") > .3); assertEquals(1, m.tone["SLEEP"]); assertEquals(-1, m.tone["PHONE"]); assertTrue(m.missing, m.missing.startsWith("30 more days"))
        val t = Drives(Snap(AppData(start = LOCK, trackers = listOf(Tracker("a", "coffee"), Tracker("b", "Stres", "scale"), Tracker("c", "Timp afară", "time"))), LOCK)); assertEquals("with the trackers they are about", 18, t.rules.size); assertEquals(Cat.NUTR, t["own:a"]!!.cat) }
    @Test fun ownDaysAnswerARule() { fun state(k: Double, d: Int = 300, seed: Long = 5) = Life(d, seed).let { l -> val x = l[0]; val y = l[10]; for (i in 0 until d) y[i] = sqrt(1 - k * k) * y[i] + k * x[i]; l.map().rules.single { it.rule.id == "sleep-mood" } }
        state(.6).let { assertEquals(Agree.SAME, it.agree); assertEquals(Basis.DAYS, it.own!!.basis); assertEquals("From your own days. Studies found the same.", it.text) }; state(-.6).let { assertEquals(Agree.OPPOSITE, it.agree); assertTrue(it.own!!.diff < 0); assertEquals("From your own days. Studies found the opposite.", it.text) }
        state(.0).let { assertEquals(Agree.QUIET, it.agree); assertNull(it.own); assertEquals("Studies found it. Your 300 days don't show it so far.", it.text) }; state(.0, 40).let { assertEquals(Agree.OPEN, it.agree); assertEquals("From studies. 20 more days of your own, and you see if it's true for you.", it.text) } }

    // ---------- flights and experiments ----------
    @Test fun aFlightShowsBeforeAndSince() { fun flown(seed: Long): Drives { val l = Life(150, seed); for (i in 90 until 150) l[0][i] += 1.6; return l.map { it.put(Conquest("f1", "Night Flight", "sleep", LOCK + 90, 90, listOf(Front("SLEEP", 8.5)))) } }
        fun Drives.saw() = lines.any { it.basis == Basis.SINCE && it.to.key == "SLEEP" && it.diff > 0 }
        val f = people(100) { flown(it).saw() }; println("map: a flight that lifts sleep by 80 minutes is seen for $f%"); assertTrue("$f%", f >= 80)
        val m = (0L until 20).map { flown(it) }.first { it.saw() }; val x = m.lines.single { it.basis == Basis.SINCE && it.to.key == "SLEEP" }; assertEquals("cq:f1", x.from.key); assertEquals(x.since - x.before, x.diff, 1e-9); assertTrue(x.diff > .6); assertTrue(x.text, x.text.startsWith("Since \u201CNight Flight\u201D began, you slept ")); assertEquals("They went together. No proof.", x.note)
        val s = m.since("cq:f1"); assertTrue(s.size > 10); assertEquals("SLEEP", s[0].of.key); assertTrue(s[0].clear && s[0].good == 1); assertEquals(Cat.HEALTH, m["cq:f1"]!!.cat); assertTrue(m.drivers("SLEEP").contains(x)) }
    @Test fun onlyAnOpenedExperimentProves() { val t = Trial("t1", "No phone after 22:00", "MOOD", LOCK + 40, 1, 20, seed = 3); fun of(open: Boolean): Drives { val l = Life(120, 8); for (i in 0 until 120) if (t.on(LOCK + i) == true) l[10][i] += 1.5; return l.map { a -> a.copy(trials = listOf(t)).let { if (open) it.open(t) else it } } }
        val shut = of(false); assertNotNull(shut["trial:t1"]); assertTrue("a sealed answer stays sealed", shut.lines.none { it.from.key == "trial:t1" } && shut.since("trial:t1").isEmpty()); assertEquals(listOf("The answer is ready, but still sealed."), shut.sn.metricPage("trial:t1", shut)!!.missing)
        val x = of(true).lines.single { it.from.key == "trial:t1" }; assertEquals(Basis.TESTED, x.basis); assertEquals("You tested this. Chance picked the days.", x.note); assertTrue(x.diff > .8 && x.good == 1); assertEquals(1, of(true).since("trial:t1").size); assertTrue(of(true).lines.filter { it.basis != Basis.TESTED }.all { it.note == "They went together. No proof." }) }
    @Test fun whatIsHiddenStaysHidden() { val m = Life(120, 2).map { it.copy(nums = mapOf("off_SCREEN" to 1.0)) }; assertTrue(m.things.none { it.cat == Cat.SCREEN || it.stat == S.PARTNER || it.stat == S.COUNTER }); assertTrue(m.rules.none { it.rule.from == "PHONE" }); assertTrue(m.things.map { it.key }.toSet().size == m.things.size) }

    // ---------- words ----------
    @Test fun everySentenceInBothLanguages() { val t = day(2027, 7, 20); val a = Demo.make(t); val m = Snap(a, t).drives(); val some = m.things.filter { it.v.isNotEmpty() }; val fake = some.flatMap { x -> some.filter { it !== x }.flatMap { y -> listOf(0, 1).flatMap { lag -> listOf(.37, -.37).map { d -> Tie(x, y, Basis.DAYS, Way.FIRST, lag, .4, 90, .001, if (y.stat?.f in setOf("int", "ml", "kcal")) d * 1000 else d * 3, 1) } } } } + m.lines
        val en = fake.map { it.text }; assertTrue(en.all { it.endsWith(".") && !it.contains("NaN") && !it.contains("null") }); println(en.shuffled(Random(2)).take(14).joinToString("\n"))
        try { Lang.load(File("src/main/assets/ro.json").readText()); Lang.mine(a); val ro = fake.map { it.text }; println(ro.shuffled(Random(2)).take(40).joinToString("\n")); val bad = Regex("\\b(the|and|you|your|than|after|days|more|less|with|higher|lower)\\b", RegexOption.IGNORE_CASE); val left = ro.filter { bad.containsMatchIn(it.replace(Regex("\u201E[^\u201D]*\u201D"), "")) }; assertTrue(left.take(5).joinToString("\n"), left.isEmpty()); assertTrue("a comparison needs decât", ro.none { "ca de obicei" in it }); assertTrue(ro.none { Regex("\\d\\.\\d(?!\\d\\d)").containsMatchIn(it) }); ro.take(300).forEach { assertEquals("twice changes nothing", it, tr(it)) }
            for (l in m.lines + m.shown()) { if (l.basis == Basis.SINCE || l.p.ok && l.p > .0002) println("   RO ${l.text} ${l.luck}"); assertTrue(l.note, l.note == "Au mers împreună. Nu e o dovadă." || l.basis == Basis.TESTED || l.basis == Basis.RULE); assertFalse(bad.containsMatchIn(l.extra + l.luck + l.note)) }; for (r in m.rules) assertFalse(r.text, bad.containsMatchIn(r.text + r.rule.text + r.rule.people + r.rule.but)); println(RULES.joinToString("\n") { "${it.id}: ${it.text} | ${it.people} | ${it.but}" }) } finally { Lang.mine(AppData()); Lang.off() } }

    // ---------- speed ----------
    /** Three years, and as much as the app allows: 20 habits, 8 trackers, 11 kinds of spending. */
    @Test fun threeYearsAreFast() { val n = 1096; val l = Life(n, 1); val r = Random(9); val a = l.data(20) { x -> x.copy(trackers = x.trackers + (0 until 6).map { Tracker("x$it", "Own $it", "scale", zero = false) }, days = x.days.mapValues { (_, d) -> d.copy(own = d.own + (0 until 6).associate { "x$it" to 1.0 + r.nextInt(10) }, weight = 70 + r.nextGaussian(), carbs = 200 + 30 * r.nextGaussian(), fats = 70 + 9 * r.nextGaussian(), outside = 30 + r.nextInt(60)) }, txs = (0 until n).flatMap { i -> List(3) { k -> Tx("q$i-$k", LOCK + i, amount = 5.0 + r.nextInt(50), category = x.categories[r.nextInt(11)]) } }).put(Conquest("f1", "Night Flight", "sleep", LOCK + 900, 60, listOf(Front("SLEEP", 8.0)), over = LOCK + 959)) }
        var best = Double.MAX_VALUE; var page = Double.MAX_VALUE; var first = 0.0; var m: Drives? = null; repeat(6) { k -> val s = Snap(a, l.end); val at = System.nanoTime(); m = Drives(s).also { it.lines; it.rules; it.weight; it.tone }; val x = (System.nanoTime() - at) / 1e6; if (k == 0) first = x; best = min(best, x); val b = System.nanoTime(); s.metricPage("SLEEP", m!!); page = min(page, (System.nanoTime() - b) / 1e6) }
        println("SPEED map of $n days, ${m!!.things.size} circles, ${m!!.tried} pairs: best %.0f ms, first %.0f ms; a page %.1f ms".format(best, first, page)); assertTrue("$best ms", best < 300) }
}

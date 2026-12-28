package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Random
import kotlin.math.*

/** Dates for goals: how often the range holds, and that nothing gets a date without a direction. */
class EtaTest {
    private val today = day(2027, 7, 19)
    private val weight = GOALS.first { it.key == G.WEIGHT }; private val steps = GOALS.first { it.key == G.STEPS }; private val km = GOALS.first { it.key == G.RUN }
    private fun app(days: Int, f: (Int) -> DayLog) = AppData(start = today - days + 1, days = (0 until days).associate { (today - days + 1 + it) to f(it) })

    /** Weight that falls about 50 g a day. [wander]: the pace itself changes from week to week. Gives the date range and the true day. */
    private fun falling(seed: Long, wander: Double, slow: Double = 0.0): Pair<Eta, Int> {
        val r = Random(seed); val n = 60; val path = ArrayList<Double>(); var w = 80.0; var pace = -.05; var water = 0.0
        while (path.size < n + 900) { path += w; w += pace; if (path.size % 7 == 0) pace = (pace + wander * .05 * r.nextGaussian()).coerceIn(-.12, -.008) }
        val a = app(n) { i -> water = slow * water + r.nextGaussian() * .5; if (r.nextDouble() < .7) DayLog(weight = path[i] + water) else DayLog(mood = 5.0) }
        val goal = path[n - 1] - 2.5; val truth = (n until path.size).firstOrNull { path[it] <= goal } ?: 9999
        return Etas(Engine(a, today)).of(weight, goal)!! to today + truth - n + 1
    }
    private fun holds(name: String, l: List<Pair<Eta, Int>>, at: Double, dated: Double) {
        val got = l.filter { it.first.state == Eta.State.DATED }; val hit = got.count { (e, d) -> d >= e.early!! && (e.late == null || d <= e.late!!) }; val off = got.map { abs(it.first.likely!! - it.second) }.sorted()
        println("$name: dated ${got.size} of ${l.size}, range holds ${100 * hit / got.size}%, typical miss ${off[off.size / 2]} days, open end ${got.count { it.first.late == null }}")
        assertTrue("$name $hit of ${got.size}", hit.toDouble() / got.size >= at); assertTrue("$name dated ${got.size}", got.size >= dated * l.size)
    }
    @Test fun weightDatesHoldEightTimesInTen() {
        holds("steady pace", (1L..400L).map { falling(it, 0.0) }, .75, .85); holds("changing pace", (1L..400L).map { falling(it, .15) }, .75, .8); holds("restless pace", (1L..400L).map { falling(it, .25) }, .6, .8); holds("water weight", (1L..400L).map { falling(it, 0.0, .6) }, .7, .5)
    }
    @Test fun noDirectionNoDate() {
        fun flat(seed: Long, rho: Double): Eta { val r = Random(seed); var x = 0.0; return Etas(Engine(app(60) { x = rho * x + r.nextGaussian(); DayLog(steps = 7000 + 1500 * x) }, today)).of(steps, 10000.0)!! }
        for (rho in listOf(0.0, .5)) { val n = (1L..500L).count { flat(it, rho).state == Eta.State.DATED }; println("no trend, memory $rho: $n of 500 got a date"); assertTrue("$n", n <= 65) }
        val up = (1L..200L).count { s -> val r = Random(s); Etas(Engine(app(60) { DayLog(steps = 5000 + 50.0 * it + 1200 * r.nextGaussian()) }, today)).of(steps, 10000.0)!!.state == Eta.State.DATED }; println("rising steps dated: $up of 200"); assertTrue("$up", up > 180)
        assertEquals(Eta.State.AWAY, Etas(Engine(app(60) { DayLog(steps = 9000.0 - 60 * it + it % 3 * 100) }, today)).of(steps, 10000.0)!!.state)
    }
    @Test fun runsThisMonth() {
        fun runner(seed: Long, goal: Double, last: Int = today): Eta { val r = Random(seed); return Etas(Engine(AppData(start = last - 59, days = (0 until 60).associate { (last - 59 + it) to if (it % 3 == 0) DayLog(run = true, runKm = 4 + 2 * r.nextDouble()) else DayLog(mood = 6.0) }), last)).of(km, goal)!! }
        val easy = runner(1, 40.0); val hard = runner(1, 95.0); assertTrue("${easy.chance}", easy.chance > .95); assertTrue("${hard.chance}", hard.chance < .05); assertTrue(hard.behind); assertFalse(easy.behind); assertTrue(easy.likely!! <= day(2027, 7, 31)); assertTrue(hard.likely!! > day(2027, 7, 31)); println("${easy.title}. ${easy.text} ${easy.need}")
        assertEquals(Eta.State.REACHED, runner(1, 20.0).state); assertEquals("", runner(1, 95.0, day(2027, 7, 31)).need.takeIf { "days" in it } ?: "")
        // the chance means what it says
        var sum = 0.0; var hit = 0; val goal = 50.0; for (s in 1L..300L) { val r = Random(s * 17); fun leg(): Double { return if (r.nextDouble() < .33) 3 + 4 * r.nextDouble() else 0.0 }; val a = app(60) { val x = leg(); if (x > 0) DayLog(run = true, runKm = x) else DayLog(mood = 5.0) }; val e = Etas(Engine(a, today)).of(km, goal)!!; if (e.state == Eta.State.REACHED) continue; sum += e.chance; var left = e.goal - e.now; repeat(day(2027, 7, 31) - today) { left -= leg() }; if (left <= 0) hit++ }
        println("run goals: expected ${sum.roundToInt()}, reached $hit"); assertTrue(abs(sum - hit) < 35)
    }
    @Test fun pots() {
        val p = Pot("p", "Laptop", 5000.0, today + 240); val m = (0..5).map { today - 6 - 30 * it to 350.0 }; val x = Etas(Engine(app(3) { DayLog(mood = 5.0) }, today))
        val a = x.pot(p, 2100.0, m)!!; assertEquals(Eta.State.DATED, a.state); val months = (a.likely!! - today) / 30.4; assertTrue("$months", months in 7.5..9.0); assertTrue(a.need, "363 lei a month" in a.need || "368 lei a month" in a.need); println("${a.title}. ${a.text} ${a.need} chance ${a.chance}")
        assertEquals(Eta.State.REACHED, x.pot(p, 5000.0, m)!!.state); assertEquals(Eta.State.FLAT, x.pot(p, 0.0, emptyList())!!.state); assertEquals(Eta.State.FEW, x.pot(p, 100.0, listOf(today - 3 to 100.0))!!.state); assertNull(x.pot(p.copy(target = null), 0.0, m)); assertEquals(Eta.State.FLAT, x.pot(p, 100.0, listOf(today - 40 to 300.0, today - 20 to -300.0))!!.state)
        assertEquals(Eta.State.FAR, x.pot(p, 100.0, m.map { it.first to 10.0 })!!.state)
    }
    @Test fun oddInput() { val e = Engine(AppData(start = today), today); GOALS.forEach { assertTrue(Etas(e).of(it, 5.0).let { x -> x == null || x.state == Eta.State.FEW || x.key == G.RUN }) }; val d = Demo.make(today); val t = System.nanoTime(); val l = Etas(Engine(d, today)).all; println("${l.size} goals in ${(System.nanoTime() - t) / 1_000_000} ms"); l.forEach { println("${it.name}: ${it.title}. ${it.text} ${it.need}" + if (it.chance.ok) " ${Fmt.pct(it.chance)}" else "") } }
}

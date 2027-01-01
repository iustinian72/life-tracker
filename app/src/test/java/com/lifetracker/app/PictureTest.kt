package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test

/** The pictures that are made from numbers say the truth. */
class PictureTest {
    private val red = 0xFFCC2020.toInt(); private val blue = 0xFF2040CC.toInt()

    @Test fun aSliceIsAsLargeAsItsShare() { val n = 400; val p = listOf(.5, .3, .2); val c = IntArray(3); for (y in 0 until n) for (x in 0 until n) { val i = sliceAt((x + .5f) / n * 2 - 1, (y + .5f) / n * 2 - 1, p, -1, .1f); if (i >= 0) c[i]++ }; val all = c.sum().toDouble(); p.forEachIndexed { i, v -> assertEquals(v, c[i] / all, .01) }
        // the first one starts at the top and goes to the right
        assertEquals(0, sliceAt(.1f, -.8f, p, -1, .1f)); assertEquals(2, sliceAt(-.1f, -.8f, p, -1, .1f)); assertEquals(-1, sliceAt(1.2f, 0f, p, -1, .1f)) }
    @Test fun oneSliceIsAWholePie() { for (k in 0 until 24) { val a = k * Math.PI / 12; assertEquals(0, sliceAt((Math.cos(a) * .9).toFloat(), (Math.sin(a) * .9).toFloat(), listOf(1.0), 0, .1f)) } }
    @Test fun thePieStaysInItsFrame() { val w = 104; val h = 74; for (out in -1..1) { val o = piePixels(w, h, listOf(.35, .65), intArrayOf(red, blue), out); assertEquals(w * h, o.size); assertTrue(o.count { it != 0 } > w * h / 3); for (x in 0 until w) assertEquals(0, o[x]); for (y in 0 until h) { assertEquals(0, o[y * w]); assertEquals(0, o[y * w + w - 1]) } }; assertTrue(piePixels(w, h, emptyList(), intArrayOf(red), 0).all { it == 0 }) }
    @Test fun theYearHasARayForEachDay() { val n = 180; val ramp = intArrayOf(1, 2, 3); val far = { v: Double -> wheelPixels(n, DoubleArray(365) { v }, ramp, 9).count { it != 0 } }; assertTrue(far(1.0) > far(.5)); assertTrue(far(.5) > far(0.0)); assertTrue(wheelPixels(n, DoubleArray(365) { NA }, ramp, 9).all { it == 0 || it == 9 }); assertTrue(wheelPixels(n, DoubleArray(365) { 1.0 }, ramp, 9).all { it == 0 || it == 3 }) }
    @Test fun aLineKnowsItsUsualRange() { val x = Reach((1..20).map { it.toDouble() } + NA); assertEquals(20, x.size); assertEquals(19, x.top); assertEquals(0, x.bottom); assertEquals(6.0, x.low, 0.0); assertEquals(16.0, x.high, 0.0); val few = Reach(listOf(3.0, NA, 4.0)); assertEquals(-1, few.top); assertFalse(few.low.ok) }
    @Test fun theHeadShowsTheGoalAndNoEarth() { val sky = intArrayOf(0xFF000010.toInt(), 0xFF000020.toInt()); fun lit(part: Float): Int { val o = windowPixels(257, 92, sky, IntArray(0), 0xFF8A9AE0.toInt(), Vista(Goal.MOON, part), head = true); for (y in 0 until 92) for (x in 0 until 150) assertTrue(o[y * 257 + x] in sky); return o.count { it !in sky } }; assertTrue(lit(.9f) > lit(.1f)); assertTrue(lit(.1f) > 100) }

    @Test fun theUsualWeekLeavesBillsOut() { val t = 20000; val a = Demo.make(t).let { it.copy(txs = it.txs.filter { x -> x.type != "Expense" } + (0..27).map { Tx(date = t - it, type = "Expense", amount = if (Fmt.wd(t - it) == 6) 90.0 else 10.0, category = "Food") } + Tx(id = "sub-1", date = t - 3, type = "Expense", amount = 900.0, category = "Home")) }; val w = Money(Engine(a, t)).weekdays(); assertEquals(90.0, w[5], .01); for (i in 0..6) if (i != 5) assertEquals(10.0, w[i], .01) }
}

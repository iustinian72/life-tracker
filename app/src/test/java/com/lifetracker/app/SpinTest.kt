package com.lifetracker.app

import androidx.compose.animation.core.*
import com.lifetracker.app.ui.Spin
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class SpinTest {
    private fun run(v: Float, calm: Boolean = false) = DecayAnimation(Spin.down(calm), Float.VectorConverter, 0f, v)
    /** It goes on after the finger is gone, always slower and never back, and a harder flick turns further and longer. */
    @Test fun aFlickKeepsTurningAndSlowsDownSoftly() { val a = run(5f); val b = run(15f); assertTrue(a.targetValue > 2f); assertTrue(b.targetValue > a.targetValue * 2); assertTrue(b.durationNanos > a.durationNanos); assertTrue("${b.durationNanos}", b.durationNanos in 2_000_000_000..6_000_000_000)
        var at = 0f; var v = 16f; for (i in 0..60) { val t = b.durationNanos * i / 60; val x = b.getValueFromNanos(t); val s = b.getVelocityVectorFromNanos(t).value; assertTrue(x >= at - 1e-3f); assertTrue(s <= v + 1e-3f); if (i in 1..15) assertTrue("no sudden stop", s > v * .7f); at = x; v = s } }
    @Test fun leftAndRightAreAlike() = assertEquals(run(8f).targetValue, -run(-8f).targetValue, 1e-3f)
    @Test fun lettingGoAtRestStaysAtRest() = assertEquals(0f, run(0f).targetValue, 1e-6f)
    @Test fun lessMotionStopsSooner() = assertTrue(run(10f, true).durationNanos < run(10f).durationNanos / 2)
    @Test fun aVeryHardFlickHasALimit() { assertEquals(Spin.TOP, Spin.speed(1e6f, 2.6f), 0f); assertEquals(-Spin.TOP, Spin.speed(-1e6f, 2.6f), 0f); assertEquals(Spin.speed(800f, 2f), Spin.speed(1200f, 3f), 1e-4f) }
    /** The parade slows down the same at 30 and at 120 pictures a second. */
    @Test fun theParadeDoesNotDependOnTheScreen() { fun far(hz: Int): Float { var v = 10f; var x = 0f; while (v != 0f) { x += v / hz; v = Spin.after(v, 1f / hz) }; return x }; assertTrue(abs(far(30) - far(120)) < .4f) }
}

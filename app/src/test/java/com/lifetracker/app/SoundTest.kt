package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.Ringer
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.*

class SoundTest {
    /** The end of a day: seven notes and then the big chord, each while the ones before still ring. */
    @Test fun aSoundNeverWaitsForAnother() { val gone = CountDownLatch(1); val rings = CountDownLatch(8); val v = Ringer({ _, _ -> ShortArray(1) }) { rings.countDown(); gone.await(20, TimeUnit.SECONDS) }
        for (i in 0..6) v.start(Snd.STEP, i); v.start(Snd.DONE); assertTrue("only ${8 - rings.count} of 8 ring at once", rings.await(5, TimeUnit.SECONDS)); gone.countDown() }

    /** In real time, with sounds as long as they are. A busy computer may need a second try. */
    @Test fun nothingStartsMoreThanSixtyMillisecondsLate() { val worst = (1..4).firstNotNullOfOrNull { val at = ConcurrentLinkedQueue<Long>(); val v = Ringer(Tones::make) { a -> at += System.nanoTime(); Thread.sleep(a.size * 1000L / Tones.RATE + 60) }; v.ready((0..6).map { Snd.STEP to it } + (Snd.DONE to 0) + (Snd.LEVEL to 0)).join(); val asked = ArrayList<Long>()
        fun ask(s: Snd, n: Int = 0) { asked += System.nanoTime(); v.start(s, n) }
        for (i in 0..6) { ask(Snd.STEP, i); Thread.sleep(110) }; ask(Snd.DONE); Thread.sleep(200); ask(Snd.LEVEL); Thread.sleep(200)
        if (at.size != asked.size) null else at.zip(asked).maxOf { (a, b) -> (a - b) / 1_000_000 }.takeIf { it <= Ringer.LATE } }; assertNotNull("a sound came late in every try", worst) }

    /** A sound that could not be worked out in time stays away and doesn't come at the wrong moment. */
    @Test fun ratherSilentThanLate() { var played = 0; val v = Ringer({ _, _ -> Thread.sleep(Ringer.LATE + 60); ShortArray(1) }) { played++ }; v.start(Snd.DONE); Thread.sleep(600); assertEquals(0, played); assertTrue(v.has(Snd.DONE)); v.start(Snd.DONE); Thread.sleep(200); assertEquals(1, played) }

    /** The sounds of the big moments are among those worked out ahead. */
    @Test fun theBigMomentsAreReady() { for (s in listOf(Snd.DONE, Snd.LEVEL, Snd.ROAR, Snd.CLUNK, Snd.LAND, Snd.WIN, Snd.POP)) assertTrue("$s", s to 0 in Ringer.AHEAD); for (i in 0..14) assertTrue(Snd.STEP to i in Ringer.AHEAD); for (i in 0..3) assertTrue(Snd.BEEP to i in Ringer.AHEAD); val sec = Ringer.AHEAD.sumOf { (s, n) -> Tones.make(s, n).size } / Tones.RATE; assertTrue("$sec seconds are too many to keep", sec < 90) }
}

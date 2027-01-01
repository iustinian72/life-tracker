package com.lifetracker.app.ui

import com.lifetracker.app.engine.Snd
import java.util.concurrent.*
import kotlin.math.max

/**
 * Starts every sound at the moment it is asked for, however many are still ringing. Before, one line of waiting sounds was played one after the
 * other, so the end of a day came 1.7 seconds late. Nothing from Android in here, so a test can listen in.
 * [make] works a sound out, [play] plays it and comes back when it is over.
 */
class Ringer(private val make: (Snd, Int) -> ShortArray, /** How many may ring at once. One more is left out: silence is better than a sound that comes late. */ most: Int = 10, private val play: (ShortArray) -> Unit) {
    private val kept = ConcurrentHashMap<Pair<Snd, Int>, ShortArray>()
    private val rooms = ThreadPoolExecutor(0, most, 15, TimeUnit.SECONDS, SynchronousQueue(), { r -> Thread(r, "sound").apply { isDaemon = true; priority = Thread.MAX_PRIORITY } }, ThreadPoolExecutor.DiscardPolicy())
    /** The longest wait between asking and starting so far, in milliseconds. */ @Volatile var late = 0L; private set
    private fun get(s: Snd, step: Int) = kept[s to step] ?: make(s, step).also { kept[s to step] = it }
    fun start(s: Snd, step: Int = 0) { val asked = System.nanoTime(); runCatching { rooms.execute { runCatching { val a = get(s, step); val wait = (System.nanoTime() - asked) / 1_000_000; if (wait <= LATE) { late = max(late, wait); play(a) } } } } }
    /** Works sounds out ahead, quietly in the background, so the first one is as quick as the tenth. */
    fun ready(l: List<Pair<Snd, Int>>) = Thread({ l.forEach { (s, n) -> runCatching { get(s, n) } } }, "sounds ahead").apply { isDaemon = true; priority = Thread.MIN_PRIORITY; start() }
    fun has(s: Snd, step: Int = 0) = kept.containsKey(s to step)
    companion object { /** No sound starts later than this, in milliseconds. */ const val LATE = 60L
        /** Everything the app can ask for on the way through a day, the most used first. */
        val AHEAD: List<Pair<Snd, Int>> = (0..14).map { Snd.STEP to it } + listOf(Snd.TICK, Snd.ON, Snd.OFF, Snd.DONE, Snd.WIN, Snd.POP, Snd.BACK, Snd.DROP, Snd.COIN, Snd.LEVEL, Snd.GO, Snd.REST, Snd.ROAR, Snd.CLUNK, Snd.LAND, Snd.THROW, Snd.THUD, Snd.CATCH, Snd.WOOF, Snd.MEOW, Snd.PURR, Snd.DRUM, Snd.YES, Snd.MEH, Snd.OPEN).map { it to 0 } + listOf(Snd.WOOF to 1) + (0..4).map { Snd.MEDAL to it } + (0..3).map { Snd.BEEP to it } + (0..9).map { Snd.CARD to it } } }

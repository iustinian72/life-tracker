package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Focus in rounds: work, a short break, work again. Nothing counts in the background. Where it stands is worked out from the
 * moment it began, so it is right even when the app was closed in between.
 */

enum class Lap { WORK, REST, DONE }
/** Where the rounds stand: [round] from 1, and the part it is in, from [from] to [to] in milliseconds since the start. */
class LapNow(val lap: Lap, val round: Int, val from: Long, val to: Long, val at: Long) { val left get() = max(0L, to - at); val share get() = if (to > from) ((at - from).toDouble() / (to - from)).coerceIn(0.0, 1.0) else 1.0 }

/** [work] and [rest] in minutes. [paused]: the moment it was paused, or 0. There is no break after the last round. */
class Rounds(val start: Long, val work: Int, val rest: Int, val n: Int, val paused: Long = 0) {
    private val w = work * 60_000L; private val r = rest * 60_000L
    val whole get() = n * w + (n - 1) * r
    private fun gone(now: Long) = max(0L, (if (paused > 0) paused else now) - start)
    fun at(now: Long): LapNow { val g = gone(now); if (g >= whole) return LapNow(Lap.DONE, n, whole, whole, whole); val k = (g / (w + r)).toInt(); val a = k * (w + r); return if (g < a + w) LapNow(Lap.WORK, k + 1, a, a + w, g) else LapNow(Lap.REST, k + 1, a + w, a + w + r, g) }
    /** Minutes of work so far, without the breaks. */
    fun worked(now: Long): Int { val x = at(now); return (((if (x.lap == Lap.DONE) n * w else (x.round - 1) * w + if (x.lap == Lap.WORK) x.at - x.from else w)) / 60_000).toInt() }
    fun pause(now: Long) = if (paused > 0 || at(now).lap == Lap.DONE) this else Rounds(start, work, rest, n, now)
    fun go(now: Long) = if (paused == 0L) this else Rounds(start + (now - paused), work, rest, n)
    /** On to the next part. The minutes that are skipped don't count as work. */
    fun skip(now: Long): Rounds { val x = at(now); return if (x.lap == Lap.REST) Rounds(start - x.left, work, rest, n, if (paused > 0) paused else 0) else this }
    /** When the part it is in ends, or null while it stands still. */
    fun next(now: Long): Long? = if (paused > 0) null else at(now).let { if (it.lap == Lap.DONE) null else start + it.to }
    fun text() = "$start|$work|$rest|$n|$paused"
    companion object { fun of(s: String): Rounds? = s.split('|').mapNotNull { it.toLongOrNull() }.takeIf { it.size == 5 && it[1] in 1..240 && it[2] in 1..120 && it[3] in 1..12 }?.let { Rounds(it[0], it[1].toInt(), it[2].toInt(), it[3].toInt(), it[4]) } }
}
/** Ready-made ways to work, with what they are good for. */
class Pace(val label: String, val work: Int, val rest: Int, val n: Int, val text: String)
val PACES = listOf(Pace("Classic", 25, 5, 4, "The usual one. Good for nearly everything."), Pace("Gentle", 15, 5, 3, "For days when starting is the hard part."), Pace("Deep", 50, 10, 3, "For one thing that needs your whole head."), Pace("Sprint", 10, 2, 3, "Half an hour, and something is done."))
/** 24:59 */
fun mmss(ms: Long): String { val s = (ms + 999) / 1000; return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60) }

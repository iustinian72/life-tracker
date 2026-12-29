package com.lifetracker.app.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.Random
import kotlin.math.*

/*
 * Experiments with on and off days. The app picks the order by chance, two stretches at a time, so good weeks, bad weeks
 * and weekends can't lean on one side. The answer passes the same chance test as every other link.
 */

data class Trial(
    val id: String = newId(), val what: String,
    /** A stat by name, or "own:" and the id of a tracker. */
    val metric: String,
    val start: Int,
    /** Days before it can switch. */
    val block: Int = 1,
    /** Pairs of an on and an off stretch. */
    val pairs: Int = 14,
    /** The result shows up the day after, like sleep. */
    val next: Boolean = false,
    val seed: Long = Random().nextInt(1 shl 30).toLong(),
    /** Days that didn't go as planned. They are left out. */
    val missed: Set<Int> = emptySet(),
    /** Stopped early on this day. */
    val ended: Int? = null,
) {
    val days get() = 2 * block * pairs
    val end get() = start + days - 1
    private val order: List<Boolean> by lazy { val r = Random(seed); List(pairs) { r.nextBoolean() } }
    /** On, off, or null outside the experiment. */
    fun on(d: Int): Boolean? { if (d < start || d > min(end, ended ?: end)) return null; val b = (d - start) / block; return order[b / 2] == (b % 2 == 0) }
    /** The day that shows what [d] did. */
    fun shows(d: Int) = if (next) d + 1 else d
    fun running(today: Int) = ended == null && today <= shows(end)
    fun done(today: Int) = ended == null && today > shows(end)

    fun json(): JSONObject = JSONObject().put("id", id).put("w", what).put("m", metric).put("s", start).put("b", block).put("p", pairs)
        .put("x", next).put("r", seed).put("miss", JSONArray(missed.sorted())).put("e", ended ?: JSONObject.NULL)

    companion object {
        fun of(o: JSONObject) = Trial(
            o.getString("id"), o.getString("w"), o.getString("m"), o.getInt("s"), o.getInt("b").coerceIn(1, 14), o.getInt("p").coerceIn(1, 100),
            o.optBoolean("x"), o.getLong("r"), o.optJSONArray("miss")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet(),
            if (o.isNull("e")) null else o.getInt("e"),
        )
    }
}

/** Ready-made questions. [next]: the answer comes the next morning. */
class TrialIdea(val what: String, val metric: S, val next: Boolean = false)
val TRIAL_IDEAS = listOf(
    TrialIdea("No phone after 22:00", S.SLEEP, true), TrialIdea("No coffee after 14:00", S.SLEEP, true), TrialIdea("A 20-minute walk", S.MOOD),
    TrialIdea("Phone in another room while studying", S.FOCUS), TrialIdea("Ten minutes of reading in bed", S.SLEEP, true), TrialIdea("Study before noon", S.PROD),
)
/** What can be measured. Scores are left out: too much goes into them. */
val TRIAL_STATS = listOf(S.MOOD, S.SLEEP, S.PROD, S.FOCUS, S.SOCIAL, S.STUDY, S.STEPS, S.SCREEN, S.PHONE, S.WATER)
/** Stats of a day that were already decided the night before. */
val OVERNIGHT = setOf(S.SLEEP, S.BED, S.WAKE)

/** [better]: 1 the on days went better, -1 worse, 0 no difference found or nothing to call better. */
class TrialAnswer(
    val on: Double, val off: Double, val daysOn: Int, val daysOff: Int, val test: Tested?, val real: Boolean, val better: Int,
    /** The smallest difference this many days can show. */
    val least: Double,
)

fun Engine.metric(t: Trial): DoubleArray? = if (t.metric.startsWith("own:")) data.trackers.firstOrNull { it.id == t.metric.drop(4) }?.let { own(it) }
    else S.entries.firstOrNull { it.name == t.metric }?.let { this[it] }
internal fun Engine.goodWay(t: Trial): Int = if (t.metric.startsWith("own:")) data.trackers.firstOrNull { it.id == t.metric.drop(4) }?.good ?: 0
    else S.entries.first { it.name == t.metric }.let { if (it == S.SLEEP) 1 else it.dir }

/** The short answer, for places that need no more. [labReport] has everything. */
fun Engine.answer(t: Trial): TrialAnswer? {
    val r = labReport(t) ?: return null
    return TrialAnswer(r.on, r.off, r.daysOn, r.daysOff, Tested(r.size / sqrt(r.size * r.size + 4), r.points.size, r.points.size.toDouble(), r.p), r.real, r.better, (r.high - r.low) / 3.92 * 2.8)
}

fun AppData.setTrial(t: Trial) = copy(trials = if (trials.any { it.id == t.id }) trials.map { if (it.id == t.id) t else it } else trials + t)
/** The one that is going on. One at a time, or nobody knows which of them did it. */
fun AppData.trialOn(d: Int): Trial? = trials.lastOrNull { it.running(d) }

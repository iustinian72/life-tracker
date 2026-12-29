package com.lifetracker.app.engine

import org.json.JSONObject
import kotlin.math.*

// ---------- your own trackers ----------

/** Something a person counts for themselves. It never changes a score. */
data class Tracker(
    val id: String = newId(), val name: String,
    /** count: one more each tap. number: with a unit. scale: 1 to 10. time: minutes. yes: yes or no. */
    val kind: String = "count",
    val unit: String = "",
    /** 1 more is better, -1 less is better, 0 neither. */
    val good: Int = 0,
    /** A day logged without it counts as 0. */
    val zero: Boolean = true,
    val color: Int = 0, val since: Int = 0,
    /** Stopped: the values stay, the tracker leaves the pages. */
    val off: Boolean = false,
) {
    val max: Double get() = when (kind) { "scale" -> 10.0; "yes" -> 1.0; "time" -> 1440.0; else -> 1e6 }

    /** A value in words. */
    fun say(v: Double): String = when {
        !v.ok -> "–"
        kind == "yes" -> if (v == 0.0) "No" else if (v == 1.0) "Yes" else Fmt.pct(v)
        kind == "time" -> Fmt.dur(v / 60)
        else -> Fmt.trim(v) + if (unit.isBlank() || v == 1.0) "" else " $unit" // "1 cups" reads wrong, and singulars differ in every language
    }

    fun json(): JSONObject = JSONObject().put("id", id).put("n", name).put("k", kind).put("u", unit).put("g", good)
        .put("z", zero).put("c", color).put("s", since).put("off", off)

    companion object {
        val KINDS = listOf("count", "number", "scale", "time", "yes")
        fun of(o: JSONObject) = Tracker(
            o.getString("id"), o.getString("n"), o.getString("k").also { require(it in KINDS) { "unknown kind $it" } }, o.optString("u"),
            o.optInt("g"), o.optBoolean("z", true), o.optInt("c"), o.optInt("s"), o.optBoolean("off"),
        )
    }
}

/** Ready-made ones, so nobody starts from an empty form. */
val TRACKER_IDEAS: List<Tracker> = listOf(
    Tracker("", "Coffee", "count", "cups", 0, color = 6), Tracker("", "Headache", "yes", "", -1, color = 4),
    Tracker("", "Energy", "scale", "", 1, false, 5), Tracker("", "Stress", "scale", "", -1, false, 2),
    Tracker("", "Pages read", "number", "pages", 1, color = 1), Tracker("", "Time outside", "time", "", 1, color = 3),
    Tracker("", "Nap", "time", "", 0, color = 0), Tracker("", "Cigarettes", "count", "", -1, color = 7),
)

fun AppData.setTracker(t: Tracker) = copy(trackers = if (trackers.any { it.id == t.id }) trackers.map { if (it.id == t.id) t else it } else trackers + t)
val AppData.live: List<Tracker> get() = trackers.filter { !it.off }

/** Sets a value of a day, or takes it off when it is null. */
fun DayLog.track(id: String, v: Double?): DayLog = copy(own = if (v == null) own - id else own + (id to v))

/** One value per day. Blank when it wasn't logged, 0 where the tracker says that no entry means none. */
fun Engine.own(t: Tracker): DoubleArray = DoubleArray(n) { i ->
    data.days[date(i)]?.own?.get(t.id) ?: if (t.zero && logged[i] && date(i) >= t.since) 0.0 else NA
}

/** What goes with your own trackers. Every question is tested together, like the other laws. */
class OwnStats(val e: Engine) {
    private val need = e.data.num("a_lawn").toInt()
    val list = e.data.live
    private val values = list.associate { it.id to e.own(it) }
    fun values(t: Tracker): DoubleArray = values[t.id] ?: e.own(t)

    /** Average over the last [k] days, days you left out of averages excluded. */
    fun mean(t: Tracker, k: Int): Double = e.mean(values(t), k)
    fun total(t: Tracker, k: Int): Double = e.last(values(t), k).valid().sum()

    private class Factor(val id: String, val v: DoubleArray, val more: String, val good: Int)

    /** 1 on days the one thing got done, 0 on days it didn't. */
    private val planned = DoubleArray(e.n) { i -> e.data.days[e.date(i)]?.planDone?.let { if (it) 1.0 else 0.0 } ?: NA }

    private val factors: List<Factor> by lazy {
        fun clean(a: DoubleArray) = e.calm(DoubleArray(e.n) { if (e.use[it]) a[it] else NA })
        list.map { t -> val q = "\u201C${t.name}\u201D"
            Factor(t.id, clean(values(t)), if (t.kind == "yes") "days with $q" else if (t.kind == "scale") "days with a higher $q" else "days with more $q", t.good) } +
            Factor(PLAN, clean(planned), "days when you finish your one thing", 1)
    }

    val laws: List<OwnLaw> by lazy {
        val outs = listOf(S.LIFE, S.MOOD, S.PROD, S.FOCUS, S.SLEEP, S.SCREEN).filter { it.cat == null || e.data.on(it.cat) }
        val ps = ArrayList<Double>(); val found = ArrayList<OwnLaw>()
        for (f in factors) for (y in outs) for (lag in 0..1) {
            // the night in a day's log is over before that day begins
            if (y == S.SLEEP && lag == 0) continue
            val b = e.near(y); val q = linkOf(f.v, b, lag)?.takeIf { it.n >= need } ?: continue
            ps += q.p; if (abs(q.r) < .15) continue
            val hi = ArrayList<Double>(); val lo = ArrayList<Double>()
            for (i in 0 until e.n - lag) if (f.v[i].ok && b[i + lag].ok) (if (f.v[i] >= 0) hi else lo).add(b[i + lag])
            val diff = avg(hi) - avg(lo); if (!diff.ok) continue
            val text = (if (lag == 0) "On " else "After ") + f.more + ", " + Insights.outcome(y, diff) + if (lag == 0) "." else " the next day."
            found += OwnLaw(f.id, Law(text, abs(q.r), q.n, "", Fmt.signed2(q.r), good = y.dir * if (diff >= 0) 1 else -1, about = listOf(y), test = q))
        }
        val bar = cutoff(ps); found.filter { it.law.test!!.p <= bar }.sortedByDescending { it.law.strength }
    }

    companion object { const val PLAN = "plan" }
}

class OwnLaw(val id: String, val law: Law)

// ---------- one thing for today ----------

/** Days with a plan, and how many of them worked out. */
class Plans(val e: Engine) {
    private val days = (0 until e.n).mapNotNull { i -> e.data.days[e.date(i)]?.takeIf { it.plan.isNotBlank() }?.let { e.date(i) to it } }
    /** Finished and all, among the last [k] days that had one and are over. */
    fun kept(k: Int = 7): Pair<Int, Int> = days.filter { it.first < e.today || it.second.planDone == true }.takeLast(k).let { l -> l.count { it.second.planDone == true } to l.size }
    /** Left over from the last plan, when it wasn't finished. */
    val open: String? get() = days.lastOrNull { it.first < e.today }?.takeIf { it.first >= e.today - 3 && it.second.planDone != true }?.second?.plan
    /** Things planned before, newest first. */
    val recent: List<String> get() = days.filter { it.first < e.today }.map { it.second.plan }.reversed().distinct().take(4)
}

// ---------- time off ----------

/** Kinds of events that pause a streak unless you say otherwise. */
val PAUSES = setOf("Sick", "Vacation", "School holiday", "Travel")
val Event.pauses: Boolean get() = !experiment && (pause ?: (type in PAUSES))
/** The break that covers a day, if any. */
fun AppData.breakOn(d: Int): Event? = events.firstOrNull { it.pauses && it.start <= d && (it.end ?: Int.MAX_VALUE) >= d }
/** Starts a break, or fills a gap in the past with one. */
fun AppData.rest(type: String, from: Int, to: Int?): AppData = copy(events = events + Event(type = type, start = from, end = to))
/** Back again: a break that is still running ended yesterday. One that started today never happened. */
fun AppData.back(d: Int): AppData = copy(events = events.mapNotNull { v -> if (!v.pauses || v.start > d || (v.end ?: Int.MAX_VALUE) < d) v else if (v.start == d) null else v.copy(end = d - 1) })

/** Days in a row without anything, right before today. 0 when nothing was ever logged or a break covers them. */
fun Engine.gap(): Int { var k = 0; while (ti - 1 - k >= 0 && !logged[ti - 1 - k] && !paused[ti - 1 - k]) k++; return if (ti - 1 - k < 0 || daysLogged == 0) 0 else k }

/** Follows a category, or hides it with everything that belongs to it. What was logged stays. The last one can't go. */
fun AppData.follow(c: Cat, on: Boolean): AppData = if (!on && cats.size < 2) this else copy(nums = if (on) nums - "off_${c.name}" else nums + ("off_${c.name}" to 1.0))
/** Takes a tracker away for good, with every value it has. */
fun AppData.dropTracker(id: String): AppData = copy(trackers = trackers.filter { it.id != id }, days = days.mapValues { (_, d) -> if (id in d.own) d.track(id, null) else d }.filterValues { !it.blank })

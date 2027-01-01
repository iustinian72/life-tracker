package com.lifetracker.app.engine

import java.util.Random
import kotlin.math.*

/*
 * The lab bench: what an experiment can show before it starts, and what it did show at the end.
 *
 * The app picks by chance which stretch of each pair is on. So the question "could this be luck?" has an exact answer:
 * pick again, thousands of times, and see how often chance alone makes a difference this large. That is a randomisation test
 * (Edgington and Onghena, 2007), the usual one for experiments with a single person.
 */

/** One day that counts. [pair] and [first] say where in the plan it stood, [value] what was measured. */
class LabPoint(val day: Int, val pair: Int, val first: Boolean, val on: Boolean, val value: Double)
/** The two halves of a pair, where both have a value. */
class LabPair(val index: Int, val on: Double, val off: Double) { val diff get() = on - off }

class LabReport(
    val trial: Trial, val points: List<LabPoint>, val pairs: List<LabPair>,
    val on: Double, val off: Double,
    /** How often chance alone would make a difference at least this large. */
    val p: Double,
    /** Differences that chance alone made, one for each time it was asked again. Sorted. */
    val chance: DoubleArray,
    /** The range that holds the true difference 19 times out of 20. */
    val low: Double, val high: Double,
    /** The spread of single days, on and off taken apart. */
    val spread: Double,
    /** 1 for the better, -1 for the worse, 0 when nothing is better about it or nothing was found. */
    val better: Int,
    /** The difference after each day, from the fifth of each kind on. */
    val path: List<Pair<Int, Double>>,
    /** Days that went as planned, of all that are over. */
    val kept: Int, val over: Int,
    /** False when there were too few pairs to replay, and the usual test had to do. */
    val exact: Boolean,
) {
    val diff get() = on - off
    val real get() = p <= .05
    val daysOn = points.count { it.on }; val daysOff = points.size - daysOn
    /** The difference in units of a normal day-to-day spread. .2 is small, .5 medium, .8 large. */
    val size get() = if (spread > 0) diff / spread else 0.0
    val sizeWord get() = abs(size).let { if (it < .2) "tiny" else if (it < .5) "small" else if (it < .8) "medium" else "large" }
    /** How sure it is that the difference goes in the direction it seems to go, from 50 to 100 percent. */
    val sure get() = ((high - low) / 3.92).let { se -> if (se <= 0) if (diff == 0.0) .5 else 1.0 else phi(abs(diff) / se) }
}

private const val AGAIN = 4000
/** Fewer pairs than this can't rule out chance, however clear the result: 2 to the power of 5 is only 32 orders. */
const val LEAST_PAIRS = 6

/** Days of the experiment that have a value, up to [until]. */
fun Engine.labPoints(t: Trial, until: Int = today): List<LabPoint> {
    val y = metric(t) ?: return emptyList(); val lag = if (t.next) 1 else 0
    return (0 until n - lag).mapNotNull { i ->
        val d = date(i); val k = i + lag; val on = t.on(d)
        if (on == null || d > until || d in t.missed || !use[i] || !use[k] || !y[k].ok) null
        else { val b = (d - t.start) / t.block; LabPoint(d, b / 2, b % 2 == 0, on, y[k]) }
    }
}

/** Null until there are at least five days of each kind. */
fun Engine.labReport(t: Trial): LabReport? = weigh(t, labPoints(t), listOf(t))
/** The same question asked before: same change, same thing to watch. Repeating until it works would always work in the end, so all tries are weighed together. Null with only one. */
fun Engine.labTogether(t: Trial): LabReport? {
    val all = labTries(t); if (all.size < 2) return null
    return weigh(t, all.flatMapIndexed { k, x -> labPoints(x).map { LabPoint(it.day, k * 1000 + it.pair, it.first, it.on, it.value) } }, all)
}
/** Every finished or stopped try at the question of [t], the oldest first. */
fun Engine.labTries(t: Trial): List<Trial> = data.trials.filter { it.metric == t.metric && it.next == t.next && it.what.trim().equals(t.what.trim(), true) && (it.done(today) || it.ended != null) }.sortedBy { it.start }
private fun Engine.weigh(t: Trial, pts: List<LabPoint>, of: List<Trial>): LabReport? {
    val a = pts.filter { it.on }.map { it.value }; val b = pts.filter { !it.on }.map { it.value }
    if (a.size < 5 || b.size < 5) return null
    val on = avg(a); val off = avg(b); val diff = on - off
    val by = pts.groupBy { it.pair }.toSortedMap()
    // for each pair: sum and count of its first and its second stretch
    val sums = by.values.map { l -> val x = l.filter { it.first }; val z = l.filter { !it.first }; doubleArrayOf(x.sumOf { it.value }, x.size.toDouble(), z.sumOf { it.value }, z.size.toDouble()) }
    val chance = replay(sums, t.seed); val exact = sums.size >= LEAST_PAIRS
    val more = chance.count { abs(it) >= abs(diff) - 1e-9 }
    val p = if (exact) (if (sums.size <= 12) more.toDouble() / chance.size else (more + 1.0) / (chance.size + 1)) else usual(t, pts)
    val se = sd(chance.toList()).let { if (it.ok) it else 0.0 }
    val within = sqrt((a.sumOf { (it - on).pow(2) } + b.sumOf { (it - off).pow(2) }) / max(1, a.size + b.size - 2))
    val path = ArrayList<Pair<Int, Double>>(); var sa = 0.0; var na = 0; var sb = 0.0; var nb = 0
    pts.sortedBy { it.day }.forEach { x -> if (x.on) { sa += x.value; na++ } else { sb += x.value; nb++ }; if (na >= 5 && nb >= 5) path += x.day to sa / na - sb / nb }
    val pairs = by.mapNotNull { (k, l) -> val x = l.filter { it.on }.map { it.value }; val z = l.filter { !it.on }.map { it.value }; if (x.isEmpty() || z.isEmpty()) null else LabPair(k, avg(x), avg(z)) }
    fun last(x: Trial) = min(today, min(x.end, x.ended ?: x.end))
        val over = of.sumOf { max(0, last(it) - it.start + 1) }; val left = of.sumOf { x -> x.missed.count { it in x.start..last(x) } }
    return LabReport(t, pts, pairs, on, off, p, chance.also { it.sort() }, diff - 1.96 * se, diff + 1.96 * se, within, if (p <= .05) goodWay(t) * (if (diff > 0) 1 else -1) else 0, path, over - left, over, exact)
}

/** Every order that chance could have picked when there are few pairs, else many of them at random. The same experiment always gives the same answer. */
private fun replay(s: List<DoubleArray>, seed: Long): DoubleArray {
    fun diff(first: (Int) -> Boolean): Double {
        var x = 0.0; var nx = 0.0; var z = 0.0; var nz = 0.0
        for (i in s.indices) { val q = s[i]; if (first(i)) { x += q[0]; nx += q[1]; z += q[2]; nz += q[3] } else { x += q[2]; nx += q[3]; z += q[0]; nz += q[1] } }
        return if (nx == 0.0 || nz == 0.0) 0.0 else x / nx - z / nz
    }
    if (s.size <= 12) return DoubleArray(1 shl s.size) { m -> diff { m shr it and 1 == 1 } }
    val r = Random(seed xor 0x5DEECE66DL); return DoubleArray(AGAIN) { val m = BooleanArray(s.size) { r.nextBoolean() }; diff { m[it] } }
}
/** The test the other links go through, for experiments too short to replay. */
private fun Engine.usual(t: Trial, pts: List<LabPoint>): Double {
    val x = DoubleArray(n) { NA }; val y = DoubleArray(n) { NA }
    pts.forEach { val i = idx(it.day); if (i in 0 until n) { x[i] = if (it.on) 1.0 else 0.0; y[i] = it.value } }
    return linkOf(x, y, 0, lost = LOST_RAW)?.p ?: 1.0
}

// ---------- before it starts ----------

/** What a plan can find, worked out from your own last months. [noise]: how large a difference chance alone makes with this plan. */
class LabPlan(val block: Int, val pairs: Int, val noise: Double, val history: Int) {
    val days get() = 2 * block * pairs
    /** How often a true difference of this size would be found. */
    fun power(effect: Double): Double { if (noise <= 0) return 1.0; val z = abs(effect) / noise; return (phi(z - 1.96) + phi(-z - 1.96)).coerceIn(0.0, 1.0) }
    /** The smallest true difference that is found 8 times out of 10. */
    val finds get() = 2.8 * noise
}
/** Null with less than three weeks of values. Plays the plan on days that are already over, when nothing was tried. */
fun Engine.labPlan(metric: String, next: Boolean, block: Int, pairs: Int): LabPlan? {
    val y = metric(Trial(what = "", metric = metric, start = today + 1)) ?: return null
    val past = (max(0, n - 180) until n).filter { use[it] && y[it].ok && date(it) < today }.map { y[it] }; if (past.size < 21) return null
    val r = Random(7); val need = 2 * block * pairs; val span = min(past.size / (2 * block) * 2 * block, need); val sets = span / (2 * block); if (sets < 1) return null
    val d = DoubleArray(600) {
        val from = if (past.size == span) 0 else r.nextInt(past.size - span + 1); var x = 0.0; var z = 0.0
        for (k in 0 until sets) { val first = r.nextBoolean(); for (j in 0 until 2 * block) { val v = past[from + k * 2 * block + j]; if ((j < block) == first) x += v else z += v } }
        (x - z) / (sets * block)
    }
    // fewer past days than the plan needs: more pairs average out more
    return LabPlan(block, pairs, sd(d.toList()) * sqrt(sets.toDouble() / pairs), past.size)
}

/** A link in your own days that only an experiment can prove. */
class Hunch(val what: String, val metric: S, val next: Boolean, val from: S, val r: Double)
private val TRY = mapOf(S.BED to "In bed by 23:00", S.SLEEP to "In bed an hour earlier", S.STEPS to "A walk of 30 minutes", S.EXER to "Train, even if only for 20 minutes", S.WATER to "Two more glasses of water", S.PHONE to "Phone in another room after 21:00", S.SCREEN to "Two hours without screens before bed", S.PC to "PC off by 21:00", S.STUDY to "Study in one block, before anything else", S.FOCUS to "One task at a time, with a timer", S.SOCIAL to "Call or meet a friend")
/** The strongest links that say something you could do, and that you haven't tested. */
fun hunches(sn: Snap): List<Hunch> {
    val done = sn.data.trials.map { it.what.lowercase() to it.metric }.toSet()
    fun of(l: List<Law>, next: Boolean) = l.mapNotNull { x -> val a = x.about.getOrNull(0); val b = x.about.getOrNull(1); val r = x.value.replace("−", "-").toDoubleOrNull() ?: x.strength
        val (c, o) = if (a in TRY && b in TRIAL_STATS) a to b else if (!next && b in TRY && a in TRIAL_STATS) b to a else return@mapNotNull null
        if (c == null || o == null || c == o || c.cat == S.SCREEN.cat && o.cat == c.cat || setOf(c, o) in SAME) null else Hunch(TRY.getValue(c), o, next || c == S.BED || o in OVERNIGHT, c, r) }
    return (of(sn.ins.sameDay, false) + of(sn.ins.nextDay, true)).filter { (it.what.lowercase() to it.metric.name) !in done }.distinctBy { it.what to it.metric }.sortedByDescending { abs(it.r) }.take(6)
}
private val SAME = setOf(setOf(S.SLEEP, S.BED), setOf(S.STEPS, S.EXER), setOf(S.PHONE, S.SCREEN), setOf(S.PC, S.SCREEN), setOf(S.STUDY, S.PROD), setOf(S.FOCUS, S.PROD))

// ---------- how far you have come ----------

/** A title for people who test instead of guessing. Every day that went as planned counts, not only the ones with a result you like. */
class LabRank(val level: Int, val title: String, val points: Int, val from: Int, val to: Int?) { val share get() = if (to == null) 1f else ((points - from).toFloat() / (to - from)).coerceIn(0f, 1f) }
val LAB_TITLES = listOf(0 to "Curious mind", 40 to "Lab assistant", 150 to "Field researcher", 400 to "Experimenter", 800 to "Principal investigator", 1500 to "Head of the institute", 3000 to "Nobel material")
fun AppData.labRank(today: Int): LabRank {
    val p = trials.sumOf { t -> val last = min(today, min(t.end, t.ended ?: t.end)); val kept = max(0, last - t.start + 1) - t.missed.count { it in t.start..last }; max(0, kept) * 5 + if (t.done(today)) 60 else 0 }
    val i = LAB_TITLES.indexOfLast { p >= it.first }; return LabRank(i, LAB_TITLES[i].second, p, LAB_TITLES[i].first, LAB_TITLES.getOrNull(i + 1)?.first)
}
/** What you expected before it began: 1 better, 0 no difference, -1 worse. Kept with the other numbers, so it syncs. */
fun AppData.guess(t: Trial): Int? = nums["labguess_${t.id}"]?.toInt()
fun AppData.guessed(t: Trial, g: Int?): AppData = copy(nums = if (g == null) nums - "labguess_${t.id}" else nums + ("labguess_${t.id}" to g.toDouble()))
/** Whether the envelope with the answer was opened. */
fun AppData.opened(t: Trial): Boolean = "labopen_${t.id}" in nums
fun AppData.open(t: Trial): AppData = copy(nums = nums + ("labopen_${t.id}" to 1.0))

/** Takes an experiment away together with what was kept about it. */
fun AppData.dropTrial(id: String): AppData = copy(trials = trials.filter { it.id != id }, nums = nums - "labguess_$id" - "labopen_$id")
/** What helped becomes a habit. Null when every place is taken. */
fun AppData.addHabit(name: String, today: Int): AppData? {
    val free = (0 until HABIT_SLOTS).filter { s -> habitName(s, today).isBlank() }; val s = free.firstOrNull { f -> habitNames.none { it.slot == f && it.name.isNotBlank() } } ?: free.firstOrNull() ?: return null
    return copy(nums = nums - "off_HABITS", habitNames = habitNames.filterNot { it.slot == s && it.date >= today } + NameChange(if (habitNames.none { it.slot == s } && today <= start) BASE else today, s, name))
}

// ---------- from the design document, section 14 ----------

/** Two directions are looked at, so each gets half of the usual 5 percent. */
const val EACH = .025
/** Which of two things comes first. Each number says how much one day's [a] adds to the next day's [b], beyond what [b] carries over by itself. */
class Leads(val a: S, val b: S, val ab: Double, val pab: Double, val ba: Double, val pba: Double, val n: Int) {
    val way: Int get() = if (pab <= EACH && pba > EACH) 1 else if (pba <= EACH && pab > EACH) -1 else if (pab <= EACH && pba <= EACH) 2 else 0
    val text: String get() = when (way) {
        1 -> "${a.label} comes first: it says something about the next day's ${b.label.lowercase()}, and not the other way round."
        -1 -> "${b.label} comes first: it says something about the next day's ${a.label.lowercase()}, and not the other way round."
        2 -> "They push each other: each says something about the other one a day later."
        else -> "Neither says anything about the other one a day later."
    }
}
/** Null with fewer than 40 pairs of days. After Hamaker, Kuiper and Grasman (2015), for one person. */
fun Engine.leads(a: S, b: S, half: Int = 21): Leads? = flowOf(quick(adj(a), half), quick(adj(b), half))?.let { Leads(a, b, it.ab, it.pab, it.ba, it.pba, it.n) }
/** The same for any two series, so that the map can ask it about habits and trackers too. */
internal class Flow(val ab: Double, val pab: Double, val ba: Double, val pba: Double, val n: Int)
internal fun flowOf(x: DoubleArray, y: DoubleArray): Flow? {
    val t = (0 until x.size - 1).filter { x[it].ok && y[it].ok && x[it + 1].ok && y[it + 1].ok }; if (t.size < 40) return null
    fun adds(from: DoubleArray, to: DoubleArray): Pair<Double, Double>? {
        fun std(v: List<Double>): List<Double>? { val m = avg(v); val s = sd(v); return if (!s.ok || s < 1e-9) null else v.map { (it - m) / s } }
        val y1 = std(t.map { to[it + 1] }) ?: return null; val f = std(t.map { from[it] }) ?: return null; val o = std(t.map { to[it] }) ?: return null; val k = t.size.toDouble()
        fun c(u: List<Double>, v: List<Double>) = u.indices.sumOf { u[it] * v[it] } / (k - 1)
        val r = c(f, o); if (1 - r * r < .05) return null
        val b1 = (c(y1, f) - r * c(y1, o)) / (1 - r * r); val b2 = (c(y1, o) - r * c(y1, f)) / (1 - r * r); val left = (1 - b1 * c(y1, f) - b2 * c(y1, o)).coerceAtLeast(1e-6)
        val se = sqrt(left / ((k - 3) * (1 - r * r))); return b1 to 2 * (1 - phi(abs(b1) / se))
    }
    val (ab, p1) = adds(x, y) ?: return null; val (ba, p2) = adds(y, x) ?: return null; return Flow(ab, p1, ba, p2, t.size)
}

/** A stretch that was unusually good or bad is usually followed by a more normal one, whatever is done. [came]: the change that would have come by itself. */
class Rebound(val before: Double, val usual: Double, val came: Double, val far: Double)
/** Null when the two weeks before [from] were nothing special, or there is too little to compare. After Barnett and others (2005). */
fun Engine.rebound(s: S, from: Int): Rebound? {
    val i = idx(from); if (i < 45 || i > n) return null; val v = this[s]; val old = (0 until i - 14).filter { use[it] && v[it].ok }.map { v[it] }; val near = (i - 14 until i).filter { use[it] && v[it].ok }.map { v[it] }
    if (old.size < 30 || near.size < 7) return null; val m = avg(old); val sets = old.chunked(14).filter { it.size == 14 }.map { avg(it) }; val s14 = if (sets.size >= 3) sd(sets) else sd(old) / sqrt(14.0) * 1.5
    if (!s14.ok || s14 <= 0) return null; val b = avg(near); val far = (b - m) / s14; if (abs(far) < 1.3) return null
    // how much of a two-week average carries over to the next one
    val keep = if (sets.size >= 4) corr(sets.toDoubleArray(), sets.toDoubleArray(), 1).first.let { if (it.ok) it.coerceIn(0.0, .8) else .3 } else .3
    return Rebound(b, m, (m - b) * (1 - keep), far)
}

/** Published values to stand next to a goal. The goal stays yours. */
class Reference(val text: String, val source: String)
fun Engine.reference(key: String): Reference? = when (key) {
    G.SLEEP_MIN, G.SLEEP_MAX -> Reference("Recommended: 8 to 10 hours from 13 to 18 years, 7 to 9 hours for adults.", "Paruthi 2016, Hirshkowitz 2015")
    G.EXER -> Reference("Recommended: 60 minutes a day up to 17 years, 150 to 300 minutes a week for adults.", "WHO, Bull 2020")
    G.PROTEIN -> (n - 1 downTo max(0, n - 90)).firstOrNull { this[S.WEIGHT][it].ok }?.let { this[S.WEIGHT][it] }.let { w -> Reference("More than about 1.6 g per kg of body weight no longer helped to build muscle." + if (w != null) " For you that is ${Fmt.n0(w * 1.6)} g." else "", "Morton 2018") }
    else -> null
}

/** The calories that keep your weight where it is, from what you ate and how your weight moved. */
class Upkeep(val kcal: Double, val low: Double, val high: Double, val days: Int, val perWeek: Double, val eaten: Double)
/** Null without 28 days that have calories on at least 7 of 10 days and 6 weighings over three weeks or more. */
fun Engine.upkeep(k: Int = 56): Upkeep? {
    for (span in listOf(k, 42, 28)) {
        val r = max(0, n - span) until n; if (r.count() < 28) return null; val eat = r.filter { use[it] && this[S.KCAL][it].ok }.map { this[S.KCAL][it] }; val w = r.filter { this[S.WEIGHT][it].ok }
        if (eat.size < r.count() * .7 || w.size < 6 || w.last() - w.first() < 21) continue
        val mx = avg(w.map { it.toDouble() }); val my = avg(w.map { this[S.WEIGHT][it] }); val sxx = w.sumOf { (it - mx).pow(2) }; val slope = w.sumOf { (it - mx) * (this[S.WEIGHT][it] - my) } / sxx
        val res = sqrt(w.sumOf { (this[S.WEIGHT][it] - my - slope * (it - mx)).pow(2) } / max(1, w.size - 2)); val seW = res / sqrt(sxx); val se = sqrt((KCAL_KG * seW).pow(2) + (sd(eat) / sqrt(eat.size.toDouble())).pow(2))
        val v = avg(eat) - slope * KCAL_KG; if (v !in 900.0..6000.0) return null; return Upkeep(v, v - 1.96 * se, v + 1.96 * se, r.count(), slope * 7, avg(eat))
    }
    return null
}
/** Energy in a kilogram of body weight that comes or goes over a few weeks. Not for forecasts over months: the body adapts (Hall, 2011). */
private const val KCAL_KG = 7700.0

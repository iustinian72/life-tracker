package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Which links are more than chance, which habits go together and what the ups and downs of the Life Score come from.
 * Follows the proposal "Covariance maths for Life Tracker" by Andrei Pana, 28 December 2026.
 */

/** Covariance of two series over the days that have both. For habits, which are 1 or 0, this is the covariance of a multivariate Bernoulli variable. */
fun cov(a: DoubleArray, b: DoubleArray): Double { var n = 0; var x = 0.0; var y = 0.0; var xy = 0.0; for (i in a.indices) if (a[i].ok && b[i].ok) { n++; x += a[i]; y += b[i]; xy += a[i] * b[i] }; return if (n < 2) NA else xy / n - (x / n) * (y / n) }

/** How much a day resembles the one before it. Negative values count as 0. */
fun dayToDay(a: DoubleArray): Double { val (r, n) = corr(a, a, 1); return if (n < 8 || !r.ok) 0.0 else r.coerceIn(0.0, .99) }

/** A link between two series. [eff]: how many independent days the [n] days are worth. [p]: how often chance alone would look at least this strong. */
class Tested(val r: Double, val n: Int, val eff: Double, val p: Double)
/** 3 for the correlation itself, 6 more when weekday averages were taken out first. */
const val LOST = 9.0; const val LOST_RAW = 3.0
fun linkOf(a: DoubleArray, b: DoubleArray, lag: Int = 0, da: Double = dayToDay(a), db: Double = dayToDay(b), lost: Double = LOST): Tested? { val (r, n) = corr(a, b, lag); if (!r.ok || n < 4) return null; val eff = n * (1 - da * db) / (1 + da * db); return Tested(r, n, eff, chanceOf(r, eff, lost)) }
fun chanceOf(r: Double, eff: Double, lost: Double): Double { if (eff - lost <= 0) return 1.0; val c = abs(r).coerceAtMost(.999999); val z = sqrt(eff - lost) * .5 * ln((1 + c) / (1 - c)); return (2 * (1 - phi(z))).coerceIn(0.0, 1.0) }

/** Benjamini and Hochberg: the largest p that still counts, given how many links were checked. About [q] of what passes can still be chance. Nothing passes: -1. */
fun cutoff(ps: List<Double>, q: Double = .05): Double { val s = ps.sorted(); var c = -1.0; s.forEachIndexed { k, p -> if (p <= q * (k + 1) / s.size) c = p }; return c }

/** The same series without its weekday pattern. */
fun Engine.flat(a: DoubleArray): DoubleArray { val s = DoubleArray(7); val k = IntArray(7); for (i in a.indices) if (a[i].ok) { s[wd[i] - 1] += a[i]; k[wd[i] - 1]++ }; return DoubleArray(a.size) { if (a[it].ok) a[it] - s[wd[it] - 1] / k[wd[it] - 1] else NA } }

/** Fewer values than this say too little about seasons to take them out. */
const val SEASONS = 90
/**
 * What is left of a series when its slow ups and downs are taken out: every value against the three weeks before and after it.
 * Steps and mood both rise in spring. Without this, two things that only share the seasons are "linked" for everyone after 200 days.
 */
fun quick(v: DoubleArray, half: Int = 21): DoubleArray { val sum = DoubleArray(v.size + 1); val cnt = IntArray(v.size + 1); for (i in v.indices) { sum[i + 1] = sum[i] + if (v[i].ok) v[i] else 0.0; cnt[i + 1] = cnt[i] + if (v[i].ok) 1 else 0 }
    return DoubleArray(v.size) { i -> if (!v[i].ok) NA else { val a = max(0, i - half); val b = min(v.size, i + half + 1); val k = cnt[b] - cnt[a]; if (k < 6) v[i] else v[i] - (sum[b] - sum[a]) / k } } }
/** Without seasons, once there is enough to know them. */
fun unseason(v: DoubleArray): DoubleArray = if (v.count { it.ok } >= SEASONS) quick(v) else v
/** Without weekdays and, from [SEASONS] values on, without seasons. This is what links are looked for in. */
fun Engine.calm(a: DoubleArray): DoubleArray = unseason(flat(a))
/** The same for a stat. */
fun Engine.near(s: S): DoubleArray = nearCache.getOrPut(s) { unseason(adj(s)) }

// ---------- habits ----------
/** 1 on days a habit was done, 0 on logged days without it, blank before it existed. */
fun Engine.habitDays(h: Int) = DoubleArray(n) { if (use[it] && logged[it] && habitNames[h][it].isNotBlank()) (if (habitDone[h][it]) 1.0 else 0.0) else NA }

/** Habits that come and go together. [whole]: share of days on which all of them were done or none. */
class HabitGroup(val slots: List<Int>, val names: List<String>, val days: Int, val whole: Double, val low: Double, val high: Double) {
    val text: String get() { val q = names.map { "\u201C$it\u201D" }; return q.dropLast(1).joinToString(", ") + " and " + q.last() + " go together. " + (if (whole < .5) "They tend to come on the same days." else "On ${Fmt.pct(whole)} of days you do " + (if (names.size == 2) "both or neither." else "all ${names.size} or none.")) } }

/** Every pair of habits in use, tested. Habits done always or never have nothing to compare and are left out. */
class HabitLinks(val e: Engine, minDays: Int) {
    val slots = (0 until HABIT_SLOTS).filter { e.habitNames[it][e.ti].isNotBlank() }
    val raw = slots.associateWith { e.habitDays(it) }; private val flat = raw.mapValues { e.calm(it.value) }; private val like = flat.mapValues { dayToDay(it.value) }
    val tested: Map<Pair<Int, Int>, Tested> = buildMap { for (i in slots.indices) for (j in i + 1 until slots.size) { val a = slots[i]; val b = slots[j]; linkOf(flat.getValue(a), flat.getValue(b), 0, like.getValue(a), like.getValue(b))?.takeIf { it.n >= minDays }?.let { put(a to b, it) } } }
    val real: Map<Pair<Int, Int>, Tested> = cutoff(tested.values.map { it.p }).let { c -> tested.filterValues { it.p <= c } }
}
const val GROUP_DAYS = 60
/** Draws a line between two habits when their link is positive and real. Whatever hangs together is a group. */
fun habitGroups(e: Engine): List<HabitGroup> { val l = HabitLinks(e, GROUP_DAYS); val lines = l.real.filterValues { it.r > 0 }; val left = lines.keys.flatMap { listOf(it.first, it.second) }.toMutableSet(); val out = ArrayList<HabitGroup>()
    while (left.isNotEmpty()) { val g = linkedSetOf(left.first()); var grew = true; while (grew) { grew = false; for ((a, b) in lines.keys) if ((a in g) != (b in g)) { g += a; g += b; grew = true } }; left -= g; val s = g.sorted()
        val days = (0 until e.n).filter { i -> s.all { l.raw.getValue(it)[i].ok } }; val whole = days.count { i -> s.map { l.raw.getValue(it)[i] }.toSet().size == 1 }; val r = lines.filterKeys { it.first in g }.values.map { it.r }
        if (days.isNotEmpty()) out += HabitGroup(s, s.map { e.habitNames[it][e.ti] }, days.size, whole.toDouble() / days.size, r.min(), r.max()) }
    return out.sortedByDescending { it.slots.size } }

// ---------- what the ups and downs come from ----------
/** One part of the Life Score and its share of the ups and downs. No category: the extra weight of the weakest one. A share can be negative when a part tends to rise as the rest falls. */
class Share(val cat: Cat?, val share: Double)
/** Every complete day cut into the parts that make up its Life Score: 0.8 of the weighted average, category by category, and 0.2 of the weakest. They add up exactly, and so do the shares. */
class ScoreSplit(val e: Engine) {
    private val cats = e.cats.filter { e.data.num("l_" + it.name) > 0 }; private val tot = cats.sumOf { e.data.num("l_" + it.name) }; private val low = e.data.lowShare
    /** Days on which every category in use has a score. */
    val days = (0 until e.n).filter { i -> e.use[i] && e[S.LIFE][i].ok && cats.isNotEmpty() && cats.all { e[S.of(it)][i].ok } }
    val parts: Map<Cat, DoubleArray> = cats.associateWith { c -> val w = (1 - low) * e.data.num("l_" + c.name) / tot; DoubleArray(days.size) { w * e[S.of(c)][days[it]] } }
    val weakest = DoubleArray(days.size) { k -> low * cats.minOf { e[S.of(it)][days[k]] } }
    val life = DoubleArray(days.size) { e[S.LIFE][days[it]] }
    /** Biggest first. Empty until there are enough complete days. */
    val shares: List<Share> by lazy { val v = cov(life, life); if (days.size < SPLIT_DAYS || !v.ok || v < 1e-6) emptyList() else (parts.map { Share(it.key, cov(it.value, life) / v) } + (if (low > 0) listOf(Share(null, cov(weakest, life) / v)) else emptyList())).sortedByDescending { it.share } }
    val text: String? by lazy { val a = shares.firstOrNull() ?: return@lazy null; fun n(s: Share) = s.cat?.label ?: "The weakest category of the day"
        val b = shares.getOrNull(1); "${n(a)} ${if (a.cat == Cat.HABITS || a.cat == Cat.FIN) "explain" else "explains"} ${Fmt.pct(a.share)} of the ups and downs in your Life Score." + if (b != null && b.share >= .05) " Next: ${n(b).replaceFirstChar { if (b.cat == null) it.lowercaseChar() else it }}, with ${Fmt.pct(b.share)}." else "" }
}
const val SPLIT_DAYS = 30

package com.lifetracker.app.engine

import kotlin.math.*

/*
 * What Home shows at one look, worked out from the days and nothing else: which part of the day it is, the day in one number, the week in lines,
 * and the dials. No drawing in here, so a test can ask for any hour of any day, and both apps can use it.
 */

/** MORNING: today is still empty, so yesterday is shown and nothing counts as missing. DAY: what isn't in yet says "Add". DONE: everything is in. */
enum class DayPart { MORNING, DAY, DONE }
/** The short name of an area on Home. */
val Cat.area: String get() = when (this) { Cat.HEALTH -> "Health"; Cat.NUTR -> "Food"; Cat.PROD -> "Work"; Cat.MOOD -> "Mood"; Cat.SCREEN -> "Screen"; Cat.HABITS -> "Habits"; Cat.FIN -> "Money" }

enum class Known { IN, MISSING, LATER }
/** One dial. [part]: how much of the goal, 0 to 1. [text]: what stands in the middle when it is known. */
class Gauge(val stat: S, val name: String, val cat: Cat, val text: String, val part: Double, val known: Known)
/** One area over seven days, today last. NA where there is nothing. */
class Strand(val cat: Cat, val v: DoubleArray) { val last: Int get() = v.indices.lastOrNull { v[it].ok } ?: -1 }

/** [minute]: the time of day. [put] of [all] fields of today are filled in. */
class Glance(private val sn: Snap, minute: Int, val put: Int, val all: Int) { private val e = sn.e; private val a = sn.data; private val l = a.days[sn.today] ?: DayLog()
    /** How many areas somebody filled in by hand today. What the phone fills in by itself doesn't count, and neither does money: a subscription books itself before anybody is up. */
    private val areas = listOf("sleep" !in l.auto && (l.bed != null || l.wake != null) || "steps" !in l.auto && l.steps != null || "sport" !in l.auto && (l.workoutMin != null || l.runMin != null), "food" !in l.auto && l.kcal != null || "water" !in l.auto && l.water != null || "food" !in l.auto && l.protein != null, l.school != null || l.outside != null || l.focus != null || l.prod != null, l.mood != null || l.social != null, l.pc != null || "phone" !in l.auto && l.phone != null, l.habits.any { "h$it" !in l.auto }).count { it }
    val part: DayPart = if (all > 0 && put >= all) DayPart.DONE else if (minute < 12 * 60 && areas <= 1) DayPart.MORNING else DayPart.DAY
    val toGo: Int get() = max(0, all - put)

    // ---- the day in one number
    private fun life(i: Int) = if (i in 0 until e.n && e.logged[i]) e[S.LIFE][i] else NA
    /** The day the number belongs to: today, or the last one before it that has a number. -1 when there is none. */
    val at: Int = if (part != DayPart.MORNING && life(e.ti).ok) e.ti else (e.ti - 1 downTo max(0, e.ti - 30)).firstOrNull { life(it).ok } ?: -1
    val score: Double = life(at); /** The number is from a day before today. */ val before: Boolean = at != e.ti
    /** What the last 30 days were like, from five on. */ val usual: Double = (at - 30 until at).map(::life).filter { it.ok }.let { if (at < 0 || it.size < 5) NA else it.average() }
    /** Points above or below the usual day. */ val over: Int? = if (score.ok && usual.ok) score.roundToInt() - usual.roundToInt() else null
    private val best: Cat? = if (at < 0) null else a.cats.filter { e[S.of(it)][at].ok }.maxByOrNull { e[S.of(it)][at] }
    /** Next to the number, first line. */
    val line: String = when { at < 0 -> if (part == DayPart.MORNING) "Nothing to do yet" else "Your first day starts here"; before -> (e.ti - at).let { if (it == 1) "yesterday" else "$it days ago" }; over == null -> "today"; over > 0 -> "+$over above your usual"; over < 0 -> "${-over} below your usual"; else -> "Like your usual day" }
    /** True when [line] is good news. It then has a plus in front, so it is never only a colour. */ val good: Boolean get() = !before && (over ?: 0) > 0
    /** Second line. */
    val more: String = when { at < 0 -> "A few taps in the evening are enough"; part == DayPart.DONE -> "Everything is in"; before && at >= 6 && (at - 6 until at).count { life(it).ok } >= 3 && (at - 6 until at).all { !life(it).ok || life(it) <= score } -> "Your best this week"; best == null -> ""; before -> "${best.area} was your best"; else -> "${best.area} is your best today" }

    // ---- the week
    /** The first of the seven days. */ val from: Int = sn.today - 6
    val week: List<Strand> = a.cats.map { c -> Strand(c, DoubleArray(7) { k -> val i = e.idx(from + k); if (i !in 0 until e.n || !e.logged[i] || k == 6 && part == DayPart.MORNING) NA else e[S.of(c)][i] }) }
    /** Days of the week that have a line at all. */ val days: Int get() = (0..6).count { k -> week.any { it.v[k].ok } }

    // ---- the dials
    fun gauge(s: S): Gauge { val t = sn.today; val v = e[s][e.ti].let { if (s == S.SPENT && !it.ok) 0.0 else it }; fun of(goal: Double?) = if (goal == null || goal <= 0) min(1.0, v / usually(s).let { if (it.ok && it > 0) it else max(v, 1e-9) }) else v / goal
        fun sum(vararg k: String) = k.mapNotNull { a.goal(it, t) }.let { if (it.isEmpty()) null else it.sum() }
        val p = when (s) { S.SLEEP -> of(a.goal(G.SLEEP_MIN, t)); S.KCAL -> of(a.goal(G.KCAL, t)); S.PROTEIN -> of(a.goal(G.PROTEIN, t)); S.WATER -> of(a.goal(G.WATER, t)); S.STEPS -> of(a.goal(G.STEPS, t)); S.EXER -> of(a.goal(G.EXER, t)); S.STUDY -> of(sum(G.SCHOOL, G.OUTSIDE)); S.SCREEN -> of(sum(G.PC, G.PHONE)); S.PHONE -> of(a.goal(G.PHONE, t)); S.MOOD, S.SOCIAL, S.PROD -> v / 10; S.FOCUS -> v / 100; S.HABITN -> v; S.SPENT -> if (sn.money.known) v / max(1e-9, v + sn.money.safeToSpend) else of(null); else -> of(null) }
        val text = when (s) { S.KCAL, S.STEPS -> Fmt.n0(v); S.WATER -> "${Fmt.trim((v / 10).roundToInt() / 100.0)} l"; S.PROTEIN -> "${Fmt.n0(v)} g"; S.HABITN -> "${(0 until HABIT_SLOTS).count { e.habitDone[it][e.ti] && e.habitNames[it][e.ti].isNotBlank() }} of ${e.habitTotal[e.ti]}"; else -> Fmt.stat(s, v) }
        return Gauge(s, DIALS.getValue(s), s.cat!!, text, if (v.ok && p.ok) p.coerceIn(0.0, 1.0) else 0.0, if (v.ok) Known.IN else if (part == DayPart.MORNING) Known.LATER else Known.MISSING) }
    /** The average of the last 30 days, when there are five. */ fun usually(s: S): Double = (max(0, e.ti - 30) until e.ti).map { e[s][it] }.filter { it.ok }.let { if (it.size < 5) NA else it.average() }
    /** The four the person chose, and the usual ones where a choice is missing or its area is switched off. */
    fun dials(chosen: List<String>): List<Gauge> { val can = DIALS.keys.filter { it.cat in a.cats && a.shows(it) && (it != S.HABITN || e.habitTotal[e.ti] > 0) }; return (chosen.mapNotNull { n -> can.firstOrNull { it.name == n } } + can).distinct().take(4).map(::gauge) }

    companion object { /** What a dial can show, and what it is called. The first four are there from the start. */
        val DIALS: Map<S, String> = linkedMapOf(S.SLEEP to "Sleep", S.KCAL to "Food", S.STUDY to "Study", S.MOOD to "Mood", S.STEPS to "Steps", S.WATER to "Water", S.SCREEN to "Screen", S.HABITN to "Habits", S.SPENT to "Spent", S.EXER to "Exercise", S.FOCUS to "Focus", S.PROD to "Productivity", S.SOCIAL to "Sociability", S.PHONE to "Phone", S.PROTEIN to "Protein") } }

/** Where the names beside the lines stand: as close to the end of their line as they can without touching, and all inside 0 to [room]. */
fun spread(at: List<Double>, gap: Double, room: Double): List<Double> { if (at.isEmpty()) return at; val order = at.indices.sortedBy { at[it] }; val y = DoubleArray(at.size); var low = 0.0; for (i in order) { y[i] = max(low, at[i]); low = y[i] + gap }; var top = room; for (i in order.reversed()) { y[i] = min(y[i], top); top = y[i] - gap }; return y.toList() }
/** How many of [n] blocks are lit. Something is never nothing, and not quite is never full. */
fun blocks(p: Double, n: Int): Int = if (!p.ok || p <= 0 || n <= 0) 0 else if (p >= 1) n else (p * n).roundToInt().coerceIn(1, max(1, n - 1))

/** What a link looks like as a row of bars: the days sorted by the first number, and how the second one was on average. At most [n] bars. */
fun Law.steps(n: Int = 6): List<Double> { val a = x ?: return emptyList(); val b = y ?: return emptyList(); val l = a.indices.filter { it < b.size && a[it].ok && b[it].ok }.sortedBy { a[it] }; if (l.size < 12) return emptyList(); val k = min(n, l.size / 4); return (0 until k).map { i -> l.subList(l.size * i / k, l.size * (i + 1) / k).map { b[it] }.average() } }

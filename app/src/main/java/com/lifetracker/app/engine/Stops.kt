package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The five-second evening. A day as a short line with a few stops: only what this person usually logs, and for each stop a few
 * values taken from their own last weeks. One tap fills one stop. Everything can be left out.
 */

/** One value to tap. */
class Pick(val label: String, val note: String = "", /** The value it stands for, to see which one is chosen. */ val value: Double, val set: (DayLog) -> DayLog)
/** One stop on the way: [now] is what the day already says, or null. */
class Stop(val key: String, val label: String, val cat: Cat, val now: Double?, val picks: List<Pick>, /** Faces instead of numbers. */ val faces: Boolean = false) {
    /** The value that is chosen. One that only comes close is shown as what it is. */ val chosen: Pick? get() = now?.let { v -> picks.minByOrNull { abs(it.value - v) }?.takeIf { p -> abs(p.value - v) <= near } }
    private val near: Double get() = picks.map { it.value }.sorted().zipWithNext { a, b -> b - a }.minOrNull()?.times(.12) ?: .5 }

private class Slot(val key: String, val label: String, val cat: Cat, val stat: S, /** Values are rounded to this. */ val step: Double, val start: List<Double>, val say: (Double) -> String, val auto: String = "", val get: (DayLog) -> Double?, val set: (DayLog, Double) -> DayLog)
private val SLOTS = listOf(
    Slot("steps", "Steps", Cat.HEALTH, S.STEPS, 500.0, listOf(4000.0, 7000.0, 10000.0, 13000.0), { Fmt.n0(it) }, "steps", { it.steps }, { l, v -> l.copy(steps = v) }),
    Slot("water", "Water", Cat.NUTR, S.WATER, 250.0, listOf(1000.0, 1500.0, 2000.0, 2500.0), { "${Fmt.trim(it / 1000)} l" }, "water", { it.water }, { l, v -> l.copy(water = v) }),
    Slot("kcal", "Calories", Cat.NUTR, S.KCAL, 100.0, listOf(1600.0, 2000.0, 2400.0, 2800.0), { Fmt.n0(it) }, "food", { it.kcal }, { l, v -> l.copy(kcal = v) }),
    Slot("study", "Study", Cat.PROD, S.OUTSIDE, 15.0, listOf(0.0, 60.0, 120.0, 180.0), { if (it == 0.0) "None" else Fmt.dur(it / 60) }, "", { it.outside?.toDouble() }, { l, v -> l.copy(outside = v.toInt()) }),
    Slot("prod", "Productivity", Cat.PROD, S.PROD, 1.0, listOf(3.0, 5.0, 7.0, 9.0), { Fmt.n0(it) }, "", { it.prod }, { l, v -> l.copy(prod = v) }),
    Slot("focus", "Focus", Cat.PROD, S.FOCUS, 5.0, listOf(40.0, 60.0, 80.0, 100.0), { "${Fmt.n0(it)}%" }, "", { it.focus }, { l, v -> l.copy(focus = v) }),
    Slot("phone", "Phone", Cat.SCREEN, S.PHONE, 15.0, listOf(60.0, 120.0, 180.0, 240.0), { Fmt.dur(it / 60) }, "phone", { it.phone?.toDouble() }, { l, v -> l.copy(phone = v.toInt()) }),
    Slot("pc", "PC", Cat.SCREEN, S.PC, 15.0, listOf(0.0, 60.0, 120.0, 240.0), { if (it == 0.0) "None" else Fmt.dur(it / 60) }, "", { it.pc?.toDouble() }, { l, v -> l.copy(pc = v.toInt()) }),
    Slot("social", "Sociability", Cat.MOOD, S.SOCIAL, 1.0, listOf(3.0, 5.0, 7.0, 9.0), { Fmt.n0(it) }, "", { it.social }, { l, v -> l.copy(social = v) }),
)

/** The night most like the last weeks: bed and wake as minutes of the day. */
fun usualNight(a: AppData, day: Int): Pair<Int, Int> { val l = (day - 28 until day).mapNotNull { a.days[it] }.filter { it.bed != null && it.wake != null }; if (l.size < 3) return (a.goal(G.BED, day)?.toInt() ?: 1380) to (a.goal(G.WAKE, day)?.toInt() ?: 420)
    fun mid(v: List<Double>) = (median(v) / 15).roundToInt() * 15
    return Math.floorMod(mid(l.map { it.bed!!.toDouble().let { b -> if (b < 720) b + 1440 else b } }), 1440) to Math.floorMod(mid(l.map { it.wake!!.toDouble() }), 1440) }

/** The stops for [day], in the order of the categories. At most [most], the ones this person logs most often. */
fun stops(a: AppData, day: Int, most: Int = 7): List<Stop> { val l = a.days[day] ?: DayLog(); val past = (day - 45 until day).mapNotNull { a.days[it] }.filter { !it.isEmpty }; val young = past.size < 7; val out = ArrayList<Pair<Double, Stop>>(); fun on(c: Cat) = c in a.cats
    if (on(Cat.HEALTH) && a.shows(S.SLEEP)) { val (b, w) = usualNight(a, day); val dur = Math.floorMod(w - b, 1440); fun night(shift: Int): Pick { val bed = Math.floorMod(b - shift, 1440); val d = (dur + shift) / 60.0; return Pick(Fmt.dur(d), "${Fmt.clock(bed / 60.0)} to ${Fmt.clock(w / 60.0)}", d) { it.copy(bed = bed, wake = w) } }
        val used = past.count { it.bed != null && it.wake != null } / max(1.0, past.size.toDouble()); if (young || used >= .3) out += (used + .3) to Stop("sleep", "Sleep", Cat.HEALTH, l.bed?.let { x -> l.wake?.let { y -> Math.floorMod(y - x, 1440) / 60.0 } }, listOf(-90, -45, 0, 45).filter { dur + it in 180..780 }.map(::night)) }
    if (on(Cat.MOOD)) out += 2.0 to Stop("mood", "Mood", Cat.MOOD, l.mood, listOf(2.0, 4.0, 6.0, 8.0, 10.0).map { v -> Pick(Fmt.n0(v), "", v) { it.copy(mood = v) } }, true)
    if (on(Cat.HEALTH)) { val used = past.count { it.workout } / max(1.0, past.size.toDouble()); val best = past.flatMap { it.workouts }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(2).map { it.key }.ifEmpty { /* nobody has to know what a push day is */ listOf("Walking", "Outdoor running") }
        if ((young || used >= .15) && best.isNotEmpty()) { val min = past.mapNotNull { it.workoutMin?.toDouble()?.takeIf { m -> m > 0 } }.let { if (it.isEmpty()) 30 else if (it.size < 3) 60 else (median(it) / 15).roundToInt() * 15 }; val now = if (l.workout) best.indexOf(l.workouts.firstOrNull()).let { if (it < 0) 9.0 else it.toDouble() } else null
            out += (used + .35) to Stop("workout", "Workout", Cat.HEALTH, now, best.mapIndexed { i, n -> Pick(n, Fmt.dur(min / 60.0), i.toDouble()) { it.copy(workout = true, workoutType = n, workoutMin = it.workoutMin ?: min) } }) } }
    for (s in SLOTS) { if (!on(s.cat) || !a.shows(s.stat)) continue; val v = past.filter { s.auto.isEmpty() || s.auto !in it.auto }.mapNotNull(s.get); val used = past.count { s.get(it) != null } / max(1.0, past.size.toDouble()); if (young && s.key !in setOf("steps", "water", "prod", "phone") || !young && used < .3) continue
        if (s.auto.isNotEmpty() && s.auto in l.auto) continue // the phone has filled it in
        val own = if (v.size < 6) s.start else listOf(.1, .37, .63, .9).map { q -> max(0.0, (pctl(v, q) / s.step).roundToInt() * s.step) }; val four = own.distinct().let { if (it.size < 3) (it + s.start).distinct().sorted().take(4) else it }.sorted()
        out += (if (young) .5 else used) to Stop(s.key, s.label, s.cat, s.get(l), four.map { x -> Pick(s.say(x), "", x) { s.set(it, x) } }) }
    val keep = out.sortedByDescending { it.first }.take(most).map { it.second }.toSet(); return out.map { it.second }.filter { it in keep }.sortedBy { a.cats.indexOf(it.cat) } }
/** The first things to ask somebody new, in this order. */
fun firstStops(a: AppData, day: Int): List<Stop> { val order = listOf("mood", "sleep", "workout", "steps", "water", "study", "phone"); return stops(a, day, 99).filter { it.key in order }.sortedBy { order.indexOf(it.key) }.take(5) }
/** Takes the value of a stop away again. */
fun clearStop(key: String): (DayLog) -> DayLog = { l -> when (key) { "sleep" -> l.copy(bed = null, wake = null); "mood" -> l.copy(mood = null); "workout" -> l.copy(workout = false, workoutType = "", workoutMin = null); "steps" -> l.copy(steps = null); "water" -> l.copy(water = null); "kcal" -> l.copy(kcal = null); "study" -> l.copy(outside = null); "prod" -> l.copy(prod = null); "focus" -> l.copy(focus = null); "phone" -> l.copy(phone = null); "pc" -> l.copy(pc = null); "social" -> l.copy(social = null); else -> l } }

// ---------- coming back ----------
/** Every return after days without a log. Breaks don't count, they were meant. */
class Comebacks(/** Empty days before each return, oldest first. */ val gaps: List<Int>, /** Empty days before today, if today is a return. */ val now: Int) { val usual: Double get() = if (gaps.isEmpty()) NA else gaps.average()
    /** Said on the day itself, null on all others. */ val text: String? get() = if (now < 1) null else "Back after ${if (now == 1) "one day" else "$now days"}." + (gaps.dropLast(1).takeIf { it.size >= 2 }?.average()?.let { u -> if (now < u - .5) " You usually need ${Fmt.trim((u * 10).roundToInt() / 10.0)}." else "" } ?: "") + " Coming back is the hard part, and you did it." }
fun comebacks(e: Engine): Comebacks { val l = ArrayList<Int>(); var gap = 0; var seen = false; var last = 0; for (i in 0 until e.n) { if (e.logged[i]) { if (seen && gap > 0) l += gap; last = if (seen) gap else 0; gap = 0; seen = true } else if (!e.paused[i]) gap++ }; return Comebacks(l, if (e.n > 0 && e.logged[e.ti]) last else 0) }

// ---------- the first domino ----------
/** The habit that pulls the others along, with how much of the rest gets done with and without it. */
class Domino(val slot: Int, val name: String, val with: Double, val without: Double, val days: Int, /** The others, those it pulls hardest first, with the share done on its days and on the rest. */ val rest: List<Triple<String, Double, Double>>) { val pull get() = with - without }
/** Only from links that hold up against luck: [anchors] are the tested ones. */
fun domino(e: Engine, anchors: List<Law>): Domino? { for (law in anchors) { val h = (0 until HABIT_SLOTS).firstOrNull { s -> e.habitNames[s][e.ti].isNotBlank() && law.text.startsWith("${e.habitNames[s][e.ti]} pulls") || law.text.startsWith("\u201C${e.habitNames[s][e.ti]}\u201D pulls") } ?: continue
        val ds = (0 until e.n).filter { e.logged[it] && e.habitNames[h][it] == e.habitNames[h][e.ti] }; val on = ds.filter { e.habitDone[h][it] }; val off = ds - on.toSet(); if (on.size < 5 || off.size < 5) continue
        fun share(k: Int, l: List<Int>): Double { val x = l.filter { e.habitNames[k][it].isNotBlank() }; return if (x.isEmpty()) NA else x.count { e.habitDone[k][it] }.toDouble() / x.size }
        val rest = (0 until HABIT_SLOTS).filter { it != h && e.habitNames[it][e.ti].isNotBlank() }.map { Triple(e.habitNames[it][e.ti], share(it, on), share(it, off)) }.filter { it.second.ok && it.third.ok }.sortedByDescending { it.second - it.third }
        if (rest.isEmpty()) continue; return Domino(h, e.habitNames[h][e.ti], rest.map { it.second }.average(), rest.map { it.third }.average(), on.size, rest) }; return null }

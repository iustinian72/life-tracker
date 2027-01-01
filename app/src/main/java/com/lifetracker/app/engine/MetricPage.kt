package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The page of one thing: the same for a stat, a habit, a tracker, money in one category, a flight, an experiment or an event.
 * What can't be said yet is null, and [MetricPage.missing] says how many days it still takes.
 */

/** One day of the last 90. [value] is blank without an entry, [usual] is the average of the 14 days around it that came before, [met] whether the goal was reached. */
class PageDay(val day: Int, val value: Double, val usual: Double, val goal: Double, val met: Boolean?)
/** [value]: the latest one, [ago] days back. */
class Now(val value: Double, val ago: Int, /** Average of the last 30 days. */ val usual: Double, /** Against the 30 days before. Blank until both have 7 days. */ val change: Double, /** 1 that is good, -1 it isn't, 0 neither. */ val good: Int,
          /** Days at the goal and days that count, in the last 30. Null without a goal. */ val goal: Pair<Int, Int>?, /** Days in a row at the goal. */ val row: Int?, /** The best one, and its day. Null where more or less is neither good nor bad. */ val best: Pair<Double, Int>?)
/** How often a value falls between [from] and [to]. */ class Bin(val from: Double, val to: Double, val days: Int)
class Spreads(val bins: List<Bin>, /** The one with the most days. */ val most: Bin, val days: Int)
/** Monday first. [stands]: 1 to 7 for the weekday that is better than the others by more than luck, or null: some weekday is always the best. */ class Weekdays(val mean: List<Double>, val days: List<Int>, val stands: Int?)
/** One square. [level] 0 without an entry, else 1 to 5, a fifth of your days each. */ class Square(val day: Int, val value: Double, val level: Int)

enum class Do { LOG, LAB, LAB_OPEN, GOAL, LINKS, OPEN }
/** One thing to do. [idea] when it starts an experiment. */ class Todo(val what: Do, val text: String, val why: String, val idea: TrialIdea? = null)

class MetricPage(
    val of: Thing, val days: Int, /** Today is the last one. Empty for flights, experiments and events. */ val last90: List<PageDay>,
    val now: Now?, val often: Spreads?, val week: Weekdays?, /** The last 365 days, oldest first. */ val year: List<Square>,
    /** Each leads to the page of the other thing. */ val drivers: List<Tie>, val driven: List<Tie>, /** On the same days, direction not clear. */ val together: List<Tie>,
    /** General rules about it that your own days haven't replaced. */ val rules: List<RuleState>,
    /** For a flight, an experiment or an event: before and since. */ val since: List<Since>,
    /** A total is made of these. Look for what drives it on their pages. */ val parts: List<String>,
    /** What still needs days, each in one sentence. */ val missing: List<String>, val todo: Todo?,
) { val title get() = of.name }

private const val PAGE_USUAL = 5; private const val PAGE_OFTEN = 14; private const val PAGE_WEEK = 21
/** Food and weight are never judged, never a record, and never something to push. */
private val QUIET_ONES = setOf(S.WEIGHT, S.KCAL, S.CARBS, S.FATS, S.PROTEIN)
private val PARTS_OF = mapOf(S.SCREEN to listOf("PC", "PHONE"), S.SCHOOL to listOf("STUDY"), S.OUTSIDE to listOf("STUDY"), S.WORKOUT to listOf("EXER", "STEPS"))

/** The page of [key], or null when there is no such thing. Keys are those of [Thing]; totals and scores work too. */
fun Snap.metricPage(key: String, map: Drives = drives()): MetricPage? {
    val s = S.entries.firstOrNull { it.name == key }; if (s != null && !data.shows(s)) return null
    val t = map[key] ?: s?.let { Thing(it.name, it.label, it.cat ?: Cat.HABITS, Sort.METRIC, wayOf(it), it, v = DoubleArray(e.n) { i -> if (e.use[i]) e[it][i] else NA }, yes = it.f == "yn") } ?: data.trackers.firstOrNull { "own:" + it.id == key }?.let { x -> Thing(key, x.name, Cat.HABITS, Sort.TRACKER, x.good, tracker = x, v = e.own(x), yes = x.kind == "yes") } ?: return null
    val daily = t.v.isNotEmpty(); val since = map.since(key)
    val rules = map.rules.filter { it.own == null && (it.rule.from == key || it.rule.to == key || it.line.from === t) }
    val parts = if (s == null) emptyList() else if (s == S.LIFE) data.cats.map { S.of(it).name } else PARTS_OF[s] ?: if (s.f == "0") M.entries.filter { it.cat == s.cat && it.stat != null && data.shows(it) }.map { it.stat!!.name } else if (s == S.HABITN) map.things.filter { it.sort == Sort.HABIT }.map { it.key } else emptyList()
    if (!daily) return MetricPage(t, 0, emptyList(), null, null, null, emptyList(), map.drivers(key), map.driven(key), map.together(key), rules, since, emptyList(), if (since.isEmpty()) listOf(waiting(this, t)) else emptyList(), Todo(Do.OPEN, two("Open \u201C${t.name}\u201D", "Deschide \u201C${t.name}\u201D"), ""))

    val n = e.n; val v = t.v; val have = (0 until n).filter { v[it].ok }; val days = have.size; val met = metRow(t); val goal = goalRow(t)
    val last = (max(0, n - 90) until n).map { i -> val w = (max(0, i - 13)..i).map { v[it] }.valid(); PageDay(e.date(i), v[i], if (w.size < PAGE_USUAL) NA else avg(w), goal?.get(i) ?: NA, met?.invoke(i)) }
    // ---- right now
    fun mean(k: Int, ago: Int) = e.mean(v, k, ago)
        fun count(k: Int, ago: Int) = (max(0, n - ago - k) until max(0, n - ago)).count { v[it].ok }
    val now = have.lastOrNull()?.let { i -> val usual = if (count(30, 0) < PAGE_USUAL) NA else mean(30, 0); val ch = if (count(30, 0) >= 7 && count(30, 30) >= 7) mean(30, 0) - mean(30, 30) else NA
        val g = met?.let { f -> (max(0, n - 30) until n).mapNotNull { f(it) }.let { l -> if (l.isEmpty()) null else l.count { it } to l.size } }
        val best = if (s in QUIET_ONES || t.yes || t.good == 0 || days < PAGE_USUAL || s != null && s.cat == null && s != S.LIFE) null else (if (t.good > 0) have.maxBy { v[it] } else have.minBy { v[it] }).let { v[it] to e.date(it) }
        Now(v[i], n - 1 - i, usual, ch, if (!ch.ok || t.good == 0 || s in QUIET_ONES) 0 else t.good * (if (ch > 0) 1 else if (ch < 0) -1 else 0), g, met?.let { rowOf(t, it) }, best) }
    // ---- how often, by weekday, the year
    val often = if (t.yes || days < PAGE_OFTEN) null else spreads(have.filter { it >= n - 365 }.map { v[it] }.ifEmpty { have.map { v[it] } }, stepOf(t))
    val week = if (days < PAGE_WEEK) null else { val by = (1..7).map { w -> have.filter { e.wd[it] == w }.map { v[it] } }; Weekdays(by.map { if (it.size < 2) NA else avg(it) }, by.map { it.size }, if (t.good == 0 || s in QUIET_ONES) null else standsOut(by, t.good)) }
    val year = (max(0, n - 365) until n).let { r -> val l = r.map { v[it] }.valid().sorted(); val cuts = if (l.size < 5) emptyList() else listOf(.2, .4, .6, .8).map { pctl(l, it) }
        r.map { i -> Square(e.date(i), v[i], if (!v[i].ok) 0 else if (t.yes) (if (v[i] >= .999) 5 else 1 + (v[i] * 3).toInt()) else if (cuts.isEmpty() || l.first() == l.last()) 3 else 1 + cuts.count { c -> v[i] > c }) } }
    // ---- what is missing
    val missing = buildList { fun left(k: Int, en: String, ro: String) { if (k > 0) add(if (k == 1) two("One more day for $en.", "Încă o zi ca să vezi $ro.") else two("$k more days for $en.", "Încă $k zile ca să vezi $ro.")) }
        left(if (now?.usual?.ok == true) 0 else max(1, PAGE_USUAL - count(30, 0)), "your usual", "ce e obișnuit la tine"); if (!t.yes) left(PAGE_OFTEN - days, "how often", "cât de des apare fiecare valoare"); left(PAGE_WEEK - days, "the weekdays", "zilele săptămânii"); if (parts.isEmpty()) left(map.need - days, "what goes with it", "ce merge împreună cu asta") }
    val drivers = map.drivers(key); val driven = map.driven(key); val page = MetricPage(t, days, last, now, often, week, year, drivers, driven, map.together(key), rules, since, parts, missing, null)
    return MetricPage(t, days, last, now, often, week, year, drivers, driven, page.together, rules, since, parts, missing, todo(page))
}

private fun waiting(sn: Snap, t: Thing): String { val x = t.key.substringAfter(':'); val sealed = t.sort == Sort.TEST && sn.data.trials.firstOrNull { it.id == x }?.let { it.done(sn.today) && !sn.data.opened(it) } == true
    return if (sealed) two("The answer is ready, but still sealed.", "Răspunsul e gata, dar încă sigilat.") else if (t.sort == Sort.TEST) two("The experiment is still going, or had too few days.", "Experimentul e încă în curs sau a avut prea puține zile.") else two("It takes 8 days with values before it and 8 since.", "E nevoie de 8 zile cu valori înainte și de 8 după.") }

/** Whether a day reached its goal: the same test as on every other page. Null without one. */
private fun Snap.metRow(t: Thing): ((Int) -> Boolean?)? { fun of(a: DoubleArray, bar: Double = 100.0): ((Int) -> Boolean?)? = if (a.none { it.ok }) null else { i -> if (!a[i].ok || !e.use[i]) null else a[i] >= bar - 1e-9 }
    if (t.sort == Sort.HABIT) return { i -> if (t.v[i].ok) t.v[i] > 0 else null }
    return when (t.stat) { S.SLEEP -> of(e.subDur); S.BED -> of(e.subBed); S.WAKE -> of(e.subWake); S.WORKOUT -> of(e[M.WORKOUT]); S.STEPS -> of(e[M.STEPS]); S.EXER -> of(e[M.EXER]); S.WATER -> of(e[M.WATER]); S.KCAL -> of(e[M.KCAL]); S.PROTEIN -> of(e[M.PROTEIN]); S.CARBS -> of(e[M.CARBS]); S.FATS -> of(e[M.FATS])
        S.STUDY -> of(e[M.STUDY]); S.FOCUS -> of(e[M.FOCUS]); S.PROD -> of(e[M.PROD], 85.0); S.MOOD -> of(e[M.MOOD], 85.0); S.SOCIAL -> of(e[M.SOCIAL], 85.0); S.SCREEN -> of(e[M.SCREEN]); S.COUNTER -> of(e[M.COUNTER]); S.HABITN -> of(e[M.HABITS])
        S.PC, S.PHONE -> e.goal(if (t.stat == S.PC) G.PC else G.PHONE).let { g -> if (g.none { it.ok }) null else { i -> if (t.v[i].ok && g[i].ok) t.v[i] <= g[i] + 1e-9 else null } }
        S.LIFE, S.HEALTH, S.NUTR, S.PRODC, S.MOODC, S.SCREENC, S.HABITC, S.FIN -> e.target(t.stat.cat).let { b -> of(t.v, b) }; else -> null } }
/** The goal of each day in the unit of the chart. Null without one. */
private fun Snap.goalRow(t: Thing): DoubleArray? = when (t.stat) { S.SLEEP -> e.goal(G.SLEEP_MIN); S.BED -> e.goal(G.BED).let { g -> DoubleArray(g.size) { if (g[it] < 720) g[it] / 60 + 24 else g[it] / 60 } }; S.WAKE -> e.goal(G.WAKE).let { g -> DoubleArray(g.size) { g[it] / 60 } }; S.STEPS -> e.goal(G.STEPS); S.EXER -> e.goal(G.EXER); S.WATER -> e.goal(G.WATER); S.KCAL -> e.goal(G.KCAL); S.PROTEIN -> e.goal(G.PROTEIN); S.CARBS -> e.goal(G.CARBS); S.FATS -> e.goal(G.FATS)
    S.STUDY -> e.studyGoal; S.FOCUS -> e.goal(G.FOCUS); S.PROD -> e.goal(G.PROD); S.MOOD -> e.goal(G.MOOD); S.SOCIAL -> e.goal(G.SOCIAL); S.PC -> e.goal(G.PC); S.PHONE -> e.goal(G.PHONE); S.SCREEN -> e.screenLimit; S.WEIGHT -> e.goal(G.WEIGHT); else -> null }?.takeIf { g -> g.any { it.ok } }
/** Days in a row. Where the app already counts them, that count is used. */
private fun Snap.rowOf(t: Thing, met: (Int) -> Boolean?): Int { t.key.removePrefix("habit:").toIntOrNull()?.let { if (t.sort == Sort.HABIT) return e.habitNow(it) }
    when (t.stat) { S.SLEEP -> Streak.SLEEP; S.BED -> Streak.BED; S.WORKOUT -> Streak.WORKOUT; S.STEPS -> Streak.STEPS; S.EXER -> Streak.EXER; S.KCAL -> Streak.KCAL; S.PROTEIN -> Streak.PROTEIN; S.WATER -> Streak.WATER; S.STUDY -> Streak.STUDY; S.FOCUS -> Streak.FOCUS; S.PROD -> Streak.PROD; S.MOOD -> Streak.MOOD; S.SOCIAL -> Streak.SOCIAL; S.SCREEN -> Streak.SCREEN; S.COUNTER -> Streak.COUNTER; else -> null }?.let { return e.streakNow(it) }
    var k = 0; var i = e.ti; if (met(i) == null) i--; while (i >= 0 && (met(i) == true || e.paused[i])) { if (met(i) == true) k++; i-- }; return k }

/** A round width for the bars. */
private fun stepOf(t: Thing): (Double) -> Double = { range -> val want = range / 9; val l = if (t.stat?.f == "h" || t.stat?.f == "clock" || t.tracker?.kind == "time") (if (t.tracker != null) listOf(5.0, 10.0, 15.0, 30.0, 60.0, 120.0) else listOf(1 / 12.0, 1 / 6.0, .25, .5, 1.0, 2.0)) else if (t.stat?.f == "1" || t.tracker?.kind in setOf("scale", "count")) listOf(1.0, 2.0, 5.0, 10.0, 20.0, 50.0) else emptyList()
    l.firstOrNull { it >= want } ?: 10.0.pow(floor(log10(max(want, 1e-6)))).let { m -> listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * m >= want - 1e-9 } * m } }
/** Values far outside, one in fifty on each side, go into the first and the last bar, so one odd day doesn't flatten the rest. */
private fun spreads(l: List<Double>, step: (Double) -> Double): Spreads { val lo = pctl(l, .02); val hi = pctl(l, .98); val w = step(max(hi - lo, 1e-9)); val from = floor(lo / w + 1e-9) * w; val k = (floor((hi - from) / w + 1e-9).toInt() + 1).coerceIn(1, 14); val c = IntArray(k); for (x in l) c[floor((x - from) / w + 1e-9).toInt().coerceIn(0, k - 1)]++
    val b = c.indices.map { Bin(from + it * w, from + (it + 1) * w, c[it]) }; return Spreads(b, b.maxBy { it.days }, l.size) }
/** As in [Engine.lowWeekday]: further from the others than luck usually manages. */
private fun standsOut(by: List<List<Double>>, good: Int): Int? { if (by.any { it.size < 3 }) return null; val w = by.indices.maxBy { good * avg(by[it]) }; val rest = by.indices.filter { it != w }.flatMap { by[it] }; val se = sqrt(sd(by[w]).pow(2) / by[w].size + sd(rest).pow(2) / rest.size); val d = good * (avg(by[w]) - avg(rest)); return if (d > 1e-9 && d >= 2.6 * se) w + 1 else null }

/** One thing, the most useful first. Only things that do no harm: nobody is told to eat less, weigh less or feel better. */
private fun Snap.todo(p: MetricPage): Todo? { val t = p.of; val s = t.stat; val open = data.trials.any { it.ended == null && it.running(today) }
    fun log() = Todo(Do.LOG, if (s in OVERNIGHT) two("Log last night", "Notează noaptea trecută") else two("Log it today", "Notează azi"), p.missing.firstOrNull() ?: two("One value a day is enough.", "Ajunge o valoare pe zi."))
    if (p.parts.isNotEmpty()) return Todo(Do.LINKS, two("See what it's made of", "Vezi din ce e alcătuit"), two("It's a total. The parts have their own pages.", "E un total. Părțile lui au paginile lor."))
    if (p.days < PAGE_OFTEN || s in QUIET_ONES) return if (t.v[e.ti].ok && p.days >= PAGE_OFTEN) null else log()
    // something it goes with that one could change, and hasn't tested yet
    if (!open && s != null && s in TRIAL_STATS) { hunches(this).firstOrNull { h -> h.metric == s && p.drivers.any { it.basis == Basis.DAYS && it.from.stat == h.from } }?.let { h -> val x = TrialIdea(h.what, h.metric, h.next); return Todo(Do.LAB, two("Test it: ${tr(h.what)}", "Testează: ${tr(h.what)}"), two("They went together. Only an experiment can tell you more.", "Au mers împreună. Doar un experiment îți poate spune mai mult."), x) }
        untested(this).firstOrNull { it.metric == s }?.let { x -> return Todo(Do.LAB, two("Test it: ${tr(x.what)}", "Testează: ${tr(x.what)}"), two("Two weeks or more, and you know if it does something for you.", "Două săptămâni sau mai mult și afli dacă are vreun efect la tine."), x) } }
    if (open && data.trialOn(today)?.metric == t.key) return Todo(Do.LAB_OPEN, two("Open your experiment", "Deschide experimentul"), two("It's running right now.", "E în curs chiar acum."))
    if (!t.v[e.ti].ok) return log()
    w.ladder.firstOrNull { it.suggestion != null && it.g.key == goalKey(s) }?.let { return Todo(Do.GOAL, two("Raise the goal", "Ridică ținta"), two("You met it on ${Fmt.pct(it.met)} of the last 30 days.", "Ai atins-o în ${Fmt.pct(it.met)} din ultimele 30 de zile.")) }
    return if (p.drivers.isNotEmpty() || p.driven.isNotEmpty() || p.together.isNotEmpty()) Todo(Do.LINKS, two("See it on the map", "Vezi pe hartă"), "") else null }
private fun goalKey(s: S?) = when (s) { S.STEPS -> G.STEPS; S.EXER -> G.EXER; S.WATER -> G.WATER; S.FOCUS -> G.FOCUS; else -> null }

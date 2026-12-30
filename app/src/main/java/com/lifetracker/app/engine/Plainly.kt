package com.lifetracker.app.engine

import kotlin.math.*

/** What the last days say, in words anybody would use: [fact] is what happened next to the goal, [next] the one thing that would change it, or empty. [way]: 1 good, -1 could be better, 0 just so. */
class Finding(val fact: String, val next: String, val way: Int, val cat: Cat?, /** How far from the goal, for the order. */ val size: Double = 0.0)

/**
 * The conclusions of Lite and Pico. No statistics and no guesses: averages of days that were logged, next to the goals somebody set, and how large the
 * step to them is. Fewer than three days say nothing. Food and weight are never judged, only shown.
 */
class Plainly(private val sn: Snap, val days: Int = 7) { private val e = sn.e; private val a = sn.data; private val calm = Calm(sn, days); private val to = e.li; private val from = max(0, to - days + 1)
    val enough get() = calm.logged >= 3
    val means get() = calm.means
    private fun goal(k: String) = a.goal(k, sn.today)?.takeIf { it > 0 }
    private fun mean(s: S) = calm.means.firstOrNull { it.s == s }?.takeIf { it.days >= 3 }

    /** 78 is a good day. Null while nothing is logged. */
    val dayScore: Double? = e[S.LIFE][e.li].takeIf { it.ok }
    val dayIsToday = e.li == e.ti && e.logged[e.ti]
    val dayWord: String? = dayScore?.let { WORDS[Level.score(it, e.target(null))] + " day" }
    /** The best and the weakest part of that day, when they are really apart. */
    val dayWhy: String? = a.cats.map { it to e[S.of(it)][e.li] }.filter { it.second.ok }.let { l -> if (l.size < 2) null else { val hi = l.maxBy { it.second }; val lo = l.minBy { it.second }; if (hi.second - lo.second < 15) "All parts were about equal." else "Best: ${tr(hi.first.label)}. Weakest: ${tr(lo.first.label)}." } }

    val weekScore: Double? = calm.score?.takeIf { enough }?.now
    private val span = if (days == 7) "week" else "time"
    val weekWord: String? = weekScore?.let { WORDS[Level.score(it, e.target(null))] + if (days == 7) " week" else " $days days" }
    /** Next to the same number of days before. */
    val weekThan: String? = calm.score?.takeIf { enough }?.let { x -> val c = x.now - x.before; val old = if (days == 7) "the week before" else "the $days days before"; if (!c.ok) null else if (abs(c) < 1.5) "About the same as $old." else if (c > 0) "${Fmt.n0(c)} points better than $old." else "${Fmt.n0(-c)} points lower than $old." }

    /** What each number should be, for the list of averages. Empty without a goal. */
    fun aim(s: S): String = when (s) { S.SLEEP -> goal(G.SLEEP_MIN)?.let { "goal ${Fmt.dur(it)}" }; S.STEPS -> goal(G.STEPS)?.let { "goal ${Fmt.n0(it)}" }; S.EXER -> goal(G.EXER)?.let { "goal ${Fmt.dur(it)}" }; S.WATER -> goal(G.WATER)?.let { "goal ${Fmt.n0(it)} ml" }; S.STUDY -> study?.let { "goal ${Fmt.dur(it)}" }
        S.PHONE -> goal(G.PHONE)?.let { "limit ${Fmt.dur(it)}" }; S.PC -> goal(G.PC)?.let { "limit ${Fmt.dur(it)}" }; S.PROD -> goal(G.PROD)?.let { "goal ${Fmt.trim(it)}" }; S.MOOD -> goal(G.MOOD)?.let { "goal ${Fmt.trim(it)}" }; S.SOCIAL -> goal(G.SOCIAL)?.let { "goal ${Fmt.trim(it)}" }; S.KCAL -> goal(G.KCAL)?.let { "goal ${Fmt.n0(it)} kcal" }; S.PROTEIN -> goal(G.PROTEIN)?.let { "goal ${Fmt.n0(it)} g" }; else -> null } ?: ""
    private val study: Double? = listOfNotNull(goal(G.SCHOOL), goal(G.OUTSIDE)).takeIf { it.isNotEmpty() }?.sum()

    /** Up to the next five minutes, because nobody plans 37. */
    private fun five(h: Double) = Fmt.dur(ceil(h * 12 - 1e-6) / 12)
    private fun MutableList<Finding>.toward(s: S, g: Double?, near: Double, fact: (String) -> String, met: String, missed: (String) -> String, next: (Double) -> String, say: (Double) -> String, weight: Double = 1.0) { val m = mean(s) ?: return; g ?: return; val gap = g - m.now
        if (gap <= near) add(Finding("${fact(say(m.now))} $met", "", 1, s.cat, min(1.0, m.now / g))) else add(Finding("${fact(say(m.now))} ${missed(say(g))}", next(gap), -1, s.cat, gap / g * weight)) }

    /** Everything worth saying: first what could be better, the largest step first, then what goes well. */
    val all: List<Finding> by lazy { if (!enough) emptyList() else buildList {
        if (Cat.HEALTH in e.cats) {
            toward(S.SLEEP, goal(G.SLEEP_MIN), 10 / 60.0, { "You slept $it a night." }, "That's enough for your goal.", { "Your goal is $it." }, { if (it <= 1.5) "Going to bed ${five(it)} earlier would do it." else "Start with half an hour more." }, Fmt::dur, 2.0)
            toward(S.STEPS, goal(G.STEPS), (goal(G.STEPS) ?: 0.0) * .05, { "You walked $it steps a day." }, "You're reaching your goal.", { "Your goal is $it." }, { val m = (ceil(it / 500) * 5).toInt(); if (m <= 40) "About $m more minutes of walking a day would do it." else "Start with 15 more minutes of walking a day." }, Fmt::n0)
            toward(S.EXER, goal(G.EXER), 5 / 60.0, { "You exercised $it a day." }, "You're reaching your goal.", { "Your goal is $it." }, { "Ten minutes more a day is a good start." }, Fmt::dur, .7) }
        if (Cat.NUTR in e.cats) toward(S.WATER, goal(G.WATER), a.cup * .5, { "You drank $it ml of water a day." }, "You're reaching your goal.", { "Your goal is $it ml." }, { val n = ceil(it / a.cup - .25).toInt().coerceAtLeast(1); if (n == 1) "One more glass a day would do it." else if (n <= 4) "$n more glasses a day would do it." else "Start with two more glasses a day." }, Fmt::n0)
        if (Cat.PROD in e.cats) { toward(S.STUDY, study, 5 / 60.0, { "You studied $it a day." }, "You're reaching your goal.", { "Your goal is $it." }, { if (it <= 1) "${five(it)} more a day would do it." else "Start with 20 more minutes a day." }, Fmt::dur)
            toward(S.PROD, goal(G.PROD), .1, { "You rated your productivity $it of 10." }, "You're reaching your goal.", { "Your goal is $it." }, { "Pick one thing for tomorrow and do it first." }, Fmt::trim, .8) }
        if (Cat.SCREEN in e.cats) mean(S.PHONE)?.let { m -> goal(G.PHONE)?.let { g -> if (m.now <= g + 5 / 60.0) add(Finding("You were on your phone for ${Fmt.dur(m.now)} a day. That's within your limit.", "", 1, Cat.SCREEN, .9)) else add(Finding("You were on your phone for ${Fmt.dur(m.now)} a day. Your limit is ${Fmt.dur(g)}.", if (m.now - g <= 1.5) "Putting it away ${five(m.now - g)} earlier in the evening would do it." else "Start with one evening a week without it.", -1, Cat.SCREEN, min(1.0, (m.now - g) / g))) } }
        if (Cat.MOOD in e.cats) mean(S.MOOD)?.let { m -> val c = m.now - m.before; add(Finding("Your mood was ${Fmt.n1(m.now)} of 10." + if (!c.ok || abs(c) < .3) "" else if (c > 0) " Better than before." else " Lower than before.", if (c.ok && c < -.8) "Go easy on yourself, and tell someone how you are." else "", if (c.ok && c >= .3) 1 else 0, Cat.MOOD, .3)) }
        if (Cat.HABITS in e.cats) { val l = a.habitSlots(sn.today).mapNotNull { h -> val r = (from..to).filter { e.logged[it] && a.habitName(h, e.date(it)).isNotBlank() }; if (r.size < 3) null else Triple(a.habitName(h, sn.today), r.count { e.habitDone[h][it] }, r.size) }
            l.minByOrNull { it.second.toDouble() / it.third }?.takeIf { it.second * 2 <= it.third }?.let { (n, k, of) -> add(Finding("\u201C$n\u201D: done on $k of $of days.", "Make it smaller, or do it right after something you do every day.", -1, Cat.HABITS, (1 - k.toDouble() / of) * .8)) }
            l.maxByOrNull { it.second.toDouble() / it.third }?.takeIf { it.second * 5 >= it.third * 4 }?.let { (n, k, of) -> add(Finding("\u201C$n\u201D: done on $k of $of days.", "", 1, Cat.HABITS, .95)) } }
        if (Cat.FIN in e.cats) money()?.let(::add) }.let { l -> l.filter { it.way < 0 }.sortedByDescending { it.size } + l.filter { it.way == 0 } + l.filter { it.way > 0 }.sortedByDescending { it.size } } }
    private fun money(): Finding? { val d1 = sn.today; val x = a.txs.filter { it.type == "Expense" }; val sum = { lo: Int, hi: Int -> x.filter { it.date in lo..hi }.sumOf { it.amount } }; val now = sum(d1 - days + 1, d1); val old = sum(d1 - 2 * days + 1, d1 - days); val known = d1 - 2 * days + 1 >= a.start && old > 0; if (now <= 0 && !known) return null; val c = now - old; val was = if (days == 7) "the week before" else "the $days days before"
        val m = sn.money; val safe = if (m.known) m.safeToSpend else NA; val small = max(1.0, old * .05)
        return Finding("You spent ${Fmt.n0(now)} lei" + (if (!known) "." else if (abs(c) <= small) ", about as much as $was." else if (c < 0) ", ${Fmt.n0(-c)} lei less than $was." else ", ${Fmt.n0(c)} lei more than $was."), if (!safe.ok) "" else if (safe >= 1) "You can spend about ${Fmt.n0(safe)} lei a day until the month ends." else "This month's money is used up. Try a few days without buying anything.", if (safe.ok && safe < 1) -1 else if (known && c < -small) 1 else 0, Cat.FIN, if (safe.ok && safe < 1) .9 else .4) }

    /** The one thing that would change most. */ val first: Finding? get() = all.firstOrNull { it.way < 0 && it.next.isNotEmpty() }
    /** About one part of life only. */ fun of(c: Cat) = all.filter { it.cat == c }
    /** What goes best. */ val best: Finding? get() = all.firstOrNull { it.way > 0 }
    companion object { /** By level, from red to blue. */ private val WORDS = listOf("A", "A hard", "A hard", "A mixed", "A decent", "A good", "A great"); fun word(v: Double, target: Double) = WORDS[Level.score(v, target)] }
}

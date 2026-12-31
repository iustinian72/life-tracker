package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The first month. Links need thirty days and more, so until then something small and true has to come every few days:
 * a memory of the best day so far, a letter about the week, one more part of life when there is room for it, and an
 * experiment of two weeks that ends with a real answer.
 *
 * None of this ever claims a cause. A memory is called a memory.
 */

// ---------- the best day so far ----------

/** The best day of the first weeks and what else was in it. [facts]: one or two things that were different from the other days. */
class Glimpse(val day: Int, val head: String, val facts: List<String>)

private class Trait(val s: S, /** The least it has to differ to be worth a word. */ val least: Double, val say: (Double) -> String)
private val TRAITS = listOf(
    Trait(S.SLEEP, .5) { "You slept ${Fmt.dur(it)}" }, Trait(S.STEPS, 1500.0) { "You walked ${Fmt.n0(it)} steps" },
    Trait(S.SOCIAL, 1.5) { "You were around people: ${Fmt.n0(it)} out of 10" }, Trait(S.STUDY, .75) { "You studied for ${Fmt.dur(it)}" },
    Trait(S.SCREEN, -.75) { "Only ${Fmt.dur(it)} of screen" }, Trait(S.WATER, 500.0) { "You drank ${Fmt.trim(it / 1000)} l of water" },
    Trait(S.EXER, .4) { "You trained for ${Fmt.dur(it)}" }, Trait(S.FOCUS, 15.0) { "You were ${Fmt.n0(it)}% focused" },
)

/** What was different on [best] compared with [rest]: the two strongest things, in words. */
private fun unusual(sn: Snap, best: Int, rest: List<Int>): List<String> { val e = sn.e
    return TRAITS.filter { it.s.cat == null || it.s.cat in e.cats }.mapNotNull { t -> val v = e[t.s][best]; val o = rest.map { e[t.s][it] }.filter { it.ok }; if (!v.ok || o.size < 2) return@mapNotNull null
        val d = v - o.average(); if (if (t.least > 0) d < t.least else d > t.least) null else abs(d / t.least) to t.say(v) }.sortedByDescending { it.first }.take(2).map { it.second } }

/** The day of a month with the highest Life Score. [month]: its first day. [facts]: what set it apart from the rest of that month. */
class BestDay(val month: Int, val day: Int, val score: Double, val facts: List<String>)
/** The best day of each month, the newest month first. A month needs five scored days, so that "best" means something. */
fun bestDays(sn: Snap, most: Int = 12): List<BestDay> { val e = sn.e; return e.used(e[S.LIFE]).filter { e.logged[it] }.groupBy { e.date(it).date().withDayOfMonth(1).ep() }.filter { it.value.size >= 5 }.toSortedMap(compareByDescending { it }).entries.take(most).map { (m, l) -> val b = l.maxWith(compareBy({ e[S.LIFE][it] }, { it })); BestDay(m, e.date(b), e[S.LIFE][b], unusual(sn, b, l - b)) } }

/** From the third logged day until the first link shows up. Null when no day stands out. */
fun glimpse(sn: Snap): Glimpse? {
    val e = sn.e; if (e.daysLogged < 3 || sn.ins.topLaws.isNotEmpty()) return null
    val y = if (e.used(e[S.MOOD]).size >= 3) S.MOOD else S.LIFE; val days = e.used(e[y]).filter { e.logged[it] }.takeLast(45); if (days.size < 3) return null
    val best = days.maxWith(compareBy({ e[y][it] }, { it })); val rest = days.filter { it != best }; if (e[y][best] - rest.map { e[y][it] }.average() < (if (y == S.MOOD) .75 else 4.0)) return null
    val facts = unusual(sn, best, rest)
    if (facts.isEmpty()) return null
    return Glimpse(e.date(best), if (y == S.MOOD) "Mood ${Fmt.trim(e[y][best])}, your best day so far" else "Life Score ${Fmt.n0(e[y][best])}, your best day so far", facts)
}

// ---------- the week as a letter ----------

/** Half a page about seven days. [ask]: the one question at the end. [good], [bad]: the stats it is about. */
class WeekLetter(val from: Int, val hello: String, val lines: List<String>, val ask: String, val good: S?, val bad: S?)

private val TOLD = listOf(S.MOOD, S.SLEEP, S.STEPS, S.STUDY, S.FOCUS, S.PROD, S.SCREEN, S.WATER, S.EXER, S.SOCIAL)
private val ASKS = mapOf(
    S.SLEEP to "What kept you up?", S.MOOD to "Was there one thing that weighed on you?", S.STEPS to "Is there one way you could walk instead of ride?", S.STUDY to "What was in the way when you wanted to study?",
    S.FOCUS to "Where was your phone while you worked?", S.PROD to "What would you leave out if you could do the week again?", S.SCREEN to "Which app took the most and gave the least?", S.WATER to "Would a full bottle on your desk help?",
    S.EXER to "Which day next week has half an hour for you?", S.SOCIAL to "Who haven't you talked to for too long?",
)

/** The letter about the seven days from [from] on, or null when fewer than three of them were logged. */
fun weekLetter(sn: Snap, from: Int): WeekLetter? {
    val e = sn.e; val i0 = from - e.first; fun ix(a: Int) = (a until a + 7).filter { it in 0..e.ti && e.logged[it] }
    val now = ix(i0); val was = ix(i0 - 7); if (now.size < 3) return null
    fun avg(s: S, l: List<Int>) = l.map { e[s][it] }.filter { it.ok }.let { if (it.size < 3) NA else it.average() }
    class Move(val s: S, val v: Double, val d: Double, val w: Double)
    val moves = TOLD.filter { it.cat == null || it.cat in e.cats }.mapNotNull { s -> val v = avg(s, now); val b = avg(s, was); val all = e.used(e[s]).map { e[s][it] }; if (!v.ok || !b.ok || all.size < 7) return@mapNotNull null
        val sd = sd(all); if (!sd.ok || sd <= 0) null else Move(s, v, v - b, (v - b) * (if (s == S.SLEEP) 1 else s.dir) / sd) }
    fun by(m: Move) = if (m.s.f == "h") Fmt.dur(abs(m.d)) else if (m.s == S.STEPS || m.s == S.WATER) Fmt.n0(abs(m.d)) + (if (m.s == S.WATER) " ml" else "") else Fmt.n1(abs(m.d))
    fun told(m: Move) = if (m.d > 0) "${by(m)} more than the week before." else "${by(m)} less than the week before."
    val up = moves.filter { it.w >= .35 }.maxByOrNull { it.w }; val down = moves.filter { it.w <= -.35 }.minByOrNull { it.w }; val l = ArrayList<String>()
    l += if (now.size == 7) "You wrote down all seven days." else "You wrote down ${now.size} of 7 days."
    val best = now.filter { e[S.LIFE][it].ok }.maxByOrNull { e[S.LIFE][it] }; if (best != null) l += "${Fmt.WDL[e.wd[best] - 1]} was the best of them, with a Life Score of ${Fmt.n0(e[S.LIFE][best])}."
    if (up != null) l += "What went well: ${up.s.label.lowercase()}. ${Fmt.stat(up.s, up.v)} on average, ${told(up)}"
    if (down != null) l += "What slipped: ${down.s.label.lowercase()}. ${Fmt.stat(down.s, down.v)} on average, ${told(down)}"
    if (up == null && down == null) l += if (was.size < 3) "There is no week before it to compare with yet. Next time there will be." else "It was much like the week before. Steady is worth something too."
    if (Cat.HABITS in e.cats) { var done = 0; for (i in now) for (h in 0 until HABIT_SLOTS) if (e.habitDone[h][i] && e.habitNames[h][i].isNotBlank()) done++; if (done > 0) l += if (done == 1) "You ticked one habit." else "You ticked $done habits." }
    val kept = (from until from + 7).count { sn.data.days[it]?.planDone == true }; if (kept > 0) l += if (kept == 1) "Your one thing worked out once." else "Your one thing worked out $kept times."
    val ask = down?.let { ASKS[it.s] } ?: if (now.size < 5) "What got in the way of the other evenings?" else "What do you want to keep from this week?"
    return WeekLetter(from, called("Your week, in a few words", sn.data.name), l, ask, up?.s, down?.s)
}

// ---------- one more part of life ----------

/** The order in which parts of life are offered to somebody who started with two. */
val OFFERS = listOf(Cat.MOOD, Cat.HEALTH, Cat.HABITS, Cat.FIN, Cat.PROD, Cat.SCREEN, Cat.NUTR)
/** What each of them adds, in one line. */
val OFFER_LINE = mapOf(Cat.MOOD to "One tap a day, and most of what the app finds is about it.", Cat.HEALTH to "Sleep and steps. Your phone may already know them.", Cat.HABITS to "Two or three things you want to do every day.", Cat.FIN to "What you can still spend today, after bills and savings.",
    Cat.PROD to "Hours of study and how focused they were.", Cat.SCREEN to "Android counts it by itself.", Cat.NUTR to "Water in one tap. Food only if you want to.")
/** The next part to offer, or null when it is too early. [no]: refused ones. [last]: logged days when one was offered the last time. */
fun offer(a: AppData, logged: Int, no: Set<String>, last: Int): Cat? = if (logged < 4 || logged - last < 4) null else OFFERS.firstOrNull { it !in a.cats && it.name !in no }

// ---------- the first flight ----------
/** Logged days before a Moonshot is offered. By then the days show which mission fits. */ const val FIRST_FLIGHT = 30
/** The missions Lite can fly. */ val SHORT_FLIGHTS = listOf("sleep", "body", "screen")
/** The mission to begin with, for somebody who never flew: the one with the most to gain in their own days, and none that comes with a warning. Null before day thirty. */
fun firstFlight(sn: Snap, short: Boolean): Tip? = if (sn.e.daysLogged < FIRST_FLIGHT || sn.data.conquests().isNotEmpty()) null else missionsFor(sn, null, Goal.ORBIT, false).firstOrNull { if (short) it.plan.id in SHORT_FLIGHTS else it.plan.care.isEmpty() }

// ---------- a first experiment ----------

/** Fourteen days, a new draw every two. Enough for something that changes a lot at once. */
const val FIRST_PAIRS = 7
/** Ideas that usually change their number a lot, so two weeks have a fair chance. */
val FIRST_IDEAS = listOf(
    TrialIdea("Phone outside the bedroom", S.SLEEP, true), TrialIdea("Grey screen all day", S.PHONE), TrialIdea("Phone in another room while studying", S.FOCUS, false),
    TrialIdea("A 20-minute walk", S.MOOD, false), TrialIdea("A walk after dinner", S.STEPS), TrialIdea("Message a friend first", S.SOCIAL),
)
/** What fits the parts of life that are switched on. */
fun firstIdeas(a: AppData): List<TrialIdea> = FIRST_IDEAS.filter { it.metric.cat in a.cats && a.shows(it.metric) }
/** The result in one plain sentence, and a second one that keeps it honest. */
fun plainAnswer(r: LabReport, what: String, stat: S): Pair<String, String> { val v = Fmt.stat(stat, abs(r.diff)).trim()
    return if (r.real) (if (r.diff > 0) "${stat.label}: $v more on the days with it." else "${stat.label}: $v less on the days with it.") to (if (r.better > 0) "Chance alone rarely does that. It looks like this one is worth keeping." else if (r.better < 0) "Chance alone rarely does that. You may be better off without it." else "Chance alone rarely does that.")
    else "No clear difference in ${stat.label.lowercase()}." to "Two weeks only show large effects, so a small one may still be there. You can leave it, or give it four weeks." }

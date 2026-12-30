package com.lifetracker.app.engine

import kotlin.math.*

/*
 * One next stop a day: a single thing to do, with the reason from this person's own days. It is taken from the links that held up
 * against luck, never from a wish, and it only ever points in a direction that is good for you: more sleep, never less.
 */

/** [text]: what to do. [why]: what happened on such days before. [done]: today already has it. */
class NextStep(val stat: S, val target: Double, val text: String, val why: String, val days: Int, val gain: Double, val done: Boolean)

/** What advice may ask for: the direction that is good for people, and the limits it never crosses. */
private class Lever(val s: S, val up: Boolean, val step: Double, val low: Double, val top: Double, val say: (Double) -> String)
private val LEVERS = listOf(
    Lever(S.BED, false, 1 / 6.0, 21.0, 24.5, { "Lights out by ${Fmt.clock(it)}" }), Lever(S.SLEEP, true, .25, 7.0, 9.5, { "Sleep at least ${Fmt.dur(it)}" }), Lever(S.STEPS, true, 500.0, 3000.0, 15000.0, { "Walk ${Fmt.n0(it)} steps" }), Lever(S.EXER, true, .25, .25, 1.5, { "Move for ${Fmt.dur(it)}" }),
    Lever(S.WATER, true, 250.0, 1000.0, 3500.0, { "Drink ${Fmt.trim(it / 1000)} l of water" }), Lever(S.STUDY, true, .25, .5, 6.0, { "Study for ${Fmt.dur(it)}" }), Lever(S.SCREEN, false, .25, 1.0, 12.0, { "Stay under ${Fmt.dur(it)} of screen" }), Lever(S.SOCIAL, true, 1.0, 5.0, 9.0, { "Spend time with someone you like" }), Lever(S.HABITC, true, 5.0, 40.0, 95.0, { "Tick one habit more than yesterday" }))
private val GOOD_FOR = listOf(S.MOOD, S.PROD, S.LIFE, S.FOCUS)
private fun gained(y: S, v: Double) = when (y) { S.LIFE -> "your Life Score was ${Fmt.n0(v)} points higher"; S.MOOD -> "your mood was ${Fmt.n1(v)} higher"; S.PROD -> "your productivity was ${Fmt.n1(v)} higher"; else -> "your focus was ${Fmt.n0(v)}% higher" }

/** All advice that can be given, the most useful first. */
fun nextSteps(sn: Snap): List<NextStep> { val e = sn.e; val out = ArrayList<Pair<Double, NextStep>>(); if (e.daysLogged < 21) return emptyList()
    for ((l, lag) in sn.ins.sameDay.map { it to 0 } + sn.ins.nextDay.map { it to 1 }) { if (l.about.size != 2 || l.good == 0) continue; val (a, b) = l.about; val pairs = listOf(a to b, b to a).filter { lag == 0 || it == a to b }
        for ((x, y) in pairs) { val v = LEVERS.firstOrNull { it.s == x } ?: continue; if (y !in GOOD_FOR || x.cat != null && x.cat !in e.cats || y.cat != null && y.cat !in e.cats) continue
            // which way the link points, read from the days themselves
            val xs = if (x == S.BED) DoubleArray(e.n) { e[x][it].let { v -> if (v.ok && v < 12) v + 24 else v } } else e[x]; val ys = e[y]; val from = max(0, e.ti - 179); val near = (max(0, e.ti - 59)..e.ti).map { xs[it] }.filter { it.ok }; if (near.size < 14) continue
            val t = ((pctl(near, if (v.up) .6 else .4) / v.step).let { if (v.up) ceil(it - 1e-9) else floor(it + 1e-9) } * v.step).coerceIn(v.low, v.top); fun met(q: Double) = if (v.up) q >= t - 1e-9 else q <= t + 1e-9
            val hi = ArrayList<Double>(); val lo = ArrayList<Double>(); for (i in from..e.ti - max(lag, 1)) if (e.use[i] && xs[i].ok && ys[i + lag].ok) (if (met(xs[i])) hi else lo) += ys[i + lag]; if (hi.size < 8 || lo.size < 8) continue
            val gain = hi.average() - lo.average(); val s = sd(hi + lo); if (!gain.ok || !s.ok || s <= 0 || gain / s < .2) continue
            val open = (max(0, e.ti - 13)..e.ti - 1).map { xs[it] }.filter { it.ok }; val room = if (open.isEmpty()) .5 else open.count { !met(it) }.toDouble() / open.size; if (room < .15) continue // it already runs by itself
            val night = x == S.BED || x == S.SLEEP; val why = (if (night) "After such nights " else if (lag == 1) "The day after, " else "On such days ") + gained(y, gain) + ", over ${hi.size} days."
            out += gain / s * (.4 + room) to NextStep(x, t, v.say(t), why, hi.size, gain, !night && xs[e.ti].ok && v.up && met(xs[e.ti])) } }
    return out.sortedByDescending { it.first }.map { it.second }.distinctBy { if (it.stat == S.SLEEP) S.BED else it.stat } }
/** Today's one. It changes from day to day among the best three, so it doesn't wear off. */
fun nextStep(sn: Snap): NextStep? = nextSteps(sn).take(3).let { l -> if (l.isEmpty()) null else l[Math.floorMod(sn.today, l.size)] }

// ---------- who you were this month ----------
/** A name for the last thirty days, chosen by the days. [proof]: the number behind it. */
class MonthName(val id: String, val name: String, val text: String, val proof: String, val icon: String, val cat: Cat?, val weight: Double)
/** The best fitting name for the month that ends on [day], or null with fewer than ten logged days in it. */
fun character(sn: Snap, day: Int = sn.today, /** How many months before it are looked at, so no two in a row are the same. */ back: Int = 12): MonthName? { val l = named(sn, day); if (l.size < 2) return l.firstOrNull(); val was = if (back == 0) null else character(sn, day.date().withDayOfMonth(1).minusDays(1).ep(), back - 1)?.id; return l.firstOrNull { it.id != was } ?: l[0] }
/** Everything that fits those days, the best first. Never empty with ten logged days. */
private fun named(sn: Snap, day: Int): List<MonthName> { val e = sn.e; val to = min(day - e.first, e.n - 1); val ix = (max(0, to - 29)..to).filter { it >= 0 && e.use[it] && e.logged[it] }; if (ix.size < 10) return emptyList()
    fun m(s: S): Double = ix.map { e[s][it] }.filter { it.ok }.let { if (it.size < 8) NA else it.average() }
        val l = ArrayList<MonthName>(); fun on(c: Cat) = c in e.cats
    /** How far [v] is beyond [bar], in [unit]s. */ fun add(id: String, name: String, text: String, v: Double, bar: Double, unit: Double, icon: String, cat: Cat?, proof: String) { if (v.ok && (cat == null || on(cat))) { val w = (v - bar) / unit; if (w >= 0) l += MonthName(id, name, text, proof, icon, cat, w) } }
    val wake = m(S.WAKE); val bed = m(S.BED).let { if (it.ok && it < 12) it + 24 else it }; add("lark", "The Early Bird", "The day belonged to you before anyone else was up.", -wake, -6.75, .5, "sun", Cat.HEALTH, "Up at ${Fmt.clock(wake)} on average"); add("owl", "The Night Owl", "Your best ideas don't come before midnight.", bed, 24.25, .5, "night", Cat.HEALTH, "In bed at ${Fmt.clock(bed)} on average")
    val sl = m(S.SLEEP); add("bear", "The Bear", "Well rested, and hard to upset.", sl, 8.25, .35, "calm", Cat.HEALTH, "${Fmt.dur(sl)} of sleep a night"); val st = m(S.STEPS); add("wander", "The Wanderer", "You went the long way round, on foot.", st, 11000.0, 1500.0, "hike", Cat.HEALTH, "${Fmt.n0(st)} steps a day")
    val gym = ix.count { (e[S.EXER][it].orNull() ?: 0.0) >= .25 } * 7.0 / ix.size; add("athlete", "The Athlete", "Rest days were the exception.", gym, 3.5, .8, "lift", Cat.HEALTH, "${Fmt.n1(gym)} workouts a week"); val sc = m(S.SCREEN); add("monk", "The Monk", "The feed forgot what you look like.", if (sc.ok) -sc else NA, -2.0, .4, "calm", Cat.SCREEN, "${Fmt.dur(sc)} of screen a day")
    val sy = m(S.STUDY); add("scholar", "The Scholar", "The desk knows you by name.", sy, 4.0, .7, "school", Cat.PROD, "${Fmt.dur(sy)} of study a day"); val pr = m(S.PROD); add("engine", "The Engine", "What was on the list got done.", pr, 7.8, .5, "bolt", Cat.PROD, "Productivity ${Fmt.n1(pr)} of 10")
    val so = m(S.SOCIAL); add("host", "The Host", "Where you were, others were too.", so, 7.5, .5, "party", Cat.MOOD, "Sociability ${Fmt.n1(so)} of 10"); val mo = m(S.MOOD); add("sunshine", "The Sunshine", "People noticed. You did too.", mo, 7.9, .4, "smile", Cat.MOOD, "Mood ${Fmt.n1(mo)} of 10")
    val nu = m(S.NUTR); add("chef", "The Chef", "You ate like somebody who has to live in there.", nu, 88.0, 4.0, "food", Cat.NUTR, "Nutrition ${Fmt.n0(nu)} of 100"); val ha = m(S.HABITC); add("clock", "The Clockwork", "Same things, same days, no drama.", ha, 88.0, 5.0, "target", Cat.HABITS, "Habits ${Fmt.n0(ha)} of 100"); val fi = m(S.FIN); add("merchant", "The Merchant", "Money left your hands only when you told it to.", fi, 90.0, 4.0, "money", Cat.FIN, "Finances ${Fmt.n0(fi)} of 100")
    val days = ix.map { e[S.LIFE][it] }.filter { it.ok }; val sp = if (days.size >= 15) sd(days) else NA; add("rock", "The Rock", "One day like the other, and all of them solid.", if (sp.ok && days.average() >= 70) -sp else NA, -5.0, 1.0, "mountain", null, "Your days differ by only ${Fmt.n1(sp)} points")
    val before = (max(0, to - 59)..to - 30).filter { it >= 0 && e.logged[it] && e[S.LIFE][it].ok }.map { e[S.LIFE][it] }; val rise = if (before.size >= 10 && days.size >= 10) days.average() - before.average() else NA; add("phoenix", "The Phoenix", "The month before was one thing. This one was the answer.", rise, 6.0, 2.5, "fire", null, "${Fmt.n0(rise)} points up on the month before"); val back = comebacks(e).gaps.size; val gone = (max(0, to - 29)..to).count { it > 0 && e.logged[it] && !e.logged[it - 1] && !e.paused[it - 1] }; add("boomerang", "The Boomerang", "You left. You came back. That counts more than never leaving.", if (back > 0) gone.toDouble() else NA, 2.0, 1.0, "infinity", null, "$gone comebacks in a month")
    return l.sortedByDescending { it.weight }.ifEmpty { listOf(MonthName("explorer", "The Explorer", "No single thing ran the show. You tried a bit of everything.", "${ix.size} days logged", "compass", null, 0.0)) } }
/** The names of past months, the newest first: the last day of each and who you were. */
fun characters(sn: Snap, most: Int = 12): List<Pair<Int, MonthName>> { val out = ArrayList<Pair<Int, MonthName>>(); var d = sn.today.date().withDayOfMonth(1).minusDays(1).ep(); while (out.size < most && d >= sn.e.first + 9) { character(sn, d)?.let { out += d to it }; d = d.date().withDayOfMonth(1).minusDays(1).ep() }; return out }

package com.lifetracker.app.engine

import kotlin.math.*

/** What a finished day is celebrated with. Everything in it is counted from the day itself. */
class Finish(val day: Int, /** Life Score, or [NA]. */ val score: Double, /** The categories with a score, in your order. */ val cats: List<Pair<Cat, Double>>, val streak: Int, val filled: Int, val all: Int, /** Points for this day, and where they bring you. */ val gain: Int, val points: Points, /** This day lifted you to a new level. */ val levelUp: Boolean, /** What is special about it, the best first. Never something bad. */ val notes: List<String>) { val whole get() = all > 0 && filled >= all }
fun finish(sn: Snap, day: Int, filled: Int, all: Int): Finish { val e = sn.e; val i = day - e.first; val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; val p = points(sn); val logged = i in 0 until e.n && e.logged[i]; val fire = if (i in 0 until e.n) e[Streak.LOG][i] else 0
    val gain = if (!logged) 0 else sn.levels.plain[i] + sn.levels.extra[i] + sn.levels.quested(i)
    val notes = ArrayList<String>(); val old = (0 until max(0, min(i, e.n))).filter { e.logged[it] && e[S.LIFE][it].ok }; if (v.ok && old.size >= 6) { val better = old.count { e[S.LIFE][it] >= v }; val wd = Fmt.wd(day); val same = old.filter { e.wd[it] == wd }; val near = old.filter { it >= i - 30 }
        if (better == 0) notes += "Your best day so far" else if (better in 1..2 && old.size >= 20) notes += if (better == 1) "Your second best day so far" else "Your third best day so far" else if (near.size >= 12 && near.none { e[S.LIFE][it] >= v }) notes += "The best day in a month" else if (same.size >= 3 && same.none { e[S.LIFE][it] >= v }) notes += "Your best ${Fmt.WDL[wd - 1]} so far"
        if (i > 0 && e.logged[i - 1] && e[S.LIFE][i - 1].ok && v - e[S.LIFE][i - 1] >= 8) notes += "${Fmt.n0(v - e[S.LIFE][i - 1])} points up from the day before" }
    if (logged && i == e.ti) comebacks(e).now.let { n -> if (n > 0) notes.add(0, if (n == 1) "Back after one day" else "Back after $n days") }
    if (logged && e.daysLogged == 1) notes += "Day one. It starts here" else if (fire >= 3 && fire == e.streakBest(Streak.LOG)) notes += "Your longest streak ever" else nextStep(fire).let { n -> if (fire > 0 && n - fire in 1..3) notes += "${n - fire} more ${if (n - fire == 1) "day" else "days"} to a streak of $n" }
    if (i in 0 until e.n) e.cats.filter { it != Cat.FIN }.mapNotNull { c -> val x = e[S.of(c)][i]; val b = old.count { e[S.of(c)][it] >= x }; if (x.ok && x >= 70 && old.count { e[S.of(c)][it].ok } >= 14 && b == 0) c else null }.take(1).forEach { notes += "Best day ever for ${it.label}" }
    if (logged && notes.isEmpty() && e.daysLogged % 10 == 0) notes += "${e.daysLogged} days logged"
    return Finish(day, v, if (i in 0 until e.n) e.cats.mapNotNull { c -> e[S.of(c)][i].takeIf { it.ok }?.let { c to it } } else emptyList(), fire, filled, all, gain, p, gain > 0 && p.into < gain && p.level > 1, notes.take(3)) }

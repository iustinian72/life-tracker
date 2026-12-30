package com.lifetracker.app.engine

import kotlin.math.*

/*
 * What is said at the end of a day of a flight. It never says "well done". It says something true that wasn't known a minute ago,
 * and what comes next. On hard days it is short and quiet.
 */
class Evening(val kind: Kind, val title: String, /** Kilometres of the day, and of the whole way so far. */ val from: Double, val to: Double, /** What was passed, or what the day was worth. */ val line: String, /** Flight hours of the day. */ val hours: Int,
    /** Tomorrow's goal. */ val next: String, /** What is about to open. */ val soon: String, val store: Int, val aloft: Int, /** A hull that was reached today. */ val hull: Tier?)

/** A distance as somebody would say it. */
fun way(v: Double): String = when { v >= 999_500 -> "${Fmt.n1(v / 1e6)} million km"; v >= 100 -> "${Fmt.n0(v)} km"; else -> "${Fmt.n1(v)} km" }

/** The end of today. [was]: the flight before the last tap, to know what is new. */
fun evening(sn: Snap, g: Campaign, was: Campaign? = null): Evening? { val leg = g.moves.lastOrNull { it.day == g.today } ?: return null; val k = g.kind(leg); if (k == Kind.OPEN || k == Kind.OFF) return null; val soft = g.c.plan.id in GENTLE || g.gentle; val (a, b) = g.stretch(g.today); val h = Hours(sn); val d = h.of(g.today); val goal = g.c.goal
    val gap = g.moves.dropLast(1).takeLastWhile { !it.held && !it.eased && it.what != "pause" && it.what != "rest" }.size
    val title = when (k) { Kind.BEYOND -> "Beyond. A ${d.sum}-hour day."; Kind.HELD -> if (b - a >= .05) "Held. ${way(b - a)} closer." else "Held."; Kind.ENOUGH -> "Enough for today."; Kind.COVERED -> "Covered."; else -> "A quiet day." }
    val i = g.goal?.let { g.by[it.id] }; val left = i?.let { it.len - it.n } ?: 0; val half = g.c.goal == Goal.MOON && a < goal.km / 2 && b >= goal.km / 2
    val line = when { k == Kind.QUIET -> "Nothing you own is gone. Tomorrow has a small version, too."; k == Kind.COVERED -> "A strong day from before carried this one."; k == Kind.ENOUGH -> "The engine rests, the ship keeps flying. That is how real flights work."
        k != Kind.QUIET && gap >= 3 -> "You came back after $gap days. That is the hardest day of a flight, and you've just done it."; half -> "From tonight, the Moon is closer than home."
        else -> passed(goal, a, b)?.text ?: if (k == Kind.BEYOND) (if (leg.store > (g.moves.getOrNull(g.moves.size - 2)?.store ?: 0)) "One day in reserve. It will carry a harder one." else "Everything this flight lives on was in place today.") else ahead(goal, b)?.let { "${way(it.km - b)} to the next thing worth looking at." } ?: "" }
    val done = g.moves.last().done.lastOrNull()?.let { q -> g.by[q] }?.takeIf { !it.skipped }
    val next = if (g.arrived) "You can land." else if (g.goal == null) "Tomorrow a new focus begins. You choose which." else g.nextText()?.let { it } ?: g.goal!!.text(g.c.grade)
    val soon = when { g.arrived -> ""; done != null && g.goal == null -> "\u201C${done.idea.title}\u201D is yours. ${g.open.size.let { if (it == 1) "One way is open." else "$it ways are open." }}"; left == 1 -> g.goal!!.let { q -> g.tree.filter { it.stand == Stand.LOCKED && (q.id in it.idea.all || q.id in it.idea.any) }.map { it.idea.title }.firstOrNull()?.let { "One more, and \u201C$it\u201D opens." } ?: "One more, and it's yours." }; i != null && !soft -> "$left more days for \u201C${g.goal!!.title}\u201D."; else -> "" }
    return Evening(k, title, a, b, line, d.sum, next, soon, g.store, g.aloft, h.hull.takeIf { t -> t.ordinal > 0 && h.reached(t.ordinal) == g.today }) }

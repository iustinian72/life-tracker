package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Moonshot, made easier to begin and nicer to look back on: a mission suggested from your own days after three questions, minutes
 * of focus that burn as fuel on a flight, and a sky in which every flight leaves something behind.
 */

/** A mission that fits, with the reason. [score]: how much there is to gain. */
class Tip(val plan: Course, val why: String, val goal: Goal, val grade: Grade, val days: Int, val fronts: List<Front>, val score: Double)
/** What to fly to. [fleet]: a part of life, or null for wherever there is most to gain. [goal]: how long. [bold]: aim for the hardest tier that is open instead of the first one. */
fun missionsFor(sn: Snap, fleet: Fleet?, goal: Goal, bold: Boolean): List<Tip> { val e = sn.e; val a = sn.data; val best = sn.mastery(); val busy = a.conquest()?.plot
    return (fleet?.missions ?: DRIVES).filter { it.id != "free" && it.id != busy }.mapNotNull { p -> val st = p.fronts.filter { s -> (s.cat == null || s.cat in e.cats) && a.shows(s) }; if (st.isEmpty()) return@mapNotNull null
        // how many of the last thirty days fell short, for the number that stands for this mission
        val short = st.mapNotNull { s -> val l = (max(0, e.ti - 29)..e.ti).filter { e[s][it].ok }; if (l.size < 7) null else { val lv = l.map { e.level(s, e[s][it], it) }.filter { it > 0 }; if (lv.size < 7) null else Triple(s, lv.count { it <= 3 }, lv.size) } }.maxByOrNull { it.second.toDouble() / it.third }
        val m = best[p.id] ?: emptyList(); val open = openGrade(m); val grade = if (bold) open else if (m.firstOrNull() == Fate.LANDED) open else Grade.ONE; val before = m.any { it == Fate.FAILED || it == Fate.SHORT }
        val fronts = st.take(4).mapNotNull { s -> Campaign.suggest(sn, s.name, grade)?.let { Front(s.name, it) } }.ifEmpty { st.take(3).mapNotNull { s -> START[s]?.let { Front(s.name, Campaign.raise(s, it, grade)) } } }; if (fronts.isEmpty()) return@mapNotNull null
        val need = short?.let { it.second.toDouble() / it.third } ?: .25; val why = if (short != null && short.second >= 3) "${short.first.label} fell short on ${short.second} of the last ${short.third} days" else if (before) "You nearly had this one. Now you know why it failed" else if (short != null) "Already good. Make it the way you live" else "A good first flight while your days fill up"
        Tip(p, why, goal, grade, goal.lens[if (goal == Goal.MOON) 1 else 0], fronts, need + (if (before) .15 else 0.0) - (if (m.firstOrNull() == Fate.LANDED && !bold) .1 else 0.0)) }.sortedByDescending { it.score } }
/** Targets to begin with, for somebody without any days yet. */
private val START = mapOf(S.SLEEP to 8.0, S.BED to 23.0, S.WAKE to 7.0, S.MOOD to 7.5, S.SOCIAL to 7.0, S.EXER to .75, S.STEPS to 9000.0, S.PROTEIN to 110.0, S.WATER to 2200.0, S.STUDY to 2.0, S.FOCUS to 80.0, S.PROD to 7.5, S.PHONE to 2.0, S.SCREEN to 4.0, S.RUN to 4.0, S.SPENT to 40.0, S.IMPULSE to 5.0)

// ---------- fuel ----------
/** Minutes of focus on each day of a flight. They are kept with it, one small text a day, and don't change the altitude: focus is its own reward. */
fun AppData.burns(id: String): Map<Int, Int> = prefs.filterKeys { it.startsWith("cqb:$id:") }.mapNotNull { (k, v) -> val d = k.substringAfterLast(':').toIntOrNull(); val m = v.toIntOrNull(); if (d == null || m == null || m <= 0) null else d to min(m, 1440) }.toMap()
/** Adds [min] minutes of focus to the flight that is on, if there is one. */
fun AppData.burn(day: Int, min: Int): AppData { val c = conquest() ?: return this; if (min <= 0 || day < c.start || day > c.last) return this; val k = "cqb:${c.id}:$day"; return copy(prefs = prefs + (k to "${min((prefs[k]?.toIntOrNull() ?: 0) + min, 1440)}")) }

// ---------- the sky ----------
/** One mission as a star. [x] and [y] from 0 to 1. [landed]: tiers landed on, 0 to 3. [ember]: it was tried and fell short, and nothing better came since. */
class Star(val plan: Course, val fleet: Int, val x: Float, val y: Float, val landed: Int, val ember: Boolean, val flying: Boolean, val open: Grade)
/** Where the stars stand: four pictures, one for each part of life. */
private val STAR_AT = mapOf("sleep" to (.10f to .16f), "body" to (.24f to .09f), "run" to (.38f to .19f), "lift" to (.31f to .33f), "food" to (.13f to .35f), "mind" to (.62f to .13f), "social" to (.78f to .08f), "quit" to (.91f to .21f), "reset" to (.76f to .32f),
    "study" to (.11f to .62f), "exam" to (.25f to .54f), "skill" to (.37f to .69f), "words" to (.20f to .85f), "morning" to (.60f to .57f), "screen" to (.76f to .52f), "money" to (.91f to .65f), "home" to (.82f to .83f), "free" to (.62f to .80f), "wild" to (.60f to .34f), "make" to (.39f to .87f), "order" to (.75f to .68f))
/** Which stars belong together, by their places in the group. */ val LINKS = listOf(listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 0), listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 0), listOf(0 to 1, 1 to 2, 2 to 4, 4 to 3, 3 to 0), listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 1 to 5))
fun Snap.sky(): List<Star> { val m = mastery(); val on = data.conquest()?.plot; return FLEETS.flatMapIndexed { i, f -> f.missions.map { p -> val l = m[p.id] ?: emptyList(); val (x, y) = STAR_AT.getValue(p.id); val n = l.indexOfLast { it == Fate.LANDED } + 1; Star(p, i, x, y, n, n == 0 && l.any { it != null }, on == p.id, openGrade(l)) } } }

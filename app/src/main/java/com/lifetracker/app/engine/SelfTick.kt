package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Habits that tick themselves. A rule such as "8,000 steps or more" belongs to a habit and is kept with the data, so the phone and
 * the PC agree. A tick that came by itself is marked, never comes back after you took it off, and doesn't make a day a logged day.
 */

/** [up]: at least [value], otherwise at most. Counts from [since] on. */
class SelfRule(val stat: S, val up: Boolean, val value: Double, val since: Int) { fun met(v: Double?): Boolean = v != null && if (up) v >= value - 1e-9 else v <= value + 1e-9
    /** "8,000 steps or more" */ val text: String get() = when (stat) { S.STEPS -> "${Fmt.n0(value)} steps or more"; S.SLEEP -> "${Fmt.dur(value)} of sleep or more"; S.WATER -> "${Fmt.trim(value / 1000)} l of water or more"; S.STUDY -> "${Fmt.dur(value)} of study or more"; S.EXER -> "${Fmt.dur(value)} of exercise or more"; S.RUN -> "${Fmt.trim(value)} km or more"; S.PHONE -> "${Fmt.dur(value)} of phone or less"; S.SCREEN -> "${Fmt.dur(value)} of screen or less"; S.BED -> "In bed by ${Fmt.clock(value)}"; S.WAKE -> "Up by ${Fmt.clock(value)}"; else -> "" } }
/** What a rule can look at, with the value it starts from and the steps to change it. */
class SelfKind(val stat: S, val label: String, val up: Boolean, val start: Double, val step: Double, val low: Double, val top: Double)
val SELF_KINDS = listOf(SelfKind(S.STEPS, "Steps", true, 8000.0, 500.0, 500.0, 50000.0), SelfKind(S.SLEEP, "Sleep", true, 7.5, .25, 4.0, 12.0), SelfKind(S.BED, "Bedtime", false, 23.0, .25, 19.0, 28.0), SelfKind(S.WAKE, "Wake time", false, 7.0, .25, 3.0, 12.0), SelfKind(S.EXER, "Exercise", true, .5, .25, .25, 6.0), SelfKind(S.RUN, "Running", true, 3.0, .5, .5, 60.0), SelfKind(S.WATER, "Water", true, 2000.0, 250.0, 250.0, 8000.0), SelfKind(S.STUDY, "Study", true, 1.0, .25, .25, 12.0), SelfKind(S.PHONE, "Phone", false, 2.0, .25, 0.0, 12.0), SelfKind(S.SCREEN, "Total screen", false, 4.0, .25, 0.0, 18.0))

/** What the day says about a stat, straight from the log. A bedtime after midnight counts past 24. */
fun DayLog.reads(s: S): Double? = when (s) { S.STEPS -> steps; S.WATER -> water; S.RUN -> if (run) runKm else null; S.PHONE -> phone?.let { it / 60.0 }; S.SCREEN -> if (phone == null && pc == null) null else ((phone ?: 0) + (pc ?: 0)) / 60.0; S.STUDY -> if (school == null && outside == null) null else ((school ?: 0) + (outside ?: 0)) / 60.0
    S.SLEEP -> bed?.let { b -> wake?.let { w -> Math.floorMod(w - b, 1440) / 60.0 } }; S.BED -> bed?.let { (if (it < 720) it + 1440 else it) / 60.0 }; S.WAKE -> wake?.let { it / 60.0 }; S.EXER -> if (!workout && !run) null else ((workoutMin ?: 0) + (runMinutes ?: 0.0)) / 60.0; else -> null }

fun AppData.selfRule(slot: Int): SelfRule? = prefs["ht$slot"]?.split('|')?.takeIf { it.size == 4 }?.let { (s, u, v, d) -> val k = S.entries.firstOrNull { it.name == s } ?: return null; SelfRule(k, u == "1", v.toDoubleOrNull() ?: return null, d.toIntOrNull() ?: return null) }
fun AppData.selfRule(slot: Int, r: SelfRule?): AppData = copy(prefs = if (r == null) prefs - "ht$slot" else prefs + ("ht$slot" to "${r.stat.name}|${if (r.up) 1 else 0}|${r.value}|${r.since}"))

/** The day with every tick that is due by itself. "At most" can only be judged once the day is over. */
fun AppData.selfTicked(day: Int, l: DayLog, today: Int): DayLog { var x = l; for (h in 0 until HABIT_SLOTS) { val r = selfRule(h) ?: continue; val mark = "h$h"; if (habitName(h, day).isBlank()) continue
        if (day < r.since) continue; val met = (r.up || r.stat == S.BED || r.stat == S.WAKE || day < today) && r.met(l.reads(r.stat))
        if (met && h !in x.habits && mark !in x.auto) x = x.copy(habits = x.habits + h, auto = x.auto + mark) else if (!met && mark in x.auto && h in x.habits) x = x.copy(habits = x.habits - h, auto = x.auto - mark) }; return x }
/** The last days again, for rules that wait for the evening to be over. */
fun AppData.selfDue(today: Int): Map<Int, DayLog> = if ((0 until HABIT_SLOTS).none { "ht$it" in prefs }) emptyMap() else (today - 7..today).mapNotNull { d -> val l = days[d] ?: return@mapNotNull null; val n = selfTicked(d, l, today); if (n == l) null else d to n }.toMap()

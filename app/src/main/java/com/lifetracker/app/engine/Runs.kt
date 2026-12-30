package com.lifetracker.app.engine

import kotlin.math.*

class RunDay(val day: Int, val km: Double?, val min: Double?) { /** Minutes for a kilometre. */ val pace: Double? get() = if (km != null && min != null && km > .05 && min > 0) min / km else null }
fun DayLog.asRun(day: Int): RunDay? = if (distance == null && runMinutes == null) null else RunDay(day, distance, runMinutes)
/** Every run up to [until], the oldest first. */
fun runsOf(a: AppData, until: Int): List<RunDay> = a.days.entries.filter { it.key <= until }.mapNotNull { (d, l) -> l.asRun(d) }.sortedBy { it.day }

/** What kind of run it was. It stands next to the log, so older versions keep reading the day itself. */
enum class RunKind(val label: String, val text: String) { EASY("Easy", "You could have talked the whole time"), LONG("Long", "Slow, and longer than usual"), FAST("Fast", "Intervals or a steady hard pace"), HILLS("Hills", "Up counts double"), RACE("Race", "Everything you had") }
fun AppData.runKind(day: Int): RunKind? = prefs["run:$day"]?.substringBefore('.')?.let { k -> RunKind.entries.firstOrNull { it.name == k } }
/** How hard it felt, 1 to 10, or 0 when nobody said. */ fun AppData.runEffort(day: Int): Int = prefs["run:$day"]?.substringAfter('.', "")?.toIntOrNull()?.coerceIn(0, 10) ?: 0
fun AppData.runNote(day: Int, kind: RunKind?, effort: Int): AppData = copy(prefs = if (kind == null && effort == 0) prefs - "run:$day" else prefs + ("run:$day" to "${kind?.name ?: ""}.${effort.coerceIn(0, 10)}"))

/** One sentence about [now] next to the runs before it. Slower is never called worse, because most good runs are slow ones. */
fun runSays(before: List<RunDay>, now: RunDay): String? { val l = before.filter { it.day < now.day }; if (l.isEmpty()) return "Your first run in the log. Everything after it has something to look back at."; val km = now.km; val pace = now.pace
    val far = l.mapNotNull { it.km }; if (km != null && far.size >= 2 && km > far.max() + .05) return "Your longest run so far, ${Fmt.n1(km - far.max())} km past the old one."
    val near = if (km == null) emptyList() else l.filter { r -> r.pace != null && r.km!! in km * .8..km * 1.25 }; if (pace != null && near.size >= 2 && pace < near.minOf { it.pace!! } - .02) return "Your fastest over this distance."
    val r = near.lastOrNull() ?: l.lastOrNull { it.pace != null } ?: return null; if (pace == null) return null; val s = ((r.pace!! - pace) * 60).roundToInt(); val on = Fmt.dm(r.day)
    return if (abs(s) < 4) "The same pace as on $on." else if (s > 0) "$s s per km faster than on $on." else "${-s} s per km easier than on $on." }

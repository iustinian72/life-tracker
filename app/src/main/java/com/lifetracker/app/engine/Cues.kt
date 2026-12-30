package com.lifetracker.app.engine

import org.json.*
import kotlin.math.*

/*
 * When a reminder comes and what it says. Everything is worked out from your own days: when you get up, when you usually write the day down,
 * on which weekday the money goes, in which hour the phone wins. The next two weeks are planned ahead, as if nobody opened the app again,
 * and planned anew each time something changes. So a message always fits the moment it arrives in.
 */

/** How much may come: 0 nothing, 1 once a day, 2 twice, 3 also the nudge at the hour of the focus. */
enum class Voices(val label: String, val text: String, val most: Int) { OFF("Off", "Nothing. The evening reminder below stays as it is.", 0), QUIET("Quiet", "Once a day at most.", 1), NORMAL("Normal", "In the morning what it's about, in the evening how it went.", 2), FULL("Full", "Also right before it matters, such as half an hour before lights off.", 3) }

/** One planned message. [min]: minutes after midnight. [kind]: what it is about. [open]: where a tap leads. [acts]: buttons, "held", "small", "later". [part]: how far the flight is, or -1. [sub]: a short line of numbers. */
class Cue(val day: Int, val min: Int, val kind: String, val title: String, val text: String, val open: String = "moon", val acts: List<String> = emptyList(), val part: Double = -1.0, val sub: String = "", /** Marks on the bar, 0 to 1. */ val marks: List<Double> = emptyList()) {
    fun json() = JSONObject().put("d", day).put("m", min).put("k", kind).put("t", title).put("x", text).put("o", open).put("a", acts.joinToString(",")).put("p", part).put("s", sub).put("q", marks.joinToString(",") { "%.3f".format(java.util.Locale.ROOT, it) })
    companion object { fun of(o: JSONObject) = Cue(o.getInt("d"), o.getInt("m"), o.getString("k"), o.getString("t"), o.getString("x"), o.optString("o"), o.optString("a").split(",").filter { it.isNotEmpty() }, o.optDouble("p", -1.0), o.optString("s"), o.optString("q").split(",").mapNotNull { it.toDoubleOrNull() })
        fun pack(l: List<Cue>): String = JSONArray(l.map { it.json() }).toString(); fun unpack(s: String): List<Cue> = runCatching { val a = JSONArray(s); (0 until a.length()).map { of(a.getJSONObject(it)) } }.getOrDefault(emptyList()) } }

/** What the planner has to know besides the days. [logged]: the minutes at which the last days were written down. [phone]: usual seconds on the phone in each hour, or null. [evening]: a time set by hand, or -1. */
class CueSetup(val voices: Voices = Voices.NORMAL, val logged: List<Int> = emptyList(), val phone: List<Double>? = null, val evening: Int = -1, val name: String = "")

/** The usual times of somebody, in minutes after midnight. Free days have their own. */
class Habits3(sn: Snap, s: CueSetup) { private val e = sn.e
    private fun mid(st: S, free: Boolean): Int? { val v = (max(0, e.ti - 34)..e.ti).filter { (e.wd[it] >= 6) == free }.mapNotNull { e[st][it].takeIf { x -> x.ok } }.map { if (st == S.BED && it < 12) it + 24 else it }.takeLast(12).sorted(); return if (v.size < 3) null else (v[v.size / 2] * 60).roundToInt() }
    private val w = mid(S.WAKE, false); private val wf = mid(S.WAKE, true); private val b = mid(S.BED, false); private val bf = mid(S.BED, true)
    fun wake(day: Int): Int = (if (Fmt.wd(day) >= 6) wf ?: w?.plus(45) else w ?: wf) ?: if (Fmt.wd(day) >= 6) 9 * 60 else 7 * 60 + 30
    /** Runs on past midnight: 24:30 is half past twelve. */ fun bed(day: Int): Int = (if (Fmt.wd(day) in 5..6) bf ?: b?.plus(30) else b ?: bf) ?: (23 * 60 + 15)
    /** When the day usually gets written down: a little after that is the moment it was forgotten. */
    val log: Int = if (s.evening >= 0) s.evening else s.logged.filter { it > 15 * 60 }.sorted().let { if (it.size < 4) 20 * 60 + 30 else (it[it.size * 2 / 3] + 12) }.coerceIn(17 * 60, 22 * 60 + 30) }

private fun clock(m: Int): String = "%d:%02d".format(m / 60 % 24, m % 60)
private fun span(m: Int): String = if (m < 60) "$m minutes" else if (m % 60 == 0) (if (m == 60) "an hour" else "${m / 60} hours") else "${m / 60} h ${m % 60}"
/** The weekday on which most money goes, when it stands out: its number and the usual amount. */
fun dearDay(e: Engine): Pair<Int, Double>? { val v = e[S.SPENT]; val l = (1..7).map { w -> (max(0, e.ti - 69)..e.ti).filter { e.wd[it] == w && v[it].ok }.map { v[it] } }; if (l.any { it.size < 4 }) return null; val m = l.map { it.average() }; val k = m.indices.maxBy { m[it] }; return if (m[k] > 1.35 * m.filterIndexed { i, _ -> i != k }.average()) k + 1 to m[k] else null }

/** Everything that may be said in the next [ahead] days. */
fun plan3(sn: Snap, s: CueSetup, ahead: Int = 14): List<Cue> { if (s.voices == Voices.OFF) return emptyList(); val out = ArrayList<Cue>(); val h = Habits3(sn, s); val a = sn.data; val g = sn.campaign(); val e = sn.e
    val wdays = listOf("Mondays", "Tuesdays", "Wednesdays", "Thursdays", "Fridays", "Saturdays", "Sundays")
    for (k in 0..ahead) { val d = sn.today + k; val fresh = k == 0; val day = ArrayList<Pair<Int, Cue>>() // the smaller the number, the more it matters
        val evening = min(h.log, h.bed(d) - 45).coerceAtLeast(17 * 60); val morning = (h.wake(d) + 25).coerceIn(5 * 60, 12 * 60)
        if (g != null && !g.due && g.c.over == null) { val soft = g.c.plan.id in GENTLE; val q = g.goal; val i = q?.let { g.by[it.id] }; val on = fresh && g.now?.held == true; val quiet = if (fresh) g.moves.dropLast(1).takeLastWhile { g.kind(it) == Kind.QUIET }.size else (k - 1 + (if (g.now?.held == true || g.now?.eased == true) 0 else 1)).let { n -> if (n > 0 && n == k) n + g.moves.dropLast(1).takeLastWhile { g.kind(it) == Kind.QUIET }.size else n }
            val part = g.ground; val sub = "${way(g.c.goal.km * (1 - part))} to go"; val marks = g.tree.filter { it.stand == Stand.DONE && it.end != null }.map { x -> g.history.getOrElse(x.end!! - g.c.start) { 0.0 } }.distinct(); fun cue(m: Int, kind: String, t: String, x: String, vararg acts: String) = Cue(d, m, kind, t, x, "moon", acts.toList(), part, sub, marks)
            val bar = q?.let { x -> g.bar(x.id) }; val n = (i?.n ?: 0) + 1; val aim = q?.let { x -> bar?.text(min((i?.n ?: 0), (i?.len ?: 1) - 1), i?.len ?: 1) } ?: ""; val left = (i?.len ?: 0) - (i?.n ?: 0); val judge = q?.let { g.judge(it) }; val line = judge?.let { g.stat(it) }?.let { f -> g.line(f, d - g.c.start) }
            val goal = when { judge == S.BED && line != null -> "Lights off by ${clock((line * 60).roundToInt())}."; judge == S.WAKE && line != null -> "Up by ${clock((line * 60).roundToInt())}."; judge != null && line != null -> g.stat(judge)!!.let { f -> "${f.label}: ${if (f.up) "at least" else "at most"} ${f.say(line)}." }; else -> "$aim." }
            when {
                g.arrived && fresh -> day += 0 to cue(morning, "land", "You can land today", "Everything ${driveOf(g.c.plot).label} needed is done. ${g.wins} held days brought you here.")
                q == null && !on && k <= 2 && g.open.isNotEmpty() -> day += 1 to cue(morning, "choose", if (g.open.size == 1) "\u201C${g.open[0].idea.title}\u201D is waiting" else "${g.open.size} ways are open", "Pick one and it starts today. The shortest way goes through \u201C${(g.route.firstOrNull { r -> g.open.any { it.idea.id == r.id } } ?: g.open[0].idea).title}\u201D.")
                q == null || on -> {}
                quiet in 1..2 && !on -> day += 2 to cue(morning, "again", if (g.store > 0 && fresh) "Yesterday is covered" else "A new day, and nothing is lost", "The small version counts, too: ${bar?.enough?.replaceFirstChar { it.lowercase() } ?: aim}.", "small")
                quiet == 3 && !on -> day += 2 to cue(morning, "still", "The ship is still there", if (soft) "No hurry. One small thing today would be enough." else "Go on where you were, or start small again. Both are real flying.", "small")
                quiet == 7 || quiet == 14 -> day += 2 to cue(morning, "hold", "Your flight is on hold", "Your hours, your ship and ${if (g.ready == 1) "one finished focus" else "${g.ready} finished focuses"} are safe. It goes on when you do.")
                quiet > 3 -> {}
                left == 1 && !on -> day += 1 to cue(morning, "last", "Last day of \u201C${q.title}\u201D", "$goal ${g.tree.count { it.stand == Stand.LOCKED && (q.id in it.idea.all || q.id in it.idea.any) }.let { if (it == 0) "Hold it, and it's yours." else if (it == 1) "Hold it, and a new way opens." else "Hold it, and $it new ways open." }}")
                g.rest in 2..3 && !on -> day += 2 to cue(morning, "near", "${g.rest} held days to the ${if (g.c.goal == Goal.ORBIT) "station" else if (g.c.goal == Goal.MOON) "Moon" else "landing on Mars"}", goal)
                !soft && g.spare in 0..1 && g.rest > 3 && fresh && !on -> day += 2 to cue(morning, "tight", "You can still make it", "${g.rest} held days in the ${g.left + 1} that are left.")
                else -> { val dear = if (judge == S.SPENT || judge == S.IMPULSE) dearDay(e)?.takeIf { it.first == Fmt.wd(d) } else null
                    day += 5 to cue(morning, "brief", "${q.title}, day $n of ${i?.len}", if (dear != null) "${wdays[dear.first - 1]} cost you ${Fmt.n0(dear.second)} lei on average. Today: ${goal.replaceFirstChar { it.lowercase() }}" else goal) } }
            // the evening: only while the day is open
            if (q != null && !on && quiet <= 3) { val wait = fresh && g.now?.eased == true; if (!wait) { val sun = Fmt.wd(d) == 7 && g.day + k >= 7; if (sun) { val w = g.moves.filter { it.day > d - 7 }; val held = w.count { it.held }; day += 4 to cue(evening, "week", "Your week in the air: $held held", "${way(w.sumOf { g.stretch(it.day).let { (x, y) -> y - x } })} in seven days. How was today?", "held", "small") } else day += 6 to cue(evening, "ask", if (judge == S.BED || judge == S.WAKE) "How was \u201C${q.title}\u201D today?" else "Did it work out today?", if (fresh && g.aloft >= 6) "$aim. ${g.aloft} days in the air so far." else "$aim.", "held", "small", "later") } }
            if (fresh && g.signal != null) day += 3 to cue(morning, "decide", g.signal!!.signal.title, "A decision is waiting. It takes ten seconds.")
            // the nudge, right before it matters
            if (q != null && !on && quiet <= 1) { val at = when { judge == S.BED && line != null -> (line * 60).roundToInt() - 35; judge == S.WAKE && line != null -> h.bed(d) - 30; judge == S.PHONE && s.phone != null -> (17..23).maxBy { s.phone[it] } * 60; bar?.timer == true -> ((h.wake(d) + h.bed(d)) / 2 + 90).coerceIn(15 * 60, 20 * 60); else -> -1 }
                if (at in 9 * 60..23 * 60 + 30) day += 7 to when { judge == S.BED -> cue(at, "nudge", "Lights off in 35 minutes", "It's ${clock(at)}. Finish what you're doing, the rest is still there tomorrow."); judge == S.WAKE -> cue(at, "nudge", "Tomorrow at ${clock((line!! * 60).roundToInt())}", "Put the alarm where you have to get up for it."); judge == S.PHONE -> cue(at, "nudge", "This is the hour your phone usually wins", "Between ${at / 60} and ${at / 60 + 1} it gets ${span((s.phone!![at / 60] / 60).roundToInt().coerceAtLeast(1))} of you on most days."); else -> cue(at, "nudge", "${bar!!.minutes(min(i?.n ?: 0, (i?.len ?: 1) - 1), i?.len ?: 1).let { span(it).replaceFirstChar { c -> c.uppercase() } }} for \u201C${q!!.title}\u201D", "Start the timer and it counts by itself.") } }
        } else if (g?.due == true && k <= 1) day += 0 to Cue(d, morning, "land", "Your flight is over", "See how far you came, and what it was worth.")
        else { // free orbit
            val run = e.streakNow(Streak.LOG); val open = !fresh || !e.logged[e.ti]; val gone = if (e.logged.any { it }) d - (e.first + e.logged.indexOfLast { it }) else 99; val p = a.days[d]?.plan ?: ""
            if (open && gone <= 3 && k <= 2) day += 6 to Cue(d, evening, "log", if (p.isNotBlank()) "\u201C$p\u201D: did it happen?" else if (run >= 3 && fresh) "Lap ${Hours(sn).laps + 1} around the Earth" else "How was today?", if (p.isNotBlank()) "That was your one thing for today." else if (run >= 3 && fresh) "$run days in a row written down. A few taps, and it's done." else "A few taps while you still remember it.", "log", listOf("later"))
            if (gone == 7 || gone == 14) day += 6 to Cue(d, evening, "log", "Your ship is in orbit", "It waits. One day written down, and you fly on.", "log") }
        // no more than was asked for, the most important first, and never two at once
        val most = s.voices.most; val pick = day.filter { s.voices == Voices.FULL || it.second.kind != "nudge" }.sortedBy { it.first }.let { l -> if (most == 1) l.sortedBy { if (it.first <= 4) it.first else if (it.second.kind == "ask" || it.second.kind == "log") 5 else 9 } else l }
        val got = ArrayList<Cue>(); for ((_, c) in pick) if (got.size < most && got.none { abs(it.min - c.min) < 60 }) got += c
        out += got }
    return out.sortedWith(compareBy({ it.day }, { it.min })) }

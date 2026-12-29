package com.lifetracker.app.engine

import org.json.*
import kotlin.math.*

/*
 * Moonshot: one personal focus for 30 to 90 days. You pick a few numbers that carry you (engines, called fronts in here), unlock ideas on a tree, write down every
 * change you make (course corrections, called decrees) and keep a flight log. An experiment asks whether something works. A moonshot is about getting somewhere.
 *
 * It lives in the preferences, one small text per thing, so the phone and the computer can both write and nothing gets lost when they meet:
 *   cq:<id>             the conquest itself        cqi:<id>:<idea>   when an idea began, and the days it was held
 *   cqo:<id>:<key>          a stage of your own: days|title
 *   cqd:<id>:<key>      a decree: day|text         cqn:<id>:<day>    a note: morale|text
 */

/** One number to push. [key]: a stat by name, "habit:" and its place, or "own:" and the id of a tracker. Habits and yes or no count as a share of days. */
data class Front(val key: String, val target: Double)
/** A field of the tree. It opens when one of [after] is done, or all of them with [all]. [x] is its column and [y] its row. */
class Idea(val id: String, val x: Int, val y: Int, val days: Int, val title: String, val text: String, val after: List<String> = emptyList(), val all: Boolean = false)
/** A ready plan of campaign. */
class Course(val id: String, val label: String, val text: String, val tone: Long, val bright: Long, val icon: String, val fronts: List<S>, val ideas: List<Idea>) {
    val objectives get() = OBJECTIVES[id] ?: emptyList()
    private val trees = HashMap<Goal, List<Idea>>()
    /** The tree for a flight to [g]: the first three rows with shorter stages for a hop, all of it for the Moon, and six more stages for Mars. */
    fun ideas(g: Goal): List<Idea> = synchronized(trees) { trees.getOrPut(g) { when (g) { Goal.ORBIT -> ideas.filter { it.y <= 2 }.map { Idea(it.id, it.x, it.y, ceil(it.days * .55).toInt(), it.title, it.text, it.after, it.all) }; Goal.MOON -> ideas; Goal.MARS -> ideas + farther(ideas.maxOf { it.y } + 1) } } } }
/** Where a flight leads. The further it is, the longer it takes and the bigger its tree. [names]: what the four heights are called, the highest first. */
enum class Goal(val label: String, val text: String, val lens: List<Int>, val km: Double, val way: String, val marks: String, val names: List<String>) {
    ORBIT("Orbit", "Two or three weeks. A small tree, to try something out", listOf(14, 21), 408.0, "of the way to the space station", "Edge of space at 40%, orbit at 65%, docking at 85%", listOf("Docked", "In orbit", "Edge of space", "Test flight")),
    MOON("Moon", "One to three months. The full tree of ten stages", listOf(30, 45, 60, 90), 384_400.0, "of the way to the Moon", "Earth orbit at 40%, lunar orbit at 65%, the landing at 85%", listOf("Moon landing", "Lunar orbit", "Earth orbit", "Test flight")),
    MARS("Mars", "Four to six months. Sixteen stages, for something that should stay", listOf(120, 150, 180), 225_000_000.0, "of the way to Mars", "Deep space at 40%, Mars orbit at 65%, the landing at 85%", listOf("Mars landing", "Mars orbit", "Deep space", "Test flight"));
    fun named(v: Verdict) = names[v.ordinal]
    companion object { /** Old flights know no goal: they all went to the Moon. */ fun of(s: String) = entries.firstOrNull { it.name == s } ?: MOON } }

private fun tree(vararg l: Idea) = l.toList()
private val FIRST = listOf(
    Course("sleep", "Night Flight", "Win back your sleep", 0xFF27306B, 0xFF9DB2FF, "night", listOf(S.SLEEP, S.BED, S.WAKE, S.MOOD), tree(
        Idea("a", 1, 0, 3, "Choose the hour", "Decide when the lights go out, and write it down."),
        Idea("b", 0, 1, 5, "Phone out of the bedroom", "Charge it somewhere else. An alarm clock costs little.", listOf("a")), Idea("c", 1, 1, 5, "Same wake-up time", "Weekends too. The morning sets the evening.", listOf("a")), Idea("d", 2, 1, 5, "No coffee after two", "It stays in you for hours.", listOf("a")),
        Idea("e", 0, 2, 7, "Screens off an hour before", "Paper, music, a shower, people.", listOf("b")), Idea("f", 1, 2, 7, "Light in the first hour", "Go outside, even when it is cloudy.", listOf("c")), Idea("g", 2, 2, 7, "Dinner three hours before", "Your stomach sleeps too.", listOf("d")),
        Idea("h", 0, 3, 7, "A ritual of three steps", "The same three things in the same order, every evening.", listOf("e", "f")), Idea("i", 2, 3, 7, "Cool and dark", "Open the window, close the curtains.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "Master of the night", "Ten evenings that run by themselves.", listOf("h", "i"), true))),
    Course("body", "Iron Core", "Get stronger and fitter", 0xFF6B2A1D, 0xFFFFB199, "body", listOf(S.EXER, S.STEPS, S.PROTEIN, S.SLEEP), tree(
        Idea("a", 1, 0, 3, "Pack the bag", "Everything ready the evening before."),
        Idea("b", 0, 1, 5, "Fixed training days", "In the calendar, like a lesson.", listOf("a")), Idea("c", 1, 1, 5, "Ten minutes count", "On bad days do ten minutes. Never zero.", listOf("a")), Idea("d", 2, 1, 5, "A walk after lunch", "Fifteen minutes are enough.", listOf("a")),
        Idea("e", 0, 2, 7, "Write down every set", "What gets written down gets heavier.", listOf("b")), Idea("f", 1, 2, 7, "Protein in every meal", "Three meals, three portions.", listOf("c")), Idea("g", 2, 2, 7, "Stairs, always", "The lift is for boxes.", listOf("d")),
        Idea("h", 0, 3, 7, "A little more each week", "One more repetition or one more kilo.", listOf("e", "f")), Idea("i", 2, 3, 7, "Rest on purpose", "Two days off are part of the plan.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "Forged", "Ten days without having to talk yourself into it.", listOf("h", "i"), true))),
    Course("mind", "Clear Sky", "A calmer, better mood", 0xFF0F5C63, 0xFF8FF0E0, "mind", listOf(S.MOOD, S.SOCIAL, S.SLEEP, S.PHONE), tree(
        Idea("a", 1, 0, 3, "Name the feeling", "One word a day for how it was."),
        Idea("b", 0, 1, 5, "Outside every day", "Twenty minutes, in any weather.", listOf("a")), Idea("c", 1, 1, 5, "One message to a friend", "Not a reply. You start.", listOf("a")), Idea("d", 2, 1, 5, "One good thing", "Write down what was good, however small.", listOf("a")),
        Idea("e", 0, 2, 7, "Move before noon", "A walk is enough.", listOf("b")), Idea("f", 1, 2, 7, "See someone twice a week", "In person.", listOf("c")), Idea("g", 2, 2, 7, "No news in bed", "The world waits until breakfast.", listOf("d")),
        Idea("h", 0, 3, 7, "An hour of your own", "Something you like that is of no use.", listOf("e", "f")), Idea("i", 2, 3, 7, "Say no once a week", "To something you would only do out of guilt.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "Clear sky", "Ten days on which you were on your own side.", listOf("h", "i"), true))),
    Course("study", "Deep Focus", "Study more, and better", 0xFF2A2F73, 0xFFB4B9FF, "study", listOf(S.STUDY, S.FOCUS, S.PROD, S.PHONE), tree(
        Idea("a", 1, 0, 3, "A place for it", "One desk, only for this."),
        Idea("b", 0, 1, 5, "Phone in another room", "Not face down. Another room.", listOf("a")), Idea("c", 1, 1, 5, "The first hour first", "Begin before you look at anything else.", listOf("a")), Idea("d", 2, 1, 5, "Tomorrow on paper", "Three things, written the evening before.", listOf("a")),
        Idea("e", 0, 2, 7, "Rounds of 25 minutes", "Then five minutes away from the desk.", listOf("b")), Idea("f", 1, 2, 7, "Test yourself", "Close the book and write what you remember.", listOf("c")), Idea("g", 2, 2, 7, "The hardest thing first", "While you are still fresh.", listOf("d")),
        Idea("h", 0, 3, 7, "Two deep blocks a day", "Ninety minutes each, with nothing in between.", listOf("e", "f")), Idea("i", 2, 3, 7, "Repeat after a week", "Go back to last week for ten minutes.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "In the zone", "Ten days on which starting was easy.", listOf("h", "i"), true))),
    Course("screen", "Radio Silence", "Less screen, more life", 0xFF5C3B00, 0xFFFFD48A, "screen", listOf(S.PHONE, S.SCREEN, S.SLEEP, S.FOCUS), tree(
        Idea("a", 1, 0, 3, "Look at the number", "Read your screen time every evening. Only look."),
        Idea("b", 0, 1, 5, "Notifications off", "Only people may ring.", listOf("a")), Idea("c", 1, 1, 5, "No phone at the table", "Yours first.", listOf("a")), Idea("d", 2, 1, 5, "The app that eats time", "Delete it for a week. It will still be there.", listOf("a")),
        Idea("e", 0, 2, 7, "Grey screen", "Take the colours out. It gets boring quickly.", listOf("b")), Idea("f", 1, 2, 7, "First half hour without it", "The day begins with you.", listOf("c")), Idea("g", 2, 2, 7, "Something for your hands", "A book, a guitar, a ball: where the phone used to lie.", listOf("d")),
        Idea("h", 0, 3, 7, "An evening offline", "One a week, from dinner to bed.", listOf("e", "f")), Idea("i", 2, 3, 7, "Leave it at home", "For one walk every few days.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "Unplugged", "Ten days on which you decided, not the phone.", listOf("h", "i"), true))),
    Course("food", "Clean Fuel", "Eat the way you want to", 0xFF1F5A2E, 0xFFA8F0B4, "food", listOf(S.PROTEIN, S.WATER, S.KCAL, S.WEIGHT), tree(
        Idea("a", 1, 0, 3, "Write it all down", "Three days, no judging."),
        Idea("b", 0, 1, 5, "Water first", "A glass before every meal.", listOf("a")), Idea("c", 1, 1, 5, "A real breakfast", "With protein in it.", listOf("a")), Idea("d", 2, 1, 5, "Sweets out of sight", "What isn't on the table isn't eaten.", listOf("a")),
        Idea("e", 0, 2, 7, "Green on every plate", "Half of it, if you can.", listOf("b")), Idea("f", 1, 2, 7, "Cook for two days", "Once at the stove, twice at the table.", listOf("c")), Idea("g", 2, 2, 7, "Eat sitting down", "Without a screen, until you are full.", listOf("d")),
        Idea("h", 0, 3, 7, "Shop with a list", "And never hungry.", listOf("e", "f")), Idea("i", 2, 3, 7, "One treat, on purpose", "Chosen in the morning, enjoyed in the evening.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "Head of the kitchen", "Ten days of eating the way you wanted to.", listOf("h", "i"), true))),
    Course("free", "Free Flight", "Any mix, with ideas of your own", 0xFF4A1D63, 0xFFE3A8FF, "free", emptyList(), tree(
        Idea("a", 1, 0, 3, "Say what winning looks like", "One sentence. Read it every morning."),
        Idea("b", 0, 1, 5, "Make it easy", "Prepare the first step so that it takes no effort.", listOf("a")), Idea("c", 1, 1, 5, "The same time every day", "Habits hang on the clock.", listOf("a")), Idea("d", 2, 1, 5, "Remove one obstacle", "What stopped you last time?", listOf("a")),
        Idea("e", 0, 2, 7, "Tie it to something", "After coffee, after school, after brushing your teeth.", listOf("b")), Idea("f", 1, 2, 7, "Never miss twice", "Once is an accident.", listOf("c")), Idea("g", 2, 2, 7, "Tell someone", "And tell them how it goes.", listOf("d")),
        Idea("h", 0, 3, 7, "One step harder", "Raise it a little, now that it is easy.", listOf("e", "f")), Idea("i", 2, 3, 7, "A reward you like", "Decide on it before you have earned it.", listOf("f", "g")),
        Idea("j", 1, 4, 10, "It is yours", "Ten days on which it was simply what you do.", listOf("h", "i"), true))))
/** All missions: the first six, the eleven that came with 2.0, and the free one, which has to stay last. */
val DRIVES: List<Course> = FIRST.dropLast(1) + NEW_DRIVES + FIRST.last()
fun driveOf(id: String) = DRIVES.firstOrNull { it.id == id } ?: DRIVES.last()
val LENGTHS = listOf(30, 45, 60, 90)

data class Conquest(val id: String, val name: String, val plot: String, val start: Int, val days: Int, val fronts: List<Front>, /** What winning looks like, in your words. */ val vow: String = "", /** The day it was ended, by hand or because the time was up. */ val over: Int? = null, val goal: Goal = Goal.MOON) { val ideas get() = plan.ideas(goal); val last get() = start + days - 1; val plan get() = driveOf(plot)
    fun json() = JSONObject().put("n", name).put("p", plot).put("s", start).put("d", days).put("v", vow).put("f", JSONArray(fronts.map { JSONArray(listOf(it.key, it.target)) })).apply { over?.let { put("o", it) }; if (goal != Goal.MOON) put("g", goal.name) }
    companion object { const val PRE = "cq:"; fun of(id: String, s: String): Conquest? = runCatching { val o = JSONObject(s); val f = o.getJSONArray("f"); Conquest(id, o.optString("n").take(60), o.optString("p"), o.getInt("s"), o.getInt("d").coerceIn(7, 366), (0 until min(f.length(), 8)).map { f.getJSONArray(it).let { a -> Front(a.getString(0), a.getDouble(1)) } }.filter { it.target.isFinite() }, o.optString("v").take(300), if (o.has("o")) o.getInt("o") else null, Goal.of(o.optString("g"))) }.getOrNull() } }
/** An idea at work: when it began and on which days it was held. */ class Held(val since: Int, val days: Set<Int>)
class Decree(val key: String, val day: Int, val text: String); class FieldNote(val day: Int, /** 1 to 5, or 0 when it wasn't said. */ val morale: Int, val text: String)

fun AppData.conquests(): List<Conquest> = prefs.filterKeys { it.startsWith(Conquest.PRE) }.mapNotNull { (k, v) -> Conquest.of(k.removePrefix(Conquest.PRE), v) }.sortedBy { it.start }
fun AppData.conquest(): Conquest? = conquests().lastOrNull { it.over == null }
fun AppData.put(c: Conquest) = copy(prefs = prefs + (Conquest.PRE + c.id to c.json().toString()))
/** Takes a conquest away with everything that belongs to it. */
fun AppData.dropConquest(id: String) = copy(prefs = prefs.filterKeys { it != Conquest.PRE + id && !it.startsWith("cqi:$id:") && !it.startsWith("cqd:$id:") && !it.startsWith("cqn:$id:") && !it.startsWith("cqo:$id:") })
/** Stages you thought of yourself. They count like the others and are always open. */
fun AppData.ownIdeas(id: String): List<Idea> = prefs.filterKeys { it.startsWith("cqo:$id:") }.toSortedMap().mapNotNull { (k, v) -> v.substringBefore('|').toIntOrNull()?.let { Idea("o" + k.substringAfterLast(':'), -1, -1, it.coerceIn(1, 60), v.substringAfter('|', "").take(80), "") } }
fun AppData.addIdea(id: String, title: String, days: Int): AppData = title.trim().replace('|', '/').take(80).let { t -> if (t.isEmpty() || ownIdeas(id).size >= 12) this else copy(prefs = prefs + ("cqo:$id:${newId()}" to "${days.coerceIn(1, 60)}|$t")) }
fun AppData.dropIdea(id: String, idea: String) = copy(prefs = prefs - "cqo:$id:${idea.drop(1)}" - "cqi:$id:$idea")
fun AppData.held(id: String): Map<String, Held> = prefs.filterKeys { it.startsWith("cqi:$id:") }.mapNotNull { (k, v) -> val p = v.split("|"); p[0].toIntOrNull()?.let { k.substringAfterLast(':') to Held(it, p.getOrElse(1) { "" }.split(",").mapNotNull { d -> d.toIntOrNull() }.toSet()) } }.toMap()
private fun AppData.hold(id: String, idea: String, h: Held?) = copy(prefs = if (h == null) prefs - "cqi:$id:$idea" else prefs + ("cqi:$id:$idea" to "${h.since}|${h.days.sorted().joinToString(",")}"))
fun AppData.begin(id: String, idea: String, day: Int) = if (idea in held(id)) this else hold(id, idea, Held(day, emptySet()))
fun AppData.leave(id: String, idea: String) = hold(id, idea, null)
/** Marks an idea as held on a day, or not. */ fun AppData.tick(id: String, idea: String, day: Int): AppData { val h = held(id)[idea] ?: return this; return if (day < h.since) this else hold(id, idea, Held(h.since, if (day in h.days) h.days - day else h.days + day)) }
fun AppData.decrees(id: String): List<Decree> = prefs.filterKeys { it.startsWith("cqd:$id:") }.mapNotNull { (k, v) -> val d = v.substringBefore('|').toIntOrNull(); if (d == null || '|' !in v) null else Decree(k, d, v.substringAfter('|')) }.sortedWith(compareBy({ it.day }, { it.key }))
fun AppData.decree(id: String, day: Int, text: String): AppData = text.trim().take(200).let { t -> if (t.isEmpty()) this else copy(prefs = prefs + ("cqd:$id:${newId()}" to "$day|$t")) }
fun AppData.repeal(d: Decree) = copy(prefs = prefs - d.key)
fun AppData.fieldNotes(id: String): List<FieldNote> = prefs.filterKeys { it.startsWith("cqn:$id:") }.mapNotNull { (k, v) -> k.substringAfterLast(':').toIntOrNull()?.let { FieldNote(it, v.substringBefore('|').toIntOrNull()?.coerceIn(0, 5) ?: 0, v.substringAfter('|', "")) } }.sortedBy { it.day }
fun AppData.fieldNote(id: String, day: Int, morale: Int, text: String): AppData = "cqn:$id:$day".let { k -> if (morale == 0 && text.isBlank()) copy(prefs = prefs - k) else copy(prefs = prefs + (k to "$morale|${text.take(4000)}")) }
/** A question a day for the notes, so the page is never empty. */
val PROMPTS = listOf("What was the hardest moment today?", "What went easier than a week ago?", "What nearly stopped you, and what did you do?", "What will you do differently tomorrow?", "Who or what helped you today?", "What would you tell yourself on day one?", "Which idea is worth keeping for good?", "What did you give up for this, and was it worth it?", "What are you proud of today?", "Where did you make it harder than it had to be?")

/** How a front stands. */
class FrontState(val front: Front, val label: String, val cat: Cat, /** Shares are drawn as percentages. */ val share: Boolean, val stat: S?, /** The value of every day from [Campaign.from] on. */ val days: DoubleArray, /** The usual value before it began. */ val base: Double, /** The usual value lately. */ val now: Double, /** Which way is forward. */ val up: Boolean) {
    /** How much of the way is done, 0 to 1. */ val done: Double get() = if (!base.ok || !now.ok) 0.0 else if (abs(front.target - base) < 1e-9) (if (if (up) now >= front.target else now <= front.target) 1.0 else 0.0) else ((now - base) / (front.target - base)).coerceIn(0.0, 1.0)
    fun say(v: Double): String = if (!v.ok) "–" else if (share) Fmt.pct(v) else if (stat != null) Fmt.stat(stat, v) else Fmt.trim(round(v * 10) / 10) }
enum class Stand(val label: String) { LOCKED("Locked"), OPEN("Ready"), ACTIVE("Burning"), DONE("Done") }
class IdeaState(val idea: Idea, val stand: Stand, val held: Held?) { val n get() = min(held?.days?.size ?: 0, idea.days); val part get() = n.toDouble() / idea.days }
/** What happened to a front after a change: the ten days before against the days since. */ class Echo(val front: FrontState, val before: Double, val after: Double, val n: Int) { val good get() = if (front.up) after > before else after < before }
enum class Act(val label: String, val text: String) { LANDING("Lift-off", "The first days burn the most fuel. Just show up."), ADVANCE("Leaving the atmosphere", "It shakes a little. That is what progress feels like."), SIEGE("Deep space", "Quiet and long. This is where most people turn around. You don't have to."), FINALE("Approach", "You can see the craters from here."), OVER("Over", "") }
enum class Verdict(val label: String, val at: Double) { LEGEND("Moon landing", .85), WON("Lunar orbit", .65), HELD("Earth orbit", .4), TRIED("Test flight", 0.0) }
/** Judged by the percentage that is shown, so 85% is always a landing. */ fun verdictOf(x: Double) = Verdict.entries.first { reached(x, it.at) }
fun reached(x: Double, at: Double) = round(x * 100) / 100 >= at - 1e-9

/** Something reached on the way, with the day it happened. */ class Patch(val id: String, val label: String, val text: String, val icon: String, val day: Int?)
/** One week of the flight. */ class Report(val n: Int, val from: Int, val to: Int, val burns: Int, val days: Int, /** Altitude at its end and what it added. */ val ground: Double, val gain: Double, /** The engine that moved most, with its values of the week before and of this one. */ val best: Triple<FrontState, Double, Double>?, val ticks: Int, val corrections: Int, val morale: Double)
/** Parts of the rocket, one for every finished stage. */ val PARTS = listOf("Roll pattern", "Carbon interstage", "Grid fins", "Side boosters", "Solar arrays", "Heat shield", "Cable raceway", "Landing legs", "Five-engine base", "Vacuum engine")

/** A conquest worked out against your days. Nothing in here is stored. [asOf] looks at it as it stood on an earlier day. */
class Campaign(val sn: Snap, val c: Conquest, private val asOf: Int = Int.MAX_VALUE) { private val e = sn.e; private val a = sn.data
    val today = min(asOf, min(sn.today, c.over ?: sn.today)); /** Counts from 1. */ val day = (today - c.start + 1).coerceIn(0, c.days); val left = (c.last - sn.today).coerceAtLeast(0); val due get() = c.over == null && sn.today > c.last
    private fun row(k: String): DoubleArray? = when { k.startsWith("habit:") -> k.drop(6).toIntOrNull()?.takeIf { it in 0 until HABIT_SLOTS }?.let { h -> DoubleArray(e.n) { if (!e.logged[it] || e.habitNames[h][it].isBlank()) NA else if (e.habitDone[h][it]) 1.0 else 0.0 } }; k.startsWith("own:") -> a.trackers.firstOrNull { it.id == k.drop(4) }?.let { e.own(it) }; else -> S.entries.firstOrNull { it.name == k }?.let { e[it] } }
    private fun mean(v: DoubleArray, r: IntRange): Double { var s = 0.0; var n = 0; for (d in r) { val i = d - e.first; if (i in v.indices && v[i].ok) { s += v[i]; n++ } }; return if (n == 0) NA else s / n }
    val fronts: List<FrontState> = c.fronts.mapNotNull { f -> val v = row(f.key) ?: return@mapNotNull null; val s = S.entries.firstOrNull { it.name == f.key }; val t = a.trackers.firstOrNull { "own:" + it.id == f.key }; val h = f.key.removePrefix("habit:").toIntOrNull(); val share = h != null || v.filter { it.ok }.let { l -> t != null && l.isNotEmpty() && l.all { it == 0.0 || it == 1.0 } && f.target <= 1 }
        val before = mean(v, c.start - 30..c.start - 1); val base = if (before.ok) before else if (h != null) 0.0 else mean(v, c.start..c.start + 4); val now = mean(v, max(c.start, today - 9)..today)
        FrontState(f, if (h != null) a.habitName(h, today).ifBlank { "Habit" } else t?.name ?: s!!.label, if (h != null) Cat.HABITS else s?.cat ?: Cat.HEALTH, share, s, DoubleArray(max(0, today - c.start + 1)) { i -> v.getOrElse(c.start + i - e.first) { NA } }, base, now, if (base.ok && abs(f.target - base) > 1e-9) f.target > base else s?.dir != -1) }
    /** What a day has to reach. It starts where you were and moves to the target over the first two thirds, so it never asks for everything at once. */
    fun line(f: FrontState, i: Int): Double = if (f.share) 1.0 else if (!f.base.ok) f.front.target else f.base + (f.front.target - f.base) * min(1.0, (i + 1) / (c.days * .66))
    fun hit(f: FrontState, i: Int): Boolean? = f.days.getOrNull(i)?.takeIf { it.ok }?.let { v -> val l = line(f, i); if (f.up) v >= l - 1e-9 else v <= l + 1e-9 }
    private val held = a.held(c.id).filterValues { it.since <= today }.mapValues { (_, h) -> Held(h.since, h.days.filter { it <= today }.toSet()) }; /** Your own stages. */ val own = a.ownIdeas(c.id); val ideas: List<IdeaState> = run { val every = c.ideas + own; val done = every.filter { (held[it.id]?.days?.size ?: 0) >= it.days }.map { it.id }.toSet(); every.map { q -> val h = held[q.id]; IdeaState(q, if (q.id in done) Stand.DONE else if (h != null) Stand.ACTIVE else if (q.after.isEmpty() || (if (q.all) q.after.all { it in done } else q.after.any { it in done })) Stand.OPEN else Stand.LOCKED, h) } }
    /** Only the ones on the tree. */ val tree get() = ideas.filter { it.idea.x >= 0 }; val ready get() = ideas.count { it.stand == Stand.DONE }; val atWork get() = ideas.filter { it.stand == Stand.ACTIVE }
    /** How many ideas can be at work at once: one at first, two after two are done, three after five. */ val slots get() = if (ready >= 5) 3 else if (ready >= 2) 2 else 1
    /** How a day went: true when at least half of the fronts that have a value reached the line. null without any value. */
    val won: List<Boolean?> = List(day.coerceAtMost((today - c.start + 1).coerceAtLeast(0))) { i -> val l = fronts.mapNotNull { hit(it, i) }; val ideaHeld = held.values.any { c.start + i in it.days }; if (l.isEmpty()) (if (ideaHeld) true else null) else l.count { it } * 2 >= l.size && l.any { it } || ideaHeld && l.count { it } * 3 >= l.size }
    val wins = won.count { it == true }; val run: Int = won.let { l -> var n = 0; var i = l.size - 1; if (i >= 0 && l[i] == null && today == sn.today) i--; while (i >= 0 && l[i] == true) { n++; i-- }; n }; val best: Int = won.fold(0 to 0) { (b, n), x -> val m = if (x == true) n + 1 else 0; max(b, m) to m }.first
    /** The three parts of the ground: what moved, what was learned, and how many days were won. */
    val moved = if (fronts.isEmpty()) 0.0 else fronts.sumOf { it.done } / fronts.size; private val plan = min(c.ideas.size, max(3, c.days / 8)); /** Stages that count as all of them, for a flight this long. */ val stages get() = plan; val learned = min(1.0, ready.toDouble() / plan); val shown = min(1.0, wins / (c.days * .8))
    val ground = .5 * moved + .3 * learned + .2 * shown
    /** How far that is, in kilometres. */ val km get() = c.goal.km * ground
    /** The formula with today's numbers. */ val formula get() = "50% \u00B7 ${"%.2f".format(moved)} + 30% \u00B7 ${"%.2f".format(learned)} + 20% \u00B7 ${"%.2f".format(shown)} = ${Fmt.pct(ground)}"
    val act get() = if (c.over != null || due) Act.OVER else (day.toDouble() / c.days).let { if (it <= .2) Act.LANDING else if (it <= .5) Act.ADVANCE else if (it <= .8) Act.SIEGE else Act.FINALE }
    val verdict get() = verdictOf(ground); /** How that is called on this flight. */ val height get() = c.goal.named(verdict)
    val decrees = a.decrees(c.id); val notes = a.fieldNotes(c.id)
    /** What followed a change. It says what came after, not what caused it. */ fun echo(d: Decree): List<Echo> = fronts.mapNotNull { f -> val v = row(f.front.key) ?: return@mapNotNull null; val b = mean(v, d.day - 10..d.day - 1); val r = d.day..min(today, d.day + 20); val n = r.count { v.getOrElse(it - e.first) { NA }.ok }; val z = mean(v, r); if (n < 4 || !b.ok || !z.ok) null else Echo(f, b, z, n) }
    /** Altitude at the end of every day so far. */ val history: DoubleArray by lazy { DoubleArray(day) { i -> if (i == day - 1) ground else Campaign(sn, c, c.start + i).ground } }
    /** What this pace adds in a day, from the last ten. */ val pace: Double by lazy { val l = history.takeLast(10); if (l.size < 5) NA else l.indices.let { ix -> val mx = ix.average(); val my = l.average(); ix.sumOf { (it - mx) * (l[it] - my) } / ix.sumOf { (it - mx) * (it - mx) } } }
    /** Where that leads by the last day, or [NA] in the first week. */ val ahead: Double by lazy { if (day < 7 || !pace.ok || c.over != null) NA else (ground + max(0.0, pace) * (c.days - day) * .85).coerceIn(0.0, 1.0) }
    /** The next height with a name: what it is called, where it lies, and the day it is reached at this pace. */ val next: Triple<Verdict, Double, Int?>? by lazy { Verdict.entries.reversed().firstOrNull { !reached(ground, it.at) }?.let { v -> Triple(v, v.at, if (pace.ok && pace > .0005) ceil((v.at - ground) / pace).toInt().takeIf { it < 400 }?.let { today + it } else null) } }
    /** After a lost day: a word, not a sermon. */ val stumble get() = won.size >= 2 && won.dropLast(if (won.last() == null && today == sn.today) 1 else 0).lastOrNull() == false
    /** Morale on days that burned well against the others, once there are three of each. */ val spirit: Pair<Double, Double>? by lazy { val l = notes.filter { it.morale > 0 }.mapNotNull { n -> won.getOrNull(n.day - c.start)?.let { it to n.morale } }; val x = l.filter { it.first }.map { it.second }; val y = l.filter { !it.first }.map { it.second }; if (x.size < 3 || y.size < 3) null else x.average() to y.average() }
    /** The change after which an engine moved most, measured against how far it has to go. */ val bestChange: Pair<Decree, Echo>? by lazy { decrees.flatMap { d -> echo(d).filter { it.good }.map { d to it } }.maxByOrNull { (_, x) -> abs(x.after - x.before) / max(1e-9, abs(x.front.front.target - (x.front.base.takeIf { it.ok } ?: x.before))) } }
    /** Every full week, the newest first. */ val reports: List<Report> by lazy { (1..day / 7).map { w -> val from = c.start + (w - 1) * 7; val to = from + 6; val a0 = if (w == 1) 0.0 else history[(w - 1) * 7 - 1]; val a1 = history[w * 7 - 1]; val m = fronts.mapNotNull { f -> val v = row(f.front.key) ?: return@mapNotNull null; val p = if (w == 1) f.base else mean(v, from - 7..from - 1); val q = mean(v, from..to); if (!p.ok || !q.ok) null else Triple(f, p, q) }.maxByOrNull { (f, p, q) -> (if (f.up) q - p else p - q) / max(1e-9, abs(f.front.target - (f.base.takeIf { it.ok } ?: p))) }
        Report(w, from, to, won.subList((w - 1) * 7, min(won.size, w * 7)).count { it == true }, 7, a1, a1 - a0, m?.takeIf { (f, p, q) -> if (f.up) q > p else q < p }, held.values.sumOf { h -> h.days.count { it in from..to } }, decrees.count { it.day in from..to }, notes.filter { it.day in from..to && it.morale > 0 }.let { l -> if (l.isEmpty()) NA else l.sumOf { it.morale }.toDouble() / l.size }) }.reversed() }
    /** Sixteen things worth sewing onto a jacket. */ val patches: List<Patch> by lazy { val runs = IntArray(won.size); won.forEachIndexed { i, x -> runs[i] = if (x == true) (if (i > 0) runs[i - 1] else 0) + 1 else 0 }; fun run(n: Int) = runs.indexOfFirst { it >= n }.takeIf { it >= 0 }?.let { c.start + it }
        fun high(x: Double) = history.indexOfFirst { reached(it, x) }.takeIf { it >= 0 }?.let { c.start + it }
        val ends = ideas.filter { it.stand == Stand.DONE }.map { q -> q.held!!.days.sorted()[q.idea.days - 1] }.sorted(); val lost = won.indices.firstOrNull { i -> i >= 2 && won[i] == true && won[i - 1] == false && won[i - 2] == false }; val every = (0 until won.size).firstOrNull { i -> fronts.size >= 2 && fronts.all { hit(it, i) == true } }
        listOf(Patch("burn", "Ignition", "The first good burn", "fire", run(1)), Patch("run3", "Three in a row", "Three good burns in a row", "fire", run(3)), Patch("stage", "One small step", "The first stage is done", "stage", ends.getOrNull(0)), Patch("all", "All engines go", "Every engine reached its line on the same day", "rocket", every?.let { c.start + it }), Patch("back", "Houston, we're fine", "A good burn right after two lost days", "repair", lost?.let { c.start + it }), Patch("corr", "Navigator", "Three course corrections", "compass", decrees.getOrNull(2)?.day), Patch("run7", "A week of fire", "Seven good burns in a row", "fire", run(7)), Patch("log", "Dear diary", "Seven entries in the flight log", "log", notes.filter { it.text.isNotBlank() }.getOrNull(6)?.day),
            Patch("earth", if (c.goal == Goal.MOON) "In orbit" else c.goal.names[2], if (c.goal == Goal.MOON) "Reach the orbit of the Earth" else "Reach 40% of the way", "earth", high(.4)), Patch("half", "Point of no return", "Half of the flight is behind you", "time", (c.start + c.days / 2).takeIf { today >= it }), Patch("own", "Home-made", "Finish a stage of your own", "stage", ideas.filter { it.idea.x < 0 && it.stand == Stand.DONE }.minOfOrNull { q -> q.held!!.days.sorted()[q.idea.days - 1] }), Patch("five", "Five stages away", "Five stages are done", "stage", ends.getOrNull(4)), Patch("lunar", c.goal.names[1], if (c.goal == Goal.MOON) "Reach the orbit of the Moon" else "Reach 65% of the way", "moon", high(.65)), Patch("run14", "Eternal flame", "Fourteen good burns in a row", "fire", run(14)), Patch("engine", "Full thrust", "An engine arrives at its target", "rocket", if (fronts.any { it.done >= 1 && it.now.ok } && day >= 7) (0 until day).firstOrNull { i -> i >= 6 && Campaign(sn, c, c.start + i).fronts.any { it.done >= 1 } }?.let { c.start + it } else null), Patch("moon", if (c.goal == Goal.MOON) "The Eagle has landed" else c.goal.names[0], if (c.goal == Goal.MOON) "Reach the Moon" else "Reach 85% of the way", "moon", high(.85))) }
    val prompt get() = PROMPTS[Math.floorMod(c.start * 3 + day, PROMPTS.size)]
    /** Points for the level once it is over. */ val worth get() = if (c.over == null) 0 else when (verdict) { Verdict.LEGEND -> 6; Verdict.WON -> 4; Verdict.HELD -> 2; Verdict.TRIED -> 1 } * min(day, c.days)
    companion object {
        /** What a front could aim for: the best fifth of your last 60 days, or a share for habits. */ fun suggest(sn: Snap, key: String): Double? { val e = sn.e; if (key.startsWith("habit:")) return .85; val s = S.entries.firstOrNull { it.name == key }; val v = if (s != null) e[s] else sn.data.trackers.firstOrNull { "own:" + it.id == key }?.let { e.own(it) } ?: return null; val l = (max(0, e.ti - 59)..e.ti).map { v[it] }.filter { it.ok }.sorted(); if (l.size < 5) return s?.let(::goalFor)?.let { g -> e.goal(g).lastOrNull()?.takeIf { it.ok }?.let { x -> if (g == G.BED || g == G.WAKE) (x / 60).let { h -> if (g == G.BED && h < 12) h + 24 else h } else x } }
            val down = s?.dir == -1 || s == S.WAKE || s == S.WEIGHT; val q = l[((l.size - 1) * if (down) .2 else .8).roundToInt()]; return if (l.all { it == 0.0 || it == 1.0 }) .8 else q }
        private fun goalFor(s: S): String? = mapOf(S.SLEEP to G.SLEEP_MIN, S.BED to G.BED, S.WAKE to G.WAKE, S.STEPS to G.STEPS, S.EXER to G.EXER, S.PROTEIN to G.PROTEIN, S.WATER to G.WATER, S.KCAL to G.KCAL, S.WEIGHT to G.WEIGHT, S.FOCUS to G.FOCUS, S.PROD to G.PROD, S.MOOD to G.MOOD, S.SOCIAL to G.SOCIAL, S.PHONE to G.PHONE)[s]
        /** Everything that can be a front right now. */ fun choices(sn: Snap): List<Pair<String, String>> { val a = sn.data; val l = listOf(S.SLEEP, S.BED, S.WAKE, S.STEPS, S.EXER, S.RUN, S.WEIGHT, S.PROTEIN, S.WATER, S.KCAL, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.SCREEN, S.PHONE, S.PC, S.COUNTER, S.SPENT, S.IMPULSE, S.LIFE); return l.filter { (it.cat == null || it.cat in sn.e.cats) && a.shows(it) }.map { it.name to it.label } + (0 until HABIT_SLOTS).filter { a.on(Cat.HABITS) && a.habitName(it, sn.today).isNotBlank() }.map { "habit:$it" to a.habitName(it, sn.today) } + a.trackers.filter { !it.off }.map { "own:" + it.id to it.name } } } }
fun Snap.campaign(): Campaign? = data.conquest()?.let { Campaign(this, it) }

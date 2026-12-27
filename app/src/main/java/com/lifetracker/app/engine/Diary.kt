package com.lifetracker.app.engine

import kotlin.math.*

/** The journal: words you mark with #, questions worth answering, and what the notes have in common. */
object Diary {
    const val LONG = 10000
    private val TAG = Regex("""(?<![\p{L}\p{N}_#])#([\p{L}\p{N}_]{2,30})""")
    fun tags(s: String): List<String> = TAG.findAll(s).map { it.groupValues[1].lowercase() }.filter { t -> t.any { it.isLetter() } }.distinct().toList()
    fun words(s: String) = Regex("""[\p{L}\p{N}][\p{L}\p{N}'’\-]*""").findAll(s).count()

    val QUESTIONS = listOf("What was the best moment of today?", "What made you laugh?", "Who did you enjoy talking to?", "What are you grateful for today?", "What did you learn?", "What was harder than it should have been?", "What would you do differently?", "What are you looking forward to?", "What do you want to remember about today in a year?", "What took up most of your thoughts?", "What did you do just for yourself?", "What are you proud of, however small?", "What can wait until tomorrow?", "What surprised you?", "What drained you, and what gave you energy?", "What did you put off, and why?", "What would make tomorrow a good day?", "Which song, film or book belongs to today?", "What did you eat that was worth it?", "What would you tell a friend who had this day?")
    /** Up to three questions for a day. What happened that day comes first. */
    fun ask(e: Engine, d: Int, turn: Int = 0): List<String> { val i = e.idx(d); val l = e.data.days[d] ?: DayLog(); val own = buildList { fun v(s: S) = if (i in 0 until e.n) e[s][i] else NA
        l.mood?.let { if (it >= 8) add("What made today this good?") else if (it <= 4) add("What weighed on you today?") }
        if (v(S.SLEEP).let { it.ok && it < 6 }) add("What kept you up last night?")
        if (l.workouts.isNotEmpty() || l.run) add("How did the workout feel?")
        l.social?.let { if (it >= 8) add("Who made today warmer?") else if (it <= 3) add("Who would you like to hear from?") }
        l.prod?.let { if (it >= 8) add("What helped you get so much done?") }
        if (v(S.SCREEN).let { it.ok && i in 0 until e.n && e.screenLimit[i].ok && it > e.screenLimit[i] * 1.3 }) add("What were you looking for on the screen?") }
        val n = QUESTIONS.size; val g = List(3) { k -> QUESTIONS[Math.floorMod(d * 7 + (turn * 3 + k), n)] }; val mine = if (turn == 0) own.take(2) else emptyList(); return (mine + g).take(3) }

    class Entry(val day: Int, val text: String, val tags: List<String>, val mood: Double?)
    class Theme(val tag: String, val n: Int, val mood: Double)
    fun entries(d: AppData): List<Entry> = d.days.filter { it.value.note.isNotBlank() }.map { (k, l) -> Entry(k, l.note.trim(), tags(l.note), l.mood) }.sortedByDescending { it.day }
    /** Days in a row with a note, up to today or yesterday. */
    fun streak(l: List<Entry>, today: Int): Int { val s = l.mapTo(HashSet()) { it.day }; var d = if (today in s) today else today - 1; var n = 0; while (d in s) { n++; d-- }; return n }
    /** Tags by how often they appear, with the mood on those days once there are three. */
    fun themes(l: List<Entry>): List<Theme> = l.flatMap { x -> x.tags.map { it to x } }.groupBy({ it.first }, { it.second }).map { (t, v) -> val m = v.mapNotNull { it.mood }; Theme(t, v.size, if (m.size >= 3) m.average() else NA) }.sortedWith(compareByDescending<Theme> { it.n }.thenBy { it.tag })
    /** An entry from exactly a year, half a year or a month ago. */
    fun back(l: List<Entry>, today: Int): Pair<String, Entry>? { val t = today.date(); val by = l.associateBy { it.day }; return listOf("A year ago today" to t.minusYears(1), "Half a year ago today" to t.minusMonths(6), "A month ago today" to t.minusMonths(1)).firstNotNullOfOrNull { (n, d) -> by[d.ep()]?.let { n to it } } }
    /** A page to open at random, never the one on screen before and not from the last week while there are older ones. */
    fun random(l: List<Entry>, today: Int, not: Int? = null, r: kotlin.random.Random = kotlin.random.Random): Entry? { val far = l.filter { it.day <= today - 7 && it.day != not }; return far.ifEmpty { l.filter { it.day != not } }.ifEmpty { l }.randomOrNull(r) }
    class Book(val notes: Int, val words: Int, val average: Int, val longest: Entry, val longestWords: Int, /** Most notes in a row, ever. */ val best: Int, /** 1 to 7, once there are ten notes. */ val weekday: Int?)
    fun book(l: List<Entry>): Book? { if (l.isEmpty()) return null; val w = l.map { words(it.text) }; val k = w.indices.maxBy { w[it] }; var best = 0; var run = 0; var last = Int.MIN_VALUE; for (x in l.asReversed()) { run = if (x.day == last + 1) run + 1 else 1; last = x.day; best = max(best, run) }
        return Book(l.size, w.sum(), (w.sum().toDouble() / l.size).roundToInt(), l[k], w[k], best, if (l.size < 10) null else l.groupingBy { Fmt.wd(it.day) }.eachCount().maxWithOrNull(compareBy({ it.value }, { -it.key }))?.key) }
    /** Notes as plain text, oldest first, to keep or print. */
    fun text(l: List<Entry>, line: (Entry) -> String): String = l.sortedBy { it.day }.joinToString("\n\n\n") { line(it) + "\n\n" + it.text } + "\n"
}

package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Moonshot's focus trees. A mission is a tree of twenty and more things to take on, one at a time. Each takes a number of held days and then changes the rest of the
 * flight. Two schools of thought shut each other out, so nobody can have everything. The trees themselves are plain text in Trees.kt; here is how they are read.
 */

/** A condition that is read from the log. T: on target on [n] of the last [m] days. A: better than before the flight. V: within [x] of each other. L: days logged. W: only before a weekend. K: focuses done. R: held days in a row. */
class Term(val kind: Char, val stat: S?, val n: Int, val m: Int, val x: Double = 0.0) {
    fun text(ease: Int = 0): String = when (kind) { 'T' -> "${stat!!.label} on target on ${max(1, n - ease)} of the last $m days"; 'A' -> "${stat!!.label} better than before the flight, over the last $m days"; 'V' -> "${stat!!.label} within ${if (stat == S.BED || stat == S.WAKE) "${(x * 60).roundToInt()} minutes" else Fmt.trim(x)} on ${max(2, n - ease)} of the last $m days"
        'L' -> "$n of the last $m days logged"; 'W' -> "Only from Wednesday to Saturday"; 'K' -> "${max(2, n - ease)} focuses finished"; else -> "${max(2, n - ease)} held days in a row" }
    companion object { fun of(s: String): Term { val p = s.split(','); return when (p[0]) { "T" -> Term('T', S.valueOf(p[1]), p[2].toInt(), p[3].toInt()); "A" -> Term('A', S.valueOf(p[1]), 0, p[2].toInt()); "V" -> Term('V', S.valueOf(p[1]), p[2].toInt(), p[3].toInt(), p[4].toDouble()); "L" -> Term('L', null, p[1].toInt(), p[2].toInt()); "W" -> Term('W', null, 0, 0); "K" -> Term('K', null, p[1].toInt(), 0); else -> Term('R', null, p[1].toInt(), 0) } } } }
/** What a finished focus does from then on, for as long as it is kept. */
class Perk(val kind: String, val to: String, val n: Int, val stat: S?) {
    /** Said in words, made from what it really does. [name] turns an id into the name of a focus or a line. */
    fun text(name: (String) -> String): String = when (kind) { "c" -> name(to).let { q -> if (to.length == 1) (if (n == 1) "Everything on the $q takes a day less" else "Everything on the $q takes $n days less") else if (n == 1) "\u201C$q\u201D takes a day less" else "\u201C$q\u201D takes $n days less" }
        "ce" -> if (n == 1) "Every ending takes a day less" else "Every ending takes $n days less"; "fr" -> if (n == 1) "One missed day a week costs nothing" else "$n missed days a week cost nothing"; "sv" -> "When you switch, a focus keeps all its days"; "ca" -> if (n == 1) "Every other focus takes a day less" else "Every other focus takes $n days less"
        "kp" -> "What you keep may slip once more a week before it fades"; "wd" -> "Conditions ask for one day less"; "sh" -> "A new chart: your ${stat!!.label.lowercase()} on held days and on the others"; "pt" -> "$n% more points for the landing"; "bk" -> "Gives back the days the bad stretch took"; else -> "" }
    companion object { fun of(s: String): Perk { val p = s.split(','); return when (p[0]) { "c" -> Perk("c", p[1], p[2].toInt(), null); "sh" -> Perk("sh", "", 0, S.valueOf(p[1])); else -> Perk(p[0], "", p.getOrNull(1)?.toInt() ?: 1, null) } } } }
/** One focus. [all]: needs all of these. [any]: as many of these as [many] says, usually one. [not]: shuts these out. [path]: one of the big choices. [port]: where the short flight to orbit may end. [auto]: a number that answers for it when it is logged. [side]: the end of a side line. [mars]: only on the longest flights. [hard]: what it asks for on higher tiers. */
class Focal(val id: String, val line: String, val x: Double, val y: Double, val days: Int, val icon: String, val all: List<String>, val any: List<String>, val not: List<String>, val gate: Term?, val skip: Term?, val auto: S?, val perks: List<Perk>, val tier: Int, val hidden: Boolean, val side: Boolean, val mars: Boolean, val title: String, private val order: String, val why: String, private val hard: Map<Int, String> = emptyMap(), val ending: Boolean = false, val many: Int = 1, val path: Boolean = false, val port: Boolean = false) {
    /** What it asks for every day. */ fun text(g: Grade): String = (g.n downTo 2).firstNotNullOfOrNull { hard[it] } ?: order
        val texts get() = listOf(order) + hard.values
    /** One of the big choices: it shuts others out for the whole flight. */ val doctrine get() = path
    fun with(all: List<String> = this.all, any: List<String> = this.any, y: Double = this.y, hard: Map<Int, String> = this.hard, ending: Boolean = this.ending) = Focal(id, line, x, y, days, icon, all, any, not, gate, skip, auto, perks, tier, hidden, side, mars, title, order, why, hard, ending, min(many, max(1, any.size)), path, port) }
/** A branch of the tree with its colour. */ class TreeLine(val id: String, val label: String, val tone: Long)
/** Something that happens on the way, with a decision. */ class Signal(val id: String, val after: String, val title: String, val text: String, val options: List<Choice>)
/** An answer. bet: hold the next [n] days and win [g], miss one and lose one. rest: [n] days off. dbl: the next held day counts twice. hid: opens the hidden focus. lit: everything you keep burns again. none: nothing. */ class Choice(val text: String, val kind: String, val n: Int, val g: Int) {
    val what get() = when (kind) { "bet" -> "Hold the next $n days: +$g. Miss one: −1"; "rest" -> if (n == 1) "Tomorrow is off. It costs nothing and brings nothing" else "The next $n days are off. They cost nothing and bring nothing"; "dbl" -> "Your next held day counts twice"; "hid" -> "Opens a hidden focus"; "lit" -> "Everything you keep burns again"; else -> "Nothing changes" } }
/** The tree of one mission with all its tiers. */
class Tree(val plot: String, val rails: List<TreeLine>, val all: List<Focal>, val signal: Signal, private val names: Map<String, String>, /** What the tree looks like, in two words, and how to read it. */ val shape: String = "", val how: String = "") {
    /** What an ending is called. The hardest tier has names of its own. */ fun ending(id: String, g: Grade): String = (if (g == Grade.THREE) names["$id@3"] else null) ?: names[id] ?: PORT.title
    val endings: List<Pair<String, String>> get() = names.toList(); val asked get() = all.flatMap { q -> listOf(q.title, q.why) + q.texts } + rails.map { it.label } + names.values + signal.title + signal.text + signal.options.map { it.text } + listOf(shape, how).filter { it.isNotEmpty() }
    fun rail(id: String) = rails.firstOrNull { it.id == id } ?: rails[0]
    /** The tree as it is on a flight to [g] on [h]. Rows are closed up where a tier leaves gaps. */
    fun at(g: Goal, h: Grade): List<Focal> { var l = all.filter { it.tier <= h.n && (g == Goal.MARS || !it.mars) }; if (g == Goal.ORBIT) { val ports = l.filter { it.port }; val deep = ports.maxOfOrNull { it.y } ?: 2.0; l = l.filter { it.y <= deep && !it.hidden } + all.filter { it.hidden }; val a = ports.ifEmpty { l.filter { q -> q.y == 2.0 && q.all.any { b -> l.firstOrNull { it.id == b }?.doctrine == true } } }; l = l + Focal(PORT.id, l[0].line, a.map { it.x }.average(), deep + 1, PORT.days, PORT.icon, emptyList(), a.map { it.id }, emptyList(), null, null, null, emptyList(), 1, false, false, false, PORT.title, PORT.texts[0], PORT.why, emptyMap(), true) }
        val ids = l.map { it.id }.toSet(); val rows = l.filter { !it.hidden }.map { it.y }.distinct().sorted(); return l.map { q -> q.with(q.all.filter { it in ids }, q.any.filter { it in ids }, if (q.hidden) rows.size.toDouble() - .5 else rows.indexOf(q.y).toDouble()) } }
    companion object { private val TONES = listOf(0xFFC8D3E2, 0xFFA98BFF, 0xFFFFC24B, 0xFF3ECF8E, 0xFF4DB8FF, 0xFFFF7A59, 0xFFFF8FC7, 0xFF9BE564)
        val PORT = Focal("port", "R", 0.0, 3.0, 4, "flag", emptyList(), emptyList(), emptyList(), null, null, null, emptyList(), 1, false, false, false, "All of it on one day", "Do everything you have learned on this flight on the same day.", "One thing is easy to hold. This shows you how it feels when they belong together.")
        /** The tree [s] on the ground plan it had before, one row for each focus. */
        fun read(plot: String, s: String, plan: List<String>): Tree { val rows = s.trim().lines(); val by = rows.filter { it[0].isLetterOrDigit() }.associateBy { it.substringBefore(' ') }; fun tie(t: String) = t[0] in "+/!" || t.startsWith("n:") || t in TIES
            val old = plan.map { r -> val w = r.split(' '); val (head, text) = by.getValue(w[0]).split(" | ", limit = 2); val now = head.split(' '); (w.take(5) + now[5] + now.drop(6).filter { !tie(it) } + w.drop(5)).joinToString(" ") + " | " + text }
            return read(plot, (rows.filter { !it[0].isLetterOrDigit() && it[0] != '=' } + old).joinToString("\n")) }
        private val TIES = setOf("path", "minor", "o", "side", "m")
        fun read(plot: String, s: String): Tree { val rails = ArrayList<TreeLine>(); val l = ArrayList<Focal>(); val names = LinkedHashMap<String, String>(); val hard = HashMap<String, MutableMap<Int, String>>(); var sig: Signal? = null; var shape = ""; var how = ""
            for (row in s.trim().lines()) { val t = row.trim(); if (t.isEmpty()) continue; val p = t.split('|').map { it.trim() }
                when (t[0]) { '=' -> { shape = p[0].drop(1).trim(); how = p[1] }; '~' -> p.forEachIndexed { i, x -> x.removePrefix("~").trim().let { rails += TreeLine(it.substringBefore(' '), it.substringAfter(' '), TONES[i]) } }; '>' -> names[p[0].drop(1).trim()] = p[1]; '^' -> hard.getOrPut(p[0].drop(2).trim()) { HashMap() }[p[0][1].digitToInt()] = p[1]
                    '!' -> sig = Signal("own", p[0].drop(1).trim(), p[1], p[2], p.drop(3).map { o -> val c = o.substringAfterLast('>').split(','); Choice(o.substringBeforeLast('>').trim(), c[0], c.getOrNull(1)?.toInt() ?: 1, c.getOrNull(2)?.toInt() ?: 1) })
                    else -> { val w = p[0].split(' ').filter { it.isNotEmpty() }; val k = w.drop(6); fun of(a: Char) = k.filter { it[0] == a && it.length > 1 && it.getOrNull(1) != ':' }.map { it.drop(1) }
        fun mod(a: String) = k.filter { it.startsWith("$a:") }.map { it.drop(2) }
                        l += Focal(w[0], w[1], w[2].toDouble(), w[3].toDouble(), w[4].toInt(), w[5], of('+'), of('/'), of('!'), mod("g").firstOrNull()?.let(Term::of), mod("s").firstOrNull()?.let(Term::of), mod("a").firstOrNull()?.let { S.valueOf(it) }, mod("e").map(Perk::of), if ("t3" in k) 3 else if ("t2" in k) 2 else 1, "h" in k, "side" in k, "m" in k, p[1], p[2], p[3], many = mod("n").firstOrNull()?.toInt() ?: 1, path = "path" in k || of('!').isNotEmpty() && w[3] == "1" && "minor" !in k, port = "o" in k) } } }
            return Tree(plot, rails, l.map { it.with(hard = hard[it.id] ?: emptyMap(), ending = it.id in names) }, sig!!, names, shape, how) } } }

/** What belongs to each side of a choice: the focuses nobody reaches without it. */
fun territories(l: List<Focal>): Map<String, Set<String>> { fun live(bar: String?): Set<String> { val ok = HashSet<String>(); for (q in l.sortedBy { it.y }) if (q.id != bar && ok.containsAll(q.all) && (q.any.isEmpty() || q.any.count { it in ok } >= q.many)) ok += q.id; return ok }
    val all = live(null); return l.filter { it.not.isNotEmpty() }.associate { it.id to all - live(it.id) } }
/** The lines worth drawing: what a focus needs, without what those needs already ask for themselves. First all of these, then some of those. */
fun lines(l: List<Focal>): Map<String, Pair<List<String>, List<String>>> { val by = l.associateBy { it.id }; val deep = HashMap<String, Set<String>>()
    fun under(id: String): Set<String> = deep.getOrPut(id) { val q = by[id] ?: return@getOrPut emptySet(); val s = HashSet<String>(); (q.all + if (q.any.size == q.many) q.any else emptyList()).forEach { s += it; s += under(it) }; s }
    return l.associate { q -> val far = q.all.flatMap { under(it) }.toSet(); val some = if (q.many == 1 && q.any.isNotEmpty() && (far + q.all).any { b -> b in q.any || by[b]?.let { it.many == 1 && it.any.toSet() == q.any.toSet() } == true }) emptyList() else q.any; q.id to (q.all.filter { it !in far } to some) } }

/** A tree laid out for one flight: what a landing needs and how long everything takes, so that every length and tier asks for the same share of its days. */
class Chart(val all: List<Focal>, /** One of each of these. */ val need: List<List<String>>, val k: Double) { val by = all.associateBy { it.id }
    private val cuts = all.flatMap { q -> q.perks.filter { it.kind == "c" || it.kind == "ce" || it.kind == "ca" }.map { q.id to it } }
    /** Held days [q] takes, with [lit] being what helps. */ fun len(q: Focal, lit: Set<String>): Int { var n = (q.days * k).roundToInt(); for ((id, b) in cuts) if (id in lit && id != q.id && (b.kind == "ca" || b.kind == "ce" && q.ending || b.to == q.id || b.to == q.line && b.to.length == 1)) n -= max(1, (b.n * min(1.0, k)).roundToInt()); return max(2, n) }
    /** Sets of focuses of which only one can be taken. */ private val groups: List<List<String>> = ArrayList<List<String>>().also { l -> val put = HashSet<String>(); for (q in all) if (q.not.isNotEmpty() && q.id !in put) { val g = (listOf(q.id) + q.not).filter { it in by }; put += g; if (g.size > 1) l += g } }; private val seen = HashMap<Set<String>, Pair<List<Focal>, Int>?>()
    /** The shortest way from [done] to the landing, in a good order, with the days it takes. null when it can't be reached any more. */
    fun way(done: Set<String>, need: List<List<String>> = this.need): Pair<List<Focal>, Int>? = if (need === this.need) synchronized(seen) { seen.getOrPut(done.toSet()) { find(done, need) } } else find(done, need)
    private fun find(done: Set<String>, need: List<List<String>>): Pair<List<Focal>, Int>? { val open = groups.filter { g -> g.none { it in done } }; val shut = groups.filter { g -> g.any { it in done } }.flatMap { g -> g.filter { it !in done } }.toSet(); val turns = open.fold(1) { n, g -> n * g.size }; var best: Pair<List<Focal>, Int>? = null
        for (m in 0 until turns) { var k = m; val bar = shut + open.flatMap { g -> val take = g[k % g.size]; k /= g.size; g.filter { it != take } }; val memo = HashMap<String, Set<String>?>()
            fun size(l: Set<String>) = l.sumOf { by.getValue(it).days }
            fun reach(id: String): Set<String>? { if (id in done) return emptySet(); if (id in bar) return null; if (id in memo) return memo[id]; val q = by[id] ?: return null; memo[id] = null; val s = HashSet<String>(); for (b in q.all) s += reach(b) ?: return null; while (q.any.isNotEmpty() && q.any.count { it in done || it in s } < q.many) s += q.any.filter { it !in done && it !in s }.mapNotNull { reach(it) }.minByOrNull { size(it - s) } ?: return null; s += id; memo[id] = s; return s }
            val all = HashSet<String>(); var ok = true; for (g in need) { if (g.any { it in done || it in all }) continue; val x = g.mapNotNull { reach(it) }.minByOrNull { size(it - all) }; if (x == null) { ok = false; break }; all += x }; if (!ok) continue
            val have = done.toMutableSet(); val left = all.map { by.getValue(it) }.toMutableList(); val out = ArrayList<Focal>(); var n = 0
            while (left.isNotEmpty()) { val free = left.filter { q -> q.all.all { it in have } && (q.any.isEmpty() || q.any.count { it in have } >= q.many) }; val q = free.minWithOrNull(compareBy({ x -> if (cuts.any { (id, b) -> id == x.id && left.any { it.id != x.id && (b.kind == "ca" || it.id == b.to || it.line == b.to || b.kind == "ce" && it.ending) } }) 0 else 1 }, { it.y }, { it.days })) ?: break; n += len(q, have); have += q.id; left -= q; out += q }
            if (best == null || n < best.second) best = out to n }
        return best }
    companion object { private val made = java.util.concurrent.ConcurrentHashMap<String, Chart>()
        /** Held days a tier asks for, out of all days. */ private val SHARE = mapOf(Grade.ONE to .62, Grade.TWO to .75, Grade.THREE to .86)
        fun needs(l: List<Focal>, g: Goal, days: Int): List<List<String>> { val side = l.filter { it.side }.map { it.id }; val ends = l.filter { it.ending && (g != Goal.MARS || it.mars) }.map { it.id }; return listOf(ends) + (if (g == Goal.ORBIT || side.isEmpty()) emptyList() else if (g == Goal.MOON) (if (days >= 90) side.map { listOf(it) } else if (days >= 60) listOf(side) else emptyList()) else if (days >= 150) side.map { listOf(it) } else emptyList()) }
        fun of(plot: String, g: Goal, h: Grade, days: Int, old: Boolean = false): Chart = made.getOrPut("$plot$g$h$days$old") { val l = (if (old) OLD_TREES else TREES).getValue(plot).at(g, h); val need = needs(l, g, days); val want = (days * SHARE.getValue(h)).roundToInt(); var a = .3; var b = 6.0; repeat(16) { val m = (a + b) / 2; if (Chart(l, need, m).way(emptySet())!!.second > want) b = m else a = m }; Chart(l, need, a) } } }

// ---------- what is stored ----------
/** The focus taken on a day. */ fun AppData.aims(id: String): Map<Int, String> = prefs.filterKeys { it.startsWith("cqs:$id:") }.mapNotNull { (k, v) -> k.substringAfterLast(':').toIntOrNull()?.let { it to v } }.toMap()
/** Takes a focus on [day]. The one before keeps some of its days. */ fun AppData.aim(id: String, focal: String, day: Int): AppData = copy(prefs = prefs + ("cqs:$id:$day" to focal))
/** Answers about what you keep: which one, and whether it still holds. */ fun AppData.kept(id: String): Map<Int, Pair<String, Boolean>> = prefs.filterKeys { it.startsWith("cqk:$id:") }.mapNotNull { (k, v) -> k.substringAfterLast(':').toIntOrNull()?.let { it to (v.substringBefore('|') to v.endsWith("|1")) } }.toMap()
fun AppData.keep(id: String, focal: String, day: Int, yes: Boolean): AppData = copy(prefs = prefs + ("cqk:$id:$day" to "$focal|${if (yes) 1 else 0}"))
fun AppData.answers(id: String): Map<String, Pair<Int, Int>> = prefs.filterKeys { it.startsWith("cqe:$id:") }.mapNotNull { (k, v) -> val d = v.substringBefore('|').toIntOrNull(); val o = v.substringAfter('|', "").toIntOrNull(); if (d == null || o == null) null else k.removePrefix("cqe:$id:") to (d to o) }.toMap()
/** Decides about something that happened. */ fun AppData.answer(id: String, key: String, option: Int, day: Int): AppData = copy(prefs = prefs + ("cqe:$id:$key" to "$day|$option"))

// ---------- things that can happen on every flight ----------
val SIG_DARK = Signal("dark", "", "Three days without it", "This is the moment most people stop. What do you do?", listOf(Choice("Start small again", "hid", 1, 1), Choice("Get up and go on", "dbl", 1, 1), Choice("I need two days off first", "rest", 2, 1)))
val SIG_FLOW = Signal("flow", "", "Ten in a row", "The engine is hot. You could ask more of it.", listOf(Choice("Give it everything", "bet", 5, 2), Choice("Keep it calm", "none", 1, 1)))
val SIG_HALF = Signal("half", "", "Point of no return", "From here on it is as far back as it is to the end, and you are behind.", listOf(Choice("Make up for it now", "bet", 4, 2), Choice("I'll go my own pace", "none", 1, 1)))
val SIG_FADE = Signal("fade", "", "Two of the old ones have faded", "New things are easy to start. The old ones have to stay.", listOf(Choice("Tomorrow is a day for the old ones", "lit", 1, 1), Choice("Go on without them", "none", 1, 1)))
val SIGNALS = listOf(SIG_DARK, SIG_FLOW, SIG_HALF, SIG_FADE)
/** Something that happened, waiting for an answer or answered. */ class Fired(val key: String, val signal: Signal, val day: Int, val answer: Choice?)

// ---------- moments ----------
/** Something to celebrate, between how it was and how it is. The bigger [size], the bigger the show: 1 a spark, 2 a burn, 3 the whole screen. */ class Moment(val kind: String, val focal: Focal?, val n: Int, val size: Int, val title: String = "", val text: String = "", val opened: List<Focal> = emptyList())
/** What just happened on the flight. The biggest comes last, so that it builds up. */
fun moments(a: Campaign, b: Campaign): List<Moment> { if (a.c.id != b.c.id) return emptyList(); val l = ArrayList<Moment>(); val was = a.tree.associateBy { it.idea.id }; val new = b.tree.filter { it.stand == Stand.DONE && was[it.idea.id]?.stand != Stand.DONE }; fun name(s: String) = b.name(s)
    val open = b.tree.filter { it.stand == Stand.OPEN && was[it.idea.id]?.stand != Stand.OPEN && was[it.idea.id]?.stand != Stand.ACTIVE }.map { it.idea }; val held = b.now?.held == true && a.now?.held != true
    if (held) l += Moment("held", b.goal ?: new.firstOrNull()?.idea ?: a.goal, b.run, 1); if (held && b.back && !a.back) l += Moment("back", b.goal, 0, 2, "Engine restarted", "You came back. That is harder than any streak.")
    if (held && b.run in listOf(3, 7, 14, 21, 30, 45, 60, 90) && b.run > a.run) l += Moment("row", null, b.run, 2, "${b.run} in a row", when (b.run) { 3 -> "The engine is warm"; 7 -> "A whole week"; 14 -> "Two weeks without a gap"; else -> "Nobody is stopping you" })
    for ((v, id) in listOf(.4 to 2, .65 to 1)) if (a.ground < v && b.ground >= v) l += Moment("height", null, id, 2, b.c.goal.names[id], "${Fmt.pct(v)} of the way")
    new.filter { it.skipped }.forEach { l += Moment("skip", it.idea, 0, 2, it.idea.title, "You already do this. The light runs straight through") }
    new.filter { !it.skipped }.forEach { q -> val f = q.idea; l += Moment(if (f.doctrine) "doctrine" else "done", f, q.len, if (f.doctrine) 3 else 2, f.title, f.perks.joinToString(". ") { it.text(::name) }, open); if (!f.ending && !f.doctrine) { val r = b.tree.filter { it.idea.line == f.line && !it.idea.hidden && it.stand != Stand.SHUT }; if (r.size > 2 && r.all { it.stand == Stand.DONE }) l += Moment("rail", f, r.size, 2, b.map.rail(f.line).label, "Lit from end to end") } }
    if (new.isEmpty() && open.isNotEmpty() && b.today == a.today) l += Moment("unlock", open[0], 0, 2, open[0].title, "Your log just opened this", open)
    b.events.filter { x -> x.answer == null && a.events.none { it.key == x.key } }.forEach { l += Moment("signal", null, 0, 2, it.signal.title, it.signal.text) }
    if (b.arrived && !a.arrived) l += Moment("landing", b.reachedEnd, 0, 3, b.c.goal.names[0], b.reachedEnd?.let { b.map.ending(it.id, b.c.grade) } ?: ""); return l.sortedBy { it.size } }

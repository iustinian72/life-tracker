package com.lifetracker.app.engine

import org.json.JSONObject

/** The language of the app. English is written in the code; other languages are a dictionary from English to them.
 *  Texts with numbers or names in them are matched as patterns, and what fills the gaps is translated as well. */
object Lang {
    private class Pat(make: () -> Regex, val to: String, val key: String, val size: Int) { val rx by lazy(LazyThreadSafetyMode.PUBLICATION, make) }
    private class Pack(val exact: Map<String, String>, val by: Map<String, List<Pat>>)
    @Volatile private var pack: Pack? = null
    private val seen = java.util.concurrent.ConcurrentHashMap<String, String>()
    /** Texts without a translation, for checking. Only filled when a test asks. */
    var missing: MutableSet<String>? = null
    /** The user's name, which the app likes to put in the middle of a sentence. */
    @Volatile var name = ""
    val on get() = pack != null
    /** What the user named: habits, trackers, events, subscriptions, flights. A name of their own is never translated, also not in the middle of a sentence; one the app suggested still is. */
    @Volatile private var own: Set<String> = emptySet()
    fun mine(a: AppData) { val l = (a.habitNames.map { it.name } + a.trackers.map { it.name } + a.events.map { it.name } + a.subs.map { it.name } + a.pots.map { it.name } + a.wishes.map { it.name } + a.owes.map { it.who } + a.conquests().flatMap { listOf(it.name, it.vow) } + a.trials.map { it.what }).map { it.trim() }.filter { it.length > 2 }.toHashSet(); if (l != own) { own = l; seen.clear() } }

    fun off() { pack = null; seen.clear() }
    fun load(json: String) { val o = JSONObject(json); val exact = HashMap<String, String>(); val by = HashMap<String, MutableList<Pat>>()
        o.keys().forEach { k0 -> val k = k0.trim(); if (k != k0 && o.has(k)) return@forEach; val v = o.getString(k0).trim(); if (!GAP.containsMatchIn(k)) exact[k] = v else { val words = WORD.findAll(GAP.replace(k, " ")).map { it.value }.toList(); val fixed = GAP.replace(k, "").length; if (words.isNotEmpty() && fixed >= 3) { val rx = StringBuilder("^"); var at = 0; GAP.findAll(k).forEach { m -> rx.append(Regex.escape(k.substring(at, m.range.first))).append("(.*?)"); at = m.range.last + 1 }; rx.append(Regex.escape(k.substring(at))).append("$")
            val key = words.maxByOrNull { it.length }!!; by.getOrPut(key) { ArrayList() } += Pat({ Regex(rx.toString(), RegexOption.DOT_MATCHES_ALL) }, v, key, fixed) } } }
        by.values.forEach { l -> l.sortByDescending { it.size } }; pack = Pack(exact, by); seen.clear() }
    private val GAP = Regex("""\{\d+\}"""); private val WORD = Regex("""\p{L}{2,}"""); private val CUT = Regex("""(?<=[.!?:;,])\s+|(?<=\S)(?=\n)|\s(?=\()""")

    /** In the chosen language, and with the chosen currency. */ fun tr(s: String): String = Coins.show(said(s), s)
    private fun said(s: String): String { val p = pack ?: return s; if (s.length < 2 || s.length > 900) return s; seen[s]?.let { return it }; val r = polish(look(p, s, 0) ?: s.also { if (LETTERS.containsMatchIn(it)) missing?.add(it) }); if (seen.size > 4000) seen.clear(); seen[s] = r; return r }
    /** "Stars and comets: on" is a whole name before its state, so that no pattern cuts the name apart. */
    private fun state(p: Pack, t: String): String? { val i = t.lastIndexOf(": "); if (i < 3 || t.substring(i + 2) !in STATES) return null; val name = exact(p, t.substring(0, i)) ?: return null; val how = exact(p, t.substring(i + 2)) ?: return null; return name + ": " + how }
    private val STATES = setOf("on", "off", "held", "not yet", "held today")
    private val USUAL = Regex("""\(usual """)
    private val NUMBERED = Regex("""^(\D{3,40}?) ([+\-–]?\d\S*(?: (?:h|kg|km|ml|lei|kcal|g)(?: \d\d)?)?)$""")
    private val LETTERS = Regex("""[a-z]{3}""")

    private fun look(p: Pack, s: String, deep: Int): String? { val t = s.trim(); if (!WORD.containsMatchIn(t)) return s; val a = s.substring(0, s.indexOf(t)); val z = s.substring(a.length + t.length)
        fun out(x: String) = a + x.trim() + z
        if (t in own && t !in p.exact) return s
        exact(p, t)?.let { return out(it) }; if (deep > 4) return null
        if (name.isNotBlank() && ", $name" in t) { look(p, t.replaceFirst(", $name", ""), deep + 1)?.let { r -> val i = r.indexOfFirst { it == '.' || it == '!' || it == '?' }; return out(if (i < 0) "$r, $name" else r.substring(0, i) + ", $name" + r.substring(i)) } }
        state(p, t)?.let { return out(it) }
        // lists of "habits done 77% (usual 61%)"
        if (USUAL.findAll(t).count() > 1 && !t.contains(": ")) { val l = t.trimEnd('.').split(Regex("(?<=\\)), ")); return out(l.joinToString(", ") { look(p, it, deep + 1) ?: it } + (if (t.endsWith(".")) "." else "")) }
        val c = WORD.findAll(t).map { it.value }.toSet().flatMap { p.by[it] ?: emptyList() }.sortedByDescending { it.size }
        for (q in c) { val m = q.rx.matchEntire(t) ?: continue; if (m.groupValues.drop(1).any { it.length > 260 || q.size < 7 && it.count { c -> c == ' ' } > 3 }) continue; var ok = true; val g = m.groupValues.drop(1).map { x -> if (!WORD.containsMatchIn(x)) x else look(p, x, deep + 1) ?: x.also { if (LETTERS.containsMatchIn(it)) missing?.add("GAP $it  <- ${q.to}"); if (x.count { it == ' ' } > 2) ok = false } }; if (ok) return out(GAP.replace(q.to) { r -> g.getOrElse(r.value.drop(1).dropLast(1).toInt()) { "" } }) }
        // "habits done 74%": a known name before a number
        NUMBERED.matchEntire(t)?.let { m -> exact(p, m.groupValues[1])?.let { return out(it + " " + m.groupValues[2]) } }
        // joined sentences: each piece on its own
        for (cut in listOf(Regex("""(?<=[.!?])\s+"""), CUT)) { val parts = t.split(cut); if (parts.size > 1) { val r = parts.map { look(p, it, deep + 1) }; if (r.any { it != null }) { missing?.let { m -> parts.forEachIndexed { i, x -> if (r[i] == null && LETTERS.containsMatchIn(x)) m.add("PART $x  <- $t") } }; var at = 0; val b = StringBuilder(); parts.forEachIndexed { i, x -> val j = t.indexOf(x, at); b.append(t, at, j).append(r[i] ?: x); at = j + x.length }; return out(b.toString()) } } }
        return null }
    /** As written, with another ending, or with a capital the code added. */
    private fun exact(p: Pack, t: String): String? { p.exact[t]?.let { return it }; val e = t.takeLastWhile { it in ".!?:,;" }; val b = t.dropLast(e.length); if (e.isNotEmpty()) p.exact[b]?.let { return it.trimEnd('.', '!', '?', ':', ',') + e } else p.exact["$t."]?.let { return it.trimEnd('.') }
        if (b.isEmpty()) return null; val low = b.replaceFirstChar { it.lowercase() }; val up = b.replaceFirstChar { it.uppercase() }; (p.exact[low] ?: p.exact[low + e])?.let { return it.trimEnd('.', '!', '?').replaceFirstChar { c -> c.uppercase() } + e }; (p.exact[up] ?: p.exact[up + e])?.let { return it.trimEnd('.', '!', '?').replaceFirstChar { c -> c.lowercase() } + e }; return null }
    /** Romanian puts "de" between a number from twenty on and what is counted. */
    private val COUNT = Regex("""(\d[\d.,]*)( )(zile|ore|minute|secunde|pași|puncte|prieteni|ture|ricoșeuri|experimente|luni|săptămâni|realizări|obiceiuri|provocări|câmpuri|ani|copii|intrări|valori|variabile|studii|reguli|categorii|litri|persoane|bătălii|runde|achiziții|nopți|respirații|legi|serii|note|rivali)\b""")
    private val DATES = Regex("""\b(\d{1,2}) (Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\b|\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec) (\d{4})\b|\b(Mon|Tue|Wed|Thu|Fri|Sat|Sun) (?=\d)"""); private val SHORT = mapOf("Jan" to "ian", "Feb" to "feb", "Mar" to "mar", "Apr" to "apr", "Aug" to "aug", "Sep" to "sept", "Oct" to "oct", "Dec" to "dec", "May" to "mai", "Jun" to "iun", "Jul" to "iul", "Nov" to "noi", "Mon" to "lu", "Tue" to "ma", "Wed" to "mi", "Thu" to "jo", "Fri" to "vi", "Sat" to "sâ", "Sun" to "du")
    private fun dates(s: String) = DATES.replace(s) { m -> val g = m.groupValues; if (g[1].isNotEmpty()) "${g[1]} ${SHORT[g[2]]}" else if (g[3].isNotEmpty()) "${SHORT[g[3]]} ${g[4]}" else "${SHORT[g[5]]} " }
    /** Romanian writes 5.374 and 62,5 where English writes 5,374 and 62.5. Version numbers stay as they are, and doing it twice changes nothing. */
    private val THOUSANDS = Regex("""(?<![\d.,/\p{L}])\d{1,3}(?:,\d{3})+(?:\.\d+)?(?!\d|[.,]\d)"""); private val DECIMALS = Regex("""(?<![\d.,/\p{L}])(?<!ersiunea )(?<!Tracker )\d+\.\d{1,2}(?![\d/]|[.,]\d)""")
    private fun numbers(s: String) = DECIMALS.replace(THOUSANDS.replace(s) { m -> m.value.map { if (it == ',') '.' else if (it == '.') ',' else it }.joinToString("") }) { it.value.replace('.', ',') }
    /** Romanian opens a quotation at the bottom: „so”. */ private val QUOTED = Regex("\u201C([^\u201C\u201D\u201E]*)\u201D")
    private fun polish(s0: String) = COUNT.replace(numbers(dates(QUOTED.replace(s0) { "\u201E${it.groupValues[1]}\u201D" }))) { m -> val n = m.groupValues[1].trimEnd('.', ',').replace(".", "").replace(',', '.').toDoubleOrNull(); val k = n?.takeIf { it == Math.floor(it) }?.toLong()?.rem(100); if (n != null && n >= 20 && k != null && (k == 0L || k >= 20)) "${m.groupValues[1]} de ${m.groupValues[3]}" else m.value }
}
fun tr(s: String) = Lang.tr(s)

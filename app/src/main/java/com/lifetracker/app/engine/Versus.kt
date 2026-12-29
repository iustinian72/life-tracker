package com.lifetracker.app.engine

import org.json.*
import kotlin.math.*

/** What two people show each other. Averages and records only: never notes, purchases, weight, partner time or the addiction counter. */
class Side(val id: String, val name: String, val ver: String, val day: Int, val days: Int, val cats: List<Cat>, val v: Map<String, Double>, val life: List<Double>, /** "SLEEP>MOOD>1" to r. The last part is the days between. */ val laws: Map<String, Double>, /** Rarest achievements first, by id. */ val feats: List<String> = emptyList(), /** How they show themselves. */ val look: Look = Look()) {
    fun json(): JSONObject = JSONObject().put("app", "Life Tracker Versus").put("id", id).put("name", name).put("ver", ver).put("day", day).put("days", days).put("cats", JSONArray(cats.map { it.name })).put("v", JSONObject().apply { v.forEach { (k, x) -> put(k, x) } }).put("life", JSONArray(life.map { if (it.ok) it else -1.0 })).put("laws", JSONObject().apply { laws.forEach { (k, x) -> put(k, x) } }).put("feats", JSONArray(feats)).put("look", look.json())
    val title get() = name.ifEmpty { "Player ${versusCode(id)}" }
    companion object {
        /** Reads what another phone sent. Anything unknown or out of range is dropped, so a broken or hostile card can't do harm. */
        fun of(o: JSONObject): Side { require(o.optString("app") == "Life Tracker Versus") { "This is not a Versus card." }; val id = o.optString("id"); require(Regex("[0-9a-f]{16}").matches(id)) { "This Versus card has no valid account code." }
            fun nums(k: String, ok: (String) -> Boolean) = o.optJSONObject(k)?.let { j -> j.keys().asSequence().filter(ok).take(200).mapNotNull { n -> j.optDouble(n).takeIf { it.isFinite() && abs(it) < 1e9 }?.let { n to it } }.toMap() } ?: emptyMap()
            val life = o.optJSONArray("life")?.let { a -> (0 until min(a.length(), 30)).map { a.optDouble(it).let { x -> if (x in 0.0..100.0) x else NA } } } ?: emptyList()
            return Side(id, clean(o.optString("name")), o.optString("ver").take(12), o.optInt("day"), o.optInt("days").coerceIn(0, 100000), o.optJSONArray("cats")?.let { a -> (0 until a.length()).mapNotNull { i -> Cat.entries.firstOrNull { it.name == a.optString(i) } } }?.distinct() ?: emptyList(), nums("v") { it in KEYS }, life, nums("laws") { lawOf(it) != null }.mapValues { it.value.coerceIn(-1.0, 1.0) }, o.optJSONArray("feats")?.let { a -> (0 until min(a.length(), 400)).map { a.optString(it) }.filter { it in OPEN }.distinct().take(TROPHIES) } ?: emptyList(), Look.of(o.optJSONObject("look")) { it in OPEN }) }
        fun clean(s: String) = s.filter { !it.isISOControl() }.trim().take(20)
    }
}
/** Goes up when battles can no longer be compared. The app's own version doesn't matter, so Android and iPhone can meet. */
const val VERSUS = "3"
/** Six digits for one battle. A new code each time, so nobody can follow a phone around by it. */
fun newCode(): String = java.security.SecureRandom().nextInt(1_000_000).toString().padStart(6, '0')
/** A short name for an account, for people who gave none. */
fun versusCode(id: String): String = ((id.toULongOrNull(16) ?: 0uL) % 1_000_000uL).toString().padStart(6, '0')
/** As people read it: "482 913". */
fun spaced(code: String) = code.chunked(3).joinToString(" ")
/** What a phone calls itself over Bluetooth while its Versus page is open: the digits at the end of a fixed number. */
fun airId(code: String) = "4c696665-5472-6163-6b65-000000$code"
const val AIR_ASK = "4c696665-5472-6163-6b65-a00000000001"; const val AIR_REPLY = "4c696665-5472-6163-6b65-a00000000002"
fun newAccount(): String = java.util.UUID.randomUUID().toString().replace("-", "").take(16)

/** One thing to compare. closer: the winner is who stays closest to their own goal, so nobody wins by eating more. */
class Bout(val key: String, val label: String, val cat: Cat?, val s: S?, val dir: Int, val closer: M? = null, val group: String, val fmt: (Double) -> String)
private fun st(s: S, group: String = "Averages, last 30 days", closer: M? = null, label: String = s.label) = Bout(s.name, label, s.cat, s, s.dir, closer, group) { Fmt.stat(s, it) }
private fun n(k: String, l: String, c: Cat?, g: String, dir: Int = 1, f: (Double) -> String) = Bout(k, l, c, null, dir, null, g, f)
val BOUTS: List<Bout> = listOf(st(S.LIFE)) + Cat.entries.map { c -> Bout("c." + c.name, c.label, c, S.of(c), 1, null, "Scores, last 30 days") { Fmt.n0(it) } } +
    listOf(st(S.SLEEP, closer = M.SLEEP), st(S.STEPS), st(S.EXER), st(S.WATER), st(S.KCAL, closer = M.KCAL), st(S.PROTEIN, closer = M.PROTEIN), st(S.STUDY), st(S.FOCUS), st(S.PROD, label = "Productivity rating"), st(S.MOOD), st(S.SOCIAL), st(S.SCREEN), st(S.HABITN),
        n("nospend", "No-spend days", Cat.FIN, "Averages, last 30 days") { "${Fmt.n0(it)} of 30" }, n("run30", "Distance run", Cat.HEALTH, "Averages, last 30 days") { Fmt.n1(it) + " km" }) +
    listOf(n("fire", "Logging streak", null, "Streaks and records") { "${Fmt.n0(it)} days" }, n("fireBest", "Longest streak", null, "Streaks and records") { "${Fmt.n0(it)} days" }, n("bestLife", "Best day", null, "Streaks and records") { Fmt.n0(it) }, n("bestSteps", "Most steps in a day", Cat.HEALTH, "Streaks and records") { Fmt.n0(it) }, n("bestStudy", "Longest study day", Cat.PROD, "Streaks and records") { Fmt.dur(it) },
        n("allSteps", "Steps in total", Cat.HEALTH, "Since the beginning") { Fmt.n0(it) }, n("allWater", "Water in total", Cat.NUTR, "Since the beginning") { Fmt.n0(it / 1000) + " l" }, n("allSleep", "Time asleep", Cat.HEALTH, "Since the beginning") { "${Fmt.n1(it / 24)} days" }, n("allStudy", "Time studied", Cat.PROD, "Since the beginning") { Fmt.n0(it) + " h" }, n("allDays", "Days logged", null, "Since the beginning") { Fmt.n0(it) }) +
    listOf(n("feats", "Achievements", null, "Achievements") { Fmt.n0(it) }, n("featsTop", "Epic and legendary", null, "Achievements") { Fmt.n0(it) })
const val TROPHIES = 60
/** Achievements that may be shown to someone else. */
private val OPEN: Set<String> by lazy { FEATS.filter { !it.quiet }.map { it.id }.toSet() }
private val KEYS: Set<String> by lazy { (BOUTS.map { it.key } + BOUTS.mapNotNull { it.closer?.let { m -> "q." + m.name } }).toSet() }
private val PRIVATE = setOf(S.COUNTER, S.PARTNER, S.WEIGHT, S.SPENT, S.IMPULSE, S.INCOME, S.SAVED)

fun sideOf(sn: Snap, id: String, ver: String): Side { val e = sn.e; val v = HashMap<String, Double>(); val ix = max(0, e.ti - 29)..e.ti
    fun put(k: String, x: Double) { if (x.ok) v[k] = Math.round(x * 100) / 100.0 }
    fun mean(s: S) = if (ix.count { e.use[it] && e[s][it].ok } >= 3) e.mean(s, 30) else NA
    fun sum(s: S) = e[s].filter { it.ok }.let { if (it.isEmpty()) NA else it.sum() }
    fun best(s: S) = e.used(e[s]).maxOfOrNull { e[s][it] } ?: NA
    BOUTS.forEach { b -> if ((b.cat == null || b.cat in e.cats) && b.s != null) { put(b.key, mean(b.s)); b.closer?.let { m -> put("q." + m.name, e.mean(e[m], 30)) } } }
    put("fire", e.streakNow(Streak.LOG).toDouble()); put("fireBest", e.streakBest(Streak.LOG).toDouble()); put("bestLife", best(S.LIFE)); put("allDays", e.daysLogged.toDouble())
    if (Cat.HEALTH in e.cats) { put("bestSteps", best(S.STEPS)); put("allSteps", sum(S.STEPS)); put("allSleep", sum(S.SLEEP)); ix.map { e[S.RUN][it] }.filter { it.ok }.let { if (it.isNotEmpty()) put("run30", it.sum()) } }
    if (Cat.NUTR in e.cats) put("allWater", sum(S.WATER)); if (Cat.PROD in e.cats) { put("bestStudy", best(S.STUDY)); put("allStudy", sum(S.STUDY)) }
    if (Cat.FIN in e.cats && e.moneyInUse) put("nospend", ix.count { e.nospend[it] == 1.0 }.toDouble())
    val laws = LinkedHashMap<String, Double>(); (sn.ins.sameDay + sn.ins.nextDay).filter { l -> l.about.size == 2 && l.about.none { it in PRIVATE || it.cat != null && it.cat !in e.cats } }.sortedByDescending { it.strength }.take(50).forEach { l -> l.value.replace("+", "").toDoubleOrNull()?.let { laws["${l.about[0].name}>${l.about[1].name}>${if (l.text.startsWith("After")) 1 else 0}"] = it } }
    // left out when achievements are switched off, and never those that give away money, hard days or notes
    val mine = if (sn.data.featsOn) FEATS.filter { it.id in sn.data.feats && (it.cat == null || it.cat in e.cats) } else emptyList(); if (sn.data.featsOn) { put("feats", mine.size.toDouble()); put("featsTop", mine.count { it.rarity >= Rarity.EPIC }.toDouble()) }
    return Side(id, Side.clean(sn.data.name), ver, sn.today, e.daysLogged, e.cats, v, e.last(e[S.LIFE], 14), laws, mine.filter { !it.quiet }.sortedByDescending { it.rarity }.take(TROPHIES).map { it.id }, lookOf(sn, true)) }

/** win: 1 the first side, -1 the second, 0 level. */
class Result(val b: Bout, val a: Double, val z: Double, val win: Int)
/** Everything both follow and both have numbers for. A difference under 1% is a draw. */
fun fight(a: Side, z: Side): List<Result> = BOUTS.filter { it.cat == null || it.cat in a.cats && it.cat in z.cats }.mapNotNull { b -> val x = a.v[b.key] ?: return@mapNotNull null; val y = z.v[b.key] ?: return@mapNotNull null
    val (p, q, dir) = if (b.closer != null) { val m = "q." + b.closer.name; val i = a.v[m]; val j = z.v[m]; if (i == null || j == null) Triple(0.0, 0.0, 0) else Triple(i, j, 1) } else Triple(x, y, b.dir)
    Result(b, x, y, if (dir == 0 || abs(p - q) <= .01 * max(abs(p), abs(q))) 0 else if ((p > q) == (dir > 0)) 1 else -1) }
fun List<Result>.score() = count { it.win > 0 } to count { it.win < 0 }

// ---------- laws of two people ----------
class LawKey(val x: S, val y: S, val next: Boolean)
fun lawOf(k: String): LawKey? { val p = k.split(">"); if (p.size != 3) return null; val x = S.entries.firstOrNull { it.name == p[0] }; val y = S.entries.firstOrNull { it.name == p[1] }; return if (x == null || y == null || x in PRIVATE || y in PRIVATE || p[2] !in setOf("0", "1")) null else LawKey(x, y, p[2] == "1") }
class Shared(val key: String, val a: Double, val z: Double) { val opposite get() = (a > 0) != (z > 0) }
/** Links both of them have: opposite ones first, then the strongest. */
fun sharedLaws(a: Side, z: Side): List<Shared> = a.laws.keys.filter { it in z.laws }.map { Shared(it, a.laws.getValue(it), z.laws.getValue(it)) }.sortedWith(compareBy({ !it.opposite }, { -min(abs(it.a), abs(it.z)) }))
/** The strongest links only the first of them has. */
fun ownLaws(a: Side, z: Side) = a.laws.filterKeys { it !in z.laws }.entries.sortedByDescending { abs(it.value) }.map { it.key to it.value }
fun lawText(k: String, r: Double): String { val l = lawOf(k) ?: return ""
    fun life(up: Boolean) = if (up) "a higher Life Score" else "a lower Life Score"
    return "${Insights.more(l.x).replaceFirstChar { it.uppercase() }} goes with ${if (l.y == S.LIFE) life(r > 0) else if (r > 0) Insights.more(l.y) else Briefs.less(l.y)}${if (l.next) " the next day" else ""}" }

/** How alike two lives are, 0 to 100: how close the numbers are, and whether the same things go together. */
fun alike(a: Side, z: Side): Int { val f = fight(a, z).filter { it.b.group != "Since the beginning" && it.b.group != "Achievements" }.map { r -> val m = max(abs(r.a), abs(r.z)); if (m == 0.0) 1.0 else 1 - abs(r.a - r.z) / m }; if (f.isEmpty()) return 0; val s = sharedLaws(a, z); val n = ((f.average() - .35) / .65).coerceIn(0.0, 1.0); val l = if (s.size < 3) n else s.count { !it.opposite }.toDouble() / s.size; return (100 * (.7 * n + .3 * l)).roundToInt().coerceIn(1, 100) }

// ---------- people you met ----------
class Meet(val day: Int, val won: Int, val lost: Int, val alike: Int)
/** Both sides as they were at the last battle, so a replay shows the same thing. Known by account code, not by name. */
class Rival(val me: Side, val them: Side, val met: List<Meet>) { val id get() = them.id
    fun json(): JSONObject = JSONObject().put("me", me.json()).put("them", them.json()).put("met", JSONArray(met.map { JSONArray(listOf(it.day, it.won, it.lost, it.alike)) }))
    companion object { fun of(o: JSONObject): Rival? = runCatching { Rival(Side.of(o.getJSONObject("me")), Side.of(o.getJSONObject("them")), o.getJSONArray("met").let { a -> (0 until a.length()).map { i -> a.getJSONArray(i).let { Meet(it.getInt(0), it.getInt(1), it.getInt(2), it.getInt(3)) } } }) }.getOrNull() } }
/** Adds a battle, or updates the one with the same person. A second battle on the same day replaces the first. */
fun AppData.battle(me: Side, them: Side): AppData { require(me.id != them.id) { "That's your own account." }; val (w, l) = fight(me, them).score(); val old = rivals.firstOrNull { it.id == them.id }; return copy(rivals = listOf(Rival(me, them, ((old?.met ?: emptyList()).filter { it.day != me.day } + Meet(me.day, w, l, alike(me, them))).takeLast(60))) + rivals.filter { it.id != them.id }) }

// ---------- packing ----------
/** Plain JSON, so every phone can read it. */
fun pack(s: Side): ByteArray = s.json().toString().encodeToByteArray()
fun unpack(b: ByteArray): Side { require(b.size < 65536) { "That card is too big." }; return Side.of(JSONObject(b.decodeToString())) }

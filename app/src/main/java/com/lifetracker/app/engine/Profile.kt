package com.lifetracker.app.engine

import org.json.*
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.*
import kotlin.math.*

/*
 * Who you are in the app: a level from your own days, a face, a title and your favourite medals. And friends: people whose card you hold.
 * There is no server. A card is a short text you send however you like, and it shows how things were on the day it was made.
 */

// ---------- level ----------
/** Points for the levels, by where they come from. All of it is counted from your data, so nothing has to be stored and nothing can get lost. */
class Points(val parts: List<Pair<String, Int>>) { val all = parts.sumOf { it.second }
    val level: Int by lazy { Xp.level(all, ::start) }
    /** Points inside this level, and how many it has. */ val into get() = all - start(level); val size get() = start(level + 1) - start(level)
    val rank get() = rankOf(level)
    companion object { /** Points a level starts at. */ fun start(l: Int): Int = Xp.start(l) } }
val RANKS = listOf(1 to "Newcomer", 3 to "Note-taker", 5 to "Regular", 8 to "Early riser at heart", 11 to "Pathfinder", 14 to "Keeper of days", 18 to "Pattern hunter", 22 to "Quiet achiever", 26 to "Navigator", 30 to "Master of mornings", 35 to "Time traveller", 40 to "Living archive", 50 to "Legend of the log", 60 to "Keeper of the archive", 70 to "Weather of your own", 80 to "Quiet mountain", 90 to "Almost a myth", 100 to "The one who stayed")
fun rankOf(l: Int) = RANKS.last { it.first <= l }.second
fun worth(r: Rarity) = when (r) { Rarity.COMMON -> 20; Rarity.UNCOMMON -> 35; Rarity.RARE -> 60; Rarity.EPIC -> 110; Rarity.LEGENDARY -> 200 }
fun points(sn: Snap): Points = sn.levels.points
private val BY_ID by lazy { FEATS.associateBy { it.id } }
fun feat(id: String?): Feat? = BY_ID[id]

// ---------- how you look ----------
/** Colours for a profile, dark enough for white letters. */
val TONES = listOf(0xFF6B4BD8, 0xFF2468D8, 0xFF0B7C93, 0xFF1E7F4B, 0xFF7A6A00, 0xFFB4541A, 0xFFC0392F, 0xFFB92660, 0xFF8B3FD6, 0xFF54645F, 0xFF23294F, 0xFF7B4A2B, 0xFF111418, 0xFF3D6BFF, 0xFF0E6E5C, 0xFF4F7A1B, 0xFF9A6A00, 0xFFD0591C, 0xFFE0394C, 0xFFD6338A, 0xFF5B2BD9, 0xFF3A4C8F, 0xFF26606E, 0xFF6A4A5C)
/** Pictures for a profile: a letter, or one of the two in a pose. */
val PET_FACES: List<String> = listOf("sit", "sithappy", "front", "fronttongue", "frontlean", "wink", "tilt", "wag", "howl", "yawn", "wild1", "belly1", "sleep", "bow", "sniff", "nose", "sit_read", "sit_lab", "sit_money", "sit_music", "sit_night", "sit_party", "sit_pen", "sit_flag").filter { it in TSAR.poses }.map { "tsar:$it" } + listOf("sit", "sithappy", "front", "frontloaf", "fronttongue", "bread", "roll1", "derp", "nose", "box", "melt", "scream", "wink", "leap", "belly1", "sleep", "howl", "wild1", "lick1", "sit_read", "sit_lab", "sit_money", "sit_music", "sit_night", "sit_party", "sit_pen", "sit_flag").filter { it in JENICA.poses }.map { "jenica:$it" }
val FACES: List<String> = listOf("letter") + PORTRAITS.map { "art:${it.id}" } + PET_FACES + SIGNS.flatMap { it.second }.map { "sign:$it" }
fun faceArt(f: String): Pair<Pet, String>? = f.split(":").takeIf { it.size == 2 && it[0] != "sign" && it[0] != "art" }?.let { (if (it[0] == "jenica") JENICA else TSAR) to it[1] }
const val PINS = 6
/** What is shown of somebody. [title]: the id of an achievement whose name serves as a title, or empty for the rank. */
class Look(val tone: Int = 0, val face: String = "letter", val title: String = "", val pins: List<String> = emptyList(), val level: Int = 0, val points: Int = 0, val frame: String = "ring", val art: String = "glow", /** Numbers under the name. */ val stats: List<Pair<String, Double>> = emptyList()) {
    /** Without the numbers that say more than a level does. */ fun lean() = Look(tone, face, title, pins, level, points, frame, art, stats.filter { fact(it.first)?.open == true })
    /** One of the drawn pictures. */ val pic get() = face.takeIf { it.startsWith("art:") }?.drop(4)
    val sign get() = face.takeIf { it.startsWith("sign:") }?.drop(5)
    fun json(): JSONObject = JSONObject().put("tone", tone).put("frame", frame).put("art", art).put("stats", JSONArray().also { o -> stats.forEach { (k, v) -> if (v.isFinite()) o.put(JSONArray().put(k).put(v)) } }).put("face", face).put("title", title).put("pins", JSONArray(pins)).put("level", level).put("points", points)
    val color get() = TONES[tone.coerceIn(TONES.indices)]
    /** In words. */ val says: String get() = titleText(title) ?: if (level > 0) rankOf(level) else ""
    companion object { /** Unknown or impossible things are dropped, because this also reads what strangers send. */
        fun of(o: JSONObject?, open: (String) -> Boolean = { true }): Look = if (o == null) Look() else Look(o.optInt("tone").coerceIn(TONES.indices), o.optString("face").takeIf { it in FACES } ?: "letter", o.optString("title").takeIf { titleText(it) != null && (feat(it) == null || open(it)) } ?: "", o.optJSONArray("pins")?.let { a -> (0 until min(a.length(), 40)).map { a.optString(it) }.filter { feat(it) != null && open(it) }.distinct().take(PINS) } ?: emptyList(), o.optInt("level").coerceIn(0, 999), o.optInt("points").coerceIn(0, 99_999_999), o.optString("frame").takeIf { f -> FRAMES.any { it.id == f } } ?: "ring", o.optString("art").takeIf { f -> ARTS.any { it.first == f } } ?: "glow", o.optJSONArray("stats")?.let { x -> (0 until min(x.length(), 12)).mapNotNull { i -> x.optJSONArray(i)?.let { q -> val v = q.optDouble(1); if (fact(q.optString(0)) != null && v.isFinite() && abs(v) < 1e12) q.optString(0) to v else null } }.distinctBy { it.first }.take(SHOWN) } ?: emptyList()) } }
/** Your own, from the preferences. Pinned medals you no longer have are left out; with none pinned the rarest ones stand in. */
fun lookOf(sn: Snap, shared: Boolean = false): Look { val a = sn.data; val p = points(sn); fun ok(id: String) = a.featsOn && id in a.feats && feat(id)?.let { !shared || !it.quiet && (it.cat == null || it.cat in sn.e.cats) } == true
    val pins = (a.prefs["pf.pins"] ?: "").split(",").filter(::ok).take(PINS); return Look(a.prefs["pf.tone"]?.toIntOrNull()?.coerceIn(TONES.indices) ?: 0, a.prefs["pf.face"]?.takeIf { it in FACES } ?: "letter", (a.prefs["pf.title"] ?: "").takeIf { it.isNotEmpty() && if (feat(it) != null) ok(it) else titleOpen(sn, it) } ?: "", pins.ifEmpty { a.feats.keys.filter(::ok).sortedWith(compareByDescending<String> { feat(it)!!.rarity }.thenByDescending { a.feats[it] ?: 0 }).take(PINS) }, p.level, p.all, a.prefs["pf.frame"]?.takeIf { f -> FRAMES.any { it.id == f && it.from <= p.level } } ?: "ring", a.prefs["pf.art"]?.takeIf { f -> ARTS.any { it.first == f } } ?: "pxcity", a.shown().map { it.key to it.of(sn) }.filter { it.second.ok && !it.second.isInfinite() }) }
fun AppData.look(k: String, v: String) = copy(prefs = if (v.isEmpty()) prefs - "pf.$k" else prefs + ("pf.$k" to v))
/** Pins a medal, or takes it off. A seventh pushes out the oldest. */
fun AppData.pin(id: String): AppData { val l = (prefs["pf.pins"] ?: "").split(",").filter { it.isNotEmpty() && it in feats }; return look("pins", (if (id in l) l - id else (l + id).takeLast(PINS)).joinToString(",")) }

// ---------- scores ----------
/** One category over time: the last 30 days, the 30 before, the best day and how many days count. */
class Form(val cat: Cat?, val now: Double, val before: Double, val best: Double, val bestDay: Int, val days: Int)
fun forms(sn: Snap): List<Form> { val e = sn.e; return (listOf<Cat?>(null) + e.cats).map { c -> val s = if (c == null) S.LIFE else S.of(c); val v = e[s]; val on = v.indices.filter { e.logged[it] && v[it].ok }; val mean = { r: IntRange -> on.filter { it in r }.let { l -> if (l.size < 3) NA else l.sumOf { v[it] } / l.size } }; val top = on.maxByOrNull { v[it] }; Form(c, mean(e.ti - 29..e.ti), mean(e.ti - 59..e.ti - 30), top?.let { v[it] } ?: NA, top?.let { e.date(it) } ?: 0, on.size) } }

// ---------- friends ----------
/** What a friend's card starts with. The number goes up when old apps could no longer read it. */
private const val SIGN = "LTF1"
/** A card as text, short enough for any messenger. [open]: with averages of the last 30 days; otherwise only the level, the streak and medals. */
fun friendCode(s: Side, open: Boolean): String { val x = if (open) Side(s.id, s.name, s.ver, s.day, s.days, s.cats, s.v, s.life, emptyMap(), s.feats.take(24), s.look) else Side(s.id, s.name, s.ver, s.day, s.days, emptyList(), s.v.filterKeys { it in setOf("fire", "fireBest", "allDays", "feats", "featsTop") }, emptyList(), emptyMap(), s.feats.take(24), s.look.lean())
    val out = ByteArrayOutputStream(); DeflaterOutputStream(out, Deflater(9)).use { it.write(x.json().toString().encodeToByteArray()) }; return SIGN + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray()) }
/** Finds the card in a text, whatever stands around it, also when a messenger broke it into lines. */
fun readFriend(text: String): Side { val i = text.indexOf(SIGN); require(i >= 0) { "There is no friend card in this text." }; val rest = text.drop(i + SIGN.length); val one = rest.takeWhile { it.isLetterOrDigit() || it == '-' || it == '_' }; val all = rest.filter { !it.isWhitespace() }.takeWhile { it.isLetterOrDigit() || it == '-' || it == '_' }
    fun open(c: String): Side { require(c.length < 60_000) { "That card is too big." }; val z = InflaterInputStream(Base64.getUrlDecoder().decode(c).inputStream()); val b = ByteArray(65_536); var n = 0; while (n < b.size) { val k = z.read(b, n, b.size - n); if (k < 0) break; n += k }; require(n < b.size) { "That card is too big." }; return Side.of(JSONObject(b.decodeToString(0, n))) }
    return runCatching { open(one) }.getOrElse { runCatching { open(all) }.getOrElse { throw IllegalArgumentException("This friend card is damaged. Copy the whole text and try again.") } } }
/** Keeps somebody's newest card. Battles you had stay as they are. */
fun AppData.befriend(me: Side, them: Side): AppData { require(me.id != them.id) { "That's your own card." }; val old = rivals.firstOrNull { it.id == them.id }; require(old == null || them.day >= old.them.day) { "You already have a newer card of ${old!!.them.title}." }; require(old != null || rivals.size < 200) { "200 friends are the limit." }; return copy(rivals = listOf(Rival(me, them, old?.met ?: emptyList())) + rivals.filter { it.id != them.id }) }
/** A table of you and your friends. [get] is null when a card doesn't say. */
class Board(val label: String, val get: (Side) -> Double?, val fmt: (Double) -> String)
val BOARDS = listOf(Board("Level", { it.look.points.takeIf { p -> p > 0 }?.toDouble() }) { "${Fmt.n0(it)} points" }, Board("Streak", { it.v["fire"] }) { "${Fmt.n0(it)} days" }, Board("Life Score", { it.v[S.LIFE.name] }) { Fmt.n0(it) }, Board("Achievements", { it.v["feats"] }) { Fmt.n0(it) }, Board("Days logged", { it.v["allDays"] }) { "${Fmt.n0(it)} days" })
class Rung(val side: Side, val me: Boolean, val value: Double, /** Equal values share a place. */ val place: Int)
fun ladder(me: Side, l: List<Rival>, b: Board): List<Rung> { val all = (listOf(me to true) + l.map { it.them to false }).mapNotNull { (s, m) -> b.get(s)?.takeIf { it.ok }?.let { Triple(s, m, it) } }.sortedByDescending { it.third }; return all.map { (s, m, v) -> Rung(s, m, v, 1 + all.count { it.third > v }) } }

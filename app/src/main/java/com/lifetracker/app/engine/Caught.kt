package com.lifetracker.app.engine

import org.json.*
import kotlin.math.*

/** A purchase read from a payment notification. It waits until somebody says yes. */
data class Caught(val id: String, val at: Long, val amount: Double, val shop: String, val app: String) {
    fun json() = JSONObject().put("id", id).put("t", at).put("a", amount).put("s", shop).put("p", app)
    companion object { fun of(o: JSONObject) = Caught(o.getString("id"), o.getLong("t"), o.getDouble("a"), o.getString("s"), o.getString("p"))
        fun list(s: String): List<Caught> = runCatching { JSONArray(s).let { a -> (0 until a.length()).map { of(a.getJSONObject(it)) } } }.getOrDefault(emptyList())
        fun text(l: List<Caught>) = JSONArray(l.map { it.json() }).toString() } }

private const val SUM = """(\d{1,3}(?:[ .,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""
private val MONEY = Regex("""(?:$SUM\s*(?:ron|lei)\b)|(?:\b(?:ron|lei)\s*$SUM)""", RegexOption.IGNORE_CASE)
private val PAID = Regex("""pl[aă]tit|(?<!\p{L})plat[aă](?!\p{L})|cump[aă]r|tranzac[tțţ]i|autoriz|\bpaid\b|payment|purchase|\bspent\b|\bpos\b|\bcard\b|visa|mastercard|••|\*{2,}""", RegexOption.IGNORE_CASE)
/** Money that comes in, didn't go through, or is only an advert. */
private val NOPE = Regex("""primit|[iî]ncas|received|sent you|[tț]i-a trimis|refund|ramburs|returnat|respins|refuzat|declin|failed|e[sș]uat|insuficient|cerere|request|c[aâ][sș]tig|ofert[aă]|\boffer|reducere|discount|cashback|voucher|credit[^ ]* de p[aâ]n[aă]|scaden|factura ta|p[aâ]n[aă] la|up to|\bcod\b|\bcode\b|\botp\b""", RegexOption.IGNORE_CASE)
private val AT = Regex("""(?:\s|^)(?:la|at|to|c[aă]tre)\s+(.{2,40}?)(?=\s+(?:[iî]n|cu|with|using|on|pe|din|from|via|for|la data)\b|[.,;:!•\n]|\s[-–]\s|$)""", RegexOption.IGNORE_CASE)

/** Reads a payment out of a notification: the sum and, when it says so, the shop. Null when it isn't clearly a purchase. */
fun caughtIn(title0: String, text0: String): Pair<Double, String>? { val title = Coins.plain(title0, true); val text = Coins.plain(text0, true); val all = "$title\n$text"; if (NOPE.containsMatchIn(all) || !PAID.containsMatchIn(all)) return null; val hits = MONEY.findAll(all).toList(); val m = hits.firstOrNull() ?: return null; val v = bankSum(m.groupValues[1].ifEmpty { m.groupValues[2] }) ?: return null; if (v < min(.5, Coins.about(.5)) || v > Coins.about(20000.0)) return null
    fun name(s: String) = s.replace(MONEY, "").trim(' ', '.', ',', ':', '-', '–').takeIf { x -> x.count { it.isLetter() } >= 2 && !Regex("""^(ron|lei|card.*|visa.*|contul.*|your .*)$""", RegexOption.IGNORE_CASE).matches(x) }
    val shop = AT.findAll(text.replace(MONEY, " ")).mapNotNull { name(it.groupValues[1]) }.firstOrNull() ?: name(title)?.takeIf { !PAID.containsMatchIn(it) && it.length <= 40 } ?: ""; return v to shop.replace(Regex("\\s+"), " ").take(40) }

/** Adds one to those that wait. The bank and the wallet often announce the same payment, so the same sum within ten minutes counts once, with the better name. */
fun List<Caught>.plusOne(c: Caught): List<Caught> { val same = firstOrNull { abs(it.at - c.at) < 600_000 && abs(it.amount - c.amount) < .005 && (it.app != c.app || it.shop == c.shop || it.shop.isEmpty() || c.shop.isEmpty()) }
    return if (same == null) (this + c).takeLast(60) else if (same.shop.isEmpty() && c.shop.isNotEmpty()) map { if (it.id == same.id) it.copy(shop = c.shop) else it } else this }
/** What still needs an answer: not in the log already, typed by hand or by a subscription. */
fun waiting(l: List<Caught>, a: AppData): List<Caught> { val free = a.txs.filter { it.type == "Expense" && !it.id.startsWith("ntf-") }.toMutableList(); return l.sortedBy { it.at }.filter { c -> val x = free.firstOrNull { abs(it.amount - c.amount) < .005 && it.date == c.day }; if (x != null) free.remove(x); x == null } }
val Caught.day get() = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().ep()
fun Caught.tx(a: AppData): Tx { val c = guessCat(shop, a); return Tx("ntf-$id", day, "Expense", amount, "Card", c, kind = if (c in Plan.NEEDS) "Need" else "", note = shop) }

// ---------- shops ----------
data class Shop(val name: String, val count: Int, val total: Double, /** The 30 days before the last 30. */ val before: Double, val last: Int, val cat: String)
/** Where the money of the last 30 days went, by shop or note. */
fun Money.shops(): List<Shop> { val t = e.today; fun key(x: Tx) = x.note.trim().lowercase()
    val l = exp.filter { it.note.isNotBlank() && !isBill(it) && it.date > t - 60 }.groupBy(::key)
    return l.values.map { x -> val now = x.filter { it.date > t - 30 }; Shop(x.last().note.trim(), now.size, now.sumOf { it.amount }, x.filter { it.date <= t - 30 }.sumOf { it.amount }, x.maxOf { it.date }, x.last().category) }.filter { it.count > 0 }.sortedByDescending { it.total } }

// ---------- spare change ----------
/** Every purchase rounded up. The difference waits to be put aside; nothing moves by itself. Null when it is off. */
fun AppData.change(today: Int): Double? { val r = nums["round"]?.takeIf { it > 0 } ?: return null; val from = nums["round_from"]?.toInt() ?: return null
    return txs.filter { it.type == "Expense" && it.pay == "Card" && !it.auto && it.date in from..today && it.id !in done() }.sumOf { val up = ceil(it.amount / r - 1e-9) * r - it.amount; if (up < .005) 0.0 else up } }
private fun AppData.done(): Set<String> = (prefs["rounded"] ?: "").split(",").toSet()
/** Puts it into a pot. Purchases of the same day that were already counted are remembered, so later ones still count. */
fun AppData.collect(today: Int, pot: String): AppData { val v = change(today) ?: return this; if (v < .01) return this; val ids = txs.filter { it.type == "Expense" && it.date == today }.joinToString(",") { it.id }
    return copy(txs = txs + Tx(date = today, type = "Saving", amount = round(v * 100) / 100, pay = "Card", pot = pot, note = "Spare change"), nums = nums + ("round_from" to today.toDouble()), prefs = prefs + ("rounded" to ids)) }

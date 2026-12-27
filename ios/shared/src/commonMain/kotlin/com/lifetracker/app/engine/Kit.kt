@file:OptIn(kotlin.concurrent.atomics.ExperimentalAtomicApi::class, kotlin.uuid.ExperimentalUuidApi::class)
package com.lifetracker.app.engine

import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.math.*

// What the engine borrows from Java on Android, written in plain Kotlin so the same engine runs on an iPhone.
// Names and behaviour follow java.time and org.json, only as far as the engine uses them.

fun floorMod(a: Int, b: Int) = a.mod(b)
fun floorMod(a: Long, b: Long) = a.mod(b)
fun floorDiv(a: Long, b: Long) = a.floorDiv(b)
fun newUuid() = kotlin.uuid.Uuid.random().toString()

// ---------- dates ----------
data class Weekday(val value: Int)
class MonthName(val name: String)
class LocalDate private constructor(val year: Int, val monthValue: Int, val dayOfMonth: Int) : Comparable<LocalDate> {
    fun toEpochDay(): Long { val y = year.toLong() - if (monthValue <= 2) 1 else 0; val era = y.floorDiv(400L); val yoe = y - era * 400; val doy = (153 * (monthValue + (if (monthValue > 2) -3 else 9)) + 2) / 5 + dayOfMonth - 1; return era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468 }
    val dayOfWeek get() = Weekday((toEpochDay() + 3).mod(7) + 1)
    val month get() = MonthName(MONTHS_EN[monthValue - 1].uppercase())
    val dayOfYear get() = (toEpochDay() - of(year, 1, 1).toEpochDay()).toInt() + 1
    fun lengthOfMonth() = length(year, monthValue)
    fun lengthOfYear() = if (leap(year)) 366 else 365
    fun plusDays(n: Long) = ofEpochDay(toEpochDay() + n)
    fun minusDays(n: Long) = plusDays(-n)
    fun plusMonths(n: Long): LocalDate { val k = year * 12L + monthValue - 1 + n; val y = k.floorDiv(12L).toInt(); val m = k.mod(12L).toInt() + 1; return of(y, m, min(dayOfMonth, length(y, m))) }
    fun minusMonths(n: Long) = plusMonths(-n)
    fun plusYears(n: Long) = plusMonths(n * 12)
    fun minusYears(n: Long) = plusMonths(-n * 12)
    fun withDayOfMonth(d: Int) = of(year, monthValue, d)
    fun withDayOfYear(d: Int): LocalDate { require(d in 1..lengthOfYear()) { "no day $d in $year" }; return ofEpochDay(of(year, 1, 1).toEpochDay() + d - 1) }
    override fun compareTo(other: LocalDate) = toEpochDay().compareTo(other.toEpochDay())
    override fun equals(other: Any?) = other is LocalDate && year == other.year && monthValue == other.monthValue && dayOfMonth == other.dayOfMonth
    override fun hashCode() = (year * 31 + monthValue) * 31 + dayOfMonth
    override fun toString() = "${year.toString().padStart(4, '0')}-${two(monthValue)}-${two(dayOfMonth)}"
    companion object {
        private fun leap(y: Int) = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
        private fun length(y: Int, m: Int) = when (m) { 2 -> if (leap(y)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }
        fun of(y: Int, m: Int, d: Int): LocalDate { require(m in 1..12 && d in 1..length(y, m)) { "no such date: $y-$m-$d" }; return LocalDate(y, m, d) }
        fun ofEpochDay(e: Long): LocalDate { val z = e + 719468; val era = z.floorDiv(146097L); val doe = z - era * 146097; val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365; val doy = doe - (365 * yoe + yoe / 4 - yoe / 100); val mp = (5 * doy + 2) / 153; val m = (if (mp < 10) mp + 3 else mp - 9).toInt(); return LocalDate((yoe + era * 400 + if (m <= 2) 1 else 0).toInt(), m, (doy - (153 * mp + 2) / 5 + 1).toInt()) }
    }
}
private val MONTHS_EN = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
private val DAYS_EN = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
private fun month(s: String) = MONTHS_EN.indexOfFirst { it == s.lowercase() || it.take(3) == s.lowercase() } + 1
/** Dates as StayFree writes them, such as "Monday, March 1, 2027", "1 Mar 2027", "2027-3-1" or "1.3.2027". */
internal fun writtenDate(s: String): LocalDate? = runCatching {
    Regex("""(\d{4})([-/])(\d{1,2})\2(\d{1,2})""").matchEntire(s)?.let { m -> LocalDate.of(m.groupValues[1].toInt(), m.groupValues[3].toInt(), m.groupValues[4].toInt()) }
        ?: Regex("""(\d{1,2})\.(\d{1,2})\.(\d{4})""").matchEntire(s)?.let { m -> LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()) }
        ?: Regex("""(?:([A-Za-z]+), )?([A-Za-z]+) (\d{1,2}), (\d{4})""").matchEntire(s)?.let { m -> val (w, mo, d, y) = m.destructured; LocalDate.of(y.toInt(), month(mo), d.toInt()).takeIf { w.isEmpty() || DAYS_EN[it.dayOfWeek.value - 1].let { n -> n == w.lowercase() || n.take(3) == w.lowercase() } } }
        ?: Regex("""(\d{1,2}) ([A-Za-z]+) (\d{4})""").matchEntire(s)?.let { m -> LocalDate.of(m.groupValues[3].toInt(), month(m.groupValues[2]), m.groupValues[1].toInt()) } }.getOrNull()

// ---------- numbers as text ----------
fun two(n: Int) = if (n < 0) "-" + (-n).toString() else n.toString().padStart(2, '0')
fun two(n: Long) = two(n.toInt())
/** Like "%,.1f": rounds the written digits half up, the way Java does. */
fun fixed(v: Double, places: Int, group: Boolean = true, plus: Boolean = false): String { if (v.isInfinite()) return if (v > 0) (if (plus) "+Infinity" else "Infinity") else "-Infinity"
    val neg = v < 0 || v == 0.0 && 1 / v < 0; var s = abs(v).toString().uppercase(); var exp = 0; val at = s.indexOf('E'); if (at >= 0) { exp = s.substring(at + 1).toInt(); s = s.substring(0, at) }
    var dot = s.indexOf('.').let { if (it < 0) s.length else it }; var d = s.replace(".", ""); dot += exp; if (dot < 0) { d = "0".repeat(-dot) + d; dot = 0 }; if (dot == 0) { d = "0$d"; dot = 1 }; val keep = dot + places; if (d.length < keep + 1) d = d.padEnd(keep + 1, '0')
    val up = d[keep] >= '5'; val n = d.substring(0, keep).toCharArray(); var carry = up; var i = keep - 1; while (carry && i >= 0) { if (n[i] == '9') { n[i] = '0'; i-- } else { n[i] = n[i] + 1; carry = false } }; var t = n.concatToString(); if (carry) { t = "1$t"; dot++ }
    var w = t.substring(0, dot).trimStart('0').ifEmpty { "0" }; if (group) w = w.reversed().chunked(3).joinToString(",").reversed(); return (if (neg) "-" else if (plus) "+" else "") + w + if (places > 0) "." + t.substring(dot) else "" }

// ---------- small things from the Java library ----------
/** The generator the sample data was made with. Same seed, same year. */
class Random(seed: Long) { private var s = (seed xor 0x5DEECE66DL) and ((1L shl 48) - 1); private var spare = 0.0; private var has = false
    private fun next(bits: Int): Int { s = (s * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1); return (s ushr (48 - bits)).toInt() }
    fun nextFloat() = next(24) / (1 shl 24).toFloat()
    fun nextDouble() = ((next(26).toLong() shl 27) + next(27)) * (1.0 / (1L shl 53))
    fun nextInt(n: Int): Int { require(n > 0); if (n and -n == n) return ((n * next(31).toLong()) shr 31).toInt(); while (true) { val b = next(31); val v = b % n; if (b - v + (n - 1) >= 0) return v } }
    fun nextGaussian(): Double { if (has) { has = false; return spare }; while (true) { val a = 2 * nextDouble() - 1; val b = 2 * nextDouble() - 1; val q = a * a + b * b; if (q < 1 && q != 0.0) { val m = sqrt(-2 * ln(q) / q); spare = b * m; has = true; return a * m } } } }
/** A cache several threads may use. The lock is held for a lookup only, never while a value is worked out. */
class Memo<K : Any, V : Any> { private val m = HashMap<K, V>(); private val busy = AtomicBoolean(false)
    private inline fun <T> held(f: () -> T): T { while (!busy.compareAndSet(false, true)) {}; try { return f() } finally { busy.store(false) } }
    operator fun get(k: K): V? = held { m[k] }
    operator fun set(k: K, v: V) { held { m[k] = v } }
    val size get() = held { m.size }
    fun clear() = held { m.clear() }
    fun getOrPut(k: K, f: () -> V): V { get(k)?.let { return it }; val v = f(); return held { m.getOrPut(k) { v } } } }
fun <K> MutableMap<K, Long>.addTo(k: K, v: Long) { this[k] = (this[k] ?: 0L) + v }
fun <K : Comparable<K>, V> Map<K, V>.inOrder(): Map<K, V> = entries.sortedBy { it.key }.associate { it.key to it.value }

// ---------- JSON ----------
class JSONException(m: String) : RuntimeException(m)
private fun quoted(s: String, b: StringBuilder) { b.append('"'); s.forEach { c -> when (c) { '"' -> b.append("\\\""); '\\' -> b.append("\\\\"); '/' -> b.append("\\/"); '\n' -> b.append("\\n"); '\r' -> b.append("\\r"); '\t' -> b.append("\\t"); '\b' -> b.append("\\b"); '\u000C' -> b.append("\\f"); else -> if (c.code < 32) b.append("\\u" + c.code.toString(16).padStart(4, '0')) else b.append(c) } }; b.append('"') }
private fun write(v: Any?, b: StringBuilder) { when (v) { null, JSONObject.NULL -> b.append("null"); is String -> quoted(v, b); is JSONObject -> v.write(b); is JSONArray -> v.write(b); is Double -> { if (v.isNaN() || v.isInfinite()) throw JSONException("Forbidden numeric value: $v"); if (v == floor(v) && abs(v) < 1e15 && !(v == 0.0 && 1 / v < 0)) b.append(v.toLong()) else if (v == 0.0) b.append("-0") else b.append(v) }; else -> b.append(v.toString()) } }
private fun wrap(v: Any?): Any? = when (v) { is Collection<*> -> JSONArray(v); is Float -> v.toDouble(); else -> v }
class JSONObject() { private val m = LinkedHashMap<String, Any>()
    constructor(text: String) : this() { val o = Reader(text).whole() as? JSONObject ?: throw JSONException("Not a JSON object"); m.putAll(o.m) }
    fun put(k: String, v: Any?): JSONObject { val w = wrap(v); if (w == null) m.remove(k) else { if (w is Double && (w.isNaN() || w.isInfinite())) throw JSONException("Forbidden numeric value: $w"); m[k] = w }; return this }
    fun has(k: String) = k in m
    fun isNull(k: String) = m[k].let { it == null || it === NULL }
    fun keys(): Iterator<String> = m.keys.toList().iterator()
    fun length() = m.size
    fun remove(k: String) = m.remove(k)
    fun opt(k: String): Any? = m[k]
    private fun need(k: String) = m[k] ?: throw JSONException("No value for $k")
    fun getString(k: String): String = need(k).toString()
    fun getInt(k: String): Int = int(need(k)) ?: throw JSONException("$k is not a number")
    fun getLong(k: String): Long = num(need(k))?.toLong() ?: throw JSONException("$k is not a number")
    fun getDouble(k: String): Double = num(need(k)) ?: throw JSONException("$k is not a number")
    fun getBoolean(k: String): Boolean = bool(need(k)) ?: throw JSONException("$k is not a boolean")
    fun getJSONObject(k: String) = need(k) as? JSONObject ?: throw JSONException("$k is not an object")
    fun getJSONArray(k: String) = need(k) as? JSONArray ?: throw JSONException("$k is not an array")
    fun optString(k: String, or: String = "") = m[k]?.toString() ?: or
    fun optInt(k: String, or: Int = 0) = m[k]?.let(::int) ?: or
    fun optDouble(k: String, or: Double = Double.NaN) = m[k]?.let(::num) ?: or
    fun optBoolean(k: String, or: Boolean = false) = m[k]?.let(::bool) ?: or
    fun optJSONObject(k: String) = m[k] as? JSONObject
    fun optJSONArray(k: String) = m[k] as? JSONArray
    internal fun write(b: StringBuilder) { b.append('{'); var first = true; m.forEach { (k, v) -> if (!first) b.append(','); first = false; quoted(k, b); b.append(':'); write(v, b) }; b.append('}') }
    override fun toString() = StringBuilder().also { write(it) }.toString()
    companion object { val NULL: Any = object { override fun toString() = "null" } } }
class JSONArray() { private val l = ArrayList<Any?>()
    constructor(c: Collection<*>) : this() { c.forEach { l += wrap(it) } }
    constructor(text: String) : this() { val a = Reader(text).whole() as? JSONArray ?: throw JSONException("Not a JSON array"); l.addAll(a.l) }
    fun put(v: Any?): JSONArray { l += wrap(v); return this }
    fun length() = l.size
    fun opt(i: Int): Any? = l.getOrNull(i)
    private fun need(i: Int) = l.getOrNull(i) ?: throw JSONException("No value at $i")
    fun getString(i: Int): String = need(i).toString()
    fun getInt(i: Int): Int = int(need(i)) ?: throw JSONException("not a number at $i")
    fun getDouble(i: Int): Double = num(need(i)) ?: throw JSONException("not a number at $i")
    fun getJSONObject(i: Int) = need(i) as? JSONObject ?: throw JSONException("not an object at $i")
    fun getJSONArray(i: Int) = need(i) as? JSONArray ?: throw JSONException("not an array at $i")
    fun optString(i: Int, or: String = "") = opt(i)?.toString() ?: or
    fun optInt(i: Int, or: Int = 0) = opt(i)?.let(::int) ?: or
    fun optDouble(i: Int, or: Double = Double.NaN) = opt(i)?.let(::num) ?: or
    fun optJSONObject(i: Int) = opt(i) as? JSONObject
    internal fun write(b: StringBuilder) { b.append('['); l.forEachIndexed { i, v -> if (i > 0) b.append(','); write(v, b) }; b.append(']') }
    override fun toString() = StringBuilder().also { write(it) }.toString() }
private fun num(v: Any): Double? = when (v) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull(); else -> null }
private fun int(v: Any): Int? = when (v) { is Int -> v; is Number -> v.toInt(); is String -> v.toDoubleOrNull()?.toInt(); else -> null }
private fun bool(v: Any): Boolean? = when { v is Boolean -> v; v is String && v.equals("true", true) -> true; v is String && v.equals("false", true) -> false; else -> null }
private class Reader(val t: String) { var i = 0
    fun bad(m: String): Nothing = throw JSONException("$m at character $i")
    fun gap() { while (i < t.length && t[i].let { it == ' ' || it == '\n' || it == '\r' || it == '\t' || it == '\uFEFF' }) i++ }
    fun whole(): Any? { val v = value(0); gap(); if (i < t.length) bad("Something after the end"); return v }
    fun value(deep: Int): Any? { if (deep > 60) bad("Nested too deep"); gap(); if (i >= t.length) bad("End of input"); return when (t[i]) { '{' -> { i++; val o = JSONObject(); gap(); if (t.getOrNull(i) == '}') { i++; return o }; while (true) { gap(); if (t.getOrNull(i) != '"') bad("Expected a name"); val k = text(); gap(); if (t.getOrNull(i) != ':') bad("Expected :"); i++; o.put(k, value(deep + 1) ?: JSONObject.NULL); gap(); when (t.getOrNull(i)) { ',' -> i++; '}' -> { i++; return o }; else -> bad("Unterminated object") } }; @Suppress("UNREACHABLE_CODE") o }
        '[' -> { i++; val a = JSONArray(); gap(); if (t.getOrNull(i) == ']') { i++; return a }; while (true) { a.put(value(deep + 1) ?: JSONObject.NULL); gap(); when (t.getOrNull(i)) { ',' -> i++; ']' -> { i++; return a }; else -> bad("Unterminated array") } }; @Suppress("UNREACHABLE_CODE") a }
        '"' -> text(); else -> { val a = i; while (i < t.length && t[i] !in ",]} \n\r\t") i++; when (val s = t.substring(a, i)) { "null" -> null; "true" -> true; "false" -> false; else -> (if (s.none { it in ".eE" }) s.toIntOrNull() ?: s.toLongOrNull() else null) ?: s.toDoubleOrNull() ?: bad("Unexpected $s") } } } }
    fun text(): String { i++; val b = StringBuilder(); while (true) { val c = t.getOrNull(i++) ?: bad("Unterminated text"); when (c) { '"' -> return b.toString(); '\\' -> when (val e = t.getOrNull(i++) ?: bad("Unterminated text")) { 'n' -> b.append('\n'); 'r' -> b.append('\r'); 't' -> b.append('\t'); 'b' -> b.append('\b'); 'f' -> b.append('\u000C'); 'u' -> { b.append((t.substring(i, min(t.length, i + 4)).toIntOrNull(16) ?: bad("Bad escape")).toChar()); i += 4 }; else -> b.append(e) }; else -> b.append(c) } } } }

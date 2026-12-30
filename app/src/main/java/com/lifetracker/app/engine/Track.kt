package com.lifetracker.app.engine

import java.time.*
import java.time.format.*
import java.util.Locale
import kotlin.math.*

// ---------- runs, to the second ----------
/** "25:30" or "1:02:05". */
fun hms(min: Double): String { if (min.isNaN()) return "–"; val s = (min * 60).roundToLong(); return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60) }
/** Minutes per kilometre for a speed in km/h. */
fun paceOf(kmh: Double) = if (kmh > 0) 60 / kmh else NA
/** Of time, distance and pace only two are kept, so they can never contradict each other. The one you change always wins. */
fun DayLog.runTime(min: Double?) = copy(run = run || min != null, runMin = min, runSpeed = if (min != null && runKm != null) null else runSpeed)
fun DayLog.runDistance(km: Double?) = copy(run = run || km != null, runKm = km, runSpeed = if (km != null && runMin != null) null else runSpeed)
/** With both others filled in, the distance stays and the time follows. */
fun DayLog.runPace(minPerKm: Double?) = if (minPerKm == null || minPerKm <= 0) copy(runSpeed = null) else copy(run = true, runSpeed = 60 / minPerKm, runMin = if (runKm != null) null else runMin)

// ---------- phone use ----------
/** One line of Android's usage log. kind: 1 an app screen came to the front, 2 it left, 0 the display went off. */
class Use(val at: Long, val app: String, val screen: String, val kind: Int)

/** Milliseconds in front per day and app. One app counts at a time, and a session across midnight is split. */
fun foreground(log: List<Use>, now: Long, zone: ZoneId, skip: Set<String> = emptySet()): Map<Int, Map<String, Long>> {
    val out = HashMap<Int, HashMap<String, Long>>(); var cur: Use? = null
    fun close(end: Long) { val c = cur ?: return; cur = null; if (c.app in skip) return; var a = c.at
        while (a < end) { val d = Instant.ofEpochMilli(a).atZone(zone).toLocalDate(); val b = min(end, d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()); out.getOrPut(d.ep()) { HashMap() }.merge(c.app, b - a, Long::plus); a = b } }
    log.sortedBy { it.at }.forEach { u -> when (u.kind) { 1 -> { close(u.at); cur = u }; 2 -> if (cur?.app == u.app && cur?.screen == u.screen) close(u.at); else -> close(u.at) } }
    close(now); return out
}

/** Which app's food diary to read, so two apps that hold the same meals are never added together. MyNetDiary first, then the fullest one. */
fun foodSource(kcalByApp: Map<String, Double>): String? = kcalByApp.keys.firstOrNull { "mynetdiary" in it.lowercase() } ?: kcalByApp.maxByOrNull { it.value }?.key

// ---------- StayFree's export ----------
/** Splits CSV text, with quotes and either comma, semicolon or tab between the cells. */
fun csv(text: String): List<List<String>> { val t = text.removePrefix("\uFEFF"); fun cuts(c: Char, l: String): Int { var q = false; return l.count { if (it == '"') q = !q; it == c && !q } }
    // a table has the same sign several times in a line; a comma in the sentences above it doesn't count
    val top = t.lineSequence().take(60).toList(); val seps = listOf(',', ';', '\t'); val sep = seps.maxByOrNull { c -> top.sumOf { l -> cuts(c, l).let { if (it >= 2) it else 0 } } * 1000 + top.sumOf { l -> cuts(c, l) } }!!
    val rows = ArrayList<List<String>>(); var row = ArrayList<String>(); val b = StringBuilder(); var q = false; var i = 0
    fun cell() { row += b.toString().trim(); b.clear() }; fun line() { cell(); if (row.any { it.isNotEmpty() }) rows += row; row = ArrayList() }
    while (i < t.length) { val c = t[i]; when { q && c == '"' && t.getOrNull(i + 1) == '"' -> { b.append('"'); i++ }; c == '"' -> q = !q; q -> b.append(c); c == sep -> cell(); c == '\n' -> line(); c != '\r' -> b.append(c) }; i++ }
    line(); return rows }

/** "1h 2m 3s", "45 min", "1:02:03". Null when it isn't a duration. */
fun seconds(s: String): Long? { val x = s.trim().lowercase(); if (x.isEmpty()) return null; if (x == "0") return 0
    Regex("""(\d+):(\d\d)(?::(\d\d))?""").matchEntire(x)?.let { m -> val (h, mi, se) = m.destructured; return h.toLong() * 3600 + mi.toLong() * 60 + (se.toLongOrNull() ?: 0) }
    val part = Regex("""(\d+(?:[.,]\d+)?)\s*(hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)\b\.?"""); if (part.replace(x, "").any { it.isLetterOrDigit() }) return null
    val l = part.findAll(x).toList(); if (l.isEmpty()) return null
    return l.sumOf { val n = it.groupValues[1].replace(',', '.').toDouble(); n * when (it.groupValues[2][0]) { 'h' -> 3600; 'm' -> 60; else -> 1 } }.roundToLong() }

private val WRITTEN = listOf("yyyy-M-d", "yyyy/M/d", "MMMM d, yyyy", "MMM d, yyyy", "d MMMM yyyy", "d MMM yyyy", "EEEE, MMMM d, yyyy", "EEE, MMM d, yyyy", "d.M.yyyy").map { DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.ENGLISH) }
private fun written(s: String): LocalDate? = WRITTEN.firstNotNullOfOrNull { f -> runCatching { LocalDate.parse(s, f) }.getOrNull() }
private val SLASH = Regex("""(\d{1,2})[/-](\d{1,2})[/-](\d{4})""")
/** A day written in one of the usual ways. [us]: 04/03 is April 3. */
internal fun dayOf(s: String, us: Boolean): Int? { val t = s.trim().trimEnd(',').let { x -> Regex("""^(\d{4}-\d{1,2}-\d{1,2})[T ].*""").matchEntire(x)?.groupValues?.get(1) ?: x }; return (written(t) ?: SLASH.matchEntire(t)?.let { m -> val (a, b, y) = m.destructured; runCatching { if (us) LocalDate.of(y.toInt(), a.toInt(), b.toInt()) else LocalDate.of(y.toInt(), b.toInt(), a.toInt()) }.getOrNull() })?.ep() }
/** Whether a column of dates can only be read with the month first. */
internal fun monthFirst(l: List<String>): Boolean = l.mapNotNull { SLASH.matchEntire(it.trim()) }.let { x -> x.any { it.groupValues[2].toInt() > 12 } && x.none { it.groupValues[1].toInt() > 12 } }

/** Phone minutes per day out of a StayFree CSV. Reads days across the top or days down the side. Throws with a plain reason when it can't. */
fun stayFree(text: String): Map<Int, Int> { val rows = csv(text); val cells = rows.flatten()
    // 03/04/2027 is 3 April unless some date in the file can only be month first
    val us = cells.mapNotNull { SLASH.matchEntire(it) }.let { l -> l.any { it.groupValues[2].toInt() > 12 } && l.none { it.groupValues[1].toInt() > 12 } }
    fun date(s: String): Int? = (written(s) ?: SLASH.matchEntire(s)?.let { m -> val (a, b, y) = m.destructured; runCatching { if (us) LocalDate.of(y.toInt(), a.toInt(), b.toInt()) else LocalDate.of(y.toInt(), b.toInt(), a.toInt()) }.getOrNull() })?.ep()
    fun total(r: List<String>) = r.any { it.lowercase().startsWith("total") }
    val sum = HashMap<Int, Long>(); val head = rows.indexOfFirst { r -> r.any { date(it) != null } }; require(head >= 0) { "No dates found in that file." }
    val across = rows[head].indices.filter { date(rows[head][it]) != null }
    if (across.size > 1 || rows[head].any { it.lowercase() in setOf("app", "app name", "apps") }) { val body = rows.drop(head + 1); val use = body.filterNot(::total).ifEmpty { body }
        across.forEach { k -> val d = date(rows[head][k])!!; use.forEach { r -> r.getOrNull(k)?.let(::seconds)?.let { sum.merge(d, it, Long::plus) } } }
    } else { val names = rows.getOrNull(head - 1); val whole = names?.indexOfFirst { it.lowercase().startsWith("total") }?.takeIf { it >= 0 }
        rows.drop(head).filterNot(::total).forEach { r -> val d = r.firstNotNullOfOrNull(::date) ?: return@forEach; val s = (if (whole != null) r.getOrNull(whole)?.let(::seconds) else r.firstNotNullOfOrNull { if (date(it) == null) seconds(it) else null }) ?: return@forEach; sum.merge(d, s, Long::plus) } }
    require(sum.isNotEmpty()) { "No usage times found in that file." }; require(sum.values.all { it <= 86400 }) { "Some days add up to more than 24 hours, so the file was left out." }
    return sum.mapValues { (it.value / 60.0).roundToInt() } }

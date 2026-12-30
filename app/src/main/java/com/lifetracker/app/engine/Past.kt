package com.lifetracker.app.engine

import java.io.*
import java.time.*
import java.util.zip.ZipInputStream
import org.json.JSONObject
import kotlin.math.*

/*
 * The past from other apps: Daylio's CSV, Loop Habit Tracker's export, StayFree's CSV, ActivityWatch's JSON, and any table with one row a day.
 *
 * Nothing that is already in a day is ever touched, only blanks are filled. The file is read on the device and forgotten.
 */

/** What a file holds, before anything is taken over. [ticks]: names of habits by day, [own]: trackers by name and day. [lost]: what could not be read, in words. */
class Past(val from: String, val days: Map<Int, DayLog>, val ticks: Map<Int, Set<String>> = emptyMap(), val own: Map<String, Map<Int, Double>> = emptyMap(), val lost: List<String> = emptyList()) {
    val all: Set<Int> = days.keys + ticks.keys + own.values.flatMap { it.keys }
    val habits: List<String> = ticks.values.flatten().groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    /** What there is, in a few words each. */
    val parts: List<Pair<String, Int>> get() = listOf("Mood" to days.values.count { it.mood != null }, "Notes" to days.values.count { it.note.isNotBlank() }, "Sleep" to days.values.count { it.bed != null }, "Steps" to days.values.count { it.steps != null }, "Phone" to days.values.count { it.phone != null }, "PC" to days.values.count { it.pc != null }, "Study" to days.values.count { it.outside != null }, "Weight" to days.values.count { it.weight != null }, "Water" to days.values.count { it.water != null }, "Calories" to days.values.count { it.kcal != null }).filter { it.second > 0 } }

/** Oldest day that is taken. Older ones are left out, so one wrong date can't stretch the calendar by decades. */
private const val YEARS = 12

/** Reads a file of another app. Throws with a plain reason when it can't. */
fun past(b: ByteArray, today: Int): Past { require(b.isNotEmpty()) { "That file is empty." }
    if (b.size > 3 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte()) return unzipped(b, today)
    require(!(b.size > 4 && b.decodeToString(0, 4) == "%PDF")) { "That is a PDF. Choose CSV when you export." }
    val t = text(b); if (t.trimStart().startsWith("{")) return watched(t, today)
    return table(t, today) }
/** ActivityWatch: hours at the computer from the watcher that sees if somebody is there, hours on the phone from the app on Android. Only sums per day are kept. */
private fun watched(t: String, today: Int): Past { val all = runCatching { JSONObject(t).optJSONObject("buckets") }.getOrNull(); require(all != null) { "That is not an export from ActivityWatch. Life Tracker backups open under Backup." }
    val pc = HashMap<Int, Double>(); val phone = HashMap<Int, Double>(); val zone = ZoneId.systemDefault(); val far = today - YEARS * 366; var bad = 0
    // a stretch over midnight belongs to both days
    fun add(to: HashMap<Int, Double>, from: Instant, secs: Double) { var a = from.atZone(zone); var left = secs; while (left > 0) { val next = a.toLocalDate().plusDays(1).atStartOfDay(zone); val part = min(left, Duration.between(a, next).toMillis() / 1000.0); val d = a.toLocalDate().toEpochDay().toInt(); if (d in far..today) to[d] = (to[d] ?: 0.0) + part; left -= part; if (part <= 0) break; a = next } }
    for (k in all.keys()) { val b = all.optJSONObject(k) ?: continue; val kind = b.optString("type"); val mobile = "android" in k.lowercase() || "android" in b.optString("client").lowercase(); val afk = kind == "afkstatus"; if (!afk && !(mobile && kind == "currentwindow")) continue; val ev = b.optJSONArray("events") ?: continue
        for (i in 0 until ev.length()) { val x = ev.optJSONObject(i) ?: continue; if (afk && x.optJSONObject("data")?.optString("status") != "not-afk") continue; val s = x.optDouble("duration", 0.0); if (!(s > 0) || s > 172800) continue; val at = runCatching { OffsetDateTime.parse(x.optString("timestamp")).toInstant() }.getOrNull(); if (at == null) { bad++; continue }; add(if (mobile) phone else pc, at, s) } }
    fun m(v: Double?) = v?.let { (it / 60).roundToInt().coerceAtMost(1439) }?.takeIf { it > 0 }
    val days = (pc.keys + phone.keys).associateWith { DayLog(pc = m(pc[it]), phone = m(phone[it])) }.filterValues { it.pc != null || it.phone != null }
    require(days.isNotEmpty()) { "ActivityWatch was here, but no time that can be counted." }; return Past("ActivityWatch", days, lost = listOfNotNull(if (bad > 0) "$bad rows without a date that can be read" else null)) }
private fun text(b: ByteArray): String { fun at(i: Int) = b.getOrElse(i) { 0 }.toInt() and 255
        return if (at(0) == 0xFF && at(1) == 0xFE) String(b, 2, b.size - 2, Charsets.UTF_16LE) else b.decodeToString().removePrefix("\uFEFF").let { if ('\uFFFD' in it) String(b, charset("windows-1250")) else it } }
/** Loop packs one table for all habits and one for each. The first is enough. */
private fun unzipped(b: ByteArray, today: Int): Past { var xl = false; ZipInputStream(ByteArrayInputStream(b)).use { z -> while (true) { val e = z.nextEntry ?: break; if (e.name.startsWith("xl/")) xl = true; if (e.name == "Checkmarks.csv" || e.name.substringAfterLast('/').let { it.endsWith(".csv") && it.startsWith("daylio") }) { val o = ByteArrayOutputStream(); val buf = ByteArray(8192); var n = 0; while (true) { val k = z.read(buf); if (k < 0) break; n += k; require(n < 40_000_000) { "That file is too large." }; o.write(buf, 0, k) }; return table(text(o.toByteArray()), today) } } }
    throw IllegalArgumentException(if (xl) "That is an Excel file. Choose CSV when you export." else "Nothing to read in that archive. In Loop, use Export as CSV.") }

private val MOODS: Map<String, Double> = buildMap { fun m(v: Double, s: String) = s.split(',').forEach { put(it, v) }
    m(10.0, "rad,amazing,awesome,fantastic,excellent,super,minunat,excelent,extraordinar,genial"); m(8.0, "good,great,happy,well,bine,fericit,fericita"); m(6.0, "meh,ok,okay,average,normal,neutral,so-so,asa si asa,normal,neutru,mediu"); m(4.0, "bad,sad,down,not good,rau,trist,trista,prost"); m(2.0, "awful,terrible,horrible,groaznic,oribil,ingrozitor") }
private val NUMBER = Regex("""-?\d+(?:[.,]\d+)?""")
private fun number(s: String): Double? { val t = s.trim().replace(" ", "").replace("\u00A0", ""); val x = if (Regex("""\d{1,3}(?:[.,]\d{3})+""").matches(t)) t.replace(",", "").replace(".", "") else t; return NUMBER.matchEntire(x.takeWhile { it.isDigit() || it in "-.," })?.value?.replace(',', '.')?.toDoubleOrNull() }

/** One column of a plain table: which part of a day it is. */
private class Col(val words: String, val put: (DayLog, String) -> DayLog?)
private fun hours(s: String, bare: Double): Double? = seconds(s)?.let { it / 3600.0 } ?: number(s)?.let { if (it > bare) it / 60 else it }
private val COLS = listOf(
    Col("mood|stare|dispozitie") { l, s -> MOODS[folded(s.trim())]?.let { l.copy(mood = it) } ?: number(s)?.takeIf { it in 1.0..10.0 }?.let { l.copy(mood = it) } }, Col("steps|pasi|step count") { l, s -> number(s)?.takeIf { it in 0.0..100000.0 }?.let { l.copy(steps = it) } },
    Col("sleep|somn|hours slept|sleep duration") { l, s -> hours(s, 24.0)?.takeIf { it in .5..20.0 }?.let { h -> l.copy(bed = Math.floorMod(420 - (h * 60).roundToInt(), 1440), wake = 420) } }, Col("weight|greutate|weight kg") { l, s -> number(s)?.takeIf { it in 25.0..350.0 }?.let { l.copy(weight = it) } },
    Col("water|apa|water ml") { l, s -> number(s)?.takeIf { it >= 0 }?.let { v -> l.copy(water = if (v <= 15) v * 1000 else min(v, 10000.0)) } }, Col("calories|calorii|kcal|energy kcal") { l, s -> number(s)?.takeIf { it in 0.0..15000.0 }?.let { l.copy(kcal = it) } }, Col("protein|proteine|protein g") { l, s -> number(s)?.takeIf { it in 0.0..1000.0 }?.let { l.copy(protein = it) } },
    Col("study|studiu|homework|study hours") { l, s -> hours(s, 18.0)?.takeIf { it in 0.0..24.0 }?.let { l.copy(outside = (it * 60).roundToInt().coerceAtMost(1439)) } }, Col("phone|telefon|screen time|phone time") { l, s -> hours(s, 24.0)?.takeIf { it in 0.0..23.98 }?.let { l.copy(phone = (it * 60).roundToInt()) } }, Col("pc|computer|pc time") { l, s -> hours(s, 24.0)?.takeIf { it in 0.0..23.98 }?.let { l.copy(pc = (it * 60).roundToInt()) } },
    Col("focus|concentrare") { l, s -> number(s)?.let { if (it <= 10) it * 10 else it }?.takeIf { it in 1.0..100.0 }?.let { l.copy(focus = it) } }, Col("productivity|productivitate") { l, s -> number(s)?.takeIf { it in 1.0..10.0 }?.let { l.copy(prod = it) } }, Col("note|notes|nota|note text|journal|jurnal|comment") { l, s -> s.trim().takeIf { it.isNotEmpty() }?.let { l.copy(note = it.take(4000)) } })
private fun plainNote(s: String) = s.replace(Regex("<br ?/?>|</p>|</div>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]{1,60}>"), "").replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").trim()

private fun table(t: String, today: Int): Past { val rows = csv(t).filter { r -> r.any { it.isNotBlank() } }; require(rows.isNotEmpty()) { "That file is empty." }
    val far = today - YEARS * 366; fun ok(d: Int?) = d?.takeIf { it in far..today }
        val names = rows[0].map { folded(it.trim()) }
    // Daylio: "full_date,date,weekday,time,mood,activities,note_title,note", once without the first column and with a year
    if ("mood" in names && "activities" in names) return daylio(rows, names, ::ok)
    // Loop: "Date,Read,Walk," and a word or a number for each day
    val marks = setOf("yes_manual", "yes_auto", "no", "skip", "unknown", "2", "1", "0", "-1", "3"); if (names[0] == "date" && names.size > 1 && rows.size > 1 && rows.drop(1).take(40).all { r -> r.drop(1).all { it.isBlank() || it.lowercase() in marks || it.toLongOrNull() != null } } && rows.drop(1).take(400).any { r -> r.drop(1).any { it.uppercase() in setOf("YES_MANUAL", "NO", "UNKNOWN") } || r.drop(1).all { it.isBlank() || it in marks } && names.drop(1).none { n -> COLS.any { c -> n in c.words.split('|') } } }) return loop(rows, ::ok)
    // any table with a day and columns whose names say what they are
    val head = rows.take(15).indexOfFirst { r -> r.any { folded(it.trim()) in setOf("date", "day", "data", "zi", "ziua", "full_date") } }
    if (head >= 0) { val h = rows[head].map { folded(it.trim()).replace(Regex("""[\s_]+"""), " ").replace(Regex("""\s*[\[(].*"""), "") }; val at = h.indexOfFirst { it in setOf("full date", "date", "day", "data", "zi", "ziua") }; val use = h.indices.filter { it != at }.mapNotNull { i -> COLS.firstOrNull { c -> h[i] in c.words.split('|') }?.let { i to it } }
        if (use.isNotEmpty() && at >= 0) { val us = monthFirst(rows.drop(head + 1).map { it.getOrElse(at) { "" } }); val out = HashMap<Int, DayLog>(); var bad = 0; for (r in rows.drop(head + 1)) { val d = ok(dayOf(r.getOrElse(at) { "" }, us)); if (d == null) { bad++; continue }; var l = out[d] ?: DayLog(); for ((i, c) in use) { val s = r.getOrElse(i) { "" }; if (s.isNotBlank()) c.put(l, s)?.let { l = it } }; if (!l.isEmpty) out[d] = l }
            // a scale from 1 to 5 becomes one to 10, once it is clear that it is one
            val top = out.values.mapNotNull { it.mood }.maxOrNull() ?: 0.0; val five = out.values.count { it.mood != null } >= 10 && top <= 5.0; val days = if (five) out.mapValues { (_, l) -> l.mood?.let { m -> l.copy(mood = m * 2) } ?: l } else out
            require(days.isNotEmpty()) { "The columns are there, but no days that can be read." }; return Past("A table", days, lost = listOfNotNull(if (bad > 0) "$bad rows without a date that can be read" else null, h.indices.filter { i -> i != at && h[i].isNotBlank() && use.none { it.first == i } }.takeIf { it.isNotEmpty() }?.joinToString(", ", "Columns left out: ") { rows[head][it].trim() })) } }
    // StayFree and the like: usage times by day
    val phone = runCatching { stayFree(t) }.getOrNull()?.filterKeys { ok(it) != null }; if (!phone.isNullOrEmpty()) return Past("StayFree", phone.mapValues { DayLog(phone = it.value.coerceAtMost(1439)) })
    throw IllegalArgumentException("I can't tell what this file is. It needs a column with the date, and one named mood, steps, sleep or similar.") }

private fun daylio(rows: List<List<String>>, names: List<String>, ok: (Int?) -> Int?): Past { fun col(n: String) = names.indexOf(n)
        val cf = col("full_date"); val cd = col("date"); val cy = col("year"); val cm = col("mood"); val ca = col("activities"); val ct = col("note_title"); val cn = col("note")
    class Entry(val mood: Double?, val acts: List<String>, val note: String); val by = sortedMapOf<Int, ArrayList<Entry>>(); val odd = LinkedHashSet<String>(); var bad = 0
    for (r in rows.drop(1)) { fun at(i: Int) = if (i < 0) "" else r.getOrElse(i) { "" }.trim()
        val d = ok(if (cf >= 0) dayOf(at(cf), false) else dayOf("${at(cd)} ${at(cy)}", false) ?: dayOf("${at(cd)}, ${at(cy)}", false)); if (d == null) { bad++; continue }
        val m = folded(at(cm)); val v = MOODS[m]; if (v == null && m.isNotEmpty()) odd += at(cm); by.getOrPut(d) { ArrayList() } += Entry(v, at(ca).split('|').map { it.trim() }.filter { it.isNotEmpty() }, listOf(plainNote(at(ct)), plainNote(at(cn))).filter { it.isNotBlank() }.joinToString("\n")) }
    require(by.isNotEmpty()) { "No days that can be read in that file." }
    // the file lists the newest entry first, the note of a day reads the other way round
    val days = by.mapValues { (_, l) -> DayLog(mood = l.mapNotNull { it.mood }.takeIf { it.isNotEmpty() }?.average()?.let { (it * 2).roundToInt() / 2.0 }, note = l.reversed().map { it.note }.filter { it.isNotBlank() }.joinToString("\n\n").take(4000)) }.filterValues { !it.isEmpty }
    val acts = by.values.flatMap { l -> l.flatMap { it.acts }.toSet() }.groupingBy { it }.eachCount().filterValues { it >= 5 }.entries.sortedByDescending { it.value }.take(12).map { it.key }
    return Past("Daylio", days, own = acts.associateWith { a -> by.filterValues { l -> l.any { a in it.acts } }.mapValues { 1.0 } }, lost = listOfNotNull(odd.takeIf { it.isNotEmpty() }?.take(6)?.joinToString(", ", "Moods I don't know: "), if (bad > 0) "$bad rows without a date that can be read" else null)) }

private fun loop(rows: List<List<String>>, ok: (Int?) -> Int?): Past { val names = rows[0].map { it.trim() }; val out = HashMap<Int, MutableSet<String>>(); var bad = 0; val old = rows.drop(1).none { r -> r.drop(1).any { it.any(Char::isLetter) } }
    for (r in rows.drop(1)) { val d = ok(dayOf(r[0], false)); if (d == null) { bad++; continue }; for (i in 1 until min(names.size, r.size)) { val s = r[i].trim().uppercase(); val n = names[i]; if (n.isEmpty()) continue; if (s == "YES_MANUAL" || old && s == "2" || (s.toLongOrNull() ?: 0) >= 1000) out.getOrPut(d) { HashSet() } += n.take(40) } }
    require(out.isNotEmpty()) { "The habits are there, but none of them was ever ticked." }; return Past("Loop Habit Tracker", emptyMap(), out, lost = listOfNotNull(if (bad > 0) "$bad rows without a date that can be read" else null)) }

/** Fills the blanks of [this] with what the file has. The first day moves back, so the past counts. */
fun AppData.bring(p: Past, today: Int): AppData { if (p.all.isEmpty()) return this; val first = p.all.min(); var a = this
    // habits: the ones you already have, by name, then free places, the most used first
    val slot = HashMap<String, Int>(); for (n in p.habits) { val start = p.ticks.filterValues { n in it }.keys.min(); val have = (0 until HABIT_SLOTS).firstOrNull { folded(a.habitName(it, today)) == folded(n) } ?: (0 until HABIT_SLOTS).firstOrNull { s -> a.habitNames.none { it.slot == s && it.name.isNotBlank() } } ?: continue
        slot[n] = have; val before = a.habitNames.filter { it.slot == have }.minByOrNull { it.date }; if (before == null || before.date > start) a = a.copy(habitNames = a.habitNames + NameChange(start, have, n)) }
    val tracker = HashMap<String, String>(); for ((n, l) in p.own) { val t = a.trackers.firstOrNull { folded(it.name) == folded(n) } ?: Tracker(name = n.take(30), kind = "yes", since = l.keys.min()).also { x -> a = a.copy(trackers = a.trackers + x) }; tracker[n] = t.id }
    val days = HashMap(a.days); for (d in p.all) { val old = days[d] ?: DayLog(); val new = p.days[d] ?: DayLog(); var l = old.copy(bed = old.bed ?: new.bed?.takeIf { old.wake == null }, wake = old.wake ?: new.wake?.takeIf { old.bed == null }, steps = old.steps ?: new.steps, weight = old.weight ?: new.weight, water = old.water ?: new.water, kcal = old.kcal ?: new.kcal, protein = old.protein ?: new.protein, outside = old.outside ?: new.outside, focus = old.focus ?: new.focus, prod = old.prod ?: new.prod, mood = old.mood ?: new.mood, phone = old.phone ?: new.phone, pc = old.pc ?: new.pc, note = old.note.ifBlank { new.note })
        p.ticks[d]?.mapNotNull { slot[it] }?.let { l = l.copy(habits = l.habits + it) }; for ((n, m) in p.own) m[d]?.let { v -> val id = tracker.getValue(n); if (id !in l.own) l = l.track(id, v) }; if (!l.blank) days[d] = l }
    return a.copy(days = days, start = min(a.start, first)) }
/** Habits that found no place. */
fun AppData.noRoom(p: Past, today: Int): List<String> { val free = (0 until HABIT_SLOTS).count { s -> habitNames.none { it.slot == s && it.name.isNotBlank() } }; return p.habits.filter { n -> (0 until HABIT_SLOTS).none { folded(habitName(it, today)) == folded(n) } }.drop(free) }

package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Pictures made from recaps: what is on them, and above all what never is. */
class ShareTest {
    private val today = day(2028, 1, 10); private val demo = Demo.make(today, days = 380, start = LOCK)
    private fun all(d: AppData): List<Triple<Recap, String, List<Shot>>> { val sn = Snap(d, today); val l = RecapList(sn, false); assertTrue(l.weeks.size > 40 && l.months.size > 10 && l.years == listOf(2027))
        return l.years.map { Recap.year(sn, it) to "year" }.plus(l.months.map { Recap.month(sn, it) to "month" }).plus(l.weeks.map { Recap.week(sn, it) to "week" }).map { (r, k) -> Triple(r, k, shots(r, k)) } }
    private fun words(x: Triple<Recap, String, List<Shot>>) = x.third.flatMap { listOf(it.big, it.unit, it.say) } + shotFacts(x.first, true).flatMap { listOf(it.first, it.second) }

    @Test fun everyRecapHasPictures() { all(demo).forEach { (r, k, l) -> assertTrue("$k ${r.from}", l.size >= 5); assertEquals(l.size, l.map { it.id }.toSet().size); assertEquals("all", l[0].id); assertEquals("${r.logged}", l[1].big); assertTrue(k == "week" || l.any { it.id == "who" }); l.drop(1).forEach { assertTrue(it.id, it.big.isNotBlank() && "NaN" !in it.big + it.say) } } }
    @Test fun privateThingsStayOff() { val open = demo.copy(nums = demo.nums + ("counter" to 1.0)); all(open).forEach { x -> words(x).forEach { w -> listOf("lei", "counter", "clean", "spend", "partner", "weight", "came in").forEach { bad -> assertFalse("$w has $bad", Regex("\\b$bad", RegexOption.IGNORE_CASE).containsMatchIn(w)) } } }
        val notes = open.days.values.map { it.note }.filter { it.length > 5 }; assertTrue(notes.isNotEmpty()); all(open).forEach { x -> val t = words(x).joinToString("|"); notes.forEach { assertFalse(it, it in t) } } }
    @Test fun hiddenCategoriesStayOff() { val hid = demo.copy(nums = demo.nums + Cat.entries.filter { it != Cat.MOOD }.associate { "off_${it.name}" to 1.0 }); all(hid).forEach { x -> assertTrue(x.third.joinToString { it.id }, x.third.all { it.id in setOf("all", "map", "who", "streak") }); shotFacts(x.first, true).forEach { assertTrue(it.first, it.first in setOf("Days logged", "Life Score", "Longest streak")) } } }
    @Test fun habitCanBeLeftOut() { all(demo).forEach { (r, _, _) -> assertTrue(shotFacts(r, false).none { it.third }) } }
    @Test fun picturesSpeakRomanian() { try { Lang.load(File("src/main/assets/ro.json").readText()); val miss = java.util.TreeSet<String>(); Lang.missing = miss; all(demo).forEach { x -> x.third.forEach { if (!it.own) tr(it.big); tr(it.unit); tr(it.say) }; shotFacts(x.first, true).forEach { tr(it.first); if (!it.third) tr(it.second) } }
        listOf("Share", "Story", "Post", "My name", "Habit", "Save", "More apps", "In your gallery", "That didn't work. Try another app.", "Colour 1", "Sample data", "Your picture", "Story, WhatsApp or anywhere else. Money and notes are never on it.", "Share this card", "Rough", "Great", "Close", "5 Jan to 11 Jan", "January", "Life Tracker 1.8. Everything stays on this phone.").forEach { tr(it) }; assertTrue(miss.joinToString("\n"), miss.isEmpty()) } finally { Lang.missing = null; Lang.off() } }
}

package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** Every journal achievement can really be earned, and none of them is ever shown to a friend. */
class PagesTest {
    private val d0 = LOCK + 40
    private fun got(days: Map<Int, DayLog>, marks: Map<String, Int> = emptyMap()): Set<String> = earned(Deeds(Snap(AppData(start = LOCK, days = days, marks = marks), (days.keys + d0).max()))).map { it.id }.filter { it.startsWith("j_") }.toSet()
    private val seen = HashSet<String>()
    private fun need(id: String, days: Map<Int, DayLog>) { seen += "j_$id"; got(days).let { assertTrue("$id not in $it", "j_$id" in it) } }
    private fun not(id: String, days: Map<Int, DayLog>) = assertFalse(id, "j_$id" in got(days))
    private fun n(t: String, m: Double? = null) = DayLog(note = t, mood = m)
    private fun at(id: String, t: String, d: Int = d0) = need(id, mapOf(d to n(t)))
    private fun no(id: String, t: String, d: Int = d0) = not(id, mapOf(d to n(t)))
    private fun times(id: String, c: Int, t: String) { need(id, (0 until c).associate { d0 + it to n(t) }); if (c > 1) not(id, (0 until c - 1).associate { d0 + it to n(t) }) }
    private fun next(wd: Int) = (d0..d0 + 7).first { it.date().dayOfWeek.value == wd }

    @Test fun everyOneCanBeEarned() {
        listOf(200, 2500, 10000, 25000, 50000).forEach { k -> need("words$k", (0 until k / 100).associate { LOCK + it to n("a ".repeat(100)) }) }; not("words200", mapOf(d0 to n("a ".repeat(199))))
        listOf(3, 7, 14, 30, 100).forEach { k -> need("row$k", (0 until k).associate { LOCK + it to n("ok $it") }); not("row$k", (0 until k - 1).associate { LOCK + it to n("ok $it") }) }
        listOf(3, 10, 25, 50).forEach { k -> need("tags$k", (0 until k).associate { LOCK + it to n("#tag$it") }) }; listOf(40, 150, 300, 700).forEach { k -> at("one$k", "a ".repeat(k)); no("one$k", "a ".repeat(k - 1)) }
        val m = day(2027, 2, 1); need("month", (0..27).associate { m + it to n("ok") }); not("month", (0..26).associate { m + it to n("ok") }); times("cast", 15, "#ana"); at("five", "#aa #bb #cc #dd #ee"); need("good", (0..4).associate { d0 + it to n("#ana", 8.0) }); not("good", (0..4).associate { d0 + it to n("#ana", 7.0) })
        need("hard", (0..4).associate { d0 + it to n("ok", 3.0) }); need("rainy", (0..9).associate { d0 + it to n("ok", 9.0) }); need("year", mapOf(day(2027, 3, 3) to n("ok"), day(2028, 3, 3) to n("ok"))); at("first", "ok", LOCK); at("last", "ok", day(2027, 12, 31))
        val k = got(emptyMap(), mapOf("asked" to 20, "notefind" to 1, "flashback" to 1, "otherq" to 10)); listOf("ask", "press", "find", "flash", "next").forEach { seen += "j_$it"; assertTrue(it, "j_$it" in k) }; assertFalse("j_press" in got(emptyMap(), mapOf("asked" to 19)))
        at("caps", "WHAT A DAY THIS WAS"); no("caps", "WHAT A day THIS WAS"); no("caps", "OK"); at("bang", "wow!!!!!"); no("bang", "wow!!!!"); at("emoji", "🎉🎉"); no("emoji", "🎉 a"); at("digits", "1234"); no("digits", "12 am"); at("dots", "and then..."); at("ques", "why?"); at("three", "one\ntwo\nthree"); no("three", "one\ntwo"); at("drabble", "a ".repeat(100)); no("drabble", "a ".repeat(101))
        at("noth", "Nimic."); no("noth", "nothing beats a good long walk"); at("obv", "Monday again", next(1)); at("obv", "Iar luni", next(1)); no("obv", "Monday again", next(2)); at("longw", "deinstitutionalizare"); no("longw", "a-b-c-d-e-f-g-h-i-j-k-l-m-n-o-p-q-r-s"); at("fox", "The quick brown fox jumps over the lazy dog"); at("dear", "Dragă jurnalule"); no("dear", "Oh dear"); at("haha", "hahaha")
        need("copy", mapOf(d0 to n("Same old"), d0 + 1 to n("same old"))); not("copy", mapOf(d0 to n("ok"), d0 + 1 to n("ok")))
        at("dream", "Am visat ceva"); no("dream", "Am vizitat ceva"); times("cat", 3, "the cat sat"); no("cat", "category"); times("dog", 3, "câinele doarme"); times("rain", 5, "it rained"); times("exam", 5, "examen la mate"); at("beach", "la plajă"); at("hill", "la munte"); at("gran", "la bunica"); times("pals", 10, "cu prietenii"); times("thanks", 10, "grateful"); times("tomo", 10, "maine"); times("fin", 5, "în sfârșit"); times("music", 5, "un concert"); at("trip", "in vacanță")
        assertEquals("not covered", emptySet<String>(), FEATS.map { it.id }.filter { it.startsWith("j_") }.toSet() - seen) }
    @Test fun notesStayPrivate() { assertTrue(FEATS.filter { it.id.startsWith("j_") }.all { it.quiet }); val s = sideOf(Snap(AppData(start = LOCK, days = (LOCK..LOCK + 9).associateWith { n("Dragă jurnalule", 7.0) }, feats = FEATS.filter { it.id.startsWith("j_") }.associate { it.id to LOCK }), LOCK + 9), "a".repeat(16), VERSUS); assertTrue(s.feats.isEmpty()) }
    @Test fun emptyNotesGiveNothing() { assertTrue(got(mapOf(d0 to DayLog(mood = 5.0, note = "  "))).isEmpty()) }
    @Test fun idsAreUnique() { assertEquals(FEATS.size, FEATS.map { it.id }.toSet().size); assertEquals("same name twice", emptyList<String>(), FEATS.groupingBy { it.name }.eachCount().filter { it.value > 1 }.keys.toList()) }
}

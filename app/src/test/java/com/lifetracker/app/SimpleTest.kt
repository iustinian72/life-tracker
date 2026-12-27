package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** What version 1.2 added: plain conclusions, next steps, what-if and studies. */
class SimpleTest {
    private val today = day(2027, 7, 1)
    private val demo = Demo.make(today)

    @Test fun conclusionsMatchTheNumbers() { val out = StringBuilder()
        for (back in listOf(0, 1, 9, 40, 100, 170)) { val t = today - back; val sn = Snap(demo.copy(days = demo.days.filterKeys { it <= t }, txs = demo.txs.filter { it.date <= t }), t); val b = sn.say; val e = sn.e; out.append("== ${Fmt.date(t)}\n${b.headline}\n")
            assertTrue(b.home.size in 1..4); b.home.forEach { out.append("  [${it.mood}] ${it.text}\n") }
            val scored = e.cats.filter { e[S.of(it)][e.li].ok }; b.home.firstOrNull { "strong side" in it.text }?.let { x -> assertEquals(scored.maxOf { e[S.of(it)][e.li] }, e[S.of(x.cat!!)][e.li], 1e-9) }; b.home.firstOrNull { "a bit quiet" in it.text }?.let { x -> assertEquals(scored.minOf { e[S.of(it)][e.li] }, e[S.of(x.cat!!)][e.li], 1e-9) }
            e.cats.forEach { c -> val l = b.of(c); assertTrue(l.isNotEmpty()); l.forEach { out.append("    ${c.short}: [${it.mood}] ${it.text}\n") }; b.weakest(c)?.let { assertTrue(e[it][e.li] < 85 && it.cat == c) } }
            (b.home + e.cats.flatMap { b.of(it) }).forEach { x -> assertFalse(x.text, "NaN" in x.text || "–" in x.text || "null" in x.text) } }
        System.getProperty("ltExport")?.let { java.io.File(it, "say.txt").writeText(out.toString()) } }

    @Test fun plainLawsKeepTheirDirection() { val sn = Snap(demo, today); var n = 0
        (sn.ins.sameDay + sn.ins.nextDay).filter { it.good != 0 && it.about.size == 2 && it.strength >= demo.num("a_lawr") }.forEach { l -> val r = l.value.replace("+", "").toDoubleOrNull() ?: return@forEach; val t = Briefs.simple(l); val y = l.about[1]; n++
            val high = if (y == S.LIFE) "a higher Life Score" else Insights.more(y); assertEquals("${l.text} / $t", r > 0, t.substringAfter("go with ").startsWith(high)) }
        assertTrue("checked $n", n > 2)
        sn.say.helps.forEach { assertEquals(1, it.second.good) }; sn.say.hurts.forEach { assertEquals(-1, it.second.good) } }

    @Test fun whatIfAgreesWithTheApp() { val e = Engine(demo, today); for (d in listOf(today, today - 5, today - 60)) { val l = demo.days[d] ?: continue; val real = Engine(demo.copy(days = demo.days.filterKeys { it <= d }), d); assertEquals(real[S.LIFE].last(), whatIf(demo, d, l), 1e-9) }; assertTrue(e.n > 0) }
    @Test fun boostsAreRealAndSorted() { val d = demo.copy(days = demo.days + (today to DayLog(bed = 1380, wake = 420, steps = 3000.0, water = 500.0, mood = 6.0, focus = 60.0, school = 30))); val b = boosts(d, today); assertTrue(b.isNotEmpty() && b.size <= 3); assertEquals(b.map { it.gain }, b.map { it.gain }.sortedDescending())
        val cur = Engine(d, today)[S.LIFE].last(); b.forEach { x -> assertEquals(x.text, cur + x.gain, Engine(d.copy(days = d.days + (today to x.after)), today)[S.LIFE].last(), 1e-9); assertTrue(x.gain >= .5) }
        assertTrue("nothing logged, nothing promised", boosts(demo.copy(days = demo.days - today), today).isEmpty()); assertFalse(boosts(d.copy(nums = d.nums + ("off_HEALTH" to 1.0)), today).any { it.cat == Cat.HEALTH }) }
    @Test fun emptyAppSpeaksToo() { val sn = Snap(AppData(), day(2026, 12, 26)); assertTrue(sn.say.headline.isNotEmpty()); Cat.entries.forEach { assertTrue(sn.say.of(it).isNotEmpty()) }; assertTrue(boosts(AppData(), day(2026, 12, 26)).isEmpty())
        val one = AppData(start = today, days = mapOf(today to DayLog(water = 250.0))); Snap(one, today).say.home.forEach { assertFalse(it.text, "NaN" in it.text || "–" in it.text) } }
    @Test fun studiesCoverEverything() { assertEquals(STUDIES.size, STUDIES.map { it.title }.toSet().size); Cat.entries.forEach { c -> assertTrue(c.label, STUDIES.count { it.cat == c } >= 3) }; STUDIES.forEach { assertTrue(it.source, Regex("(19|20)\\d\\d").containsMatchIn(it.source)) }
        val cats = listOf(Cat.MOOD); val seen = (0 until 40).map { studyOf(today + it, cats) }; assertTrue(seen.all { it.cat == null || it.cat == Cat.MOOD }); assertEquals(studiesFor(cats).toSet(), seen.toSet()) }
}

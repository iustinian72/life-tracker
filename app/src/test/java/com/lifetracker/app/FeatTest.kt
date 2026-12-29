package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test

/** What version 1.7 added: achievements that arrive steadily, and widgets that hide what you hide. */
class FeatTest {
    @Test fun everyOneIsUniqueAndSafe() { assertEquals(FEATS.size, FEATS.map { it.id }.toSet().size); assertEquals("names", FEATS.size, FEATS.map { it.name }.toSet().size); assertTrue("${FEATS.size}", FEATS.size > 200); Rarity.entries.forEach { r -> assertTrue("$r", FEATS.count { it.rarity == r } >= 10) }
        assertEquals("grammar", emptyList<String>(), FEATS.map { it.how }.filter { Regex("\\b1 (days|times|challenges|hours|people|habits|achievements)\\b").containsMatchIn(it) }); assertEquals("no icon", emptyList<String>(), FEATS.filter { iconFor(it.icon) == null }.map { it.id }); FEATS.forEach { f -> assertTrue(f.id, f.joke.length > 3 && f.how.isNotBlank() && iconFor(f.icon) != null) }; for (a in listOf(AppData(), AppData(start = LOCK, days = mapOf(LOCK to DayLog(mood = 7.0))), Demo.make(day(2027, 7, 1)))) { val d = Deeds(Snap(a, if (a.days.size > 1) day(2027, 7, 1) else LOCK)); FEATS.forEach { assertTrue(it.id, it.have(d) >= 0) } }
        assertTrue(earned(Deeds(Snap(AppData(), LOCK))).isEmpty()); println(FEATS.size.toString() + " achievements: " + Rarity.entries.joinToString { r -> "${r.label} ${FEATS.count { it.rarity == r }}" }) }

    /** Lives through 400 days, using the app a little like a person would. */
    private fun live(seed: Long, skip: Double, days: Int = 400): List<Int> { val full = Demo.make(LOCK + days, days = days + 1, seed = seed, start = LOCK); val rnd = java.util.Random(seed); var a = full.copy(days = emptyMap(), txs = emptyList(), feats = emptyMap(), marks = emptyMap(), start = LOCK); val out = ArrayList<Int>(); val by = full.txs.groupBy { it.date }
        for (t in LOCK..LOCK + days) { if (rnd.nextDouble() >= skip) full.days[t]?.let { a = a.copy(days = a.days + (t to it), txs = a.txs + (by[t] ?: emptyList())) }; if (rnd.nextInt(3) == 0) a = a.dared(t, true)
            val m = listOf("theme", "icon", "backup", "breathe", "timer", "whatif", "rewind", "guide", "poke", "undo", "hello", "version", "moon"); if (rnd.nextInt(6) == 0) m[rnd.nextInt(m.size)].let { k -> a = a.copy(marks = a.marks + (k to (a.marks[k] ?: 0) + 1)) }
            val w = wins(Snap(a, t)); val l = w.waiting.take(w.today); assertTrue(l.size <= PER_DAY); a = a.copy(feats = a.feats + l.associate { it.id to t }); out += l.size }
        return out }
    @Test fun theyArriveSteadily() { val o = StringBuilder(); for ((s, k) in listOf(7L to .03, 23L to .25)) { val l = live(s, k); val w = l.chunked(7).map { it.sum() }; val m = l.chunked(30).map { it.sum() }; o.append("skips ${(k * 100).toInt()}%: weeks ${w.take(8)}, months $m, total ${l.sum()}, longest wait ${l.joinToString("") { if (it > 0) "x" else "." }.split("x").maxOf { it.length }} days\n"); println(o.lines().dropLast(1).last())
            assertTrue("first day", l[0] in 1..2); assertTrue("first week ${w[0]}", w[0] in 3..5); m.take(12).forEachIndexed { i, n -> assertTrue("month ${i + 1}: $n", n in (if (k < .1) 6 else 1)..20) }; assertTrue("some are left after a year", l.sum() < FEATS.size - 25) } }
    @Test fun oldHistoryIsQuiet() { val t = day(2027, 7, 1); val a = Demo.make(t); val e = earned(Deeds(Snap(a, t))); assertTrue(e.size > 20); val b = a.catchUp(e, t); val w = wins(Snap(b, t)); /* the ones just received lift the level, and that brings a few more */ assertTrue("${w.waiting.size}", w.waiting.size <= 8); assertEquals(PER_DAY, w.today); assertTrue(wins(Snap(a.copy(nums = a.nums + ("feats_off" to 1.0)), t)).waiting.isEmpty()); assertEquals(b.feats, AppData.restore(AppData.backup(b)).feats) }
    @Test fun hiddenCategoriesGiveNone() { val t = day(2027, 7, 1); val a = Demo.make(t).let { it.copy(nums = it.nums + ("off_SCREEN" to 1.0)) }; assertTrue(earned(Deeds(Snap(a, t))).none { it.cat == Cat.SCREEN }) }

    @Test fun widgetsHideWhatYouHide() { val t = day(2027, 7, 1); val d = Demo.make(t); val o = faceOf(Snap(d.copy(nums = d.nums + ("counter" to 1.0)), t)); assertTrue(listOf("life", "sleep", "steps", "kcal", "screen", "safe", "habits", "fc").all { o.has(it) }); assertFalse("ounter" in o.toString()); val loud = faceOf(Snap(d.copy(nums = d.nums + ("counter" to 1.0), days = d.days.mapValues { (_, l) -> l.copy(counter = 2, partner = true, note = "secretnote") }), t)).toString(); assertFalse("ounter" in loud); assertFalse("secretnote" in loud); assertFalse("artner" in loud)
        val h = faceOf(Snap(d.copy(nums = d.nums + Cat.entries.filter { it != Cat.MOOD }.associate { "off_" + it.name to 1.0 }), t)); listOf("sleep", "steps", "water", "kcal", "screen", "safe", "spent", "habits").forEach { assertFalse(it, h.has(it)) }; assertEquals(1, h.getJSONArray("cats").length()); assertFalse("NaN" in h.toString()); assertNotNull(faceOf(Snap(AppData(), LOCK))) }
    /** The sample year shows medals too, on days that exist. */
    @Test fun theSampleHasMedals() { val t = day(2028, 3, 10); val d = Demo.make(t); val m = medals(d, t); assertTrue("${m.size}", m.size > 40); assertTrue(m.values.all { it in d.start..t }); assertTrue(m.values.toSet().size > 30) }
    /** A log left open in the evening is not there any more the next day, whatever lies on top of it or below. */
    @Test fun theLogOfAnEndedDayIsLeft() { val d = LOCK + 40; val n = com.lifetracker.app.ui.Nav(com.lifetracker.app.ui.Page.Home); n.go(com.lifetracker.app.ui.Page.More); n.go(com.lifetracker.app.ui.Page.Log(d)); n.go(com.lifetracker.app.ui.Page.Sub("Habits")); n.leave(d); assertEquals(listOf(com.lifetracker.app.ui.Page.Home, com.lifetracker.app.ui.Page.More, com.lifetracker.app.ui.Page.Sub("Habits")), n.stack.toList())
        n.go(com.lifetracker.app.ui.Page.Log(d + 1)); n.leave(d); assertEquals("another day stays", com.lifetracker.app.ui.Page.Log(d + 1), n.top); n.leave(d + 1); assertEquals(com.lifetracker.app.ui.Page.Sub("Habits"), n.top) }
}

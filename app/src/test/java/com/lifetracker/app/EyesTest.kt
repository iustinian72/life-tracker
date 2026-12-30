package com.lifetracker.app

import org.junit.Assert.*
import org.junit.Test

/** Colours and pages of the phone itself. */
class EyesTest {
    /** The second colour set: six levels nobody mixes up, and words on their badges that can be read. */
    @Test fun levelsStayApartForEveryEye() { fun lin(c: Float) = if (c <= .04045f) c / 12.92 else Math.pow((c + .055) / 1.055, 2.4)
        val eyes = mapOf("usual" to doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), "deutan" to doubleArrayOf(.367322, .860646, -.227968, .280085, .672501, .047413, -.011820, .042940, .968881), "protan" to doubleArrayOf(.152286, 1.052583, -.204868, .114503, .786281, .099216, -.003882, -.048116, 1.051998), "tritan" to doubleArrayOf(1.255528, -.076749, -.178779, -.078411, .930809, .147602, .004733, .691367, .303900))
        fun lab(c: androidx.compose.ui.graphics.Color, m: DoubleArray): DoubleArray { val r = doubleArrayOf(lin(c.red), lin(c.green), lin(c.blue)); val q = (0..2).map { i -> (0..2).sumOf { m[i * 3 + it] * r[it] }.coerceIn(0.0, 1.0) }; fun f(x: Double) = if (x > .008856) Math.cbrt(x) else 7.787 * x + 16 / 116.0
            val x = f((.4124 * q[0] + .3576 * q[1] + .1805 * q[2]) / .9505); val y = f(.2126 * q[0] + .7152 * q[1] + .0722 * q[2]); val z = f((.0193 * q[0] + .1192 * q[1] + .9505 * q[2]) / 1.089); return doubleArrayOf(116 * y - 16, 500 * (x - y), 200 * (y - z)) }
        eyes.forEach { (n, m) -> val l = (1..6).map { lab(com.lifetracker.app.ui.toneOf(it, false, true).fill, m) }; for (i in l.indices) for (j in 0 until i) { val d = Math.sqrt((0..2).sumOf { (l[i][it] - l[j][it]).let { x -> x * x } }); assertTrue("$n ${j + 1} and ${i + 1}: $d", d >= 20) } }
        for (dark in listOf(false, true)) for (k in 1..6) for (e in listOf(false, true)) { val t = com.lifetracker.app.ui.toneOf(k, dark, e); val c = com.lifetracker.app.ui.contrast(t.text, t.soft); assertTrue("$k $dark $e $c", c >= 4.0f) } }
    @Test fun theGuideNamesOnlyLessonsThatExist() { val s = java.io.File("src/main/java/com/lifetracker/app/ui/MoreUi.kt").readText(); com.lifetracker.app.ui.CHAPTERS.flatMap { it.second }.let { l -> assertEquals(l.size, l.toSet().size); l.forEach { assertTrue(it, "Lesson(\"$it\"" in s) } } }
    /** Every page somebody can be sent to exists. An unknown name would open the settings instead. */
    @Test fun everyLinkHasAPage() { val ui = java.io.File("src/main/java/com/lifetracker/app").walk().filter { it.extension == "kt" }.map { it.readText() }.toList(); val all = ui.joinToString("\n"); val r = all.substringAfter("fun SubPage(name").substringBefore("else SettingsScreen()"); assertTrue(r.length > 1000)
        val words = Regex("\"([^\"]+)\"").findAll(r).map { it.groupValues[1] }.toSet() + "Settings"; val links = Regex("Page\\.Sub\\(\"([^\"$]+)\"\\)|[^\\w.]page\\(\"([^\"$]+)\"\\)|\\bpage = \"([^\"$]+)\"").findAll(all).map { m -> m.groupValues.drop(1).first { it.isNotEmpty() } }.toSet(); assertTrue(links.size > 30)
        assertEquals(emptyList<String>(), links.filter { l -> l !in words && words.none { it.endsWith(":") && l.startsWith(it) } }) }

    /** The user decided: one experiment in Core, all others only in Ace. One that was stopped early is not used up. */
    @Test fun coreHasOneExperiment() { val a = com.lifetracker.app.engine.AppData(start = 20900)
        fun t(id: String, end: Int?) = com.lifetracker.app.engine.Trial(id, "x", "MOOD", 20901, 1, 7).copy(ended = end)
        fun free(vararg l: com.lifetracker.app.engine.Trial) = com.lifetracker.app.ui.freeTrial(a.copy(trials = l.toList()))
        assertTrue(free()); assertFalse(free(t("a", null))); assertTrue(free(t("a", 20903))); assertFalse(free(t("a", 20903), t("b", null))); assertTrue(com.lifetracker.app.ui.ACE_ONLY.containsAll(listOf("Experiment Lab", "Try something"))) }
}

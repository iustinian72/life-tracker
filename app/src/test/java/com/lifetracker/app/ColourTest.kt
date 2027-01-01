package com.lifetracker.app

import androidx.compose.ui.graphics.Color
import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Every colour stands in one place, and the seven areas stay apart for every eye. */
class ColourTest {
    private val src = File("src/main/java/com/lifetracker/app").walk().filter { it.extension == "kt" }.associate { it.name to it.readText() }
    /** The places for colours. */ private val home = setOf("Colours.kt", "Schemes.kt", "Theme.kt")
    /** Pictures and lists of numbers that were there before, such as the dog, the ships and the names of flags. These counts may only go down. */
    private val old = mapOf("Bench.kt" to 1, "BudgetUi.kt" to 14, "Conquest.kt" to 20, "Cues.kt" to 7, "Feats.kt" to 5, "Focus.kt" to 8, "LabScience.kt" to 6, "Levels.kt" to 48, "LooksUi.kt" to 60, "Missions.kt" to 28, "Model.kt" to 21, "MoneyUi.kt" to 7, "Parade.kt" to 24, "Pets.kt" to 14, "Profile.kt" to 24, "ProfileUi.kt" to 3, "Reminder.kt" to 3, "Rocket.kt" to 4, "Ship.kt" to 4, "Widgets.kt" to 13, "Worlds.kt" to 12)

    @Test fun noNewColourIsTypedInAnywhere() { val rx = Regex("0x[0-9A-Fa-f]{8}"); val bad = src.filterKeys { it !in home }.mapNotNull { (f, s) -> val n = rx.findAll(s).count(); if (n > (old[f] ?: 0)) "$f has $n colours, ${old[f] ?: 0} are allowed. Put new ones into Colours.kt" else null }; assertTrue(bad.joinToString("\n"), bad.isEmpty())
        val direct = src.filterKeys { it !in home }.filterValues { Regex("""\bColor\((0x|red|\d)""").containsMatchIn(it) }.keys; assertTrue("$direct", direct.isEmpty()) }

    /** The values both apps agreed on in LOOK.md. Who changes one here has to change it there and in Studio. */
    @Test fun nightIsTheLookOfBothApps() { fun c(x: Long) = Color(x)
        val p = schemeOf("", 20900).dark; assertEquals(c(0xFF07090D), p.map); assertEquals(c(0xFF0D121C), p.card); assertEquals(c(0xFF182237), p.sunk); assertEquals(c(0xFF2A3550), p.line); assertEquals(c(0xFFF3F5FA), p.ink); assertEquals(c(0xFF8E98AC), p.dim); assertEquals(c(0xFFFF6A3D), p.btn); assertEquals(c(0xFF1B0A03), p.on)
        assertEquals(listOf(0xFF8D53FB, 0xFF6BC273, 0xFF35A7FE, 0xFFF43F4E, 0xFFD0D7E8, 0xFFF859C2, 0xFFFFD22D), Cat.entries.map { it.lit }) }

    /** Nobody who uses an older theme sees another colour than before. */
    @Test fun olderThemesKeepTheirColours() { assertEquals(listOf(0xFF8B4DF0, 0xFF12883D, 0xFF276DF9, 0xFFCC1F42, 0xFFD46E00, 0xFFE6399F, 0xFF007781), Cat.entries.map { it.color }); SCHEMES.filter { it.name != NIGHT_LOOK && onlyMode(it.name) == null }.also { assertEquals(40, it.size) }.forEach { s -> assertNull(s.name, s.lines); assertEquals(s.name, Color.White, s.dark.on); assertEquals(s.name, Color.White, s.light.on); for (c in s.cats + s.night + s.dark.btn + s.light.btn) assertEquals(s.name, Color.White, onto(c)) }; assertEquals(Color(0xFF10181B), SCHEMES[0].dark.map) }

    @Test fun nightCanBeRead() { val s = schemeOf("", 20900); val p = s.dark; assertEquals(Hue.onBtn, onto(p.btn)); assertTrue(contrast(p.btn, p.on) >= 4.5f); assertEquals("the same seven as in Studio", Cat.entries.map { Color(it.lit) }, s.night); for (c in s.night) { assertEquals(Hue.onArea, onto(c)); assertTrue("words on $c ${contrast(c, onto(c))}", contrast(c, onto(c)) >= 4.3f) }; for (c in s.lines!!) { assertTrue("line $c", contrast(c, p.card) >= 3f); assertTrue("word $c", contrast(clear(c, p), p.card) >= 4.5f) }; for (c in listOf(Hue.good, Hue.miss)) for (g in listOf(p.map, p.card, p.sunk)) assertTrue(contrast(c, g) >= 4.5f); for (c in listOf(Hue.goodDay, Hue.missDay)) SCHEMES.filter { !it.light.dark }.forEach { assertTrue("${it.name} ${contrast(c, it.light.card)}", contrast(c, it.light.card) >= 4.5f) } }

    private fun lin(c: Float) = if (c <= .04045f) c / 12.92 else Math.pow((c + .055) / 1.055, 2.4)
    private fun lab(c: Color, m: DoubleArray): DoubleArray { val r = doubleArrayOf(lin(c.red), lin(c.green), lin(c.blue)); val q = (0..2).map { i -> (0..2).sumOf { m[i * 3 + it] * r[it] }.coerceIn(0.0, 1.0) }; fun f(x: Double) = if (x > .008856) Math.cbrt(x) else 7.787 * x + 16 / 116.0
        val x = f((.4124 * q[0] + .3576 * q[1] + .1805 * q[2]) / .9505); val y = f(.2126 * q[0] + .7152 * q[1] + .0722 * q[2]); val z = f((.0193 * q[0] + .1192 * q[1] + .9505 * q[2]) / 1.089); return doubleArrayOf(116 * y - 16, 500 * (x - y), 200 * (y - z)) }
    /** Sleep and Work used to look the same to people who mix up red and green. */
    @Test fun theSevenStayApart() { val eyes = mapOf("usual" to doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0), "deutan" to doubleArrayOf(.367322, .860646, -.227968, .280085, .672501, .047413, -.011820, .042940, .968881), "protan" to doubleArrayOf(.152286, 1.052583, -.204868, .114503, .786281, .099216, -.003882, -.048116, 1.051998))
        eyes.forEach { (n, m) -> val l = Cat.entries.map { lab(Color(it.lit), m) }; for (i in l.indices) for (j in 0 until i) { val d = Math.sqrt((0..2).sumOf { (l[i][it] - l[j][it]).let { x -> x * x } }); assertTrue("$n ${Cat.entries[i]} and ${Cat.entries[j]}: $d", d >= 15) } } }

    /** Good is never only a colour, and missing says so. */
    @Test fun goodAndMissingHaveASign() { val use = src.filterKeys { it !in home && it != "Blocks.kt" }; for ((f, s) in use) { assertFalse("$f uses the colour for missing by itself", "Hue.miss" in s); assertFalse("$f takes the colour for good past the sign", "Hue.good" in s) }; val b = src.getValue("Blocks.kt"); assertTrue("\"Add\"" in b && "Icons.Rounded.Check" in b) }

    /** Both fonts are there with their licences, and every Romanian letter is in them. */
    @Test fun fontsHaveRomanianLettersAndLicences() { val l = File("src/main/assets/licences.txt").readText(); assertTrue("Bricolage Grotesque" in l && "DM Sans" in l && "SIL OPEN FONT LICENSE" in l.uppercase())
        for (n in listOf("bricolage", "dmsans")) { val b = java.nio.ByteBuffer.wrap(File("src/main/res/font/$n.ttf").readBytes()); val t = (0 until b.getShort(4)).associate { i -> val o = 12 + i * 16; String(ByteArray(4) { b.get(o + it) }) to b.getInt(o + 8) }; val cmap = t.getValue("cmap"); val at = (0 until b.getShort(cmap + 2)).map { cmap + b.getInt(cmap + 4 + it * 8 + 4) }.first { b.getShort(it).toInt() == 12 }; val runs = (0 until b.getInt(at + 12)).map { b.getInt(at + 16 + it * 12)..b.getInt(at + 20 + it * 12) }
            for (ch in "ăâîșțĂÂÎȘȚ„”–…+0123456789,.€$") assertTrue("$n has no $ch", runs.any { ch.code in it }); assertTrue("$n has its weights", "fvar" in t && "gvar" in t) } }
}

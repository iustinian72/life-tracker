package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

enum class Fx { NONE, SNOW, LIGHTS, SUN, PETALS, EGGS, LEAVES, FIREWORKS, HEARTS, TASSELS, BATS, RAIN, FIREFLIES }
/** A whole look: paper, buttons and seven category colours, each in a light and a dark version. */
class Scheme(val name: String, val special: Boolean, val fx: Fx, val cats: List<Color>, val light: Pal, val dark: Pal, /** Serious: dark by itself, sharp, and without play. */ val stern: Boolean = false)

fun contrast(a: Color, b: Color): Float { val x = a.luminance() + .05f; val y = b.luminance() + .05f; return max(x, y) / min(x, y) }
/** Darkens a colour until white text on it is easy to read. */
private fun underWhite(h: Float, s: Float, l: Float, need: Float = 3.7f): Color { var k = l; var c = Color.hsl(h, s, k); while (contrast(c, Color.White) < need && k > .1f) { k -= .01f; c = Color.hsl(h, s, k) }; return c }
private fun hue(x: Float) = ((x % 360) + 360) % 360
private fun pals(h: Float, s: Float, btn: Color): Pair<Pal, Pal> { var gl = .42f; while (contrast(Color.hsl(h, min(1f, s + .15f), gl), Color.White) < 4.6f && gl > .1f) gl -= .01f; val go = Color.hsl(h, min(1f, s + .15f), gl)
    return Pal(false, Color.hsl(h, s * .55f, .915f), Color.hsl(h, s * .6f, .99f), Color.hsl(h, s * .5f, .95f), Color.hsl(h, s * .5f, .11f), Color.hsl(h, s * .22f, .36f), Color.hsl(h, s * .35f, .84f), go, btn) to Pal(true, Color.hsl(h, s * .42f, .075f), Color.hsl(h, s * .34f, .135f), Color.hsl(h, s * .3f, .2f), Color.hsl(h, s * .25f, .95f), Color.hsl(h, s * .22f, .7f), Color.hsl(h, s * .26f, .29f), Color.hsl(h, min(1f, s + .1f), .73f), btn) }
/** One hue everywhere. The seven categories become shades of it, light next to dark so they stay apart. */
private fun one(name: String, h: Float, s: Float = .72f): Scheme { val (l, d) = pals(h, s, underWhite(h, s, .44f, 4.3f)); val k = listOf(.40f to 0f, .27f to 14f, .47f to -12f, .33f to -20f, .22f to 4f, .50f to 18f, .30f to -6f); return Scheme(name, false, Fx.NONE, k.map { (li, dh) -> underWhite(hue(h + dh), s, li) }, l, d) }
/** A mixed theme without a season. */
private fun mix2(name: String, h: Float, s: Float, btn: Long, vararg c: Long): Scheme { val (l, d) = pals(h, s, Color(btn)); return Scheme(name, false, Fx.NONE, c.map { Color(it) }, l, d) }
private fun mix(name: String, fx: Fx, h: Float, s: Float, btn: Long, vararg c: Long): Scheme { val (l, d) = pals(h, s, Color(btn)); return Scheme(name, true, fx, c.map { Color(it) }, l, d) }

/** Order of colours: health, nutrition, productivity, mood, screen, habits, finances. */
val SCHEMES: List<Scheme> by lazy { listOf(Scheme("Classic", false, Fx.NONE, Cat.entries.map { Color(it.color) }, LightPal, DarkPal),
    Scheme(LOCK_LOOK, false, Fx.NONE, listOf(0xFF4F5A93, 0xFF2F6E57, 0xFF2D5FB0, 0xFF86465D, 0xFF7A5C2F, 0xFF6C5187, 0xFF2D6878).map { Color(it) }, Pal(false, Color(0xFFF1F2F4), Color(0xFFFFFFFF), Color(0xFFE8EAED), Color(0xFF0B0D10), Color(0xFF555C65), Color(0xFFD3D7DC), Color(0xFF1F4FE0), Color(0xFF2458FF)), Pal(true, Color(0xFF060708), Color(0xFF0E1013), Color(0xFF191C21), Color(0xFFF4F6F8), Color(0xFF979EA7), Color(0xFF272C33), Color(0xFF8AA4FF), Color(0xFF2458FF)), true), one("Red", 356f), one("Orange", 22f, .82f), one("Yellow", 43f, .9f), one("Green", 148f, .62f), one("Blue", 218f, .8f), one("Purple", 268f, .66f), one("Pink", 328f, .7f),
    mix2("Ocean", 196f, .62f, 0xFF0A6E8F, 0xFF3D5BB8, 0xFF0B7F6B, 0xFF0A6E8F, 0xFFC04A6E, 0xFFA8690B, 0xFF7A56B8, 0xFF1F6F8B), mix2("Forest", 128f, .38f, 0xFF2E6B3E, 0xFF5A5FA8, 0xFF2E6B3E, 0xFF2F6F9A, 0xFFB0485C, 0xFF94650F, 0xFF8A4F8E, 0xFF1F7264), mix2("Sunset", 14f, .68f, 0xFFC4432B, 0xFF7E4BB0, 0xFF3F7D3C, 0xFF2D6CB5, 0xFFC4432B, 0xFFB5610A, 0xFFC23A7A, 0xFF246F78), mix2("Lavender", 258f, .42f, 0xFF6C55B5, 0xFF6C55B5, 0xFF3F7F5C, 0xFF3C74BE, 0xFFB94D86, 0xFF9C6A12, 0xFF9A4FB0, 0xFF2D7682),
    mix2("Coffee", 28f, .34f, 0xFF7B4B2A, 0xFF6A5A9A, 0xFF52762B, 0xFF3D6B8F, 0xFFA6454A, 0xFF9A5B14, 0xFF8C4A72, 0xFF3B6F66), mix2("Mint", 166f, .5f, 0xFF0B7A63, 0xFF4E63B5, 0xFF0B7A63, 0xFF1F73A8, 0xFFC2486B, 0xFFA0690A, 0xFF8552A8, 0xFF1A6C80), mix2("Midnight", 232f, .58f, 0xFF3B4BC0, 0xFF6A4FC4, 0xFF1D7C6A, 0xFF2A69C9, 0xFFB93D78, 0xFFA2660E, 0xFF9340B0, 0xFF2A6582), mix2("Slate", 215f, .08f, 0xFF4A5665, 0xFF6B5B9A, 0xFF3F7A52, 0xFF3F6D9E, 0xFFA84A5E, 0xFF8F6720, 0xFF87558F, 0xFF3C7078),
    // Tsar and Jenica have one each
    mix2("Borzoi", 40f, .05f, 0xFF3A3B40, 0xFF5F6C8C, 0xFF5C7A5A, 0xFF4C6C8E, 0xFFA05563, 0xFF8C6A35, 0xFF7C6488, 0xFF3A3B40), mix2("Cinnamon", 24f, .6f, 0xFFB85A14, 0xFF7A5AA6, 0xFF55792C, 0xFF35709A, 0xFFB8405A, 0xFFB85A14, 0xFF9A4A7A, 0xFF2F7268), mix2("Berry", 322f, .46f, 0xFFA82C74, 0xFF6C4FB0, 0xFF3F7D58, 0xFF3B6FBE, 0xFFA82C74, 0xFFA5650F, 0xFFC03A5C, 0xFF2A6F80), mix2("Lagoon", 182f, .56f, 0xFF087A80, 0xFF4A62BE, 0xFF1E7F55, 0xFF1A74B0, 0xFFC4476E, 0xFFA66A0C, 0xFF8453AE, 0xFF087A80),
    mix2("Desert", 38f, .44f, 0xFF96601A, 0xFF75609C, 0xFF637524, 0xFF3F7090, 0xFFB0483E, 0xFF96601A, 0xFF9C4C6C, 0xFF3A7164), mix2("Plum", 290f, .36f, 0xFF7A3F8C, 0xFF7A3F8C, 0xFF477A4C, 0xFF3F6CB4, 0xFFB03E6E, 0xFF9A6618, 0xFF5E58B4, 0xFF2C6E78), mix2("Moss", 88f, .32f, 0xFF567024, 0xFF66609E, 0xFF567024, 0xFF3A6E92, 0xFFA84A56, 0xFF8E6816, 0xFF85528C, 0xFF2F7058),
    mix("Christmas", Fx.LIGHTS, 12f, .5f, 0xFFB3202C, 0xFFB3202C, 0xFF17703A, 0xFF2B5C93, 0xFF8E2A5E, 0xFFA86A00, 0xFFD0393B, 0xFF0F5C52), mix("Winter", Fx.SNOW, 208f, .55f, 0xFF2A6FB0, 0xFF5B62C4, 0xFF1F7F86, 0xFF2A6FB0, 0xFF8A4F9E, 0xFF4C6A80, 0xFF3D8BC4, 0xFF1C4E80),
    mix("Spring", Fx.PETALS, 335f, .5f, 0xFFC93F7B, 0xFF9A58C9, 0xFF3F8A3A, 0xFF3B7FD1, 0xFFC93F7B, 0xFFB86B12, 0xFFD9568F, 0xFF2C8577), mix("Easter", Fx.EGGS, 268f, .5f, 0xFF7B57C2, 0xFF7B57C2, 0xFF4B8B3B, 0xFF3E84C6, 0xFFC94F7C, 0xFFB07400, 0xFFB4569F, 0xFF23877F),
    mix("Summer", Fx.SUN, 42f, .75f, 0xFFC95A0B, 0xFF0085A8, 0xFF2E8B45, 0xFF1D74D8, 0xFFE0384F, 0xFFC95A0B, 0xFFD43D86, 0xFF00857A), mix("Fall", Fx.LEAVES, 26f, .5f, 0xFFA8481A, 0xFF7C4A8A, 0xFF5E7A1F, 0xFF3F6B8C, 0xFFA32E2E, 0xFFB5651D, 0xFF9C3F5E, 0xFF3F6F5C),
    mix("New Year", Fx.FIREWORKS, 246f, .5f, 0xFF4B3FB5, 0xFF4B3FB5, 0xFF1F7F74, 0xFF2467C4, 0xFFC22F6B, 0xFFA66A00, 0xFF9A3FB8, 0xFF3D5A80), mix("Valentine", Fx.HEARTS, 346f, .6f, 0xFFC92A54, 0xFFA83279, 0xFF3F7F54, 0xFF5C6BC0, 0xFFC92A54, 0xFFB5562B, 0xFFE0457B, 0xFF7A3E57),
    mix("Martisor", Fx.TASSELS, 2f, .35f, 0xFFC1272D, 0xFFC1272D, 0xFF4A7D3A, 0xFF3C6E9F, 0xFFD6466A, 0xFF9C6B1E, 0xFF8E3B4A, 0xFF2F7A72), mix("Midsummer", Fx.FIREFLIES, 158f, .5f, 0xFF1B7A5A, 0xFF1B7A5A, 0xFF4F7F1C, 0xFF2D6FA3, 0xFFC04A63, 0xFFA3700A, 0xFF7E57B0, 0xFF17697A),
    mix("Halloween", Fx.BATS, 24f, .7f, 0xFFB84A00, 0xFF6A3FA0, 0xFF4E7A1E, 0xFF3A5FA8, 0xFFA8283A, 0xFFC25A00, 0xFF8C2F8F, 0xFF3C6B62), mix("November", Fx.RAIN, 212f, .22f, 0xFF3F6285, 0xFF5A5F8F, 0xFF4C7560, 0xFF3F6285, 0xFF96506A, 0xFF85683F, 0xFF76589A, 0xFF35707A)) }
/** A black, sharp look for people who want no play at all. */ const val LOCK_LOOK = "Lock in"
/** Lite: the season, but quiet. One colour for everything, nothing falls from the sky. */
fun hushed(s: Scheme) = Scheme(s.name, true, Fx.NONE, Cat.entries.map { s.light.btn }, s.light, s.dark)
/** True while one colour stands for everything, in Lite and Pico. */ val MONO get() = CATS.value.let { it[0] == it[1] && it[2] == it[6] }
/** Pico: ink on paper. */
val PAPER by lazy { val ink = Color(0xFF2A2D31); Scheme("Paper", true, Fx.NONE, Cat.entries.map { ink }, Pal(false, Color(0xFFFFFFFF), Color(0xFFF4F4F5), Color(0xFFEDEDEF), Color(0xFF111214), Color(0xFF5B5E63), Color(0xFFDADBDD), Color(0xFF111214), ink), Pal(true, Color(0xFF000000), Color(0xFF17181A), Color(0xFF222326), Color(0xFFF2F2F3), Color(0xFFA3A6AB), Color(0xFF2E3034), Color(0xFFF2F2F3), Color(0xFF4A4D52))) }
/** The theme behind a setting. "Seasons" follows the calendar, and so does everybody who never chose one. */
const val PLAIN_LOOK = "Classic"
fun schemeOf(s: String, today: Int) = (if (s == "Seasons" || s.isEmpty()) seasonOf(today) else s).let { n -> SCHEMES.firstOrNull { it.name == n } ?: SCHEMES[0] }

/** Category colours in use. Every screen reads them through Cat.c. */
internal val CATS = mutableStateOf(Cat.entries.map { Color(it.color) })
val LocalFx = staticCompositionLocalOf { Fx.NONE }

// ---------- the seasons, drawn behind Home ----------
private fun rnd(i: Int, k: Double) = (sin(i * k) * 43758.5453).let { it - floor(it) }.toFloat()
@Composable fun Modifier.season(fx: Fx, /** Something already covers the clock, so hang higher and stay clear of the greeting. */ high: Boolean = false): Modifier { if (fx == Fx.NONE) return this; val t = loop(26000, .35f, gap = 30); val c = SCHEMES.firstOrNull { it.fx == fx }?.cats ?: CATS.value; val dark = pal.dark; val paper = pal.map
    return drawBehind { val k = t.value; val W = size.width; val H = size.height; val u = 1.dp.toPx(); fun fade(y: Float) = (1.15f - y / H).coerceIn(0f, 1f)
        fun fall(n: Int, draw: DrawScope.(Int, Offset, Float, Float) -> Unit) { for (i in 0 until n) { val v = (rnd(i, 311.7) + k * (1 + i % 2)) % 1f; val o = Offset(W * rnd(i, 127.1) + sin(v * 6.28f * (1 + i % 2) + i) * 22 * u, H * (v * 1.12f - .06f)); draw(i, o, v, fade(o.y)) } }
        when (fx) {
            Fx.SNOW -> fall(44) { i, o, _, f -> drawCircle((if (dark) Color.White else c[i % 7]).copy(alpha = (if (dark) .55f else .28f) * f), (1.4f + 2.6f * rnd(i, 74.7)) * u, o) }
            Fx.LIGHTS -> { fall(26) { i, o, _, f -> drawCircle((if (dark) Color.White else c[2]).copy(alpha = .3f * f), (1.2f + 2f * rnd(i, 74.7)) * u, o) }
                val p = Path(); val n = 11; fun at(x: Float) = (if (high) -4 else 20) * u + abs(sin(x * PI.toFloat() * 3)) * 9 * u
                p.moveTo(0f, at(0f)); for (q in 1..60) p.lineTo(W * q / 60, at(q / 60f)); drawPath(p, c[1].copy(alpha = .7f), style = Stroke(2 * u)); for (q in 0..n) { val x = (q + .5f) / (n + 1); val on = .45f + .55f * abs(sin(k * 6.28f * 13 + q * 1.7f)); val o = Offset(W * x, at(x) + 7 * u); val col = listOf(c[5], c[1], c[4], c[2])[q % 4]; drawCircle(col.copy(alpha = .22f * on), 12 * u, o); drawOval(col.copy(alpha = on), Offset(o.x - 4 * u, o.y - 6 * u), Size(8 * u, 12 * u)) } }
            Fx.SUN -> { val o = Offset(W * .97f, 30 * u); rotate(k * 360, o) { for (q in 0 until 14) { val p = Path(); val a = q * 6.2832f / 14; val r = H * .75f; p.moveTo(o.x, o.y); p.lineTo(o.x + cos(a) * r, o.y + sin(a) * r); p.lineTo(o.x + cos(a + .2f) * r, o.y + sin(a + .2f) * r); p.close(); drawPath(p, Color(0xFFFFB300).copy(alpha = if (dark) .07f else .13f)) } }; drawCircle(Color(0xFFFFC93C).copy(alpha = .35f), 62 * u, o); drawCircle(Color(0xFFFFC93C).copy(alpha = .8f), 42 * u, o) }
            Fx.PETALS -> fall(24) { i, o, v, f -> rotate(v * 540 + i * 40, o) { val s = (5 + 5 * rnd(i, 74.7)) * u; drawOval((if (i % 3 == 0) c[5] else Color(0xFFF7A8C9)).copy(alpha = .6f * f), Offset(o.x - s, o.y - s * .5f), Size(2 * s, s)) } }
            Fx.LEAVES -> fall(20) { i, o, v, f -> rotate(sin(v * 12 + i) * 60 + i * 50, o) { val s = (8 + 6 * rnd(i, 74.7)) * u; val p = Path().apply { moveTo(o.x - s, o.y); quadraticTo(o.x, o.y - s * .9f, o.x + s, o.y); quadraticTo(o.x, o.y + s * .9f, o.x - s, o.y); close() }; val col = listOf(Color(0xFFD9822B), Color(0xFFB5432A), Color(0xFFE0A92E), Color(0xFF8A6A2F))[i % 4]; drawPath(p, col.copy(alpha = .6f * f)); drawLine(paper.copy(alpha = .7f * f), Offset(o.x - s, o.y), Offset(o.x + s * .7f, o.y), 1.2f * u) } }
            Fx.EGGS -> fall(15) { i, o, v, f -> rotate(sin(v * 9 + i) * 24, o) { val s = (7 + 5 * rnd(i, 74.7)) * u; val r = Rect(o.x - s, o.y - s * 1.3f, o.x + s, o.y + s * 1.3f); val p = Path().apply { addOval(r) }; val a = c[i % 7]; clipPath(p) { drawRect(androidx.compose.ui.graphics.lerp(a, Color.White, .45f).copy(alpha = .42f * f), r.topLeft, r.size); for (q in 0..2) drawRect((if (q == 1) Color.White else a).copy(alpha = .45f * f), Offset(r.left, r.top + r.height * (.25f + .2f * q)), Size(r.width, r.height * .08f)) } } }
            Fx.FIREWORKS -> for (i in 0 until 6) { val v = (k * (5 + i % 2) + i / 6f) % 1f; val at = floor(k * (5 + i % 2) + i / 6f).toInt() % (5 + i % 2); val o = Offset(W * (.1f + .8f * rnd(i * 7 + at, 127.1)), H * (.06f + .36f * rnd(i * 7 + at, 311.7))); val col = listOf(Color(0xFFFFC93C), c[3], c[1], c[5], c[2], Color(0xFFFF8A5C))[i]; val r = (20 + 60 * rnd(i, 74.7)) * u * (1 - (1 - v) * (1 - v)); for (q in 0 until 16) { val a = q * 6.2832f / 16; val p = Offset(o.x + cos(a) * r, o.y + sin(a) * r + 22 * u * v * v); drawLine(col.copy(alpha = .75f * (1 - v)), Offset(o.x + cos(a) * r * .72f, o.y + sin(a) * r * .72f + 22 * u * v * v), p, 2 * u, StrokeCap.Round) } }
            Fx.HEARTS -> for (i in 0 until 18) { val v = (rnd(i, 311.7) + k * (1 + i % 2)) % 1f; val o = Offset(W * rnd(i, 127.1) + sin(v * 6.28f * (1 + i % 2) + i) * 18 * u, H * (1.02f - v)); val s = (6 + 7 * rnd(i, 74.7)) * u; val p = Path().apply { moveTo(o.x, o.y + s); cubicTo(o.x - s * 1.7f, o.y - s * .1f, o.x - s * .8f, o.y - s * 1.3f, o.x, o.y - s * .35f); cubicTo(o.x + s * .8f, o.y - s * 1.3f, o.x + s * 1.7f, o.y - s * .1f, o.x, o.y + s); close() }; drawPath(p, (if (i % 3 == 0) c[5] else c[3]).copy(alpha = .5f * fade(o.y) * (1 - v * .4f))) }
            Fx.TASSELS -> for (i in 0 until 7) { val x = W * (i + .5f) / 7; val top = -4 * u; val len = (14 + 20 * rnd(i, 74.7)) * u; val soft = .55f; val sw = sin(k * 6.2832f * (3 + i % 3) + i) * .16f; rotate(sw * 57.3f, Offset(x, top)) { for (q in 0..1) { val y0 = top + len * (if (q == 0) 1f else .82f); val dx = (if (q == 0) -5f else 5f) * u; val col = if (q == 0) Color(0xFFC1272D) else Color.White; val seg = 9; for (n in 0 until seg) drawLine((if ((n + q) % 2 == 0) Color(0xFFC1272D) else Color.White).copy(alpha = soft), Offset(x + dx * n / seg, top + (y0 - top) * n / seg), Offset(x + dx * (n + 1) / seg, top + (y0 - top) * (n + 1) / seg), 1.8f * u); drawCircle(col.copy(alpha = soft + .15f), 4.6f * u, Offset(x + dx, y0)); if (q == 1) drawCircle(Color(0xFFC1272D).copy(alpha = .5f), 4.6f * u, Offset(x + dx, y0), style = Stroke(u)); for (n in -2..2) drawLine((if (q == 1 && !dark) Color(0xFFD9A6A8) else col).copy(alpha = soft), Offset(x + dx + n * u, y0 + 4 * u), Offset(x + dx + n * 2f * u, y0 + 11 * u), 1.5f * u, StrokeCap.Round) } } }
            Fx.BATS -> { val m = Offset(W * .84f, 58 * u); drawCircle(Color(0xFFFFB347).copy(alpha = if (dark) .3f else .45f), 34 * u, m); drawCircle(Color(0xFFFFB347).copy(alpha = .14f), 50 * u, m); for (i in 0 until 9) { val v = (rnd(i, 311.7) + k * (1 + i % 2)) % 1f; val s = (9 + 9 * rnd(i, 74.7)) * u; val o = Offset(W * (v * 1.3f - .15f), H * (.04f + .5f * rnd(i, 127.1)) + sin(v * 12.566f + i) * 16 * u); val f = sin(k * 6.2832f * 40 + i * 2) * .5f; val p = Path().apply { moveTo(o.x, o.y + s * .35f); quadraticTo(o.x - s * .5f, o.y - s * .1f, o.x - s * 1.4f, o.y + s * (.25f - f)); quadraticTo(o.x - s * 1.1f, o.y - s * (.5f + f), o.x - s * .25f, o.y - s * .25f); lineTo(o.x - s * .14f, o.y - s * .52f); lineTo(o.x, o.y - s * .3f); lineTo(o.x + s * .14f, o.y - s * .52f); lineTo(o.x + s * .25f, o.y - s * .25f); quadraticTo(o.x + s * 1.1f, o.y - s * (.5f + f), o.x + s * 1.4f, o.y + s * (.25f - f)); quadraticTo(o.x + s * .5f, o.y - s * .1f, o.x, o.y + s * .35f); close() }; drawPath(p, (if (dark) Color(0xFFCDB4E8) else Color(0xFF3A2352)).copy(alpha = .55f * fade(o.y))) } }
            Fx.RAIN -> for (i in 0 until 46) { val v = (rnd(i, 311.7) + k * (14 + i % 5)) % 1f; val y = H * (v * 1.1f - .05f); val x = W * (rnd(i, 127.1) * 1.15f) - v * 26 * u; val n = (10 + 12 * rnd(i, 74.7)) * u; drawLine((if (dark) Color(0xFFAFC6DD) else c[2]).copy(alpha = .3f * fade(y)), Offset(x, y), Offset(x - n * .16f, y + n), 1.6f * u, StrokeCap.Round) }
            Fx.FIREFLIES -> for (i in 0 until 22) { val a = k * 6.2832f; val o = Offset(W * rnd(i, 127.1) + sin(a * (1 + i % 3) + i) * 30 * u, H * (.03f + .75f * rnd(i, 311.7)) + cos(a * (1 + i % 2) + i * 2) * 20 * u); val on = abs(sin(a * (6 + i % 4) + i)) * fade(o.y); val col = if (dark) Color(0xFFE8F58A) else Color(0xFFE0A800); drawCircle(col.copy(alpha = .16f * on), 11 * u, o); drawCircle(col.copy(alpha = .9f * on), 2.4f * u, o) }
            Fx.NONE -> {} } } }

/** Every theme as a small picture of itself. */
@Composable fun SchemePicker(st: com.lifetracker.app.data.Store) { val today = st.today; val cur = st.pref("scheme").ifEmpty { "Seasons" }; val dark = pal.dark; val h = LocalHapticFeedback.current; val auto = cur == "Seasons"; val now = schemeOf(cur, today).name
    @Composable fun tile(s: Scheme, m: Modifier) { val on = now == s.name; val p = if (dark) s.dark else s.light; val z by animateFloatAsState(if (on) 1f else .94f, spring(.5f, 400f), label = "")
        Column(m.graphicsLayer { scaleX = z; scaleY = z }.tap(R20, give = .9f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); st.setPref("scheme", s.name) }.semantics { selected = on; role = Role.RadioButton; spoken = s.name }.border(3.dp, if (on) pal.go else pal.line, R20).padding(3.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(17.dp)).background(p.map).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(p.btn).padding(5.dp), Arrangement.End) { Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White)) }; Spacer(Modifier.height(5.dp)); listOf(0, 2, 3).forEach { Box(Modifier.padding(vertical = 1.5.dp).fillMaxWidth().height(9.dp).clip(CircleShape).background(s.cats[it])) }; Txt(s.name, T.tiny, p.ink, Modifier.padding(top = 5.dp), 1) } }
    @Composable fun grid(l: List<Scheme>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { l.chunked(4).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { tile(it, Modifier.weight(1f)) }; repeat(4 - r.size) { Spacer(Modifier.weight(1f)) } } } }
    Toggle("Follow the seasons", auto, sub = if (auto) "Now: ${tr(now)}" else "Changes by itself through the year, holidays included", icon = Icons.Rounded.Autorenew) { st.setPref("scheme", if (it) "Seasons" else now) }; Spacer(Modifier.height(10.dp))
    grid(SCHEMES.filter { !it.special }); Spacer(Modifier.height(16.dp)); Txt("Special", T.h3, pal.dim); Spacer(Modifier.height(8.dp)); grid(SCHEMES.filter { it.special }); Spacer(Modifier.height(8.dp))
    if (now != "Classic") Toggle("Keep the usual category colours", st.pref("catcol") == "own", sub = "The theme then only changes the background and buttons", icon = Icons.Rounded.Palette) { st.setPref("catcol", if (it) "own" else "") }
    if (schemeOf(cur, today).fx != Fx.NONE) Toggle("Snow, leaves and lights", st.pref("fx") != "0", sub = "Behind the top of Home", icon = Icons.Rounded.AutoAwesome) { st.setPref("fx", if (it) "" else "0") } }

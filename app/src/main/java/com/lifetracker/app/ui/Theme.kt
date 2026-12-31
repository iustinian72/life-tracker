package com.lifetracker.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lifetracker.app.engine.Cat

/** Map paper, ink and card, the way a transit map is printed. go: accent for text and thin marks. btn: accent for filled surfaces, always under white text. */
class Pal(val dark: Boolean, val map: Color, val card: Color, val sunk: Color, val ink: Color, val dim: Color, val line: Color, val go: Color, val btn: Color)
val LightPal = Pal(false, Color(0xFFE8EFEB), Color(0xFFFFFFFF), Color(0xFFF0F4F2), Color(0xFF14231F), Color(0xFF54645F), Color(0xFFD9E1DD), Color(0xFF0B7F47), Color(0xFF0B8A4D))
val DarkPal = Pal(true, Color(0xFF10181B), Color(0xFF1B2529), Color(0xFF27343A), Color(0xFFF0F5F4), Color(0xFFA3B4B4), Color(0xFF38474D), Color(0xFF4FD690), Color(0xFF0B8A4D))
val LocalPal = staticCompositionLocalOf { LightPal }
val pal: Pal @Composable get() = LocalPal.current

/** One rule for text: coloured surfaces carry white, pale surfaces carry ink or a deep version of their own colour. */
val Cat.c get() = CATS.value[ordinal]
val Cat.on get() = Color.White
/** Category colour that stays readable as text or thin marks. */
val Cat.mark @Composable get() = words(c, pal)
/** A colour for words and thin lines on a card: closer to the ink until it reads well, 4.5 to 1 as the accessibility rules ask. */
fun words(c: Color, p: Pal): Color { val a = if (p.dark) lerp(c, Color.White, .32f) else c; if (contrast(a, p.card) >= 4.5f) return a; for (i in 1..20) lerp(a, p.ink, i / 20f).let { if (contrast(it, p.card) >= 4.5f) return it }; return p.ink }
val Cat.soft @Composable get() = lerp(pal.card, c, if (pal.dark) .3f else .12f)
val GREY = Color(0xFF9AA8A6)

/** Progress scale from the design document: red, orange, yellow, light green, green at goal, blue beyond it. fill: bars and dots. soft with text: badges. */
class Tone(val fill: Color, val soft: Color, val text: Color)
private val USUAL = listOf(GREY, Color(0xFFE5484D), Color(0xFFF2762E), Color(0xFFF2B90C), Color(0xFF8CCB3F), Color(0xFF2FA84F), Color(0xFF2F7DEB))
/** Brown over orange to blue. About one man in twelve can hardly tell the usual red from the usual green; these six stay apart for all common kinds of colour blindness. */
private val APART = listOf(GREY, Color(0xFF6E1F0A), Color(0xFFC8541B), Color(0xFFF0A83C), Color(0xFFB9D3E6), Color(0xFF5B9BD0), Color(0xFF1F4FA8))
/** On for the second set. */ val EYES = mutableStateOf(false)
/** In black and white: 1 by day, 2 at night. Then the levels go from pale to strong. */ val NOCOLOUR = mutableStateOf(0)
private val INKS = listOf(GREY, Color(0xFFC4C7CB), Color(0xFFA3A7AC), Color(0xFF82868C), Color(0xFF5F6369), Color(0xFF3C3F44), Color(0xFF141517)); private val CHALKS = listOf(GREY, Color(0xFF50545A), Color(0xFF6B7077), Color(0xFF898E95), Color(0xFFA9AEB4), Color(0xFFD0D3D7), Color(0xFFFFFFFF))
val LEVELS: List<Color> get() = if (NOCOLOUR.value == 1) INKS else if (NOCOLOUR.value == 2) CHALKS else if (EYES.value) APART else USUAL
private val DEEP = listOf(Color(0xFF54645F), Color(0xFFB02A2D), Color(0xFFA04300), Color(0xFF7A5E00), Color(0xFF4A6C00), Color(0xFF006B2E), Color(0xFF1C5ABE)); private val DEEP2 = listOf(Color(0xFF54645F), Color(0xFF6E1F0A), Color(0xFF8F3A0C), Color(0xFF6F4A00), Color(0xFF2F5A7A), Color(0xFF1F5C94), Color(0xFF1F4FA8))
private val PALE = listOf(Color(0xFFA3B4B4), Color(0xFFFFA69E), Color(0xFFFFBC9C), Color(0xFFFFDA7D), Color(0xFFC0EC85), Color(0xFF7FE196), Color(0xFFA3C5FE)); private val PALE2 = listOf(Color(0xFFA3B4B4), Color(0xFFFFB59B), Color(0xFFFFC39A), Color(0xFFFFDDA0), Color(0xFFCFE4F2), Color(0xFFA9D0F2), Color(0xFFA3C0FF))
private fun light(l: List<Color>, d: List<Color>) = l.indices.map { Tone(l[it], lerp(Color.White, l[it], if (it == 0) .12f else .2f), d[it]) }
private fun dark(l: List<Color>, p: List<Color>) = l.indices.map { Tone(l[it], lerp(DarkPal.card, l[it], .28f), p[it]) }
private val LIGHT = light(USUAL, DEEP); private val DARK = dark(USUAL, PALE); private val LIGHT2 = light(APART, DEEP2); private val DARK2 = dark(APART, PALE2)
/** The badge colours of a level, for tests and for the page. */ fun toneOf(l: Int, dark: Boolean, eyes: Boolean = EYES.value) = (if (dark) (if (eyes) DARK2 else DARK) else if (eyes) LIGHT2 else LIGHT)[l.coerceIn(0, 6)]
@Composable fun tone(l: Int) = if (NOCOLOUR.value == 0) toneOf(l, pal.dark) else LEVELS[l.coerceIn(0, 6)].let { Tone(it, lerp(pal.card, pal.ink, .12f), pal.ink) }
/** Names of the six levels, as in the document. */
val LEVEL_NAMES = listOf("Not scored", "Far from goal", "Well short", "Falling short", "Close to goal", "At goal", "Beyond goal")

private fun st(size: Int, w: FontWeight, lh: Int, ls: Double = 0.0) = TextStyle(fontSize = size.sp, fontWeight = w, lineHeight = lh.sp, letterSpacing = ls.sp)
object T {
    /* two weights and few sizes: what matters is large or bold, never both and a colour as well */
    val giant = st(64, FontWeight.ExtraBold, 68, -1.6); val huge = st(40, FontWeight.ExtraBold, 44, -.9); val h1 = st(28, FontWeight.ExtraBold, 32, -.5); val h2 = st(20, FontWeight.ExtraBold, 25, -.2)
    val h3 = st(16, FontWeight.ExtraBold, 21); val body = st(16, FontWeight.Medium, 23); val small = st(13, FontWeight.Medium, 18); val tiny = st(12, FontWeight.Medium, 15)
}

/** Colours for a choice of settings. The app and its widgets both come here, so they always match. */
fun paint(dark: Boolean, accent: String, black: Boolean, sc: Scheme, ownCats: Boolean): Pair<Pal, List<Color>> { val b = if (dark) sc.dark else sc.light; val a = ACCENTS.firstOrNull { sc === SCHEMES[0] && it.name == accent }; val k = dark && black
    return Pal(b.dark, if (k) Color.Black else b.map, if (k) Color(0xFF12181A) else b.card, if (k) Color(0xFF1F282C) else b.sunk, b.ink, b.dim, b.line, a?.let { if (dark) it.dark else it.light } ?: b.go, a?.btn ?: b.btn) to if (ownCats) SCHEMES[0].cats else if (dark) sc.night else sc.cats }

@Composable
fun LifeTheme(mode: String, accent: String = "", black: Boolean = false, scheme: Scheme? = null, ownCats: Boolean = false, content: @Composable () -> Unit) {
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val p = remember(dark, accent, black, scheme, ownCats) { paint(dark, accent, black, scheme ?: SCHEMES[0], ownCats).let { (x, c) -> CATS.value = c; x } }; val hard = scheme?.stern == true; val own = !ownCats && scheme != null && scheme.fx in WITH_SCENE; val grey = if (own && scheme?.fx == Fx.INK) (if (dark) 2 else 1) else 0; if (OWNED.value != own || NOCOLOUR.value != grey) SideEffect { OWNED.value = own; NOCOLOUR.value = grey }; val suit = if (own) scheme?.dark else null; if (SUIT.value !== suit) SideEffect { SUIT.value = suit }; Drained(); if (STERN.value != hard) SideEffect { STERN.value = hard }
    val cs = if (p.dark) darkColorScheme(primary = p.btn, onPrimary = Color.White, background = p.map, onBackground = p.ink, surface = p.card, onSurface = p.ink, surfaceVariant = p.sunk, onSurfaceVariant = p.dim, outline = p.line, surfaceContainerHigh = p.card, surfaceContainer = p.card, surfaceContainerLow = p.card, surfaceContainerHighest = p.sunk, secondaryContainer = p.sunk, onSecondaryContainer = p.ink)
    else lightColorScheme(primary = p.btn, onPrimary = Color.White, background = p.map, onBackground = p.ink, surface = p.card, onSurface = p.ink, surfaceVariant = p.sunk, onSurfaceVariant = p.dim, outline = p.line, surfaceContainerHigh = p.card, surfaceContainer = p.card, surfaceContainerLow = p.card, surfaceContainerHighest = p.sunk, secondaryContainer = p.sunk, onSecondaryContainer = p.ink)
    CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = cs) { CompositionLocalProvider(LocalContentColor provides p.ink, LocalTextStyle provides T.body, content = content) } }
}

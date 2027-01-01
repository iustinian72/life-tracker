package com.lifetracker.app.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlin.math.*

/*
 * What a theme shows out of the window. Each view is a ready picture of 900 by 300 dots, and some themes fly to something else than the Moon: a peach, a rose, a disco ball.
 * The pictures lie in assets/views, the same ones as in Studio. list.txt says what belongs together. They are never scaled: one dot is always a whole number of pixels.
 */

/** What stands in for the Moon, in one size. [x] and [y]: where its picture begins, counted from the middle of the Moon. */
class StandIn(val r: Int, val x: Int, val y: Int, val w: Int, val h: Int, val dots: IntArray)
/** [from]: the first column a phone shows. [earth]: whether our Earth is in the picture too. */
class ThemeView(val w: Int, val h: Int, val dots: IntArray, val from: Int, val earth: Boolean, val stands: List<StandIn>)

/** The name of the theme for everything below. */ val LocalLook = staticCompositionLocalOf { "" }

object ThemeViews { private class Line(val file: String, val earth: Boolean, val from: Int, val glow: Int?, val sizes: List<List<Int>>)
    private var lines: Map<String, Line>? = null; private val had = LinkedHashMap<String, ThemeView>()
    private fun list(c: Context) = lines ?: read(c.assets.open("views/list.txt").bufferedReader().use { it.readLines() }).also { lines = it }
    private fun read(l: List<String>) = l.filter { it.isNotBlank() }.associate { s -> val p = s.split('\t'); named(p[0]) to Line(p[1], p[3].isNotEmpty(), p[4].toInt(), p[5].takeIf { it.isNotEmpty() }?.let { it.drop(1).toInt(16) }, p[6].split(' ').filter { it.isNotEmpty() }.map { q -> q.split(',').map { it.toInt() } }) }
    /** "Paper" is what Pico looks like, so the theme cut out of paper has its own name here. */ private fun named(n: String) = if (n == "Paper") "Papercut" else n
    private fun dots(c: Context, n: String): Triple<IntArray, Int, Int> { val b = c.assets.open("views/$n").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }) }!!; val a = IntArray(b.width * b.height); b.getPixels(a, 0, b.width, 0, 0, b.width, b.height); return Triple(a, b.width, b.height).also { b.recycle() } }
    /** The view of a theme, or null where it has none. Not for the main thread: it opens two pictures. */
    fun of(c: Context, name: String): ThemeView? = synchronized(had) { had[name] ?: list(c)[name]?.let { l -> runCatching { val (v, w, h) = dots(c, "${l.file}.png"); val s = if (l.sizes.isEmpty()) emptyList() else { val (a, aw, _) = dots(c, "instead-${l.file}.png"); l.sizes.map { stand(a, aw, it, l.glow) } }; ThemeView(w, h, v, l.from, l.earth, s) }.getOrNull()?.also { if (had.size > 1) had.clear(); had[name] = it } } }
    fun flies(c: Context, name: String) = list(c)[name]?.sizes?.isNotEmpty() == true
    /** One size, cut out of the sheet, with its light around it in the same dots. */
    private fun stand(a: IntArray, aw: Int, q: List<Int>, glow: Int?): StandIn { val r = q[0]; val w = q[3]; val h = q[4]; val pad = if (glow == null) 0 else max(5, (r * .3f).roundToInt()); val n = w + 2 * pad; val m = h + 2 * pad; val left = q[5] - pad; val top = q[6] - pad; val o = IntArray(n * m)
        if (glow != null) for (j in 0 until m) for (i in 0 until n) { val d = hypot((i + left).toFloat(), (j + top).toFloat()) / r; val v = (1 - (d - .9f) / .42f) * .5f + weave(i, j) * .22f; if (d < 1.34f && v > .12f) o[j * n + i] = ((min(1f, v * .7f) * 255).toInt() shl 24) or glow }
        for (j in 0 until h) for (i in 0 until w) a[(q[2] + j) * aw + q[1] + i].let { if (it ushr 24 > 127) o[(j + pad) * n + i + pad] = it or (255 shl 24) }; return StandIn(r, left, top, n, m, o) } }

/** One dot of the view for a window of [h] dots. Beyond the edges the picture comes back mirrored. */
fun ThemeView.at(x: Int, y: Int, h: Int): Int { val two = 2 * w; var c = ((x + from) % two + two) % two; if (c >= w) c = two - 1 - c; return dots[(y - h + this.h).coerceIn(0, this.h - 1) * w + c] or (255 shl 24) }
fun ThemeView.near(r: Int): StandIn? = stands.minByOrNull { abs(it.r - r) }

/** "Always show the Moon": for people who want the real one in every theme. */ const val OUR_MOON = "ourmoon"

// ---------- the themes that come with a view ----------
private val DAY_SEVEN = listOf(0xFF2F66CC, 0xFF9A6510, 0xFF6560C4, 0xFFBD4F55, 0xFF5D6B85, 0xFF1F7690, 0xFFC8481E).map { Color(it) }
/** A theme with a view is either dark or light, whatever the phone says: its picture has only one time of day. */
private fun seen(name: String, light: Boolean, ground: Long, card: Long, ink: Long, btn: Long): Scheme {
    val c = Color(card); val i = Color(ink); val b = Color(btn); val on = if (contrast(b, Color.White) >= contrast(b, Hue.onBtn)) Color.White else Hue.onBtn
    fun mix(k: Float) = lerp(c, i, k)
    /** The palest step towards the ink that can still be read on a card. */ fun clear(from: Color, start: Float): Color { for (n in 0..20) { val x = lerp(from, i, start + (1 - start) * n / 20f); if (contrast(x, c) >= 4.6f) return x }; return i }
    val p = Pal(!light, Color(ground), c, mix(.1f), i, clear(c, .62f), mix(.2f), clear(b, 0f), b, on); return Scheme(name, false, Fx.NONE, if (light) DAY_SEVEN else Hue.areas, p, p, true, lines = if (light) null else Hue.areas) }
val VIEW_LOOKS: List<Scheme> by lazy { listOf(
    seen("Vaporwave", false, 0xFF1B1035, 0xFF2A1A4F, 0xFFFFF1FB, 0xFF5CF0E8),
    seen("Blueprint", false, 0xFF0E2A47, 0xFF143454, 0xFFE6F0FA, 0xFFFFD166),
    seen("Deep sea", false, 0xFF050D1F, 0xFF0D1C3A, 0xFFEDF4FF, 0xFF4FA3FF),
    seen("Terminal", false, 0xFF0C0C0C, 0xFF141414, 0xFFF2E3C2, 0xFFFFB000),
    seen("Sorbet", true, 0xFFF7F2FF, 0xFFFFFFFF, 0xFF241B3A, 0xFF7B3FF2),
    seen("Matcha", true, 0xFFF1F6E9, 0xFFFFFFFF, 0xFF1C2A18, 0xFF3F7D2E),
    seen("Afterglow", false, 0xFF0E0B1F, 0xFF1D1940, 0xFFF6F3FF, 0xFFFF6B7A),
    seen("Ember", false, 0xFF1A0C11, 0xFF2B161C, 0xFFFFF2EC, 0xFFFF9A3D),
    seen("Neon", false, 0xFF0A0714, 0xFF161026, 0xFFF7F0FF, 0xFFFF3EA5),
    seen("Aurora", false, 0xFF06141B, 0xFF0E2430, 0xFFECFBF7, 0xFF5BE49B),
    seen("Rosewood", false, 0xFF180B12, 0xFF26141E, 0xFFFFF0F5, 0xFFFF7FA8),
    seen("Peach", true, 0xFFFFF4EC, 0xFFFFFFFF, 0xFF33201A, 0xFFC4461F),
    seen("Sky", true, 0xFFEFF6FF, 0xFFFFFFFF, 0xFF14233A, 0xFF1F63D6),
    seen("Graphite", false, 0xFF15171A, 0xFF1F2227, 0xFFE9EBEE, 0xFFE8B04A),
    seen("Papercut", true, 0xFFF3F2EE, 0xFFFFFFFF, 0xFF1D1F22, 0xFFB4441F),
    seen("Oscilloscope", false, 0xFF07110D, 0xFF0C1A14, 0xFFD6F5E3, 0xFF5CF2A0),
    seen("Ledger", true, 0xFFEAF1E6, 0xFFF7FAF4, 0xFF1C2B20, 0xFF9B2D30),
    seen("Observatory", false, 0xFF120F24, 0xFF1C1836, 0xFFEDEAFB, 0xFFFFC46B),
    seen("Nordic", false, 0xFF1F232C, 0xFF292E39, 0xFFECEFF4, 0xFF8FC7D6),
    seen("Espresso", false, 0xFF1A1410, 0xFF251D17, 0xFFF4E9DD, 0xFFE0A15E),
    seen("High contrast", false, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFFFFE600),
    seen("Eclipse", false, 0xFF060505, 0xFF100D0C, 0xFFFFF6EA, 0xFFFFB347),
    seen("Thunder", false, 0xFF0C1018, 0xFF151B28, 0xFFF0F4FF, 0xFFFFE14A),
    seen("First snow", false, 0xFF0C1626, 0xFF142338, 0xFFF2F8FF, 0xFF7CD4FF),
    seen("Cherry night", false, 0xFF160C1A, 0xFF24142A, 0xFFFFF0F6, 0xFFFF8FBE),
    seen("Neon city", false, 0xFF090814, 0xFF141228, 0xFFF4F0FF, 0xFFFF3EA5),
    seen("Handheld", true, 0xFFC4D84A, 0xFFD2E468, 0xFF0F2A12, 0xFF1F4A24)) }
/** Dark or light, for a theme that has only one of them. */ fun onlyMode(name: String): String? = VIEW_LOOKS.firstOrNull { it.name == name }?.let { if (it.dark.dark) "dark" else "light" }

/** A piece of the view for the list of themes, with what it flies to. */
@Composable fun ViewTile(name: String, m: Modifier) { val c = LocalContext.current; var box by remember { mutableStateOf(IntSize.Zero) }; val g = LocalDensity.current.grid().toInt().coerceAtLeast(1); val w = (box.width + g - 1) / g; val h = (box.height + g - 1) / g
    val pic by produceState<ImageBitmap?>(null, name, w, h) { value = if (w < 10 || h < 10) null else withContext(Dispatchers.Default) { ThemeViews.of(c, name)?.let { v -> val o = IntArray(w * h); val cx = (w * .62f).toInt(); for (y in 0 until h) for (x in 0 until w) o[y * w + x] = v.dots[(y - h + v.h).coerceIn(0, v.h - 1) * v.w + (570 + x - cx).coerceIn(0, v.w - 1)] or (255 shl 24)
        v.near((h * .24f).toInt())?.let { s -> lay(o, w, h, s.dots, s.w, s.h, cx + s.x, (h * .5f).toInt() + s.y) }; pixelPicture(o, w, h) } } }
    Canvas(m.onSizeChanged { box = it }) { pic?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }
/** Puts one picture onto another, dot for dot. */
fun lay(o: IntArray, w: Int, h: Int, p: IntArray, n: Int, m: Int, x: Int, y: Int) { for (b in 0 until m) for (a in 0 until n) { val u = x + a; val v = y + b; if (u !in 0 until w || v !in 0 until h) continue; val c = p[b * n + a]; val al = c ushr 24; if (al > 250) o[v * w + u] = c else if (al > 20) o[v * w + u] = over(o[v * w + u], c, al / 255f) } }

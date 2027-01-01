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

/** Some older themes come light and dark, and their view has only one time of day. So a light theme carries this after its name here. */ const val BY_DAY = ", by day"
fun viewKey(name: String) = if (onlyMode(name) == "light") name.removeSuffix(BY_DAY) + BY_DAY else name
/** The name of the theme for everything below, see [BY_DAY]. */ val LocalLook = staticCompositionLocalOf { "" }

object ThemeViews { private class Line(val file: String, val earth: Boolean, val from: Int, val glow: Int?, val sizes: List<List<Int>>)
    private var lines: Map<String, Line>? = null; private val had = LinkedHashMap<String, ThemeView>()
    private fun list(c: Context) = lines ?: read(c.assets.open("views/list.txt").bufferedReader().use { it.readLines() }).also { lines = it }
    private fun read(l: List<String>) = l.filter { it.isNotBlank() }.associate { s -> val p = s.split('\t'); named(p[0]) + (if (p[2] == "light") BY_DAY else "") to Line(p[1], p[3].isNotEmpty(), p[4].toInt(), p[5].takeIf { it.isNotEmpty() }?.let { it.drop(1).toInt(16) }, p[6].split(' ').filter { it.isNotEmpty() }.map { q -> q.split(',').map { it.toInt() } }) }
    /** "Paper" is what Pico looks like, so the theme cut out of paper has its own name here. */ private fun named(n: String) = if (n == "Paper") "Papercut" else n
    private fun dots(c: Context, n: String): Triple<IntArray, Int, Int> { val b = c.assets.open("views/$n").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }) }!!; val a = IntArray(b.width * b.height); b.getPixels(a, 0, b.width, 0, 0, b.width, b.height); return Triple(a, b.width, b.height).also { b.recycle() } }
    /** The view of a theme, or null where it has none. Not for the main thread: it opens two pictures. */
    fun of(c: Context, name: String): ThemeView? = synchronized(had) { had[name] ?: list(c)[name]?.let { l -> runCatching { val (v, w, h) = dots(c, "${l.file}.png"); val s = if (l.sizes.isEmpty()) emptyList() else { val (a, aw, _) = dots(c, "instead-${l.file}.png"); l.sizes.map { stand(a, aw, it, l.glow) } }; ThemeView(w, h, v, l.from, l.earth, s) }.getOrNull()?.also { if (had.size > 1) had.clear(); had[name] = it } } }
    /** [name]: as in the settings. */ fun flies(c: Context, name: String) = list(c)[viewKey(name)]?.sizes?.isNotEmpty() == true
    /** One size, cut out of the sheet, with its light around it in the same dots. */
    private fun stand(a: IntArray, aw: Int, q: List<Int>, glow: Int?): StandIn { val r = q[0]; val w = q[3]; val h = q[4]; val far = if (glow == null) 0 else (r * 1.36f).roundToInt() + 1; val left = min(q[5], -far); val top = min(q[6], -far); val n = max(q[5] + w, far) - left; val m = max(q[6] + h, far) - top; val px = q[5] - left; val py = q[6] - top; val o = IntArray(n * m)
        if (glow != null) for (j in 0 until m) for (i in 0 until n) { val d = hypot((i + left).toFloat(), (j + top).toFloat()) / r; val v = (1 - (d - .9f) / .42f) * .5f + weave(i, j) * .22f; if (d < 1.34f && v > .12f) o[j * n + i] = ((min(1f, v * .7f) * 255).toInt() shl 24) or glow }
        for (j in 0 until h) for (i in 0 until w) a[(q[2] + j) * aw + q[1] + i].let { if (it ushr 24 > 127) o[(j + py) * n + i + px] = it or (255 shl 24) }; return StandIn(r, left, top, n, m, o) } }

/** One dot of the view for a window of [h] dots. Beyond the edges the picture comes back mirrored. */
fun ThemeView.at(x: Int, y: Int, h: Int): Int { val two = 2 * w; var c = ((x + from) % two + two) % two; if (c >= w) c = two - 1 - c; return dots[(y - h + this.h).coerceIn(0, this.h - 1) * w + c] or (255 shl 24) }
/** The colours of single stars in the pictures. */ private val STARS = setOf(Hue.stars[0].toArgb(), Hue.stars[1].toArgb(), Hue.glint.toArgb())
/** The same dot without a star on it, for places where words stand. Snow and clouds stay, because they're wider than a star. */
fun ThemeView.calm(x: Int, y: Int, h: Int): Int { val c = at(x, y, h); if (c !in STARS) return c; for (d in intArrayOf(3, -3, 5)) { val n = at(x + d, y, h); if (n !in STARS) return n }; return c }
fun ThemeView.near(r: Int): StandIn? = stands.minByOrNull { abs(it.r - r) }

/** "Always show the Moon": for people who want the real one in every theme. */ const val OUR_MOON = "ourmoon"
/** The same, for the whole app. The setup comes before there is anything to ask. */ val MOON_ONLY = mutableStateOf(false)

/** A piece of the view for the list of themes, with what it flies to. */
@Composable fun ViewTile(name: String, m: Modifier) { val c = LocalContext.current; var box by remember { mutableStateOf(IntSize.Zero) }; val g = LocalDensity.current.grid().toInt().coerceAtLeast(1); val w = (box.width + g - 1) / g; val h = (box.height + g - 1) / g
    val pic by produceState<ImageBitmap?>(null, name, w, h) { value = if (w < 10 || h < 10) null else withContext(Dispatchers.Default) { ThemeViews.of(c, viewKey(name))?.let { v -> val o = IntArray(w * h); val cx = (w * .62f).toInt(); for (y in 0 until h) for (x in 0 until w) o[y * w + x] = v.dots[(y - h + v.h).coerceIn(0, v.h - 1) * v.w + (570 + x - cx).coerceIn(0, v.w - 1)] or (255 shl 24)
        v.near((h * .24f).toInt())?.let { s -> lay(o, w, h, s.dots, s.w, s.h, cx + s.x, (h * .5f).toInt() + s.y) }; pixelPicture(o, w, h) } } }
    Canvas(m.onSizeChanged { box = it }) { pic?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }
/** Puts one picture onto another, dot for dot. */
fun lay(o: IntArray, w: Int, h: Int, p: IntArray, n: Int, m: Int, x: Int, y: Int) { for (b in 0 until m) for (a in 0 until n) { val u = x + a; val v = y + b; if (u !in 0 until w || v !in 0 until h) continue; val c = p[b * n + a]; val al = c ushr 24; if (al > 250) o[v * w + u] = c else if (al > 20) o[v * w + u] = over(o[v * w + u], c, al / 255f) } }

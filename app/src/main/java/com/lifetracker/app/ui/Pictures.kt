package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/*
 * Pictures that are worked out from numbers and painted in the big pixels of the grid: the pie of the month, the year as a wheel, and a line over many
 * days. The painting itself is plain arithmetic, so a test can look at every pixel.
 */

private val MESH = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
fun mesh(x: Int, y: Int) = MESH[(y and 3) * 4 + (x and 3)] / 16f - .47f
fun shade(c: Int, k: Float): Int { val to = if (k > 0) 255 else 0; val a = abs(k).coerceAtMost(1f); fun one(s: Int) = ((c shr s and 255) * (1 - a) + to * a).roundToInt()
    return (255 shl 24) or (one(16) shl 16) or (one(8) shl 8) or one(0) }

// ---------- the pie ----------
/** Which slice lies at a point, counted from the middle: -1 for none. [parts] add up to 1 and start at the top. [out]: the slice that is pulled out. */
fun sliceAt(u: Float, v: Float, parts: List<Double>, out: Int, pull: Float): Int { var from = -.25; for (i in parts.indices) { val to = from + parts[i]; val mid = (from + to) * PI; val q = if (i == out && parts.size > 1) pull else 0f; val x = u - cos(mid).toFloat() * q; val y = v - sin(mid).toFloat() * q; if (x * x + y * y <= 1f) { var t = atan2(y, x) / (2 * PI); while (t < from) t++; if (t < to) return i }; from = to }; return -1 }
/** A thick pie seen from above and in front, light from the upper left. */
fun piePixels(w: Int, h: Int, parts: List<Double>, colors: IntArray, out: Int): IntArray { val o = IntArray(w * h); if (parts.isEmpty()) return o; val deep = max(3, h / 7); val rx = w / 2f / 1.11f; val ry = (h - deep) / 2f / 1.11f; val cx = w / 2f; val cy = (h - deep) / 2f
    for (k in deep downTo 0) for (y in 0 until h - deep) for (x in 0 until w) { val u = (x + .5f - cx) / rx; val v = (y + .5f - cy) / ry; val i = sliceAt(u, v, parts, out, .10f); if (i < 0) continue; val c = colors[i % colors.size]; val at = (y + k) * w + x
        o[at] = if (k > 0) shade(c, if (k > deep - 2) -.66f else if (u < 0) -.50f else -.38f) else shade(c, if (u * u + v * v > .90f && v < .2f) .40f else .16f - u * .12f - v * .14f + mesh(x, y) * .10f) }
    return o }
/** Where the money of the month went. A touch on a slice picks it. */
@Composable fun Pie(parts: List<Double>, colors: List<Color>, hot: Int, m: Modifier, say: String, pick: (Int) -> Unit) { var box by remember { mutableStateOf(IntSize.Zero) }; val g = LocalDensity.current.grid().toInt(); val w = box.width / g; val h = box.height / g; val cs = colors.map { it.toArgb() }.toIntArray(); val pic by produceState<ImageBitmap?>(null, w, h, parts, cs.contentHashCode(), hot) { if (w > 20 && h > 12) value = withContext(Dispatchers.Default) { pixelPicture(piePixels(w, h, parts, cs, hot), w, h) } }; val now by rememberUpdatedState(pick)
    Canvas(m.onSizeChanged { box = it }.semantics { contentDescription = say }.pointerInput(parts, hot) { detectTapGestures { p -> val deep = max(3, h / 7); val rx = w / 2f / 1.11f; val ry = (h - deep) / 2f / 1.11f; val i = sliceAt((p.x / g - w / 2f) / rx, (p.y / g - (h - deep) / 2f) / ry, parts, hot, .10f); now(i) } }) { pic?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }

// ---------- the year ----------
/** A ray for each day, as long and as warm as the day was good. [v]: 0 to 1, or NA where nothing was logged. The year starts at the top. */
fun wheelPixels(n: Int, v: DoubleArray, ramp: IntArray, empty: Int, hole: Float = .62f): IntArray { val o = IntArray(n * n); val c = n / 2f; val r0 = c * hole; val r1 = c - 1; for (i in v.indices) { val a = i / v.size.toFloat() * 2 * PI.toFloat(); val x = v[i]; val far = if (x.ok) r0 + (r1 - r0) * (.14f + .86f * x.coerceIn(0.0, 1.0).toFloat()) else r0 + (r1 - r0) * .10f; val col = if (x.ok) ramp[(x * ramp.size).toInt().coerceIn(0, ramp.size - 1)] else empty; var q = r0; while (q < far) { val px = (c + sin(a) * q).toInt(); val py = (c - cos(a) * q).toInt(); if (px in 0 until n && py in 0 until n) o[py * n + px] = col; q += .5f } }; return o }
/** The days of a year as the wheel wants them: scores from 40 to 100 over the whole length, days to come and empty ones as NA. */
fun yearDays(e: Engine, s: S, year: Int): DoubleArray { val score = s.cat == null || s == S.of(s.cat); val all = if (score) emptyList() else e[s].filter { it.ok }; val lo = all.minOrNull() ?: 0.0; val hi = all.maxOrNull() ?: 1.0; val d = java.time.LocalDate.of(year, 1, 1); val from = d.toEpochDay().toInt(); return DoubleArray(d.lengthOfYear()) { k -> val i = e.idx(from + k); if (i !in 0 until e.n || !e.logged[i] || !e[s][i].ok) NA else if (score) ((e[s][i] - 40) / 60).coerceIn(0.0, 1.0) else { val lv = e.level(s, e[s][i], i); if (lv > 0) (lv - .5) / 6 else if (hi > lo) (e[s][i] - lo) / (hi - lo) else .5 } } }
/** Which day of the year a touch means, counted from 0. Null in the middle. */ fun rayAt(x: Float, y: Float, days: Int): Int? { if (hypot(x, y) < .5f || hypot(x, y) > 1.1f) return null; var a = atan2(x, -y) / (2 * PI); if (a < 0) a += 1; return (a * days).toInt().coerceIn(0, days - 1) }
@Composable fun yearRamp(): List<Color> = if (NOCOLOUR.value == 0) Hue.year else LEVELS.drop(1)
@Composable fun YearWheel(v: DoubleArray, size: Dp, m: Modifier = Modifier, say: String = "", pick: ((Int) -> Unit)? = null, middle: @Composable BoxScope.() -> Unit) { val empty = pal.line.toArgb(); val ramp = yearRamp().map { it.toArgb() }.toIntArray(); val g = LocalDensity.current.grid().toInt(); val n = (with(LocalDensity.current) { size.toPx() } / g).toInt(); val text = tr(say); val pic by produceState<ImageBitmap?>(null, v.contentHashCode(), n, empty, ramp.contentHashCode()) { value = withContext(Dispatchers.Default) { pixelPicture(wheelPixels(n, v, ramp, empty), n, n) } }
    Box(m.size(size).semantics { contentDescription = text }.then(if (pick == null) Modifier else Modifier.pointerInput(v.size, pick) { detectTapGestures { p -> rayAt(p.x / this.size.width * 2 - 1, p.y / this.size.height * 2 - 1, v.size)?.let(pick) } }), Alignment.Center) { Canvas(Modifier.matchParentSize()) { pic?.let { val o = ((this.size.width - n * g) / 2).roundToInt(); drawImage(it, dstOffset = IntOffset(o, o), dstSize = IntSize(n * g, n * g), filterQuality = FilterQuality.None) } }; middle() } }

// ---------- a line over many days ----------
/** What a line shows: the values, and the range most days lie in. */
class Reach(val v: List<Double>) { private val on = v.indices.filter { v[it].ok }; private val sorted = on.map { v[it] }.sorted(); val low: Double = if (sorted.size < 8) NA else sorted[sorted.size / 4]; val high: Double = if (sorted.size < 8) NA else sorted[sorted.size * 3 / 4]
    /** Where the best and the worst day lie, or -1 while there are too few. */ val top: Int = if (on.size < 5) -1 else on.maxByOrNull { v[it] }!!; val bottom: Int = if (on.size < 5) -1 else on.minByOrNull { v[it] }!!; val size get() = on.size }
/** A stepped line with the usual range behind it. The highest and the lowest day have a mark. [plan]: a second, dotted line. */
@Composable fun StepLine(v: List<Double>, c: Color, m: Modifier, say: String = "", floor0: Boolean = false, plan: List<Double> = emptyList(), marks: Boolean = true, /** The range most days lie in. */ band: Boolean = marks, /** Where the last day probably ends. */ end: Pair<Double, Double>? = null, label: (Double) -> String = { Fmt.n0(it) }, day: (Int) -> String = { "" }) { val x = remember(v) { Reach(v) }; val k by grow(v.size to v.lastOrNull(), 1000); val line = pal.line; val dim = pal.dim; val ink = pal.ink; val card = pal.map; val tm = rememberTextMeasurer(); val text = tr(say); val st = T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold); val best = clear(if (marks) good else c, pal)
    Canvas(m.semantics { contentDescription = text }) { if (x.size < 2) return@Canvas; val g = grid(); val all = (v + plan + listOfNotNull(end?.first, end?.second)).filter { it.ok }; var lo = if (floor0) 0.0 else all.min(); var hi = all.max(); val pad = if (marks) 22.dp.toPx() * fontScale.coerceAtLeast(1f) else 3 * g; if (hi - lo < 1e-9) { hi += 1; lo -= 1 }; val n = v.size; val w = size.width - 4 * g; val h = size.height - 2 * pad; fun px(i: Int) = 2 * g + w * i / max(1, n - 1)
        fun py(a: Double) = floor((pad + h * (1 - (a - lo) / (hi - lo)).toFloat()) / g) * g
        if (band && x.low.ok && x.high > x.low) { val a = py(x.high); val b = py(x.low); var y = a; while (y <= b) { var q = ((y / g).toInt() % 2) * 2 * g; while (q < size.width) { drawRect(line, Offset(q, y), Size(g, g)); q += 4 * g }; y += 2 * g } }
        if (plan.isNotEmpty()) { var q = 0f; while (q < w) { val i = (q / w * (plan.size - 1)); val a = plan[i.toInt()]; val b = plan[min(plan.size - 1, i.toInt() + 1)]; if (a.ok && b.ok) drawRect(dim, Offset(2 * g + q, py(a + (b - a) * (i - i.toInt()))), Size(2 * g, g)); q += 4 * g } }
        if (end != null && end.first.ok && end.second.ok && x.size > 0) { val i = v.indexOfLast { it.ok }; val a = px(i); val b = 2 * g + w; if (b - a > 4 * g) { var q = a; while (q <= b) { val t = ((q - a) / (b - a)).toDouble(); val y0 = py(v[i] + (end.second - v[i]) * t); val y1 = py(v[i] + (end.first - v[i]) * t); var y = y0; while (y <= y1) { if ((((y / g).toInt() + (q / g).toInt()) and 3) == 0) drawRect(dim, Offset(q, y), Size(g, g)); y += g }; q += g } } }
        val lim = 2 * g + w * k; var was = -1; for (i in 0 until n) { if (!v[i].ok) continue; if (was >= 0) { val a = py(v[was]); val b = py(v[i]); val xa = px(was); val xb = px(i); var q = xa; var last = a; while (q < xb && q <= lim) { val now = floor((a + (b - a) * ((q + g - xa) / max(g, xb - xa)).coerceAtMost(1f)) / g) * g; drawRect(c, Offset(q, min(last, now)), Size(g + .5f, abs(now - last) + 2 * g)); last = now; q += g } }; was = i }
        if (k >= 1f) { fun mark(i: Int, up: Boolean) { val a = px(i); val y = py(v[i]); drawRect(ink, Offset(a - 3 * g, y - 2 * g), Size(6 * g, 6 * g)); drawRect(if (up) best else c, Offset(a - 2 * g, y - g), Size(4 * g, 4 * g)); val t = tm.measure(tr(label(v[i])) + day(i).let { if (it.isEmpty()) "" else ", " + tr(it) }, st.copy(color = if (up) best else dim)); drawText(t, topLeft = Offset((a - t.size.width / 2f).coerceIn(0f, size.width - t.size.width), if (up) y - 3 * g - t.size.height else y + 5 * g)) }; if (marks && x.top >= 0) { mark(x.top, true); if (x.bottom != x.top) mark(x.bottom, false) } else if (was >= 0) drawRect(c, Offset(px(was) - 2 * g, py(v[was]) - g), Size(4 * g, 4 * g)) } } }

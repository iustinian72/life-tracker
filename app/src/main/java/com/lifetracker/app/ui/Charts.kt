package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** kind: bar, stack, line */
class Ser(val name: String, val v: List<Double>, val color: Color, val kind: String = "bar")

private fun nice(m: Double): Double { if (m <= 0 || m.isNaN()) return 1.0; val p = 10.0.pow(floor(log10(m))); return listOf(1.0, 1.5, 2.0, 3.0, 4.0, 5.0, 7.5, 10.0).first { it * p >= m * .999 } * p }
private fun axis(v: Double) = if (abs(v) >= 10000) Fmt.trim(v / 1000) + "k" else if (v == floor(v)) Fmt.n0(v) else Fmt.n1(v)

@Composable fun Legend(items: List<Pair<String, Color>>) = @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.padding(top = 8.dp), Arrangement.spacedBy(16.dp)) {
    items.forEach { (n, c) -> Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(c)); Spacer(Modifier.width(5.dp)); Txt(n, T.small, pal.dim) } } }

/** The six progress colours, so a chart that uses them explains itself. */
@Composable fun Scale() = Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Txt("Far from goal", T.tiny, pal.dim); for (k in 1..6) Box(Modifier.size(width = 18.dp, height = 9.dp).clip(CircleShape).background(LEVELS[k])); Txt("Beyond", T.tiny, pal.dim) }

/** One chart for bars, stacked bars and lines. Tap or slide to read a value. */
@Composable
fun Plot(title: String, labels: List<String>, series: List<Ser>, max: Double? = null, min: Double? = null, fmt: (Double) -> String = { Fmt.trim(it) }, h: Dp = 170.dp, colorAt: ((Int) -> Color)? = null, full: List<String> = labels, sub: String? = null, icon: androidx.compose.ui.graphics.vector.ImageVector? = iconFor(title), /** Progress level of each bar: red to blue instead of the series colour. */ level: ((Double, Int) -> Int)? = null) {
    val vals = series.flatMap { it.v }.valid(); val p = pal; val g by grow(title)
    Panel(pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Sym(icon, size = 30.dp); Spacer(Modifier.width(9.dp)) }; Column { Txt(title, T.h3); if (sub != null) Txt(sub, T.small, pal.dim) } }; Spacer(Modifier.height(4.dp))
        if (vals.isEmpty()) { Txt("Fills in as you log.", T.small, pal.dim, Modifier.padding(vertical = 16.dp)); return@Panel }
        var sel by remember(labels.size, title) { mutableStateOf<Int?>(null) }
        val i0 = sel?.takeIf { it < labels.size }
        Txt(if (i0 == null) "Tap or slide to read a value" else full[i0] + ": " + series.joinToString(", ") { s -> (if (series.size > 1) s.name + " " else "") + s.v[i0].let { if (it.isNaN()) "no data" else fmt(it) } }, if (i0 == null) T.small else T.h3, if (i0 == null) pal.dim else pal.ink, Modifier.heightIn(min = 22.dp).padding(bottom = 6.dp))
        val n = labels.size; val st = series.filter { it.kind == "stack" }; val bars = series.filter { it.kind == "bar" }; val lines = series.filter { it.kind == "line" }
        val hi = max ?: nice(maxOf(if (st.isEmpty()) -1e9 else (0 until n).maxOf { i -> st.sumOf { it.v[i].orNull() ?: 0.0 } }, (bars + lines).flatMap { it.v }.valid().maxOrNull() ?: -1e9, 0.0))
        val low = vals.min(); val lo = min ?: if (low < 0) -nice(-low) else 0.0
        val tm = rememberTextMeasurer(); val ts = T.tiny.copy(color = p.dim)
        val left = remember(hi, lo) { maxOf(tm.said(axis(hi), ts).size.width, tm.said(axis(lo), ts).size.width, tm.said(axis((hi + lo) / 2), ts).size.width) + 14f }
        fun pick(x: Float, w: Int) = ((x - left) / (w - left) * n).toInt().coerceIn(0, n - 1)
        Canvas(Modifier.fillMaxWidth().height(h).semantics { spoken = title }.pointerInput(n) { detectTapGestures { val k = pick(it.x, size.width); sel = if (sel == k) null else k } }.pointerInput(n) { detectHorizontalDragGestures { c, _ -> sel = pick(c.position.x, size.width) } }) {
            val bot = size.height - 40f; val top = 8f; fun y(v: Double) = (bot - (v.coerceIn(lo, hi) - lo) / (hi - lo) * (bot - top)).toFloat()
            for (g in listOf(lo, (hi + lo) / 2, hi)) { drawLine(p.line, Offset(left, y(g)), Offset(size.width, y(g)), 1.dp.toPx() * .8f); val t = tm.said(axis(g), ts); drawText(t, topLeft = Offset(left - 14f - t.size.width, y(g) - t.size.height / 2)) }
            val slot = (size.width - left) / n; val gap = 2.dp.toPx(); val zero = y(max(lo, min(hi, 0.0)))
            if (i0 != null) drawRoundRect(p.sunk, Offset(left + slot * i0, 0f), Size(slot, bot), CornerRadius(12f))
            val bw = min((slot - gap) / max(1, bars.size), 26.dp.toPx())
            fun rr(x: Float, a: Float, b: Float, w: Float, c: Color) { val r = min(4.dp.toPx(), w / 2); val t = min(a, b); val hh = abs(a - b); if (hh < .5f) { drawRect(c, Offset(x, t - 1), Size(w, 2f)); return }
                val up = b < a; val pt = Path().apply { addRoundRect(RoundRect(Rect(x, t, x + w, t + hh), if (up) CornerRadius(r) else CornerRadius.Zero, if (up) CornerRadius(r) else CornerRadius.Zero, if (up) CornerRadius.Zero else CornerRadius(r), if (up) CornerRadius.Zero else CornerRadius(r))) }; drawPath(pt, c) }
            for (i in 0 until n) { val cx = left + slot * (i + .5f); val gi = (g * 1.7f - .7f * i / n).coerceIn(0f, 1f); val fade = if (i0 == null || i0 == i) 1f else .38f; fun up(v: Float) = zero + (v - zero) * gi
                bars.forEachIndexed { k, s -> val v = s.v[i]; if (v.ok) rr(cx - bw * bars.size / 2 + bw * k + if (bars.size > 1) gap / 2 else 0f, zero, up(y(v)), bw - if (bars.size > 1) gap else 0f, (colorAt?.invoke(i) ?: level?.takeIf { bars.size == 1 }?.let { LEVELS[it(v, i)] } ?: s.color).copy(alpha = fade)) }
                var acc = 0.0; val sw = min(slot - gap, 26.dp.toPx()); st.forEach { s -> val v = s.v[i].orNull() ?: 0.0; if (v > 0) { val a = y(acc); acc += v; val b = y(acc); if (s.color != Color.Transparent && a - b > .5f) rr(cx - sw / 2, up(a), min(up(b) + gap / 2, up(a) - 1), sw, s.color.copy(alpha = fade)) } }
                val every = ceil(n * (labels.maxOf { it.length } * 6.5.sp.toPx() + 14f) / (size.width - left)).toInt().coerceAtLeast(1)
                if (i % every == 0) { val t = tm.said(labels[i], ts); drawText(t, topLeft = Offset((cx - t.size.width / 2).coerceIn(left, max(left, size.width - t.size.width)), bot + 8f)) }
            }
            lines.forEach { s -> val pt = Path(); var on = false; for (i in 0 until n) { val v = s.v[i]; if (v.isNaN()) continue; val o = Offset(left + slot * (i + .5f), y(v)); if (on) pt.lineTo(o.x, o.y) else pt.moveTo(o.x, o.y); on = true }
                clipRect(right = left + (size.width - left) * g + 2f) { drawPath(pt, p.card, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(pt, s.color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                if (i0 != null && s.v[i0].ok) { val o = Offset(left + slot * (i0 + .5f), y(s.v[i0])); drawCircle(p.card, 7.dp.toPx(), o); drawCircle(s.color, 5.dp.toPx(), o) } }
        }
        val named = series.filter { it.color != Color.Transparent && !(level != null && it.kind == "bar") }; if (level != null) Scale(); if (series.count { it.color != Color.Transparent } > 1) Legend(named.map { it.name to it.color })
    }
}

/** Ranked horizontal bars with names in full. mark draws a target tick. */
@Composable
fun HBars(title: String, rows: List<Triple<String, Double, Color>>, max: Double? = null, fmt: (Double) -> String = { Fmt.trim(it) }, marks: List<Double>? = null, markName: String? = null, sub: String? = null) = Panel(pad = 16.dp) {
    ChartHead(title, sub); if (markName != null) Txt("Dark tick: $markName", T.small, pal.dim)
    val ok = rows.indices.filter { rows[it].second.ok }
    if (ok.isEmpty()) Txt("Fills in as you log.", T.small, pal.dim, Modifier.padding(vertical = 16.dp))
    val m = max ?: maxOf(ok.maxOfOrNull { abs(rows[it].second) } ?: 1.0, marks?.valid()?.maxOrNull() ?: 0.0).coerceAtLeast(1e-9)
    ok.forEach { i -> val (n, v, c) = rows[i]; Column(Modifier.padding(top = 12.dp)) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { iconFor(n)?.let { Icon(it, null, Modifier.size(17.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(7.dp)) }; Txt(n, T.small, pal.ink, Modifier.weight(1f), 1); Txt(fmt(v), T.h3) }; Bar(abs(v) / m, c, Modifier.padding(top = 4.dp), pal.sunk, 12.dp, marks?.get(i)?.orNull()?.div(m)) } }
}

@Composable private fun ChartHead(title: String, sub: String?) = Row(verticalAlignment = Alignment.CenterVertically) { iconFor(title)?.let { Sym(it, size = 30.dp); Spacer(Modifier.width(9.dp)) }; Column { Txt(title, T.h3); if (sub != null) Txt(sub, T.small, pal.dim) } }

/** One tall segmented bar for parts of a whole, named with shares. */
@Composable
fun Parts(title: String, parts: List<Triple<String, Double, Color>>, fmt: (Double) -> String = { Fmt.trim(it) }, sub: String? = null) = Panel(pad = 16.dp) {
    ChartHead(title, sub); val g by grow(title, 900); val ps = parts.filter { it.second.ok && it.second > 0 }; val tot = ps.sumOf { it.second }
    if (ps.isEmpty()) { Txt("Fills in as you log.", T.small, pal.dim, Modifier.padding(vertical = 16.dp)); return@Panel }
    Row(Modifier.fillMaxWidth(g.coerceAtLeast(.02f)).padding(vertical = 12.dp).height(44.dp).clip(R16), Arrangement.spacedBy(2.dp)) { ps.forEach { Box(Modifier.weight((it.second / tot).toFloat().coerceAtLeast(.008f)).fillMaxHeight().background(it.third)) } }
    ps.forEach { (n, v, c) -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(26.dp).clip(CircleShape).background(c), Alignment.Center) { iconFor(n)?.let { Icon(it, null, Modifier.size(15.dp), tint = Color.White) } }; Txt(n, T.small, pal.ink, Modifier.padding(start = 8.dp).weight(1f), 1); Txt(fmt(v), T.small, pal.dim, Modifier.padding(end = 12.dp)); Txt(Fmt.pct(v / tot), T.h3) } }
}

@Composable
fun Radar(title: String, axes: List<Triple<String, Double, Double>>, c: Color) { val p = pal; val tm = rememberTextMeasurer(); Panel(pad = 16.dp) {
    ChartHead(title, "Filled shape: your 30-day average. Outline: target."); val g by grow(title, 1000)
    if (axes.none { it.second.ok }) { Txt("Fills in as you log.", T.small, pal.dim, Modifier.padding(vertical = 16.dp)); return@Panel }
    Canvas(Modifier.fillMaxWidth().height(270.dp)) { val o = Offset(size.width / 2, size.height / 2); val n = axes.size; val names = axes.map { tm.said(it.first + " " + Fmt.n0(it.second), T.tiny.copy(color = p.ink)) }
        /* names stand outside the shape, also when the text is large */ val r = min(size.height / 2 - 34.dp.toPx(), size.width / 2 - names.maxOf { it.size.width } * .92f).coerceAtLeast(56.dp.toPx())
        fun pt(i: Int, v: Double): Offset { val a = -PI / 2 + 2 * PI * i / n; return Offset(o.x + (r * v / 100 * cos(a)).toFloat(), o.y + (r * v / 100 * sin(a)).toFloat()) }
        fun poly(f: (Int) -> Double) = Path().apply { for (i in 0 until n) pt(i, f(i)).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }; close() }
        for (g in listOf(25.0, 50.0, 75.0, 100.0)) drawPath(poly { g }, p.line, style = Stroke(1.dp.toPx())); for (i in 0 until n) drawLine(p.line, o, pt(i, 100.0), 1.dp.toPx())
        val a = poly { (axes[it].second.orNull() ?: 0.0) * g }; drawPath(a, c.copy(alpha = .3f)); drawPath(a, c, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round)); drawPath(poly { axes[it].third }, p.ink, style = Stroke(1.5.dp.toPx()))
        for (i in 0 until n) { val t = names[i]; val q = pt(i, 108.0); val side = (q.x - o.x) / r; val from = if (side > .2f) 0f else if (side < -.2f) t.size.width.toFloat() else t.size.width / 2f; val lift = if (abs(side) <= .2f) (if (q.y < o.y) t.size.height / 2f else -t.size.height / 2f) else 0f; drawText(t, topLeft = Offset((q.x - from).coerceIn(0f, (size.width - t.size.width).coerceAtLeast(0f)), q.y - t.size.height / 2 - lift)) } }
} }

/** A year as 12 rows of days. Tap a day to read it. */
@Composable
fun YearPixels(e: Engine, s: S, year: Int, onDay: (Int) -> Unit) { val p = pal; val a = e[s]; val tg = if (s.cat == null || s == S.of(s.cat)) e.target(s.cat) else 0.0; var sel by remember(s, year) { mutableStateOf<Int?>(null) }
    fun lvl(d: Int): Int { val i = e.idx(d); return if (i !in 0 until e.n || !a[i].ok) 0 else if (s == S.MOOD) Level.rating(a[i], e.goal(G.MOOD)[i]) else Level.score(a[i], tg) }
    val g by grow(s to year, 1300); Panel(pad = 16.dp) { ChartHead("Year in Pixels, $year", null)
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { val d = sel; Txt(if (d == null) "Tap a day to read it" else Fmt.wdm(d) + ": " + e.idx(d).let { if (it in 0 until e.n) Fmt.stat(s, a[it]) else "–" }, if (d == null) T.small else T.h3, if (d == null) p.dim else p.ink)
            if (d != null && d <= e.today) Txt("Open day", T.h3, p.go, Modifier.clip(CircleShape).clickable { onDay(d) }.padding(12.dp)) }
        val tm = rememberTextMeasurer()
        Canvas(Modifier.fillMaxWidth().aspectRatio(2.35f).pointerInput(year, s) { detectTapGestures { o -> val l = 30.dp.toPx(); val c = (size.width - l) / 31; val m = (o.y / (size.height / 12f)).toInt().coerceIn(0, 11); val dd = ((o.x - l) / c).toInt() + 1; val dt = java.time.LocalDate.of(year, m + 1, 1); sel = if (dd in 1..dt.lengthOfMonth()) dt.withDayOfMonth(dd).ep() else null } }) {
            val l = 30.dp.toPx(); val c = (size.width - l) / 31; val rh = size.height / 12
            for (m in 0..11) { val dt = java.time.LocalDate.of(year, m + 1, 1); val t = tm.said(Fmt.MON[m], T.tiny.copy(color = p.dim)); drawText(t, topLeft = Offset(0f, rh * m + (rh - t.size.height) / 2))
                for (d in 1..dt.lengthOfMonth()) { val ep = dt.ep() + d - 1; val v = lvl(ep); val z = (g * 2.2f - (d + m * 2) / 55f * 1.2f).coerceIn(0f, 1f); val o = Offset(l + c * (d - 1) + 1, rh * m + 1.5f); drawRoundRect(p.sunk, o, Size(c - 2, rh - 3), CornerRadius(5f)); if (v > 0 && z > 0) scale(z, Offset(o.x + c / 2, o.y + rh / 2)) { drawRoundRect(LEVELS[v], o, Size(c - 2, rh - 3), CornerRadius(5f)) }; if (ep == sel || ep == e.today) drawRoundRect(p.ink, Offset(l + c * (d - 1) + 1, rh * m + 1.5f), Size(c - 2, rh - 3), CornerRadius(5f), Stroke(2.dp.toPx())) } } }
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Txt("Far from goal", T.tiny, p.dim); for (k in 1..6) Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(LEVELS[k])); Txt("Beyond", T.tiny, p.dim) }
    } }

/** Correlation grid: red apart, blue together, scrolls both ways. */
@Composable
fun Matrix(rows: List<String>, cols: List<String>, v: Array<DoubleArray>, onCell: (Int, Int) -> Unit) { val p = pal; val sc = rememberScrollState()
    val neg = Color(0xFFE5484D); val pos = Color(0xFF2F7DEB)
    Panel(pad = 12.dp) { Row { Column(Modifier.width(104.dp)) { Spacer(Modifier.height(74.dp)); rows.forEach { Box(Modifier.height(36.dp), Alignment.CenterStart) { Txt(it, T.tiny, max = 2) } } }
        Row(Modifier.horizontalScroll(sc)) { cols.forEachIndexed { j, c -> Column(Modifier.width(46.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.height(74.dp).padding(2.dp), Alignment.BottomCenter) { Txt(c, T.tiny, max = 4, align = androidx.compose.ui.text.style.TextAlign.Center) }
            rows.indices.forEach { i -> val x = v[i][j]; val a = abs(x.orNull() ?: 0.0).coerceAtMost(.7) / .7; Box(Modifier.size(46.dp, 36.dp).padding(1.dp).clip(RoundedCornerShape(9.dp)).background(if (x.isNaN()) p.sunk else lerp(p.sunk, if (x > 0) pos else neg, a.toFloat() * .62f)).then(if (x.ok) Modifier.clickable { onCell(i, j) }.semantics { spoken = "${tr(rows[i])}, ${tr(cols[j])}, ${Fmt.signed2(x)}" } else Modifier), Alignment.Center) { if (x.ok) Txt(Fmt.signed2(x).replace("0.", "."), T.tiny, p.ink) } } } } } } } }

@Composable
fun Scatter(l: Law, c: Color) { val p = pal; val x = l.x ?: return; val y = l.y ?: return; if (x.size < 3) return
    val x0 = x.min(); val x1 = x.max(); val y0 = y.min(); val y1 = y.max()
    Column { Txt(l.yl, T.small, pal.dim); Canvas(Modifier.fillMaxWidth().height(220.dp).clip(R20).background(p.sunk)) { val m = 16.dp.toPx(); fun px(v: Double) = (m + (v - x0) / (x1 - x0).coerceAtLeast(1e-9) * (size.width - 2 * m)).toFloat()
        fun py(v: Double) = (size.height - m - (v - y0) / (y1 - y0).coerceAtLeast(1e-9) * (size.height - 2 * m)).toFloat()
        x.indices.forEach { drawCircle(c.copy(alpha = .55f), 5.dp.toPx(), Offset(px(x[it]), py(y[it]))) }
        slope(x.toList(), y.toList())?.let { (b, a) -> drawLine(p.ink, Offset(px(x0), py((a + b * x0).coerceIn(y0, y1))), Offset(px(x1), py((a + b * x1).coerceIn(y0, y1))), 3.dp.toPx(), StrokeCap.Round) } }
        Txt(l.xl + ", lower to higher", T.small, pal.dim, Modifier.align(Alignment.End)) } }

class Cell(val text: String, val level: Int = 0, val bold: Boolean = false)
class TRow(val name: String, val cells: List<Cell>, val icon: androidx.compose.ui.graphics.vector.ImageVector? = iconFor(name), val color: Color? = null, val onClick: (() -> Unit)? = null)
/** Table with a fixed first column. Values sit on the progress colour they earned; slide sideways for more columns. */
@Composable
fun Grid(cols: List<String>, rows: List<TRow>, w: Dp = 78.dp) { val p = pal; val rowH = 42.dp; Panel(pad = 12.dp) { if (rows.isEmpty()) { Txt("Fills in as you log.", T.small, p.dim); return@Panel }
    Row { Column(Modifier.width(118.dp)) { Spacer(Modifier.height(34.dp)); rows.forEach { r -> Row(Modifier.height(rowH).then(if (r.onClick != null) Modifier.tap(R16, give = .95f, onClick = r.onClick) else Modifier), verticalAlignment = Alignment.CenterVertically) { if (r.icon != null) { Icon(r.icon, null, Modifier.size(17.dp), tint = r.color?.let { if (p.dark) lerp(it, Color.White, .32f) else it } ?: LocalTint.current ?: p.go); Spacer(Modifier.width(6.dp)) }; Txt(r.name, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), p.ink, max = 2) } } }
        Row(Modifier.horizontalScroll(rememberScrollState())) { cols.forEachIndexed { j, c -> Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.height(34.dp).padding(horizontal = 2.dp), Alignment.Center) { Txt(c, T.tiny, p.dim, max = 2, align = androidx.compose.ui.text.style.TextAlign.Center) }
            rows.forEach { r -> val x = r.cells.getOrNull(j) ?: Cell("–"); val t = tone(x.level); Box(Modifier.height(rowH).fillMaxWidth().padding(2.dp).clip(RoundedCornerShape(12.dp)).background(if (x.level > 0) t.soft else p.sunk).semantics(true) { spoken = "${tr(r.name)}, ${tr(c)}" }, Alignment.Center) { Txt(x.text, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), if (x.level > 0) t.text else if (x.text == "–") p.dim else p.ink, max = 1) } } } } } } } }

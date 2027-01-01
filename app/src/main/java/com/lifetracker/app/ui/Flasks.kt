package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The lab in glass: every experiment is a flask that fills up day by day. What is in it stays a secret until the last day, only how full it is can be seen.
 */

/** An answer, and the days with the change. Gold in the new look, pink in the older themes. */ val LAB_ON: Color get() = if (LINES.value != null) Old.cFFC94D else Old.cE0407E
/** The days without it. */ val LAB_OFF: Color get() = if (LINES.value != null) Old.c6F8FD6 else Old.c2F7DEB
val Organ.icon: ImageVector get() = when (this) { Organ.BRAIN -> Icons.Rounded.Psychology; Organ.EYES -> Icons.Rounded.Visibility; Organ.HEART -> Icons.Rounded.Favorite; Organ.LUNGS -> Icons.Rounded.Air; Organ.STOMACH -> Icons.Rounded.Restaurant; Organ.LEGS -> Icons.AutoMirrored.Rounded.DirectionsWalk; Organ.HANDS -> Icons.Rounded.PanTool }
/** The sign on the glass: where it begins, or what it watches. */ fun flaskIcon(t: Trial): ImageVector = (mechOf(t.what)?.from ?: organOf(t.metric)).icon

private const val FW = 64; private const val FH = 78
/** A round flask on a grid of 64 by 78. [fill] from 0 to 1. */
private fun DrawScope.glass(fill: Float, c: Color, rim: Color, inside: Color, ready: Boolean) { val g = max(1f, floor(min(size.width / FW, size.height / FH))); val o = Offset(floor((size.width - FW * g) / 2), floor((size.height - FH * g) / 2)); fun cell(x: Int, y: Int, w: Int, h: Int, k: Color) = drawRect(k, o + Offset(x * g, y * g), Size(w * g, h * g))
    val r = 29; val cy = 47; val cx = 32
    if (ready) drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .45f), Color.Transparent), o + Offset(cx * g, cy * g), 44 * g), 44 * g, o + Offset(cx * g, cy * g))
    fun half(y: Int, q: Int): Int { val d = y + .5f - cy; return if (abs(d) >= q) 0 else sqrt(q * q - d * d).roundToInt() }
    for (y in cy - r until cy + r) { val h = half(y, r); cell(cx - h, y, 2 * h, 1, rim) }; cell(23, 3, 18, 20, rim); cell(25, 3, 14, 20, inside)
    val top = cy + r - 2 - (fill.coerceIn(0f, 1f) * (2 * r - 4)).roundToInt(); for (y in cy - r + 2 until cy + r - 2) { val h = half(y, r - 2); if (h <= 0) continue; cell(cx - h, y, 2 * h, 1, inside); if (y >= top && fill > 0f) for (x in cx - h until cx + h) { val wave = top + if ((x / 5) % 2 == 0) 0 else 1; if (y >= wave) cell(x, y, 1, 1, if (y <= wave + 1) lerp(c, Color.White, .45f) else if (y > cy + r - 9) lerp(c, Color.Black, .22f) else c) } }
    // the neck is open towards the belly
    cell(25, 18, 14, 4, inside); if (fill > .03f) for ((x, y) in listOf(20 to 62, 41 to 66, 30 to 70, 46 to 56, 15 to 54)) if (y > top + 3) cell(x, y, 2, 2, lerp(c, Color.White, .55f))
    cell(19, 0, 26, 3, if (ready) lerp(c, Color.White, .3f) else rim); cell(13, 36, 2, 12, Color.White.copy(alpha = .55f)) }

/** One flask with its sign. */
@Composable fun Flask(fill: Float, c: Color, icon: ImageVector, m: Modifier, ready: Boolean = false, sign: Dp = 20.dp) { val k by grow(fill, 1100); val rim = if (pal.dark) Old.cBFD4FF else pal.dim; val inside = if (pal.dark) Hue.sunk else pal.sunk
    Box(m, Alignment.Center) { Canvas(Modifier.matchParentSize()) { glass(fill * k, c, rim, inside, ready) }; Box(Modifier.padding(top = sign * .9f).size(sign * 1.7f).clip(STEPPED_SMALL).background(if (pal.dark) Hue.page else pal.card), Alignment.Center) { Icon(icon, null, Modifier.size(sign), tint = pal.ink) } } }

/** What stands on the shelf. [state]: the line under it. */ private class Glass(val t: Trial, val fill: Float, val c: Color, val state: String, val ready: Boolean, val go: () -> Unit)
/** Answers that wait, then what is running, then what was answered lately. */
@Composable fun LabShelf(ctx: Ctx, run: Trial?, sealed: List<Trial>, board: List<LabRow>, show: (Trial) -> Unit, report: (Trial) -> Unit, here: () -> Unit, new: () -> Unit) { val today = ctx.today
    val l = sealed.map { Glass(it, 1f, LAB_ON, "ready", true) { show(it) } } + listOfNotNull(run?.let { Glass(it, ((today - it.start + 1f) / it.days).coerceIn(0f, 1f), LAB_OFF, if (today < it.start) "starts soon" else "day ${(today - it.start + 1).coerceAtMost(it.days)} of ${it.days}", false, here) }) + board.sortedByDescending { it.trial.start }.take(6).map { Glass(it.trial, 1f, it.mark.c, it.mark.label, false) { report(it.trial) } }
    Column(Modifier.rise().fillMaxWidth()) { Txt(listOfNotNull(if (run != null) "1 running" else null, if (sealed.size == 1) "1 answer ready" else if (sealed.isNotEmpty()) "${sealed.size} answers ready" else null, if (board.isNotEmpty()) (if (board.size == 1) "1 answered" else "${board.size} answered") else null).joinToString(", ") { tr(it) }.ifEmpty { tr("Nothing is running yet") }, T.body, pal.dim, Modifier.padding(start = 6.dp, bottom = 10.dp), raw = true)
        BoxWithConstraints(Modifier.fillMaxWidth()) { val each = max(maxWidth / 3, 118.dp); Row(Modifier.horizontalScroll(rememberScrollState())) { if (l.isEmpty()) Glass(Trial("", "", "", 0, seed = 0), 0f, LAB_OFF, "", false, new).let { q -> One(ctx, q, each, true) } else l.forEach { One(ctx, it, each, false) } }
            Box(Modifier.padding(top = 128.dp).fillMaxWidth().height(CELL * 2).background(if (pal.dark) Old.c3A4378 else pal.line)) } } }
@Composable private fun One(ctx: Ctx, q: Glass, w: Dp, empty: Boolean) = Column(Modifier.width(w).tap(R20, give = .96f, onClick = q.go).semantics(true) { role = Role.Button }.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Flask(q.fill, q.c, if (empty) Icons.Rounded.Add else flaskIcon(q.t), Modifier.size(110.dp, 128.dp), q.ready)
    Spacer(Modifier.height(10.dp)); if (empty) Txt("Ask a question", T.h3, align = TextAlign.Center) else { Txt(q.t.what, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), pal.ink, max = 2, align = TextAlign.Center); Txt("for ${metricName(ctx, q.t.metric).lowercase()}", T.small, pal.dim, max = 1, align = TextAlign.Center); Txt(q.state, T.small, if (q.ready) (if (pal.dark) q.c else pal.ink) else pal.dim, max = 2, align = TextAlign.Center) } }

/** An answer waits behind a seal. */
@Composable fun SealCard(ctx: Ctx, t: Trial, open: () -> Unit) { val c = if (pal.dark) LAB_ON else pal.go; Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).border(2.dp, c, R28).padding(16.dp), Arrangement.spacedBy(4.dp)) { Txt("Your answer is ready", T.h3, c); Txt(t.what, T.h2, raw = true); Txt("${t.days} days went into this.", T.small, pal.dim); BigButton("Break the seal", if (pal.dark) LAB_ON else pal.btn, if (pal.dark) Hue.onBtn else Color.White, Modifier.padding(top = 8.dp), Icons.Rounded.MarkEmailUnread, onClick = open) } }

/** Every day of the plan as a block: with it, without it, left out, or still to come. Days to come stay a secret. A light dot means the day has a value. */
@Composable fun TrialDays(ctx: Ctx, x: Trial, m: Modifier = Modifier) { val seen = remember(ctx.snap, x) { ctx.e.labPoints(x).map { it.day }.toSet() }; val p = pal; val on = LAB_ON; val off = LAB_OFF; val per = if (x.days % 7 == 0) 14 else 10; val rows = ceil(x.days / per.toFloat()).toInt(); val g by grow(x.id, 1100); val now = ctx.today; val say = tr("Day ${(now - x.start + 1).coerceIn(1, x.days)} of ${x.days}")
    Canvas(m.fillMaxWidth().height(CELL * (rows * 15 - 3)).semantics { contentDescription = say }) { val u = grid(); val w = floor((size.width - (per - 1) * 3 * u) / per); for (i in 0 until x.days) { if (i > x.days * g) break; val d = x.start + i; val o = Offset(i % per * (w + 3 * u), i / per * 15 * u); val c = if (d > now) p.line else if (x.on(d) == true) on else off; val miss = d in x.missed
            if (miss) { drawRect(c.copy(alpha = .45f), o + Offset(0f, 9 * u), Size(w, 3 * u)) } else drawRect(c, o, Size(w, 12 * u)); if (d == now) { drawRect(p.ink, o - Offset(0f, 0f), Size(w, 2 * u)); drawRect(p.ink, o + Offset(0f, 10 * u), Size(w, 2 * u)) }; if (d in seen && !miss) drawRect(Hue.page, o + Offset(floor((w - 3 * u) / 2 / u) * u, 5 * u), Size(3 * u, 3 * u)) } } }

/** Every day as a dot above its value, with it on top and without it below. The line is the average. */
fun DrawScope.dots(r: LabReport, k: Float, tm: TextMeasurer, ink: Color, say: (Double) -> String, style: Triple<androidx.compose.ui.text.TextStyle, androidx.compose.ui.text.TextStyle, androidx.compose.ui.text.TextStyle>) { val all = r.points.map { it.value }; val pad = max(1e-6, (all.max() - all.min()) * .08); val lo = all.min() - pad; val hi = all.max() + pad; val g = grid(); val n = 26; val left = 0f; val cw = (size.width - left) / n; val (h3, h2, small) = style
    fun put(s: String, st: androidx.compose.ui.text.TextStyle, c: Color, x: Float, y: Float, side: Float = 0f) { val t = tm.said(s, st.copy(color = c)); words(t, x, y, side) }
    listOf(true, false).forEachIndexed { row, on -> val c = if (on) LAB_ON else LAB_OFF; val v = r.points.filter { it.on == on }.map { it.value }; val base = size.height * (if (row == 0) .46f else .93f); val high = size.height * .46f - 48 * density; val bins = IntArray(n); val most = (0 until n).maxOf { b -> v.count { ((it - lo) / (hi - lo) * n).toInt().coerceIn(0, n - 1) == b } }.coerceAtLeast(1); val z = min(min(cw - g, 7 * g), high / most - g).coerceAtLeast(2f)
        v.forEachIndexed { i, q -> val b = ((q - lo) / (hi - lo) * n).toInt().coerceIn(0, n - 1); val f = (k * 1.8f - i.toFloat() / v.size).coerceIn(0f, 1f); val y = base - g - (bins[b]++ + 1) * (z + g); if (f > 0) drawRect(c.copy(alpha = f), Offset(left + b * cw + (cw - z) / 2, y - (1 - f) * 60 * density), Size(z, z)) }
        drawRect(ink.copy(alpha = .3f), Offset(0f, base), Size(size.width, g)); val m = if (on) r.on else r.off; val at = ((m - lo) / (hi - lo)).toFloat() * size.width; val a = ((k - .5f) * 2).coerceIn(0f, 1f); drawRect(ink.copy(alpha = a), Offset(at - g / 2, base - high), Size(1.5f * g, high)); put(if (on) "Did it" else "Left it out", h3, ink, 0f, base - high - 40 * density); put(say(m), h2, c.copy(alpha = a), at, base - high - 22 * density, .5f) } }
private fun DrawScope.words(t: androidx.compose.ui.text.TextLayoutResult, x: Float, y: Float, side: Float) { drawText(t, topLeft = Offset((x - t.size.width * side).coerceIn(0f, max(0f, size.width - t.size.width)), y)) }

/** How it could work, as a chain of small pictures: what you do, where it begins, where it ends, and the number you watch. */
@Composable fun Chain(ctx: Ctx, what: String, metric: String) { val x = mechOf(what); val from = x?.from ?: organOf(metric); val to = x?.to ?: organOf(metric); val l = listOf(Icons.Rounded.Science to what) + (x?.steps ?: emptyList()).mapIndexed { i, s -> (if (i == 0) from else to).icon to s } + ((iconFor(metricName(ctx, metric)) ?: Icons.AutoMirrored.Rounded.ShowChart) to metricName(ctx, metric)); val p = pal
    Column(Modifier.padding(top = 12.dp)) { l.forEachIndexed { i, (icon, s) -> val end = i == l.size - 1; val c = if (i == 0) LAB_ON else if (end) LEVELS[5] else p.line; Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) { Column(Modifier.width(44.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(44.dp).clip(STEPPED_CARD).background(p.sunk).border(2.dp, c, STEPPED_CARD), Alignment.Center) { Icon(icon, null, Modifier.size(24.dp), tint = p.ink) }; if (!end) Box(Modifier.weight(1f).width(CELL * 2).heightIn(min = 14.dp).background(p.line)) }
                Txt(s, if (i == 0 || end) T.h3 else T.body, m = Modifier.weight(1f).padding(start = 14.dp, top = 11.dp, bottom = if (end) 0.dp else 14.dp), raw = i == 0) } } } }

package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The building blocks of the new look: one grid for edges, bars, dials and lines. Text stays smooth, everything around it is made of blocks.
 */

/** One step of the grid: 1.6 points, rounded to whole pixels of the screen so that every edge is sharp. */
val CELL = 1.6.dp
fun Density.grid(n: Int = 1) = max(1, CELL.toPx().roundToInt()) * n.toFloat()
/** Good news in this theme, and what is missing. Both never come alone: good has a tick or a plus, missing has the word "Add". */
val good: Color @Composable get() = if (NOCOLOUR.value > 0) pal.ink else if (pal.dark) Hue.good else Hue.goodDay
val miss: Color @Composable get() = if (NOCOLOUR.value > 0) pal.ink else if (pal.dark) Hue.miss else Hue.missDay

/** A card: stepped corners, one quiet line around it, one thing in it. */
@Composable fun Block(m: Modifier = Modifier, pad: Dp = 16.dp, say: String? = null, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Column((if (onClick != null) m.tap(R28, give = .98f, onClick = onClick).semantics(true) { role = Role.Button; if (say != null) onClick(tr(say), null) } else m.clip(R28)).background(pal.card).border(1.dp, pal.line, R28).padding(pad), content = content)

/** A bar made of blocks. How many are lit is worked out in [blocks], the same for every bar. */
@Composable fun BlockBar(p: Double, c: Color, m: Modifier = Modifier, bg: Color = pal.line, h: Dp = 12.dp, mark: Double? = null) { val k by grow(); val ink = pal.ink
    Canvas(m.fillMaxWidth().height(h)) { val g = grid(); val one = 5 * g; val step = 6 * g; val n = ((size.width + g) / step).toInt().coerceAtLeast(1); val on = blocks(p * k.coerceIn(0f, 1f), n).let { if (k >= 1f) blocks(p, n) else it }; for (i in 0 until n) drawRect(if (i < on) c else bg, Offset(i * step, 0f), Size(one, size.height)); if (mark != null) { val i = (mark.coerceIn(0.0, 1.0) * n).toInt().coerceAtMost(n - 1); drawRect(ink, Offset(i * step - g, 0f), Size(g, size.height)) } } }

/** A ring of blocks around a value, like an instrument. It is always named underneath, because a colour alone says nothing. */
@Composable fun Dial(x: Gauge, size: Dp, m: Modifier = Modifier, onClick: () -> Unit) { val line = pal.line; val card = pal.card; val c = x.cat.line; val k by grow(x.stat); val add = x.known == Known.MISSING; val say = tr(x.name) + ", " + when (x.known) { Known.IN -> tr(x.text); Known.MISSING -> tr("not in yet. Opens the log"); Known.LATER -> tr("not in yet") }
    Column(m.tap(R20, give = .95f, onClick = onClick).clearAndSetSemantics { contentDescription = say; role = Role.Button; onClick { onClick(); true } }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).drawBehind { val g = floor(this.size.minDimension / 50f).coerceAtLeast(1f); val r = 25; val o = Offset((this.size.width - 50 * g) / 2, (this.size.height - 50 * g) / 2); disc(o, r, g, line); disc(Offset(o.x + 2 * g, o.y + 2 * g), r - 2, g, card)
            val on = blocks(x.part * k, 17).let { if (k >= 1f) blocks(x.part, 17) else it }; for (i in 0..16) { val a = (-120 + 15 * i) * PI / 180; drawRect(if (i < on) c else line, Offset(o.x + ((25 + sin(a) * 20).roundToInt() - 1) * g, o.y + ((25 - cos(a) * 20).roundToInt() - 1) * g), Size(3 * g, 3 * g)) } }, Alignment.Center) {
            Fit(if (add) "Add" else if (x.known == Known.LATER) "–" else x.text, T.h3, if (add) miss else if (x.known == Known.LATER) pal.dim else pal.ink, Modifier.widthIn(max = size * .66f)) }
        Txt(x.name, T.small, pal.dim, Modifier.padding(top = 4.dp), max = 1) } }
/** A round plate in rows of the grid: [r] steps in radius, one step is [g] pixels. */
private fun DrawScope.disc(o: Offset, r: Int, g: Float, c: Color) { for (y in 0 until 2 * r) { val d = y + .5f - r; val w = sqrt(r * r - d * d).roundToInt(); drawRect(c, Offset(o.x + (r - w) * g, o.y + y * g), Size(2 * w * g, g)) } }

/** Done, as a block with a tick, or an empty block. */
@Composable fun TickBlock(on: Boolean, size: Dp = 20.dp) { val c = if (on) good else pal.line; Box(Modifier.size(size).clip(STEPPED_SMALL).background(c), Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, Modifier.size(size), tint = pal.card) } }
/** A word with the sign that belongs to good news. */
@Composable fun GoodWord(s: String, m: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = T.h3) = Row(m, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { TickBlock(true, 16.dp); Txt(s, style, good, max = 1) }

/** Days as blocks in rows of seven: which are over, and how many there will be. */
@Composable fun DayBlocks(done: Int, all: Int, c: Color, m: Modifier = Modifier, per: Int = 7, rows: Int = 4) { val line = pal.line; val n = min(all, per * rows); val on = if (all <= n) done else blocks(done.toDouble() / all, n); val high = ceil(n / per.toFloat()).toInt().coerceAtLeast(1); Canvas(m.fillMaxWidth().height(CELL * (high * 8 - 2))) { val g = grid(); val w = floor((size.width - (per - 1) * 3 * g) / per); for (i in 0 until n) drawRect(if (i < on) c else line, Offset((i % per) * (w + 3 * g), (i / per) * 8 * g), Size(w, 6 * g)) } }

/** Bars that stand side by side, the last third in full colour. */
@Composable fun StepBars(v: List<Double>, c: Color, m: Modifier = Modifier) { val line = pal.line; if (v.isEmpty()) return; val lo = v.min(); val hi = v.max(); Canvas(m) { val g = grid(); val step = floor(size.width / v.size); val from = v.size - max(1, v.size / 3); v.forEachIndexed { i, x -> val q = if (hi - lo < 1e-9) .6 else .25 + .75 * (x - lo) / (hi - lo); val h = (floor(size.height * q / g) * g).toFloat(); drawRect(if (i >= from) c else line, Offset(i * step, size.height - h), Size(step - 2 * g, h)) } } }

/** The way to the goal: start, the named places on the way, the end, and the ship. [at] from 0 to 1. */
@Composable fun RouteLine(at: Float, stops: List<Float>, m: Modifier = Modifier, say: String = "") { val line = pal.line; val c = pal.go; val ink = pal.ink; val k by grow(at, 1200); val text = tr(say)
    Canvas(m.fillMaxWidth().height(CELL * 11).semantics { contentDescription = text }) { val g = grid(); val y = floor(size.height / 2 / g) * g; val w = size.width; val x = floor(w * at.coerceIn(0f, 1f) * k / g) * g; drawRect(line, Offset(0f, y - g), Size(w, 2 * g)); drawRect(c, Offset(0f, y - g), Size(x, 2 * g)); for (s in (listOf(0f) + stops + 1f).distinct()) { val q = (floor((w - 5 * g) * s / g) * g); drawRect(if (q <= x) c else line, Offset(q, y - 2.5f * g), Size(5 * g, 5 * g)) }
        val s = min(x, w - 9 * g); for (i in 0 until 9) { val h = (9 - i).let { if (it % 2 == 0) it - 1 else it }; drawRect(ink, Offset(s + i * g, y - h * g / 2), Size(g, h * g)) } } }

/** Ends of bars in charts: square, and round only in the calm versions. */ fun corner(r: Float) = if (SMOOTH.value) CornerRadius(r) else CornerRadius.Zero
/** Small fields, such as the days of a calendar. */ val TINY: Shape get() = if (SMOOTH.value) androidx.compose.foundation.shape.RoundedCornerShape(6.dp) else STEPPED_SMALL
/** The ground of a card in a colour of its own: the raised blue of the new look, and in the older themes the sweep they always had. */
fun ground(l: List<Color>, sweep: (List<Color>) -> Brush): Brush = if (LINES.value != null) SolidColor(Hue.sunk) else sweep(l)

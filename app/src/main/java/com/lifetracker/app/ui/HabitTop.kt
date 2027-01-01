package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * Every habit is a planet. It grows with the days in a row, and while it still waits today it is only an outline.
 */

/** The colour of a habit: the same everywhere, by its place in the list. */
@Composable fun habitTint(i: Int): Color = listOf(Cat.PROD, Cat.NUTR, Cat.FIN, Cat.HEALTH, Cat.HABITS, Cat.MOOD, Cat.SCREEN)[i % 7].line
/** How large a planet is after so many days in a row, in steps of the grid across. */ fun planetSize(run: Int) = (10 + 5 * ln(1.0 + max(0, run))).roundToInt().coerceAtMost(34)
/** A small planet in one colour, lit from the upper left. */
fun orbPixels(n: Int, c: Int): IntArray { val o = IntArray(n * n); val r = n / 2f; for (y in 0 until n) for (x in 0 until n) { val u = (x + .5f - r) / r; val v = (y + .5f - r) / r; val q = u * u + v * v; if (q > 1f) continue; val l = -u * .50f - v * .52f + sqrt(1 - q) * .69f; val k = l + mesh(x, y) * .22f; o[y * n + x] = shade(c, if (k > .82f) .62f else if (k > .52f) .22f else if (k > .20f) -.12f else if (k > -.10f) -.42f else -.64f) }; return o }

/** All of today's habits side by side. A touch on one ticks it. */
@Composable fun Planets(ctx: Ctx, hs: List<Int>, m: Modifier = Modifier) { val e = ctx.e; val l = ctx.store.day(ctx.today); val due = ctx.data.habitsDue(ctx.today); val line = pal.line; val wait = miss; val many = hs.size > 7
    Row(m.fillMaxWidth().then(if (many) Modifier.horizontalScroll(rememberScrollState()) else Modifier).drawBehind { val g = grid(); drawRect(line, Offset(0f, CELL.toPx() * 21), Size(size.width, g)) }) { hs.forEachIndexed { i, h -> val on = h in l.habits; val run = e.habitNow(h); val c = habitTint(i); val off = h !in due; val n = planetSize(run); val name = ctx.data.habitName(h, ctx.today); val say = tr("$name, $run days in a row") + ", " + tr(if (on) "done" else if (off) "day off" else "still to do")
        Column((if (many) Modifier.width(62.dp) else Modifier.weight(1f)).clearAndSetSemantics { contentDescription = say; selected = on; role = Role.Checkbox; onClick { tick(ctx, h); true } }.tap(R16, give = .9f) { tick(ctx, h) }, horizontalAlignment = Alignment.CenterHorizontally) {
            val pic = remember(n, c) { pixelPicture(orbPixels(n, c.toArgb()), n, n) }; val ground = pal.map
            Canvas(Modifier.size(CELL * 42)) { val g = grid(); val o = Offset(floor((size.width - n * g) / 2), floor((size.height - n * g) / 2)); if (on) drawImage(pic, dstOffset = IntOffset(o.x.toInt(), o.y.toInt()), dstSize = IntSize((n * g).toInt(), (n * g).toInt()), filterQuality = FilterQuality.None) else { val r = n / 2f; for (y in 0 until n) for (x in 0 until n) { val q = hypot(x + .5f - r, y + .5f - r); if (q <= r) drawRect(if (q > r - 1.3f) (if (off) line else wait) else ground, Offset(o.x + x * g, o.y + y * g), Size(g + .5f, g + .5f)) } } }
            Txt("$run", T.h3, if (on) pal.ink else if (off) pal.dim else wait, raw = true) } } } }
private fun tick(ctx: Ctx, h: Int) = ctx.log(ctx.today) { it.copy(habits = if (h in it.habits) it.habits - h else it.habits + h) }

/** One habit: a tick for today, its name, and the last two weeks. */
@Composable fun HabitRow(ctx: Ctx, h: Int, i: Int) { val e = ctx.e; val on = h in ctx.store.day(ctx.today).habits; val off = h !in ctx.data.habitsDue(ctx.today); val c = habitTint(i); val name = ctx.data.habitName(h, ctx.today); val run = e.habitNow(h); val best = e.habitBest(h); val wait = !on && !off; val empty = pal.line; val from = e.ti - 13; val big = bigText(); val rest = pal.sunk
    Row(Modifier.fillMaxWidth().clip(R20).background(pal.card).border(1.dp, if (wait) miss.copy(alpha = .55f) else pal.line, R20).tap(R20, give = .98f) { tick(ctx, h) }.semantics(true) { selected = on; role = Role.Checkbox }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(44.dp).clip(R16).background(if (on) c else pal.sunk), Alignment.Center) { Icon(if (on) Icons.Rounded.Check else iconFor(name) ?: Icons.Rounded.Grade, tr(if (on) "Done" else "Not yet"), Modifier.size(26.dp), tint = if (on) onto(c) else if (wait) miss else pal.dim) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(name, T.h3, max = 2, raw = true); Txt(if (off) "day off today" else if (on) "$run ${if (run == 1) "day" else "days"} in a row" else if (best > 0) "still to do, best $best" else "still to do", T.small, if (wait) miss else pal.dim, max = 2) }
        if (!big) Canvas(Modifier.size(CELL * 69, CELL * 12)) { val g = grid(); for (k in 0..13) { val d = from + k; val x = k * 5 * g; drawRect(if (d in 0 until e.n && e.habitDone[h][d]) c else if (d in 0 until e.n && e.paused[d]) rest else empty, Offset(x, 0f), Size(4 * g, size.height)) } } } }

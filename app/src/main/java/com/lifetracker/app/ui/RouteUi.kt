package com.lifetracker.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** What the ship has passed, with the day, and how far the next thing is. What it is stays a surprise. */
@Composable fun RouteCard(g: Campaign) { val l = remember(g) { route(g) }; val seen = l.filter { it.day != null }; val next = l.firstOrNull { it.day == null }; if (seen.isEmpty() && next == null) return; var all by remember { mutableStateOf(false) }; val here = g.ground * g.c.goal.km; val line = pal.line; val hot = pal.go; val ink = pal.ink
    Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.Bottom) { Txt("What you've passed", T.h2, m = Modifier.weight(1f)); Txt("${seen.size} of ${l.size}", T.small, pal.dim) }; Spacer(Modifier.height(10.dp))
        @Composable fun stop(dot: Color, full: Boolean, top: String, text: String, last: Boolean, dim: Boolean) = Row(Modifier.fillMaxWidth().semantics(true) {}.drawBehind { if (!last) drawLine(line, Offset(5.dp.toPx(), 14.dp.toPx()), Offset(5.dp.toPx(), size.height + 6.dp.toPx()), 1.5.dp.toPx()) }.padding(bottom = 14.dp)) { Box(Modifier.padding(top = 5.dp).size(10.dp).then(if (full) Modifier.background(dot, CircleShape) else Modifier.border(1.5.dp, dot, CircleShape))); Column(Modifier.padding(start = 14.dp)) { Txt(top, T.small, pal.dim); Txt(text, T.body, if (dim) pal.dim else pal.ink) } }
        if (next != null) stop(hot, false, "in ${way(next.km - here)}", "Something worth looking at", seen.isEmpty(), true)
        val show = seen.reversed().let { if (all) it else it.take(4) }; show.forEachIndexed { i, s -> stop(ink, true, "${Fmt.dm(s.day!!)}, ${way(s.km)} from home", s.text, i == show.size - 1, false) }
        if (seen.size > 4) BigButton(if (all) "Show less" else "Show all", pal.sunk, pal.ink, icon = null) { all = !all } } }
/** All things there are to see, on every flight together. */
@Composable fun SightsCard(ctx: Ctx) { val m = remember(ctx.snap) { sights(ctx.snap) }; Panel(pad = 16.dp) { Txt("Sights", T.h2); Txt("What you've seen from the window, on all flights together", T.small, pal.dim); m.forEach { (g, v) -> Row(Modifier.padding(top = 12.dp)) { Txt(when (g) { Goal.ORBIT -> "On the way to orbit"; Goal.MOON -> "On the way to the Moon"; Goal.MARS -> "On the way to Mars" }, T.body, m = Modifier.weight(1f)); Txt("${v.first} of ${v.second}", T.h3) }; Bar(v.first / v.second.toDouble().coerceAtLeast(1.0), pal.go, Modifier.padding(top = 6.dp), h = 5.dp) } } }

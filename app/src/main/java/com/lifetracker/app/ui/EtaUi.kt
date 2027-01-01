package com.lifetracker.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

// ---------- when a goal will be reached ----------

private fun etaValue(x: Eta, v: Double): String { val g = GOALS.firstOrNull { it.key == x.key }; return when { !v.ok -> "–"; x.key.startsWith("pot:") -> "${Fmt.n0(v)} lei"; x.key == G.BED || x.key == G.WAKE -> Fmt.clock(v); g?.kind == "h" -> Fmt.dur(v); else -> Fmt.trim(v) + if (g?.unit == "%") "%" else if (g == null || g.unit == "of 10") "" else " ${g.unit}" } }
private fun etaLevel(x: Eta) = when (x.state) { Eta.State.REACHED -> 5; Eta.State.AWAY -> 1; Eta.State.DATED -> if (x.behind) 2 else 5; else -> 0 }

/** One goal: the date, how sure it is, and a line from today to the slow end. */
@Composable fun EtaBody(ctx: Ctx, x: Eta, named: Boolean = true) { val lv = etaLevel(x); val c = x.cat?.mark ?: pal.go
    Column(Modifier.fillMaxWidth()) {
        if (named) Row(verticalAlignment = Alignment.CenterVertically) { Icon(iconFor(x.name) ?: Icons.Rounded.Flag, null, Modifier.size(20.dp), tint = c); Txt(x.name, T.h3, pal.dim, Modifier.weight(1f).padding(start = 8.dp), 1) }
        Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) { Txt(x.title, T.h2, if (lv > 0) tone(lv).text else pal.ink, Modifier.weight(1f)); if (x.chance.ok && x.state != Eta.State.REACHED && x.by != null) LevelTag("${Fmt.pct(x.chance.coerceIn(.01, .99))} by ${Fmt.dm(x.by)}", if (x.chance >= .7) 5 else if (x.chance >= .4) 3 else 2, T.small, "") }
        if (x.state == Eta.State.DATED) EtaBar(ctx.today, x, c)
        if (x.text.isNotEmpty()) Txt(x.text, T.small, pal.dim, Modifier.padding(top = 2.dp))
        if (x.now.ok) Txt(if (x.key.startsWith("pot:")) "${etaValue(x, x.now)} of ${etaValue(x, x.goal)}" else if (x.key == G.RUN) "${etaValue(x, x.now)} of ${etaValue(x, x.goal)} this month" else "Now about ${etaValue(x, x.now)}, goal ${etaValue(x, x.goal)}", T.small, pal.dim)
        if (x.need.isNotEmpty()) Txt(x.need, T.small, if (x.behind) tone(2).text else pal.dim)
    } }

@Composable private fun EtaBar(today: Int, x: Eta, c: Color) { val rail = pal.line; val ink = pal.ink; val a = x.early!! - today; val b = x.likely!! - today; val z = x.late?.let { it - today }; val far = max(z ?: (b * 2), (x.by ?: today) - today).coerceAtLeast(b + 1).toFloat(); val g by grow(x.likely)
    Canvas(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(16.dp).semantics { spoken = x.title }) { val y = center.y; val w = size.width - 16.dp.toPx(); val o = 8.dp.toPx(); fun at(d: Float) = o + w * (d / far).coerceIn(0f, 1f) * g
        val u = grid(); val n = ((w + u) / (6 * u)).toInt(); val lo = at(a.toFloat()); val hi = at(z?.toFloat() ?: far); for (i in 0 until n) { val k = o + i * 6 * u; val m = k + 2.5f * u; drawRect(if (m in lo..hi) c.copy(alpha = .45f) else rail, Offset(k, y - 4 * u), Size(5 * u, 8 * u)) }
        x.by?.let { val k = at((it - today).toFloat()); drawRect(ink, Offset(k - u, 0f), Size(2 * u, size.height)) }; val k = at(b.toFloat()); drawRect(ink, Offset(k - 4 * u, y - 5 * u), Size(8 * u, 10 * u)); drawRect(c, Offset(k - 2 * u, y - 3 * u), Size(4 * u, 6 * u)) } }

/** Every goal that has something to say, nearest first. */
@Composable fun EtaPanel(ctx: Ctx, cat: Cat? = null) { val l = remember(ctx.snap, cat) { ctx.snap.w.eta.all.filter { (cat == null || it.cat == cat) && it.state != Eta.State.FEW && it.state != Eta.State.FLAT && (it.state != Eta.State.REACHED || it.key == G.RUN || it.key == G.WEIGHT) } }; if (l.isEmpty()) return; var all by remember { mutableStateOf(false) }
    Panel { Row(verticalAlignment = Alignment.CenterVertically) { Txt("When you'll get there", T.h2, m = Modifier.weight(1f)); InfoDot("Goal dates") }; Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(20.dp)) { l.take(if (all) 30 else 3).forEach { EtaBody(ctx, it) } }; if (l.size > 3) { Spacer(Modifier.height(12.dp)); Pill(if (all) "Show fewer" else "Show all ${l.size}", icon = if (all) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore, m = Modifier.fillMaxWidth()) { all = !all } } } }

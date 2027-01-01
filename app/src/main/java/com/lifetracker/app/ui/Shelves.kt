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
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * Awards on shelves, one for each topic: what you have stands in front, and under it what comes next. What is close comes first.
 */

/** A board things stand on. */
@Composable fun Plank(m: Modifier = Modifier) { val top = Old.c8A5A35; val low = Old.c6B4A3A; Canvas(m.fillMaxWidth().height(CELL * 4)) { val g = grid(); drawRect(top, size = Size(size.width, 2 * g)); drawRect(low, Offset(0f, 2 * g), Size(size.width, size.height - 2 * g)) } }

/** One topic. [next]: the closest one that is still open, and how far it is. */
class Topic(val name: String, val stand: List<Feat>, val got: Int, val all: Int, val next: Pair<Feat, Int>?)
/** The shelves, those with the most on them first. On each the latest ones stand in front, then the next to get. Hidden ones stay a question mark. */
fun topics(all: List<Feat>, got: Map<String, Int>, d: Deeds, per: Int = 5): List<Topic> = all.groupBy { it.group }.map { (n, l) -> val have = l.filter { it.id in got }.sortedByDescending { got[it.id] }; val open = l.filter { it.id !in got }; val near = open.filter { it.need > 1 && !it.hidden }.map { it to runCatching { it.have(d) }.getOrDefault(0) }.filter { it.second in 1 until it.first.need }.maxByOrNull { it.second.toDouble() / it.first.need }
    val rest = (listOfNotNull(near?.first) + open.sortedWith(compareBy({ it.hidden }, { it.rarity }))).distinct(); Topic(n, have.take(per) + rest.take((per - have.size).coerceAtLeast(0)), have.size, l.size, near) }.sortedByDescending { it.got }

/** The head of the page: how many, and of which kind. */
@Composable fun AwardsHead(got: Map<String, Int>, all: List<Feat>, wait: Int) { val w = Hue.ink; val dim = Hue.dim; val star = remember { FEATS.first { it.rarity == Rarity.LEGENDARY } }
    Column(Modifier.rise().fillMaxWidth().clip(R28).background(Brush.verticalGradient(Hue.sky)).border(1.dp, Hue.line, R28).drawBehind { stars(0f, 50) }.padding(20.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Count(got.size.toDouble(), T.giant, w); Txt("of ${all.size}", T.h3, dim) }; Medal(star, true, 92.dp) }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(6.dp)) { Rarity.entries.reversed().forEach { r -> val t = all.filter { it.rarity == r }; Column(Modifier.weight(1f)) { Box(Modifier.size(12.dp, 6.dp).background(lerp(r.c, Color.White, .25f))); Txt("${t.count { it.id in got }}/${t.size}", T.small, w, max = 1, raw = true); Fit(r.label, T.tiny, dim) } } }
        if (wait > 0) Row(Modifier.padding(top = 16.dp).fillMaxWidth().clip(R20).background(Hue.sunk).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CardGiftcard, null, Modifier.pop(wait).size(28.dp), tint = w); Txt(if (wait == 1) "One more is wrapped and waiting" else "$wait more are wrapped and waiting. A few open each week.", T.h3, w, Modifier.padding(start = 12.dp)) } } }

/** The closest ones: the first one large, the others as lines. */
@Composable fun NearlyThere(near: List<Pair<Feat, Int>>, pick: (Feat) -> Unit) { val (f, n) = near.first(); val c = if (pal.dark) LAB_ON else pal.go
    Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).border(2.dp, c, R28).padding(16.dp)) { Column(Modifier.fillMaxWidth().tap(R20, give = .98f) { pick(f) }.semantics(true) { role = Role.Button }) { Row { Txt("Almost there", T.small, c, Modifier.weight(1f), 1); Txt("${Fmt.n0((f.need - n).toDouble())} to go", T.small, pal.dim, max = 1) }; Txt(f.name, T.h2, m = Modifier.padding(top = 4.dp)); Txt(f.how, T.body, pal.dim, Modifier.padding(bottom = 8.dp)); BlockBar(n.toDouble() / f.need, c); Txt("${Fmt.n0(n.toDouble())} of ${Fmt.n0(f.need.toDouble())}", T.small, pal.dim, Modifier.padding(top = 6.dp)) }
        near.drop(1).forEach { (x, k) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).tap(R20, give = .97f) { pick(x) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Medal(x, false, 46.dp, k.toDouble() / x.need); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(x.how, T.h3); BlockBar(k.toDouble() / x.need, if (pal.dark) lerp(x.rarity.c, Color.White, .3f) else x.rarity.c, h = 8.dp) }; Txt("${Fmt.n0(k.toDouble())}/${Fmt.n0(x.need.toDouble())}", T.small, pal.dim, Modifier.padding(start = 12.dp)) } } } }

/** One shelf with its name, its board and what comes next. */
@Composable fun TopicShelf(t: Topic, got: Map<String, Int>, pick: (Feat) -> Unit, all: () -> Unit) = Column(Modifier.fillMaxWidth()) {
    Row(Modifier.fillMaxWidth().tap(R16, give = .98f, onClick = all).semantics(true) { role = Role.Button }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t.name, T.h3, m = Modifier.weight(1f), max = 1); Txt("${t.got} of ${t.all}", T.small, pal.dim, max = 1); Txt("all", T.h3, pal.go, Modifier.padding(start = 12.dp), 1); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) }
    Row(Modifier.fillMaxWidth()) { t.stand.forEach { f -> val g = f.id in got; val near = t.next?.takeIf { it.first.id == f.id }; Box(Modifier.weight(1f).tap(R20, give = .92f) { pick(f) }.semantics(true) { spoken = if (g) "${f.name}, ${f.rarity.label}, earned" else "${f.name}, ${f.rarity.label}, not earned"; role = Role.Button }.padding(top = 4.dp), Alignment.BottomCenter) { Medal(f, g, 54.dp, near?.let { it.second.toDouble() / f.need } ?: 0.0, g) } }; repeat((5 - t.stand.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) } }
    Plank(); t.next?.let { (f, n) -> Txt("Next: ${tr(f.name)}, ${Fmt.n0(n.toDouble())} of ${Fmt.n0(f.need.toDouble())}", T.small, pal.dim, Modifier.padding(horizontal = 6.dp, vertical = 6.dp), 2) } }

/** One award: its coin with rays, its joke, and the day it came from. */
@Composable fun AwardShow(ctx: Ctx, f: Feat, got: Int?, have: Int, open: (Int) -> Unit) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { val c = f.rarity.c
    Box(Modifier.fillMaxWidth().height(230.dp).clip(R28).background(Brush.verticalGradient(Hue.sky)).border(1.dp, Hue.line, R28).drawBehind { stars(0f, 50); if (got != null) { val g = grid(); for (i in 0 until 28) { val a = i * 6.2832f / 28; val from = 88.dp.toPx(); val to = from + (if (i % 2 == 0) 34 else 18).dp.toPx(); var r = from; while (r < to) { drawRect(lerp(c, Color.White, .35f).copy(alpha = .8f - .6f * (r - from) / (to - from)), Offset(floor((center.x + cos(a) * r) / g) * g, floor((center.y + sin(a) * r) / g) * g), Size(g, g)); r += 2 * g } } } }, Alignment.Center) { Medal(f, got != null, 150.dp, have.toDouble() / f.need) }
    Spacer(Modifier.height(12.dp)); LevelTag(f.rarity.label, 0); Txt(if (got == null && f.hidden) "Something unusual unlocks this one. No spoilers." else f.how, T.h3, m = Modifier.padding(top = 12.dp), align = TextAlign.Center)
    if (got != null) { Txt(f.joke, T.h2, m = Modifier.padding(top = 12.dp), align = TextAlign.Center); val e = ctx.e; val i = e.idx(got); val l = if (i !in 0 until e.n) emptyList() else listOf(S.LIFE, S.SLEEP, S.MOOD, S.STEPS).filter { (it.cat == null || it.cat in ctx.cats) && (it != S.LIFE || ctx.store.pref("words") != "1") && e[it][i].ok }.map { it to Fmt.stat(it, e[it][i]) }
        if (got < day(2026, 12, 26)) Txt("Earned before you had achievements", T.small, pal.dim, Modifier.padding(top = 12.dp)) else Block(Modifier.fillMaxWidth().padding(top = 16.dp), say = "Open that day", onClick = { open(got) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Earned ${Fmt.date(got)}", T.h3, m = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }; if (l.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { l.forEach { (s, v) -> Column(Modifier.weight(1f)) { Fit(v, T.h2, s.cat?.let { clear(it.line, pal) } ?: pal.ink); Fit(s.label, T.tiny, pal.dim) } } } } }
    else if (f.need > 1 && !f.hidden) { Spacer(Modifier.height(12.dp)); BlockBar(have.toDouble() / f.need, if (pal.dark) lerp(c, Color.White, .3f) else c); Txt("${Fmt.n0(have.toDouble())} of ${Fmt.n0(f.need.toDouble())}", T.h2, pal.dim, Modifier.padding(top = 8.dp)) } }

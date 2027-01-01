package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/*
 * Moonshot from top to bottom: what is finished, where the ship is, what can be taken next and what the landing still needs, with the Moon at the end.
 * It only shows a part of the tree, never another one: everything comes from [Campaign], and "The whole tree" has all of it.
 */

/** One step and where it stands in its row, from 0 to 1. */ class Step(val of: IdeaState, val at: Float) { val id get() = of.idea.id }
/** [ties]: from a step to one below it. [rest]: focuses that are only on the whole tree. */
class Down(val rows: List<List<Step>>, val ties: List<Pair<String, String>>, val rest: Int) { val steps get() = rows.flatten() }

/** The way down with at most [per] steps in a row. What is finished, where you are and what the landing needs is always there, in a second row when there is no room. Side trips only fill what is left. */
fun Campaign.down(per: Int = 3): Down { val way = route.map { it.id }.toSet()
    fun rank(i: IdeaState) = if (i.stand == Stand.ACTIVE) 0 else if (i.idea.id in way) 1 else when (i.stand) { Stand.DONE -> 2; Stand.OPEN -> 3; Stand.GATED -> 4; else -> 9 }
    val rows = tree.filter { rank(it) < 9 }.groupBy { it.idea.y }.toSortedMap().values.flatMap { l -> val must = l.filter { rank(it) < 3 }; val n = max(1, per); val room = (n - must.size % n) % n + if (must.isEmpty()) n else 0; (must + l.filter { rank(it) >= 3 }.sortedBy(::rank).take(room)).sortedBy { it.idea.x }.let { q -> val k = ceil(q.size / n.toFloat()).toInt(); val each = ceil(q.size / k.toFloat()).toInt(); q.chunked(each) } }; val kept = rows.flatten().map { it.idea.id }.toSet(); val need = lines(tree.map { it.idea })
    /** The steps above that are shown. Where one is left out, the ones above that. */
    fun above(id: String, deep: Int = 0): Set<String> = if (deep > 12) emptySet() else need[id]?.let { it.first + it.second }.orEmpty().flatMap { if (it in kept) listOf(it) else above(it, deep + 1).toList() }.toSet()
    val ups = kept.associateWith { above(it) }; val at = HashMap<String, Float>()
    val out = rows.map { l -> l.mapIndexed { i, q -> val mid = ups.getValue(q.idea.id).mapNotNull { at[it] }; Step(q, if (l.size > 1) (i + .5f) / l.size else if (mid.isEmpty()) .5f else mid.average().toFloat().coerceIn(.2f, .8f)) }.onEach { at[it.id] = it.at } }
    return Down(out, ups.flatMap { (b, l) -> l.map { it to b } }, tree.count { it.idea.id !in kept && it.stand != Stand.SHUT }) }

/** Goes past the margin of the page to both edges of the screen. */
private fun Modifier.wide(by: Dp = 14.dp) = layout { m, c -> val x = by.roundToPx(); val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * x, maxWidth = c.maxWidth + 2 * x)); layout(c.maxWidth, p.height) { p.place(-x, 0) } }
/** A line on the grid: down, across, down. [gaps]: for what isn't reached yet. */
private fun DrawScope.pipe(a: Offset, b: Offset, bend: Float, c: Color, gaps: Boolean) { val g = grid(); val w = if (gaps) g else 2.5f * g; fun snap(v: Float) = floor(v / g) * g
    fun run(p: Offset, q: Offset) { val down = p.x == q.x; val from = snap(if (down) min(p.y, q.y) else min(p.x, q.x)); val to = snap(if (down) max(p.y, q.y) else max(p.x, q.x)) + if (down) 0f else w; var t = from; while (t < to) { val n = if (gaps) min(2 * g, to - t) else to - t; if (down) drawRect(c, Offset(snap(p.x) - w / 2, t), Size(w, n)) else drawRect(c, Offset(t - w / 2, snap(p.y) - w / 2), Size(n, w)); t += if (gaps) 4 * g else n } }
    if (abs(a.x - b.x) < g) run(Offset(b.x, a.y), b) else { run(a, Offset(a.x, bend)); run(Offset(a.x, bend), Offset(b.x, bend)); run(Offset(b.x, bend), b) } }
/** Rings of small blocks around the step you are on. */
fun DrawScope.rings(o: Offset, r: Float, c: Color, n: Int = 3) { val g = grid(); for (k in 0 until n) { val q = r + k * 5 * g; val m = (q * 6.2832f / (3 * g)).toInt(); for (i in 0 until m) { val a = i * 6.2832f / m; drawRect(c.copy(alpha = .75f - .22f * k), Offset(floor((o.x + cos(a) * q) / g) * g, floor((o.y + sin(a) * q) / g) * g), Size(g, g)) } } }

/** The way, drawn over the full width. It is always night here, in every theme. */
@Composable fun WayDown(ctx: Ctx, g: Campaign, choose: (String) -> Unit, whole: () -> Unit) { val dn = LocalDensity.current; val fs = dn.fontScale.coerceIn(1f, 1.6f); val per = if (fs >= 1.3f) 2 else 3; val d = remember(g, per) { g.down(per) }; val row = 88.dp + 30.dp * fs; val moon = 172.dp; val look = shipLook(ctx); val here = d.steps.firstOrNull { it.of.stand == Stand.ACTIVE }
    BoxWithConstraints(Modifier.wide().fillMaxWidth().height(row * d.rows.size + 30.dp + moon).then(if (pal.dark) Modifier else Modifier.background(BOARD_BG))) { val w = maxWidth; val cell = w / per; val spot = d.rows.flatMapIndexed { i, l -> l.map { it.id to DpOffset(w * it.at, row * i + 40.dp) } }.toMap(); val by = d.steps.associateBy { it.id }
        fun side(s: Step) = if (s.of.stand == Stand.ACTIVE) 62.dp else 46.dp
        Foot(g, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(moon))
        Canvas(Modifier.matchParentSize()) { fun lit(s: Step) = s.of.stand == Stand.DONE || s.of.stand == Stand.ACTIVE
            val line = BOARD_EDGE
            for ((a, b) in d.ties.sortedBy { (a, b) -> if (lit(by.getValue(a)) && lit(by.getValue(b))) 1 else 0 }) { val p = by.getValue(a); val q = by.getValue(b); val on = lit(p) && lit(q); val x = spot.getValue(a); val y = spot.getValue(b); val end = y.y - side(q) / 2; pipe(Offset(x.x.toPx(), (x.y + side(p) / 2).toPx()), Offset(y.x.toPx(), end.toPx()), (end - 9.dp).toPx(), if (on) g.map.rail(q.of.idea.line).color else line, !on) }
            here?.let { s -> val o = spot.getValue(s.id); rings(Offset(o.x.toPx(), o.y.toPx()), 41.dp.toPx(), g.map.rail(s.of.idea.line).color) }
            // the last step leads to the landing
            val last = d.rows.lastOrNull().orEmpty(); last.forEach { s -> val o = spot.getValue(s.id); val y = o.y + side(s) / 2 + 34.dp * fs; pipe(Offset(o.x.toPx(), y.toPx()), Offset(size.width / 2, (row * d.rows.size + 62.dp).toPx()), (row * d.rows.size + 22.dp).toPx(), line, true) } }
        for (s in d.steps) key(s.id) { val o = spot.getValue(s.id); StepTile(g, s.of, side(s), Modifier.offset(o.x - cell / 2, o.y - side(s) / 2).width(cell)) { choose(s.id) } }
        // nose down, towards the Moon, on the side that is free
        here?.let { s -> val o = spot.getValue(s.id); val right = o.x < w * .6f; HullPic(look.hull, Modifier.offset(if (right) o.x + 44.dp else o.x - 104.dp, o.y - 34.dp).size(60.dp, 68.dp).graphicsLayer { rotationZ = 180f }) }
        // what just happened on the flight flies apart at its step
        val clock = space(); val calm = LocalCalm.current; val fx = remember(g.c.id) { BoardFx() }; LaunchedEffect(MoonNews.now) { if (MoonNews.now.isNotEmpty() && !calm) fx.play(MoonNews.now, clock.value) }
        if (fx.done.isNotEmpty() || fx.held.isNotEmpty() || fx.born.isNotEmpty()) Canvas(Modifier.matchParentSize()) { val t = clock.value; for (s in d.steps) { val o = spot.getValue(s.id).let { Offset(it.x.toPx(), it.y.toPx()) }; val hue = g.map.rail(s.of.idea.line).color; fx.done[s.id]?.let { sparks(o, t - it, hue, 1.6f, s.id.hashCode(), 70, calm) }; fx.held[s.id]?.let { sparks(o, t - it, hue, .7f, s.id.hashCode() + it.toInt(), 26, calm) }; fx.born[s.id]?.let { sparks(o, t - it, hue, .8f, s.id.hashCode() + 5, 22, calm) } } }
        // next to the first step, where nothing else stands
        Column(Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 12.dp).widthIn(max = w * .34f).tap(R16, give = .95f, onClick = whole).background(BOARD_PLATE).border(1.dp, BOARD_EDGE, R16).semantics(true) { role = Role.Button }.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Rounded.AccountTree, null, Modifier.size(20.dp), tint = BOARD_INK); Txt("The whole tree", T.tiny, BOARD_INK, max = 2, align = TextAlign.Center); if (d.rest > 0) Txt("${d.rest} more", T.tiny, BOARD_DIM, max = 1) } } }

/** One step: its sign on a block, its name under it. Finished is full colour, where you are has a white frame, what can be taken has an outline, the rest is dark. */
@Composable private fun StepTile(g: Campaign, i: IdeaState, size: Dp, m: Modifier, tap: () -> Unit) { val q = i.idea; val hue = g.map.rail(q.line).color; val s = i.stand; val on = s == Stand.ACTIVE; val done = s == Stand.DONE; val open = s == Stand.OPEN; val say = tr(q.title) + ", " + tr(if (done && !i.lit) "Gone dark" else s.label) + ", " + tr(if (on) "${i.n} of ${i.len} days" else "${i.len} days")
    Column(m.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = tap).clearAndSetSemantics { contentDescription = say; role = Role.Button; onClick { tap(); true } }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).clip(STEPPED_CARD).background(if (on || done && i.lit) hue else if (done) lerp(BOARD_PLATE, hue, .35f) else BOARD_PLATE).border(if (on) 3.dp else 2.dp, if (on) BOARD_INK else if (done || open) hue else BOARD_EDGE, STEPPED_CARD), Alignment.Center) {
            Icon(if (done && i.skipped) Icons.Rounded.KeyboardDoubleArrowDown else if (s == Stand.GATED) Icons.Rounded.Key else if (q.ending && !done) Icons.Rounded.EmojiEvents else focalIcon(q.icon), null, Modifier.size(size * .54f), if (on || done && i.lit) BOARD_BG else if (done || open) hue else BOARD_DIM) }
        // names stand on the sky, never on a line
        Column(Modifier.background(if (pal.dark) pal.map else BOARD_BG).padding(start = 4.dp, end = 4.dp, top = if (on) 8.dp else 5.dp, bottom = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(q.title, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), if (on || done || open) BOARD_INK else BOARD_DIM, max = 2, align = TextAlign.Center)
            if (on) Txt("you are here", T.tiny, hue, max = 1) } } }

/** What waits at the end. It grows with the way, like the one in the window. */
@Composable private fun Foot(g: Campaign, m: Modifier) { val part = g.ground.toFloat(); val to = g.c.goal; val say = tr("${Fmt.pct(g.ground)} ${to.way}"); val r = (78 + 46 * part).roundToInt()
    val pic by produceState<ImageBitmap?>(null, to, r) { value = withContext(Dispatchers.Default) { if (to == Goal.ORBIT) pixelPicture(dock(true), DOCK_W, DOCK_H) else pixelPicture(world(if (to == Goal.MARS) World.MARS else World.MOON, 2 * r), 2 * r, 2 * r) } }
    Canvas(m.semantics { contentDescription = say }.clipToBounds()) { val u = grid().toInt(); pic?.let { b -> val k = if (to == Goal.ORBIT) u * 3 else u; val top = if (to == Goal.ORBIT) (size.height * .42f - b.height * k / 2).toInt() else (34.dp.toPx()).toInt()
        if (to != Goal.ORBIT) { val o = Offset(size.width / 2, top + b.height * k / 2f); val rad = b.height * k / 2f; drawCircle(Brush.radialGradient(.86f to Hue.moonlight.copy(alpha = .34f), 1f to Color.Transparent, center = o, radius = rad * 1.16f), rad * 1.16f, o) }
        drawImage(b, dstOffset = IntOffset(((size.width - b.width * k) / 2).toInt(), top), dstSize = IntSize(b.width * k, b.height * k), filterQuality = FilterQuality.None) } } }

/** Held days as small moons: full ones are held, dark ones still to come. More than fourteen become a bar. */
@Composable fun MoonRow(n: Int, len: Int, c: Color, m: Modifier = Modifier, empty: Color = BOARD_EDGE) { val say = tr("$n of $len days"); if (len > 14) { BlockBar(n.toDouble() / max(1, len), c, m.semantics { contentDescription = say }, empty); return }
    val full = remember { pixelPicture(world(World.MOON, 22), 22, 22) }; val rows = if (len > 10) 2 else 1; val per = ceil(len / rows.toFloat()).toInt()
    Canvas(m.fillMaxWidth().height(if (rows == 1) 36.dp else 66.dp).semantics { contentDescription = say }) { val g = grid().toInt(); val cell = size.width / max(per, 7); val k = max(1, min(g, (min(cell, size.height / rows) / 24).toInt())); val z = 22 * k
        for (i in 0 until len) { val o = Offset(i % per * cell + (if (per <= 7) 0f else (cell - z) / 2), i / per * (size.height / rows) + (size.height / rows - z) / 2); if (i < n) drawImage(full, dstOffset = IntOffset(o.x.toInt(), o.y.toInt()), dstSize = IntSize(z, z), filterQuality = FilterQuality.None) else { for (y in 0 until 22) { val q = y + .5f - 11; val h = sqrt(121 - q * q).roundToInt(); drawRect(empty, Offset(o.x + (11 - h) * k, o.y + y * k), Size(2f * h * k, k.toFloat())) } } } } }

/** Always at the bottom: the next step and whether today counts already. A tap opens it. */
@Composable fun NextStepCard(g: Campaign, m: Modifier, open: () -> Unit) { val q = g.goal; val hue = q?.let { g.map.rail(it.line).color } ?: pal.go; val on = g.now?.held == true; val small = g.now?.what == "small"; val f = g.signal
    Column(m.fillMaxWidth().tap(R28, give = .98f, onClick = open).semantics(true) { role = Role.Button }.background(BOARD_PLATE).border(2.dp, hue, R28).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (f != null) "Something to decide" else if (on) "Held today" else "Next step", T.small, hue, Modifier.weight(1f), 1); Txt("More", T.h3, pal.go.takeIf { pal.dark } ?: Hue.btn, max = 1); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go.takeIf { pal.dark } ?: Hue.btn) }
        if (f != null) Txt(f.signal.title, T.h2, BOARD_INK, max = 2) else if (q == null) Txt(if (g.blocked) "Two of the old ones have faded. Bring one back before something new begins" else "What comes next is up to you", T.h3, BOARD_INK, max = 3)
        else { val i = g.by.getValue(q.id); val aim = g.aimText(q); Txt(q.title, T.h2, BOARD_INK, max = 2); Txt(if (on) g.nextText()?.let { tr("For tomorrow") + ": " + tr(it) } ?: tr(q.text(g.c.grade)) else tr(if (aim != null && !g.c.strict) aim else q.text(g.c.grade)), T.small, BOARD_INK, max = 2, raw = true); MoonRow(i.n, i.len, hue, Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${i.n} of ${i.len} days", T.small, BOARD_DIM, Modifier.weight(1f), 1); if (on) GoodWord("Done", style = T.small) else Txt(if (small) "Enough for today" else "Today it counts", T.small, hue, max = 1) } } } }

package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

// ---------- questions to your own days ----------
/** One thing that can be asked about: a stat, a habit or a tracker of your own. */
private class Thing(val key: String, val label: String, val c: Color, val raw: Boolean, val v: (Engine) -> DoubleArray, val say: (Double) -> String)
@Composable private fun things(ctx: Ctx): List<Thing> { val go = pal.go; return remember(ctx.snap, go) { val e = ctx.e; listOf(Thing("LIFE", "Life Score", go, false, { it[S.LIFE] }, { Fmt.n0(it) })) + ctx.cats.flatMap { c -> S.entries.filter { it.cat == c && it.f != "0" && it != S.HABITN && ctx.data.shows(it) && e[it].count { v -> v.ok } >= 10 }.map { s -> Thing(s.name, s.label, c.c, false, { it[s] }, { v -> if (s.f == "1") Fmt.n1(v) else Fmt.stat(s, v) }) } } +
    ctx.data.live.filter { t -> e.own(t).count { it.ok } >= 10 }.map { t -> Thing("own:" + t.id, t.name, t.c, true, { it.own(t) }, { v -> if (t.kind in listOf("scale", "count")) Fmt.n1(v) else t.say(v) }) } + (if (Cat.HABITS in ctx.cats) ctx.data.habitSlots(ctx.today) else emptyList()).filter { h -> e.habitDays(h).count { it.ok } >= 10 }.map { h -> Thing("habit:$h", ctx.data.habitName(h, ctx.today), Cat.HABITS.c, true, { it.habitDays(h) }, { v -> Fmt.pct(v) }) } } }

@OptIn(ExperimentalLayoutApi::class) @Composable fun AskScreen() { val ctx = LocalCtx.current; val e = ctx.e; val l = things(ctx); var ka by rememberSaveable { mutableStateOf("SLEEP") }; var kb by rememberSaveable { mutableStateOf("MOOD") }; var lag by rememberSaveable { mutableIntStateOf(0) }; var week by rememberSaveable { mutableIntStateOf(0) }; var cuts by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }; var pick by remember { mutableIntStateOf(0) }; val seen = remember { HashMap<String, HashSet<Int>>() }
    val a = l.firstOrNull { it.key == ka } ?: l.firstOrNull { it.key != kb }; val b = l.firstOrNull { it.key == kb } ?: l.firstOrNull { it.key != ka }; val va = remember(ctx.snap, a?.key) { a?.v?.invoke(e) }; val known = remember(va) { va?.filter { it.ok }?.sorted() ?: emptyList() }
    PageList("Ask your days") { if (a == null || b == null || known.size < 10) { item { Empty("After about ten logged days you can ask things like: how is my mood on days when I sleep at least seven hours?") }; return@PageList }
        val yn = known.all { it == 0.0 || it == 1.0 }; val lo = known.first(); val hi = known.last(); val cut = if (yn) 1.0 else (cuts[a.key] ?: known[known.size / 2]).coerceIn(lo, hi); val slot = known.binarySearch(cut).let { if (it < 0) -it - 1 else it } * 20 / known.size; val tried = seen.getOrPut("${a.key}|${b.key}|$lag|$week") { HashSet() }.also { it += slot }.size; val r = e.ask(va!!, b.v(e), cut, lag, days = week, looks = tried)
        item { Panel { Txt("Change any part of the sentence", T.small, pal.dim); FlowRow(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt("How is", T.h2); Part(b, 2) { pick = 2 }; Pill(if (lag == 0) "that day" else "the next day", icon = Icons.Rounded.SwapVert) { lag = 1 - lag }; Pill(if (week == 0) "on all days" else if (week == 1) "on weekdays" else "on weekends", icon = Icons.Rounded.CalendarMonth) { week = (week + 1) % 3 }; Txt("with", T.h2); Part(a, 1) { pick = 1 }; Txt(if (yn) "done?" else "of ${a.say(cut)} or more?", T.h2, pal.go) }
            if (!yn && hi > lo) { Spacer(Modifier.height(12.dp)); key(a.key) { Slide(cut, lo, hi, (hi - lo) / 40, a.c, label = "Where to split", say = a.say, fine = (hi - lo) / 80) { cuts = cuts + (a.key to it) } } } } }
        if (r == null) item { Empty("All days are on one side. Move the split.") } else { val sb = S.entries.firstOrNull { it.name == b.key }; val dir = sb?.dir ?: if (b.key == "LIFE") 1 else 0; val good = if (!r.solid || r.few) 0 else dir * r.diff.sign.toInt(); val c = if (good > 0) LEVELS[5] else if (good < 0) LEVELS[1] else b.c
            item { Panel { Txt(if (r.few) "Too few days on one side" else if (r.solid) "Unlikely to be luck" else "Could be luck", T.h1); Txt(if (r.few) "At least eight are needed on each side." else "Chance alone does this ${luck(r.p)}.", T.small, pal.dim)
                Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) { listOf(Triple(if (yn) "With it" else "${a.say(cut)} or more", r.yes, r.nYes), Triple(if (yn) "Without it" else "Less than that", r.no, r.nNo)).forEachIndexed { i, (n, v, k) -> Column(Modifier.weight(1f).clip(R20).background(if (i == 0) c.copy(alpha = .16f) else pal.sunk).padding(14.dp)) { Txt(n, T.small, pal.dim, max = 1); Fit(b.say(v), T.h1); Txt("$k ${if (k == 1) "day" else "days"}", T.tiny, pal.dim) } } }
                Txt(if (r.few) "The averages are shown, but don't build anything on them yet." else if (r.solid) "They go together. That doesn't say which one makes the other." else "The two averages are too close, or the days too few, to tell this from chance.", T.small, pal.dim, Modifier.padding(top = 10.dp)); if (tried > 2) Txt("You tried $tried splits. The more you try, the more likely one fits by luck, so the bar is higher now.", T.small, pal.dim, Modifier.padding(top = 4.dp)) } }
            item { Dots(ctx, r, a, b, c, yn) }
            if (LocalEdition.current == Edition.ACE && r.solid && !r.few && (sb in TRIAL_STATS || b.key.startsWith("own:"))) item { BigButton("Prove it in the lab", Color(0xFF6D2FC0), icon = Icons.Rounded.Science) { ctx.nav.go(Page.Sub("Experiment Lab:" + b.key)) } } }
        item { BigButton("Turn it around", pal.card, pal.ink, icon = Icons.Rounded.SwapHoriz) { val x = ka; ka = kb; kb = x } } }
    if (pick > 0) Sheet(if (pick == 2) "How is\u2026" else "On days with\u2026", { pick = 0 }, Icons.Rounded.QuestionAnswer) { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.filter { it.key != if (pick == 2) a?.key else b?.key }.forEach { x -> val on = x.key == (if (pick == 2) b?.key else a?.key); Row(Modifier.tap(R20, give = .95f) { if (pick == 2) kb = x.key else ka = x.key; pick = 0 }.background(if (on) x.c else pal.sunk).semantics { selected = on; role = Role.RadioButton }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(if (on) Color.White else x.c, androidx.compose.foundation.shape.CircleShape)); Txt(x.label, T.h3, if (on) Color.White else pal.ink, Modifier.padding(start = 8.dp), raw = x.raw) } } } } }
@Composable private fun Part(x: Thing, k: Int, go: () -> Unit) = Row(Modifier.tap(R20, give = .95f, onClick = go).background(x.c).semantics { role = Role.Button }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt(x.label, T.h3, Color.White, raw = x.raw); Icon(Icons.Rounded.ExpandMore, null, Modifier.padding(start = 4.dp).size(18.dp), tint = Color.White) }

/** Every day as a dot, with the split and both averages. Tap one to open its day. */
@Composable private fun Dots(ctx: Ctx, r: Reply, a: Thing, b: Thing, c: Color, yn: Boolean) { val p = pal; val tm = rememberTextMeasurer(); val xs = r.dots.map { it.first }; val ys = r.dots.map { it.second }; fun wide(l: List<Double>): Pair<Double, Double> { val q = max(1e-6, (l.max() - l.min()) * .05); return l.min() - q to l.max() + q }
    val (x0, x1) = if (yn) -.5 to 1.5 else wide(xs); val (y0, y1) = wide(ys)
    Panel(pad = 16.dp) { Txt("Every day as a dot", T.h3); Txt("Tap one to open that day", T.small, p.dim); Canvas(Modifier.fillMaxWidth().padding(top = 10.dp).height(270.dp).semantics { spoken = "Chart of ${r.dots.size} days. ${b.label}: ${b.say(r.yes)} on one side, ${b.say(r.no)} on the other." }.pointerInput(r) { detectTapGestures { o -> val bot = size.height - 24.dp.toPx(); r.dots.minByOrNull { (v, w, _) -> val dx = ((v - x0) / (x1 - x0)).toFloat() * size.width - o.x; val dy = bot - ((w - y0) / (y1 - y0)).toFloat() * bot - o.y; dx * dx + dy * dy }?.let { ctx.nav.go(Page.Log(it.third)) } } }) { val bot = size.height - 24.dp.toPx(); fun x(v: Double) = ((v - x0) / (x1 - x0)).toFloat() * size.width
            fun y(v: Double) = bot - ((v - y0) / (y1 - y0)).toFloat() * bot
            val line = if (yn) .5 else r.cut
            drawRect(c.copy(alpha = .09f), Offset(x(line), 0f), Size(size.width - x(line), bot)); val rnd = java.util.Random(4); val spread = if (yn) (x(1.0) - x(0.0)) * .55f else 6.dp.toPx(); r.dots.forEach { (v, w, _) -> drawCircle((if (v >= r.cut - 1e-9) c else p.dim).copy(alpha = .5f), 3.6.dp.toPx(), Offset(x(v) + (rnd.nextFloat() - .5f) * spread, y(w) + (rnd.nextFloat() - .5f) * 6.dp.toPx())) }
            drawLine(p.ink, Offset(x(line), 0f), Offset(x(line), bot), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))); drawLine(p.dim, Offset(0f, y(r.no)), Offset(x(line) - 4.dp.toPx(), y(r.no)), 4.dp.toPx(), StrokeCap.Round); drawLine(c, Offset(x(line) + 4.dp.toPx(), y(r.yes)), Offset(size.width, y(r.yes)), 4.dp.toPx(), StrokeCap.Round)
            fun put(s: String, at: Float, side: Float, done: Boolean = false) { val t = if (done) tm.measure(s, T.small.copy(color = p.dim)) else tm.said(s, T.small.copy(color = p.dim)); drawText(t, topLeft = Offset((at - t.size.width * side).coerceIn(0f, max(0f, size.width - t.size.width)), bot + 5.dp.toPx())) }; if (yn) { put("Without it", x(0.0), .5f); put("With it", x(1.0), .5f) } else { put(a.say(x0.coerceAtLeast(xs.min())), 0f, 0f); put(a.say(r.cut), x(r.cut), .5f); put(a.say(xs.max()), size.width, 1f) } }
        Txt("Up: ${if (b.raw) b.label else tr(b.label)}. Lines are the averages.", T.tiny, p.dim, Modifier.padding(top = 6.dp)) } }
/** The way in, on top of the connections. */
@Composable fun AskLink(ctx: Ctx) = Row(Modifier.rise().fillMaxWidth().tap(R28, give = .97f) { ctx.nav.go(Page.Sub("Ask your days")) }.background(Brush.linearGradient(listOf(Cat.PROD.c, Color(0xFF6D2FC0)))).semantics { role = Role.Button }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.QuestionAnswer, null, Modifier.size(34.dp), tint = Color.White); Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Txt("Ask your days", T.h2, Color.White); Txt("How is my mood on days with more sleep?", T.small, Color.White) }; Icon(Icons.Rounded.ChevronRight, null, tint = Color.White) }

package com.lifetracker.app.ui

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.data.Share
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Look
import kotlinx.coroutines.*
import kotlin.math.*

/** Three badges: which grades of a mission were landed, and which are open. */
@Composable fun GradeRow(m: List<Fate?>, size: Dp = 20.dp) { val open = openGrade(m).n; val say = m.indices.joinToString(", ") { "Tier ${Grade.of(it + 1).sign} ${if (m[it] == Fate.LANDED) tr("landed") else if (it < open) tr("open") else tr("locked")}" }; Canvas(Modifier.size(size * 3.5f, size).semantics { contentDescription = say }) { Grade.entries.forEachIndexed { i, g -> gradeBadge(g.n, Color(g.tone), Color(g.bright), m[i] == Fate.LANDED, g.n <= open, Offset(size.toPx() * (.55f + i * 1.18f), center.y), size.toPx() * .5f) } } }
/** Choosing how hard it should be. */
@Composable fun GradePick(x: Course, m: List<Fate?>, goal: Goal, days: Int, now: Grade, set: (Grade) -> Unit) { val open = openGrade(m); val clock = space(); Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Grade.entries.forEach { g -> val can = g <= open; val on = g == now; Row(Modifier.fillMaxWidth().tap(R20, can, .97f) { set(g); Sound.of(Snd.CARD, g.n) }.background(Brush.horizontalGradient(listOf(lerp(Color(g.tone), Color.Black, if (on) .25f else .62f), Color(0xFF0B0D13)))).border(2.dp, if (on) Color(g.bright) else Color(0xFF232833), R20).semantics { selected = on; role = Role.RadioButton }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(58.dp)) { gradeBadge(g.n, Color(g.tone), Color(g.bright), m[g.ordinal] == Fate.LANDED, can, center, size.minDimension * .44f, clock.value) }; Column(Modifier.weight(1f).padding(start = 14.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Tier ${g.sign}", T.h2, if (can) Color.White else Color.White.copy(alpha = .5f)); Txt(g.label, T.h3, Color(g.bright).copy(alpha = if (can) 1f else .5f), Modifier.padding(start = 9.dp)) }; Txt(if (can) g.text else "Land Tier ${Grade.of(g.n - 1).sign} of this mission first", T.small, Color.White.copy(alpha = if (can) .85f else .5f)); Txt("${Fmt.n0(prize(goal, g, days).toDouble())} points for a landing", T.small, Color(g.bright).copy(alpha = if (can) 1f else .5f), Modifier.padding(top = 3.dp)) }; if (!can) Icon(Icons.Rounded.Lock, null, tint = Color.White.copy(alpha = .4f)) else if (m[g.ordinal] == Fate.LANDED) Icon(Icons.Rounded.Verified, "Landed", tint = Color(g.bright)) } } } }

/** A button that only works when it is held, for things that should not happen by accident. */
@Composable fun HoldButton(text: String, color: Color, done: () -> Unit) { var held by remember { mutableStateOf(false) }; val k = remember { Animatable(0f) }; val go by rememberUpdatedState(done); val h = LocalHapticFeedback.current; LaunchedEffect(held) { if (held) { k.animateTo(1f, tween(1600, easing = LinearEasing)); h.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); go() } else k.animateTo(0f, tween(200)) }
    Box(Modifier.fillMaxWidth().height(54.dp).clip(PILL).background(pal.sunk).drawBehind { drawRect(color.copy(alpha = .55f), size = Size(size.width * k.value, size.height)) }.pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); held = e.changes.any { it.pressed } } } }.semantics { role = Role.Button; onClick { go(); true } }, Alignment.Center) { Txt(text, T.h3, color) } }

/** Why a flight ended the way it did, and what to do about it. */
@Composable fun DebriefScreen(id: String) { val ctx = LocalCtx.current; val sn = ctx.snap; val c = sn.data.conquests().firstOrNull { it.id == id }; if (c == null || c.over == null) { LaunchedEffect(Unit) { ctx.nav.back() }; return }; val g = remember(sn, id) { Campaign(sn, c) }; val fate = g.fate; val won = fate == Fate.LANDED; val x = c.plan; val clock = space(); val m = remember(sn) { sn.mastery().getValue(x.id) }; val k by grow(id, 1300); val hue = if (won) Color(c.grade.bright) else if (fate == Fate.SHORT) Color(0xFFFFC46B) else Color(0xFFFF7C6E)
    PageList("Debrief") { item { Column(Modifier.fillMaxWidth().clip(R28).background(Brush.linearGradient(listOf(if (won) lerp(x.deep, Color.Black, .35f) else Color(0xFF2A1114), Color(0xFF080A12)))).drawBehind { stars(clock.value, 60, .01f); goal(c.goal.ordinal, Offset(size.width - 62.dp.toPx(), 66.dp.toPx()), 34.dp.toPx(), clock.value) }.padding(18.dp), Arrangement.spacedBy(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(44.dp)) { gradeBadge(c.grade.n, Color(c.grade.tone), Color(c.grade.bright), won, true, center, size.minDimension * .44f, clock.value) }; Column(Modifier.padding(start = 10.dp)) { Txt(fate.label, T.h1, hue); Txt("Tier ${c.grade.sign}, ${x.label}", T.small, Color.White.copy(alpha = .8f)) } }; Txt(c.name, T.h2, Color.White, Modifier.padding(top = 4.dp, end = 96.dp), raw = true)
            Row(verticalAlignment = Alignment.Bottom) { Txt(Fmt.pct(g.ground * k), T.giant, Color.White, raw = true); Txt(c.goal.way, T.small, Color.White.copy(alpha = .8f), Modifier.padding(start = 10.dp, bottom = 10.dp)) }; Bar(g.ground * k, hue, Modifier, Color.White.copy(alpha = .15f), 12.dp); Txt(if (won) "${Fmt.n0(g.worth.toDouble())} points" + (c.grade.next?.let { ". Tier ${it.sign} is open" } ?: ". Nobody goes higher") else if (g.worth > 0) "The ending wasn't reached. ${Fmt.n0(g.worth.toDouble())} of ${Fmt.n0(g.prize.toDouble())} points" else "The ending wasn't reached. No points for turning back", T.small, Color.White.copy(alpha = .85f)) } }
        item { Panel(pad = 14.dp) { Txt("Altitude, day by day", T.h2); Path2(g, hue, Modifier.padding(top = 10.dp).fillMaxWidth().height(150.dp)); g.slip?.let { (d, n) -> Txt("The dark stretch: ${Fmt.dm(d)} to ${Fmt.dm(d + n - 1)}", T.small, pal.dim, Modifier.padding(top = 6.dp)) } } }
        item { Panel(pad = 14.dp) { Txt("The tree as it ended", T.h2); FocusBoard(g.map, remember(g) { g.cells() }, Modifier.padding(top = 10.dp).fillMaxWidth().height(250.dp).clip(R20), clock, T.body, preview = true, grade = c.grade, still = LocalCalm.current); g.reachedEnd?.let { Txt("Ending: ${g.map.ending(it.id, c.grade)}", T.h3, m = Modifier.padding(top = 8.dp)) } } }
        val why = g.debrief(); if (why.isNotEmpty()) { item { Head(if (won) "What still cost days" else "Why it didn't land", "Read from your own days, the biggest reason first") }; items(why) { q -> Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(causeIcon(q.icon), if (q.cost > 0) hue else pal.dim, 40.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(q.title, T.h3); Txt(q.text, T.small, pal.dim) }; if (q.cost > 0) Column(horizontalAlignment = Alignment.End) { Txt("−${q.cost}", T.h1, hue, raw = true); Txt("points of 100", T.tiny, pal.dim) } } } } }
        if (!won) item { Panel(color = pal.btn, on = Color.White, pad = 16.dp) { Txt("Next time", T.h2); g.advice().forEach { Row(Modifier.padding(top = 9.dp)) { Icon(Icons.Rounded.ArrowForward, null, Modifier.size(20.dp)); Txt(it, T.body, m = Modifier.padding(start = 10.dp)) } } } }
        item { BigButton(if (won && c.grade.next != null && ctx.store.edition == Edition.ACE) "Fly Tier ${c.grade.next!!.sign}" else if (won) "Another mission" else "Fly it again", icon = Icons.Rounded.RocketLaunch, enabled = sn.data.conquest() == null) { ctx.store.setPref("moon.again", if (won && c.grade.next == null) "" else c.id); ctx.nav.go(Page.Moon) } }; if (sn.data.conquest() != null) item { Txt("Another flight is on its way. Land that one first.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        item { GradeStrip(m) } } }
@Composable private fun GradeStrip(m: List<Fate?>) = Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("This mission so far", T.h3, m = Modifier.weight(1f)); GradeRow(m, 30.dp) } }
fun causeIcon(s: String): ImageVector = when (s) { "engine" -> Icons.Rounded.Speed; "stage" -> Icons.Rounded.AccountTree; "burn" -> Icons.Rounded.LocalFireDepartment; "slip" -> Icons.AutoMirrored.Rounded.TrendingDown; "log" -> Icons.Rounded.EditOff; "fall" -> Icons.Rounded.RestartAlt; "course" -> Icons.Rounded.Explore; else -> Icons.Rounded.FlightLand }
/** The altitude of a whole flight, with the landing line and the days that went dark. */
@Composable private fun Path2(g: Campaign, c: Color, m: Modifier) { val h = g.history; val k by grow(g.c.id, 1500); val line = pal.line; val dim = pal.dim; val bad = tone(1).text; Canvas(m) { val n = max(2, g.c.days); fun x(i: Int) = size.width * i / (n - 1)
    fun y(v: Double) = size.height * (1 - v.toFloat() * .92f)
    drawLine(dim, Offset(0f, y(1.0)), Offset(size.width, y(1.0)), 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 11f))); g.slip?.let { (d, l) -> drawRect(bad.copy(alpha = .16f), Offset(x(d - g.c.start), 0f), Size(max(3f, x(l) - x(0)), size.height)) }; if (h.isEmpty()) return@Canvas; val p = Path(); val f = Path().apply { moveTo(0f, size.height) }; h.forEachIndexed { i, v -> val o = Offset(x(i), y(v)); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y); f.lineTo(o.x, o.y) }; f.lineTo(x(h.size - 1), size.height); f.close(); clipRect(right = size.width * k) { drawPath(f, Brush.verticalGradient(listOf(c.copy(alpha = .35f), Color.Transparent))); drawPath(p, c, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }; drawCircle(Color.White, 4.dp.toPx(), Offset(x(h.size - 1), y(h.last()))); drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) } }

/** All missions in their groups with what was landed, and every flight that is over. */
fun LazyListScope.starMap(ctx: Ctx, m: Map<String, List<Fate?>>, past: List<Conquest>, fly: ((String) -> Unit)?, gone: (Conquest) -> Unit) { item { Head("Star map", "Drag to look around, tap a star to read it") }; item { SkyCard(ctx, m, fly) }
    if (past.isNotEmpty()) { item { Head("Past flights", "Tap one for its debrief") }; items(past, key = { "p" + it.id }) { p -> val q = remember(ctx.snap, p) { Campaign(ctx.snap, p) }; val hue = when (q.fate) { Fate.LANDED -> Color(p.grade.bright); Fate.SHORT -> Color(0xFFFFC46B); else -> Color(0xFFFF7C6E) }; Row(Modifier.fillMaxWidth().tap(R28, give = .97f) { ctx.nav.go(Page.Sub("debrief:" + p.id)) }.hero(if (q.fate == Fate.LANDED) p.plan.deep else Color(0xFF5A2226)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(38.dp)) { gradeBadge(p.grade.n, Color(p.grade.tone), Color(p.grade.bright), q.fate == Fate.LANDED, true, center, size.minDimension * .44f) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(p.name, T.h3, Color.White, max = 1, raw = true); Txt("${q.fate.label}, ${Fmt.pct(q.ground)}", T.small, hue) }; RoundBtn(Icons.Rounded.DeleteOutline, "Delete", Color.White.copy(alpha = .12f), Color.White, 38.dp) { gone(p) } } } } }

/** What it costs to turn back. Staying is the large button. */
@Composable fun AbortSheet(ctx: Ctx, g: Campaign, close: () -> Unit, abort: () -> Unit) = Sheet("Turn back on day ${g.day}?", close, Icons.Rounded.Warning) { Txt("We don't recommend it. This is what goes with the flight:", T.body, pal.dim); val k = tone(1); listOfNotNull(Icons.Rounded.StarOutline to "${Fmt.n0(g.prize.toDouble())} points for the landing", Icons.Rounded.LocalFireDepartment to "${g.wins} held days and ${g.ready} finished focuses stop counting", g.c.grade.next?.let { Icons.Rounded.Lock to "Tier ${it.sign} stays closed" }, Icons.Rounded.Report to "It stands on your star map as aborted").forEach { (i, s) -> Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(i, null, tint = k.text); Txt(s, T.h3, m = Modifier.padding(start = 12.dp)) } }
    Spacer(Modifier.height(14.dp)); Column(Modifier.fillMaxWidth().clip(R20).background(pal.sunk).padding(14.dp)) { Txt(if (g.ahead.ok && g.ahead > g.ground) "At your pace you would still reach ${Fmt.pct(g.ahead)}." else if (g.day < g.c.days / 3) "The first third is the heaviest part. It gets lighter." else "Even a flight that falls short brings points and shows you why.", T.body); Txt("Too hard as it is? Refit it and lower a target, or take an easier focus next.", T.small, pal.dim, Modifier.padding(top = 4.dp)) }; Spacer(Modifier.height(16.dp)); BigButton("Keep flying", icon = Icons.Rounded.RocketLaunch) { close() }; Spacer(Modifier.height(8.dp)); HoldButton("Hold to abort the mission", k.text) { abort() } }

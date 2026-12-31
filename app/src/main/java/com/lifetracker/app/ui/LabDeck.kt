package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/* The show around the lab: the head of the page, the body, the evidence, the tier list and the ideas. */

internal val DARKINK = Color(0xFF14161B); private val R12 = RoundedCornerShape(12.dp)
@Composable fun labInk(white: Boolean = false): LabInk { val p = pal; val tm = rememberTextMeasurer(128); return remember(p, tm, white) { LabInk(if (white) Color.White else p.ink, if (white) Color.White.copy(alpha = .75f) else p.dim, if (white) Color.White.copy(alpha = .22f) else p.line, LAB_ON, LAB_OFF, LEVELS[5], LEVELS[1], if (white) Color(0xFF0F0A1C) else p.sunk, 1f, tm, T.h1, T.h3, T.small) } }
val LAB_ON = Color(0xFFE0407E); val LAB_OFF = Color(0xFF2F7DEB)
@Composable private fun ProofLine(q: Proof, size: String = "", m: Modifier = Modifier) { val k = labInk(); val p = pal; val c = if (q.level >= 4) LEVELS[5] else if (q.level >= 2) LEVELS[3] else p.dim; Row(m, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Canvas(Modifier.size(26.dp, 17.dp)) { proof(k, q.level, c) }; Txt(q.label, T.small, p.ink, max = 1); if (size.isNotEmpty()) Txt(size, T.small, p.dim, max = 1) } }
@Composable fun MarkTile(q: Mark?, size: Dp) = Box(Modifier.size(size).clip(RoundedCornerShape(size * .28f)).background(q?.c ?: pal.sunk), Alignment.Center) { Txt(q?.sign ?: "\u2013", if (size > 40.dp) T.h1 else T.h3, if (q == null) pal.dim else DARKINK, raw = true) }

/** The head of the page: a turning helix over notebook squares, and what your lab has done so far. */
@Composable fun LabHead(ctx: Ctx, board: List<LabRow>, rank: LabRank) { val k by grow(Unit, 1600); val time by loop(23_000, 0f, 11.4240f); val ink = labInk(true); val days = remember(ctx.snap) { ctx.data.trials.sumOf { ctx.e.labPoints(it).size } }; val w = Color.White
    Box(Modifier.rise().fillMaxWidth().clip(R28).background(Brush.linearGradient(listOf(Color(0xFF3A1467), Color(0xFF1B1138), Color(0xFF0B2436))))) { Canvas(Modifier.matchParentSize()) { squares(w.copy(alpha = .07f), 16.dp.toPx()); inset(0f, 0f, 0f, size.height * .55f) { helix(ink, time, k) } }
        Column(Modifier.padding(20.dp)) { Spacer(Modifier.height(112.dp)); Txt("Don't trust the hype. Test it on yourself.", T.h2, w); Row(Modifier.fillMaxWidth().padding(top = 12.dp)) { listOf("${ctx.data.trials.size}" to "experiments", Fmt.n0(days * k.toDouble()) to "days of evidence", "${board.count { it.mark == Mark.S || it.mark == Mark.A }}" to "that help").forEach { (v, n) -> Column(Modifier.weight(1f)) { Txt(v, T.h1, w); if (' ' in n) Txt(n, T.small, w.copy(alpha = .75f)) else Fit(n, T.small, w.copy(alpha = .75f)) } } }
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Science, null, tint = w); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(rank.title, T.h3, w); Canvas(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(8.dp)) { val r = CornerRadius(size.height); drawRoundRect(w.copy(alpha = .2f), cornerRadius = r); drawRoundRect(Brush.horizontalGradient(listOf(LAB_ON, Color(0xFFFFC24B))), size = Size(max(size.height, size.width * rank.share * k), size.height), cornerRadius = r) }; Txt(if (rank.to == null) "${Fmt.n0(rank.points.toDouble())} points" else "${rank.points} of ${rank.to} points", T.tiny, w.copy(alpha = .75f)) } } } } }

/** How it could work: a person as an x-ray, the way it takes, and what others found. */
@Composable fun HowItWorks(ctx: Ctx, what: String, metric: String) { val x = remember(what) { mechOf(what) }; val s = remember(what) { studyOf(what) }; val ink = labInk(); val k by grow(what + metric, 1500); val time by loop(60_000, 0f, 60f); val p = pal; val calm = LocalCalm.current; val from = x?.from ?: organOf(metric); val to = x?.to ?: organOf(metric)
    Txt(if (x == null) "Where it shows" else "How it could work", T.h2); Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(16.dp)) { Box(Modifier.width(118.dp).height(268.dp).clip(R20).background(p.sunk)) { Canvas(Modifier.fillMaxSize()) { squares(p.ink.copy(alpha = .06f), 11.dp.toPx()); inset(4.dp.toPx(), 8.dp.toPx()) { body(ink, from, to, k, time, !calm) } } }
        Column(Modifier.weight(1f)) { val l = listOf(what) + (x?.steps ?: emptyList()) + metricName(ctx, metric); l.forEachIndexed { i, q -> val end = i == l.size - 1; val c = if (i == 0) LAB_ON else if (end) LEVELS[5] else p.ink; Row(Modifier.fillMaxWidth().graphicsLayer { alpha = ((k - i * .17f) * 5).coerceIn(0f, 1f) }.clip(R12).background(if (i == 0 || end) c.copy(alpha = .18f) else p.sunk).padding(12.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(q, if (i == 0 || end) T.h3 else T.body, raw = i == 0) }
                if (!end) Canvas(Modifier.padding(start = 20.dp).size(10.dp, 16.dp)) { drawLine(p.dim.copy(alpha = .6f), Offset(center.x, 0f), Offset(center.x, size.height), 2.dp.toPx()); if (!calm && k > i * .2f) { val q2 = (time * .8f - i * .33f).mod(1f); drawCircle(lerp(LAB_ON, LEVELS[5], (i + q2) / (l.size - 1)), 3.6.dp.toPx(), Offset(center.x, q2 * size.height)) } } } } }
    if (x == null) Txt("Nobody wrote about this one here, so your answer is worth even more.", T.small, p.dim, Modifier.padding(top = 12.dp)) else { ProofLine(x.proof, x.size, Modifier.padding(top = 12.dp)); Txt(x.proof.text, T.small, p.dim, Modifier.padding(top = 4.dp)); if (s != null) Txt(s.found, T.body, m = Modifier.padding(top = 8.dp)); if (s != null && s.limit.isNotEmpty()) Txt(s.limit, T.small, p.dim, Modifier.padding(top = 4.dp)); sourceOf(what).let { if (it.isNotEmpty()) Txt(it, T.tiny, p.dim, Modifier.padding(top = 6.dp), raw = true) } } }

/** Everything you tested, sorted by what it did for you. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun TierList(ctx: Ctx, board: List<LabRow>, idea: (TrialIdea) -> Unit, open: (Trial) -> Unit) { val ink = labInk(); val k by grow(board.size, 1500); val p = pal; val left = remember(ctx.snap) { untested(ctx.snap) }; fun diff(r: LabRow) = labDiff(ctx, r.trial.metric, r.report.diff)
    Column(Modifier.rise().fillMaxWidth().clip(R28).background(p.card), Arrangement.spacedBy(4.dp)) { Mark.entries.filter { q -> q != Mark.N || board.any { it.mark == q } }.forEachIndexed { n, q -> val l = board.filter { it.mark == q }; val up = ((k - n * .12f) * 3.4f).coerceIn(0f, 1f)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) { Box(Modifier.width(62.dp).heightIn(min = 78.dp).fillMaxHeight().background(Brush.verticalGradient(listOf(lerp(q.c, Color.White, .18f), q.c))), Alignment.Center) { Txt(q.sign, T.huge.copy(fontWeight = FontWeight.Black), DARKINK, raw = true) }
                Column(Modifier.weight(1f).fillMaxHeight().background(q.c.copy(alpha = .1f)).padding(12.dp, 12.dp), Arrangement.spacedBy(8.dp)) { Txt(q.label, T.h3); if (l.isEmpty()) Txt(q.text, T.small, p.dim); l.forEach { r -> Column(Modifier.fillMaxWidth().graphicsLayer { alpha = up; translationX = (1 - up) * -30.dp.toPx() }.tap(R20, give = .97f) { open(r.trial) }.background(p.card).padding(12.dp, 8.dp)) { Txt(r.trial.what, T.h3, max = 2, raw = true); Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) { Txt(metricName(ctx, r.trial.metric), T.small, p.dim, Modifier.weight(1f), max = 1); Txt(diff(r), T.h3) }; Canvas(Modifier.fillMaxWidth().padding(top = 4.dp).height(20.dp)) { forest(ink, r, 2.2, k) } } } } } } }
    Panel(Modifier.padding(top = 16.dp)) { Txt("How to read the lines", T.h3); Txt("Right is better. The line holds the truth 19 times out of 20, and the grey band is too small to matter.", T.small, p.dim, Modifier.padding(top = 4.dp)) }
    if (left.isNotEmpty()) Panel(Modifier.padding(top = 16.dp)) { Txt("Not tested yet", T.h2); Txt("The bars show how well others know it. Your own tier is still open.", T.small, p.dim); left.take(8).forEach { i -> val q = mechOf(i.what)?.proof ?: Proof.NONE; Row(Modifier.fillMaxWidth().padding(top = 4.dp).tap(R20, give = .98f) { idea(i) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(28.dp, 18.dp)) { proof(ink, q.level, if (q.level >= 4) LEVELS[5] else if (q.level >= 2) LEVELS[3] else p.dim) }; Txt(i.what, T.h3, m = Modifier.weight(1f).padding(horizontal = 12.dp)); Icon(Icons.Rounded.ChevronRight, null, tint = p.dim) } } } }

/** Ideas with a small x-ray of where each one begins. */
@Composable fun IdeaGroup(ctx: Ctx, name: String, l0: List<TrialIdea>, board: List<LabRow>, pick: (TrialIdea) -> Unit) { val p = pal; val ink = labInk(); val k by grow(name, 1200); val l = l0.filter { it.metric.cat in ctx.cats }; if (l.isEmpty()) return
    Panel { Txt(name, T.h2); l.forEach { i -> val x = mechOf(i.what); val got = board.firstOrNull { ideaOf(it.trial.what)?.what == i.what }; Row(Modifier.fillMaxWidth().padding(top = 8.dp).tap(R20, give = .98f) { pick(i) }.background(p.sunk).semantics { role = Role.Button }.padding(12.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(42.dp, 92.dp)) { body(ink, x?.from ?: organOf(i.metric.name), x?.to ?: organOf(i.metric.name), k, 0f, false) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(i.what, T.h3); if (x != null) Txt(x.first, T.small, p.dim, max = 2); ProofLine(x?.proof ?: Proof.NONE, x?.size ?: "", Modifier.padding(top = 6.dp)) }; if (got != null) MarkTile(got.mark, 34.dp) else Icon(Icons.Rounded.ChevronRight, null, tint = p.dim) } } } }

// ---------- inside a report ----------
@Composable fun RigorCard(ctx: Ctx, x: Trial) { val r = remember(ctx.snap, x) { ctx.e.rigor(x) }; val ink = labInk(); val k by grow(x.id, 1300); val p = pal
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).clip(R20).background(p.sunk).padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(112.dp)) { dial(ink, r.score, k) }; Column(Modifier.weight(1f).padding(start = 16.dp)) { Txt("How solid was it?", T.small, p.dim); Txt(r.word, T.h1) } }
        r.checks.forEach { c -> val full = c.has >= c.of; Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (full) Icons.Rounded.CheckCircle else if (c.has > 0) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.RadioButtonUnchecked, null, Modifier.size(20.dp), tint = if (full) LEVELS[5] else if (c.has > 0) LEVELS[3] else p.dim); Column(Modifier.padding(start = 12.dp)) { Txt(c.label, T.body); Txt(c.text, T.small, p.dim) } } }
        Txt("You always knew which day it was. Nobody can hide that from you, so part of it may be hope.", T.small, p.dim, Modifier.padding(top = 12.dp)) } }
/** The days were dealt by chance. Here you can check the cards. */
@Composable fun FairView(ctx: Ctx, x: Trial, k: Float) { val l = remember(ctx.snap, x) { ctx.e.fairness(x) }; val ink = labInk(); if (l.isEmpty()) { Txt("Too few days to compare.", T.body, pal.dim); return }; val span = remember(l) { max(1.0, l.maxOf { max(it.band, abs(it.gap)) } * 1.15) }; Column { l.forEach { f -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(f.label, T.small, m = Modifier.weight(1f)); Icon(if (f.even) Icons.Rounded.Check else Icons.Rounded.PriorityHigh, null, Modifier.size(18.dp), tint = if (f.even) LEVELS[5] else LEVELS[1]) }; Canvas(Modifier.fillMaxWidth().height(28.dp)) { fair(ink, f, span, k) } } } }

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

/** Everything about how it goes, on one page: one thing at a time, what goes with it, and doors to more. */
@Composable fun TrendsScreen() { val ctx = LocalCtx.current; val e = ctx.e; val sn = ctx.snap; val opts = listOf(S.LIFE) + ctx.cats.map { S.of(it) } + listOf(S.SLEEP, S.STEPS, S.STUDY, S.PHONE).filter { it.cat in ctx.cats && ctx.data.shows(it) }; var name by rememberSaveable { mutableStateOf(S.LIFE.name) }; val s = opts.firstOrNull { it.name == name } ?: S.LIFE; var span by rememberSaveable { mutableIntStateOf(30) }; val c = s.cat?.mark ?: pal.go
    PageList("Trends", false) {
        if (young(ctx)) { val left = 3 - e.daysLogged; item { Panel(pad = 20.dp) { Icon(Icons.Rounded.Timeline, null, Modifier.size(48.dp), tint = pal.go); Txt("Your first line needs three days", T.h1, m = Modifier.padding(top = 12.dp)); Txt(if (left == 1) "One more day, and you'll see here how it goes." else if (left < 1) "Tomorrow you'll see here how it goes." else "$left more days, and you'll see here how it goes.", T.body, pal.dim, Modifier.padding(top = 6.dp)); if (!e.logged[e.ti]) BigButton("Log today", m = Modifier.padding(top = 16.dp), icon = Icons.Rounded.Edit) { ctx.nav.go(Page.Log(ctx.today)) } } }; return@PageList }
        sn.w.open.firstOrNull { it.level < 3 }?.let { x -> item { AlertCard(x, sn.w.open.size - 1) { ctx.nav.go(Page.Insight("Alerts")) } } }
        item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { opts.forEach { x -> Pill(if (x == S.LIFE) "Life Score" else if (x.cat != null && x == S.of(x.cat)) x.cat.short else x.label, x == s, x.cat?.c ?: pal.btn) { name = x.name } } } }
        item { val v = e.last(e[s], span); val now = v.filter { it.ok }.let { if (it.isEmpty()) NA else it.average() }; val old = e[s].toList().dropLast(span).takeLast(span).filter { it.ok }.let { if (it.size < min(5, span / 4)) NA else it.average() }; val diff = now - old; val good = if (s.dir < 0) diff < 0 else diff > 0
            Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (now.ok) Fmt.stat(s, now) else "–", T.giant, if (now.ok) pal.ink else pal.dim, max = 1, raw = true); Txt("average of the last $span days", T.small, pal.dim) }; if (diff.ok && old != 0.0) { val k = tone(if (abs(diff / old) < .01) 0 else if (s.dir == 0) 6 else if (good) 5 else 2); Row(Modifier.clip(PILL).background(k.soft).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (diff >= 0) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown, null, Modifier.size(20.dp), tint = k.text); Txt(Fmt.pct(abs(diff / old)), T.h3, k.text, Modifier.padding(start = 6.dp), raw = true) } } }
                Spacer(Modifier.height(12.dp)); Trace(v, c, s.cat == null || s == S.of(s.cat), Modifier.fillMaxWidth().height(170.dp)); Row(Modifier.padding(top = 4.dp)) { Txt(Fmt.dm(e.today - span + 1), T.tiny, pal.dim, Modifier.weight(1f)); Txt("Today", T.tiny, pal.dim) }; Row(Modifier.padding(top = 12.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf(30, 90, 365).forEach { n -> Pill(if (n == 365) "Year" else "$n days", span == n, icon = null, m = Modifier.weight(1f)) { span = n } } } } }
        val say = sn.say; val near = (say.helps.map { it to 1 } + say.hurts.map { it to -1 }).filter { (x, _) -> s == S.LIFE || x.second.about.any { it == s || s.cat != null && s == S.of(s.cat) && it.cat == s.cat } }.take(3)
        item { Panel(pad = 16.dp, onClick = { ctx.nav.go(Page.Insight("Connections")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("What goes with it", T.h2, m = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }; if (near.isEmpty()) Txt(if (e.daysLogged < 20) "Links between things you track appear here after two or three months." else "Nothing is certain enough yet.", T.small, pal.dim, Modifier.padding(top = 4.dp)); near.forEach { (x, m) -> Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (m > 0) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbDown, null, Modifier.size(20.dp), tint = tone(if (m > 0) 5 else 2).text); Txt(x.first, T.body, m = Modifier.padding(start = 12.dp)) } } } }
        sn.fc.all[s]?.takeIf { sn.fc.hasEnough && it.value.ok }?.let { f -> item { Panel(pad = 16.dp, onClick = { ctx.nav.go(Page.Sub("trend:Summary")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.AutoGraph, c, 42.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Tomorrow", T.h3); Txt("Most likely between ${Fmt.stat(s, f.lo)} and ${Fmt.stat(s, f.hi)}", T.small, pal.dim) }; Txt(Fmt.stat(s, f.value), T.h1, raw = true) } } } }
        item { YearPixels(e, s, ctx.today.date().let { d -> if (d.dayOfYear < 32 && e.first.date().year < d.year) d.year - 1 else d.year }) { ctx.nav.go(Page.Log(it)) } }
        item { Doors(ctx, listOf(Door("History", Icons.Rounded.CalendarMonth, Cat.PROD.c) { it.nav.go(Page.Insight("Trends")) }, Door("Links", Icons.Rounded.Hub, Color(0xFF6D2FC0)) { it.nav.go(Page.Insight("Connections")) }, Door("Forecast", Icons.Rounded.AutoGraph, Color(0xFF0B7C93)) { it.nav.go(Page.Sub("trend:Summary")) }, Door("Icarus", Icons.Rounded.NotificationsActive, NO) { it.nav.go(Page.Insight("Alerts")) }, Door("Ask", Icons.Rounded.QuestionAnswer, Color(0xFF6D2FC0)) { it.nav.go(Page.Sub("Ask your days")) }, Door("Records", Icons.Rounded.Leaderboard, Color(0xFFC96A00)) { it.nav.go(Page.Sub("Records")) }, Door("Recaps", Icons.Rounded.AutoAwesome, Color(0xFF2468D8)) { it.nav.go(Page.Sub("Recaps")) }, Door("Studies", Icons.Rounded.School, Cat.HEALTH.c) { it.nav.go(Page.Sub("Studies")) }, Door("Doctor", Icons.Rounded.MedicalServices, Color(0xFF2468D8)) { it.nav.go(Page.Sub("For your doctor")) }), "Look closer") } } }
/** One line: every day as a faint dot, the usual course as a stroke, the area below it lit. */
@Composable private fun Trace(v: List<Double>, c: Color, score: Boolean, m: Modifier) { val g by grow(v.size to v.lastOrNull(), 900); val dim = pal.dim; val line = pal.line; Canvas(m) { val on = v.filter { it.ok }; if (on.size < 2) return@Canvas; var lo = on.min(); var hi = on.max(); if (score) { lo = min(lo, 40.0); hi = 100.0 }; val pad = (hi - lo).coerceAtLeast(1e-6) * .08; lo -= pad; hi += pad; fun y(x: Double) = (size.height * (1 - (x - lo) / (hi - lo))).toFloat()
        fun x(i: Int) = size.width * i / (v.size - 1)
        for (k in 0..3) drawLine(line, Offset(0f, size.height * k / 3), Offset(size.width, size.height * k / 3), 1.dp.toPx())
    val w = max(3, v.size / 12); val avg = v.indices.map { i -> v.subList(max(0, i - w + 1), i + 1).filter { it.ok }.let { if (it.isEmpty()) NA else it.average() } }; val p = Path(); val f = Path(); var first = -1; var last = 0; avg.forEachIndexed { i, a -> if (a.ok) { if (first < 0) { p.moveTo(x(i), y(a)); f.moveTo(x(i), size.height); f.lineTo(x(i), y(a)); first = i } else { p.lineTo(x(i), y(a)); f.lineTo(x(i), y(a)) }; last = i } }; f.lineTo(x(last), size.height); f.close()
    clipRect(right = size.width * g + 6.dp.toPx()) { drawPath(f, Brush.verticalGradient(listOf(c.copy(alpha = .30f), Color.Transparent))); if (v.size <= 100) v.forEachIndexed { i, a -> if (a.ok) drawCircle(dim.copy(alpha = .5f), 2.2.dp.toPx(), Offset(x(i), y(a))) }; drawPath(p, c, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); if (avg[last].ok) { drawCircle(c.copy(alpha = .3f), 9.dp.toPx(), Offset(x(last), y(avg[last]))); drawCircle(Color.White, 4.dp.toPx(), Offset(x(last), y(avg[last]))) } } } }

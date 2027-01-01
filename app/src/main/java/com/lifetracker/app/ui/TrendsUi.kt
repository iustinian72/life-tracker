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

/** Everything about how it goes, on one page: one thing at a time, what moves it, and doors to more. */
@Composable fun TrendsScreen() { val ctx = LocalCtx.current; val e = ctx.e; val sn = ctx.snap; val opts = listOf(S.LIFE) + ctx.cats.map { S.of(it) } + listOf(S.SLEEP, S.STEPS, S.STUDY, S.PHONE).filter { it.cat in ctx.cats && ctx.data.shows(it) }; var name by rememberSaveable { mutableStateOf(S.LIFE.name) }; val s = opts.firstOrNull { it.name == name } ?: S.LIFE; var span by rememberSaveable { mutableIntStateOf(30) }; val c = s.cat?.line ?: pal.go
    val long = if (span == 0) e.n else span; val v = remember(sn, s, long) { e.last(e[s], long) }; val now = remember(v) { mean(v) }; val label = if (s == S.LIFE) "Life Score" else if (s.cat != null && s == S.of(s.cat)) s.cat.short else s.label
    PageList("Trends", false, head = SkyText(if (young(ctx)) "" else "Pick what you want to see", if (now.ok && !young(ctx)) Fmt.stat(s, now) else "Trends", if (now.ok && !young(ctx)) "on average" else "", c)) {
        if (young(ctx)) { val left = 3 - e.daysLogged; item { Block(pad = 20.dp) { Icon(Icons.Rounded.Timeline, null, Modifier.size(48.dp), tint = pal.go); Txt("Your first line needs three days", T.h1, m = Modifier.padding(top = 12.dp)); Txt(if (left == 1) "One more day, and you'll see here how it goes." else if (left < 1) "Tomorrow you'll see here how it goes." else "$left more days, and you'll see here how it goes.", T.body, pal.dim, Modifier.padding(top = 6.dp)); if (!e.logged[e.ti]) BigButton("Log today", m = Modifier.padding(top = 16.dp), icon = Icons.Rounded.Edit) { ctx.nav.go(Page.Log(ctx.today)) } } }; return@PageList }
        item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { opts.forEach { x -> val on = x == s; val g = if (on) x.cat?.c ?: pal.btn else pal.sunk; Box(Modifier.tap(R16, give = .95f) { name = x.name }.background(g).semantics { selected = on; role = Role.Tab }.padding(horizontal = 14.dp, vertical = 12.dp)) { Txt(if (x == S.LIFE) "Life Score" else if (x.cat != null && x == S.of(x.cat)) x.cat.short else x.label, T.h3, if (on) onto(g) else x.cat?.mark ?: pal.go, max = 1) } } } }
        item { val old = mean(e[s].toList().dropLast(long).takeLast(long).let { l -> if (l.count { it.ok } < min(5, long / 4)) emptyList() else l }); val diff = now - old; val good = if (s.dir < 0) diff < 0 else diff > 0
            Column(Modifier.padding(horizontal = 6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (now.ok) Fmt.stat(s, now) else "–", T.giant, if (now.ok) pal.ink else pal.dim, max = 1, raw = true); Column(Modifier.weight(1f).padding(start = 16.dp)) { Txt(if (span == 0) "on average since you began" else "on average in $span days", T.body, max = 2); if (diff.ok && old != 0.0) { val p = abs(diff / old); if (p < .01) Txt("the same as before", T.h3, pal.dim) else if (s.dir != 0 && good) GoodWord("${Fmt.pct(p)} better than before") else Txt(if (diff > 0) "${Fmt.pct(p)} more than before" else "${Fmt.pct(p)} less than before", T.h3, if (s.dir == 0) pal.dim else tone(2).text, max = 2) } } }
                val (line, step) = remember(v) { thin(v) }; val from = e.today - long + 1; StepLine(line, c, Modifier.fillMaxWidth().height(190.dp).padding(top = 6.dp), tr(label) + ", " + tr("on average") + " " + Fmt.stat(s, now), marks = step == 1, band = true, label = { Fmt.stat(s, it) }, day = { Fmt.dm(from + it) }); Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                Row(Modifier.padding(top = 4.dp)) { Txt(if (long > 330) Fmt.date(from) else Fmt.dm(from), T.small, pal.dim, Modifier.weight(1f)); if (step > 1) Txt("each point is $step days", T.small, pal.dim, Modifier.weight(1f), align = TextAlign.Center); Txt("Today", T.small, pal.ink, Modifier.weight(1f), align = TextAlign.End) }
                Row(Modifier.padding(top = 12.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf(30, 90, 365, 0).forEach { n -> Pill(when (n) { 365 -> "Year"; 0 -> "All"; else -> "$n days" }, span == n, icon = null, m = Modifier.weight(1f), pad = 4.dp) { span = n } } } } }
        sn.w.open.firstOrNull { it.level < 3 }?.let { x -> item { AlertCard(x, sn.w.open.size - 1) { ctx.nav.go(Page.Insight("Alerts")) } } }
        val say = sn.say; val near = (say.helps.map { it to 1 } + say.hurts.map { it to -1 }).filter { (x, _) -> s == S.LIFE || x.second.about.any { it == s || s.cat != null && s == S.of(s.cat) && it.cat == s.cat } }.take(4)
        item { Column(Modifier.fillMaxWidth().tap(R20, give = .99f) { ctx.nav.go(Page.Insight("Connections")) }.semantics(true) { role = Role.Button }.padding(horizontal = 6.dp, vertical = 8.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("What goes with it", T.h2, m = Modifier.weight(1f)); Txt("All links", T.h3, pal.go); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) }; if (near.isEmpty()) Txt(if (e.daysLogged < 20) "Links between things you track appear here after two or three months." else "Nothing is certain enough yet.", T.body, pal.dim, Modifier.padding(top = 4.dp))
                near.forEach { (x, m) -> val k = if (m > 0) good else tone(2).text; Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(x.first, T.body, m = Modifier.weight(1f).padding(end = 12.dp)); Icon(if (m > 0) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbDown, tr(if (m > 0) "helps" else "gets in the way"), Modifier.size(18.dp), tint = k) }; BlockBar(x.second.strength, k, Modifier.padding(top = 6.dp)) }; if (near.isNotEmpty()) Txt("The longer the bar, the closer the two go together. That is no proof.", T.small, pal.dim, Modifier.padding(top = 10.dp)) } }
        item { YearCard(ctx, s, c) }
        val wd = e.weekdayMeans[s.ordinal].toList(); if (wd.all { it.ok } && e.daysLogged >= 21) item { WeekTiles(wd, s, c) }
        if (e.n >= 90) { val a = mean(e[s].toList().take(30)); val b = mean(e[s].toList().takeLast(30)); if (a.ok && b.ok) item { Block { Txt("Then and now", T.h3); Row(Modifier.padding(top = 10.dp)) { Column(Modifier.weight(1f)) { Txt("your first 30 days", T.small, pal.dim, max = 2); Txt(Fmt.stat(s, a), T.huge, pal.dim, raw = true) }; Column(Modifier.weight(1f)) { Txt("the last 30 days", T.small, pal.dim, max = 2); Txt(Fmt.stat(s, b), T.huge, pal.ink, raw = true) } } } } }
        sn.fc.all[s]?.takeIf { sn.fc.hasEnough && it.value.ok }?.let { f -> item { Block(onClick = { ctx.nav.go(Page.Sub("trend:Summary")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f).padding(end = 12.dp)) { Txt("Tomorrow", T.h3); Txt("Most likely between ${Fmt.stat(s, f.lo)} and ${Fmt.stat(s, f.hi)}", T.small, pal.dim) }; Txt(Fmt.stat(s, f.value), T.huge, raw = true); Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } } } }
        item { Doors(ctx, listOf(Door("History", Icons.Rounded.CalendarMonth, Cat.PROD.c) { it.nav.go(Page.Insight("Trends")) }, Door("Links", Icons.Rounded.Hub, Old.c6D2FC0) { it.nav.go(Page.Insight("Connections")) }, Door("Forecast", Icons.Rounded.AutoGraph, Old.c0B7C93) { it.nav.go(Page.Sub("trend:Summary")) }, Door("Icarus", Icons.Rounded.NotificationsActive, NO) { it.nav.go(Page.Insight("Alerts")) }, Door("Ask", Icons.Rounded.QuestionAnswer, Old.c6D2FC0) { it.nav.go(Page.Sub("Ask your days")) }, Door("Records", Icons.Rounded.Leaderboard, Old.cC96A00) { it.nav.go(Page.Sub("Records")) }, Door("Recaps", Icons.Rounded.AutoAwesome, Old.c2468D8) { it.nav.go(Page.Sub("Recaps")) }, Door("Studies", Icons.Rounded.School, Cat.HEALTH.c) { it.nav.go(Page.Sub("Studies")) }, Door("Doctor", Icons.Rounded.MedicalServices, Old.c2468D8) { it.nav.go(Page.Sub("For your doctor")) }), "Look closer") } } }
private fun mean(l: List<Double>) = l.filter { it.ok }.let { if (it.isEmpty()) NA else it.average() }
/** A long time as at most 73 steps, each the average of as many days as the second number says. Nothing is left out. */
fun thin(v: List<Double>): Pair<List<Double>, Int> { val k = if (v.size <= 45) 1 else ((v.size + 72) / 73).coerceAtLeast(2); return (if (k == 1) v else v.chunked(k).map(::mean)) to k }

/** The year as a wheel. A tap on a ray reads its day in the middle. */
@Composable private fun YearCard(ctx: Ctx, s: S, c: Color) { val e = ctx.e; val year = ctx.today.date().let { d -> if (d.dayOfYear < 32 && e.first.date().year < d.year) d.year - 1 else d.year }; val v = remember(ctx.snap, s, year) { yearDays(e, s, year) }; val first = java.time.LocalDate.of(year, 1, 1).ep(); var sel by remember(s, year) { mutableStateOf<Int?>(null) }
    Block { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Your year, $year", T.h3, m = Modifier.weight(1f)); Txt(if (sel == null) "each ray is a day" else "Open day", if (sel == null) T.small else T.h3, if (sel == null) pal.dim else pal.go, if (sel == null) Modifier else Modifier.tap(R16) { sel?.let { ctx.nav.go(Page.Log(it)) } }.padding(vertical = 8.dp)) }
        val day = sel ?: e.date(e.li); val i = e.idx(day); val x = if (i in 0 until e.n) e[s][i] else NA; BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) { YearWheel(v, min(maxWidth, 300.dp), say = "Your year, one ray for each day", pick = { k -> sel = (first + k).takeIf { it <= ctx.today } }) { Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) { Fit(if (x.ok) Fmt.stat(s, x) else "–", T.giant, pal.ink); Txt(if (day == ctx.today) "today" else if (day == ctx.today - 1) "yesterday" else Fmt.wdm(day), T.body, pal.dim, max = 2, align = TextAlign.Center) } } }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Txt("hard day", T.small, pal.dim); yearRamp().forEach { Box(Modifier.size(CELL * 8).background(it)) }; Txt("great day", T.small, pal.dim) } } }

/** The seven days of the week, the best one in full colour. */
@Composable private fun WeekTiles(v: List<Double>, s: S, c: Color) { val best = if (s.dir == 0) -1 else if (s.dir > 0) v.indices.maxByOrNull { v[it] }!! else v.indices.minByOrNull { v[it] }!!; val lo = v.min(); val hi = v.max()
    Block { Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Your days of the week", T.h3, m = Modifier.weight(1f)); if (best >= 0) Txt("best: ${Fmt.WDL[best]}", T.h3, pal.go, max = 1) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { v.forEachIndexed { i, x -> val k = if (hi - lo < 1e-9) .5 else (x - lo) / (hi - lo); val g = if (i == best) c else lerp(pal.sunk, c, .10f + .28f * (if (s.dir < 0) 1 - k else k).toFloat()); Column(Modifier.weight(1f).semantics(true) {}, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(46.dp).clip(R16).background(g), Alignment.Center) { Fit(Fmt.stat(s, x), T.h3, if (i == best) onto(c) else pal.ink, Modifier.padding(horizontal = 2.dp)) }; Txt(tr(Fmt.WD[i]).take(1).uppercase(), T.small, if (i == best) pal.ink else pal.dim, Modifier.padding(top = 4.dp), raw = true) } } } } }

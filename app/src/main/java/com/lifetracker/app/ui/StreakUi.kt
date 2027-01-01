package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** The hotter the flame, the longer the streak. */
fun fireColor(n: Int) = if (n < 3) Old.c8A6D3B else if (n < 14) Old.cC96A00 else if (n < 50) Old.cD4491A else if (n < 100) Old.cC72C3B else if (n < 365) Old.c8B3FD1 else Old.c1F63D6
fun fireName(n: Int) = if (n == 0) "No flame yet" else if (n < 3) "Spark" else if (n < 14) "Flame" else if (n < 50) "Fire" else if (n < 100) "Blaze" else if (n < 365) "Violet fire" else "Blue fire"

/** Small flame on Home. Opens the streak page. */
@Composable fun FirePill(ctx: Ctx) { val n = logStreak(ctx).let { if (ctx.e.logged[ctx.e.ti]) it else it - 1 }; if (n < 1) return; val safe = ctx.e.logged[ctx.e.ti]; val c = fireColor(n)
    Row(Modifier.tap(BLOB, give = .88f) { ctx.nav.go(Page.Sub("Streaks")) }.background(if (safe) c else pal.sunk).semantics { spoken = if (n == 1) "1 day in a row. Open streaks" else "$n days in a row. Open streaks" }.padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(20.dp), tint = if (safe) onto(c) else pal.dim); Txt("$n", T.h3, if (safe) onto(c) else pal.dim, Modifier.padding(start = 4.dp)) } }

/** Seven days as dots, today last. They fill one after the other. */
@Composable fun WeekDots(ctx: Ctx, on: Color, off: Color, ink: Color, a: (Int) -> Boolean = { it in 0 until ctx.e.n && (ctx.e.logged[it] || it == ctx.e.ti && !ctx.store.day(ctx.today).isEmpty) }) { val g by grow(Unit, 1100); Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { for (k in 6 downTo 0) { val i = ctx.e.ti - k; val hit = a(i) && g * 7 >= 6 - k; Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(34.dp).clip(BLOB).background(if (hit) on else off), Alignment.Center) { if (hit) Icon(Icons.Rounded.Check, null, Modifier.pop().size(20.dp), tint = ink) }; Txt(Fmt.WD[Fmt.wd(ctx.today - k) - 1], T.tiny, m = Modifier.padding(top = 4.dp)) } } } }

@Composable fun StreaksScreen(start: String = "Streaks") { var tab by rememberSaveable(start) { mutableStateOf(start) }; var wide by rememberSaveable { mutableStateOf(false) }; val ctx = LocalCtx.current; val e = ctx.e; val log = e[Streak.LOG]; val safe = e.logged[e.ti]; val n = e.streakNow(Streak.LOG); val best = e.streakBest(Streak.LOG); val next = nextStep(n); val prev = lastStep(n); val all = remember(ctx.snap) { runs(log) }; var open by remember { mutableStateOf<String?>(null) }; var every by rememberSaveable { mutableStateOf(false) }
    fun range(r: Run) = "${Fmt.dm(e.date(r.from))} to ${Fmt.date(e.date(r.to))}"
    PageList("Streaks", top = { Tabs(listOf("Streaks", "Records", "Top 10"), tab) { tab = it } }) {
        if (tab == "Records") { item { ChaseCard(ctx) }; item { Duo(ctx.snap.w.records) { r, m -> Stat(r.label, r.value, m, r.detail) } }; return@PageList }
        if (tab == "Top 10") { item { Txt("Days, weeks and months with at least 3 logged days", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }; item { val opts = if (wide) S.entries.filter { it != S.WORKOUT && it != S.PARTNER && (it.cat == null || it.cat in ctx.cats) && ctx.data.shows(it) } else listOf(S.LIFE) + ctx.cats.map { S.of(it) }; Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { TopTen(ctx, opts); Pill(if (wide) "Only scores" else "All stats", icon = if (wide) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore) { wide = !wide } } }; return@PageList }
        item { val c = fireColor(n); val z = loop(1500, 0f); Column(Modifier.rise().fillMaxWidth().clip(R28).background(ground(listOf(c, lerp(c, Color.Black, .45f))) { Brush.verticalGradient(it) }).drawBehind { val k = z.value * 6.2832f; for (i in 0 until 9) { val u = ((z.value + i / 9f) % 1f); drawCircle(Color.White.copy(alpha = .16f * (1 - u)), (3 + i % 3 * 2).dp.toPx(), Offset(size.width * (.08f + .1f * i) + sin(k + i) * 8, size.height * (1 - u))) } }.padding(20.dp)) { CompositionLocalProvider(LocalContentColor provides Color.White) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(92.dp).graphicsLayer { val s = 1 + .05f * sin(z.value * 6.2832f); scaleX = s; scaleY = 2 - s; translationY = (s - 1) * 30 }); Column(Modifier.padding(start = 12.dp)) { Count(n.toDouble(), T.giant); Txt(if (n == 1) "day in a row" else "days in a row", T.h3); Txt(fireName(n), T.small) } }
            Spacer(Modifier.height(16.dp)); WeekDots(ctx, Color.White, Color.White.copy(alpha = .22f), c)
            Spacer(Modifier.height(16.dp)); val left = java.time.LocalTime.now().let { 24 * 60 - it.hour * 60 - it.minute }; Txt(if (safe) "Today counts. You're safe until tomorrow night." else if (e.paused[e.ti]) "Paused. It waits for you." else if (n > 0) "${Fmt.dur(left / 60.0)} left to log today and keep it." else "Log anything today and it starts.", T.h3)
            Spacer(Modifier.height(12.dp)); Bar((n - prev).toDouble() / (next - prev), Color.White, bg = Color.White.copy(alpha = .25f), h = 14.dp); Row(Modifier.padding(top = 4.dp)) { Txt("$prev", T.small, m = Modifier.weight(1f)); Txt("${next - n} to go until $next", T.small) } } } }
        if (ctx.data.breakOn(ctx.today) != null) item { BreakCard(ctx) } else if (n > 0 && !ctx.store.demo) item { BigButton("Take a break", pal.card, pal.ink, icon = Icons.Rounded.PauseCircle) { ctx.quick("Break") } }
        if (!safe) item { BigButton("Log today", fireColor(max(3, n)), icon = Icons.Rounded.EditNote) { ctx.nav.go(Page.Log(ctx.today)) } }
        item { Duo(listOf(Triple("Longest", "$best ${if (best == 1) "day" else "days"}", Icons.Rounded.EmojiEvents), Triple("Days logged", "${e.daysLogged}", Icons.Rounded.CalendarMonth), Triple("Of all days", Fmt.pct(e.daysLogged.toDouble() / e.n), Icons.Rounded.PieChart), Triple("Runs of 7+", "${all.count { it.days >= 7 }}", Icons.Rounded.Repeat)) + comebacks(e).let { c -> if (c.gaps.isEmpty()) emptyList() else listOf(Triple("Comebacks", "${c.gaps.size}", Icons.Rounded.Replay), Triple("Back after, usually", c.usual.let { u -> "${Fmt.trim((u * 10).roundToInt() / 10.0)} ${if (u == 1.0) "day" else "days"}" }, Icons.Rounded.Timelapse)) }) { (l, v, i), m -> Stat(l, v, m, icon = i, mark = false) } }
        item { Panel { Txt("Milestones", T.h2); Txt("Reached once, yours for good", T.small, pal.dim); Spacer(Modifier.height(12.dp)); STEPS_UP.take(12).chunked(4).forEach { r -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { r.forEach { s -> val got = best >= s; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(54.dp).clip(BLOB).background(if (got) fireColor(s) else pal.sunk), Alignment.Center) { if (got) Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(50.dp), tint = Color.White.copy(alpha = .2f)); Txt("$s", T.h2, if (got) Color.White else pal.dim) }; Txt(if (got) "Reached" else "${s - n} to go", T.tiny, pal.dim, Modifier.padding(top = 4.dp)) } } } } } }
        item { Panel { Txt("Last 12 weeks", T.h2); Txt("Tap a day to open it", T.small, pal.dim); Spacer(Modifier.height(12.dp)); val mon = ctx.today - Fmt.wd(ctx.today) + 1 - 77; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { for (w in 0 until 12) Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { for (d in 0 until 7) { val x = mon + w * 7 + d; val i = e.idx(x); val on = i in 0 until e.n && e.logged[i]; val rest = i in 0 until e.n && !on && e.paused[i]; Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(TINY).background(if (x > ctx.today) Color.Transparent else if (on) lerp(pal.card, fireColor(log[i]), .55f + .45f * min(1f, log[i] / 30f)) else pal.sunk).then(if (x <= ctx.today && i >= 0) Modifier.clickable { ctx.nav.go(Page.Log(x)) } else Modifier).semantics { spoken = Fmt.wdm(x) + if (on) ", logged" else if (rest) ", on a break" else "" }, Alignment.Center) { if (rest) Icon(Icons.Rounded.Pause, null, Modifier.fillMaxSize(.7f), tint = pal.dim) } } } } } }
        if (all.isNotEmpty()) item { Panel(pad = 16.dp) { Txt("Your longest runs", T.h2); all.take(4).forEachIndexed { k, r -> Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${k + 1}", T.h2, pal.dim, Modifier.width(26.dp)); Column(Modifier.weight(1f)) { Txt("${r.days} ${if (r.days == 1) "day" else "days"}", T.h3); Bar(r.days.toDouble() / all[0].days, fireColor(r.days), h = 8.dp); Txt(range(r) + if (r.to >= e.ti - 1 && n > 0) ", still going" else "", T.small, pal.dim) } } } } }
        val goals = Streak.entries.filter { it != Streak.LOG && (it != Streak.COUNTER || ctx.data.counterOn) && Recap.STREAK_CAT[it]?.let { c -> c in ctx.cats } != false && e.streakBest(it) > 0 }.map { Triple(it.label, e[it], e.streakNow(it)) }.sortedByDescending { it.third }
        val few = goals.size > 5 && !every && ctx.store.edition != Edition.ACE
        listOf("Goals" to if (few) goals.take(4) else goals).forEach { (t, l) -> if (l.isNotEmpty()) { item { Head(t, "Tap one for its history", icon = Icons.Rounded.Flag) }
            items(l, key = { t + it.first }) { (name, a, now) -> val top = a.max(); val id = t + name; val o = open == id; Panel(pad = 14.dp, onClick = { open = if (o) null else id }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(BLOB).background(if (now > 0) fireColor(now) else pal.sunk), Alignment.Center) { Txt("$now", T.h2, if (now > 0) Color.White else pal.dim, max = 1) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(name, T.h3, max = 1); Txt(if (now > 0 && now >= top) "Your best ever" else if (now > 0) "Best $top, ${top - now + 1} more to beat it" else "Best $top", T.small, if (now > 0 && now >= top) tone(5).text else pal.dim) }; iconFor(name)?.let { Icon(it, null, tint = pal.dim) } }
                Row(Modifier.padding(top = 12.dp).fillMaxWidth(), Arrangement.spacedBy(4.dp)) { for (i in max(0, e.ti - 20)..e.ti) Box(Modifier.weight(1f).height(10.dp).clip(BLOB).background(if (a[i] > 0) fireColor(a[i]) else pal.sunk)) }
                AnimatedVisibility(o) { Column(Modifier.padding(top = 12.dp)) { val r = runs(a); val d = (max(0, e.ti - 29)..e.ti).filter { e.logged[it] }; KV("Hit rate, last 30 days", if (d.isEmpty()) "–" else Fmt.pct(d.count { a[it] > 0 }.toDouble() / d.size), icon = Icons.Rounded.MyLocation); KV("Next milestone", "${nextStep(now)}", icon = Icons.Rounded.Flag); KV("Times you reached 7", "${r.count { it.days >= 7 }}", icon = Icons.Rounded.Repeat); r.take(3).forEachIndexed { k, x -> KV(if (k == 0) "Longest" else if (k == 1) "Second" else "Third", "${x.days} d", range(x), icon = Icons.Rounded.LocalFireDepartment) } } } } } } }
        if (few) item { BigButton("Show all ${goals.size}", pal.card, pal.ink, icon = Icons.Rounded.UnfoldMore) { every = true } }
        if (Cat.HABITS in ctx.cats) item { Panel(pad = 8.dp) { LinkRow("Habit streaks", "Each habit with its streak and how often you do it", Icons.Rounded.Checklist, Cat.HABITS.c) { ctx.nav.go(Page.Line(Cat.HABITS)) } } }
        item { Note("A missed day starts a streak again. Sick days and holidays only pause it. Your milestones and longest runs always stay.") } } }

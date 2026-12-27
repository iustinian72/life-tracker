// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

/** The signature element: each category is a transit line, each day a stop. Height is the score, bends run at 45 degrees. */
@Composable
fun ScoreMap(ctx: Ctx, days: Int = 8, onDay: (Int) -> Unit) {
    val e = ctx.e; val p = pal; val tm = rememberTextMeasurer(); val grow = remember { Animatable(0f) }; val calm = LocalCalm.current; val train = remember { Animatable(0f) }; val pulse = remember { Animatable(0f) }
    LaunchedEffect(Unit) { if (calm) grow.snapTo(1f) else { grow.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)); train.animateTo(1f, tween(2100, easing = FastOutSlowInEasing)); repeat(3) { pulse.snapTo(0f); pulse.animateTo(1f, tween(1000)) } } }
    var pick by remember { mutableStateOf<Int?>(null) }; val hap = androidx.compose.ui.platform.LocalHapticFeedback.current; val mx by animateFloatAsState((pick ?: (days - 1)).toFloat(), spring(.7f, 500f), label = "")
    val first = ctx.today - days + 1; val cats = ctx.cats; val marks = Cat.entries.associateWith { it.mark }
    // rank lanes per day so lines never sit on top of each other
    val lanes = remember(ctx.snap, cats) { (0 until days).map { k -> val i = e.idx(first + k); cats.map { c -> c to (if (i in 0 until e.n) e[S.of(c)][i] else NA) }.filter { it.second.ok }.sortedByDescending { it.second }.fold(ArrayList<Pair<Cat, Double>>()) { l, (c, v) -> val y = 100 - v; l += c to (if (l.isEmpty()) y else max(y, l.last().second + 6.5)); l }.let { l -> val over = (l.lastOrNull()?.second ?: 0.0) - 100; l.mapIndexed { j, (c, y) -> c to if (over > 0) max(j * 6.5, y - over) else y } }.toMap() } }
    Canvas(Modifier.fillMaxWidth().height(190.dp).semantics { spoken = "Map of your category scores over the last $days days. Higher is better." }.pointerInput(first) { fun at(x: Float) = (x / size.width * days).toInt().coerceIn(0, days - 1)
            detectHorizontalDragGestures({ pick = at(it.x) }, { pick = null }, { pick = null }) { ch, _ -> ch.consume(); val k = at(ch.position.x); if (k != pick) { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); pick = k } } }.pointerInput(first) { detectTapGestures { o -> onDay(first + (o.x / size.width * days).toInt().coerceIn(0, days - 1)) } }) {
        val deep = (lanes.flatMap { it.values }.maxOrNull() ?: 100.0).coerceIn(45.0, 100.0) + 4; val slot = size.width / days; val top = 16.dp.toPx(); val bot = size.height - 34.dp.toPx(); fun x(k: Int) = slot * (k + .5f)
fun y(v: Double) = (top + v / deep * (bot - top)).toFloat()
        // today marker
        drawRoundRect(p.card.copy(alpha = .75f), Offset(slot * (mx + .5f) - slot * .4f, 2f), Size(slot * .8f, size.height - 4f), CornerRadius(slot * .4f))
        clipRect(right = size.width * grow.value) {
            cats.forEach { c -> val pt = Path(); var prev: Offset? = null; var pk = 0
                for (k in 0 until days) { val v = lanes[k][c] ?: continue; val o = Offset(x(k), y(v)); val q = prev
                    if (q == null) { pt.moveTo(o.x - slot * .42f, o.y); pt.lineTo(o.x, o.y) } else { val dy = o.y - q.y; val run = min(abs(dy), o.x - q.x - 6f); val mid = (q.x + o.x) / 2; pt.lineTo(mid - run / 2, q.y); pt.lineTo(mid + run / 2, o.y); pt.lineTo(o.x, o.y) }; prev = o; pk = k }
                drawPath(pt, p.map, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.cornerPathEffect(14f))); drawPath(pt, marks.getValue(c), style = Stroke(5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.cornerPathEffect(14f)))
                // a train runs along the line once and stops at today
                if (train.value > 0f && train.value < 1f) { val pm = PathMeasure(); pm.setPath(pt, false); val at = pm.length * train.value; if (pm.length > 0) { val o = pm.getPosition(at); val tg = pm.getTangent(at); rotate(atan2(tg.y, tg.x) * 180f / PI.toFloat(), o) { val w = 22.dp.toPx(); val hh = 11.dp.toPx(); drawRoundRect(Color.White, Offset(o.x - w / 2 - 2, o.y - hh / 2 - 2), Size(w + 4, hh + 4), CornerRadius(hh)); drawRoundRect(marks.getValue(c), Offset(o.x - w / 2, o.y - hh / 2), Size(w, hh), CornerRadius(hh)); for (q in -1..1) drawCircle(Color.White, 1.6.dp.toPx(), Offset(o.x + q * w * .26f, o.y)) } } } }
            for (k in 0 until days) lanes[k].forEach { (c, v) -> if (k == days - 1) { if (pulse.value > 0f && pulse.value < 1f) drawCircle(marks.getValue(c).copy(alpha = .5f * (1 - pulse.value)), (4 + 12 * pulse.value).dp.toPx(), Offset(x(k), y(v))); drawCircle(marks.getValue(c), 6.dp.toPx(), Offset(x(k), y(v))); drawCircle(Color.White, 3.4.dp.toPx(), Offset(x(k), y(v))) } else drawCircle(Color.White, 2.2.dp.toPx(), Offset(x(k), y(v))) }
        }
        if (lanes.count { it.isNotEmpty() } < 2) { val t = tm.said("Each category draws a line here.\nHigher is better. Two days make a map.", T.small.copy(color = p.dim)); drawText(t, topLeft = Offset(20.dp.toPx(), (bot - t.size.height) / 2)) }
        pick?.let { k -> val i = e.idx(first + k); val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; if (v.ok) { val t = tm.said(Fmt.n0(v), T.h2.copy(color = Color.White)); val w = t.size.width + 28f; val o = Offset((x(k) - w / 2).coerceIn(4f, size.width - w - 4), 6f); drawRoundRect(p.btn, o, Size(w, t.size.height + 10f), CornerRadius(40f)); drawText(t, topLeft = Offset(o.x + 14, o.y + 5)) } }
        for (k in 0 until days) { val d = first + k; val t = tm.said(if (k == days - 1) "Today" else Fmt.WD[Fmt.wd(d) - 1], T.tiny.copy(color = if (k == days - 1) p.ink else p.dim)); drawText(t, topLeft = Offset(x(k) - t.size.width / 2, bot + 12.dp.toPx())) }
    }
}

/** Full-width coloured line row. Swipe for 7 days, 30 days and tomorrow. */
@Composable
fun LineRow(ctx: Ctx, c: Cat, onClick: () -> Unit) {
    val s = S.of(c); val e = ctx.e; val f = ctx.snap.fc[s]; val i = e.li
    val pages = listOf(Triple(if (i == e.ti) "today" else "yesterday", e[s][i], keyLine(ctx, c, i)), Triple("7-day average", e.mean(s, 7), "Week before: ${Fmt.n0(e.mean(s, 7, 7))}"), Triple("30-day average", e.mean(s, 30), "Target ${Fmt.n0(e.target(c))}"),
        Triple("tomorrow", if (ctx.snap.fc.hasEnough) f.value else NA, if (ctx.snap.fc.hasEnough) "Likely ${Fmt.n0(f.lo)} to ${Fmt.n0(f.hi)}" else "Forecasts start after 14 days"))
    val st = rememberPagerState { pages.size }; val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    val small = T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    Box(Modifier.rise().fillMaxWidth().tap(R28, give = .97f, onLong = { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); ctx.quick("cat:" + c.name) }, onClick = onClick).background(c.c)) {
        Box(Modifier.matchParentSize()) { Icon(c.icon, null, Modifier.align(Alignment.CenterEnd).offset(x = (-58).dp).requiredSize(118.dp).graphicsLayer { rotationZ = -14f }, tint = Color.White.copy(alpha = .09f)) }
        HorizontalPager(st) { k -> val (when_, v, sub) = pages[k]
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(c.icon, null, Modifier.size(34.dp), tint = c.on); Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Txt(c.short, T.h1, c.on, max = 1); Txt(sub, small, c.on, max = 1) }
                Column(horizontalAlignment = Alignment.End) { Row(verticalAlignment = Alignment.CenterVertically) { markIcon(levelMark(Level.score(v, e.target(c))))?.let { Icon(it, LEVEL_NAMES[Level.score(v, e.target(c))], Modifier.size(20.dp), tint = Color.White); Spacer(Modifier.width(4.dp)) }; Count(v, T.huge, c.on) }; Txt(when_, small, c.on, max = 1) }
            } }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), Arrangement.spacedBy(5.dp)) { repeat(pages.size) { val w by animateDpAsState(if (it == st.currentPage) 16.dp else 5.dp, label = ""); Box(Modifier.size(w, 5.dp).clip(CircleShape).background(c.on.copy(alpha = if (it == st.currentPage) 1f else .45f))) } }
    }
}
private fun keyLine(ctx: Ctx, c: Cat, i: Int): String { val e = ctx.e; fun f(s: S, pre: String = "", post: String = "") = if (i in 0 until e.n && e[s][i].ok) pre + Fmt.stat(s, e[s][i]) + post else null
    fun line(vararg x: String?) = x.filterNotNull().joinToString(", ").ifEmpty { "Nothing logged yet" }.replaceFirstChar { it.uppercase() }
return when (c) {
    Cat.HEALTH -> line(f(S.SLEEP, post = " sleep"), f(S.STEPS, post = " steps")); Cat.NUTR -> line(f(S.KCAL), f(S.WATER, post = " water")); Cat.PROD -> line(f(S.STUDY, post = " study"), f(S.FOCUS, "focus ")); Cat.MOOD -> line(f(S.MOOD, "mood "), f(S.SOCIAL, "sociability "))
    Cat.SCREEN -> line(f(S.SCREEN, post = " screen"), f(S.COUNTER, "counter ")); Cat.HABITS -> if (e.habitTotal[i] == 0) "No habits yet" else "${(0 until HABIT_SLOTS).count { e.habitDone[it][i] && e.habitNames[it][i].isNotBlank() }} of ${e.habitTotal[i]} done"; Cat.FIN -> "Safe to spend ${Fmt.n0(ctx.snap.money.safeToSpend)} lei a day" } }

@Composable
fun HomeScreen() {
    val list = rememberLazyListState(); val ctx = LocalCtx.current; val again = ctx.nav.again; LaunchedEffect(again) { if (again > 0) list.animateScrollToItem(0) }; val e = ctx.e; val sn = ctx.snap; val w = sn.w; val nav = ctx.nav
    Box(Modifier.fillMaxWidth().height(380.dp).season(LocalFx.current))
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Column(Modifier.graphicsLayer { val y = if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else 0f; translationY = y * .4f; val k = (1 - y / 700f).coerceIn(0f, 1f); alpha = k; scaleX = .9f + .1f * k; scaleY = scaleX }.statusBarsPadding().padding(horizontal = 14.dp)) {
            val ls = e[S.LIFE][e.li]; val f = sn.fc[S.LIFE]; val lv = Level.score(ls, e.target(null)); val sun by loop(16000, 0f, 1f); val hr = remember { hourNow().hour }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                var ringPop by remember { mutableIntStateOf(0) }; Ring(ls / 100, if (lv > 0) tone(lv).fill else pal.line, 120.dp, w = 10.dp, m = Modifier.burst(ringPop, tone(max(1, lv)).fill).tap(CircleShape, give = .86f) { ringPop++; ctx.store.mark("poke") }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Count(ls, T.giant.copy(fontSize = T.giant.fontSize * .78f)); Row(Modifier.offset(y = (-4).dp), verticalAlignment = Alignment.CenterVertically) { LevelDot(lv, 26.dp) } } }
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (hr in 6..17) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode, null, Modifier.size(20.dp).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { ctx.store.mark("moon"); ctx.say(if (hr in 6..17) "Careful, it's hot" else "One small step for you") }.graphicsLayer { rotationZ = if (hr in 6..17) sun * 360 else sin(sun * 2 * PI.toFloat()) * 12 }, tint = LEVELS[3]); Txt((if (hr < 5) "Good night" else if (hr < 12) "Good morning" else if (hr < 18) "Good afternoon" else "Good evening").let { if (ctx.data.name.isEmpty()) it else it + ", " + ctx.data.name }, T.h3, pal.dim, Modifier.padding(start = 6.dp), 1) }
                    Txt(sn.say.headline, T.h2, m = Modifier.padding(top = 2.dp)); @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.Center) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (e.li == e.ti) "Life Score, today" else "Life Score, yesterday", T.small, pal.dim); InfoDot("Life Score") }; Box(Modifier.heightIn(min = 40.dp), Alignment.Center) { FirePill(ctx) } } }
            }
            if (!ctx.store.demo && e.warmup) Row(Modifier.padding(top = 10.dp).tap(CircleShape) { nav.go(Page.Sub("Settings")) }.background(pal.btn).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Science, null, Modifier.size(16.dp), tint = Color.White); Txt("Practice until ${Fmt.date(ctx.data.start)}", T.small, Color.White, Modifier.padding(start = 6.dp)) }
        } }
        if (ctx.home("map")) item { ScoreMap(ctx) { nav.go(Page.Log(it)) } }
        item { Column(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) {
            if (!e.logged[e.ti]) Panel(color = pal.btn, on = Color.White, onClick = { nav.go(Page.Log(ctx.today)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.EditNote, null, Modifier.size(34.dp)); Column(Modifier.weight(1f).padding(start = 14.dp)) { Txt("Log today", T.h1); Txt("About two minutes. Blank fields are skipped.", T.small) }; Icon(Icons.Rounded.ChevronRight, null, Modifier.size(36.dp)) } }
            val rl = remember(sn) { RecapList(sn, ctx.store.demo) }; rl.onHome?.let { WrappedCard(ctx, it, "Play your year") }
            if (ctx.home("now")) NowCard(ctx); if (ctx.home("quick")) QuickRow(ctx); BackupWarn(ctx); if (ctx.home("dare")) DareCard(ctx); if (ctx.home("feat")) NextFeat(ctx)
            rl.months.firstOrNull()?.takeIf { ctx.today.date().dayOfMonth <= 3 && it == ctx.today.date().withDayOfMonth(1).minusMonths(1).ep() && rl.onHome == null }?.let { m -> RecapHint("Your month is ready", "A few quick cards about the last one", Cat.PROD.c) { nav.go(Page.Sub("recap:month:$m")) } }
            rl.weeks.firstOrNull()?.takeIf { Fmt.wd(ctx.today) == 1 && it == ctx.today - 7 }?.let { x -> RecapHint("Your week is ready", "A few quick cards about the last seven days", Cat.HABITS.c) { nav.go(Page.Sub("recap:week:$x")) } }
            if (ctx.home("brief")) BriefCard(sn.say.home, { b -> nav.go(b.cat?.let { Page.Line(it) } ?: Page.Insight()) }, "In short")
            if (ctx.home("alerts")) w.open.firstOrNull { it.level < 3 }?.let { a -> AlertCard(a, w.open.size - 1) { nav.go(Page.Insight("Alerts")) } }
            if (ctx.home("boost")) BoostCard(ctx); if (ctx.home("rewind")) RewindCard(ctx); if (ctx.home("memory")) MemoryCard(ctx)
            if (ctx.home("study")) StudyOfDay(studyOf(ctx.today, ctx.cats), "Study of the day", "All") { nav.go(Page.Sub("Studies")) }
            Head("Your lines", "Swipe for averages and tomorrow, hold to log", icon = Icons.Rounded.Route)
        } }
        items(ctx.cats, key = { it.name }) { c -> Box(Modifier.padding(horizontal = 10.dp)) { LineRow(ctx, c) { ctx.store.setPref("line", c.name); nav.go(Page.Line(c)) } } }
        if (ctx.home("more")) item { Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) { Fold(ctx, "home", "Advanced", "Time map, streaks, forecasts, money and more") { HomeMore(ctx) } } }
        item { Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) { EditHome(ctx) } }
    }
}

@Composable private fun RecapHint(t: String, s: String, c: Color, go: () -> Unit) = Panel(color = c, on = Color.White, pad = 14.dp, onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.pop().size(34.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(t, T.h2); Txt(s, T.small) }; Icon(Icons.Rounded.PlayArrow, null, Modifier.size(32.dp)) } }
fun alertLevel(a: Alert) = when (a.level) { 1 -> 1; 2 -> 2; else -> 6 }
fun alertWord(a: Alert) = when (a.level) { 1 -> "Act now"; 2 -> "Watch"; else -> "Good news" }
@Composable fun AlertCard(a: Alert, more: Int = 0, onClick: (() -> Unit)? = null) { val t = tone(alertLevel(a))
    Panel(color = t.soft, on = t.text, pad = 14.dp, onClick = onClick) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.pop(a.name).size(42.dp).clip(CircleShape).background(t.text), Alignment.Center) { Icon(iconFor(a.name) ?: Icons.Rounded.NotificationsActive, null, Modifier.size(24.dp), tint = if (pal.dark) t.soft else Color.White) }
        Column(Modifier.padding(horizontal = 12.dp).weight(1f)) { Txt(a.name, T.h3); Txt(a.detail ?: a.rule, T.small) }; if (more > 0) Row(verticalAlignment = Alignment.CenterVertically) { Txt("+$more", T.h2); Icon(Icons.Rounded.ChevronRight, "more alerts") } else Txt(alertWord(a), T.tiny) } } }

@Composable
private fun HomeMore(ctx: Ctx) {
    val e = ctx.e; val sn = ctx.snap; val m = sn.money; val w = sn.w; val nav = ctx.nav; val i = e.li
    // time map
    fun tm(f: (S) -> Double): List<Triple<String, Double, Color>> { val a = listOf(f(S.SLEEP), f(S.STUDY), f(S.EXER), f(S.SCREEN)).map { it.orNull() ?: 0.0 }; return if (a.sum() == 0.0) emptyList() else listOf(Triple("Sleep", a[0], Color(0xFF8B4DF0)), Triple("Study", a[1], Color(0xFF276DF9)), Triple("Exercise", a[2], Color(0xFF12883D)), Triple("Screen", a[3], Color(0xFFD46E00)), Triple("Everything else", max(0.0, 24 - a.sum()), Color(0xFF9AA8A6))) }
    val lf = sn.fc[S.LIFE]; Head("Life Score", "The last week, the last month and what comes next")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(Triple("7 days", e.mean(S.LIFE, 7), Icons.Rounded.DateRange), Triple("30 days", e.mean(S.LIFE, 30), Icons.Rounded.CalendarMonth), Triple("Tomorrow", if (sn.fc.hasEnough) lf.value else NA, Icons.Rounded.AutoGraph)).forEach { (l, v, ic) -> Stat(l, Fmt.n0(v), Modifier.weight(1f), level = Level.score(v, e.target(null)), icon = ic, mark = false) } }
    var week by remember { mutableStateOf(true) }
    Head("Where your time goes"); Tabs(listOf(true, false), week, label = { if (it) "7-day average" else if (i == e.ti) "Today" else "Yesterday" }) { week = it }
    Parts("Time map", tm { if (week) e.mean(it, 7) else e[it][i] }, { Fmt.dur(it) })
    // score breakdown
    Head("What moves your score", "Points each category adds, and what it leaves out"); Panel { Breakdown(ctx, i) }
    // tomorrow, the year ahead and events
    Head("Ahead", action = "Forecasts") { nav.go(Page.Insight("Forecasts")) }
    val f = sn.fc[S.LIFE]; val risk = sn.fc.risks.filter { it.s != S.LIFE && it.s.cat in ctx.cats && it.pRed.ok && it.pRed >= ctx.data.num("a_risk") }; val run = w.events.filter { it.status == "Running" }; val next = ctx.data.events.filter { it.start > ctx.today }.minByOrNull { it.start }
    Panel { if (sn.fc.hasEnough) { KV("Life Score tomorrow", Fmt.n0(f.value), "Likely ${Fmt.n0(f.lo)} to ${Fmt.n0(f.hi)}, ${f.conf.lowercase()} confidence", e.level(S.LIFE, f.value)); KV("At risk of a red day", if (risk.isEmpty()) "None" else risk.joinToString(", ") { it.s.cat!!.short }, level = if (risk.isEmpty()) 5 else 1, icon = Icons.Rounded.Radar); if (f.level.ok) KV("On 31 December if the trend holds", Fmt.n0(f.level), level = e.level(S.LIFE, f.level), icon = Icons.Rounded.Celebration); KV("Average for the year, likely", Fmt.n0(f.yearEnd), level = e.level(S.LIFE, f.yearEnd), icon = Icons.Rounded.CalendarToday) } else Txt("Forecasts start after 14 logged days (${e.daysLogged} so far).", T.small, pal.dim)
        KV("Happening now", if (run.isEmpty()) "No events" else run.joinToString(", ") { it.ev.name }) { nav.go(Page.Sub("Events")) }; if (next != null) KV("Next event", Fmt.dm(next.start), next.name) { nav.go(Page.Sub("Events")) } }
    // streaks
    Head("Streaks", action = "All") { nav.go(Page.Insight("Records")) }
    val sk = Streak.entries.map { it to e.streakNow(it) }.filter { it.second > 0 }.sortedByDescending { it.second }.take(6)
    if (sk.isEmpty()) Empty("Streaks start with your first logged day.") else Duo(sk) { (s, n), mod -> val next = listOf(7, 30, 66, 100, 365, 730).firstOrNull { it > n } ?: 1000; Panel(mod, pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Flame(n, 24.dp); Txt(s.label, T.small, pal.dim, Modifier.padding(start = 6.dp), 1) }; Row(verticalAlignment = Alignment.Bottom) { Count(n.toDouble(), T.h1); Txt(if (n == 1) " day" else " days", T.h3, pal.dim, Modifier.padding(bottom = 4.dp)) }; Bar(n.toDouble() / next, LEVELS[2], h = 8.dp); Txt("Next: $next. Best: ${e.streakBest(s)}", T.small, pal.dim, max = 1) } }
    // laws
    Head("Your strongest laws", action = "All") { nav.go(Page.Insight("Laws")) }
    if (sn.ins.topLaws.isEmpty()) Empty("Personal laws appear after 30 logged days (${e.daysLogged} so far).") else sn.ins.topLaws.forEach { LawCard(it) { nav.go(Page.Insight("Laws")) } }
    // money
    if (Cat.FIN in ctx.cats) { Head("Money", action = "Open") { nav.go(Page.Line(Cat.FIN)) }
    Duo(listOf(Triple("Safe to spend today", Fmt.n0(m.safeToSpend) + " lei", if (m.safeToSpend <= 0) 1 else if (m.safeToSpend >= m.usualDaily) 5 else 2), Triple("Spent this month", Fmt.n0(m.now.spent) + " lei", if (m.totalBudget.ok) Level.lower(m.now.spent, m.totalBudget * m.dom / m.dim) else 0), Triple("Budget", if (m.totalBudget.ok) Fmt.n0(m.totalBudget) + " lei" else "Not set", 0), Triple("Month-end forecast", Fmt.n0(m.monthEnd) + " lei", if (m.totalBudget.ok) Level.lower(m.monthEnd, m.totalBudget) else 0), Triple("Savings rate", Fmt.pct(m.now.savingsRate), Level.higher(m.now.savingsRate, ctx.data.goal(G.SAVINGS, ctx.today) ?: .2)), Triple("Finance score", Fmt.n0(e[S.FIN][i]), e.level(S.FIN, e[S.FIN][i])))) { (l, v, k), mod -> Stat(l, v, mod, level = k) } }
    // last seven days
    Head("Last 7 days"); Week(ctx)
    HBars("Goals met, last 30 days", w.goalsMet.filter { it.second in ctx.cats }.map { Triple(it.first, it.third, LEVELS[Level.higher(it.third, 1.0)]) }, 1.0, { Fmt.pct(it) })
    Plot("Life Score, last 30 days", labels(e, 30), listOf(Ser("Daily", e.last(e[S.LIFE], 30), pal.go), Ser("7-day average", e.last(e.ls7, 30), pal.ink, "line"), Ser("Target", List(min(30, e.n)) { e.target(null) }, pal.dim, "line")), 100.0, full = labelsFull(e, 30), fmt = { Fmt.n0(it) })
    HBars("30-day average against target", ctx.cats.map { Triple(it.label, e.mean(S.of(it), 30), it.mark) }, 100.0, { Fmt.n0(it) }, ctx.cats.map { e.target(it) }, "target")
    // movers
    Head("Most improved and slipping", "Last 30 days against the 30 before")
    if (sn.ins.improved.isEmpty() && sn.ins.slipping.isEmpty()) Empty("Needs 20 logged days across two months.") else Panel { sn.ins.improved.forEach { KV(it.s.label, "+" + Fmt.pct(abs(it.change)), level = 5, mark = "↑") }; sn.ins.slipping.forEach { KV(it.s.label, "-" + Fmt.pct(abs(it.change)), level = 1, mark = "↓") } }
    sn.ins.recipeText?.let { Head("Best-day recipe"); Panel { Txt(it); sn.ins.warningText?.let { x -> Spacer(Modifier.height(8.dp)); Txt(x, color = pal.dim) } } }
    // time progress
    Head("Time so far"); val d = ctx.today.date(); val end = d.withDayOfYear(1).plusYears(1).ep(); Panel { listOf(Triple("Week", Fmt.wd(ctx.today) / 7.0, "day ${Fmt.wd(ctx.today)} of 7"), Triple("Month", d.dayOfMonth.toDouble() / d.lengthOfMonth(), "day ${d.dayOfMonth} of ${d.lengthOfMonth()}"), Triple("Year", d.dayOfYear.toDouble() / d.lengthOfYear(), "${end - ctx.today - 1} days left"), Triple("Days logged", e.daysLogged.toDouble() / e.n, "${e.daysLogged} of ${e.n}")).forEach { (l, p, s) -> Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Txt(l, T.h3, m = Modifier.width(100.dp)); Bar(p, pal.go, Modifier.weight(1f)); Txt(s, T.small, pal.dim, Modifier.width(104.dp).padding(start = 10.dp)) } } }
}

fun labels(e: Engine, k: Int) = (max(0, e.ti - k + 1)..e.ti).map { val d = e.date(it).date(); if (k <= 14) Fmt.WD[d.dayOfWeek.value - 1] else "${d.dayOfMonth}/${d.monthValue}" }
fun labelsFull(e: Engine, k: Int) = (max(0, e.ti - k + 1)..e.ti).map { Fmt.wdm(e.date(it)) }

@Composable fun Breakdown(ctx: Ctx, i: Int) { val e = ctx.e; val tot = ctx.cats.filter { e[S.of(it)][i].ok }.sumOf { ctx.data.num("l_" + it.name) }; val sh = ctx.data.num("shareAvg"); val low = ctx.cats.filter { e[S.of(it)][i].ok }.minByOrNull { e[S.of(it)][i] }
    if (tot == 0.0 || !e[S.LIFE][i].ok) { Txt("Log more of the day to see the breakdown.", T.small, pal.dim); return }
    ctx.cats.forEach { c -> val v = e[S.of(c)][i]; if (v.ok) { val w = sh * ctx.data.num("l_" + c.name) / tot; Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Bullet(c, 30.dp); Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Txt(c.short, T.small); Bar(v / 100, c.mark, h = 8.dp) }; Txt("+${Fmt.n1(w * v)}", T.h3, tone(5).text, Modifier.width(56.dp)); Txt("-${Fmt.n1(w * (100 - v))}", T.small, if (w * (100 - v) >= 3) tone(1).text else pal.dim, Modifier.width(44.dp)) } } }
    if (low != null) Txt("${low.label} is your lowest category today and counts twice: it adds ${Fmt.n1(ctx.data.num("shareMin") * e[S.of(low)][i])} of ${Fmt.n0(100 * ctx.data.num("shareMin"))} extra points.", T.small, pal.dim, Modifier.padding(top = 6.dp)) }

@Composable fun Week(ctx: Ctx) { val e = ctx.e; Panel(pad = 14.dp) { val ds = (max(0, e.ti - 6)..e.ti).toList()
    Row { Spacer(Modifier.width(38.dp)); ds.forEach { Txt(Fmt.WD[e.wd[it] - 1], T.tiny, pal.dim, Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center) } }
    (listOf<Cat?>(null) + ctx.cats).forEach { c -> Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { if (c == null) Box(Modifier.width(38.dp)) { Sym(Icons.Rounded.Route, size = 26.dp) } else Box(Modifier.width(38.dp)) { Bullet(c, 26.dp) }
        ds.forEach { i -> val v = e[if (c == null) S.LIFE else S.of(c)][i]; val l = Level.score(v, e.target(c)); Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(34.dp).tap(R16, give = .85f) { ctx.nav.go(Page.Log(e.date(i))) }.background(if (l == 0) pal.sunk else tone(l).soft), Alignment.Center) { if (v.ok) Txt(Fmt.n0(v), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), tone(l).text) } } } } } }

/** Streak flame: grey when cold, livelier the longer it burns. */
@Composable fun Flame(n: Int, size: androidx.compose.ui.unit.Dp) { val c = if (n == 0) pal.line else if (n < 7) LEVELS[3] else if (n < 30) LEVELS[2] else LEVELS[1]; val beat = if (n < 7 || LocalCalm.current) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "").animateFloat(.92f, 1.1f, infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "")
    Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(size).graphicsLayer { val k = beat.value; scaleX = k; scaleY = 2 - k; translationY = (k - 1) * 8 }, tint = c) }

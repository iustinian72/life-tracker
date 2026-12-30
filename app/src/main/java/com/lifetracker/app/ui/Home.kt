package com.lifetracker.app.ui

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.*
import kotlinx.coroutines.*
import androidx.compose.runtime.saveable.rememberSaveable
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

/** Full-width coloured line row with the score of the day. */
@Composable
fun LineRow(ctx: Ctx, c: Cat, onClick: () -> Unit) { val e = ctx.e; val i = e.li; val v = e[S.of(c)][i]; val lv = Level.score(v, e.target(c)); val hap = androidx.compose.ui.platform.LocalHapticFeedback.current; val small = T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    Box(Modifier.rise().fillMaxWidth().tap(R28, give = .97f, onLong = { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); ctx.quick("cat:" + c.name) }, onClick = onClick).background(c.c)) {
        Box(Modifier.matchParentSize()) { Icon(c.icon, null, Modifier.align(Alignment.CenterEnd).offset(x = (-58).dp).requiredSize(118.dp).graphicsLayer { rotationZ = -14f }, tint = Color.White.copy(alpha = .09f)) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(c.icon, null, Modifier.size(34.dp), tint = c.on); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Txt(c.short, T.h1, c.on, max = 1); Txt(keyLine(ctx, c, i), small, c.on, max = 1) }
            markIcon(levelMark(lv))?.let { Icon(it, LEVEL_NAMES[lv], Modifier.size(20.dp), tint = Color.White); Spacer(Modifier.width(4.dp)) }; if (ctx.store.pref("words") == "1") { if (lv > 0) Txt(LEVEL_NAMES[lv], T.h3, c.on, max = 1) } else Count(v, T.huge, c.on) } } }
fun keyLine(ctx: Ctx, c: Cat, i: Int): String { val e = ctx.e; fun f(s: S, pre: String = "", post: String = "") = if (i in 0 until e.n && e[s][i].ok) pre + Fmt.stat(s, e[s][i]) + post else null
    fun line(vararg x: String?) = x.filterNotNull().joinToString(", ").ifEmpty { "Nothing logged yet" }.replaceFirstChar { it.uppercase() }
return when (c) {
    Cat.HEALTH -> line(f(S.SLEEP, post = " sleep"), f(S.STEPS, post = " steps")); Cat.NUTR -> line(f(S.KCAL), f(S.WATER, post = " water")); Cat.PROD -> line(f(S.STUDY, post = " study"), f(S.FOCUS, "focus ")); Cat.MOOD -> line(f(S.MOOD, "mood "), f(S.SOCIAL, "sociability "))
    Cat.SCREEN -> line(f(S.SCREEN, post = " screen"), f(S.COUNTER, "counter ")); Cat.HABITS -> if (e.habitTotal[i] == 0) "No habits yet" else "${(0 until HABIT_SLOTS).count { e.habitDone[it][i] && e.habitNames[it][i].isNotBlank() }} of ${e.habitTotal[i]} done"; Cat.FIN -> if (!ctx.snap.money.totalBudget.ok && !ctx.snap.money.walletSet) "Type your balance or set a budget" else "Safe to spend ${Fmt.n0(ctx.snap.money.safeToSpend)} lei a day" } }

@Composable
fun HomeScreen() {
    val list = rememberLazyListState(); val ctx = LocalCtx.current; val again = ctx.nav.again; LaunchedEffect(again) { if (again > 0) list.animateScrollToItem(0) }; val e = ctx.e; val sn = ctx.snap; val w = sn.w; val nav = ctx.nav
    Box(Modifier.fillMaxWidth().height(380.dp).season(LocalFx.current, ctx.store.demo))
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Column(Modifier.graphicsLayer { val y = if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else 0f; translationY = y * .4f; val k = (1 - y / 700f).coerceIn(0f, 1f); alpha = k; scaleX = .9f + .1f * k; scaleY = scaleX }.statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = if (LocalFx.current == Fx.LIGHTS) 24.dp else 0.dp)) {
            val ls = e[S.LIFE][e.li]; val f = sn.fc[S.LIFE]; val lv = Level.score(ls, e.target(null)); val sun by loop(16000, 0f, 1f); val hr = rememberHour()
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                // on a hard day the sentence comes first, and the number only when somebody asks for it
                val mute = ctx.store.pref("words") == "1"; val soft = lv in 1..2 && ls.ok && !mute && ctx.store.pref("soft") != "${ctx.today}"; var ringPop by remember { mutableIntStateOf(0) }; Ring(ls / 100, if (lv > 0) tone(lv).fill else pal.line, 92.dp, w = 9.dp, m = Modifier.burst(ringPop, tone(max(1, lv)).fill).tap(CircleShape, give = .86f) { ringPop++; ctx.store.mark("poke"); if (soft) ctx.store.setPref("soft", "${ctx.today}") }) { if (mute) Icon(if (lv >= 4) Icons.Rounded.SentimentVerySatisfied else if (lv == 3 || !ls.ok) Icons.Rounded.SentimentSatisfied else Icons.Rounded.Favorite, null, Modifier.pop().size(44.dp), tint = if (lv > 0) tone(lv).fill else pal.dim) else if (soft) Icon(Icons.Rounded.Favorite, "A hard day. Tap for the number", Modifier.pop().size(40.dp), tint = tone(max(1, lv)).fill) else Column(horizontalAlignment = Alignment.CenterHorizontally) { Count(ls, T.giant.copy(fontSize = T.giant.fontSize * .68f)); Row(Modifier.offset(y = (-4).dp), verticalAlignment = Alignment.CenterVertically) { LevelDot(lv, 22.dp) } } }
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (hr in 6..17) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode, null, Modifier.size(20.dp).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { ctx.store.mark("moon"); ctx.say(if (hr in 6..17) "Careful, it's hot" else "One small step for you") }.quiet().graphicsLayer { rotationZ = if (hr in 6..17) sun * 360 else sin(sun * 2 * PI.toFloat()) * 12 }, tint = LEVELS[3]); Txt((if (STERN.value && e.streakNow(Streak.LOG) >= 2) "Day ${e.streakNow(Streak.LOG)}" else if (hr < 5) "Good night" else if (hr < 12) "Good morning" else if (hr < 18) "Good afternoon" else "Good evening").let { if (ctx.data.name.isEmpty()) it else it + ", " + ctx.data.name }, T.h3, pal.dim, Modifier.padding(start = 6.dp), 1) }
                    Txt(sn.say.headline, T.h2, m = Modifier.padding(top = 2.dp)); @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.Center) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (soft) "Hard days count too" else if (mute) "Scores are hidden" else if (e.li == e.ti) "Life Score, today" else "Life Score, yesterday", T.small, pal.dim); InfoDot("Life Score") }; Box(Modifier.heightIn(min = 40.dp), Alignment.Center) { FirePill(ctx) } } }
                CornerFace(ctx, 56.dp)
            }
            if (!ctx.store.demo && e.warmup) Row(Modifier.padding(top = 10.dp).tap(CircleShape) { nav.go(Page.Sub("Settings")) }.background(pal.btn).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Science, null, Modifier.size(16.dp), tint = Color.White); Txt("Practice until ${Fmt.date(ctx.data.start)}", T.small, Color.White, Modifier.padding(start = 6.dp)) }
        } }
        item { Column(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) { Hint(ctx, "home"); BreakCard(ctx); TodayCard(ctx); ToolRow(ctx) } }
        if (ctx.home("map")) item { ScoreMap(ctx) { nav.go(Page.Log(it)) } }
        item { Column(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) { MonthCards(ctx); FocusCard(ctx); TrialCard(ctx); FirstTrialCard(ctx); val money = Cat.FIN in ctx.cats && ctx.home("money"); MoneyNow(ctx); ctx.cats.forEach { c -> if (c != Cat.FIN || !money) LineRow(ctx, c) { openCat(ctx, c) } }; OneThing(ctx, link = true); if (ctx.home("doors") && (e.daysLogged >= 4 || ctx.store.demo)) Doors(ctx, homeDoors(ctx)); PetCard(ctx) } }
        item { Column(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) {
            LetterHere(ctx); CheckinCard(ctx); CaughtCard(ctx); if (e.gap() < 2) Missed(ctx); FirstSteps(ctx)
            val rl = remember(sn) { RecapList(sn, ctx.store.demo) }; rl.onHome?.let { WrappedCard(ctx, it, "Play your year") }
            rl.months.firstOrNull()?.takeIf { ctx.today.date().dayOfMonth <= 3 && it == ctx.today.date().withDayOfMonth(1).minusMonths(1).ep() && rl.onHome == null }?.let { m -> RecapHint("Your month is ready", "A few quick cards about the last one", Cat.PROD.c) { nav.go(Page.Sub("recap:month:$m")) } }
            rl.weeks.firstOrNull()?.takeIf { Fmt.wd(ctx.today) == 1 && it == ctx.today - 7 }?.let { x -> RecapHint("Your week is ready", "A few quick cards about the last seven days", Cat.HABITS.c) { nav.go(Page.Sub("recap:week:$x")) } }
            BackupWarn(ctx); PointerCard(ctx)
        } }
        item { Column(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) { MoonInvite(ctx); Tips(ctx); EditHome(ctx) } }
    }
}

@Composable private fun RecapHint(t: String, s: String, c: Color, go: () -> Unit) = Panel(color = c, on = Color.White, pad = 14.dp, onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.pop().size(34.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(t, T.h2); Txt(s, T.small) }; Icon(Icons.Rounded.PlayArrow, null, Modifier.size(32.dp)) } }
fun alertLevel(a: Alert) = when (a.level) { 1 -> 1; 2 -> 2; else -> 6 }
fun alertWord(a: Alert) = when (a.level) { 1 -> "For today"; 2 -> "Watch"; else -> "Good news" }
@Composable fun AlertCard(a: Alert, more: Int = 0, onClick: (() -> Unit)? = null) { val t = tone(alertLevel(a))
    Panel(color = t.soft, on = t.text, pad = 14.dp, onClick = onClick) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.pop(a.name).size(42.dp).clip(CircleShape).background(t.text), Alignment.Center) { Icon(iconFor(a.name) ?: Icons.Rounded.NotificationsActive, null, Modifier.size(24.dp), tint = if (pal.dark) t.soft else Color.White) }
        Column(Modifier.padding(horizontal = 12.dp).weight(1f)) { Txt(a.name, T.h3); Txt(a.detail ?: a.rule, T.small) }; if (more > 0) Row(verticalAlignment = Alignment.CenterVertically) { Txt("+$more", T.h2); Icon(Icons.Rounded.ChevronRight, "more alerts") } else Txt(alertWord(a), T.tiny) } } }

/** One piece of advice at a time. An alert comes first, the rest take turns by day. */
@Composable private fun Tips(ctx: Ctx) { val boost by produceState<List<Boost>>(emptyList(), ctx.snap) { value = withContext(Dispatchers.Default) { runCatching { boosts(ctx.snap.data, ctx.snap.today) }.getOrDefault(emptyList()) } }
    val alert = ctx.snap.w.open.firstOrNull { it.level < 3 }; val feat by produceState(false, ctx.snap) { value = ctx.data.featsOn && withContext(Dispatchers.Default) { runCatching { nearly(Deeds(ctx.snap), 1).isNotEmpty() }.getOrDefault(false) } }; val memory = remember(ctx.snap) { memoryOf(ctx.e) != null }
    val rest = listOfNotNull("boost".takeIf { boost.isNotEmpty() }, "dare", "feat".takeIf { feat }, "memory".takeIf { memory }, "study").filter { ctx.home(it) }; val turn = if (rest.isEmpty()) 0 else Math.floorMod(ctx.today, rest.size)
    val l = listOfNotNull("alerts".takeIf { alert != null && ctx.home("alerts") }) + rest.drop(turn) + rest.take(turn); if (l.isEmpty()) return; var pick by rememberSaveable { mutableStateOf("") }; val k = pick.takeIf { it in l } ?: l[0]
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { AnimatedContent(k, transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut() }, label = "") { x -> when (x) { "alerts" -> if (alert != null) AlertCard(alert, ctx.snap.w.open.size - 1) { ctx.nav.go(Page.Insight("Alerts")) }; "boost" -> BoostCard(ctx, boost); "dare" -> DareCard(ctx); "feat" -> NextFeat(ctx); "memory" -> MemoryCard(ctx); else -> StudyOfDay(studyOf(ctx.today, ctx.cats), "Study of the day", "All") { ctx.nav.go(Page.Sub("Studies")) } } }
        if (l.size > 1) Row(Modifier.align(Alignment.CenterHorizontally).tap(CircleShape, give = .9f) { pick = l[(l.indexOf(k) + 1) % l.size] }.padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { l.forEach { Box(Modifier.size(if (it == k) 16.dp else 6.dp, 6.dp).clip(CircleShape).background(if (it == k) pal.go else pal.line)) }; Txt("Next tip", T.small, pal.go, Modifier.padding(start = 4.dp)); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) } } }

fun labels(e: Engine, k: Int) = (max(0, e.ti - k + 1)..e.ti).map { val d = e.date(it).date(); if (k <= 14) Fmt.WD[d.dayOfWeek.value - 1] else "${d.dayOfMonth}/${d.monthValue}" }
fun labelsFull(e: Engine, k: Int) = (max(0, e.ti - k + 1)..e.ti).map { Fmt.wdm(e.date(it)) }

@Composable fun Breakdown(ctx: Ctx, i: Int) { val e = ctx.e; val tot = ctx.cats.filter { e[S.of(it)][i].ok }.sumOf { ctx.data.num("l_" + it.name) }; val min = ctx.data.lowShare; val sh = 1 - min; val low = ctx.cats.filter { e[S.of(it)][i].ok }.minByOrNull { e[S.of(it)][i] }
    if (tot == 0.0 || !e[S.LIFE][i].ok) { Txt("Log more of the day to see the breakdown.", T.small, pal.dim); return }
    ctx.cats.forEach { c -> val v = e[S.of(c)][i]; if (v.ok) { val w = sh * ctx.data.num("l_" + c.name) / tot; Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Bullet(c, 30.dp); Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Txt(c.short, T.small); Bar(v / 100, c.mark, h = 8.dp) }; Txt("+${Fmt.n1(w * v)}", T.h3, tone(5).text, Modifier.width(56.dp)); Txt("-${Fmt.n1(w * (100 - v))}", T.small, if (w * (100 - v) >= 3) tone(1).text else pal.dim, Modifier.width(44.dp)) } } }
    if (low != null && min > .001) Txt("${low.label} is your lowest category today, so it also decides the last ${Fmt.n0(100 * min)} points: it adds ${Fmt.n1(min * e[S.of(low)][i])}.", T.small, pal.dim, Modifier.padding(top = 6.dp)) }

@Composable fun Week(ctx: Ctx) { val e = ctx.e; Panel(pad = 14.dp) { val ds = (max(0, e.ti - 6)..e.ti).toList()
    Row { Spacer(Modifier.width(38.dp)); ds.forEach { Txt(Fmt.WD[e.wd[it] - 1], T.tiny, pal.dim, Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center) } }
    (listOf<Cat?>(null) + ctx.cats).forEach { c -> Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { if (c == null) Box(Modifier.width(38.dp)) { Sym(Icons.Rounded.Route, size = 26.dp) } else Box(Modifier.width(38.dp)) { Bullet(c, 26.dp) }
        ds.forEach { i -> val v = e[if (c == null) S.LIFE else S.of(c)][i]; val l = Level.score(v, e.target(c)); Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(34.dp).tap(R16, give = .85f) { ctx.nav.go(Page.Log(e.date(i))) }.background(if (l == 0) pal.sunk else tone(l).soft), Alignment.Center) { if (v.ok) Txt(Fmt.n0(v), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), tone(l).text) } } } } } }

/** Streak flame: grey when cold, livelier the longer it burns. */
@Composable fun Flame(n: Int, size: androidx.compose.ui.unit.Dp) { val c = if (n == 0) pal.line else if (n < 7) LEVELS[3] else if (n < 30) LEVELS[2] else LEVELS[1]; val beat = if (n < 7 || LocalCalm.current) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "").animateFloat(.92f, 1.1f, infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "")
    Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(size).graphicsLayer { val k = beat.value; scaleX = k; scaleY = 2 - k; translationY = (k - 1) * 8 }, tint = c) }

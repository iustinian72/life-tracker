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

/** Full-width coloured line row with the score of the day. */
@Composable
fun LineRow(ctx: Ctx, c: Cat, onClick: () -> Unit) { val e = ctx.e; val i = e.li; val v = e[S.of(c)][i]; val lv = Level.score(v, e.target(c)); val hap = androidx.compose.ui.platform.LocalHapticFeedback.current; val small = T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    Box(Modifier.rise().fillMaxWidth().tap(R28, give = .97f, onLong = { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); ctx.quick("cat:" + c.name) }, onClick = onClick).background(c.c)) {
        Box(Modifier.matchParentSize()) { Icon(c.icon, null, Modifier.align(Alignment.CenterEnd).offset(x = (-58).dp).requiredSize(118.dp).graphicsLayer { rotationZ = -14f }, tint = Color.White.copy(alpha = .09f)) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(c.icon, null, Modifier.size(34.dp), tint = c.on); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Txt(c.short, T.h1, c.on, max = 1); Txt(keyLine(ctx, c, i), small, c.on, max = 1) }
            markIcon(levelMark(lv))?.let { Icon(it, LEVEL_NAMES[lv], Modifier.size(20.dp), tint = Color.White); Spacer(Modifier.width(4.dp)) }; if (ctx.store.pref("words") == "1") { if (lv > 0) Txt(LEVEL_NAMES[lv], T.h3, c.on, max = 1) } else Count(v, T.huge, c.on) } } }
fun keyLine(ctx: Ctx, c: Cat, i: Int): String { val e = ctx.e; fun f(s: S, pre: String = "", post: String = "") = if (i in 0 until e.n && e[s][i].ok) pre + Fmt.stat(s, e[s][i]) + post else null
    fun line(vararg x: String?) = x.filterNotNull().joinToString(", ").ifEmpty { "Nothing logged yet" }.replaceFirstChar { it.uppercase() }
return when (c) {
    Cat.HEALTH -> line(f(S.SLEEP, post = " sleep"), f(S.STEPS, post = " steps")); Cat.NUTR -> line(f(S.KCAL), f(S.WATER, post = " water")); Cat.PROD -> line(f(S.STUDY, post = " study"), f(S.FOCUS, "focus ")); Cat.MOOD -> line(f(S.MOOD, "mood "), f(S.SOCIAL, "sociability "))
    Cat.SCREEN -> line(f(S.SCREEN, post = " screen"), f(S.COUNTER, "counter ")); Cat.HABITS -> if (e.habitTotal[i] == 0) "No habits yet" else "${(0 until HABIT_SLOTS).count { e.habitDone[it][i] && e.habitNames[it][i].isNotBlank() }} of ${e.habitTotal[i]} done"; Cat.FIN -> if (!ctx.snap.money.totalBudget.ok && !ctx.snap.money.walletSet) "Type your balance or set a budget" else "Safe to spend ${Fmt.n0(ctx.snap.money.safeToSpend)} lei a day" } }

/** The parts of life, one line each. */
@Composable fun CatList(ctx: Ctx) { val e = ctx.e; val i = e.li; Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).border(1.dp, pal.line, R28)) { ctx.cats.forEachIndexed { n, c -> val v = e[S.of(c)][i]; val lv = Level.score(v, e.target(c)); if (n > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line)); Row(Modifier.fillMaxWidth().tap(R16, give = .985f, onLong = { ctx.quick("cat:" + c.name) }) { openCat(ctx, c) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(CELL * 4, CELL * 18).background(c.line)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c.area, T.h3, max = 1); Txt(keyLine(ctx, c, i), T.small, pal.dim, max = 1) }; if (ctx.store.pref("words") == "1") { if (lv > 0) Txt(LEVEL_NAMES[lv], T.small, tone(lv).text, max = 1) } else Txt(if (v.ok) Fmt.n0(v) else "–", T.h1, if (v.ok) pal.ink else pal.dim, raw = true) } } } }

fun alertLevel(a: Alert) = when (a.level) { 1 -> 1; 2 -> 2; else -> 6 }
fun alertWord(a: Alert) = when (a.level) { 1 -> "For today"; 2 -> "Watch"; else -> "Good news" }
@Composable fun AlertCard(a: Alert, more: Int = 0, onClick: (() -> Unit)? = null) { val t = tone(alertLevel(a))
    Panel(color = t.soft, on = t.text, pad = 14.dp, onClick = onClick) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.pop(a.name).size(42.dp).clip(BLOB).background(t.text), Alignment.Center) { Icon(iconFor(a.name) ?: Icons.Rounded.NotificationsActive, null, Modifier.size(24.dp), tint = if (pal.dark) t.soft else Color.White) }
        Column(Modifier.padding(horizontal = 12.dp).weight(1f)) { Txt(a.name, T.h3); Txt(a.detail ?: a.rule, T.small) }; if (more > 0) Row(verticalAlignment = Alignment.CenterVertically) { Txt("+$more", T.h2); Icon(Icons.Rounded.ChevronRight, "more alerts") } else Txt(alertWord(a), T.tiny) } } }

/** One piece of advice at a time. An alert comes first, the rest take turns by day. */
@Composable private fun Tips(ctx: Ctx) { val boost by produceState<List<Boost>>(emptyList(), ctx.snap) { value = withContext(Dispatchers.Default) { runCatching { boosts(ctx.snap.data, ctx.snap.today) }.getOrDefault(emptyList()) } }
    val alert = ctx.snap.w.open.firstOrNull { it.level < 3 }; val feat by produceState(false, ctx.snap) { value = ctx.data.featsOn && withContext(Dispatchers.Default) { runCatching { nearly(Deeds(ctx.snap), 1).isNotEmpty() }.getOrDefault(false) } }; val memory = remember(ctx.snap) { memoryOf(ctx.e) != null }
    val rest = listOfNotNull("boost".takeIf { boost.isNotEmpty() }, "dare", "feat".takeIf { feat }, "memory".takeIf { memory }, "study").filter { ctx.home(it) }; val turn = if (rest.isEmpty()) 0 else Math.floorMod(ctx.today, rest.size)
    val l = listOfNotNull("alerts".takeIf { alert != null && ctx.home("alerts") }) + rest.drop(turn) + rest.take(turn); if (l.isEmpty()) return; var pick by rememberSaveable { mutableStateOf("") }; val k = pick.takeIf { it in l } ?: l[0]
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { AnimatedContent(k, transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut() }, label = "") { x -> when (x) { "alerts" -> if (alert != null) AlertCard(alert, ctx.snap.w.open.size - 1) { ctx.nav.go(Page.Insight("Alerts")) }; "boost" -> BoostCard(ctx, boost); "dare" -> DareCard(ctx); "feat" -> NextFeat(ctx); "memory" -> MemoryCard(ctx); else -> StudyOfDay(studyOf(ctx.today, ctx.cats), "Study of the day", "All") { ctx.nav.go(Page.Sub("Studies")) } } }
        if (l.size > 1) Row(Modifier.align(Alignment.CenterHorizontally).tap(BLOB, give = .9f) { pick = l[(l.indexOf(k) + 1) % l.size] }.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { l.forEach { Box(Modifier.size(if (it == k) 16.dp else 6.dp, 6.dp).clip(BLOB).background(if (it == k) pal.go else pal.line)) }; Txt("Next tip", T.small, pal.go, Modifier.padding(start = 4.dp)); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) } } }

fun labels(e: Engine, k: Int) = (max(0, e.ti - k + 1)..e.ti).map { val d = e.date(it).date(); if (k <= 14) Fmt.WD[d.dayOfWeek.value - 1] else "${d.dayOfMonth}/${d.monthValue}" }
fun labelsFull(e: Engine, k: Int) = (max(0, e.ti - k + 1)..e.ti).map { Fmt.wdm(e.date(it)) }

@Composable fun Breakdown(ctx: Ctx, i: Int) { val e = ctx.e; val tot = ctx.cats.filter { e[S.of(it)][i].ok }.sumOf { ctx.data.num("l_" + it.name) }; val min = ctx.data.lowShare; val sh = 1 - min; val low = ctx.cats.filter { e[S.of(it)][i].ok }.minByOrNull { e[S.of(it)][i] }
    if (tot == 0.0 || !e[S.LIFE][i].ok) { Txt("Log more of the day to see the breakdown.", T.small, pal.dim); return }
    ctx.cats.forEach { c -> val v = e[S.of(c)][i]; if (v.ok) { val w = sh * ctx.data.num("l_" + c.name) / tot; Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Bullet(c, 30.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c.short, T.small); Bar(v / 100, c.mark, h = 8.dp) }; Txt("+${Fmt.n1(w * v)}", T.h3, tone(5).text, Modifier.width(56.dp)); Txt("-${Fmt.n1(w * (100 - v))}", T.small, if (w * (100 - v) >= 3) tone(1).text else pal.dim, Modifier.width(44.dp)) } } }
    if (low != null && min > .001) Txt("${low.label} is your lowest category today, so it also decides the last ${Fmt.n0(100 * min)} points: it adds ${Fmt.n1(min * e[S.of(low)][i])}.", T.small, pal.dim, Modifier.padding(top = 6.dp)) }

@Composable fun Week(ctx: Ctx) { val e = ctx.e; Panel(pad = 14.dp) { val ds = (max(0, e.ti - 6)..e.ti).toList()
    Row { Spacer(Modifier.width(38.dp)); ds.forEach { Txt(Fmt.WD[e.wd[it] - 1], T.tiny, pal.dim, Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center) } }
    (listOf<Cat?>(null) + ctx.cats).forEach { c -> Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { if (c == null) Box(Modifier.width(38.dp)) { Sym(Icons.Rounded.Route, size = 26.dp) } else Box(Modifier.width(38.dp)) { Bullet(c, 26.dp) }
        ds.forEach { i -> val v = e[if (c == null) S.LIFE else S.of(c)][i]; val l = Level.score(v, e.target(c)); Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(34.dp).tap(R16, give = .85f) { ctx.nav.go(Page.Log(e.date(i))) }.background(if (l == 0) pal.sunk else tone(l).soft), Alignment.Center) { if (v.ok) Txt(Fmt.n0(v), T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), tone(l).text) } } } } } }

/** Streak flame: grey when cold, livelier the longer it burns. */
@Composable fun Flame(n: Int, size: androidx.compose.ui.unit.Dp) { val c = if (n == 0) pal.line else if (n < 7) LEVELS[3] else if (n < 30) LEVELS[2] else LEVELS[1]; val beat = if (n < 7 || LocalCalm.current) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "").animateFloat(.92f, 1.1f, infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "")
    Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(size).graphicsLayer { val k = beat.value; scaleX = k; scaleY = 2 - k; translationY = (k - 1) * 8 }, tint = c) }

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
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

val Rarity.c get() = Color(color)
/** An achievement as a medal. The rarer, the more points it has; epic and legendary ones shine. have below 0: earned. */
@Composable fun Medal(f: Feat, got: Boolean, size: Dp, part: Double = 0.0, shine: Boolean = true) { val c = f.rarity.c; val off = pal.sunk; val rim = pal.line
    Box(Modifier.size(size).pixelated(f.rarity, got, part, c, off, grain = (size / 30f).coerceAtLeast(1.5.dp)) { if (got) medal(f.rarity, c) else { val R = this.size.minDimension / 2; drawCircle(lerp(off, Color.Black, .35f), R * .97f); drawCircle(off, R * .84f); if (part > 0) { val w = R * .16f; val a = Offset(R * .28f, R * .28f); val z = Size(R * 1.44f, R * 1.44f); drawArc(rim, -90f, 360f, false, a, z, style = Stroke(w)); drawArc(c, -90f, (360 * part).toFloat(), false, a, z, style = Stroke(w)) } } }, Alignment.Center) {
        Icon(if (!got && f.hidden) Icons.Rounded.QuestionMark else iconFor(f.icon) ?: f.cat?.icon ?: Icons.Rounded.EmojiEvents, null, Modifier.size(size * .40f), tint = if (got) Color.White else pal.dim.copy(alpha = .7f)) } }

// ---------- the moment ----------
/** Unwraps achievements one after the other. */
@Composable fun FeatShow(ctx: Ctx, l: List<Feat>, done: () -> Unit) { if (l.isEmpty()) return; var i by remember(l) { mutableIntStateOf(0) }; val f = l[min(i, l.lastIndex)]; val c = f.rarity.c; val h = LocalHapticFeedback.current; val calm = LocalCalm.current; var open by remember(l, i) { mutableStateOf(calm) }; val spin = loop(14000, 0f, 360f, 30); val turn by animateFloatAsState(if (open) 0f else 1f, spring(.5f, 90f), label = ""); val back by animateColorAsState(lerp(c, Color.Black, if (open) .45f else .75f), tween(350), label = ""); LightBars()
    LaunchedEffect(l, i) { delay(if (calm) 100 else 750); open = true; Sound.of(Snd.MEDAL, f.rarity.ordinal); h.performHapticFeedback(HapticFeedbackType.LongPress); repeat(f.rarity.ordinal) { delay(110); h.performHapticFeedback(HapticFeedbackType.LongPress) } }
    fun next() { if (!open) open = true else if (i < l.lastIndex) i++ else done() }
    androidx.activity.compose.BackHandler { next() }
    Box(Modifier.fillMaxSize().background(ground(listOf(back, Old.c0B0B12)) { Brush.verticalGradient(it) }).drawBehind { if (open) { val o = Offset(size.width / 2, size.height * .36f); val n = 8 + 2 * f.rarity.ordinal; rotate(spin.value, o) { for (k in 0 until n) { val p = Path(); val a = k * 2 * PI / n; val r = size.height * (1 - turn); p.moveTo(o.x, o.y); p.lineTo(o.x + (cos(a) * r).toFloat(), o.y + (sin(a) * r).toFloat()); p.lineTo(o.x + (cos(a + PI / n * .8) * r).toFloat(), o.y + (sin(a + PI / n * .8) * r).toFloat()); p.close(); drawPath(p, lerp(c, Color.White, .4f).copy(alpha = .13f + .03f * f.rarity.ordinal)) } } } }.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { next() }) { CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            if (l.size > 1) Txt("${i + 1} of ${l.size}", T.h3, Color.White.copy(alpha = .8f), Modifier.padding(bottom = 16.dp))
            Box(Modifier.burst(if (open) i + 1 else 0, lerp(c, Color.White, .4f)).height(210.dp), Alignment.Center) { if (open) Box(Modifier.graphicsLayer { rotationY = 540 * turn; val s = 1 - .7f * turn; scaleX = s; scaleY = s; cameraDistance = 14 * density }) { Medal(f, true, 200.dp) } else { val z = loop(420, .5f); Icon(Icons.Rounded.CardGiftcard, null, Modifier.size(150.dp).graphicsLayer { rotationZ = 7 * sin(z.value * 6.2832f); val s = 1 + .05f * sin(z.value * 6.2832f); scaleX = s; scaleY = s }, tint = lerp(c, Color.White, .5f)) } }
            AnimatedVisibility(open, enter = fadeIn(tween(400, 250)) + slideInVertically(spring(.6f, 200f)) { it / 3 }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.padding(top = 16.dp).clip(BLOB).background(Color.White).padding(horizontal = 16.dp, vertical = 4.dp)) { Txt(f.rarity.label, T.h3, lerp(c, Color.Black, .15f)) }; Txt(f.name, T.huge, m = Modifier.padding(top = 16.dp), align = TextAlign.Center); Txt(f.how, T.h3, Color.White.copy(alpha = .85f), Modifier.padding(top = 6.dp), align = TextAlign.Center); Txt(f.joke, T.h2, m = Modifier.padding(top = 20.dp), align = TextAlign.Center)
                Spacer(Modifier.height(28.dp)); BigButton(if (i < l.lastIndex) "Next" else "Great", Color.White, lerp(c, Color.Black, .3f), Modifier.widthIn(max = 340.dp), if (i < l.lastIndex) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.ThumbUp) { next() } } } } }
        if (open && f.rarity >= Rarity.RARE) Confetti(i + 1 + f.id.hashCode().mod(3) * 3); if (open && f.rarity >= Rarity.EPIC) Fireworks(i + 1, 3 + f.rarity.ordinal) } }

/** On the log: presents that open when the day is finished. */
@Composable fun GiftHint(ctx: Ctx) { val w = ctx.snap.wins; val n = min(w.waiting.size, w.today); AnimatedVisibility(n > 0, enter = expandVertically(spring(.6f, 300f)) + fadeIn()) { val top = w.waiting.take(max(1, n)).maxBy { it.rarity }; val z = loop(900, 0f); Row(Modifier.fillMaxWidth().clip(R28).background(ground(listOf(top.rarity.c, lerp(top.rarity.c, Color.Black, .35f))) { Brush.horizontalGradient(it) }).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) { repeat(n) { k -> Icon(Icons.Rounded.CardGiftcard, null, Modifier.padding(end = 6.dp).size(34.dp).graphicsLayer { rotationZ = 9 * sin(z.value * 6.2832f + k) }, tint = Color.White) }; Column(Modifier.padding(start = 8.dp)) { Txt(if (n == 1) "An achievement is waiting" else "$n achievements are waiting", T.h2, Color.White); Txt("Finish the day to unwrap ${if (n == 1) "it" else "them"}", T.small, Color.White) } } } }

/** Turned on or off once, big and clear. */
@Composable fun FeatChoice(on: Boolean?, set: (Boolean) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { val h = LocalHapticFeedback.current
    listOf(true, false).forEach { v -> val s = on == v; val z by animateFloatAsState(if (s) 1f else .96f, spring(.5f, 400f), label = ""); val bg by animateColorAsState(if (s) (if (v) Rarity.EPIC.c else Old.c54645F) else pal.card, label = ""); val fg = if (s) Color.White else pal.ink; Column(Modifier.graphicsLayer { scaleX = z; scaleY = z }.fillMaxWidth().tap(R28, give = .95f) { h.performHapticFeedback(HapticFeedbackType.LongPress); set(v) }.background(bg).semantics { selected = s; role = Role.RadioButton }.padding(20.dp)) { if (v) Row(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) { listOf("log3", "gWATER14", "scrsl", "top92", "log365").mapNotNull { id -> FEATS.firstOrNull { it.id == id } }.forEach { Medal(it, true, 46.dp) } }
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (v) "With achievements" else "Without", T.h1, fg); Txt(if (v) "${FEATS.size} silly medals, a few each week" else "Just your numbers, nice and quiet", T.body, fg) }; Icon(if (s) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.pop(s).size(32.dp), tint = fg) } } } }

// ---------- the collection ----------
@Composable fun NextFeat(ctx: Ctx) { if (!ctx.data.featsOn) return; val x = remember(ctx.snap) { nearly(Deeds(ctx.snap), 1).firstOrNull() } ?: return; val (f, n) = x; Panel(pad = 14.dp, onClick = { ctx.nav.go(Page.Sub("Achievements")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Medal(f, false, 54.dp, n.toDouble() / f.need); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Next achievement", T.small, pal.dim); Txt(f.how, T.h3, max = 2) }; Txt("${Fmt.n0(n.toDouble())}/${Fmt.n0(f.need.toDouble())}", T.h3, pal.dim) } } }

@Composable fun FeatsScreen() { val ctx = LocalCtx.current; val on = ctx.data.featsOn; val got = ctx.data.feats; val d = remember(ctx.snap) { Deeds(ctx.snap) }; val all = remember(ctx.cats) { FEATS.filter { it.cat == null || it.cat in ctx.cats || it.id in got } }; var tab by rememberSaveable { mutableStateOf("Shelves") }; var pick by remember { mutableStateOf<Feat?>(null) }; var q by rememberSaveable { mutableStateOf("") }; val w = q.trim().lowercase(); val wait = ctx.snap.wins.waiting.size
    val list = all.filter { f -> if (w.isNotEmpty()) { val open = f.id in got || !f.hidden; listOf(f.name, tr(f.name), if (open) f.how else "", if (open) tr(f.how) else "").any { w in it.lowercase() } } else tab == "All" || tab == "Earned" && f.id in got || tab == "Still to get" && f.id !in got && !f.hidden || f.group == tab }.let { l -> if (tab == "Earned" && w.isEmpty()) l.sortedByDescending { got[it.id] } else l.sortedWith(compareBy({ it.rarity }, { it.id !in got })) }; val have = remember(ctx.snap, list) { list.associate { f -> f.id to if (f.id in got || f.need == 1 || f.hidden) 0 else runCatching { f.have(d) }.getOrDefault(0) } }
    val shelf = remember(ctx.snap, all) { topics(all, got, d) }
    SkyList("Achievements", if (on) "${got.size} of ${all.size}" else "") { if (!on) { item { Panel { Txt("Achievements are off", T.h2); Txt("Switch them on and everything you've already done counts.", T.body, pal.dim); Spacer(Modifier.height(12.dp)); BigButton("Switch on", icon = Icons.Rounded.EmojiEvents) { ctx.store.setNum("feats_off", 0.0) } } }; return@SkyList }
        item { AwardsHead(got, all, wait) }
        val near = nearly(d); if (near.isNotEmpty() && w.isEmpty()) item { NearlyThere(near) { pick = it } }
        item { Search(q, "Search achievements") { q = it } }; if (w.isEmpty()) item { Tabs(listOf("Shelves", "All", "Earned", "Still to get") + FEATS.map { it.group }.distinct(), tab, icon = { null }) { tab = it } }
        if (tab == "Shelves" && w.isEmpty()) { items(shelf, key = { "t" + it.name }) { t -> TopicShelf(t, got, { pick = it }) { tab = t.name } }; val dark = all.count { it.hidden && it.id !in got }; if (dark > 0) item { Txt("$dark are secret. They only show their name.", T.small, pal.dim, Modifier.padding(6.dp)) } }
        else if (list.isEmpty()) item { Empty(if (w.isNotEmpty()) "Nothing with that name. Hidden ones only show their name." else "None yet. The first one is one log away.") }
        (if (tab == "Earned" && w.isEmpty()) listOf(null to list) else list.groupBy { it.rarity }.toSortedMap().map { (r, l) -> r to l }).forEach { (r, l) -> if (r != null) item(key = r.name) { Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(R20).background(ground(listOf(r.c, lerp(r.c, Color.Black, .35f))) { Brush.horizontalGradient(it) }).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(r.label, T.h2, Color.White); if (r >= Rarity.EPIC) Txt("How to get these is a mystery until you do", T.small, Color.White) }; Txt("${l.count { it.id in got }} of ${l.size}", T.h3, Color.White) } }
            items(l.chunked(3), key = { it[0].id }) { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { r.forEach { f -> val g = f.id in got; Column(Modifier.weight(1f).tap(R20, give = .92f) { pick = f }.background(pal.card).semantics(true) { spoken = if (g) "${f.name}, ${f.rarity.label}, earned" else "${f.name}, ${f.rarity.label}, not earned" }.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Medal(f, g, 66.dp, (have[f.id] ?: 0).toDouble() / f.need, tab == "Earned"); Txt(f.name, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), if (g) pal.ink else pal.dim, Modifier.padding(top = 8.dp).heightIn(min = 36.dp), 2, TextAlign.Center); Txt(f.rarity.label, T.tiny, if (pal.dark) lerp(f.rarity.c, Color.White, .4f) else f.rarity.c) } }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } } }
        item { BigButton("Switch achievements off", pal.card, pal.ink, icon = Icons.Rounded.NotificationsOff) { ctx.store.setNum("feats_off", 1.0); ctx.say("Achievements are off. Yours are kept") } } }
    pick?.let { f -> val g = got[f.id]; Sheet(f.name, { pick = null }, null) { val n = if (g == null && f.need > 1 && !f.hidden) runCatching { f.have(d) }.getOrDefault(0) else 0; AwardShow(ctx, f, g, n) { day -> pick = null; ctx.nav.go(Page.Log(day)) } } } }

/** Shown once after an update: what is new and the choice. */
@Composable fun FeatsNew(ctx: Ctx, set: (Boolean) -> Unit) { var on by remember { mutableStateOf(true) }; val n = remember(ctx.snap) { earned(Deeds(ctx.snap)).size }
    Column(Modifier.fillMaxSize().background(pal.map).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) { Txt("New: achievements", T.huge); Txt(if (n > 0) "You've already earned $n of them with what you logged so far." else "Small jokes for real progress.", T.h3, pal.dim); FeatChoice(on) { on = it }; BigButton("Continue", icon = Icons.AutoMirrored.Rounded.ArrowForward) { set(on) } } }

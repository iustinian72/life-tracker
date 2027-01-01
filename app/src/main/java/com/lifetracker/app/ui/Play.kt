package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.Snd
import kotlinx.coroutines.launch
import kotlin.math.*

/** Drag the thumb all the way to confirm. Springs back when you let go early. A tap from a screen reader works too. */
@Composable fun SlideTo(text: String, m: Modifier = Modifier, c: Color = pal.btn, track: Color = c, ink: Color = Color.White, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.AutoMirrored.Rounded.ArrowForward, onDone: () -> Unit) { @Suppress("NAME_SHADOWING") val ink = onto(track, ink); if (LocalPlain.current) { BigButton(text.removePrefix("Slide to ").let { if (it == text) text else it.replaceFirstChar { c -> c.uppercase() } }, if (track == c) c else Color.White, if (track == c) Color.White else c, m, icon) { onDone() }; return }; val h = LocalHapticFeedback.current; val x = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); var fired by remember { mutableStateOf(false) }; val cb by rememberUpdatedState(onDone); val calm = LocalCalm.current
    val run by loop(1700, 0f, 1f)
    BoxWithConstraints(m.fillMaxWidth().height(68.dp).clip(BLOB).background(track).semantics(true) { role = Role.Button; spoken = text; onClick { cb(); true } }) { val far = maxWidth - 68.dp; val px = with(LocalDensity.current) { far.toPx() }
        Row(Modifier.fillMaxSize().padding(start = 74.dp, end = 20.dp).graphicsLayer { alpha = (1 - x.value * 1.6f).coerceIn(0f, 1f) }, Arrangement.SpaceBetween, Alignment.CenterVertically) { Fit(text, T.h2, ink, Modifier.weight(1f)); if (!bigText()) Row { for (i in 0..2) Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp).graphicsLayer { alpha = .25f + .75f * max(0f, 1 - abs(run * 4 - i - .5f)) }, tint = ink) } }
        Box(Modifier.fillMaxHeight().width(68.dp + far * x.value).clip(BLOB).background(ink.copy(alpha = .22f)))
        Box(Modifier.offset { IntOffset((px * x.value).roundToInt(), 0) }.padding(6.dp).size(56.dp).shadow(6.dp, BLOB).clip(BLOB).background(ink).pointerInput(px) { var tick = 0; var pos = 0f
            detectHorizontalDragGestures(onDragStart = { pos = x.value }, onDragEnd = { if (pos > .86f && !fired) { fired = true; h.performHapticFeedback(HapticFeedbackType.LongPress); scope.launch { x.animateTo(1f, tween(110)); cb(); kotlinx.coroutines.delay(600); fired = false; x.snapTo(0f) } } else scope.launch { x.animateTo(0f, spring(.5f, 300f)) } }, onDragCancel = { scope.launch { x.animateTo(0f, spring(.5f, 300f)) } }) { ch, d -> ch.consume(); pos = (pos + d / px).coerceIn(0f, 1f); val to = pos; scope.launch { x.snapTo(to) }; val k = (pos * 12).toInt(); if (k != tick) { tick = k; h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } } }, Alignment.Center) { Icon(if (x.value > .86f) Icons.Rounded.Check else icon, null, Modifier.size(28.dp), tint = if (c == ink) pal.ink else c) } } }

enum class Deco { LINES, RAYS, BUBBLES, STARS, RINGS, BLOCKS, PAPER, NONE }
/** Slow shapes behind a card. t runs 0 to 1 and repeats without a jump. */
/* its sizes were chosen for a screen with 2.6 pixels a point */ fun DrawScope.deco(k: Deco, t: Float) { val q = density / 2.6f; scale(q, q, Offset.Zero) { shapes(k, t, size.width / q, size.height / q) } }
private fun DrawScope.shapes(k: Deco, t: Float, W: Float, H: Float) { val w = Color.White; val tau = (2 * PI).toFloat(); fun rnd(i: Int, s: Int) = ((sin(i * 127.1 + s * 311.7) * 43758.5453).let { it - floor(it) }).toFloat()
    when (k) { Deco.LINES -> for (i in 0 until 7) { val p = Path(); val y0 = H * (.08f + i * .15f); var x = -20f; while (x <= W + 20) { val y = y0 + sin(x / W * 5f + t * tau + i) * H * .035f; if (x < 0) p.moveTo(x, y) else p.lineTo(x, y); x += 24f }; drawPath(p, w.copy(alpha = .1f), style = Stroke(26f + i * 3, cap = StrokeCap.Round)) }
        Deco.RAYS -> { val o = Offset(W / 2, H * .4f); rotate(t * 30f, o) { for (i in 0 until 12) { val p = Path(); val a = i * tau / 12; p.moveTo(o.x, o.y); p.lineTo(o.x + cos(a) * H * 1.2f, o.y + sin(a) * H * 1.2f); p.lineTo(o.x + cos(a + .26f) * H * 1.2f, o.y + sin(a + .26f) * H * 1.2f); p.close(); drawPath(p, w.copy(alpha = .08f)) } } }
        Deco.BUBBLES -> for (i in 0 until 16) { val u = (rnd(i, 1) + t * (1 + i % 2)) % 1f; drawCircle(w.copy(alpha = .13f * (1 - u)), 24f + 90 * rnd(i, 2), Offset(W * rnd(i, 3) + sin(u * tau + i) * 30, H * (1.08f - u * 1.2f))) }
        Deco.STARS -> for (i in 0 until 60) drawCircle(w.copy(alpha = .15f + .55f * abs(sin(t * tau * (1 + i % 3) + i))), 2f + 5 * rnd(i, 4), Offset(W * rnd(i, 5), H * rnd(i, 6)))
        Deco.RINGS -> for (i in 0 until 5) { val u = (t * 2 + i / 5f) % 1f; drawCircle(w.copy(alpha = .22f * (1 - u)), W * (.1f + u * 1.1f), Offset(W * .8f, H * .2f), style = Stroke(22f)) }
        Deco.BLOCKS -> for (i in 0 until 14) { val s = 60f + 120 * rnd(i, 7); val o = Offset(W * rnd(i, 8), H * rnd(i, 9) + sin(t * tau + i) * 26); rotate(sin(t * tau + i * 2) * 14 + 20 * i, o) { drawRoundRect(w.copy(alpha = .08f), Offset(o.x - s / 2, o.y - s / 2), Size(s, s), CornerRadius(s * .3f)) } }
        Deco.PAPER -> for (i in 0 until 40) { val u = (rnd(i, 1) + t * (1 + i % 2)) % 1f; val o = Offset(W * rnd(i, 2) + sin(u * 9 + i) * 24, H * (u * 1.1f - .05f)); rotate(u * 720 + i * 30, o) { drawRoundRect(w.copy(alpha = .3f), Offset(o.x - 11, o.y - 6), Size(22f, 12f), CornerRadius(5f)) } }
        Deco.NONE -> {} } }

/** One full-screen card. auto: moves on by itself; cards you play with wait for you. */
class Card(val c: Color, val c2: Color, val deco: Deco, val auto: Boolean = true, val party: Boolean = false, val body: @Composable ColumnScope.(next: () -> Unit) -> Unit, /** The share picture that belongs to it. */ val shot: String = "")

/** Plays cards like a story: tap right or left, hold to pause. */
@Composable fun Player(cards: List<Card>, title: String, paused: Boolean = false, onShare: ((Card) -> Unit)? = null, close: () -> Unit) { if (cards.isEmpty()) return; var at by rememberSaveable { mutableIntStateOf(0) }; var dir by remember { mutableIntStateOf(1) }; var hold by remember { mutableStateOf(false) }; val prog = remember { Animatable(0f) }; val calm = LocalCalm.current; val h = LocalHapticFeedback.current; val i = at.coerceIn(cards.indices); val card = cards[i]
    LightBars()
    fun go(d: Int) { val n = i + d; if (n in cards.indices) { dir = d; at = n; Sound.of(if (cards[n].party) Snd.POP else Snd.CARD, if (cards[n].party) 0 else n); h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } else if (n > cards.lastIndex) close() }
    LaunchedEffect(at) { prog.snapTo(0f) }
    LaunchedEffect(at, hold, paused) { if (card.auto && !calm && !hold && !paused && i < cards.lastIndex) { if (prog.value >= 1f) prog.snapTo(0f); prog.animateTo(1f, tween(((1 - prog.value) * 8500).toInt().coerceAtLeast(1), easing = LinearEasing)); go(1) } }
    androidx.activity.compose.BackHandler { close() }
    val a by animateColorAsState(card.c, tween(450), label = ""); val b by animateColorAsState(card.c2, tween(450), label = ""); val t by loop(16000, .2f, 1f)
    // in the new look every card stands in the night sky, and its colour is the light below: white words can be read on all of them
    val night = LINES.value != null; val lit = a.let { if (it.luminance() < .12f) lerp(it, Color.White, .35f) else it }
    Box(Modifier.fillMaxSize().then(if (night) Modifier.background(Brush.verticalGradient(Hue.sky)).grained { drawRect(Brush.radialGradient(listOf(lit.copy(alpha = .42f), lit.copy(alpha = .12f), Color.Transparent), Offset(size.width / 2, size.height * 1.05f), size.height * .62f)); deco(card.deco, t) } else Modifier.background(Brush.verticalGradient(listOf(a, b))).grained { deco(card.deco, t) }).pointerInput(cards.size, i) { detectTapGestures(onPress = { val t0 = android.os.SystemClock.uptimeMillis(); hold = true; tryAwaitRelease(); hold = false; if (android.os.SystemClock.uptimeMillis() - t0 > 400) Unit }, onLongPress = {}, onTap = { o -> go(if (o.x < size.width * .3f) -1 else 1) }) }) {
        CompositionLocalProvider(LocalContentColor provides Color.White) { Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { cards.indices.forEach { k -> Box(Modifier.weight(1f).height(5.dp).clip(BLOB).background(Color.White.copy(alpha = .3f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (k < i) 1f else if (k > i) 0f else if (card.auto && !calm && i < cards.lastIndex) prog.value else 1f).clip(BLOB).background(if (night) lit else Color.White)) } } }
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(title, T.h3, m = Modifier.weight(1f)); if (onShare != null) { RoundBtn(Icons.Rounded.Share, "Share", Color.White.copy(alpha = .2f), Color.White, 44.dp) { onShare(card) }; Spacer(Modifier.width(8.dp)) }; RoundBtn(Icons.Rounded.Close, "Close", Color.White.copy(alpha = .2f), Color.White, 44.dp, close) }
            AnimatedContent(i, Modifier.weight(1f), transitionSpec = { if (calm) fadeIn() togetherWith fadeOut() else { val sp = spring<IntOffset>(.78f, 330f); (slideInHorizontally(sp) { it * dir } + scaleIn(spring(.7f, 300f), .82f) + fadeIn()) togetherWith (slideOutHorizontally(sp) { -it * dir / 2 } + scaleOut(tween(220), .86f) + fadeOut(tween(200))) } }, label = "card") { k -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp).heightIn(min = 520.dp), Arrangement.Center) { cards[k].body(this) { go(1) } } } } }; if (card.party) Confetti(i + 1) } }

/** Small round cloud of taps: pops when touched, grows back. For waiting rooms. */
@Composable fun Poppers(m: Modifier = Modifier, onPop: (Int) -> Unit = {}) { val h = LocalHapticFeedback.current; Column(m, Arrangement.spacedBy(8.dp)) { for (r in 0 until 3) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { for (k in 0 until 7) { var n by remember { mutableIntStateOf(0) }; val s = remember { Animatable(1f) }; val sc = rememberCoroutineScope(); val c = com.lifetracker.app.engine.Cat.entries[(k + r) % 7].c
    Box(Modifier.burst(n, c).size(38.dp).graphicsLayer { scaleX = s.value; scaleY = s.value }.clip(BLOB).background(c).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { n++; onPop(1); Sound.of(Snd.TICK); h.performHapticFeedback(HapticFeedbackType.LongPress); sc.launch { s.animateTo(.1f, tween(90)); s.animateTo(1f, spring(.38f, 160f)) } }.semantics { spoken = "Bubble" }) } } } }

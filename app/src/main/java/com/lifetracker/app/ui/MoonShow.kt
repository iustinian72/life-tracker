package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.repeatOnLifecycle
import com.lifetracker.app.engine.*
import kotlin.math.*

/** A show over the whole screen. */
class Blast(val kind: Kind, val course: Course, val title: String, val text: String, /** Reached the Moon or its orbit. */ val moon: Boolean = true, /** How far the rocket is built. */ val parts: Int = 0, /** What it flies to, by [Goal]. */ val to: Int = 1, /** Its [Grade], from 1. */ val rank: Int = 1, /** The mission and its days, for the last picture. */ val name: String = "", val days: Int = 0, /** The number that moved most. */ val better: String = "") { enum class Kind(val long: Float) { LAUNCH(com.lifetracker.app.ui.LAUNCH), STAGE(com.lifetracker.app.ui.STAGE), LANDING(com.lifetracker.app.ui.LANDING) } }

/** Plays a launch, a stage coming off or a landing, and the phone shakes with it. A tap skips to the end, another one closes it. */
@Composable fun MoonShow(x: Blast, close: () -> Unit) { val calm = LocalCalm.current; var s by remember(x) { mutableFloatStateOf(if (calm) x.kind.long else 0f) }; val c = x.course; val h = LocalHapticFeedback.current; val shut by rememberUpdatedState(close); val said = remember(x) { HashSet<Int>() }; val look = shipLook(LocalCtx.current); LightBars(); androidx.activity.compose.BackHandler { if (s < x.kind.long) s = x.kind.long else shut() }
    LaunchedEffect(x) { var last = 0L; var buzz = 0f
        fun once(n: Int, at: Float, snd: Snd, step: Int = 0) { if (s >= at && said.add(n)) { Sound.of(snd, step); h.performHapticFeedback(HapticFeedbackType.LongPress) } }
        while (s < x.kind.long) withFrameNanos { n -> if (last != 0L) s += ((n - last) / 1e9f).coerceAtMost(.05f); last = n; when (x.kind) { Blast.Kind.LAUNCH -> { for (i in 0..2) once(i, i + .05f, Snd.BEEP, 3 - i); once(3, 3f, Snd.BEEP, 0); once(4, 3.02f, Snd.ROAR); if (s in 3f..6.6f && s - buzz > .07f + max(0f, s - 5f) * .06f) { buzz = s; h.performHapticFeedback(if ((s * 14).toInt() % 3 == 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove) } }
                Blast.Kind.STAGE -> { once(0, .85f, Snd.CLUNK); once(1, 1.7f, Snd.MEDAL); if (s in .9f..1.7f && s - buzz > .08f) { buzz = s; h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }; Blast.Kind.LANDING -> { once(0, 4f, Snd.LAND); once(1, 5.2f, if (x.moon) Snd.LEVEL else Snd.DONE); if (x.moon && s in 2.4f..4f && s - buzz > .1f) { buzz = s; h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } } } }; if (x.kind == Blast.Kind.STAGE) shut() }
    Box(Modifier.fillMaxSize().background(Hue.sky[0]).pointerInput(x) { detectTapGestures { if (s < x.kind.long) s = x.kind.long else shut() } }.semantics { contentDescription = tr(x.title) }) { val grain = remember { PixelSheet() }
        // once the ship stands, the ground moves up and makes room for the buttons
        val lift = if (x.kind == Blast.Kind.LANDING && x.moon && x.to != 0 && x.name.isNotEmpty()) .14f * ((s - 5f) / .7f).coerceIn(0f, 1f) else 0f; if (lift > 0) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.2f).background(if (x.to == 2) Old.c5A2C20 else Old.c4A4947))
        Canvas(Modifier.fillMaxSize().graphicsLayer { translationY = -lift * size.height }) { grain.paint(this) { when (x.kind) { Blast.Kind.LAUNCH -> launchShow(s, c.deep, c.glow, x.parts, x.rank); Blast.Kind.STAGE -> stageShow(s, c.deep, c.glow, x.parts, x.rank); Blast.Kind.LANDING -> landingShow(s, c.deep, c.glow, x.moon, x.parts, x.to, x.rank) } } }
        if (x.kind == Blast.Kind.LAUNCH && s < 3f) { val k = s % 1f; Txt("${3 - s.toInt()}", T.giant.copy(fontSize = 150.sp, lineHeight = 160.sp), Color.White, Modifier.align(Alignment.Center).graphicsLayer { scaleX = 1.9f - .9f * min(1f, k * 3.2f); scaleY = scaleX; alpha = min(1f, k * 5) * (1 - ((k - .72f) / .28f).coerceIn(0f, 1f)); translationY = -size.height * 1.28f }, raw = true) }
        if (x.kind == Blast.Kind.LANDING && x.moon && x.name.isNotEmpty()) { Landed(x, ((s - 5f) / .7f).coerceIn(0f, 1f), s >= x.kind.long, shut); return@Box }
        val from = when (x.kind) { Blast.Kind.LAUNCH -> 5.9f; Blast.Kind.STAGE -> 1.2f; Blast.Kind.LANDING -> 5f }; val k = ((s - from) / .7f).coerceIn(0f, 1f); if (k > 0) Column(Modifier.align(if (x.kind == Blast.Kind.LANDING) Alignment.TopCenter else Alignment.BottomCenter).systemBarsPadding().padding(24.dp, 56.dp).graphicsLayer { alpha = k; translationY = (1 - k) * 40 * density }, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Txt(x.title, T.giant.copy(fontSize = 42.sp, lineHeight = 46.sp, shadow = Shadow(Color.Black, Offset(0f, 4f), 20f)), Color.White, align = TextAlign.Center); Txt(x.text, T.h2.copy(shadow = Shadow(Color.Black, Offset(0f, 3f), 14f)), Color.White, align = TextAlign.Center); if (s >= x.kind.long && x.kind != Blast.Kind.STAGE) Txt("Tap to go on", T.small, Color.White.copy(alpha = .75f)) } } }

/** The last picture of a landing: what it was, what changed, the dog next to the flag, and two ways on. */
@Composable private fun BoxScope.Landed(x: Blast, k: Float, still: Boolean, shut: () -> Unit) { if (k <= 0f) return; val ctx = LocalCtx.current; var send by remember { mutableStateOf(false) }; val w = Hue.ink
    Column(Modifier.align(Alignment.TopStart).systemBarsPadding().padding(start = 24.dp, end = 150.dp, top = 24.dp).graphicsLayer { alpha = k; translationY = (1 - k) * 30 * density }, Arrangement.spacedBy(4.dp)) { Title("Landed", T.giant.copy(color = w)); Txt(x.title, T.h2, w); Txt("${tr(x.name)}, ${tr("${x.days} days")}", T.h3, LAB_ON.takeIf { LINES.value != null } ?: Old.cFFC94D, raw = true); if (x.better.isNotEmpty()) Txt(x.better, T.h3, w, raw = true); Txt(x.text, T.small, w) }
    if (ctx.home("tsar")) BoxWithConstraints(Modifier.matchParentSize()) { Box(Modifier.offset(14.dp, maxHeight * (if (x.to == 0) .70f else .68f) - CELL * 24).graphicsLayer { alpha = k }) { PetArt("sit", CELL, dark = true) } }
    if (still) Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp).widthIn(max = 480.dp).rise(), Arrangement.spacedBy(10.dp)) { if (x.course.id !in GENTLE) BigButton("Show it off", Hue.btn, icon = Icons.Rounded.IosShare) { send = true }; BigButton("Look around", Hue.sunk, w, icon = null, onClick = shut) }
    if (send) androidx.compose.ui.window.Dialog({ send = false }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) { CardGallery(ctx, CardKind.FLIGHT) { send = false } } }

/** Seconds that pass while the page is on screen. */
@Composable fun space(): State<Float> { val s = remember { mutableFloatStateOf(0f) }; val calm = LocalCalm.current; val lite = LocalLite.current; val life = androidx.lifecycle.compose.LocalLifecycleOwner.current; if (!calm) LaunchedEffect(life) { life.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { var last = 0L; while (true) { withFrameNanos { n -> if (last != 0L) s.floatValue += ((n - last) / 1e9f).coerceAtMost(.1f); last = n }; if (lite) kotlinx.coroutines.delay(60) } } }; return s }

/** A bar with stripes that flow through it, like fuel. */
@Composable fun Tube(name: String, value: String, k: Double, c: Color, clock: State<Float>, m: Modifier = Modifier, marks: List<Float> = emptyList(), high: Dp = 16.dp) { val g0 by grow(name to value, 1300); val g = (k * g0).toFloat().coerceIn(0f, 1f); Column(m.semantics(true) {}, Arrangement.spacedBy(4.dp)) { Row { Txt(name, T.small, Color.White.copy(alpha = .82f), Modifier.weight(1f), 1); Txt(value, T.small, Color.White, max = 1) }
    Canvas(Modifier.fillMaxWidth().height(high)) { val r = CornerRadius(size.height / 2); drawRoundRect(Color.White.copy(alpha = .14f), cornerRadius = r); val w = size.width * g; if (w > 2) { val shape = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, max(size.height, w), size.height, r)) }; clipPath(shape) { drawRect(Brush.horizontalGradient(listOf(lerp(c, Color.Black, .35f), c, lerp(c, Color.White, .45f)), 0f, max(size.height, w))); val gap = 18.dp.toPx(); var x = -size.height + (clock.value * 22.dp.toPx()) % gap; while (x < w) { drawLine(Color.White.copy(alpha = .18f), Offset(x, size.height), Offset(x + size.height, 0f), 5.dp.toPx()); x += gap }; drawRect(Color.White.copy(alpha = .22f), size = Size(w, size.height * .36f)) }; drawCircle(Color.White.copy(alpha = .35f + .25f * sin(clock.value * 5)), size.height * .30f, Offset(max(size.height, w) - size.height / 2, size.height / 2)) }; marks.forEach { drawLine(Color.White.copy(alpha = .8f), Offset(size.width * it, -2 * density), Offset(size.width * it, size.height + 2 * density), 1.5f * density) } } } }

/** One small field for every day of the flight: a flame for a good burn, dark for none, and the rest still to come. */
@Composable fun Tape(g: Campaign, m: Modifier, clock: State<Float>) { val c = g.c.plan; val say = "${g.wins} of ${g.day} days were held"; Canvas(m.semantics { contentDescription = tr(say) }) { val n = g.c.days; val per = if (n > 45) 30 else if (n > 30) 23 else 15; val rows = (n + per - 1) / per; val w = size.width / per; val h = size.height / rows; for (i in 0 until n) { val o = Offset(w * (i % per + .5f), h * (i / per + .5f)); val r = min(w, h) * .40f; val won = g.won.getOrNull(i); val now = i == g.day - 1 && !g.due; if (i < g.day && won == true) { drawCircle(c.glow.copy(alpha = .25f), r * 1.4f, o); drawPath(Path().apply { val f = r * (1.05f + .10f * sin(clock.value * 6 + i)); moveTo(o.x, o.y - f * 1.15f); cubicTo(o.x + f * .95f, o.y - f * .1f, o.x + f * .75f, o.y + f, o.x, o.y + f); cubicTo(o.x - f * .75f, o.y + f, o.x - f * .95f, o.y - f * .1f, o.x, o.y - f * 1.15f); close() }, Brush.verticalGradient(listOf(Color.White, c.glow, lerp(c.glow, Old.cFF7A2F, .6f)), o.y - r, o.y + r)) } else drawCircle(Color.White.copy(alpha = if (i < g.day) .30f else .12f), r * .62f, o, style = if (i < g.day && won == false) Stroke(1.6f * density) else Fill); if (now) drawCircle(Color.White.copy(alpha = .6f + .4f * sin(clock.value * 3)), r * 1.45f, o, style = Stroke(1.6f * density)) } } }

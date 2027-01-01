package com.lifetracker.app.ui

import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** True when the user picked calm motion in Settings. Android's own "remove animations" is respected as well. */
val LocalCalm = staticCompositionLocalOf { false }
/** Whether animations are switched off for the whole phone, under Accessibility. The app then keeps still too. */
@Composable fun stillPhone(): Boolean { val r = androidx.compose.ui.platform.LocalContext.current.contentResolver; val key = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE; fun now() = android.provider.Settings.Global.getFloat(r, key, 1f) == 0f
    var still by remember { mutableStateOf(now()) }; DisposableEffect(r) { val o = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) { override fun onChange(self: Boolean) { still = now() } }; r.registerContentObserver(android.provider.Settings.Global.getUriFor(key), false, o); onDispose { r.unregisterContentObserver(o) } }; return still }
/** Fewer effects for slow phones: scenery stands still, everything you touch still moves. */
val LocalLite = staticCompositionLocalOf { false }
/** Colour of small icons in lists: the category the screen belongs to. */
val LocalTint = compositionLocalOf<Color?> { null }

/** A clock that runs 0 to [to] and repeats. Read it inside a draw or layer block, so only the drawing repeats and not the whole screen.
 *  Slow scenery moves less than a pixel per frame, so it is redrawn about 20 times a second instead of 60 to 120. It stops with the screen. */
@Composable fun loop(ms: Int, rest: Float = .2f, to: Float = 1f, gap: Long = if (ms >= 6000) 45 else 0): State<Float> { if (LocalCalm.current || LocalLite.current && gap > 0) return remember(rest) { mutableFloatStateOf(rest) }
    if (gap == 0L) return rememberInfiniteTransition(label = "loop").animateFloat(0f, to, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "loop")
    val v = remember { mutableFloatStateOf(0f) }; LaunchedEffect(ms, to) { val t0 = withFrameMillis { it }; while (true) { withFrameMillis { v.floatValue = (it - t0) % ms / ms.toFloat() * to }; kotlinx.coroutines.delay(gap) } }; return v }

/** Clickable that gives under the finger and springs back. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.tap(shape: Shape, enabled: Boolean = true, give: Float = .96f, onLong: (() -> Unit)? = null, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }; val down by src.collectIsPressedAsState(); val calm = LocalCalm.current
    val s by animateFloatAsState(if (down && !calm) give else 1f, spring(.42f, 650f), label = "tap")
    return this.graphicsLayer { scaleX = s; scaleY = s }.clip(shape).combinedClickable(src, LocalIndication.current, enabled, onLongClick = onLong, onClick = onClick)
}

/** Neighbours that appear together start one after the other. */
private object Queue { var t = 0L; var n = 0; fun next(): Long { val now = SystemClock.uptimeMillis(); n = if (now - t > 90) 0 else n + 1; t = now; return min(n, 9) * 36L } }

/** Cards rise into place the first time they appear, not again while scrolling back. */
@Composable
fun Modifier.rise(): Modifier {
    if (LocalCalm.current) return this
    var seen by rememberSaveable { mutableStateOf(false) }; val a = remember { Animatable(if (seen) 1f else 0f) }
    LaunchedEffect(Unit) { if (!seen) { val w = Queue.next(); seen = true; if (w > 0) kotlinx.coroutines.delay(w); a.animateTo(1f, spring(.68f, 240f)) } }
    return graphicsLayer { val v = a.value; alpha = (v * 1.5f).coerceIn(0f, 1f); translationY = (1 - v) * 34.dp.toPx(); scaleX = .94f + .06f * v; scaleY = scaleX }
}
/** Pops in with a small overshoot. */
@Composable
fun Modifier.pop(key: Any? = Unit): Modifier {
    if (LocalCalm.current) return this
    val a = remember { Animatable(0f) }; LaunchedEffect(key) { a.snapTo(.4f); a.animateTo(1f, spring(.38f, 420f)) }
    return graphicsLayer { scaleX = a.value; scaleY = a.value }
}
/** 0 to 1 once per key: bars grow, lines draw, rings fill. */
@Composable
fun grow(key: Any? = Unit, ms: Int = 850): State<Float> {
    val calm = LocalCalm.current; val a = remember { Animatable(if (calm) 1f else 0f) }
    LaunchedEffect(key) { if (!calm) { a.snapTo(0f); a.animateTo(1f, tween(ms, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))) } }
    return a.asState()
}

/** A score that counts up when it appears and rolls to every new value. */
@Composable
fun Count(v: Double, style: TextStyle, color: Color = androidx.compose.material3.LocalContentColor.current, m: Modifier = Modifier, fmt: (Double) -> String = { Fmt.n0(it) }) {
    if (!v.ok) { Txt("–", style, color, m, 1); return }
    val calm = LocalCalm.current; var from by rememberSaveable { mutableDoubleStateOf(0.0) }; val a = remember { Animatable(if (calm) 1f else 0f) }; val start = remember(v) { from }
    LaunchedEffect(v) { if (start != v && !calm) { a.snapTo(0f); a.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) } else a.snapTo(1f); from = v }
    Txt(fmt(if (start == v) v else start + (v - start) * a.value), style, color, m.clearAndSetSemantics { text = AnnotatedString(com.lifetracker.app.engine.tr(fmt(v))) }, 1)
}

/** Text whose characters slide when they change, like a departure board. */
@Composable
fun Roll(s0: String, style: TextStyle, color: Color = androidx.compose.material3.LocalContentColor.current, m: Modifier = Modifier) {
    val s = say(s0); if (LocalCalm.current || s.length > 14) { Txt(s, style, color, m, 1); return }
    Row(m.clearAndSetSemantics { text = AnnotatedString(s) }) { s.forEachIndexed { i, ch -> key(s.length - i) {
        AnimatedContent(ch, transitionSpec = { val up = if (targetState > initialState) 1 else -1; (slideInVertically(spring(.7f, 380f)) { it * up } + fadeIn()) togetherWith (slideOutVertically(spring(.9f, 380f)) { -it * up } + fadeOut()) using SizeTransform(false) }, label = "roll") { Txt(it.toString(), style, color, max = 1) } } } }
}

/** Progress arc around a number. */
@Composable
fun Ring(p: Double, c: Color, size: Dp, bg: Color = pal.line, w: Dp = 8.dp, m: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val g by grow(); val a by animateFloatAsState(if (p.ok) p.coerceIn(0.0, 1.0).toFloat() else 0f, spring(.75f, 120f), label = "ring")
    Box(m.size(size).drawBehind { val s = w.toPx(); val o = Offset(s / 2, s / 2); val z = Size(this.size.width - s, this.size.height - s)
        if (!SMOOTH.value) { val b = max(2f, floor(s)); val r = (this.size.minDimension - b) / 2; val n = (r * 1.5f * PI.toFloat() / (b * 1.45f)).roundToInt().coerceIn(9, 60); val on = blocks((a * g).toDouble(), n); for (i in 0 until n) { val t = (-225 + 270f * i / (n - 1)) * PI / 180; drawRect(if (i < on) c else bg, Offset((center.x + cos(t) * r - b / 2).roundToInt().toFloat(), (center.y + sin(t) * r - b / 2).roundToInt().toFloat()), Size(b, b)) }; return@drawBehind }
        drawArc(bg, 135f, 270f, false, o, z, style = Stroke(s, cap = StrokeCap.Round)); if (a > 0) drawArc(c, 135f, 270f * a * g, false, o, z, style = Stroke(s, cap = StrokeCap.Round)) }, Alignment.Center, content = content)
}

/** Paper confetti in the seven line colours. Fires each time n changes, in turn as a fountain, two side cannons and falling from the top. */
@Composable
fun Confetti(n: Int) {
    if (n == 0 || LocalCalm.current) return; val lite = LocalLite.current
    val t = remember { Animatable(0f) }; val bits = remember(n) { val r = java.util.Random(n * 7919L); List(if (lite) 40 else 110) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    LaunchedEffect(n) { t.snapTo(0f); t.animateTo(1f, tween(2300, easing = LinearEasing)) }
    if (t.value < 1f) PixelCanvas(Modifier.fillMaxSize()) { val k = t.value
        bits.forEachIndexed { i, b -> val a = -PI / 2 + (b[0] - .5) * 2.2; val v = (.55f + b[1] * .75f) * size.height; val x = size.width / 2 + (cos(a) * v * k).toFloat() + sin(k * 9 + i) * 10; val y = size.height * .72f + (sin(a) * v * k).toFloat() + size.height * 1.25f * k * k; val left = i % 2 == 0; val p = when (n % 3) { 1 -> Offset(x, y); 2 -> Offset((if (left) 0f else size.width) + (if (left) 1 else -1) * size.width * (.25f + .8f * b[1]) * (1 - (1 - k) * (1 - k)), size.height * (.75f - (.45f + .5f * b[0]) * k * 1.5f + 1.35f * k * k)); else -> Offset(size.width * b[0] + sin(k * 8 + i) * 34, size.height * (-.15f - .35f * b[1] + (1.1f + .5f * b[2]) * k)) }
            rotate(k * (400 + 900 * b[2]) * if (i % 2 == 0) 1 else -1, p) { drawRoundRect(Cat.entries[i % 7].c.copy(alpha = (2.2f - 2.2f * k).coerceIn(0f, 1f)), Offset(p.x - 9, p.y - 5), Size(14f + 14 * b[3], 9f + 9 * b[4]), CornerRadius(5f)) } } }
}

/** Water that rises to the share of the goal and keeps a slow wave. */
@Composable
fun Modifier.water(p: Double, c: Color): Modifier {
    val lv by animateFloatAsState(if (p.ok) p.coerceIn(0.0, 1.0).toFloat() else 0f, spring(.55f, 60f), label = "water")
    val ph = loop(3200, 0f, (2 * PI).toFloat(), 28)
    return drawBehind { if (lv <= 0f) return@drawBehind; val y = size.height * (1 - lv * .94f)
        for (k in 0..1) { val pt = Path(); pt.moveTo(0f, size.height); var x = 0f; while (x <= size.width + 8) { pt.lineTo(x, y + sin(x / size.width * 7f + ph.value * (if (k == 0) 1 else -1) + k * 2f) * 7f); x += 8f }; pt.lineTo(size.width, size.height); pt.close(); drawPath(pt, c.copy(alpha = .16f)) } }
}

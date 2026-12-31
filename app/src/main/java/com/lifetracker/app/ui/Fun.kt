package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** The feel of everything you drag: quick to follow, soft to settle. */
private val FOLLOW = spring<Float>(.8f, 1500f)
private val SETTLE = spring<Float>(.62f, 420f)

/** Fat round slider. Drag or tap; it ticks on every step and saves when you let go. ghost: faint thumb while nothing is set. goal: small flag on the track. */
@Composable
fun Slide(value: Double?, from: Double, to: Double, step: Double, c: Color, m: Modifier = Modifier, icon: ImageVector? = null, ghost: Double? = null, goal: Double? = null, label: String = "", say: (Double) -> String = { Fmt.trim(it) }, onLive: (Double?) -> Unit = {}, /** Step while the finger is away from the track. */ fine: Double = step, onDone: (Double) -> Unit) {
    if (LocalPlain.current) { val at = ghost ?: goal ?: from; fun move(k: Int) = onDone(if (value == null) at.coerceIn(from, to) else (round((value + k * step) / step) * step).coerceIn(from, to))
        NumberBox(label, value?.let(say), 0, { move(-it) }, { move(it) }, null); return }
    var slow by remember { mutableStateOf(false) }; var hits by remember { mutableIntStateOf(0) }; val fi by rememberUpdatedState(fine); val gl by rememberUpdatedState(goal); val h = LocalHapticFeedback.current; var live by remember { mutableStateOf<Double?>(null) }; val cb by rememberUpdatedState(onDone); val lv by rememberUpdatedState(onLive); val a by rememberUpdatedState(from); val b by rememberUpdatedState(to); val st by rememberUpdatedState(step); val cur by rememberUpdatedState(value)
    val held = live != null; val shown = live ?: value ?: ghost ?: from; val on = live != null || value != null
    val f by animateFloatAsState(((shown - from) / (to - from)).coerceIn(0.0, 1.0).toFloat(), if (held) FOLLOW else SETTLE, label = "slide"); val big by animateFloatAsState(if (held) 1.14f else 1f, spring(.45f, 600f), label = "thumb"); val ink by animateFloatAsState(if (on) 1f else .28f, label = "")
    BoxWithConstraints(m.fillMaxWidth().height(56.dp).semantics { spoken = "$label, ${cur?.let(say) ?: "not set"}"; progressBarRangeInfo = ProgressBarRangeInfo((cur ?: from).toFloat(), from.toFloat()..to.toFloat()); setProgress { v -> cb((round(v / step) * step).coerceIn(from, to)); true } }) {
        val pad = 28.dp; val run = maxWidth - pad * 2
        Box(Modifier.fillMaxSize().pointerInput(Unit) { val p = 28.dp.toPx(); var last = 0L
            var fx = 0f; fun at(x: Float, st: Double): Double { val q = ((x - p) / (size.width - 2 * p)).coerceIn(0f, 1f); return (round((a + q * (b - a)) / st) * st).coerceIn(a, b) }
            fun move(x: Float, s: Double = st) { val v = at(x, s); if (v != live) { val was = live; val g = gl; if (g != null && was != null && was < g && v >= g && g < b) { hits++; h.performHapticFeedback(HapticFeedbackType.LongPress); last = android.os.SystemClock.uptimeMillis() + 60 }; val t = android.os.SystemClock.uptimeMillis(); if (t - last > 28) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); last = t }; live = v; lv(v) } }
            // once a drag has begun every movement belongs to the slider, so the page can't take the finger away
            awaitEachGesture { val down = awaitFirstDown(false); val s = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() } ?: return@awaitEachGesture; fx = s.position.x; slow = false; move(fx)
                val kept = drag(s.id) { ch -> val d = ch.positionChange().x; ch.consume(); val off = abs(ch.position.y - size.height / 2f); val k = if (off < 62.dp.toPx()) 1f else if (off < 130.dp.toPx()) .3f else .1f; slow = k < 1f; if (d != 0f) { fx = (fx + d * k).coerceIn(p, size.width - p); move(fx, if (slow) fi else st) } }
                if (kept) live?.let { cb(it) }; live = null; slow = false; lv(null) } }
            .pointerInput(Unit) { val p = 28.dp.toPx(); detectTapGestures { o -> val q = ((o.x - p) / (size.width - 2 * p)).coerceIn(0f, 1f); h.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb((round((a + q * (b - a)) / st) * st).coerceIn(a, b)) } }) {
            Box(Modifier.fillMaxWidth().height(44.dp).align(Alignment.Center).clip(CircleShape).background(pal.sunk)) {
                Box(Modifier.fillMaxHeight().width(pad * 2 + run * f).clip(CircleShape).background(Brush.horizontalGradient(listOf(c.copy(alpha = ink * .78f), c.copy(alpha = ink)))))
                if (goal != null && goal > from && goal < to) Box(Modifier.align(Alignment.CenterStart).offset(x = pad + run * ((goal - from) / (to - from)).toFloat() - 2.dp).size(4.dp, 18.dp).clip(CircleShape).background(if (on && shown >= goal) Color.White.copy(alpha = .8f) else pal.dim.copy(alpha = .55f))) }
            Box(Modifier.align(Alignment.CenterStart).offset(x = run * f + 6.dp).burst(hits, c).size(44.dp).graphicsLayer { scaleX = big; scaleY = big }.shadow(if (held) 10.dp else 4.dp, CircleShape).clip(CircleShape).background(if (on) Color.White else pal.card), Alignment.Center) { Icon(icon ?: Icons.Rounded.DragHandle, null, Modifier.size(24.dp).graphicsLayer { rotationZ = if (held) (f - .5f) * 24 else 0f }, tint = if (on) c else pal.dim) }
            if (slow) Row(Modifier.align(Alignment.CenterStart).offset(x = run * f - 6.dp, y = (-48).dp).pop().clip(CircleShape).background(if (pal.dark) pal.line else pal.ink).padding(horizontal = 12.dp, vertical = 4.dp)) { Txt("Fine", T.small, Color.White, max = 1) }
        }
    }
}

/** Slider with its name, live value and one-tap suggestions. Tap the value to type it. */
@Composable
fun SlideRow(label: String, value: Double?, to: Double, step: Double, c: Color, fmt: (Double) -> String, from: Double = 0.0, level: (Double) -> Int = { 0 }, ghost: Double? = null, goal: Double? = null, icon: ImageVector? = iconFor(label), hints: List<Pair<String, Double>> = emptyList(), exact: (() -> Unit)? = null, extra: (@Composable RowScope.() -> Unit)? = null, fine: Double = step, onDone: (Double) -> Unit) {
    if (LocalPlain.current) { NumberRow(label, value, from, max(to, value ?: 0.0), step, ghost ?: goal ?: from, fmt, level, icon, exact, extra, onDone); return }
    var live by remember { mutableStateOf<Double?>(null) }; val v = live ?: value; val top = max(to, value ?: 0.0)
    @Composable fun tips() { if (value == null && live == null) hints.take(2).forEach { (n, x) -> Row(Modifier.padding(end = 6.dp).tap(CircleShape, give = .9f) { onDone(x) }.background(pal.sunk).padding(horizontal = 12.dp, vertical = 8.dp)) { Txt("$n ${fmt(x)}", T.small, pal.dim, max = 1) } } }
    /* on a narrow screen or with large text the suggestions get their own line, so the name stays readable */ val tight = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale < 380
    Column(Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Icon(icon, null, Modifier.size(20.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(8.dp)) }; Txt(label, T.h3, m = Modifier.weight(1f), max = if (tight) 2 else 1)
        if (!tight) tips(); if (extra != null) extra()
        Box(if (exact != null) Modifier.tap(CircleShape, give = .9f, onClick = exact).semantics { spoken = "Type $label" } else Modifier) { val l = v?.let(level) ?: 0; val t = tone(l); val bg by animateColorAsState(if (l > 0) t.soft else pal.sunk, label = ""); val fg by animateColorAsState(if (l > 0) t.text else if (v == null) pal.dim else pal.ink, label = "")
            Row(Modifier.clip(CircleShape).background(bg).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { if (l > 0) markIcon(levelMark(l))?.let { Icon(it, LEVEL_NAMES[l], Modifier.pop(l).size(17.dp), tint = fg); Spacer(Modifier.width(5.dp)) }; Txt(v?.let(fmt) ?: "–", T.h2, fg, max = 1) } } }
        if (tight && value == null && live == null && hints.isNotEmpty()) Row(Modifier.padding(bottom = 6.dp)) { tips() }
        Slide(value, from, top, step, c, icon = icon, ghost = ghost, goal = goal, label = label, say = fmt, onLive = { live = it }, fine = fine) { onDone(it) } }
}

/** One night on one track: drag the moon and the sun. Runs from 20:00 to 12:00. */
@Composable
fun NightSlide(bed: Int?, wake: Int?, gBed: Int, gWake: Int, c: Color, onSet: (Int?, Int?) -> Unit) {
    if (LocalPlain.current) return
    val h = LocalHapticFeedback.current; val a0 = 1200.0; val span = 960.0
    fun nb(x: Int) = if (x < 720) x + 1440 else x
    var lb by remember { mutableStateOf<Int?>(null) }; var lw by remember { mutableStateOf<Int?>(null) }; val cb by rememberUpdatedState(onSet); val b0 by rememberUpdatedState(nb(bed ?: gBed)); val w0 by rememberUpdatedState((wake ?: gWake) + 1440)
    fun fr(x: Int) = ((x - a0) / span).coerceIn(0.0, 1.0).toFloat()
    val fb by animateFloatAsState(fr(lb ?: b0), if (lb != null) FOLLOW else SETTLE, label = ""); val fw by animateFloatAsState(fr(lw ?: w0), if (lw != null) FOLLOW else SETTLE, label = "")
    val sb by animateFloatAsState(if (lb != null) 1.14f else 1f, spring(.45f, 600f), label = ""); val sw by animateFloatAsState(if (lw != null) 1.14f else 1f, spring(.45f, 600f), label = ""); val set = bed != null || wake != null
    Column { BoxWithConstraints(Modifier.fillMaxWidth().height(60.dp).semantics { spoken = "Night slider. Drag the moon for bedtime and the sun for waking up" }) { val run = maxWidth - 48.dp
        Box(Modifier.fillMaxSize().pointerInput(Unit) { val p = 24.dp.toPx(); var moon = true; var off = 0f; fun at(x: Float) = (round((a0 + ((x - p) / (size.width - 2 * p)).coerceIn(0f, 1f) * span) / 5) * 5).toInt()
            detectHorizontalDragGestures({ o -> val xb = p + fr(b0) * (size.width - 2 * p); val xw = p + fr(w0) * (size.width - 2 * p); moon = abs(o.x - xb) <= abs(o.x - xw); off = (if (moon) xb else xw) - o.x }, { if (moon) lb?.let { cb(Math.floorMod(it, 1440), null) } else lw?.let { cb(null, Math.floorMod(it, 1440)) }; lb = null; lw = null }, { lb = null; lw = null }) { ch, _ -> ch.consume(); val v = at(ch.position.x + off)
                if (moon) { val n = min(v, w0 - 30); if (n != lb) { if (n % 15 == 0) h.performHapticFeedback(HapticFeedbackType.TextHandleMove); lb = n } } else { val n = max(v, b0 + 30); if (n != lw) { if (n % 15 == 0) h.performHapticFeedback(HapticFeedbackType.TextHandleMove); lw = n } } } }) {
            Box(Modifier.fillMaxWidth().height(48.dp).align(Alignment.Center).clip(CircleShape).background(pal.sunk)) { Box(Modifier.fillMaxHeight().offset(x = run * fb).width(48.dp + run * (fw - fb).coerceAtLeast(0f)).clip(CircleShape).background(Brush.horizontalGradient(listOf(c, Color(0xFFD46E00))).let { it }, alpha = if (set || lb != null || lw != null) 1f else .3f)) }
            listOf(Triple(fb, sb, true), Triple(fw, sw, false)).forEach { (f, s, moon) -> Box(Modifier.align(Alignment.CenterStart).offset(x = run * f + 2.dp).size(44.dp).graphicsLayer { scaleX = s; scaleY = s }.shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(if (moon) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny, null, Modifier.size(25.dp), tint = if (moon) c else Color(0xFFD46E00)) } }
        } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.SpaceBetween) { listOf("20", "22", "00", "02", "04", "06", "08", "10", "12").forEach { Txt(it, T.tiny, pal.dim) } }
        if (lb != null || lw != null) Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.Center) { Txt("${Fmt.clock((lb ?: b0) / 60.0)} to ${Fmt.clock((lw ?: w0) / 60.0)}, ${Fmt.dur(((lw ?: w0) - (lb ?: b0)) / 60.0)}", T.h2) } }
}

/** Sparks that fly off something you just finished. Fires when n grows. */
@Composable
fun Modifier.burst(n: Int, c: Color): Modifier { if (LocalCalm.current) return this; val a = remember { Animatable(1f) }; var was by remember { mutableIntStateOf(n) }
    LaunchedEffect(n) { if (n > was) { a.snapTo(0f); a.animateTo(1f, tween(620, easing = CubicBezierEasing(.12f, .8f, .3f, 1f))) }; was = n }
    return drawWithContent { drawContent(); val k = a.value; if (k < 1f) { val o = center; val base = max(size.minDimension * .5f, 20.dp.toPx())
        for (i in 0 until 14) { val t = i * 2 * PI / 14 + .3; val far = base + (26 + 18 * (i % 3)).dp.toPx() * k; val col = if (i % 3 == 0) Color(0xFFF2B90C) else if (i % 3 == 1) c else Color(0xFF2FA84F); val z = 3.dp.toPx() * (3 - (3 * k).toInt()).coerceAtLeast(1); drawRect(col.copy(alpha = 1 - k * k), Offset(o.x + (cos(t) * far).toFloat() - z / 2, o.y + (sin(t) * far).toFloat() - z / 2), Size(z, z)) }
        drawCircle(c.copy(alpha = .5f * (1 - k)), base + 30.dp.toPx() * k, o, style = Stroke((5 * (1 - k)).dp.toPx())) } } }

/** What to celebrate. big fills the screen, small drops in from the top. */
class Cheer(val title: String, val text: String, val icon: ImageVector, val c: Color, val big: Boolean = false, val streak: Int = 0, /** Show the last seven days under it. */ val week: Boolean = false, /** Every field of the day is filled in. */ val whole: Boolean = false, val id: Long = System.nanoTime())

@Composable fun Celebrate(ctx: Ctx, q0: Cheer?, done: () -> Unit) { if (LocalEdition.current == Edition.PICO) { LaunchedEffect(q0?.id) { done() }; return }; val q = if (q0 != null && q0.big && LocalPlain.current) Cheer(q0.title, q0.text, q0.icon, q0.c, id = q0.id) else q0; var last by remember { mutableStateOf<Cheer?>(null) }; if (q != null) last = q; val h = LocalHapticFeedback.current; val calm = LocalCalm.current
    LaunchedEffect(q?.id) { if (q != null) { h.performHapticFeedback(HapticFeedbackType.LongPress); if (q.big && !calm) { kotlinx.coroutines.delay(420); h.performHapticFeedback(HapticFeedbackType.LongPress) }; kotlinx.coroutines.delay(if (q.big) 2900 else 2300); done() } }
    val l = last ?: return
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(q != null && !q.big, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 6.dp), enter = slideInVertically(spring(.55f, 380f)) { -it * 2 } + fadeIn(), exit = slideOutVertically(tween(240)) { -it * 2 } + fadeOut()) {
            Row(Modifier.padding(horizontal = 20.dp).shadow(14.dp, CircleShape).clip(CircleShape).background(l.c).clickable(onClick = done).padding(start = 8.dp, end = 24.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { var n by remember(l.id) { mutableIntStateOf(0) }; LaunchedEffect(l.id) { kotlinx.coroutines.delay(180); n = 1 }
                Box(Modifier.burst(n, Color.White).pop(l.id).size(44.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(l.icon, null, Modifier.size(27.dp), tint = l.c) }; Column(Modifier.padding(start = 12.dp)) { Txt(l.title, T.h2, Color.White, max = 1); if (l.text.isNotEmpty()) Txt(l.text, T.small, Color.White, max = 1) } } }
        AnimatedVisibility(q != null && q.big, enter = fadeIn(tween(160)), exit = fadeOut(tween(260))) { val g by grow(l.id, 900); val spin by loop(14000, 0f, 360f)
            Column(Modifier.fillMaxSize().background(l.c).clickable(onClick = done).drawBehind { val o = Offset(size.width / 2, size.height * .42f); rotate(spin, o) { for (i in 0 until 12) { val p = Path(); val r = size.height * g; val t0 = i * PI / 6; p.moveTo(o.x, o.y); p.lineTo(o.x + (cos(t0) * r).toFloat(), o.y + (sin(t0) * r).toFloat()); p.lineTo(o.x + (cos(t0 + .26) * r).toFloat(), o.y + (sin(t0 + .26) * r).toFloat()); p.close(); drawPath(p, Color.White.copy(alpha = .09f)) } } }.padding(28.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Ring(1.0, Color.White, 190.dp, Color.White.copy(alpha = .25f), 14.dp) { Box(Modifier.pop(l.id).size(120.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(l.icon, null, Modifier.size(76.dp), tint = l.c) } }
                Spacer(Modifier.height(20.dp)); Txt(l.title, T.huge, Color.White, Modifier.rise(), align = TextAlign.Center); Txt(l.text, T.h3, Color.White, Modifier.padding(top = 6.dp), align = TextAlign.Center)
                if (l.week) Box(Modifier.padding(top = 24.dp).widthIn(max = 380.dp)) { CompositionLocalProvider(LocalContentColor provides Color.White) { WeekDots(ctx, Color.White, Color.White.copy(alpha = .25f), l.c) } }
                if (l.streak > 1) Row(Modifier.padding(top = 24.dp).rise().clip(CircleShape).background(Color.White.copy(alpha = .18f)).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(28.dp), tint = Color.White); Count(l.streak.toDouble(), T.h1, Color.White, Modifier.padding(start = 8.dp)); Txt(" days in a row", T.h3, Color.White) } } }
    } }

/** Closed drawer for detail most people don't need every day. It remembers whether you left it open. */
@Composable fun Fold(ctx: Ctx, key: String, title: String, sub: String, content: @Composable ColumnScope.() -> Unit) { if (LocalEdition.current == Edition.ACE) { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Head(openTitle(key, title), sub, icon = Icons.Rounded.Tune); content() }; return }; val open = ctx.store.pref("fold.$key") == "1"; val turn by animateFloatAsState(if (open) 180f else 0f, spring(.6f, 400f), label = "")
    Column(Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().tap(R28, give = .97f) { ctx.store.setPref("fold.$key", if (open) "" else "1") }.background(pal.card).semantics { role = Role.Button; spokenState = if (open) "Open" else "Closed" }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.Tune, size = 42.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(title, T.h2); Txt(sub, T.small, pal.dim) }; Icon(Icons.Rounded.ExpandMore, null, Modifier.size(30.dp).rotate(turn), tint = pal.go) }
        AnimatedVisibility(open, enter = expandVertically(spring(.85f, 320f)) + fadeIn(), exit = shrinkVertically(tween(220)) + fadeOut()) { Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp), content = content) } } }

/** The day's (or a category's) conclusions, one per line. */
@Composable fun BriefCard(l: List<Brief>, onClick: ((Brief) -> Unit)? = null, title: String? = null) { if (l.isEmpty()) return; Panel(pad = 14.dp) { if (title != null) Txt(title, T.h3, pal.dim, Modifier.padding(start = 4.dp, bottom = 4.dp))
    l.forEach { b -> val t = tone(if (b.mood > 0) 5 else if (b.mood < 0) 2 else 6); Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.tap(R20, give = .97f) { onClick(b) } else Modifier).padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.pop(b.text).size(38.dp).clip(CircleShape).background(t.soft), Alignment.Center) { Icon(b.cat?.takeIf { it.label == b.key }?.icon ?: iconFor(b.key) ?: Icons.Rounded.AutoAwesome, null, Modifier.size(22.dp), tint = t.text) }; Txt(b.text, T.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), m = Modifier.weight(1f).padding(start = 12.dp)) } } } }

/** Seven round tiles. Used in the first setup and in Settings. */
/** In Lite and Pico: a plain list with boxes. */
@Composable private fun CatList(on: (Cat) -> Boolean, flip: (Cat) -> Unit) = Column { Cat.entries.forEach { c -> val s = on(c); Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).tap(R16, give = 1f) { flip(c) }.semantics { role = Role.Checkbox; selected = s }.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (s) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, null, Modifier.size(28.dp), tint = if (s) pal.go else pal.dim); Txt(c.label, T.h2, if (s) pal.ink else pal.dim, Modifier.padding(start = 16.dp)) } } }
@Composable fun CatPicker(on: (Cat) -> Boolean, flip: (Cat) -> Unit) = if (LocalPlain.current) CatList(on, flip) else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { val h = LocalHapticFeedback.current; val wide = LocalPlain.current || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f; Cat.entries.chunked(if (wide) 1 else 2).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { r.forEach { c -> val s = on(c); val bg by animateColorAsState(if (s) c.c else pal.sunk, label = ""); val fg by animateColorAsState(if (s) Color.White else pal.dim, label = ""); var n by remember { mutableIntStateOf(0) }
    Row(Modifier.weight(1f).burst(n, c.c).height(66.dp).tap(CircleShape, give = .92f) { h.performHapticFeedback(HapticFeedbackType.LongPress); if (!s) n++; flip(c) }.background(bg).semantics { role = Role.Switch; selected = s }.padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).clip(CircleShape).background(if (s) Color.White else pal.card), Alignment.Center) { Icon(if (s) c.icon else Icons.Rounded.Add, null, Modifier.pop(s).size(27.dp), tint = if (s) c.c else pal.dim) }; Txt(c.short, if (say(c.short).length > 12) T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) else T.h3, fg, Modifier.padding(start = 12.dp), 1) } }; if (r.size == 1 && !wide) Spacer(Modifier.weight(1f)) } } }

/** Small pill for things that are planned but not here yet. */
@Composable fun Soon() = Box(Modifier.clip(CircleShape).background(tone(6).soft).padding(horizontal = 12.dp, vertical = 6.dp)) { Txt("Coming soon", T.small, tone(6).text) }

// ---------- what does this mean? ----------
private val INFO = listOf(
    "life score" to "One number from 0 to 100 for the whole day. It blends the average of your categories (80%) with your lowest one (20%), so no part of life gets forgotten. The target is 80. Shares and weights can be changed under Goals.",
    "life in short|in short" to "Short conclusions from your own numbers. They only say what the data shows, and they change as you log.",
    "biggest win|what if" to "The app recalculates today's Life Score as if you had already done each thing, and shows the ones that add the most points.",
    "sleep debt" to "Hours you slept less than your goal, added up over the last nights. It grows quietly, because most people get used to feeling tired.",
    "behind the ups" to "How much of the change in your Life Score comes from each category. Together they make up all of it.", "law" to "Two things that move together in your own data, with the usual weekday pattern removed. It is shown only when chance alone would hardly ever produce it. Green goes with better days, red with worse ones. A law never proves that one causes the other. An experiment can test it.",
    "sweet spot" to "Too little and too much can both be bad. This groups your days into ranges and shows which one goes with your best average.",
    "forecast|tomorrow|ahead|next seven|accurate" to "Four simple models compete on your last 60 days, and the most accurate one makes the forecast. The range covers about 8 in 10 outcomes.",
    "goal dates" to "Your last 60 days, with recent ones counting more, played forward. The band on the line holds 8 in 10 outcomes, so a wide band means it's hard to say. Without a clear direction there is no date.",
    "challenge" to "One tiny thing to try today. Tap it when it's done, or draw another one.",
    "streak" to "Days in a row that a goal was met. Sick days and holidays only pause it, and one missed day doesn't undo a habit: research found it makes no real difference.",
    "trend|momentum|improved" to "This week against last week, and this month against the month before. Green moves the right way, red the wrong way. Changes under 5% count as the same.",
    "average" to "Averages skip days without a value. Blank never counts as zero, so a forgotten day can't pull you down.",
    "weekday" to "The average for each day of the week. It often shows a pattern you can plan around.",
    "correlation grid|next-day grid" to "Every pair of stats at once. The number r goes from -1 to +1: far from zero means a stronger link, close to zero means none.",
    "risk" to "The chance that a score drops under 40 tomorrow, based on the forecast and how often it misses.",
    "adjusts by itself|adjust themselves" to "Every two weeks the goal moves a little towards what you reach on every second day, up or down. Food, weight and sleep never do that.",
    "goal ladder|ladder" to "When you meet a goal on most days for a month, it's ready to go up by about 10%.",
    "time goes|time map" to "Sleep, study, exercise and screen time as parts of 24 hours. The rest is everything you don't log.",
    "moves your score|breakdown" to "Green is what each category adds to the Life Score, red is what it leaves on the table.",
    "mood stability|steadier" to "How much your mood jumps from one day to the next. Steady isn't the same as high.",
    "habit" to "Each habit has its own streak. The bar fills at 66 days, the middle value one study found for a habit to become automatic.",
    "^subscriptions" to "Everything that comes back by itself. The app writes payments down on their day, warns you before a free trial ends and keeps the money aside.", "budget" to "Your limit for each category this month. The line on the bar shows how much of the month is gone.",
    "net worth" to "Your starting balances plus income, minus spending. Money in pots is still yours, so it counts.",
    "safe to spend" to "What's free until the month ends, divided by the days left. Bills on their way and the money you plan to save are already taken out.",
    "top 10|record" to "Your best days, weeks and months for any stat.", "alert|rule" to "28 checks run after every change. Red needs you today, orange is worth a look, blue is good news.",
    "recipe" to "What your best days have in common, next to your usual days.",
    "sleep and body|^sleep$" to "Counted for the day you wake up on. 100 points inside your range; less when it's short, long, late or irregular.", "bedtime|wake" to "On time gives 100 points. An hour late gives 70, and three hours late gives 0.",
    "training|workout" to "A workout, or one rest day a week that you have earned, gives 100 points.", "steps" to "Your steps against your goal, up to 100 points. The benefit in studies levels off at about 8,000 to 10,000 a day.", "exercise" to "Workout and run time together, against your daily goal.", "run distance" to "Kilometres so far this month against the pace you need.", "weight" to "Within half a kilo of your goal gives 100 points. Look at the trend, not at one morning.",
    "calorie|carbs|fats|protein" to "Scored by how close you are to your target. Too little costs points just like too much.", "water" to "Against your daily goal, up to 100 points. Tap the glass each time you finish one.", "nutrition" to "Food scores by how close you are to your targets, and water by how much of the goal you drank.",
    "focus" to "Your own estimate of how much of the study time was really focused.", "study" to "School and outside study together, against your goal for that day.", "productivity" to "Study time, focus and how useful the day felt.", "sociab" to "From 1, no real contact, to 10, lots of warm time with people. Your goal decides how many points it gives.", "partner" to "Yes or no. It only counts on days you answer.", "mood" to "How the day felt overall, from 1 to 10. Go with your first instinct.",
    "counter" to "How many times you gave in today. Zero is a clean day.", "screen|phone|pc time" to "Leisure time only, without study. Under your limit gives 100 points.", "impulse" to "Unplanned purchases as a share of your spending. The usual aim is 10% or less.", "finance|money|spent" to "Budget pace, savings rate, impulse share and no-spend days make the Finance score.", "chart" to "Tap or slide over a chart to read its values. The dark line is the goal or the average.", "health|fitness" to "Sleep, training, steps and weight against your goals. Sleep counts the most.", "goal" to "The share of days on which each goal was met. Blank days don't count against you.",
).map { Regex(it.first, RegexOption.IGNORE_CASE) to it.second }
fun infoFor(s: String) = INFO.firstOrNull { it.first.containsMatchIn(s) }?.second
/** Round "i" that explains the thing next to it. */
@Composable fun InfoDot(title: String, white: Boolean = false) { val x = remember(title) { infoFor(title) } ?: return; var o by remember { mutableStateOf(false) }
    Box(Modifier.size(40.dp).tap(CircleShape, give = .85f) { o = true }.semantics { spoken = "What is $title?"; role = Role.Button }, Alignment.Center) { Icon(Icons.Outlined.Info, null, Modifier.size(20.dp), tint = if (white) Color.White.copy(alpha = .85f) else pal.dim) }
    if (o) Sheet(title, { o = false }) { Txt(x, T.body); BigButton("Got it", icon = Icons.Rounded.Check) { o = false } } }

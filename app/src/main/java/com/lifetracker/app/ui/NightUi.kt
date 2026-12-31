package com.lifetracker.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.*

/*
 * The look and the main moments of 3.0: the stars of tonight behind every page, the window with your ship, the burn at the end of a day.
 * One thing leads on every screen, and only what means something moves.
 */

private fun tint(h: Float): Color = if (h < .5f) lerp(Color(0xFFCFE0FF), Color.White, h * 2) else lerp(Color.White, Color(0xFFFFC48A), ((h - .5f) / 1.3f).coerceIn(0f, 1f))
private fun zone(ms: Long) = java.util.TimeZone.getDefault().getOffset(ms) / 3_600_000.0
/** Tonight's sky behind a page, where the theme is the night. [strength]: strong where there is a window, faint behind words. */
@Composable fun Modifier.nightSky(strength: Float = .55f): Modifier { if (LocalFx.current != Fx.STARS || !pal.dark) return this; val now by produceState(System.currentTimeMillis()) { while (true) { delay(300_000); value = System.currentTimeMillis() } }
    return drawWithCache { val w = size.width; val h = size.height; val u = density; val l = if (w < 1 || h < 1) emptyList() else skyAt(now, zone(now), (h / w).toDouble().coerceIn(.2, 3.2)); onDrawBehind { l.forEach { s -> val c = tint(s.hue); val o = Offset(s.x * w, s.y * h); if (s.r > 1.15f) drawCircle(c.copy(alpha = s.a * .16f * strength), s.r * 2.6f * u, o); drawCircle(c.copy(alpha = s.a * strength), s.r * .82f * u, o) } } } }

// ---------- the ship ----------
/** What your ship looks like today. */
@Composable fun shipLook(ctx: Ctx, hull: Int? = null): ShipLook { val h = remember(ctx.snap) { Hours(ctx.snap) }; val g = remember(ctx.snap) { ctx.snap.campaign() }; val landed = remember(ctx.snap) { ctx.snap.conquests.count { ctx.snap.flight(it).let { f -> f.fate == Fate.LANDED } } }
    return remember(h, g, hull, landed) { ShipLook(hull ?: h.at, max(g?.parts ?: 0, min(10, 1 + landed * 2 + h.at / 4)), landed) }.also { Flying.look = it } }
/** The ship for a card, once per size. */ class CardShip(private val look: ShipLook) { private val had = HashMap<String, ImageBitmap>(); fun of(w: Int, h: Int, turn: Float, lean: Float): ImageBitmap = had.getOrPut("$w.$h.$turn.$lean") { Bitmap.createBitmap(ShipView().draw(w, h, look, turn, .14f, lean, .98f), w, h, Bitmap.Config.ARGB_8888).asImageBitmap() } }
/** A picture from one number for each pixel. */ fun pixelPicture(a: IntArray, w: Int, h: Int): ImageBitmap = Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
private class Shot(val turn: Float, val tip: Float, val fire: Float, val s: Float)
/** One number for each big pixel. A drawing that is no longer wanted still runs to its end, and must not share its memory with the next one. */
private fun snap(v: ShipView, l: ShipLook, w: Int, h: Int, x: Shot, lean: Float, zoom: Float): ImageBitmap = synchronized(v) { Bitmap.createBitmap(v.pixels(w, h, l, x.turn, x.tip, lean, zoom, x.fire, x.s), w, h, Bitmap.Config.ARGB_8888).asImageBitmap() }
/** The ship in three dimensions, in big sharp pixels. */
@Composable fun ShipStage(look: ShipLook, m: Modifier, turn: () -> Float, tip: () -> Float = { .16f }, lean: Float = 0f, zoom: Float = 1f, fire: () -> Float = { 0f }, clock: () -> Float = { 0f }) { val view = remember { ShipView() }; var img by remember { mutableStateOf<ImageBitmap?>(null) }; var box by remember { mutableStateOf(IntSize.Zero) }; val g = max(1, ShipView.grain(box.height)); val a by rememberUpdatedState(turn); val b by rememberUpdatedState(tip); val f by rememberUpdatedState(fire); val c by rememberUpdatedState(clock)
    LaunchedEffect(look, box, lean, zoom) { if (box.width < 8 || box.height < 8) return@LaunchedEffect; val w = (box.width + g - 1) / g; val h = (box.height + g - 1) / g
        snapshotFlow { val x = f(); Shot(a(), b(), x, if (x > .01f) c() else 0f) }.distinctUntilChanged { p, q -> p.turn == q.turn && p.tip == q.tip && p.fire == q.fire && p.s == q.s }.conflate().collect { x -> img = withContext(Dispatchers.Default) { snap(view, look, w, h, x, lean, zoom) } } }
    Canvas(m.onSizeChanged { box = it }) { img?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }
/** A ship you can turn with a finger. It sways a little when the page opens and then rests. */
@Composable fun TurnShip(look: ShipLook, m: Modifier, lean: Float = 0f, zoom: Float = 1f, fire: () -> Float = { 0f }, clock: () -> Float = { 0f }) { val calm = LocalCalm.current; val turn = remember { Animatable(if (calm) -1.05f else -1.75f) }; val scope = rememberCoroutineScope(); LaunchedEffect(Unit) { if (!calm) turn.animateTo(-1.05f, tween(2600, easing = FastOutSlowInEasing)) }; val say = tr("Your ship. Turn it with a finger")
    ShipStage(look, m.semantics { contentDescription = say }.pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { scope.launch { turn.animateDecay(0f, exponentialDecay()) } }) { x, d -> x.consume(); scope.launch { turn.snapTo(turn.value + d / 160f) } } }, { turn.value }, lean = lean, zoom = zoom, fire = fire, clock = clock) }

/** The Moon as it stands tonight: the part in shadow is only just there. */
fun DrawScope.moonTonight(o: Offset, r: Float, l: Luna, strength: Float = 1f) = globe(World.MOON, o, r, l.lit.toFloat(), l.growing)

/** The way as one thin line: what is behind you, the days on which something was finished, and where you are. */
@Composable fun CourseLine(g: Campaign, m: Modifier = Modifier) { val k by grow(g.c.id to g.wins, 1300); val ink = pal.ink; val line = pal.line; val hot = pal.go; val marks = remember(g) { g.tree.filter { it.stand == Stand.DONE && it.end != null && !it.skipped }.map { x -> g.history.getOrElse(x.end!! - g.c.start) { 0.0 }.toFloat() } }; val say = tr("${Fmt.pct(g.ground)} ${g.c.goal.way}")
    Canvas(m.fillMaxWidth().height(22.dp).semantics { contentDescription = say }) { val y = size.height / 2; val x = size.width * (g.ground.toFloat() * k); val u = density; drawLine(line, Offset(0f, y), Offset(size.width, y), 1.5f * u); for (i in 0..20) drawLine(line, Offset(size.width * i / 20f, y - (if (i % 5 == 0) 5 else 2.5f.toInt()) * u), Offset(size.width * i / 20f, y), u); drawLine(ink, Offset(0f, y), Offset(x, y), 2.4f * u, StrokeCap.Round); marks.forEach { if (it <= g.ground * k + .001) drawCircle(ink, 3.2f * u, Offset(size.width * it, y)) }; drawPath(Path().apply { moveTo(x + 6 * u, y); lineTo(x - 5 * u, y - 5.5f * u); lineTo(x - 5 * u, y + 5.5f * u); close() }, hot) } }

// ---------- the window ----------
/** The top of Home: where your ship is right now. */
@Composable fun FlightWindow(ctx: Ctx, g: Campaign?) { val look = shipLook(ctx); val luna = remember(ctx.today) { lunaAt(System.currentTimeMillis()) }; val hours = remember(ctx.snap) { Hours(ctx.snap) }; val dark = pal.dark; val part = (g?.ground ?: 0.0).toFloat(); val k by grow(g?.c?.id to g?.wins, 1500); val high = if (LocalConfiguration.current.screenHeightDp < 640) 330.dp else 400.dp; val far = g?.c?.goal ?: Goal.ORBIT
    Box(Modifier.fillMaxWidth().height(high)) {
        Canvas(Modifier.matchParentSize()) { clipRect { val w = size.width; val h = size.height; when { g == null || far == Goal.ORBIT -> { val r = w * .60f; earth(Offset(w * .60f, h + r * (.52f - .12f * part)), r, 0f); if (g != null) station(Offset(w * .80f, h * .24f), 26.dp.toPx() + 34.dp.toPx() * part * k, 0f) else if (dark) moonTonight(Offset(w * .83f, h * .25f), 17.dp.toPx(), luna) }; far == Goal.MARS -> mars(Offset(w * .80f, h * .28f), 14.dp.toPx() + 92.dp.toPx() * part * k); else -> moonTonight(Offset(w * (.80f - .06f * part), h * (.28f + .06f * part)), 22.dp.toPx() + 104.dp.toPx() * part * k, luna) } } }
        TurnShip(look, Modifier.align(Alignment.TopStart).padding(start = 0.dp, top = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) 72.dp else 54.dp).fillMaxWidth(.62f).fillMaxHeight(.80f), lean = .42f, zoom = .96f)
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f).then(if (g != null) Modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { ctx.nav.go(Page.Moon) } else Modifier)) { if (g != null) { Txt(g.c.name, T.h2, max = 1); Txt("${g.c.plan.label}, day ${g.day} of ${g.c.days}", T.small, pal.dim, if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) Modifier.fillMaxWidth(.66f) else Modifier, max = 2) } else { Txt("Free orbit", T.h2, max = 1); Txt(if (hours.laps == 0) "Your first lap starts with your first day" else "${hours.laps} laps around the Earth", T.small, pal.dim, max = 1) } }; CornerFace(ctx, 50.dp) }
        Column(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 12.dp).widthIn(max = 230.dp), horizontalAlignment = Alignment.End) {
            if (g != null) { val left = g.c.goal.km * (1 - g.ground); if (g.arrived) Txt("You can land", T.h1, align = TextAlign.End) else { val big = left >= 1e6; Count(if (big) left / 1e6 else left, T.huge, fmt = { if (big) Fmt.n1(it) else Fmt.n0(it) }); Txt(if (far == Goal.MOON) "km to the Moon" else if (far == Goal.MARS) "million km to Mars" else "km to the station", T.small, pal.dim, max = 1) }
                Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(16.dp)) { @Composable fun fact(a: String, b: String) = Column(horizontalAlignment = Alignment.End) { Txt(a, T.h2, max = 1, raw = true); Txt(b, T.tiny, pal.dim, max = 1) }
                    if (g.aloft > 0) fact("${g.aloft}", if (g.aloft == 1) "day in the air" else "days in the air"); if (g.store > 0) fact("${g.store}", if (g.store == 1) "day in reserve" else "days in reserve") } }
            else { Count(hours.total.toDouble(), T.huge); Txt("flight hours", T.small, pal.dim) } } } }

/** The numbers this flight lives on: what they are today and what they should be. */
@Composable fun ClusterRow(ctx: Ctx, g: Campaign) { if (g.fronts.isEmpty()) return; val i = g.today - g.c.start; val l = g.fronts.take(4)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(1.dp)) { l.forEachIndexed { n, f -> val v = f.days.getOrElse(i) { NA }; val mood = f.stat == S.MOOD; val ok = if (mood) v.ok else g.hit(f, i) == true; val sign = if (!v.ok) pal.line else if (ok) tone(5).fill else tone(3).fill
        Column(Modifier.weight(1f).fillMaxHeight().tap(if (l.size == 1) R16 else R16, give = .96f) { ctx.nav.go(Page.Log(ctx.today, f.cat.name)) }.background(pal.card).drawBehind { drawRect(sign, Offset(0f, size.height - 3.dp.toPx()), Size(size.width, 3.dp.toPx())) }.semantics(true) {}.padding(12.dp, 12.dp)) { Txt(f.label, T.tiny, pal.dim, max = 1); Fit(if (!v.ok) "–" else if (f.share) (if (v >= .999) "Done" else "Not yet") else f.say(v), T.h2, if (v.ok) pal.ink else pal.dim); Txt(if (mood) (if (v.ok) "usual ${f.say(f.base)}" else "just write it down") else if (f.share) (if (v.ok && v >= .999) "today" else "tick it") else "${if (f.up) "from" else "up to"} ${f.say(g.line(f, i))}", T.tiny, pal.dim, max = 1) } } } }

// ---------- the burn ----------
/** Pressed and held for a second. The phone hums louder and louder, and letting go fires the engine. A plain tap works for those who can't hold. */
@Composable fun BurnButton(text: String, ready: String, color: Color, on: Color, m: Modifier = Modifier, done: () -> Unit) { var down by remember { mutableStateOf(false) }; val k = remember { Animatable(0f) }; val go by rememberUpdatedState(done); val h = LocalHapticFeedback.current; val full = k.value >= .999f; val idle = pal.sunk
    var up by remember { mutableStateOf(false) }
    LaunchedEffect(down) { if (down) { up = false; val hum = launch { while (true) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); delay((150 - 118 * k.value).toLong()) } }; val from = k.value; val t0 = System.nanoTime(); while (k.value < 1f) { val q = ((System.nanoTime() - t0) / 1e9f + kotlin.math.sqrt(from)).coerceAtMost(1f); k.snapTo(q * q); delay(12) }; hum.cancel(); h.performHapticFeedback(HapticFeedbackType.LongPress) } else if (up && k.value >= .999f) { h.performHapticFeedback(HapticFeedbackType.LongPress); go(); k.snapTo(0f) } else k.animateTo(0f, tween(220)) }
    val shake = if (down && !LocalCalm.current) k.value * 2.2f else 0f; val s by loop(90, 0f, 6.28f)
    Box(m.fillMaxWidth().height(66.dp).graphicsLayer { translationX = sin(s * 7) * shake * density; translationY = cos(s * 5) * shake * density * .6f }.clip(PILL).background(idle).drawBehind { drawRect(color, size = Size(size.width * k.value, size.height)) }.border(1.5.dp, color, PILL).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); down = true; up = waitForUpOrCancellation() != null; down = false } }.semantics(true) { role = Role.Button; onClick { go(); true } }, Alignment.Center) { Txt(if (full) ready else text, T.h2, if (k.value > .5f) on else pal.ink, max = 1) } }

/** The evening that is being shown. */ object Dusk { var now by mutableStateOf<Evening?>(null) }
/** The end of a day: the engine, the distance, and what comes next. Eight seconds at most, and a tap skips ahead. */
@Composable fun BurnShow(ctx: Ctx, x: Evening, goal: Goal, close: () -> Unit) { val calm = LocalCalm.current; val fires = x.kind == Kind.HELD || x.kind == Kind.BEYOND; val t = remember { Animatable(if (calm) 5f else 0f) }; val clock = space(); val scope = rememberCoroutineScope(); val h = LocalHapticFeedback.current; val look = shipLook(ctx)
    LaunchedEffect(Unit) { if (!calm) { if (fires) { Sound.of(Snd.ROAR); launch { repeat(14) { i -> h.performHapticFeedback(if (i % 4 == 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove); delay(70L + i * 9) } } }; t.animateTo(5f, tween(if (fires) 5000 else 3200, easing = LinearEasing)) } }
    val s = t.value; fun at(a: Float, len: Float = .5f) = ((s - a) / len).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
    val fire = if (!fires) 0f else (at(.1f, .35f) * (1 - at(3.2f, 1.2f))) * if (x.kind == Kind.BEYOND) 1f else .82f; val roll = x.from + (x.to - x.from) * at(.5f, 2.0f); val say = "${tr(x.title)} ${tr(x.line)}"
    Box(Modifier.fillMaxSize().background(Color(0xFF05070B)).pointerInput(Unit) { detectTapGestures { if (t.value < 4.6f) scope.launch { t.snapTo(5f) } else close() } }.semantics { contentDescription = say; liveRegion = LiveRegionMode.Polite }) {
        CompositionLocalProvider(LocalContentColor provides Color(0xFFF2F4F7)) {
            val luna = remember { lunaAt(System.currentTimeMillis()) }; Canvas(Modifier.matchParentSize()) { stars(clock.value * .6f, 150, fire * .55f, true)
                /* where you are going, a little larger every evening */ val near = (roll / goal.km).toFloat().coerceIn(0f, 1f); val w = size.width; when (goal) { Goal.MOON -> moonTonight(Offset(w * (.86f - .10f * near), size.height * .13f), w * (.05f + .21f * near), luna); Goal.MARS -> mars(Offset(w * .84f, size.height * .13f), w * (.03f + .20f * near)); Goal.ORBIT -> station(Offset(w * .84f, size.height * .11f), w * (.10f + .14f * near), 0f) } }
            val jolt = if (calm) 0f else fire * 5f; ShipStage(look, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 24.dp).fillMaxWidth(.74f).fillMaxHeight(if (LocalConfiguration.current.screenHeightDp * (1f / androidx.compose.ui.platform.LocalDensity.current.fontScale) < 820) .30f else .40f).graphicsLayer { translationX = sin(clock.value * 71) * jolt; translationY = cos(clock.value * 53) * jolt - at(.3f, 3f) * 26.dp.toPx() * (if (fires) 1 else 0) }, { -1.05f }, { .10f }, .10f, .82f, { fire }, { clock.value })
            Column(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(24.dp).fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Box(Modifier.alpha(at(.7f))) { Txt(x.title, T.h1) }
                if (fires && x.to > x.from) Row(Modifier.alpha(at(.5f)), verticalAlignment = Alignment.Bottom) { val big = goal.km * .5 > 1e6; Txt(tr(if (big) Fmt.n1(roll / 1e6) else if (goal == Goal.ORBIT) Fmt.n1(roll) else Fmt.n0(roll)), T.giant, max = 1, raw = true); Txt(if (big) "million km from home" else "km from home", T.small, Color(0xFF9AA4B5), Modifier.padding(start = 12.dp, bottom = 12.dp)) }
                Box(Modifier.alpha(at(1.7f)).padding(top = 2.dp)) { Txt(x.line, T.h3, Color(0xFFD5DAE2)) }
                Row(Modifier.alpha(at(2.4f)).padding(top = 16.dp), Arrangement.spacedBy(24.dp)) { @Composable fun fact(a: String, b: String, c: Color = Color(0xFFF2F4F7)) = Column { Txt(a, T.h1, c, max = 1, raw = true); Txt(b, T.tiny, Color(0xFF9AA4B5), max = 1) }
                    fact("+${x.hours}", "flight hours"); if (x.aloft > 0) fact("${x.aloft}", if (x.aloft == 1) "day in the air" else "days in the air"); if (x.store > 0) fact("${x.store}", if (x.store == 1) "day in reserve" else "days in reserve", Color(0xFF4CC38A)) }
                x.hull?.let { q -> Row(Modifier.alpha(at(2.9f)).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(Color(q.b), androidx.compose.foundation.shape.CircleShape)); Txt("Your ship has a new hull: ${q.label.lowercase()}", T.h3, m = Modifier.padding(start = 12.dp)) } }
                if (ctx.home("tsar")) { val w = remember(x) { tsarAtDusk(x, ctx.today) }; Row(Modifier.alpha(at(3.0f)).padding(top = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.Bottom) { Txt(w.text, T.body, Color(0xFFD5DAE2), Modifier.weight(1f).padding(bottom = 12.dp, end = 8.dp)); Box(Modifier.offset(y = 16.dp)) { PetArt("suit:${w.pose}", 2.dp, dark = true, pet = TSAR) } } }
                Column(Modifier.alpha(at(3.3f)).padding(top = 16.dp).fillMaxWidth().drawBehind { drawLine(Color(0xFF262E3A), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = 16.dp), Arrangement.spacedBy(4.dp)) { Txt("For tomorrow", T.tiny, Color(0xFF9AA4B5)); Txt(x.next, T.h2); if (x.soon.isNotEmpty()) Txt(x.soon, T.body, Color(0xFFFF8A65)) }
                Box(Modifier.alpha(at(3.9f)).padding(top = 16.dp)) { BigButton(if (rememberHour() >= 20) "Good night" else "Done", Color(0xFF1A2029), Color(0xFFF2F4F7), icon = null) { close() } } } } } }

// ---------- the career ----------
/** Your ship and how far it has come: the top of the profile. */
@Composable fun ShipHero(ctx: Ctx, tap: (() -> Unit)? = null, edit: () -> Unit, share: () -> Unit) { val sn = ctx.snap; val h = remember(sn) { Hours(sn) }; val look = remember(sn) { lookOf(sn) }; val ship = shipLook(ctx)
    Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).border(1.dp, pal.line, R28).nightSky(.9f)) { Box(Modifier.fillMaxWidth().height((330 * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.45f)).dp)) { TurnShip(ship, Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(.50f), lean = .06f, zoom = .90f)
            Column(Modifier.align(Alignment.TopEnd).fillMaxWidth(.54f).padding(top = 24.dp, end = 20.dp).then(if (tap != null) Modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = tap) else Modifier), Arrangement.spacedBy(2.dp)) { Txt(h.rank.label, T.small, pal.go); Fit(ctx.data.name.ifBlank { "Your name" }, T.huge, pal.ink); look.says.takeIf { it != h.rank.label && Rank.entries.none { r -> r.label == it } }?.let { Txt(it, T.small, pal.dim, max = 2) }
                Spacer(Modifier.height(16.dp)); Count(h.total.toDouble(), T.giant.copy(fontSize = T.giant.fontSize * .78f)); Txt("flight hours", T.small, pal.dim); Spacer(Modifier.height(16.dp)); Txt("${h.hull.label} hull", T.h3); h.next?.let { n -> Bar(h.part, pal.go, Modifier.padding(vertical = 8.dp), h = 5.dp); Txt("${n.label} in ${Fmt.n0(h.left.toDouble())} hours" + (h.eta?.let { if (it == 1) ", maybe tomorrow" else ", about $it days" } ?: ""), T.small, pal.dim) } } }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { look.stats.forEach { (k, v) -> fact(k)?.let { f -> Column(Modifier.weight(1f).fillMaxHeight().clip(R16).background(pal.sunk.copy(alpha = .8f)).padding(12.dp)) { Fit(f.say(v), T.h1, pal.ink); Txt(f.label, T.tiny, pal.dim, max = 2) } } } }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(8.dp)) { BigButton("Customize", pal.sunk, pal.ink, Modifier.weight(1f), icon = null, onClick = edit); BigButton("Share", pal.ink, pal.map, Modifier.weight(1f), icon = null, onClick = share) } } }
private val small = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()
/** A small picture of a ship in one hull, drawn once. */
@Composable fun HullPic(i: Int, m: Modifier, dim: Boolean = false) { val b by produceState(small[i], i) { if (value == null) value = withContext(Dispatchers.Default) { small.getOrPut(i) { snap(ShipView(), ShipLook(i, min(10, 1 + i / 2)), 70, 78, Shot(-1.05f, .16f, 0f, 0f), 0f, 1f) } } }; Canvas(m) { b?.let { val k = min(size.width / it.width, size.height / it.height); drawImage(it, dstOffset = IntOffset(((size.width - it.width * k) / 2).toInt(), ((size.height - it.height * k) / 2).toInt()), dstSize = IntSize((it.width * k).toInt(), (it.height * k).toInt()), alpha = if (dim) .30f else 1f, filterQuality = FilterQuality.None) } } }
/** All 24 hulls on one line: where you are and what comes. */
@Composable fun CareerLine(ctx: Ctx) { val h = remember(ctx.snap) { Hours(ctx.snap) }; val state = rememberLazyListState(max(0, h.at - 1)); Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).border(1.dp, pal.line, R28).padding(vertical = 16.dp)) { Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Your career", T.h2); Txt(h.rank.text, T.small, pal.dim) }; Pill("See all ships", true, icon = Icons.Rounded.PlayArrow) { ctx.nav.go(Page.Sub("Ships")) } }
        LazyRow(Modifier.padding(top = 12.dp), state, PaddingValues(horizontal = 12.dp)) { items(24) { i -> val t = Tier.entries[i]; val on = i <= h.at; Column(Modifier.width(92.dp).drawBehind { drawLine(if (i < h.at) Color(0xFFF2F4F7).copy(alpha = .7f) else Color(0xFF39424F), Offset(0f, 172.dp.toPx()), Offset(size.width, 172.dp.toPx()), 1.5.dp.toPx()); drawCircle(if (i == h.at) Color(0xFFFF6A3D) else if (on) Color(0xFFF2F4F7) else Color(0xFF39424F), (if (i == h.at) 6 else 4).dp.toPx(), Offset(size.width / 2, 172.dp.toPx())) }.semantics(true) {}, horizontalAlignment = Alignment.CenterHorizontally) { HullPic(i, Modifier.padding(top = 4.dp).size(66.dp, 152.dp), !on); Spacer(Modifier.height(28.dp)); Txt(t.label, T.small, if (on) pal.ink else pal.dim, max = 1); Txt(if (on) h.reached(i)?.let { Fmt.dm(it) } ?: "yours" else "${Fmt.n0(HULL_HOURS[i].toDouble())} h", T.tiny, pal.dim, max = 1); if (i % 4 == 0) Txt(Rank.entries[i / 4].label, T.tiny, pal.go, max = 1) } } }
        val d = remember(ctx.snap) { h.of(ctx.today) }; Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp), Arrangement.spacedBy(12.dp)) { listOf("Focus" to d.focus, (if (ctx.snap.campaign() != null) "Its numbers" else "One thing") to d.own, "The rest of the day" to d.log, "Beyond" to d.more.toDouble()).forEach { (n, v) -> Column(Modifier.weight(1f)) { Txt(Fmt.n0(v), T.h2, if (v > 0) pal.ink else pal.dim, raw = true); Txt(n, T.tiny, pal.dim, max = 3) } } }; Txt("Hours of today. They count what you wrote down, never how good it was.", T.small, pal.dim, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) } }

// ---------- patches ----------
/** The patch of a landing, drawn from the flight itself: a stitch for every held day, the shape of its tree as rings, the colour of the path that was taken. No two are alike. */
fun DrawScope.flightPatch(g: Campaign, o: Offset, r: Float) { val x = g.c.plan; val base = lerp(x.deep, Color(0xFF07090D), .35f); val glow = x.glow; drawCircle(base, r, o); drawCircle(glow, r * .985f, o, style = Stroke(r * .045f)); val n = g.moves.size.coerceAtLeast(1); g.moves.forEachIndexed { i, l -> val a = 2 * PI.toFloat() * i / n - PI.toFloat() / 2; val k = g.kind(l); val long = when (k) { Kind.BEYOND -> .15f; Kind.HELD -> .10f; Kind.ENOUGH, Kind.COVERED -> .05f; else -> 0f }; if (long > 0) drawLine(if (k == Kind.BEYOND) Color.White else glow.copy(alpha = .85f), o + Offset(cos(a), sin(a)) * (r * .90f), o + Offset(cos(a), sin(a)) * (r * (.90f - long)), (2 * PI.toFloat() * r * .85f / n * .5f).coerceIn(1f, r * .03f), StrokeCap.Round) }
    val rows = g.map.all.filter { !it.hidden }.groupBy { it.y }.toSortedMap().values.toList(); val done = g.crew.map { it.id }.toSet(); rows.forEachIndexed { q, row -> val rr = r * (.14f + .52f * q / max(1, rows.size - 1)); row.sortedBy { it.x }.forEachIndexed { i, f -> val a = PI.toFloat() * (1.5f + (if (row.size == 1) 0f else (i - (row.size - 1) / 2f) / row.size * 1.75f)); val p = o + Offset(cos(a), sin(a)) * rr; if (f.id in done) drawCircle(g.map.rail(f.line).color, r * .040f, p) else drawCircle(glow.copy(alpha = .22f), r * .016f, p) } }
    val w = r * .10f; drawPath(Path().apply { moveTo(o.x, o.y - w * 1.2f); lineTo(o.x + w * .8f, o.y + w); lineTo(o.x, o.y + w * .5f); lineTo(o.x - w * .8f, o.y + w); close() }, Color.White) }
/** Every landing, as something you could sew on. */
@Composable fun PatchWall(ctx: Ctx) { val l = remember(ctx.snap) { ctx.snap.conquests.map { ctx.snap.flight(it) }.filter { it.fate == Fate.LANDED } }; Column(Modifier.rise().fillMaxWidth().clip(R28).background(pal.card).border(1.dp, pal.line, R28).padding(16.dp)) { Txt("Landings", T.h2); if (l.isEmpty()) Txt("Your first landing goes here. Its patch is drawn from your own days, so nobody else will have it.", T.body, pal.dim, Modifier.padding(top = 4.dp)) else l.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) { row.forEach { g -> Column(Modifier.weight(1f).tap(R20, give = .97f) { ctx.nav.go(Page.Sub("debrief:" + g.c.id)) }.semantics(true) { role = Role.Button }, horizontalAlignment = Alignment.CenterHorizontally) { PixelCanvas(Modifier.fillMaxWidth(.86f).aspectRatio(1f), 74, true) { flightPatch(g, center, size.minDimension * .48f) }; Txt(g.c.plan.label, T.h3, m = Modifier.padding(top = 8.dp), max = 1); Txt("${g.wins} held days, ${Fmt.dm(g.c.over ?: g.today)}", T.tiny, pal.dim, max = 1) } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } } } }

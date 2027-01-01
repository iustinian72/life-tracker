package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/** Fireworks over whatever is there: shells go off one after the other. Each [n] is a new show. */
@Composable fun Fireworks(n: Int, shells: Int = 6) { if (n == 0 || LocalCalm.current) return; val lite = LocalLite.current; val t = remember(n) { Animatable(0f) }; LaunchedEffect(n) { t.animateTo(1f, tween(1000 + shells * 260, easing = LinearEasing)) }; if (t.value >= 1f) return
    val l = remember(n) { val r = java.util.Random(n * 31L); List(shells) { i -> floatArrayOf(.12f + .76f * r.nextFloat(), .1f + .42f * r.nextFloat(), i * .75f / shells, r.nextInt(7).toFloat(), .8f + .5f * r.nextFloat()) } }; val c = Cat.entries.map { it.c }
    PixelCanvas(Modifier.fillMaxSize()) { for ((x, y, at, col, big) in l) { val k = ((t.value - at) / .3f).coerceIn(0f, 1f); if (k <= 0 || k >= 1) continue; val o = Offset(x * size.width, y * size.height); val far = 130.dp.toPx() * big * (1 - (1 - k).pow(3)); val fall = 46.dp.toPx() * k * k; val m = if (lite) 14 else 26; for (i in 0 until m) { val a = i * 6.2832f / m; val q = if (i % 2 == 0) 1f else .62f; val p = Offset(o.x + cos(a) * far * q, o.y + sin(a) * far * q + fall); val b = Offset(o.x + cos(a) * far * q * .8f, o.y + sin(a) * far * q * .8f + fall * .8f); drawLine((if (i % 3 == 0) Color.White else lerp(c[col.toInt()], Color.White, .25f)).copy(alpha = (1 - k).pow(.7f)), b, p, 3.dp.toPx() * (1.2f - k), StrokeCap.Round) } } } }

/**
 * The end of a day that was logged. The areas come in as sparks, each a note higher, and run together into today's ray of the year. Then the ship fires,
 * and what the day was worth counts up. A tap jumps to the end, another one closes it.
 */
@Composable fun FinaleShow(ctx: Ctx, f: Finish, close: () -> Unit) { val calm = LocalCalm.current; val pet = LocalPet.current; val h = LocalHapticFeedback.current; val dark = pal.dark; val ink = pal.ink; val year = f.day.date().year; val days = remember(ctx.snap, year) { yearDays(ctx.e, S.LIFE, year) }; val at = f.day - java.time.LocalDate.of(year, 1, 1).ep(); val rest = remember(days, at) { days.copyOf().also { if (at in it.indices) it[at] = NA } }; val ramp = yearRamp(); val today = ramp[(if (f.score.ok) ((f.score - 40) / 60).coerceIn(0.0, .999) * ramp.size else ramp.size - 1.0).toInt()]
    var lit by remember(f) { mutableIntStateOf(if (calm) f.cats.size else 0) }; val meet = remember(f) { Animatable(if (calm) 1f else 0f) }; val count = remember(f) { Animatable(if (calm) 1f else 0f) }; val xp = remember(f) { Animatable(if (calm) 1f else 0f) }; val fire = remember(f) { Animatable(0f) }; var boom by remember(f) { mutableStateOf(calm) }; var skip by remember(f) { mutableStateOf(false) }; val open = remember(f) { Animatable(if (calm) 1f else 0f) }; var flick by remember(f) { mutableFloatStateOf(0f) }
    if (dark) LightBars(); androidx.activity.compose.BackHandler { if (!boom) skip = true else close() }; fun buzz(long: Boolean) = h.performHapticFeedback(if (long) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
    LaunchedEffect(f, skip) { if (calm) { if (!skip) Sound.of(Snd.DONE); return@LaunchedEffect }; if (!skip) { open.animateTo(1f, tween(240)); f.cats.indices.forEach { i -> lit = i + 1; Sound.of(Snd.STEP, i); buzz(false); delay(max(80L, 150L - i * 12)) }; delay(120); launch { count.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }; meet.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) } else { open.snapTo(1f); lit = f.cats.size; meet.snapTo(1f); count.snapTo(1f) }
        if (!boom) { boom = true; Sound.of(Snd.DONE); launch { repeat(3) { buzz(true); delay(130) } }; launch { fire.animateTo(1f, tween(260)); repeat(14) { delay(90); flick += .12f }; fire.animateTo(0f, tween(700)) }; xp.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)); if (f.levelUp) { Sound.of(Snd.LEVEL); buzz(true) } } }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = open.value }.background(pal.map).pointerInput(f) { detectTapGestures { if (!boom) skip = true else close() } }) { WindowView(Vista(null, 0f), Modifier.matchParentSize(), head = true, bare = true)
        CompositionLocalProvider(LocalContentColor provides ink) { Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            val cs = f.cats.map { it.first.line }; Box(Modifier.size(300.dp).drawWithContent { drawContent(); val g = grid(); val o = center; val r = size.width / 2; val m = meet.value; val ray = (at + .5f) / days.size * 6.2832f; val ux = sin(ray); val uy = -cos(ray)
                // today's ray, a little thicker than the others
                val long = (r - g) * (.62f + .38f * (if (f.score.ok) (.14f + .86f * ((f.score - 40) / 60).coerceIn(0.0, 1.0).toFloat()) else .5f) * count.value); if (count.value > 0f) { var q = r * .62f; while (q < long) { drawRect(today, Offset(floor((o.x + ux * q) / g) * g - g, floor((o.y + uy * q) / g) * g - g), Size(3 * g, 3 * g)); q += g } }
                // the areas on their way to it
                if (m < 1f) cs.forEachIndexed { i, c -> if (i < lit) { val a = -1.5708f + i * 6.2832f / max(1, cs.size); val sx = o.x + cos(a) * r * .44f; val sy = o.y + sin(a) * r * .44f; val x = sx + (o.x + ux * r * .7f - sx) * m; val y = sy + (o.y + uy * r * .7f - sy) * m; val z = (5 * (1 - m) + 2) * g; drawRect(c, Offset(floor((x - z) / g) * g, floor((y - z + g) / g) * g), Size(2 * z, 2 * z - 2 * g)); drawRect(c, Offset(floor((x - z + g) / g) * g, floor((y - z) / g) * g), Size(2 * z - 2 * g, 2 * z)) } } }, Alignment.Center) { YearWheel(rest, 300.dp, say = "Your year, one ray for each day") { TurnShip(shipLook(ctx), Modifier.size(170.dp), lean = 0f, zoom = .92f, fire = { fire.value }, clock = { flick }) } }
            if (f.score.ok) Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.n0(f.score * count.value), T.giant, max = 1, raw = true); Txt("Life Score", T.h3, pal.dim, Modifier.padding(start = 12.dp)) }
            if (boom) { Txt(called(if (f.whole) "Day complete" else "Day finished", ctx.data.name), T.huge, m = Modifier.rise(), align = TextAlign.Center)
                val g = flightNow(ctx); val near = g?.takeIf { !it.due }?.let { closer(it, f.day) } ?: 0.0; if (near >= 1) GoodWord("+${way(near * xp.value)} closer today", Modifier.rise(), T.h2)
                f.notes.forEachIndexed { i, s -> Row(Modifier.rise().clip(R16).background(if (i == 0) pal.btn else pal.sunk).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon2(if (i == 0) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.TrendingUp, if (i == 0) pal.on else ink); Txt(s, T.h3, if (i == 0) pal.on else ink) } }
                if (f.streak > 0) Row(Modifier.rise(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Flame(f.streak, 26.dp); Count(f.streak.toDouble(), T.h1, pal.go); Txt(if (f.streak == 1) "day in a row" else "days in a row", T.body, pal.dim) }
                val hs = remember(ctx.snap) { Hours(ctx.snap) }; val d = remember(hs) { hs.of(f.day) }; if (d.sum > 0) Column(Modifier.rise().widthIn(max = 420.dp).fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Row { Txt("${hs.hull.label} hull", T.h3, m = Modifier.weight(1f)); Txt("+${Fmt.n0(d.sum.toDouble() * xp.value)} hours", T.h3) }; BlockBar((hs.part - (1 - xp.value) * .06).coerceIn(0.0, 1.0), pal.go); hs.next?.let { n -> Txt("${n.label} in ${Fmt.n0(hs.left.toDouble())} hours", T.small, pal.dim) } }
                if (ctx.home("tsar")) { var k by remember { mutableIntStateOf(0) }; LaunchedEffect(calm) { while (!calm) { delay(190); k++ } }; PetArt(if (pet === JENICA) listOf("sithappy", "sit", "come1", "come2")[k / 2 % 4] else listOf("wag", "stand", "wag", "stand", "bow", "bow")[k / 2 % 6], CELL) }
                BigButton(if (java.time.LocalTime.now().hour.let { it >= 20 || it < 4 }) "Good night" else "Carry on", m = Modifier.widthIn(max = 420.dp), icon = null) { close() } } } } } }
/** How much closer a day brought the ship, in kilometres. */
fun closer(c: Campaign, day: Int): Double { val a = c.moves.lastOrNull()?.takeIf { it.day == day }?.ground ?: return 0.0; val b = c.moves.getOrNull(c.moves.size - 2)?.ground ?: 0.0; return (a - b) * c.c.goal.km }
@Composable private fun Icon2(i: androidx.compose.ui.graphics.vector.ImageVector, c: Color, s: Dp = 22.dp) = androidx.compose.material3.Icon(i, null, Modifier.size(s), tint = c)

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
    Canvas(Modifier.fillMaxSize()) { for ((x, y, at, col, big) in l) { val k = ((t.value - at) / .3f).coerceIn(0f, 1f); if (k <= 0 || k >= 1) continue; val o = Offset(x * size.width, y * size.height); val far = 130.dp.toPx() * big * (1 - (1 - k).pow(3)); val fall = 46.dp.toPx() * k * k; val m = if (lite) 14 else 26; for (i in 0 until m) { val a = i * 6.2832f / m; val q = if (i % 2 == 0) 1f else .62f; val p = Offset(o.x + cos(a) * far * q, o.y + sin(a) * far * q + fall); val b = Offset(o.x + cos(a) * far * q * .8f, o.y + sin(a) * far * q * .8f + fall * .8f); drawLine((if (i % 3 == 0) Color.White else lerp(c[col.toInt()], Color.White, .25f)).copy(alpha = (1 - k).pow(.7f)), b, p, 3.dp.toPx() * (1.2f - k), StrokeCap.Round) } } } }

/**
 * The end of a day that was logged. The categories light up one after the other, each a note higher, run together into the score, and then everything
 * goes off at once. A tap jumps to the end, another one closes it.
 */
@Composable fun FinaleShow(ctx: Ctx, f: Finish, close: () -> Unit) { val calm = LocalCalm.current; val pet = LocalPet.current; val h = LocalHapticFeedback.current; val back = if (f.score.ok) lerp(tone(Level.score(f.score, ctx.data.num("t_LIFE"))).fill, Color.Black, .45f) else lerp(YES, Color.Black, .15f); val c = if (f.score.ok) lerp(tone(Level.score(f.score, ctx.data.num("t_LIFE"))).fill, Color.White, .3f) else Color.White
    var lit by remember(f) { mutableIntStateOf(if (calm) f.cats.size else 0) }; val meet = remember(f) { Animatable(if (calm) 1f else 0f) }; val count = remember(f) { Animatable(if (calm) 1f else 0f) }; val wave = remember(f) { Animatable(if (calm) 1f else 0f) }; val xp = remember(f) { Animatable(if (calm) 1f else 0f) }; var boom by remember(f) { mutableStateOf(calm) }; var party by remember(f) { mutableIntStateOf(0) }; var skip by remember(f) { mutableStateOf(false) }; val open = remember(f) { Animatable(if (calm) 1f else 0f) }; val spin = loop(20000, 0f, 360f)
    LightBars(); androidx.activity.compose.BackHandler { if (!boom) skip = true else close() }; fun buzz(long: Boolean) = h.performHapticFeedback(if (long) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
    LaunchedEffect(f, skip) { if (calm) { if (!skip) Sound.of(Snd.DONE); return@LaunchedEffect }; if (!skip) { open.animateTo(1f, tween(300)); f.cats.indices.forEach { i -> lit = i + 1; Sound.of(Snd.STEP, i); buzz(false); delay(max(95L, 200L - i * 14)) }; delay(180); launch { count.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }; meet.animateTo(1f, tween(620, easing = FastOutSlowInEasing)) } else { open.snapTo(1f); lit = f.cats.size; meet.snapTo(1f); count.snapTo(1f) }
        if (!boom) { boom = true; party = (f.day * 7) or 1; Sound.of(Snd.DONE); launch { wave.animateTo(1f, tween(1300, easing = LinearOutSlowInEasing)) }; launch { repeat(4) { buzz(true); delay(130) } }; delay(500); xp.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)); if (f.levelUp) { Sound.of(Snd.LEVEL); buzz(true) } } }
    val white = Color.White; Box(Modifier.fillMaxSize().graphicsLayer { alpha = open.value }.background(Brush.verticalGradient(listOf(back, lerp(back, Color.Black, .6f)))).pointerInput(f) { detectTapGestures { if (!boom) skip = true else close() } }.drawBehind { val o = Offset(size.width / 2, size.height * .29f); if (boom) { rotate(spin.value, o) { val r = size.height; for (i in 0 until 14) { val a = i * .4488f; val p = Path().apply { moveTo(o.x, o.y); lineTo(o.x + cos(a) * r, o.y + sin(a) * r); lineTo(o.x + cos(a + .2f) * r, o.y + sin(a + .2f) * r); this.close() }; drawPath(p, white.copy(alpha = .06f)) } }; for (i in 0..2) { val q = (wave.value * 1.35f - i * .17f).coerceIn(0f, 1f); if (q > 0 && q < 1) drawCircle(c.copy(alpha = (1 - q) * .8f), size.height * .7f * q, o, style = Stroke((12 - 8 * q).dp.toPx())) } } }) {
        CompositionLocalProvider(LocalContentColor provides white) { Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp), Arrangement.spacedBy(13.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Box(Modifier.size(236.dp), Alignment.Center) { val cc = f.cats.map { it.first.c }; Canvas(Modifier.fillMaxSize()) { val o = center; val r = size.width / 2; val m = meet.value; val n = max(1, f.cats.size); val w = 16.dp.toPx(); val b = Size(size.width - w, size.height - w); if (m > 0) { drawCircle(white.copy(alpha = .18f * m), r - w / 2, o, style = Stroke(w)); val s = if (f.score.ok) (3.6 * f.score * count.value).toFloat() else 0f; if (s > 1) { drawArc(c.copy(alpha = .3f), -90f, s, false, Offset(w / 2, w / 2), b, style = Stroke(w * 1.8f, cap = StrokeCap.Round)); drawArc(white, -90f, s, false, Offset(w / 2, w / 2), b, style = Stroke(w, cap = StrokeCap.Round)) } }
                    f.cats.forEachIndexed { i, (_, v) -> val a = -1.5708f + i * 6.2832f / n; val far = r * .74f * (1 - m); val q = Offset(o.x + cos(a + m * 2.4f) * far, o.y + sin(a + m * 2.4f) * far); if (m < 1) { drawCircle(white.copy(alpha = .16f * (1 - m)), 21.dp.toPx(), q); if (i < lit) { drawCircle(white.copy(alpha = .22f * (1 - m)), 31.dp.toPx(), q); drawCircle(white.copy(alpha = 1 - m * m), 19.dp.toPx(), q); drawCircle(cc[i].copy(alpha = 1 - m * m), (10 + 7 * (v / 100).toFloat()).dp.toPx(), q) } } } }
                if (meet.value > .5f) Column(Modifier.graphicsLayer { val z = meet.value; scaleX = z; scaleY = z; alpha = (z - .5f) * 2 }, horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (f.score.ok) Fmt.n0(f.score * count.value) else "✓", T.giant, white, max = 1, raw = true); if (f.score.ok) Txt("Life Score", T.small, white) } }
            if (boom) { Txt(called(if (f.whole) "Day complete" else "Day finished", ctx.data.name), T.huge, white, Modifier.rise(), align = TextAlign.Center); f.notes.forEachIndexed { i, s -> Row(Modifier.rise().clip(CircleShape).background(if (i == 0) white else white.copy(alpha = .2f)).padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon2(if (i == 0) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.TrendingUp, if (i == 0) back else white); Txt(s, T.h3, if (i == 0) lerp(back, Color.Black, .2f) else white) } }
                Row(Modifier.rise(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { if (f.streak > 0) Row(Modifier.clip(CircleShape).background(white.copy(alpha = .2f)).padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Icon2(Icons.Rounded.LocalFireDepartment, Color(0xFFFFB04A), 26.dp); Count(f.streak.toDouble(), T.h1, white); Txt(if (f.streak == 1) "day in a row" else "days in a row", T.small, white) } }
                if (f.gain > 0) Column(Modifier.rise().widthIn(max = 420.dp).fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Row { Txt(if (f.levelUp && xp.value > .98f) "Level ${f.points.level}!" else "Level ${f.points.level - if (f.levelUp) 1 else 0}", T.h3, white, Modifier.weight(1f)); Txt("+${(f.gain * xp.value).roundToInt()} points", T.h3, white) }; val now = f.points.into.toFloat() / f.points.size; val was = max(0, f.points.into - f.gain).toFloat() / f.points.size; val k = if (f.levelUp) (if (xp.value < .98f) .86f + .14f * xp.value else now) else was + (now - was) * xp.value; Canvas(Modifier.fillMaxWidth().height(14.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(white.copy(alpha = .25f), cornerRadius = r); drawRoundRect(white, size = Size(max(size.height, size.width * k.coerceIn(0f, 1f)), size.height), cornerRadius = r) }; Txt("${rankOf(f.points.level)}. ${Fmt.n0((f.points.size - f.points.into).toDouble())} points to level ${f.points.level + 1}.", T.small, white) }
                if (ctx.home("tsar")) { var k by remember { mutableIntStateOf(0) }; LaunchedEffect(calm) { while (!calm) { delay(190); k++ } }; PetArt(if (pet === JENICA) listOf("sithappy", "sit", "come1", "come2")[k / 2 % 4] else listOf("wag", "stand", "wag", "stand", "bow", "bow")[k / 2 % 6], 3.dp, dark = true) }
                BigButton(if (java.time.LocalTime.now().hour.let { it >= 20 || it < 4 }) "Good night" else "Carry on", white, lerp(back, Color.Black, .2f), Modifier.widthIn(max = 420.dp), Icons.Rounded.Check) { close() } } } }
        Confetti(party); Fireworks(party, if (f.whole) 9 else 6) } }
@Composable private fun Icon2(i: androidx.compose.ui.graphics.vector.ImageVector, c: Color, s: Dp = 22.dp) = androidx.compose.material3.Icon(i, null, Modifier.size(s), tint = c)

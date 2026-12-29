package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

// ---------- stopwatch ----------
private val Clock.icon get() = when (this) { Clock.WORKOUT -> Icons.Rounded.FitnessCenter; Clock.RUN -> Icons.AutoMirrored.Rounded.DirectionsRun; else -> Icons.AutoMirrored.Rounded.MenuBook }
/** The running timer and when it began. Kept on disk, so it goes on when the app is closed. */
val Store.clock: Pair<Clock, Long>? get() = pref("timer").split(":").let { p -> val c = Clock.entries.firstOrNull { it.name == p[0] }; val t = p.getOrNull(1)?.toLongOrNull(); if (c == null || t == null) null else c to t }
@Composable private fun ticking(from: Long): Long { var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(from) { while (true) { now = System.currentTimeMillis(); delay(1000 - (now - from).coerceAtLeast(0) % 1000) } }; return (now - from).coerceAtLeast(0) }

@Composable fun TimerSheet(ctx: Ctx, close: () -> Unit) { val c = LocalContext.current; val on = ctx.store.clock; var drop by remember { mutableStateOf(false) }
    Sheet(on?.first?.label ?: "Timer", close, on?.first?.icon ?: Icons.Rounded.Timer) {
        if (on == null) { Txt("Start it and put the phone away. It keeps counting when the app is closed.", color = pal.dim); Clock.entries.filter { it.cat in ctx.cats }.forEach { k -> BigButton(k.label, k.cat.c, icon = k.icon) { val t = System.currentTimeMillis(); ctx.store.setPref("timer", "${k.name}:$t"); Sound.of(Snd.GO); shade(c, k, t); close() } } }
        else { val (k, from) = on; val ms = ticking(from); val beat = loop(60000, 0f); Box(Modifier.align(Alignment.CenterHorizontally).size(230.dp).drawBehind { val w = 12.dp.toPx(); drawCircle(k.cat.c.copy(alpha = .15f), size.minDimension / 2 - w, style = Stroke(w)); val a = ((System.currentTimeMillis() - from) % 60000) / 60000f; beat.value
                drawArc(k.cat.c, -90f, 360 * a, false, Offset(w, w), androidx.compose.ui.geometry.Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(w, cap = StrokeCap.Round)); val t = (a * 2 * PI - PI / 2); val r = size.minDimension / 2 - w; drawCircle(Color.White, w * .3f, Offset(center.x + (cos(t) * r).toFloat(), center.y + (sin(t) * r).toFloat())) }, Alignment.Center) { Txt(hms(ms / 60000.0), T.huge) }
            BigButton("Lock in", pal.ink, pal.card, icon = Icons.Rounded.CenterFocusStrong) { close(); ctx.lockIn() }
            BigButton("Stop and save", k.cat.c, icon = Icons.Rounded.Check) { val end = System.currentTimeMillis() - from; val new = k.add(ctx.store.day(ctx.today), end); ctx.store.setPref("timer", ""); shade(c, null, 0); close(); if (new == null) ctx.say("Too short to count") else { ctx.store.mark("timer"); Sound.of(Snd.REST); ctx.undoable("${k.label}: ${if (k == Clock.RUN) hms(end / 60000.0) else Fmt.dur(end / 3600000.0)} added") { ctx.log(ctx.today) { k.add(it, end) ?: it } } } }
            BigButton("Discard", pal.sunk, pal.ink, icon = Icons.Rounded.Close) { drop = true } } }
    if (drop) Ask("Discard this timer?", "The time so far is not saved.", "Discard", true, { drop = false }) { ctx.store.setPref("timer", ""); shade(c, null, 0); close() } }

/** Small pill over every screen while a timer runs. */
@Composable fun TimerPill(ctx: Ctx, m: Modifier) { val on = ctx.store.clock; AnimatedVisibility(on != null, m, enter = slideInVertically(spring(.6f, 350f)) { -it * 2 } + fadeIn(), exit = slideOutVertically { -it * 2 } + fadeOut()) { val last = remember { mutableStateOf(on) }; if (on != null) last.value = on; val (k, from) = last.value ?: return@AnimatedVisibility; val ms = ticking(from) /* the dot blinks with the clock: an animation here would redraw the screen all the time you study */
    Row(Modifier.tap(CircleShape, give = .92f) { ctx.quick("Timer") }.background(k.cat.c).padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).graphicsLayer { alpha = if (ms / 1000 % 2 == 0L) 1f else .4f }.clip(CircleShape).background(Color.White)); Spacer(Modifier.width(8.dp)); Txt(hms(ms / 60000.0), T.h3, Color.White) } } }

// ---------- one minute of breathing ----------
@Composable fun BreatheSheet(ctx: Ctx, close: () -> Unit) { val c = Cat.PROD.c; val h = LocalHapticFeedback.current; val r = remember { Animatable(.42f) }; var word by remember { mutableStateOf("Get comfortable") }; var left by remember { mutableIntStateOf(6) }
    LaunchedEffect(Unit) { delay(1200); while (left > 0) { word = "Breathe in"; Sound.of(Snd.IN); h.performHapticFeedback(HapticFeedbackType.LongPress); r.animateTo(1f, tween(4000, easing = FastOutSlowInEasing)); word = "Breathe out"; Sound.of(Snd.OUT); h.performHapticFeedback(HapticFeedbackType.TextHandleMove); r.animateTo(.42f, tween(6000, easing = FastOutSlowInEasing)); left-- }; word = "Done"; delay(500); close(); ctx.store.mark("breathe"); ctx.cheer(Cheer("One calm minute", "Six slow breaths", Icons.Rounded.Air, c)) }
    Sheet("Breathe", close, Icons.Rounded.Air) { Box(Modifier.fillMaxWidth().height(290.dp).drawBehind { val m = size.height / 2; for (k in 3 downTo 0) drawCircle(c.copy(alpha = .1f + .06f * (3 - k)), m * (r.value * (.62f + .125f * k)), center); drawCircle(c, m * r.value * .5f, center) }, Alignment.Center) { AnimatedContent(word, transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) }, label = "") { Txt(it, T.h2, if (it == "Get comfortable" || it == "Done") pal.ink else Color.White) } }
        Txt(if (left == 6) "In for four seconds, out for six" else "$left ${if (left == 1) "breath" else "breaths"} left", T.h3, pal.dim, Modifier.align(Alignment.CenterHorizontally)) } }

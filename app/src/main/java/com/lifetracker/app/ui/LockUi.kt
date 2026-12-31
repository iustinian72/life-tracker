package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Streak
import kotlinx.coroutines.delay
import kotlin.math.*

private val WHITE = Color(0xFFF4F6F8); private val STEEL = Color(0xFF7C848D); private val HAIR = Color(0xFF23272D)
/** Everything goes away except the clock and the one thing. The screen stays on, and the timer runs on when you leave. */
@Composable fun LockIn(ctx: Ctx, close: () -> Unit) { val c = LocalContext.current; val h = LocalHapticFeedback.current; val st = ctx.store; val on = st.clock; val plan = st.day(ctx.today).plan; val calm = LocalCalm.current; val clock = space(); LightBars(); DisposableEffect(Unit) { awake(true); onDispose { awake(false) } }; androidx.activity.compose.BackHandler { close() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(on?.second) { while (true) { now = System.currentTimeMillis(); delay(1000 - now % 1000) } }; val ms = on?.let { (now - it.second).coerceAtLeast(0) } ?: 0L; val sec = ms / 1000; val text = if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, sec / 60 % 60, sec % 60) else "%d:%02d".format(sec / 60, sec % 60); val run = ctx.e.streakNow(Streak.LOG)
    val l = st.day(ctx.today); val had = (l.school ?: 0) + (l.outside ?: 0) + if (on?.first == Clock.SCHOOL || on?.first == Clock.OUTSIDE) (ms / 60000).toInt() else 0; val goal = ((ctx.data.goal(G.SCHOOL, ctx.today) ?: 0.0) + (ctx.data.goal(G.OUTSIDE, ctx.today) ?: 0.0)) * 60
    var held by remember { mutableStateOf(false) }; val hold = remember { Animatable(0f) }; LaunchedEffect(held) { if (held) { hold.animateTo(1f, tween(1100, easing = LinearEasing)); if (on != null) { h.performHapticFeedback(HapticFeedbackType.LongPress); val (k, from) = on; val end = System.currentTimeMillis() - from; val new = k.add(st.day(ctx.today), end); st.setPref("timer", ""); shade(c, null, 0); if (new == null) ctx.say("Too short to count") else { st.mark("timer"); Sound.of(Snd.REST); ctx.undoable("${k.label} added") { ctx.log(ctx.today, false) { k.add(it, end) ?: it } } }; close() } } else hold.animateTo(0f, tween(220)) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF040506)).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { if (!it.isConsumed) it.consume() } } }.systemBarsPadding().padding(24.dp)) { val size = min(maxWidth.value * (if (text.length > 5) .23f else .34f), maxHeight.value * .5f)
        Column(Modifier.align(Alignment.TopStart).padding(top = 16.dp), Arrangement.spacedBy(6.dp)) { Txt(if (on == null) "Ready" else "Locked in", T.h3, if (on != null) Color(0xFF7E9BFF) else STEEL); Txt(plan.ifBlank { "Nothing chosen for today" }, T.h1, if (plan.isBlank()) STEEL else WHITE, max = 4, raw = plan.isNotBlank()) }
        Column(Modifier.align(Alignment.Center).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Text2(text, size, if (on == null) STEEL else WHITE); val dot = Color(0xFF3D6BFF); Canvas(Modifier.padding(top = 20.dp).fillMaxWidth().height(24.dp)) { val y = this.size.height / 2; val k = (sec % 3600) / 3600f; val x = this.size.width * k; drawLine(HAIR, Offset(0f, y), Offset(this.size.width, y), 2.dp.toPx()); if (on != null) { drawLine(WHITE, Offset(0f, y), Offset(x, y), 2.4.dp.toPx()); val b = if (calm) .7f else .55f + .45f * sin(clock.value * 2.2f); drawCircle(Brush.radialGradient(listOf(dot.copy(alpha = .8f * b), Color.Transparent), Offset(x, y), 24.dp.toPx()), 24.dp.toPx(), Offset(x, y)); drawCircle(WHITE, 3.4.dp.toPx(), Offset(x, y)) } }; if (on != null) Txt(on.first.label, T.small, STEEL) }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), Arrangement.spacedBy(20.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { listOf(Fmt.dur(had / 60.0) to (if (goal > 0) "of ${Fmt.dur(goal / 60)} today" else "studied today"), "$run" to "days in a row").forEach { (v, s) -> Column { Txt(v, T.h1, WHITE, raw = true); Txt(s, T.small, STEEL) } } }
            if (on == null) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Clock.entries.filter { it.cat in ctx.cats }.chunked(2).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { r.forEach { k -> Key(k.label, false, Modifier.weight(1f)) { val t = System.currentTimeMillis(); st.setPref("timer", "${k.name}:$t"); Sound.of(Snd.GO); shade(c, k, t); h.performHapticFeedback(HapticFeedbackType.LongPress) } } } } }
            else Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Color(0xFF343A42), RoundedCornerShape(10.dp)).drawBehind { drawRect(WHITE, size = Size(this.size.width * hold.value, this.size.height)) }.pointerInput(on) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); held = e.changes.any { it.pressed } } } }.semantics { role = Role.Button; contentDescription = tr("Finish"); onClick { held = true; true } }, Alignment.Center) { Txt("Hold to finish", T.h3, if (hold.value > .5f) Color(0xFF040506) else WHITE) }
            Key("Leave, the clock runs on", false, Modifier.fillMaxWidth(), true) { close() } } } }
@Composable private fun Text2(s: String, size: Float, c: Color) = Txt(s, T.giant.copy(fontSize = size.sp, lineHeight = (size * 1.05f).sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), c, max = 1, raw = true)
@Composable private fun Key(s: String, main: Boolean, m: Modifier, plain: Boolean = false, go: () -> Unit) = Box(m.height(if (plain) 40.dp else 58.dp).tap(RoundedCornerShape(10.dp), give = .97f, onClick = go).then(if (plain) Modifier else Modifier.border(1.dp, Color(0xFF343A42), RoundedCornerShape(10.dp))).background(if (main) WHITE else Color.Transparent).semantics { role = Role.Button }.padding(6.dp), Alignment.Center) { Txt(s, if (plain) T.small else T.h3, if (main) Color(0xFF040506) else if (plain) STEEL else WHITE, max = 2, align = androidx.compose.ui.text.style.TextAlign.Center) }

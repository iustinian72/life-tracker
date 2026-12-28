package com.lifetracker.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.health.connect.client.PermissionController
import com.lifetracker.app.Reminder
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

// ---------- permissions ----------
@Composable fun AskCard(i: ImageVector, c: Color, t: String, s: String, ok: Boolean, button: String, on: () -> Unit) { var n by remember { mutableIntStateOf(0) }; LaunchedEffect(ok) { if (ok) n++ }; Panel(Modifier.burst(n, c)) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.pop(ok).size(54.dp).clip(CircleShape).background(if (ok) YES else c), Alignment.Center) { Icon(if (ok) Icons.Rounded.Check else i, null, Modifier.size(30.dp), tint = Color.White) }; Column(Modifier.weight(1f).padding(start = 14.dp)) { Txt(t, T.h2); Txt(s, T.small, pal.dim) } }; if (!ok) { Spacer(Modifier.height(12.dp)); BigButton(button, c, icon = Icons.Rounded.Check, onClick = on) } } }
@Composable fun AskNotes() { val c = LocalContext.current; var ok by remember { mutableStateOf(Reminder.allowed(c) && Reminder.minutes(c) >= 0) }; val l = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { g -> if (g) { Reminder.set(c, Reminder.USUAL); ok = true } }
    AskCard(Icons.Rounded.NotificationsActive, Cat.SCREEN.c, "Notifications", if (ok) "On. One a day at most, and no reminder once you've logged." else "One a day at most, and no reminder once you've logged. Your weekly, monthly and yearly recaps count towards that one.", ok, "Allow") { if (Reminder.allowed(c)) { Reminder.set(c, Reminder.USUAL); ok = true } else l.launch(android.Manifest.permission.POST_NOTIFICATIONS) } }
// ---------- first setup ----------
private val HELLOS = listOf("Hello", "Salut", "Hola", "Ciao", "Bonjour", "Hallo", "Olá", "Hej")
/** Says hello in a few languages, then by name. */
@Composable fun Hello(name: String) { var k by remember { mutableIntStateOf(0) }; val calm = LocalCalm.current; LaunchedEffect(Unit) { while (!calm) { delay(1500); k++ } }; val z = loop(1400, 0f); val c = Cat.entries[k % 7].c; val col by animateColorAsState(c, tween(500), label = "")
    Column(Modifier.fillMaxWidth().clip(R28).background(Brush.linearGradient(listOf(col, androidx.compose.ui.graphics.lerp(col, Color.Black, .45f)))).padding(22.dp)) { Icon(Icons.Rounded.WavingHand, null, Modifier.size(58.dp).graphicsLayer { transformOrigin = TransformOrigin(.7f, .9f); rotationZ = 16 * sin(z.value * 6.2832f) }, tint = Color.White); Spacer(Modifier.height(10.dp)); AnimatedContent(HELLOS[k % HELLOS.size], transitionSpec = { (slideInVertically(spring(.6f, 260f)) { it } + fadeIn()) togetherWith (slideOutVertically(tween(260)) { -it } + fadeOut()) }, label = "") { Txt(it, T.giant.copy(fontSize = 58.sp, lineHeight = 62.sp), Color.White, max = 1) }; Txt(if (name.isEmpty()) "I'm Life Tracker. Nice to meet you." else "$name! What a great name.", T.h2, Color.White) } }
// ---------- until 1 January 2027 ----------
/** The waiting room: countdown, guesses for the year and a few things to do. Everything else opens on the day. */
@Composable fun LockScreen(ctx: Ctx) { val st = ctx.store; var left by remember { mutableLongStateOf(secsLeft()) }; val ls = rememberLazyListState(); val top by remember { derivedStateOf { ls.firstVisibleItemIndex == 0 && ls.firstVisibleItemScrollOffset < 500 } }; LightBars(top); LaunchedEffect(Unit) { while (true) { left = secsLeft(); if (left <= 0) st.tick(); delay(1010 - System.currentTimeMillis() % 1000) } }; val t by loop(16000, .2f, 1f)
    Box(Modifier.fillMaxSize()) { LazyColumn(Modifier.fillMaxSize(), ls, contentPadding = PaddingValues(bottom = 70.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Column(Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(Brush.verticalGradient(listOf(YES, Color(0xFF15182B)))).drawBehind { deco(Deco.LINES, t) }.snow().statusBarsPadding().padding(20.dp)) { CompositionLocalProvider(LocalContentColor provides Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { var knock by remember { mutableIntStateOf(0) }; Icon(Icons.Rounded.Lock, null, Modifier.pop(knock).size(26.dp).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { knock++; st.mark("knock") }); Txt("Opens on 1 January 2027", T.h3, m = Modifier.padding(start = 8.dp)) }; Txt(if (ctx.data.name.isEmpty()) "Almost time" else "Almost time, ${ctx.data.name}", T.huge, m = Modifier.padding(top = 10.dp))
            Row(Modifier.padding(top = 16.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf(left / 86400 to "days", left / 3600 % 24 to "hours", left / 60 % 60 to "min", left % 60 to "sec").forEach { (v, l) -> Column(Modifier.weight(1f).clip(R20).background(Color.White.copy(alpha = .16f)).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Roll("%02d".format(max(0, v)), T.huge, Color.White); Txt(l, T.small) } } }
            Txt("A fresh year, a clean page. Nothing to log until then.", T.h3, m = Modifier.padding(top = 14.dp)) } } }
        item { Column(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp)) {
            GoalRoom(ctx); Bubbles(ctx)
            BigButton("Look around with sample data", pal.btn, icon = Icons.Rounded.Visibility) { st.mark("sample"); st.switchDemo(true) }
            if (!Reminder.allowed(LocalContext.current)) AskNotes(); if (!st.phoneOn && Cat.HEALTH in ctx.cats) AskPhone(st) { ctx.say(it) }
            Panel(pad = 8.dp) { @Composable fun row(t: String, s: String, i: ImageVector, c: Color, f: () -> Unit) = Row(Modifier.fillMaxWidth().tap(R20, give = .97f, onClick = f).padding(10.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(CircleShape).background(c), Alignment.Center) { Icon(i, null, tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Txt(t, T.h2); Txt(s, T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }
                row("Habits", "Choose what you'll tick off", Icons.Rounded.Checklist, Cat.HABITS.c) { ctx.nav.go(Page.Sub("Habits")) }; row("Trackers", "Coffee, headaches, anything you like", Icons.Rounded.PlaylistAdd, Cat.SCREEN.c) { ctx.nav.go(Page.Sub("Trackers")) }; row("Studies", "Why all of this is worth doing", Icons.Rounded.Science, Cat.PROD.c) { ctx.nav.go(Page.Sub("Studies")) }; row("Backup", backupState(ctx).title, Icons.Rounded.SaveAlt, Cat.FIN.c) { ctx.nav.go(Page.Sub("Backup")) }; row("Settings", "Name, look, notifications and phone data", Icons.Rounded.Settings, Color(0xFF54645F)) { ctx.nav.go(Page.Sub("Settings")) } }
            StudyOfDay(studyOf(ctx.today, ctx.cats), "Study of the day") } } }
        val veil by animateColorAsState(pal.map.copy(alpha = if (top) 0f else .94f), label = ""); Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(veil)); Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(80.dp).background(Brush.verticalGradient(listOf(pal.map.copy(alpha = 0f), pal.map)))); LastTen(left) } }
private fun secsLeft() = java.time.Duration.between(java.time.LocalDateTime.now(), LOCK.date().atStartOfDay()).toMillis().let { (it + 999) / 1000 } // rounded up, so 0 really is midnight

/** Look at any of the last days with one finger. */
@Composable fun RewindCard(ctx: Ctx) { val e = ctx.e; val far = min(60, e.li); if (far < 3) return; var b by remember { mutableDoubleStateOf(0.0) }; val i = (e.li - (far - (far - b))).roundToInt().coerceIn(0, e.ti); val v = e[S.LIFE][i]; Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.History, size = 42.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Rewind", T.h2); Txt(if (b < .5) "Slide back through the last $far days" else Fmt.wdm(e.date(i)), T.small, pal.dim) }; LevelTag(Fmt.n0(v), Level.score(v, e.target(null)), T.h1) }
    Row(Modifier.padding(vertical = 12.dp).fillMaxWidth(), Arrangement.SpaceBetween) { ctx.cats.forEach { c -> val x = e[S.of(c)][i]; val s by animateFloatAsState(if (x.ok) (x / 100).toFloat() else 0f, spring(.6f, 260f), label = ""); Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(30.dp, 74.dp).clip(CircleShape).background(pal.sunk), Alignment.BottomCenter) { Box(Modifier.fillMaxWidth().height(30.dp + 44.dp * s).clip(CircleShape).background(c.c), Alignment.BottomCenter) { Icon(c.icon, c.label, Modifier.padding(bottom = 7.dp).size(16.dp), tint = Color.White) } }; Txt(Fmt.n0(x), T.small, pal.dim) } } }
    Slide(far - b, 0.0, far.toDouble(), 1.0, pal.btn, icon = Icons.Rounded.FastRewind, label = "Day", say = { Fmt.wdm(e.date((e.li - far + it).roundToInt().coerceIn(0, e.ti))) }, onLive = { it?.let { x -> b = far - x } }) { b = far - it; if (far - it >= 30) ctx.store.mark("rewind") }
    if (b >= .5) { Spacer(Modifier.height(8.dp)); BigButton("Open this day", pal.sunk, pal.ink, icon = Icons.Rounded.EditNote) { ctx.nav.go(Page.Log(e.date(i))) } } } }

private class Now(val name: String, val c: Cat, val icon: ImageVector, val to: Double, val step: Double, val stat: S, val get: (DayLog) -> Double?, val scale: Double, val say: (Double) -> String, val put: (DayLog, Double) -> DayLog)
private val NOWS = listOf(
    Now("Mood", Cat.MOOD, Icons.Rounded.Mood, 10.0, 1.0, S.MOOD, { it.mood }, 1.0, { "Mood ${Fmt.n0(it)}" }) { l, v -> l.copy(mood = v) },
    Now("Water", Cat.NUTR, Icons.Rounded.WaterDrop, 4000.0, 50.0, S.WATER, { it.water }, 1.0, { "${Fmt.n0(it)} ml" }) { l, v -> l.copy(water = v) },
    Now("Steps", Cat.HEALTH, Icons.AutoMirrored.Rounded.DirectionsWalk, 20000.0, 100.0, S.STEPS, { it.steps }, 1.0, { "${Fmt.n0(it)} steps" }) { l, v -> l.copy(steps = v) },
    Now("Focus", Cat.PROD, Icons.Rounded.CenterFocusStrong, 100.0, 5.0, S.FOCUS, { it.focus }, 1.0, { "${Fmt.n0(it)}% focus" }) { l, v -> l.copy(focus = v) },
    Now("Phone", Cat.SCREEN, Icons.Rounded.PhoneAndroid, 600.0, 5.0, S.PHONE, { it.phone?.toDouble() }, 60.0, { "${Fmt.dur(it / 60)} on the phone" }) { l, v -> l.copy(phone = v.toInt()) })
/** Home's one-finger log: pick a thing, slide it, done. */
@Composable fun NowCard(ctx: Ctx) { val l = NOWS.filter { it.c in ctx.cats }; if (l.isEmpty()) return; val day = ctx.store.day(ctx.today); var pick by rememberSaveable { mutableStateOf("") }; val n = l.firstOrNull { it.name == pick } ?: l.firstOrNull { it.get(day) == null } ?: l.first(); var live by remember(n.name) { mutableStateOf<Double?>(null) }; var pops by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { pick = n.name }
    val v = live ?: n.get(day); val lv = if (v == null) 0 else ctx.e.level(n.stat, v / n.scale); val tint by animateColorAsState(if (lv > 0) tone(lv).text else n.c.mark, label = "")
    Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (n.name == "Mood" && v != null) faceOf(v / 10) else n.icon, null, Modifier.burst(pops, n.c.c).pop(n.name + lv).size(46.dp), tint = tint); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(if (v == null) (if (n.name == "Mood") called("How are you", ctx.data.name) + "?" else "${n.name} so far?") else n.say(v), T.h1, max = 1); Txt(if (v == null) "Slide to log it" else if (lv > 0) LEVEL_NAMES[lv] else "Saved for today", T.small, if (lv > 0) tone(lv).text else pal.dim) } }
        Spacer(Modifier.height(10.dp)); key(n.name) { Slide(n.get(day), if (n.name == "Mood") 1.0 else 0.0, maxOf(n.to, n.get(day) ?: 0.0), n.step, n.c.c, icon = n.icon, label = n.name, ghost = if (n.name == "Mood") 5.0 else null, say = n.say, onLive = { live = it }, fine = if (n.step >= 5) n.step / 5 else n.step) { x -> pops++; ctx.log(ctx.today) { n.put(it, x) } } }
        Row(Modifier.padding(top = 10.dp).fillMaxWidth(), Arrangement.spacedBy(6.dp)) { l.forEach { o -> val on = o.name == n.name; val bg by animateColorAsState(if (on) o.c.c else pal.sunk, label = ""); Box(Modifier.weight(1f).tap(CircleShape, give = .88f) { pick = o.name }.background(bg).padding(vertical = 9.dp), Alignment.Center) { Icon(if (o.get(day) != null && !on) Icons.Rounded.Check else o.icon, o.name, Modifier.size(24.dp), tint = if (on) Color.White else if (o.get(day) != null) tone(5).text else pal.dim) } }
            Box(Modifier.weight(1f).tap(CircleShape, give = .88f) { ctx.quick("menu") }.background(pal.sunk).padding(vertical = 9.dp), Alignment.Center) { Icon(Icons.Rounded.MoreHoriz, "More to add", Modifier.size(24.dp), tint = pal.go) } }
        if (n.name == "Water") { Spacer(Modifier.height(10.dp)); BigButton("+${ctx.data.cup} ml", n.c.c, icon = Icons.Rounded.LocalDrink) { ctx.addWater(ctx.data.cup.toDouble()) } } } }

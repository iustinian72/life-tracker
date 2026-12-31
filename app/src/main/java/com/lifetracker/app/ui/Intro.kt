package com.lifetracker.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

private val DARK = Color(0xFF05070C)

/** What each part of life is about, in words that need no explaining. */
private fun plainly(c: Cat): Pair<String, String> = when (c) { Cat.HEALTH -> "Sleep and sport" to "How you slept, how much you moved"; Cat.MOOD -> "Mood" to "How you feel, one tap a day"; Cat.FIN -> "Money" to "What you spend, and a budget"; Cat.NUTR -> "Food and water" to "What you eat and drink"; Cat.HABITS -> "Habits" to "Small things you want to do every day"; Cat.PROD -> "Study and focus" to "Time you worked or learned"; Cat.SCREEN -> "Screen time" to "Hours on your phone and computer" }
private val ORDER = listOf(Cat.HEALTH, Cat.MOOD, Cat.FIN, Cat.NUTR, Cat.HABITS, Cat.PROD, Cat.SCREEN)

/** Three pages: the language, what matters to you, and a name. Nothing else has to be decided before the app opens. Someone who already has data sees the same pages filled in. */
@Composable fun Intro(store: Store, finish: () -> Unit) { val again = store.onboarded; val today = store.today; val c = LocalContext.current; val focus = androidx.compose.ui.platform.LocalFocusManager.current; val calm = LocalCalm.current; val lite = store.edition.plain
    var name by rememberSaveable { mutableStateOf(store.data.name.ifEmpty { store.pref("name") }) }; var off by remember { mutableStateOf(if (again) Cat.entries.filter { !store.data.on(it) }.toSet() else Cat.entries.filter { it != Cat.MOOD && it != Cat.HEALTH && it != Cat.FIN }.toSet()) }
    var at by rememberSaveable { mutableIntStateOf(0) }; var dir by remember { mutableIntStateOf(1) }; var msg by remember { mutableStateOf("") }; val lang = store.pref("lang"); var coin by rememberSaveable(lang) { mutableStateOf(if (again) store.pref("coin").ifEmpty { "RON" } else coinHere(c, lang).code) }; val on = Cat.entries.filter { it !in off }
    fun go(d: Int) { focus.clearFocus(); msg = ""; dir = if (d < 0) -1 else 1; at = (at + d).coerceIn(0, 2) }
    fun end() { val offs = Cat.entries.associate { "off_${it.name}" to if (it in off) 1.0 else 0.0 }
        if (again) store.edit { a -> a.copy(nums = a.nums + offs) } else { val start = max(today, LOCK); store.edit { a -> a.copy(start = start, balanceDate = start, nums = a.nums + offs + (if (lite) mapOf("easy" to 1.0) else emptyMap())) }; store.setPref("featsAsk", "1"); if (!lite) store.setPref("first", "1"); store.finishOnboarding() }
        if (!again || coin != store.pref("coin").ifEmpty { "RON" }) store.setCoin(coin); store.setName(name); if (!again && SafeCopy.works) store.setShelf(true); if (today < LOCK) store.mark("early"); finish() }
    val inp = rememberOpener({ msg = it }) { t, _ -> store.restore(t); finish() }
    LightBars(); androidx.activity.compose.BackHandler(at > 0) { go(-1) }; val t by loop(16000, .2f, 1f)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1226), Color(0xFF05070C), Color(0xFF05070C)))).drawBehind { stars(t * 9, 120, 0f); val w = size.width; val h = size.height; if (at == 0) { moon(Offset(w * .80f, h * .13f), min(w * .20f, 96.dp.toPx())); val r = max(w * .95f, h * .42f); rotate(-220f, Offset(w * .5f, h * .90f + r)) { earth(Offset(w * .5f, h * .90f + r), r, 0f) } } }, Alignment.TopCenter) { CompositionLocalProvider(LocalContentColor provides Color.White) { Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth().systemBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { if (at > 0) RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Color.White.copy(alpha = .12f), Color.White, 48.dp) { go(-1) }; Spacer(Modifier.weight(1f)); if (again && at > 0) Box(Modifier.tap(CircleShape, give = .9f) { finish() }.background(Color.White.copy(alpha = .12f)).padding(horizontal = 20.dp, vertical = 12.dp)) { Txt("Skip", T.h3) } }
        AnimatedContent(at, Modifier.weight(1f), transitionSpec = { if (calm) fadeIn() togetherWith fadeOut() else { val sp = spring<IntOffset>(.9f, 320f); (slideInHorizontally(sp) { it * dir } + fadeIn()) togetherWith (slideOutHorizontally(sp) { -it * dir / 2 } + fadeOut(tween(180))) } }, label = "") { k -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp, if (k == 1) Alignment.Top else Alignment.CenterVertically)) { when (k) {
            0 -> Languages(store) { go(1) }
            1 -> { Say1("What matters to you?", "Tap what you want to keep an eye on. You can change it any time."); ORDER.forEach { x -> Part(x, x !in off) { if (x in off) off = off - x else if (on.size > 1) off = off + x else msg = "Keep at least one." } } }
            else -> { Say1("What's your name?", "Only this phone knows it. You can leave it empty."); CompositionLocalProvider(LocalContentColor provides pal.ink) { Panel(pad = 14.dp) { Field(name, "Your first name") { name = it.take(20).replace("\n", "") } }; if (Cat.FIN in on) CoinAsk(coin) { coin = it } }; if (!again && SafeCopy.works) Txt("Everything stays on this phone. A copy of your days goes into ${SafeCopy.PLACE}, in case something breaks.", T.small, Color.White.copy(alpha = .7f)); if (!again) Row(Modifier.fillMaxWidth().tap(R28, give = .97f) { inp.file() }.padding(16.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon(Icons.Rounded.SettingsBackupRestore, null, tint = Color.White.copy(alpha = .8f)); Txt("I have a backup", T.h3, Color.White.copy(alpha = .8f)) } } } } }
        if (msg.isNotEmpty()) Txt(msg, T.h3, m = Modifier.padding(vertical = 6.dp))
        if (at == 1) BigButton("Next", icon = Icons.AutoMirrored.Rounded.ArrowForward) { go(1) } else if (at == 2) BigButton(if (again) "Done" else "Start", icon = Icons.Rounded.Check) { end() } } } } }

/** One part of life, as wide as the screen, with a tick that says whether it is in. */
@Composable private fun Part(c: Cat, on: Boolean, flip: () -> Unit) { val h = LocalHapticFeedback.current; val (a, b) = plainly(c); val edge by animateColorAsState(if (on) pal.go else pal.line, label = ""); Row(Modifier.fillMaxWidth().tap(R20, give = .97f) { h.performHapticFeedback(HapticFeedbackType.LongPress); flip() }.background(if (on) pal.sunk else pal.card).border(if (on) 2.dp else 1.dp, edge, R20).semantics { selected = on; role = Role.Checkbox }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(42.dp).clip(CircleShape).background(if (on) c.c else pal.sunk), Alignment.Center) { Icon(c.icon, null, Modifier.size(24.dp), tint = if (on) Color.White else pal.dim) }
    Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(a, T.h3, pal.ink); Txt(b, T.small, pal.dim) }; Icon(if (on) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.size(28.dp), tint = if (on) pal.go else pal.dim) } }

@Composable private fun Say1(t: String, s: String) { Txt(t, T.huge, m = Modifier.rise()); Txt(s, T.body, Color.White.copy(alpha = .8f), Modifier.padding(bottom = 6.dp).rise()) }

/** Both names in their own language, so nobody has to read the other one. */
@Composable private fun Languages(store: Store, next: () -> Unit) { val now = store.pref("lang").ifEmpty { "en" }; val h = LocalHapticFeedback.current; TurnShip(ShipLook(2, 6, 0), Modifier.fillMaxWidth(.72f).height(270.dp), lean = -.34f, zoom = .92f); Txt("Choose your language", T.huge, raw = true); Txt("Alege limba", T.h1, Color.White.copy(alpha = .75f), raw = true); Spacer(Modifier.height(8.dp))
    listOf(Triple("en", "English", "Hello"), Triple("ro", "Română", "Salut")).forEach { (k, n, hi) -> val on = k == now; Row(Modifier.rise().fillMaxWidth().tap(R28, give = .95f) { h.performHapticFeedback(HapticFeedbackType.LongPress); if (store.pref("lang") != k) store.setPref("lang", k); next() }.background(if (on) Color.White else Color.White.copy(alpha = .16f)).semantics { selected = on; role = Role.RadioButton }.padding(20.dp), verticalAlignment = Alignment.CenterVertically) { val f = if (on) DARK else Color.White; Flag(k == "ro"); Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(n, T.h1, f, raw = true); Txt(hi, T.h3, f.copy(alpha = .7f), raw = true) }; Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = f) } } }
@Composable private fun Flag(ro: Boolean) = PixelCanvas(Modifier.size(58.dp).clip(CircleShape), 26, true) { val w = size.width; val hh = size.height; if (ro) listOf(Color(0xFF002B7F), Color(0xFFFCD116), Color(0xFFCE1126)).forEachIndexed { i, c -> drawRect(c, Offset(w * i / 3, 0f), Size(w / 3 + 1, hh)) }
    else { drawRect(Color(0xFF012169)); for ((k, c) in listOf(.2f to Color.White, .08f to Color(0xFFC8102E))) { drawLine(c, Offset.Zero, Offset(w, hh), w * k); drawLine(c, Offset(w, 0f), Offset(0f, hh), w * k) }; for ((k, c) in listOf(.34f to Color.White, .2f to Color(0xFFC8102E))) { drawLine(c, Offset(w / 2, 0f), Offset(w / 2, hh), w * k); drawLine(c, Offset(0f, hh / 2), Offset(w, hh / 2), w * k) } } }

val STARTERS = listOf("Read 10 pages", "Stretch", "Meditate", "Journal", "Make the bed", "No sugar", "Cold shower", "Plan tomorrow", "Floss", "Tidy room")
/** Every goal of the chosen categories, one category at a time. done: categories already ticked off. */
@Composable fun GoalPicker(cats: List<Cat>, get: (GoalDef) -> Double?, set: (GoalDef, Double?) -> Unit, habits: List<String>, habit: (String) -> Unit, done: Set<Cat>, exact: ((GoalDef) -> Unit)? = null, waiting: (Cat) -> Boolean = { false }, finish: (Cat) -> Unit) { val plain = LocalPlain.current; val l = cats.filter { c -> c == Cat.HABITS || EVERYDAY.any { it.cat == c } }; var open by rememberSaveable { mutableStateOf(l.firstOrNull { it !in done }?.name ?: "") }; var pops by remember { mutableStateOf(mapOf<Cat, Int>()) }; val see = remember { Cat.entries.associateWith { androidx.compose.foundation.relocation.BringIntoViewRequester() } }; var jump by remember { mutableStateOf<Cat?>(null) }; val tall = with(androidx.compose.ui.platform.LocalDensity.current) { 460.dp.toPx() }
    // the page got shorter above the next category, so it is brought back into view once both have moved
    LaunchedEffect(jump) { jump?.let { delay(420); see.getValue(it).bringIntoView(Rect(0f, -40f, 1f, tall)); jump = null } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { l.forEach { c -> val gs = EVERYDAY.filter { it.cat == c && (!plain || inLite(it, get(it))) }; val o = open == c.name; val ok = c in done; val n = if (c == Cat.HABITS) habits.size else gs.count { get(it) != null }; Panel(Modifier.bringIntoViewRequester(see.getValue(c)).burst(pops[c] ?: 0, c.c), pad = 0.dp, rise = false) {
        Row(Modifier.fillMaxWidth().tap(R28, give = .98f) { open = if (o) "" else c.name }.semantics { role = Role.Button; spokenState = if (o) "Open" else "Closed" }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(CircleShape).background(c.c), Alignment.Center) { Icon(if (ok) Icons.Rounded.Check else c.icon, null, Modifier.pop(ok).size(27.dp), tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c.label, T.h2); Txt(if (c == Cat.HABITS) (if (n == 1) "1 habit picked" else "$n habits picked") else "$n of ${gs.size} goals set", T.small, if (ok) tone(5).text else pal.dim) }; Icon(if (o) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = pal.go) }
        AnimatedVisibility(o, enter = expandVertically(spring(.85f, 320f)) + fadeIn(), exit = shrinkVertically(tween(200)) + fadeOut()) { Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
            if (c == Cat.HABITS) { Txt("Two or three is plenty to start with. Rename them or add your own under Habits.", T.small, pal.dim); @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (STARTERS + habits).distinct().forEach { x -> Pill(x, x in habits, c.c) { habit(x) } } } }
            else gs.forEach { g -> val v = get(g); Column { GoalSlide(g, v, g.label, exact?.let { f -> { f(g) } }) { set(g, it) }; if (g.preset == null) Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (v == null) "Optional. Leave it and it isn't scored." else "Optional", T.small, pal.dim, Modifier.weight(1f)); if (v != null) Box(Modifier.tap(CircleShape, give = .9f) { set(g, null) }.background(pal.sunk).padding(horizontal = 12.dp, vertical = 8.dp)) { Txt("Leave out", T.small, pal.dim) } } } }
            val next = l.firstOrNull { it != c && it !in done && l.indexOf(it) > l.indexOf(c) } ?: l.firstOrNull { it != c && it !in done }; BigButton(if (waiting(c)) (if (next == null) "Apply" else "Apply. Next: ${next.label}") else if (next == null) "Done" else "Good. Next: ${next.label}", c.c, icon = Icons.Rounded.Check) { pops = pops + (c to (pops[c] ?: 0) + 1); finish(c); open = next?.name ?: ""; jump = next } } } } } } }

/** On the waiting page: every goal, saved when you press Apply, with a small party when the last category is done. */
@Composable fun GoalRoom(ctx: Ctx) { val st = ctx.store; val done = st.pref("goalsdone").split(",").mapNotNull { n -> Cat.entries.firstOrNull { it.name == n } }.toSet(); val need = ctx.cats.filter { c -> c == Cat.HABITS || EVERYDAY.any { it.cat == c } }; val k = need.count { it in done }; var ex by remember { mutableStateOf<GoalDef?>(null) }; val names = (0 until HABIT_SLOTS).map { ctx.data.habitName(it, LOCK) }
    // nothing is logged yet, so a goal simply replaces the one before it
    fun put(g: GoalDef, v: Double?) = Pending.put("goal:${g.key}", v, ctx.data.goal(g.key, LOCK)) { st.edit { a -> a.copy(goals = a.goals + (g.key to listOf(Change(BASE, v)))) } }
    fun of(c: Cat): (String) -> Boolean = { k -> GOALS.any { it.cat == c && k == "goal:${it.key}" } }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Panel { Row(verticalAlignment = Alignment.CenterVertically) { Ring(if (need.isEmpty()) 1.0 else k.toDouble() / need.size, YES, 76.dp, w = 8.dp) { if (k == need.size) Icon(Icons.Rounded.Check, null, Modifier.pop().size(36.dp), tint = tone(5).text) else Txt("$k/${need.size}", T.h2) }; Column(Modifier.weight(1f).padding(start = 16.dp)) { Txt(if (k == need.size) "Goals locked in" else "Pick your goals", T.h1); Txt(if (k == need.size) "Change them here any time before the day comes." else "What does a good day look like in 2027? One category at a time.", T.small, pal.dim) } } }
        GoalPicker(ctx.cats, { Pending.value("goal:${it.key}", ctx.data.goal(it.key, LOCK)) }, ::put, names.filter { it.isNotBlank() }, { n -> val i = names.indexOf(n); if (i >= 0) st.setHabit(i, "", ctx.today) else names.indexOfFirst { it.isBlank() }.let { if (it >= 0) st.setHabit(it, n, ctx.today) } }, done, { ex = it }, { c -> Pending.all.keys.any(of(c)) }) { c -> Pending.apply(ctx, of(c)); val now = done + c; st.setPref("goalsdone", now.joinToString(",") { it.name }); if (need.all { it in now }) st.setPref("goalsall", "1"); if (c !in done && need.all { it in now }) ctx.cheer(Cheer("Goals locked in", "Now all you need is a new year", Icons.Rounded.Flag, YES, true)) }; BackupWarn(ctx) }
    ex?.let { g -> GoalExact(g, Pending.value("goal:${g.key}", ctx.data.goal(g.key, LOCK)), { ex = null }) { put(g, it); ex = null } } }

// ---------- bubbles ----------
/** The bubbles of the waiting page. The total is kept and saved in small batches; nothing hints at what it is good for. */
@Composable fun Bubbles(ctx: Ctx) { val st = ctx.store; var fresh by remember { mutableIntStateOf(0) }; val total = max(ctx.data.marks["pop"] ?: 0, st.pref("pops").toIntOrNull() ?: 0) + fresh
    fun flush() { if (fresh > 0) { st.setPref("pops", "${(st.pref("pops").toIntOrNull() ?: 0) + fresh}"); st.mark("pop", fresh); fresh = 0 } }
    LaunchedEffect(fresh) { if (fresh > 0) { delay(900); flush() } }; val last by rememberUpdatedState(::flush); DisposableEffect(Unit) { onDispose { last() } }
    Panel { Row(verticalAlignment = Alignment.CenterVertically) { Txt("While you wait", T.h1, m = Modifier.weight(1f)); if (total > 0) Txt("$total", T.small, pal.dim) }; Spacer(Modifier.height(12.dp)); Poppers { fresh += it } } }

// ---------- sample data ----------
/** The app under its sample strip, when there is one. */
@Composable fun Stage(sample: Boolean, back: () -> Unit, content: @Composable BoxScope.() -> Unit) = Column(Modifier.fillMaxSize()) { if (sample) SampleStrip(back); Box(Modifier.weight(1f).fillMaxWidth().then(if (sample) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier), content = content) }
/** Across the top of every page while invented data is shown. The whole strip is the way back. */
@Composable fun SampleStrip(back: () -> Unit) { val t = loop(1600, 0f, gap = 20); val low = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480; val h = LocalHapticFeedback.current; val a = Color(0xFFB3261E); val b = Color(0xFFCF3339); LightBars()
    Row(Modifier.fillMaxWidth().background(a).drawBehind { val w = 26.dp.toPx(); clipRect { var x = -size.height - 2 * w + t.value * 2 * w; while (x < size.width) { drawPath(Path().apply { moveTo(x, size.height); lineTo(x + size.height, 0f); lineTo(x + size.height + w, 0f); lineTo(x + w, size.height); close() }, b); x += 2 * w } } }.clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); back() }.semantics(true) { role = Role.Button }.statusBarsPadding().padding(horizontal = 16.dp, vertical = if (low) 6.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) { val z = loop(1100, 0f); Icon(Icons.Rounded.Visibility, null, Modifier.size(if (low) 26.dp else 38.dp), tint = Color.White); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("You're viewing sample data", if (low) T.h3 else T.h2, Color.White, max = 2); Txt("Tap here to turn back", T.h3, Color.White, max = 1) }
        Box(Modifier.size(if (low) 34.dp else 46.dp).graphicsLayer { translationX = -4.dp.toPx() * abs(sin(z.value * 3.1416f)) }.clip(CircleShape).background(Color.White), Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.Undo, null, tint = a) } } }

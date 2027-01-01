package com.lifetracker.app.ui

import androidx.compose.ui.layout.onSizeChanged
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

/** What each part of life is about, in words that need no explaining. */
private fun plainly(c: Cat): Pair<String, String> = when (c) { Cat.HEALTH -> "Sleep and sport" to "How you slept, how much you moved"; Cat.MOOD -> "Mood" to "How you feel, one tap a day"; Cat.FIN -> "Money" to "What you spend, and a budget"; Cat.NUTR -> "Food and water" to "What you eat and drink"; Cat.HABITS -> "Habits" to "Small things you want to do every day"; Cat.PROD -> "Study and focus" to "Time you worked or learned"; Cat.SCREEN -> "Screen time" to "Hours on your phone and computer" }
private val ORDER = listOf(Cat.HEALTH, Cat.MOOD, Cat.FIN, Cat.NUTR, Cat.HABITS, Cat.PROD, Cat.SCREEN)

/** Three steps: language and name, what you are here for, and how much you want to see. Nothing else has to be decided before the app opens. Someone who already has data sees the same steps filled in. */
@Composable fun Intro(store: Store, finish: () -> Unit) { val again = store.onboarded; val today = store.today; val c = LocalContext.current; val focus = androidx.compose.ui.platform.LocalFocusManager.current; val calm = LocalCalm.current
    var name by rememberSaveable { mutableStateOf(store.data.name.ifEmpty { store.pref("name") }) }; var at by rememberSaveable { mutableIntStateOf(0) }; var dir by remember { mutableIntStateOf(1) }; var msg by remember { mutableStateOf("") }; val lang = store.pref("lang"); var coin by rememberSaveable(lang) { mutableStateOf(if (again) store.pref("coin").ifEmpty { "RON" } else coinHere(c, lang).code) }
    // one set is there from the start, so that Next always works. It goes as soon as another one is touched
    var sets by remember { mutableStateOf(if (again) StartSet.read(store.pref("sets")).filter { it.cats.all(store.data::on) } else listOf(StartSet.SKIES)) }; var fresh by remember { mutableStateOf(!again) }; var own by rememberSaveable { mutableStateOf(again && sets.isEmpty()) }; var mine by remember { mutableStateOf(if (again) Cat.entries.filter(store.data::on).toSet() else StartSet.parts(sets)) }; val on = if (own) mine else StartSet.parts(sets); var ed by rememberSaveable { mutableStateOf(store.edition) }
    fun go(d: Int) { focus.clearFocus(); msg = ""; dir = if (d < 0) -1 else 1; at = (at + d).coerceIn(0, 2) }
    fun end() { val offs = Cat.entries.associate { "off_${it.name}" to if (it in on) 0.0 else 1.0 }; val lite = ed.plain; store.setPref("sets", if (own) "" else sets.joinToString(",") { it.name })
        if (again) store.edit { a -> a.copy(nums = a.nums + offs) } else { val start = max(today, LOCK); store.edit { a -> a.copy(start = start, balanceDate = start, nums = a.nums + offs + (if (lite) mapOf("easy" to 1.0) else emptyMap())) }; store.setPref("featsAsk", "1"); if (!lite) store.setPref("first", "1") }
        if (ed != store.edition) store.choose(ed); if (!again) store.finishOnboarding()
        if (!again || coin != store.pref("coin").ifEmpty { "RON" }) store.setCoin(coin); store.setName(name); if (!again && SafeCopy.works) store.setShelf(true); if (today < LOCK) store.mark("early"); finish() }
    val inp = rememberOpener({ msg = it }) { t, _ -> store.restore(t); finish() }
    LightBars(); androidx.activity.compose.BackHandler(at > 0) { go(-1) }
    Box(Modifier.fillMaxSize().background(Hue.page), Alignment.TopCenter) { NightGround(Modifier.matchParentSize()); CompositionLocalProvider(LocalContentColor provides Hue.ink) { Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth().systemBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { if (at > 0) RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Hue.sunk, Hue.ink, 48.dp) { go(-1) }; Spacer(Modifier.weight(1f)); Row(Modifier.semantics(true) { contentDescription = tr("Step ${at + 1} of 3") }, Arrangement.spacedBy(CELL * 3)) { for (i in 0..2) Box(Modifier.size(CELL * 14, CELL * 4).background(if (i <= at) Hue.btn else Hue.line)) }; Spacer(Modifier.weight(1f)); if (again && at > 0) Box(Modifier.tap(BLOB, give = .9f) { finish() }.background(Hue.sunk).padding(horizontal = 20.dp, vertical = 12.dp)) { Txt("Skip", T.h3) } else if (at > 0) Spacer(Modifier.width(48.dp)) }
        AnimatedContent(at, Modifier.weight(1f), transitionSpec = { if (calm) fadeIn() togetherWith fadeOut() else { val sp = spring<IntOffset>(.9f, 320f); (slideInHorizontally(sp) { it * dir } + fadeIn()) togetherWith (slideOutHorizontally(sp) { -it * dir / 2 } + fadeOut(tween(180))) } }, label = "") { k -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp, if (k == 0) Alignment.CenterVertically else Alignment.Top)) { when (k) {
            0 -> { BigMoon(Modifier.align(Alignment.CenterHorizontally)); Txt("Life Tracker", T.giant.copy(fontSize = T.giant.fontSize * .8f), m = Modifier.fillMaxWidth(), align = TextAlign.Center, raw = true); Spacer(Modifier.height(4.dp)); Txt("Language, limba", T.body, Hue.dim, raw = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("en" to "English", "ro" to "Română").forEach { (x, n) -> val s = x == lang.ifEmpty { "en" }; Box(Modifier.weight(1f).heightIn(min = 54.dp).tap(R20, give = .95f) { if (store.pref("lang") != x) store.setPref("lang", x) }.background(if (s) Hue.btn else Hue.sunk).semantics { selected = s; role = Role.RadioButton }, Alignment.Center) { Txt(n, T.h2, if (s) Hue.onBtn else Hue.ink, raw = true) } } }
                Txt("Your name, if you like", T.body, Hue.dim, Modifier.padding(top = 8.dp)); CompositionLocalProvider(LocalContentColor provides pal.ink) { Field(name, "Your first name") { name = it.take(20).replace("\n", "") } }; Txt("Only this phone knows it.", T.small, Hue.dim)
                if (!again) Row(Modifier.fillMaxWidth().tap(R28, give = .97f) { inp.file() }.padding(12.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon(Icons.Rounded.SettingsBackupRestore, null, tint = Hue.ink); Txt("I have a backup", T.h3) } }
            1 -> { Say1("What are you here for?", if (own) "Tap what you want to keep an eye on. You can change it any time." else "Take one or two. You can change it any time."); var more by rememberSaveable { mutableStateOf(sets.any { it.ordinal > 5 }) }
                if (own) ORDER.forEach { x -> Part(x, x in mine) { if (x !in mine) mine = mine + x else if (mine.size > 1) mine = mine - x else msg = "Keep at least one." } } else { val per = if (bigText()) 1 else 2; StartSet.entries.take(if (more) 10 else 6).chunked(per).forEach { r -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) { r.forEach { x -> SetCard(x, x in sets, Modifier.weight(1f).fillMaxHeight()) { val l = StartSet.tap(if (fresh && x !in sets) emptyList() else sets, x); fresh = false; if (l.isEmpty()) msg = "Keep at least one." else { msg = ""; sets = l } } } } } }
                Row(Modifier.fillMaxWidth()) { @Composable fun link(s: String, f: () -> Unit) = Txt(s, T.h3, Hue.btn, Modifier.tap(R16, give = .95f, onClick = f).semantics { role = Role.Button }.padding(vertical = 12.dp, horizontal = 4.dp))
                    if (!own && !more) link("Show four more") { more = true }; Spacer(Modifier.weight(1f)); link(if (own) "Show the sets" else "Choose myself") { if (!own) mine = StartSet.parts(sets) else if (sets.isEmpty()) { sets = listOf(StartSet.SKIES); fresh = true }; own = !own } }
                if (Cat.FIN in on) CompositionLocalProvider(LocalContentColor provides pal.ink) { CoinAsk(coin) { coin = it } } }
            else -> { Say1("How much do you want to see?", "Change it any time. Nothing gets lost."); Edition.entries.forEach { x -> EditionPick(x, x == ed) { ed = x } }; if (!again && SafeCopy.works) Txt("Everything stays on this phone. A copy of your days goes into ${SafeCopy.PLACE}, in case something breaks.", T.small, Hue.dim) } } } }
        if (msg.isNotEmpty()) Txt(msg, T.h3, m = Modifier.padding(vertical = 6.dp))
        BigButton(if (at < 2) "Next" else if (again) "Done" else "Start", Hue.btn, Hue.onBtn, icon = null) { if (at < 2) go(1) else end() } } } } }

/** The night sky behind the setup, whatever theme comes later. */
@Composable private fun NightGround(m: Modifier) { val sky = remember { Hue.sky.map { it.toArgb() }.toIntArray() }; val stars = remember { Hue.stars.map { it.toArgb() }.toIntArray() }; var box by remember { mutableStateOf(IntSize.Zero) }; val g = androidx.compose.ui.platform.LocalDensity.current.grid().toInt(); val w = box.width / g + 1; val h = box.height / g + 1; val pic by produceState<ImageBitmap?>(null, w, h) { if (w > 20 && h > 20) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { pixelPicture(windowPixels(w, h, sky, stars, 0, Vista(null, 0f), head = true, bare = true), w, h) } }
    Canvas(m.onSizeChanged { box = it }) { pic?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }
@Composable private fun BigMoon(m: Modifier) { val n = 92; val pic by produceState<ImageBitmap?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { pixelPicture(world(World.MOON, n), n, n) } }; Canvas(m.size(CELL * n)) { val g = grid().toInt(); pic?.let { drawImage(it, dstSize = IntSize(n * g, n * g), filterQuality = FilterQuality.None) } } }

/** One set: its ship in its own light, its name, and what it looks after. */
@Composable private fun SetCard(x: StartSet, on: Boolean, m: Modifier, tap: () -> Unit) { val (a, b) = Hue.sets[x.ordinal]; val h = LocalHapticFeedback.current; val glow = remember(x) { val w = 110; val hh = 84; pixelPicture(IntArray(w * hh) { i -> val u = i % w; val v = i / w; val q = 1.35f - hypot((u - w / 2f) / (w * .5f), (v - hh * .52f) / (hh * .62f)) + mesh(u, v) * .55f; lerp(a, b, ((q * 3).toInt() / 5f).coerceIn(0f, 1f)).toArgb() }, w, hh) }
    Column(m.tap(R20, give = .96f) { h.performHapticFeedback(HapticFeedbackType.LongPress); tap() }.background(a).border(if (on) 3.dp else 1.dp, if (on) Hue.btn else Hue.line, R20).semantics(true) { selected = on; role = Role.Checkbox }.padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(CELL * 78), Alignment.Center) { Canvas(Modifier.matchParentSize()) { drawImage(glow, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None) }; HullPic(x.hull, Modifier.padding(top = 8.dp).size(84.dp, 108.dp)); if (on) Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(26.dp).clip(R16).background(Hue.btn), Alignment.Center) { Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = Hue.onBtn) } }
        Txt(x.label, T.h2, Hue.ink, Modifier.padding(horizontal = 8.dp), align = TextAlign.Center); Txt(x.why, T.body, Hue.ink, Modifier.padding(horizontal = 8.dp), align = TextAlign.Center); Txt(x.about, T.small, Hue.ink.copy(alpha = .78f), Modifier.padding(horizontal = 8.dp, vertical = 2.dp), align = TextAlign.Center) } }

/** One version as a small drawing of its first page. */
@Composable private fun EditionPick(x: Edition, on: Boolean, tap: () -> Unit) { val (what, long) = when (x) { Edition.PICO -> "A sheet of paper" to "20 seconds a day"; Edition.LITE -> "Tells you what helps" to "One minute a day"; Edition.CORE -> "The whole ship" to "A few minutes a day"; Edition.ACE -> "Everything open" to "As long as you like" }
    Row(Modifier.fillMaxWidth().tap(R20, give = .97f, onClick = tap).background(if (on) lerp(Hue.card, Hue.btn, .12f) else Hue.card).border(if (on) 3.dp else 1.dp, if (on) Hue.btn else Hue.line, R20).semantics(true) { selected = on; role = Role.RadioButton }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { FirstPage(x); Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(x.label, T.h1, Hue.ink, raw = true); Txt(what, T.h3, Hue.ink); Txt(long, T.body, Hue.dim); if (x == Edition.CORE) Txt("The usual choice", T.h3, Cat.FIN.let { Color(it.lit) }) }; Box(Modifier.size(28.dp).clip(R16).background(if (on) Hue.btn else Hue.sunk), Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = Hue.onBtn) } } }
@Composable private fun FirstPage(x: Edition) { val moon = remember { pixelPicture(world(World.MOON, 16), 16, 16) }; Canvas(Modifier.size(CELL * 46, CELL * 58).background(if (x == Edition.PICO) Color.Black else Hue.page).border(1.dp, Hue.line)) { val g = grid(); fun bar(a: Int, b: Int, w: Int, h: Int, c: Color) = drawRect(c, Offset(a * g, b * g), Size(w * g, h * g))
        fun pic(a: Int, b: Int) = drawImage(moon, dstOffset = IntOffset((a * g).toInt(), (b * g).toInt()), dstSize = IntSize((16 * g).toInt(), (16 * g).toInt()), filterQuality = FilterQuality.None)
        fun path(y: Int, c: Color, k: Int) { for (i in 0 until 38) bar(4 + i, y + (sin((i + k * 7) / 5.0) * 4).roundToInt(), 1, 1, c) }
        when (x) { Edition.PICO -> for (i in 0..5) { bar(4, 6 + i * 8, 15, 2, Color.White); if (i != 1) bar(32, 6 + i * 8, 10, 2, Color.White); bar(4, 10 + i * 8, 38, 1, Hue.line) }
            Edition.LITE -> { bar(4, 6, 24, 3, Hue.ink); bar(4, 12, 32, 1, Hue.dim); pic(26, 16); bar(4, 24, 18, 1, Hue.dim); bar(4, 35, 38, 8, Hue.levels[6]); bar(4, 48, 28, 1, Hue.dim); bar(4, 52, 34, 1, Hue.dim) }
            Edition.CORE -> { pic(25, 4); bar(4, 5, 16, 3, Hue.ink); bar(0, 23, 46, 1, Hue.line); listOf(3, 1, 0, 5).forEachIndexed { k, i -> path(33, Hue.areas[i], k) }; listOf(0, 1, 2, 3).forEach { bar(5 + it * 10, 46, 6, 6, Hue.areas[it]); bar(7 + it * 10, 48, 2, 2, Hue.page) } }
            Edition.ACE -> for (r in 0..3) for (k in 0..1) { bar(3 + k * 21, 3 + r * 14, 19, 12, Hue.sunk); val c = Hue.areas[(r * 2 + k) % 7]; if ((r + k) % 2 == 0) for (i in 0..14) bar(5 + k * 21 + i, 9 + r * 14 + (sin((i + r * 3) / 2.0) * 3).roundToInt(), 1, 1, c) else for (i in 0..3) bar(5 + k * 21 + i * 4, 13 + r * 14 - 2 * i, 3, 1 + 2 * i, c) } } } }

/** One part of life, as wide as the screen, with a tick that says whether it is in. */
@Composable private fun Part(c: Cat, on: Boolean, flip: () -> Unit) { val h = LocalHapticFeedback.current; val (a, b) = plainly(c); val k = Color(c.lit); Row(Modifier.fillMaxWidth().tap(R20, give = .97f) { h.performHapticFeedback(HapticFeedbackType.LongPress); flip() }.background(if (on) Hue.sunk else Hue.card).border(if (on) 2.dp else 1.dp, if (on) Hue.btn else Hue.line, R20).semantics { selected = on; role = Role.Checkbox }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(42.dp).clip(R16).background(if (on) k else Hue.sunk), Alignment.Center) { Icon(c.icon, null, Modifier.size(24.dp), tint = if (on) Hue.onArea else Hue.dim) }
    Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(a, T.h3, Hue.ink); Txt(b, T.small, Hue.dim) }; Box(Modifier.size(28.dp).clip(R16).background(if (on) Hue.btn else Hue.sunk), Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = Hue.onBtn) } } }

@Composable private fun Say1(t: String, s: String) { Txt(t, T.huge, m = Modifier.rise().semantics { heading() }); Txt(s, T.body, Hue.dim, Modifier.padding(bottom = 6.dp).rise()) }

val STARTERS = listOf("Read 10 pages", "Stretch", "Meditate", "Journal", "Make the bed", "No sugar", "Cold shower", "Plan tomorrow", "Floss", "Tidy room")
/** Every goal of the chosen categories, one category at a time. done: categories already ticked off. */
@Composable fun GoalPicker(cats: List<Cat>, get: (GoalDef) -> Double?, set: (GoalDef, Double?) -> Unit, habits: List<String>, habit: (String) -> Unit, done: Set<Cat>, exact: ((GoalDef) -> Unit)? = null, waiting: (Cat) -> Boolean = { false }, finish: (Cat) -> Unit) { val plain = LocalPlain.current; val l = cats.filter { c -> c == Cat.HABITS || EVERYDAY.any { it.cat == c } }; var open by rememberSaveable { mutableStateOf(l.firstOrNull { it !in done }?.name ?: "") }; var pops by remember { mutableStateOf(mapOf<Cat, Int>()) }; val see = remember { Cat.entries.associateWith { androidx.compose.foundation.relocation.BringIntoViewRequester() } }; var jump by remember { mutableStateOf<Cat?>(null) }; val tall = with(androidx.compose.ui.platform.LocalDensity.current) { 460.dp.toPx() }
    // the page got shorter above the next category, so it is brought back into view once both have moved
    LaunchedEffect(jump) { jump?.let { delay(420); see.getValue(it).bringIntoView(Rect(0f, -40f, 1f, tall)); jump = null } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { l.forEach { c -> val gs = EVERYDAY.filter { it.cat == c && (!plain || inLite(it, get(it))) }; val o = open == c.name; val ok = c in done; val n = if (c == Cat.HABITS) habits.size else gs.count { get(it) != null }; Panel(Modifier.bringIntoViewRequester(see.getValue(c)).burst(pops[c] ?: 0, c.c), pad = 0.dp, rise = false) {
        Row(Modifier.fillMaxWidth().tap(R28, give = .98f) { open = if (o) "" else c.name }.semantics { role = Role.Button; spokenState = if (o) "Open" else "Closed" }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(BLOB).background(c.c), Alignment.Center) { Icon(if (ok) Icons.Rounded.Check else c.icon, null, Modifier.pop(ok).size(27.dp), tint = onto(c.c)) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c.label, T.h2); Txt(if (c == Cat.HABITS) (if (n == 1) "1 habit picked" else "$n habits picked") else "$n of ${gs.size} goals set", T.small, if (ok) tone(5).text else pal.dim) }; Icon(if (o) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = pal.go) }
        AnimatedVisibility(o, enter = expandVertically(spring(.85f, 320f)) + fadeIn(), exit = shrinkVertically(tween(200)) + fadeOut()) { Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
            if (c == Cat.HABITS) { Txt("Two or three is plenty to start with. Rename them or add your own under Habits.", T.small, pal.dim); @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (STARTERS + habits).distinct().forEach { x -> Pill(x, x in habits, c.c) { habit(x) } } } }
            else gs.forEach { g -> val v = get(g); Column { GoalSlide(g, v, g.label, exact?.let { f -> { f(g) } }) { set(g, it) }; if (g.preset == null) Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (v == null) "Optional. Leave it and it isn't scored." else "Optional", T.small, pal.dim, Modifier.weight(1f)); if (v != null) Box(Modifier.tap(BLOB, give = .9f) { set(g, null) }.background(pal.sunk).padding(horizontal = 12.dp, vertical = 8.dp)) { Txt("Leave out", T.small, pal.dim) } } } }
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
@Composable fun SampleStrip(back: () -> Unit) { val t = loop(1600, 0f, gap = 20); val low = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480; val h = LocalHapticFeedback.current; val a = Old.cB3261E; val b = Old.cCF3339; LightBars()
    Row(Modifier.fillMaxWidth().background(a).drawBehind { val w = 26.dp.toPx(); clipRect { var x = -size.height - 2 * w + t.value * 2 * w; while (x < size.width) { drawPath(Path().apply { moveTo(x, size.height); lineTo(x + size.height, 0f); lineTo(x + size.height + w, 0f); lineTo(x + w, size.height); close() }, b); x += 2 * w } } }.clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); back() }.semantics(true) { role = Role.Button }.statusBarsPadding().padding(horizontal = 16.dp, vertical = if (low) 6.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) { val z = loop(1100, 0f); Icon(Icons.Rounded.Visibility, null, Modifier.size(if (low) 26.dp else 38.dp), tint = Color.White); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("You're viewing sample data", if (low) T.h3 else T.h2, Color.White, max = 2); Txt("Tap here to turn back", T.h3, Color.White, max = 1) }
        Box(Modifier.size(if (low) 34.dp else 46.dp).graphicsLayer { translationX = -4.dp.toPx() * abs(sin(z.value * 3.1416f)) }.clip(BLOB).background(Color.White), Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.Undo, null, tint = a) } } }

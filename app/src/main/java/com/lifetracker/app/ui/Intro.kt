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

private val DARK = Color(0xFF15182B)
private class Step(val id: String, val c: Color, val c2: Color, val deco: Deco)

/** Seven short pages: language, name, version, colours, categories, one practice day and a yes. Everything else explains itself when you get there (Hint). Someone who already has data sees the same pages filled in, and can skip. */
@Composable fun Intro(store: Store, finish: () -> Unit) { val again = store.onboarded; val today = store.today; val c = LocalContext.current; val scope = rememberCoroutineScope(); val focus = androidx.compose.ui.platform.LocalFocusManager.current; val h = LocalHapticFeedback.current; val calm = LocalCalm.current
    var name by rememberSaveable { mutableStateOf(store.data.name.ifEmpty { store.pref("name") }) }; var off by remember { mutableStateOf(if (again) Cat.entries.filter { !store.data.on(it) }.toSet() else Cat.entries.filter { it != Cat.MOOD && it != Cat.HEALTH }.toSet()) }; var feats by rememberSaveable { mutableStateOf(store.data.featsOn) }; var goals by remember { mutableStateOf(mapOf<String, Double?>()) }; var habits by remember { mutableStateOf(listOf<String>()) }; var ex by remember { mutableStateOf<GoalDef?>(null) }
    var at by rememberSaveable { mutableIntStateOf(0) }; var dir by remember { mutableIntStateOf(1) }; var msg by remember { mutableStateOf("") }; var party by remember { mutableIntStateOf(0) }; var later by rememberSaveable { mutableIntStateOf(0) }; var copy by rememberSaveable { mutableStateOf(true) }; val lang = store.pref("lang"); var coin by rememberSaveable(lang) { mutableStateOf(if (again) store.pref("coin").ifEmpty { "RON" } else coinHere(c, lang).code) }; val on = Cat.entries.filter { it !in off }
    val edition = store.edition; val lite = edition.plain; val pico = edition == Edition.PICO; val steps = remember(again, edition) { listOfNotNull(Step("lang", Color(0xFF2B3A55), DARK, Deco.STARS), Step("pet", Color(0xFFB4532A), DARK, Deco.LINES), Step("name", Color(0xFF7A2FB8), DARK, Deco.LINES), Step("version", Color(0xFF0B7A6B), Color(0xFF04312B), Deco.LINES), if (lite || pico) null else Step("look", Color(0xFF34406B), Color(0xFF151A33), Deco.STARS), Step("cats", Color(0xFF1B58C9), Color(0xFF0B1F4F), Deco.LINES),
        if (pico) null else if (lite) Step("litehow", YES, Color(0xFF06452A), Deco.NONE) else Step("try", Color(0xFFB85C00), Color(0xFF5A1E00), Deco.BUBBLES)) +
        (if (!again && lite && !pico && today >= LOCK) listOf(Step("goals", YES, DARK, Deco.LINES), Step("perms", Color(0xFF1B58C9), DARK, Deco.STARS)) else emptyList()) + Step("ready", YES, DARK, Deco.RAYS) }; val s = steps[at.coerceIn(steps.indices)]
    fun go(d: Int) { focus.clearFocus(); msg = ""; dir = if (d < 0) -1 else 1; at = (at + d).coerceIn(steps.indices) }
    fun end() { val offs = Cat.entries.associate { "off_${it.name}" to if (it in off) 1.0 else 0.0 }
        if (again) store.edit { a -> a.copy(nums = a.nums + offs + ("feats_off" to if (feats) 0.0 else 1.0)) } else { val start = max(today, LOCK); store.edit { a -> a.copy(start = start, balanceDate = start, nums = a.nums + offs + ("feats_off" to if (feats) 0.0 else 1.0) + (if (lite) mapOf("easy" to 1.0) else emptyMap()), goals = a.goals + goals.mapValues { listOf(Change(BASE, it.value)) }, habitNames = if (Cat.HABITS in on) habits.mapIndexed { i, n -> NameChange(today, i, n) } else emptyList()) }; store.setPref("featsAsk", "1"); if (!lite) { askTips(store); store.setPref("first", "1") }; store.finishOnboarding() }
        if (!again || coin != store.pref("coin").ifEmpty { "RON" }) store.setCoin(coin); store.setName(name); if (!again && SafeCopy.works) store.setShelf(copy); if (today < LOCK) store.mark("early"); if (later > 0) store.mark("later"); finish() }
    val inp = rememberOpener({ msg = it }) { t, _ -> store.restore(t); finish() }
    LightBars(); androidx.activity.compose.BackHandler(at > 0) { go(-1) }
    val a by animateColorAsState(s.c, tween(450), label = ""); val b by animateColorAsState(s.c2, tween(450), label = ""); val t by loop(16000, .2f, 1f)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(a, b))).drawBehind { deco(s.deco, t) }, Alignment.TopCenter) { CompositionLocalProvider(LocalContentColor provides Color.White) { Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth().systemBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { if (at > 0) { RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Color.White.copy(alpha = .2f), Color.White, 44.dp) { go(-1) }; Spacer(Modifier.width(12.dp)) }
            Row(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { steps.indices.forEach { i -> val f by animateFloatAsState(if (i <= at) 1f else 0f, spring(.8f, 260f), label = ""); Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(Color.White.copy(alpha = .25f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(CircleShape).background(Color.White)) } } }
            if (again && at > 0) { Spacer(Modifier.width(12.dp)); Box(Modifier.tap(CircleShape, give = .9f) { finish() }.background(Color.White.copy(alpha = .2f)).padding(horizontal = 16.dp, vertical = 11.dp)) { Txt("Skip", T.h3) } } }
        AnimatedContent(at, Modifier.weight(1f), transitionSpec = { if (calm) fadeIn() togetherWith fadeOut() else { val sp = spring<IntOffset>(.78f, 320f); (slideInHorizontally(sp) { it * dir } + fadeIn()) togetherWith (slideOutHorizontally(sp) { -it * dir / 2 } + scaleOut(tween(200), .88f) + fadeOut(tween(180))) } }, label = "") { k -> Column(Modifier.fillMaxSize().padding(bottom = 10.dp).verticalScroll(rememberScrollState()).padding(vertical = 10.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) { when (steps[k].id) {
            "lang" -> Languages(store) { go(1) }
            "ready" -> { Ready(later) { later++ }; if (!again && SafeCopy.works) Panel(pad = 14.dp) { Toggle("A copy every day", copy, sub = "In ${SafeCopy.PLACE}, on this phone. If something breaks, nothing is lost.", icon = Icons.Rounded.VerifiedUser) { copy = it } } }
            "pet" -> { Say1("Who keeps you company?", "One of them will be around in the app. You can swap them any time in Settings."); PetPick(null, store); Panel(pad = 14.dp) { Txt(store.pet.voice.hello, T.h3) } }
            "name" -> { Say1("What should I call you?", "It makes the good days sound better."); CompositionLocalProvider(LocalPet provides store.pet) { Hello(name.trim()) }; Panel(pad = 14.dp) { Field(name, "Your first name") { name = it.take(20).replace("\n", "") }; Txt(if (name.isBlank()) "You can leave it empty and change it any time in Settings." else "Nice to meet you, ${name.trim()}.", T.small, pal.dim, Modifier.padding(top = 8.dp)) }; if (!again) Row(Modifier.align(Alignment.CenterHorizontally).tap(CircleShape, give = .94f) { inp.file() }.background(Color.White.copy(alpha = .16f)).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.SettingsBackupRestore, null, Modifier.size(20.dp)); Txt("I have a backup", T.h3, m = Modifier.padding(start = 8.dp)) } }
            "version" -> { Say1("Which one is for you?", "They share the same data. Switch any time, at the top of Settings."); CompositionLocalProvider(LocalContentColor provides pal.ink) { VersionChoice(edition) { store.choose(it) } } }
            "look" -> { Say1("Pick your colours", "Every one comes in light and dark. You can change it any time in Settings."); CompositionLocalProvider(LocalContentColor provides pal.ink) { LookPicker(store) } }
            "litehow" -> CompositionLocalProvider(LocalContentColor provides Color.White) { LiteHow() }
            "try" -> TryDay { party++ }
            "cats" -> { Say1(if (again) "What do you want to follow?" else "Start with two", if (again) "Hide what isn't for you. You can change this any time in Settings." else "Two parts of life are plenty for the first days. The app offers the others when you're ready, or tap them now."); Panel(pad = 12.dp) { CatPicker({ it !in off }) { k1 -> if (k1 in off) off = off - k1 else if (on.size > 1) off = off + k1 else msg = "Keep at least one." } }; if (Cat.FIN in on) CompositionLocalProvider(LocalContentColor provides pal.ink) { CoinAsk(coin) { coin = it } }; Txt(if (on.size == 7) "All seven" else "${on.size} of 7 chosen", T.h3); if (on.size < 7 && !again) Pill("I want all seven", icon = Icons.Rounded.DoneAll) { off = emptySet() }; if (!lite) Panel(pad = 14.dp) { Toggle("Achievements", feats, Color(0xFF8B3FD6), sub = "Small jokes for real progress. The rarest stay a mystery.", icon = Icons.Rounded.EmojiEvents) { feats = it } } }
            "goals" -> { Say1("Pick your goals", if (lite) "Choose what feels doable. These are starting points, not medical advice." else "Slide to what feels doable. These are starting points, not medical advice."); GoalPicker(on, { g -> if (g.key in goals) goals[g.key] else g.preset }, { g, v -> goals = goals + (g.key to v) }, habits, { n -> habits = if (n in habits) habits - n else habits + n }, emptySet(), { ex = it }) {}; ex?.let { g -> GoalExact(g, if (g.key in goals) goals[g.key] else g.preset, { ex = null }) { v -> goals = goals + (g.key to v); ex = null } } }
            else -> { Say1(called("Let the phone help", name.trim()), "Both are optional."); AskNotes(); AskPhone(store) { msg = it }; Txt("Everything stays on this phone, unless you connect your own computer.", T.small) } } } }
        if (msg.isNotEmpty()) Txt(msg, T.h3, m = Modifier.padding(vertical = 6.dp))
        when { s.id == "lang" -> {}
            s.id == "ready" -> { SlideTo(if (again) "Slide to finish" else if (today < LOCK) "Slide to say yes" else "Slide to start", c = YES, track = Color.White.copy(alpha = .22f), icon = Icons.Rounded.RocketLaunch) { h.performHapticFeedback(HapticFeedbackType.LongPress); end() }; Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).tap(CircleShape, give = .94f) { later++; h.performHapticFeedback(HapticFeedbackType.LongPress) }.background(Color.White.copy(alpha = .16f)).padding(horizontal = 12.dp, vertical = 8.dp), Alignment.Center) { Txt("Maybe tomorrow", T.h3, align = TextAlign.Center) } }
            else -> BigButton("Next", Color.White, androidx.compose.ui.graphics.lerp(s.c, Color.Black, .15f), icon = Icons.AutoMirrored.Rounded.ArrowForward) { go(1) } } } }; if (party > 0 && !lite) Confetti(party) } }

@Composable private fun Say1(t: String, s: String) { Txt(t, T.huge, m = Modifier.rise()); Txt(s, T.h3, m = Modifier.padding(bottom = 6.dp).rise()) }

/** Both names in their own language, so nobody has to read the other one. */
@Composable private fun Languages(store: Store, next: () -> Unit) { val now = store.pref("lang").ifEmpty { "en" }; val h = LocalHapticFeedback.current; Icon(Icons.Rounded.Translate, null, Modifier.pop().size(64.dp)); Txt("Choose your language", T.huge, raw = true); Txt("Alege limba", T.h1, Color.White.copy(alpha = .75f), raw = true); Spacer(Modifier.height(8.dp))
    listOf(Triple("en", "English", "Hello"), Triple("ro", "Română", "Salut")).forEach { (k, n, hi) -> val on = k == now; Row(Modifier.rise().fillMaxWidth().tap(R28, give = .95f) { h.performHapticFeedback(HapticFeedbackType.LongPress); if (store.pref("lang") != k) store.setPref("lang", k); next() }.background(if (on) Color.White else Color.White.copy(alpha = .16f)).semantics { selected = on; role = Role.RadioButton }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) { val f = if (on) DARK else Color.White; Flag(k == "ro"); Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(n, T.h1, f, raw = true); Txt(hi, T.h3, f.copy(alpha = .7f), raw = true) }; Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = f) } } }
@Composable private fun Flag(ro: Boolean) = Canvas(Modifier.size(58.dp).clip(CircleShape)) { val w = size.width; val hh = size.height; if (ro) listOf(Color(0xFF002B7F), Color(0xFFFCD116), Color(0xFFCE1126)).forEachIndexed { i, c -> drawRect(c, Offset(w * i / 3, 0f), Size(w / 3 + 1, hh)) }
    else { drawRect(Color(0xFF012169)); for ((k, c) in listOf(.2f to Color.White, .08f to Color(0xFFC8102E))) { drawLine(c, Offset.Zero, Offset(w, hh), w * k); drawLine(c, Offset(w, 0f), Offset(0f, hh), w * k) }; for ((k, c) in listOf(.34f to Color.White, .2f to Color(0xFFC8102E))) { drawLine(c, Offset(w / 2, 0f), Offset(w / 2, hh), w * k); drawLine(c, Offset(0f, hh / 2), Offset(w, hh / 2), w * k) } } }

private val LATER = listOf("", "Tomorrow-you says: do it today.", "Tomorrow-you is getting annoyed.", "Fine. But the slider isn't going anywhere.")
@Composable private fun Ready(later: Int, @Suppress("UNUSED_PARAMETER") f: () -> Unit) { val z = loop(2600, 0f); Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(170.dp).graphicsLayer { val k = 1 + .05f * sin(z.value * 6.2832f); scaleX = k; scaleY = k }, Alignment.Center) { Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.White.copy(alpha = .14f))); Box(Modifier.size(124.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(Icons.Rounded.RocketLaunch, null, Modifier.pop().size(74.dp), tint = YES) } }
    Spacer(Modifier.height(26.dp)); Txt("Are you ready to transform your life?", T.giant.copy(fontSize = 46.sp, lineHeight = 48.sp), m = Modifier.rise(), align = TextAlign.Center); Txt(if (later == 0) "One minute a day. That's the whole trick." else LATER[min(later, LATER.lastIndex)], T.h2.copy(fontWeight = FontWeight.SemiBold), m = Modifier.padding(top = 16.dp).pop(later), align = TextAlign.Center) } }

// ---------- how it works ----------
/** A small copy of the bottom bar. */
@Composable private fun MiniBar(sel: Int, beat: Boolean, tap: (Int) -> Unit) { val z = loop(1300, .5f); Row(Modifier.fillMaxWidth().clip(CircleShape).background(pal.card).padding(6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { PLACES.forEachIndexed { i, p -> if (i == 2) Box(Modifier.size(58.dp), Alignment.Center) { if (beat) Box(Modifier.size(56.dp).graphicsLayer { val k = z.value; scaleX = 1 + .5f * k; scaleY = scaleX; alpha = .5f * (1 - k) }.clip(CircleShape).background(YES)); Box(Modifier.size(56.dp).tap(CircleShape, give = .84f) { tap(2) }.background(if (sel == 2 || beat) YES else pal.btn).semantics { spoken = "Log today"; role = Role.Button }, Alignment.Center) { Icon(Icons.Rounded.Add, null, Modifier.size(34.dp), tint = Color.White) } }
    else { val on = sel == i; Column(Modifier.weight(1f).tap(CircleShape, give = .88f) { tap(i) }.background(if (on) pal.btn.copy(alpha = .16f) else Color.Transparent).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(p.i, null, tint = if (on) pal.go else pal.dim); Txt(p.n, T.tiny, if (on) pal.go else pal.dim, max = 1) } } } } }
private class Place(val n: String, val i: ImageVector)
private val PLACES = listOf(Place("Home", Icons.Rounded.Home), Place("Moonshot", Icons.Rounded.RocketLaunch), Place("Log today", Icons.Rounded.Add), Place("Trends", Icons.Rounded.Insights), Place("You", Icons.Rounded.AccountCircle))

/** One practice day. Three values go in, and the score reacts to each. Nothing of it is saved. */
@Composable private fun TryDay(party: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }; val v = remember { mutableStateMapOf<Int, Double>() }; val live = remember { mutableStateMapOf<Int, Double>() }
    fun at(k: Int) = live[k] ?: v[k]
    val parts = listOfNotNull(at(0)?.let { (it / 8 * 100).coerceAtMost(100.0) }, at(1)?.let { it * 10 }, at(2)?.let { (it / 2500 * 100).coerceAtMost(100.0) }); val s = if (parts.isEmpty()) NA else parts.average(); val lv = Level.score(s); val done = v.size == 3
    Say1(if (!open) "Try it once" else if (done) "That's a whole day" else "Slide what you know", if (!open) "The round plus is where every day goes in. Tap it." else if (done) "About a minute, once a day. Blank fields never count against you." else "Watch the score. This is only practice.")
    AnimatedVisibility(open, enter = expandVertically(spring(.7f, 260f)) + fadeIn()) { Panel {
        Row(verticalAlignment = Alignment.CenterVertically) { Ring(if (s.ok) s / 100 else 0.0, if (lv > 0) tone(lv).fill else pal.line, 96.dp, w = 10.dp) { Count(s, T.huge) }; Column(Modifier.padding(start = 16.dp)) { Icon(if (s.ok) faceOf(s / 100) else Icons.Rounded.SentimentNeutral, null, Modifier.pop(lv).size(34.dp), tint = if (lv > 0) tone(lv).text else pal.dim); Txt("Life Score", T.h1); Txt(if (lv > 0) LEVEL_NAMES[lv] else "0 to 100", T.h3, if (lv > 0) tone(lv).text else pal.dim) } }
        listOf(TryRow("Sleep", Cat.HEALTH, Icons.Rounded.Bedtime, 12.0, .25, 7.0) { Fmt.dur(it) }, TryRow("Mood", Cat.MOOD, Icons.Rounded.Mood, 10.0, 1.0, 5.0) { "Mood ${Fmt.n0(it)}" }, TryRow("Water", Cat.NUTR, Icons.Rounded.WaterDrop, 3000.0, 100.0, 1000.0) { "${Fmt.n0(it)} ml" }).forEachIndexed { k, r ->
            Row(Modifier.padding(top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(r.name, T.h3, m = Modifier.weight(1f)); Txt(at(k)?.let(r.say) ?: "–", T.h3, if (at(k) == null) pal.dim else pal.ink) }
            Slide(v[k], if (k == 1) 1.0 else 0.0, r.to, r.step, r.c.c, icon = r.icon, ghost = r.ghost, label = r.name, say = r.say, onLive = { x -> if (x == null) live.remove(k) else live[k] = x }) { x -> val was = v.size; v[k] = x; live.remove(k); if (was == 2 && v.size == 3) party() } }
    } }
    if (!open) MiniBar(2, true) { open = true }
}
private class TryRow(val name: String, val c: Cat, val icon: ImageVector, val to: Double, val step: Double, val ghost: Double, val say: (Double) -> String)

// ---------- goals ----------
val STARTERS = listOf("Read 10 pages", "Stretch", "Meditate", "Journal", "Make the bed", "No sugar", "Cold shower", "Plan tomorrow", "Floss", "Tidy room")
/** Every goal of the chosen categories, one category at a time. done: categories already ticked off. */
@Composable fun GoalPicker(cats: List<Cat>, get: (GoalDef) -> Double?, set: (GoalDef, Double?) -> Unit, habits: List<String>, habit: (String) -> Unit, done: Set<Cat>, exact: ((GoalDef) -> Unit)? = null, waiting: (Cat) -> Boolean = { false }, finish: (Cat) -> Unit) { val plain = LocalPlain.current; val l = cats.filter { c -> c == Cat.HABITS || EVERYDAY.any { it.cat == c } }; var open by rememberSaveable { mutableStateOf(l.firstOrNull { it !in done }?.name ?: "") }; var pops by remember { mutableStateOf(mapOf<Cat, Int>()) }; val see = remember { Cat.entries.associateWith { androidx.compose.foundation.relocation.BringIntoViewRequester() } }; var jump by remember { mutableStateOf<Cat?>(null) }; val tall = with(androidx.compose.ui.platform.LocalDensity.current) { 460.dp.toPx() }
    // the page got shorter above the next category, so it is brought back into view once both have moved
    LaunchedEffect(jump) { jump?.let { delay(420); see.getValue(it).bringIntoView(Rect(0f, -40f, 1f, tall)); jump = null } }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { l.forEach { c -> val gs = EVERYDAY.filter { it.cat == c && (!plain || inLite(it, get(it))) }; val o = open == c.name; val ok = c in done; val n = if (c == Cat.HABITS) habits.size else gs.count { get(it) != null }; Panel(Modifier.bringIntoViewRequester(see.getValue(c)).burst(pops[c] ?: 0, c.c), pad = 0.dp, rise = false) {
        Row(Modifier.fillMaxWidth().tap(R28, give = .98f) { open = if (o) "" else c.name }.semantics { role = Role.Button; spokenState = if (o) "Open" else "Closed" }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(CircleShape).background(c.c), Alignment.Center) { Icon(if (ok) Icons.Rounded.Check else c.icon, null, Modifier.pop(ok).size(27.dp), tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c.label, T.h2); Txt(if (c == Cat.HABITS) (if (n == 1) "1 habit picked" else "$n habits picked") else "$n of ${gs.size} goals set", T.small, if (ok) tone(5).text else pal.dim) }; Icon(if (o) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = pal.go) }
        AnimatedVisibility(o, enter = expandVertically(spring(.85f, 320f)) + fadeIn(), exit = shrinkVertically(tween(200)) + fadeOut()) { Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
            if (c == Cat.HABITS) { Txt("Two or three is plenty to start with. Rename them or add your own under Habits.", T.small, pal.dim); @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (STARTERS + habits).distinct().forEach { x -> Pill(x, x in habits, c.c) { habit(x) } } } }
            else gs.forEach { g -> val v = get(g); Column { GoalSlide(g, v, g.label, exact?.let { f -> { f(g) } }) { set(g, it) }; if (g.preset == null) Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (v == null) "Optional. Leave it and it isn't scored." else "Optional", T.small, pal.dim, Modifier.weight(1f)); if (v != null) Box(Modifier.tap(CircleShape, give = .9f) { set(g, null) }.background(pal.sunk).padding(horizontal = 12.dp, vertical = 7.dp)) { Txt("Leave out", T.small, pal.dim) } } } }
            val next = l.firstOrNull { it != c && it !in done && l.indexOf(it) > l.indexOf(c) } ?: l.firstOrNull { it != c && it !in done }; BigButton(if (waiting(c)) (if (next == null) "Apply" else "Apply. Next: ${next.label}") else if (next == null) "Done" else "Good. Next: ${next.label}", c.c, icon = Icons.Rounded.Check) { pops = pops + (c to (pops[c] ?: 0) + 1); finish(c); open = next?.name ?: ""; jump = next } } } } } } }

/** On the waiting page: every goal, saved when you press Apply, with a small party when the last category is done. */
@Composable fun GoalRoom(ctx: Ctx) { val st = ctx.store; val done = st.pref("goalsdone").split(",").mapNotNull { n -> Cat.entries.firstOrNull { it.name == n } }.toSet(); val need = ctx.cats.filter { c -> c == Cat.HABITS || EVERYDAY.any { it.cat == c } }; val k = need.count { it in done }; var ex by remember { mutableStateOf<GoalDef?>(null) }; val names = (0 until HABIT_SLOTS).map { ctx.data.habitName(it, LOCK) }
    // nothing is logged yet, so a goal simply replaces the one before it
    fun put(g: GoalDef, v: Double?) = Pending.put("goal:${g.key}", v, ctx.data.goal(g.key, LOCK)) { st.edit { a -> a.copy(goals = a.goals + (g.key to listOf(Change(BASE, v)))) } }
    fun of(c: Cat): (String) -> Boolean = { k -> GOALS.any { it.cat == c && k == "goal:${it.key}" } }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Panel { Row(verticalAlignment = Alignment.CenterVertically) { Ring(if (need.isEmpty()) 1.0 else k.toDouble() / need.size, YES, 76.dp, w = 8.dp) { if (k == need.size) Icon(Icons.Rounded.Check, null, Modifier.pop().size(36.dp), tint = tone(5).text) else Txt("$k/${need.size}", T.h2) }; Column(Modifier.weight(1f).padding(start = 14.dp)) { Txt(if (k == need.size) "Goals locked in" else "Pick your goals", T.h1); Txt(if (k == need.size) "Change them here any time before the day comes." else "What does a good day look like in 2027? One category at a time.", T.small, pal.dim) } } }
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

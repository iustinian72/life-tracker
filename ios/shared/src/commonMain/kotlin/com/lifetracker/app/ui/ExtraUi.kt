// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlin.math.*

@Composable fun LinkRow(t: String, s: String, i: ImageVector, c: Color, art: (@Composable () -> Unit)? = null, f: () -> Unit) = Row(Modifier.fillMaxWidth().tap(R20, give = .97f, onClick = f).padding(10.dp), verticalAlignment = Alignment.CenterVertically) { if (art != null) art() else Box(Modifier.size(46.dp).clip(CircleShape).background(c), Alignment.Center) { Icon(i, null, tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Txt(t, T.h2); if (s.isNotEmpty()) Txt(s, T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }

// ---------- Home, the way you want it ----------
val HOME = listOf("map" to "Score map", "now" to "Slide to log", "quick" to "Quick add", "dare" to "Challenge of the day", "feat" to "Next achievement", "brief" to "In short", "alerts" to "Alerts", "boost" to "Biggest wins left", "rewind" to "Rewind", "memory" to "On this day", "study" to "Study of the day", "more" to "Advanced")
fun Ctx.home(k: String) = k !in store.pref("homeOff").split(",")
@Composable fun EditHome(ctx: Ctx) { var o by remember { mutableStateOf(false) }; BigButton("Edit Home", pal.card, pal.ink, icon = Icons.Rounded.DashboardCustomize) { o = true }
    if (o) Sheet("Edit Home", { o = false }) { Txt("Choose what you see. Nothing is lost when you hide a card.", T.small, pal.dim); HOME.forEach { (k, t) -> Toggle(t, ctx.home(k), icon = null) { on -> val off = ctx.store.pref("homeOff").split(",").filter { it.isNotEmpty() }.toSet(); ctx.store.setPref("homeOff", (if (on) off - k else off + k).joinToString(",")) } }; BigButton("Done", icon = Icons.Rounded.Check) { o = false } } }

@Composable fun DareCard(ctx: Ctx) { val key = "${ctx.today}:"; val skip = ctx.store.pref("dare").takeIf { it.startsWith(key) }?.removePrefix(key)?.toIntOrNull() ?: 0; val d = dareFor(ctx.today, ctx.cats, skip); val done = ctx.today in ctx.data.dares; val n = ctx.data.dares.size; val c = d.cat?.c ?: pal.btn; var sparks by remember { mutableIntStateOf(0) }; val h = LocalHapticFeedback.current; val turn by animateFloatAsState(skip * 360f, spring(.6f, 180f), label = ""); val bg by animateColorAsState(if (done) c else pal.card, label = ""); val on = if (done) Color.White else pal.ink
    Row(Modifier.rise().burst(sparks, c).fillMaxWidth().tap(R28, give = .97f) { h.performHapticFeedback(HapticFeedbackType.LongPress); if (!done) sparks++; ctx.store.edit { it.dared(ctx.today, !done) } }.background(bg).semantics { role = Role.Checkbox; selected = done }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Casino, null, Modifier.graphicsLayer { rotationZ = turn }.pop(done).size(34.dp), tint = if (done) Color.White else c)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(if (done) "Done. $n so far" else "Challenge of the day", T.small, if (done) Color.White else pal.dim); AnimatedContent(d.text, transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) }, label = "") { Txt(it, T.h3, on) } }
        if (!done) RoundBtn(Icons.Rounded.Refresh, "Another challenge", pal.sunk, size = 44.dp) { ctx.store.setPref("dare", key + (skip + 1)) } } }

@Composable fun MemoryCard(ctx: Ctx) { val m = remember(ctx.snap) { memoryOf(ctx.e) } ?: return; Panel(pad = 14.dp, onClick = { ctx.nav.go(Page.Log(m.day)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.AutoStories, Cat.MOOD.mark, 42.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("${m.ago}, ${Fmt.dm(m.day)}", T.small, pal.dim); Txt(m.note.ifEmpty { "You were at ${Fmt.n0(m.score)}" + ctx.e[S.LIFE][ctx.e.li].let { v -> if (v.ok) ". Now it's ${Fmt.n0(v)}." else "." } }, T.h3, max = 3, raw = m.note.isNotEmpty()) }; if (m.note.isNotEmpty() && m.score.ok) LevelTag(Fmt.n0(m.score), Level.score(m.score, ctx.e.target(null))) } } }

// ---------- questions and their answers ----------
fun LazyListScope.curiosity(ctx: Ctx, go: (String) -> Unit) { val days = ctx.e.daysLogged; val (n, k) = observations(ctx.e)
    item { Panel(color = Cat.HEALTH.c, on = Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Biotech, null, Modifier.pop().size(40.dp)); Column(Modifier.padding(start = 14.dp)) { Txt("Curiosity Program", T.h1); Txt(if (n == 0) "One subject, no observations yet." else "One subject, ${Fmt.n0(n.toDouble())} observations in $k variables over $days ${if (days == 1) "day" else "days"}.", T.small) } } } }
    PHASES.forEachIndexed { p, (t, s) -> item(key = "ph$p") { Head(t, s, icon = null) }; items(INSTRUMENTS.filter { it.phase == p + 1 }, key = { it.key }) { i -> val x = remember(ctx.snap) { if (days < i.need) null else runCatching { i.reading(ctx.snap) }.getOrNull() }; val to: (() -> Unit)? = if (i.tab != null) ({ go(i.tab) }) else if (i.key == "trial") ({ ctx.nav.go(Page.Sub("Events")) }) else if (i.key == "papers") ({ ctx.nav.go(Page.Sub("Studies")) }) else null
        Panel(pad = 16.dp, onClick = to) { Txt(i.question, T.h3); if (x != null) Txt(x, T.body, pal.go, Modifier.padding(top = 6.dp)) else { Txt(if (days < i.need) "$days of ${i.need} days collected" else "No measurable result yet", T.small, pal.dim, Modifier.padding(top = 6.dp)); if (days < i.need) { Spacer(Modifier.height(6.dp)); Bar(days.toDouble() / i.need, pal.go, h = 6.dp) } } } } }
    item { Txt("Results describe one subject. Association does not establish cause.", T.small, pal.dim, Modifier.padding(8.dp)) } }

// ---------- search ----------
/** keys: words it is also found by, not shown. */
private class Hit(val name: String, val more: String, val keys: String, val icon: ImageVector, val c: Color, val go: (Ctx) -> Unit)
@Composable fun SearchBar(ctx: Ctx) = Row(Modifier.fillMaxWidth().tap(CircleShape, give = .97f) { ctx.nav.go(Page.Sub("Search")) }.background(pal.card).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Search, null, tint = pal.go); Txt("Find anything", T.h3, pal.dim, Modifier.padding(start = 12.dp)) }
@Composable fun SearchScreen() { val ctx = LocalCtx.current; var q by rememberSaveable { mutableStateOf("") }; val f = remember { FocusRequester() }; LaunchedEffect(Unit) { kotlinx.coroutines.delay(350); runCatching { f.requestFocus() } }; var stat by remember { mutableStateOf<S?>(null) }; val grey = Color(0xFF54645F); val btn = pal.btn
    val all = remember(ctx.cats, ctx.data.counterOn) { fun sub(n: String, more: String, c: Color = grey, to: String = n) = Hit(n, "", more, iconFor(n) ?: Icons.Rounded.ChevronRight, c) { it.nav.go(Page.Sub(to)) }
        fun act(n: String, more: String, i: ImageVector, c: Color, k: String) = Hit(n, "Quick action", more, i, c) { it.quick(k) }
        ctx.cats.map { c -> Hit(c.label, "Category", c.short, c.icon, c.c) { it.nav.go(Page.Line(c)) } } + S.entries.filter { it.f != "0" && it.cat in ctx.cats && ctx.data.shows(it) }.map { s -> Hit(s.label, "History, average and best", s.cat!!.label, iconFor(s.label) ?: s.cat!!.icon, s.cat!!.c) { stat = s } } +
            listOf("In short" to "conclusions summary", "Alerts" to "warnings rules thresholds", "Everything" to "all numbers", "Trends" to "week month year", "Laws" to "correlations links", "Forecasts" to "tomorrow prediction", "Charts" to "graphs year in pixels", "Records" to "streaks best top 10", "Curiosity" to "questions program science").map { (n, m) -> Hit(n, "Insights", m, iconFor(n) ?: Icons.Rounded.Insights, btn) { it.nav.go(Page.Insight(n)) } } +
            listOf(act("Timer", "stopwatch for study, workout and run", Icons.Rounded.Timer, Cat.HEALTH.c, "Timer"), act("Breathe", "calm down in one minute", Icons.Rounded.Air, Cat.PROD.c, "Breathe"), act("Add an expense", "money purchase spend", Icons.Rounded.ShoppingBag, Cat.FIN.c, "Expense")) +
            listOf(sub("Versus", "friend battle code compare rival bluetooth iphone", Cat.MOOD.c), sub("Streaks", "fire flame days in a row milestones", Color(0xFFC96A00)), sub("Achievements", "medals trophies badges rarity", Color(0xFF8B3FD6)), sub("Widgets", "home screen", Cat.PROD.c), sub("Goals", "targets weights ladder", YES), sub("Habits", "add rename stop", Cat.HABITS.c), sub("Events", "trips exams illness experiments", Cat.SCREEN.c), sub("Lists", "workout types spending categories sources", Cat.FIN.c), sub("Recaps", "wrapped week month year", Cat.HABITS.c), sub("Journal", "notes diary", Cat.MOOD.c), sub("Studies", "research science", Cat.PROD.c), sub("Guide", "help how it works", Cat.HEALTH.c), sub("Backup", "restore export save file excel csv", YES), sub("Settings", "name categories language romanian limba română reset reminder notifications addiction counter"), sub("Look and icon", "theme dark black colour accent motion christmas easter summer winter spring fall season red blue pink", Cat.HABITS.c, "Look"), sub("App icon", "launcher", Cat.HABITS.c), sub("Sensors", "mynetdiary stayfree health connect steps sleep food screen time", Cat.HEALTH.c)) }
    val hits = find(q, all) { it.name + " " + it.more + " " + it.keys + (if (Lang.on) " " + tr(it.name) + " " + tr(it.more) + " " + it.keys.split(" ").joinToString(" ") { k -> tr(k) } else "") }.take(20)
    var party by remember { mutableIntStateOf(0) }; var roll by remember { mutableFloatStateOf(0f) }; val r by animateFloatAsState(roll, tween(1200), label = "")
    Box(Modifier.graphicsLayer { rotationZ = r }) { PageList("Search") { item { Field(q, "Sleep, budget, dark theme...", Modifier.focusRequester(f)) { q = it.take(40).replace("\n", ""); when (q.trim().lowercase()) { "hello", "hi", "hey", "salut", "buna", "bună" -> { ctx.store.mark("hello"); ctx.say("Hi${if (ctx.data.name.isEmpty()) "" else ", " + ctx.data.name}. Go drink some water") }; "cake" -> { ctx.store.mark("cake"); ctx.say("The cake is a lie") }; "42" -> { ctx.store.mark("fortytwo"); ctx.say("Correct. Don't panic") }; "party" -> party++; "barrel roll", "do a barrel roll" -> roll += 360f; "sudo" -> { ctx.store.mark("sudo"); ctx.say("Nice try") }; "meaning of life" -> ctx.say("Sleep, water, people. In that order") } } }
        if (q.isNotBlank() && hits.isEmpty()) item { Empty("Nothing called that. Try a shorter word.") }
        if (hits.isNotEmpty()) item { Panel(pad = 8.dp, rise = false) { hits.forEach { h -> LinkRow(h.name, h.more, h.icon, h.c) { h.go(ctx) } } } } }; if (party > 0) Confetti(party) }
    stat?.let { StatSheet(ctx, it) { stat = null } } }

// ---------- language ----------
@Composable fun LangPick(st: Store) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { val now = st.pref("lang").ifEmpty { "en" }; listOf("en" to "English", "ro" to "Română").forEach { (k, n) -> Pill(n, now == k, icon = if (now == k) Icons.Rounded.Check else null) { st.setPref("lang", k) } } }

// ---------- look ----------
class Accent(val name: String, val btn: Color, val light: Color, val dark: Color)
/** Every one carries white text on buttons. */
val ACCENTS = listOf(Accent("Green", Color(0xFF0B8A4D), Color(0xFF0B7F47), Color(0xFF4FD690)), Accent("Blue", Color(0xFF276DF9), Color(0xFF1F5FE0), Color(0xFF8FB4FF)), Accent("Violet", Color(0xFF7A3BE8), Color(0xFF6D2FDB), Color(0xFFBF9BFF)), Accent("Pink", Color(0xFFD62E8D), Color(0xFFBE2079), Color(0xFFFF8CC8)), Accent("Red", Color(0xFFCF3339), Color(0xFFB9282E), Color(0xFFFF9C97)), Accent("Orange", Color(0xFFC25E00), Color(0xFFA85000), Color(0xFFFFB272)), Accent("Teal", Color(0xFF007781), Color(0xFF006C75), Color(0xFF5FD3DE)), Accent("Graphite", Color(0xFF46545B), Color(0xFF3C4950), Color(0xFFC3D0D6)))
@Composable fun LookScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; val h = LocalHapticFeedback.current; var seen by remember { mutableIntStateOf(0) }; LifecycleResumeEffect(Unit) { seen++; onPauseOrDispose {} }; val real = remember(seen, st.pref("icon")) { AppIcon.now(c) }; val i = ICONS.first { it.alias == st.pref("icon").ifEmpty { real } }
    PageList("Look and icon") { item { Panel { Txt("Light or dark", T.h2); Spacer(Modifier.height(10.dp)); Choice(listOf("system", "light", "dark"), st.pref("theme").ifEmpty { "system" }, label = { when (it) { "system" -> "Like the phone"; "light" -> "Light"; else -> "Dark" } }) { st.setPref("theme", it) }; Spacer(Modifier.height(8.dp)); Toggle("Pure black at night", st.pref("black") == "1", sub = "Saves battery on OLED screens", icon = Icons.Rounded.DarkMode) { st.setPref("black", if (it) "1" else "") } } }
        item { Panel { Txt("Colours", T.h2); Txt("Each comes in light and dark", T.small, pal.dim); Spacer(Modifier.height(12.dp)); SchemePicker(st) } }
        if (schemeOf(st.pref("scheme"), ctx.today) === SCHEMES[0]) item { Panel { Txt("Accent", T.h2); Txt("Buttons and marks. Categories keep their own colours.", T.small, pal.dim); Spacer(Modifier.height(12.dp)); ACCENTS.chunked(4).forEach { r -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { r.forEach { a -> val on = a.name == st.pref("accent").ifEmpty { "Green" }; val z by animateFloatAsState(if (on) 1.12f else 1f, spring(.4f, 420f), label = ""); Column(Modifier.weight(1f).tap(R20, give = .86f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); st.setPref("accent", a.name) }.semantics { selected = on; role = Role.RadioButton }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(48.dp).graphicsLayer { scaleX = z; scaleY = z }.clip(CircleShape).background(a.btn), Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, Modifier.pop(), tint = Color.White) }; Txt(a.name, T.tiny, pal.dim, Modifier.padding(top = 6.dp)) } } } } } }
        item { Panel { Txt("Motion", T.h2); Txt("Lighter suits slower phones", T.small, pal.dim); Spacer(Modifier.height(10.dp)); Choice(listOf("full", "light", "calm"), if (LocalCalm.current) "calm" else if (LocalLite.current) "light" else "full", label = { when (it) { "full" -> "Full motion"; "light" -> "Lighter"; else -> "Calm" } }) { st.setPref("motion", it) }; Spacer(Modifier.height(8.dp)); Toggle("Vibration", st.pref("buzz") != "0", sub = "Small taps under your finger", icon = Icons.Rounded.Vibration) { st.setPref("buzz", if (it) "" else "0") } } }
        item { Panel(pad = 8.dp) { LinkRow("App icon", "${i.design}, ${i.look.lowercase()}. 28 to choose from", Icons.Rounded.AppShortcut, pal.btn, { IconArt(i, 46.dp) }) { ctx.nav.go(Page.Sub("App icon")) } } } } }

// ---------- effects ----------
/** Slow snow. Drawn only, so it costs next to nothing. */
@Composable fun Modifier.snow(n: Int = 46): Modifier { val t = loop(24000, .3f, gap = 26); return drawBehind { val k = t.value; for (i in 0 until n) { val a = (sin(i * 127.1) * 43758.5453).let { it - floor(it) }.toFloat(); val b = (sin(i * 311.7) * 24634.6345).let { it - floor(it) }.toFloat(); val u = (b + k * (1 + i % 3)) % 1f; drawCircle(Color.White.copy(alpha = .25f + .5f * a), (1.2f + 2.4f * a).dp.toPx(), Offset(size.width * a + sin(u * 6.28f + i) * 14.dp.toPx(), size.height * (u * 1.1f - .05f))) } } }
/** The last ten seconds before midnight fill the screen. */
@Composable fun BoxScope.LastTen(left: Long) { val h = LocalHapticFeedback.current; if (left in 1..10) { LaunchedEffect(left) { h.performHapticFeedback(HapticFeedbackType.LongPress) }; BoxWithConstraints(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(YES, Color(0xFF15182B)))).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}, Alignment.Center) { Txt("$left", with(LocalDensity.current) { min(maxHeight.value * .5f, 220f).dp.toSp() }.let { T.giant.copy(fontSize = it, lineHeight = it * 1.05f) }, Color.White, Modifier.pop(left)) } } }

// ---------- lock ----------
/** Takes every small vibration and does nothing with it. */
object Hush : androidx.compose.ui.hapticfeedback.HapticFeedback { override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {} }
/** In front of everything until the phone says it is you. */
@Composable fun Locked(name: String, ask: () -> Unit) { LightBars(); val z = loop(16000, .2f, 1f); LaunchedEffect(Unit) { ask() }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(YES, Color(0xFF15182B)))).drawBehind { deco(Deco.LINES, z.value) }.systemBarsPadding().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) { Icon(Icons.Rounded.Fingerprint, null, Modifier.pop().size(110.dp), tint = Color.White); Txt(if (name.isEmpty()) "Locked" else "Is it you, $name?", T.huge, Color.White, Modifier.padding(vertical = 22.dp), align = androidx.compose.ui.text.style.TextAlign.Center); BigButton("Unlock", Color.White, YES, Modifier.widthIn(max = 340.dp), Icons.Rounded.LockOpen) { ask() } } }

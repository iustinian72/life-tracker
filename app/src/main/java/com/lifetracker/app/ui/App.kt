package com.lifetracker.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*

sealed interface Page {
    data object Home : Page
    data class Line(val c: Cat) : Page
    /** Moonshot, a main page of its own. */ data object Moon : Page
    /** Trends. With a [tab] it leads to one of the pages behind it. */ data class Insight(val tab: String = "") : Page
    /** Your profile and a door to everything else. */ data object You : Page
    /** [at]: where to start. A category, "plan", "trackers" or "note", or "+" and a kind of payment to add one. */ data class Log(val day: Int, val at: String = "") : Page
    data class Sub(val name: String) : Page
}

/** Everything that goes into a day goes in on the log page. Shortcuts from elsewhere only open it at the right place. */
fun logPlace(day: Int, k: String): Page.Log? = when { k == "menu" -> Page.Log(day); k.startsWith("cat:") -> Page.Log(day, k.drop(4)); k in setOf("Expense", "Income", "Saving", "Transfer") -> Page.Log(day, "+$k"); k == "Water" -> Page.Log(day, Cat.NUTR.name); k == "Steps" || k == "Weight" -> Page.Log(day, Cat.HEALTH.name); k == "Mood" -> Page.Log(day, Cat.MOOD.name); k == "Habits" -> Page.Log(day, Cat.HABITS.name); else -> null }

class Nav(start: Page) {
    val stack = mutableStateListOf(start)
    val top get() = stack.last()
    /** 0 switch tab, 1 go deeper, -1 come back, 2 open the log, -2 close it. Decides how the next screen moves in. */
    var move by mutableIntStateOf(0); private set
    /** Grows when a tab is tapped again: its page goes back to the top. */
    var again by mutableIntStateOf(0)
    /** Tabs of the bottom bar replace the stack; everything else goes on top. */
    fun go(p0: Page) { val p = if (p0 is Page.Insight && p0.tab.isNotEmpty()) Page.Sub("trend:" + insightTab(p0.tab)) else if (p0 == Page.Sub("Moonshot")) Page.Moon else p0; move = if (p is Page.Log) 2 else if (p is Page.Sub) 1 else 0; if (p is Page.Home || p is Page.Line || p is Page.Insight || p is Page.Moon || p is Page.You) { stack.clear(); stack += Page.Home; if (p != Page.Home) stack += p } else if (top != p) stack += p }
    fun replace(p: Page) { stack[stack.lastIndex] = p }
    /** Leaves the log of a day that is over. */
    fun leave(day: Int) { if (stack.any { it is Page.Log && it.day == day }) { move = 0; stack.removeAll { it is Page.Log && it.day == day }; if (stack.isEmpty()) stack += Page.Home } }
    fun back() { move = if (top is Page.Log) -2 else if (top is Page.Sub) -1 else 0; if (stack.size > 1) stack.removeAt(stack.lastIndex) }
}

class Msg(val text: String, val undo: (() -> Unit)? = null)
/** What every screen needs. */
class Ctx(val store: Store, val snap: Snap, val nav: Nav, val show: (Msg) -> Unit, val quick: (String?) -> Unit, val cheer: (Cheer) -> Unit) { /** Starts the show for a finished day. */ var finale: (Int) -> Unit = {}
    /** Only the clock and the one thing. */ var lockIn: () -> Unit = {}
    /** A rocket over the whole screen. */ var shot: (Blast) -> Unit = {}
    val e get() = snap.e; val data get() = store.data; val today get() = store.today
    /** Categories switched on in Settings. */
    val cats get() = store.data.cats
    /** Saves a change to a day and celebrates what it finished. */
    fun log(day: Int, note: Boolean = true, f: (DayLog) -> DayLog) { val a = store.day(day); val b = f(a); if (a == b) return; val first = day == today && a.isEmpty && !b.isEmpty && !e.logged[e.ti]; store.setDay(day, b); if (note && steps(b) > steps(a)) Sound.step(); val w = win(this, day, a, b); if (w != null && w.whole && day == today && !store.demo && store.pref("fire") != "$today") { store.setPref("fire", "$today"); finale(day); return }; (w ?: if (first) logStreak(this).let { n -> Cheer(if (n > 1) "$n days in a row" else "Day one", if (n > 1) "Today counts" else "Your streak starts here", Icons.Rounded.LocalFireDepartment, fireColor(n)) } else null)?.let(cheer) }
    private fun steps(l: DayLog) = cats.sumOf { filled(l, it, 0, data).first } + l.habits.size
    fun say(t: String) = show(Msg(t))
    /** Does something to the data and offers to take it back. */
    fun undoable(t: String, f: () -> Unit) { val old = store.data; f(); show(Msg(t) { store.putBack(old) }) }
    fun addWater(ml: Double) = undoable("+${Fmt.n0(ml)} ml of water") { Sound.of(Snd.DROP); log(today, false) { it.copy(water = minOf(10000.0, (it.water ?: 0.0) + ml)) } }
}
val LocalCtx = staticCompositionLocalOf<Ctx> { error("no context") }

@Composable
fun AppRoot(store: Store, open: String = "", opened: () -> Unit = {}) {
    val snap = store.snap; val nav = remember(store.demo, store.onboarded) { Nav(Page.Home) }; var quick by remember { mutableStateOf<String?>(null) }; var party by remember { mutableIntStateOf(0) }; var cheer by remember { mutableStateOf<Cheer?>(null) }; var ending by remember { mutableIntStateOf(0) }; var ended by remember { mutableStateOf<Finish?>(null) }
    val locked = !store.demo && store.today < LOCK
    LaunchedEffect(store.turned) { store.turned?.let { nav.leave(it); store.turned = null } }
    LaunchedEffect(open, snap == null) { if (open.isNotEmpty() && snap != null && store.onboarded) { val (k, v) = open.split(":").let { it[0] to it.getOrElse(1) { "" } }; if (store.demo && k in setOf("wrapped", "month", "week")) store.switchDemo(false) else { if (locked) Unit else when (k) { "log" -> nav.go(Page.Log(store.today)); "home" -> nav.go(Page.Home); "alerts" -> nav.go(Page.Insight("Alerts")); "checkin" -> nav.go(Page.Sub("Money check-in")); "rounds" -> nav.go(Page.Sub("Focus")); "page" -> if (v.isNotEmpty()) nav.go(Page.Sub(v)); "line" -> Cat.entries.firstOrNull { it.name == v }?.let { nav.go(Page.Line(it)) }; "profile" -> nav.go(Page.Sub("Profile")); "events" -> nav.go(Page.Sub("Events")); "feats" -> nav.go(Page.Sub("Achievements")); "bills" -> { finTab = "Subscriptions"; nav.go(Page.Line(Cat.FIN)) }; "wrapped" -> nav.go(Page.Sub("recap:year:$v")); "month", "week" -> nav.go(Page.Sub("recap:$open")); else -> quick = open }; opened() } } }
    var toast by remember { mutableStateOf<Msg?>(null) }; val plain = LocalPlain.current; SideEffect { Sound.on = !plain && store.edition != Edition.PICO && store.pref("sound") != "0"; Sound.loud = when (store.pref("loud")) { "soft" -> .35f; "loud" -> 1f; else -> .7f } }
    LaunchedEffect(toast) { if (toast != null) { kotlinx.coroutines.delay(if (toast?.undo != null) 6500 else 2600); toast = null } }
    Box(Modifier.fillMaxSize().background(pal.map)) {
        if (store.broken != null) { BrokenScreen(store); return@Box }
        if (!store.demo && (!store.onboarded || store.pref("intro") == "again")) { val first = !store.onboarded; Intro(store) { store.setPref("intro", ""); if (first) store.setPref("news", store.version) }; return@Box }
        val seen = store.pref("news"); if (!store.demo && (seen == "again" || seen != store.version && newsSince(seen).isNotEmpty())) { WhatsNew(if (seen == "again") "" else seen.ifEmpty { store.hadVersion }, store.version) { store.setPref("news", store.version) }; return@Box }
        if (snap == null) { Box(Modifier.fillMaxSize(), Alignment.Center) { if (store.error != null) Panel(Modifier.padding(20.dp)) { Txt(store.error!!) } else Loading() }; return@Box }
        val ctx = remember(store, snap, nav) { Ctx(store, snap, nav, { toast = it }, { k -> val p = k?.let { logPlace(store.today, it) }; if (p == null) quick = k else { quick = null; nav.go(p) } }) { c -> cheer = c; if (c.big) { quick = null; party++ }; Sound.of(if (c.big) Snd.POP else Snd.WIN) }.also { c -> c.finale = { d -> quick = null; ending = d } } } // one per calculation, so a message or a sheet no longer redraws every screen
        var rocket by remember { mutableStateOf<Blast?>(null) }; ctx.shot = { rocket = it }; var locked1 by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }; ctx.lockIn = { quick = null; locked1 = true }
        CompositionLocalProvider(LocalCtx provides ctx, LocalPet provides store.pet) { Stage(store.demo && /* pictures for the README */ store.pref("langlog") != "1", { store.switchDemo(false) }) {
            LaunchedEffect(Unit) { store.phoneSync() }; LaunchedEffect(store.demo) { Pending.of(store.demo) }
            LaunchedEffect(locked) { if (!locked && !store.demo && store.pref("unlocked") != "1") { store.setPref("unlocked", "1"); if (store.today < LOCK + 15) ctx.cheer(Cheer(called("It's time", store.data.name), "2027 starts now. Make it a good one.", Icons.Rounded.RocketLaunch, YES, true)) } }
            // with sample data on, the last step back leads home to your own data, not out of the app
            BackHandler(nav.stack.size > 1 || store.demo) { if (nav.stack.size > 1) nav.back() else { store.switchDemo(false); toast = Msg("Sample data is off. This is your own") } }
            val calm = LocalCalm.current
            // a page that is still on the stack keeps its place, so going back lands where you were
            val places = androidx.compose.runtime.saveable.rememberSaveableStateHolder(); val known = remember { HashSet<String>() }
            LaunchedEffect(nav.stack.size, nav.top) { kotlinx.coroutines.delay(700); val live = nav.stack.map(::placeOf).toSet(); (known - live).forEach { places.removeState(it); known -= it } }
            AnimatedContent(nav.top, transitionSpec = { if (calm) fadeIn(tween(150)) togetherWith fadeOut(tween(100)) else { val sp = spring<androidx.compose.ui.unit.IntOffset>(.86f, 380f)
                when (nav.move) {
                    1 -> (slideInHorizontally(sp) { it } togetherWith (slideOutHorizontally(sp) { -it / 4 } + fadeOut(tween(220))))
                    -1 -> (slideInHorizontally(sp) { -it / 4 } + fadeIn(tween(220)) togetherWith slideOutHorizontally(sp) { it }).apply { targetContentZIndex = -1f }
                    2 -> (slideInVertically(sp) { it } togetherWith (scaleOut(tween(260), .93f) + fadeOut(tween(260))))
                    -2 -> (scaleIn(tween(260), .93f) + fadeIn(tween(200)) togetherWith slideOutVertically(sp) { it }).apply { targetContentZIndex = -1f }
                    else -> (fadeIn(tween(220, 40)) + scaleIn(spring(.8f, 420f), .94f)) togetherWith fadeOut(tween(110))
                } } }, contentKey = ::placeOf, label = "") { p -> known += placeOf(p); places.SaveableStateProvider(placeOf(p)) {
                val story = locked && !plain && p !is Page.Sub || (p as? Page.Sub)?.name.let { it?.startsWith("recap:") == true || it?.startsWith("versus:") == true }
                Box(Modifier.fillMaxSize().background(pal.map).nightSky(if (p == Page.Home || p == Page.Moon) 1f else .5f), Alignment.TopCenter) { Box(if (story) Modifier.fillMaxSize() else Modifier.fillMaxHeight().widthIn(max = 720.dp).fillMaxWidth()) { if (LocalEdition.current == Edition.PICO && p !is Page.Sub && p !is Page.Log) PicoHome() else if (locked && p !is Page.Sub) { if (plain) LiteWait(ctx) else LockScreen(ctx) } else when (p) { Page.Home -> if (plain) LiteHome() else HomeScreen(); is Page.Line -> LineScreen(p.c); is Page.Insight -> if (plain) LiteResults() else TrendsScreen(); Page.Moon -> if (flies(LocalEdition.current)) WarScreen() else if (LocalEdition.current == Edition.LITE) LiteFlightPage() else AceOnly("Moonshot"); Page.You -> if (plain) LiteMore() else YouScreen(); is Page.Log -> LogScreen(p.day, p.at); is Page.Sub -> SubScreen(p.name) } } }
            } }
            val top by animateColorAsState(if (nav.top is Page.Line) pal.card else pal.map.copy(alpha = .94f), label = "")
            if ((nav.top as? Page.Sub)?.name.let { it?.startsWith("recap:") != true && it?.startsWith("versus:") != true } && !(locked && nav.top !is Page.Sub) && com.lifetracker.app.data.Versus.step == com.lifetracker.app.data.Versus.Step.OFF) { if (!store.demo) Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(top))
                if (nav.top != Page.Sub("Your cards")) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(90.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(pal.map.copy(alpha = 0f), pal.map)))) }
            AnimatedVisibility(LocalEdition.current != Edition.PICO && !locked && nav.top !is Page.Log && nav.top !is Page.Sub, Modifier.align(Alignment.BottomCenter), enter = slideInVertically(spring(.7f, 300f)) { it }, exit = slideOutVertically(tween(180)) { it }) { if (plain) LiteBar(nav, ctx) else NavBar(nav, ctx, Modifier) }
            val stage = (nav.top as? Page.Sub)?.name.let { it?.startsWith("recap:") == true || it?.startsWith("versus:") == true }; if (!stage && nav.top !is Page.Log) ApplyBar(ctx, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = if (nav.top is Page.Sub || locked || LocalEdition.current == Edition.PICO) 12.dp else 90.dp))
            if (Pending.all.isEmpty() && !locked && (nav.top as? Page.Sub)?.name.let { it?.startsWith("recap:") != true && it?.startsWith("versus:") != true }) TimerPill(ctx, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = if (nav.top is Page.Log || nav.top is Page.Sub) 12.dp else 90.dp))
            quick?.let { QuickActions(ctx, it) { q -> quick = q } }
            val msg = store.error?.let { Msg(it) } ?: toast; var last by remember { mutableStateOf<Msg?>(null) }; if (msg != null) last = msg
            AnimatedVisibility(msg != null, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 100.dp), enter = fadeIn() + slideInVertically(spring(.6f, 350f)) { it } + scaleIn(spring(.6f, 350f), .8f), exit = fadeOut() + scaleOut(targetScale = .9f)) { last?.let { t ->
                Row(Modifier.padding(horizontal = 20.dp).clip(CircleShape).background(if (pal.dark) pal.line else pal.ink).clickable { store.error = null; toast = null }.padding(start = 16.dp, end = if (t.undo != null) 6.dp else 20.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconFor(t.text) ?: Icons.Rounded.CheckCircle, null, tint = Color(0xFF7FE196)); Txt(t.text, T.h3, Color.White, Modifier.weight(1f, false).padding(start = 12.dp), 2)
                    if (t.undo != null) Row(Modifier.padding(start = 12.dp).tap(CircleShape, give = .9f) { t.undo.invoke(); Sound.of(Snd.BACK); toast = Msg("Undone"); store.mark("undo") }.background(Color(0x33FFFFFF)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.AutoMirrored.Rounded.Undo, null, Modifier.size(18.dp), tint = Color.White); Txt("Undo", T.h3, Color.White, Modifier.padding(start = 6.dp)) } } } }
            // the show waits until the last value is counted in
            LaunchedEffect(ending) { if (ending != 0) { val d = ending; var n = 0; while (store.snap?.data !== store.data && n++ < 60) kotlinx.coroutines.delay(50); store.snap?.let { sn -> val l = store.day(d); val names = (0 until HABIT_SLOTS).count { sn.data.habitName(it, d).isNotBlank() }; val f = sn.data.cats.map { filled(l, it, names, sn.data) }; ended = finish(sn, d, f.sumOf { it.first }, f.sumOf { it.second }); store.mark("closed") }; ending = 0 } }
            Celebrate(ctx, cheer) { cheer = null }; DamagedSheet(ctx); JumpSheet(ctx)
            // achievements arrive on Home and other tabs, never in the middle of logging or a show
            var show by remember { mutableStateOf<List<Feat>>(emptyList()) }; val calmPlace = nav.top !is Page.Log && nav.top !is Page.Sub && quick == null && cheer == null && ended == null && ending == 0 && !store.demo && !plain && /* medals can wait until somebody has settled in */ !young(ctx)
            if (!plain && !store.demo && store.pref("featsAsk") != "1" && (nav.top !is Page.Sub)) FeatsNew(ctx) { on -> store.setPref("featsAsk", "1"); store.edit { a -> a.copy(nums = a.nums + ("feats_off" to if (on) 0.0 else 1.0)).let { if (on) it.catchUp(earned(Deeds(snap)), store.today) else it } }; if (on && store.today < LOCK) store.mark("early") }
            else LaunchedEffect(snap, calmPlace, store.pref("goalsall")) { if (calmPlace && show.isEmpty()) { val w = snap.wins; val l = if (locked && store.pref("goalsall") != "1") w.waiting.filter { it.balloon } else w.waiting.take(w.today); if (l.isNotEmpty()) { kotlinx.coroutines.delay(700); store.hand(l); show = l } } }
            LaunchedEffect(Unit) { val now = java.time.LocalTime.now(); if (now.hour in 2..3) store.mark("night"); if (now.hour == 11 && now.minute == 11) store.mark("wishes") }
            // once a month, on the first look at Home. The day the app opens for good belongs to its own welcome
            val due = !store.demo && !locked && store.today > LOCK && store.edition != Edition.PICO && /* not on the first evening: a new person should see Home first */ (snap.e.daysLogged >= 3 || store.data.snaps.isNotEmpty()) && store.data.checkinDue(store.today) && store.pref("checkin") != "${store.today.date().withDayOfMonth(1).ep()}"
            LaunchedEffect(due, nav.top, show.isEmpty(), cheer == null, quick) { if (due && nav.top == Page.Home && show.isEmpty() && cheer == null && quick == null) { kotlinx.coroutines.delay(1400); store.setPref("checkin", "${store.today.date().withDayOfMonth(1).ep()}"); nav.go(Page.Sub("Money check-in")) } }
            if (show.isNotEmpty()) FeatShow(ctx, show) { show = emptyList() }
            if (!plain) Confetti(party); ended?.let { FinaleShow(ctx, it) { ended = null } }; if (locked1) LockIn(ctx) { locked1 = false }; MoonWatch(ctx, rocket != null || ended != null || locked || locked1 || Dusk.now != null); LaunchedEffect(snap) { if (!store.demo && HULL_BEFORE !in store.data.prefs && snap.e.daysLogged >= 0) store.edit { it.keepHull(snap) } }; val night = Dusk.now; if (night != null && rocket == null && ended == null && !locked1) BurnShow(ctx, night, snap.campaign()?.c?.goal ?: Goal.MOON) { Dusk.now = null }; rocket?.let { MoonShow(it) { rocket = null } }
        } }
    }
}

/** Pages that share one place on the screen, such as the days of the log, share a name. */
private fun placeOf(p: Page): String = when (p) { Page.Home -> "home"; is Page.Line -> "line"; is Page.Insight -> "ins"; Page.Moon -> "moon"; Page.You -> "you"; is Page.Log -> "log"; is Page.Sub -> "sub:" + p.name }

/** Seven stops lighting up in turn. */
@Composable private fun Loading() { val t by rememberInfiniteTransition(label = "").animateFloat(0f, 7f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = ""); Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Cat.entries.forEachIndexed { i, c -> val d = kotlin.math.abs(t - i - .5f).coerceAtMost(1.6f); Box(Modifier.size((24 - 8 * d).dp).clip(CircleShape).background(c.c)) } } }

@Composable
private fun NavBar(nav: Nav, ctx: Ctx, m: Modifier) { val low = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480; val dn = androidx.compose.ui.platform.LocalDensity.current; val tallBar = if (low) 46.dp else 60.dp; CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dn.density, minOf(dn.fontScale, 1.15f))) { val h = LocalHapticFeedback.current; val t = nav.top; val k = when { t == Page.Home -> 0; t is Page.Line -> 0; t == Page.Moon -> 1; t is Page.Insight -> 3; t == Page.You -> 4; else -> 0 }
    BoxWithConstraints(m.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = if (low) 4.dp else 10.dp).widthIn(max = 560.dp).fillMaxWidth().shadow(14.dp, STEPPED).clip(STEPPED).background(pal.card).padding(6.dp)) {
        val mid = 78.dp; val w = (maxWidth - mid) / 4; val x by animateDpAsState(w * (if (k > 2) k - 1 else k) + if (k > 2) mid else 0.dp, spring(.66f, 340f), label = "nav")
        Box(Modifier.offset(x = x).size(w, tallBar).clip(STEPPED).background(pal.btn.copy(alpha = if (pal.dark) .35f else .14f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            @Composable fun item(i: ImageVector, l: String, on: Boolean, badge: Int = 0, f: () -> Unit) { val c by animateColorAsState(if (on) pal.go else pal.dim, label = ""); val s by animateFloatAsState(if (on) 1.14f else 1f, spring(.4f, 400f), label = "")
                Column(Modifier.width(w).height(tallBar).tap(STEPPED, give = .88f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); f() }.semantics { selected = on; role = Role.Tab }, Arrangement.Center, Alignment.CenterHorizontally) { Box { Icon(i, null, Modifier.graphicsLayer { scaleX = s; scaleY = s }, tint = c); if (badge > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 9.dp, y = (-5).dp).pop(badge).size(17.dp).clip(CircleShape).background(Color(0xFFCF3339)), Alignment.Center) { Txt("$badge", T.tiny, Color.White, max = 1) } }; if (!low) Fit(l, T.tiny, c, Modifier.padding(horizontal = 4.dp)) } }
            item(Icons.Rounded.Home, "Home", k == 0) { if (nav.top == Page.Home) nav.again++ else nav.go(Page.Home) }
            item(Icons.Rounded.RocketLaunch, "Moonshot", k == 1) { if (nav.top == Page.Moon) nav.again++ else nav.go(Page.Moon) }
            Box(Modifier.width(mid), Alignment.Center) { if (!ctx.e.logged[ctx.e.ti] && !LocalCalm.current) { val beat = remember { Animatable(1f) }; LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(2600); beat.snapTo(0f); beat.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) } }; Box(Modifier.size(66.dp, tallBar).graphicsLayer { val z = beat.value; scaleX = 1 + .3f * z; scaleY = scaleX; alpha = .45f * (1 - z) }.clip(STEPPED).background(pal.btn)) }; Box(Modifier.size(66.dp, tallBar).tap(STEPPED, give = .84f, onLong = { h.performHapticFeedback(HapticFeedbackType.LongPress); ctx.quick(if (Cat.FIN in ctx.cats) "Expense" else "menu") }) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); nav.go(Page.Log(ctx.today)) }.background(pal.btn).semantics { spoken = if (Cat.FIN in ctx.cats) "Log today. Hold to add a purchase" else "Log today"; role = Role.Button }, Alignment.Center) { Icon(Icons.Rounded.Add, null, Modifier.size(34.dp), tint = Color.White) } }
            item(Icons.AutoMirrored.Rounded.TrendingUp, "Trends", k == 3, ctx.store.unseen(ctx.snap).size) { nav.go(Page.Insight()) }
            item(Icons.Rounded.AccountCircle, "You", k == 4) { nav.go(Page.You) }
        }
    }
} }

/** Standard page: back button, title, list of cards. */
@Composable
fun PageList(title: String, back: Boolean = true, top: (@Composable () -> Unit)? = null, state: LazyListState = rememberLazyListState(), content: LazyListScope.() -> Unit) {
    val ctx = LocalCtx.current; /* the main pages have your picture where others have a way back */ val main = ctx.nav.top !is Page.Sub && ctx.nav.top !is Page.Log && !LocalPlain.current
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().imePadding(), state, PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = if (Pending.all.isEmpty()) 130.dp else 240.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { if (back && !main) { RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back") { ctx.nav.back() }; Spacer(Modifier.width(12.dp)) }; iconFor(title)?.let { Sym(it, size = 38.dp); Spacer(Modifier.width(10.dp)) }; Title(title, T.h1, Modifier.weight(1f)); if (main && ctx.nav.top != Page.You) CornerFace(ctx) else PageSeat(ctx, title) } }
        if (top != null) item { top() }
        content()
    }
}

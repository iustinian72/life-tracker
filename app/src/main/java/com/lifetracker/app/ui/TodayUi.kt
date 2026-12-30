package com.lifetracker.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifetracker.app.Reminder
import com.lifetracker.app.data.SafeCopy
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The first screen of Home: how today is going, every category at a glance, and the few cards that only show up when they
 * have something to say.
 */

// ---------- today ----------

/** Opens the log. The line fills stop by stop as the day gets logged. */
@Composable fun TodayCard(ctx: Ctx) {
    val l = ctx.store.day(ctx.today); val names = ctx.data.habitSlots(ctx.today).size
    val parts = ctx.cats.map { it to filled(l, it, names, ctx.data) }.filter { it.second.second > 0 }
    val done = parts.sumOf { it.second.first }; val all = parts.sumOf { it.second.second }
    val empty = !ctx.e.logged[ctx.e.ti] && l.isEmpty
    Panel(color = if (empty) pal.btn else pal.card, on = if (empty) Color.White else pal.ink, pad = 16.dp, onClick = { ctx.nav.go(Page.Log(ctx.today)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (empty) Icons.Rounded.EditNote else if (done == all) Icons.Rounded.CheckCircle else Icons.Rounded.Today, null, Modifier.pop(done == all).size(30.dp), tint = if (empty) Color.White else pal.go)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Txt(if (empty) "Log today" else if (done == all) "Today is complete" else "Today so far", T.h2)
                Txt(if (empty) "A few taps, or one sentence" else if (done == all) "Nothing left to fill in" else "$done of $all fields filled", T.small, if (empty) Color.White else pal.dim)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = if (empty) Color.White else pal.dim)
        }
        if (parts.size > 1) { Spacer(Modifier.height(12.dp)); TodayLine(parts, empty) { ctx.quick("cat:" + it.name) } }
    }
}

/** One stop for each category. A tap logs only that one. */
@Composable private fun TodayLine(parts: List<Pair<Cat, Pair<Int, Int>>>, light: Boolean, open: (Cat) -> Unit) {
    val rail = if (light) Color.White.copy(alpha = .4f) else pal.line; val hole = if (light) pal.btn else pal.card
    Box(Modifier.fillMaxWidth().height(44.dp), Alignment.Center) {
        Canvas(Modifier.matchParentSize()) { val r = 22.dp.toPx(); drawLine(rail, Offset(r, center.y), Offset(size.width - r, center.y), 5.dp.toPx(), StrokeCap.Round) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            parts.forEach { (c, n) ->
                val full = n.first == n.second; val part by animateFloatAsState(n.first.toFloat() / n.second, spring(.7f, 200f), label = "")
                Box(Modifier.size(44.dp).tap(CircleShape, give = .84f) { open(c) }.semantics { spoken = "${c.label}, ${n.first} of ${n.second} filled"; role = Role.Button }, Alignment.Center) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(hole))
                    if (full) Box(Modifier.pop(true).size(34.dp).clip(CircleShape).background(if (light) Color.White else c.c), Alignment.Center) { Icon(Icons.Rounded.Check, null, Modifier.size(21.dp), tint = if (light) c.c else Color.White) }
                    else {
                        val ring = if (light) Color.White else c.mark
                        Canvas(Modifier.size(32.dp)) { val w = 3.5.dp.toPx(); drawCircle(rail, style = androidx.compose.ui.graphics.drawscope.Stroke(w)); drawArc(ring, -90f, 360 * part, false, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = StrokeCap.Round)) }
                        Icon(c.icon, null, Modifier.size(17.dp), tint = ring)
                    }
                }
            }
        }
    }
}

// ---------- every category at once ----------

/** All categories without scrolling. Large text and very narrow windows get one below the other. */
@Composable fun CatGrid(ctx: Ctx) {
    val narrow = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < 300
    if (narrow) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { ctx.cats.forEach { c -> LineRow(ctx, c) { openCat(ctx, c) } }; OwnTile(ctx, Modifier.fillMaxWidth()) }; return }
    BoxWithConstraints { val cols = if (maxWidth < 560.dp) 2 else 4
        val cells: List<Cat?> = ctx.cats + null
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { cells.chunked(cols).forEach { r ->
            Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { r.forEach { c -> val m = Modifier.weight(1f).fillMaxHeight(); if (c == null) OwnTile(ctx, m) else CatTile(ctx, c, m) } }
        } }
    }
}
fun openCat(ctx: Ctx, c: Cat) { ctx.store.setPref("line", c.name); ctx.nav.go(Page.Line(c)) }

/** Money on Home: what is left for today, and one tap to everything about it. */
@Composable fun MoneyNow(ctx: Ctx) { if (Cat.FIN !in ctx.cats || !ctx.home("money")) return; val m = ctx.snap.money; val c = Cat.FIN; val tb = m.totalBudget
    Column(Modifier.rise().fillMaxWidth().clip(R28).then(if (STERN.value) Modifier.hero(c.c) else Modifier.background(c.c)).padding(12.dp)) { Row(Modifier.fillMaxWidth().tap(R16, give = .98f) { openFin(ctx, "Overview") }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Safe to spend today", T.small, Color.White); if (m.known) Count(m.safeToSpend, T.huge, Color.White) { Fmt.n0(it) + " lei" } else Txt("–", T.huge, Color.White); Txt(if (!m.known) (if (m.now.spent > 0) "${Fmt.n0(m.now.spent)} lei this month. Set a budget to see what is left." else "Set a budget or your balance, and this becomes a real number.") else if (tb.ok && m.now.spent > tb) "${Fmt.n0(m.now.spent - tb)} lei over the budget of ${Fmt.n0(tb)}" else if (tb.ok) "${Fmt.n0(m.now.spent)} of ${Fmt.n0(tb)} lei this month" else "${Fmt.n0(m.now.spent)} lei this month", T.small, Color.White) }; Box(Modifier.size(56.dp).tap(CircleShape, give = .86f) { ctx.quick("Expense") }.background(Color.White).semantics { spoken = "Add a purchase"; role = Role.Button }, Alignment.Center) { Icon(Icons.Rounded.AddShoppingCart, null, tint = c.c) } }
        if (tb.ok && tb > 0) { Spacer(Modifier.height(10.dp)); Bar(m.now.spent / tb, Color.White, bg = Color.White.copy(alpha = .28f), h = 8.dp, mark = m.dom.toDouble() / m.dim) }
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { listOf("Can I afford it?" to { ctx.quick("Afford") }, "Budgets" to { openFin(ctx, "Budgets") }, "Subscriptions" to { openFin(ctx, "Subscriptions") }, "Pots" to { openFin(ctx, "Pots") }, "Charts" to { openFin(ctx, "Charts") }, "Plan the month" to { ctx.nav.go(Page.Sub("Plan the month")) }).forEach { (n, f) -> Pill(n, c = Color.White.copy(alpha = .2f), on = true, onC = Color.White, pad = 13.dp) { f() } } } } }

@Composable private fun CatTile(ctx: Ctx, c: Cat, m: Modifier) {
    val e = ctx.e; val i = e.li; val v = e[S.of(c)][i]; val lv = Level.score(v, e.target(c)); val hap = LocalHapticFeedback.current
    Box(m.rise().tap(R20, give = .95f, onLong = { hap.performHapticFeedback(HapticFeedbackType.LongPress); ctx.quick("cat:" + c.name) }) { openCat(ctx, c) }
        .hero(c.c).semantics(true) { role = Role.Button; spoken = "${c.label}, " + if (v.ok) "score ${Fmt.n0(v)}. Hold to open its log" else "no score yet. Hold to open its log" }) {
        if (!STERN.value) Box(Modifier.matchParentSize()) { Icon(c.icon, null, Modifier.align(Alignment.CenterEnd).offset(x = 14.dp, y = 8.dp).requiredSize(86.dp).graphicsLayer { rotationZ = -14f }, tint = Color.White.copy(alpha = .1f)) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(c.icon, null, Modifier.size(21.dp), tint = mark(c.c)); Txt(c.short, T.h3, Color.White, Modifier.weight(1f).padding(start = 8.dp), 1) }
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(if (v.ok || c == Cat.FIN) keyLine(ctx, c, i).split(", ").first() else "Not logged", T.tiny.copy(fontWeight = FontWeight.SemiBold), Color.White, Modifier.weight(1f).padding(end = 6.dp), 2)
                markIcon(levelMark(lv))?.let { Icon(it, LEVEL_NAMES[lv], Modifier.size(16.dp), tint = Color.White); Spacer(Modifier.width(3.dp)) }
                Count(v, T.h1, Color.White)
            }
        }
    }
}

/** Your own trackers sit next to the categories, but in a quiet colour: they have no score. */
@Composable private fun OwnTile(ctx: Ctx, m: Modifier) {
    val l = ctx.data.live; val day = ctx.store.day(ctx.today); val n = l.count { it.id in day.own }
    Column(m.rise().tap(R20, give = .95f) { ctx.nav.go(Page.Sub("Trackers")) }.background(pal.card).semantics(true) { role = Role.Button }.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.PlaylistAdd, null, Modifier.size(21.dp), tint = pal.go); Txt("Trackers", T.h3, pal.ink, Modifier.padding(start = 8.dp), 1) }
        Txt(if (l.isEmpty()) "Coffee, headaches, anything you like" else if (n == 0) "${l.size} of your own" else "$n of ${l.size} logged today", T.tiny, pal.dim, Modifier.padding(top = 5.dp), 2)
    }
}

// ---------- one thing for today ----------

/** In the morning it asks, during the day it reminds, and one tap finishes it. */
@Composable fun OneThing(ctx: Ctx, day: Int = ctx.today, always: Boolean = false, /** On Home: shows it, and leads to the log. */ link: Boolean = false) {
    if (!ctx.home("plan")) return
    val l = ctx.store.day(day); val hr = rememberHour(); var edit0 by remember { mutableStateOf(false) }; fun open() { if (link) ctx.nav.go(Page.Log(day, "plan")) else edit0 = true }; var pops by remember { mutableIntStateOf(0) }; val hap = LocalHapticFeedback.current
    if (l.plan.isBlank() && !always && (day != ctx.today || hr !in 4..14)) return
    fun set(done: Boolean?) { if (link) return open(); hap.performHapticFeedback(HapticFeedbackType.LongPress); if (done == true) pops++; ctx.store.setDay(day, ctx.store.day(day).copy(planDone = done)) }
    val done = l.planDone == true
    if (l.plan.isBlank()) Row(Modifier.rise().fillMaxWidth().tap(R20, give = .97f) { open() }.background(pal.card).semantics { role = Role.Button }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Flag, null, tint = pal.go); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("One thing for today", T.h3); Txt("What would make this a good day?", T.small, pal.dim) }; Icon(Icons.Rounded.Add, null, tint = pal.go)
    } else Row(Modifier.rise().burst(pops, YES).fillMaxWidth().clip(R20).background(if (done) tone(5).soft else pal.card).padding(start = 4.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val ink = if (done) tone(5).text else pal.ink
        Box(Modifier.size(52.dp).tap(CircleShape, give = .84f) { set(if (done) null else true) }.semantics { role = Role.Checkbox; selected = done; spoken = "Done" }, Alignment.Center) { Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.pop(done).size(28.dp), tint = if (done) ink else pal.go) }
        Column(Modifier.weight(1f).clickable { open() }.padding(vertical = 10.dp)) {
            Txt(if (done) "Done" else if (l.planDone == false) "Not this time. Tomorrow is another day" else "One thing for today", T.small, if (done) ink else pal.dim); Txt(l.plan, T.h3, ink, max = 2, raw = true)
        }
        if (!done && l.planDone == null && (hr >= 19 || day < ctx.today)) TextButton({ set(false) }) { Txt("Not today", T.small, pal.dim) }
    }
    if (edit0) PlanSheet(ctx, day) { edit0 = false }
}

@Composable private fun PlanSheet(ctx: Ctx, day: Int, close: () -> Unit) {
    val l = ctx.store.day(day); var t by rememberSaveable { mutableStateOf(l.plan) }; val p = remember(ctx.snap) { Plans(ctx.e) }; val (k, n) = p.kept()
    fun save(x: String) { ctx.store.setDay(day, ctx.store.day(day).copy(plan = x.trim(), planDone = if (x.trim() == l.plan) l.planDone else null)); close() }
    Sheet("One thing for today", close, Icons.Rounded.Flag) {
        Txt("Small enough to finish today. The app asks in the evening, and learns whether these days feel better.", T.body, pal.dim)
        Field(t, "Finish the history essay") { t = it.take(80).replace("\n", " ") }
        val again = (listOfNotNull(p.open) + p.recent).distinct().filter { it != t }.take(4)
        if (again.isNotEmpty()) { Txt(if (p.open != null) "Left over, or used before" else "Used before", T.h3, pal.dim); again.forEach { x -> Pill(x, icon = Icons.Rounded.History) { t = x } } }
        if (n >= 3) Txt("You finished $k of your last $n.", T.small, pal.dim)
        BigButton("Save", icon = Icons.Rounded.Check, enabled = t.isNotBlank()) { save(t) }
        if (l.plan.isNotBlank()) TextButton({ save("") }, Modifier.fillMaxWidth()) { Txt("Remove it", T.h3, LEVELS[1]) }
    }
}

// ---------- coming back ----------

/** After two or more empty days. It never counts what was lost, it offers three ways on. */
@Composable fun BackCard(ctx: Ctx) {
    val st = ctx.store; val gap = ctx.e.gap(); val last = ctx.today - gap - 1
    if (st.demo || gap < 2 || st.pref("back") == "$last" || !st.day(ctx.today).isEmpty) return
    var catchUp by rememberSaveable { mutableStateOf(false) }; val best = ctx.e.streakBest(Streak.LOG)
    Panel(color = tone(6).soft, on = tone(6).text) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.WavingHand, null, Modifier.pop().size(36.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(called("Good to see you again", ctx.data.name), T.h2); Txt("$gap empty days. That's fine, they don't count against you.", T.small) } }
        Spacer(Modifier.height(12.dp)); BigButton("Catch up in a few taps", tone(6).text, if (pal.dark) pal.card else Color.White, icon = Icons.Rounded.TouchApp) { catchUp = true }
        Spacer(Modifier.height(8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fun off(type: String) = ctx.undoable("Your streak is safe") { st.edit { it.rest(type, last + 1, ctx.today - 1) } }
            Pill("I was sick", icon = Icons.Rounded.Sick, m = Modifier.weight(1f), pad = 8.dp) { off("Sick") }; Pill("I was away", icon = Icons.Rounded.BeachAccess, m = Modifier.weight(1f), pad = 8.dp) { off("Vacation") }
        }
        TextButton({ st.setPref("back", "$last") }, Modifier.fillMaxWidth()) { Txt("Just carry on from today", T.h3, tone(6).text) }
        if (best >= 7) Txt("Your best run of $best days stays in your records.", T.small)
    }
    if (catchUp) CatchUp(ctx, (last + 1 until ctx.today).toList().takeLast(7)) { catchUp = false }
}

/** One face for each missed day. Whoever remembers more opens the whole day. */
@Composable private fun CatchUp(ctx: Ctx, days: List<Int>, close: () -> Unit) = Sheet("How were these days?", close, Icons.Rounded.Mood) {
    Txt("One tap each is enough. Leave out what you don't remember.", T.body, pal.dim); val c = Cat.MOOD
    days.reversed().forEach { d -> val l = ctx.store.day(d)
        Column(Modifier.fillMaxWidth().clip(R20).background(pal.sunk).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.wdm(d), T.h3, m = Modifier.weight(1f)); TextButton({ close(); ctx.nav.go(Page.Log(d)) }) { Txt("More", T.h3, pal.go) } }
            if (Cat.MOOD in ctx.cats) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { listOf(2, 4, 6, 8, 10).forEach { v -> val on = l.mood?.toInt() == v; val bg by animateColorAsState(if (on) c.c else pal.card, label = "")
                Box(Modifier.size(50.dp).tap(CircleShape, give = .84f) { ctx.store.setDay(d, l.copy(mood = if (on) null else v.toDouble())) }.background(bg).semantics { selected = on; role = Role.RadioButton; spoken = "Mood $v" }, Alignment.Center) { Icon(faceOf(v / 10.0), null, Modifier.size(32.dp), tint = if (on) Color.White else pal.dim) } } }
        } }
    BigButton("Done", icon = Icons.Rounded.Check) { close() }
}

// ---------- breaks ----------

/** While a break runs. */
@Composable fun BreakCard(ctx: Ctx) { val b = ctx.data.breakOn(ctx.today) ?: return; if (ctx.store.demo) return; val t = tone(6)
    Panel(color = t.soft, on = t.text, pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(iconFor(b.type) ?: Icons.Rounded.PauseCircle, null, Modifier.size(34.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Streaks are paused", T.h2); Txt(if (b.end == null) "Until you're back. Logging still counts." else "Until ${Fmt.wdm(b.end)}. Logging still counts.", T.small) }
        Box(Modifier.tap(CircleShape, give = .9f) { ctx.undoable("Welcome back") { ctx.store.edit { it.back(ctx.today) } } }.background(t.text).semantics { role = Role.Button }.padding(horizontal = 16.dp, vertical = 12.dp)) { Txt("I'm back", T.h3, if (pal.dark) pal.card else Color.White) }
    } } }

@Composable fun BreakSheet(ctx: Ctx, close: () -> Unit) {
    var type by rememberSaveable { mutableStateOf("Sick") }; var from by rememberSaveable { mutableIntStateOf(ctx.today) }; var to by rememberSaveable { mutableStateOf<Int?>(null) }
    Sheet("Take a break", close, Icons.Rounded.PauseCircle) {
        Txt("Streaks wait for you: they don't grow and they don't break. Reminders stop too, and these days stay out of your averages.", T.body, pal.dim)
        Choice(PAUSES.toList(), type) { type = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateBtn("From", from, today = ctx.today, m = Modifier.weight(1f)) { from = it; to = to?.let { x -> max(x, it) } }
            DateBtn("Last day", to, minDay = from, today = max(ctx.today, from), m = Modifier.weight(1f)) { to = it }
        }
        Txt(if (to == null) "Without a last day it runs until you tap I'm back." else "It ends by itself.", T.small, pal.dim)
        BigButton("Start the break", icon = Icons.Rounded.PauseCircle) { ctx.undoable("Enjoy your break") { ctx.store.edit { it.rest(type, from, to) } }; close() }
    }
}

// ---------- help where you need it ----------

/** Explains a page the first time a new person opens it. Whoever had the app before 1.16 never sees these unless they ask. */
@Composable fun Hint(ctx: Ctx, key: String) {
    val st = ctx.store; val h = HINTS[key] ?: return; if (!ctx.hint(key)) return
    val t = tone(6)
    Panel(color = t.soft, on = t.text, pad = 16.dp) {
        Row { Icon(h.icon, null, Modifier.pop().size(32.dp)); Column(Modifier.padding(start = 12.dp)) { Txt(h.title, T.h2); Txt(h.text, T.body) } }
        Box(Modifier.align(Alignment.End).padding(top = 8.dp).tap(CircleShape, give = .9f) { st.setPref("tip.$key", "1") }.background(t.text).semantics { role = Role.Button }.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("Got it", T.h3, if (pal.dark) pal.card else Color.White) }
    }
}
/** Whether a page still has something to explain. */
fun Ctx.hint(key: String) = !store.demo && !store.lite && store.pref("tips") == "1" && store.pref("tip.$key") != "1"
class HintText(val icon: ImageVector, val title: String, val text: String)
val HINTS: Map<String, HintText> = mapOf(
    "home" to HintText(Icons.Rounded.Home, "This is Home", "Your ship on top, then today, your score and every category. Tap a category to open it, or hold it to log just that one."),
    "log" to HintText(Icons.Rounded.TouchApp, "Slide what you know", "Every field is optional. For an exact value keep holding the slider and move your finger away from it, and it slows down."),
    "line" to HintText(Icons.Rounded.Route, "One page for each part of life", "Swipe left and right to move between them. Charts and history are in the tabs."),
    "insight" to HintText(Icons.Rounded.Insights, "What your numbers mean", "Pick one thing at the top. Averages show up right away and forecasts after 14 days. Links need two or three months, because the app only shows what is very unlikely to be luck."),
    "more" to HintText(Icons.Rounded.AccountCircle, "This is you", "Your ship at the top, and below it a door to every part of the app. Search finds any page by name."),
)
fun askTips(st: com.lifetracker.app.data.Store) { HINTS.keys.forEach { st.setPref("tip.$it", "") }; st.setPref("tips", "1") }

/** What is left to set up, for new people. It goes away by itself. */
@Composable fun FirstSteps(ctx: Ctx) {
    val st = ctx.store; if (st.demo || st.pref("first") != "1") return; val c = LocalContext.current
    val steps = listOfNotNull(
        Step1("Pick your goals", "What does a good day look like?", Icons.Rounded.Flag, st.pref("goalsdone").isNotEmpty() || ctx.data.goals.isNotEmpty()) { ctx.nav.go(Page.Sub("Goals")) },
        if (Cat.HABITS in ctx.cats) Step1("Add a habit or two", "Something you'd like to do every day", Icons.Rounded.Checklist, ctx.data.habitNames.isNotEmpty()) { ctx.nav.go(Page.Sub("Habits")) } else null,
        Step1("Choose your colours", "Six themes, or one that follows the year", Icons.Rounded.Palette, st.pref("scheme").isNotEmpty() || st.pref("look") == "1") { st.setPref("look", "1"); ctx.nav.go(Page.Sub("Look")) },
        Step1("An evening reminder", "One a day, and none once you've logged", Icons.Rounded.NotificationsActive, Reminder.minutes(c) >= 0) { ctx.nav.go(Page.Sub("Reminders")) },
        if (ctx.e.daysLogged < 14 && st.pref("pastno") != "1") Step1("Bring your past", "Days from Daylio, Loop or StayFree", Icons.Rounded.History, ctx.data.start < ctx.today - 60 || st.pref("pastno") == "1") { ctx.nav.go(Page.Sub("Bring your past")) } else null,
        Step1("Turn on backup", if (SafeCopy.works) "A copy every day, in one tap" else "Pick a folder once", Icons.Rounded.SaveAlt, st.copying) { ctx.nav.go(Page.Sub("Backup")) },
    )
    val left = steps.filter { !it.done }; LaunchedEffect(left.isEmpty()) { if (left.isEmpty()) st.setPref("first", "") }; if (left.isEmpty()) return
    Panel(pad = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) { Txt("Make it yours", T.h2, m = Modifier.weight(1f).padding(start = 4.dp)); Txt("${steps.size - left.size} of ${steps.size}", T.small, pal.dim); RoundBtn(Icons.Rounded.Close, "Hide", Color.Transparent, pal.dim, 40.dp) { st.setPref("first", "") } }
        left.take(3).forEach { s -> Row(Modifier.fillMaxWidth().tap(R20, give = .97f, onClick = s.go).padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Sym(s.icon, size = 40.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(s.t, T.h3); Txt(s.s, T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } }
    }
}
private class Step1(val t: String, val s: String, val icon: ImageVector, val done: Boolean, val go: () -> Unit)

// ---------- your order ----------

/** Drag the handle, or use the arrows in Lite. Home, the log, the tabs and Insights follow. */
@Composable fun OrderList(ctx: Ctx) {
    var l by remember(ctx.data.order) { mutableStateOf(ctx.data.order.filter { it in ctx.cats }) }; var held by remember { mutableStateOf<Cat?>(null) }; var dy by remember { mutableFloatStateOf(0f) }
    val hap = LocalHapticFeedback.current; val plain = LocalPlain.current; val high = with(LocalDensity.current) { 62.dp.toPx() }
    fun save() { val all = l + ctx.data.order.filter { it !in l }; ctx.store.edit { it.copy(prefs = it.prefs + ("order" to all.joinToString(",") { c -> c.name })) } }
    fun move(c: Cat, by: Int): Boolean { val i = l.indexOf(c); val k = i + by; if (i < 0 || k !in l.indices) return false; l = l.toMutableList().also { it.removeAt(i); it.add(k, c) }; return true }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { c -> key(c) {
        val up = held == c; val z by animateFloatAsState(if (up) 1.04f else 1f, spring(.6f, 500f), label = "")
        Row(Modifier.zIndex(if (up) 1f else 0f).graphicsLayer { translationY = if (up) dy else 0f; scaleX = z; scaleY = z }.fillMaxWidth().height(56.dp).clip(R20).background(c.c)
            .semantics(true) { customActions = listOf(CustomAccessibilityAction(tr("Move up")) { move(c, -1).also { save() } }, CustomAccessibilityAction(tr("Move down")) { move(c, 1).also { save() } }) }.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(c.icon, null, tint = Color.White); Txt(c.label, T.h3, Color.White, Modifier.weight(1f).padding(start = 12.dp), 1)
            if (plain) { RoundBtn(Icons.Rounded.KeyboardArrowUp, "Move up", Color.White.copy(alpha = .2f), Color.White, 46.dp) { move(c, -1); save() }; Spacer(Modifier.width(6.dp)); RoundBtn(Icons.Rounded.KeyboardArrowDown, "Move down", Color.White.copy(alpha = .2f), Color.White, 46.dp) { move(c, 1); save() } }
            else Box(Modifier.size(52.dp).pointerInput(c) {
                detectDragGestures({ held = c; dy = 0f; hap.performHapticFeedback(HapticFeedbackType.LongPress) }, { held = null; dy = 0f; save() }, { held = null; dy = 0f; save() }) { ch, by ->
                    ch.consume(); dy += by.y
                    if (dy > high / 2 && move(c, 1)) { dy -= high; hap.performHapticFeedback(HapticFeedbackType.TextHandleMove) } else if (dy < -high / 2 && move(c, -1)) { dy += high; hap.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
            }, Alignment.Center) { Icon(Icons.Rounded.DragHandle, "Drag to move", tint = Color.White) }
        }
    } } }
}

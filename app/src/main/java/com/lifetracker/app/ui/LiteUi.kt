package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.Reminder
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

/** The Lite version: number boxes instead of sliders, no motion, larger text, one plain look and far fewer things on each page. */
val LocalPlain = staticCompositionLocalOf { false }
val Store.lite get() = edition.plain
/** False while a section in Lite shows only its main fields. */
val LocalMore = compositionLocalOf { true }
/** A field most people can do without. show: it has a value on this day, so it stays visible. */
@Composable fun Extra(show: Boolean = false, content: @Composable () -> Unit) { if (LocalMore.current || show) content() }

// ---------- number boxes ----------
/** Minus, the value, plus. The box opens a number pad; holding a button moves ten steps. */
@Composable fun NumberBox(label: String, text: String?, level: Int = 0, less: (Int) -> Unit, more: (Int) -> Unit, type: (() -> Unit)?) { val t = tone(level)
    @Composable fun key(i: ImageVector, d: String, f: (Int) -> Unit) = Box(Modifier.size(58.dp).tap(R16, onLong = { f(10) }) { f(1) }.background(pal.sunk).semantics { spoken = "$d, $label"; role = Role.Button }, Alignment.Center) { Icon(i, null, Modifier.size(30.dp), tint = pal.ink) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { key(Icons.Rounded.Remove, "Less", less)
        Box(Modifier.weight(1f).heightIn(min = 58.dp).then(if (type != null) Modifier.tap(R16, onClick = type) else Modifier.clip(R16)).background(if (level > 0) t.soft else pal.card).border(2.dp, if (level > 0) t.text.copy(alpha = .5f) else pal.dim.copy(alpha = .5f), R16).semantics { spoken = "$label, ${text ?: "not set"}"; role = Role.Button }.padding(horizontal = 12.dp, vertical = 8.dp), Alignment.Center) { if (text == null) Txt(if (type == null) "–" else "Tap to type", T.h3, pal.dim, max = 1) else Txt(text, T.h1.copy(fontSize = 24.sp), if (level > 0) t.text else pal.ink, max = 1) }
        key(Icons.Rounded.Add, "More", more) } }
/** Label on its own line, then the number box. Stands in for every slider with a name. */
@Composable fun NumberRow(label: String, value: Double?, from: Double, to: Double, step: Double, start: Double, say: (Double) -> String, level: (Double) -> Int = { 0 }, icon: ImageVector? = iconFor(label), exact: (() -> Unit)? = null, extra: (@Composable RowScope.() -> Unit)? = null, set: (Double) -> Unit) { var o by remember { mutableStateOf(false) }
    fun move(k: Int) = set(if (value == null) start.coerceIn(from, to) else (round((value + k * step) / step) * step).coerceIn(min(from, value), max(to, value)))
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Icon(icon, null, Modifier.size(22.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(8.dp)) }; Txt(label, T.h3, m = Modifier.weight(1f)); if (extra != null) extra() }
        NumberBox(label, value?.let(say), value?.let(level) ?: 0, { move(-it) }, { move(it) }) { if (exact != null) exact() else o = true } }
    if (o) NumSheet(label, "", value, clear = false, max = to, onClose = { o = false }) { v -> o = false; if (v != null) set(v.coerceIn(from, to)) } }

/** A box you type digits into with the phone's own keyboard. */
@Composable private fun Digits(label: String, v: String, m: Modifier, first: Boolean = false, set: (String) -> Unit) { val fr = remember { FocusRequester() }; if (first) LaunchedEffect(Unit) { delay(300); runCatching { fr.requestFocus() } }; var f by remember { mutableStateOf(TextFieldValue(v, TextRange(v.length))) }; Column(m, horizontalAlignment = Alignment.CenterHorizontally) { Txt(label, T.h3, pal.dim)
    BasicTextField(f, { n -> val d = n.text.filter(Char::isDigit).take(2); f = n.copy(text = d, selection = TextRange(min(n.selection.end, d.length))); set(d) }, Modifier.padding(top = 6.dp).fillMaxWidth().clip(R16).background(pal.sunk).focusRequester(fr).onFocusChanged { if (it.isFocused) f = f.copy(selection = TextRange(0, f.text.length)) }.semantics { spoken = label }.padding(16.dp), textStyle = T.huge.copy(color = pal.ink, textAlign = TextAlign.Center), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), cursorBrush = SolidColor(pal.go)) } }
/** Hours and minutes as two boxes. */
@Composable fun PlainDuration(title: String, start: Int?, c: Color, onClose: () -> Unit, onSave: (Int?) -> Unit) { var h by rememberSaveable { mutableStateOf(start?.let { "${it / 60}" } ?: "") }; var m by rememberSaveable { mutableStateOf(start?.let { "${it % 60}" } ?: "") }; val t = (h.toIntOrNull() ?: 0) * 60 + (m.toIntOrNull() ?: 0); val bad = (m.toIntOrNull() ?: 0) > 59 || t > 1439
    Sheet(title, onClose) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Digits("Hours", h, Modifier.weight(1f), true) { h = it }; Digits("Minutes", m, Modifier.weight(1f)) { m = it } }; if (bad) Txt("Minutes go up to 59, and a day has 24 hours.", T.small, tone(1).text)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { BigButton("Clear", pal.sunk, pal.ink, Modifier.weight(.7f), null) { onSave(null) }; BigButton("Save", c, Color.White, Modifier.weight(1f), Icons.Rounded.Check, !bad && (h.isNotEmpty() || m.isNotEmpty())) { onSave(t) } } } }

/** One day back or forward. Large text gets a line for each. */
@Composable fun DaySteps(day: Int, today: Int, go: (Int) -> Unit) { val tall = LocalDensity.current.fontScale > 1.45f; @Composable fun back(m: Modifier) = BigButton("Day before", pal.card, pal.ink, m, Icons.Rounded.ChevronLeft) { go(day - 1) }
    @Composable fun next(m: Modifier) = BigButton("Day after", pal.card, pal.ink, m, Icons.Rounded.ChevronRight, day < today) { go(day + 1) }
    if (tall) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { back(Modifier); if (day < today) next(Modifier) } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { back(Modifier.weight(1f)); next(Modifier.weight(1f)) } }

/** The whole introduction to Lite. */
@Composable fun LiteHow() { Txt("Three things to know", T.huge); listOf(Triple("1", "Log today", "Press the big button and fill in what you know. Leave the rest empty."), Triple("2", "Results tell you what helps", "Plain sentences, with one thing to do. They start after three days."), Triple("3", "Want more?", "Pick another version at the top of Settings. Nothing gets lost.")).forEach { (n, t, s) -> Panel { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(52.dp).clip(CircleShape).background(pal.btn), Alignment.Center) { Txt(n, T.h1, Color.White) }; Column(Modifier.padding(start = 16.dp)) { Txt(t, T.h2); Txt(s, T.body, pal.dim) } } } } }

// ---------- a day you forgot ----------
/** Yesterday has nothing in it. One tap opens it, the cross hides the card until tomorrow. */
@Composable fun Missed(ctx: Ctx) { val y = ctx.today - 1; val st = ctx.store; if (st.demo || y < ctx.data.start || !st.day(y).isEmpty || ctx.e.daysLogged == 0 || st.pref("missed") == "${ctx.today}") return
    Panel(color = tone(3).soft, on = tone(3).text, pad = 14.dp, onClick = { ctx.nav.go(Page.Log(y)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.EventBusy, null, Modifier.size(34.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Yesterday is empty", T.h2); Txt("Fill it in while you still remember", T.small) }; RoundBtn(Icons.Rounded.Close, "Not now", Color.Transparent, tone(3).text, 44.dp) { st.setPref("missed", "${ctx.today}") } } } }

// ---------- pages ----------
@Composable private fun Big(t: String, s: String, i: ImageVector, c: Color, end: (@Composable () -> Unit)? = null, f: () -> Unit) = Panel(pad = 14.dp, rise = false, onClick = f) { Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).clip(CircleShape).background(c), Alignment.Center) { Icon(i, null, Modifier.size(28.dp), tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(t, T.h2); if (s.isNotEmpty()) Txt(s, T.body, pal.dim) }; if (end != null) end() else Icon(Icons.Rounded.ChevronRight, null, Modifier.size(30.dp), tint = pal.dim) } }

/** A finding: what happened, and what would change it. */
@Composable fun Found(f: Finding, big: Boolean = false) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { Txt(f.fact, T.body); if (f.next.isNotEmpty()) Txt(f.next, if (big) T.h2 else T.h3, pal.go) }

/** Today in Lite: how the day went, the way to the log, and one thing worth doing. */
@Composable fun LiteHome() { val ctx = LocalCtx.current; val nav = ctx.nav; val p = remember(ctx.snap) { Plainly(ctx.snap) }; val done = !ctx.store.day(ctx.today).isEmpty; val list = rememberLazyListState(); val again = nav.again; LaunchedEffect(again) { if (again > 0) list.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), list, PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Txt("${tr(Fmt.WDL[Fmt.wd(ctx.today) - 1])}, ${tr(Fmt.dm(ctx.today))}", T.h1, m = Modifier.padding(horizontal = 4.dp).semantics { heading() }, raw = true) }
        item { Panel(rise = false) { if (p.dayWord == null) { Txt("Nothing logged yet", T.huge); Txt("It takes about a minute.", T.body, pal.dim) } else { Txt(if (p.dayIsToday) "Today" else "The last day you logged", T.h3, pal.dim); Txt(p.dayWord, T.huge); Txt("${Fmt.n0(p.dayScore!!)} of 100", T.h2, pal.dim); p.dayWhy?.let { Txt(it, T.body, m = Modifier.padding(top = 8.dp)) } }
            Spacer(Modifier.height(16.dp)); BigButton(if (done) "Add to today" else "Log today", icon = if (done) Icons.Rounded.Edit else Icons.Rounded.EditNote) { nav.go(Page.Log(ctx.today)) } } }
        // at most one of these at a time
        item { if (!ctx.store.demo) { if (ctx.data.breakOn(ctx.today) != null || ctx.e.gap() > 1) BreakCard(ctx) else if (ctx.data.checkinDue(ctx.today)) CheckinCard(ctx) else if (ctx.e.gap() > 0) Missed(ctx) else LetterHere(ctx) } }
        item { LiteFlight(ctx) }
        item { val f = p.first; Panel(rise = false) { if (!p.enough) { Txt("What helps you", T.h3, pal.dim); Txt("Shows up here after three logged days.", T.body, m = Modifier.padding(top = 4.dp)) } else { if (f != null) { Txt("One thing to do", T.h3, pal.dim); Spacer(Modifier.height(6.dp)); Found(f, true) }; p.best?.let { if (f != null) Spacer(Modifier.height(20.dp)); Txt("Going well", T.h3, pal.dim); Spacer(Modifier.height(6.dp)); Found(it) }; if (f == null && p.best == null) Txt("Nothing stands out this week.", T.body) } } }
        item { BackupWarn(ctx) } } }

/** What the last days say: a verdict, what could change, what goes well, and the averages behind it. */
@Composable fun LiteResults() { val ctx = LocalCtx.current; var t by rememberSaveable { mutableStateOf("7 days") }; val p = remember(ctx.snap, t) { Plainly(ctx.snap, t.substringBefore(" ").toInt()) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Txt("Results", T.h1, m = Modifier.padding(horizontal = 4.dp).semantics { heading() }) }
        item { Choice(listOf("7 days", "30 days"), t, label = { it }) { t = it } }
        if (!p.enough) { item { Panel(rise = false) { Txt("Not enough days yet", T.h2); Txt("Results show up here after three logged days.", T.body, pal.dim, Modifier.padding(top = 4.dp)) } }; return@LazyColumn }
        p.weekWord?.let { w -> item { Panel(rise = false) { Txt(w, T.huge); Txt("${Fmt.n0(p.weekScore!!)} of 100 on average", T.h2, pal.dim); p.weekThan?.let { Txt(it, T.body, m = Modifier.padding(top = 8.dp)) } } } }
        val low = p.all.filter { it.way < 0 }.take(3); val good = p.all.filter { it.way > 0 }.take(3); val plain = p.all.filter { it.way == 0 }
        if (low.isNotEmpty()) item { Panel(rise = false) { Txt("What you could change", T.h3, pal.dim, Modifier.semantics { heading() }); low.forEach { Spacer(Modifier.height(12.dp)); Found(it) } } }
        if (good.isNotEmpty()) item { Panel(rise = false) { Txt("What goes well", T.h3, pal.dim, Modifier.semantics { heading() }); good.forEach { Spacer(Modifier.height(12.dp)); Found(it) } } }
        if (plain.isNotEmpty()) item { Panel(rise = false) { Txt("Good to know", T.h3, pal.dim, Modifier.semantics { heading() }); plain.forEach { Spacer(Modifier.height(12.dp)); Found(it) } } }
        if (p.means.isNotEmpty()) item { Panel(rise = false) { Txt("A day on average", T.h3, pal.dim, Modifier.semantics { heading() }); Spacer(Modifier.height(4.dp)); p.means.forEach { m -> Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).tap(R16, give = .99f) { m.s.cat?.let { ctx.nav.go(Page.Line(it)) } }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(m.s.label, T.h3); p.aim(m.s).let { if (it.isNotEmpty()) Txt(it, T.small, pal.dim) } }; Txt(Calm.say(m.s, m.now), T.h2) } } } } } }

/** One part of life in Lite, without the strip of pictures and the big ring: its name, a way back, and what the week says about it. */
@Composable fun LiteLine(c: Cat, page: @Composable () -> Unit) { val ctx = LocalCtx.current; Column(Modifier.fillMaxSize().statusBarsPadding()) { Row(Modifier.padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back") { ctx.nav.back() }; Txt(if (c == Cat.FIN) "Money" else c.label, T.h1, m = Modifier.padding(start = 16.dp).semantics { heading() }) }; Box(Modifier.weight(1f)) { page() } } }
/** What the week says about [c]. */
@Composable fun LiteSays(c: Cat) { val ctx = LocalCtx.current; val p = remember(ctx.snap) { Plainly(ctx.snap) }; val l = p.of(c); if (l.isNotEmpty()) Panel(rise = false) { Txt("The last 7 days", T.h3, pal.dim); l.forEach { Spacer(Modifier.height(12.dp)); Found(it) } } }
/** Money in Lite: what is still free, the month in three lines, and two buttons. */
fun LazyListScope.liteMoney(ctx: Ctx) { val m = ctx.snap.money
    item { Panel(rise = false) { if (!m.known) { Txt("How much can you spend?", T.h1); Txt("Type your balance once, and the app works it out for every day.", T.body, pal.dim, Modifier.padding(top = 4.dp)); Spacer(Modifier.height(16.dp)); BigButton("Type my balance", icon = Icons.Rounded.Edit) { ctx.nav.go(Page.Sub("Money check-in")) } }
        else { Txt("You can spend", T.h3, pal.dim); Txt("${Fmt.n0(m.safeToSpend)} lei a day", T.huge); Txt("Until the month ends, after bills and savings.", T.body, pal.dim, Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(16.dp)); BigButton("Add a purchase", if (m.known) pal.btn else pal.sunk, if (m.known) Color.White else pal.ink, icon = Icons.Rounded.Add) { ctx.quick("Expense") }; Spacer(Modifier.height(12.dp)); BigButton("Can I afford it?", pal.sunk, pal.ink, icon = Icons.Rounded.QuestionAnswer) { ctx.quick("Afford") } } }
    item { CaughtCard(ctx) }
    item { Panel(rise = false) { Txt("This month", T.h3, pal.dim); KV("Spent", "${Fmt.n0(m.now.spent)} lei", icon = null); if (m.totalBudget.ok) KV("Left of the budget", "${Fmt.n0(m.totalBudget - m.now.spent)} lei", icon = null); if (m.now.income > 0) KV("Came in", "${Fmt.n0(m.now.income)} lei", icon = null) } }
    item { LiteSays(Cat.FIN) } }

@Composable private fun Plainer(t: String, i: ImageVector, s: String = "", f: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).tap(R16, give = .99f, onClick = f).padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(i, null, Modifier.size(26.dp), tint = pal.go); Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(t, T.h2); if (s.isNotEmpty()) Txt(s, T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }

/** More in Lite: a plain list. */
@Composable fun LiteMore() { val ctx = LocalCtx.current; val b = backupState(ctx); fun go(p: String) = ctx.nav.go(Page.Sub(p))
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { item { Txt("More", T.h1, m = Modifier.padding(horizontal = 4.dp).semantics { heading() }) }
        item { Panel(pad = 12.dp, rise = false) { Plainer("Goals", Icons.Rounded.Flag) { go("Goals") }; if (Cat.HABITS in ctx.cats) Plainer("Habits", Icons.Rounded.Checklist) { go("Habits") }; if (Cat.FIN in ctx.cats) Plainer("Money", Icons.Rounded.AccountBalanceWallet) { ctx.nav.go(Page.Line(Cat.FIN)) }; if (ctx.data.trackers.isNotEmpty()) Plainer("Trackers", Icons.Rounded.PlaylistAdd) { go("Trackers") }; Plainer("Notes", Icons.Rounded.EditNote) { go("Journal") }; Plainer("Take a break", Icons.Rounded.PauseCircle, "Sick or away? Your streaks wait") { ctx.quick("Break") } } }
        item { Panel(pad = 12.dp, rise = false) { Plainer("Reminders", Icons.Rounded.Notifications) { go("Reminders") }; Plainer("Backup", Icons.Rounded.SaveAlt, b.title) { go("Backup") }; Plainer("Settings", Icons.Rounded.Settings) { go("Settings") }; Plainer("Help", Icons.AutoMirrored.Rounded.HelpOutline) { go("Guide") } } } } }

/** Until 1 January 2027, without the show. */
@Composable fun LiteWait(ctx: Ctx) { val st = ctx.store; val ask = !Reminder.allowed(androidx.compose.ui.platform.LocalContext.current); var left by remember { mutableIntStateOf(LOCK - ctx.today) }; LaunchedEffect(Unit) { while (true) { delay(1000); st.tick(); left = LOCK - st.today } }; fun go(p: String) = ctx.nav.go(Page.Sub(p))
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 70.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Panel(color = pal.btn, on = Color.White, rise = false) { Txt(if (ctx.data.name.isEmpty()) "Hello" else "Hello, ${ctx.data.name}", T.h1); Txt(if (left == 1) "Logging opens tomorrow, on 1 January 2027." else "Logging opens on 1 January 2027, in $left days.", T.h3, m = Modifier.padding(top = 6.dp)); Txt("Until then you can set your goals below.", T.body, m = Modifier.padding(top = 6.dp)) } }
        item { GoalRoom(ctx) }
        item { Big("Settings", "Version, language, name and reminders", Icons.Rounded.Settings, Color(0xFF54645F)) { go("Settings") } }; item { Big("Backup", backupState(ctx).title, Icons.Rounded.SaveAlt, Cat.FIN.c) { go("Backup") } }; item { Big("See an example", "Look around with sample data", Icons.Rounded.Visibility, Cat.PROD.c) { st.mark("sample"); st.switchDemo(true) } }
        if (ask) item { AskNotes() } } }

/** Three large buttons at the bottom. */
@Composable fun LiteBar(nav: Nav, ctx: Ctx) { val t = nav.top; Row(Modifier.fillMaxWidth().background(pal.card).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
    @Composable fun tab(i: ImageVector, l: String, on: Boolean, f: () -> Unit) = Column(Modifier.weight(1f).tap(R20, onClick = f).semantics { selected = on; role = Role.Tab }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(i, null, Modifier.size(28.dp), tint = if (on) pal.go else pal.dim); Fit(l, T.h3, if (on) pal.go else pal.dim) }
    tab(Icons.Rounded.Today, "Today", t == Page.Home) { if (nav.top == Page.Home) nav.again++ else nav.go(Page.Home) }; tab(Icons.Rounded.Insights, "Results", t is Page.Insight) { nav.go(Page.Insight()) }; tab(Icons.Rounded.Menu, "More", t == Page.You || t is Page.Line) { nav.go(Page.You) } } }

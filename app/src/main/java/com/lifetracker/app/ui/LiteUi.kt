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
        Box(Modifier.weight(1f).heightIn(min = 58.dp).then(if (type != null) Modifier.tap(R16, onClick = type) else Modifier.clip(R16)).background(if (level > 0) t.soft else pal.card).border(2.dp, if (level > 0) t.text.copy(alpha = .5f) else pal.dim.copy(alpha = .5f), R16).semantics { spoken = "$label, ${text ?: "not set"}"; role = Role.Button }.padding(horizontal = 10.dp, vertical = 8.dp), Alignment.Center) { if (text == null) Txt(if (type == null) "–" else "Tap to type", T.h3, pal.dim, max = 1) else Txt(text, T.h1.copy(fontSize = 24.sp), if (level > 0) t.text else pal.ink, max = 1) }
        key(Icons.Rounded.Add, "More", more) } }
/** Label on its own line, then the number box. Stands in for every slider with a name. */
@Composable fun NumberRow(label: String, value: Double?, from: Double, to: Double, step: Double, start: Double, say: (Double) -> String, level: (Double) -> Int = { 0 }, icon: ImageVector? = iconFor(label), exact: (() -> Unit)? = null, extra: (@Composable RowScope.() -> Unit)? = null, set: (Double) -> Unit) { var o by remember { mutableStateOf(false) }
    fun move(k: Int) = set(if (value == null) start.coerceIn(from, to) else (round((value + k * step) / step) * step).coerceIn(min(from, value), max(to, value)))
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Icon(icon, null, Modifier.size(22.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(8.dp)) }; Txt(label, T.h3, m = Modifier.weight(1f)); if (extra != null) extra() }
        NumberBox(label, value?.let(say), value?.let(level) ?: 0, { move(-it) }, { move(it) }) { if (exact != null) exact() else o = true } }
    if (o) NumSheet(label, "", value, clear = false, max = to, onClose = { o = false }) { v -> o = false; if (v != null) set(v.coerceIn(from, to)) } }

/** A box you type digits into with the phone's own keyboard. */
@Composable private fun Digits(label: String, v: String, m: Modifier, first: Boolean = false, set: (String) -> Unit) { val fr = remember { FocusRequester() }; if (first) LaunchedEffect(Unit) { delay(300); runCatching { fr.requestFocus() } }; var f by remember { mutableStateOf(TextFieldValue(v, TextRange(v.length))) }; Column(m, horizontalAlignment = Alignment.CenterHorizontally) { Txt(label, T.h3, pal.dim)
    BasicTextField(f, { n -> val d = n.text.filter(Char::isDigit).take(2); f = n.copy(text = d, selection = TextRange(min(n.selection.end, d.length))); set(d) }, Modifier.padding(top = 6.dp).fillMaxWidth().clip(R16).background(pal.sunk).focusRequester(fr).onFocusChanged { if (it.isFocused) f = f.copy(selection = TextRange(0, f.text.length)) }.semantics { spoken = label }.padding(14.dp), textStyle = T.huge.copy(color = pal.ink, textAlign = TextAlign.Center), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), cursorBrush = SolidColor(pal.go)) } }
/** Hours and minutes as two boxes. */
@Composable fun PlainDuration(title: String, start: Int?, c: Color, onClose: () -> Unit, onSave: (Int?) -> Unit) { var h by rememberSaveable { mutableStateOf(start?.let { "${it / 60}" } ?: "") }; var m by rememberSaveable { mutableStateOf(start?.let { "${it % 60}" } ?: "") }; val t = (h.toIntOrNull() ?: 0) * 60 + (m.toIntOrNull() ?: 0); val bad = (m.toIntOrNull() ?: 0) > 59 || t > 1439
    Sheet(title, onClose) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Digits("Hours", h, Modifier.weight(1f), true) { h = it }; Digits("Minutes", m, Modifier.weight(1f)) { m = it } }; if (bad) Txt("Minutes go up to 59, and a day has 24 hours.", T.small, tone(1).text)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { BigButton("Clear", pal.sunk, pal.ink, Modifier.weight(.7f), null) { onSave(null) }; BigButton("Save", c, Color.White, Modifier.weight(1f), Icons.Rounded.Check, !bad && (h.isNotEmpty() || m.isNotEmpty())) { onSave(t) } } } }

/** One day back or forward. Large text gets a line for each. */
@Composable fun DaySteps(day: Int, today: Int, go: (Int) -> Unit) { val tall = LocalDensity.current.fontScale > 1.45f; @Composable fun back(m: Modifier) = BigButton("Day before", pal.card, pal.ink, m, Icons.Rounded.ChevronLeft) { go(day - 1) }
    @Composable fun next(m: Modifier) = BigButton("Day after", pal.card, pal.ink, m, Icons.Rounded.ChevronRight, day < today) { go(day + 1) }
    if (tall) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { back(Modifier); if (day < today) next(Modifier) } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { back(Modifier.weight(1f)); next(Modifier.weight(1f)) } }

/** The whole introduction to Lite. */
@Composable fun LiteHow() { Txt("Three things to know", T.huge); listOf(Triple("1", "Log today", "Press the big green button and type what you know. Leave the rest empty."), Triple("2", "Home shows how it goes", "One score for the day, from 0 to 100. Green is good."), Triple("3", "Want more?", "Pick another version at the top of Settings. Nothing gets lost.")).forEach { (n, t, s) -> Panel { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(52.dp).clip(CircleShape).background(pal.btn), Alignment.Center) { Txt(n, T.h1, Color.White) }; Column(Modifier.padding(start = 14.dp)) { Txt(t, T.h2); Txt(s, T.body, pal.dim) } } } } }

// ---------- a day you forgot ----------
/** Yesterday has nothing in it. One tap opens it, the cross hides the card until tomorrow. */
@Composable fun Missed(ctx: Ctx) { val y = ctx.today - 1; val st = ctx.store; if (st.demo || y < ctx.data.start || !st.day(y).isEmpty || ctx.e.daysLogged == 0 || st.pref("missed") == "${ctx.today}") return
    Panel(color = tone(3).soft, on = tone(3).text, pad = 14.dp, onClick = { ctx.nav.go(Page.Log(y)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.EventBusy, null, Modifier.size(34.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Yesterday is empty", T.h2); Txt("Fill it in while you still remember", T.small) }; RoundBtn(Icons.Rounded.Close, "Not now", Color.Transparent, tone(3).text, 44.dp) { st.setPref("missed", "${ctx.today}") } } } }

// ---------- pages ----------
@Composable private fun Big(t: String, s: String, i: ImageVector, c: Color, end: (@Composable () -> Unit)? = null, f: () -> Unit) = Panel(pad = 14.dp, rise = false, onClick = f) { Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).clip(CircleShape).background(c), Alignment.Center) { Icon(i, null, Modifier.size(28.dp), tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Txt(t, T.h2); if (s.isNotEmpty()) Txt(s, T.body, pal.dim) }; if (end != null) end() else Icon(Icons.Rounded.ChevronRight, null, Modifier.size(30.dp), tint = pal.dim) } }

/** Home in Lite: how you're doing, one big button, today's habits, and one line for each part of life. */
@Composable fun LiteHome() { val ctx = LocalCtx.current; val e = ctx.e; val nav = ctx.nav; val hr = rememberHour(); val done = !ctx.store.day(ctx.today).isEmpty; val v = e[S.LIFE][e.li]; val lv = Level.score(v, e.target(null)); val list = rememberLazyListState(); val again = nav.again; LaunchedEffect(again) { if (again > 0) list.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), list, PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Column(Modifier.padding(horizontal = 4.dp)) { Txt((if (hr < 5) "Good night" else if (hr < 12) "Good morning" else if (hr < 18) "Good afternoon" else "Good evening").let { if (ctx.data.name.isEmpty()) it else it + ", " + ctx.data.name }, T.h1); Txt("${tr(Fmt.WDL[Fmt.wd(ctx.today) - 1])}, ${tr(Fmt.dm(ctx.today))}", T.h3, pal.dim, raw = true) } }
        item { if (done) Panel(color = tone(5).soft, on = tone(5).text, pad = 16.dp, rise = false) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CheckCircle, null, Modifier.size(34.dp)); Txt("Today is logged", T.h2, m = Modifier.weight(1f).padding(horizontal = 12.dp)) }; Spacer(Modifier.height(12.dp)); BigButton("Change or add something", pal.btn, icon = Icons.Rounded.Edit) { nav.go(Page.Log(ctx.today)) } }
            else Row(Modifier.fillMaxWidth().heightIn(min = 84.dp).tap(R28) { nav.go(Page.Log(ctx.today)) }.background(pal.btn).semantics { role = Role.Button }.padding(18.dp), Arrangement.Center, Alignment.CenterVertically) { Icon(Icons.Rounded.EditNote, null, Modifier.size(40.dp), tint = Color.White); Txt("Log today", T.h1.copy(fontSize = 30.sp, lineHeight = 34.sp), Color.White, Modifier.padding(start = 12.dp)) } }
        item { LetterHere(ctx) }
        if (!ctx.store.demo && ctx.data.checkinDue(ctx.today)) item { CheckinCard(ctx) }
        if (!ctx.store.demo && (ctx.data.breakOn(ctx.today) != null || e.gap() > 0)) item { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { BreakCard(ctx); BackCard(ctx); if (e.gap() < 2) Missed(ctx) } }
        item { Panel(rise = false) { Txt(if (e.li == e.ti) "Your score today" else "Your score yesterday", T.h3, pal.dim); if (!v.ok) Txt("It shows up once a day is logged.", T.h2, m = Modifier.padding(top = 4.dp)) else { Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.n0(v), T.giant, tone(lv).text, max = 1); Column(Modifier.padding(start = 16.dp)) { Txt(LEVEL_NAMES[lv], T.h2, tone(lv).text); Txt("out of 100", T.body, pal.dim) } }; ctx.snap.say.home.firstOrNull()?.let { Txt(it.text, T.body, m = Modifier.padding(top = 6.dp)) } } } }
        if (Cat.HABITS in ctx.cats && (0 until HABIT_SLOTS).any { ctx.data.habitName(it, ctx.today).isNotBlank() }) item { Panel(rise = false) { Txt("Habits today", T.h2); Spacer(Modifier.height(10.dp)); Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { CompositionLocalProvider(LocalTint provides Cat.HABITS.mark) { HabitTicks(ctx.today) } } } }
        if (e.daysLogged > 0) item { CalmCard(ctx) }
        items(ctx.cats.filter { it != Cat.HABITS }, key = { it.name }) { c -> val x = e[S.of(c)][e.li]; Big(c.label, keyLine(ctx, c, e.li), c.icon, c.c, { LevelTag(Fmt.n0(x), Level.score(x, e.target(c)), T.h2) }) { nav.go(Page.Line(c)) } }
        item { BackupWarn(ctx) } } }

/** More in Lite: the few pages that matter. */
@Composable fun LiteMore() { val ctx = LocalCtx.current; val b = backupState(ctx); fun go(p: String) = ctx.nav.go(Page.Sub(p))
    PageList("More", false) { item { Big("Settings", "Version, language, name and reminders", Icons.Rounded.Settings, Color(0xFF54645F)) { go("Settings") } }; item { Big("Goals", "What counts as a good day", Icons.Rounded.Flag, YES) { go("Goals") } }; if (Cat.HABITS in ctx.cats) item { Big("Habits", "Add, rename or stop habits", Icons.Rounded.Checklist, Cat.HABITS.c) { go("Habits") } }; item { Big("Trackers", "Anything else you want to count", Icons.Rounded.PlaylistAdd, Cat.PROD.c) { go("Trackers") } }; item { Big("Take a break", "Sick or away? Your streaks wait", Icons.Rounded.PauseCircle, Color(0xFFC96A00)) { ctx.quick("Break") } }
        item { Big(GOING, "Averages and what they mean", Icons.Rounded.Insights, YES) { go(GOING) } }; item { Big("My notes", "What you wrote each day", Icons.Rounded.AutoStories, Cat.MOOD.c) { go("Journal") } }; item { Big("Looking back", "Your weeks, months and years", Icons.Rounded.DateRange, Cat.PROD.c) { go("Recaps") } }; item { Big("Backup", b.title, Icons.Rounded.SaveAlt, if (b.level >= 5) YES else NO) { go("Backup") } }; item { Big("Help", "How everything works", Icons.AutoMirrored.Rounded.MenuBook, Cat.HEALTH.c) { go("Guide") } } } }

/** Until 1 January 2027, without the show. */
@Composable fun LiteWait(ctx: Ctx) { val st = ctx.store; val ask = !Reminder.allowed(androidx.compose.ui.platform.LocalContext.current); var left by remember { mutableIntStateOf(LOCK - ctx.today) }; LaunchedEffect(Unit) { while (true) { delay(1000); st.tick(); left = LOCK - st.today } }; fun go(p: String) = ctx.nav.go(Page.Sub(p))
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 70.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Panel(color = pal.btn, on = Color.White, rise = false) { Txt(if (ctx.data.name.isEmpty()) "Hello" else "Hello, ${ctx.data.name}", T.h1); Txt(if (left == 1) "Logging opens tomorrow, on 1 January 2027." else "Logging opens on 1 January 2027, in $left days.", T.h3, m = Modifier.padding(top = 6.dp)); Txt("Until then you can set your goals below.", T.body, m = Modifier.padding(top = 6.dp)) } }
        item { GoalRoom(ctx) }
        item { Big("Settings", "Version, language, name and reminders", Icons.Rounded.Settings, Color(0xFF54645F)) { go("Settings") } }; item { Big("Backup", backupState(ctx).title, Icons.Rounded.SaveAlt, Cat.FIN.c) { go("Backup") } }; item { Big("See an example", "Look around with sample data", Icons.Rounded.Visibility, Cat.PROD.c) { st.mark("sample"); st.switchDemo(true) } }
        if (ask) item { AskNotes() } } }

/** Three large buttons at the bottom. */
@Composable fun LiteBar(nav: Nav, ctx: Ctx) { val t = nav.top; Row(Modifier.fillMaxWidth().background(pal.card).navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
    @Composable fun tab(i: ImageVector, l: String, on: Boolean, f: () -> Unit) = Column(Modifier.weight(1f).tap(R20, onClick = f).background(if (on) pal.btn.copy(alpha = if (pal.dark) .35f else .16f) else Color.Transparent).semantics { selected = on; role = Role.Tab }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(i, null, Modifier.size(30.dp), tint = if (on) pal.go else pal.dim); Fit(l, T.h3, if (on) pal.go else pal.dim) }
    tab(Icons.Rounded.Home, "Home", t == Page.Home || t is Page.Line) { if (nav.top == Page.Home) nav.again++ else nav.go(Page.Home) }; tab(Icons.Rounded.EditNote, "Log", false) { nav.go(Page.Log(ctx.today)) }; tab(Icons.Rounded.Menu, "More", t == Page.More) { nav.go(Page.More) } } }

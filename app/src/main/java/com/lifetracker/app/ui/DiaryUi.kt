package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*

/** The note of a day while it is being written. Saved half a second after the last key, and when you leave. */
@Composable fun rememberNote(ctx: Ctx, day: Int, /** A question put in but not answered yet. It isn't saved on its own. */ asked: () -> String = { "" }): MutableState<TextFieldValue> { val saved = ctx.store.day(day).note; val t = remember(day) { mutableStateOf(TextFieldValue(saved, TextRange(saved.length))) }; var sent by remember(day) { mutableStateOf(saved) }; val cx by rememberUpdatedState(ctx)
    fun kept(): String { val x = t.value.text; val q = asked(); return if (q.isNotEmpty() && x.trimEnd().endsWith(q)) x.trimEnd().removeSuffix(q).trimEnd() else x }
    fun flush() { val x = kept(); if (x != sent) { sent = x; cx.log(day) { it.copy(note = x) } } }
    // changed from outside: cleared, or taken back with Undo
    LaunchedEffect(saved) { if (saved != sent) { sent = saved; t.value = TextFieldValue(saved, TextRange(saved.length)) } }
    LaunchedEffect(t.value.text) { if (kept() != sent) { delay(500); flush() } }
    val own = LocalLifecycleOwner.current; DisposableEffect(day, own) { val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) flush() }; own.lifecycle.addObserver(o); onDispose { own.lifecycle.removeObserver(o); flush() } }
    return t }
private fun TextFieldValue.cap() = if (text.length <= Diary.LONG) this else TextFieldValue(text.take(Diary.LONG), TextRange(Diary.LONG))
/** Adds a line at the end and puts the cursor after it. */
private fun TextFieldValue.plus(s: String): TextFieldValue { val x = text.trimEnd() + (if (text.isBlank()) "" else if (s.startsWith("#")) " " else "\n\n") + s; return TextFieldValue(x, TextRange(x.length)).cap() }

@Composable private fun Paper(v: TextFieldValue, hint: String, lines: Int, m: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = T.body, on: (TextFieldValue) -> Unit) = BasicTextField(v, { on(it.cap()) }, m.fillMaxWidth().clip(R20).background(pal.sunk).padding(16.dp), textStyle = style.copy(color = pal.ink), cursorBrush = SolidColor(pal.go), minLines = lines, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), decorationBox = { f -> Box { if (v.text.isEmpty()) Txt(hint, style, pal.dim); f() } })

/** The note at the bottom of a day, with a way to the full page. */
@Composable fun NoteCard(ctx: Ctx, day: Int) { var t by rememberNote(ctx, day); Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.EditNote); Txt("Note", T.h2, m = Modifier.weight(1f).padding(start = 10.dp)); Pill("Full page", icon = Icons.Rounded.OpenInFull) { ctx.nav.go(Page.Sub("note:$day")) } }; Spacer(Modifier.height(10.dp)); Paper(t, "Anything that explains this day", 2) { t = it } } }

/** A whole page for one day: how you feel, something to write on, and a question when the page stays empty. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun NoteScreen(day: Int) { val ctx = LocalCtx.current; val st = ctx.store; val plain = LocalPlain.current; if (!st.demo && ctx.today < LOCK || day > ctx.today) { PageList("Journal") { item { Empty("Logging opens on 1 January 2027.") } }; return }
    var asked by rememberSaveable(day) { mutableStateOf("") }; var v by rememberNote(ctx, day) { asked }; val box = remember { FocusRequester() }; val keys = LocalSoftwareKeyboardController.current; val at = rememberScrollState(); val run = rememberCoroutineScope(); val l = st.day(day); var turn by rememberSaveable(day) { mutableIntStateOf(0) }; fun go(d: Int) { if (d <= ctx.today) ctx.nav.replace(Page.Sub("note:$d")) }
    val mine = remember(ctx.data.days) { Diary.themes(Diary.entries(ctx.data)).take(8).map { it.tag } }; val c = Cat.MOOD
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(at).padding(horizontal = 14.dp).padding(top = 8.dp, bottom = 60.dp), Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back") { ctx.nav.back() }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(if (day == ctx.today) "Today" else if (day == ctx.today - 1) "Yesterday" else Fmt.WDL[Fmt.wd(day) - 1], T.h1, max = 1); Txt(Fmt.date(day), T.small, pal.dim) }
            RoundBtn(Icons.Rounded.ChevronLeft, "Day before") { go(day - 1) }; if (day < ctx.today) { Spacer(Modifier.width(8.dp)); RoundBtn(Icons.Rounded.ChevronRight, "Day after") { go(day + 1) } } }
        Panel(pad = 12.dp, rise = false) { Paper(v, "Start anywhere. One line is enough.", if (plain) 6 else 9, Modifier.focusRequester(box), style = T.body.copy(fontSize = T.body.fontSize * 1.1f, lineHeight = T.body.fontSize * 1.6f)) { v = it }
            val n = Diary.words(v.text); if (n > 0) Txt("$n ${if (n == 1) "word" else "words"}, saved as you type", T.small, pal.dim, Modifier.padding(start = 6.dp, top = 8.dp)) }
        Panel(rise = false) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Not sure what to write?", T.h3, m = Modifier.weight(1f)); Pill("Others", icon = Icons.Rounded.Refresh) { turn++; st.mark("otherq") } }; Txt("Tap a question to answer it", T.small, pal.dim)
            Diary.ask(ctx.e, day, turn).forEach { q -> Row(Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp).tap(R20, give = .97f) { val w = tr(q); if (asked.isNotEmpty() && v.text.trimEnd().endsWith(asked)) v = TextFieldValue(v.text.trimEnd().removeSuffix(asked).trimEnd()); asked = w; v = v.plus(w + "\n"); st.mark("asked"); run.launch { at.animateScrollTo(0); runCatching { box.requestFocus() }; keys?.show() } }.background(pal.sunk).semantics(true) { role = Role.Button }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Txt(q, T.body, m = Modifier.weight(1f)); Icon(Icons.Rounded.Add, null, tint = c.mark) } } }
        if (Cat.MOOD in ctx.cats) Panel(rise = false) { CompositionLocalProvider(LocalTint provides c.mark) { Rating("Mood", l.mood?.toInt(), c.c, c.on, emptyList(), face = { faceOf(it / 10.0) }) { x -> ctx.log(day) { it.copy(mood = x?.toDouble()) } } } }
        if (!plain) Panel(rise = false) { Txt("Tags", T.h3); Txt("Write # before a word, like #family. The journal can then show those days together.", T.small, pal.dim); val have = Diary.tags(v.text); val show = (have + mine).distinct(); if (show.isNotEmpty()) FlowRow(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { show.forEach { t -> Pill("#$t", t in have, c.c, icon = null) { if (t !in have) v = v.plus("#$t ") } } } } } }

@Composable private fun EntryCard(ctx: Ctx, x: Diary.Entry, open: Boolean = false, on: () -> Unit = {}) { val e = ctx.e; val i = e.idx(x.day); val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; Panel(pad = 16.dp, rise = false, onClick = { on(); ctx.nav.go(Page.Sub("note:${x.day}")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.wdm(x.day), T.h3, m = Modifier.weight(1f)); x.mood?.let { Icon(faceOf(it / 10), "mood ${Fmt.n0(it)}", Modifier.size(26.dp), tint = tone(Level.rating(it, ctx.data.goal(G.MOOD, x.day) ?: 7.0)).text); Spacer(Modifier.width(8.dp)) }; if (v.ok) LevelTag(Fmt.n0(v), Level.score(v, e.target(null))) }; Txt(x.text, raw = true, m = Modifier.padding(top = 6.dp), max = if (open) Int.MAX_VALUE else 6) } }

/** Every note, by month, with search and filters. */
@Composable fun JournalScreen() { val ctx = LocalCtx.current; val plain = LocalPlain.current; var q by rememberSaveable { mutableStateOf("") }; var f by rememberSaveable { mutableStateOf("All notes") }; var book by rememberSaveable { mutableStateOf<Int?>(null) }; val all = remember(ctx.data.days) { Diary.entries(ctx.data) }; val themes = remember(all) { Diary.themes(all) }; val w = bare(q.trim()); fun goal(d: Int) = ctx.data.goal(G.MOOD, d) ?: 7.0
    val l = all.filter { x -> (book == null || x.day.date().withDayOfMonth(1).ep() == book) && (w.isEmpty() || w in bare(x.text)) && when (f) { "All notes" -> true; "Good days" -> (x.mood ?: 0.0) >= goal(x.day); "Hard days" -> (x.mood ?: 10.0) <= 4; else -> f.drop(1) in x.tags } }; val free = ctx.store.demo || ctx.today >= LOCK; val done = all.firstOrNull()?.day == ctx.today; val run = Diary.streak(all, ctx.today); var seen by rememberSaveable { mutableStateOf<Int?>(null) }; var save by remember { mutableStateOf<List<Diary.Entry>?>(null) }; val cx = androidx.compose.ui.platform.LocalContext.current
    save?.let { x -> Sheet("Save as text", { save = null }, Icons.Rounded.Share) { Txt("A text file with ${x.size} ${if (x.size == 1) "note" else "notes"}, oldest first. Anyone you send it to can read it.", T.body); BigButton("Choose where", icon = Icons.Rounded.Share) { val t = Diary.text(x) { e -> Fmt.WDL[Fmt.wd(e.day) - 1].let(::tr) + ", " + tr(Fmt.date(e.day)) }; save = null; runCatching { cx.startActivity(ctx.store.shareNotes(t)) }.onFailure { ctx.say("No app on this phone can take it") } } } }
    LaunchedEffect(w.length > 2) { if (w.length > 2) ctx.store.mark("notefind") }; PageList("Journal", top = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { if (free) BigButton(if (done) "Continue today's note" else "Write about today", icon = Icons.Rounded.Edit) { ctx.nav.go(Page.Log(ctx.today, "note")) }
        if (all.size > 4) Search(q, "Search your notes") { q = it }
        val filters = listOf("All notes") + (if (all.any { it.mood != null } && all.size > 4) listOf("Good days", "Hard days") else emptyList()) + themes.take(12).map { "#" + it.tag }; if (filters.size > 1) Tabs(filters, f, icon = { null }) { f = it } } }) {
        if (all.isEmpty()) { item { Empty("Nothing written yet. One line about a day is enough, and a year from now you'll be glad it's there.") }; if (!plain) item { LettersRow(ctx) }; return@PageList }
        if (w.isEmpty() && f == "All notes") { item { Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${all.size} ${if (all.size == 1) "note" else "notes"}" + if (run > 1) ", $run days in a row" else "", T.h3, pal.dim) } }
            if (!plain) item { val b = remember(all) { books(all) }; BookShelf(b, book) { book = it } }
            if (!plain && book == null) item { LettersRow(ctx) }
            if (!plain && all.size > 2 && book == null) item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Pill("A random page", icon = Icons.Rounded.Shuffle) { Diary.random(all, ctx.today, seen)?.let { seen = it.day; ctx.nav.go(Page.Sub("note:${it.day}")) } }; Pill("Save as text", icon = Icons.Rounded.Share) { save = all } } }
            if (book == null) Diary.back(all, ctx.today)?.let { (n, x) -> item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Txt(n, T.h2, m = Modifier.padding(start = 6.dp, top = 6.dp)); EntryCard(ctx, x, true) { ctx.store.mark("flashback") } } } }
            val felt = themes.filter { it.mood.ok }.sortedByDescending { it.mood }; val avg = all.mapNotNull { it.mood }.let { if (it.isEmpty()) NA else it.average() }; if (!plain && felt.isNotEmpty() && book == null) item { Fold(ctx, "tagmood", "Mood by tag", "How you rated the days you wrote about each one") { Panel { felt.take(10).forEach { t -> KV("#${t.tag}", Fmt.n1(t.mood), "${t.n} ${if (t.n == 1) "day" else "days"}", Level.rating(t.mood, goal(ctx.today)), "", icon = null) { f = "#" + t.tag } }; Txt("Your average on days with a note is ${Fmt.n1(avg)}. A link, not a cause.", T.small, pal.dim, Modifier.padding(top = 8.dp)) } } } }
        if (!plain && w.isEmpty() && f == "All notes" && all.size > 2 && book == null) item { Fold(ctx, "book", "Your journal in numbers", "Words, longest note and longest run") { val b = remember(all) { Diary.book(all) }; if (b != null) Panel { KV("Words", Fmt.n0(b.words.toDouble()), "${b.average} in a usual note", icon = Icons.Rounded.EditNote); KV("Longest note", "${b.longestWords} words", Fmt.date(b.longest.day), icon = Icons.Rounded.AutoStories) { ctx.nav.go(Page.Sub("note:${b.longest.day}")) }; KV("Longest run", "${b.best} ${if (b.best == 1) "day" else "days"}", "Days in a row with a note", icon = Icons.Rounded.LocalFireDepartment); b.weekday?.let { KV("You write most on", Fmt.WDL[it - 1], icon = Icons.Rounded.CalendarMonth) } } } }
        if (l.isEmpty()) item { Empty("No note matches that.") } else if (w.isNotEmpty() || f != "All notes") item { Row(Modifier.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${l.size} ${if (l.size == 1) "note" else "notes"}", T.h3, pal.dim, Modifier.weight(1f)); if (!plain) Pill("Save as text", icon = Icons.Rounded.Share) { save = l } } }
        l.groupBy { it.day.date().withDayOfMonth(1) }.forEach { (m, xs) -> item(key = "m$m") { Txt(Fmt.month(m.ep()), T.h2, pal.dim, Modifier.padding(start = 6.dp, top = 10.dp).semantics { heading() }) }; items(xs, key = { it.day }) { EntryCard(ctx, it) } } } }

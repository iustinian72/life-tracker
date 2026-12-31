package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The five-second evening: a transit line runs down the page and stops only where this person usually has something to log.
 * One tap for each stop, and none of them is needed. The long form is the second tab of the same page.
 */

/** Where one stop sits on the line: the colour it comes from, its own, and the one it goes to. */
@Composable private fun Rail(c: Color, up: Color?, down: Color?, done: Boolean, icon: ImageVector, m: Modifier = Modifier) { val fill by animateFloatAsState(if (done) 1f else 0f, spring(.55f, 420f), label = ""); val bg = pal.map
    Box(m.width(56.dp).fillMaxHeight().drawBehind { val w = 9.dp.toPx(); val y = 34.dp.toPx(); val x = size.width / 2
        if (up != null) drawLine(Brush.verticalGradient(listOf(up, c), 0f, y), Offset(x, 0f), Offset(x, y), w); if (down != null) { /* over the space between two rows, so the line never breaks */ val end = size.height + 11.dp.toPx(); drawLine(Brush.verticalGradient(listOf(c, c, down), y, end), Offset(x, y), Offset(x, end), w) }
        drawCircle(bg, 23.dp.toPx(), Offset(x, y)); drawCircle(c, 20.dp.toPx(), Offset(x, y), style = Stroke(4.dp.toPx())); if (fill > 0f) drawCircle(c, 21.dp.toPx() * fill, Offset(x, y)) }) {
        Icon(if (done) Icons.Rounded.Check else icon, null, Modifier.align(Alignment.TopCenter).padding(top = 23.dp).size(22.dp), tint = if (done) Color.White else pal.ink) } }

/** One row of the line. */
@Composable private fun Halt(c: Cat, up: Cat?, down: Cat?, done: Boolean, icon: ImageVector, title: String, said: String?, clear: (() -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) = Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) { Rail(c.mark, up?.mark, down?.mark, done, icon)
    Column(Modifier.weight(1f).padding(start = 8.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) { Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) { Txt(title, T.h2, m = Modifier.weight(1f)); if (said != null) { Txt(said, T.h3, c.mark, max = 1); if (clear != null) RoundBtn(Icons.Rounded.Close, "Take $title away", Color.Transparent, pal.dim, 40.dp, onClick = clear) } }; body() } }

@Composable private fun RowScope.PickBtn(p: Pick, on: Boolean, c: Cat, face: Boolean, go: () -> Unit) { val bg by animateColorAsState(if (on) c.c else pal.card, label = ""); val fg = if (on) c.on else pal.ink
    Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 58.dp).tap(R16, give = .9f, onClick = go).background(bg).semantics(true) { selected = on; role = Role.RadioButton; if (face) spoken = "Mood ${p.label}" }.padding(horizontal = 4.dp, vertical = 8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        if (face) Icon(faceOf(p.value / 10), null, Modifier.pop(on).size(36.dp), tint = if (on) c.on else c.mark) else { Fit(p.label, T.h2, fg); if (p.note.isNotEmpty() && androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.5f) Txt(p.note, T.tiny, if (on) c.on else pal.dim, max = 2, align = androidx.compose.ui.text.style.TextAlign.Center) } } }

/** All stops of the day, and after them habits and money. Each is an item of its own, so long lists stay quick. */
@OptIn(ExperimentalLayoutApi::class) fun LazyListScope.quickLine(ctx: Ctx, day: Int, list: List<Stop>, /** Home shows the money on its own card. */ money: Boolean = true, spend: () -> Unit) { val l = ctx.store.day(day); val hs = if (Cat.HABITS in ctx.cats) ctx.data.habitSlots(day) else emptyList(); val fin = money && Cat.FIN in ctx.cats
    val line: List<Cat> = (if (fin) listOf(Cat.FIN) else emptyList()) + list.map { it.cat } + (if (hs.isNotEmpty()) listOf(Cat.HABITS) else emptyList()); val base = if (fin) 1 else 0
    if (fin) item(key = "q-money") { val xs = ctx.data.txs.filter { it.date == day && it.type == "Expense" }; Halt(Cat.FIN, null, line.getOrNull(1), xs.isNotEmpty(), Icons.Rounded.ShoppingBag, "Spent", if (xs.isEmpty()) null else "${Fmt.trim(xs.sumOf { it.amount })} lei") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { BigButton(if (xs.isEmpty()) "Add a purchase" else "Add another", if (xs.isEmpty()) pal.card else pal.card, pal.ink, Modifier.weight(1f), Icons.Rounded.Add) { spend() } }; if (xs.isEmpty()) Txt("Nothing bought? Then leave it, that's a no-spend day.", T.small, pal.dim) } }
    itemsIndexed(list, key = { _, s -> "q-" + s.key }) { i, s -> val hap = LocalHapticFeedback.current; val now = s.chosen
        Halt(s.cat, line.getOrNull(base + i - 1), line.getOrNull(base + i + 1), s.now != null, iconFor(s.label) ?: s.cat.icon, s.label, if (s.now == null) null else if (now == null) typed(s, l) else if (s.faces) "${now.label} of 10" else null, if (s.now == null) null else ({ ctx.log(day, false, clearStop(s.key)) })) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(6.dp)) { s.picks.forEach { p -> PickBtn(p, p === now, s.cat, s.faces) { hap.performHapticFeedback(HapticFeedbackType.TextHandleMove); ctx.log(day, f = if (p === now) clearStop(s.key) else p.set) } } } } }
    if (hs.isNotEmpty()) item(key = "q-habits") { val due = ctx.data.habitsDue(day, l).size; val n = hs.count { it in l.habits }; Halt(Cat.HABITS, line.getOrNull(line.size - 2), null, n == due, Icons.Rounded.Checklist, "Habits", if (n > 0) "$n of $due" else null) { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { hs.forEach { h -> val on = h in l.habits; val off = !on && h in l.off; val name = ctx.data.habitName(h, day); Pill(name, on, Cat.HABITS.c, Cat.HABITS.on, if (on) Icons.Rounded.CheckCircle else if (off) Icons.Rounded.Bedtime else iconFor(name) ?: Icons.Rounded.RadioButtonUnchecked) { ctx.log(day) { x -> if (off) x.copy(off = x.off - h) else x.copy(habits = if (on) x.habits - h else x.habits + h, off = x.off - h) } } } }; var rest by remember { mutableStateOf(false) }; if (hs.any { it !in l.habits && it !in l.off }) androidx.compose.material3.TextButton({ rest = true }) { Icon(Icons.Rounded.Bedtime, null, Modifier.size(18.dp), tint = pal.dim); Txt("Not today", T.h3, pal.dim, Modifier.padding(start = 6.dp)) }; if (rest) DayOffSheet(day) { rest = false } } } }
/** A value that was typed in the long form and is none of the picks. */
private fun typed(s: Stop, l: DayLog): String = when (s.key) { "sleep", "phone", "pc", "study" -> Fmt.dur(if (s.key == "sleep") s.now!! else s.now!! / 60); "workout" -> l.workouts.joinToString(", ").ifEmpty { "Done" }; "water" -> "${Fmt.trim(s.now!! / 1000)} l"; else -> Fmt.n0(s.now!!) }

// ---------- one sentence ----------
/** Say or type the whole day at once. What was understood stands below in the colours of its lines, and nothing is saved before you agree. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun SentenceBox(ctx: Ctx, day: Int) { var q by rememberSaveable { mutableStateOf("") }; var drop by remember(q) { mutableStateOf(emptySet<Int>()) }; val h = remember(q, day, ctx.data) { if (q.isBlank()) Heard(emptyList(), emptyList()) else runCatching { understand(q, ctx.data, day) }.getOrDefault(Heard(emptyList(), listOf(q))) }; val keep = h.bits.filterIndexed { i, _ -> i !in drop }
    val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current; val fm = androidx.compose.ui.platform.LocalFocusManager.current
    fun save() { if (keep.isEmpty()) return; val x = Heard(keep, emptyList()); val day0 = ctx.store.day(day); val day1 = x.into(day0); ctx.undoable(if (keep.size == 1) "${keep[0].label} logged" else "${keep.size} things logged") { if (day1 != day0) ctx.store.setDay(day, day1); x.txs.forEach { ctx.store.saveTx(it) } }; Sound.of(Snd.WIN); ctx.store.mark("sentence"); q = ""; kb?.hide(); fm.clearFocus() }
    Column(Modifier.fillMaxWidth().clip(R28).background(pal.card).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Mic, null, Modifier.size(26.dp), tint = pal.go); BasicTextField(q, { q = it.take(400) }, Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 6.dp).semantics { spoken = "The whole day in one sentence" }, textStyle = T.h3.copy(color = pal.ink), cursorBrush = SolidColor(pal.go), maxLines = 5, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { save() }), decorationBox = { f -> Box { if (q.isEmpty()) Txt("slept 7, 35 lunch, gym an hour, mood 7", T.h3, pal.dim); f() } }); if (q.isNotEmpty()) RoundBtn(Icons.Rounded.Close, "Start again", pal.sunk, size = 40.dp) { q = "" } }
        if (q.isEmpty()) Txt("The whole day in one sentence. Type it, or say it with the microphone of your keyboard.", T.small, pal.dim)
        if (h.bits.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { h.bits.forEachIndexed { i, b -> val on = i !in drop; val c = b.cat?.c ?: Color(0xFF54645F); Row(Modifier.rise().tap(PILL, give = .92f) { drop = if (on) drop + i else drop - i }.background(if (on) c else pal.sunk).semantics(true) { selected = on; role = Role.Checkbox }.padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon(if (on) Icons.Rounded.Check else Icons.Rounded.Close, null, Modifier.size(17.dp), tint = if (on) Color.White else pal.dim); Txt(b.label, T.h3, if (on) Color.White else pal.dim, max = 1); Txt(b.value, T.small, if (on) Color.White.copy(alpha = .9f) else pal.dim, max = 1) } } }
        if (h.lost.isNotEmpty() && q.length > 3) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.HelpOutline, null, Modifier.size(18.dp), tint = tone(2).text); Txt("Not understood: " + h.lost.joinToString(", "), T.small, tone(2).text, Modifier.padding(start = 8.dp), 2) }
        if (keep.isNotEmpty()) BigButton(if (keep.size == 1) "Log it" else "Log all ${keep.size}", icon = Icons.Rounded.DoneAll) { save() } } }

// ---------- the first domino ----------
/** The habit that pulls the others along, as falling stones. */
@Composable fun DominoCard(ctx: Ctx) { val d = remember(ctx.snap) { domino(ctx.e, ctx.snap.ins.anchors) } ?: return; val c = Cat.HABITS; val fall = remember(d.name) { Animatable(0f) }; val calm = LocalCalm.current; LaunchedEffect(d.name) { if (calm) fall.snapTo(1f) else { kotlinx.coroutines.delay(500); fall.animateTo(1f, tween(1500, easing = LinearEasing)) } }
    val n = min(6, d.rest.size); val sun = pal.sunk; val mk = c.mark
    Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.SwipeRightAlt, c.mark); Column(Modifier.padding(start = 12.dp)) { Txt("Your first domino", T.h2); Txt("The habit that pulls the others along", T.small, pal.dim) } }
        Canvas(Modifier.fillMaxWidth().height(116.dp).padding(top = 16.dp)) { val w = 15.dp.toPx(); val h = 82.dp.toPx(); val floor = size.height - 6.dp.toPx(); val step = min(46.dp.toPx(), size.width / (n + 2)); val x0 = (size.width - step * (n + 1)) / 2; drawLine(sun, Offset(0f, floor + 2), Offset(size.width, floor + 2), 5.dp.toPx(), StrokeCap.Round)
            for (i in n downTo 0) { val k = ((fall.value * (n + 2) - i) / 1.4f).coerceIn(0f, 1f).let { it * it }; val lean = if (i == n) 74f else 58f; val x = x0 + i * step; rotate(lean * k, Offset(x + w, floor)) { val top = Offset(x, floor - h); drawRoundRect(if (i == 0) mk else lerp(mk, sun, .25f + .5f * i / (n + 1)), top, Size(w, h), CornerRadius(4.dp.toPx())); drawCircle(Color.White.copy(alpha = .85f), 2.4.dp.toPx(), Offset(x + w / 2, floor - h * .72f)); drawCircle(Color.White.copy(alpha = .85f), 2.4.dp.toPx(), Offset(x + w / 2, floor - h * .28f)) } } }
        Txt(d.name, T.h1, c.mark, Modifier.padding(top = 6.dp), raw = true); Txt("On its ${d.days} days you finish ${Fmt.pct(d.with)} of your other habits. Without it, ${Fmt.pct(d.without)}.", T.body)
        Spacer(Modifier.height(8.dp)); d.rest.take(5).forEach { (name, a, b) -> Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt(name, T.h3, m = Modifier.weight(1f), max = 1, raw = true); Txt(Fmt.pct(b), T.small, pal.dim); Bar(a, c.mark, Modifier.width(96.dp).padding(horizontal = 12.dp), h = 9.dp, mark = b); Txt(Fmt.pct(a), T.h3, c.mark) } }
        Txt("Tested against luck. It still doesn't prove that one causes the other: an experiment can.", T.small, pal.dim, Modifier.padding(top = 6.dp)) } }

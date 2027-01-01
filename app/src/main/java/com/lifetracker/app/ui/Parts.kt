@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

/** True while the theme is a serious one: sharper corners, no play. */
val STERN = mutableStateOf(false)
/** True in Lite and Pico, which keep soft corners. Everywhere else corners go down in steps, whatever the theme. */ val SMOOTH = mutableStateOf(false)
private val SOFT = listOf(28, 20, 16).map { RoundedCornerShape(it.dp) }
val R28: Shape get() = if (SMOOTH.value) SOFT[0] else STEPPED_CARD; val R20: Shape get() = if (SMOOTH.value) SOFT[1] else STEPPED_CARD; val R16: Shape get() = if (SMOOTH.value) SOFT[2] else STEPPED_SMALL
/** The back of a large card with white words on it: a sweep of colour, or in a serious theme black with one line of that colour. */
fun Modifier.hero(from: Color, to: Color = from): Modifier = if (!STERN.value) background(Brush.linearGradient(listOf(from, to))) else background(if (from in Hue.areas) Hue.card else Old.c12151A).drawBehind { drawRect(if (from in Hue.areas) Hue.line else Old.c2A3038, style = Stroke(1.dp.toPx())); drawRect(if (from in Hue.areas) from else lerp(from, Color.White, .25f), size = Size(4.dp.toPx(), size.height)) }
/** A sign in the colour of its card: white on colour, or that colour itself on black. */
fun mark(c: Color) = if (c in Hue.areas) c else if (STERN.value) lerp(c, Color.White, .45f) else Color.White
/** What used to be round: badges, icons on a ground, small marks. */ val BLOB: Shape get() = if (SMOOTH.value) CircleShape else STEPPED_BLOB
/** Buttons: a block, or a pill in the calm versions. */ val PILL: Shape get() = if (SMOOTH.value) CircleShape else STEPPED_CARD

val Cat.icon: ImageVector get() = when (this) {
    Cat.HEALTH -> Icons.Rounded.FitnessCenter; Cat.NUTR -> Icons.Rounded.Restaurant; Cat.PROD -> Icons.AutoMirrored.Rounded.MenuBook; Cat.MOOD -> Icons.Rounded.Mood
    Cat.SCREEN -> Icons.Rounded.PhoneAndroid; Cat.HABITS -> Icons.Rounded.CheckCircle; Cat.FIN -> Icons.Rounded.Payments
}

@Composable fun Txt(s: String, style: TextStyle = T.body, color: Color = LocalContentColor.current, m: Modifier = Modifier, max: Int = Int.MAX_VALUE, align: TextAlign? = null, /** Written by the user: never translated. */ raw: Boolean = false) =
    Text(if (raw) s else say(s), m, color, style = style, maxLines = max, overflow = TextOverflow.Ellipsis, textAlign = align, autoSize = if (max == 1 && bigText()) shrink(style, .7f) else null)

/** The phone's text size is set clearly above normal. */
@Composable fun bigText() = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
private fun shrink(t: TextStyle, to: Float) = androidx.compose.foundation.text.TextAutoSize.StepBased(t.fontSize * to, t.fontSize, androidx.compose.ui.unit.TextUnit(1f, androidx.compose.ui.unit.TextUnitType.Sp))

/** One line that gets smaller before it gets cut off. */
@Composable fun Fit(s: String, style: TextStyle, color: Color = LocalContentColor.current, m: Modifier = Modifier) =
    Text(say(s), m, color, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, autoSize = shrink(style, .55f))

/** A title that wraps between words and gets smaller before a word would be torn apart. */
@Composable fun Title(s: String, style: TextStyle, m: Modifier = Modifier) = BoxWithConstraints(m) { val tm = androidx.compose.ui.text.rememberTextMeasurer(); val w = constraints.maxWidth; val t = say(s); val f = remember(t, style, w, tm) { val need = { k: Float -> t.split(' ').maxOf { tm.measure(it, style.copy(fontSize = style.fontSize * k), softWrap = false).size.width } }; var k = 1f; /* measured again each time: with large letters Android makes small ones grow more than big ones */ while (k > .5f && need(k) > w) k -= .04f; k }; Txt(s, if (f < 1f) style.copy(fontSize = style.fontSize * f) else style, m = Modifier.semantics { heading() }) }

@Composable
fun Panel(m: Modifier = Modifier, color: Color = pal.card, on: Color = pal.ink, pad: Dp = 18.dp, rise: Boolean = true, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val dark = STERN.value && on == Color.White && color.alpha == 1f && color != pal.btn; CompositionLocalProvider(LocalContentColor provides if (dark) on else onto(color, on)) {
        val b = (if (rise) m.rise() else m).fillMaxWidth()
        Column((if (onClick != null) b.tap(R28, give = .97f, onClick = onClick) else b.clip(R28)).then(if (dark) Modifier.hero(color) else Modifier.background(color)).then(if (color == pal.card && pal.dark && !SMOOTH.value) Modifier.border(1.dp, pal.line, R28) else Modifier).padding(pad), content = content)
    }
}

/** The round line bullet that stands for a category everywhere. */
@Composable
fun Bullet(c: Cat, size: Dp = 36.dp, inverse: Boolean = false) = Box(Modifier.size(size).pixelDisc(if (inverse) c.on else c.c), Alignment.Center) {
    Icon(c.icon, null, Modifier.size(size * .58f), tint = if (inverse) c.c else c.on)
}
/** Small symbol in a pale circle of its own colour. */
@Composable
fun Sym(i: ImageVector, c: Color = LocalTint.current ?: pal.go, size: Dp = 34.dp, desc: String? = null) = Box(Modifier.size(size).pixelDisc(c.copy(alpha = if (pal.dark) .22f else .13f)), Alignment.Center) { Icon(i, desc, Modifier.size(size * .58f), tint = c) }

@Composable
fun Pill(text: String, on: Boolean = false, c: Color = pal.btn, onC: Color = Color.White, icon: ImageVector? = iconFor(text), m: Modifier = Modifier, pad: Dp = 16.dp, onClick: () -> Unit) { @Suppress("NAME_SHADOWING") val onC = onto(c, onC)
    val h = LocalHapticFeedback.current; val bg by animateColorAsState(if (on) c else pal.sunk, label = ""); val fg by animateColorAsState(if (on) onC else pal.ink, label = "")
    Row(m.heightIn(min = 44.dp).tap(PILL, give = .92f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }.semantics { selected = on; role = Role.Button }.background(bg).padding(horizontal = pad, vertical = 12.dp), Arrangement.Center, Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = if (on) onC else LocalTint.current ?: pal.go); if (text.isNotEmpty()) Spacer(Modifier.width(6.dp)) }
        if (text.isNotEmpty()) Txt(text, T.h3, fg, max = 1)
    }
}
/** Icon over a word, for rows of quick actions. */
@Composable
fun ActionTile(text: String, icon: ImageVector, c: Color, m: Modifier = Modifier, bg: Color = pal.card, onClick: () -> Unit) { val h = LocalHapticFeedback.current
    Column(m.tap(R20, give = .9f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }.semantics { role = Role.Button }.background(bg).padding(vertical = 12.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(40.dp).clip(BLOB).background(c), Alignment.Center) { Icon(icon, null, Modifier.size(23.dp), tint = onto(c)) }; Txt(text, T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), pal.ink, Modifier.padding(top = 6.dp), 1) } }

@Composable
fun BigButton(text: String, color: Color = pal.btn, on: Color = Color.White, m: Modifier = Modifier, icon: ImageVector? = iconFor(text), enabled: Boolean = true, onClick: () -> Unit) {
    val bg by animateColorAsState(if (enabled) color else pal.line, label = ""); val h = LocalHapticFeedback.current
    Row(m.fillMaxWidth().height(58.dp).tap(PILL, enabled) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }.background(bg).padding(horizontal = 12.dp), Arrangement.Center, Alignment.CenterVertically) {
        val f = if (enabled) onto(color, on) else pal.dim
        if (icon != null) { Icon(icon, null, tint = f); Spacer(Modifier.width(8.dp)) }; Fit(text, T.h2, f)
    } }

@Composable fun RoundBtn(icon: ImageVector, desc: String, bg: Color = pal.card, fg: Color = pal.ink, size: Dp = 48.dp, onClick: () -> Unit) =
    // looks as small as it is asked to, but a finger always gets 48
    Box(Modifier.size(maxOf(size, 48.dp)).tap(BLOB, give = .86f, onClick = onClick).semantics { spoken = desc; role = Role.Button }, Alignment.Center) { Box(Modifier.size(size).clip(if (SMOOTH.value) CircleShape else STEPPED_CARD).background(bg), Alignment.Center) { Icon(icon, null, tint = onto(bg, fg)) } }

@Composable fun Head(s: String, sub: String? = null, m: Modifier = Modifier, action: String? = null, icon: ImageVector? = iconFor(s), onAction: () -> Unit = {}) =
    Row(m.fillMaxWidth().padding(start = 6.dp, top = 16.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Sym(icon); Spacer(Modifier.width(10.dp)) }
        Column(Modifier.weight(1f)) { Txt(s, T.h2, pal.ink, Modifier.semantics { heading() }); if (sub != null) Txt(sub, T.small, pal.dim) }; InfoDot(s)
        if (action != null) Row(Modifier.tap(BLOB, give = .9f, onClick = onAction).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(action, T.h3, pal.go); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = pal.go) }
    }

@Composable fun Bar(p: Double, c: Color, m: Modifier = Modifier, bg: Color = pal.line, h: Dp = 10.dp, mark: Double? = null) {
    if (!LocalPlain.current) { BlockBar(p, c, m, bg, h, mark); return }
    val g by grow(); val a by animateFloatAsState(if (p.isNaN()) 0f else p.coerceIn(0.0, 1.0).toFloat(), spring(.7f, 160f), label = "")
    BoxWithConstraints(m.fillMaxWidth().height(h)) {
        Box(Modifier.fillMaxSize().clip(BLOB).background(bg)); Box(Modifier.fillMaxHeight().fillMaxWidth((a * g).coerceIn(0f, 1f)).clip(BLOB).background(c))
        if (mark != null) Box(Modifier.offset(x = maxWidth * mark.coerceIn(0.0, 1.0).toFloat() - 1.5.dp).width(3.dp).fillMaxHeight().background(pal.ink))
    }
}

fun markIcon(k: String): ImageVector? = when (k) { "L1" -> Icons.Rounded.KeyboardDoubleArrowDown; "L2", "↓" -> Icons.Rounded.ArrowDownward; "L3" -> Icons.Rounded.SouthEast; "L4" -> Icons.Rounded.NorthEast; "L5" -> Icons.Rounded.Check; "L6" -> Icons.Rounded.Star; "↑" -> Icons.Rounded.ArrowUpward; "→" -> Icons.Rounded.DragHandle; else -> null }
fun levelMark(l: Int) = if (l == 0) "" else "L$l"

/** Number on the progress colour it earned, with the matching arrow. */
@Composable fun LevelTag(text: String, level: Int, style: TextStyle = T.h3, mark: String = levelMark(level)) { if (level <= 0) { Txt(text, style, max = 1); return }
    val t = tone(level); val bg by animateColorAsState(t.soft, label = ""); val fg by animateColorAsState(t.text, label = "")
    Row(Modifier.clip(BLOB).background(bg).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { markIcon(mark)?.let { Icon(it, LEVEL_NAMES[level], Modifier.size(15.dp), tint = fg); Spacer(Modifier.width(4.dp)) }; Txt(text, style, fg, max = 1) } }
/** Just the level as a round badge. */
@Composable fun LevelDot(level: Int, size: Dp = 34.dp) { if (level > 0) { val t = tone(level); Box(Modifier.pop(level).size(size).clip(BLOB).background(t.soft), Alignment.Center) { markIcon(levelMark(level))?.let { Icon(it, LEVEL_NAMES[level], Modifier.size(size * .62f), tint = t.text) } } } }

@Composable fun KV(k: String, v: String, sub: String? = null, level: Int = 0, mark: String = levelMark(level), icon: ImageVector? = iconFor(k), onClick: (() -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).then(if (onClick != null) Modifier.tap(R16, give = .97f, onClick = onClick) else Modifier).padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, Modifier.size(21.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Txt(k, T.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)); if (sub != null) Txt(sub, T.small, pal.dim) }
        LevelTag(v, level, mark = mark)
    }

@Composable fun Stat(label: String, value: String, m: Modifier = Modifier, sub: String? = null, color: Color = pal.card, on: Color = pal.ink, level: Int = 0, icon: ImageVector? = iconFor(label), mark: Boolean = true, onClick: (() -> Unit)? = null) { val t = tone(level)
    Panel(m, if (level > 0) t.soft else color, if (level > 0) t.text else on, 16.dp, onClick = onClick) { val d = if (level > 0) t.text else if (on == pal.ink) pal.dim else on
        Row(verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = if (level > 0) t.text else if (on == pal.ink) LocalTint.current ?: pal.go else on); Spacer(Modifier.width(6.dp)) }; Txt(label, T.small, d, Modifier.weight(1f), 2); if (level > 0 && mark) markIcon(levelMark(level))?.let { Icon(it, LEVEL_NAMES[level], Modifier.size(16.dp), tint = t.text) } }
        Roll(value, if (value.length > 11) T.h2 else T.h1); if (sub != null) Txt(sub, T.small, d, max = 2) } }

/** Two equal columns. */
@Composable fun <A> Duo(items: List<A>, cell: @Composable (A, Modifier) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    items.chunked(2).forEach { r -> Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) { r.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }; if (r.size == 1) Spacer(Modifier.weight(1f)) } }
}

@Composable fun <A> Choice(items: List<A>, sel: A?, c: Color = pal.btn, onC: Color = Color.White, label: (A) -> String = { it.toString() }, onPick: (A) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items.forEach { i -> Pill(label(i), i == sel, c, onC) { onPick(i) } } }
@Composable fun <A> Tabs(items: List<A>, sel: A, c: Color = pal.btn, onC: Color = Color.White, label: (A) -> String = { it.toString() }, icon: (A) -> ImageVector? = { iconFor(label(it)) }, onPick: (A) -> Unit) { val h = LocalHapticFeedback.current; val pos = remember { mutableStateMapOf<Int, Int>() }; val sc = rememberScrollState(); val k = items.indexOf(sel)
    LaunchedEffect(k, pos[k]) { pos[k]?.let { sc.animateScrollTo(max(0, it - 160)) } }
    Row(Modifier.fillMaxWidth().horizontalScroll(sc), Arrangement.spacedBy(8.dp)) { items.forEachIndexed { n, i -> val s = i == sel; val bg by animateColorAsState(if (s) c else pal.card, label = ""); val fg by animateColorAsState(if (s) onto(c, onC) else pal.ink, label = "")
        Row(Modifier.onPlaced { pos[n] = it.positionInParent().x.toInt() }.heightIn(min = 46.dp).tap(PILL, give = .92f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPick(i) }.background(bg).animateContentSize(spring(.8f, 500f)).padding(horizontal = 16.dp, vertical = 12.dp).semantics { selected = s; role = Role.Tab }, verticalAlignment = Alignment.CenterVertically) { val ic = icon(i); if (ic != null && s) { Icon(ic, null, Modifier.size(18.dp), tint = fg); Spacer(Modifier.width(6.dp)) }; Txt(label(i), T.h3, fg, max = 1) } } } }

@Composable fun Note(s: String) = Panel(color = pal.sunk) { Row { Icon(Icons.Rounded.Info, null, Modifier.size(20.dp), tint = LocalTint.current ?: pal.go); Txt(s, T.small, pal.dim, Modifier.padding(start = 12.dp)) } }

@Composable fun Sheet(title: String, onClose: () -> Unit, icon: ImageVector? = iconFor(title), content: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(true), containerColor = pal.card, contentColor = pal.ink, shape = if (SMOOTH.value) RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp) else STEPPED_CARD) { Drained()
        /* the show of an evening plays on the page below, so the sheet makes way for it */ LaunchedEffect(Dusk.now) { if (Dusk.now != null) onClose() }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), Arrangement.spacedBy(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Box(Modifier.pop()) { Sym(icon, size = 42.dp) }; Spacer(Modifier.width(12.dp)) }; Txt(title, T.h1) }; content() }
    }

@Composable fun Ask(title: String, text: String, yes: String, danger: Boolean = false, onNo: () -> Unit, icon: ImageVector? = if (danger) Icons.Rounded.DeleteForever else null, onYes: () -> Unit) = AlertDialog(onNo, shape = R28, containerColor = pal.card, icon = icon?.let { { Box(Modifier.pop()) { Sym(it, tone(1).text, 52.dp) } } }, title = { Drained(); Txt(title, T.h2) }, text = { Txt(text) },
    confirmButton = { TextButton(onYes) { Txt(yes, T.h3, if (danger) tone(1).text else pal.go) } }, dismissButton = { TextButton(onNo) { Txt("Cancel", T.h3, pal.dim) } })

@Composable fun Field(value: String, hint: String, m: Modifier = Modifier, lines: Int = 1, onChange: (String) -> Unit) =
    BasicTextField(value, onChange, m.fillMaxWidth().clip(R20).background(pal.sunk).padding(16.dp), textStyle = T.body.copy(color = pal.ink), cursorBrush = SolidColor(pal.go), singleLine = lines == 1, minLines = lines,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), decorationBox = { f -> Box { if (value.isEmpty()) Txt(hint, T.body, pal.dim); f() } })

/** One-tap suggestions such as yesterday's value. */
@Composable fun <A> Hints(l: List<Pair<String, A>>, show: (A) -> String, pick: (A) -> Unit) { if (l.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { l.forEach { (n, v) -> Pill("$n ${show(v)}", icon = if (n == "Yesterday") Icons.Rounded.History else Icons.Rounded.AutoAwesome) { pick(v) } } } }

/** What was typed, with the decimal sign of the language. */
private fun shown(s: String) = if (Lang.on) s.replace('.', ',') else s

/** Big number pad: no system keyboard, large targets. */
@Composable
fun NumSheet(title: String, unit: String, start: Double?, quick: List<Double> = emptyList(), c: Color = pal.btn, on: Color = Color.White, max: Double = 1e7, clear: Boolean = true, hints: List<Pair<String, Double>> = emptyList(), ok: String = "Save", onClose: () -> Unit, onSave: (Double?) -> Unit) {
    fun str(x: Double) = if (x == floor(x)) x.toLong().toString() else ((x * 100).roundToLong() / 100.0).toString()
    var s by rememberSaveable { mutableStateOf(start?.let { str(it) } ?: "") }
    var fresh by rememberSaveable { mutableStateOf(true) }
    /** What was typed before each plus. */ var sum by rememberSaveable { mutableDoubleStateOf(0.0) }; val max = if (unit.startsWith("lei") && max == 1e7) max * maxOf(1.0, com.lifetracker.app.engine.Coins.now.per) else max
    val v = (s.toDoubleOrNull() ?: if (sum > 0) 0.0 else null)?.let { ((it + sum) * 100).roundToLong() / 100.0 }; val bad = v != null && v > max; val h = LocalHapticFeedback.current
    fun key(k: String) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        s = when (k) { "del" -> if (fresh) "" else s.dropLast(1); "." -> if (fresh) "0." else if ('.' in s || s.isEmpty()) s.ifEmpty { "0." } else "$s."; else -> if (fresh || s == "0") k else if (s.length < 9 && !(s.contains('.') && s.substringAfter('.').length >= 2)) s + k else s }; fresh = false }
    Sheet(title, onClose) {
        Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.Bottom) { Roll(shown(s).ifEmpty { "–" }, T.giant, if (bad) tone(1).text else pal.ink); if (unit.isNotEmpty()) Txt(" $unit", T.h2, pal.dim, Modifier.padding(bottom = 12.dp)) }
        if (bad) Txt("The highest value here is ${Fmt.n0(max)}.", T.small, tone(1).text)
        if (sum > 0) Txt("${Fmt.trim(sum)} + ${s.ifEmpty { "0" }} = ${Fmt.trim(v ?: sum)}", T.h3, pal.dim, Modifier.align(Alignment.CenterHorizontally))
        Hints(hints, { Fmt.trim(it) }) { s = str(it); sum = 0.0; fresh = true }
        if (quick.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { quick.forEach { q -> Pill("+" + Fmt.n0(q), icon = null) { s = str((v ?: 0.0) + q); sum = 0.0; fresh = false } } }
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(".", "0", "del")).forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { r.forEach { k -> Box(Modifier.weight(1f).height(56.dp).tap(R20, give = .9f, onLong = if (k == "del") ({ h.performHapticFeedback(HapticFeedbackType.LongPress); s = ""; sum = 0.0; fresh = false }) else null) { key(k) }.background(pal.sunk).semantics { spoken = if (k == "del") "Delete digit" else k }, Alignment.Center) {
                if (k == "del") Icon(Icons.AutoMirrored.Rounded.Backspace, null, tint = pal.ink) else Txt(shown(k), T.h1) } } } }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (unit.startsWith("lei") || unit in setOf("kcal", "g", "ml")) RoundBtn(Icons.Rounded.Add, "Add another amount", pal.sunk, size = 56.dp) { if (v != null && v > 0 && !bad) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); sum = v; s = ""; fresh = false } }; if (clear) BigButton("Clear", pal.sunk, pal.ink, Modifier.weight(.7f), null) { onSave(null) }; BigButton(ok, c, on, Modifier.weight(1f), Icons.Rounded.Check, !bad && (v != null || clear)) { onSave(v) } }
    }
}

/** Hours and minutes with a slider in five-minute steps. */
@Composable
fun DurSheet(title: String, start: Int?, maxH: Int = 12, quick: List<Int> = listOf(15, 30, 60), c: Color = pal.btn, on: Color = Color.White, hints: List<Pair<String, Int>> = emptyList(), onClose: () -> Unit, onSave: (Int?) -> Unit) {
    if (LocalPlain.current) { PlainDuration(title, start, c, onClose, onSave); return }
    var m by rememberSaveable { mutableIntStateOf(start ?: 0) }; val top = maxH * 60
    Sheet(title, onClose) {
        Row(Modifier.fillMaxWidth(), Arrangement.Center) { Roll(if (m == 0) "0 min" else Fmt.dur(m / 60.0), T.giant) }
        Slide(m.toDouble().coerceAtMost(top.toDouble()), 0.0, top.toDouble(), 5.0, c, icon = iconFor(title), label = title, say = { Fmt.dur(it / 60) }, onLive = { x -> if (x != null) m = x.toInt() }) { m = it.toInt() }
        Hints(hints, { Fmt.dur(it / 60.0) }) { m = it }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf(-5, -1, 1, 5).forEach { q -> Pill((if (q > 0) "+" else "") + q, icon = null, m = Modifier.weight(1f)) { m = (m + q).coerceIn(0, 1439) } } }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { quick.forEach { q -> Pill("+" + Fmt.dur(q / 60.0), icon = null, m = Modifier.weight(1f)) { m = min(1439, m + q) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { BigButton("Clear", pal.sunk, pal.ink, Modifier.weight(.7f), null) { onSave(null) }; BigButton("Save", c, on, Modifier.weight(1f), Icons.Rounded.Check) { onSave(m) } }
    }
}

@Composable
fun ClockSheet(title: String, start: Int?, c: Color = pal.btn, on: Color = Color.White, clear: Boolean = true, hints: List<Pair<String, Int>> = emptyList(), onClose: () -> Unit, onSave: (Int?) -> Unit) {
    val st = rememberTimePickerState((start ?: 0) / 60, (start ?: 0) % 60, true)
    Sheet(title, onClose) {
        Hints(hints, { Fmt.clock(it / 60.0) }) { onSave(it) }
        if (LocalPlain.current) TimeInput(st, Modifier.align(Alignment.CenterHorizontally), TimePickerDefaults.colors(timeSelectorSelectedContainerColor = pal.sunk, timeSelectorSelectedContentColor = pal.ink, timeSelectorUnselectedContainerColor = pal.sunk, timeSelectorUnselectedContentColor = pal.ink)) else TimePicker(st, Modifier.align(Alignment.CenterHorizontally), TimePickerDefaults.colors(clockDialColor = pal.sunk, selectorColor = c, clockDialSelectedContentColor = on, timeSelectorSelectedContainerColor = c, timeSelectorSelectedContentColor = on, timeSelectorUnselectedContainerColor = pal.sunk, timeSelectorUnselectedContentColor = pal.ink, clockDialUnselectedContentColor = pal.ink))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (clear) BigButton("Clear", pal.sunk, pal.ink, Modifier.weight(.7f), null) { onSave(null) }; BigButton("Save", c, on, Modifier.weight(1f), Icons.Rounded.Check) { onSave(st.hour * 60 + st.minute) } }
    }
}

@Composable
fun DateDialog(start: Int, maxDay: Int? = null, minDay: Int? = null, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val st = rememberDatePickerState(start * 86400000L, selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long): Boolean { val d = (utcTimeMillis / 86400000L).toInt(); return (maxDay == null || d <= maxDay) && (minDay == null || d >= minDay) } })
    DatePickerDialog(onClose, { Drained(); TextButton({ st.selectedDateMillis?.let { onPick((it / 86400000L).toInt()) } ?: onClose() }) { Txt("Choose", T.h3, pal.go) } }, dismissButton = { TextButton(onClose) { Txt("Cancel", T.h3, pal.dim) } }, shape = R28, colors = DatePickerDefaults.colors(containerColor = pal.card)) { DatePicker(st, colors = DatePickerDefaults.colors(containerColor = pal.card)) }
}
@Composable fun DateBtn(label: String, d: Int?, maxDay: Int? = null, minDay: Int? = null, today: Int, m: Modifier = Modifier, onPick: (Int) -> Unit) { var o by remember { mutableStateOf(false) }
    Tile(label, d?.let { Fmt.wdm(it) + " " + it.date().year } ?: "Choose", m, icon = Icons.Rounded.CalendarMonth) { o = true }; if (o) DateDialog(d ?: today, maxDay, minDay, { o = false }) { onPick(it); o = false } }

/** A tappable value. It takes the progress colour it earned; blank shows a dash. */
@Composable fun Tile(label: String, value: String, m: Modifier = Modifier, level: Int = 0, icon: ImageVector? = iconFor(label), onClick: () -> Unit) { val t = tone(level); val bg by animateColorAsState(if (level > 0) t.soft else pal.sunk, label = ""); val fg by animateColorAsState(if (level > 0) t.text else pal.ink, label = "")
    Column(m.tap(R20, onClick = onClick).background(bg).padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { if (icon != null) { Icon(icon, null, Modifier.size(17.dp), tint = if (level > 0) fg else LocalTint.current ?: pal.go); Spacer(Modifier.width(6.dp)) }; Txt(label, T.small, if (level > 0) fg else pal.dim, Modifier.weight(1f), if (LocalPlain.current) 2 else 1); if (level > 0) markIcon(levelMark(level))?.let { Icon(it, LEVEL_NAMES[level], Modifier.pop(level).size(17.dp), tint = fg) } }
        Roll(value, T.h2, if (value == "–") pal.dim else fg, Modifier.padding(top = 2.dp)) } }

/** 1 to 10 track: tap or slide. The badge on the right takes the progress colour of the rating. */
@Composable
fun Rating(label: String, v: Int?, c: Color, on: Color, anchors: List<String>, max: Int = 10, min: Int = 1, goal: Double = NA, level: (Int) -> Int = { Level.rating(it.toDouble(), if (goal.ok) goal else 7.0) }, face: ((Int) -> ImageVector)? = null, onSet: (Int?) -> Unit) {
    if (LocalPlain.current) { var o by remember { mutableStateOf(false) }; val n = anchors.size - 1; Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { iconFor(label)?.let { Icon(it, null, Modifier.size(22.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(8.dp)) }; Txt(label, T.h3, m = Modifier.weight(1f)); if (goal.ok) Txt("Goal ${Fmt.trim(goal)}", T.small, pal.dim) }; if (anchors.isNotEmpty()) Txt(if (v == null) anchors.last() else anchors[((v - min).toDouble() / (max - min) * (n - 1)).roundToInt().coerceIn(0, n - 1)], T.small, pal.dim)
            val mid = (max + min) / 2; NumberBox(label, v?.let { "$it of $max" }, v?.let(level) ?: 0, { k -> onSet(if (v == null) mid else (v - k).coerceIn(min, max)) }, { k -> onSet(if (v == null) mid else (v + k).coerceIn(min, max)) }) { o = true } }
        if (o) NumSheet(label, "of $max", v?.toDouble(), max = max.toDouble(), onClose = { o = false }) { x -> o = false; onSet(x?.roundToInt()?.coerceIn(min, max)) }; return }
    val h = LocalHapticFeedback.current; val cur by rememberUpdatedState(v); val cb by rememberUpdatedState(onSet)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { iconFor(label)?.let { Icon(it, null, Modifier.size(20.dp), tint = LocalTint.current ?: pal.go); Spacer(Modifier.width(8.dp)) }; Txt(label, T.h3, m = Modifier.weight(1f)); if (goal.ok) Txt("Goal ${Fmt.trim(goal)}", T.small, pal.dim, Modifier.padding(end = 12.dp))
            if (v == null) Txt("–", T.h1, pal.dim) else { val t = tone(level(v)); Row(Modifier.pop(v).clip(BLOB).background(t.soft).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(face?.invoke(v) ?: markIcon(levelMark(level(v)))!!, null, Modifier.size(if (face != null) 26.dp else 18.dp), tint = t.text); Spacer(Modifier.width(6.dp)); Txt("$v", T.h2, t.text) } } }
        val n = max - min + 1; val f by animateFloatAsState(if (v == null) 0f else (v - min + 1f) / n, spring(.62f, 420f), label = "")
        val line = pal.sunk; Box(Modifier.fillMaxWidth().height(48.dp).clip(if (SMOOTH.value) CircleShape else STEPPED_SMALL).background(if (SMOOTH.value) pal.sunk else Color.Transparent)
            .semantics { spoken = "$label, ${v ?: "not set"}"; progressBarRangeInfo = ProgressBarRangeInfo((v ?: min).toFloat(), min.toFloat()..max.toFloat(), n - 2); setProgress { cb(it.roundToInt().coerceIn(min, max)); true } }
            .pointerInput(Unit) { detectTapGestures { o -> val x = (o.x / size.width * n).toInt().coerceIn(0, n - 1) + min; h.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb(if (cur == x) null else x) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { ch, _ -> val x = (ch.position.x / size.width * n).toInt().coerceIn(0, n - 1) + min; if (x != cur) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb(x) } } }) {
            if (SMOOTH.value) Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f, 1f)).clip(CircleShape).background(c))
            else Canvas(Modifier.matchParentSize()) { val g = grid(); val w = size.width / n; for (i in 0 until n) { val x = floor(w * i); drawRect(if ((i + .5f) / n < f) c else line, Offset(x, 0f), Size(floor(w * (i + 1)) - x - (if (i < n - 1) g else 0f), size.height)) } }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) { for (i in min..max) { val hit = v != null && i <= v; val tc by animateColorAsState(if (hit) onto(c, on) else pal.dim, label = ""); Box(Modifier.weight(1f), Alignment.Center) { Txt("$i", if (i == v) T.h2 else T.h3, tc) } } }
        }
        if (anchors.isNotEmpty()) Txt(if (v == null) anchors.last() else anchors[((v - min).toDouble() / (n - 1) * (anchors.size - 2)).roundToInt().coerceIn(0, anchors.size - 2)], T.small, pal.dim, Modifier.padding(top = 4.dp, start = 4.dp))
    }
}
/** Faces from very unhappy to very happy. */
fun faceOf(share: Double): ImageVector = when { share < .25 -> Icons.Rounded.SentimentVeryDissatisfied; share < .45 -> Icons.Rounded.SentimentDissatisfied; share < .62 -> Icons.Rounded.SentimentNeutral; share < .85 -> Icons.Rounded.SentimentSatisfied; else -> Icons.Rounded.SentimentVerySatisfied }

@Composable fun Toggle(label: String, on: Boolean, c: Color = pal.btn, sub: String? = null, icon: ImageVector? = iconFor(label), onSet: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().tap(R20, give = .98f) { onSet(!on); Sound.of(if (on) Snd.OFF else Snd.ON) }.semantics(true) { role = Role.Switch; toggleableState = androidx.compose.ui.state.ToggleableState(on) }.padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    if (icon != null) { val b by animateColorAsState(if (on) c else pal.sunk, label = ""); Box(Modifier.size(36.dp).clip(BLOB).background(b), Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = if (on) onto(c) else pal.dim) }; Spacer(Modifier.width(12.dp)) }
    Column(Modifier.weight(1f).padding(end = 12.dp)) { Txt(label, T.h3); if (sub != null) Txt(sub, T.small, pal.dim) }
    if (SMOOTH.value) Switch(on, null, thumbContent = { Icon(if (on) Icons.Rounded.Check else Icons.Rounded.Close, null, Modifier.size(14.dp), tint = if (on) c else pal.card) }, colors = SwitchDefaults.colors(checkedTrackColor = c, checkedThumbColor = Color.White, uncheckedTrackColor = pal.sunk, uncheckedBorderColor = pal.dim, uncheckedThumbColor = pal.dim))
    else { val x by animateDpAsState(if (on) 24.dp else 0.dp, spring(.7f, 600f), label = ""); val bg by animateColorAsState(if (on) c else pal.line, label = ""); Box(Modifier.size(52.dp, 28.dp).clip(STEPPED_SMALL).background(bg).padding(CELL * 2)) { Box(Modifier.offset(x = x).size(52.dp - 24.dp - CELL * 4, 28.dp - CELL * 4).clip(STEPPED_SMALL).background(if (on) onto(c) else pal.dim), Alignment.Center) { Icon(if (on) Icons.Rounded.Check else Icons.Rounded.Close, null, Modifier.size(16.dp), tint = if (on) c else pal.card) } } }
}

/** Green when the link helps, red when it hurts, neutral when it is neither. */
@Composable fun LawCard(l: Law, c: Color = LocalTint.current ?: pal.go, onClick: (() -> Unit)? = null) { val lv = if (l.good > 0) 5 else if (l.good < 0) 1 else 0; val t = tone(lv); val k = if (lv > 0) t.text else c
    Panel(pad = 16.dp, onClick = onClick) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(if (l.good > 0) Icons.AutoMirrored.Rounded.TrendingUp else if (l.good < 0) Icons.AutoMirrored.Rounded.TrendingDown else Icons.Rounded.Link, k, 38.dp, if (l.good > 0) "Goes with better results" else if (l.good < 0) "Goes with worse results" else null); Txt(l.text, T.body, m = Modifier.padding(start = 12.dp).weight(1f)) }; Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Bar(l.strength.coerceAtMost(1.0), if (lv > 0) t.fill else c, Modifier.weight(1f), h = 8.dp); Spacer(Modifier.width(12.dp)); LevelTag(l.value, lv, mark = "") }; if (LocalEdition.current == Edition.ACE) Certainty(l)
        Spacer(Modifier.height(4.dp)); Txt(listOf(l.status, "${l.days} days").filter { it.isNotEmpty() }.joinToString(", "), T.small, pal.dim) } }
@Composable fun Empty(text: String) = Panel(color = pal.sunk) { Row(verticalAlignment = Alignment.CenterVertically) { PetArt("sit", 1.5.dp); Txt(text, T.body, pal.dim, Modifier.padding(start = 12.dp)) } }

/** Decoration a screen reader should skip. */
fun Modifier.quiet() = clearAndSetSemantics {}

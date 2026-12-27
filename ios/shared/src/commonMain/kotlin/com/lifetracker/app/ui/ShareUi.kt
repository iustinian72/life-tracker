// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.data.Share
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/** Paper and ink of a picture. box: darker ground under coloured marks, so they show on any colour. */
class Ink(val a: Color, val b: Color, val ink: Color, val dim: Color, val box: Color, val multi: Boolean)
private val DUSK = Color(0xFF15182B)
private fun half(c: Color) = Color(c.red * .42f, c.green * .42f, c.blue * .42f)
/** Night, the colour of the theme, three category colours and white paper. */
@Composable private fun inks(): List<Ink> { val t = pal.btn; val c = CATS.value; return remember(t, c) { listOf(Ink(DUSK, Color(0xFF0B0D1A), Color.White, Color(0xFFB4BED0), Color.White.copy(alpha = .07f), true)) + listOf(t, Cat.PROD.c, Cat.MOOD.c, Cat.HEALTH.c).distinct().map { Ink(it, half(it), Color.White, Color.White.copy(alpha = .78f), DUSK.copy(alpha = .5f), false) } + Ink(Color.White, Color(0xFFE8EFEB), Color(0xFF14231F), Color(0xFF54645F), Color(0xFFEDF2EF), true) } }

/** What a picture needs besides the shot itself. */
class Subject(val r: Recap, val kind: String, val title: String, val name: String, val habit: Boolean, val sample: Boolean)
class Art(val shot: Shot, val icon: Painter)
@Composable fun arts(r: Recap, kind: String): List<Art> { val l = remember(r, kind) { shots(r, kind) }; return l.map { s -> key(s.id) { Art(s, rememberVectorPainter(iconFor(s.icon) ?: s.cat?.icon ?: Icons.Rounded.AutoAwesome)) } } }

/** Draws in units of 1/360 of the width, so the preview and the finished picture are the same drawing. */
private class Pen(val d: DrawScope, val tm: TextMeasurer, val k: Ink) { val u = d.size.width / 360f; val high = d.size.height / u
    private fun lay(s: String, px: Float, w: Float, weight: FontWeight, lines: Int, align: TextAlign, color: Color) = tm.measure(s, TextStyle(color = color, fontSize = px.sp, lineHeight = (px * 1.12f).sp, fontWeight = weight, letterSpacing = (-px * .025f).sp, textAlign = align), overflow = TextOverflow.Ellipsis, softWrap = lines > 1, maxLines = lines, constraints = Constraints(maxWidth = (w * u).toInt()), density = Density(u, 1f))
    /** Returns the height used. fit: shrinks until the text fits on its line. */
    fun text(s0: String, x: Float, y: Float, px: Float, w: Float = 312f, color: Color = k.ink, weight: FontWeight = FontWeight.Black, lines: Int = 1, align: TextAlign = TextAlign.Start, fit: Boolean = false, own: Boolean = false, dry: Boolean = false): Float { val s = if (own) s0 else tr(s0); if (s.isEmpty()) return 0f; var p = px; var l = lay(s, p, w, weight, lines, align, color); while (fit && l.hasVisualOverflow && p > 18f) { p *= .92f; l = lay(s, p, w, weight, lines, align, color) }
        val dx = when (align) { TextAlign.Center -> (w * u - l.size.width) / 2; TextAlign.End -> w * u - l.size.width; else -> 0f }; if (!dry) d.drawText(l, topLeft = Offset(x * u + dx, y * u)); return l.size.height / u }
    fun box(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float) = d.drawRoundRect(c, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u))
    fun dot(x: Float, y: Float, r: Float, c: Color) = d.drawCircle(c, r * u, Offset(x * u, y * u))
    fun icon(p: Painter, x: Float, y: Float, s: Float, c: Color) = d.translate(x * u, y * u) { with(p) { draw(Size(s * u, s * u), colorFilter = ColorFilter.tint(c)) } }
    /** The seven lines of the app. */
    fun waves(y0: Float, gap: Float, w: Float, alpha: Float) { for (i in 0 until 7) { val p = Path(); var x = -12f; while (x <= 372f) { val y = y0 + i * gap + sin(x / 360f * 6f + i * .7f) * gap * .8f; if (x < -11f) p.moveTo(x * u, y * u) else p.lineTo(x * u, y * u); x += 6f }; d.drawPath(p, (if (k.multi) Cat.entries[i].c else Color.White).copy(alpha = alpha), style = Stroke(w * u, cap = StrokeCap.Round)) } } }

/** One recap picture, 9:16 for stories or 4:5 for chats and posts. Stories keep clear of the top and bottom, where Instagram and WhatsApp put their own buttons. */
fun DrawScope.shotPicture(tm: TextMeasurer, k: Ink, a: Art, s: Subject) { drawRect(Brush.verticalGradient(listOf(k.a, k.b))); val p = Pen(this, tm, k); val story = p.high > 520; val top = if (story) 88f else 24f; val end = p.high - if (story) 112f else 24f
    if (story) { p.waves(-18f, 12f, 8f, if (k.multi) .9f else .2f); p.waves(p.high - 74f, 13f, 9f, if (k.multi) .9f else .2f) } else p.waves(20f, 68f, 10f, if (k.multi) .1f else .07f)
    // whose and when
    var y = top; if (s.name.isNotEmpty()) y += p.text(if (Lang.on) s.name else "${s.name}'s", 24f, y, 20f, color = k.dim, weight = FontWeight.ExtraBold, fit = true, own = true); y += p.text(s.title, 24f, y, if (a.shot.id == "all") 50f else 34f, fit = true) + 10
    // signature
    Cat.entries.forEachIndexed { i, c -> p.dot(28f + i * 9, end - 7, 3.4f, if (k.multi) c.c else Color.White.copy(alpha = .8f)) }; p.text(if (s.sample) "Sample data" else "Life Tracker", 150f, end - 16, 12f, 186f, k.dim, FontWeight.Bold, align = TextAlign.End); val low = end - 28
    when (a.shot.id) { "all" -> summary(p, s, y, low); "map" -> { y += p.text(a.shot.big + " " + tr(a.shot.unit), 24f, y, 22f, color = k.dim, weight = FontWeight.ExtraBold, own = true) + 10; days(p, s, y, low) }
        else -> { val who = a.shot.id == "who"; val big = if (who) 46f else 92f; fun run(from: Float, dry: Boolean): Float { var q = from; if (!dry) { p.dot(180f, q + 42, 42f, k.ink); p.icon(a.icon, 155f, q + 17, 50f, if (k.ink == Color.White) (if (k.multi) a.shot.cat?.c ?: k.a else k.a) else Color.White) }; q += 98
            q += p.text(a.shot.big, 24f, q, big, align = TextAlign.Center, fit = true, own = a.shot.own, dry = dry); if (a.shot.unit.isNotEmpty()) q += p.text(a.shot.unit, 24f, q, 26f, align = TextAlign.Center, fit = true, dry = dry) + 4; if (a.shot.say.isNotEmpty()) q += 6 + p.text(a.shot.say, 40f, q + 6, 17f, 280f, k.dim, FontWeight.Bold, 3, TextAlign.Center, dry = dry); return q - from }
            val h = run(0f, true); run(y + max(0f, (low - y - h) / 2), false) } } }

private fun DrawScope.summary(p: Pen, s: Subject, y0: Float, low: Float) { val r = s.r; val e = r.e; val f = shotFacts(r, s.habit); val rows = (f.size + 1) / 2; val pill = if (s.kind == "week") 0f else 46f; val chart = (low - y0 - pill - rows * 50 - 14).coerceIn(60f, 150f); p.box(24f, y0, 312f, chart, p.k.box, 20f)
    // a year is drawn by month, shorter periods by day
    val v = r.cats.map { c -> c to if (r.days > 40) r.months(S.of(c)).map { it.second } else r.ix.map { e[S.of(c)][it] } }; val all = v.flatMap { it.second }.filter { it.ok }; val lo = (all.minOrNull() ?: 0.0) - 2; val hi = (all.maxOrNull() ?: 100.0) + 2
    v.forEach { (c, l) -> val path = Path(); var on = false; var n = 0; var last = Offset.Zero; l.forEachIndexed { i, x -> if (x.ok) { last = Offset((38 + if (l.size < 2) 142f else 284f * i / (l.size - 1)) * p.u, (y0 + 12 + (chart - 24) * (1 - ((x - lo) / (hi - lo)).toFloat())) * p.u); if (on) path.lineTo(last.x, last.y) else path.moveTo(last.x, last.y); on = true; n++ } }; if (n == 1) drawCircle(c.c, 3 * p.u, last) else drawPath(path, c.c, style = Stroke((if (l.size > 20) 2.6f else 3.6f) * p.u, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.cornerPathEffect(8 * p.u))) }
    f.forEachIndexed { i, (n, x, own) -> val gx = 24f + (i % 2) * 160; val gy = y0 + chart + 10 + (i / 2) * 50; p.text(x, gx, gy, 24f, 150f, fit = true, own = own); p.text(n, gx, gy + 28, 13f, 150f, p.k.dim, FontWeight.Bold) }
    if (pill > 0) { val w = r.persona; val t = tr(w.name); val y = y0 + chart + 14 + rows * 50; val c = if (p.k.multi) w.cat.c else Color.White.copy(alpha = .22f); p.box(24f, y, 312f, 38f, c, 19f); p.text(t, 36f, y + 8, 18f, 288f, Color.White, FontWeight.ExtraBold, align = TextAlign.Center, fit = true, own = true) } }

/** Every day as a dot in its score colour; a week as seven bars. */
private fun DrawScope.days(p: Pen, s: Subject, y0: Float, low: Float) { val r = s.r; val e = r.e; val goal = e.target(null); val none = p.k.dim.copy(alpha = .22f); val h = low - y0 - 26; p.box(24f, y0, 312f, h, p.k.box, 20f)
    fun lv(i: Int) = if (i !in 0 until e.n || !e.logged[i]) -1 else Level.score(e[S.LIFE][i], goal)
    fun col(l: Int) = if (l < 0) none else if (l == 0) p.k.dim.copy(alpha = .6f) else LEVELS[l]
    val x0 = 36f; val w = 288f; val t0 = y0 + 12; val hh = h - 24
    if (r.days <= 7) { val q = w / 7; for (n in 0 until r.days) { val i = e.idx(r.from + n); val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; val b = if (v.ok) max(10f, (hh - 50) * (v / 100).toFloat().coerceIn(0f, 1f)) else 10f; val x = x0 + n * q; val foot = t0 + hh - 22; p.box(x + 4, foot - b, q - 8, b, col(lv(i)), 9f); if (v.ok) p.text(Fmt.n0(v), x, foot - b - 22, 16f, q, align = TextAlign.Center); p.text(Fmt.WD[Fmt.wd(r.from + n) - 1], x, foot + 5, 12f, q, p.k.dim, FontWeight.Bold, align = TextAlign.Center) } }
    else if (r.days <= 40) { val lead = Fmt.wd(r.from) - 1; val rows = (r.days + lead + 6) / 7; val q = min(w / 7, hh / rows); val ox = x0 + (w - q * 7) / 2; val oy = t0 + (hh - q * rows) / 2; for (n in 0 until r.days) { val g = n + lead; p.box(ox + g % 7 * q + q * .06f, oy + g / 7 * q + q * .06f, q * .88f, q * .88f, col(lv(e.idx(r.from + n))), q * .34f); p.text("${n + 1}", ox + g % 7 * q, oy + g / 7 * q + q * .32f, q * .32f, q, Color.White.copy(alpha = if (lv(e.idx(r.from + n)) < 0 && !(p.k.ink == Color.White)) 0f else .85f), FontWeight.Bold, align = TextAlign.Center) } }
    else { val q = (w - 14) / 31; val hy = hh / 12; for (m in 1..12) p.text(MONTH1[m - 1], x0, t0 + hy * (m - 1) + hy / 2 - 6, 10f, 14f, p.k.dim, FontWeight.Bold, own = true); for (n in 0 until r.days) { val d = (r.from + n).date(); p.box(x0 + 14 + (d.dayOfMonth - 1) * q + q * .08f, t0 + (d.monthValue - 1) * hy + hy * .1f, q * .84f, hy * .8f, col(lv(e.idx(r.from + n))), q * .4f) } }
    val y = low - 18; p.text("Rough", 24f, y, 12f, 80f, p.k.dim, FontWeight.Bold); (1..6).forEach { p.dot(130f + it * 14, y + 7, 5f, LEVELS[it]) }; p.text("Great", 236f, y, 12f, 100f, p.k.dim, FontWeight.Bold, align = TextAlign.End) }
private val MONTH1 get() = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December").map { tr(it).take(1) }

/** The finished file, 1080 pixels wide. */
private fun bitmap(story: Boolean, draw: DrawScope.() -> Unit): Pic { val h = if (story) 1920 else 1350; val b = ImageBitmap(1080, h); CanvasDrawScope().draw(Density(3f, 1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b), Size(1080f, h.toFloat()), draw); return b.pic() }

@Composable fun ShotView(a: Art, s: Subject, ink: Ink, m: Modifier) { val tm = rememberTextMeasurer(64); com.lifetracker.app.data.Words.turn.intValue; val say = say(if (a.shot.id == "all") "Your picture" else "${a.shot.big} ${a.shot.unit}"); Canvas(m.semantics { contentDescription = say }) { shotPicture(tm, ink, a, s) } }
/** The picture on the last card of a recap. */
@Composable fun ShotCard(ctx: Ctx, r: Recap, kind: String, title: String, m: Modifier) { val a = arts(r, kind)[0]; ShotView(a, Subject(r, kind, title, ctx.data.name, true, ctx.store.demo), inks()[0], m.fillMaxWidth().aspectRatio(.8f).clip(R28)) }

/** Pick a picture, a shape and a colour, then send it. */
@Composable fun ShareStudio(ctx: Ctx, r: Recap, kind: String, title: String, first: String, close: () -> Unit) { val c = LocalContext.current; val st = ctx.store; val h = LocalHapticFeedback.current; val sc = rememberCoroutineScope(); val tm = rememberTextMeasurer(8); val art = arts(r, kind); val ink = inks(); val calm = LocalCalm.current
    val story = st.pref("share.shape") != "post"; val named = st.pref("share.name") != "0"; val habit = st.pref("share.habit") != "0"; val at = (st.pref("share.ink").toIntOrNull() ?: 0).coerceIn(ink.indices); val me = ctx.data.name; val sheet = Subject(r, kind, title, if (named) me else "", habit, st.demo)
    val pg = rememberPagerState(art.indexOfFirst { it.shot.id == first }.coerceAtLeast(0)) { art.size }; val apps by produceState(emptyList<Share.To>()) { value = withContext(Dispatchers.IO) { Share.apps(c) } }; var busy by remember { mutableStateOf(false) }; var saved by remember { mutableIntStateOf(0) }; var fresh by remember { mutableStateOf(false) }; LaunchedEffect(saved) { if (saved > 0) { fresh = true; delay(2500); fresh = false } }
    BackHandler { close() }
    fun make(done: suspend (Pic) -> Unit) { if (busy) return; busy = true; h.performHapticFeedback(HapticFeedbackType.LongPress); val a = art[pg.currentPage]; sc.launch { try { done(bitmap(story) { shotPicture(tm, ink[at], a, sheet) }) } catch (e: CancellationException) { throw e } catch (_: Exception) { ctx.say("That didn't work. Try another app.") } finally { busy = false } } }
    fun send(to: Share.To?) = make { b -> val u = withContext(Dispatchers.IO) { Share.write(c, b) }; c.startActivity(Share.intent(u, to)); st.mark("share") }
    CompositionLocalProvider(LocalContentColor provides Color.White) { BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0B0D1A)).pointerInput(Unit) { detectTapGestures { } }.safeDrawingPadding()) { val flat = maxHeight < 560.dp
        @Composable fun chip(t: String, on: Boolean, i: androidx.compose.ui.graphics.vector.ImageVector, go: () -> Unit) = Row(Modifier.heightIn(min = 44.dp).tap(CircleShape, give = .92f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); go() }.semantics { selected = on; role = Role.Button }.background(if (on) Color.White else Color.White.copy(alpha = .14f)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) { val f = if (on) DUSK else Color.White; Icon(i, null, Modifier.size(18.dp), tint = f); Txt(t, T.h3, f, Modifier.padding(start = 6.dp), 1) }
        @Composable fun tile(t: String, go: () -> Unit, own: Boolean = false, pic: @Composable () -> Unit) = Column(Modifier.widthIn(min = 72.dp).tap(R20, give = .9f, onClick = go).semantics { role = Role.Button }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { pic(); Txt(t, T.small.copy(fontWeight = FontWeight.Bold), m = Modifier.padding(top = 6.dp), max = 1, raw = own) }
        @Composable fun round(i: androidx.compose.ui.graphics.vector.ImageVector, col: Color) = Box(Modifier.size(54.dp).clip(CircleShape).background(col), Alignment.Center) { Icon(i, null, Modifier.size(28.dp), tint = Color.White) }
        @Composable fun bar() = Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Share", T.h1, m = Modifier.weight(1f), max = 1); RoundBtn(Icons.Rounded.Close, "Close", Color.White.copy(alpha = .16f), Color.White, 44.dp, close) }
        @Composable fun pictures(m: Modifier) = BoxWithConstraints(m, Alignment.Center) { val ratio = if (story) 9f / 16 else .8f; val wide = maxWidth; val w = min((maxHeight - 26.dp).coerceAtLeast(60.dp) * ratio, wide * (if (flat) .94f else .8f)); Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(pg, Modifier.fillMaxWidth(), PaddingValues(horizontal = (wide - w) / 2), PageSize.Fixed(w), pageSpacing = 4.dp, beyondViewportPageCount = 1, key = { art[it].shot.id }) { n -> ShotView(art[n], sheet, ink[at], Modifier.graphicsLayer { val o = abs((pg.currentPage - n) + pg.currentPageOffsetFraction).coerceIn(0f, 1f); val z = if (calm) 1f else 1 - .1f * o; scaleX = z; scaleY = z; alpha = 1 - .5f * o }.width(w).aspectRatio(ratio).clip(R20)) }
            Row(Modifier.padding(top = 10.dp).height(8.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { art.indices.forEach { n -> val z by animateDpAsState(if (n == pg.currentPage) 20.dp else 7.dp, label = ""); Box(Modifier.size(z, 7.dp).clip(CircleShape).background(Color.White.copy(alpha = if (n == pg.currentPage) 1f else .35f))) } } } }
        @Composable fun tools() { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) { chip("Story", story, Icons.Rounded.StayCurrentPortrait) { st.setPref("share.shape", "") }; chip("Post", !story, Icons.Rounded.CropPortrait) { st.setPref("share.shape", "post") }
                if (me.isNotEmpty()) chip("My name", named, if (named) Icons.Rounded.Check else Icons.Rounded.Add) { st.setPref("share.name", if (named) "0" else "") }; if (pg.currentPage == 0 && r.habits.isNotEmpty()) chip("Habit", habit, if (habit) Icons.Rounded.Check else Icons.Rounded.Add) { st.setPref("share.habit", if (habit) "0" else "") } }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) { ink.forEachIndexed { n, k -> Box(Modifier.size(44.dp).tap(CircleShape, give = .85f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); st.setPref("share.ink", "$n") }.semantics { selected = n == at; role = Role.RadioButton; spoken = "Colour ${n + 1}" }.border(3.dp, if (n == at) Color.White else Color.Transparent, CircleShape).padding(6.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(k.a, k.b))).border(1.dp, Color.White.copy(alpha = .4f), CircleShape)) } }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp).burst(saved, Color.White), Arrangement.spacedBy(4.dp)) { apps.forEach { a -> tile(a.name, { send(a) }, a.comp == null) { a.icon?.let { Image(it.asImageBitmap(), null, Modifier.size(54.dp).clip(CircleShape)) } } }
                if (Share.canSave) tile(if (fresh) "In your gallery" else "Save", { make { b -> withContext(Dispatchers.IO) { Share.save(c, b) }; saved++; h.performHapticFeedback(HapticFeedbackType.LongPress) } }) { round(if (fresh) Icons.Rounded.Check else Icons.Rounded.Download, YES) }; tile("More apps", { send(null) }) { round(Icons.Rounded.Share, Color(0xFF1B58C9)) } } }
        if (flat) Row(Modifier.fillMaxSize()) { pictures(Modifier.weight(.46f).fillMaxHeight().padding(top = 8.dp)); Column(Modifier.weight(.54f).fillMaxHeight().verticalScroll(rememberScrollState())) { bar(); tools() } } else Column(Modifier.fillMaxSize()) { bar(); pictures(Modifier.weight(1f).fillMaxWidth()); Spacer(Modifier.height(6.dp)); tools(); Txt("Money and notes are never on it.", T.small, Color.White.copy(alpha = .7f), Modifier.fillMaxWidth().padding(bottom = 10.dp, top = 2.dp), align = TextAlign.Center) } } } }

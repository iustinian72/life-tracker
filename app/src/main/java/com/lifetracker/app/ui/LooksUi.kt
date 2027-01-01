package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*
import java.time.LocalDate
import kotlin.math.*

/** The looks people choose from, with what they are like. Every other theme still works for those who have it. */
val THEME_PICKS = listOf(NIGHT_LOOK to "Black, one orange, tonight's real stars", "Classic" to "Bright lines on white, the original", "Newsprint" to "Only black, white and grey", "Deep Water" to "Deep blue, darker as you go down", "Olive Grove" to "Leaves, earth and warm stone", "Fig" to "Pink all the way through")
/** What a theme is called on the page. The name it is saved under never changes. */
fun lookName(s: String) = if (s == "Classic") "City Lines" else s

/** The holidays with a theme of their own, as a place in the year from 0 to 1 and their colour. */
private fun lanterns(year: Int): List<Pair<Float, Color>> { val first = LocalDate.of(year, 1, 1).ep(); val plain = setOf("Winter", "Spring", "Summer", "Fall"); val out = ArrayList<Pair<Float, Color>>(); var from = -1; var name = ""
    for (i in 0..365) { val n = if (i == 365) "" else seasonOf(first + i); if (n != name) { if (name.isNotEmpty() && name !in plain) out += (from + i) / 2f / 365f to schemeOf(name, first + from).light.btn; from = i; name = n } }; return out }
/** The next season after the one of today, with its first day. */
fun nextSeason(today: Int): Pair<String, Int> { val now = seasonOf(today); var d = today + 1; while (seasonOf(d) == now && d < today + 200) d++; return seasonOf(d) to d }
private fun rnd(i: Int, k: Double) = (sin(i * k) * 43758.5453).let { it - floor(it) }.toFloat()

/** One of twelve months at a place from 0 to 1, blended with its neighbours, so no season ends at a line. */
private fun month(l: List<Color>, x: Float): Color { val u = (x * 12 - .5f + 12) % 12; val i = u.toInt(); return lerp(l[i % 12], l[(i + 1) % 12], u - i) }
private fun hex(vararg v: Long) = v.map { Color(it) }
private val SKY = hex(0xFFBFD8EE, 0xFFC9DDEE, 0xFFDDE3EC, 0xFFF3DCE4, 0xFFF6DDE0, 0xFFFBE6C4, 0xFFFFE3AE, 0xFFFFDDA6, 0xFFFBD3A5, 0xFFF3C3A0, 0xFFD9C6CB, 0xFFC5D3E6)
private val NIGHT = hex(0xFF0E1B38, 0xFF12203E, 0xFF1C2444, 0xFF2A2349, 0xFF2E2549, 0xFF1F2F4E, 0xFF18344F, 0xFF20304A, 0xFF332B45, 0xFF3A2538, 0xFF241F3A, 0xFF111B38)
private val FAR = hex(0xFF9DBBD8, 0xFFA6C0D4, 0xFFA9C3B4, 0xFFA5CBA0, 0xFF93C48E, 0xFF92BF7C, 0xFFABBF6C, 0xFFC6B862, 0xFFD6A25C, 0xFFCB8358, 0xFFB08F90, 0xFFA0B4CE)
private val NEAR = hex(0xFFEDF4FA, 0xFFE3EEF3, 0xFF9CC29A, 0xFF62AE68, 0xFF479E58, 0xFF4A9A4C, 0xFF7FA544, 0xFFA9A440, 0xFFBE8336, 0xFFA9602F, 0xFF96776A, 0xFFE4ECF5)
private val CROWN = hex(0xFFFFFFFF, 0xFFF3F8FC, 0xFFF9C6D8, 0xFFF59DBD, 0xFF7CC576, 0xFF2F8F4E, 0xFF277F45, 0xFF5E8F35, 0xFFE3A32B, 0xFFE06A2A, 0xFFB5452B, 0xFFFFFFFF)

/** The whole year as one landscape: snow, blossom, green, gold and snow again. Lanterns stand for the holidays, and the sun is where today is.
 *  The land is painted once into a picture. Only what falls is drawn again for every frame: with all of it, the graphics of a test phone broke down. */
@Composable fun YearLand(today: Int, m: Modifier = Modifier) { val dark = pal.dark; val y = today.date(); val lamps = remember(y.year) { lanterns(y.year) }; val t = loop(14000, .3f, gap = 24); val at = (y.dayOfYear - 1) / 365f
    fun across(l: List<Color>, f: (Color) -> Color = { it }) = Brush.horizontalGradient(*(0..24).map { it / 24f to f(month(l, it / 24f)) }.toTypedArray())
    val dusk = { c: Color -> if (dark) lerp(c, Old.c0B1226, .52f) else c }; val sky = remember(dark) { across(if (dark) NIGHT else SKY) }; val far = remember(dark) { across(FAR, dusk) }; val near = remember(dark) { across(NEAR, dusk) }
    fun DrawScope.land() { val w = size.width; val h = size.height; val u = 1.dp.toPx(); drawRect(sky)
        if (dark) for (i in 0 until 46) drawCircle(Color.White.copy(alpha = .25f + .55f * rnd(i, 91.7)), (.5f + .8f * rnd(i, 33.1)) * u, Offset(w * rnd(i, 127.1), h * .55f * rnd(i, 311.7)))
        val sun = { x: Float -> h * (.44f - .30f * sin(PI.toFloat() * x)) }
        for (i in 0..52) { val x = i / 52f; drawCircle((if (dark) Color.White else Old.c3B4658).copy(alpha = if (x <= at) .55f else .18f), 1.1f * u, Offset(w * x, sun(x))) }
        lamps.forEach { (x, c) -> val q = Offset((w * x).coerceIn(7 * u, w - 7 * u), sun(x)); drawCircle(c.copy(alpha = .25f), 8 * u, q); drawCircle(Color.White, 4.6f * u, q); drawCircle(c, 3.4f * u, q) }
        val back = { x: Float -> h * (.67f - .06f * sin(x * 11f + .6f) - .028f * sin(x * 25f + 1.2f)) }; val front = { x: Float -> h * (.83f - .045f * sin(x * 8f + 2.1f) - .02f * sin(x * 19f)) }
        fun hill(f: (Float) -> Float) = Path().apply { moveTo(0f, h); var x = 0f; while (x <= w + 4) { lineTo(x, f(x / w)); x += 4 }; lineTo(w, h); close() }
        // trees: small ones on the far hill, larger ones in front
        fun tree(x: Float, y0: Float, z: Float) { val c = dusk(month(CROWN, x)); drawLine(dusk(Old.c6B4A3A), Offset(w * x, y0 + 2 * u), Offset(w * x, y0 - z * 1.3f), z * .26f, StrokeCap.Round); val q = Offset(w * x, y0 - z * 1.9f); drawCircle(lerp(c, Color.Black, .13f), z * .86f, Offset(q.x + z * .34f, q.y + z * .22f)); drawCircle(c, z * .92f, q); drawCircle(lerp(c, Color.White, .22f), z * .42f, Offset(q.x - z * .28f, q.y - z * .28f)) }
        drawPath(hill(back), far); for (i in 0 until 17) { val x = (i + .2f + .6f * rnd(i, 17.3)) / 17; tree(x, back(x) + 2 * u, (3.6f + 1.6f * rnd(i, 41.9)) * u) }
        drawPath(hill(front), near); for (i in 0 until 12) { val x = (i + .2f + .6f * rnd(i, 71.3)) / 12; tree(x, front(x) + 4 * u, (6.4f + 2.6f * rnd(i, 23.9)) * u) }
        val q = Offset((w * at).coerceIn(14 * u, w - 14 * u), sun(at)); val glow = Old.cFFC94D; drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = .65f), glow.copy(alpha = 0f)), q, 40 * u), 40 * u, q); drawCircle(Color.White, 11 * u, q); drawCircle(Old.cFFB81F, 8.4f * u, q) }
    Spacer(m.drawWithCache { val img = ImageBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)); CanvasDrawScope().draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(img), size) { land() }; onDrawBehind { drawImage(img); val w = size.width; val h = size.height; val k = t.value; val u = 1.dp.toPx()
        // what falls there: snow, petals, warm light, leaves
        for (i in 0 until 84) { val x = rnd(i, 127.1); val v = (rnd(i, 74.7) + k * (1 + i % 2)) % 1f; val p = Offset(w * x + sin(v * 6.28f + i) * 4 * u, h * v * .92f); val z = (1f + 1.1f * rnd(i, 53.3)) * u; val mo = x * 12
            when { mo < 2f || mo > 11f -> drawCircle(Color.White, z, p)
                mo in 2.4f..4.6f && i % 2 == 0 -> rotate(v * 360 + i * 40, p) { drawOval(Old.cF7A8C4, Offset(p.x - z * 1.5f, p.y - z * .8f), Size(z * 3f, z * 1.6f)) }
                mo in 5.2f..8f && i % 3 == 0 -> drawCircle(Old.cFFF3B8.copy(alpha = .3f + .6f * abs(sin(k * 6.28f + i))), z, Offset(w * x, h * (.60f + .34f * rnd(i, 19.9))))
                mo in 8.6f..10.9f && i % 2 == 0 -> rotate(v * 300 + i * 50, p) { drawOval(if (i % 4 == 0) Old.cE9A12E else Old.cD75B27, Offset(p.x - z * 1.7f, p.y - z * .9f), Size(z * 3.4f, z * 1.8f)) } } } } }) }

/** Follows the year. The first and largest choice. */
@Composable fun YearChoice(st: Store, on: Boolean) { val h = LocalHapticFeedback.current; val (n, d) = remember(st.today) { nextSeason(st.today) }; val now = seasonOf(st.today)
    Column(Modifier.fillMaxWidth().tap(R28, give = .98f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); st.setPref("scheme", "Seasons") }.semantics(true) { selected = on; role = Role.RadioButton }.border(if (on) 3.dp else 1.dp, if (on) pal.go else pal.line, R28).background(pal.card)) { Box { YearLand(st.today, Modifier.fillMaxWidth().height(176.dp)); if (on) Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(30.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = Old.c15181C) } }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)) { Txt("Through the Year", T.h1); Txt("Changes by itself with every season and holiday.", T.body, pal.dim); Txt("${tr("Now")}: ${tr(now)}. ${tr("Next")}: ${tr(n)}, ${tr(Fmt.dm(d))}", T.h3, m = Modifier.padding(top = 6.dp), raw = true) } } }

/** A small Home in the colours of a theme: the lines, a card and the button. */
@Composable private fun LookTile(st: Store, s: Scheme, text: String, on: Boolean, m: Modifier) { val h = LocalHapticFeedback.current; val p = if (pal.dark) s.dark else s.light; val seven = if (pal.dark) s.night else s.cats
    Column(m.tap(R20, give = .96f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); st.setPref("scheme", s.name) }.semantics(true) { selected = on; role = Role.RadioButton }.border(if (on) 3.dp else 1.dp, if (on) pal.go else pal.line, R20).background(p.card)) {
        if (onlyMode(s.name) != null) ViewTile(s.name, Modifier.fillMaxWidth().height(132.dp)) else Spacer(Modifier.fillMaxWidth().height(158.dp).background(p.map).once(s.name, p) { val w = size.width; val u = 1.dp.toPx(); if (s.fx in WITH_SCENE) scene(s.fx, p, seven, u, .95f) else if (s.fx == Fx.STARS) { for (q in 0 until 40) drawCircle(p.ink.copy(alpha = .3f + .6f * rnd(q, 91.7)), (.5f + .9f * rnd(q, 33.1)) * u, Offset(w * rnd(q, 127.1), 80 * u * rnd(q, 311.7))); val o = Offset(w * .74f, 34 * u); drawCircle(p.line, 25 * u, o, style = Stroke(1.2f * u)); drawCircle(p.ink.copy(alpha = .9f), 13 * u, o); drawArc(p.btn, 150f, 120f, false, Offset(o.x - 25 * u, o.y - 25 * u), Size(50 * u, 50 * u), style = Stroke(3 * u, cap = StrokeCap.Round)) } else { fun line(c: Color, y0: Float, y1: Float, x1: Float) { val a = y0 * u; val b = y1 * u; val q = Path().apply { moveTo(0f, a); lineTo(w * x1, a); lineTo(w * x1 + abs(b - a), b); lineTo(w, b) }; drawPath(q, c, style = Stroke(6 * u, join = StrokeJoin.Round)); drawCircle(Color.White, 3 * u, Offset(w * x1 * .55f, a)); drawCircle(Color.White, 3 * u, Offset(w * .9f, b)) }
                line(s.cats[0], 20f, 46f, .22f); line(s.cats[1], 33f, 20f, .30f); line(s.cats[2], 46f, 59f, .42f); line(s.cats[3], 59f, 33f, .52f) }
            drawRoundRect(p.card, Offset(12 * u, 84 * u), Size(w - 24 * u, 32 * u), CornerRadius(16 * u)); for (q in 0..6) drawCircle(seven[q], min(8 * u, (w - 52 * u) / 16), Offset(28 * u + (w - 56 * u) * q / 6, 100 * u))
            drawRoundRect(p.btn, Offset(12 * u, 124 * u), Size(w - 24 * u, 22 * u), CornerRadius(11 * u)); drawRoundRect(Color.White, Offset(w / 2 - 17 * u, 132.5f * u), Size(34 * u, 5 * u), CornerRadius(3 * u)) })
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(lookName(s.name), T.h2, p.ink, Modifier.weight(1f), max = 1); if (on) Icon(Icons.Rounded.CheckCircle, null, Modifier.size(20.dp), tint = p.go) }; if (text.isNotEmpty()) Txt(text, T.small, p.dim, max = 4) } } }

/** All of it: the year on top, the six below, and the one you have from before, if it is another. */
@Composable fun LookPicker(st: Store) { InColour(); val cur = st.pref("scheme").ifEmpty { NIGHT_LOOK }; val all = THEME_PICKS.map { it.first }.toMutableList(); val old = if (cur != "Seasons" && cur !in all && onlyMode(cur) == null) SCHEMES.firstOrNull { it.name == cur } else null
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { YearChoice(st, cur == "Seasons")
        (THEME_PICKS + (if (old != null) listOf(old.name to "The one you chose before") else emptyList())).chunked(2).forEach { r -> Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { r.forEach { (n, t) -> LookTile(st, SCHEMES.first { it.name == n }, t, n == cur, Modifier.weight(1f).fillMaxHeight()) }; if (r.size == 1) Spacer(Modifier.weight(1f)) } }
        Txt("With a view of their own", T.h1, m = Modifier.padding(top = 12.dp)); Txt("Each shows something else out of the window on Home, and some don't fly to the Moon at all.", T.body, pal.dim)
        VIEW_LOOKS.chunked(2).forEach { r -> Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { r.forEach { s -> LookTile(st, s, "", s.name == cur, Modifier.weight(1f).fillMaxHeight()) }; if (r.size == 1) Spacer(Modifier.weight(1f)) } } } }

package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

// One thing of its own for every page from before 2.0.

/** The journal's months as books. Thickness is how much you wrote, the colour is how those days felt. */
@Composable fun BookShelf(l: List<Book>, open: Int?, pick: (Int?) -> Unit) { if (l.size < 2) return; val sc = rememberScrollState(Int.MAX_VALUE); val top = l.maxOf { it.words }.coerceAtLeast(1); val wood = lerp(Color(0xFF8A5A35), pal.card, if (pal.dark) .25f else .1f); val years = l.map { it.month.date().year }.distinct().size > 1
    Panel(pad = 0.dp) { Column { Txt("Your shelf", T.h2, m = Modifier.padding(start = 18.dp, top = 16.dp)); Txt("A book for every month. The more you wrote, the thicker it is, and its colour is your mood.", T.small, pal.dim, Modifier.padding(horizontal = 18.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(sc).padding(start = 18.dp, end = 18.dp, top = 14.dp).heightIn(min = 118.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) { l.forEach { b -> val on = open == b.month; val r = jitter(b.month); val c = if (b.mood.ok) lerp(Color(0xFF5A6B8C), Color(0xFFD9487D), ((b.mood - 4) / 5).toFloat().coerceIn(0f, 1f)) else Color(0xFF54645F)
            val up by animateDpAsState(if (on) 12.dp else 0.dp, spring(.55f, 500f), label = ""); val m = b.month.date(); val name = tr(Fmt.MON[m.monthValue - 1]) + if (years) " ${m.year % 100}" else ""
            Box(Modifier.offset(y = -up).tap(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp), give = .94f) { pick(if (on) null else b.month) }.width((26 + 26 * sqrt(b.words.toFloat() / top)).dp).height((86 + 22 * r).dp).background(c).drawBehind { val w = Color.White.copy(alpha = .5f); drawRect(w, Offset(0f, 9.dp.toPx()), Size(size.width, 2.dp.toPx())); drawRect(w, Offset(0f, size.height - 12.dp.toPx()), Size(size.width, 2.dp.toPx())); drawRect(Color.Black.copy(alpha = .16f), Offset(size.width - 3.dp.toPx(), 0f), Size(3.dp.toPx(), size.height)) }.semantics { selected = on; role = Role.Tab; spoken = Fmt.month(b.month) }, Alignment.Center) { Txt(name, T.small, Color.White, Modifier.sideways(), 1, raw = true) } } }
        Box(Modifier.fillMaxWidth().height(9.dp).background(wood)) } } }
private fun jitter(i: Int) = (sin(i * 12.9898) * 43758.5453).let { (it - floor(it)).toFloat() }
/** Writes along the spine. */
private fun Modifier.sideways() = layout { m, c -> val p = m.measure(androidx.compose.ui.unit.Constraints(maxWidth = c.maxHeight)); layout(p.height, p.width) { p.placeWithLayer(-(p.width - p.height) / 2, (p.width - p.height) / 2) { rotationZ = -90f } } }

/** An envelope that is still closed. The bar runs from the day it was written to the day it opens. */
@Composable fun SealedLetter(ctx: Ctx, l: Letter, tap: () -> Unit) { val n = l.opens - ctx.today; val c = Cat.MOOD.c; val done = (ctx.today - l.written).toFloat() / max(1, l.opens - l.written); val g by grow(l.key, 900); val paper = lerp(c, Color.White, if (pal.dark) .12f else .22f); val say = if (n == 1) "1 day" else "$n days"
    Column(Modifier.rise().fillMaxWidth().tap(R20, give = .97f, onClick = tap).background(paper).drawBehind { val w = size.width; val h = 96.dp.toPx(); val p = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2 + 16f, h * .82f); quadraticTo(w / 2, h, w / 2 - 16f, h * .82f); close() }; drawPath(p, lerp(paper, Color.Black, .12f)); drawPath(p, Color.White.copy(alpha = .25f), style = Stroke(2.dp.toPx())) }.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = 58.dp).size(64.dp).drawBehind { drawCircle(Color.Black.copy(alpha = .2f), size.minDimension / 2, center + Offset(0f, 3.dp.toPx())); for (i in 0 until 12) { val a = i * .5236f; drawCircle(Color(0xFFB3261E), size.minDimension * .13f, center + Offset(cos(a), sin(a)) * (size.minDimension * .41f)) }; drawCircle(Color(0xFFB3261E), size.minDimension * .45f); drawCircle(Color(0xFFD64541), size.minDimension * .34f, style = Stroke(2.dp.toPx())) }, Alignment.Center) { Txt("$n", if (n > 99) T.h3 else T.h2, Color.White, max = 1) }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Opens on ${Fmt.date(l.opens)}", T.h2, Color.White); Txt("Written on ${Fmt.date(l.written)}", T.small, Color.White); Spacer(Modifier.height(10.dp)); Bar(done.toDouble() * g, Color.White, bg = Color.White.copy(alpha = .3f), h = 8.dp); Txt(say, T.small, Color.White, Modifier.padding(top = 5.dp)) } } } }
/** First lines for a letter, for when the page stays white. */
val OPENERS = listOf("What I hope has changed by now: ", "What is on my mind this week: ", "Please don't forget: ", "I promise you that ")

/** The three stops of an event on one line. */
@Composable fun EventLine(ctx: Ctx, r: EventRow) { val stops = listOf("Before" to r.before, "During" to r.during, "After" to r.after); val g by grow(r.ev.id, 900); val rail = pal.sunk; val c = Cat.SCREEN.mark; val far = stops.indexOfLast { it.second.ok }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).drawBehind { val y = 25.dp.toPx(); val w = size.width / 3; drawLine(rail, Offset(w / 2, y), Offset(w * 2.5f, y), 8.dp.toPx(), StrokeCap.Round); if (far > 0) drawLine(c, Offset(w / 2, y), Offset(w / 2 + w * far * g, y), 8.dp.toPx(), StrokeCap.Round) }) { stops.forEach { (l, x) -> val lv = ctx.e.level(S.LIFE, x); Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(50.dp).clip(CircleShape).background(if (x.ok) tone(lv).soft else pal.sunk).border(4.dp, if (x.ok) c else pal.line, CircleShape), Alignment.Center) { Txt(Fmt.n0(x), T.h3, if (x.ok) tone(lv).text else pal.dim, max = 1) }; Txt(l, T.small, pal.dim, Modifier.padding(top = 4.dp)) } } } }

/** Four weeks of a habit, today last. */
@Composable fun HabitDots(ctx: Ctx, h: Int, c: Color) { val e = ctx.e; val from = e.ti - 27; val g by grow(h, 800); val off = pal.sunk; val rest = pal.line; val n = (max(0, from)..e.ti).count { e.habitDone[h][it] }; val say = "$n of the last 28 days"
    Canvas(Modifier.fillMaxWidth().padding(top = 10.dp).height(11.dp).semantics { contentDescription = tr(say) }) { val gap = 3.dp.toPx(); val w = (size.width - gap * 27) / 28; for (k in 0 until 28) { val i = from + k; val on = i in 0 until e.n && e.habitDone[h][i] && g * 28 >= k; drawRoundRect(if (on) c else if (i in 0 until e.n && e.paused[i]) rest else off, Offset(k * (w + gap), 0f), Size(w, size.height), CornerRadius(w * .4f)) } } }

/** Bests that are within reach, or that just fell. */
@Composable fun ChaseCard(ctx: Ctx) { val l = remember(ctx.snap) { chases(ctx.e) }.filter { it.stat == S.LIFE || it.stat?.cat in ctx.cats }.take(3); if (l.isEmpty()) return; val c = Color(0xFFC96A00)
    Panel { Txt("Within reach", T.h2); Txt("Your best of the last 7 days next to your best ever", T.small, pal.dim); l.forEach { x -> Column(Modifier.fillMaxWidth().tap(R16, give = .98f) { ctx.nav.go(Page.Log(x.day)) }.padding(vertical = 9.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { iconFor(x.label)?.let { Icon(it, null, Modifier.size(22.dp), tint = if (pal.dark) Color(0xFFFFB45C) else c) }; Txt(x.label, T.h3, m = Modifier.weight(1f).padding(start = 8.dp)); Txt(x.text(x.now), T.h2) }
        Spacer(Modifier.height(6.dp)); Bar(if (x.beaten) 1.0 else x.share, if (x.beaten) YES else c, h = 12.dp); Txt(if (x.beaten) "A new best. The old one was ${x.text(x.best)}." else if (x.text(x.best) == x.text(x.now)) "Level with your best" else "${x.text(x.best - x.now)} short of ${x.text(x.best)}", T.small, if (x.beaten) tone(5).text else pal.dim, Modifier.padding(top = 4.dp)) } } } }

/** Pages you never opened on this phone are what the Guide and the Search offer first. */
fun opened(ctx: Ctx) = ctx.store.pref("been").split(",").toSet()
@Composable fun Been(name: String) { val st = LocalCtx.current.store; LaunchedEffect(name) { val s = st.pref("been").split(",").filter { it.isNotEmpty() }; if (name !in s && ':' !in name) st.setPref("been", (s + name).takeLast(80).joinToString(",")) } }

/** Your line, said by the one who keeps you company. The other one says it when the first is already your picture. */
@Composable fun Motto(ctx: Ctx, look: Look) { val own = ctx.data.motto; val pet = LocalPet.current; val who = if (faceArt(look.face)?.first == pet) PETS.first { it !== pet } else pet; val seat = ctx.home("tsar") && !LocalPlain.current && !STERN.value; if (own.isEmpty() && !seat) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) { Box(Modifier.weight(1f).tap(RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp), give = .98f) { ctx.nav.go(Page.Sub("Customize:name")) }.background(Color.White.copy(alpha = .16f)).padding(horizontal = 14.dp, vertical = 10.dp)) { if (own.isEmpty()) Txt("Write a line about yourself", T.body, Color.White.copy(alpha = .8f)) else Txt(own, T.h3, Color.White, raw = true) }
        if (seat) PetArt("sit", 1.6.dp, Modifier.padding(start = 4.dp), face = -1, dark = true, pet = who) } }

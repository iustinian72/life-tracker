package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

val Tier.deep get() = Color(a); val Tier.bright get() = Color(b)
private fun Offset.away(a: Float, r: Float) = Offset(x + cos(a) * r, y + sin(a) * r)
private val SIDES = intArrayOf(4, 5, 6, 6, 8, 8, 8, 10, 8, 12, 12)
/** The stone of a tier, cut into facets that catch the light. The computer draws the same one. */
fun DrawScope.gem(x: Tier, o: Offset, r: Float, turn: Float = 0f, on: Boolean = true, off: Color = Color.Gray) { val n = SIDES[x.ordinal]; val step = 6.2832f / n; val out = List(n) { o.away(turn - 1.5708f + it * step, r) }; val mid = List(n) { o.away(turn - 1.5708f + (it + .5f) * step, r * .62f) }
    fun tri(a: Offset, b: Offset, c: Offset, at: Float, high: Float) { val k = (.5f + .5f * cos(at + 2.2f)).let { it * it }; val col = if (!on) off.copy(alpha = .10f + .13f * k) else if (x == Tier.AURORA) lerp(Color.hsv((at / 6.2832f * 360 + turn * 90).mod(360f), .62f, .95f), Color.White, k * .35f * high) else lerp(x.deep, x.bright, (.12f + .88f * k * high).coerceIn(0f, 1f)); val p = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }; drawPath(p, col); drawPath(p, col, style = Stroke(.8f * density)) }
    for (i in 0 until n) { val a = turn + i * step; val j = (i + 1) % n; tri(out[i], out[j], mid[i], a, 1f); tri(out[i], mid[i], mid[(i + n - 1) % n], a - step / 2, .82f); tri(o, mid[i], mid[(i + n - 1) % n], a + 3.14f, .7f) } }
@Composable fun Gem(x: Tier, size: Dp, on: Boolean = true, m: Modifier = Modifier) { val c = pal.ink; Canvas(m.size(size)) { gem(x, center, this.size.minDimension * .47f, .3f, on, c) } }

/** "100^1.5" with the power up where it belongs. */
fun maths(s: String): AnnotatedString = buildAnnotatedString { var i = 0; while (i < s.length) { if (s[i] != '^' || i + 1 >= s.length) { append(s[i++]); continue }; i++; val up = if (s[i] == '(') { var d = 0; var j = i; do { if (s[j] == '(') d++ else if (s[j] == ')') d--; j++ } while (d > 0 && j < s.length); s.substring(i + 1, j - 1).also { i = j } } else { var j = i; while (j < s.length && (s[j].isDigit() || s[j] == '.' && s.getOrNull(j + 1)?.isDigit() == true || j == i && s[j] == '\u2212')) j++; s.substring(i, j).also { i = max(j, i + 1) } }
    withStyle(SpanStyle(baselineShift = BaselineShift(.42f), fontSize = .82.em)) { append(up) } } }

/** Three things to do this week. */
@Composable fun QuestPanel(ctx: Ctx) { val lv = ctx.snap.levels; val l = remember(lv) { lv.week() }; val left = 7 - Fmt.wd(ctx.today); Panel(pad = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Quests of this week", T.h2); Txt("New ones every Monday. All three together bring $SWEEP more", T.small, pal.dim) }; Txt(if (left == 0) "Last day" else "$left ${if (left == 1) "day" else "days"} left", T.small, pal.dim) }
    l.forEach { q -> val c = q.aim.cat?.c ?: pal.btn; val g by grow(q.have to q.aim.id, 800); Row(Modifier.padding(top = 9.dp).fillMaxWidth().clip(R20).background(if (q.done) c.copy(alpha = .18f) else pal.sunk).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(50.dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 5.dp.toPx(); val gap = 12f; val each = 360f / q.aim.need; for (i in 0 until q.aim.need) { drawArc(c.copy(alpha = .22f), -90 + i * each + gap / 2, each - gap, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round)); val part = (g * q.have - i).coerceIn(0f, 1f); if (part > .02f) drawArc(c, -90 + i * each + gap / 2, (each - gap) * part, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round)) } }; if (q.done) Icon(Icons.Rounded.Check, null, tint = c) else Txt("${q.have}/${q.aim.need}", T.small, raw = true) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(q.aim.label, T.h3); Txt(if (q.done) "Done, ${q.aim.xp} points" else "${q.aim.xp} points", T.small, pal.dim) } } } } }

/** Each category as a skill, the tiers, and three numbers about how it goes. */
@Composable fun SkillPanel(ctx: Ctx) { val lv = ctx.snap.levels; Panel(pad = 14.dp) { Txt("Your skills", T.h2); Txt("Every category grows by its own days", T.small, pal.dim); lv.skills.sortedByDescending { it.xp }.forEach { q -> Row(Modifier.fillMaxWidth().tap(R20, give = .98f) { ctx.nav.go(Page.Line(q.cat)) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp), Alignment.Center) { Gem(q.tier, 46.dp); Txt("${q.level}", T.h3.copy(shadow = Shadow(Color.Black.copy(alpha = .75f), Offset(0f, 2f), 6f)), Color.White, raw = true) }; Column(Modifier.weight(1f).padding(start = 12.dp)) { Row { Txt(q.cat.label, T.h3, m = Modifier.weight(1f), max = 1); Txt("${Fmt.n0((q.size - q.into).toDouble())} to level ${q.level + 1}", T.tiny, pal.dim, max = 1) }; Bar(q.into.toDouble() / q.size, q.cat.c, Modifier.padding(top = 4.dp)) } } }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { listOf("Form" to lv.formNow, "Steadiness" to lv.steady, "Balance" to lv.balance).forEach { (n, v) -> Column(Modifier.weight(1f).clip(R20).background(pal.sunk).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (v.ok) Fmt.n0(v) else "–", T.h1); Txt(n, T.tiny, pal.dim, max = 1) } } } } }
@Composable fun TierPanel(ctx: Ctx) { val lv = ctx.snap.levels; val s = rememberScrollState(); Panel(pad = 14.dp) { Txt("Eleven tiers", T.h2); Txt(lv.tier.next?.let { "${it.label} from level ${it.from}" } ?: "You reached the last one", T.small, pal.dim); Row(Modifier.padding(top = 10.dp).horizontalScroll(s), Arrangement.spacedBy(6.dp)) { Tier.entries.forEach { x -> val on = lv.level >= x.from; Column(Modifier.width(78.dp).clip(R20).background(if (lv.tier == x) x.bright.copy(alpha = .2f) else Color.Transparent).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Gem(x, 52.dp, on); Txt(x.label, T.small, if (on) pal.ink else pal.dim, max = 1); Txt("Level ${x.from}", T.tiny, pal.dim, max = 1) } } } } }

/** The rules with your own numbers in them, and one to try. */
@Composable fun FormulaPanel(ctx: Ctx) { val lv = ctx.snap.levels; var open by remember { mutableStateOf(false) }; var score by remember { mutableFloatStateOf(80f) }; var run by remember { mutableFloatStateOf(max(1, lv.sn.e.streakNow(Streak.LOG)).coerceAtMost(120).toFloat()) }; Panel(pad = 14.dp) { Row(Modifier.fillMaxWidth().tap(R20, give = .98f) { open = !open }, verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("The formulas", T.h2); Txt("Exactly how the numbers are made, with yours in them", T.small, pal.dim) }; Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = pal.dim) }
    if (open) { Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(R20).background(pal.sunk).padding(14.dp), Arrangement.spacedBy(4.dp)) { Txt("Try it", T.h3); val xp = Xp.day(score.roundToInt().toDouble(), run.roundToInt()); Row(verticalAlignment = Alignment.CenterVertically) { Txt("$xp", T.giant, pal.go); Txt("points for such a day", T.small, pal.dim, Modifier.padding(start = 10.dp)) }; val g = lv.tier.next?.from ?: (lv.level + 10); Txt("Level $g in about ${Fmt.n0(max(1.0, ceil((Xp.start(g) - lv.points.all).toDouble() / xp)))} such days", T.small, pal.dim); Txt("Life Score of the day: ${score.roundToInt()}", T.small); Slider(score, { score = it }, valueRange = 0f..100f); Txt("Days in a row: ${run.roundToInt()}", T.small); Slider(run, { run = it }, valueRange = 1f..120f) }
        remember(lv) { lv.formulas() }.forEach { f -> Column(Modifier.padding(top = 9.dp).fillMaxWidth().clip(R20).background(pal.sunk).padding(14.dp), Arrangement.spacedBy(3.dp)) { Txt(f.name, T.h3, pal.go); Text(maths(tr(f.rule)), color = pal.ink, style = T.h3.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)); if (f.now.isNotEmpty()) Text(maths(f.now), color = pal.dim, style = T.small.copy(fontFamily = FontFamily.Serif)); Txt(f.why, T.small, pal.dim) } } } } }

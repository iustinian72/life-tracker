package com.lifetracker.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

/** The themes with a scene of their own: printed dots, light under water, an olive grove, halved figs. */
val WITH_SCENE = setOf(Fx.INK, Fx.WAVES, Fx.GROVE, Fx.FIGS)
/** On while such a theme is in use: then the buttons with a fixed colour take one of its own. */
internal val OWNED = mutableStateOf(false)
private fun rnd(i: Int, k: Double) = (sin(i * k) * 43758.5453).let { it - floor(it) }.toFloat()

/** A leaf with its middle line, from its stem outwards. */
private fun DrawScope.leaf(o: Offset, deg: Float, n: Float, wide: Float, c: Color, vein: Color) = rotate(deg, o) { val p = Path().apply { moveTo(o.x, o.y); quadraticTo(o.x + n * .5f, o.y - n * wide, o.x + n, o.y); quadraticTo(o.x + n * .5f, o.y + n * wide, o.x, o.y); close() }; drawPath(p, c); drawLine(vein, Offset(o.x + n * .06f, o.y), Offset(o.x + n * .9f, o.y), n * .035f) }
/** An olive branch along a curve, leaves in pairs and olives between them. */
private fun DrawScope.branch(a: Offset, b: Offset, z: Offset, n: Int, size: Float, k: Float, dark: Boolean) { fun at(t: Float) = Offset((1 - t) * (1 - t) * a.x + 2 * (1 - t) * t * b.x + t * t * z.x, (1 - t) * (1 - t) * a.y + 2 * (1 - t) * t * b.y + t * t * z.y)
    val p = Path().apply { moveTo(a.x, a.y); quadraticTo(b.x, b.y, z.x, z.y) }; drawPath(p, Color(0xFF7A5B3C).copy(alpha = k), style = Stroke(size * .11f, cap = StrokeCap.Round))
    for (i in 1..n) { val t = i / (n + .2f); val o = at(t); val q = at((t + .02f).coerceAtMost(1f)); val d = atan2(q.y - o.y, q.x - o.x) * 57.3f; val s = size * (1.05f - .35f * t); val g = listOf(Color(0xFF6E8436), Color(0xFF8A9A5B), Color(0xFF55692B))[i % 3]; val pale = Color(0xFFF2EBD3).copy(alpha = k * .5f)
        leaf(o, d - 42 - 8 * rnd(i, 17.1), s, .20f, g.copy(alpha = k), pale); leaf(o, d + 40 + 8 * rnd(i, 23.7), s, .20f, lerp(g, Color.White, if (dark) .1f else .22f).copy(alpha = k), pale)
        if (i % 2 == 0) { val v = Offset(o.x + cos((d + 95) / 57.3f) * size * .34f, o.y + sin((d + 95) / 57.3f) * size * .34f); drawOval((if (i % 4 == 0) Color(0xFF4A3B45) else Color(0xFF7C8B32)).copy(alpha = k), Offset(v.x - size * .13f, v.y - size * .17f), Size(size * .26f, size * .34f)); drawCircle(Color.White.copy(alpha = k * .5f), size * .035f, Offset(v.x - size * .04f, v.y - size * .07f)) } }
    leaf(at(1f), atan2(z.y - b.y, z.x - b.x) * 57.3f, size * .75f, .20f, Color(0xFF6E8436).copy(alpha = k), Color(0xFFF2EBD3).copy(alpha = k * .5f)) }
/** A fig cut in half: skin, pale rim, pink flesh and its seeds around the middle. */
private fun DrawScope.fig(o: Offset, r: Float, k: Float) { drawCircle(Color(0xFF6A1B4D).copy(alpha = k), r, o); drawCircle(Color(0xFFFFE3EC).copy(alpha = k), r * .93f, o); drawCircle(Color(0xFFF77FAE).copy(alpha = k), r * .80f, o); drawCircle(Color(0xFFE23A7C).copy(alpha = k), r * .60f, o); drawCircle(Color(0xFFB3125A).copy(alpha = k * .8f), r * .26f, o)
    for (q in 0 until 64) { val a = q * 2.39996f; val d = r * (.30f + .42f * sqrt(q / 64f)); val e = Offset(o.x + cos(a) * d, o.y + sin(a) * d); rotate(a * 57.3f, e) { drawOval(Color(0xFFFFE9B8).copy(alpha = k), Offset(e.x - r * .035f, e.y - r * .014f), Size(r * .07f, r * .028f)) } } }

/** The still part of a scene. k: how strong it is, soft behind Home and full on the picture of a theme. */
fun DrawScope.scene(fx: Fx, p: Pal, c: List<Color>, u: Float, k: Float) { val w = size.width; val h = size.height
    when (fx) {
        Fx.INK -> { val d = 11 * u; var row = 0; while (row * d * .5f < h + d) { val y = row * d * .5f; var x = if (row % 2 == 0) 0f else d * .5f; while (x < w + d) { val t = (1.05f - hypot((x - w * .86f) / (w * .95f), (y - h * .02f) / (h * .85f))).coerceIn(0f, 1f); if (t > .04f) drawCircle(p.ink.copy(alpha = k), d * .36f * sqrt(t) * t.coerceAtLeast(.35f), Offset(x, y)); x += d }; row++ } }
        Fx.WAVES -> { val top = lerp(p.map, Color(0xFF3FC1EA), if (p.map.luminance() < .02f) .22f else .50f); drawRect(Brush.verticalGradient(listOf(top, lerp(top, p.map, .6f), p.map)))
            for (i in 0 until 6) { val x = w * (.02f + .19f * i + .05f * rnd(i, 71.7)); val a = (16 + 26 * rnd(i, 19.3)) * u; val s = (30 + 40 * rnd(i, 53.9)) * u; val q = Path().apply { moveTo(x, 0f); lineTo(x + a, 0f); lineTo(x + a * 1.9f - s, h * .92f); lineTo(x - s - a * .4f, h * .92f); close() }; drawPath(q, Brush.verticalGradient(listOf(Color.White.copy(alpha = .17f), Color.White.copy(alpha = 0f)), 0f, h * .9f)) }
            for (q in 0..2) { val y = (3 + 9 * q) * u; val m = Path().apply { moveTo(0f, 0f); var x = 0f; while (x <= w + 6 * u) { lineTo(x, y + 5 * u * sin(x / (30 + 9 * q) / u + q * 1.9f)); x += 4 * u }; lineTo(w, 0f); close() }; drawPath(m, Color.White.copy(alpha = .13f)) }
            // a whale, far off
            val x = w * .70f; val y = h * .62f; val z = min(w * .15f, 60 * u); val b = Path().apply { moveTo(x - z, y); cubicTo(x - z * .9f, y - z * .52f, x + z * .1f, y - z * .5f, x + z * .75f, y - z * .06f); quadraticTo(x + z * .98f, y - z * .34f, x + z * 1.3f, y - z * .36f); quadraticTo(x + z * 1.16f, y - z * .12f, x + z * 1.02f, y + z * .02f); quadraticTo(x + z * 1.2f, y + z * .1f, x + z * 1.28f, y + z * .26f); quadraticTo(x + z * .98f, y + z * .24f, x + z * .74f, y + z * .1f); cubicTo(x + z * .2f, y + z * .34f, x - z * .75f, y + z * .42f, x - z, y); close() }; drawPath(b, lerp(p.map, Color.Black, .35f).copy(alpha = .75f * k)) }
        Fx.GROVE -> { val far = lerp(p.map, c[1], if (p.dark) .16f else .20f); val near = lerp(p.map, c[5], if (p.dark) .22f else .26f)
            fun hill(y0: Float, a: Float, q: Float, col: Color) { val m = Path().apply { moveTo(0f, h); var x = 0f; while (x <= w + 4 * u) { lineTo(x, y0 - a * sin(x / w * 5.2f + q)); x += 4 * u }; lineTo(w, h); close() }; drawPath(m, col) }
            hill(h * .66f, h * .06f, .4f, far); for (i in 0 until 9) { val x = w * (i + .3f + .5f * rnd(i, 91.3)) / 9; val y = h * .66f - h * .06f * sin(x / w * 5.2f + .4f); val r = (6 + 5 * rnd(i, 37.7)) * u; val g = lerp(p.map, c[if (i % 2 == 0) 0 else 1], if (p.dark) .42f else .5f); drawLine(lerp(p.map, c[2], .5f), Offset(x, y + 2 * u), Offset(x, y - r), 1.8f * u); drawOval(g, Offset(x - r, y - r * 2.1f), Size(r * 2, r * 1.5f)); drawOval(lerp(g, Color.White, .14f), Offset(x - r * .8f, y - r * 2.2f), Size(r * 1.1f, r * .9f)) }
            hill(h * .84f, h * .05f, 2.3f, near); drawRect(Brush.verticalGradient(listOf(p.map.copy(alpha = 0f), p.map), h * .80f, h))
            val n = min(w * .1f, 34 * u); branch(Offset(w * 1.02f, h * .13f), Offset(w * .92f, h * .02f), Offset(w * .70f, h * .015f), 6, n, k, p.dark); branch(Offset(-w * .02f, h * .05f), Offset(w * .12f, h * .0f), Offset(w * .30f, h * .09f), 5, n * .85f, k * .9f, p.dark) }
        Fx.FIGS -> { drawRect(Brush.verticalGradient(listOf(lerp(p.map, Color(0xFFFF5FA2), if (p.dark) .24f else .42f), p.map))); val r = min(w * .30f, 118 * u); fig(Offset(w * .97f, h * .10f), r, k); fig(Offset(w * .03f, h * .60f), r * .62f, k * .85f); if (k > .9f) fig(Offset(w * .56f, h * .80f), r * .34f, k * .7f) // only on its picture: on Home the kilometres stand there
            leaf(Offset(w * .73f, -h * .01f), 128f, r * .36f, .36f, Color(0xFF4F7F4C).copy(alpha = k * .9f), Color.White.copy(alpha = k * .4f)); leaf(Offset(w * .22f, h * .46f), 8f, r * .42f, .36f, Color(0xFF4F7F4C).copy(alpha = k * .8f), Color.White.copy(alpha = k * .4f)); drawRect(Brush.verticalGradient(listOf(p.map.copy(alpha = 0f), p.map), h * .7f, h)) }
        else -> {} } }

/** Paints something once and keeps it as a picture, so the phone doesn't draw it again for every frame. */
fun Modifier.once(vararg key: Any?, paint: DrawScope.() -> Unit) = drawWithCache { key.size; val img = ImageBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)); CanvasDrawScope().draw(this, layoutDirection, Canvas(img), size) { paint() }; onDrawBehind { drawImage(img) } }

/** The scene behind the top of Home, with a little life in it: bubbles rise in the water, a few leaves fall in the grove. */
@Composable fun Modifier.scenery(fx: Fx): Modifier { val p = pal; val c = CATS.value; val still = once(fx, p) { scene(fx, p, c, 1.dp.toPx(), when (fx) { Fx.INK -> .15f; Fx.WAVES -> .8f; Fx.GROVE -> if (p.dark) .55f else .62f; else -> if (p.dark) .42f else .40f }) }; if (fx != Fx.WAVES && fx != Fx.GROVE) return still; val t = loop(26000, .35f, gap = 30)
    return still.drawBehind { val k = t.value; val u = 1.dp.toPx(); if (fx == Fx.WAVES) for (i in 0 until 16) { val v = (rnd(i, 311.7) + k * (1 + i % 2)) % 1f; val r = (1.6f + 3.4f * rnd(i, 74.7)) * u; drawCircle(Color.White.copy(alpha = .38f * min(1f, v * 3)), r, Offset(size.width * rnd(i, 127.1) + sin(v * 25f + i) * 6 * u, size.height * (1 - v)), style = Stroke(1.2f * u)) }
        else for (i in 0 until 6) { val v = (rnd(i, 311.7) + k) % 1f; leaf(Offset(size.width * rnd(i, 127.1) + sin(v * 9 + i) * 20 * u, size.height * v), v * 420 + i * 60, (11 + 5 * rnd(i, 74.7)) * u, .22f, Color(0xFF8A9A5B).copy(alpha = .6f * (1 - v)), Color.Transparent) } } }

package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The ship in three dimensions, drawn by hand into a plain picture: no library, the same on the phone and on the computer.
 * A rocket is round, so its body is one curve turned around itself. Every pixel is lit on its own, with the material of the hull:
 * paper with folds, copper that has seen weather, titanium with welding seams, a meteorite with its crystals. All of it is calculated.
 */

/** What the ship looks like. [hull]: which of the 24 materials. [parts]: how many parts it has earned, 0 to 10. [rings]: landings, one thin ring each. [decal]: a picture to print on the hull, such as a name, white on nothing. It runs up the second stage, on the side that faces you at a turn of -1.57. */
class ShipLook(val hull: Int, val parts: Int = 10, val rings: Int = 0, val decal: IntArray? = null, val dw: Int = 0, val dh: Int = 0)

/** Colour, how rough, how much of a metal, and how high a spot is, for a hull unrolled into a sheet. */
private class Skin(val rgb: FloatArray, val rough: FloatArray, val metal: FloatArray, val nu: FloatArray, val nv: FloatArray, val facets: Int)

private const val TW = 768; private const val TH = 512
private fun hash(x: Int, y: Int, s: Int): Float { var h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h xor (h ushr 13)) * 1274126177; return ((h xor (h ushr 16)) and 0xFFFFFF) / 16777215f }
private fun soft(t: Float) = t * t * (3 - 2 * t)
/** Smooth noise that closes around the hull: [px] is how many cells fit once around. */
private fun noise(u: Float, v: Float, px: Int, s: Int): Float { val x = u * px; val xi = floor(x).toInt(); val yi = floor(v).toInt(); val fx = soft(x - xi); val fy = soft(v - yi); val a = Math.floorMod(xi, px); val b = Math.floorMod(xi + 1, px)
    val p = hash(a, yi, s) + (hash(b, yi, s) - hash(a, yi, s)) * fx; val q = hash(a, yi + 1, s) + (hash(b, yi + 1, s) - hash(a, yi + 1, s)) * fx; return p + (q - p) * fy }
private fun cloud(u: Float, v: Float, px: Int, k: Float, s: Int, n: Int = 4): Float { var a = 0f; var w = .5f; var f = 1; for (i in 0 until n) { a += w * noise(u, v * k * f, px * f, s + i * 7); w *= .5f; f *= 2 }; return a / (1 - w * 2 * .5f * 2).let { if (it == 0f) 1f else 1f } }
private fun mixf(a: Float, b: Float, t: Float) = a + (b - a) * t.coerceIn(0f, 1f)
private fun lineAt(x: Float, at: Float, w: Float) = (1 - abs(x - at) / w).coerceIn(0f, 1f)

/** Where the seams of the hull run, from the engine up to the nose. */
private val SEAMS = floatArrayOf(.10f, .235f, .37f, .505f, .60f, .70f, .795f)
/** Paints the sheet for one material. */
private fun skin(id: Int): Skin { val n = TW * TH; val rgb = FloatArray(n * 3); val rough = FloatArray(n); val metal = FloatArray(n); val hi = FloatArray(n); var facets = 0
    fun put(i: Int, r: Float, g: Float, b: Float) { rgb[3 * i] = r; rgb[3 * i + 1] = g; rgb[3 * i + 2] = b }
    val gem = when (id) { 7 -> floatArrayOf(.80f, .36f, .03f); 8 -> floatArrayOf(.01f, .36f, .19f); 9 -> floatArrayOf(.16f, .47f, .36f); 10 -> floatArrayOf(.02f, .11f, .52f); 11 -> floatArrayOf(.27f, .09f, .47f); 12 -> floatArrayOf(.50f, .01f, .07f); 13 -> floatArrayOf(.74f, .70f, .78f); 14 -> floatArrayOf(.72f, .84f, .90f); else -> null }
    if (id == 0) facets = 12
    for (y in 0 until TH) { val v = y / (TH - 1f); for (x in 0 until TW) { val u = x / TW.toFloat(); val i = y * TW + x; var seam = 0f; for (s in SEAMS) seam = max(seam, lineAt(v, s, .0032f)); val panel = max(seam, (0 until 8).maxOf { k -> val off = (floor(v * 7.4f).toInt() and 1) * .0625f; lineAt(((u + off) * 8 - k + 8.5f) % 8 - .5f, 0f, .012f) } * .8f)
        val rivet = run { val a = (u * 96) % 1f - .5f; var r = 0f; for (s in SEAMS) { val b = (v - s - .0085f) * 210; val d = a * a + b * b; if (d < .10f) r = max(r, 1 - d / .10f) }; r }
        val fine = noise(u, v * 260, 340, 3); val big = cloud(u, v, 6, 7f, 11)
        when {
            id == 0 -> { val f = (u * 12) % 1f; val crease = min(f, 1 - f); val c = .80f + .05f * cloud(u, v, 60, 60f, 5) - .16f * (1 - min(1f, crease * 22)); val fold = max(lineAt(v, .235f, .005f), lineAt(v, .70f, .005f)); val pencil = max(max(lineAt(v, .443f + .002f * sin(u * 40), .0028f), lineAt(v, .458f + .002f * sin(u * 23), .0020f)), max(lineAt(v, .652f + .0015f * sin(u * 31), .0024f), lineAt(v, .795f, .0022f))) * (.35f + .65f * noise(u, 9f, 60, 8)); val g = c - .20f * fold - .50f * pencil; put(i, g, g * .972f, g * .90f); rough[i] = .96f; hi[i] = -.8f * (1 - min(1f, crease * 26)) - .7f * fold + .10f * fine }
            id == 1 -> { val m = cloud(u, v, 9, 12f, 21); val g = .55f + .5f * m; val ring = .5f + .5f * sin(v * 330 + 3 * noise(u, v * 6, 5, 4)); put(i, .60f * g + .07f, .30f * g + .03f, .20f * g + .02f); rough[i] = .92f; hi[i] = 1.6f * m + .25f * ring - .8f * seam }
            id == 2 || id == 3 -> { val p = ((cloud(u, v, 7, 9f, 31) + .55f * seam + .25f * (1 - v)) - .66f) * 5f; val t = p.coerceIn(0f, 1f) * if (id == 2) 1f else .55f; val a = if (id == 2) floatArrayOf(.86f, .43f, .25f) else floatArrayOf(.64f, .42f, .17f); val d = .86f + .22f * big; put(i, mixf(a[0] * d, .28f, t), mixf(a[1] * d, .50f, t), mixf(a[2] * d, .42f, t)); rough[i] = mixf(.30f + .15f * fine, .9f, t); metal[i] = 1 - t; hi[i] = -panel + .8f * rivet + .4f * t * fine }
            id == 4 -> { val m = cloud(u, v, 40, 46f, 41); put(i, .21f + .14f * m, .205f + .13f * m, .20f + .125f * m); val rust = ((cloud(u, v, 8, 10f, 45) + .5f * seam) - .74f).coerceIn(0f, .3f) * 3; put(i, mixf(rgb[3 * i], .33f, rust), mixf(rgb[3 * i + 1], .15f, rust), mixf(rgb[3 * i + 2], .07f, rust)); rough[i] = .58f + .2f * m; metal[i] = 1 - rust; hi[i] = 1.3f * m - 1.2f * panel + 1.2f * rivet }
            id == 5 -> { val b = noise(u, v * 900, 14, 51); put(i, .78f + .08f * b, .79f + .08f * b, .81f + .08f * b); rough[i] = .24f + .12f * b; metal[i] = 1f; hi[i] = .16f * b - panel + .6f * rivet }
            id == 6 -> { val a = cloud(u, v, 26, 30f, 61, 3); val c = abs(noise(u, v * 42, 34, 63) - .5f) * 2; put(i, .98f, .66f, .20f); rough[i] = .16f; metal[i] = 1f; hi[i] = 6.5f * a + 3.2f * c - 2f * seam }
            gem != null -> { val ring = v > .515f && v < .588f; val trim = max(lineAt(v, .511f, .0035f), lineAt(v, .592f, .0035f)); val tip = v > .955f
                if (ring || tip) { val fu = u * 30; val fv = (v - .515f) / .073f * 2; val cu = floor(fu); val cv = floor(fv); val h = hash(cu.toInt() % 30, cv.toInt(), 70 + id); val a = fu - cu - .5f; val b = fv - cv - .5f; val k = .72f + .5f * h; val fire = if (id == 13) noise(u, v * 60, 40, 9) else 0f; put(i, gem[0] * k + .35f * fire * hash(cu.toInt(), 1, 5), gem[1] * k + .25f * fire * hash(cu.toInt(), 2, 5), gem[2] * k + .3f * fire * hash(cu.toInt(), 3, 5)); rough[i] = .05f; metal[i] = .35f; hi[i] = 5f * ((h - .5f) * a + (hash(cu.toInt(), cv.toInt(), 5) - .5f) * b) * 2 - 2.4f * max(0f, max(abs(a), abs(b)) - .42f) * 12 }
                else { val g = .80f + .05f * big; put(i, g, g * .995f, g * .98f); rough[i] = .48f + .1f * fine; hi[i] = -panel + .5f * rivet; if (trim > 0) { put(i, .8f, .62f, .32f); metal[i] = 1f; rough[i] = .2f } } }
            id == 15 -> { val b = noise(u, v * 500, 20, 81); var d = 9f; for (s in SEAMS) d = min(d, abs(v - s)); val h = (1 - d / .021f).coerceIn(0f, 1f); val r = .46f + .05f * b; put(i, r, r * .985f, r * .96f); if (h > 0) { val c = if (h < .35f) floatArrayOf(.62f, .50f, .28f) else if (h < .62f) floatArrayOf(.45f, .25f, .42f) else if (h < .86f) floatArrayOf(.17f, .27f, .60f) else floatArrayOf(.50f, .56f, .60f); val w = min(1f, h * 2.2f) * .55f; put(i, mixf(r, c[0], w), mixf(r, c[1], w), mixf(r, c[2], w)) }; rough[i] = .30f + .1f * b; metal[i] = 1f; hi[i] = 1.2f * seam * (.6f + .4f * sin(u * 900)) + .1f * b }
            id == 16 -> { val w = cloud(u, v, 5, 6f, 91, 3); put(i, .016f, .015f, .020f); rough[i] = .04f; metal[i] = .30f; hi[i] = 7f * abs(sin(w * 17)) * .5f - .8f * seam }
            id == 17 -> { var c = 0f; for (k in 0 until 3) { val a = k * PI.toFloat() / 3 + .3f; val q = (u * 9.4f * cos(a) + v * 14 * sin(a)) * 3.1f; val w = q + .3f * noise(u, v * 18, 12, 100 + k); val f = w - floor(w); val on = hash(floor(w).toInt(), k, 101); val inside = noise(u, v * 9 + k * 3.3f, 7, 110 + k); if (inside > .42f && on > .25f) c = max(c, (1 - abs(f - .5f) * 2.4f).coerceIn(0f, 1f) * (.5f + .5f * on)) }; val g = .15f + .52f * c + .04f * fine; put(i, g, g * .965f, g * .90f); rough[i] = .62f - .30f * c; metal[i] = .75f; hi[i] = .35f * c - panel }
            id == 18 -> { put(i, .08f, .10f, .11f); rough[i] = .10f; metal[i] = .85f; hi[i] = -panel }
            id == 19 -> { put(i, .11f, .085f, .075f); rough[i] = .10f; metal[i] = .85f; hi[i] = -panel }
            id == 20 -> { val rows = 46; val q = v * rows; val k = floor(q).toInt(); var l = 0f; for (j in 0..2) { val c = u * 4 % 1f - .5f; val env = exp(-c * c * 26); val h = env * 2.3f * noise(u, (k - j) * 3.7f, 120, 121).let { it * it }; l = max(l, 1 - abs(q - (k - j) - h) * 9) }; val g = if (l > 0) mixf(.86f, .05f, l) else .86f; put(i, g, g, g * .985f); rough[i] = .42f; hi[i] = -1.2f * max(0f, l) - .8f * seam }
            id == 21 -> { val t = (v * 1.15f + .22f * cloud(u, v, 9, 9f, 131) - .10f); val c = when { t > .92f -> floatArrayOf(.95f, .92f, .84f); t > .70f -> { val k = (t - .70f) / .22f; floatArrayOf(mixf(.72f, .95f, k), mixf(.42f, .92f, k), mixf(.20f, .84f, k)) }; t > .45f -> { val k = (t - .45f) / .25f; floatArrayOf(mixf(.20f, .72f, k), mixf(.13f, .42f, k), mixf(.17f, .20f, k)) }; else -> floatArrayOf(.10f + .2f * max(0f, t), .09f, .11f) }; put(i, c[0], c[1], c[2]); rough[i] = mixf(.7f, .28f, v); metal[i] = .7f; hi[i] = 1.6f * cloud(u, v, 50, 50f, 135, 2) - panel }
            id == 22 -> { val a = u * 2 * PI.toFloat() * 2; val s = sin(a - v * 21); val dens = max(0f, s).let { it * it }; val cx = floor(u * 260).toInt(); val cy = floor(v * 190).toInt(); val dx = u * 260 - cx - .5f; val dy = v * 190 - cy - .5f; val dot = if (hash(cx, cy, 141) < .06f + .75f * dens && dx * dx + dy * dy < .10f + .10f * hash(cx, cy, 142)) 1f else 0f; val g = mixf(.045f, .86f, dot); put(i, g, g, g * 1.02f); rough[i] = mixf(.12f, .5f, dot); metal[i] = .7f; hi[i] = -.8f * dot - .6f * seam }
            else -> { put(i, .006f, .006f, .007f); rough[i] = .98f }
        } } }
    val nu = FloatArray(n); val nv = FloatArray(n); for (y in 0 until TH) for (x in 0 until TW) { val i = y * TW + x; nu[i] = (hi[y * TW + (x + 1) % TW] - hi[y * TW + (x + TW - 1) % TW]) * .16f; nv[i] = (hi[min(TH - 1, y + 1) * TW + x] - hi[max(0, y - 1) * TW + x]) * .16f }
    return Skin(rgb, rough, metal, nu, nv, facets) }

/** A heap of triangles: where the corners are, which way they face, where they lie on the sheet, and of what they are made. */
private class Mesh { var p = FloatArray(3000); var n = FloatArray(3000); var t = FloatArray(2000); var vs = 0; var ix = IntArray(9000); var mat = IntArray(3000); var fs = 0
    fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, w: Float): Int { if (vs * 3 + 3 > p.size) { p = p.copyOf(p.size * 2); n = n.copyOf(n.size * 2); t = t.copyOf(t.size * 2) }; p[vs * 3] = x; p[vs * 3 + 1] = y; p[vs * 3 + 2] = z; n[vs * 3] = nx; n[vs * 3 + 1] = ny; n[vs * 3 + 2] = nz; t[vs * 2] = u; t[vs * 2 + 1] = w; return vs++ }
    fun f(a: Int, b: Int, c: Int, m: Int) { if (fs * 3 + 3 > ix.size) { ix = ix.copyOf(ix.size * 2); mat = mat.copyOf(mat.size * 2) }; ix[fs * 3] = a; ix[fs * 3 + 1] = b; ix[fs * 3 + 2] = c; mat[fs++] = m }
    /** Turns a curve around an upright line at ([cx], [cz]). [c]: radius and height one after the other. */
    fun turn(c: FloatArray, m: Int, cx: Float = 0f, cz: Float = 0f, seg: Int = 72, v0: Float = 0f, v1: Float = 1f) { val k = c.size / 2; val base = vs; val lo = c[1]; val hi = c[c.size - 1]
        for (i in 0 until k) { val a = max(0, i - 1); val b = min(k - 1, i + 1); val dr = c[2 * b] - c[2 * a]; val dy = c[2 * b + 1] - c[2 * a + 1]; val l = max(1e-6f, sqrt(dr * dr + dy * dy)); val ny = -dr / l; val nr = dy / l; val w = v0 + (v1 - v0) * if (hi == lo) 0f else (c[2 * i + 1] - lo) / (hi - lo)
            for (s in 0..seg) { val an = 2 * PI.toFloat() * s / seg; val x = cos(an); val z = sin(an); v(cx + x * c[2 * i], c[2 * i + 1], cz + z * c[2 * i], x * nr, ny, z * nr, s.toFloat() / seg, w) } }
        for (i in 0 until k - 1) for (s in 0 until seg) { val a = base + i * (seg + 1) + s; val b = a + seg + 1; f(a, b, a + 1, m); f(a + 1, b, b + 1, m) } }
    /** A flat plate with some thickness, from corners in the plane that stands out of the hull at the angle [an]. [q]: distance and height, four corners. */
    fun plate(q: FloatArray, an: Float, thick: Float, m: Int, flat: Boolean = false) { val cx = cos(an); val sz = sin(an); val tx = -sz; val tz = cx
        fun at(i: Int, s: Float) = Triple(q[2 * i] * cx + tx * s, q[2 * i + 1], q[2 * i] * sz + tz * s)
        for (s in listOf(1f, -1f)) { val b = vs; for (i in 0 until 4) { val (x, y, z) = at(i, s * thick / 2); v(x, y, z, tx * s, 0f, tz * s, i % 3 / 2f, if (i < 2) 0f else 1f) }; f(b, b + 1, b + 2, m); f(b, b + 2, b + 3, m) }
        if (!flat) for (i in 0 until 4) { val j = (i + 1) % 4; val (x0, y0, z0) = at(i, thick / 2); val (x1, y1, z1) = at(j, thick / 2); val (x2, y2, z2) = at(j, -thick / 2); val (x3, y3, z3) = at(i, -thick / 2); val dr = q[2 * j] - q[2 * i]; val dy = q[2 * j + 1] - q[2 * i + 1]; val l = max(1e-6f, sqrt(dr * dr + dy * dy)); val nr = dy / l; val b = vs; v(x0, y0, z0, nr * cx, -dr / l, nr * sz, 0f, 0f); v(x1, y1, z1, nr * cx, -dr / l, nr * sz, 1f, 0f); v(x2, y2, z2, nr * cx, -dr / l, nr * sz, 1f, 1f); v(x3, y3, z3, nr * cx, -dr / l, nr * sz, 0f, 1f); f(b, b + 1, b + 2, m); f(b, b + 2, b + 3, m) } } }

/** Materials besides the hull. */ private const val HULL = 0; private const val STEEL = 1; private const val CARBON = 2; private const val SOLAR = 3; private const val BELL = 4; private const val SIDE = 5
private const val R1 = .064f; private const val R2 = .058f
private fun body(): FloatArray { val l = ArrayList<Float>(); fun a(r: Float, y: Float) { l += r; l += y }; a(R1 * .93f, .085f); a(R1, .092f); for (i in 1..14) a(R1, .092f + (.50f - .092f) * i / 14); a(R1, .5025f); a(R2, .5085f); for (i in 1..9) a(R2, .5085f + (.795f - .5085f) * i / 9); for (i in 1..26) { val t = i / 26f; a(R2 * sqrt(max(0f, 1 - t.pow(2.05f))).coerceAtLeast(if (i == 26) 0f else .0015f), .795f + .185f * t) }; return l.toFloatArray() }
private fun bell(y: Float, r: Float, h: Float): FloatArray { val l = ArrayList<Float>(); for (i in 0..10) { val t = i / 10f; l += r * (.40f + .60f * sqrt(1 - t)).let { if (t > .92f) it * .9f else it }; l += y + h * t }; return l.toFloatArray() }
/** The ship with [parts] of its ten parts. */
private fun ship(parts: Int): Mesh { val m = Mesh(); m.turn(body(), HULL, v0 = .0f, v1 = 1f); m.turn(floatArrayOf(0f, .0851f, R1 * .93f, .085f), CARBON, seg = 48)
    if (parts >= 9) { m.turn(bell(.032f, .017f, .054f), BELL, seg = 28); for (k in 0 until 6) { val a = k * PI.toFloat() / 3; m.turn(bell(.038f, .0145f, .048f), BELL, cos(a) * .039f, sin(a) * .039f, 24) } } else m.turn(bell(.018f, .036f, .068f), BELL, seg = 40)
    if (parts >= 2) m.turn(floatArrayOf(R1 * 1.004f, .470f, R1 * 1.012f, .473f, R1 * 1.012f, .4995f, R1 * 1.004f, .5025f), CARBON)
    if (parts >= 3) for (k in 0 until 4) { val a = PI.toFloat() / 4 + k * PI.toFloat() / 2; m.plate(floatArrayOf(R1 * .98f, .425f, R1 * 1.62f, .425f, R1 * 1.62f, .462f, R1 * .98f, .462f), a, .006f, STEEL) }
    if (parts >= 4) for (k in 0 until 2) { val a = k * PI.toFloat(); val d = R1 + .0375f; val x = cos(a) * d; val z = sin(a) * d; val r = .034f; val c = ArrayList<Float>(); c += r * .95f; c += .078f; c += r; c += .083f; for (i in 1..8) { c += r; c += .083f + .235f * i / 8 }; for (i in 1..14) { val t = i / 14f; c += (r * sqrt(max(0f, 1 - t * t))).coerceAtLeast(if (i == 14) 0f else .001f); c += .318f + .062f * t }; m.turn(c.toFloatArray(), SIDE, x, z, 40, .10f, .49f); m.turn(bell(.034f, .022f, .046f), BELL, x, z, 26); m.turn(floatArrayOf(0f, .0781f, r * .95f, .078f), CARBON, x, z, 26) }
    if (parts >= 5) for (s in listOf(0f, PI.toFloat())) { val a = PI.toFloat() / 2 + s; m.plate(floatArrayOf(R2, .648f, R2 + .022f, .648f, R2 + .022f, .652f, R2, .652f), a, .004f, STEEL); for (j in 0 until 3) { val x0 = R2 + .022f + j * .0605f; m.plate(floatArrayOf(x0, .612f, x0 + .058f, .612f, x0 + .058f, .688f, x0, .688f), a, .0035f, SOLAR) } }
    if (parts >= 7) m.plate(floatArrayOf(R1 * .98f, .12f, R1 * 1.07f, .12f, R1 * 1.07f, .465f, R1 * .98f, .465f), PI.toFloat() * .32f, .010f, STEEL)
    if (parts >= 8) for (k in 0 until 4) { val a = PI.toFloat() / 4 + k * PI.toFloat() / 2; m.plate(floatArrayOf(R1 * .97f, .088f, R1 * 1.42f, .072f, R1 * 1.18f, .150f, R1 * .97f, .225f), a, .012f, CARBON) }
    return m }

/** Draws the ship. Keeps its working space, so one of these belongs to one place on the screen. */
class ShipView { private var z = FloatArray(0); private var out = IntArray(0); private var sx = FloatArray(0); private var sy = FloatArray(0); private var sz = FloatArray(0); private var nn = FloatArray(0)
    companion object { private val skins = java.util.concurrent.ConcurrentHashMap<Int, Skin>(); private val meshes = java.util.concurrent.ConcurrentHashMap<Int, Mesh>(); private val envs = java.util.concurrent.ConcurrentHashMap<Int, FloatArray>(); private const val E = 128
        /** Light to the number on the screen, for 0 to 4. */ private val TONE = IntArray(4096) { i -> val y = i / 1024f * 1.12f; val a = (y * (2.51f * y + .03f)) / (y * (2.43f * y + .59f) + .14f); (a.coerceIn(0f, 1f).pow(1 / 2.2f) * 255 + .5f).toInt() }
        /** Paints a hull before it is needed. */ fun ready(hull: Int) { skins.getOrPut(hull.coerceIn(0, 23)) { skin(hull.coerceIn(0, 23)) } }
        fun isReady(hull: Int) = skins.containsKey(hull.coerceIn(0, 23)) }
    /** A picture of [w] by [h] in ARGB, clear where nothing is. Angles in radians. [turn]: around itself. [tip]: towards you. [lean]: to the side. [fire]: 0 to 1. [s]: seconds, for the flame. */
    fun draw(w: Int, h: Int, look: ShipLook, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f, fire: Float = 0f, s: Float = 0f, lift: Float = 0f): IntArray { val hull = look.hull.coerceIn(0, 23); val parts = look.parts.coerceIn(0, 10); ready(hull); val k = skins.getValue(hull); val m = meshes.getOrPut(parts) { ship(parts) }
        val n = w * h; if (z.size != n) { z = FloatArray(n); out = IntArray(n) }; java.util.Arrays.fill(z, -1e9f); java.util.Arrays.fill(out, 0); if (sx.size < m.vs) { sx = FloatArray(m.vs); sy = FloatArray(m.vs); sz = FloatArray(m.vs); nn = FloatArray(m.vs * 3) }
        val ca = cos(turn); val sa = sin(turn); val cb = cos(tip); val sb = sin(tip); val cc = cos(lean); val sc = sin(lean); val size = min(h * .90f, w * 2.35f) * zoom; val ox = w / 2f; val oy = h * (.5f - lift)
        for (i in 0 until m.vs) { val x = m.p[3 * i]; val y = m.p[3 * i + 1] - .5f; val q = m.p[3 * i + 2]; val x1 = x * ca + q * sa; val z1 = -x * sa + q * ca; val y2 = y * cb - z1 * sb; val z2 = y * sb + z1 * cb; val x3 = x1 * cc - y2 * sc; val y3 = x1 * sc + y2 * cc; val f = 3.6f / (3.6f - z2); sx[i] = ox + x3 * size * f; sy[i] = oy - y3 * size * f; sz[i] = z2
            val a = m.n[3 * i]; val b = m.n[3 * i + 1]; val c = m.n[3 * i + 2]; val a1 = a * ca + c * sa; val c1 = -a * sa + c * ca; val b2 = b * cb - c1 * sb; nn[3 * i + 2] = b * sb + c1 * cb; nn[3 * i] = a1 * cc - b2 * sc; nn[3 * i + 1] = a1 * sc + b2 * cc }
        side = ca; around = env(hull); val ax = -sc * cb; val ay = cc * cb; val az = sb // the axis of the ship as you see it
        for (t in 0 until m.fs) { val a = m.ix[3 * t]; val b = m.ix[3 * t + 1]; val c = m.ix[3 * t + 2]; val x0 = sx[a]; val y0 = sy[a]; val x1 = sx[b]; val y1 = sy[b]; val x2 = sx[c]; val y2 = sy[c]; val area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0); if (abs(area) < 1e-6f) continue
            val lx = max(0, floor(min(x0, min(x1, x2))).toInt()); val hx = min(w - 1, ceil(max(x0, max(x1, x2))).toInt()); val ly = max(0, floor(min(y0, min(y1, y2))).toInt()); val hy = min(h - 1, ceil(max(y0, max(y1, y2))).toInt()); if (lx > hx || ly > hy) continue; val inv = 1 / area; val mt = m.mat[t]
            for (py in ly..hy) { val fy = py + .5f; for (px in lx..hx) { val fx = px + .5f; val e0 = ((x1 - fx) * (y2 - fy) - (x2 - fx) * (y1 - fy)) * inv; if (e0 < 0) continue; val e1 = ((x2 - fx) * (y0 - fy) - (x0 - fx) * (y2 - fy)) * inv; if (e1 < 0) continue; val e2 = 1 - e0 - e1; if (e2 < 0) continue
                val i = py * w + px; val d = e0 * sz[a] + e1 * sz[b] + e2 * sz[c]; if (d <= z[i]) continue
                var nx = e0 * nn[3 * a] + e1 * nn[3 * b] + e2 * nn[3 * c]; var ny = e0 * nn[3 * a + 1] + e1 * nn[3 * b + 1] + e2 * nn[3 * c + 1]; var nz = e0 * nn[3 * a + 2] + e1 * nn[3 * b + 2] + e2 * nn[3 * c + 2]; if (nz < 0) { if (mt == HULL || mt == SIDE) continue; nx = -nx; ny = -ny; nz = -nz }
                z[i] = d; val u = e0 * m.t[2 * a] + e1 * m.t[2 * b] + e2 * m.t[2 * c]; val v = e0 * m.t[2 * a + 1] + e1 * m.t[2 * b + 1] + e2 * m.t[2 * c + 1]; out[i] = shade(mt, u, v, nx, ny, nz, ax, ay, az, k, look, hull) } } }
        if (fire > .01f) flame(w, h, m, size, ax, ay, ox, oy, fire, s, parts); return out }

    /** What space looks like in a mirror: black, one hard sun, and the Earth from below. */
    private fun sky(x: Float, y: Float, z: Float, blur: Float, hull: Int, o: FloatArray) { val sun = (x * -.74f + y * .36f + z * .57f).coerceAtLeast(0f); val p = sun.pow(2 + 26 * (1 - blur) * (1 - blur)); val band = exp(-((x + .50f) * (x + .50f)) * (5 + 26 * (1 - blur))) * .9f; val rim = exp(-((x - .82f) * (x - .82f)) * 40) * .55f; val home = ((-y + .10f - .25f * abs(x)) * 1.3f).coerceIn(0f, 1f)
        o[0] = .035f + 1.05f * p + .74f * band + .30f * rim + .10f * home; o[1] = .040f + 1.02f * p + .74f * band + .36f * rim + .22f * home; o[2] = .055f + .95f * p + .76f * band + .50f * rim + .44f * home
        if (hull == 18) { val q = sin(x * 7 + 2.4f * sin(y * 5)); val c = max(0f, q).let { it * it } * (.35f + .65f * (.5f + .5f * y)); o[0] += .10f * c; o[1] += 1.05f * c; o[2] += .52f * c } else if (hull == 19) { val c = noise(x * .12f + .5f, y * 2.4f + 3, 9, 7); val d = noise(x * .12f + .5f, y * 4.6f + 9, 17, 8); val e = max(0f, c - .42f) * 2.3f; o[0] += 1.15f * e; o[1] += .52f * e + .25f * d * e; o[2] += .30f * e + .42f * d * e } }
    /** The surroundings seen in a mirror, for eight kinds of rough, worked out once. */
    private fun env(hull: Int): FloatArray = envs.getOrPut(if (hull == 18 || hull == 19) hull else 0) { FloatArray(8 * 2 * E * E * 3).also { a -> val o = FloatArray(3); var i = 0; for (q in 0 until 8) for (d in 0..1) for (y in 0 until E) for (x in 0 until E) { val fx = x / (E - 1f) * 2 - 1; val fy = y / (E - 1f) * 2 - 1; val l = fx * fx + fy * fy; val fz = sqrt(max(0f, 1 - l)) * if (d == 0) 1 else -1; val k = if (l > 1) 1 / sqrt(l) else 1f; sky(fx * k, fy * k, fz, q / 7f, hull, o); a[i++] = o[0]; a[i++] = o[1]; a[i++] = o[2] } } }
    private var around = FloatArray(0)
    private fun shade(mt: Int, u: Float, v: Float, nx0: Float, ny0: Float, nz0: Float, ax: Float, ay: Float, az: Float, k: Skin, look: ShipLook, hull: Int): Int { var nx = nx0; var ny = ny0; var nz = nz0; val l = 1 / max(1e-6f, sqrt(nx * nx + ny * ny + nz * nz)); nx *= l; ny *= l; nz *= l
        var r: Float; var g: Float; var b: Float; var rough: Float; var metal: Float; var glow = 0f
        when (mt) {
            HULL, SIDE -> { val uu = (u % 1f + 1f) % 1f; val tx = min(TW - 1, (uu * TW).toInt()); val ty = min(TH - 1, (v.coerceIn(0f, 1f) * TH).toInt()); val i = ty * TW + tx; r = k.rgb[3 * i]; g = k.rgb[3 * i + 1]; b = k.rgb[3 * i + 2]; rough = k.rough[i]; metal = k.metal[i]
                // sideways on the hull: across the axis and the way it faces
                val sx = ay * nz - az * ny; val sy = az * nx - ax * nz; val sz = ax * ny - ay * nx
                if (k.facets > 0) { val f = (uu * k.facets) % 1f - .5f; val an = -f * 2 * PI.toFloat() / k.facets * .92f; val c = cos(an); val s = sin(an); nx = nx * c - sx * s; ny = ny * c - sy * s; nz = nz * c - sz * s }
                val a = k.nu[i]; val c = k.nv[i]; nx += sx * a - ax * c; ny += sy * a - ay * c; nz += sz * a - az * c; val q = 1 / sqrt(nx * nx + ny * ny + nz * nz); nx *= q; ny *= q; nz *= q
                if (look.rings > 0 && v > .80f && mt == HULL) { for (j in 0 until min(look.rings, 9)) if (abs(v - (.835f + j * .0135f)) < .0022f) { if (look.hull == 0 || look.hull == 1 || look.hull in 5..15 || look.hull == 20 || look.hull == 21) { r = .05f; g = .05f; b = .06f } else { r = .92f; g = .90f; b = .86f }; rough = .4f; metal = 0f } }
                if (hull == 23) { val e = abs(v - .55f); if (e < .0035f) glow = 1f else if (e < .02f) glow = (1 - e / .02f).let { it * it } * .22f }
                if (mt == HULL && v > .60f && v < .80f) look.decal?.let { d -> val tall = .172f; val wide = tall * look.dh / max(1, look.dw) * .90f / (2 * PI.toFloat() * R2); val x = (v - .612f) / tall; val y = ((uu + .5f) % 1f - .5f) / wide + .5f; if (x in 0f..1f && y in 0f..1f) { val c0 = d[min(look.dh - 1, (y * look.dh).toInt()) * look.dw + min(look.dw - 1, (x * look.dw).toInt())]; val al = (c0 ushr 24) / 255f; if (al > 0) { val ink = if (r + g + b > 1.15f) .04f else .93f; r = mixf(r, ink, al); g = mixf(g, ink, al); b = mixf(b, ink, al); metal *= 1 - al; rough = mixf(rough, .5f, al) } } } }
            STEEL -> { r = .42f; g = .43f; b = .45f; rough = .34f; metal = 1f; val f = (v * 9) % 1f; val e = (u * 9) % 1f; if (f < .16f || e < .16f) { r *= .45f; g *= .45f; b *= .45f } }
            CARBON -> { val q = ((u * 190).toInt() + (v * 60).toInt()) and 1; r = .030f + .022f * q; g = r; b = r * 1.08f; rough = .34f; metal = .2f }
            SOLAR -> { val f = (v * 8) % 1f; val e = (u * 4) % 1f; val wire = f < .09f || e < .07f; r = if (wire) .55f else .012f; g = if (wire) .56f else .030f; b = if (wire) .58f else .110f; rough = if (wire) .3f else .10f; metal = if (wire) 1f else .3f }
            else -> { val c = sin(v * 95); r = .33f - .10f * v; g = .29f - .06f * v; b = .28f; rough = .30f; metal = 1f; ny += .05f * c }
        }
        val kd = (nx * -.74f + ny * .36f + nz * .57f).coerceAtLeast(0f); val fill = (nx * .55f - ny * .62f + nz * .30f).coerceAtLeast(0f); val rim = (1 - nz).coerceIn(0f, 1f).let { it * it * it }; val df = 1 - metal
        var lr = r * df * (.022f + .80f * kd + .060f * fill); var lg = g * df * (.025f + .775f * kd + .105f * fill); var lb = b * df * (.033f + .73f * kd + .180f * fill)
        // the mirror: straight ahead comes back along twice the way it faces
        val rx = 2 * nz * nx; val ry = 2 * nz * ny; val rz = 2 * nz * nz - 1; val ei = (((rough * 7 + .5f).toInt().coerceIn(0, 7) * 2 + (if (rz < 0) 1 else 0)) * E * E + ((ry * .5f + .5f) * (E - 1) + .5f).toInt().coerceIn(0, E - 1) * E + ((rx * .5f + .5f) * (E - 1) + .5f).toInt().coerceIn(0, E - 1)) * 3; val m0 = around[ei]; val m1 = around[ei + 1]; val m2 = around[ei + 2]; val fr = .04f + .96f * rim * (1 - rough * .8f); val gloss = (1 - rough * .82f)
        lr += m0 * (metal * r * (1 + .3f * rim) + df * fr * gloss); lg += m1 * (metal * g * (1 + .3f * rim) + df * fr * gloss); lb += m2 * (metal * b * (1 + .3f * rim) + df * fr * gloss)
        lr += .020f * rim * gloss; lg += .034f * rim * gloss; lb += .060f * rim * gloss; lr += 1.6f * glow; lg += 1.55f * glow; lb += 1.45f * glow
        return -0x1000000 or (tone(lr) shl 16) or (tone(lg) shl 8) or tone(lb) }
    private fun tone(x: Float): Int = TONE[(x * 1024).toInt().coerceIn(0, 4095)]

    /** The flame: a narrow core with shock diamonds and a wide, thin veil. */
    private fun flame(w: Int, h: Int, m: Mesh, size: Float, ax: Float, ay: Float, ox: Float, oy: Float, fire: Float, s: Float, parts: Int) { val dl = max(1e-4f, sqrt(ax * ax + ay * ay)); val dx = -ax / dl; val dy = ay / dl; val len = (.10f + .30f * fire) * size * (1 + .04f * sin(s * 43) + .03f * sin(s * 71)); val exits = if (parts >= 4) floatArrayOf(0f, 1f, -1f) else floatArrayOf(0f)
        for (e in exits.indices) { val y0 = if (exits[e] == 0f) .020f else .034f; val bx = ox - ax * (.5f - y0) * size + 0f; val by = oy + ay * (.5f - y0) * size; val rad = (if (exits[e] == 0f) .034f else .020f) * size; val sideX = if (exits[e] == 0f) 0f else boosters(m, e, size)
            val x0 = bx + sideX * (-dy).let { -it }; val yy = by + sideX * dx; val reach = (len * if (exits[e] == 0f) 1f else .72f); val lo = max(0, (min(yy, yy + dy * reach) - rad * 3).toInt()); val hiY = min(h - 1, (max(yy, yy + dy * reach) + rad * 3).toInt()); val lx = max(0, (min(x0, x0 + dx * reach) - rad * 3).toInt()); val hx = min(w - 1, (max(x0, x0 + dx * reach) + rad * 3).toInt())
            for (py in lo..hiY) for (px in lx..hx) { val qx = px + .5f - x0; val qy = py + .5f - yy; val along = qx * dx + qy * dy; if (along < -rad * .3f || along > reach) continue; val i = py * w + px; if (z[i] > -.02f && along < rad * .4f) continue; val across = abs(-qx * dy + qy * dx); val t = (along / reach).coerceIn(0f, 1f); val cw = rad * (.62f - .50f * t); val vw = rad * (.95f + .75f * t); val core = exp(-(across / max(.6f, cw)).let { it * it } * 1.6f) * (1 - t).pow(1.25f) * (1 + .38f * sin(along / rad * 3.0f - s * 9)); val veil = exp(-(across / max(.6f, vw)).let { it * it } * 1.8f) * (1 - t).let { it * it } * .42f
                val c = core * fire * 1.25f; val v = veil * fire; val al = min(1f, c + v); if (al < .008f) continue; val r = min(1f, 1.0f * c + .98f * v); val g = min(1f, .90f * c + .50f * v); val b = min(1f, .74f * c + .22f * v); val o = out[i]; val ia = 1 - al * .55f
                val oa = o ushr 24; val nr = min(255f, (o shr 16 and 255) * ia + 255 * r).toInt(); val ng = min(255f, (o shr 8 and 255) * ia + 255 * g).toInt(); val nb = min(255f, (o and 255) * ia + 255 * b).toInt(); val na = max(oa, (al * 255).toInt()); out[i] = (na shl 24) or (nr shl 16) or (ng shl 8) or nb } } }
    /** Where a booster stands to the side of the middle, as it is turned right now. */ private fun boosters(m: Mesh, e: Int, size: Float): Float = side * (if (e == 1) 1 else -1) * (R1 + .0375f) * size
    private var side = 0f
    /** Halves a picture in both directions, for smooth edges. The colours are multiplied by how solid they are. */
    fun half(a: IntArray, w: Int, h: Int, o: IntArray = IntArray(w / 2 * (h / 2))): IntArray { val w2 = w / 2; for (y in 0 until h / 2) for (x in 0 until w2) { var al = 0; var r = 0; var g = 0; var b = 0; for (k in 0..3) { val c = a[(2 * y + (k shr 1)) * w + 2 * x + (k and 1)]; val q = c ushr 24; al += q; r += (c shr 16 and 255) * q; g += (c shr 8 and 255) * q; b += (c and 255) * q }; o[y * w2 + x] = if (al == 0) 0 else ((al / 4) shl 24) or ((r / al) shl 16) or ((g / al) shl 8) or (b / al) }; return o }
}

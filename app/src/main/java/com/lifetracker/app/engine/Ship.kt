package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The ships: 24 rockets, each with a shape of its own. They are real bodies in three dimensions, but drawn in big square pixels with five
 * shades per colour, like Tsar. No library, the same on the phone and on the computer. Few pixels also means: quick enough to turn with a finger.
 */

/** What the ship looks like. [hull]: which of the 24. [parts]: how many parts it has earned, 0 to 10. [rings]: landings, one dark ring each near the nose. */
class ShipLook(val hull: Int, val parts: Int = 10, val rings: Int = 0)

private const val P1 = PI.toFloat(); private const val TAU = 2 * P1
/** This side looks at you when the ship stands as it usually does, at a turn of -1.05. */ private const val FR = .52f
private fun hash(x: Int, y: Int, s: Int): Float { var h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h xor (h ushr 13)) * 1274126177; return ((h xor (h ushr 16)) and 0xFFFFFF) / 16777215f }
private fun soft(t: Float) = t * t * (3 - 2 * t)
private fun mixf(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun fl(x: Float) = floor(x).toInt()
/** The part behind the comma, never negative. */ private fun fr(x: Float) = x - floor(x)
/** Smooth noise that closes around the hull: [px] is how many cells fit once around. */
private fun noise(u: Float, v: Float, px: Int, s: Int): Float { val x = u * px; val xi = fl(x); val yi = fl(v); val fx = soft(x - xi); val fy = soft(v - yi); val a = Math.floorMod(xi, px); val b = Math.floorMod(xi + 1, px)
    val p = mixf(hash(a, yi, s), hash(b, yi, s), fx); val q = mixf(hash(a, yi + 1, s), hash(b, yi + 1, s), fx); return mixf(p, q, fy) }

// ---------- materials ----------
private const val HULL = 0; private const val SECOND = 1; private const val TRIM = 2; private const val GLASS = 3; private const val ENGINE = 4; private const val GLOW = 5; private const val SOLAR = 6; private const val DARK = 7
/** Five shades from dark to light. */ private fun ramp(s: String) = s.split(' ').map { it.toInt(16) or (0xFF shl 24) }.toIntArray()
/** The colours of one hull. [shine]: 0 dull, 1 metal, 2 cut stone, 3 pearl, 4 sky. */
private class Paint(hull: String, second: String, trim: String, val shine: Int, glow: String = "4ce8a0 7cf4bc b0ffd8 e0fff0 ffffff") { val of = arrayOf(ramp(hull), ramp(second), ramp(trim), PANE, STEEL, ramp(glow), CELLS, NIGHT)
    companion object { private val PANE = ramp("12305a 1f5f9a 3aa0e0 8ad8ff f0fcff"); private val STEEL = ramp("17182a 2c2e48 4a4e70 7a80a4 b8bed8"); private val CELLS = ramp("0e1c4a 17307a 2450b0 4a86e8 a8d0ff"); private val NIGHT = ramp("0c0d1a 181a30 282c4a 40466c 6a7298") } }
private const val GOLD = "6a3a10 a8641a e09a2a ffc84a fff0b0"
private val PAINTS: Array<Paint> by lazy { arrayOf(
    Paint("8a86a0 b8b2bc dcd6d2 f4efe4 ffffff", "7a2a3a b8404a e85d55 ff8a70 ffc0a0", "3a5a9a 4a78c8 6a9ae8 9ac0ff d8e8ff", 0),
    Paint("5a2420 8a3c2a bc5a38 e08050 ffb080", "a88a6a cfae86 ecd2a8 fbeac8 fffaea", "3a1c20 5a2c28 7a4034 a05a44 c88060", 0),
    Paint("5a2418 93401e cf6a30 f69a5a ffdcb0", "1c5a54 2a8a7a 46b89a 86e0c0 d0fbe8", GOLD, 1),
    Paint("43290e 73491a a87430 d6a452 ffe2a0", "234a40 34705c 4e9678 80c09a c0ecc8", "2a1a10 4a3018 6e4a24 966a38 c89a5c", 1),
    Paint("1e2230 363c50 565e78 7e88a4 b8c2d8", "6a2a12 a04420 d06a30 f0944a ffc88a", "14161f 262a38 3c4254 5a6278 8a94ac", 1),
    Paint("3a4668 6a7aa4 a0b0d4 d4e0f6 ffffff", "8a1c34 c4304a f04e5c ff8a84 ffd0c4", "2a3352 46527c 6e7cac a0aeda dce6ff", 1),
    Paint("7a4408 bc7410 f0a820 ffd652 fffbd0", "6a1440 a02058 d83a74 ff6e98 ffc0d0", "a86a10 d8981c ffc83a ffe88a ffffe0", 1),
    Paint("6a2406 aa460a e87814 ffaa38 ffe49a", "3a1a10 5a2a14 7a3e1c a05a2a cc8444", GOLD, 2),
    Paint("06402c 0a6a44 14a062 48d88a c0ffd4", "04281e 074a34 0c7048 1c9a62 5ad294", GOLD, 2),
    Paint("2c6a54 469678 6cc09a a0e2be e4fcec", "6a2030 a03044 d44c58 f47e7c ffc4b8", GOLD, 0),
    Paint("0c1c6a 1638a8 2a62e4 64a0ff d0ecff", "081044 0e2278 1a40b4 3a72ea 90c0ff", "6a7090 98a0c0 c4cce4 e8eefa ffffff", 2),
    Paint("36106a 5c20a8 8c42e0 bc80ff f0d8ff", "240a4c 42167c 682cb0 9654e4 d0a8ff", "4a4664 726e92 a09cc0 ccc8e4 f4f0ff", 2),
    Paint("5a0420 96082e d8183c ff5a60 ffc8bc", "3c0218 6a0624 a00e32 d83048 ff8a84", GOLD, 2),
    Paint("8a84b8 b4b0dc dcdaf4 f4f4ff ffffff", "c84a90 f07aa8 ffb088 ffe48a a8f4c8", "6a5a9a 9484c4 bcaee4 e0d8fa ffffff", 3),
    Paint("5a86b8 8ab8e0 bce0f8 e6f8ff ffffff", "3a68a0 6a9ed0 a0d0f4 d4f0ff ffffff", "7a84a4 a4b0cc ccd6ea ecf2fc ffffff", 2),
    Paint("5a6076 868ea6 b4bccc dce2ea ffffff", "16182a 24283e 383e58 565e7c 8490b0", "1c4a9a 2a6ad0 4a92f4 8ac0ff d0e8ff", 0),
    Paint("1a1238 33225e 563a94 8a62cc d0b0ff", "2a0a3c 4c1468 7a249a b044d0 e898ff", "3a1460 5c2290 8a3cc8 bc6cf4 ecc0ff", 1),
    Paint("241c22 40343a 625258 8c7a7c beaca8", "6a2a08 b04a0c f07818 ffb040 ffe8a0", "30343e 50566a 767e96 a4acc4 d8def0", 0),
    Paint("062a40 0a5a64 12a07e 4ce8a0 d8ffd8", "2a1a6a 5230a8 8a50e0 c484ff f4d0ff", "0a3a4a 127074 24b0a0 6cf0cc e0fff0", 4),
    Paint("2c0c50 5c1a80 a032a4 ec62b8 ffc4dc", "142060 22409c 3a72d8 74b4ff d4ecff", "3a2a6a 6048a0 8e70d4 c0a4fa f0e4ff", 4),
    Paint("3a4066 626a9a 949ecc c8d2f4 ffffff", "0a5a7a 0e92b4 22ccec 7cf0ff e4ffff", "242a4c 40487a 646eaa 94a0da d0daff", 1, "22ccec 7cf0ff b8f8ff e4ffff ffffff"),
    Paint("5a1008 a82a0c f0601a ffae3a fff6b8", "7a1a08 cc4410 ff8a28 ffcc58 ffffd8", "3a0c14 68181c 9c2c24 d45034 ff9464", 4, "ffb030 ffd060 ffe48a fff6c8 ffffff"),
    Paint("0a0c2c 161a52 2a2e84 5054c0 a4a4f8", "40205e 7a3a98 b860cc f094ec ffdcfa", "30386c 5460a4 8090d8 b8c4fa f0f4ff", 4, "f094ec ffb4f4 ffdcfa ffffff ffffff"),
    Paint("02020a 06060f 0c0c1a 161628 30304c", "a83408 f07010 ffb030 ffe48a ffffff", "1a1a30 2e2e4e 4a4a74 7474a4 b4b4dc", 0, "ffb030 ffd060 ffe48a fff6c8 ffffff")) }

// ---------- bodies ----------
/** A curve: radius and height, one after the other. */ private fun c(vararg f: Double) = FloatArray(f.size) { f[it].toFloat() }
/** The same curve without corners. */
private fun round(p: FloatArray, n: Int = 5): FloatArray { val k = p.size / 2; val o = ArrayList<Float>(); for (i in 0 until k - 1) for (j in 0 until n) { val t = j / n.toFloat(); fun at(q: Int): Float { val a = p[2 * max(0, i - 1) + q]; val b = p[2 * i + q]; val c = p[2 * i + 2 + q]; val d = p[2 * min(k - 1, i + 2) + q]; return .5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t) }; o += max(0f, at(0)); o += at(1) }; o += p[2 * k - 2]; o += p[2 * k - 1]; return o.toFloatArray() }

/** A heap of triangles. For every corner: place, which way it faces, and where it lies on the unrolled hull. */
private class Mesh { var v = FloatArray(8 * 1500); var vs = 0; var ix = IntArray(3 * 2600); var mat = ByteArray(2600); var fs = 0; var prof = FloatArray(0)
    fun add(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, w: Float): Int { val i = vs * 8; if (i + 8 > v.size) v = v.copyOf(v.size * 2); v[i] = x; v[i + 1] = y; v[i + 2] = z; v[i + 3] = nx; v[i + 4] = ny; v[i + 5] = nz; v[i + 6] = u; v[i + 7] = w; return vs++ }
    fun face(a: Int, b: Int, c: Int, m: Int) { if (fs * 3 + 3 > ix.size) { ix = ix.copyOf(ix.size * 2); mat = mat.copyOf(mat.size * 2) }; ix[fs * 3] = a; ix[fs * 3 + 1] = b; ix[fs * 3 + 2] = c; mat[fs++] = m.toByte() }
    /** Tilts a point around ([py]) by [t] towards the direction [ta]. */ private fun lean(p: FloatArray, t: Float, ta: Float, py: Float) { if (t == 0f) return; val d = p[0] * cos(ta) + p[2] * sin(ta); val e = -p[0] * sin(ta) + p[2] * cos(ta); val h = p[1] - py; val d2 = d * cos(t) + h * sin(t); p[1] = py - d * sin(t) + h * cos(t); p[0] = d2 * cos(ta) - e * sin(ta); p[2] = d2 * sin(ta) + e * cos(ta) }
    /** Turns the curve [q] around an upright line at ([cx], [cz]). [flat]: every side has its own light, as on a cut stone. [star]: how far every second corner is pulled in. [lump]: how much of a rock it is. */
    fun turn(q: FloatArray, m: Int, cx: Float = 0f, cz: Float = 0f, seg: Int = 28, rot: Float = 0f, flat: Boolean = false, star: Float = 1f, lump: Float = 0f, sq: Float = 1f, tilt: Float = 0f, ta: Float = 0f, py: Float = q[1]) { val k = q.size / 2; val lo = q[1]; val hi = q[q.size - 1]; fun w(i: Int) = if (hi == lo) 0f else (q[2 * i + 1] - lo) / (hi - lo)
        fun at(i: Int, s: Int): FloatArray { val an = rot + TAU * s / seg; val r = q[2 * i] * (if (s % 2 == 1) star else 1f) * if (lump == 0f) 1f else 1 + lump * (noise(s % seg / seg.toFloat(), q[2 * i + 1] * 7, 6, 77) - .5f); val p = floatArrayOf(r * cos(an), q[2 * i + 1], r * sin(an) * sq); lean(p, tilt, ta, py); p[0] += cx; p[2] += cz; return p }
        if (flat) { for (i in 0 until k - 1) for (s in 0 until seg) { val a = at(i, s); val b = at(i, s + 1); val c = at(i + 1, s + 1); val d = at(i + 1, s); val e = if (q[2 * i] > 1e-4f) b else c; val ux = d[0] - a[0]; val uy = d[1] - a[1]; val uz = d[2] - a[2]; val vx = e[0] - a[0]; val vy = e[1] - a[1]; val vz = e[2] - a[2]; var x = uy * vz - uz * vy; var y = uz * vx - ux * vz; var z = ux * vy - uy * vx; val l = 1 / max(1e-9f, sqrt(x * x + y * y + z * z)); x *= l; y *= l; z *= l
                val f = vs; add(a[0], a[1], a[2], x, y, z, s / seg.toFloat(), w(i)); add(b[0], b[1], b[2], x, y, z, (s + 1) / seg.toFloat(), w(i)); add(c[0], c[1], c[2], x, y, z, (s + 1) / seg.toFloat(), w(i + 1)); add(d[0], d[1], d[2], x, y, z, s / seg.toFloat(), w(i + 1)); face(f, f + 1, f + 2, m); face(f, f + 2, f + 3, m) }; return }
        val f = vs; for (i in 0 until k) { val a = max(0, i - 1); val b = min(k - 1, i + 1); val dr = q[2 * b] - q[2 * a]; val dy = q[2 * b + 1] - q[2 * a + 1]; val l = max(1e-6f, sqrt(dr * dr + dy * dy)); for (s in 0..seg) { val an = rot + TAU * s / seg; val n = floatArrayOf(dy / l * cos(an), -dr / l, dy / l * sin(an) / sq); lean(n, tilt, ta, 0f); val p = at(i, s); add(p[0], p[1], p[2], n[0], n[1], n[2], s / seg.toFloat(), w(i)) } }
        for (i in 0 until k - 1) for (s in 0 until seg) { val a = f + i * (seg + 1) + s; val b = a + seg + 1; face(a, b, a + 1, m); face(a + 1, b, b + 1, m) } }
    /** A plate that stands out from the hull at the angle [an]. [q]: distance and height, corner by corner. */
    fun fin(q: FloatArray, an: Float, thick: Float, m: Int) { val n = q.size / 2; val cx = cos(an); val sz = sin(an); val tx = -sz; val tz = cx; fun put(i: Int, s: Float, a: Float, b: Float, c: Float, u: Float) = add(q[2 * i] * cx + tx * s, q[2 * i + 1], q[2 * i] * sz + tz * s, a, b, c, u, q[2 * i + 1])
        for (s in 1 downTo -1 step 2) { val f = vs; for (i in 0 until n) put(i, s * thick / 2, tx * s, 0f, tz * s, i / n.toFloat()); for (i in 1 until n - 1) face(f, f + i, f + i + 1, m) }
        for (i in 0 until n) { val j = (i + 1) % n; val dr = q[2 * j] - q[2 * i]; val dy = q[2 * j + 1] - q[2 * i + 1]; val l = max(1e-6f, sqrt(dr * dr + dy * dy)); val r = dy / l; val f = vs; put(i, thick / 2, r * cx, -dr / l, r * sz, 0f); put(j, thick / 2, r * cx, -dr / l, r * sz, 0f); put(j, -thick / 2, r * cx, -dr / l, r * sz, 0f); put(i, -thick / 2, r * cx, -dr / l, r * sz, 0f); face(f, f + 1, f + 2, m); face(f, f + 2, f + 3, m) } }
    /** A ring around the ship. [fl]: how flat it is pressed. */
    fun ring(y: Float, big: Float, r: Float, m: Int, seg: Int = 32, k: Int = 8, fl: Float = 1f, tilt: Float = 0f, ta: Float = 0f) { val f = vs; for (i in 0..seg) for (j in 0..k) { val a = TAU * i / seg; val c = TAU * j / k; val q = big + r * cos(c); val p = floatArrayOf(q * cos(a), r * fl * sin(c), q * sin(a)); val n = floatArrayOf(cos(c) * cos(a), sin(c) / fl, cos(c) * sin(a)); lean(p, tilt, ta, 0f); lean(n, tilt, ta, 0f); add(p[0], y + p[1], p[2], n[0], n[1], n[2], i / seg.toFloat(), j / k.toFloat()) }; for (i in 0 until seg) for (j in 0 until k) { val a = f + i * (k + 1) + j; val b = a + k + 1; face(a, b, a + 1, m); face(a + 1, b, b + 1, m) } }
    fun ball(x: Float, y: Float, z: Float, r: Float, m: Int) = turn(FloatArray(18) { val a = -P1 / 2 + P1 * (it / 2) / 8; if (it % 2 == 0) max(0f, r * cos(a)) else y + r * sin(a) }, m, x, z, 14)
    /** How thick the hull is at the height [y]. */ fun at(y: Float): Float { var i = 0; while (i + 3 < prof.size) { val a = prof[i + 1]; val b = prof[i + 3]; if (y in a..b) return if (b == a) prof[i] else mixf(prof[i], prof[i + 2], (y - a) / (b - a)); i += 2 }; return 0f }
    /** A round window that lies on the hull. */
    fun port(y: Float, an: Float, r: Float) { val d = at(y); val sl = (at(y + .03f) - at(y - .03f)) / .06f; val l = sqrt(1 + sl * sl); val nr = 1 / l; val ny = -sl / l; val ox = cos(an); val oz = sin(an); val seg = 14
        for (glass in listOf(false, true)) { val q0 = if (glass) r * 1.05f else r * 1.42f; val q1 = if (glass) 0f else r * 1.05f; val h0 = if (glass) .014f else .002f; val h1 = if (glass) .014f else .018f; val f = vs; for (i in 0..seg) { val a = TAU * i / seg; val nx = if (glass) ox * nr else ox * nr + oz * cos(a) * .5f; val nn = if (glass) ny else ny + sin(a) * .5f; val nz = if (glass) oz * nr else oz * nr - ox * cos(a) * .5f; for ((q, h, w) in listOf(Triple(q0, h0, 0f), Triple(q1, h1, 1f))) { val s = q * cos(a); val t = q * sin(a); val out = d + h * nr + t * sl / l; add(ox * out + oz * s, y + t * nr + h * ny, oz * out - ox * s, nx, nn, nz, i / seg.toFloat(), w) } }
            for (i in 0 until seg) { val a = f + 2 * i; val m = if (glass) GLASS else TRIM; face(a, a + 2, a + 1, m); face(a + 1, a + 2, a + 3, m) } } }
}

/** Builds ship number [h] with [parts] of its ten parts: 1 the ship, 2 a ring, 3 windows, 4 two boosters, 5 solar wings, 6 an antenna and a second window, 7 lights, 8 bigger fins, 9 five engines, 10 a light. */
private fun ship(h: Int, parts: Int): Mesh { val m = Mesh(); val big = if (parts >= 8) 1.1f else 1f; val side = FR + P1 / 2; val sides = floatArrayOf(side, side + P1); val fronts = floatArrayOf(FR, FR + P1)
    fun engine(y: Float, r: Float, hh: Float, x: Float = 0f, z: Float = 0f) = m.turn(floatArrayOf(r, y, r * .72f, y + hh * .6f, r * .55f, y + hh), ENGINE, x, z, 16)
    fun body(p: FloatArray, seg: Int = 28, flat: Boolean = false, rot: Float = 0f, star: Float = 1f, lump: Float = 0f, sq: Float = 1f) { m.prof = p; m.turn(p, HULL, seg = seg, rot = rot, flat = flat, star = star, lump = lump, sq = sq) }
    fun wide(q: FloatArray) = FloatArray(q.size) { if (it % 2 == 0 && q[it] > .13f) q[it] * big else q[it] }
    fun fins(n: Int, q: FloatArray, thick: Float = .018f, mt: Int = SECOND, rot: Float = if (n == 3) FR + P1 else FR + P1 / 4) { for (k in 0 until n) m.fin(wide(q), rot + k * TAU / n, thick, mt) }
    fun plate(q: FloatArray, an: Float, thick: Float, mt: Int) = m.fin(wide(q), an, thick, mt)
    var nose = 1f; var ey = .13f; var er = .075f; var wy = .6f; var ww = .045f
    when (h) {
        0 -> { body(c(.12, .13, .135, .2, .125, .62, .0, 1.0), 4, true, FR + .35f); for (k in 0 until 4) plate(c(.05, .52, .05, .14, .30, .06, .27, .13), FR + P1 / 4 + k * P1 / 2, .008f, if (k % 2 == 1) SECOND else HULL); er = .05f; wy = .5f; ww = .036f }
        1 -> { body(round(c(.10, .13, .17, .22, .215, .38, .19, .55, .115, .70, .085, .78, .095, .83, .055, .90, .0, .94))); for (k in 0 until 3) { val a = FR + P1 + k * TAU / 3; m.ball(cos(a) * .17f, .13f, sin(a) * .17f, .062f * big, TRIM) }; m.ring(.79f, .09f, .018f, SECOND); wy = .42f; ww = .052f; nose = .94f }
        2 -> { body(round(c(.075, .13, .14, .28, .168, .43, .145, .62, .085, .80, .0, .98))); fins(3, c(.10, .42, .12, .20, .20, .06, .30, .0, .285, .12, .21, .30), .024f); m.ring(.13f, .08f, .016f, TRIM); wy = .56f }
        3 -> { body(round(c(.19, .12, .20, .17, .165, .28, .14, .45, .13, .60, .09, .74, .045, .83, .03, .87))); m.ball(0f, .90f, 0f, .045f, TRIM); m.ring(.17f, .198f, .017f, TRIM); m.ring(.45f, .142f, .013f, TRIM); fins(4, c(.12, .36, .15, .14, .27, .10, .26, .20), .03f); wy = .60f; ww = .04f; nose = .94f }
        4 -> { body(c(.15, .12, .17, .14, .17, .66, .16, .68, .10, .82, .0, .93)); for (y in floatArrayOf(.20f, .34f, .48f, .62f)) m.ring(y, .171f, .014f, TRIM, k = 6); fins(4, c(.16, .40, .16, .10, .27, .06, .27, .30), .05f); er = .095f; wy = .55f; ww = .042f; nose = .93f }
        5 -> { body(round(c(.045, .12, .095, .25, .125, .42, .105, .60, .05, .78, .018, .90, .008, 1.0))); for (k in 0 until 3) { val a = FR + P1 + k * TAU / 3; val d = .27f * big; m.fin(floatArrayOf(.07f, .40f, .08f, .22f, d, .07f, d, .20f), a, .014f, SECOND); m.turn(round(c(.012, .01, .030, .08, .024, .18, .004, .27), 3), HULL, cos(a) * d, sin(a) * d, 12) }; er = .045f; wy = .50f; ww = .036f }
        6 -> { body(round(c(.09, .13, .15, .24, .17, .38, .155, .52, .165, .56, .10, .76, .0, .95))); for (k in 0 until 8) m.fin(c(.15, .54, .165, .52, .215, .63, .16, .585), k * TAU / 8, .03f, TRIM); m.ring(.54f, .168f, .018f, TRIM); fins(3, c(.11, .38, .13, .18, .24, .02, .29, .06, .23, .26), .028f); wy = .41f; ww = .04f; nose = .95f }
        7 -> { body(round(c(.07, .14, .17, .25, .20, .38, .165, .54, .08, .76, .02, .92, .0, .97))); m.ring(.24f, .168f, .014f, TRIM); m.ring(.52f, .172f, .012f, TRIM); fins(3, c(.12, .30, .13, .16, .26, .04, .25, .16), .02f, TRIM); wy = .38f; ww = .055f; nose = .97f }
        8 -> { body(c(.11, .13, .17, .21, .17, .60, .12, .70, .12, .71, .055, .83, .0, .87), 8, true, P1 / 8); for (k in 0 until 4) m.fin(c(.155, .62, .155, .20, .195, .18, .195, .62), k * P1 / 2 + P1 / 4, .018f, TRIM); m.ring(.62f, .178f, .013f, TRIM, 8); m.ring(.20f, .178f, .013f, TRIM, 8); fins(4, c(.14, .24, .12, .13, .25, .02, .24, .12), .022f, SECOND, 0f); wy = .42f; nose = .87f }
        9 -> { body(round(c(.07, .13, .105, .22, .11, .45, .10, .66, .06, .82, .0, .92))); m.ring(.43f, .235f * big, .046f, HULL, 36, 10, .8f); for (k in 0 until 4) m.fin(c(.09, .445, .09, .415, .20, .415, .20, .445), k * P1 / 2 + .6f, .02f, TRIM); fins(3, c(.08, .26, .08, .14, .18, .02, .18, .10), .022f); er = .055f; wy = .64f; ww = .036f; nose = .92f }
        10 -> { body(c(.10, .13, .14, .20, .14, .68, .0, .97), 6, true, .2f); for (k in 0 until 3) { val a = FR + P1 + k * TAU / 3; m.turn(c(.035, .06, .055, .11, .055, .34, .0, .50), SECOND, cos(a) * .20f, sin(a) * .20f, 6, k.toFloat(), true) }; m.ring(.20f, .142f, .012f, TRIM, 6); m.ring(.62f, .142f, .012f, TRIM, 6); wy = .48f; ww = .04f; nose = .97f }
        11 -> { body(c(.09, .12, .13, .22, .115, .66, .0, .98), 6, true, .4f); for (k in 0 until 5) { val a = FR + P1 + k * TAU / 5; val l = .30f + .13f * hash(k, 3, 1); m.turn(floatArrayOf(.03f, .10f, .055f, .16f, .045f, .12f + l * .7f, 0f, .14f + l), if (k % 2 == 1) SECOND else HULL, cos(a) * .10f, sin(a) * .10f, 6, k.toFloat(), true, tilt = .42f, ta = a, py = .12f) }; wy = .56f; ww = .036f; er = .06f; nose = .98f }
        12 -> { body(c(.12, .12, .19, .24, .17, .50, .10, .74, .0, .96), 10, true, .1f, .62f); m.ring(.25f, .15f, .016f, TRIM, 10); for (k in 0 until 5) plate(c(.10, .34, .14, .16, .27, .04, .22, .24), .1f + k * TAU / 5, .02f, SECOND); m.ball(0f, .95f, 0f, .026f, TRIM); er = .07f; wy = .5f; ww = .034f; nose = .97f }
        13 -> { body(round(c(.05, .20, .15, .26, .215, .42, .20, .56, .12, .68, .06, .74, .045, .80, .0, .90))); for (k in 0 until 4) { val a = FR + P1 / 4 + k * P1 / 2; m.fin(floatArrayOf(.10f, .28f, .12f, .24f, .24f * big, .03f, .215f * big, .03f), a, .022f, TRIM); m.ball(cos(a) * .228f * big, .03f, sin(a) * .228f * big, .026f, TRIM) }; m.ring(.70f, .10f, .014f, TRIM); m.ring(.42f, .217f, .010f, TRIM); er = .06f; ey = .20f; wy = .52f; ww = .05f; nose = .90f }
        14 -> { body(c(.02, .12, .21, .56, .21, .585, .13, .69, .0, .695), 8, true, .2f); m.turn(round(c(.11, .69, .10, .76, .06, .83, .0, .86), 4), GLASS, seg = 18); m.ring(.695f, .115f, .014f, TRIM); for (k in 0 until 4) plate(c(.09, .36, .06, .26, .22, .02, .25, .04), k * P1 / 2 + .6f, .02f, TRIM); er = .05f; wy = 0f; nose = .86f }
        15 -> { body(round(c(.10, .13, .115, .20, .115, .62, .095, .76, .05, .88, .0, .94)), sq = .92f); for (s in sides) { plate(c(.08, .60, .09, .13, .34, .10, .34, .18, .15, .42), s, .022f, HULL); plate(c(.10, .14, .10, .105, .342, .085, .342, .12), s, .028f, SECOND) }; plate(c(.08, .36, .08, .13, .26, .06, .25, .16), FR + P1, .022f, HULL); m.turn(round(c(.098, .755, .052, .885, .0, .945), 4), SECOND, sq = .92f); er = .06f; wy = .70f; ww = .030f; nose = .94f }
        16 -> { body(c(.05, .12, .13, .30, .10, .60, .0, 1.0), 4, true, FR); for (s in sides) plate(c(.10, .44, .11, .20, .31, .0, .335, .34, .28, .16), s, .016f, SECOND); for (s in fronts) m.fin(c(.04, .40, .05, .16, .17, .02, .15, .16), s, .014f, TRIM); er = .05f; wy = .62f; ww = .026f }
        17 -> { body(round(c(.09, .17, .19, .25, .225, .40, .205, .56, .13, .68, .0, .73), 4), 20, lump = .55f); m.turn(round(c(.095, .665, .09, .74, .055, .80, .0, .825), 4), GLASS, seg = 16); m.ring(.675f, .10f, .016f, TRIM); m.ring(.42f, .226f, .014f, TRIM, tilt = .35f, ta = .6f); m.ring(.42f, .226f, .014f, TRIM, tilt = -.35f, ta = .6f); for (k in 0 until 3) { val a = FR + P1 + k * TAU / 3; m.turn(c(.04, .05, .05, .08, .05, .28, .02, .33), SECOND, cos(a) * .20f, sin(a) * .20f, 14); engine(0f, .045f, .06f, cos(a) * .20f, sin(a) * .20f) }; er = 0f; wy = 0f; nose = .83f }
        18 -> { body(round(c(.05, .12, .10, .24, .12, .42, .105, .62, .055, .82, .0, 1.0))); for ((y, r) in listOf(.30f to .215f, .48f to .255f, .66f to .19f)) m.ring(y, r * big, .013f, GLOW, 40, tilt = .18f, ta = y * 9); fins(3, c(.07, .30, .07, .14, .20, .0, .19, .12)); er = .05f; wy = .55f; ww = .036f }
        19 -> { for (s in floatArrayOf(-1f, 1f)) { val x = s * .118f * cos(side); val z = s * .118f * sin(side); m.turn(round(c(.05, .12, .085, .22, .092, .45, .075, .68, .03, .86, .0, .92)), HULL, x, z); engine(.05f, .055f, .08f, x, z) }; m.prof = c(.06, .30, .085, .42, .07, .60, .0, .74); m.turn(round(m.prof), SECOND); for (y in floatArrayOf(.34f, .56f)) m.fin(floatArrayOf(.05f, y + .035f, .05f, y - .035f, -.05f, y - .035f, -.05f, y + .035f), side, .05f, TRIM); for (s in sides) plate(c(.19, .38, .19, .18, .35, .06, .33, .20), s, .018f, SECOND); er = 0f; wy = .56f; ww = .03f; nose = .74f }
        20 -> { body(round(c(.05, .12, .08, .20, .085, .60, .07, .72, .04, .86, .0, .94))); m.ring(.44f, .265f * big, .034f, HULL, 36, 8, 1.25f); for (k in 0 until 10) { val a = k * TAU / 10; m.ball(cos(a) * .297f * big, .44f, sin(a) * .297f * big, .013f, GLOW) }; for (k in 0 until 4) m.fin(floatArrayOf(.06f, .46f, .06f, .42f, .25f * big, .42f, .25f * big, .46f), k * P1 / 2 + .4f, .022f, TRIM); m.ball(0f, .95f, 0f, .022f, GLOW); fins(4, c(.06, .24, .06, .13, .15, .02, .15, .10), .02f); er = .055f; wy = .68f; ww = .03f; nose = .96f }
        21 -> { body(round(c(.07, .12, .13, .24, .15, .40, .13, .56, .075, .76, .0, .98))); for (k in 0 until 10) { val l = (if (k % 2 == 1) .25f else .33f) * big; m.fin(floatArrayOf(.12f, .46f, .12f, .34f, l, .40f + if (k % 2 == 1) .05f else -.02f), k * TAU / 10, .022f, GLOW) }; m.ring(.40f, .155f, .018f, TRIM); fins(3, c(.09, .26, .10, .14, .24, .0, .22, .13), .024f); wy = .60f; ww = .038f; nose = .98f }
        22 -> { body(round(c(.05, .12, .10, .24, .115, .42, .10, .62, .05, .82, .0, .96))); m.ring(.42f, .245f * big, .085f * big, SECOND, 44, 8, .10f, .34f, .5f); m.ring(.42f, .13f, .012f, GLOW, tilt = .34f, ta = .5f); fins(3, c(.07, .26, .07, .14, .19, .0, .18, .12), .018f, TRIM); er = .05f; wy = .62f; ww = .034f; nose = .96f }
        else -> { m.ball(0f, .46f, 0f, .185f, HULL); m.ring(.46f, .285f * big, .075f * big, SECOND, 48, 8, .09f, .30f, -.7f); m.ring(.46f, .195f, .010f, GLOW, 40, tilt = .30f, ta = -.7f); m.turn(round(c(.075, .625, .065, .72, .035, .83, .0, .90), 4), TRIM, seg = 18); m.turn(c(.085, .13, .075, .20, .09, .29), TRIM, seg = 18); for (k in 0 until 3) plate(c(.07, .27, .07, .15, .19, .02, .18, .12), FR + P1 + k * TAU / 3, .02f, TRIM); m.prof = c(.075, .625, .055, .76, .0, .90); er = .06f; wy = .76f; ww = .022f; nose = .90f }
    }
    if (er > 0) { if (parts >= 9) for (k in 0 until 5) { val a = k * TAU / 5 + .3f; engine(ey - .10f, er * .52f, .12f, cos(a) * er * .72f, sin(a) * er * .72f) } else engine(ey - .095f, er, .105f) }
    if (parts >= 2 && h !in setOf(8, 10, 13, 14, 17, 19, 23)) m.ring(.30f, m.at(.30f) * 1.02f, .010f, TRIM)
    if (wy > 0) { if (parts >= 3) fronts.forEach { m.port(wy, it, ww) }; if (parts >= 6 && m.at(wy - .16f) > .07f && h !in setOf(0, 16, 22, 23)) fronts.forEach { m.port(wy - .15f, it, ww * .62f) } }
    if (parts >= 4 && h in setOf(0, 2, 3, 4, 6, 7, 8, 12, 15, 16)) for (a in sides) { val d = m.at(.24f) + .052f; val x = cos(a) * d; val z = sin(a) * d; m.turn(round(c(.030, .05, .040, .09, .040, .30, .026, .37, .0, .41), 3), if (h == 0) SECOND else HULL, x, z, 14); engine(0f, .03f, .055f, x, z) }
    if (parts >= 5 && h !in setOf(15, 16)) { val y = when (h) { 17, 13 -> .62f; 23 -> .70f; 14 -> .80f; 9, 20 -> .64f; else -> .52f }; val r0 = if (h == 23) .10f else if (h == 19) .20f else max(.05f, m.at(y)) + .005f; for (a in sides) { m.fin(floatArrayOf(r0 * .8f, y + .006f, r0 * .8f, y - .006f, r0 + .05f, y - .006f, r0 + .05f, y + .006f), a, .012f, TRIM); for (j in 0 until 2) { val x = r0 + .045f + j * .088f; m.fin(floatArrayOf(x, y + .045f, x, y - .045f, x + .08f, y - .045f, x + .08f, y + .045f), a, .010f, SOLAR) } } }
    if (parts >= 7 && m.at(.24f) > 0) for (f in fronts) for (k in -1..1) { val a = f + k * .55f; val d = m.at(.235f) + .004f; m.ball(cos(a) * d, .235f, sin(a) * d, .013f, GLOW) }
    if (parts >= 6) { val y = nose - .02f; m.fin(floatArrayOf(-.004f, y + .055f, -.004f, y - .03f, .006f, y - .03f, .006f, y + .055f), side, .010f, TRIM); m.ball(0f, y + .055f, 0f, .015f, if (parts >= 10) GLOW else TRIM) }
    return m }

// ---------- drawing ----------
/** Draws the ship. Keeps its working space, so one of these belongs to one place on the screen. */
class ShipView { private var z = FloatArray(0); private var lit = FloatArray(0); private var mt = ByteArray(0); private var small = IntArray(0); private var s = FloatArray(0)
    /** How many pixels wide and high the last drawing was. */ var pw = 0; private set; var ph = 0; private set
    companion object { private val meshes = java.util.concurrent.ConcurrentHashMap<Int, Mesh>(); private const val ROWS = 116
        private val DITHER = floatArrayOf(0f, 8f, 2f, 10f, 12f, 4f, 14f, 6f, 3f, 11f, 1f, 9f, 15f, 7f, 13f, 5f).let { a -> FloatArray(16) { ((a[it] + .5f) / 16 - .5f) * .34f } }
        /** Kept for places that prepare a ship ahead; building one is quick now. */ fun ready(hull: Int) { hull.coerceIn(0, 23) }
        /** How many screen pixels one pixel of the ship takes when it is [h] high. Always an even number on big pictures, so halving them stays sharp. */ fun grain(h: Int) = (h / ROWS.toFloat()).let { if (it < 1.5f) 1 else max(2, 2 * (it / 2).roundToInt()) } }

    /** A picture of [w] by [h] in ARGB, clear where nothing is, made of big square pixels. Angles in radians. [turn]: around itself. [tip]: towards you. [lean]: to the side. [fire]: 0 to 1. [s]: seconds, for the flame. */
    @Synchronized fun draw(w: Int, h: Int, look: ShipLook, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f, fire: Float = 0f, s: Float = 0f, lift: Float = 0f): IntArray { val g = grain(h); if (g == 1) return pixels(w, h, look, turn, tip, lean, zoom, fire, s, lift).copyOf(); val a = (w + g - 1) / g; val b = (h + g - 1) / g; val p = pixels(a, b, look, turn, tip, lean, zoom, fire, s, lift); val o = IntArray(w * h); for (y in 0 until h) { val row = y / g * a; for (x in 0 until w) o[y * w + x] = p[row + x / g] }; return o }

    /** The same, but one number for each big pixel: [w] and [h] count those. The picture is used again by the next call. */
    @Synchronized fun pixels(w: Int, h: Int, look: ShipLook, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f, fire: Float = 0f, time: Float = 0f, lift: Float = 0f): IntArray { val hull = look.hull.coerceIn(0, 23); val parts = look.parts.coerceIn(0, 10); val m = meshes.getOrPut(hull * 16 + parts) { ship(hull, parts) }; val paint = PAINTS[hull]; val n = w * h; pw = w; ph = h
        if (z.size != n) { z = FloatArray(n); lit = FloatArray(n); mt = ByteArray(n); small = IntArray(n) }; java.util.Arrays.fill(z, -9f); java.util.Arrays.fill(mt, -1); java.util.Arrays.fill(small, 0); if (s.size < m.vs * 6) s = FloatArray(m.vs * 6)
        val ca = cos(turn); val sa = sin(turn); val cb = cos(tip); val sb = sin(tip); val cc = cos(lean); val sc = sin(lean); val size = min(h * .88f, w * 1.24f) * zoom; val ox = w / 2f; val oy = h * (.515f - lift); val v = m.v
        fun place(x: Float, y0: Float, q: Float, o: Int, normal: Boolean) { val y = if (normal) y0 else y0 - .5f; val x1 = x * ca + q * sa; val z1 = -x * sa + q * ca; val y2 = y * cb - z1 * sb; val z2 = y * sb + z1 * cb; val x3 = x1 * cc - y2 * sc; val y3 = x1 * sc + y2 * cc; if (normal) { s[o] = x3; s[o + 1] = y3; s[o + 2] = z2 } else { val f = 3.4f / (3.4f - z2); s[o] = ox + x3 * size * f; s[o + 1] = oy - y3 * size * f; s[o + 2] = z2 } }
        for (i in 0 until m.vs) { val k = i * 8; place(v[k], v[k + 1], v[k + 2], i * 6, false); place(v[k + 3], v[k + 4], v[k + 5], i * 6 + 3, true) }
        for (t in 0 until m.fs) { val ia = m.ix[3 * t]; val ib = m.ix[3 * t + 1]; val ic = m.ix[3 * t + 2]; val a = ia * 6; val b = ib * 6; val c = ic * 6; val ax = s[a]; val ay = s[a + 1]; val bx = s[b]; val by = s[b + 1]; val cx = s[c]; val cy = s[c + 1]; val area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay); if (abs(area) < 1e-6f) continue; val inv = 1 / area
            val x0 = max(0, fl(min(ax, min(bx, cx)))); val x1 = min(w - 1, ceil(max(ax, max(bx, cx))).toInt()); val y0 = max(0, fl(min(ay, min(by, cy)))); val y1 = min(h - 1, ceil(max(ay, max(by, cy))).toInt()); val ka = ia * 8; val kb = ib * 8; val kc = ic * 8
            for (y in y0..y1) for (x in x0..x1) { val fx = x + .5f; val fy = y + .5f; val e0 = ((bx - fx) * (cy - fy) - (cx - fx) * (by - fy)) * inv; if (e0 < 0) continue; val e1 = ((cx - fx) * (ay - fy) - (ax - fx) * (cy - fy)) * inv; if (e1 < 0) continue; val e2 = 1 - e0 - e1; if (e2 < 0) continue; val i = y * w + x; val d = e0 * s[a + 2] + e1 * s[b + 2] + e2 * s[c + 2]; if (d <= z[i]) continue; z[i] = d
                var nx = e0 * s[a + 3] + e1 * s[b + 3] + e2 * s[c + 3]; var ny = e0 * s[a + 4] + e1 * s[b + 4] + e2 * s[c + 4]; var nz = e0 * s[a + 5] + e1 * s[b + 5] + e2 * s[c + 5]; val l = (if (nz < 0) -1 else 1) / max(1e-6f, sqrt(nx * nx + ny * ny + nz * nz)); nx *= l; ny *= l; nz *= l
                shade(i, m.mat[t].toInt(), paint, hull, look.rings, e0 * v[ka + 6] + e1 * v[kb + 6] + e2 * v[kc + 6], e0 * v[ka + 7] + e1 * v[kb + 7] + e2 * v[kc + 7], e0 * v[ka + 1] + e1 * v[kb + 1] + e2 * v[kc + 1], nx, ny, nz) } }
        // few colours, and a darker line where one part stands in front of another
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x; val q = mt[i].toInt(); if (q < 0) continue; var l = lit[i]; val near = z[i] + .045f; if (q != GLOW && (x > 0 && z[i - 1] > near || x < w - 1 && z[i + 1] > near || y > 0 && z[i - w] > near || y < h - 1 && z[i + w] > near)) l -= .24f; small[i] = paint.of[q][(l * 4.6f + DITHER[(y and 3) * 4 + (x and 3)]).coerceIn(0f, 4f).roundToInt()] }
        if (fire > .01f) flame(w, h, size, ox, oy, -sc * cb, cc * cb, fire, time, hull); return small }

    private fun shade(i: Int, m0: Int, paint: Paint, hull: Int, rings: Int, u: Float, v: Float, y: Float, nx: Float, ny: Float, nz: Float) { var m = m0; val kd = max(0f, nx * -.56f + ny * .50f + nz * .66f); val sp = max(0f, 2 * nz * nx * -.56f + 2 * nz * ny * .50f + (2 * nz * nz - 1) * .66f).pow(14); val rim = (1 - nz).coerceIn(0f, 1f).pow(2.4f) * max(0f, nx * .8f - ny * .3f + .2f); var l = .10f + .74f * kd + .42f * rim
        when (m) {
            HULL, SECOND, TRIM -> { if (m == TRIM || paint.shine == 1) l = .12f + .44f * kd + .55f * sp + .30f * max(0f, sin(nx * 5.2f + 1.1f)) * nz + .40f * rim; if (paint.shine == 2 && m != TRIM) l = .16f + .46f * kd + .7f * sp + .26f * (hash(fl(nx * 9 + 40), fl(ny * 9 + 40), hull) - .35f) + .4f * rim
                fun line(at: Float, w: Float) = abs(y - at) < w
                if (m == HULL) { when (hull) {
                    0 -> { if (abs(fr(y * 22)) < .13f && y < .62f && y > .16f) { m = TRIM; l = max(.45f, l) }; if (line(.62f, .008f)) l -= .2f }
                    1 -> { if (y > .50f && y < .60f && abs((y - .50f) / .10f - abs(fr(u * 9) - .5f) * 2) < .30f || line(.485f, .008f) || line(.615f, .008f)) m = SECOND; l += .16f * (noise(u, y * 30, 14, 3) - .5f) }
                    2 -> { if (noise(u, y * 6, 6, 9) * .65f + noise(u, y * 14, 12, 8) * .35f > .62f) m = SECOND; if (line(.70f, .008f) || line(.36f, .007f)) l -= .22f }
                    3 -> { if ((line(.32f, .012f) || line(.52f, .012f) || line(.68f, .010f)) && abs(fr(u * 18) - .5f) < .22f) l += .35f; if (noise(u, y * 8, 7, 19) > .76f) m = SECOND }
                    4 -> { if (abs(fr(u * 16) - .5f) < .16f && abs(fr(y * 14) - .5f) < .2f) l += .22f; if (noise(u, y * 9, 8, 29) > .80f) m = SECOND }
                    5 -> { if (line(.68f, .012f) || line(.72f, .006f)) m = SECOND; if (line(.34f, .005f)) l -= .25f }
                    6 -> l += .34f * (noise(u, y * 26, 18, 39) - .5f)
                    7 -> { val a = (u - .70f) * 2.2f; val b = (y - .44f) * 1.4f; if (a * a + b * b < .0025f || abs(u - .70f) < .05f && abs(y - .44f) < .012f) m = SECOND; l += .18f * (noise(u, y * 10, 6, 49) - .5f) }
                    9 -> { l += .22f * (noise(u, y * 9, 6, 59) - .5f); if (line(.74f, .012f)) m = TRIM }
                    13 -> { val q = hash(fl(u * 13 + noise(u, y * 7, 7, 3) * 2), fl(y * 17), fl((nx + 1) * 3)); if (q > .52f) { m = SECOND; l = .12f + q * .9f } }
                    15 -> { if (y < .30f && abs(fr(u * 20) - .5f) < .1f) l -= .15f; if (line(.50f, .012f) || line(.535f, .006f)) m = TRIM; if (fr(y * 13) < .07f) l -= .12f }
                    16 -> l = .14f + .50f * l + .7f * max(0f, nx * -.5f + ny * .35f + nz * .5f).pow(5) + .55f * rim
                    17 -> { val a = noise(u, y * 11, 9, 69); val b = noise(u, y * 24, 20, 68); l += .40f * (a - .5f) + .2f * (b - .5f); if (a < .24f) l -= .22f; if (b > .86f && y < .5f) m = SECOND }
                    18 -> { l = .22f + .55f * l + .35f * sin(u * TAU * 2 + y * 14 + nx * 2); if (sin(u * TAU * 3 - y * 18) > .72f) m = SECOND }
                    19 -> { val a = noise(u, y * 7, 6, 79) * .6f + noise(u, y * 16, 12, 78) * .4f; l += .6f * (a - .5f); if (a > .60f) m = SECOND; if (hash(fl(u * 46), fl(y * 60), 7) > .975f) l = 1f }
                    20 -> if (fr(y * 17) < .12f) m = SECOND
                    21 -> l = .15f + .55f * l + .45f * (1 - (y * 1.5f - .25f + .35f * (noise(u, y * 8, 8, 89) - .5f)))
                    22 -> { if (hash(fl(u * 52), fl(y * 70), 9) > .965f) { l = 1f; m = TRIM } else if (sin(u * TAU * 2 - y * 16) > .55f && hash(fl(u * 52), fl(y * 70), 4) > .45f) { m = SECOND; l = .55f }; l += .35f * rim }
                    23 -> l = .05f + .12f * l + 1.1f * rim }
                    for (j in 0 until min(rings, 6)) if (line(.735f - j * .026f, .006f)) { m = DARK; l = .30f + .4f * kd } }
                else if (m == SECOND && hull >= 22) { val q = cos(v * TAU); val w = .5f + .5f * sin(u * TAU * 2 + q * 5); l = if (hull == 23) .62f - .38f * q + .25f * w else .30f + .5f * w + if (hash(fl(u * 90), fl(q * 4), 5) > .8f) .3f else 0f } }
            // a window: a bright spot at the upper left
            GLASS -> l = .22f + .4f * kd + .9f * sp + if (v in .25f.. .80f && cos(u * TAU - 2.3f) > .62f) .5f else 0f
            GLOW -> l = .42f + .5f * kd + .3f * rim
            SOLAR -> l = .32f + .35f * kd + .5f * sp + if (fr(y * 44) < .18f) .22f else 0f }
        mt[i] = m.toByte(); lit[i] = l }

    /** The fire below the engines: three colours that flicker, in the same big pixels. ([ax], [ay]) is the direction of the nose. */
    private fun flame(w: Int, h: Int, size: Float, ox: Float, oy: Float, ax: Float, ay: Float, fire: Float, t: Float, hull: Int) { val l = max(1e-4f, sqrt(ax * ax + ay * ay)); val dx = -ax / l; val dy = ay / l; val foot = when (hull) { 17 -> .0f; 13 -> .12f; else -> .04f }; val bx = ox - ax * (.5f - foot) * size; val by = oy + ay * (.5f - foot) * size; val tick = fl(t * 14); val reach = size * (.12f + .24f * fire) * (.88f + .24f * hash(tick, 1, 3)); val fat = size * (if (hull == 17) .20f else .085f)
        val x0 = max(0, fl(min(bx, bx + dx * reach) - fat * 2)); val x1 = min(w - 1, fl(max(bx, bx + dx * reach) + fat * 2)); val y0 = max(0, fl(min(by, by + dy * reach) - fat * 2)); val y1 = min(h - 1, fl(max(by, by + dy * reach) + fat * 2))
        for (y in y0..y1) for (x in x0..x1) { val i = y * w + x; if (small[i] != 0) continue; val qx = x + .5f - bx; val qy = y + .5f - by; val along = (qx * dx + qy * dy) / reach; if (along < -.05f || along > 1f) continue; val across = abs(-qx * dy + qy * dx) / fat; val edge = (1 - along).coerceIn(0f, 1f).pow(.7f) * (.82f + .36f * hash(fl(along * 9 - t * 9), fl(across * 3), 5)); val d = across / max(.02f, edge)
            small[i] = when { d < .34f && along < .55f -> 0xFFFFF6D0.toInt(); d < .62f -> 0xFFFFD24A.toInt(); d < .86f -> 0xFFFF8A2A.toInt(); d < 1.06f -> 0xFFE0482A.toInt(); else -> 0 } } }
    /** Halves a picture in both directions. */
    fun half(a: IntArray, w: Int, h: Int, o: IntArray = IntArray(w / 2 * (h / 2))): IntArray { val w2 = w / 2; for (y in 0 until h / 2) for (x in 0 until w2) o[y * w2 + x] = a[2 * y * w + 2 * x]; return o }
}

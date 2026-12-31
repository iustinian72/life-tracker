package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The Moon, the Earth, Mars and a space station in the same big pixels as the ships: five shades per colour, light from the upper left.
 */

enum class World { MOON, EARTH, MARS }
private fun hues(s: String) = s.split(' ').map { it.toInt(16) or (0xFF shl 24) }.toIntArray()
private val DUST = hues("34365a 5e6288 9094b2 c6c8d8 f6f2e6"); private val SEA = hues("3a3c5e 54587e 767a9e a0a4c0 c8c8d8")
private val RUST = hues("4c1420 8c2c26 cc5430 f28e4e ffd4a4"); private val BASALT = hues("3a1220 64202a 94382e be5c40 e08c60"); private val ICE = hues("8a7a9a b8b0cc dcd8ea f4f2fa ffffff")
private val WATER = hues("0a1c58 123a94 1e64d2 469ef2 a4dcff"); private val LAND = hues("0e4238 1a7048 38a452 80cc66 d4f09c"); private val SAND = hues("5a3a2a 92623a c8924c ecbe6e fce6aa")
private fun bit(x: Int, y: Int, s: Int): Float { var h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h xor (h ushr 13)) * 1274126177; return ((h xor (h ushr 16)) and 0xFFFFFF) / 16777215f }
private fun bump(t: Float) = t * t * (3 - 2 * t)
/** Smooth noise in space, so nothing has a seam. */
private fun fog(x: Float, y: Float, z: Float, s: Int): Float { val i = floor(x).toInt(); val j = floor(y).toInt(); val k = floor(z).toInt(); val a = bump(x - i); val b = bump(y - j); val c = bump(z - k); val h: (Int, Int, Int) -> Float = { p, q, r -> bit(i + p + (k + r) * 57, j + q, s) }; val m: (Float, Float, Float) -> Float = { p, q, t -> p + (q - p) * t }; return m(m(m(h(0, 0, 0), h(1, 0, 0), a), m(h(0, 1, 0), h(1, 1, 0), a), b), m(m(h(0, 0, 1), h(1, 0, 1), a), m(h(0, 1, 1), h(1, 1, 1), a), b), c) }
private fun fogs(x: Float, y: Float, z: Float, s: Int) = .55f * fog(x, y, z, s) + .3f * fog(x * 2.1f, y * 2.1f, z * 2.1f, s + 1) + .15f * fog(x * 4.3f, y * 4.3f, z * 4.3f, s + 2)
/** Craters: where they lie and how wide they are. */ private val PITS = List(34) { i -> val a = bit(i, 1, 9) * 6.283f; val h = bit(i, 2, 9) * 2 - 1; val r = sqrt(1 - h * h); val w = .05f + .19f * bit(i, 3, 9).pow(3); floatArrayOf(r * cos(a), h, r * sin(a), w) }
private val MESH = floatArrayOf(0f, 8f, 2f, 10f, 12f, 4f, 14f, 6f, 3f, 11f, 1f, 9f, 15f, 7f, 13f, 5f).let { a -> FloatArray(16) { ((a[it] + .5f) / 16 - .5f) * .42f } }

/** A ball of [n] by [n] pixels in ARGB, clear around it. [lit]: how much of it the sun reaches, 0 to 1, [growing]: from the right side on. [spin]: how far it has turned. */
fun world(w: World, n: Int, lit: Float = 1f, growing: Boolean = true, spin: Float = 0f): IntArray { val o = IntArray(n * n); val c = (n - 1) / 2f; val r = n / 2f - if (w == World.EARTH) 1.6f else .2f; val sn = sin(spin); val cs = cos(spin); val edge = 1 - 2 * lit
    for (y in 0 until n) for (x in 0 until n) { val dx = (x - c) / r; val dy = (c - y) / r; val q = dx * dx + dy * dy; if (q > 1) { if (w == World.EARTH && sqrt(q) * r < r + 1.5f) o[y * n + x] = if (-dx * .56f + dy * .5f > -.35f) 0x9A8CD0FF.toInt() else 0x5A3A78D8; continue }
        val dz = sqrt(1 - q); val X = dx * cs + dz * sn; val Z = -dx * sn + dz * cs; var l = .10f + .84f * max(0f, dx * -.50f + dy * .46f + dz * .73f); var p: IntArray
        when (w) {
            World.MOON -> { val m = fogs(X * 1.7f + 3, dy * 1.7f + 5, Z * 1.7f + 7, 21); p = if (m > .53f) SEA else DUST; l += .16f * (fogs(X * 6, dy * 6, Z * 6, 25) - .5f); for (k in PITS) { val d = sqrt((X - k[0]).pow(2) + (dy - k[1]).pow(2) + (Z - k[2]).pow(2)) / k[3]; if (d < 1.25f) { if (d < .82f) { l -= .16f; val side = ((X - k[0]) * -.7f + (dy - k[1]) * .7f) / k[3]; l -= .26f * side; if (k[3] > .12f && d < .16f) l += .25f } else l += .16f * (1 - abs(d - 1) / .25f) } } }
            World.MARS -> { val m = fogs(X * 1.6f + 1, dy * 2.2f + 2, Z * 1.6f + 9, 31); p = if (dy > .84f + .08f * fog(X * 6, 1f, Z * 6, 3) || dy < -.93f) ICE else if (m > .55f) BASALT else RUST; l += .20f * (fogs(X * 5, dy * 9, Z * 5, 35) - .5f); if (abs(dy + .08f + .05f * sin(X * 7)) < .022f && Z > .2f && abs(X) < .55f) l -= .32f }
            World.EARTH -> { val m = fogs(X * 1.5f + 4, dy * 1.5f + 8, Z * 1.5f + 2, 41); val dry = fog(X * 2 + 1, dy * 2, Z * 2, 45) > .56f && abs(dy) < .5f; p = if (abs(dy) > .90f) ICE else if (m > .53f) (if (dry) SAND else LAND) else WATER; if (p === WATER && m > .505f) l += .16f; l += .10f * (fogs(X * 7, dy * 7, Z * 7, 44) - .5f); val air = fogs(X * 2.2f + 11 + spin * .3f, dy * 5.2f + 3, Z * 2.2f + 6, 48); if (air > .58f) { p = ICE; l = .28f + .72f * l + (air - .58f) } } }
        if (lit < .985f) { val side = if (growing) dx else -dx; val at = edge * sqrt(max(0f, 1 - dy * dy)); if (side < at) { o[y * n + x] = 0xFF161830.toInt().let { if (((x + y) and 7) == 0 && q < .9f) 0xFF1C1F3C.toInt() else it }; continue } else l *= .45f + .55f * ((side - at) / .16f).coerceIn(0f, 1f) }
        o[y * n + x] = p[(l * 4.7f + MESH[(y and 3) * 4 + (x and 3)]).coerceIn(0f, 4f).roundToInt()] }
    return o }

/** A station with golden wings, as rows of letters. */
private val DOCK = listOf(
    "gggggg.gggggg.......l.......gggggg.gggggg",
    "gyygyg.gyygyg.......s.......gyygyg.gyygyg",
    "gggggg.gggggg......sss......gggggg.gggggg",
    "gygyyg.gygyyg......www......gygyyg.gygyyg",
    "gggggg.gggggg......wbw......gggggg.gggggg",
    "gyygyg.gyygyg...dwwwwwwwd...gyygyg.gyygyg",
    "gggggg.gggggg..swwbwwwbwws..gggggg.gggggg",
    "ssssssssssssssssswwwwwwwsssssssssssssssss",
    "gggggg.gggggg..sddwwwwwdds..gggggg.gggggg",
    "gygyyg.gygyyg...ddddwdddd...gygyyg.gygyyg",
    "gggggg.gggggg......dbd......gggggg.gggggg",
    "gyygyg.gyygyg......ddd......gyygyg.gyygyg",
    "gggggg.gggggg.......s.......gggggg.gggggg",
    "gygyyg.gygyyg......sss......gygyyg.gygyyg",
    "gggggg.gggggg.......l.......gggggg.gggggg")
val DOCK_W = DOCK[0].length; val DOCK_H = DOCK.size
/** [on]: its lights are lit right now. */ fun dock(on: Boolean): IntArray = IntArray(DOCK_W * DOCK_H) { i -> when (DOCK[i / DOCK_W][i % DOCK_W]) { 'g' -> 0xFFB8741C.toInt(); 'y' -> 0xFFFFC84A.toInt(); 's' -> 0xFF7A80A4.toInt(); 'w' -> 0xFFE8ECF8.toInt(); 'd' -> 0xFF9AA2C4.toInt(); 'b' -> 0xFF3AA0E0.toInt(); 'l' -> if (on) 0xFFFF5A4A.toInt() else 0xFF7A2A30.toInt(); else -> 0 } }

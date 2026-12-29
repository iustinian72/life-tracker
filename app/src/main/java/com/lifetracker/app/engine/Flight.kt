package com.lifetracker.app.engine

import kotlin.math.*

/** One throw, as it is told afterwards. A metre is as long as the animal. */
class Toss(val metres: Double, val high: Double, val turns: Int, val bounces: Int, /** Touched the upper edge. */ val roof: Boolean, /** Came down on its feet. */ val clean: Boolean, val seconds: Double) {
    /** One number for the record. */ val points get() = (metres * 10 + high * 6 + turns * 25 + bounces * 12 + (if (roof) 20 else 0) + if (clean) 15 else 0).roundToInt() }

/**
 * An animal in the air. [x] is its left edge, [y] its feet, both in pixels, y growing downwards. Cats turn themselves the right way up while they fall,
 * dogs don't, and that is most of the fun. It always comes to rest: every bounce takes energy, and after [LONGEST] seconds it is over in any case.
 */
class Flight(var x: Float, var y: Float, private var vx: Float, private var vy: Float, private val w: Float, private val h: Float, private val cat: Boolean) { enum class Hit { NONE, WALL, ROOF, FLOOR, DOWN }
    var angle = 0f; private set; private var spin = (vx / w * 70f).coerceIn(-900f, 900f); private var turned = 0f; private var far = 0f; private var low = y; private var top = y; private var n = 0; private var roof = false; private var t = 0f; private var down: Toss? = null
    /** Set once it lies still. */ val toss get() = down
    val speed get() = hypot(vx, vy)
    /** [dt] seconds in a room of [rw] pixels with its floor at [floor]. [ledge]: the height of something to land on between two heights, or null. */
    fun step(dt: Float, rw: Float, floor: Float, ledge: (Float, Float) -> Float? = { _, _ -> null }): Hit { if (down != null) return Hit.DOWN; t += dt; val g = h * 34f; vy += g * dt; vx *= 1 - .25f * dt; val y0 = y; val dx = vx * dt; x += dx; y += vy * dt; far += abs(dx); top = min(top, y); var hit = Hit.NONE
        val s = spin * dt; angle += s; turned += abs(s); if (cat && vy > 0) { val r = angle - round(angle / 360) * 360; angle -= r * min(1f, 7f * dt); spin *= 1 - min(1f, 4f * dt) }
        if (x < 0 || x > rw - w) { x = x.coerceIn(0f, max(0f, rw - w)); vx = -vx * .72f; spin = -spin * .8f; n++; hit = Hit.WALL }
        if (y - h < 0 && vy < 0) { y = h; vy = -vy * .5f; roof = true; n++; hit = Hit.ROOF }
        val stand = (if (vy > 0) ledge(y0, y) else null) ?: floor; if (y >= stand && vy > 0) { y = stand; if (vy > h * 9f && t < LONGEST) { vy = -vy * .46f; vx *= .74f; spin = (vx / w * 80f).coerceIn(-700f, 700f); n++; return Hit.FLOOR }; return rest() }
        return if (t > LONGEST + 2) rest().also { y = min(y, floor) } else hit }
    private fun rest(): Hit { val r = abs(angle - round(angle / 360) * 360); down = Toss(far / w.toDouble(), max(0f, low - top) / h.toDouble(), (turned / 360).toInt(), n, roof, r < 40, t.toDouble()); return Hit.DOWN }
    companion object { const val LONGEST = 9f } }

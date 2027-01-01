package com.lifetracker.app.ui

import androidx.compose.animation.core.*
import kotlin.math.*

/** How a ship turns after a flick: it keeps the speed of the finger and slows down softly. The harder the flick, the longer it turns. Speeds in radians a second. */
object Spin { /** This many points of finger make one radian. */ private const val POINTS = 61f; /** Faster than this it would only flicker. */ const val TOP = 26f; /** Slower than this it rests. */ const val REST = .06f
    /** What is left of the speed after a second: about a quarter, or a fiftieth for people who want less motion. */
    fun down(calm: Boolean = false): DecayAnimationSpec<Float> = exponentialDecay(if (calm) .95f else .33f, REST)
    fun turned(px: Float, density: Float) = px / (POINTS * density)
    fun speed(pxPerSecond: Float, density: Float) = turned(pxPerSecond, density).coerceIn(-TOP, TOP)
    /** The same slowing down for pictures that count their own time. */ fun after(speed: Float, sec: Float) = (speed * exp(-1.39f * sec)).let { if (abs(it) < REST) 0f else it } }

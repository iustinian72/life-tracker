package com.lifetracker.app.engine

import kotlin.math.*

/*
 * The sounds of both apps, worked out note by note, so there are no files to ship. Everything sits in one scale (C major pentatonic), which is why
 * two sounds at once never clash. Short and soft: they mark a moment, they don't accompany work.
 */

/** What can be heard. [label] is for the settings and tests. */
enum class Snd(val label: String) { /** One value went in. Climbs with every further one. */ STEP("A value logged"), TICK("A small click"), POP("Confetti"), WIN("A goal reached"), DONE("The day is finished"), MEDAL("An achievement"), LEVEL("A new level"), CARD("The next card of a story"), DRUM("Before an answer"), YES("An answer that helps"), MEH("No difference found"), THROW("A pet in the air"), THUD("A pet lands"), CATCH("A pet is caught"), REST("A focus round is over"),
    DROP("A glass of water"), COIN("Money in or out"), ON("A switch goes on"), OFF("A switch goes off"), BACK("Something taken back"), GO("A timer starts"), IN("Breathe in"), OUT("Breathe out"), BEEP("Counting down"), OPEN("A letter opens"), HIT("A blow in Versus"), PURR("Jenica is stroked"), WOOF("Tsar is stroked"), MEOW("Jenica speaks up"), ROAR("Engines at full power"), CLUNK("A stage comes off"), LAND("Touchdown") }

object Tones { const val RATE = 44_100
    private val SCALE = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0) // C5 D5 E5 G5 A5
    /** The [i]th note of the scale, over several octaves. */ private fun hz(i: Int) = SCALE[Math.floorMod(i, 5)] * 2.0.pow(Math.floorDiv(i, 5))
    private class Tape(sec: Double) { val a = FloatArray((sec * RATE).toInt())
        /** A bar struck with a soft mallet, or with [glass] a small bell. */
        fun ding(f: Double, at: Double, vol: Double, long: Double = .5, glass: Boolean = false) { val from = (at * RATE).toInt(); val n = min(a.size - from, (long * 3 * RATE).toInt()); val parts = if (glass) listOf(Triple(1.0, 1.0, 1.0), Triple(2.76, .35, .55), Triple(5.40, .14, .3), Triple(2.0, .18, .8)) else listOf(Triple(1.0, 1.0, 1.0), Triple(3.93, .22, .32), Triple(9.8, .06, .12))
            for (i in 0 until n) { val t = i / RATE.toDouble(); var v = 0.0; for ((k, w, d) in parts) if (f * k < 16_000) v += w * exp(-t / (long * d)) * sin(2 * PI * f * k * t); a[from + i] += (v * vol * min(1.0, t / .004)).toFloat() } }
        /** A warm chord that swells and fades. */
        fun pad(fs: List<Double>, at: Double, len: Double, vol: Double) { val from = (at * RATE).toInt(); val n = min(a.size - from, (len * RATE).toInt()); for (i in 0 until n) { val t = i / RATE.toDouble(); val env = sin(PI * min(1.0, t / len)).pow(.7) * min(1.0, t / .12); var v = 0.0; for (f in fs) v += sin(2 * PI * f * t) + .5 * sin(2 * PI * f * 1.004 * t) + .2 * sin(4 * PI * f * t); a[from + i] += (v / fs.size * env * vol).toFloat() } }
        /** Air: noise through a filter that slides from [lo] to [hi] hertz. */
        fun air(at: Double, len: Double, lo: Double, hi: Double, vol: Double, seed: Long = 5) { val r = java.util.Random(seed); val from = (at * RATE).toInt(); val n = min(a.size - from, (len * RATE).toInt()); var b = 0.0; var l = 0.0; for (i in 0 until n) { val k = i.toDouble() / n; val f = lo * (hi / lo).pow(k); val q = 2 * sin(PI * min(f, 7000.0) / RATE); val x = r.nextDouble() * 2 - 1; val h = x - l - .7 * b; b += q * h; l += q * b; a[from + i] += (b * vol * sin(PI * k).pow(1.4)).toFloat() } }
        /** A soft knock. */
        fun thud(at: Double, f: Double, vol: Double) { val from = (at * RATE).toInt(); val n = min(a.size - from, (.28 * RATE).toInt()); var p = 0.0; for (i in 0 until n) { val t = i / RATE.toDouble(); p += 2 * PI * f * (1 + 1.6 * exp(-t * 60)) / RATE; a[from + i] += (sin(p) * exp(-t * 16) * vol * min(1.0, t / .002)).toFloat() } }
        /** A drop: one clean tone that slides. */
        fun glide(f0: Double, f1: Double, at: Double, len: Double, vol: Double) { val from = (at * RATE).toInt(); val n = min(a.size - from, (len * RATE).toInt()); var p = 0.0; for (i in 0 until n) { val k = i.toDouble() / n; p += 2 * PI * f0 * (f1 / f0).pow(k) / RATE; a[from + i] += (sin(p) * sin(PI * k).pow(.6) * vol).toFloat() } }
        /** Something like a throat: many overtones, the middle ones the loudest. */
        fun voice(at: Double, len: Double, f0: Double, f1: Double, vol: Double) { val from = (at * RATE).toInt(); val n = min(a.size - from, (len * RATE).toInt()); var p = 0.0; for (i in 0 until n) { val k = i.toDouble() / n; val f = f0 + (f1 - f0) * k; p += 2 * PI * f / RATE; var v = 0.0; for (h in 1..9) { val hz = f * h; v += sin(p * h) * exp(-((hz - 1100) / 900).pow(2)) + .35 * sin(p * h) / h }; a[from + i] += (v * sin(PI * k).pow(.7) * vol * .4).toFloat() } }
        fun out(loud: Double): ShortArray { val top = a.maxOf { abs(it) }.coerceAtLeast(1e-6f); val k = loud / top; val e = min(a.size, RATE / 50); return ShortArray(a.size) { i -> val end = min(1.0, (a.size - 1 - i).toDouble() / e); (a[i] * k * end * 32_000).roundToInt().coerceIn(-32_767, 32_767).toShort() } } }

    /** The sound as 16-bit mono samples. [step]: how far along: values logged in a row, the card of a story, or how rare a medal is. */
    fun make(s: Snd, step: Int = 0): ShortArray = when (s) {
        Snd.TICK -> Tape(.09).apply { ding(hz(7), 0.0, .7, .018) }.out(.25)
        Snd.STEP -> Tape(.42).apply { val n = min(step, 14); ding(hz(n), 0.0, 1.0, .11); ding(hz(n + 5), .035, .25, .07, true) }.out(.42)
        Snd.POP -> Tape(.75).apply { thud(0.0, 210.0, .8); air(0.0, .22, 900.0, 5200.0, .8); for (i in 0..6) ding(hz(9 + (i * 3) % 7), .06 + i * .055, .28, .07, true) }.out(.5)
        Snd.WIN -> Tape(1.1).apply { ding(hz(2), 0.0, .8, .2); ding(hz(3), .09, .8, .2); ding(hz(5), .18, 1.0, .32); ding(hz(10), .2, .22, .25, true) }.out(.55)
        Snd.DONE -> Tape(3.4).apply { for (i in 0..6) ding(hz(i), i * .085, .55 + i * .05, .2); air(.25, .6, 500.0, 6000.0, .35); val h = .66; pad(listOf(261.63, 329.63, 392.0, 523.25), h, 2.6, .5); listOf(5, 7, 8, 10).forEachIndexed { i, n -> ding(hz(n), h + i * .012, .8, .75) }; thud(h, 98.0, .9); for (i in 0..11) ding(hz(10 + (i * 7) % 9), h + .3 + i * .1, .2 * (1 - i / 14.0), .16, true) }.out(.8)
        Snd.MEDAL -> { val r = step.coerceIn(0, 4); Tape(1.3 + r * .35).apply { val l = listOf(listOf(0, 3, 5), listOf(0, 2, 3, 5), listOf(0, 3, 5, 7, 8), listOf(0, 2, 3, 5, 7, 10), listOf(0, 3, 5, 8, 10, 12, 13, 15))[r]; l.forEachIndexed { i, n -> ding(hz(n), i * .08, .7, .24, r > 1) }; val h = l.size * .08; if (r > 0) pad(listOf(hz(0) / 2, hz(2) / 2, hz(3) / 2), h - .05, .9 + r * .3, .25 + r * .06); ding(hz(l.last()), h, .9, .4 + r * .08, true); if (r > 2) for (i in 0..7) ding(hz(12 + (i * 5) % 8), h + .15 + i * .09, .16, .13, true) }.out(.5 + r * .07) }
        Snd.LEVEL -> Tape(2.2).apply { listOf(0, 0, 0, 3, 5).forEachIndexed { i, n -> ding(hz(n), listOf(0.0, .11, .22, .33, .52)[i], .85, if (i == 4) .7 else .14) }; pad(listOf(261.63, 392.0, 523.25, 659.25), .5, 1.5, .45); for (i in 0..5) ding(hz(10 + i), .62 + i * .06, .22, .2, true) }.out(.7)
        Snd.CARD -> Tape(.5).apply { air(0.0, .2, 700.0, 3200.0, .5, step + 1L); ding(hz(Math.floorMod(step * 2, 9)), .07, .6, .14); ding(hz(Math.floorMod(step * 2, 9) + 5), .1, .16, .12, true) }.out(.34)
        Snd.DRUM -> Tape(2.0).apply { var t = 0.0; var i = 0; while (t < 1.85) { thud(t, if (i % 2 == 0) 92.0 else 104.0, .35 + .65 * t / 1.9); t += .15 - .095 * t / 1.9; i++ }; air(.2, 1.75, 220.0, 2400.0, .3) }.out(.55)
        Snd.YES -> Tape(2.4).apply { thud(0.0, 98.0, .8); listOf(3, 5, 7, 8, 10).forEachIndexed { i, n -> ding(hz(n), i * .05, .8, .55) }; pad(listOf(392.0, 493.88, 587.33, 783.99), 0.0, 2.1, .45); for (i in 0..7) ding(hz(12 + (i * 3) % 7), .35 + i * .1, .18, .15, true) }.out(.72)
        Snd.MEH -> Tape(1.4).apply { ding(hz(4) / 2, 0.0, .8, .4); ding(hz(3) / 2, .16, .7, .5); pad(listOf(220.0, 261.63, 329.63), .05, 1.2, .25) }.out(.42)
        Snd.THROW -> Tape(.45).apply { air(0.0, .42, 420.0, 3600.0, .9) }.out(.36)
        Snd.THUD -> Tape(.32).apply { thud(0.0, 118.0, 1.0); air(0.0, .07, 1500.0, 400.0, .25) }.out(.38)
        Snd.CATCH -> Tape(.5).apply { ding(hz(5), 0.0, .7, .1); ding(hz(8), .07, .9, .16) }.out(.42)
        Snd.REST -> Tape(2.6).apply { ding(hz(0) / 2, 0.0, 1.0, 1.0, true); ding(hz(3) / 2, .35, .6, .8, true); ding(hz(5) / 2, .7, .5, .8, true) }.out(.6)
        Snd.DROP -> Tape(.5).apply { glide(420.0, 1250.0, 0.0, .11, .9); glide(520.0, 1500.0, .13, .1, .5) }.out(.42)
        Snd.COIN -> Tape(.8).apply { ding(1318.5, 0.0, .7, .05, true); ding(1760.0, .07, 1.0, .2, true) }.out(.36)
        Snd.ON -> Tape(.16).apply { ding(hz(5), 0.0, .7, .025); ding(hz(8), .045, .8, .035) }.out(.24)
        Snd.OFF -> Tape(.16).apply { ding(hz(8), 0.0, .7, .025); ding(hz(5), .045, .8, .035) }.out(.22)
        Snd.BACK -> Tape(.4).apply { ding(hz(7), 0.0, .7, .06); ding(hz(5), .07, .7, .06); ding(hz(3), .14, .8, .09) }.out(.34)
        Snd.GO -> Tape(.7).apply { ding(hz(3), 0.0, .7, .06); ding(hz(3), .14, .7, .06); ding(hz(8), .28, 1.0, .14) }.out(.42)
        Snd.IN -> Tape(4.0).apply { pad(listOf(196.0, 293.66, 392.0), 0.0, 4.0, .8); air(0.0, 3.8, 250.0, 1100.0, .22) }.out(.3)
        Snd.OUT -> Tape(6.0).apply { pad(listOf(174.61, 261.63, 349.23), 0.0, 6.0, .8); air(0.0, 5.6, 1000.0, 220.0, .22) }.out(.28)
        Snd.BEEP -> if (step <= 0) Tape(1.2).apply { ding(hz(10), 0.0, 1.0, .35, true); ding(hz(5), 0.0, .7, .3) }.out(.6) else Tape(.3).apply { ding(hz(5), 0.0, 1.0, .06) }.out(.42)
        Snd.OPEN -> Tape(1.7).apply { air(0.0, .35, 900.0, 3800.0, .5); listOf(0, 3, 5, 7, 10).forEachIndexed { i, n -> ding(hz(n), .22 + i * .1, .6, .3, true) } }.out(.46)
        Snd.HIT -> Tape(.4).apply { thud(0.0, 150.0, 1.0); air(0.0, .12, 2600.0, 500.0, .8); ding(hz(2 + min(step, 8)), .03, .35, .08) }.out(.46)
        // the animals: a purr is a slow flutter of a low hum, a bark falls quickly in pitch, a meow rises and sinks
        Snd.PURR -> Tape(1.5).apply { val r = java.util.Random(3); for (i in a.indices) { val t = i / RATE.toDouble(); val wave = .5 + .5 * sin(2 * PI * 25.0 * t); val env = sin(PI * t / 1.5).pow(.6) * (.65 + .35 * sin(2 * PI * 1.35 * t)); a[i] = ((sin(2 * PI * 92.0 * t) + .5 * sin(2 * PI * 184.0 * t) + .28 * (r.nextDouble() * 2 - 1)) * wave.pow(2) * env).toFloat() } }.out(.4)
        Snd.WOOF -> Tape(.42).apply { voice(.0, .16, 330.0, 170.0, 1.0); air(0.0, .1, 1500.0, 500.0, .5); if (step % 2 == 1) voice(.21, .15, 300.0, 160.0, .8) }.out(.44)
        // a rocket: rolling noise that swells, a hum under it, and it fades as it leaves
        Snd.ROAR -> Tape(5.6).apply { val r = java.util.Random(11); var b = 0.0; var c = 0.0; for (i in a.indices) { val t = i / RATE.toDouble(); val env = min(1.0, t / .35) * exp(-max(0.0, t - 2.4) / 1.3); b += (r.nextDouble() * 2 - 1 - b) * .035; c += (r.nextDouble() * 2 - 1 - c) * .16; a[i] = ((b * 5.2 * (.75 + .25 * sin(2 * PI * 7.3 * t)) + c * .9 + .32 * sin(2 * PI * 43 * t)) * env).toFloat() } }.out(.62)
        Snd.CLUNK -> Tape(1.3).apply { thud(0.0, 120.0, 1.0); air(.02, .5, 3000.0, 300.0, .8); ding(hz(5), .18, .5, .2, true); ding(hz(8), .30, .6, .3, true) }.out(.52)
        Snd.LAND -> Tape(3.0).apply { thud(0.0, 90.0, 1.0); air(.0, .9, 900.0, 160.0, .6); listOf(0, 3, 5, 8, 10, 13).forEachIndexed { i, n -> ding(hz(n), .5 + i * .11, .7, .6, true) }; pad(listOf(hz(0) / 2, hz(3) / 2, hz(5) / 2), .5, 2.4, .35) }.out(.6)
        Snd.MEOW -> Tape(.62).apply { voice(0.0, .24, 520.0, 760.0, .8); voice(.22, .34, 760.0, 470.0, 1.0) }.out(.34) } }

package com.lifetracker.app.ui

import android.media.*
import com.lifetracker.app.engine.*

/** Plays the few sounds of the app. They follow the phone: silent mode and vibrate keep them quiet, and music goes on. */
object Sound { /** Set from Settings. Calm editions never make a sound. */ @Volatile var on = false; set(v) { if (v && !field && !warm) { warm = true; ringer.ready(Ringer.AHEAD) }; field = v }
    /** From 0 to 1. */ @Volatile var loud = .7f; /** What was asked for, also while it is off. For tests. */ @Volatile var last: Pair<Snd, Int>? = null; private var warm = false
    val ringer = Ringer(Tones::make) { a -> val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Tones.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(a.size * 2).build()
        try { t.write(a, 0, a.size); t.setVolume(loud); t.play(); Thread.sleep(a.size * 1000L / Tones.RATE + 60) } finally { t.release() } }
    fun of(s: Snd, step: Int = 0) { last = s to step; if (on) ringer.start(s, step) }
    private var steps = 0; private var at = 0L
    /** Values logged one after the other climb the scale. After a pause it starts at the bottom again. */
    fun step() { val n = System.nanoTime(); steps = if (n - at > 45_000_000_000) 0 else steps + 1; at = n; of(Snd.STEP, minOf(steps, 14)) } }

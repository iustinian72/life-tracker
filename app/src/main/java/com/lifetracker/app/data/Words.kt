package com.lifetracker.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.lifetracker.app.engine.Lang

/** Loads the chosen language. Cheap to call again: it only works when the choice changed. */
object Words { private var now = ""; /** Changes with the language, so everything on screen is written again. */ val turn = mutableIntStateOf(0)
    @Synchronized fun ready(c: Context) { val want = c.getSharedPreferences("app", Context.MODE_PRIVATE).getString("ui.lang", "")!!.ifEmpty { "en" }; Lang.name = c.getSharedPreferences("app", Context.MODE_PRIVATE).getString("ui.name", "")!!; c.getSharedPreferences("app", Context.MODE_PRIVATE).getString("ui.coin", "").let { if (com.lifetracker.app.engine.Coins.use(it)) turn.intValue++ }; if (want == now) return
        if (want == "ro") runCatching { Lang.load(c.assets.open("ro.json").bufferedReader().readText()) }.onFailure { Lang.off() } else Lang.off(); if (c.getSharedPreferences("app", Context.MODE_PRIVATE).getString("ui.langlog", "") == "1") Lang.missing = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap()); now = want; turn.intValue++ } }

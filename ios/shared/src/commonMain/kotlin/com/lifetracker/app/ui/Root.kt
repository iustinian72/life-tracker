package com.lifetracker.app.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.*
import com.lifetracker.app.os.*

/** The app and what surrounds it: theme, motion, the lock, and what happens when it comes and goes. */
class Shell { val store: Store; var open by mutableStateOf(""); internal var shut by mutableStateOf(true); private var left = 0L
    init { Words.ready(); store = Store(); shut = store.pref("lock") == "1" }
    fun came() { Front.on = true; if (left > 0 && Native.uptime() - left > 30_000 && store.pref("lock") == "1") shut = true; store.tick(); store.phoneSync(); store.plan() }
    fun went() { Front.on = false; left = Native.uptime(); store.flush() } }

@Composable fun Root(s: Shell) { val st = s.store; val motion = st.pref("motion").ifEmpty { "full" }; val mode = st.pref("theme").ifEmpty { "system" }; val scheme = schemeOf(st.pref("scheme"), st.today); val hush = st.pref("buzz") == "0"; val real = LocalHapticFeedback.current; @Suppress("UNUSED_VARIABLE") val dark = isSystemInDarkTheme()
    LifeTheme(mode, st.pref("accent"), st.pref("black") == "1", scheme, st.pref("catcol") == "own") { CompositionLocalProvider(LocalCalm provides (motion == "calm"), LocalLite provides (motion == "light"), LocalFx provides (if (st.pref("fx") == "0") Fx.NONE else scheme.fx), LocalHapticFeedback provides (if (hush) Hush else real)) { Box(Modifier.fillMaxSize()) { LightBars(false)
        if (s.shut && st.pref("lock") == "1" && Native.canLock()) Locked(st.data.name) { Lock.ask(Os, "Open Life Tracker") { s.shut = false } } else AppRoot(st, s.open) { s.open = "" }
        // a pull from the left edge goes back, as everywhere on an iPhone
        if (Back.l.isNotEmpty()) { var sum = 0f; Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().padding(top = 110.dp).width(16.dp).pointerInput(Unit) { detectHorizontalDragGestures(onDragStart = { sum = 0f }, onDragEnd = { if (sum > 48.dp.toPx()) Back.go() }) { ch, d -> ch.consume(); sum += d } }) } } } } }

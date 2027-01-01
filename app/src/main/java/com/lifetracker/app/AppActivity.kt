package com.lifetracker.app

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.lifetracker.app.data.*
import com.lifetracker.app.ui.*

class Vm(a: Application) : AndroidViewModel(a) { val store = Store(a).also { Store.live = it }; var open by mutableStateOf(""); override fun onCleared() { if (Store.live === store) Store.live = null } }

class AppActivity : ComponentActivity() {
    private val vm: Vm by viewModels()
    /** Phones with little memory or few cores start with lighter effects. Settings can change it. */
    private val weak by lazy { getSystemService(android.app.ActivityManager::class.java).let { m -> val i = android.app.ActivityManager.MemoryInfo(); m.getMemoryInfo(i); m.isLowRamDevice || i.totalMem < 2_600_000_000L || Runtime.getRuntime().availableProcessors() <= 4 && i.totalMem < 3_600_000_000L } }
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); Trouble.watch(this); inFront(this); Words.ready(this); if (b == null) read(intent); Reminder.schedule(this); Cues.schedule(this)
        setContent {
            val motion = vm.store.pref("motion").ifEmpty { if (weak) "light" else "full" }; val mode = modeOf(vm.store.pref("theme"), vm.store.pref("scheme"), vm.store.lite, vm.store.today); val dark = mode == "dark" || mode == "system" && isSystemInDarkTheme()
            /* some themes are deep by day as well, then the clock has to be white */ val deep = dark || !vm.store.lite && schemeOf(vm.store.pref("scheme"), vm.store.today).light.dark
            LaunchedEffect(deep) { val s = if (deep) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0); enableEdgeToEdge(s, s) }
            val lite = vm.store.lite; val dn = androidx.compose.ui.platform.LocalDensity.current
            val eyes = vm.store.pref("eyes") == "1"; androidx.compose.runtime.SideEffect { if (com.lifetracker.app.ui.EYES.value != eyes) com.lifetracker.app.ui.EYES.value = eyes }
            val quiet = androidx.compose.runtime.remember(vm.store.edition, vm.store.today) { if (vm.store.edition == Edition.PICO) com.lifetracker.app.ui.PAPER else if (lite) com.lifetracker.app.ui.hushed(schemeOf("Seasons", vm.store.today)) else null }
            val moon = vm.store.pref(com.lifetracker.app.ui.OUR_MOON) == "1"; androidx.compose.runtime.SideEffect { com.lifetracker.app.ui.MOON_ONLY.value = moon }
            LifeTheme(mode, if (lite) "" else vm.store.pref("accent"), vm.store.pref("black") == "1", quiet ?: schemeOf(vm.store.pref("scheme"), vm.store.today), !lite && vm.store.pref("catcol") == "own", lite) { CompositionLocalProvider(LocalPlain provides lite, LocalEdition provides vm.store.edition, androidx.compose.ui.platform.LocalDensity provides (if (lite) androidx.compose.ui.unit.Density(dn.density, (dn.fontScale * 1.12f).coerceAtMost(maxOf(1.9f, dn.fontScale))) else dn), LocalCalm provides (lite || motion == "calm" || stillPhone()), LocalLite provides (motion == "light"), LocalFx provides (if (lite || vm.store.pref("fx") == "0") Fx.NONE else schemeOf(vm.store.pref("scheme"), vm.store.today).fx)) { val hush = vm.store.pref("buzz") == "0"; val real = androidx.compose.ui.platform.LocalHapticFeedback.current; CompositionLocalProvider(androidx.compose.ui.platform.LocalHapticFeedback provides (if (hush) Hush else real)) { if (shut && vm.store.pref("lock") == "1" && Lock.can(this)) Locked(vm.store.data.name) { Lock.ask(this, "Open Life Tracker") { shut = false } } else AppRoot(vm.store, vm.open) { vm.open = "" } } } }
        }
    }
    /** Closed again after half a minute away, so a quick look at another app costs nothing. */
    private var shut by mutableStateOf(true); private var left = 0L
    override fun onStart() { super.onStart(); if (left > 0 && android.os.SystemClock.elapsedRealtime() - left > 30_000) shut = true; val on = vm.store.pref("lock") == "1"; if (!on) shut = false; if (on) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); read(i) }
    /** True while a file picker or a permission page of another app is in front, which will come back here. */
    private var away = false
    @Deprecated("Still the one call every launch goes through") override fun startActivityForResult(i: Intent, code: Int, o: Bundle?) { away = true; @Suppress("DEPRECATION") super.startActivityForResult(i, code, o) }
    /** A new icon is applied on the way out: Android closes the app when the icon it was opened with goes away. */
    override fun onStop() { super.onStop(); left = android.os.SystemClock.elapsedRealtime(); vm.store.autoBackup(); vm.store.cloudBackup(); Computer.sync(this, vm.store); com.lifetracker.app.engine.Lang.missing?.let { m -> java.io.File(filesDir, "miss.txt").writeText(m.sorted().joinToString("\n")) }; val i = vm.store.pref("icon"); if (i.isNotEmpty() && !away && !isChangingConfigurations) { vm.store.setPref("icon", ""); runCatching { AppIcon.set(this, i) } } }
    private var leftAt = 0L
    override fun onPause() { super.onPause(); leftAt = android.os.SystemClock.elapsedRealtime() }
    override fun onResume() { super.onResume(); inFront(this); away = false; vm.store.back(if (leftAt == 0L) 0 else android.os.SystemClock.elapsedRealtime() - leftAt); vm.store.phoneSync(); Computer.sync(this, vm.store) }
    /** The reminder opens the log; launcher shortcuts name what to add. */
    private fun read(i: Intent?) { i?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString?.take(300)?.let { u -> if (com.lifetracker.app.engine.Invite.read(u) != null) { vm.store.setPref("moon.code", u); vm.open = "page:Moonshot" }; i.data = null }; i?.getStringExtra("go")?.takeIf { it.isNotEmpty() }?.let { vm.open = it; i.removeExtra("go") }; if (i?.getBooleanExtra("log", false) == true) vm.open = "log"; i?.action?.substringAfter("com.lifetracker.app.ADD_", "")?.takeIf { it in setOf("log", "Expense", "Mood", "Water") }?.let { vm.open = it } }
}

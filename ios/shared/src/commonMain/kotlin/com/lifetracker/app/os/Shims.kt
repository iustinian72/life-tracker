package com.lifetracker.app.os

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.*
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*

// Small stand-ins with the names the shared screens use on Android, so the same files compile for the iPhone.

class Uri(val bytes: ByteArray? = null, val saveAs: String? = null)
class In(private val b: ByteArray) { fun readBytes() = b; fun <T> use(f: (In) -> T) = f(this) }
class Out(private val name: String) { fun write(b: ByteArray) = Native.shareFile(name, b); fun <T> use(f: (Out) -> T) = f(this) }
class Content { fun openInputStream(u: Uri): In? = u.bytes?.let(::In); fun openOutputStream(u: Uri, @Suppress("UNUSED_PARAMETER") mode: String): Out? = u.saveAs?.let(::Out); }
/** Something to hand to another app. */
class Intent(val file: String? = null, val bytes: ByteArray? = null, val text: String? = null)
class Text(private val s: String) { fun bufferedReader() = this; fun readText() = s }
class Assets { fun open(name: String) = Text(Native.asset(name)) }
object Os { val contentResolver = Content(); val assets = Assets(); fun startActivity(i: Intent) { if (i.text != null) Native.shareText(i.text) else if (i.file != null && i.bytes != null) Native.shareFile(i.file, i.bytes) } }
val LocalContext = staticCompositionLocalOf { Os }

object ActivityResultContracts { class OpenDocument; class OpenDocumentTree; class CreateDocument(@Suppress("UNUSED_PARAMETER") mime: String); class RequestPermission }
class Launcher<T>(val launch: (T) -> Unit)
@Composable fun rememberLauncherForActivityResult(@Suppress("UNUSED_PARAMETER") c: ActivityResultContracts.OpenDocument, done: (Uri?) -> Unit): Launcher<Array<String>> { val d by rememberUpdatedState(done); return remember { Launcher { Native.pickFile { b -> d(b?.let { Uri(it) }) } } } }
/** On an iPhone a file is saved from the share page, so the name is all that is needed here. */
@Composable fun rememberLauncherForActivityResult(@Suppress("UNUSED_PARAMETER") c: ActivityResultContracts.CreateDocument, done: (Uri?) -> Unit): Launcher<String> { val d by rememberUpdatedState(done); return remember { Launcher { n -> d(Uri(saveAs = n)) } } }
@Composable fun rememberLauncherForActivityResult(@Suppress("UNUSED_PARAMETER") c: ActivityResultContracts.OpenDocumentTree, done: (Uri?) -> Unit): Launcher<Uri?> { val d by rememberUpdatedState(done); return remember { Launcher { d(null) } } }
@Composable fun rememberLauncherForActivityResult(@Suppress("UNUSED_PARAMETER") c: ActivityResultContracts.RequestPermission, done: (Boolean) -> Unit): Launcher<String> { val d by rememberUpdatedState(done); return remember { Launcher { Native.askNotes { d(it) } } } }

/** Pages that want the way back. The newest one gets it, from the back swipe at the left edge. */
object Back { val l = mutableStateListOf<() -> Unit>(); fun go(): Boolean { val f = l.lastOrNull() ?: return false; f(); return true } }
@Composable fun BackHandler(on: Boolean = true, f: () -> Unit) { val now by rememberUpdatedState(f); if (on) DisposableEffect(Unit) { val x = { now() }; Back.l += x; onDispose { Back.l -= x } } }

/** Changes when the app comes to the front or leaves it. */
object Front { var on by mutableStateOf(true) }
class Resumed { class End(val f: () -> Unit); fun onPauseOrDispose(f: () -> Unit) = End(f) }
@Composable fun LifecycleResumeEffect(k: Any?, f: Resumed.() -> Resumed.End) { val on = Front.on; DisposableEffect(k, on) { val e = if (on) Resumed().f() else null; onDispose { e?.f?.invoke() } } }

class ScreenSize(val screenHeightDp: Int, val screenWidthDp: Int)
object LocalConfiguration { val current: ScreenSize @Composable get() { val s = LocalWindowInfo.current.containerSize; val d = LocalDensity.current; return with(d) { ScreenSize(s.height.toDp().value.toInt(), s.width.toDp().value.toInt()) } } }
object SystemClock { fun uptimeMillis() = Native.uptime(); fun elapsedRealtime() = Native.uptime() }

/** Daily notifications. An iPhone can't work one out in the background, so the next two weeks are planned each time the app is used. */
object Reminder { const val USUAL = 1260
    fun minutes(@Suppress("UNUSED_PARAMETER") c: Os) = Native.get("reminder")?.toIntOrNull() ?: -1
    fun set(@Suppress("UNUSED_PARAMETER") c: Os, m: Int) { Native.set("reminder", "$m"); Store.live?.plan() }
    fun allowed(@Suppress("UNUSED_PARAMETER") c: Os) = Native.get("notesok") == "1"
    fun off(@Suppress("UNUSED_PARAMETER") c: Os): Set<String> = (Native.get("notesoff") ?: "").split(",").filter { it.isNotEmpty() }.toSet()
    fun setOff(@Suppress("UNUSED_PARAMETER") c: Os, s: Set<String>) { Native.set("notesoff", s.joinToString(",")); Store.live?.plan() } }
/** The running timer has no notification on the iPhone; the pill inside the app shows it. */
object Lock { fun can(@Suppress("UNUSED_PARAMETER") c: Os) = Native.canLock(); fun ask(@Suppress("UNUSED_PARAMETER") a: Os, title: String, yes: () -> Unit) = Native.askLock(tr(title)) { if (it) yes() } }

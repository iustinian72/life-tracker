package com.lifetracker.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.os.*

// The iPhone's version of the Android file with the same name.

private var nights = 0
/** White clock and battery while a dark or coloured screen is open. */
@Composable fun LightBars(on: Boolean = true) { val dark = pal.dark; fun set() = Native.bars(nights > 0 || dark)
    DisposableEffect(dark, on) { if (on) nights++; set(); onDispose { if (on) nights--; set() } } }

typealias Pic = ImageBitmap
fun ImageBitmap.pic(): Pic = this
fun ImageBitmap.asImageBitmap() = this
fun shareText(@Suppress("UNUSED_PARAMETER") c: Os, text: String, @Suppress("UNUSED_PARAMETER") title: String) = Native.shareText(text)
fun shade(@Suppress("UNUSED_PARAMETER") c: Os, @Suppress("UNUSED_PARAMETER") k: Clock?, @Suppress("UNUSED_PARAMETER") from: Long) {}

/** Connects steps and sleep. The same card is used in the setup and while waiting. */
@Composable fun AskPhone(store: Store, say: (String) -> Unit) { var ok by remember { mutableStateOf(store.phoneOn) }
    if (Native.health) AskCard(Icons.AutoMirrored.Rounded.DirectionsWalk, Cat.HEALTH.c, "Steps and sleep", if (ok) "Connected. They fill in by themselves when your phone has them." else "Let the app read them from Apple Health, so you type less. Only these two, and they never leave the phone.", ok, "Connect") { Native.askHealth(false) { g -> if (g) { store.setPref("hc", "1"); ok = true; store.phoneSync() } else say("Not connected. You can do it later in Settings") } } }
@Composable fun LockToggle(ctx: Ctx) = Panel { Toggle("Lock the app", ctx.store.pref("lock") == "1", sub = "Face ID, Touch ID or your passcode opens it", icon = Icons.Rounded.Fingerprint) { on -> if (!Native.canLock()) ctx.say("Set a passcode on your phone first") else Native.askLock(tr(if (on) "Turn the lock on" else "Turn the lock off")) { if (it) ctx.store.setPref("lock", if (on) "1" else "") } } }

class AirGate(val has: Boolean, val ready: Boolean, val why: String, val button: String, val unlock: () -> Unit)
@Composable fun rememberAirGate(blocked: Boolean, @Suppress("UNUSED_PARAMETER") say: (String) -> Unit): AirGate { val asked = Native.get("air") == "1"; var woke by remember { mutableStateOf(asked) }; LaunchedEffect(woke, blocked) { if (woke && !blocked) Versus.wake() }
    return AirGate(true, woke && Versus.ready == true && !blocked, if (!woke) "Phones find each other over Bluetooth, only while this page is open." else if (Versus.refused) "Life Tracker may not use Bluetooth yet. Allow it in Settings." else if (Versus.ready == null) "Getting ready" else "Bluetooth is off.", if (!woke) "Allow" else "Open Settings") { if (!woke) { Native.set("air", "1"); woke = true } else Native.openSettings() } }
fun awake(on: Boolean) = Native.awake(on)
fun openAir(me: Side) = Versus.open(me)

/** What each iPhone version brought, newest first. */
val NEWS: List<Pair<String, List<News>>> by lazy { listOf("1.0" to listOf(News(Icons.Rounded.RocketLaunch, Cat.HEALTH, "Life Tracker on iPhone", "Everything from the Android app, with Apple Health and Face ID."), News(Icons.Rounded.Bolt, Cat.MOOD, "Versus with a code", "Type a friend's six digits and battle over Bluetooth, iPhone or Android."))) }

package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.os.*
import kotlinx.coroutines.*
import org.jetbrains.compose.resources.painterResource

/** What an iPhone can fill in by itself: Apple Health, and a StayFree file for screen time, which Apple gives to no app. */
@Composable fun SensorsScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; val scope = rememberCoroutineScope(); val early = ctx.today < LOCK; var pend by remember { mutableStateOf<Map<Int, Int>?>(null) }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) scope.launch { runCatching { withContext(Dispatchers.Default) { val b = c.contentResolver.openInputStream(u)!!.use { it.readBytes() }; require(!(b.size > 1 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte())) { "That is an Excel file. Choose CSV when you export from StayFree." }; stayFree(b.decodeToString()) } }.fold({ pend = it }, { ctx.say(it.message ?: "That file could not be read") }) } }
    fun check() { if (st.demo) ctx.say("Turn sample data off first") else st.phoneSync { n -> ctx.say(if (n < 0) "Something didn't answer. Check the permissions" else if (early) "Connected. Values fill in from 1 January 2027" else if (n == 0) "Everything is up to date" else "$n ${if (n == 1) "day" else "days"} updated") } }
    fun join(on: Boolean, key: String, food: Boolean) { if (!on) { st.setPref(key, ""); ctx.say("Disconnected. Values already filled in stay") } else if (!Native.health) ctx.say("This phone has no Apple Health") else Native.askHealth(food) { ok -> if (ok) { st.setPref(key, "1"); check() } else ctx.say("Apple Health could not be opened") } }
    PageList("Sensors") { item { Txt("Connected sources fill in blank fields. A value you type always wins." + if (early) " Filling in starts on 1 January 2027." else "", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        item { Panel { Toggle("Steps and sleep", st.phoneOn, Cat.HEALTH.c, sub = "From Apple Health, your iPhone and Apple Watch", icon = Icons.AutoMirrored.Rounded.DirectionsWalk) { join(it, "hc", false) } } }
        item { Panel { Toggle("Food from MyNetDiary", st.foodOn, Cat.NUTR.c, sub = "Calories, protein, carbs, fats and water, through Apple Health", icon = Icons.Rounded.Restaurant) { join(it, "hcFood", true) }; Spacer(Modifier.height(8.dp)); Txt("First let MyNetDiary write to Apple Health, in its own settings.", T.small, pal.dim) } }
        item { Panel { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.PhoneAndroid, Cat.SCREEN.mark, 42.dp); Column(Modifier.padding(start = 12.dp)) { Txt("Screen time", T.h3); Txt("Apple doesn't let apps read it. Slide it in yourself, or bring older days from Android with a StayFree CSV file.", T.small, pal.dim) } }; Spacer(Modifier.height(12.dp)); BigButton("Import a StayFree file", pal.sunk, pal.ink, icon = Icons.Rounded.FileOpen) { if (st.demo) ctx.say("Turn sample data off first") else if (early) ctx.say("Import opens on 1 January 2027") else file.launch(arrayOf("*/*")) } } }
        if (st.phoneOn || st.foodOn) item { Panel { if (st.pref("hcErr") == "1") Txt("Apple Health didn't answer. Check its permissions.", T.small, tone(1).text) else Txt("Nothing coming in? Open Settings, Health, Data Access, Life Tracker, and allow every line.", T.small, pal.dim); Spacer(Modifier.height(8.dp)); BigButton("Check now", pal.sunk, pal.ink, icon = Icons.Rounded.Sync) { check() } } } }
    pend?.let { m -> val use = m.filterKeys { it in ctx.data.start..ctx.today }; val k = use.keys.sorted(); if (k.isEmpty()) Ask("No matching days", "The file has ${m.size} days, but none since tracking began on ${Fmt.date(ctx.data.start)}.", "OK", false, { pend = null }) { pend = null }
        else Ask("Add this screen time?", "${k.size} ${if (k.size == 1) "day" else "days"} from ${Fmt.date(k.first())} to ${Fmt.date(k.last())}, ${Fmt.dur(use.values.average() / 60)} a day on average. Values you typed stay.", "Add", false, { pend = null }) { pend = null; val n = st.fillPhone(use); ctx.say("$n ${if (n == 1) "day" else "days"} updated") } } }

@Composable fun IconArt(i: Ico, size: androidx.compose.ui.unit.Dp, m: Modifier = Modifier) = Box(m.size(size).clip(CircleShape).background(i.bg), Alignment.Center) { Image(painterResource(i.art), null, Modifier.requiredSize(size * 1.5f)) }
/** Seven designs, four colourings each. */
@Composable fun IconScreen() { val ctx = LocalCtx.current; val c = LocalContext.current; var seen by remember { mutableIntStateOf(0) }; LifecycleResumeEffect(Unit) { seen++; onPauseOrDispose {} }; val real = remember(seen, ctx.store.pref("icon")) { AppIcon.now(c) }; val now = ctx.store.pref("icon").ifEmpty { real }
    PageList("App icon") { item { Txt("Tap one to use it. Your iPhone changes it at once.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        ICONS.groupBy { it.design }.forEach { (d, l) -> item(key = d) { Panel(pad = 14.dp, rise = false) { Txt(d, T.h3, pal.dim, Modifier.padding(start = 4.dp, bottom = 10.dp)); Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { l.forEach { i -> val on = i.alias == now
            Column(Modifier.weight(1f).tap(R20, give = .9f) { if (!on) { ctx.store.mark("icon"); AppIcon.set(c, i.alias); ctx.store.setPref("icon", ""); seen++ } }.semantics { selected = on; role = Role.RadioButton; spoken = "$d, ${i.look}" }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).border(3.dp, if (on) pal.go else Color.Transparent, CircleShape), Alignment.Center) { IconArt(i, 60.dp) }; Txt(i.look, T.tiny, if (on) pal.go else pal.dim, max = 1) } } } } } } } }

/** Widgets need a part written in Swift, which comes after 1.0. */
@Composable fun WidgetsScreen() { PageList("Widgets") { item { Empty("Widgets for iPhone come in a later version.") } } }

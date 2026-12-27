package com.lifetracker.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*

/** Everything the app can read by itself, in one place. */
@Composable fun SensorsScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; val scope = rememberCoroutineScope(); val early = ctx.today < LOCK; var pend by remember { mutableStateOf<Map<Int, Int>?>(null) }; var asked by remember { mutableStateOf(false) }; var all by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) { if (asked) { asked = false; if (Usage.allowed(c)) { st.setPref("usage", "1"); st.phoneSync(); ctx.say("Screen time connected") } }; onPauseOrDispose {} }
    val food = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { g -> if (g.any { it in Phone.FOOD }) { st.setPref("hcFood", "1"); st.phoneSync(); ctx.say("Food connected") } else ctx.say("Not connected. Android may ask you to allow it in Health Connect") }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) scope.launch { runCatching { withContext(Dispatchers.IO) { val b = c.contentResolver.openInputStream(u)!!.use { it.readBytes() }; require(!(b.size > 1 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte())) { "That is an Excel file. Choose CSV when you export from StayFree." }; stayFree(b.decodeToString()) } }.fold({ pend = it }, { ctx.say(it.message ?: "That file could not be read") }) } }
    fun check() { if (st.demo) ctx.say("Turn sample data off first") else st.phoneSync { n -> ctx.say(if (n < 0) "Something didn't answer. Check the permissions" else if (early) "Connected. Values fill in from 1 January 2027" else if (n == 0) "Everything is up to date" else "$n ${if (n == 1) "day" else "days"} updated") } }
    PageList("Sensors") { item { Txt("Connected sources fill in blank fields. A value you type always wins." + if (early) " Filling in starts on 1 January 2027." else "", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        item { val hc = remember { Phone.state(c) }; Panel { Toggle("Food from MyNetDiary", st.foodOn, Cat.NUTR.c, sub = "Calories, protein, carbs and fats, through Health Connect. Water too, if an app saves it there.", icon = Icons.Rounded.Restaurant) { on -> if (!on) { st.setPref("hcFood", ""); ctx.say("Disconnected. Values already filled in stay") } else if (hc == Phone.State.NONE) ctx.say("This phone doesn't support Health Connect") else runCatching { if (hc == Phone.State.INSTALL) c.startActivity(Phone.installIntent()) else food.launch(Phone.FOOD) }.onFailure { ctx.say("Health Connect could not be opened") } }
            Spacer(Modifier.height(8.dp)); Txt("First, in MyNetDiary: App Settings, Apps & Devices, Health Connect, and let it write your food.", T.small, pal.dim) } }
        item { Panel { Toggle("Phone screen time", st.usageOn, Cat.SCREEN.c, sub = if (st.usageOn && st.pref("usageErr") == "1") "Usage access is off. Switch this off and on again." else "From Android's own usage log, so your StayFree app isn't needed for it. Totals can differ a little from StayFree.", icon = Icons.Rounded.PhoneAndroid) { on -> if (!on) { st.setPref("usage", ""); ctx.say("Disconnected. Values already filled in stay") } else if (Usage.allowed(c)) { st.setPref("usage", "1"); st.phoneSync() } else { asked = true; runCatching { Usage.open(c) }.onFailure { ctx.say("Open Android settings and look for Usage access") } } }
            val apps = st.apps.entries.filter { it.value >= 60000 }.sortedByDescending { it.value }; if (st.usageOn && apps.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Txt("Last 7 days. Switch off apps that aren't leisure, such as the ones you study with.", T.small, pal.dim)
                (if (all) apps else apps.take(5)).forEach { (k, ms) -> val on = k !in st.usageOff; val n = remember(k) { Usage.name(c, k) }; Toggle(n, on, Cat.SCREEN.c, sub = Fmt.dur(ms / 3600000.0), icon = null) { v -> st.setPref("usageOff", (if (v) st.usageOff - k else st.usageOff + k).joinToString(",")); st.phoneSync() } }
                if (apps.size > 5) Pill(if (all) "Show fewer" else "Show all ${apps.size}", icon = null, m = Modifier.fillMaxWidth()) { all = !all } }
            Spacer(Modifier.height(12.dp)); BigButton("Import a StayFree file", pal.sunk, pal.ink, icon = Icons.Rounded.FileOpen) { if (st.demo) ctx.say("Turn sample data off first") else if (early) ctx.say("Import opens on 1 January 2027") else runCatching { file.launch(arrayOf("*/*")) } }; Spacer(Modifier.height(6.dp)); Txt("StayFree can't share data with other apps directly. Export your usage history there as CSV and choose the file here to add older days.", T.small, pal.dim) } }
        item { if (st.phoneOn) Panel { Toggle("Steps and sleep", true, Cat.HEALTH.c, sub = "Through Health Connect", icon = Icons.AutoMirrored.Rounded.DirectionsWalk) { st.setPref("hc", ""); ctx.say("Disconnected. Values already filled in stay") } } else AskPhone(st) { ctx.say(it) } }
        if (st.phoneOn || st.foodOn || st.usageOn) item { Panel { if (st.pref("hcErr") == "1") Txt("Health Connect didn't answer. Check its permissions.", T.small, tone(1).text) else st.pref("hcAt").toLongOrNull()?.let { Txt("Last checked " + android.text.format.DateFormat.format("dd/MM, HH:mm", it), T.small, pal.dim) }; Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) { BigButton("Check now", pal.sunk, pal.ink, Modifier.weight(1f), Icons.Rounded.Sync) { check() }; if (st.phoneOn || st.foodOn) BigButton("Permissions", pal.sunk, pal.ink, Modifier.weight(1f), Icons.Rounded.Tune) { runCatching { c.startActivity(Phone.manageIntent()) }.onFailure { ctx.say("Health Connect could not be opened") } } } } } }
    pend?.let { m -> val use = m.filterKeys { it in ctx.data.start..ctx.today }; val k = use.keys.sorted(); if (k.isEmpty()) Ask("No matching days", "The file has ${m.size} days, but none since tracking began on ${Fmt.date(ctx.data.start)}.", "OK", false, { pend = null }) { pend = null }
        else Ask("Add this screen time?", "${k.size} ${if (k.size == 1) "day" else "days"} from ${Fmt.date(k.first())} to ${Fmt.date(k.last())}, ${Fmt.dur(use.values.average() / 60)} a day on average. Values you typed stay.", "Add", false, { pend = null }) { pend = null; val n = st.fillPhone(use); ctx.say("$n ${if (n == 1) "day" else "days"} updated") } } }

@Composable fun IconArt(i: Ico, size: androidx.compose.ui.unit.Dp, m: Modifier = Modifier) = Box(m.size(size).clip(CircleShape).background(i.bg), Alignment.Center) { Image(painterResource(i.art), null, Modifier.requiredSize(size * 1.5f)) }
/** Seven designs, four colourings each. */
@Composable fun IconScreen() { val ctx = LocalCtx.current; val c = LocalContext.current; var seen by remember { mutableIntStateOf(0) }; LifecycleResumeEffect(Unit) { seen++; onPauseOrDispose {} }; val real = remember(seen, ctx.store.pref("icon")) { AppIcon.now(c) }; val now = ctx.store.pref("icon").ifEmpty { real }
    PageList("App icon") { item { Txt("Tap one to use it. It changes when you leave the app and can take a few seconds. On some phones you have to place it on the home screen again.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        ICONS.groupBy { it.design }.forEach { (d, l) -> item(key = d) { Panel(pad = 14.dp, rise = false) { Txt(d, T.h3, pal.dim, Modifier.padding(start = 4.dp, bottom = 10.dp)); Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { l.forEach { i -> val on = i.alias == now
            Column(Modifier.weight(1f).tap(R20, give = .9f) { if (!on) { ctx.store.setPref("icon", if (i.alias == real) "" else i.alias); if (i.alias != real) ctx.store.mark("icon"); if (i.alias != real) ctx.say("Your new icon appears when you leave the app") } }.semantics { selected = on; role = Role.RadioButton; spoken = "$d, ${i.look}" }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).border(3.dp, if (on) pal.go else Color.Transparent, CircleShape), Alignment.Center) { IconArt(i, 60.dp) }; Txt(i.look, T.tiny, if (on) pal.go else pal.dim, max = 1) } } } } } } } }

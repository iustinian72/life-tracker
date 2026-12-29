package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

// ---------- what phone time is made of ----------
val AppKind.color get() = when (this) { AppKind.SOCIAL -> Color(0xFFE0407E); AppKind.VIDEO -> Color(0xFF2F7DEB); AppKind.GAMES -> Color(0xFFD46E00); AppKind.CHAT -> Color(0xFF0E9F6E); AppKind.WEB -> Color(0xFF8B5CF6); AppKind.MUSIC -> Color(0xFF0891B2); AppKind.WORK -> Color(0xFFB8860B); AppKind.OTHER -> Color(0xFF7A8794) }
val AppKind.icon: ImageVector get() = when (this) { AppKind.SOCIAL -> Icons.Rounded.Groups; AppKind.VIDEO -> Icons.Rounded.SmartDisplay; AppKind.GAMES -> Icons.Rounded.SportsEsports; AppKind.CHAT -> Icons.Rounded.Forum; AppKind.WEB -> Icons.Rounded.Language; AppKind.MUSIC -> Icons.Rounded.Headphones; AppKind.WORK -> Icons.Rounded.School; AppKind.OTHER -> Icons.Rounded.Apps }
private fun hm(sec: Double) = if (sec in 1.0..59.0) "under 1 min" else Fmt.dur(sec / 3600)
private val NAMES = mapOf("com.instagram.android" to "Instagram", "com.zhiliaoapp.musically" to "TikTok", "com.google.android.youtube" to "YouTube", "com.whatsapp" to "WhatsApp", "com.android.chrome" to "Chrome", "com.supercell.clashroyale" to "Clash Royale", "com.spotify.music" to "Spotify", "com.google.android.apps.classroom" to "Classroom", "com.duolingo" to "Duolingo")

/** The app's own icon, or a coloured circle with its kind when it is gone from the phone. */
@Composable private fun AppArt(app: String, kind: AppKind, size: Dp = 40.dp) { val c = LocalContext.current; var art by remember(app) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(app) { art = withContext(Dispatchers.IO) { runCatching { c.packageManager.getApplicationIcon(app).toBitmap(120, 120).asImageBitmap() }.getOrNull() } }
    val a = art; if (a != null) Image(a, null, Modifier.size(size).clip(RoundedCorner)) else Box(Modifier.size(size).clip(CircleShape).background(kind.color), Alignment.Center) { Icon(kind.icon, null, Modifier.size(size * .55f), tint = Color.White) } }
private val RoundedCorner = androidx.compose.foundation.shape.RoundedCornerShape(11.dp)

private class Phone0(val days: Map<Int, PhoneUse>, val kind: (String) -> AppKind, val name: (String) -> String)
@Composable private fun phoneNow(ctx: Ctx): Phone0? { val st = ctx.store; val c = LocalContext.current; LaunchedEffect(st.demo) { st.openUse() }; val own = st.usageKinds; val said = remember { HashMap<String, AppKind>() }; val names = remember { HashMap<String, String>() }
    val m = if (st.demo) remember(ctx.today) { phoneSample(ctx.today) } else st.phoneUse ?: return null
    return Phone0(m, { a -> own[a] ?: said.getOrPut(a) { appKind(a, Usage.declared(c, a)) } }, { a -> names.getOrPut(a) { Usage.name(c, a).let { n -> if (n == a) NAMES[a] ?: a.substringAfterLast('.').replaceFirstChar { it.uppercase() } else n } } }) }

/** On the Screen page: the week in one bar, and the way in. */
@Composable fun PhoneTeaser(ctx: Ctx) { val p = phoneNow(ctx) ?: return; val on = ctx.store.usageOn || ctx.store.demo; val go = { ctx.nav.go(Page.Sub("Phone time")) }
    val s = remember(p.days, ctx.store.usageOff, ctx.store.usageKinds) { phoneSum(p.days.filterKeys { it > ctx.today - 7 }.values.map { it.without(ctx.store.usageOff) }, p.kind) }
    Panel(onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.DonutLarge, Cat.SCREEN.mark, 44.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("What phone time is made of", T.h2); Txt(if (!on) "App by app, hour by hour. Connect it once." else if (s == null) "Fills in as you use your phone." else "${hm(s.total)} a day this week", T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }
        if (on && s != null && s.total > 0) { Row(Modifier.fillMaxWidth().padding(top = 12.dp).height(22.dp).clip(R16), Arrangement.spacedBy(2.dp)) { s.kinds.forEach { (k, v) -> Box(Modifier.weight((v / s.total).toFloat().coerceAtLeast(.008f)).fillMaxHeight().background(k.color)) } }; Legend(s.kinds.take(3).map { (k, _) -> k.label to k.color }) } } }

@OptIn(ExperimentalLayoutApi::class) @Composable fun PhoneTimeScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; val p = phoneNow(ctx); val t = ctx.today; var span by rememberSaveable { mutableIntStateOf(7) }; var day by rememberSaveable { mutableIntStateOf(0) }; var hot by remember { mutableStateOf<AppKind?>(null) }; var all by rememberSaveable { mutableStateOf(false) }; var open by remember { mutableStateOf<String?>(null) }; var wipe by remember { mutableStateOf(false) }; val off = st.usageOff; val kinds = st.usageKinds
    LaunchedEffect(Unit) { if (st.usageOn) st.phoneSync() }
    if (!st.usageOn && !st.demo) { PageList("Phone time") { item { Panel(color = Cat.SCREEN.c, on = Color.White) { Icon(Icons.Rounded.DonutLarge, null, Modifier.pop().size(46.dp)); Txt("Where does it all go?", T.h1, m = Modifier.padding(top = 8.dp)); Txt("See which apps your phone time goes to, at what hours, and how often you pick the phone up. Android already keeps count. You only have to let the app read it.", T.body, m = Modifier.padding(top = 6.dp)); Spacer(Modifier.height(14.dp)); BigButton("Connect", Color.White, Cat.SCREEN.c, icon = Icons.Rounded.Link) { ctx.nav.go(Page.Sub("Sensors")) } } }; item { Note("It stays on this phone. The list of apps is never synced and never put into a backup.") } }; return }
    if (p == null) { PageList("Phone time") {}; return }
    val days = remember(p.days, off) { p.days.mapValues { it.value.without(off) } }; val one = day.takeIf { it in days }; val range = if (one != null) one..one else if (span == 1) t..t else t - span + 1..t
    val now = remember(days, kinds, range) { phoneSum(days.filterKeys { it in range }.values, p.kind) }; val was = remember(days, kinds, range) { val n = range.last - range.first + 1; days.filterKeys { it in range.first - n until range.first }.values.takeIf { it.size >= max(1, n - 2) }?.let { phoneSum(it, p.kind) } }
    PageList("Phone time") {
        item { Tabs(listOf(1, 7, 28), if (one == null) span else 0, label = { if (it == 1) "Today" else if (it == 7) "7 days" else "4 weeks" }) { span = it; day = 0; hot = null } }
        if (now == null || now.total < 1) item { Empty(if (st.pref("usageErr") == "1") "Usage access is off. Connect it again under Sensors." else "Nothing here yet. Android starts counting from the first time you use an app.") } else {
            item { Panel { if (one != null) Txt(Fmt.wdm(one), T.h3, pal.dim); KindRing(now, hot, one == null && span > 1) { hot = if (hot == it) null else it }
                Column(Modifier.padding(top = 14.dp), Arrangement.spacedBy(2.dp)) { now.kinds.forEach { (k, v) -> val dim = hot != null && hot != k; Row(Modifier.fillMaxWidth().tap(R16, give = .98f) { hot = if (hot == k) null else k }.background(if (hot == k) pal.sunk else Color.Transparent).semantics { selected = hot == k }.padding(horizontal = 8.dp, vertical = 7.dp).alpha(if (dim) .45f else 1f), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(28.dp).clip(CircleShape).background(k.color), Alignment.Center) { Icon(k.icon, null, Modifier.size(17.dp), tint = Color.White) }; Txt(k.label, T.body, m = Modifier.weight(1f).padding(horizontal = 10.dp)); Txt(hm(v), T.small, pal.dim, Modifier.padding(end = 10.dp)); Txt(Fmt.pct(v / now.total), T.h3) } } } } }
            val say = phoneSays(now, was, p.name).let { l -> if (range.first == range.last) l.filter { "week before" !in it && "days a year" !in it } else l }
            if (say.isNotEmpty()) item { Panel(color = pal.sunk) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { say.forEach { Row { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(20.dp), tint = Cat.SCREEN.mark); Txt(it, T.body, m = Modifier.padding(start = 10.dp)) } } } } }
            item { val u = days.filterKeys { it in range }; val long = u.maxByOrNull { it.value.longest }; Duo(listOf(Triple("Unlocks", if (now.unlocks < 1) "Not counted" else Fmt.n0(now.unlocks), if (one == null && span > 1) "a day" else null), Triple("Longest stretch", long?.let { hm(it.value.longest.toDouble()) } ?: "\u2013", long?.let { (if (range.first == range.last) "" else tr(Fmt.wdm(it.key)) + ", ") + tr("from " + Fmt.clock(it.value.longestAt / 60.0)) }), Triple("After 22:00", hm(now.night), "until 5:00" + if (one == null && span > 1) ", a day" else ""), Triple("Apps used", Fmt.n0(now.apps.count { it.second > 0 }.toDouble()), null))) { (l, v, s), m -> Stat(l, v, m, s, icon = when (l) { "Unlocks" -> Icons.Rounded.LockOpen; "Longest stretch" -> Icons.Rounded.Timelapse; "After 22:00" -> Icons.Rounded.Bedtime; else -> Icons.Rounded.Apps }) } }
            item { DayBars(days, kinds, p.kind, t, hot, one) { day = if (day == it) 0 else it } }
            item { HourClock(now, hot) }
            val list = now.apps.filter { hot == null || p.kind(it.first) == hot }
            item { Head(hot?.label ?: "App by app", "Tap one for its details and what it counts as", icon = hot?.icon ?: Icons.Rounded.Apps) }
            items(if (all) list else list.take(8), key = { "a" + it.first }) { (a, v, n) -> AppRow(a, p.name(a), p.kind(a), v, v / (list.firstOrNull()?.second ?: v).coerceAtLeast(1.0), n) { open = a } }
            if (list.size > 8) item { Pill(if (all) "Show fewer" else "Show all ${list.size}", icon = null, m = Modifier.fillMaxWidth()) { all = !all } } }
        val out = off.filter { a -> p.days.values.any { a in it.use } }; if (out.isNotEmpty()) item { Panel { Txt("Not counted", T.h3); Txt("Apps you left out of phone time", T.small, pal.dim); out.forEach { a -> Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { AppArt(a, p.kind(a), 32.dp); Txt(p.name(a), T.body, m = Modifier.weight(1f).padding(horizontal = 10.dp), max = 1, raw = true); Pill("Count it", icon = null) { st.setCounts(a, true) } } } } }
        item { Note("It stays on this phone. The list of apps is never synced and never put into a backup.") }
        if (!st.demo && p.days.isNotEmpty()) item { androidx.compose.material3.TextButton({ wipe = true }, Modifier.fillMaxWidth()) { Txt("Delete this history", T.h3, LEVELS[1]) } } }
    if (wipe) Ask("Delete this history?", "The list of apps goes. The total for each day stays in your log. Android's own count for the last days fills in again.", "Delete", true, { wipe = false }) { wipe = false; st.forgetUse(); ctx.say("Deleted") }
    open?.let { a -> val k = p.kind(a); val u = (t - 27..t).map { d -> p.days[d]?.apps?.get(a)?.toDouble() ?: if (d in p.days) 0.0 else NA }; val mean = avg(u.takeLast(7)); Sheet(p.name(a), { open = null }, k.icon) { Row(verticalAlignment = Alignment.CenterVertically) { AppArt(a, k, 54.dp); Column(Modifier.padding(start = 14.dp)) { Txt(if (mean.ok) "${hm(mean)} a day this week" else "Not used this week", T.h2); if (mean.ok && mean > 60) Txt("At this pace, ${Fmt.n0(mean * 365 / 3600)} hours a year. That is ${Fmt.n0(mean * 365 / 3600 / 16)} waking days.", T.small, pal.dim) } }
            Plot("Last 4 weeks", sub = "Hours a day", labels = (t - 27..t).map { Fmt.dm(it) }, series = listOf(Ser(p.name(a), u.map { if (it.ok) it / 3600 else NA }, k.color)), fmt = { Fmt.dur(it) }, full = (t - 27..t).map { Fmt.wdm(it) }, icon = null)
            Txt("What is it for?", T.h3); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { AppKind.entries.forEach { x -> Pill(x.label, x == k, x.color, icon = x.icon) { if (!st.demo) st.setKind(a, x) else ctx.say("Turn sample data off first") } } }
            Toggle("Counts as phone time", a !in off, Cat.SCREEN.c, sub = "Leave out apps you study or work with", icon = Icons.Rounded.Calculate) { v -> if (st.demo) ctx.say("Turn sample data off first") else { st.setCounts(a, v); if (!v) open = null } }
            BigButton("Open its settings in Android", pal.sunk, pal.ink, icon = Icons.Rounded.Settings) { runCatching { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$a"))) }.onFailure { ctx.say("Android has no page for it") } } } } }

/** Shares as a ring with the total in the middle. Tap a part to see only that. */
@Composable private fun KindRing(s: PhoneSum, hot: AppKind?, each: Boolean, pick: (AppKind) -> Unit) { val g by grow(s.total, 1000); val p = pal; Box(Modifier.fillMaxWidth(), Alignment.Center) { Box(Modifier.size(230.dp).pointerInput(s) { detectTapGestures { o -> val c = Offset(size.width / 2f, size.height / 2f); val v = o - c; if (v.getDistance() > size.width * .28f) { var a = Math.toDegrees(atan2(v.y, v.x).toDouble()) + 90; if (a < 0) a += 360; var x = 0.0; s.kinds.forEach { (k, q) -> val w = q / s.total * 360; if (a >= x && a < x + w) { pick(k); return@detectTapGestures }; x += w } } } }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { val w = 30.dp.toPx(); var a = -90f; s.kinds.forEach { (k, q) -> val sw = (q / s.total * 360).toFloat() * g; val on = hot == k; val ww = if (on) w * 1.25f else w; val gap = if (s.kinds.size > 1) 2.2f else 0f; if (sw > gap) drawArc(k.color.copy(alpha = if (hot == null || on) 1f else .3f), a + gap / 2, sw - gap, false, Offset(w * .7f, w * .7f), Size(size.width - w * 1.4f, size.height - w * 1.4f), style = Stroke(ww)); a += sw } }
        val h = s.kinds.firstOrNull { it.first == hot }; Column(Modifier.width(140.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (h != null) Icon(h.first.icon, null, Modifier.size(26.dp), tint = h.first.color.let { if (p.dark) lerp(it, Color.White, .3f) else it }); Fit(hm(h?.second ?: s.total), T.huge); Txt(h?.first?.label ?: if (each) "a day" else "in total", T.small, p.dim, align = androidx.compose.ui.text.style.TextAlign.Center) } } } }

/** The last two weeks, each day stacked by kind. Tap a day to open it. */
@Composable private fun DayBars(days: Map<Int, PhoneUse>, own: Map<String, AppKind>, kind: (String) -> AppKind, t: Int, hot: AppKind?, one: Int?, pick: (Int) -> Unit) { val r = t - 13..t; val g by grow(hot, 900); val p = pal; val parts = remember(days, own, hot) { r.map { d -> AppKind.entries.filter { hot == null || it == hot }.map { k -> k to (days[d]?.apps?.entries?.sumOf { if (kind(it.key) == k) it.value else 0 } ?: 0) } } }; val top = max(3600, parts.maxOf { l -> l.sumOf { it.second } })
    Panel(pad = 16.dp) { Txt("Day by day", T.h3); Txt("Tap a day to see only that one", T.small, p.dim); Row(Modifier.fillMaxWidth().padding(top = 14.dp).height(150.dp), Arrangement.spacedBy(4.dp), Alignment.Bottom) { r.forEachIndexed { i, d -> val sum = parts[i].sumOf { it.second }
            Column(Modifier.weight(1f).fillMaxHeight().tap(R16, d in days) { pick(d) }.semantics { selected = one == d; spoken = "${Fmt.wdm(d)}, ${hm(sum.toDouble())}" }, Arrangement.Bottom, Alignment.CenterHorizontally) { Canvas(Modifier.weight(1f).fillMaxWidth()) { var y = size.height; val q = CornerRadius(4.dp.toPx()); parts[i].forEach { (k, v) -> val h = v.toFloat() / top * size.height * g; if (h > .5f) { drawRoundRect(k.color.copy(alpha = if (one == null || one == d) 1f else .35f), Offset(0f, y - h), Size(size.width, max(1f, h - 1.5f)), if (h > 9) q else CornerRadius.Zero); y -= h } } }; Txt(Fmt.WD[Fmt.wd(d) - 1].take(1), T.tiny, if (one == d || d == t) p.ink else p.dim, Modifier.padding(top = 4.dp), 1) } } }
        Txt("Highest: ${hm(top.toDouble())}", T.tiny, p.dim, Modifier.padding(top = 6.dp)) } }

/** The day as a clock of 24 hours: midnight at the top, longer rays for more minutes. */
@Composable private fun HourClock(s: PhoneSum, hot: AppKind?) { val p = pal; val g by grow(s.total to hot, 1000); val tm = rememberTextMeasurer(); val kinds = AppKind.entries.filter { it in s.hours && (hot == null || it == hot) }; val h = DoubleArray(24) { x -> kinds.sumOf { s.hours.getValue(it)[x] } }; val top = max(600.0, h.max()); val best = h.indices.maxBy { h[it] }
    Panel(pad = 16.dp) { Txt("Around the clock", T.h3); Txt("Most between $best:00 and ${(best + 1) % 24}:00, ${hm(h[best])}", T.small, p.dim); Canvas(Modifier.fillMaxWidth().padding(top = 8.dp).height(290.dp)) { val o = center; val r0 = 46.dp.toPx(); val r1 = min(size.width, size.height) / 2 - 20.dp.toPx(); drawArc(Color(0xFF3D4C9A).copy(alpha = if (p.dark) .22f else .12f), -120f, 105f, true, o - Offset(r1, r1), Size(2 * r1, 2 * r1)); for (q in listOf(.5f, 1f)) drawCircle(p.line, r0 + (r1 - r0) * q, o, style = Stroke(1.dp.toPx()))
            for (x in 0 until 24) { var r = r0; kinds.forEach { k -> val v = (s.hours.getValue(k)[x] / top).toFloat() * (r1 - r0) * g; if (v > .4f) { val a = x * 15f - 90 + 1.2f; val m = r + v / 2; drawArc(k.color, a, 12.6f, false, o - Offset(m, m), Size(2 * m, 2 * m), style = Stroke(v)); r += v } } }
            drawCircle(p.sunk, r0 - 3.dp.toPx(), o); for ((n, x) in listOf("0" to 0, "6" to 6, "12" to 12, "18" to 18)) { val t = tm.measure(n, T.small.copy(color = p.dim)); val a = (x * 15 - 90) / 180.0 * PI; val q = r1 + 11.dp.toPx(); drawText(t, topLeft = o + Offset((cos(a) * q).toFloat() - t.size.width / 2, (sin(a) * q).toFloat() - t.size.height / 2)) }; val t = tm.measure(Fmt.dur(top / 3600), T.tiny.copy(color = p.dim)); drawText(t, topLeft = o - Offset(t.size.width / 2f, t.size.height / 2f)) }
        Txt("The shaded part is the night, 22:00 to 5:00. The outer circle stands for the time in the middle.", T.tiny, p.dim) } }

@Composable private fun AppRow(a: String, name: String, k: AppKind, sec: Double, share: Double, opens: Double, go: () -> Unit) = Panel(pad = 12.dp, rise = false, onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) { AppArt(a, k); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(name, T.h3, m = Modifier.weight(1f), max = 1, raw = true); Txt(hm(sec), T.h3) }; Spacer(Modifier.height(6.dp)); Bar(share, k.color, h = 8.dp); Txt(tr(k.label) + if (opens >= .5) ", " + tr(if (opens < 1.5) "opened once a day" else "opened ${Fmt.n0(opens)} times a day") else "", T.tiny, pal.dim, Modifier.padding(top = 5.dp), raw = true) } } }

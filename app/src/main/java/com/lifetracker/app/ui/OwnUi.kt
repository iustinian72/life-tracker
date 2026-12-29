package com.lifetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

// ---------- your own trackers ----------

/** Trackers borrow the colours of the theme, so they always fit. */
val Tracker.c: Color get() = CATS.value[Math.floorMod(color, 7)]
val Tracker.icon: ImageVector get() = iconFor(name) ?: when (kind) { "count" -> Icons.Rounded.AddCircle; "time" -> Icons.Rounded.Timer; "scale" -> Icons.Rounded.Speed; "yes" -> Icons.Rounded.TaskAlt; else -> Icons.Rounded.Numbers }
fun kindName(k: String) = when (k) { "count" -> "Count it"; "number" -> "A number"; "scale" -> "Rate it 1 to 10"; "time" -> "Time"; else -> "Yes or no" }
private fun wayName(g: Int) = if (g > 0) "More is better" else if (g < 0) "Less is better" else "Neither"
/** Whether anything can be logged yet. */
private fun open(ctx: Ctx) = ctx.store.demo || ctx.today >= LOCK

/** The value of one day, with the control that suits it. */
@Composable fun TrackInput(ctx: Ctx, t: Tracker, day: Int) {
    val v = ctx.store.day(day).own[t.id]; val hap = LocalHapticFeedback.current; var pad by remember(t.id, day) { mutableStateOf(false) }
    fun set(x: Double?) { hap.performHapticFeedback(HapticFeedbackType.TextHandleMove); ctx.log(day) { it.track(t.id, x?.coerceIn(0.0, t.max)) } }
    @Composable fun name(m: Modifier) = Row(m, verticalAlignment = Alignment.CenterVertically) { Icon(t.icon, null, Modifier.size(20.dp), tint = LocalTint.current ?: pal.go); Txt(t.name, T.h3, m = Modifier.padding(start = 8.dp), max = 2) }
    when (t.kind) {
        "scale" -> Rating(t.name, v?.roundToInt(), t.c, Color.White, emptyList(), level = { if (t.good > 0) Level.rating(it.toDouble()) else if (t.good < 0) Level.rating(11.0 - it) else 0 }, face = { t.icon }) { x -> set(x?.toDouble()) }
        "yes" -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { name(Modifier.weight(1f)); listOf(1.0 to "Yes", 0.0 to "No").forEach { (x, n) -> Pill(n, v == x, if (x == 1.0) t.c else GREYED, icon = null) { set(if (v == x) null else x) } } }
        "count" -> if (LocalPlain.current) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { name(Modifier); NumberBox(t.name, v?.let(t::say), 0, { k -> set(max(0.0, (v ?: 0.0) - k)) }, { k -> set((v ?: 0.0) + k) }) { pad = true } }
            else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { name(Modifier.weight(1f))
                RoundBtn(Icons.Rounded.Remove, "One less, ${t.name}", pal.sunk, size = 46.dp) { set(if (v == null || v <= 0) null else v - 1) }
                Box(Modifier.widthIn(min = 62.dp).tap(R16, give = .92f) { pad = true }.padding(horizontal = 6.dp, vertical = 8.dp), Alignment.Center) { Txt(v?.let(t::say) ?: "–", T.h2, if (v == null) pal.dim else pal.ink, max = 1) }
                RoundBtn(Icons.Rounded.Add, "One more, ${t.name}", t.c, Color.White, 46.dp) { set((v ?: 0.0) + 1) } }
        else -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { name(Modifier.weight(1f)); Box(Modifier.heightIn(min = 46.dp).widthIn(min = 96.dp).tap(CircleShape, give = .92f) { pad = true }.background(if (v == null) pal.sunk else t.c).semantics { role = Role.Button }.padding(horizontal = 18.dp, vertical = 10.dp), Alignment.Center) { Txt(v?.let(t::say) ?: "Add", T.h3, if (v == null) pal.go else Color.White, max = 1) } }
    }
    if (pad) if (t.kind == "time") DurSheet(t.name, v?.roundToInt(), c = t.c, onClose = { pad = false }) { pad = false; set(it?.toDouble()) }
        else NumSheet(t.name, t.unit, v, c = t.c, max = t.max, onClose = { pad = false }) { pad = false; set(it) }
}
private val GREYED = Color(0xFF54645F)

/** All of them on the log page. */
@Composable fun TrackersCard(ctx: Ctx, day: Int) { val l = ctx.data.live; if (l.isEmpty()) return; var out by remember { mutableStateOf<Tracker?>(null) }
    Panel(pad = 0.dp) { Row(Modifier.fillMaxWidth().background(GREYED).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.PlaylistAdd, null, tint = Color.White); Txt("Trackers", T.h2, Color.White, Modifier.weight(1f).padding(start = 10.dp).semantics { heading() }); RoundBtn(Icons.Rounded.Tune, "Change your trackers", Color.Transparent, Color.White, 44.dp) { ctx.nav.go(Page.Sub("Trackers")) } }
        Column(Modifier.padding(14.dp), Arrangement.spacedBy(14.dp)) { l.forEach { t -> CompositionLocalProvider(LocalTint provides t.c.let { if (pal.dark) androidx.compose.ui.graphics.lerp(it, Color.White, .32f) else it }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { TrackInput(ctx, t, day) }; Box(Modifier.padding(start = 4.dp).size(40.dp).tap(androidx.compose.foundation.shape.CircleShape, give = .86f) { out = t }.semantics { spoken = "Remove ${t.name}"; role = Role.Button }, Alignment.Center) { Icon(Icons.Rounded.Close, null, Modifier.size(20.dp), tint = pal.dim) } } } } } }
    out?.let { t -> val used = remember(t) { ctx.data.days.count { t.id in it.value.own } }; Sheet(t.name, { out = null }, t.icon) { Txt("Remove it from the log? You can keep its history or let it go too.", T.body); Spacer(Modifier.height(14.dp)); BigButton("Stop it and keep the values", icon = Icons.Rounded.Archive) { out = null; ctx.undoable("${t.name} stopped") { ctx.store.edit { it.setTracker(t.copy(off = true)) } } }; Spacer(Modifier.height(8.dp)); BigButton(if (used == 0) "Delete it" else "Delete it with ${if (used == 1) "1 value" else "$used values"}", tone(1).text, if (pal.dark) pal.card else Color.White, icon = Icons.Rounded.DeleteForever) { out = null; ctx.undoable("${t.name} deleted") { ctx.store.edit { it.dropTracker(t.id) } } }; Spacer(Modifier.height(8.dp)); BigButton("Keep it", pal.sunk, pal.ink, icon = Icons.Rounded.Check) { out = null } } } }

@Composable fun TrackersScreen() { val ctx = LocalCtx.current; var ed by remember { mutableStateOf<Tracker?>(null) }; val l = ctx.data.live; val own = ctx.snap.ins.own; val gone = ctx.data.trackers.filter { it.off }
    PageList("Trackers") {
        if (l.isEmpty()) item { Panel { Txt("Track anything", T.h2); Txt("Coffee, headaches, pages, whatever you're curious about. The app looks for what goes with it, like it does for sleep and mood. Trackers never change your score.", T.body, pal.dim, Modifier.padding(top = 4.dp)) } }
        items(l, key = { it.id }) { t -> Panel(Modifier.animateItem(), pad = 14.dp, rise = false) {
            CompositionLocalProvider(LocalTint provides t.c) {
                if (open(ctx)) TrackInput(ctx, t, ctx.today) else Row(verticalAlignment = Alignment.CenterVertically) { Sym(t.icon, t.c, 40.dp); Txt(t.name, T.h2, m = Modifier.padding(start = 12.dp)) }
                Row(Modifier.padding(top = 10.dp).fillMaxWidth().tap(R16, give = .97f) { ctx.nav.go(Page.Sub("own:" + t.id)) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Little(own.values(t), t, Modifier.weight(1f)); Txt("History", T.h3, pal.go, Modifier.padding(start = 14.dp)); Icon(Icons.Rounded.ChevronRight, null, tint = pal.go) } } } }
        item { BigButton("New tracker", icon = Icons.Rounded.Add) { ed = Tracker(name = "", since = ctx.today, color = l.size) } }
        val ideas = TRACKER_IDEAS.filter { i -> ctx.data.trackers.none { it.name.equals(i.name, true) || it.name.equals(tr(i.name), true) } }
        if (ideas.isNotEmpty()) item { Panel { Txt("Ideas", T.h2); Txt("Tap one to add it", T.small, pal.dim); Spacer(Modifier.height(10.dp)); Choice(ideas, null, label = { it.name }) { i -> ctx.undoable("${i.name} added") { ctx.store.edit { it.setTracker(i.copy(id = newId(), name = tr(i.name), unit = if (i.unit.isEmpty()) "" else tr(i.unit), since = ctx.today)) } } } } }
        if (gone.isNotEmpty()) item { Panel { Txt("Stopped", T.h2); gone.forEach { t -> KV(t.name, "Bring back", icon = t.icon) { ctx.store.edit { it.setTracker(t.copy(off = false)) } } } } }
    }
    ed?.let { TrackerSheet(ctx, it) { ed = null } } }

/** The last two weeks as small bars. */
@Composable private fun Little(v: DoubleArray, t: Tracker, m: Modifier) { val l = v.toList().takeLast(14); val top = l.valid().maxOrNull()?.takeIf { it > 0 } ?: 1.0
    Row(m.height(30.dp).semantics { spoken = "Last two weeks" }, Arrangement.spacedBy(3.dp), Alignment.Bottom) { l.forEach { x -> Box(Modifier.weight(1f).height(if (x.ok) (4 + 26 * (x / top)).dp else 4.dp).clip(CircleShape).background(if (!x.ok) pal.sunk else if (x == 0.0) pal.line else t.c)) } } }

@Composable private fun TrackerSheet(ctx: Ctx, t0: Tracker, close: () -> Unit) { var t by remember { mutableStateOf(t0) }; val new = ctx.data.trackers.none { it.id == t0.id }; var del by remember { mutableStateOf(false) }; val used = ctx.data.days.values.count { t0.id in it.own }
    Sheet(if (new) "New tracker" else "Edit tracker", close, Icons.Rounded.PlaylistAdd) {
        Field(t.name, "What do you want to track?") { t = t.copy(name = it.take(30).replace("\n", "")) }
        if (used == 0) { Txt("How?", T.h3); Choice(Tracker.KINDS, t.kind, label = ::kindName) { k -> t = t.copy(kind = k, zero = k != "scale") } }
        if (t.kind == "count" || t.kind == "number") Field(t.unit, "Unit, if it has one: cups, pages, km") { t = t.copy(unit = it.take(12).replace("\n", "")) }
        Txt("What is good?", T.h3); Choice(listOf(1, -1, 0), t.good, label = ::wayName) { t = t.copy(good = it) }
        if (t.kind != "scale") Toggle("An empty day means none", t.zero, sub = "Days you log without it count as 0", icon = Icons.Rounded.ExposureZero) { t = t.copy(zero = it) }
        Txt("Colour", T.h3); Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { (0..6).forEach { k -> val on = Math.floorMod(t.color, 7) == k; Box(Modifier.size(42.dp).tap(CircleShape, give = .85f) { t = t.copy(color = k) }.background(CATS.value[k]).border(3.dp, if (on) pal.ink else Color.Transparent, CircleShape).semantics { selected = on; role = Role.RadioButton; spoken = "Colour ${k + 1}" }, Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White) } } }
        BigButton("Save", icon = Icons.Rounded.Check, enabled = t.name.isNotBlank()) { ctx.store.edit { it.setTracker(t.copy(name = t.name.trim(), unit = t.unit.trim())) }; close() }
        if (!new) { TextButton({ ctx.undoable("${t0.name} stopped") { ctx.store.edit { it.setTracker(t0.copy(off = true)) } }; close(); if ((ctx.nav.top as? Page.Sub)?.name == "own:" + t0.id) ctx.nav.back() }, Modifier.fillMaxWidth()) { Txt("Stop it and keep the values", T.h3, pal.go) }; TextButton({ del = true }, Modifier.fillMaxWidth()) { Txt("Delete it with its values", T.h3, LEVELS[1]) } } }
    if (del) Ask("Delete ${t0.name}?", if (used == 0) "It has no values yet." else "Its values on $used ${if (used == 1) "day" else "days"} go too.", "Delete", true, { del = false }) { del = false; close(); if ((ctx.nav.top as? Page.Sub)?.name == "own:" + t0.id) ctx.nav.back()
        ctx.undoable("${t0.name} deleted") { ctx.store.all { a -> a.copy(trackers = a.trackers.filter { it.id != t0.id }, days = a.days.mapNotNull { (d, l) -> if (t0.id !in l.own) d to l else l.track(t0.id, null).let { x -> if (x.blank) null else d to x } }.toMap()) } } } }

/** Everything about one tracker. */
@Composable fun OwnScreen(id: String) { val ctx = LocalCtx.current; val t = ctx.data.trackers.firstOrNull { it.id == id }; if (t == null) { PageList("Trackers") { item { Empty("This tracker is gone.") } }; return }
    var ed by remember { mutableStateOf(false) }; val e = ctx.e; val own = ctx.snap.ins.own; val v = remember(ctx.snap, t) { own.values(t) }; val all = v.toList().valid(); val laws = own.laws.filter { it.id == id }
    PageList(t.name) {
        if (open(ctx)) item { Panel(pad = 14.dp) { CompositionLocalProvider(LocalTint provides t.c) { TrackInput(ctx, t, ctx.today) } } }
        if (all.isEmpty()) item { Empty("Nothing logged yet. It's on your log page, under the categories.") } else {
            item { val k = 30; Plot("Last 30 days", labels(e, k), listOf(Ser(t.name, v.toList().takeLast(k), t.c)), if (t.kind == "yes") 1.0 else null, 0.0, fmt = t::say, full = labelsFull(e, k), icon = t.icon) }
            item { Duo(listOf(Triple("Average, 7 days", t.say(own.mean(t, 7)), Icons.Rounded.DateRange), Triple("Average, 30 days", t.say(own.mean(t, 30)), Icons.Rounded.CalendarMonth), Triple("Most in a day", t.say(all.max()), Icons.AutoMirrored.Rounded.TrendingUp), Triple("Days with it", "${all.count { it > 0 }} of ${all.size}", Icons.Rounded.EventAvailable))) { (l, x, i), m -> Stat(l, x, m, icon = i) } }
            item { Head("What goes with it", "Tested against chance, like every other link", icon = Icons.Rounded.Link) }
            if (laws.isEmpty()) item { Empty("Nothing certain yet. It takes at least ${ctx.data.num("a_lawn").toInt()} days, and often two or three months.") } else items(laws) { LawCard(it.law, t.c) }
            if (ctx.store.edition == Edition.ACE) item { BigButton("Test it with an experiment", pal.card, pal.ink, icon = Icons.Rounded.Science) { ctx.nav.go(Page.Sub("Experiment Lab:own:$id")) } } }
        item { BigButton("Edit tracker", pal.card, pal.ink, icon = Icons.Rounded.Edit) { ed = true } } }
    if (ed) TrackerSheet(ctx, t) { ed = false } }
/** For lists, which can't ask the composition. */
private fun LocalPlainNow(ctx: Ctx) = ctx.store.lite

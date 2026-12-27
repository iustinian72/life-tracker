package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

/** A changed goal, weight or threshold that waits for Apply. data: Undo can bring the old value back. */
class Wait(val value: Double?, val data: Boolean, /** Values that move together count as one change. */ val unit: String, val apply: () -> Unit)
/** Everything that was moved but not applied yet. It survives moving between pages, so nothing gets lost quietly. */
object Pending { val all = mutableStateMapOf<String, Wait>(); private var demo = false
    /** Putting a value back where it was takes it off the list. */
    fun put(key: String, value: Double?, now: Double?, data: Boolean = true, unit: String = key, apply: () -> Unit) { if (value == now) all.remove(key) else all[key] = Wait(value, data, unit, apply) }
    fun value(key: String, now: Double?): Double? { val w = all[key]; return if (w != null) w.value else now }
    fun num(ctx: Ctx, key: String) = all["num:$key"]?.value ?: ctx.data.num(key)
    /** Sample data and real data never share a waiting change. */
    fun of(sample: Boolean) { if (sample != demo) { all.clear(); demo = sample } }
    fun apply(ctx: Ctx, which: (String) -> Boolean = { true }): Int { val l = all.filterKeys(which).toMap(); if (l.isEmpty()) return 0; val old = ctx.store.data; l.values.forEach { it.apply() }; l.keys.forEach { all.remove(it) }
        if (l.values.any { it.data }) ctx.show(Msg("Changes applied") { ctx.store.putBack(old) }) else ctx.say("Changes applied"); return l.size } }

/** Sits at the bottom while something waits. */
@Composable fun ApplyBar(ctx: Ctx, m: Modifier) { val n = Pending.all.values.distinctBy { it.unit }.size; var last by remember { mutableIntStateOf(1) }; if (n > 0) last = n
    AnimatedVisibility(n > 0, m, enter = slideInVertically(spring(.7f, 320f)) { it } + fadeIn(), exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(160))) { Column(Modifier.padding(horizontal = 14.dp).widthIn(max = 560.dp).fillMaxWidth().shadow(14.dp, R28).clip(R28).background(pal.card).semantics { liveRegion = LiveRegionMode.Polite }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.PendingActions, null, tint = pal.go); Txt(if (last == 1) "1 change waiting" else "$last changes waiting", T.h3, m = Modifier.padding(start = 10.dp)) }
        Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { BigButton("Discard", pal.sunk, pal.ink, Modifier.weight(.8f), Icons.Rounded.Close) { Pending.all.clear(); ctx.store.mark("discard") }; BigButton("Apply", YES, m = Modifier.weight(1f), icon = Icons.Rounded.Check) { Pending.apply(ctx) } } } } }

/** Every version so far, newest first. */
@Composable fun ChangelogScreen() { val ctx = LocalCtx.current; val now = ctx.store.version; LaunchedEffect(Unit) { ctx.store.mark("changes") }; PageList("Changelog") { NEWS.forEach { (v, l) -> item(key = v) { Panel(pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Version $v", T.h2, m = Modifier.weight(1f).semantics { heading() }); if (v == now) Box(Modifier.clip(R16).background(pal.btn).padding(horizontal = 10.dp, vertical = 4.dp)) { Txt("You have this one", T.tiny, androidx.compose.ui.graphics.Color.White) } }
    l.forEach { n -> Row(Modifier.padding(top = 12.dp)) { Icon(n.icon, null, Modifier.size(24.dp), tint = n.c.mark); Column(Modifier.padding(start = 12.dp)) { Txt(n.title, T.h3); Txt(n.text, T.small, pal.dim) } } } } } } } }

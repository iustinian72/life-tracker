package com.lifetracker.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

const val GOING = "How it's going"
@Composable private fun MeanRow(m: Mean) { val c = m.change; KV(m.s.label, Calm.say(m.s, m.now), if (!c.ok) null else if (kotlin.math.abs(c) <= .05) "about the same as before" else "${if (c > 0) "up" else "down"} from ${Calm.say(m.s, m.before)}", m.level, "") }
@Composable private fun Said(b: Brief) = Row(Modifier.padding(vertical = 7.dp)) { Icon(when (b.mood) { 1 -> Icons.Rounded.ThumbUp; -1 -> Icons.Rounded.Lightbulb; else -> Icons.Rounded.Info }, null, Modifier.size(24.dp), tint = when (b.mood) { 1 -> tone(5).text; -1 -> tone(3).text; else -> pal.dim }); Txt(b.text, T.body, m = Modifier.padding(start = 12.dp)) }

/** The last week in a few averages and sentences, for the pages of Lite and Pico. */
@Composable fun CalmCard(ctx: Ctx, only: Set<S>? = null) { val k = remember(ctx.snap) { Calm(ctx.snap, 7) }; Panel(rise = false) { Txt("Your last 7 days", T.h2, m = Modifier.semantics { heading() })
    if (!k.enough) { Txt("Averages show up here once two days are logged.", T.body, pal.dim, Modifier.padding(top = 4.dp)); return@Panel }
    k.means.filter { only == null || it.s in only }.take(if (only == null) 5 else 7).forEach { MeanRow(it) }; Spacer(Modifier.height(8.dp)); k.lines.take(3).forEach { Said(it) }
    Spacer(Modifier.height(10.dp)); BigButton("See more", pal.sunk, pal.ink, icon = Icons.Rounded.Insights) { ctx.nav.go(Page.Sub(GOING)) } } }

/** Everything the simple versions conclude, on one page. */
@Composable fun CalmScreen() { val ctx = LocalCtx.current; var t by rememberSaveable { mutableStateOf("7 days") }; val k = remember(ctx.snap, t) { Calm(ctx.snap, t.substringBefore(" ").toInt()) }
    PageList(GOING, top = { Tabs(listOf("7 days", "30 days", "90 days"), t, icon = { null }) { t = it } }) {
        if (!k.enough) { item { Empty("Averages show up here once two days are logged.") }; return@PageList }
        k.score?.let { x -> item { Panel(rise = false) { val lv = x.level; Txt("Average score", T.h3, pal.dim); Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.n0(x.now), T.giant, tone(lv).text, max = 1); Column(Modifier.padding(start = 16.dp)) { Txt(LEVEL_NAMES[lv], T.h2, tone(lv).text); Txt("${k.logged} days logged", T.body, pal.dim) } } } } }
        if (k.lines.isNotEmpty()) item { Panel(rise = false) { Txt("What the numbers say", T.h2, m = Modifier.semantics { heading() }); Spacer(Modifier.height(4.dp)); k.lines.forEach { Said(it) } } }
        if (k.means.isNotEmpty()) item { Panel(rise = false) { Txt("Averages", T.h2, m = Modifier.semantics { heading() }); Txt("Next to the $t before", T.small, pal.dim); k.means.forEach { MeanRow(it) } } }
        if (k.met.isNotEmpty()) item { Panel(rise = false) { Txt("Goals you met", T.h2, m = Modifier.semantics { heading() }); k.met.forEach { m -> val p = m.hit.toDouble() / m.of; Column(Modifier.padding(top = 12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(m.label, T.h3, m = Modifier.weight(1f)); Txt("${m.hit} of ${m.of} days", T.h3) }; Spacer(Modifier.height(6.dp)); Bar(p, tone(Level.higher(p, .8)).fill) } } } } } }

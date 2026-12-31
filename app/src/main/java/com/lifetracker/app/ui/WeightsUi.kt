package com.lifetracker.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** Sliders that share 100 points. Moving one makes room by moving the others, so the total can't be anything else. */
@Composable private fun Shares(ctx: Ctx, unit: String, l: List<Triple<String, String, Color>>) { var ed by remember { mutableIntStateOf(-1) }; val now = shares(l.map { Pending.num(ctx, it.first) })
    // where the others stood when this slider was first touched, so going to 100% and back changes nothing
    val idle = Pending.all.values.none { it.unit == unit }; var who by remember(idle) { mutableIntStateOf(-1) }; var base by remember(idle) { mutableStateOf(now) }
    fun put(i: Int, x: Double) { if (who != i) { who = i; base = now }; rebalance(base, i, x).forEachIndexed { k, v -> val key = l[k].first; Pending.put("num:$key", v, ctx.data.num(key), unit = unit) { ctx.store.setNum(key, v) } } }
    Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { l.forEachIndexed { i, (_, n, c) -> SlideRow(n, now[i], 100.0, 1.0, c, { Fmt.n0(it) + "%" }, exact = { ed = i }) { put(i, it) } } }
    if (ed in l.indices) NumSheet(l[ed].second, "%", now[ed], clear = false, max = 100.0, ok = "Done", onClose = { ed = -1 }) { x -> if (x != null) put(ed, x); ed = -1 } }

fun LazyListScope.weights(ctx: Ctx) { val d = ctx.data
    item { Panel { Txt("Life Score", T.h2); Txt("How much each category counts. Move one and the others make room, so it's always 100% together.", T.small, pal.dim); if (ctx.cats.size > 1) Shares(ctx, "weights:LIFE", ctx.cats.map { Triple("l_" + it.name, it.label, it.c) }) } }
    item { Panel { Txt("Pull of the lowest category", T.h2); Txt("At 0% the score is a plain average. Higher means one neglected category drags the whole day down more.", T.small, pal.dim); Spacer(Modifier.height(12.dp))
        val a = Pending.num(ctx, "shareAvg"); val b = Pending.num(ctx, "shareMin"); val v = if (a + b > 0) Math.round(100 * b / (a + b)).toDouble() else 0.0
        SlideRow("Lowest category", v, 100.0, 5.0, pal.btn, { Fmt.n0(it) + "%" }) { x -> Pending.put("num:shareMin", x / 100, d.num("shareMin"), unit = "weights:low") { ctx.store.setNum("shareMin", x / 100) }; Pending.put("num:shareAvg", 1 - x / 100, d.num("shareAvg"), unit = "weights:low") { ctx.store.setNum("shareAvg", 1 - x / 100) } } } }
    ctx.cats.forEach { c -> val ws = M.entries.filter { it.cat == c && d.shows(it) }; if (ws.size > 1) item(key = "w${c.name}") { Panel { Row(verticalAlignment = Alignment.CenterVertically) { Bullet(c, 30.dp); Txt(c.label, T.h2, m = Modifier.padding(start = 12.dp)) }; Shares(ctx, "weights:${c.name}", ws.map { m -> Triple(m.weight, WEIGHTS.first { it.first == m.weight }.second, c.c) }) } } }
    item { BigButton("Back to the usual weights", pal.card, pal.ink, icon = Icons.Rounded.RestartAlt) { (SETTINGS.map { it.first }.filter { it.startsWith("l_") || it.startsWith("share") } + WEIGHTS.map { it.first }).forEach { k -> val v = presetNum(k); Pending.put("num:$k", v, d.num(k), unit = "weights:reset") { ctx.store.setNum(k, v) } }; if (Pending.all.isEmpty()) ctx.say("These are the usual weights") } } }

package com.lifetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** When did I last…? One line for each thing, the latest compared to its own rhythm first. A tap opens that day. */
fun LazyListScope.lastTimes(ctx: Ctx, all: List<Last>, find: String, set: (String) -> Unit) {
    if (all.isEmpty()) { item { Empty("Log a workout, a habit or a purchase, and this page knows when it was.") }; return }
    if (all.size > 8) item { Panel(pad = 14.dp) { Field(find, "Gym, haircut, #friends\u2026") { set(it.take(40).replace("\n", "")) } } }
    val q = find.trim(); val l = if (q.isEmpty()) all else all.filter { q.removePrefix("#").let { x -> x in it.label || it.label.contains(x, true) || tr(it.label).contains(x, true) } }
    if (l.isEmpty()) item { Empty("Nothing by that name yet.") }
    items(l, key = { it.key }) { x -> Panel(pad = 14.dp, onClick = { ctx.nav.go(Page.Log(x.day)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp, 40.dp).clip(CircleShape).background(x.cat.c)); Column(Modifier.weight(1f).padding(start = 16.dp)) { Txt(x.label, T.h3, raw = x.raw); Txt(x.whenText, T.body); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (x.key.startsWith("buy:")) Txt("Purchase", T.small, x.cat.c); if (x.usual != null) Txt(x.usualText, T.small, pal.dim) } }; if (x.late > 1.3) Txt("Longer than usual", T.small, pal.go) } } } }

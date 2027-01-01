package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** You, in one picture: your ship in the middle of your year. The ship turns with a finger, and the name leads to the profile. */
@Composable fun YouHero(ctx: Ctx, profile: () -> Unit) { val sn = ctx.snap; val h = remember(sn) { Hours(sn) }; val ship = shipLook(ctx); val year = ctx.today.date().year; val v = remember(sn) { yearDays(ctx.e, S.LIFE, year) }; if (pal.dark) LightBars()
    Box(Modifier.fillMaxWidth()) { WindowView(Vista(null, 0f), Modifier.matchParentSize(), head = true, bare = true)
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 2.dp, bottom = CELL * 8), horizontalAlignment = Alignment.CenterHorizontally) { Column(Modifier.fillMaxWidth().tap(R16, give = .99f, onClick = profile).semantics(true) { role = Role.Button; heading() }) { Txt(ctx.data.name.ifBlank { tr("You") }, T.huge, pal.ink, max = 1, raw = true); Txt(if (h.total == 1) "${h.rank.label}, 1 flight hour" else "${h.rank.label}, ${Fmt.n0(h.total.toDouble())} flight hours", T.body, pal.ink, max = 2) }
            YearWheel(v, 300.dp, Modifier.padding(top = 8.dp), "Your year, one ray for each day") { TurnShip(ship, Modifier.size(172.dp), lean = .0f, zoom = .92f) } }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = CELL)) { PageSeat(ctx, "You") }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(CELL * 2).background(pal.line)) } }

/** The numbers you chose, two buttons, and the next ship. */
@Composable fun YouNumbers(ctx: Ctx, edit: () -> Unit, share: () -> Unit) { val sn = ctx.snap; val h = remember(sn) { Hours(sn) }; val look = remember(sn) { lookOf(sn) }; val c = listOf(pal.go, good, Cat.FIN.mark)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { look.stats.mapNotNull { (k, v) -> fact(k)?.let { it to v } }.forEachIndexed { i, (f, v) -> Column(Modifier.weight(1f).semantics(true) {}, horizontalAlignment = Alignment.CenterHorizontally) { Fit(f.say(v), T.huge, c[i % 3]); Txt(f.label, T.small, pal.dim, max = 2, align = TextAlign.Center) } } }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { BigButton("Show it off", m = Modifier.weight(1.3f), icon = null, onClick = share); BigButton("Customize", pal.sunk, pal.ink, Modifier.weight(1f), icon = null, onClick = edit) }
        Block(pad = 12.dp, onClick = { ctx.nav.go(Page.Sub("Ships")) }) { Row(verticalAlignment = Alignment.CenterVertically) { HullPic(if (h.next != null) h.at + 1 else h.at, Modifier.size(44.dp, 52.dp)); Column(Modifier.weight(1f).padding(start = 12.dp)) { val n = h.next; if (n == null) Txt("${h.hull.label} hull", T.h3) else { Txt("${n.label} in ${Fmt.n0(h.left.toDouble())} hours" + (h.eta?.let { if (it == 1) ", maybe tomorrow" else ", about $it days" } ?: ""), T.h3, max = 2); BlockBar(h.part, pal.go, Modifier.padding(top = 8.dp)); Txt("${h.hull.label} hull", T.small, pal.dim, Modifier.padding(top = 4.dp)) } } } } } }

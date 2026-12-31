package com.lifetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** The first three days in the app. After that Home has something to show. */
fun young(ctx: Ctx) = !ctx.store.demo && ctx.e.daysLogged - (if (ctx.e.logged[ctx.e.ti]) 1 else 0) < 3

/** Home for somebody new: their ship, one sentence, and one button that leads to the log. Nothing is typed in here, and nothing needs explaining. */
@Composable fun FirstHome(ctx: Ctx, list: LazyListState) { val name = ctx.data.name; val done = ctx.e.logged[ctx.e.ti]; val n = ctx.e.daysLogged
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), list, PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Row(Modifier.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (name.isBlank()) "Hello" else "Hi, $name", T.h3, pal.dim, Modifier.weight(1f)); CornerFace(ctx, 50.dp) } }
        item { val look = shipLook(ctx); Box(Modifier.fillMaxWidth().height(270.dp)) { TurnShip(look, Modifier.align(Alignment.Center).fillMaxHeight().fillMaxWidth(.8f), lean = -.30f, zoom = .94f) } }
        item { Column(Modifier.padding(horizontal = 6.dp), Arrangement.spacedBy(6.dp)) { Txt(if (!done) "How was your day?" else if (n == 1) "Your first day is in" else "Today is in", T.huge); Txt(if (!done) "A few taps, less than a minute. Every day you log moves your ship." else if (n == 1) "Come back tomorrow. After three days there is something to see here." else "See you tomorrow. You can still change it.", T.body, pal.dim) } }
        item { BigButton(if (done) "Open today" else "Log today", if (done) pal.sunk else pal.btn, if (done) pal.ink else Color.White, icon = if (done) Icons.Rounded.Edit else Icons.Rounded.Add) { ctx.nav.go(Page.Log(ctx.today)) } }
        if (Cat.FIN in ctx.cats) item { MoneyStart(ctx) }
        if (flies(ctx.store.edition)) item { Way(Icons.Rounded.RocketLaunch, "Work towards something", "One small task a day, for two weeks or longer") { ctx.nav.go(Page.Moon) } }
        item { Way(Icons.Rounded.NotificationsActive, "Remind me in the evening", "Once a day, only if you haven't been here") { ctx.nav.go(Page.Sub("Reminders")) } }
    } }

/** Money for somebody who has just started: what went out, and the two things to do about it. */
@Composable private fun MoneyStart(ctx: Ctx) { val m = ctx.snap.money; val tb = m.totalBudget; var ask by remember { mutableStateOf(false) }; if (ask) BudgetSheet(ctx) { ask = false }; if (tb.ok && tb > 0) { MoneyNow(ctx); return }
    Panel(pad = 16.dp) { Row(Modifier.fillMaxWidth().tap(R16, give = .98f) { openFin(ctx, "Overview") }, verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(44.dp).clip(CircleShape).background(Cat.FIN.c), Alignment.Center) { Icon(Icons.Rounded.Payments, null, tint = Color.White) }; Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt("Money", T.h2); Txt(if (m.now.spent > 0) "You've spent ${Fmt.n0(m.now.spent)} lei this month" else "Nothing spent this month yet", T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) }
        Spacer(Modifier.height(16.dp)); BigButton("Set a budget", pal.sunk, pal.ink, icon = Icons.Rounded.Savings) { ask = true } } }

@Composable private fun Way(i: androidx.compose.ui.graphics.vector.ImageVector, a: String, b: String, go: () -> Unit) = Panel(pad = 16.dp, onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(44.dp).clip(CircleShape).background(pal.sunk), Alignment.Center) { Icon(i, null, tint = pal.go) }; Column(Modifier.weight(1f).padding(horizontal = 16.dp)) { Txt(a, T.h3); Txt(b, T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } }

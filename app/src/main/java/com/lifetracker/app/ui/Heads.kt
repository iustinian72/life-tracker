package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.ui.layout.layout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/*
 * The top of every main page: the same sky as on Home, with the goal of the flight in it. It grows here too, as it does in the window on Home.
 */

/** The flight that is on, where there are flights. */
@Composable fun flightNow(ctx: Ctx): Campaign? = remember(ctx.snap) { if (flies(ctx.store.edition)) ctx.snap.campaign() else null }
@Composable private fun headView(g: Campaign?): Vista { val luna = remember { lunaAt(System.currentTimeMillis()) }; return Vista(g?.c?.goal, (g?.ground ?: 0.0).toFloat(), luna.lit.toFloat(), luna.growing) }

/** [sub]: one line under the title. [side]: what stands at the right edge on top. [line]: the colour of the edge below. */
@Composable fun SkyHead(title: String, sub: String = "", g: Campaign? = null, m: Modifier = Modifier, line: Color = pal.line, back: (() -> Unit)? = null, side: (@Composable () -> Unit)? = null, /** Who sits on the edge, left of the goal. */ dog: (@Composable () -> Unit)? = null) { if (pal.dark) LightBars()
    Box(m.fillMaxWidth()) { WindowView(headView(g), Modifier.matchParentSize(), head = true)
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 2.dp, bottom = 22.dp)) { Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { if (back != null) { RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back", size = 44.dp, onClick = back); Spacer(Modifier.width(12.dp)) }; Title(title, T.huge, Modifier.weight(1f).semantics { heading() }); if (side != null) side() else Spacer(Modifier.width(CELL * 48)) }
            Txt(sub.ifEmpty { " " }, T.body, pal.ink, Modifier.fillMaxWidth(if (dog == null) .66f else .56f), 2) }
        if (dog != null) Box(Modifier.align(Alignment.BottomEnd).padding(end = CELL * 64, bottom = CELL)) { dog() }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(CELL * 2).background(line)) } }

/** What stays of it when the page is scrolled: the one number that counts here, and what it is. */
@Composable fun SmallHead(big: String, small: String, g: Campaign?, line: Color = pal.go, m: Modifier = Modifier) = Box(m.fillMaxWidth()) { WindowView(headView(g), Modifier.matchParentSize(), head = true)
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = CELL * 48, top = 2.dp, bottom = 10.dp).heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically) { Txt(big, T.h1, pal.ink, max = 1); if (small.isNotEmpty()) Txt(small, T.h3, pal.ink, Modifier.padding(start = 10.dp), 1) }
    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(CELL * 2).background(line)) }

/** The seven areas side by side. The one you are on has its colour as a ground, and the small block below says how it stands. */
@Composable fun AreaTabs(ctx: Ctx, cats: List<Cat>, cur: Cat, go: (Int) -> Unit) = Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 10.dp), Arrangement.spacedBy(6.dp)) { cats.forEachIndexed { n, c -> val on = c == cur; val v = ctx.e[S.of(c)][ctx.e.li]; val lv = Level.score(v, ctx.e.target(c)); val ground = if (on) c.c else pal.sunk
    Column(Modifier.weight(1f).semantics(true) { selected = on; role = Role.Tab; contentDescription = tr("${c.label}, score ${Fmt.n0(v)}") }.tap(R16, give = .92f) { go(n) }.background(ground).height(50.dp), Arrangement.Center, Alignment.CenterHorizontally) { Icon24(c, if (on) onto(c.c, c.on) else c.line); Box(Modifier.padding(top = 5.dp).size(CELL * 9, CELL * 2).background(if (on) onto(c.c, c.on) else if (lv == 0) pal.line else LEVELS[lv])) } } }
@Composable private fun Icon24(c: Cat, tint: Color) = androidx.compose.material3.Icon(c.icon, null, Modifier.size(24.dp), tint = tint)

/** What stands in the sky above a page, and what of it stays when the page is scrolled. */
class SkyText(val sub: String, val big: String, val small: String = "", val line: Color = Color.Unspecified, /** A picture of its own in place of title and goal. */ val hero: (@Composable () -> Unit)? = null)
/** Over the whole width, although the list leaves a margin. */
private fun Modifier.bleed(side: Dp) = layout { m, c -> val w = c.maxWidth + 2 * side.roundToPx(); val p = m.measure(c.copy(minWidth = w, maxWidth = w)); layout(c.maxWidth, p.height) { p.place(-side.roundToPx(), 0) } }
/** The pages that go up to the edge, so that nothing is drawn behind the clock there. */ val SKIES = mutableStateListOf<String>()
/** A page under the sky. */
@Composable fun SkyPage(title: String, back: Boolean, top: (@Composable () -> Unit)?, state: LazyListState, head: SkyText, content: LazyListScope.() -> Unit) { val ctx = LocalCtx.current; val g = flightNow(ctx); val main = ctx.nav.top !is Page.Sub && ctx.nav.top !is Page.Log; val line = if (head.line == Color.Unspecified) pal.go else head.line; val big = bigText(); val long = tr(title).length > 11; val place = placeOf(ctx.nav.top); LaunchedEffect(place) { if (place !in SKIES) SKIES += place }
    Box(Modifier.fillMaxSize()) { LazyColumn(Modifier.fillMaxSize().imePadding(), state, PaddingValues(start = 14.dp, end = 14.dp, bottom = if (Pending.all.isEmpty()) 130.dp else 240.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "sky") { if (head.hero != null) Box(Modifier.bleed(14.dp)) { head.hero.invoke() } else SkyHead(title, head.sub, g, Modifier.bleed(14.dp), back = if (back && !main) ({ ctx.nav.back(); Unit }) else null, dog = if (big || main || long) null else ({ PageSeat(ctx, title) })) }
            if (top != null) item { top() }
            content() }
        val gone by remember(state) { derivedStateOf { state.firstVisibleItemIndex > 0 } }; androidx.compose.animation.AnimatedVisibility(gone, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) { SmallHead(head.big, head.small, g, line) } } }

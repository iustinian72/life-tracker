package com.lifetracker.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/**
 * A page under the sky of Home, in place of the plain row with a title. [PageList] in Lite and Pico, which keep their calm look.
 * The items are the same as there: [top] is the second one. [small]: what stands next to the title once the page is scrolled.
 */
@Composable fun SkyList(title: String, sub: String = "", small: String = "", state: LazyListState = rememberLazyListState(), side: (@Composable () -> Unit)? = null, top: (@Composable () -> Unit)? = null, content: LazyListScope.() -> Unit) { if (LocalPlain.current) { PageList(title, top = top, state = state, content = content); return }
    val ctx = LocalCtx.current; val g = flightNow(ctx); val main = ctx.nav.top !is Page.Sub && ctx.nav.top !is Page.Log
    Box(Modifier.fillMaxSize()) { LazyColumn(Modifier.fillMaxSize().imePadding(), state, PaddingValues(start = 14.dp, end = 14.dp, bottom = if (Pending.all.isEmpty()) 130.dp else 240.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SkyHead(title, sub, g, Modifier.wide(), back = if (main) null else ({ ctx.nav.back() }), side = side) }; if (top != null) item { top() }; content() }
        val gone by remember { derivedStateOf { state.firstVisibleItemIndex > 0 } }; AnimatedVisibility(gone, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) { SmallHead(title, small, g) } } }

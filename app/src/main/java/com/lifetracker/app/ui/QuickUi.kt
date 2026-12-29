package com.lifetracker.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** Tools that open over any screen. Nothing here writes to a day except the timer, which asks first. */
@Composable fun QuickActions(ctx: Ctx, what: String, set: (String?) -> Unit) { val close = { set(null) }
    when (what) { "Timer" -> TimerSheet(ctx, close); "Breathe" -> BreatheSheet(ctx, close); "Afford" -> AffordSheet(ctx, close); "Break" -> BreakSheet(ctx, close); else -> LaunchedEffect(what) { close() } } }

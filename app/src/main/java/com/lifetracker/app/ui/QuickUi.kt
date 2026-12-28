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

private class Act(val name: String, val label: String, val c: Cat?, val icon: ImageVector) { val color get() = if (name == "Water" || c == null) Cat.PROD.c else c.c }
private val ACTS = listOf(Act("Water", "+250 ml", Cat.NUTR, Icons.Rounded.WaterDrop), Act("Expense", "Expense", Cat.FIN, Icons.Rounded.ShoppingBag), Act("Mood", "Mood", Cat.MOOD, Icons.Rounded.Mood), Act("Habits", "Habits", Cat.HABITS, Icons.Rounded.CheckCircle),
    Act("Steps", "Steps", Cat.HEALTH, Icons.AutoMirrored.Rounded.DirectionsWalk), Act("Weight", "Weight", Cat.HEALTH, Icons.Rounded.MonitorWeight), Act("Income", "Income", Cat.FIN, Icons.Rounded.Payments), Act("Saving", "Saving", Cat.FIN, Icons.Rounded.Savings), Act("Afford", "Can I afford it?", Cat.FIN, Icons.Rounded.QuestionAnswer), Act("Timer", "Timer", null, Icons.Rounded.Timer), Act("Breathe", "Breathe", null, Icons.Rounded.Air))

/** The four things people add most, one tap from Home. */
private fun run(ctx: Ctx, n: String) = if (n == "Water") { ctx.quick(null); ctx.addWater(ctx.data.cup.toDouble()) } else ctx.quick(n)

/** Sheets that open over any screen. */
@Composable fun QuickActions(ctx: Ctx, what: String, set: (String?) -> Unit) { val d = ctx.today; val st = ctx.store; val l = st.day(d); fun put(f: (DayLog) -> DayLog) = ctx.log(d, f)
val close = { set(null) }
    if (what.startsWith("cat:")) { val c = Cat.valueOf(what.drop(4)); Sheet(c.label, close, c.icon) { CatLog(ctx, c); BigButton("Done", c.c, icon = Icons.Rounded.Check) { close() } }; return }
    when (what) {
        "Timer" -> TimerSheet(ctx, close); "Breathe" -> BreatheSheet(ctx, close)
        "menu" -> Sheet("Quick add", close) { ACTS.filter { it.c == null || it.c in ctx.cats }.chunked(4).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { a -> ActionTile(if (a.name == "Water") "+${ctx.data.cup} ml" else a.label, a.icon, a.color, Modifier.weight(1f).rise(), pal.sunk) { run(ctx, a.name) } }; repeat(4 - r.size) { Spacer(Modifier.weight(1f)) } } }
            val own = ctx.data.live.filter { it.kind == "count" }.take(4); if (own.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { own.forEach { t -> ActionTile("+1 ${t.name}", t.icon, t.c, Modifier.weight(1f).rise(), pal.sunk) { ctx.undoable("+1 ${t.name}") { ctx.log(d) { x -> x.track(t.id, (x.own[t.id] ?: 0.0) + 1) } } } }; repeat(4 - own.size) { Spacer(Modifier.weight(1f)) } }
            BigButton("Open the full log", icon = Icons.Rounded.EditNote) { close(); ctx.nav.go(Page.Log(d)) } }
        "Water" -> LaunchedEffect(Unit) { ctx.addWater(ctx.data.cup.toDouble()); set(null) }
        "Afford" -> AffordSheet(ctx, close)
        "Break" -> BreakSheet(ctx, close)
        "Expense", "Income", "Saving" -> TxSheet(Tx(date = d, type = what)) { set(null) }
        "Weight" -> NumSheet("Weight", "kg", l.weight ?: ctx.e.lastWeight[ctx.e.ti].orNull(), c = Cat.HEALTH.c, max = 300.0, onClose = close) { v -> set(null); ctx.undoable("Weight saved") { put { it.copy(weight = v) } } }
        "Steps" -> NumSheet("Steps", "", l.steps, listOf(500.0, 1000.0, 5000.0), Cat.HEALTH.c, max = 100000.0, onClose = close) { v -> set(null); ctx.undoable("Steps saved") { put { it.copy(steps = v) } } }
        "Mood" -> Sheet("How are you?", close, Icons.Rounded.Mood) { CompositionLocalProvider(LocalTint provides Cat.MOOD.mark) { MoodRatings(l, d) { f -> put(f) } }; BigButton("Done", Cat.MOOD.c) { close() } }
        else -> Sheet("Habits today", close) { CompositionLocalProvider(LocalTint provides Cat.HABITS.mark) { HabitTicks(d) }; BigButton("Done", Cat.HABITS.c) { close() } }
    } }

package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

private fun km(x: Double) = String.format(java.util.Locale.US, "%.2f", x).trimEnd('0').trimEnd('.')

/** A run: one tap when it was like the last one, exact to the second when it wasn't, and what it means next to the others. */
@Composable fun RunCard(ctx: Ctx, l: DayLog, d: Int, c: Cat, slide: @Composable () -> Unit, set: ((DayLog) -> DayLog) -> Unit) { val past = remember(ctx.data.days, d) { runsOf(ctx.data, d - 1) }; val last = past.lastOrNull { it.km != null && it.min != null }; val lite = LocalPlain.current; val on = l.run || l.runMin != null || l.runKm != null || l.runSpeed != null
    Column(Modifier.fillMaxWidth().clip(R20).background(if (on) pal.sunk.copy(alpha = .5f) else androidx.compose.ui.graphics.Color.Transparent).padding(if (on) 12.dp else 0.dp), Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.AutoMirrored.Rounded.DirectionsRun, null, Modifier.size(24.dp), tint = c.mark); Txt("Run", T.h2, m = Modifier.weight(1f).padding(start = 10.dp)); if (on) RoundBtn(Icons.Rounded.Close, "Take the run out", pal.card, size = 38.dp) { set { it.copy(run = false, runMin = null, runKm = null, runSpeed = null) }; ctx.store.edit { it.runNote(d, null, 0) } } else Pill("Add a run", icon = Icons.Rounded.Add) { set { it.copy(run = true) } } }
        if (!on || l.runMin == null && l.runKm == null) last?.let { r -> Row(Modifier.fillMaxWidth().tap(R16, give = .98f) { set { it.copy(run = true, runKm = round(r.km!! * 100) / 100, runMin = r.min, runSpeed = null) }; Sound.of(Snd.TICK) }.border(1.dp, pal.line, R16).padding(13.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Replay, null, Modifier.size(20.dp), tint = pal.dim); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt("Like last time", T.small, pal.dim); Txt("${km(r.km!!)} km in ${hms(r.min!!)}", T.h3) }; Txt(Fmt.dm(r.day), T.small, pal.dim) } }
        if (on) { slide(); RunFields(l, c.mark, set)
            if (!lite) { val kind = ctx.data.runKind(d); val hard = ctx.data.runEffort(d); Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(7.dp)) { RunKind.entries.forEach { k -> Pill(k.label, k == kind, c.c, c.on, null, pad = 13.dp) { ctx.store.edit { it.runNote(d, if (k == kind) null else k, hard) } } } }; if (kind != null) Txt(kind.text, T.small, pal.dim)
                Column { Row { Txt("How hard it felt", T.small, pal.dim, Modifier.weight(1f)); Txt(if (hard == 0) "–" else "$hard of 10", T.small) }; Row(Modifier.fillMaxWidth().padding(top = 6.dp).height(40.dp), Arrangement.spacedBy(3.dp)) { for (i in 1..10) Box(Modifier.weight(1f).fillMaxHeight().clickable(onClickLabel = "$i") { ctx.store.edit { it.runNote(d, kind, if (hard == i) 0 else i) } }.semantics { spoken = "$i of 10"; selected = hard == i; role = Role.RadioButton }, Alignment.BottomCenter) { Box(Modifier.fillMaxWidth().fillMaxHeight(.28f + .072f * i).background(if (i <= hard) c.mark else pal.line, RoundedCornerShape(4.dp))) } } } }
            l.asRun(d)?.let { now -> runSays(past, now)?.let { Txt(it, T.h3, m = Modifier.padding(top = 2.dp)) }; if (!lite) RunStrip(ctx, past, now, c) } } } }
/** The last ten runs by distance, today's in full colour. */
@Composable private fun RunStrip(ctx: Ctx, past: List<RunDay>, now: RunDay, c: Cat) { val l = (past.filter { it.km != null }.takeLast(9) + now).filter { it.km != null }; if (l.size < 3) return; val top = l.maxOf { it.km!! }; val hue = c.mark; val line = pal.line; val say = l.joinToString(", ") { "${km(it.km!!)} km" }
    Canvas(Modifier.fillMaxWidth().height(58.dp).semantics { contentDescription = say }) { val w = size.width / 10; l.forEachIndexed { i, r -> val h = max(4.dp.toPx(), size.height * (r.km!! / top).toFloat()); drawRoundRect(if (r === now) hue else line, Offset(i * w + 1.dp.toPx(), size.height - h), Size(w - 2.dp.toPx() * 2, h), CornerRadius(4.dp.toPx())) } }
    val mon = now.day.date().withDayOfMonth(1).ep(); val sum = (past.filter { it.day >= mon } + now).sumOf { it.km ?: 0.0 }; val goal = ctx.data.goal(G.RUN, now.day); Txt((if (goal != null && goal > 0) "${km(sum)} of ${km(goal)} km this month" else "${km(sum)} km this month") + ". " + tr("Your last ${l.size} runs, by distance"), T.small, pal.dim) }

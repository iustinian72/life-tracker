package com.lifetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

// ---------- experiments with on and off days ----------
private val LAB = Color(0xFF6D2FC0)

/** What an experiment measures, in words. */
fun metricName(ctx: Ctx, m: String) = if (m.startsWith("own:")) ctx.data.trackers.firstOrNull { it.id == m.drop(4) }?.name ?: "A deleted tracker" else S.entries.firstOrNull { it.name == m }?.label ?: m
private fun metricSay(ctx: Ctx, m: String, v: Double) = if (m.startsWith("own:")) ctx.data.trackers.firstOrNull { it.id == m.drop(4) }?.say(v) ?: Fmt.trim(v) else S.entries.firstOrNull { it.name == m }?.let { Fmt.stat(it, v) } ?: Fmt.trim(v)

/** Today's instruction, on Home and on the lab page. */
@Composable fun TrialCard(ctx: Ctx) { val t = ctx.data.trialOn(ctx.today) ?: return; val on = t.on(ctx.today) ?: return; val miss = ctx.today in t.missed
    Row(Modifier.rise().fillMaxWidth().tap(R20, give = .97f) { ctx.nav.go(Page.Sub("Experiment Lab")) }.background(if (on && !miss) LAB else pal.card).padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) { val ink = if (on && !miss) Color.White else pal.ink; val dim = if (on && !miss) Color.White else pal.dim
        Icon(Icons.Rounded.Science, null, tint = if (on && !miss) Color.White else pal.go)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt((if (miss) "Left out today" else if (on) "On day" else "Off day, do as you usually would") + ", ${ctx.today - t.start + 1} of ${t.days}", T.small, dim); Txt(t.what, T.h3, ink, max = 2) }
        TextButton({ ctx.store.edit { it.setTrial(t.copy(missed = if (miss) t.missed - ctx.today else t.missed + ctx.today)) } }) { Txt(if (miss) "Count it" else "Missed it", T.small, dim) } } }

@Composable fun LabScreen(metric: String = "") { val ctx = LocalCtx.current; val run = ctx.data.trialOn(ctx.today); val old = ctx.data.trials.filter { it !== run }.reversed(); var new by remember { mutableStateOf(metric.isNotEmpty() && run == null) }; var stop by remember { mutableStateOf(false) }; var drop by remember { mutableStateOf<Trial?>(null) }
    PageList("Experiment Lab") {
        if (run == null) item { Panel(color = LAB, on = Color.White) { Icon(Icons.Rounded.Science, null, Modifier.pop().size(46.dp)); Txt("Does it really help you?", T.h1, m = Modifier.padding(top = 8.dp)); Txt("Pick one change and one thing to watch. The app decides by chance which days are on and which are off, so luck and good weeks can't take the credit.", T.body, m = Modifier.padding(top = 6.dp)); Spacer(Modifier.height(14.dp)); BigButton("Start an experiment", Color.White, LAB, icon = Icons.Rounded.PlayArrow) { new = true } } }
        else item { val k = (ctx.today - run.start + 1).coerceIn(0, run.days); Panel { Txt(run.what, T.h1); Txt("Watching ${metricName(ctx, run.metric).lowercase()}" + if (run.next) ", the day after" else "", T.body, pal.dim); Spacer(Modifier.height(14.dp)); Days(ctx, run); Spacer(Modifier.height(12.dp))
            Txt(if (k == 0) "Starts ${Fmt.wdm(run.start)}" else "Day $k of ${run.days}. The answer comes on ${Fmt.wdm(run.shows(run.end) + 1)}.", T.h3); Txt("Results stay hidden until then. Looking early makes luck look like an answer.", T.small, pal.dim, Modifier.padding(top = 4.dp)) } }
        if (run != null) item { TrialCard(ctx) }
        if (run != null) item { TextButton({ stop = true }, Modifier.fillMaxWidth()) { Txt("Stop this experiment", T.h3, LEVELS[1]) } }
        old.forEach { t -> item(key = t.id) { Answered(ctx, t) { drop = t } } }
        item { Note("One change at a time, and nothing your doctor told you to do or not to do. The app describes what happened, it doesn't give medical advice.") } }
    if (new) NewTrial(ctx, metric) { new = false }
    if (stop && run != null) Ask("Stop this experiment?", "You'll see what it found so far, marked as stopped early.", "Stop", true, { stop = false }, Icons.Rounded.StopCircle) { stop = false; ctx.undoable("Experiment stopped") { ctx.store.edit { it.setTrial(run.copy(ended = ctx.today)) } } }
    drop?.let { t -> Ask("Delete this experiment?", "Your days stay as they are.", "Delete", true, { drop = null }) { drop = null; ctx.undoable("Experiment deleted") { ctx.store.edit { a -> a.copy(trials = a.trials.filter { it.id != t.id }) } } } } }

/** Every day as a dot: filled is on, a ring is off. Days to come stay a secret. */
@Composable private fun Days(ctx: Ctx, t: Trial) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { (0 until t.days).chunked(14).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { r.forEach { k -> val d = t.start + k; val on = t.on(d); val ahead = d > ctx.today
    Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(if (ahead) pal.sunk else if (d in t.missed || on == null) pal.line else if (on) LAB else Color.Transparent).border(if (d == ctx.today) 3.dp else 2.dp, if (d == ctx.today) pal.ink else if (!ahead && on == false && d !in t.missed) LAB else Color.Transparent, CircleShape).semantics { spoken = Fmt.wdm(d) + if (ahead) "" else if (d in t.missed) ", left out" else if (on == true) ", on" else ", off" }) }; repeat(14 - r.size) { Spacer(Modifier.weight(1f)) } } } }

@Composable private fun Answered(ctx: Ctx, t: Trial, drop: () -> Unit) { val a = remember(ctx.snap, t) { ctx.e.answer(t) }; val early = t.ended != null; val lv = if (a == null || !a.real) 0 else if (a.better > 0) 5 else if (a.better < 0) 1 else 6
    Panel { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(t.what, T.h2); Txt("${Fmt.dm(t.start)} to ${Fmt.date(min(t.end, t.ended ?: t.end))}" + if (early) ", stopped early" else "", T.small, pal.dim) }; RoundBtn(Icons.Rounded.DeleteOutline, "Delete this experiment", Color.Transparent, pal.dim, 44.dp, drop) }
        Spacer(Modifier.height(10.dp)); LevelTag(if (a == null) "Not enough days" else if (!a.real) "No difference found" else if (a.better > 0) "It helped" else if (a.better < 0) "It made things worse" else "It made a difference", lv, T.h2, if (lv == 6) "" else levelMark(lv))
        if (a == null) { Txt("It takes at least five on days and five off days with ${metricName(ctx, t.metric).lowercase()} logged.", T.small, pal.dim, Modifier.padding(top = 8.dp)); return@Panel }
        Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf(Triple("On days", a.on, a.daysOn), Triple("Off days", a.off, a.daysOff)).forEach { (n, v, k) -> Column(Modifier.weight(1f).clip(R20).background(pal.sunk).padding(12.dp)) { Txt(n, T.small, pal.dim); Txt(metricSay(ctx, t.metric, v), T.h1, max = 1); Txt("$k ${if (k == 1) "day" else "days"}", T.tiny, pal.dim) } } }
        val p = a.test?.p ?: 1.0
        Txt(if (a.real) (if (p < .001) "Chance alone would do this less than 1 time in 1,000." else "Chance alone would do this about 1 time in ${Fmt.n0(1 / p)}.") + (if (early) " It was stopped early, so take it with a grain of salt." else "") else "Either it does nothing for you or the effect is small. With this many days, a difference under about ${metricSay(ctx, t.metric, a.least)} stays hidden.", T.small, pal.dim, Modifier.padding(top = 10.dp))
        if (LocalEdition.current == Edition.ACE && a.test != null) Txt("r = ${Fmt.signed2(a.test.r)}, n = ${a.test.n}, p = ${"%.3f".format(java.util.Locale.US, p)}, worth ${Fmt.n0(a.test.eff)} independent days", T.small, pal.dim, Modifier.padding(top = 4.dp)) } }

@Composable private fun NewTrial(ctx: Ctx, metric: String, close: () -> Unit) { var what by remember { mutableStateOf("") }; var m by remember { mutableStateOf(metric) }; var next by remember { mutableStateOf(false) }; var weeks by remember { mutableIntStateOf(4) }; var block by remember { mutableIntStateOf(1) }; val soon = max(ctx.today, if (ctx.store.demo) 0 else LOCK); var start by remember { mutableIntStateOf(if (soon > ctx.today) soon else ctx.today + 1) }
    val opts = TRIAL_STATS.filter { it.cat in ctx.cats }.map { it.name } + ctx.data.live.map { "own:" + it.id }
    fun watch(x: String) { m = x; next = OVERNIGHT.any { it.name == x } }
    Sheet("New experiment", close, Icons.Rounded.Science) {
        Txt("What do you want to try?", T.h3); Field(what, "No phone after 22:00") { what = it.take(60).replace("\n", " ") }
        if (what.isEmpty()) { val l = TRIAL_IDEAS.filter { it.metric.name in opts }; Choice(l, null, label = { it.what }) { i -> what = tr(i.what); m = i.metric.name; next = i.next } }
        if (what.isNotBlank()) {
            Txt("What should it change?", T.h3); Choice(opts, m, label = { metricName(ctx, it) }) { watch(it) }
            if (m.isNotEmpty()) Toggle("It shows the day after", next, sub = if (OVERNIGHT.any { it.name == m }) "The night belongs to the morning it ends on" else "Turn on for things that work overnight", icon = Icons.Rounded.SkipNext) { next = it }
            Txt("For how long?", T.h3); Choice(listOf(2, 4, 6), weeks, label = { "$it weeks" }) { weeks = it }; Txt(when (weeks) { 2 -> "Only a very big effect shows up in two weeks."; 4 -> "Enough for a clear effect."; else -> "Best for smaller effects." }, T.small, pal.dim)
            if (LocalEdition.current == Edition.ACE) { Txt("Switch after", T.h3); Choice(listOf(1, 2), block, label = { if (it == 1) "1 day" else "$it days" }) { block = it } }
            Choice(listOf(soon, soon + 1), start, label = { if (it == ctx.today) "Start today" else if (it == ctx.today + 1) "Start tomorrow" else "Start ${Fmt.wdm(it)}" }) { start = it }
        }
        val ok = what.isNotBlank() && m in opts; BigButton("Start", LAB, icon = Icons.Rounded.PlayArrow, enabled = ok) { val pairs = weeks * 7 / (2 * block); ctx.store.edit { it.setTrial(Trial(what = what.trim(), metric = m, start = start, block = block, pairs = pairs, next = next)) }; ctx.say("The app tells you each day whether it's on or off"); close() }
        if (!ok && what.isNotBlank()) Txt("Choose what it should change.", T.small, pal.dim) } }

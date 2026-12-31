package com.lifetracker.app.ui

import android.content.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lifetracker.app.Reminder
import com.lifetracker.app.data.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/*
 * The first month on Home. Only one of these shows at a time, the one that is most useful today.
 */

/** The next step, a memory of the best day, the letter of the week or one more part of life. */
@Composable fun MonthCards(ctx: Ctx) { val st = ctx.store; if (st.edition == Edition.PICO) return; val c = LocalContext.current; val today = ctx.today
    if (Reminder.missed(c) > 0) { MissedNote(ctx, true); return }
    if (!st.demo && flies(st.edition) && st.pref("moonoffer").isEmpty()) { val tip = remember(ctx.snap) { firstFlight(ctx.snap, false) }; if (tip != null) { FlightOffer(ctx, tip); return } }
    val step by produceState<NextStep?>(null, ctx.snap) { value = withContext(Dispatchers.Default) { runCatching { nextStep(ctx.snap) }.getOrNull() } }
    val s = step; if (s != null && st.pref("stepoff") != "$today" && ctx.home("step")) { StepCard(ctx, s); return }
    if (!ctx.home("letter")) return
    val monday = today - Fmt.wd(today) + 1; val letter = remember(ctx.snap) { if (Fmt.wd(today) <= 2 && st.pref("letter") != "$monday") weekLetter(ctx.snap, monday - 7) else null }; if (letter != null) { LetterCard(ctx, letter) { st.setPref("letter", "$monday") }; return }
    if (st.demo) return
    val next = offer(ctx.data, ctx.e.daysLogged, st.pref("offerno").split(",").toSet(), st.pref("offerat").toIntOrNull() ?: 0); if (next != null) { OfferCard(ctx, next); return }
    val g = remember(ctx.snap) { glimpse(ctx.snap) }; if (g != null && st.pref("glimpse") != "${g.day}") GlimpseCard(ctx, g)
}

/** One thing to do today, with the reason from this person's own days. */
@Composable fun StepCard(ctx: Ctx, s: NextStep) { val c = s.stat.cat?.c ?: pal.btn; var why by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.rise().fillMaxWidth().clip(R28).background(c)) { Canvas(Modifier.matchParentSize()) { val y = size.height * .5f; val w = 6.dp.toPx(); drawLine(Color.White.copy(alpha = .22f), Offset(0f, y), Offset(34.dp.toPx(), y), w); drawLine(Color.White.copy(alpha = .22f), Offset(34.dp.toPx(), y), Offset(size.width, y), w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))) }
        Row(Modifier.fillMaxWidth().tap(R28, give = .98f) { why = !why }.semantics(true) { role = Role.Button }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(if (s.done) Icons.Rounded.Check else iconFor(s.stat.label) ?: Icons.Rounded.Flag, null, Modifier.pop(s.done).size(24.dp), tint = c) }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp).clip(R16).background(c).padding(horizontal = 6.dp)) { Txt(if (s.done) "Next stop, reached" else "Next stop", T.small, Color.White); Txt(s.text, T.h1, Color.White); AnimatedVisibility(why) { Txt(s.why, T.body, Color.White, Modifier.padding(top = 4.dp)) }; if (!why) Txt("Why this one?", T.small, Color.White.copy(alpha = .86f)) }
            RoundBtn(Icons.Rounded.Close, "Not today", Color.White.copy(alpha = .16f), Color.White, 40.dp) { ctx.store.setPref("stepoff", "${ctx.today}"); ctx.say("Another one tomorrow") } } } }

@Composable private fun GlimpseCard(ctx: Ctx, g: Glimpse) { val c = Cat.MOOD
    Panel(color = c.c, on = Color.White, pad = 16.dp, onClick = { ctx.nav.go(Page.Log(g.day)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.WbSunny, null, Modifier.pop().size(34.dp), tint = Color.White); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(Fmt.wdm(g.day), T.small); Txt(g.head, T.h2) }; RoundBtn(Icons.Rounded.Close, "Hide", Color.White.copy(alpha = .16f), Color.White, 40.dp) { ctx.store.setPref("glimpse", "${g.day}") } }
        g.facts.forEach { Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Check, null, Modifier.size(20.dp)); Txt(it, T.h3, m = Modifier.padding(start = 12.dp)) } }
        Txt("A memory, not a rule yet. That takes about a month.", T.small, Color.White.copy(alpha = .86f), Modifier.padding(top = 12.dp)) } }

@Composable private fun OfferCard(ctx: Ctx, k: Cat) { val st = ctx.store; fun done(no: Boolean) { st.setPref("offerat", "${ctx.e.daysLogged}"); if (no) st.setPref("offerno", (st.pref("offerno").split(",").filter { it.isNotEmpty() } + k.name).joinToString(",")) }
    Box(Modifier.rise().fillMaxWidth().clip(R28).background(k.c)) { Icon(k.icon, null, Modifier.align(Alignment.TopEnd).offset(20.dp, (-14).dp).requiredSize(130.dp).graphicsLayer { rotationZ = -14f }, tint = Color.White.copy(alpha = .1f))
        Column(Modifier.padding(20.dp)) { Txt("Ready for one more?", T.small, Color.White); Txt(k.label, T.huge, Color.White); Txt(OFFER_LINE.getValue(k), T.body, Color.White)
            Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) { BigButton("Not now", Color.White.copy(alpha = .18f), Color.White, Modifier.weight(1f), null) { done(true); ctx.say("It stays in Settings, whenever you like") }; BigButton("Add it", Color.White, k.c, Modifier.weight(1f), Icons.Rounded.Add) { done(false); st.setNum("off_" + k.name, 0.0); ctx.cheer(Cheer("${k.label} is on board", "It has its own line on Home now", k.icon, k.c)) } } } } }

/** Once, after a month: the mission that fits, with the reason. Whatever the answer, it doesn't come back; Moonshot stays in the bar below. */
@Composable private fun FlightOffer(ctx: Ctx, t: Tip) { val st = ctx.store; val x = t.plan; val sky = space()
    Box(Modifier.rise().fillMaxWidth().clip(R28).background(x.deep).drawBehind { stars(sky.value, 26) }) { Icon(x.sign, null, Modifier.align(Alignment.TopEnd).offset(14.dp, (-10).dp).requiredSize(130.dp).graphicsLayer { rotationZ = -14f }, tint = x.glow.copy(alpha = .2f)); Column(Modifier.padding(20.dp)) { Txt("A month of days. Ready for a flight?", T.small, x.glow); Txt(x.text, T.huge, Color.White); Txt(t.why, T.body, Color.White, Modifier.padding(top = 4.dp)); Txt("Two weeks, one small task at a time.", T.body, Color.White)
        Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) { BigButton("Not now", Color.White.copy(alpha = .18f), Color.White, Modifier.weight(1f), null) { st.setPref("moonoffer", "no"); ctx.say("Moonshot stays in the bar below") }; BigButton("Show me", Color.White, Color(0xFF14102A), Modifier.weight(1f), Icons.Rounded.RocketLaunch) { st.setPref("moonoffer", "yes"); st.setPref("moon.first", x.id); ctx.nav.go(Page.Moon) } } } } }

// ---------- the letter ----------
@Composable private fun LetterCard(ctx: Ctx, w: WeekLetter, close: () -> Unit) { var open by rememberSaveable { mutableStateOf(false) }
    Panel(pad = 16.dp, onClick = { open = true }) { Row(verticalAlignment = Alignment.CenterVertically) { Sym(Icons.Rounded.Drafts, size = 44.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("A letter about your week", T.h2); Txt(w.lines.getOrElse(1) { w.lines[0] }, T.small, pal.dim, max = 2) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } }
    if (open) LetterSheet(ctx, w) { open = false; close() } }

/** Written like a letter, with room for an answer that goes into today's note. */
@Composable fun LetterSheet(ctx: Ctx, w: WeekLetter, close: () -> Unit) { var t by rememberSaveable { mutableStateOf("") }
    Sheet(w.hello, close, Icons.Rounded.Drafts) { Txt("${Fmt.dm(w.from)} to ${Fmt.dm(w.from + 6)}", T.small, pal.dim)
        Column(Modifier.fillMaxWidth().clip(R20).background(pal.sunk).padding(20.dp), Arrangement.spacedBy(12.dp)) { w.lines.forEach { Txt(it, T.body) } }
        Txt(w.ask, T.h2, m = Modifier.padding(top = 6.dp)); Field(t, "A line is enough, and only for you", lines = 3) { t = it.take(600) }
        BigButton(if (t.isBlank()) "Done" else "Keep it in today's note", icon = if (t.isBlank()) Icons.Rounded.Check else Icons.Rounded.EditNote) { if (t.isNotBlank()) { val l = ctx.store.day(ctx.today); ctx.store.setDay(ctx.today, l.copy(note = listOf(l.note, t.trim()).filter { it.isNotBlank() }.joinToString("\n\n"))); ctx.say("It's in your journal") }; close() } } }

// ---------- the first experiment ----------
/** Core has one experiment: pick an idea, follow it for two weeks, open the answer. One that was stopped early doesn't count. All others, with the numbers, are in Ace. */
fun freeTrial(a: AppData) = a.trials.none { it.ended == null }
@Composable fun FirstLabScreen() { val ctx = LocalCtx.current; val st = ctx.store; val run = ctx.data.trialOn(ctx.today) ?: ctx.data.trials.lastOrNull { it.ended == null && it.start > ctx.today }; val wait = ctx.data.trials.lastOrNull { it.done(ctx.today) && it.ended == null && !ctx.data.opened(it) }; var pick by remember { mutableStateOf<TrialIdea?>(null) }; var drop by remember { mutableStateOf<Trial?>(null) }
    PageList("Try something") {
        item { Panel(color = Color(0xFF4A2A86), on = Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Science, null, Modifier.pop().size(44.dp)); Column(Modifier.padding(start = 16.dp)) { Txt("Two weeks, one answer", T.h1); Txt("Chance picks the days you do it. At the end you see if it really changed anything for you.", T.body) } } } }
        if (wait != null) item { Envelope(ctx, wait) }
        if (run != null) item { TrialDay(ctx, run) { drop = run } }
        else if (!freeTrial(ctx.data)) item { Note("That was the one experiment in Core. The whole lab is in Ace: as many as you like, your own questions and a tier list of everything you tested.") }
        else { val l = firstIdeas(ctx.data); if (l.isEmpty()) item { Empty("Turn on Health, Mood or Screen in Settings, and there is something to try.") } else item { Txt("Pick one", T.h2, m = Modifier.padding(start = 8.dp, top = 6.dp)) }
            items(l, key = { it.what }) { x -> val k = x.metric.cat ?: Cat.MOOD; Panel(pad = 14.dp, rise = false, onClick = { pick = x }) { Row(verticalAlignment = Alignment.CenterVertically) { Bullet(k, 44.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(x.what, T.h2); Txt("Does it change your ${x.metric.label.lowercase()}?", T.small, pal.dim) }; Icon(Icons.Rounded.ChevronRight, null, tint = pal.dim) } } } }
        val old = ctx.data.trials.filter { ctx.data.opened(it) }.reversed(); if (old.isNotEmpty()) { item { Txt("What you found out", T.h2, m = Modifier.padding(start = 8.dp, top = 6.dp)) }; items(old, key = { it.id }) { x -> Verdict(ctx, x) } }
        item { TextButton({ st.choose(Edition.ACE); ctx.say("Welcome to Ace. Switch back any time in Settings") }, Modifier.fillMaxWidth()) { Txt("Core has one experiment. All the others are in Ace", T.small, pal.go, align = TextAlign.Center) } } }
    pick?.let { x -> Sheet(x.what, { pick = null }, Icons.Rounded.Science) { Txt("Every two days are a pair. On one of them you do it, on the other everything stays as usual. The app tells you in the morning which is which.", T.body, pal.dim)
        KV("Watches", x.metric.label); KV("Starts", "Tomorrow"); KV("Answer", Fmt.wdm(ctx.today + 1 + 2 * FIRST_PAIRS + if (x.next) 1 else 0)); Txt("Two weeks find large effects. Small ones need longer.", T.small, pal.dim)
        BigButton("Start tomorrow", Color(0xFF6D2FC0), icon = Icons.Rounded.PlayArrow) { st.edit { it.setTrial(Trial(what = x.what, metric = x.metric.name, start = ctx.today + 1, block = 1, pairs = FIRST_PAIRS, next = x.next)) }; pick = null; ctx.cheer(Cheer("Tomorrow it starts", "Home tells you what to do each morning", Icons.Rounded.Science, Color(0xFF6D2FC0))) } } }
    drop?.let { x -> Ask("Stop this experiment?", "The days so far stay in your log, but there will be no answer.", "Stop", true, { drop = null }) { drop = null; ctx.undoable("Experiment stopped") { st.edit { it.dropTrial(x.id) } } } } }

/** What today asks for, and the fourteen days as a line with stops. */
@Composable fun TrialDay(ctx: Ctx, x: Trial, stop: (() -> Unit)? = null) { val on = x.on(ctx.today); val c = Color(0xFF6D2FC0); val k = (ctx.today - x.start).coerceIn(-1, x.days)
    Panel(color = if (on == true) c else pal.card, on = if (on == true) Color.White else pal.ink, onClick = if (stop == null) ({ ctx.nav.go(Page.Sub("Experiment Lab")) }) else null) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (on == null) Icons.Rounded.Event else if (on) Icons.Rounded.Bolt else Icons.Rounded.SelfImprovement, null, Modifier.pop(on).size(36.dp)); Column(Modifier.weight(1f).padding(start = 12.dp)) { Txt(if (on == null) "Starts tomorrow" else "Day ${k + 1} of ${x.days}", T.small); Txt(if (on == null) x.what else if (on) x.what else "Everything as usual today", T.h2); if (on == false) Txt("Leave \u201C${x.what}\u201D out. That's part of the test.", T.small) } }
        Spacer(Modifier.height(16.dp)); val line = if (on == true) Color.White.copy(alpha = .35f) else pal.line; val full = if (on == true) Color.White else c; val hole = if (on == true) c else pal.card
        Canvas(Modifier.fillMaxWidth().height(22.dp).semantics { spoken = "Day ${max(0, k + 1)} of ${x.days}" }) { val n = x.days; val r = 6.dp.toPx(); val s = (size.width - 2 * r) / (n - 1); drawLine(line, Offset(r, center.y), Offset(size.width - r, center.y), 4.dp.toPx()); for (i in 0 until n) { val o = Offset(r + s * i, center.y); if (i < k) drawCircle(full, r * .8f, o) else if (i == k) { drawCircle(full, r * 1.5f, o); drawCircle(hole, r * .7f, o) } else drawCircle(line, r * .8f, o) } }
        if (stop != null) TextButton(stop, Modifier.fillMaxWidth()) { Txt("Stop it", T.small, if (on == true) Color.White else pal.dim) } } }

/** The sealed answer. A tap opens it. */
@Composable fun Envelope(ctx: Ctx, x: Trial) { val sway by loop(2600, -1f, 1f); val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    Panel(color = Color(0xFFB4532A), on = Color.White, onClick = { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); ctx.store.edit { it.open(x) }; ctx.nav.go(Page.Sub("Experiment Lab")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.MarkEmailUnread, null, Modifier.size(48.dp).graphicsLayer { rotationZ = sway * 5 }); Column(Modifier.weight(1f).padding(start = 16.dp)) { Txt("Your answer is here", T.h1); Txt(x.what, T.body); Txt("Tap to open", T.small) } } } }

@Composable private fun Verdict(ctx: Ctx, x: Trial) { val s = S.entries.firstOrNull { it.name == x.metric }; val r = remember(ctx.snap, x) { ctx.e.labReport(x) }; val t = if (r == null || s == null || !r.real) null else if (r.better > 0) tone(5) else if (r.better < 0) tone(1) else tone(6)
    Panel(color = t?.soft ?: pal.card, on = t?.text ?: pal.ink, pad = 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (t == null) Icons.Rounded.Remove else if (r!!.better >= 0) Icons.Rounded.Verified else Icons.Rounded.DoNotDisturbOn, null, Modifier.pop().size(36.dp)); Column(Modifier.padding(start = 12.dp)) { Txt(x.what, T.small)
        if (r == null || s == null) { Txt("Too few days to tell", T.h2); Txt("At least six pairs of days need a value.", T.small) } else { val (a, b) = plainAnswer(r, x.what, s); Txt(a, T.h2); Txt(b, T.small); if (r.diff.ok) { Spacer(Modifier.height(12.dp)); Txt("With it: ${Fmt.stat(s, r.on)}", T.h3); Txt("Without: ${Fmt.stat(s, r.off)}", T.h3) } } } } } }

/** On Home in Core, until the one experiment is used: the invitation. The lab's own card shows the days and the envelope. */
@Composable fun FirstTrialCard(ctx: Ctx) { val st = ctx.store; if (st.edition != Edition.CORE) return; val d = ctx.data
    if (st.demo || !freeTrial(d) || ctx.e.daysLogged < 1 || ctx.e.daysLogged > 45 || st.pref("trialno") == "1" || firstIdeas(d).isEmpty()) return
    Panel(color = Color(0xFF4A2A86), on = Color.White, pad = 16.dp, onClick = { ctx.nav.go(Page.Sub("Experiment Lab")) }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Science, null, Modifier.pop().size(38.dp)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Find something out in two weeks", T.h2); Txt("Pick one small change. Chance picks the days, and you get an honest answer.", T.small) }; RoundBtn(Icons.Rounded.Close, "Hide", Color.White.copy(alpha = .16f), Color.White, 40.dp) { st.setPref("trialno", "1") } } } }

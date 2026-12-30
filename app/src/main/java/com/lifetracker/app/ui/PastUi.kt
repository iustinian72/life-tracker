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
 * Bring your past: a file from Daylio, Loop, StayFree or any table with a day in each row. You see what is in it before
 * anything is taken over, nothing you typed is ever replaced, and one tap takes it all back.
 */

private class From(val name: String, val how: String, val icon: ImageVector, val c: Color)
private val FROM = listOf(
    From("Daylio", "More, Export entries, CSV. Moods, notes and activities come along.", Icons.Rounded.Mood, Color(0xFF2E9E6B)),
    From("Loop Habit Tracker", "Settings, Export as CSV. Every tick finds its day.", Icons.Rounded.Checklist, Color(0xFF3564C9)),
    From("StayFree", "Settings, Export usage history, CSV. Hours on the phone for every day.", Icons.Rounded.PhoneAndroid, Color(0xFF7A3FD0)),
    From("A table of your own", "A CSV with a column for the date, and others named mood, steps, sleep, weight or water.", Icons.Rounded.TableChart, Color(0xFFB4532A)),
)

/** Opens a file and reads it away from the screen. */
@Composable fun rememberPast(ctx: Ctx, found: (Past) -> Unit): () -> Unit { val c = LocalContext.current; val scope = rememberCoroutineScope()
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) scope.launch { runCatching { withContext(Dispatchers.IO) { val b = c.contentResolver.openInputStream(u)!!.use { it.readBytes() }; require(b.size < 60_000_000) { "That file is too large." }; past(b, ctx.today) } }.fold(found) { ctx.say(it.message?.takeIf { m -> m.length < 200 } ?: "That file could not be read") } } }
    return { if (ctx.store.demo) ctx.say("Turn sample data off first") else runCatching { open.launch(arrayOf("*/*")) }.onFailure { ctx.say("This phone has no file window") } } }

@Composable fun PastScreen() { val ctx = LocalCtx.current; var got by remember { mutableStateOf<Past?>(null) }; val pick = rememberPast(ctx) { got = it }
    PageList("Bring your past") {
        item { Panel(color = pal.btn, on = Color.White) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.History, null, Modifier.pop().size(46.dp)); Column(Modifier.padding(start = 14.dp)) { Txt("Don't start from zero", T.h1); Txt("Days from another app count from the first minute. Patterns don't have to wait for months.", T.body) } }; Spacer(Modifier.height(14.dp)); BigButton("Choose a file", Color.White, pal.btn, icon = Icons.Rounded.FolderOpen) { pick() } } }
        item { Txt("Where to find it", T.h2, m = Modifier.padding(start = 8.dp, top = 6.dp)) }
        items(FROM, key = { it.name }) { f -> Panel(pad = 14.dp, rise = false) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(CircleShape).background(f.c), Alignment.Center) { Icon(f.icon, null, tint = Color.White) }; Column(Modifier.padding(start = 12.dp)) { Txt(f.name, T.h3); Txt(f.how, T.small, pal.dim) } } } }
        item { Txt("The file is read on this phone and then forgotten. Only empty fields are filled, so nothing you typed changes.", T.small, pal.dim, Modifier.padding(horizontal = 8.dp)) } }
    got?.let { PastSheet(ctx, it) { got = null } } }

/** What the file holds, before anything happens. */
@Composable fun PastSheet(ctx: Ctx, p: Past, done: (Boolean) -> Unit) { val days = p.all; val tint = pal.btn; val left = remember(p) { ctx.data.noRoom(p, ctx.today) }
    Sheet(p.from, { done(false) }, Icons.Rounded.History) { Txt(if (days.size == 1) "1 day" else "${Fmt.n0(days.size.toDouble())} days", T.giant); Txt("${Fmt.date(days.min())} to ${Fmt.date(days.max())}", T.body, pal.dim)
        val l = p.parts.filter { it.second > 0 }; if (l.isNotEmpty()) Panel(color = pal.sunk, pad = 14.dp) { l.forEach { (n, k) -> KV(n, if (k == 1) "1 day" else "${Fmt.n0(k.toDouble())} days") } }
        if (p.habits.isNotEmpty()) { Txt("Habits", T.h3, pal.dim); Txt(p.habits.filter { it !in left }.joinToString(", "), T.body, raw = true) }
        if (p.own.isNotEmpty()) { Txt("Become trackers", T.h3, pal.dim); Txt(p.own.keys.joinToString(", "), T.body, raw = true) }
        if (left.isNotEmpty()) Txt("No room for: ${left.take(6).joinToString(", ")}. There are 20 places.", T.small, tone(2).text)
        p.lost.forEach { Txt(it, T.small, pal.dim) }
        BigButton("Bring it in", icon = Icons.Rounded.Check) { val old = ctx.store.data; ctx.store.bring(p); ctx.store.mark("past"); ctx.cheer(Cheer("Welcome back, past", if (days.size == 1) "1 day is part of your story now" else "${Fmt.n0(days.size.toDouble())} days are part of your story now", Icons.Rounded.History, tint)); ctx.show(Msg("Your past is here") { ctx.store.putBack(old) }); done(true) } } }

package com.lifetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** On Home on the day a letter opens, until it is read. */
@Composable fun LetterHere(ctx: Ctx) { val l = remember(ctx.data.prefs) { Letter.ready(ctx.data.letters(), ctx.today) }; if (l.isEmpty()) return; val c = Cat.MOOD
    Panel(color = c.c, on = c.on, pad = 16.dp, onClick = { ctx.nav.go(Page.Sub("Letters")) }) { Row(verticalAlignment = Alignment.CenterVertically) { androidx.compose.material3.Icon(Icons.Rounded.MarkEmailUnread, null, Modifier.pop().size(34.dp)); Column(Modifier.weight(1f).padding(start = 14.dp)) { Txt("You have a letter", T.h2); Txt("Written by you on ${Fmt.date(l[0].written)}", T.small) } } } }

@Composable fun LettersScreen() { val ctx = LocalCtx.current; val all = remember(ctx.data.prefs) { ctx.data.letters() }; var new by rememberSaveable { mutableStateOf(false) }; var read by remember { mutableStateOf<Letter?>(null) }; var del by remember { mutableStateOf<Letter?>(null) }; var first by rememberSaveable { mutableStateOf("") }; val free = ctx.store.demo || ctx.today >= LOCK; val c = Cat.MOOD
    val (open, shut) = all.partition { it.opens <= ctx.today }
    PageList("Letters to yourself", top = { if (free) BigButton("Write a letter", c.c, c.on, icon = Icons.Rounded.Edit) { first = ""; new = true } }) {
        if (all.isEmpty()) { item { Empty("Write to the person you will be. The letter stays closed until the day you choose.") }; if (free) item { Panel { Txt("A first line", T.h2); Txt("Tap one and go on from there", T.small, pal.dim); OPENERS.forEach { o -> Txt(o.trim(), T.h3, m = Modifier.padding(top = 8.dp).fillMaxWidth().tap(R16, give = .98f) { first = tr(o.trim()) + " "; new = true }.background(pal.sunk).padding(14.dp)) } } } }
        if (open.isNotEmpty()) { item { Head("Yours to read", icon = Icons.Rounded.MarkEmailUnread) }; items(open.reversed(), key = { it.key }) { l -> Panel(pad = 16.dp) { KV("From ${Fmt.date(l.written)}", if (l.read) "Read again" else "Open", null, icon = if (l.read) Icons.Rounded.Drafts else Icons.Rounded.MarkEmailUnread) { read = l } } } }
        if (shut.isNotEmpty()) { item { Head("Still closed", "Not even you can peek", icon = Icons.Rounded.Lock) }; items(shut, key = { it.key }) { l -> SealedLetter(ctx, l) { del = l } } } }
    if (new) { var t by rememberSaveable { mutableStateOf(first) }; val ch = remember(ctx.today) { Letter.choices(ctx.today) }; var to by rememberSaveable { mutableIntStateOf(ch.last().second) }
        Sheet("Write a letter", { new = false }, Icons.Rounded.Edit) { Field(t, "Dear me,", lines = 6) { t = it.take(Diary.LONG) }; Txt("Opens", T.h3); Tabs(ch.map { it.second }.distinct(), to, label = { d -> ch.first { it.second == d }.first }, icon = { null }) { to = it }
            BigButton("Seal it", c.c, c.on, icon = Icons.Rounded.Mail, enabled = t.isNotBlank()) { ctx.undoable("Sealed until ${Fmt.date(to)}") { ctx.store.edit { it.send(ctx.today, to, t) } }; new = false } } }
    read?.let { l -> LaunchedEffect(l.key) { if (!l.read) { ctx.store.edit { it.open(l) }; Sound.of(Snd.OPEN) } }; Sheet("From ${Fmt.date(l.written)}", { read = null }, Icons.Rounded.Drafts) { Panel(color = pal.sunk) { Txt(l.text, raw = true) }; BigButton("Delete", pal.sunk, tone(1).text, icon = Icons.Rounded.Delete) { read = null; del = l } } }
    del?.let { l -> Ask("Delete this letter?", if (l.opens > ctx.today) "It is still closed. You would never find out what it says." else "It was written on ${Fmt.date(l.written)}.", "Delete", true, { del = null }) { del = null; ctx.undoable("Letter deleted") { ctx.store.edit { it.drop(l) } } } } }

/** The way in, from the Journal. */
@Composable fun LettersRow(ctx: Ctx) = Panel(pad = 14.dp) { val ls = remember(ctx.data.prefs) { ctx.data.letters() }; val shut = ls.count { it.opens > ctx.today }; KV("Letters to yourself", if (shut > 0) "$shut closed" else if (ls.isEmpty()) "New" else "${ls.size}", "Write one now, open it months later", icon = Icons.Rounded.Mail) { ctx.nav.go(Page.Sub("Letters")) } }

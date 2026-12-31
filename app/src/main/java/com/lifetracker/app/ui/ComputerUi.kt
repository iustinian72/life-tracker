package com.lifetracker.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Computer
import com.lifetracker.app.engine.*

/** Life Tracker Studio on a computer: connect once, then both stay the same by themselves. */
@Composable fun ComputerScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; var typed by remember { mutableStateOf("") }; var leave by remember { mutableStateOf(false) }; val step = Computer.step; val on = Computer.paired(st)
    DisposableEffect(Unit) { onDispose { if (Computer.step != Computer.Step.OFF) Computer.stop() } }
    PageList("Connect a computer") {
        if (step == Computer.Step.COMPARE || step == Computer.Step.WAIT) item { Panel { Txt("Is this number on your computer too?", T.h2); Txt(Computer.digits.let { it.take(3) + " " + it.drop(3) }, T.huge, pal.go, Modifier.fillMaxWidth().padding(vertical = 16.dp), align = TextAlign.Center); if (step == Computer.Step.WAIT) Txt("Now say yes on the computer.", T.small, pal.dim) else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BigButton("No", pal.sunk, pal.ink, Modifier.weight(1f), Icons.Rounded.Close) { Computer.say(false) }; BigButton("Yes, connect", m = Modifier.weight(1f), icon = Icons.Rounded.Check) { Computer.say(true) } } } }
        else if (on) item { Panel { Txt(st.pref("pc.name"), T.h2); val at = st.pref("pc.at").toLongOrNull(); val err = st.pref("pc.err"); Txt(if (Computer.busy) "Syncing…" else if (err == "version") "One of the two apps is older. Update both." else if (at == null) "Connected. The first sync comes next." else "Last synced " + android.text.format.DateFormat.format("dd/MM, HH:mm", at) + if (err == "away") ". Not reachable right now, it catches up later." else "", T.small, if (err == "version") tone(1).text else pal.dim)
            Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BigButton("Sync now", m = Modifier.weight(1f), icon = Icons.Rounded.Sync, enabled = !Computer.busy) { if (st.demo) ctx.say("Turn sample data off first") else Computer.sync(c, st) { n -> ctx.say(if (n < 0) "The computer didn't answer. Is it on, and on the same Wi-Fi?" else if (n == 0) "Everything is up to date" else "Updated from your computer") } }; BigButton("Disconnect", pal.sunk, pal.ink, Modifier.weight(1f), Icons.Rounded.LinkOff) { leave = true } } } }
        else item { Panel { Txt("Your days on a big screen", T.h2); Txt("Life Tracker Studio for Windows and Linux shows your years on one timeline. Connect it once over your home Wi-Fi and both stay the same by themselves.", T.body, pal.dim, Modifier.padding(top = 4.dp)); Spacer(Modifier.height(16.dp))
            listOf("On the computer, open Settings, Phone, and choose Connect a phone.", "Make sure both are on the same Wi-Fi.").forEachIndexed { i, s -> Row(Modifier.padding(vertical = 4.dp)) { Txt("${i + 1}", T.h3, pal.go, Modifier.width(24.dp)); Txt(s, T.body) } }; Spacer(Modifier.height(12.dp))
            if (step == Computer.Step.FAILED) Txt(Computer.why, T.small, tone(1).text, Modifier.padding(bottom = 12.dp)); BigButton(if (step == Computer.Step.SEARCH) "Looking…" else "Find my computer", icon = Icons.Rounded.Computer, enabled = step != Computer.Step.SEARCH) { if (st.demo) ctx.say("Turn sample data off first") else Computer.connect(c, st) } } }
        if (!on && step != Computer.Step.COMPARE && step != Computer.Step.WAIT) item { Panel { Txt("Not found?", T.h3); Txt("Type the address your computer shows.", T.small, pal.dim, Modifier.padding(bottom = 8.dp)); Field(typed, "192.168.1.20") { typed = it.filter { x -> x.isDigit() || x == '.' || x == ':' }.take(21) }; Spacer(Modifier.height(8.dp)); BigButton("Connect", pal.sunk, pal.ink, icon = Icons.Rounded.Link, enabled = typed.count { it == '.' } == 3 && step != Computer.Step.SEARCH) { if (st.demo) ctx.say("Turn sample data off first") else Computer.connect(c, st, typed) } } }
        if (!on) item { Panel { Txt("Not on your computer yet?", T.h3); Txt("Life Tracker Studio is free. Send yourself the link and open it on the PC.", T.small, pal.dim, Modifier.padding(bottom = 8.dp)); BigButton("Send me the link", pal.sunk, pal.ink, icon = Icons.Rounded.Share) { pass(ctx, c, "$STUDIO/releases/latest") } } }
        item { Txt("Everything between the two is encrypted and stays on your Wi-Fi. The app contacts only the computer you connect here, and nothing else on the internet.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
    }
    if (leave) Ask("Disconnect this computer?", "Both keep all their data. They just stop sharing changes.", "Disconnect", false, { leave = false }) { leave = false; Computer.forget(st) } }

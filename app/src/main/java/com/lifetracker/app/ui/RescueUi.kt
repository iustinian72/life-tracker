package com.lifetracker.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Store
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.Vault
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.max

// ---------- opening a backup, with or without a password ----------

/** [file] asks for a file, [read] takes text that is already here. */
class Opener(val file: () -> Unit, val read: (() -> String) -> Unit)

/** Reads a backup, asks for its password when it has one, and says what is wrong when it can't be opened. */
@Composable fun rememberOpener(say: (String) -> Unit, done: (String, Loaded) -> Unit): Opener {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); var locked by remember { mutableStateOf<String?>(null) }; var bad by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    fun why(x: Throwable) = (x as? BackupProblem)?.message ?: "That file could not be opened"
    fun take(get: () -> String) { scope.launch {
        runCatching { withContext(Dispatchers.IO) { val t = get(); if (Vault.locked(t)) t to null else t to openBackup(t) } }.fold({ (t, l) -> if (l == null) { bad = ""; locked = t } else done(t, l) }, { say(why(it)) }) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) take { c.contentResolver.openInputStream(u)!!.use { it.readBytes().decodeToString() } } }
    locked?.let { f -> Sheet("This backup has a password", { locked = null }, Icons.Rounded.Lock) { var p by remember { mutableStateOf("") }
        SecretField(p, "Password") { p = it; bad = "" }; if (bad.isNotEmpty()) Txt(bad, T.h3, tone(1).text)
        BigButton(if (busy) "Opening" else "Open", icon = Icons.Rounded.LockOpen, enabled = p.isNotEmpty() && !busy) { busy = true; scope.launch {
            runCatching { withContext(Dispatchers.Default) { Vault.unlock(f, p).let { it to openBackup(it) } } }.fold({ (t, l) -> locked = null; done(t, l) }, { bad = why(it) }); busy = false } } } }
    return Opener({ runCatching { pick.launch(arrayOf("*/*")) }.onFailure { say("This phone has no file picker") } }, ::take)
}

/** Shows dots instead of letters. */
@Composable fun SecretField(v: String, hint: String, set: (String) -> Unit) = BasicTextField(v, { set(it.take(100)) }, Modifier.fillMaxWidth().clip(R20).background(pal.sunk).semantics { spoken = hint }.padding(16.dp),
    textStyle = T.body.copy(color = pal.ink), singleLine = true, cursorBrush = SolidColor(pal.go), visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
    decorationBox = { f -> Box { if (v.isEmpty()) Txt(hint, T.body, pal.dim); f() } })

/** Turns the password for backups on and off. */
@Composable fun PasswordCard(ctx: Ctx) { val st = ctx.store; var ask by remember { mutableStateOf(false) }; var off by remember { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    Panel { Toggle("Password for backups", st.hasPassword, sub = if (st.hasPassword) "New backup files are encrypted. Older files stay as they were." else "Your mood, money and notes are plain text in a backup. A password locks them.", icon = Icons.Rounded.Lock) { if (st.demo) ctx.say("Turn sample data off first") else if (it) ask = true else off = true } }
    if (ask) Sheet("Choose a password", { ask = false }, Icons.Rounded.Lock) { var a by remember { mutableStateOf("") }; var b by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
        SecretField(a, "Password, at least 8 characters") { a = it }; SecretField(b, "The same one again") { b = it }
        Panel(color = tone(2).soft, on = tone(2).text, pad = 14.dp) { Row { Icon(Icons.Rounded.Warning, null); Txt("Write it down. If you forget it, nobody can open those backups, not even the app.", T.body, m = Modifier.padding(start = 10.dp)) } }
        val same = a == b; if (b.isNotEmpty() && !same) Txt("They don't match yet", T.small, pal.dim)
        BigButton(if (busy) "One moment" else "Turn it on", icon = Icons.Rounded.Check, enabled = a.length >= Vault.SHORTEST && same && !busy) { busy = true; scope.launch { st.setPassword(a); st.autoBackup(); busy = false; ask = false; ctx.say("New backups are locked") } } }
    if (off) Ask("Turn the password off?", "New backup files will be plain text again. Files you already have keep their password.", "Turn off", true, { off = false }, Icons.Rounded.LockOpen) { off = false; scope.launch { st.setPassword(null); ctx.say("New backups have no password") } } }

// ---------- when the data can't be opened ----------

/** One copy kept inside the app, in words. */
@Composable fun CopyRow(f: File, go: () -> Unit) { val n = f.name.removeSuffix(".json"); val day = runCatching { java.time.LocalDate.parse(n.take(10)).ep() }.getOrNull(); val why = n.drop(11)
    Panel(color = pal.sunk, pad = 14.dp, onClick = go) { KV(day?.let { Fmt.wdm(it) } ?: n, "${max(1, f.length() / 1024)} KB", if (why == "before-restore") "Before you restored a backup" else if (why.startsWith("before-")) "Before the update to ${why.drop(7)}" else "Daily copy", icon = Icons.Rounded.History) } }

/** Instead of a dead end: bring a copy back, or save what is there for someone who can help. */
@Composable fun BrokenScreen(st: Store) { val c = LocalContext.current; val scope = rememberCoroutineScope(); var msg by remember { mutableStateOf("") }; var ask by remember { mutableStateOf<Pair<String, Loaded>?>(null) }; val copies = remember { st.copyList() }
    val open = rememberOpener({ msg = it }) { t, l -> ask = t to l }
    val raw = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u -> if (u != null) scope.launch { msg = runCatching { withContext(Dispatchers.IO) { c.contentResolver.openOutputStream(u, "wt")!!.use { st.rawData(it) } } }.fold({ "Raw data saved" }, { "Not saved: ${it.message}" }) } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Icon(Icons.Rounded.BrokenImage, null, Modifier.size(56.dp), tint = tone(2).text); Txt("Your data could not be opened", T.huge, pal.ink); Txt("Nothing was deleted. Bring back a copy, or save the raw data first if you want someone to look at it.", T.body, pal.dim, Modifier.padding(top = 6.dp)) }
        item { Panel { Txt("Restore a copy", T.h2); if (copies.isEmpty()) Txt("The app has no copy of its own yet.", T.small, pal.dim) else Txt("The app made these by itself. The newest is on top.", T.small, pal.dim); Spacer(Modifier.height(10.dp)); Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { copies.forEach { f -> CopyRow(f) { open.read { f.readText() } } }; BigButton("Choose a backup file", if (copies.isEmpty()) pal.btn else pal.sunk, if (copies.isEmpty()) Color.White else pal.ink, icon = Icons.Rounded.Folder) { open.file() } } } }
        item { BigButton("Save the raw data", pal.card, pal.ink, icon = Icons.Rounded.SaveAlt) { runCatching { raw.launch("life-tracker-raw-${java.time.LocalDate.now()}.zip") }.onFailure { msg = "This phone has no file picker" } } }
        if (msg.isNotEmpty()) item { Txt(msg, T.h3, pal.ink) }
        item { Txt("For support: ${st.broken}", T.small, pal.dim) } }
    ask?.let { (t, l) -> Ask("Bring this one back?", "It has ${count(l.data)}. " + spanOf(l.data) + " The damaged file is kept aside.", "Restore", false, { ask = null }, Icons.Rounded.SettingsBackupRestore) { ask = null; st.restore(t) } } }

/** After opening with some rows left out. Shown once each time it happens. */
@Composable fun DamagedSheet(ctx: Ctx) { val st = ctx.store; val l = st.damaged; if (l.isEmpty() || st.demo) return; val c = LocalContext.current; val scope = rememberCoroutineScope()
    val raw = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u -> if (u != null) scope.launch { ctx.say(runCatching { withContext(Dispatchers.IO) { c.contentResolver.openOutputStream(u, "wt")!!.use { st.rawData(it) } } }.fold({ "Raw data saved" }, { "Not saved: ${it.message}" })) } }
    Sheet(if (l.size == 1) "One entry couldn't be read" else "${l.size} entries couldn't be read", { st.damaged = emptyList() }, Icons.Rounded.HealthAndSafety) {
        Txt("Everything else is fine. The original text is kept on this phone, and a backup may still have these entries.", T.body, pal.dim)
        Panel(color = pal.sunk, pad = 14.dp) { l.take(8).forEach { KV(it.what, "", icon = Icons.Rounded.ErrorOutline) }; if (l.size > 8) Txt("and ${l.size - 8} more", T.small, pal.dim) }
        BigButton("OK", icon = Icons.Rounded.Check) { st.damaged = emptyList() }
        BigButton("Open Backup", pal.sunk, pal.ink, icon = Icons.Rounded.SettingsBackupRestore) { st.damaged = emptyList(); ctx.nav.go(Page.Sub("Backup")) }
        BigButton("Save the raw data", pal.sunk, pal.ink, icon = Icons.Rounded.SaveAlt) { runCatching { raw.launch("life-tracker-raw-${java.time.LocalDate.now()}.zip") } } } }

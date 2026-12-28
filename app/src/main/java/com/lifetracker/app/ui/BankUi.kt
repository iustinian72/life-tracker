package com.lifetracker.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*

/** Brings in the CSV statement a bank lets you download. Nothing is added before you have seen it. */
@Composable fun BankScreen() = CompositionLocalProvider(LocalTint provides Cat.FIN.mark) { val ctx = LocalCtx.current; val c = LocalContext.current; val scope = rememberCoroutineScope(); val f = Cat.FIN; var file by remember { mutableStateOf<BankFile?>(null) }; val off = remember { mutableStateMapOf<String, Boolean>() }; val cats = remember { mutableStateMapOf<String, String>() }; var pick by remember { mutableStateOf<BankRow?>(null) }; var err by remember { mutableStateOf("") }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) scope.launch { runCatching { withContext(Dispatchers.IO) { val b = c.contentResolver.openInputStream(u)!!.use { it.readBytes() }; require(!(b.size > 1 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte())) { "That is an Excel file. Choose CSV when you export the statement." }; require(!(b.size > 4 && b.decodeToString(0, 4) == "%PDF")) { "That is a PDF. Choose CSV when you export the statement." }; val t = b.decodeToString().let { if ('\uFFFD' in it) String(b, charset("windows-1250")) else it }; bankFile(t, ctx.data, ctx.today) } }.fold({ x -> err = ""; file = x; off.clear(); cats.clear(); x.rows.forEach { if (it.known) off[it.tx.id] = true } }, { err = if (it is IllegalArgumentException) it.message ?: "" else "That file could not be read" }) } }
    fun of(r: BankRow) = r.tx.let { t -> cats[t.id]?.let { t.copy(category = it, kind = if (it in Plan.NEEDS) "Need" else "") } ?: t }
    PageList("Bank statement") { val x = file; if (x == null) { item { Panel { Txt("Skip the typing", T.h1); Txt("Download your statement as CSV from your bank's app or website, then choose the file here. The app reads it on this phone, finds the categories and skips what you already logged.", T.body, pal.dim, Modifier.padding(top = 4.dp, bottom = 14.dp)); BigButton("Choose the file", f.c, f.on, icon = Icons.Rounded.FileOpen) { if (ctx.store.demo) ctx.say("Turn sample data off first") else if (ctx.today < LOCK) ctx.say("Import opens on 1 January 2027") else runCatching { open.launch(arrayOf("*/*")) } }; if (err.isNotEmpty()) Txt(err, T.h3, tone(1).text, Modifier.padding(top = 12.dp)) } }
            item { Note("Banks name their columns differently. Revolut, ING and Banca Transilvania are the ones it was written for, and most others have the same columns.") }; return@PageList }
        val on = x.rows.filter { off[it.tx.id] != true }; item { Panel(color = f.c, on = f.on) { Txt("${on.size} of ${x.rows.size} payments", T.h1); Txt(listOfNotNull("${Fmt.n0(on.filter { it.tx.type == "Expense" }.sumOf { it.tx.amount })} lei spent, ${Fmt.n0(on.filter { it.tx.type == "Income" }.sumOf { it.tx.amount })} lei in.", x.rows.count { it.known }.let { if (it > 0) "$it already in your log." else null }, if (x.foreign > 0) "${x.foreign} in another currency were left out." else null, if (x.outside > 0) "${x.outside} are from before you started." else null, if (x.pending > 0) "${x.pending} never went through." else null).joinToString(" "), T.small) } }
        item { BigButton(if (on.isEmpty()) "Nothing new to add" else "Add ${on.size} to the log", f.c, f.on, icon = Icons.Rounded.Check, enabled = on.isNotEmpty()) { val l = on.map(::of); ctx.undoable("${l.size} added") { ctx.store.all { a -> val ids = l.map { it.id }.toSet(); a.copy(txs = a.txs.filter { it.id !in ids } + l) } }; ctx.store.mark("bank"); ctx.nav.back() } }
        item { Txt("Tap a row to change its category, or the circle to leave it out.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        items(x.rows, key = { it.tx.id }) { r -> val t = of(r); val yes = off[t.id] != true; Row(Modifier.fillMaxWidth().tap(R28, give = .98f) { if (t.type == "Expense") pick = r }.background(pal.card).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).tap(CircleShape, give = .85f) { if (yes) off[t.id] = true else off.remove(t.id) }.background(if (yes) f.c else pal.sunk).semantics { spoken = r.text; role = Role.Checkbox; toggleableState = androidx.compose.ui.state.ToggleableState(yes) }, Alignment.Center) { Icon(if (yes) Icons.Rounded.Check else Icons.Rounded.Add, null, tint = if (yes) Color.White else pal.dim) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(r.text.ifBlank { t.type }, T.h3, if (yes) pal.ink else pal.dim, max = 1, raw = r.text.isNotBlank()); Row(verticalAlignment = Alignment.CenterVertically) { val n = if (t.type == "Expense") t.category else if (t.type == "Transfer") "Card to cash" else "Income"; Icon(iconFor(n) ?: Icons.Rounded.ShoppingBag, null, Modifier.size(15.dp), tint = f.mark); Txt("${tr(n)}, ${tr(Fmt.dm(r.date))}" + if (r.known) ", " + tr("already logged") else "", T.small, pal.dim, Modifier.padding(start = 5.dp), 1, raw = true) } }
            Txt((if (r.amount > 0) "+" else "-") + Fmt.trim(kotlin.math.abs(r.amount)), T.h3, if (r.amount > 0) tone(5).text else if (yes) pal.ink else pal.dim) } } }
    pick?.let { r -> Sheet(r.text.ifBlank { "Category" }, { pick = null }, iconFor(of(r).category)) { Choice(ctx.data.categories, of(r).category, f.c, f.on) { k -> file?.rows?.filter { it.text.equals(r.text, true) && it.tx.type == "Expense" }?.forEach { cats[it.tx.id] = k }; pick = null }; val n = file?.rows?.count { it.text.equals(r.text, true) } ?: 1; if (n > 1) Txt("All $n from here change together, and the app remembers it next time.", T.small, pal.dim) else Txt("The app remembers it next time.", T.small, pal.dim) } } }

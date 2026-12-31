package com.lifetracker.app.ui

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import java.io.File

/** The sheet as a picture, sharp enough for paper: 200 dots an inch. */
private fun sheet(draw: DrawScope.() -> Unit): ByteArray { val w = 1654; val h = 2339; val b = ImageBitmap(w, h); CanvasDrawScope().draw(Density(1f, 1f), LayoutDirection.Ltr, Canvas(b), Size(w.toFloat(), h.toFloat()), draw); return java.io.ByteArrayOutputStream().also { b.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }.toByteArray().let { pdfPage(it, w, h, "Life Tracker") } }

/** One page to take to a doctor or therapist. The person picks the weeks and what goes on it, and nothing leaves the phone until they send it. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun VisitScreen() { val ctx = LocalCtx.current; val st = ctx.store; val c = LocalContext.current; val sc = rememberCoroutineScope()
    val span = st.pref("visit.days").toIntOrNull() ?: 30; val off = st.pref("visit.off").split(",").filter { it.isNotEmpty() }.toSet(); var ask by remember { mutableStateOf(st.pref("visit.ask")) }; val sn = ctx.snap; val named = st.pref("visit.name") != "0"
    val all = remember(sn, span) { Visit(sn, span).choice }; val v = remember(sn, span, off, ask) { Visit(sn, span, off, ask.lines().map { it.trim() }.filter { it.isNotEmpty() }) }; val kit = cardKit(remember(sn) { lookOf(sn) }); val name = if (st.demo) tr("Sample data") else if (named) ctx.data.name else ""; var busy by remember { mutableStateOf(false) }
    fun make(done: suspend (ByteArray) -> Unit) { if (busy) return; busy = true; sc.launch { try { done(sheet { visitPage(v, name, kit) }) } catch (e: CancellationException) { throw e } catch (_: Exception) { ctx.say("That didn't work. Try another app.") } finally { busy = false } } }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { u -> if (u != null) make { b -> withContext(Dispatchers.IO) { (c.contentResolver.openOutputStream(u, "wt") ?: error("closed")).use { it.write(b) } }; ctx.say("Saved") } }
    fun send() = make { b -> val u = withContext(Dispatchers.IO) { val f = File(File(c.cacheDir, "share").apply { mkdirs() }, "my-last-$span-days.pdf"); f.writeBytes(b); FileProvider.getUriForFile(c, c.packageName + ".files", f) }; c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = ClipData.newRawUri("", u) }, tr("Send as PDF"))) }
    PageList("For your doctor") {
        item { Txt("One sheet with your sleep, mood and days, to take along or send ahead. You choose what's on it.", T.body, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        if (all.isEmpty()) { item { Empty("It needs at least three days with something written down.") }; return@PageList }
        item { Choice(Visit.SPANS, span, label = { "$it days" }) { st.setPref("visit.days", "$it") } }
        item { Panel { Txt("What do you want to ask?", T.h2); Txt("One question per line. They stand at the top, so none is forgotten.", T.small, pal.dim, Modifier.padding(bottom = 8.dp)); Field(ask, "Why am I so tired after lunch?", lines = 3) { ask = it.take(600); st.setPref("visit.ask", ask) } } }
        item { Panel { Txt("What goes on it", T.h2); Txt("Money and your notes are never on it.", T.small, pal.dim, Modifier.padding(bottom = 8.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { all.forEach { (k, r) -> val on = k !in off; Pill(r.label, on, pal.sunk, pal.ink, icon = if (on) Icons.Rounded.Check else Icons.Rounded.Add) { st.setPref("visit.off", (if (on) off + k else off - k).joinToString(",")) } }; if (ctx.data.name.isNotBlank()) Pill("My name", named, pal.sunk, pal.ink, icon = if (named) Icons.Rounded.Check else Icons.Rounded.Add) { st.setPref("visit.name", if (named) "0" else "") } } } }
        item { val say = tr("Preview of the page"); Canvas(Modifier.fillMaxWidth().aspectRatio(1 / A4).clip(R16).semantics { contentDescription = say }) { visitPage(v, name, kit) } }
        item { BigButton("Send as PDF", icon = Icons.AutoMirrored.Rounded.Send, enabled = !busy && v.enough) { send() } }
        item { BigButton("Save as PDF", pal.card, pal.ink, icon = Icons.Rounded.SaveAlt, enabled = !busy && v.enough) { save.launch("my-last-$span-days.pdf") } } } }

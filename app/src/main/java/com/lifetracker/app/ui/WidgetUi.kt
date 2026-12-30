package com.lifetracker.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.*
import com.lifetracker.app.engine.*
import org.json.JSONObject

/** Every widget with your own numbers, in the current theme. */
@Composable fun WidgetsScreen() { val ctx = LocalCtx.current; val c = LocalContext.current; val dark = pal.dark; val face = remember(ctx.snap, ctx.store.pet) { faceOf(ctx.snap, ctx.store.pet) }; val scale = LocalDensity.current.density; val can = remember { AppWidgetManager.getInstance(c)?.isRequestPinAppWidgetSupported == true }; val st = ctx.store; val look = listOf("scheme", "accent", "black", "catcol").joinToString { st.pref(it) }
    // preview pictures for the widget picker are taken from here while developing
    LaunchedEffect(Unit) { if (st.pref("langlog") == "1") WIDGETS.forEach { (_, k) -> val (w, h) = widgetSize(k); java.io.File(c.filesDir, "p_$k.png").outputStream().use { widgetPicture(c, k, w, h, false, face, 1.5f).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } } }
    PageList("Widgets") { item { Txt("They follow your theme and never show hidden categories. Hold one on the home screen to change its size: small, medium and large each show more.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
        WIDGETS.filter { (_, k) -> val need = when (k) { "habits" -> Cat.HABITS; "water", "food" -> Cat.NUTR; "mood" -> Cat.MOOD; "sleep", "steps" -> Cat.HEALTH; "screen" -> Cat.SCREEN; "money" -> Cat.FIN; else -> null }; need == null || need in ctx.cats }.forEach { (cls, k) -> item(key = k) { Panel(color = pal.sunk, pad = 12.dp) { val (w, h) = widgetSize(k); val b = remember(face, dark, look, k) { widgetPicture(c, k, w, h, dark, face, minOf(scale, 2.5f)).asImageBitmap() }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(widgetName(k), T.h3, m = Modifier.weight(1f)); if (can) Pill("Add", true, icon = Icons.Rounded.Add) { runCatching { AppWidgetManager.getInstance(c).requestPinAppWidget(ComponentName(c, cls), null, null) }.onFailure { ctx.say("Hold an empty spot on your home screen and choose Widgets") } } }
            Image(b, widgetName(k), Modifier.fillMaxWidth().aspectRatio(w.toFloat() / h).clip(R28), contentScale = ContentScale.Fit) } } }
        if (!can) item { Note("To add one, hold an empty spot on your home screen and choose Widgets.") } } }
/** Usual size of each widget in dp. */
fun widgetSize(k: String) = when (k) { "flight" -> 320 to 220; "rings" -> 320 to 130; "split" -> 320 to 140; "ship" -> 180 to 260; "dash" -> 320 to 360; "score", "map", "habits", "steps", "food", "year" -> 320 to 150; "streak", "pet" -> 320 to 110; "water", "mood", "bar", "dare", "tools" -> 320 to 72; else -> 320 to 96 }

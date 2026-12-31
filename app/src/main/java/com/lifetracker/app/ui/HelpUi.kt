package com.lifetracker.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Trouble
import com.lifetracker.app.engine.*

const val SITE = "https://github.com/iustinian72/life-tracker"
const val STUDIO = "https://github.com/iustinian72/life-tracker-studio"

/** Opens a page in the browser. The app itself never goes online. */
fun web(ctx: Ctx, c: Context, url: String) {
    runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onFailure { ctx.say("No browser found") }
}
/** Hands a text to another app, for example to send a link to your own computer. */
fun pass(ctx: Ctx, c: Context, text: String) {
    runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)) }.onFailure { ctx.say("Nothing here can send it") }
}

/** New versions, problems, and whose work is inside. */
@Composable fun HelpScreen() {
    val ctx = LocalCtx.current; val c = LocalContext.current
    var report by remember { mutableStateOf<String?>(null) }; var libs by remember { mutableStateOf(false) }
    PageList("Help and versions") {
        item { Panel(pad = 8.dp) {
            LinkRow("Look for a new version", "You have ${ctx.store.version}. Opens your browser", Icons.Rounded.Update, Cat.HEALTH.c) { web(ctx, c, "$SITE/releases/latest") }
            LinkRow("Report a problem", "See the text first, then decide", Icons.Rounded.BugReport, Cat.SCREEN.c) { report = Trouble.report(c, "edition ${LocalEditionName(ctx)}") }
            LinkRow("Life Tracker on your computer", "The same data on your PC", Icons.Rounded.Computer, Cat.PROD.c) { web(ctx, c, STUDIO) }
            LinkRow("Privacy", "What the app keeps, and what never leaves the phone", Icons.Rounded.PrivacyTip, Cat.HABITS.c) { web(ctx, c, "https://lifetracker.dev/privacy/") }
            LinkRow("Libraries", "Everyone whose work is in this app", Icons.Rounded.Favorite, Cat.MOOD.c) { libs = true }
        } }
        item { Txt("The app never goes online by itself. These open your browser.", T.small, pal.dim, Modifier.padding(horizontal = 6.dp)) }
    }
    report?.let { t ->
        Sheet("Report a problem", { report = null }, Icons.Rounded.BugReport) {
            Txt("This text helps to find the cause. It holds nothing you logged. The page it goes to is public, so read it first.", T.body, pal.dim)
            Panel(color = pal.sunk, pad = 14.dp) { Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) { Txt(t, T.small, raw = true) } }
            BigButton("Copy and open the page", icon = Icons.Rounded.OpenInBrowser) { copy(c, t); report = null; ctx.say("Copied. Paste it on the page"); web(ctx, c, "$SITE/issues/new/choose") }
            BigButton("Only copy", pal.sunk, pal.ink, icon = Icons.Rounded.ContentCopy) { copy(c, t); report = null; ctx.say("Copied") }
        }
    }
    if (libs) Sheet("Libraries", { libs = false }, Icons.Rounded.Favorite) {
        val t = remember { runCatching { c.assets.open("licences.txt").bufferedReader().use { it.readText() } }.getOrDefault("") }
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) { t.split("\n\n").forEach { Txt(it, T.small, pal.dim, Modifier.padding(bottom = 8.dp), raw = true) } }
    }
}
private fun LocalEditionName(ctx: Ctx) = ctx.store.edition.name.lowercase()
private fun copy(c: Context, t: String) { runCatching { c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Life Tracker", t)) } }

/** After a long gap the clock may be wrong, and then payments of years would be written down. */
@Composable fun JumpSheet(ctx: Ctx) {
    val last = ctx.store.jump ?: return
    Sheet("Is today ${Fmt.date(ctx.today)}?", { ctx.store.wrongDate() }, Icons.Rounded.Event) {
        Txt("The app was last used on ${Fmt.date(last)}. If the date is right, your subscriptions and bills since then are written down. If the clock of this phone is wrong, nothing is.", T.body, pal.dim)
        BigButton("Yes, that's right", icon = Icons.Rounded.Check) { ctx.store.rightDate() }
        BigButton("No, the clock is wrong", pal.sunk, pal.ink, icon = Icons.Rounded.Close) { ctx.store.wrongDate() }
    }
}

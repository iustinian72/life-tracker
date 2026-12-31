package com.lifetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.data.Words
import com.lifetracker.app.engine.*
import java.util.Locale

/** What this phone most likely pays in: Romanian means lei, then the country of the SIM card, then the one in the settings. Many phones are set to English (United States) without being there. */
fun coinHere(c: android.content.Context, lang: String): Coin { if (lang == "ro") return Coins.LEU; val sim = runCatching { (c.getSystemService(android.content.Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager)?.let { t -> t.simCountryIso.orEmpty().ifEmpty { t.networkCountryIso.orEmpty() } } }.getOrNull().orEmpty(); return Coins.from(sim) ?: Coins.from(Locale.getDefault().country) ?: Coins.of("EUR") }

/** The one in use, the one of the phone's country and the big ones first, then the rest by name. */
private fun coins(now: Coin, q: String): List<Coin> { val near = listOfNotNull(now, Coins.from(Locale.getDefault().country).takeIf { q.isEmpty() }, Coins.LEU, Coins.of("EUR"), Coins.of("USD"), Coins.of("GBP")).distinct(); val l = near + (Coins.ALL - near.toSet()).sortedBy { tr(it.label) }; val w = q.trim().lowercase()
    return if (w.isEmpty()) l else l.filter { w in it.code.lowercase() || w in it.label.lowercase() || w in tr(it.label).lowercase() || w == it.sign.lowercase() } }

@Composable private fun CoinRow(c: Coin, on: Boolean, pick: () -> Unit) = Row(Modifier.fillMaxWidth().tap(R20, give = .97f, onClick = pick).background(if (on) Cat.FIN.c else Color.Transparent).semantics { selected = on; role = Role.RadioButton }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { val ink = if (on) Cat.FIN.on else pal.ink
    Box(Modifier.size(46.dp).clip(CircleShape).background(if (on) Color.White.copy(alpha = .22f) else pal.sunk), Alignment.Center) { Txt(c.sign, T.h3, ink, max = 1, raw = true) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt(c.label, T.h3, ink); Txt(c.code, T.small, if (on) ink.copy(alpha = .8f) else pal.dim, raw = true) }; if (on) Icon(Icons.Rounded.Check, null, tint = ink) }

/** Under Settings. A tap is enough, and nothing gets converted. */
@Composable fun CoinScreen() { val ctx = LocalCtx.current; Words.turn.intValue; val now = Coins.of(ctx.store.pref("coin")); var q by rememberSaveable { mutableStateOf("") }; val first = remember { now }; val l = remember(q, first) { coins(first, q) }
    PageList("Currency") { item { Panel(color = Cat.FIN.c, on = Cat.FIN.on) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Payments, null, Modifier.size(40.dp)); Column(Modifier.padding(start = 16.dp)) { Txt(Fmt.n0(Coins.about(1250.0)) + " lei", T.h1); Txt("This is how your money looks", T.small) } } } }
        item { Note("Sums you already logged keep their numbers. Nothing is converted.") }
        item { Panel(pad = 14.dp) { Field(q, "Look for a currency") { q = it.take(30).replace("\n", "") } } }
        item { Panel(pad = 8.dp) { if (l.isEmpty()) Txt("Not in the list yet.", T.body, pal.dim, Modifier.padding(12.dp)) else l.forEach { c -> CoinRow(c, c === now) { if (c !== now) ctx.undoable("Currency changed") { ctx.store.setCoin(c.code) } } } } } } }

/** In the setup: a guess from the phone's country, and a way to change it. */
@Composable fun CoinAsk(code: String, set: (String) -> Unit) { var open by remember { mutableStateOf(false) }; val c = Coins.of(code)
    Row(Modifier.fillMaxWidth().tap(R28, give = .96f) { open = true }.background(pal.card).padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(CircleShape).background(Cat.FIN.c), Alignment.Center) { Txt(c.sign, T.h3, Cat.FIN.on, max = 1, raw = true) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Txt("Your money", T.small, pal.dim); Txt(c.label, T.h3, pal.ink) }; Txt("Change", T.h3, pal.go) }
    if (open) Sheet("Currency", { open = false }, Icons.Rounded.Payments) { var q by remember { mutableStateOf("") }; Field(q, "Look for a currency") { q = it.take(30).replace("\n", "") }; coins(c, q).forEach { x -> CoinRow(x, x === c) { set(x.code); open = false } } } }

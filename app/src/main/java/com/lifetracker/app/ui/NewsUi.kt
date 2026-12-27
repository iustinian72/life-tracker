package com.lifetracker.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.Cat

/** One line of news. */
class News(val icon: ImageVector, val c: Cat, val title: String, val text: String)
/** "1.10" comes after "1.9". */
fun newer(a: String, b: String): Boolean { val x = a.split("."); val y = b.split("."); for (i in 0 until maxOf(x.size, y.size)) { val p = x.getOrNull(i)?.toIntOrNull() ?: 0; val q = y.getOrNull(i)?.toIntOrNull() ?: 0; if (p != q) return p > q }; return false }
/** Everything since the version someone had before. */
fun newsSince(v: String) = NEWS.filter { v.isEmpty() || newer(it.first, v) }

/** Shown once after an update, never on a first install. */
@Composable fun WhatsNew(since: String, now: String, done: () -> Unit) { val l = remember(since) { newsSince(since) }; val z = loop(16000, .2f, 1f); LightBars(); androidx.activity.compose.BackHandler { done() }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF6D2FC0), Color(0xFF15182B)))).drawBehind { deco(Deco.PAPER, z.value) }, Alignment.TopCenter) { CompositionLocalProvider(LocalContentColor provides Color.White) { Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth().systemBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 14.dp), Arrangement.spacedBy(10.dp)) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.pop().size(56.dp)); Txt("What's new", T.huge, m = Modifier.rise()); Txt(if (since.isEmpty()) "Version $now" else "You had version $since. This is everything since, up to $now.", T.h3, Color.White.copy(alpha = .8f), Modifier.padding(bottom = 8.dp))
            l.forEachIndexed { k, (v, items) -> if (l.size > 1) Txt("Version $v", T.h3, Color.White.copy(alpha = .8f), Modifier.padding(top = 10.dp)); items.forEach { n -> Row(Modifier.rise().fillMaxWidth().clip(R28).background(Color.White.copy(alpha = .14f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(50.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(n.icon, null, Modifier.size(28.dp), tint = n.c.c) }; Column(Modifier.padding(start = 14.dp)) { Txt(n.title, T.h2); Txt(n.text, T.body, Color.White.copy(alpha = .86f)) } } } } }
        BigButton("Let's go", Color.White, Color(0xFF4A1F8C), icon = Icons.Rounded.RocketLaunch) { done() } } } } }

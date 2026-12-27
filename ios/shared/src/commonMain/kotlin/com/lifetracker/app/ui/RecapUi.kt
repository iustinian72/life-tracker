// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlinx.coroutines.launch
import kotlin.math.*

/** Every note in one place, with search. */
@Composable fun JournalScreen() { val ctx = LocalCtx.current; val e = ctx.e; var q by rememberSaveable { mutableStateOf("") }; val l = ctx.data.days.filter { it.value.note.isNotBlank() && q.trim().lowercase() in it.value.note.lowercase() }.toList().sortedByDescending { it.first }
    PageList("Journal", top = { Search(q, "Search your notes") { q = it } }) { if (l.isEmpty()) item { Empty(if (q.isBlank()) "Notes you write at the bottom of a day's log collect here." else "No note has that word.") }
        items(l, key = { it.first }) { (d, x) -> val i = e.idx(d); val v = if (i in 0 until e.n) e[S.LIFE][i] else NA; Panel(pad = 16.dp, onClick = { ctx.nav.go(Page.Log(d)) }) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.wdm(d) + " " + d.date().year, T.h3, m = Modifier.weight(1f)); x.mood?.let { Icon(faceOf(it / 10), "mood ${Fmt.n0(it)}", Modifier.size(26.dp), tint = tone(Level.rating(it)).text); Spacer(Modifier.width(8.dp)) }; LevelTag(Fmt.n0(v), Level.score(v, e.target(null))) }; Txt(x.note, raw = true, m = Modifier.padding(top = 6.dp)) } } } }

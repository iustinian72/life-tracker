// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import kotlin.math.*

/** For numbers you know rather than estimate: minus, the value, plus. Tap the value to type it, hold a button for ten steps at once. */
@Composable fun Fine(label: String, v: Double?, step: Double, start: Double, max: Double, c: Color, say: (Double) -> String, level: Int = 0, icon: ImageVector? = iconFor(label), type: () -> Unit, onSet: (Double) -> Unit) { val h = LocalHapticFeedback.current; val t = tone(level)
    fun move(k: Int) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSet(if (v == null) start else (round((v + k * step) / step) * step).coerceIn(0.0, max)) }
    @Composable fun key(i: ImageVector, d: String, k: Int) = Box(Modifier.size(48.dp).tap(CircleShape, give = .86f, onLong = { move(k * 10) }) { move(k) }.background(pal.sunk).semantics { spoken = "$d, $label"; role = Role.Button }, Alignment.Center) { Icon(i, null, tint = c) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = LocalTint.current ?: pal.go); Txt(label, T.h3, m = Modifier.weight(1f), max = 1); key(Icons.Rounded.Remove, "Less", -1)
        Box(Modifier.widthIn(min = 92.dp).heightIn(min = 48.dp).tap(CircleShape, give = .93f, onClick = type).background(if (level > 0) t.soft else pal.sunk).semantics { spoken = "Type $label" }.padding(horizontal = 14.dp), Alignment.Center) { Txt(v?.let(say) ?: "–", T.h2, if (level > 0) t.text else if (v == null) pal.dim else pal.ink, max = 1) }; key(Icons.Rounded.Add, "More", 1) } }

/** Types a time the way a stopwatch shows it: 2, 5, 3, 0 is 25:30. Minutes in and out, seconds as the fraction. */
@Composable fun TimeSheet(title: String, sub: String, start: Double?, c: Color, hours: Boolean, onClose: () -> Unit, onSave: (Double?) -> Unit) { val h = LocalHapticFeedback.current; val most = if (hours) 86399 else 3599
    fun digits(s: Int) = if (s <= 0) "" else (if (s >= 3600) "${s / 3600}${two(s / 60 % 60)}${two(s % 60)}" else "${s / 60}${two(s % 60)}").trimStart('0')
    var d by rememberSaveable { mutableStateOf(digits(((start ?: 0.0) * 60).roundToInt())) }; var fresh by rememberSaveable { mutableStateOf(true) }; val p = d.padStart(6, '0'); val secs = p.take(2).toInt() * 3600 + p.substring(2, 4).toInt() * 60 + p.takeLast(2).toInt(); val bad = secs > most
    fun key(k: String) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); d = if (k == "del") (if (fresh) "" else d.dropLast(1)) else if (fresh) k.trimStart('0') else if (d.length < (if (hours) 6 else 4)) (d + k).trimStart('0') else d; fresh = false }
    Sheet(title, onClose, Icons.Rounded.Timer) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (hours && p.take(2) != "00") "${p.take(2).toInt()}:${p.substring(2, 4)}:${p.takeLast(2)}" else "${p.substring(2, 4)}:${p.takeLast(2)}", T.giant, if (bad) tone(1).text else if (d.isEmpty()) pal.dim else pal.ink, max = 1); Txt(sub, T.small, pal.dim) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf(-10, -1, 1, 10).forEach { q -> Pill((if (q > 0) "+" else "−") + "${abs(q)} s", icon = null, pad = 6.dp, m = Modifier.weight(1f)) { d = digits((secs + q).coerceIn(0, most)); fresh = true } } }
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "del")).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { k -> Box(Modifier.weight(1f).height(56.dp).tap(R20, give = .9f) { key(k) }.background(pal.sunk).semantics { spoken = if (k == "del") "Delete digit" else k }, Alignment.Center) { if (k == "del") Icon(Icons.AutoMirrored.Rounded.Backspace, null, tint = pal.ink) else Txt(k, T.h1) } } } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { BigButton("Clear", pal.sunk, pal.ink, Modifier.weight(.7f), null) { onSave(null) }; BigButton("Save", c, Color.White, Modifier.weight(1f), Icons.Rounded.Check, secs > 0 && !bad) { onSave(secs / 60.0) } } } }

/** Time, distance and pace of a run. Two of them give the third, shown lighter. */
@Composable fun RunFields(l: DayLog, c: Color, set: ((DayLog) -> DayLog) -> Unit) { var o by remember { mutableStateOf("") }; val time = l.runMinutes; val km = l.distance; val sp = l.speed; val pace = sp?.takeIf { it > 0 }?.let { paceOf(it) }
    fun dist(x: Double) = fixed(x, 2, false).trimEnd('0').trimEnd('.')
    Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { @Composable fun box(t: String, v: String?, typed: Boolean, unit: String, i: ImageVector) = Column(Modifier.weight(1f).fillMaxHeight().tap(R20) { o = t }.background(pal.sunk).semantics { spoken = "$t, ${v ?: "not set"}" }.padding(12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(i, null, Modifier.size(16.dp), tint = c); Txt(t, T.small, pal.dim, Modifier.padding(start = 5.dp), 1) }; Txt(v ?: "–", T.h2, if (typed) pal.ink else pal.dim, Modifier.padding(top = 4.dp), 1); Txt(if (v != null && !typed) "worked out" else unit, T.tiny, pal.dim, max = 1) }
        box("Time", time?.let(::hms), l.runMin != null, "min:sec", Icons.Rounded.Timer); box("Distance", km?.let(::dist), l.runKm != null, "km", Icons.Rounded.Straighten); box("Pace", pace?.let(::hms), l.runSpeed != null, "min per km", Icons.Rounded.Speed) }
    Txt(if (sp != null && sp > 0) "${Fmt.n1(sp)} km/h" + (if (l.runMin != null && l.runKm != null) "" else ". The lighter value follows from the other two.") else "Fill in any two and the third is worked out.", T.small, pal.dim)
    when (o) { "Time" -> TimeSheet("Run time", "hours : minutes : seconds", time, c, true, { o = "" }) { v -> set { it.runTime(v) }; o = "" }; "Pace" -> TimeSheet("Pace", "minutes : seconds per km", pace, c, false, { o = "" }) { v -> set { it.runPace(v) }; o = "" }
        "Distance" -> NumSheet("Distance", "km", km?.let { round(it * 100) / 100 }, listOf(.1, .5, 1.0), c, max = 100.0, onClose = { o = "" }) { v -> set { it.runDistance(v) }; o = "" } } }

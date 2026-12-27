// Made by ios/port.py from the Android screens. Change it there.
package com.lifetracker.app.ui

import com.lifetracker.app.os.*

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import com.lifetracker.app.data.Words
import com.lifetracker.app.engine.tr

/** Text in the chosen language. Reading the turn makes screens follow a change at once. */
@Composable fun say(s: String): String { Words.turn.intValue; return tr(s) }
/** Charts measure and draw in the chosen language too. */
fun TextMeasurer.said(s: String, style: TextStyle) = measure(tr(s), style)
/** What a screen reader says. */
var SemanticsPropertyReceiver.spoken: String get() = ""; set(v) { contentDescription = tr(v) }
var SemanticsPropertyReceiver.spokenState: String get() = ""; set(v) { stateDescription = tr(v) }
@Composable fun Icon(i: ImageVector, desc: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) = androidx.compose.material3.Icon(i, desc?.let { say(it) }, modifier, tint)

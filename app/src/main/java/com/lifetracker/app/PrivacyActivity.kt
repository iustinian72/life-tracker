package com.lifetracker.app

import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifetracker.app.ui.*

/** Android opens this when you ask why the app wants health data. */
class PrivacyActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); enableEdgeToEdge(); setContent { LifeTheme("system") { Column(Modifier.fillMaxSize().background(pal.map).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
        Txt("Your health data", T.huge); listOf("What is read" to "Only what you switch on: your steps, your sleep times, the calories, macros and water saved by a food app, and if you turn them on, your workouts, your weight and your resting heart rate.", "What it's for" to "To fill in those fields of your day, so you don't have to type them. The app only reads. It changes nothing in Health Connect.", "Where it goes" to "Nowhere by itself. It is saved in the app on this phone. If you connect your own computer under Settings, it goes to that computer too, encrypted, over your Wi-Fi. The app contacts nothing else.", "How to stop" to "Turn it off under You, Settings, Sensors, or in Health Connect. Values already filled in stay until you change or clear them.").forEach { (t, x) -> Panel { Txt(t, T.h2); Txt(x, T.body, pal.dim) } }
        BigButton("Close") { finish() } } } } }
}

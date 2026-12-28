package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HelpTest {
    /** Every library group in the app has to be named on the page. */
    @Test fun librariesAreNamed() {
        val t = File("src/main/assets/licences.txt").readText()
        listOf("Jetpack Compose", "AndroidX", "Health Connect", "Kotlin", "Guava", "Apache License", "MIT License").forEach { assertTrue(it, it in t) }
    }
    /** What a clock that is ten years ahead would do: at most 60 payments for each subscription. The app asks before it gets this far. */
    @Test fun aLongGapIsLimited() {
        val a = AppData(start = LOCK, subs = listOf(Sub("s", "Music", 10.0, "Monthly", LOCK, "Card", auto = true, paid = LOCK)))
        assertTrue(a.renew(LOCK + 3650).first.size <= 60)
    }
}

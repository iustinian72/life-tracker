package com.lifetracker.app

import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ResetTest {
    /** Nothing chosen is what a new install has, and what "Reset the whole app" leaves behind. Dark on every day of the year. */
    @Test fun nothingChosenIsTheNight() { for (d in 20800..21200) { assertEquals("dark", modeOf("", "", false, d)); assertEquals(NIGHT_LOOK, schemeOf("", d).name) }; assertTrue(paint(true, "", false, schemeOf("", 20900), false).first.dark) }
    @Test fun aChoiceIsKept() { assertEquals("light", modeOf("light", "", false, 20900)); assertEquals("system", modeOf("system", NIGHT_LOOK, false, 20900)); assertEquals("system", modeOf("", "Seasons", false, 20900)); assertEquals("dark", modeOf("", "Seasons", true, 20900)) }
    /** App, settings and widgets ask the same question, so none of them can be light alone. */
    @Test fun appAndWidgetsAskTheSame() { val r = File("src/main/java/com/lifetracker/app"); for (f in listOf("AppActivity.kt", "Widgets.kt", "ui/ExtraUi.kt")) assertTrue(f, "modeOf(" in File(r, f).readText()); assertTrue("a reset draws the widgets again", File(r, "data/Store.kt").readText().substringAfter("fun reset()").substringBefore("\n").contains("paintWidgets()")) }
}

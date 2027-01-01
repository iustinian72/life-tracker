package com.lifetracker.app

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Nothing that Home had in 3.1 is gone, and it still only shows. */
class HomeTest {
    private val ui = File("src/main/java/com/lifetracker/app/ui"); private val home = listOf("HomeUi.kt", "WindowUi.kt", "FirstHome.kt").joinToString("\n") { File(ui, it).readText() }
    /** Every card and every way out of the old Home, by the name of its composable or its page. */
    @Test fun everythingIsStillThere() { val old = listOf("TurnShip(", "RouteLine(", "BreakCard(", "TsarOnBoard(", "FocusCard(", "ClusterRow(", "VoiceAsk(", "WeekLines(", "CatList(", "OneThing(", "MoonInvite(", "TrialCard(", "FirstTrialCard(", "LetterHere(", "CheckinCard(", "CaughtCard(", "Missed(", "FirstSteps(", "MonthCards(", "WrappedCard(", "recap:month:", "recap:week:", "BackupWarn(", "ToolRow(", "Doors(", "EditHome(", "MoneyStart(", "Page.Sub(\"Reminders\")", "Page.Sub(\"Streaks\")", "openFin(", "Page.Moon", "InfoDot(\"Life Score\")", "Breakdown(", "day in the air", "in reserve", "laps around the Earth"); val gone = old.filter { it !in home }; assertTrue("$gone", gone.isEmpty()) }
    /** Home changes no day: whoever wants to log, tick or confirm is led to the page for it. */
    @Test fun homeOnlyShows() { val own = listOf("HomeUi.kt", "WindowUi.kt").joinToString("\n") { File(ui, it).readText() }; for (w in listOf("setDay(", "ctx.log(", ".edit {", "saveTx(", "addWater(")) assertFalse(w, w in own) }
}

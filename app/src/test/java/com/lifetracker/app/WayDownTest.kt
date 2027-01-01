package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Moonshot from top to bottom shows a part of the tree, never another one, and nothing the pages of the flight could do is gone. */
class WayDownTest {
    private val t = LOCK + 200
    private fun flights(): List<Campaign> = DRIVES.flatMap { x -> Goal.entries.flatMap { to -> listOf(0, 9, 25).map { done -> val days = to.lens.last(); val start = t - days / 2; val ch = Chart.of(x.id, to, Grade.ONE, days); var a = AppData(start = LOCK).put(Conquest("f", x.label, x.id, start, days, emptyList(), goal = to))
        var d = start; ch.way(emptySet())!!.first.take(done / 4 + 1).forEach { q -> a = a.aim("f", q.id, d); repeat(ch.len(q, emptySet())) { if (d <= t && done > 0) { a = a.tick("f", q.id, d); d++ } } }; Campaign(Snap(a, t), a.conquest()!!) } } }

    @Test fun theWayIsPartOfTheTree() { var n = 0; for (g in flights()) for (per in 2..3) { val d = g.down(per); val ids = d.steps.map { it.id }; n++; assertEquals("each step once", ids.size, ids.toSet().size); assertTrue(d.rows.all { it.size in 1..per }); assertTrue(d.steps.all { g.by[it.id] === it.of && it.at > 0 && it.at < 1 })
            g.goal?.let { assertTrue("${g.c.plot}: where you are", it.id in ids) }; val row = d.rows.flatMapIndexed { i, l -> l.map { it.id to i } }.toMap(); assertTrue("down, never up", d.ties.all { (a, b) -> row.getValue(a) < row.getValue(b) }); assertTrue("nothing hangs in the air", d.rows.drop(1).flatten().all { s -> d.ties.any { it.second == s.id } })
            assertTrue("${g.c.plot} ${g.c.goal}: every step the landing needs", ids.containsAll(g.route.map { it.id })); assertTrue("everything that is finished", ids.containsAll(g.tree.filter { it.stand == Stand.DONE }.map { it.idea.id })); if (!g.arrived) assertTrue("ends with an ending", d.rows.last().any { it.of.idea.ending || it.of.idea.side }) }; println("$n ways down") }

    /** By the names the code uses: what each page of the flight did in 3.1. */
    @Test fun nothingIsLost() { val ui = File("src/main/java/com/lifetracker/app/ui"); val s = listOf("WarUi.kt", "FocusUi.kt", "WayDown.kt", "FocusBoard.kt", "FlightUi.kt", "MoonDeck.kt").joinToString("\n") { File(ui, it).readText() }
        for (w in listOf("TreeBoard(ctx", "FocalSheet(ctx", "FocusCard(ctx", "BoardKey(", "starMap(", "SightsCard(", "Patches(ctx", "FlightFacts(", "RouteCard(", "Climb(g", "FrontLine(", "Weekly(", "NoteEdit(", "decree(", "repeal(", "FlightActions(", "Refit(ctx", "AbortSheet(", "finish()", "BurnButton(", ".small(", ".keep(", ".answer(", ".aim(", "contrast(", "price(", "shutBy(", "What you keep", "What holds you back right now", "Zoom in", "fx.play(", "Invite.read", "GradePick(", "TargetRow(")) assertTrue(w, w in s) }
}

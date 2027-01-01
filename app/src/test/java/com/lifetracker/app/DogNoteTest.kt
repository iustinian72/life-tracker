package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** The dog in the corner of a message. */
class DogNoteTest {
    private val ground = 0xFF102040.toInt()
    @Test fun everyPoseIsThereAndFits() { for (k in listOf("log", "bill", "money", "week", "month", "year", "alert", "open", "habit", "flight", "test")) for (m in listOf(600, 1380)) { val (pose, i) = DogNote.scene(k, m); assertTrue("$k: $pose", pose.removePrefix("suit:") in TSAR.poses); assertTrue(i in com.lifetracker.app.ui.Hue.sets.indices); val o = DogNote.pixels(pose, ground); assertEquals(DogNote.SIZE * DogNote.SIZE, o.size); assertEquals("the corner is free", 0, o[0]); assertTrue("$pose is drawn", o.count { it != 0 && it != ground } > 200) } }
    @Test fun lateInTheEveningHeLiesDown() { assertEquals("lie", DogNote.scene("log", 22 * 60 + 45).first); assertEquals("sit", DogNote.scene("log", 21 * 60).first) }
}

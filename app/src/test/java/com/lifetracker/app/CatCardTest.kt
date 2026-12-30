package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.catFacts
import org.junit.Assert.*
import org.junit.Test

/** A picture for friends never carries what is nobody's business. */
class CatCardTest { @Test fun privateThingsStayPrivate() { val t = day(2027, 6, 12); val sn = Snap(Demo.make(t), t); val names = (0 until HABIT_SLOTS).map { sn.data.habitName(it, t) }.filter { it.isNotBlank() }; Cat.entries.forEach { c -> val l = catFacts(sn, c); assertTrue("$c says nothing", l.isNotEmpty()); val all = l.joinToString(" ") { it.first + " " + it.second }; assertFalse("$c: $all", "lei" in all || "kg" in all || "Weight" in all || "ddiction" in all || names.any { it in all }) } } }

package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class SetsTest {
    @Test fun everySetSwitchesSomethingOn() { assertEquals(10, StartSet.entries.size); StartSet.entries.forEach { assertTrue(it.name, it.cats.size >= 2) }; assertEquals(Cat.entries.toSet(), StartSet.FULL.cats); assertEquals("each has its own ship", 10, StartSet.entries.map { it.hull }.toSet().size); assertTrue(StartSet.entries.all { it.hull in HULL_HOURS.indices }) }
    @Test fun everyPartIsInASmallSetToo() { assertEquals(Cat.entries.toSet(), StartSet.parts(StartSet.entries - StartSet.FULL)) }
    @Test fun twoTogetherAndTheThirdReplacesTheFirst() { var l = emptyList<StartSet>(); l = StartSet.tap(l, StartSet.DEEP); l = StartSet.tap(l, StartSet.IRON); assertEquals(setOf(Cat.PROD, Cat.SCREEN, Cat.HEALTH, Cat.NUTR), StartSet.parts(l)); l = StartSet.tap(l, StartSet.MONEY); assertEquals(listOf(StartSet.IRON, StartSet.MONEY), l); assertEquals(listOf(StartSet.MONEY), StartSet.tap(l, StartSet.IRON)) }
    @Test fun theyAreRememberedByName() { val l = listOf(StartSet.DEEP, StartSet.FRESH); assertEquals(l, StartSet.read(l.joinToString(",") { it.name })); assertEquals(emptyList<StartSet>(), StartSet.read("")); assertEquals(listOf(StartSet.MONK), StartSet.read("MONK,GONE")) }
}

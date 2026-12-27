package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

class BookTest {
    private fun l(vararg x: Pair<Int, String>) = Diary.entries(AppData(start = LOCK, days = x.associate { it.first to DayLog(note = it.second) }))
    @Test fun numbersAddUp() { val b = Diary.book(l(LOCK to "one two three", LOCK + 1 to "one", LOCK + 2 to "one two", LOCK + 9 to "a b c d"))!!; assertEquals(4, b.notes); assertEquals(10, b.words); assertEquals(3, b.average); assertEquals(LOCK + 9, b.longest.day); assertEquals(4, b.longestWords); assertEquals(3, b.best); assertNull(b.weekday); assertNull(Diary.book(emptyList())) }
    @Test fun randomPrefersOldPages() { val x = l(LOCK to "old", LOCK + 1 to "older", LOCK + 29 to "new"); repeat(30) { assertNotEquals(LOCK + 29, Diary.random(x, LOCK + 30)!!.day); assertEquals(LOCK + 1, Diary.random(x, LOCK + 30, LOCK)!!.day) }; assertEquals(LOCK + 29, Diary.random(l(LOCK + 29 to "new"), LOCK + 30, LOCK + 29)!!.day); assertNull(Diary.random(emptyList(), LOCK)) }
    @Test fun textIsOldestFirstAndWhole() { assertEquals("1\n\nfirst\n\n\n2\n\nsecond\nline\n", Diary.text(l(LOCK + 1 to "second\nline", LOCK to "first")) { "${it.day - LOCK + 1}" }) }
}

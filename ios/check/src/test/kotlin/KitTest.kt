package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

/** The portable pieces against the Java ones they stand in for. */
class KitTest {
    @Test fun dates() { val r = java.util.Random(1); for (e in -40000L..80000L) { val a = LocalDate.ofEpochDay(e); val b = java.time.LocalDate.ofEpochDay(e); assertEquals(b.toString(), a.toString()); assertEquals(e, a.toEpochDay()); assertEquals(b.dayOfWeek.value, a.dayOfWeek.value); assertEquals(b.dayOfYear, a.dayOfYear); assertEquals(b.lengthOfMonth(), a.lengthOfMonth()); assertEquals(b.lengthOfYear(), a.lengthOfYear())
        val n = r.nextInt(80) - 40L; assertEquals(b.plusMonths(n).toString(), a.plusMonths(n).toString()); assertEquals(b.minusYears(n).toString(), a.minusYears(n).toString()) }; listOf(Triple(2027, 2, 29), Triple(2027, 13, 1), Triple(2027, 4, 31)).forEach { (y, m, d) -> assertTrue(runCatching { LocalDate.of(y, m, d) }.isFailure) } }
    @Test fun numbers() { val r = java.util.Random(2); val l = List(300000) { k -> when (k % 6) { 0 -> r.nextGaussian(); 1 -> r.nextGaussian() * 1000; 2 -> r.nextInt(100000) / 100.0; 3 -> r.nextInt(2000) / 8.0; 4 -> r.nextDouble() * 1e9; else -> r.nextGaussian() * 1e-4 } } + listOf(0.0, -0.0, .5, 1.5, 2.5, .05, .15, 1.005, 999.5, 999999.95, 1e15, 1e-9, 99.95, -.04)
        l.forEach { v -> assertEquals("$v", String.format(Locale.US, "%,.0f", v), fixed(v, 0)); assertEquals("$v", String.format(Locale.US, "%,.1f", v), fixed(v, 1)); assertEquals("$v", String.format(Locale.US, "%+.1f", v), fixed(v, 1, false, true)); assertEquals("$v", String.format(Locale.US, "%+.2f", v), fixed(v, 2, false, true)) } }
    @Test fun chance() { val a = Random(77); val b = java.util.Random(77); repeat(20000) { assertEquals(b.nextGaussian(), a.nextGaussian(), 1e-15); assertEquals(b.nextInt(1 + it % 50), a.nextInt(1 + it % 50)); assertEquals(b.nextDouble(), a.nextDouble(), 0.0) } }
    @Test fun json() { val t = AppData.backup(Demo.make(day(2027, 7, 1)).copy(prefs = mapOf("name" to "Ana \"Q\" \\ / \n\t\u0001 ș 🎈"))); val a = JSONObject(t); val b = org.json.JSONObject(t); assertEquals(b.toMap().toString().length, org.json.JSONObject(a.toString()).toMap().toString().length); assertTrue(b.similar(org.json.JSONObject(a.toString()))); assertEquals(t, a.toString())
        val back = AppData.restore(org.json.JSONObject(t).toString()); assertEquals("Ana \"Q\" \\ / \n\t\u0001 ș 🎈", back.name); assertEquals(Demo.make(day(2027, 7, 1)).days, back.days); listOf("", "{", "[1,", "{\"a\":}", "{\"a\" 1}", "nope", "{} x", "[".repeat(5000)).forEach { x -> assertTrue(x.take(9), runCatching { JSONObject(x) }.exceptionOrNull() is JSONException) } }
    @Test fun writtenDates() { val d = day(2027, 3, 1); listOf("2027-3-1", "2027/03/01", "March 1, 2027", "Mar 1, 2027", "1 March 2027", "01 mar 2027", "Monday, March 1, 2027", "mon, Mar 1, 2027", "1.3.2027", "01.03.2027").forEach { assertEquals(it, setOf(d), stayFree("App,\"$it\"\nMaps,1h 5m").keys) }; assertEquals(65, stayFree("App,2027-3-1\nMaps,1h 5m")[d]) }
}

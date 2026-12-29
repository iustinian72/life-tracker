package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class AppsTest {
    private val z = ZoneId.of("Europe/Bucharest")
    private fun at(s: String) = LocalDateTime.parse("2027-01-$s").atZone(z).toInstant().toEpochMilli()
    private val d5 = day(2027, 1, 5)
    @Test fun aDayIsTakenApart() {
        val l = listOf(Use(at("05T10:00:00"), "chat", "a", 1), Use(at("05T10:20:00"), "video", "b", 1), Use(at("05T11:10:00"), "video", "b", 2), Use(at("05T11:10:00"), "", "", 0), Use(at("05T23:50:00"), "chat", "a", 1), Use(at("06T00:15:00"), "", "", 0))
        val m = phoneDays(l, listOf(at("05T10:00:00"), at("05T23:50:00")), at("06T09:00:00"), z); val a = m.getValue(d5); val b = m.getValue(d5 + 1)
        assertEquals(30 * 60, a.apps["chat"]); assertEquals(50 * 60, a.apps["video"]); assertEquals(15 * 60, b.apps["chat"]); assertEquals(3600, a.hours[10]); assertEquals(600, a.hours[11]); assertEquals(600, a.hours[23]); assertEquals(2, a.unlocks); assertEquals(70 * 60, a.longest); assertEquals(600, a.longestAt); assertEquals(2, a.opens["chat"]); assertEquals(600, a.night); assertEquals(80 * 60, a.total)
        val c = PhoneUse.of(JSONObject(a.json().toString())); assertEquals(a.apps, c.apps); assertArrayEquals(a.hours, c.hours); assertArrayEquals(a.use["video"], c.use["video"]); assertEquals(0, a.without(setOf("video")).hours[11]); assertEquals(a.longestAt, c.longestAt); assertEquals(30 * 60, a.without(setOf("video")).total)
        assertEquals(foreground(l, at("06T09:00:00"), z).getValue(d5).values.sum() / 1000, a.total.toLong()) // the same total as the one in the log
    }
    @Test fun theHourThatHappensTwice() { val l = listOf(Use(LocalDateTime.parse("2027-10-31T01:30:00").atZone(z).toInstant().toEpochMilli(), "x", "a", 1)); val end = l[0].at + 4 * 3_600_000; val m = phoneDays(l, emptyList(), end, z); assertEquals(4 * 3600, m.values.sumOf { it.total }) }
    @Test fun kindsAreGuessed() { mapOf("com.instagram.android" to AppKind.SOCIAL, "com.google.android.youtube" to AppKind.VIDEO, "com.google.android.apps.youtube.music" to AppKind.MUSIC, "com.whatsapp" to AppKind.CHAT, "com.android.chrome" to AppKind.WEB, "com.supercell.clashroyale" to AppKind.GAMES, "com.google.android.apps.classroom" to AppKind.WORK, "org.nobody.thing" to AppKind.OTHER).forEach { (a, k) -> assertEquals(a, k, appKind(a)) }; assertEquals(AppKind.GAMES, appKind("org.nobody.thing", 0)) }
    @Test fun fullerDaysStay() { val m = phoneSample(d5); val x = m.getValue(d5 - 3); val less = x.without(setOf("com.instagram.android")); assertSame(x, phoneMerge(m, mapOf(d5 - 3 to less), d5).getValue(d5 - 3)); assertSame(less, phoneMerge(mapOf(d5 to x), mapOf(d5 to less), d5).getValue(d5)); assertEquals(5, phoneMerge(m, emptyMap(), d5, 5).size) }
    @Test fun sumsAndWords() { val m = phoneSample(d5); val now = phoneSum(m.filterKeys { it > d5 - 7 }.values) { appKind(it) }!!; val was = phoneSum(m.filterKeys { it in d5 - 13..d5 - 7 }.values) { appKind(it) }; assertEquals(now.total, now.kinds.sumOf { it.second }, 1e-6); assertEquals(7, now.days); assertEquals(now.total, now.hours.values.sumOf { it.sum() }, 1e-6); val s = phoneSays(now, was) { it }; assertTrue(s.isNotEmpty() && s.size <= 3); assertTrue(s.none { "NaN" in it }); assertNull(phoneSum(emptyList()) { AppKind.OTHER }) }
    /** A piece of a word says nothing: "password" is no document, and a "complex" no film. */
    @Test fun wordsInsideWordsDoNotCount() { mapOf("com.x8bit.bitwarden.password" to AppKind.OTHER, "com.complexapp.fit" to AppKind.OTHER, "com.booking" to AppKind.OTHER, "org.operator.tools" to AppKind.OTHER, "com.newsprint.shop" to AppKind.OTHER, "com.someone.sudoku.free" to AppKind.GAMES, "com.maker.pdf_viewer" to AppKind.WORK, "com.king.candycrushsaga" to AppKind.GAMES, "com.kingdom.hotel" to AppKind.OTHER, "com.google.android.apps.docs.editors.sheets" to AppKind.WORK, "com.facebook.orca" to AppKind.CHAT, "com.facebook.katana" to AppKind.SOCIAL, "com.openai.chatgpt" to AppKind.WORK, "org.mozilla.firefox" to AppKind.WEB).forEach { (a, k) -> assertEquals(a, k, appKind(a)) }
        assertEquals("what the maker says beats what the name sounds like", AppKind.VIDEO, appKind("com.maker.game.recorder", 2)); assertEquals("but not what is known", AppKind.SOCIAL, appKind("com.instagram.android", 2)) }
}

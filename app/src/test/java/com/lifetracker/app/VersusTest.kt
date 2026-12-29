package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.SCHEMES
import com.lifetracker.app.ui.contrast
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** What version 1.6 added: Versus, streak runs and themes. */
class VersusTest {
    private val today = day(2027, 7, 1); private val ida = "a".repeat(16); private val idb = "b".repeat(16)
    private fun demo(seed: Long, n: String) = Demo.make(today, seed = seed).let { it.copy(prefs = it.prefs + ("name" to n)) }
    private val sa by lazy { sideOf(Snap(demo(7, "Ana"), today), ida, "1.6") }; private val sb by lazy { sideOf(Snap(demo(23, "Mihai"), today), idb, "1.6") }

    private class Phone(val s: Side, var yes: String? = null) : Table { var seen: Hello? = null; val got = ArrayList<Side>(); var asked = 0; override val me = Hello(s.id, s.name, s.ver); override fun card(): ByteArray { asked++; return pack(s) }; override fun agreed(id: String) = yes == id; override fun met(h: Hello) { seen = h }; override fun got(s: Side) { got += s }; override fun keys(): Sealer = com.lifetracker.app.sync.Meeting() }
    private fun ask(t: Table, send: (ByteArray) -> ByteArray, alive: () -> Boolean = { true }, rest: () -> Unit = {}) = kotlinx.coroutines.runBlocking { com.lifetracker.app.engine.ask(t, { send(it) }, alive, { rest() }) }
    private fun same(x: Side, y: Side) { assertEquals(x.json().toString(), y.json().toString()) }

    @Test fun twoPhonesSwapEverything() { val a = Phone(sa, idb); val b = Phone(sb, ida); val card = Answer(b); var n = 0; assertTrue(ask(a, { n++; assertTrue("fits one Bluetooth message", it.size <= 182); card.reply(it).also { r -> assertTrue(r.size <= 182) } }, rest = {})); same(sb, a.got.single()); same(sa, b.got.single()); println("messages $n, card ${pack(sa).size} bytes"); assertTrue(n < 120) }
    @Test fun everyBattleHasItsOwnCode() {
        val l = List(3000) { newCode() }; l.forEach { assertTrue(Regex("\\d{6}").matches(it)); java.util.UUID.fromString(airId(it)) }
        assertTrue("codes repeat too often", 3000 - l.toSet().size < 25); assertEquals("482 913", spaced("482913"))
        (0..9).forEach { d -> assertTrue(l.count { it[0].digitToInt() == d } in 200..400) }
        assertEquals("Player ${versusCode(ida)}", Side(ida, "", "3", today, 1, Cat.entries, emptyMap(), emptyList(), emptyMap()).title)
    }
    /** Somebody who records every message learns the version and nothing else. */
    @Test fun aListenerLearnsNothing() {
        val a = Phone(sa, idb); val b = Phone(sb, ida); val card = Answer(b); val air = java.io.ByteArrayOutputStream()
        assertTrue(ask(a, { q -> air.write(q); card.reply(q).also { r -> air.write(r) } }))
        val heard = air.toByteArray().toString(Charsets.ISO_8859_1)
        for (w in listOf("Ana", "Mihai", ida, idb, "SLEEP", "life")) assertFalse(w, w in heard)
        assertEquals("both screens show the same number", a.seen!!.check, b.seen!!.check); assertTrue(Regex("\\d{4}").matches(a.seen!!.check))
    }
    /** Somebody in the middle with keys of their own is noticed: either the promise breaks or the numbers differ. */
    @Test fun someoneInTheMiddleIsNoticed() {
        val a = Phone(sa, idb); val b = Phone(sb, ida); val card = Answer(b)
        val swap = runCatching { ask(a, { q -> val r = card.reply(q); if (q[1] == Link.KEY) com.lifetracker.app.sync.Meeting().offer + Link.OK else r }) }
        assertTrue(swap.isFailure); assertNull(a.seen); assertNull(b.seen); assertEquals(0, a.asked + b.asked)
        var same = 0; repeat(30) { // two separate meetings, as a relay would need
            val x = Phone(sa); val y = Phone(sb); val m1 = Phone(sb); val m2 = Phone(sa)
            ask(x, Answer(m1)::reply, { false }); ask(m2, Answer(y)::reply, { false }); if (x.seen!!.check == y.seen!!.check) same++ }
        assertTrue("$same of 30 numbers matched", same <= 1)
    }
    @Test fun changedBytesAreRefused() {
        val a = Phone(sa, idb); val b = Phone(sb, ida); val card = Answer(b); var n = 0
        assertTrue(runCatching { ask(a, { q -> if (++n == 6) q[8] = (q[8] + 1).toByte(); card.reply(q) }) }.isFailure); assertTrue(b.got.isEmpty())
    }
    @Test fun olderVersionsAreToldToUpdate() {
        // an old phone asks: it reads our version, and introduces itself in the open
        val b = Phone(sb); val c = Answer(b); val hi = Hello.of(c.reply(Link.select).let { it.copyOf(it.size - 2) })!!
        assertEquals("1.6", hi.ver); assertEquals(Hello.NOBODY, hi.id); c.reply(Link.ask(Link.HELLO, d = Hello(ida, "Ana", "1.5").bytes())); assertEquals("1.5", b.seen!!.ver)
        // an old phone answers: it only knows the old greeting
        val a = Phone(sa); assertFalse(ask(a, { Hello(idb, "Mihai", "1.5").bytes() + Link.OK })); assertEquals("1.5", a.seen!!.ver)
    }
    @Test fun nothingLeavesBeforeBothAgree() { val a = Phone(sa, idb); val b = Phone(sb); val card = Answer(b); var turns = 0; assertFalse(ask(a, card::reply, { turns++ < 5 }, {})); assertEquals(0, a.asked + b.asked); assertTrue(a.got.isEmpty() && b.got.isEmpty()); assertEquals("Ana", b.seen!!.name); assertEquals("Mihai", a.seen!!.name)
        // a phone that skips the question still gets nothing
        val c = Answer(b); val k = com.lifetracker.app.sync.Meeting(); c.reply(Link.select); val offer = c.reply(Link.ask(Link.KEY, d = k.offer)).let { it.copyOf(it.size - 2) }; val l = k.open(offer, true)
        fun say(ins: Byte, p1: Int, p2: Int, d: ByteArray) = c.reply(Link.ask(ins, p1, p2, l.seal(d)))
        say(Link.HELLO, 0, 0, Hello(ida, "Ana", "1.6").bytes()); say(Link.READY, 0, 0, byteArrayOf(1))
        assertArrayEquals(Link.NO, say(Link.GET, 0, 0, ByteArray(1))); assertArrayEquals(Link.NO, say(Link.PUT, 0, 1, byteArrayOf(1))); assertEquals(0, b.asked)
        // and without a key there is no answer at all
        val d = Answer(b); d.reply(Link.select); assertArrayEquals(Link.BAD, d.reply(Link.ask(Link.GET, 0))) }
    @Test fun acceptingLateWorks() { val a = Phone(sa, idb); val b = Phone(sb); val card = Answer(b); var k = 0; assertTrue(ask(a, card::reply, { true }, { if (++k == 4) b.yes = ida })); same(sb, a.got.single()) }
    @Test fun agreeingWithOneIsNotAgreeingWithAll() { val b = Phone(sb, "c".repeat(16)); var n = 0; assertFalse(ask(Phone(sa, idb), Answer(b)::reply, { n++ < 3 }, {})); assertEquals(0, b.asked) }
    @Test fun pullingApartAndMeetingAgain() { for (cut in 1..40) { val a = Phone(sa, idb); val b = Phone(sb, ida); val card = Answer(b); var n = 0; val first = runCatching { ask(a, { if (++n == cut) error("gone"); card.reply(it) }, rest = {}) }; card.reset(); if (a.got.isEmpty() || b.got.isEmpty()) assertTrue("cut $cut", ask(b, Answer(a)::reply, rest = {})); a.got.forEach { same(sb, it) }; b.got.forEach { same(sa, it) }; assertTrue("cut $cut $first", a.got.isNotEmpty() && b.got.isNotEmpty()) } }
    @Test fun otherVersionsStop() { val old = Side(idb, "Old", "1.5", today, 5, Cat.entries, emptyMap(), emptyList(), emptyMap()); val b = Phone(old, ida); val a = Phone(sa, idb); assertFalse(ask(a, Answer(b)::reply, rest = {})); assertEquals("1.5", a.seen!!.ver); assertEquals(0, b.asked); assertFalse(ask(Phone(sa, ida), Answer(Phone(sa, ida))::reply, rest = {})) }
    @Test fun rubbishIsHarmless() { val b = Phone(sb, ida); val c = Answer(b); val r = java.util.Random(1); repeat(3000) { val x = ByteArray(r.nextInt(40)).also(r::nextBytes); if (it % 3 == 0 && x.size > 5) { x[0] = 0x80.toByte(); x[1] = listOf(Link.HELLO, Link.READY, Link.PUT, Link.GET, Link.END)[r.nextInt(5)] }; assertTrue(c.reply(x).size >= 2) }; assertTrue(b.got.isEmpty())
        val evil = JSONObject(sa.json().toString()).put("name", "x\u0000\n".repeat(50)).put("v", JSONObject("""{"LIFE":70,"weight":80,"STEPS":1e300}""")).put("laws", JSONObject("""{"COUNTER>MOOD>0":0.9,"SLEEP>MOOD>0":7,"nonsense":1}""")); val s = Side.of(evil); assertTrue(s.name.length <= 20 && s.name.none { it.isISOControl() }); assertEquals(setOf("LIFE"), s.v.keys); assertEquals(mapOf("SLEEP>MOOD>0" to 1.0), s.laws); assertTrue(runCatching { Side.of(JSONObject("{}")) }.isFailure); assertTrue(runCatching { unpack(ByteArray(30)) }.isFailure) }

    @Test fun privateThingsStayPrivate() { val d = demo(7, "Ana").let { it.copy(nums = it.nums + ("counter" to 1.0), days = it.days.mapValues { (_, l) -> l.copy(note = "SECRET") }) }; val t = sideOf(Snap(d, today), ida, "1.6").json().toString(); for (w in listOf("SECRET", "COUNTER", "PARTNER", "WEIGHT", "SPENT", "IMPULSE", "INCOME", "SAVED")) assertFalse(w, w in t) }
    @Test fun onlySharedCategoriesCompete() { val d = demo(23, "Mihai").let { it.copy(nums = it.nums + ("off_NUTR" to 1.0)) }; val f = fight(sa, sideOf(Snap(d, today), idb, "1.6")); assertTrue(f.isNotEmpty() && f.none { it.b.cat == Cat.NUTR }); assertTrue(fight(sa, sb).any { it.b.cat == Cat.NUTR }) }
    @Test fun bothPhonesAgreeOnTheResult() { val x = fight(sa, sb); val y = fight(sb, sa); assertEquals(x.map { it.b.key to it.win }, y.map { it.b.key to -it.win }); assertEquals(alike(sa, sb), alike(sb, sa)); assertEquals(100, alike(sa, sa)); x.forEach { r -> assertFalse(r.b.fmt(r.a) + r.b.fmt(r.z), "NaN" in r.b.fmt(r.a) + r.b.fmt(r.z)) }
        x.first { it.b.key == "SCREEN" }.let { if (it.win != 0) assertEquals("less screen time wins", it.z > it.a, it.win > 0) }; val k = x.first { it.b.key == "KCAL" }; if (k.win != 0) assertEquals(sa.v.getValue("q.KCAL") > sb.v.getValue("q.KCAL"), k.win > 0); println("score ${x.score()} of ${x.size}, alike ${alike(sa, sb)}") }
    @Test fun lawsCompare() { fun s(id: String, vararg l: Pair<String, Double>) = Side(id, id.take(1), "1.6", today, 90, Cat.entries, emptyMap(), emptyList(), mapOf(*l))
        val a = s(ida, "SLEEP>MOOD>1" to .5, "STEPS>MOOD>0" to .6, "STUDY>LIFE>0" to .4); val b = s(idb, "SLEEP>MOOD>1" to .7, "STEPS>MOOD>0" to -.4); val l = sharedLaws(a, b); assertEquals(listOf("STEPS>MOOD>0", "SLEEP>MOOD>1"), l.map { it.key }); assertTrue(l[0].opposite && !l[1].opposite); assertEquals("STUDY>LIFE>0", ownLaws(a, b).single().first); assertTrue(ownLaws(b, a).isEmpty()); assertTrue(lawText("SLEEP>MOOD>1", .5).endsWith("the next day")); println(lawText("SLEEP>MOOD>1", .5)); (sa.laws + sb.laws).forEach { (k, r) -> assertTrue(k, lawText(k, r).length > 10) } }
    @Test fun rivalsUpdateAndSurvive() { var d = demo(7, "Ana").battle(sa, sb); d = d.battle(sa, sb); assertEquals("same day, one battle", 1, d.rivals.single().met.size); val later = Side(idb, "New name", "1.6", today, sb.days, sb.cats, sb.v, sb.life, sb.laws); val me = Side(ida, "Ana", "1.6", today + 5, sa.days, sa.cats, sa.v, sa.life, sa.laws); d = d.battle(me, later); assertEquals(1, d.rivals.size); assertEquals("New name", d.rivals[0].them.name); assertEquals(2, d.rivals[0].met.size)
        val back = AppData.restore(AppData.backup(d)); assertEquals(2, back.rivals.single().met.size); same(later, back.rivals[0].them); assertTrue(runCatching { d.battle(sa, sa) }.isFailure); assertTrue(AppData.restore(AppData.backup(AppData())).rivals.isEmpty()) }

    @Test fun runsAreCounted() { val l = runs(intArrayOf(0, 1, 2, 3, 0, 1, 0, 1, 2)); assertEquals(listOf(3, 2, 1), l.map { it.days }); assertEquals(listOf(1, 7, 5), l.map { it.from }); assertTrue(runs(IntArray(4)).isEmpty()); assertEquals(3, nextStep(0)); assertEquals(100, nextStep(66)); assertEquals(1500, nextStep(1000)); assertEquals(66, lastStep(99)) }
    @Test fun seasonsFollowTheCalendar() { assertEquals(day(2027, 5, 2), easter(2027)); assertEquals(day(2028, 4, 16), easter(2028)); assertEquals(day(2026, 4, 12), easter(2026)); assertEquals(listOf("Christmas", "New Year", "Christmas", "Winter", "Valentine", "Martisor", "Midsummer", "Halloween", "November", "Spring", "Easter", "Summer", "Fall"), listOf(day(2027, 12, 1), day(2027, 1, 3), day(2027, 1, 6), day(2027, 2, 1), day(2027, 2, 14), day(2027, 3, 1), day(2027, 6, 24), day(2027, 10, 31), day(2027, 11, 20), day(2027, 3, 20), day(2027, 5, 1), day(2027, 7, 1), day(2027, 10, 1)).map(::seasonOf)) }
    @Test fun themesAreReadable() { assertEquals(29, SCHEMES.map { it.name }.toSet().size); val bad = ArrayList<String>(); SCHEMES.forEach { s -> assertEquals(7, s.cats.size); if (s.name != "Classic") { assertEquals(s.name, 7, s.cats.toSet().size); s.cats.forEachIndexed { i, c -> if (contrast(c, Color.White) < 3.3f) bad += "${s.name} ${Cat.entries[i]} ${contrast(c, Color.White)}" } }
        listOf(s.light, s.dark).forEach { p -> fun need(n: String, a: Color, b: Color, x: Float) { if (contrast(a, b) < x) bad += "${s.name} ${if (p.dark) "dark" else "light"} $n ${contrast(a, b)}" }; need("ink on card", p.ink, p.card, 7f); need("ink on map", p.ink, p.map, 7f); need("dim on card", p.dim, p.card, 4.5f); need("dim on map", p.dim, p.map, 4.5f); need("mark on card", p.go, p.card, 4.5f); need("button", p.btn, Color.White, 3.9f) } }; assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    /** Words in the colour of a category, on every card. Before, small numbers went down to 3.3 to 1. */
    @Test fun categoryWordsAreReadable() { SCHEMES.forEach { s -> listOf(s.light, s.dark).forEach { p -> s.cats.forEach { c -> val x = contrast(com.lifetracker.app.ui.words(c, p), p.card); assertTrue("${s.name} ${p.dark} $x", x >= 4.45f) } } } }
}

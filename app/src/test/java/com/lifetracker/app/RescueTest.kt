package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.Vault
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** One damaged row must never take the rest with it, and a backup says what is wrong with it. */
class RescueTest {
    private val today = day(2027, 7, 19)
    private val demo by lazy { Demo.make(today) }
    private fun rows(a: AppData) = Triple(a.days.map { "${it.key}" to it.value.json().toString() }, a.txs.map { it.id to it.json().toString() }, a.docs().map { it.key to it.value.toString() })
    private fun why(s: String) = runCatching { openBackup(s) }.exceptionOrNull()?.message

    @Test fun healthyDataIsUntouched() { val (d, t, o) = rows(demo); val l = load(d, t, o); assertTrue(l.bad.isEmpty()); assertEquals(demo, l.data) }
    @Test fun oneBrokenRowOfEachKind() {
        val (d, t, o) = rows(demo); val sick = d[7].first to "{\"mood\":7,"; val odd = t[3].first to "{\"id\":\"x\"}"
        val l = load(d.toMutableList().also { it[7] = sick }, t.toMutableList().also { it[3] = odd }, o.map { if (it.first == "subs") it.first to it.second.replaceFirst("\"a\":", "\"broken\":") else it })
        assertEquals(demo.days.size - 1, l.data.days.size); assertEquals(demo.txs.size - 1, l.data.txs.size); assertEquals(demo.subs.size - 1, l.data.subs.size); assertEquals(demo.events, l.data.events); assertEquals(demo.nums, l.data.nums)
        assertEquals(3, l.bad.size); assertEquals("the original text is kept", sick.second, l.bad.first { it.table == "days" }.text); assertEquals("The day ${Fmt.date(sick.first.toInt())}", l.bad[0].what); assertEquals("A subscription", l.bad.last().what); assertEquals(l.bad, l.bad.map { BadRow.of(JSONObject(it.json().toString())) })
    }
    @Test fun brokenSettings() {
        val (d, t, o) = rows(demo)
        for (k in demo.docs().keys) { val l = load(d, t, o.map { if (it.first == k) k to "not even json" else it }); assertEquals(k, 1, l.bad.size); assertEquals(demo.days, l.data.days) }
        val l = load(d, t, o.map { if (it.first == "nums") it.first to "{\"startCash\":\"many\",\"startCard\":2600}" else it }); assertEquals(mapOf("startCard" to 2600.0), l.data.nums); assertEquals("docs", l.bad.single().table)
        val g = load(d, t, o.map { if (it.first == "goals") it.first to "{\"steps\":[{\"d\":5,\"v\":9000},{\"v\":1}],\"water\":[{\"d\":1,\"v\":2000}]}" else it }); assertEquals(1, g.data.goals.getValue("steps").size); assertEquals(1, g.data.goals.getValue("water").size); assertEquals(1, g.bad.size)
    }
    /** Every way to cut or change a row: nothing may throw, and all the other rows stay. */
    @Test fun randomDamageNeverSpreads() { val (d, t, o) = rows(demo); val r = java.util.Random(1)
        repeat(400) { n -> fun hurt(s: String) = when (r.nextInt(4)) { 0 -> s.take(r.nextInt(s.length + 1)); 1 -> ""; 2 -> "null"; else -> s.toCharArray().also { it[r.nextInt(it.size)] = "{}[]\":,x0"[r.nextInt(9)] }.concatToString() }
            val i = r.nextInt(d.size); val k = r.nextInt(o.size); val l = load(d.toMutableList().also { it[i] = d[i].first to hurt(d[i].second) }, t, o.toMutableList().also { it[k] = o[k].first to hurt(o[k].second) })
            assertTrue("$n", l.data.days.size >= demo.days.size - 1); assertEquals(demo.txs, l.data.txs); Engine(l.data.copy(start = demo.start), today) } }

    @Test fun backupsSayWhatIsWrong() {
        val b = AppData.backup(demo); assertEquals(demo, AppData.restore(b)); assertEquals(BACKUP, JSONObject(b).getInt("version"))
        assertEquals("This backup comes from a newer version. Update the app first", why(JSONObject(b).put("version", 99).toString()))
        assertNull("older ones still open", why(JSONObject(b).put("version", 1).toString())); assertNull(why(JSONObject(b).apply { remove("version") }.toString()))
        assertEquals("That file is not a Life Tracker backup", why("hello")); assertEquals("That file is not a Life Tracker backup", why("{\"app\":\"Other\"}")); assertEquals("This backup is damaged and can't be opened", why("{\"app\":\"Life Tracker\"}"))
        val l = openBackup(JSONObject(b).apply { getJSONObject("days").put("${today}", JSONObject().put("mood", "x")) }.toString()); assertEquals(1, l.bad.size); assertEquals(demo.days.size - 1, l.data.days.size)
    }
    @Test fun passwordsLockABackup() {
        val v = Vault.of("correct horse", rounds = 2000); val b = AppData.backup(demo); val f = Vault.read(v.text())!!.lock(b); assertTrue(Vault.locked(f)); assertFalse(Vault.locked(b)); assertFalse(Vault.locked("nonsense"))
        assertFalse("mood" in f || "Laptop" in f); assertEquals(b, Vault.unlock(f, "correct horse")); assertEquals("This backup has a password", why(f)); assertTrue("smaller than the plain one", f.length < b.length)
        for (p in listOf("Correct horse", "", "correct horse ")) assertEquals("That password doesn't open this backup", runCatching { Vault.unlock(f, p) }.exceptionOrNull()?.message)
        val x = JSONObject(f); val cut = x.put("data", x.getString("data").let { it.substring(0, 40) + (if (it[40] == 'A') 'B' else 'A') + it.substring(41) }).toString(); assertEquals("That password doesn't open this backup", runCatching { Vault.unlock(cut, "correct horse") }.exceptionOrNull()?.message)
        assertNotEquals("never the same file twice", f, v.lock(b)); val t = System.nanoTime(); Vault.of("speed"); println("key in ${(System.nanoTime() - t) / 1_000_000} ms")
    }
}

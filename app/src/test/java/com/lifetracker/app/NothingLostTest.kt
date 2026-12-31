package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Two devices, hundreds of rough weeks: answers that get lost, wrong clocks, edits while the line is busy. Whatever somebody typed is still there at the end, unless they removed it or wrote something newer. */
class NothingLostTest {
    private val t = day(2027, 9, 1)

    private class Two(a: AppData, b: AppData, var skew: Long) { val phone = Side2(a, HashMap(), 0, "ph"); val pc = Side2(b, HashMap(), 0, "pc"); var clock = 1_800_000_000_000L; var since = 0L; var acked = 0L; var first = true; var last = 0L; val lost = ArrayList<Lost>()
        /** What was written where, in the order it really happened. */ val wrote = HashMap<String, ArrayList<Pair<String, String?>>>()
        fun edit(onPhone: Boolean, f: (AppData) -> AppData) { clock += 1000; val s = if (onPhone) phone else pc; val was = s.data; val new = f(was); changes(was, new).forEach { (k, v) -> wrote.getOrPut(k) { ArrayList() } += (if (onPhone) "ph" else "pc") to v }; s.edited(new, clock + if (onPhone) skew else 0) }
        fun meet(drop: Boolean = false, twice: Boolean = false, during: () -> Unit = {}) { clock += 1000; val q = JSONObject(phone.ask(since, acked, first, "merge", "Phone", clock + skew).toString()); if (twice) pc.merge(JSONObject(q.toString()), "ph", clock, last, {}, lost::add); val r = JSONObject(pc.merge(q, "ph", clock, last, {}, lost::add).toString()); last = clock; if (drop) return
            during(); phone.take(r, "pc", clock + skew) {}; since = r.getLong("top"); acked = r.getLong("got"); first = false } }

    private fun edit(r: Random, n: Int, seed: Int): (AppData) -> AppData { val d = t - r.nextInt(9); val w = r.nextInt(13); val id = "z$seed-$n"; val x = r.nextInt(1, 40); val pick = r.nextInt(1000)
        fun AppData.log(f: (DayLog) -> DayLog) = copy(days = days + (d to f(days[d] ?: DayLog())))
        return { a -> when (w) { 0 -> a.log { it.copy(mood = (x % 10) + 1.0) }; 1 -> a.log { it.copy(steps = x * 400.0) }; 2 -> a.log { it.copy(note = "Line $n \"q\" \u0219\n| ,;") }; 3 -> a.log { it.copy(habits = if (x % 7 in it.habits) it.habits - x % 7 else it.habits + x % 7) }; 4 -> a.log { it.copy(water = x * 100.0, school = x) }
            5, 6 -> a.copy(txs = (a.txs + Tx(id, d, amount = x + .5, category = a.categories[x % a.categories.size], note = "Shop $n")).sortedBy { it.date }); 7 -> if (a.txs.isEmpty()) a else a.txs[pick % a.txs.size].let { q -> a.copy(txs = a.txs.map { if (it.id == q.id) it.copy(amount = x + .25) else it }) }; 8 -> if (a.txs.isEmpty()) a else a.copy(txs = a.txs - a.txs[pick % a.txs.size])
            9 -> a.copy(goals = a.goals + ("steps" to ((a.goals["steps"] ?: emptyList()).filter { it.date != d } + Change(d, x * 500.0)).sortedBy { it.date })); 10 -> a.copy(budgets = a.budgets + (EVERYTHING to ((a.budgets[EVERYTHING] ?: emptyList()).filter { it.date != d } + Change(d, x * 10.0)).sortedBy { it.date })); 11 -> a.copy(prefs = a.prefs + ("motto" to "m$n")); else -> a.log { it.copy(school = null, mood = null) } } } }

    private fun same(what: String, a: AppData, b: AppData) { val x = flat(a); val y = flat(b); val d = (x.keys + y.keys).filter { x[it] != y[it] }; assertTrue("$what: ${d.take(4).joinToString { "$it phone ${x[it]} pc ${y[it]}" }}", d.isEmpty()) }

    private fun rough(seed: Int, jumps: Boolean): Two { val r = Random(seed); val x = Two(Demo.make(t, 20, seed.toLong()), if (seed % 2 == 0) AppData() else Demo.make(t, 12, seed + 50L), r.nextLong(-86_400_000, 86_400_000)); x.meet(); var n = 0
        repeat(120) { if (jumps && r.nextInt(25) == 0) x.skew = r.nextLong(-86_400_000, 86_400_000); when (r.nextInt(7)) { 0, 1, 2 -> x.edit(true, edit(r, n++, seed)); 3, 4, 5 -> x.edit(false, edit(r, n++, seed)); else -> x.meet(drop = r.nextInt(3) == 0, twice = r.nextInt(4) == 0, during = { if (r.nextInt(2) == 0) x.edit(true, edit(r, n++, seed)) }) } }
        repeat(3) { x.meet() }; same("seed $seed", x.phone.data, x.pc.data); return x }

    /** The last thing written wins, on whichever device, and whatever lost is kept so it can be brought back. */
    @Test fun theLastWordWins() { for (seed in 1..80) { val x = rough(seed, false); val end = flat(x.pc.data); for ((k, l) in x.wrote) { if (k.startsWith("feat/") || k.startsWith("mark/") || k.endsWith("/wt")) continue; val (who, v) = l.last(); assertEquals("seed $seed, $k, written last on $who, all: $l", v, end[k]) } } }
    /** Somebody sets the clock of the phone while all this happens. Then "newest" can be wrong, but what only one side touched has to stay. */
    @Test fun aClockThatJumpsLosesNothing() { for (seed in 101..180) { val x = rough(seed, true); val end = flat(x.pc.data); for ((k, l) in x.wrote) { if (k.startsWith("feat/") || k.startsWith("mark/") || k.endsWith("/wt")) continue; if (l.map { it.first }.distinct().size == 1) assertEquals("seed $seed, $k, only on ${l[0].first}: $l", l.last().second, end[k]) else assertTrue("seed $seed, $k came from nowhere", l.any { it.second == end[k] }) } } }
    /** Two devices that meet for the first time only add to each other. */
    @Test fun theFirstMeetingAddsUp() { for (seed in 1..30) { val a = Demo.make(t, 25, seed.toLong()); val b = Demo.make(t - 10, 25, seed + 9L); val x = Two(a, b, seed * 1_000_000L); x.meet(); same("seed $seed", x.phone.data, x.pc.data); val end = flat(x.pc.data).keys; assertTrue("seed $seed", (flat(a).keys + flat(b).keys).all { it in end || it.startsWith("feat/") || it.startsWith("mark/") }) } }
    /** A backup of any state is that state, with and without a password. */
    @Test fun aBackupIsEverything() { for (seed in 1..25) { val a = rough(200 + seed, false).pc.data; assertEquals("seed $seed", flat(a), flat(AppData.restore(AppData.backup(a)))) }; val a = rough(300, false).pc.data; val v = Vault.of("a pass word \u0219 1"); val text = v.lock(AppData.backup(a)); assertEquals(flat(a), flat(AppData.restore(Vault.unlock(text, "a pass word \u0219 1")))); assertTrue(runCatching { Vault.unlock(text, "wrong") }.isFailure)
        for (cut in listOf(1, 10, text.length / 2, text.length - 1)) assertTrue("a cut file never opens as something else", runCatching { AppData.restore(Vault.unlock(text.take(cut), "a pass word \u0219 1")) }.isFailure) }
}

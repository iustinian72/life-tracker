package com.lifetracker.app

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Phone and PC with everything that came in 2.2: flights with focuses, experiments, the profile, habits that tick themselves. */
class TwoDevicesTest {
    private val t = day(2028, 3, 1)
    private val fronts = listOf(Front("STEPS", 10000.0), Front("MOOD", 8.0))
    private fun flight(id: String, start: Int, days: Int = 30) = Conquest(id, "Flight $id", "sleep", start, days, fronts)
    private fun trial(id: String, start: Int, seed: Long = 5) = Trial(id, "Walk $id", "MOOD", start, 1, 7, seed = seed)
    private fun same(a: AppData, b: AppData) { val x = flat(a); val y = flat(b); val d = (x.keys + y.keys).filter { x[it] != y[it] }; assertTrue(d.take(5).joinToString { "$it ${x[it]} ${y[it]}" }, d.isEmpty()) }

    private class Two(a: AppData, b: AppData, val skew: Long = 0) { val phone = Side2(a, HashMap(), 0, "ph"); val pc = Side2(b, HashMap(), 0, "pc"); var clock = 1_000_000L; var since = 0L; var acked = 0L; var first = true; var last = 0L; val lost = ArrayList<Lost>()
        fun onPhone(f: (AppData) -> AppData) { clock += 1000; phone.edited(f(phone.data), clock + skew) }
        fun onPc(f: (AppData) -> AppData) { clock += 1000; pc.edited(f(pc.data), clock) }
        fun meet(drop: Boolean = false, during: () -> Unit = {}) { clock += 1000; val q = JSONObject(phone.ask(since, acked, first, "merge", "Phone", clock + skew).toString()); val r = JSONObject(pc.merge(q, "ph", clock, last, {}, lost::add).toString()); last = clock; if (drop) return; during(); phone.take(r, "pc", clock + skew) {}; since = r.getLong("top"); acked = r.getLong("got"); first = false } }

    /** The budget for everything is one number on both, and the later change wins. */
    @Test fun oneBudgetOnBoth() { val m = t.date().withDayOfMonth(1).toEpochDay().toInt(); val may: AppData.(Double?) -> AppData = { v -> copy(budgets = budgets + (EVERYTHING to listOf(Change(m, v)))) }; val x = Two(AppData(), AppData()); x.meet(); x.onPhone { it.may(500.0) }; x.meet(); assertEquals(500.0, x.pc.data.budget(EVERYTHING, t)!!, .01); x.onPhone { it.may(550.0) }; x.onPc { it.may(600.0) }; x.meet(); same(x.phone.data, x.pc.data); assertEquals(600.0, x.phone.data.budget(EVERYTHING, t)!!, .01); x.onPc { it.may(null) }; x.meet(); assertNull(x.phone.data.budget(EVERYTHING, t)) }
    /** Both apps move a goal by themselves on the same day: they come to the same number, and it stays one change. */
    @Test fun aGoalThatAdjustsItselfAgrees() { val a = AppData(start = t - 60, days = (1..28).associate { t - it to DayLog(steps = 5000.0) }, nums = mapOf("flex_steps" to 1.0)); val x = Two(a, AppData()); x.meet(); val step: AppData.() -> AppData = { flex(t).entries.fold(this) { b, (k, v) -> b.copy(goals = b.goals + (k to (b.goals[k].orEmpty() + Change(t, v)))) } }; x.onPhone { it.step() }; x.onPc { it.step() }; x.meet(); same(x.phone.data, x.pc.data); assertEquals(9000.0, x.phone.data.goal(G.STEPS, t)!!, .01); assertEquals(1, x.pc.data.goals.getValue("steps").size) }
    @Test fun onlyOneFlightStaysOpen() { val x = Two(AppData(), AppData()); x.meet(); x.onPhone { it.put(flight("a", t - 5)) }; x.onPc { it.put(flight("b", t)) }; x.meet(); same(x.phone.data, x.pc.data)
        val l = x.phone.data.conquests(); assertEquals(listOf("a", "b"), l.map { it.id }); assertEquals("the one that began first flies on", listOf("a"), l.filter { it.over == null }.map { it.id }); assertEquals("a", x.pc.data.conquest()!!.id)
        x.onPhone { d -> d.put(d.conquest()!!.copy(over = t + 1)) }; x.meet(); assertNull("landing one must not bring the other back", x.pc.data.conquest()) }
    @Test fun aFlightThatWasOverMakesRoom() { val x = Two(AppData(), AppData()); x.meet(); x.onPhone { it.put(flight("a", t - 40)) }; x.onPc { it.put(flight("b", t)) }; x.meet(); assertEquals("b", x.phone.data.conquest()!!.id); assertEquals(t - 11, x.phone.data.conquests().first().over); same(x.phone.data, x.pc.data) }
    @Test fun sameDaySameChoice() { for ((p, c) in listOf("a" to "b", "b" to "a")) { val x = Two(AppData(), AppData()); x.meet(); x.onPhone { it.put(flight(p, t)).setTrial(trial(p, t)) }; x.onPc { it.put(flight(c, t)).setTrial(trial(c, t, 9)) }; x.meet(); listOf(x.phone, x.pc).forEach { assertEquals("a", it.data.conquest()!!.id); assertEquals("a", it.data.trialOn(t)!!.id) }; same(x.phone.data, x.pc.data) } }
    @Test fun onlyOneExperimentRuns() { val x = Two(AppData(), AppData()); x.meet(); x.onPhone { it.setTrial(trial("a", t - 3)) }; x.onPc { it.setTrial(trial("b", t + 1)) }; x.meet(); listOf(x.phone, x.pc).forEach { assertEquals(listOf("a"), it.data.trials.filter { q -> q.ended == null }.map { q -> q.id }) }; same(x.phone.data, x.pc.data); for (d in t - 3..t + 16) assertEquals(x.phone.data.trialOn(d)?.id, x.pc.data.trialOn(d)?.id) }
    @Test fun oneAfterTheOtherIsFine() { val a = AppData().setTrial(trial("a", t - 30)).setTrial(trial("b", t)); val x = Two(a, AppData()); x.meet(); assertEquals(2, x.pc.data.trials.count { it.ended == null }); same(a, x.pc.data) }

    @Test fun ticksFromBothSidesStay() { val x = Two(AppData().put(flight("a", t - 5)).tick("a", "root", t - 4), AppData()); x.meet(); x.onPhone { it.tick("a", "root", t - 1) }; x.onPc { it.tick("a", "root", t) }; x.meet(); same(x.phone.data, x.pc.data); assertEquals(setOf(t - 4, t - 1, t), x.phone.data.held("a")["root"]!!.days)
        x.onPc { it.tick("a", "root", t) }; x.meet(); assertEquals("taking a tick back still works", setOf(t - 4, t - 1), x.phone.data.held("a")["root"]!!.days) }
    @Test fun missedDaysFromBothSidesStay() { val x = Two(AppData().setTrial(trial("a", t - 5)), AppData()); x.meet(); fun miss(a: AppData, d: Int) = a.trials.single().let { a.setTrial(it.copy(missed = it.missed + d)) }
        x.onPhone { miss(it, t - 2) }; x.onPc { miss(it, t - 1) }; x.meet(); same(x.phone.data, x.pc.data); assertEquals(setOf(t - 2, t - 1), x.phone.data.trials.single().missed)
        x.onPhone { miss(it, t) }; x.onPc { a -> a.setTrial(a.trials.single().copy(ended = t)) }; x.meet(); same(x.phone.data, x.pc.data); assertEquals("one that was stopped stays stopped", t, x.phone.data.trials.single().ended) }

    @Test fun workoutsFromBothSidesStay() { fun add(a: AppData, w: String) = a.copy(days = a.days + (t to (a.days[t] ?: DayLog()).flip(w)))
        val x = Two(add(AppData(), "Gym Push"), AppData()); x.meet(); x.onPhone { add(it, "Volleyball") }; x.onPc { add(it, "Swimming") }; x.meet(); same(x.phone.data, x.pc.data)
        val l = x.phone.data.days[t]!!; assertEquals(setOf("Gym Push", "Volleyball", "Swimming"), l.workouts.toSet()); assertEquals("none twice", 3, l.workouts.size); assertTrue(l.workout)
        x.onPc { add(it, "Swimming") }; x.meet(); assertEquals("taking one off still works", setOf("Gym Push", "Volleyball"), x.phone.data.days[t]!!.workouts.toSet()) }

    @Test fun theNewThingsSurviveARoughLine() { for (seed in 1..40) { val r = Random(seed); val x = Two(Demo.make(t, 25, seed.toLong()), if (seed % 3 == 0) AppData() else Demo.make(t, 15, seed + 99L), r.nextLong(-90_000_000, 90_000_000)); var n = 0
        fun edit(): (AppData) -> AppData { n++; val d = t - r.nextInt(6); val w = r.nextInt(14); val id = "n$seed-$n"; return { a -> val c = a.conquest(); when (w) { 0 -> if (c == null) a.put(flight(id, d)) else a.put(c.copy(over = d.coerceAtLeast(c.start))); 1, 2 -> if (c == null) a else c.plan.let { a.aim(c.id, listOf("root", "eve", "dock", "dim").random(r), d) }; 3 -> if (c == null) a else a.tick(c.id, "root", d); 4 -> if (c == null) a else a.keep(c.id, "root", d, r.nextBoolean())
            5 -> if (c == null) a else a.answer(c.id, "k$d", r.nextInt(3), d); 6 -> if (c == null) a else a.decree(c.id, d, "No phone / after \"ten\" | $n"); 7 -> if (c == null) a else a.burn(d, 25); 8 -> if (a.trialOn(d) == null) a.setTrial(trial(id, d, seed.toLong())) else a.trialOn(d)!!.let { q -> a.setTrial(if (r.nextBoolean()) q.copy(missed = q.missed + d) else q.copy(ended = d)) }
            9 -> a.motto("Line $n | \"x\" \u0218"); 10 -> a.look("tone", "${r.nextInt(6)}"); 11 -> a.show(listOf("days", "streak", "best").random(r)); 12 -> a.selfRule(r.nextInt(5), if (r.nextInt(3) == 0) null else SelfRule(S.STEPS, true, 8000.0, d)); else -> a.dropConquest(a.conquests().randomOrNull(r)?.id ?: "none") } } }
        repeat(70) { when (r.nextInt(5)) { 0, 1 -> x.onPhone(edit()); 2, 3 -> x.onPc(edit()); else -> x.meet(drop = r.nextInt(4) == 0, during = { if (r.nextInt(3) == 0) x.onPhone(edit()) }) } }
        x.meet(); x.meet(); x.meet(); same(x.phone.data, x.pc.data); val a = x.phone.data; val b = x.pc.data; assertTrue("seed $seed", a.conquests().count { it.over == null } <= 1); assertEquals(a.conquest(), b.conquest()); assertEquals(a.conquests(), b.conquests()); for (d in t - 8..t + 20) assertEquals("seed $seed day $d", a.trialOn(d)?.id, b.trialOn(d)?.id)
        val p = Snap(a, t).campaign(); val q = Snap(b, t).campaign(); assertEquals(p?.ground ?: -1.0, q?.ground ?: -1.0, 1e-9); assertEquals(p?.goal?.id, q?.goal?.id); val c = flat(b); x.meet(); assertEquals(c, flat(x.pc.data)) } }
}

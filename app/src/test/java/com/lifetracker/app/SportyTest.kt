package com.lifetracker.app

import com.lifetracker.app.engine.*
import org.junit.Assert.*
import org.junit.Test

/** Every sport achievement can really be earned, and the strict ones stay strict. */
class SportyTest {
    private val d0 = LOCK + 40
    private fun got(days: Map<Int, DayLog>): Set<String> = earned(Deeds(Snap(AppData(start = LOCK, days = days), days.keys.max()))).map { it.id }.filter { it.startsWith("x_") }.toSet()
    private fun w(vararg s: String, min: Int? = 40) = DayLog(workout = true, workoutType = s.joinToString(" + "), workoutMin = min)
    private fun need(id: String, days: Map<Int, DayLog>) { seen += "x_$id"; got(days).let { assertTrue("$id not in $it", "x_$id" in it) } }
    private fun not(id: String, days: Map<Int, DayLog>) = assertFalse(id, "x_$id" in got(days))
    private fun at(id: String, l: DayLog, d: Int = d0) = need(id, mapOf(d to l))
    private fun next(wd: Int) = (d0..d0 + 7).first { it.date().dayOfWeek.value == wd }
    private val seen = HashSet<String>()

    @Test fun everyOneCanBeEarned() {
        SPORTS.zip(listOf("gym" to 160, "card" to 75, "team" to 45, "rack" to 40, "fight" to 40, "wet" to 40, "snow" to 20, "out" to 45, "calm" to 60)).forEach { (g, r) -> val g2 = got((0 until r.second).associate { LOCK + it to w(g.second[0]) }); val mine = FEATS.filter { it.id.matches(Regex("x_${r.first}\\d+")) }; assertTrue(r.first, mine.size >= 3); mine.forEach { seen += it.id; assertTrue("${it.id} not in $g2", it.id in g2) } }
        listOf(3, 6, 12, 20, 35).forEach { n -> need("try$n", (0 until n).associate { LOCK + it to w(ALL_SPORTS[it]) }); not("try$n", (0 until n - 1).associate { LOCK + it to w(ALL_SPORTS[it]) }) }
        listOf(5, 25, 75, 150, 300).forEach { n -> need("hrs$n", (0 until n).associate { LOCK + it to w("Yoga", min = 60) }) }
        need("legs", (0..9).associate { d0 + it to w("Gym Legs") }); need("ppl", mapOf(d0 to w("Gym Push"), d0 + 3 to w("Gym Pull"), d0 + 6 to w("Gym Legs"))); not("ppl", mapOf(d0 to w("Gym Push"), d0 + 3 to w("Gym Pull"), d0 + 7 to w("Gym Legs")))
        need("gymall", (0..9).associate { d0 + it to w(SPORTS[0].second[it]) }); at("two", w("Yoga", "Tennis")); at("three", w("Yoga", "Tennis", "Golf")); need("village", (0..4).associate { d0 + it to w(ALL_SPORTS[it * 9]) })
        at("racks", w("Tennis", "Padel", "Squash", "Badminton")); at("belts", w("Judo", "Karate", "MMA", "Boxing")); at("ball", w("Football", "Tennis", "Padel", "Squash", "Handball", "Futsal"))
        need("tri", mapOf(d0 to w("Swimming"), d0 + 1 to w("Cycling"), d0 + 2 to DayLog(run = true, runMin = 20.0, runKm = 3.0))); next(1).let { m -> need("mwf", mapOf(m to w("Yoga"), m + 2 to w("Yoga"), m + 4 to w("Yoga"))); not("mwf", mapOf(m to w("Yoga"), m + 4 to w("Yoga"))) }
        need("same", (0..39).associate { d0 + it to w("Rowing") }); need("roww", (0..6).associate { d0 + it to w("Yoga") }); not("roww", (0..5).associate { d0 + it to w("Yoga") })
        need("hello", mapOf(LOCK to w("Yoga"), LOCK + 20 to w("Yoga"))); not("hello", mapOf(LOCK to w("Yoga"), LOCK + 10 to w("Yoga"))); not("hello", mapOf(LOCK + 20 to w("Yoga")))
        at("iron", w("Swimming", "Cycling", "Outdoor running")); need("bee", mapOf(d0 to w("Boxing"), d0 + 5 to w("Ballet"))); at("polar", w("Swimming"), day(2028, 1, 9)); not("polar", mapOf(day(2027, 5, 9) to w("Swimming"))); at("glacier", w("Skiing"), day(2027, 7, 9))
        at("ref", w("Football").copy(mood = 3.0)); at("cup", w("Handball").copy(mood = 9.0)); at("zombie", w("Yoga").copy(bed = 180, wake = 420)); at("five", w("Yoga", min = 5)); at("m42", w("Yoga", min = 42)); at("cancel", w("Yoga").copy(kcal = 3600.0))
        mapOf("fish" to "Fishing", "dart" to "Bowling", "oina" to "Oina", "weeds" to "Gardening", "sled" to "Sledding", "robin" to "Archery", "pe" to "Physical education", "icar" to "Paragliding", "kart" to "Karting", "horse" to "Horse riding", "wave" to "Surfing").forEach { (k, s) -> at(k, w(s)) }
        at("climb", w("Bouldering"), next(1)); at("dance", w("Zumba"), next(6)); not("dance", mapOf(next(5) to w("Zumba"))); at("yin", w("Boxing", "Yoga")); need("wall", mapOf(d0 to w("Table tennis"), d0 + 2 to w("Judo"))); need("amph", mapOf(d0 to w("Swimming"), d0 + 2 to w("Skiing")))
        at("nye", w("Yoga"), day(2027, 12, 31)); at("f13", w("Yoga"), day(2027, 8, 13))
        assertEquals("not covered", emptySet<String>(), FEATS.map { it.id }.filter { it.startsWith("x_") }.toSet() - seen) }
    @Test fun runningOnlyIsNotASportFromTheList() { assertTrue(got(mapOf(d0 to DayLog(run = true, runMin = 30.0, runKm = 5.0))).isEmpty()) }
    @Test fun everySportHasOneGroup() { assertEquals(ALL_SPORTS.size, ALL_SPORTS.toSet().size) }
}

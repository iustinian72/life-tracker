package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Flight hours and the ship they build. A day has 24 of them. They count what was written down and held, never how good the numbers were:
 * an honest bad day is worth as much as a good one, and nothing takes an hour away again. Worked out from the days, so nothing is stored.
 */

/** What a day of the flight was. Nobody reads "failed" here. */
enum class Kind(val label: String, val hours: Int) { BEYOND("Beyond", 12), HELD("Held it", 12), ENOUGH("Enough", 6), COVERED("Covered", 0), QUIET("Quiet", 0), OFF("On a break", 0), OPEN("Still open", 0) }

/** The hull of the ship: the 24 materials, and the hours each one takes. */
val HULL_HOURS = intArrayOf(0, 24, 72, 150, 250, 380, 540, 730, 950, 1200, 1480, 1790, 2130, 2500, 2900, 3330, 3800, 4300, 4850, 5450, 6100, 6900, 7900, 8760)
/** Four hulls each. */
enum class Rank(val label: String, val text: String) { CADET("Cadet", "Everybody starts in a rocket folded from paper."), PILOT("Pilot", "You know what a flight feels like."), NAVIGATOR("Navigator", "You know where you want to go."), CAPTAIN("Captain", "You've come through hard weeks, too."), COMMANDER("Commander", "Half a year of days, written down honestly."), PIONEER("Pioneer", "Hardly anyone stays this long.")
    ; companion object { fun of(t: Tier) = entries[t.ordinal / 4] } }

/** Hours a landing brings. */
fun landingHours(goal: Goal, grade: Grade): Int = (when (goal) { Goal.ORBIT -> 40; Goal.MOON -> 120; Goal.MARS -> 400 } * when (grade) { Grade.ONE -> 1.0; Grade.TWO -> 1.5; Grade.THREE -> 2.0 }).roundToInt()

/** One day in hours. [focus]: from the flight, or from the day itself in free orbit. [own]: the flight's numbers, or the one thing. [log]: everything else. [more]: for going beyond or landing. */
class DayHours(val focus: Double, val own: Double, val log: Double, val more: Int) { val sum: Int get() = (focus + own + log).roundToInt() + more }

class Hours(val sn: Snap) { private val e = sn.e; private val a = sn.data
    private val legs: Map<Int, Pair<Campaign, Leg>> by lazy { HashMap<Int, Pair<Campaign, Leg>>().also { m -> sn.conquests.forEach { c -> val g = sn.flight(c); g.moves.forEach { l -> if (l.what != "home" && (l.goal != null || l.held)) m[l.day] = g to l } } } }
    private val landings: Map<Int, Int> by lazy { HashMap<Int, Int>().also { m -> sn.conquests.forEach { c -> val g = sn.flight(c); if (g.arrived) g.moves.firstOrNull { it.ground >= 1 }?.let { m.merge(it.day, landingHours(c.goal, c.grade)) { x, y -> x + y } } } } }
    fun of(day: Int): DayHours { val i = day - e.first; val on = i in 0 until e.n && e.logged[i]; val l = legs[day]; val land = landings[day] ?: 0; val k = l?.let { (g, x) -> g.kind(x) }
        val full = if (!on) 0.0 else e.cats.let { c -> if (c.isEmpty()) 1.0 else c.count { e[S.of(it)][i].ok }.toDouble() / c.size }
        if (l != null) { val (g, x) = l; val f = g.fronts; val own = if (f.isEmpty()) full else f.count { it.days.getOrElse(x.day - g.c.start) { NA }.ok }.toDouble() / f.size; return DayHours(k!!.hours.toDouble(), 6 * own, 6 * full, land + if (k == Kind.BEYOND) 2 else 0) }
        return if (!on) DayHours(0.0, 0.0, 0.0, land) else DayHours(12.0, if (a.days[day]?.planDone == true) 6.0 else 0.0, 6 * full, land) }
    val days: IntArray = IntArray(e.n) { of(e.first + it).sum }
    val total: Int = days.sum()
    /** The hull that was reached with the old levels. Nobody gets a lesser ship than the stone they had. */
    private val before = a.prefs[HULL_BEFORE]?.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val at: Int = max(before, HULL_HOURS.indexOfLast { total >= it }); val hull: Tier get() = Tier.entries[at]; val rank get() = Rank.of(hull); val next: Tier? get() = Tier.entries.getOrNull(at + 1)
    /** Hours the next hull still needs. */ val left: Int get() = if (at >= 23) 0 else max(1, HULL_HOURS[at + 1] - total)
    /** How far it is to the next one, 0 to 1. */ val part: Double get() = if (at >= 23) 1.0 else ((total - HULL_HOURS[at]).toDouble() / (HULL_HOURS[at + 1] - HULL_HOURS[at])).coerceIn(0.0, 1.0)
    /** Usual hours of a day, from the last two weeks with something in them. */ val usual: Double get() = days.takeLast(14).filter { it > 0 }.let { if (it.size < 3) NA else it.average() }
    /** Days until the next hull at this pace, or null while that can't be said. */ val eta: Int? get() = if (at >= 23 || !usual.ok) null else ceil(left / usual).toInt().coerceAtLeast(1)
    /** The day a hull was reached, null when it came with the old levels. */ fun reached(i: Int): Int? { var s = 0; for (k in days.indices) { s += days[k]; if (s >= HULL_HOURS[i]) return e.first + k }; return null }
    /** Laps around the Earth: complete days without a mission, one after the other. */ val laps: Int get() = days.indices.count { legs[e.first + it] == null && e.logged[it] } }
const val HULL_BEFORE = "pf.hull0"
/** Remembers the stone of the old levels, once, on the day the new ship arrives. */
fun AppData.keepHull(sn: Snap): AppData = if (HULL_BEFORE in prefs) this else copy(prefs = prefs + (HULL_BEFORE to "${Tier.of(sn.levels.level).ordinal}"))

// ---------- what lies on the way ----------
/** Something real at a distance from the ground, in kilometres. */
class Waypoint(val km: Double, val text: String)
/** On the way to the space station. */
private val NEAR = listOf(Waypoint(8.8, "You're higher than Mount Everest."), Waypoint(12.0, "Airliners are below you now."), Waypoint(20.0, "The ozone layer lies here. It keeps the sunburn off everyone you know."), Waypoint(39.0, "In 2012 somebody jumped from here with a parachute, and landed on his feet."), Waypoint(55.0, "The sky above you is black now, also at noon."), Waypoint(80.0, "Shooting stars burn up around here."), Waypoint(100.0, "Space begins here."), Waypoint(120.0, "This is where capsules start to glow on their way home."), Waypoint(181.0, "Yuri Gagarin's flight went no lower than this."), Waypoint(250.0, "Northern lights are around you now, not above you."), Waypoint(327.0, "The highest point of the first flight with a human on board."), Waypoint(390.0, "You can see the station without a telescope."))
/** On the way to the Moon. */
private val FAR = listOf(Waypoint(100.0, "Space begins here."), Waypoint(420.0, "You've passed the space station."), Waypoint(2000.0, "Nearly all satellites are below you."), Waypoint(6371.0, "As far from the ground as the ground is from the centre of the Earth."), Waypoint(12742.0, "One whole Earth would fit between you and home."), Waypoint(20200.0, "You've passed the satellites that guide your phone."), Waypoint(23222.0, "Europe's navigation satellites circle here."), Waypoint(35786.0, "Weather satellites hang still in the sky here."), Waypoint(40075.0, "As far as once around the world."), Waypoint(64000.0, "The Earth's magnetic field ends around here, on the side of the Sun."),
    Waypoint(76900.0, "A fifth of the way."), Waypoint(96100.0, "A quarter of the way."), Waypoint(127420.0, "Ten Earths would fit between you and home."), Waypoint(153760.0, "The Earth is no bigger than a tennis ball held at arm's length."), Waypoint(192200.0, "From tonight, the Moon is closer than home."), Waypoint(200000.0, "As far as five times around the world."), Waypoint(229300.0, "Eighteen Earths behind you."), Waypoint(254840.0, "Twenty Earths behind you."), Waypoint(280000.0, "As far as seven times around the world."), Waypoint(299792.0, "Light needs one second to get here from home."),
    Waypoint(322000.0, "Around here, Apollo 13 lost its oxygen tank. All three came home."), Waypoint(346000.0, "From here on, the Moon pulls harder than the Earth."), Waypoint(360000.0, "As far as nine times around the world."), Waypoint(374400.0, "Ten thousand kilometres to go."), Waypoint(384290.0, "This low, Apollo circled the Moon before landing."))
/** On the way to Mars. */
private val DEEP = listOf(Waypoint(384400.0, "You've passed the distance of the Moon."), Waypoint(1_500_000.0, "The James Webb telescope looks into the past from here."), Waypoint(5_400_000.0, "A message home takes 18 seconds."), Waypoint(18_000_000.0, "A message home takes one minute now."), Waypoint(36_000_000.0, "A message home takes two minutes now."), Waypoint(54_600_000.0, "Closer than this, Mars and the Earth never come."), Waypoint(72_000_000.0, "A message home takes four minutes now."), Waypoint(90_000_000.0, "A message home takes five minutes now."), Waypoint(112_500_000.0, "Halfway. The Earth is one bright star among the others."), Waypoint(126_000_000.0, "A message home takes seven minutes now."), Waypoint(149_600_000.0, "As far from home as home is from the Sun."), Waypoint(162_000_000.0, "A message home takes nine minutes now."), Waypoint(180_000_000.0, "A message home takes ten minutes now."), Waypoint(198_000_000.0, "A message home takes eleven minutes now."), Waypoint(216_000_000.0, "Mars isn't a dot any more. It's a disc."))
fun marksOf(g: Goal) = when (g) { Goal.ORBIT -> NEAR; Goal.MOON -> FAR; Goal.MARS -> DEEP }
/** The last thing passed between [from] and [to] kilometres, or null when there was nothing. */
fun passed(g: Goal, from: Double, to: Double): Waypoint? = marksOf(g).lastOrNull { it.km > from + 1e-9 && it.km <= to + 1e-9 }
/** What comes next, and how far away it is. */
fun ahead(g: Goal, km: Double): Waypoint? = marksOf(g).firstOrNull { it.km > km + 1e-9 }

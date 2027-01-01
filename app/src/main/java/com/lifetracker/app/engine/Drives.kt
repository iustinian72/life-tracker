package com.lifetracker.app.engine

import kotlin.math.*

/*
 * What drives what: everything somebody tracks, and the lines between it.
 *
 * Nothing here is a second way of calculating. The days without weekdays and seasons come from [near] and [calm], the chance test is [linkOf],
 * the bar for many questions at once is [cutoff], what comes first is [flowOf], and experiments are read from the lab. Where [Insights] or
 * [HabitLinks] ask the same question, a line has to pass there too: the map can be stricter than another page, but never say the opposite.
 */

/** What kind of circle it is. */
enum class Sort { /** Measured or rated: sleep, mood. */ METRIC, /** Something you do or don't. */ HABIT, /** Your own tracker. */ TRACKER, /** Spending in one category. */ MONEY, /** A Moonshot. */ MISSION, /** An experiment from the lab. */ TEST, /** Exams, a trip, a flu. */ EVENT }

/** Text in both languages, written separately. It goes through [tr] once more for numbers, dates and the currency. */
internal fun two(en: String, ro: String): String = tr(if (Lang.on) ro else en)

/** One circle. [key] is the one flights use: a stat by name, "habit:3", "own:id"; and "plan", "spend:Gifts", "cq:id", "trial:id", "event:Exams". */
class Thing(
    val key: String, /** English for what the app named. Show [name]. */ val label: String, val cat: Cat, val sort: Sort,
    /** 1 more is better, -1 less is better, 0 neither. */ val good: Int, val stat: S? = null, val tracker: Tracker? = null,
    /** One value a day, blank where nothing was written down or the day is left out of averages. Empty for missions, experiments and events. */ val v: DoubleArray = NONE,
    /** Yes or no: 1 or 0. */ val yes: Boolean = false,
) {
    val name: String get() = if (key == "plan") two(label, "Lucrul zilei") else tr(label)
    val days: Int by lazy { v.count { it.ok } }
    /** The night in a day's log is over before that day begins. */ val night get() = stat in OVERNIGHT
    /** Mostly nothing, like money for gifts: then the question is whether, not how much. */
    val rare: Boolean by lazy { !yes && (stat == null || stat == S.INCOME || stat == S.SAVED) && days > 0 && v.count { it == 0.0 } >= .4 * days && v.none { it < 0 } }

    /** How much, without a sign: "38 min", "0.8". */
    fun amount(x: Double): String = abs(x).let { a -> when {
        yes -> Fmt.n0(a * 100) + "%"; tracker != null -> if (tracker.kind == "time") Fmt.dur(a / 60) else Fmt.trim(round(a * 10) / 10) + if (tracker.unit.isBlank()) "" else " " + tr(tracker.unit)
        sort == Sort.MONEY -> Fmt.n0(a) + " lei"; stat == null -> Fmt.n1(a); stat.f == "clock" -> Fmt.dur(a); stat.f == "1" -> Fmt.n1(a); else -> Fmt.stat(stat, a) } }
    /** With a sign, for a list: "+38 min". */ fun change(x: Double): String = tr((if (x < 0) "-" else "+") + amount(x))
    /** A value as it stands: "7 h 45", "23:10". */
    fun value(x: Double): String = tr(if (!x.ok) "–" else if (tracker != null) tracker.say(x) else if (yes) Fmt.pct(x) else if (sort == Sort.MONEY) Fmt.n0(x) + " lei" else if (stat != null) Fmt.stat(stat, x) else Fmt.n1(x))
    private companion object { val NONE = DoubleArray(0) }
}

/** Where a line comes from. Only [TESTED] proves something. */
enum class Basis { /** Your own days went together. */ DAYS, /** Before a flight or an event against since. */ SINCE, /** An experiment on yourself. */ TESTED, /** Other people, from a study. */ RULE }
/** What the days say about the direction. */
enum class Way { /** [Tie.from] came first. */ FIRST, /** Each says something about the other a day later. */ BOTH, /** On the same days. Which one comes first isn't clear. */ OPEN }

/** One line of the map, from [from] to [to]. */
class Tie(
    val from: Thing, val to: Thing, val basis: Basis, val way: Way,
    /** 0 the same day or the night before, 1 the day or night after. */ val lag: Int,
    /** 0 to 1: how closely the two move together. For drawing, and for "hide weak links". */ val strength: Double,
    /** Days it rests on. 0 for a rule. */ val days: Int,
    /** How often luck alone would look at least this strong. Blank for a rule. */ val p: Double,
    /** What is different about [to], in its own unit, on days with more of [from]. Blank for a rule. */ val diff: Double,
    /** 1 green, -1 red, 0 not clear or neither. */ val good: Int,
    val rule: Rule? = null, val before: Double = NA, val since: Double = NA,
    /** Sleep is counted from bedtime, so part of this line is arithmetic. */ val sum: Boolean = false,
    private val note2: () -> String = { "" }, private val say: Tie.() -> String = { lineText(this) },
) {
    /** "+38 min". An arrow for a rule, because other people's numbers aren't yours. */
    val short: String get() = if (basis == Basis.RULE) (if (rule!!.way > 0) "↑" else "↓") else to.change(diff)
    /** One sentence. */ val text: String get() = say()
    /** What it is worth. Belongs under every line, always. */
    val note: String get() = when (basis) { Basis.TESTED -> two("You tested this. Chance picked the days.", "Ai testat asta. Zilele au fost alese la întâmplare."); Basis.RULE -> two("From studies with other people, not from your days.", "Din studii cu alți oameni, nu din zilele tale.")
        else -> two("They went together. No proof.", "Au mers împreună. Nu e o dovadă.") }
    /** Something to add, or nothing. */
    val extra: String get() = if (sum) two("Sleep is counted from your bedtime, so part of this is simple arithmetic.", "Somnul se numără de la ora de culcare, așa că o parte e simplă aritmetică.") else note2()
    /** How likely luck is, in words. */ val luck: String get() = if (basis == Basis.RULE) "" else luckText(p)
}

/** "about once in 400 times". Never more exact than the test is. */
internal fun luckText(p: Double): String { if (!p.ok) return ""; val k = if (p <= 0) 1e9 else 1 / p; if (k > 10000) return two("Luck alone would do this less than once in 10,000 times.", "Doar din întâmplare s-ar vedea asta mai rar decât o dată la 10,000 de încercări.")
    val r = if (k >= 1000) round(k / 1000) * 1000 else if (k >= 100) round(k / 100) * 100 else if (k >= 20) round(k / 10) * 10 else round(k); return two("Luck alone would do this about once in ${Fmt.n0(r)} times.", "Doar din întâmplare s-ar vedea asta cam o dată la ${Fmt.n0(r)} ${if (r >= 20) "de " else ""}încercări.") }

/** One number before something began and since. [clear]: more than luck, after counting everything that was compared. */
class Since(val of: Thing, val before: Double, val since: Double, val nBefore: Int, val nSince: Int, val p: Double, val clear: Boolean) {
    val diff get() = since - before
    val good get() = if (!clear) 0 else of.good * (if (diff > 0) 1 else if (diff < 0) -1 else 0) }

/** A pair needs at least this many days on each side before two averages are put next to each other. */
private const val SIDE = 8
/** A weaker link says too little about a single day, however sure it is. The other pages use the same. */
private const val WEAK = .15
/** Of the lines drawn, about this share may still be luck. The other pages use 5%, but the map asks hundreds of questions at once. */
private const val LUCK = .02
/** For flights and events the days are few and seasons stay in, so the bar is higher. What a flight set out to change was named before it began and is asked on its own. DrivesTest tries it on hundreds of made-up people: luck may draw a line for at most 5% of them, and a clear jump in the aim has to be found for at least 80%. */
private const val AIMED = .005
private const val ASIDE = .002
/** Days before and since a flight or around an event. */
private const val AROUND = 30

/** Everything on the map. Make one per snapshot, or take it from [Snap.drives]. */
class Drives(val sn: Snap) {
    private val e = sn.e; private val a = sn.data
    /** Days two things need in common before the map looks at them. */ val need = max(20, a.num("a_lawn").toInt())

    // ---------- the circles ----------
    private fun mask(v: DoubleArray) = DoubleArray(e.n) { if (e.use[it]) v[it] else NA }
    private val measured: List<Thing> = SHOWN.filter { a.shows(it) && a.on(it.cat!!) }.map { Thing(it.name, it.label, it.cat!!, Sort.METRIC, wayOf(it), it, v = mask(e[it]), yes = it.f == "yn") }
    private val habits: List<Thing> = if (!a.on(Cat.HABITS)) emptyList() else (0 until HABIT_SLOTS).filter { e.habitNames[it][e.ti].isNotBlank() }.map { Thing("habit:$it", e.habitNames[it][e.ti], Cat.HABITS, Sort.HABIT, 1, v = e.habitDays(it), yes = true) } +
        DoubleArray(e.n) { i -> if (e.use[i]) a.days[e.date(i)]?.planDone?.let { if (it) 1.0 else 0.0 } ?: NA else NA }.let { v -> if (v.any { it.ok }) listOf(Thing("plan", "The one thing", Cat.HABITS, Sort.HABIT, 1, v = v, yes = true)) else emptyList() }
    private val trackers: List<Thing> = a.live.map { t -> Thing("own:${t.id}", t.name, areaOf(t), Sort.TRACKER, t.good, tracker = t, v = mask(e.own(t)), yes = t.kind == "yes") }.filter { a.on(it.cat) }
    private val money: List<Thing> = if (!a.on(Cat.FIN)) emptyList() else { val by = HashMap<String, DoubleArray>(); for (t in a.txs) { val i = e.idx(t.date); if (t.type == "Expense" && t.category.isNotBlank() && !t.auto && i in 0 until e.n) by.getOrPut(t.category) { DoubleArray(e.n) }[i] += t.amount }
        if (GIFTS in a.categories) by.getOrPut(GIFTS) { DoubleArray(e.n) }
        by.entries.filter { (k, v) -> k == GIFTS || v.count { it > 0 } >= SIDE }.sortedBy { it.key }.map { (k, v) -> Thing("spend:$k", k, Cat.FIN, Sort.MONEY, 0, v = DoubleArray(e.n) { if (e.use[it] && e.logged[it] && e.moneyInUse) v[it] else NA }) } }
    /** Totals that a flight or an experiment watches. They get a circle, but no lines between days: they are made of other circles. */
    private val totals: List<Thing> = (a.trials.map { it.metric } + sn.conquests.flatMap { c -> c.fronts.map { it.key } }).toSet().mapNotNull { k -> S.entries.firstOrNull { it.name == k && it !in SHOWN && it.cat != null && a.on(it.cat) } }.map { Thing(it.name, it.label, it.cat!!, Sort.METRIC, wayOf(it), it, v = mask(e[it]), yes = it.f == "yn") }
    /** What has a value every day. */ private val daily: List<Thing> = measured + habits + trackers + money
    private val flights: List<Pair<Thing, Conquest>> = sn.conquests.map { c -> Thing("cq:${c.id}", c.name.ifBlank { c.plan.label }, flightArea(c), Sort.MISSION, 0) to c }.filter { a.on(it.first.cat) }
    /** Every question once, as in the lab: all tries at it belong together. */
    private val tests: List<Pair<Thing, List<Trial>>> = a.trials.groupBy { Triple(it.what.trim().lowercase(), it.metric, it.next) }.values.mapNotNull { l -> val x = l.maxBy { it.start }; val c = (daily + totals).firstOrNull { it.key == x.metric }?.cat ?: return@mapNotNull null; Thing("trial:${x.id}", x.what, c, Sort.TEST, 0) to l }
    private val happenings: List<Pair<Thing, List<Event>>> = a.events.filter { it.start <= sn.today }.groupBy { it.type }.map { (t, l) -> Thing("event:$t", if (l.size == 1 && l[0].name.isNotBlank()) l[0].name else t, when (t) { "Sick" -> Cat.HEALTH; "Exams" -> Cat.PROD; "Competition" -> Cat.HEALTH; else -> Cat.MOOD }, Sort.EVENT, 0) to l }.filter { a.on(it.first.cat) }
    /** All circles, area by area. Things without a value yet are there too, so the map isn't empty at the start: see [Thing.days]. */
    val things: List<Thing> = (daily + totals + flights.map { it.first } + tests.map { it.first } + happenings.map { it.first }).sortedBy { it.cat.ordinal }
    private val by = things.associateBy { it.key }
    operator fun get(key: String): Thing? = by[key]

    // ---------- your own days ----------
    private class Row(val t: Thing, /** What is tested. For rare things whether, not how much: a dozen large amounts would fool the test. */ val near: DoubleArray, /** What the difference is read from. */ val much: DoubleArray, val like: Double)
    private val rows: List<Row> by lazy { daily.filter { it.days >= need && (!it.yes && !it.rare || it.v.count { x -> x > 0 } >= SIDE && it.v.count { x -> x == 0.0 } >= SIDE) }.map { t -> val much = if (t.stat != null) e.near(t.stat) else e.calm(t.v); val n = if (t.rare) e.calm(DoubleArray(e.n) { if (t.v[it].ok) (if (t.v[it] > 0) 1.0 else 0.0) else NA }) else much; Row(t, n, much, dayToDay(n)) } }
    /** How many pairs were looked at. The more there are, the higher the bar for each one. */ var tried = 0; private set

    /** Lines between days, before experiments and flights. */
    private val fromDays: List<Tie> by lazy {
        class Ask(val x: Row, val y: Row, val lag: Int, val q: Tested, val sum: Boolean = false)
        val asks = ArrayList<Ask>(); val sums = ArrayList<Ask>()
        fun ask(x: Row, y: Row, lag: Int, sum: Boolean = false) { val q = linkOf(x.near, y.near, lag, x.like, y.like) ?: return; if (q.n >= need) (if (sum) sums else asks) += Ask(x, y, lag, q, sum) }
        for (i in rows.indices) for (j in i + 1 until rows.size) { val x = rows[i]; val y = rows[j]
            if (x.t.night && y.t.night) { val b = setOf(x.t.stat, y.t.stat); if (b == setOf(S.BED, S.SLEEP)) (if (x.t.stat == S.BED) ask(x, y, 0, true) else ask(y, x, 0, true)); continue }
            if (tied(x.t, y.t)) continue
            if (x.t.night || y.t.night) { val (n, d) = if (x.t.night) x to y else y to x; ask(n, d, 0); if (n.t.stat != S.WAKE) ask(d, n, 1) }
            else { ask(x, y, 0); if (next(x.t, y.t)) ask(x, y, 1); if (next(y.t, x.t)) ask(y, x, 1) } }
        tried = asks.size; val bar = cutoff(asks.map { it.q.p }, LUCK); val pass = asks.filter { it.q.p <= bar && abs(it.q.r) >= WEAK }.toMutableList(); pass += sums.filter { it.q.p <= .01 && abs(it.q.r) >= WEAK }
        val habitsToo by lazy { HabitLinks(e, a.num("a_lawn").toInt()).real }
        val same by lazy { sn.ins.sameDay.map { it.about.toSet() }.toSet() }; val after by lazy { sn.ins.nextDay.map { it.about }.toSet() }
        /** The other pages have to agree where they ask the same. */
        fun agreed(k: Ask): Boolean { val s = k.x.t.stat; val t = k.y.t.stat; val h = k.x.t.key.slot(); val g = k.y.t.key.slot(); if (k.sum) return true
            if (h != null && g != null && k.lag == 0) return (min(h, g) to max(h, g)) in habitsToo; if (s == null || t == null || s !in Insights.INPUTS) return true
            return if (k.lag == 0) t !in Insights.INPUTS || setOf(s, t) in same else t !in Insights.OUT || listOf(s, t) in after }
        val out = ArrayList<Tie>(); val met = HashSet<Set<String>>()
        for (k in pass.sortedBy { it.lag }) { if (!agreed(k)) continue; val d = apart(k.x, k.y, k.lag) ?: continue; if (d == 0.0 || (d > 0) != (k.q.r > 0)) continue
            val timed = k.x.t.night || k.y.t.night; val pair = setOf(k.x.t.key, k.y.t.key)
            fun add(x: Row, y: Row, way: Way, diff: Double) { out += Tie(x.t, y.t, Basis.DAYS, way, k.lag, abs(k.q.r), k.q.n, k.q.p, diff, y.t.good * (if (diff > 0) 1 else -1), sum = k.sum) }
            if (timed) { add(k.x, k.y, Way.FIRST, d); continue }
            if (k.lag == 1 && pair in met) continue // already there, with its direction
            // which one comes first: what a day adds to the next one, beyond what that one carries over by itself
            val f = flowOf(k.x.near, k.y.near); val xy = f != null && f.pab <= EACH && (f.ab > 0) == (k.q.r > 0); val yx = f != null && f.pba <= EACH && (f.ba > 0) == (k.q.r > 0)
            if (k.lag == 1) { if (xy) { add(k.x, k.y, if (yx) Way.BOTH else Way.FIRST, d); met += pair }; continue } // without it a line would only be an echo of the same day
            met += pair; if (yx && !xy) apart(k.y, k.x, 0)?.let { add(k.y, k.x, Way.FIRST, it) } else add(k.x, k.y, if (xy && yx) Way.BOTH else if (xy) Way.FIRST else Way.OPEN, d) }
        out
    }
    /** What may show a day later. Asking everything about everything would only raise the bar for the questions that matter. */
    private fun next(x: Thing, y: Thing) = !(x.sort == Sort.HABIT && y.sort == Sort.HABIT) && (y.stat in LATER || y.sort == Sort.TRACKER)
    private fun String.slot() = if (startsWith("habit:")) drop(6).toIntOrNull() else null
    /** How far apart [y] is on days with more of [x] than usual and on the others. The same split as on the page of links. */
    private fun apart(x: Row, y: Row, lag: Int): Double? { var hi = 0.0; var lo = 0.0; var a = 0; var b = 0
        for (i in 0 until e.n - lag) { val u = x.near[i]; val w = y.much[i + lag]; if (!u.ok || !w.ok) continue; if (if (x.t.yes || x.t.rare) x.t.v[i] > 0 else u >= 0) { hi += w; a++ } else { lo += w; b++ } }
        return if (a < SIDE || b < SIDE) null else hi / a - lo / b }
    /** Two names for the same thing, or a part and its whole. A line there would say nothing. */
    private fun tied(x: Thing, y: Thing): Boolean { fun st(t: Thing): S? = t.stat ?: t.key.slot()?.let { a.selfRule(it)?.stat }
        val s = st(x); val t = st(y)
        if (s != null && t != null && (s == t || TIED.any { s in it && t in it })) return true
        fun cash(k: Thing) = k.sort == Sort.MONEY || k.stat == S.SPENT || k.stat == S.IMPULSE
            return cash(x) && cash(y) }

    // ---------- flights, events and experiments ----------
    private class Cut(val from: Thing, /** What it set out to change. */ val aims: Set<String>, val rows: List<Triple<Thing, Tested, Since>>)
    /** Every number on two sets of days, tested with the same test. Weekdays are taken out, seasons can't be: the stretch is too short for that. */
    private fun cut(from: Thing, on: (Int) -> Boolean, off: (Int) -> Boolean, all: Boolean, aims: Set<String> = emptySet()): Cut = Cut(from, aims, (measured + totals + trackers + habits.filter { it.key in aims }).mapNotNull { t ->
        val v = if (all) (if (t.stat != null) e[t.stat] else e.own(t.tracker!!)) else t.v; val x = DoubleArray(e.n) { NA }; val y = DoubleArray(e.n) { NA }; val s = ArrayList<Double>(); val o = ArrayList<Double>()
        for (i in 0 until e.n) if (v[i].ok) { val d = e.date(i); if (on(d)) { x[i] = 1.0; y[i] = v[i]; s += v[i] } else if (off(d)) { x[i] = 0.0; y[i] = v[i]; o += v[i] } }
        if (s.size < SIDE || o.size < SIDE) null else e.flat(y).let { z -> // how much days drag on is read inside each stretch: the jump between them would look like dragging too
            val m = avg(z.indices.filter { x[it] == 1.0 }.map { z[it] }); val k = avg(z.indices.filter { x[it] == 0.0 }.map { z[it] }); linkOf(x, z, 0, 1.0, dayToDay(DoubleArray(e.n) { if (z[it].ok) z[it] - (if (x[it] == 1.0) m else k) else NA })) }?.let { Triple(t, it, Since(t, avg(o), avg(s), o.size, s.size, it.p, false)) } })
    private fun Conquest.to() = min(over ?: sn.today, sn.today)
    private val cuts: List<Cut> by lazy {
        flights.filter { (_, c) -> c.start <= sn.today }.map { (t, c) -> cut(t, { it in c.start..c.to() }, { it in c.start - AROUND until c.start }, false, c.fronts.map { it.key }.toSet()) } +
            happenings.map { (t, l) -> val of = { d: Int -> l.any { d in it.start..(it.end ?: sn.today) } }; cut(t, of, { d -> !of(d) && l.any { d in it.start - AROUND..(it.end ?: sn.today) + AROUND } }, true) } }
    private fun bar(aimed: Boolean, q: Double) = cutoff(cuts.flatMap { c -> c.rows.filter { (it.first.key in c.aims) == aimed }.map { it.second.p } }, q)
    private val aimBar by lazy { bar(true, AIMED) }; private val asideBar by lazy { bar(false, ASIDE) }
    private fun Triple<Thing, Tested, Since>.clear(c: Cut) = second.p <= (if (first.key in c.aims) aimBar else asideBar) && abs(second.r) >= WEAK
    /** Lab answers that were opened. A sealed envelope stays sealed on the map too. */
    private val answers: List<Triple<Thing, Trial, LabReport>> by lazy { tests.mapNotNull { (t, l) -> val x = l.filter { it.ended != null || it.done(sn.today) && a.opened(it) }.maxByOrNull { it.start } ?: return@mapNotNull null; if (l.any { it.done(sn.today) && !a.opened(it) }) return@mapNotNull null; val r = e.labTogether(x) ?: e.labReport(x) ?: return@mapNotNull null; Triple(t, x, r) } }

    /** Before and since for a flight, an event or an opened experiment. Every number with enough days on both sides, the clear ones first. */
    fun since(key: String): List<Since> { val t = by[key] ?: return emptyList()
        if (t.sort == Sort.TEST) { val (_, x, _) = answers.firstOrNull { it.first.key == key } ?: return emptyList(); val y = by[x.metric] ?: return emptyList(); fun of(r: IntRange) = r.mapNotNull { d -> y.v.getOrNull(e.idx(d))?.takeIf { it.ok } }
            val b = of(x.start - AROUND until x.start); val s = of(x.start..min(sn.today, x.ended ?: x.shows(x.end)))
            return if (b.size < SIDE || s.size < SIDE) emptyList() else listOf(Since(y, b.average(), s.average(), b.size, s.size, NA, false)) }
        val c = cuts.firstOrNull { it.from.key == key } ?: return emptyList(); return c.rows.map { r -> r.third.let { Since(it.of, it.before, it.since, it.nBefore, it.nSince, it.p, r.clear(c)) } }.sortedWith(compareBy({ !it.clear }, { it.p })) }

    private val fromCuts: List<Tie> by lazy { cuts.flatMap { c -> c.rows.filter { it.clear(c) }.map { (t, q, s) -> val f = flights.firstOrNull { it.first === c.from }?.second
        val back = { if (f != null && t.stat != null && e.rebound(t.stat, f.start)?.let { it.came > 0 == s.diff > 0 } == true) two("The two weeks before were unusual for you, so part of this would have come by itself.", "Cele două săptămâni de dinainte au fost neobișnuite pentru tine, așa că o parte ar fi venit de la sine.") else "" }
        Tie(c.from, t, Basis.SINCE, Way.FIRST, 0, abs(q.r), q.n, q.p, s.diff, t.good * (if (s.diff > 0) 1 else -1), before = s.before, since = s.since, note2 = back) { sinceText(this, f, sn.today) } } } }
    private val fromLab: List<Tie> by lazy { answers.filter { it.third.real }.mapNotNull { (t, x, r) -> val y = by[x.metric] ?: return@mapNotNull null
        Tie(t, y, Basis.TESTED, Way.FIRST, if (x.next) 1 else 0, abs(r.size).let { it / sqrt(it * it + 4) }, r.points.size, r.p, r.diff, r.better, before = r.off, since = r.on) } }

    // ---------- all of it ----------
    /** Every line from your own life: days, flights, events and experiments. Strongest first. Rules are in [rules]. */
    val lines: List<Tie> by lazy { (fromLab + fromCuts + fromDays).sortedByDescending { it.strength } }
    /** The general rules, each with what your days say about it. */ val rules: List<RuleState> by lazy { RULES.mapNotNull { ruleState(it) } }
    private fun ruleState(r: Rule): RuleState? { val f = find(r.from) ?: return null; val t = find(r.to) ?: return null
        val own = fromDays.firstOrNull { it.from === f && it.to === t } ?: fromDays.firstOrNull { it.from === t && it.to === f && it.way != Way.FIRST }
        val n = (0 until e.n).count { f.v[it].ok && (if (!f.night && t.night) it + 1 < e.n && t.v[it + 1].ok else t.v[it].ok) }
        val line = Tie(f, t, Basis.RULE, Way.FIRST, if (!f.night && t.night) 1 else 0, .3, 0, NA, NA, r.way * t.good, rule = r)
        return RuleState(r, line, own, n, if (own != null) (if ((own.diff > 0) == (r.way > 0)) Agree.SAME else Agree.OPPOSITE) else if (n >= ENOUGH && rows.any { it.t === f } && rows.any { it.t === t }) Agree.QUIET else Agree.OPEN) }
    /** The circle a rule means. "idea:Coffee" is a tracker of that name, in either language. */
    private fun find(k: String): Thing? = if (!k.startsWith("idea:")) by[k] else trackers.firstOrNull { val w = k.drop(5); it.label.trim().equals(w, true) || it.label.trim().equals(tr(w), true) || it.label.trim().equals(IDEA_RO[w], true) }

    /** All lines to draw: your own, and the rules your days haven't replaced or contradicted. */
    fun shown(own: Boolean = true, rules: Boolean = true, missions: Boolean = true, tests: Boolean = true, least: Double = 0.0): List<Tie> =
        lines.filter { it.strength >= least && when (it.basis) { Basis.TESTED -> tests; Basis.SINCE -> if (it.from.sort == Sort.MISSION) missions else own; else -> own } } + if (rules) this.rules.filter { it.own == null }.map { it.line } else emptyList()
    /** What drives [key], strongest first. */ fun drivers(key: String, l: List<Tie> = lines): List<Tie> = l.filter { it.way != Way.OPEN && (it.to.key == key || it.way == Way.BOTH && it.from.key == key) }
    /** What [key] drives, strongest first. */ fun driven(key: String, l: List<Tie> = lines): List<Tie> = l.filter { it.way != Way.OPEN && (it.from.key == key || it.way == Way.BOTH && it.to.key == key) }
    /** What came on the same days, without knowing which one comes first. */ fun together(key: String, l: List<Tie> = lines): List<Tie> = l.filter { it.way == Way.OPEN && (it.from.key == key || it.to.key == key) }

    /** How much each circle matters, 0 to 1: how strongly it moves other things, how many of them, and how often it is there. As long as your own days show no line at all, it is counted from the rules: [early]. */
    val weight: Map<String, Double> by lazy { val l = if (early) rules.map { it.line } else lines; val w = HashMap<String, Double>()
        for (x in l) { val f = if (x.from.v.isEmpty()) 1.0 else often(x.from); val t = if (x.to.v.isEmpty()) 1.0 else often(x.to); if (x.way == Way.FIRST) w.merge(x.from.key, x.strength * f, Double::plus) else { w.merge(x.from.key, x.strength * f / 2, Double::plus); w.merge(x.to.key, x.strength * t / 2, Double::plus) } }
        val m = w.values.maxOrNull() ?: 1.0; things.associate { it.key to (w[it.key] ?: 0.0) / m } }
    /** True until your own days have a line. */ val early: Boolean by lazy { lines.isEmpty() }
    /** Share of the last 90 days with a value. Before there is one it counts in full. */
    private fun often(t: Thing): Double = if (early) 1.0 else { val r = max(0, e.n - 90) until e.n; r.count { t.v[it].ok }.toDouble() / r.count() }
    /** 1 good for you, -1 costs you, 0 not clear yet. Taken from what goes with it, never from an opinion about it. */
    val tone: Map<String, Int> by lazy { val l = if (early) rules.map { it.line } else lines; things.associate { t -> val s = l.sumOf { x -> if (x.from === t || x.way != Way.FIRST && x.to === t) (if (x.from === t) x.good else x.from.good * (if (x.diff > 0) 1 else -1)) * x.strength else 0.0 }; t.key to if (abs(s) < .1) 0 else if (s > 0) 1 else -1 } }
    /** The list on the left: what moves you most. */
    fun moves(k: Int = 12): List<Thing> = things.filter { (weight[it.key] ?: 0.0) > 0 }.sortedByDescending { weight[it.key] }.take(k)

    /** What to say when there are no lines of your own yet. Empty when there are. */
    val missing: String get() { if (lines.isNotEmpty()) return ""; val most = daily.map { it.days }.sortedDescending().getOrElse(1) { 0 }; val k = need - most
        return if (k > 0) (if (k == 1) two("One more day with two values, and the map starts to look for lines.", "Încă o zi cu două valori și harta începe să caute legături.") else two("$k more days with two values each, and the map starts to look for lines.", "Încă $k zile cu câte două valori și harta începe să caute legături.")) else two("Nothing in your days stands out from luck so far. That's normal, it takes time.", "Deocamdată, nimic din zilele tale nu pare mai mult decât o întâmplare. E normal, durează.") }

    private companion object {
        /** Has a general rule, so it is on the map before the first gift. */ const val GIFTS = "Gifts"
        /** Totals and scores are left out: they are made of other circles. */
        val SHOWN = listOf(S.SLEEP, S.BED, S.WAKE, S.STEPS, S.EXER, S.RUN, S.WEIGHT, S.KCAL, S.CARBS, S.FATS, S.PROTEIN, S.WATER, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.PARTNER, S.PC, S.PHONE, S.COUNTER, S.SPENT, S.IMPULSE, S.INCOME, S.SAVED)
        val LATER = setOf(S.MOOD, S.PROD, S.FOCUS, S.SOCIAL, S.STUDY, S.PHONE, S.EXER)
        val TIED = listOf(setOf(S.SLEEP, S.BED, S.WAKE), setOf(S.STEPS, S.EXER, S.RUN, S.WORKOUT), setOf(S.KCAL, S.CARBS, S.FATS, S.PROTEIN), setOf(S.PC, S.SCREEN), setOf(S.PHONE, S.SCREEN), setOf(S.STUDY, S.SCHOOL, S.OUTSIDE), setOf(S.SPENT, S.IMPULSE))
    }
}
/** From this many shared days on, "not in your days so far" is fair to say. */
const val ENOUGH = 60

/** More sleep counts as better, as in the lab. */
internal fun wayOf(s: S) = if (s == S.SLEEP) 1 else s.dir
private val IDEA_RO = mapOf("Coffee" to "Cafea", "Stress" to "Stres", "Time outside" to "Timp afară")
/** Trackers have no category. The ready-made ones go where they belong, everything else sits with the habits. */
private fun areaOf(t: Tracker): Cat { val n = t.name.trim(); fun any(vararg w: String) = w.any { n.equals(it, true) || n.equals(tr(it), true) }
    return if (t.id == HEART || any("Headache", "Durere de cap", "Energy", "Energie", "Nap", "Somn de zi", "Time outside", "Timp afară", "Cigarettes", "Țigări")) Cat.HEALTH else if (any("Coffee", "Cafea")) Cat.NUTR else if (any("Stress", "Stres")) Cat.MOOD else if (any("Pages read", "Pagini citite")) Cat.PROD else Cat.HABITS }
/** A flight sits where its first number is. */
private fun flightArea(c: Conquest): Cat = c.fronts.firstOrNull()?.key?.let { k -> if (k.startsWith("habit:")) Cat.HABITS else S.entries.firstOrNull { it.name == k }?.cat } ?: c.plan.fronts.firstOrNull()?.cat ?: Cat.HABITS

private var kept: Drives? = null; private val KEY = Any()
/** The map of this snapshot, worked out once and kept until the next one is asked for. Call it away from the main thread the first time. */
fun Snap.drives(): Drives = synchronized(KEY) { kept?.takeIf { it.sn === this } ?: Drives(this).also { kept = it } }

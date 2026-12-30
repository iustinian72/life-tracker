package com.lifetracker.app.engine

import java.util.Random
import kotlin.math.*

/** Made-up sample data for the demo mode and the tests. Never mixed with real data. */
object Demo {
    fun make(today: Int, days: Int = 200, seed: Long = 7, start: Int = today - days + 1): AppData {
        val r = Random(seed); val n = today - start + 1
        fun g(m: Double, s: Double) = m + r.nextGaussian() * s
        fun clampI(v: Double, a: Int, b: Int) = v.roundToInt().coerceIn(a, b)
        val base = AppData()
        val m0 = start.date().withDayOfMonth(1).ep()
        val names = listOf("Read 10 pages", "Stretch", "No sugar", "Plan tomorrow", "Cold shower", "Journal")
        var mood = 6.5; var weight = 78.5; var counter = 1.0
        val exam = start + 60..start + 72; val trip = start + 110..start + 116
        val map = HashMap<Int, DayLog>(); val tx = ArrayList<Tx>(); var id = 0
        fun t(d: Int, type: String, a: Double, pay: String, cat: String = "", src: String = "", pot: String = "", kind: String = "", joy: Int? = null, worth: Boolean? = null, note: String = "") { tx += Tx("d${id++}", d, type, round(a), pay, cat, src, pot, kind, joy, worth, note) }
        for (i in 0 until n) {
            val d = start + i; val wd = Fmt.wd(d); val dt = d.date(); val prog = i.toDouble() / n
            if (i in setOf(17, 41, 42, 88, 131) && i < n - 8) continue
            val isExam = d in exam; val isTrip = d in trip
            val late = (if (wd >= 5) .9 else 0.0) - prog * .4 + (if (isTrip) 1.0 else 0.0)
            val bed = 23.3 + late + g(0.0, .55); val sleep = (7.6 - (if (isExam) .8 else 0.0) + (if (wd >= 6) .7 else 0.0) + g(0.0, .7)).coerceIn(4.0, 11.0)
            val bm = Math.floorMod((bed * 12).roundToInt() * 5, 1440); val wake = Math.floorMod(bm + (sleep * 12).roundToInt() * 5, 1440)
            val gym = wd in listOf(1, 3, 5) && r.nextDouble() < .85 && !isTrip; val volley = wd == 6 && r.nextDouble() < .6; val run = wd in listOf(2, 7) && r.nextDouble() < .6
            val steps = clampI(g(8600 + prog * 1800 + (if (isTrip) 6000 else 0) + (if (gym) 900 else 0), 2300.0), 1500, 28000)
            val school = if (wd <= 5 && !isTrip) clampI(g(300.0, 35.0) / 5, 20, 80) * 5 else 0
            val out = clampI(g(if (isExam) 190.0 else if (wd == 6) 40.0 else 85.0, 40.0) / 5, 0, 70) * 5
            val screen = (6.8 - prog * 1.2 - (sleep - 7.5) * .5 + (if (wd >= 6) 1.0 else 0.0) - (if (isTrip) 2.0 else 0.0) + g(0.0, 1.2)).coerceIn(1.0, 14.0)
            val partner = r.nextDouble() < (if (wd >= 5) .75 else .35)
            mood = (.45 * mood + .55 * (6.4 + (sleep - 7.5) * .7 + (if (gym || volley || run) .5 else 0.0) + (if (partner) .7 else 0.0) - (screen - 6) * .25 + (if (isTrip) 1.2 else 0.0) - (if (isExam) .7 else 0.0)) + g(0.0, .7)).coerceIn(2.0, 10.0)
            counter = (.5 * counter + .5 * (1.2 - prog - (mood - 6.5) * .35) + g(0.0, .5)).coerceIn(0.0, 3.0)
            val prod = (5.6 + (sleep - 7.5) * .5 + (school + out - 300) / 160.0 - (screen - 6) * .3 + prog + g(0.0, .8)).coerceIn(1.0, 10.0)
            weight += g(-.012, .16)
            val km = if (run) (g(5.0, 1.2).coerceIn(2.5, 9.0) * 10).roundToInt() / 10.0 else null
            val prot = g(142.0, 18.0); val carb = g(265.0, 35.0); val fat = g(76.0, 11.0)
            val done = names.indices.filter { r.nextDouble() < .5 + prog * .3 + (mood - 6.5) * .06 - it * .04 + (if (it == 5 && gym) .2 else 0.0) }.toSet().let { s -> if (Math.floorMod(d * 7919, 10) >= 6) s else if (0 in s) s + setOf(1, 5) else s - setOf(1, 5) } // reading, stretching and the journal go together, so the sample has a group to show
            map[d] = DayLog(bm, wake, steps.toDouble(), if (r.nextDouble() < .7) (weight * 10).roundToInt() / 10.0 else null, gym || volley, if (gym) listOf("", "Gym Push", "", "Gym Pull", "", "Gym Legs")[wd] else if (volley) "Volleyball" else "",
                if (gym) clampI(g(75.0, 10.0) / 5, 8, 24) * 5 else if (volley) 100 else null, run, km?.let { (it * g(5.8, .3)).roundToInt().toDouble() }, km, null,
                round((4 * (prot + carb) + 9 * fat) / 10) * 10, round(carb), round(fat), round(prot), clampI(g(2350.0 + (if (gym) 350 else 0), 420.0) / 50, 16, 90) * 50.0, school, out, clampI(g(70 + prog * 10 + (prod - 6) * 3, 7.0), 20, 100).toDouble(),
                round(prod), round(mood), clampI(g(5.6 + (if (partner) 1.2 else 0.0) + (if (wd >= 5) .7 else 0.0), 1.1), 1, 10).toDouble(), partner, clampI(screen * .56 * 12, 0, 140) * 5, clampI(screen * .44 * 12, 0, 140) * 5, counter.roundToInt(),
                if (isTrip && d == trip.first) "First day of the trip" else NOTES.getOrNull(Math.floorMod(d * 31, 97)) ?: "", done)
            // money
            val dom = dt.dayOfMonth
            if (dom == 1) { t(d, "Income", 1500.0, "Card", src = "Allowance"); t(d, "Expense", 45.0, "Card", "Subscriptions", kind = "Planned want", joy = 4, worth = true, note = "Music") }
            if (dom == 12) t(d, "Income", 900 + g(0.0, 150.0), "Cash", src = "Freelance")
            if (dom == 13) { t(d, "Saving", 350.0, "Card", pot = "Laptop"); t(d, "Saving", 150.0, "Card", pot = "Summer trip") }
            if (wd in listOf(1, 4, 6)) t(d, "Expense", g(75.0, 22.0).coerceAtLeast(15.0), if (r.nextDouble() < .7) "Card" else "Cash", "Food & groceries", kind = "Need", joy = 3, worth = true)
            if (r.nextDouble() < .22 + (if (mood < 6) .15 else 0.0)) t(d, "Expense", g(45.0, 18.0).coerceAtLeast(8.0), if (r.nextDouble() < .6) "Card" else "Cash", if (r.nextDouble() < .6) "Eating out" else "Fun & going out", kind = "Impulse", joy = 2 + r.nextInt(3), worth = r.nextDouble() < .6)
            if (wd == 6 && r.nextDouble() < .7) t(d, "Expense", g(85.0, 30.0).coerceAtLeast(20.0), "Card", "Fun & going out", kind = "Planned want", joy = 3 + r.nextInt(3), worth = if (d == today - 1) null else true)
            if (wd == 2) t(d, "Expense", 20.0, "Cash", "Transport", kind = "Need", joy = 3, worth = true)
            if (r.nextDouble() < .035) t(d, "Expense", g(260.0, 80.0).coerceAtLeast(90.0), "Card", listOf("Clothes", "Tech", "Health & sport")[r.nextInt(3)], kind = "Planned want", joy = 3 + r.nextInt(3), worth = r.nextDouble() < .8)
        }
        fun c(v: Double) = listOf(Change(BASE, v))
        val trials = listOf(Trial("x1", tr("A 20-minute walk"), "own:energy", today - 70, 1, 21, seed = 11), Trial("x2", tr("No phone after 22:00"), S.SLEEP.name, today - 9, 1, 14, true, 5)).filter { it.start >= start }
        own(map, today, trials.firstOrNull { it.id == "x1" })
        val lab = labDemo(AppData(start = start, days = map, trials = trials), today)
        return flown(base.copy(days = lab.days, trials = lab.trials, trackers = listOf(Tracker("coffee", "Coffee", "count", "cups", 0, color = 5, since = start), Tracker("energy", "Energy", "scale", "", 1, false, 1, start), Tracker("headache", "Headache", "yes", "", -1, color = 3, since = start)), txs = tx, start = start, balanceDate = start,
            goals = mapOf(G.KCAL to c(2400.0), G.CARBS to c(270.0), G.FATS to c(75.0), G.PROTEIN to c(145.0), G.SCHOOL to c(5.0), G.OUTSIDE to c(1.0), G.RUN to c(30.0), G.WEIGHT to c(76.0), G.STEPS to listOf(Change(start + 90, 9000.0, "Exam term"))),
            budgets = mapOf("Food & groceries" to listOf(Change(m0, 1000.0)), "Eating out" to listOf(Change(m0, 250.0)), "Transport" to listOf(Change(m0, 120.0)), "Fun & going out" to listOf(Change(m0, 450.0)), "Clothes" to listOf(Change(m0, 150.0)), "Subscriptions" to listOf(Change(m0, 60.0)), INCOME to listOf(Change(m0, 2450.0)), SAVE to listOf(Change(m0, 400.0))),
            habitNames = names.mapIndexed { i, s -> NameChange(BASE, i, s) },
            events = listOf(Event("e1", "Exams", "Winter exam session", false, exam.first, exam.last), Event("e2", "Travel", "Trip to the mountains", false, trip.first, trip.last),
                Event("e3", "Other", "No phone after 22:00", true, start + 130, start + 150, true, S.PHONE.name), Event("e4", "Vacation", "Weekend away", false, today + 3, today + 6)),
            pots = listOf(Pot("p1", "Laptop", 5000.0, today + 240), Pot("p2", "Summer trip", 2000.0, today + 120)),
            subs = listOf(Sub("s1", tr("Music"), 45.0, "Monthly", start.date().withDayOfMonth(1).ep(), "Card", prices = listOf(Change(start, 38.0), Change(start + 100, 45.0)), used = listOf(9, 6, 4, 2, 1, 0).map { today - it }), Sub("s2", tr("Cloud storage"), 90.0, "Yearly", start + 20, "Card"), Sub("s3", tr("Gym"), 150.0, "Monthly", today + 2 - 28, "Card", used = listOf(12, 8, 5, 3).map { today - it }), Sub("s4", tr("Phone plan"), 35.0, "Monthly", today + 9 - 60, "Card", type = "Bill"),
                Sub("s5", tr("Video streaming"), 40.0, "Monthly", today + 5, "Card", trial = today + 5), Sub("s6", tr("Allowance"), 1500.0, "Monthly", start.date().withDayOfMonth(1).ep(), "Card", type = "Income"), Sub("s7", tr("News app"), 25.0, "Monthly", start + 3, "Card", active = false, ended = today - 80)),
            wishes = listOf(Wish("w1", "Headphones", 450.0, today - 8, 7), Wish("w2", "Concert ticket", 220.0, today - 2, 7), Wish("w3", "Third hoodie", 180.0, today - 40, 7, "dropped", today - 33)), owes = listOf(Owe("o1", "Andrei", 60.0, false, today - 6, note = "Pizza night")),
            snaps = listOf(1, 2, 3).map { k -> val m = today.date().withDayOfMonth(1).minusMonths((3 - k).toLong()).ep(); Snapshot(m, 180.0, 2500.0 + 350 * k, 900.0 + 500 * k, null) },
            prefs = if (today - start >= 60) war(today) else emptyMap(), nums = lab.nums + mapOf("startCash" to 400.0, "startCard" to 2600.0)), today)
    }
    /** A warpath in its third week. */
    /** Two flights that are over: a landing and one that failed, so that the star map and the debrief have something to show. */
    private fun flown(a: AppData, today: Int): AppData { if (today - a.days.keys.min() < 150) return a; fun mean(r: IntRange, f: (DayLog) -> Double?) = r.mapNotNull { a.days[it]?.let(f) }.let { if (it.isEmpty()) NA else it.average() }
        fun flight(id: String, name: String, plot: String, s: Int, days: Int, goal: Goal, k: Double, vow: String, keep: Boolean, route: List<String>): AppData.() -> AppData = { val f = listOf<Pair<String, (DayLog) -> Double?>>("STEPS" to { it.steps }, "MOOD" to { it.mood }).mapNotNull { (n, g) -> val b = mean(s - 30..s - 1, g); val z = mean(s + days - 10..s + days - 1, g); if (b.ok && z.ok && kotlin.math.abs(z - b) > 1e-6) Front(n, b + (z - b) * k) else null }; flew(put(Conquest(id, tr(name), plot, s, days, f, tr(vow), null, goal)), id, s + days - 1, route) { d -> if (keep) Math.floorMod(d - s, 9) != 5 else if (d < s + 9) (d - s) % 4 != 3 else (d - s) in listOf(12, 17, 22, 31) }.let { x -> x.put(x.conquests().first { it.id == id }.copy(over = s + days - 1)) }.let { if (keep) it else it.decree(id, s + 6, tr("Notifications off, except from people")) } }
        val x = flight("war2", "10,000 steps a day", "body", today - 128, 21, Goal.ORBIT, .97, "I walk without thinking about it", true, listOf("base", "dail", "same", "port", "floo"))(a); val y = flight("war3", "Under two hours of phone", "screen", today - 92, 45, Goal.MOON, 3.4, "The evening is long again", false, listOf("real", "cut", "grey", "itch", "hand", "brow", "bore"))(x)
        val c = y.conquest(); return if (c == null) y else flew(y, c.id, today - 1, listOf("root", "eve", "dock", "dim", "clos", "worr", "fri", "fall")) { d -> Math.floorMod(d - c.start, 8) != 6 && d !in c.start + 12..c.start + 14 } }
    /** Flies a flight day by day: takes the next open focus of [route], holds it when [good] says so and answers what comes up. */
    private fun flew(a0: AppData, id: String, to: Int, route: List<String>, good: (Int) -> Boolean): AppData { val c = a0.conquests().first { it.id == id }
        // everything is worked out again for each day, so only the weeks a flight looks at come along: with all of them the sample took seconds
        var a = a0.copy(days = a0.days.filterKeys { it in c.start - 45..to + 1 }, txs = emptyList(), start = maxOf(a0.start, c.start - 45), subs = emptyList(), pots = emptyList(), budgets = emptyMap())
        for (d in c.start..to) { val g = Campaign(Snap(a, d), c); if (g.arrived) break; if (g.goal == null) route.firstOrNull { k -> g.by[k]?.stand == Stand.OPEN || g.by[k]?.stand == Stand.GATED }?.let { a = a.aim(id, it, d) }; val h = Campaign(Snap(a, d), c); h.goal?.let { q -> if (good(d)) a = a.tick(id, q.id, d) }; h.question?.let { a = a.keep(id, it.id, d, d % 11 != 0) }
            Campaign(Snap(a, d), c).signal?.let { f -> a = a.answer(id, f.key, if (f.signal.id == "dark") 1 else 0, d) } }; Campaign(Snap(a, to + 1), c).let { g -> if (g.goal == null && !g.arrived) (route + "cave").firstOrNull { k -> g.by[k]?.stand == Stand.OPEN }?.let { a = a.aim(id, it, to + 1) } }; return a0.copy(prefs = a.prefs) }
    private fun war(today: Int): Map<String, String> { val s = today - 30; val c = Conquest("war1", tr("Win back the night"), "sleep", s, 60, listOf(Front("SLEEP", 8.25), Front("BED", 23.0), Front("own:energy", 6.5), Front("habit:3", .85)), tr("I wake up before the alarm and I am not tired") + ".")
        return mapOf("cq:war1" to c.json().toString(), shapeKey("war1") to "1", rulesKey("war1") to "1", "cqd:war1:1" to "$s|${tr("Lights out at 22:45, written on the door")}", "cqd:war1:2" to "${s + 5}|${tr("No more phones in the bedroom")}", "cqd:war1:3" to "${s + 13}|${tr("Last coffee at one")}", "cqd:war1:4" to "${s + 22}|${tr("Reading instead of scrolling")}",
            "cqn:war1:${s + 1}" to "3|${tr("Lay awake for half an hour. It felt strange without the phone, even though it was only on the desk.")}", "cqn:war1:${s + 8}" to "2|${tr("Bad night. The neighbours had a party.")}", "cqn:war1:${s + 17}" to "4|${tr("Woke up before the alarm for the first time in months.")}", "cqn:war1:${s + 26}" to "4|${tr("Less tired in the afternoon. I notice it most at training.")}") }

    /** Trackers and plans. They have their own dice, so the rest of the sample stays as it always was. */
    private fun own(map: HashMap<Int, DayLog>, today: Int, walk: Trial?) {
        val r = Random(3); val plans = listOf("Finish the history essay", "Call grandma", "Clean the desk", "Go for a run", "Prepare the presentation", "Sort the photos")
        for (d in map.keys.sorted()) {
            val l = map.getValue(d); val night = map[d + 1]?.let { Math.floorMod(it.wake!! - it.bed!!, 1440) / 60.0 } ?: 7.5
            val cups = (1.8 - .9 * (night - 7.5) + .6 * r.nextGaussian()).roundToInt().coerceIn(0, 5)
            val energy = (5.6 + .3 * ((l.mood ?: 6.0) - 6) + (if (walk?.on(d) == true) 1.4 else 0.0) + r.nextGaussian()).roundToInt().coerceIn(1, 10)
            var x = l.track("energy", energy.toDouble()); if (cups > 0) x = x.track("coffee", cups.toDouble()); if (r.nextDouble() < .12 + .05 * max(0.0, 7 - night)) x = x.track("headache", 1.0)
            if (d > today - 40) x = x.copy(plan = plans[Math.floorMod(d, plans.size)], planDone = if (d == today) null else r.nextDouble() < .7)
            map[d] = x
        }
    }
}

/** What the sample person wrote now and then. */
private val NOTES = listOf("Slept like a stone and it showed. #sleep", "Long walk with Andrei, talked about nothing important. Best part of the day. #friends", "Too much phone in bed again. Tomorrow it stays in the kitchen.", "Finished the chapter I kept pushing away. Felt lighter the whole evening. #study", "Rain all day. Tea, a book, early night.", "New personal best at the gym. My legs disagree. #gym",
    "Cooked for once. It was edible!", "Tired and grumpy, and mostly hungry, I think.", "Volleyball, then pizza. We lost and nobody cared. #friends", "Quiet day. Not every day has to be something.", "Studied in the library and got twice as much done. #study", "Said no to a party and slept nine hours. No regrets. #sleep")

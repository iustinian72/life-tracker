package com.lifetracker.app.engine

import java.util.Locale
import kotlin.math.*

/** Every daily stat. dir: 1 higher is better, -1 lower is better, 0 neither. f: how to print it. */
enum class S(val label: String, val dir: Int, val f: String, val cat: Cat?) {
    LIFE("Life Score", 1, "0", null),
    HEALTH("Health & Fitness", 1, "0", Cat.HEALTH), NUTR("Nutrition", 1, "0", Cat.NUTR), PRODC("Productivity score", 1, "0", Cat.PROD),
    MOODC("Mood & Social", 1, "0", Cat.MOOD), SCREENC("Screen Time", 1, "0", Cat.SCREEN), HABITC("Habits", 1, "0", Cat.HABITS), FIN("Finances", 1, "0", Cat.FIN),
    SLEEP("Sleep", 0, "h", Cat.HEALTH), BED("Bedtime", -1, "clock", Cat.HEALTH), WAKE("Wake time", 0, "clock", Cat.HEALTH), WORKOUT("Workout or rest day", 1, "yn", Cat.HEALTH),
    STEPS("Steps", 1, "int", Cat.HEALTH), EXER("Exercise", 1, "h", Cat.HEALTH), RUN("Run distance", 1, "km", Cat.HEALTH), WEIGHT("Weight", 0, "kg", Cat.HEALTH),
    KCAL("Calories", 0, "kcal", Cat.NUTR), CARBS("Carbs", 0, "g", Cat.NUTR), FATS("Fats", 0, "g", Cat.NUTR), PROTEIN("Protein", 0, "g", Cat.NUTR), WATER("Water", 1, "ml", Cat.NUTR),
    STUDY("Total study", 1, "h", Cat.PROD), SCHOOL("School study", 1, "h", Cat.PROD), OUTSIDE("Outside study", 1, "h", Cat.PROD), FOCUS("Focus", 1, "pc", Cat.PROD), PROD("Productivity", 1, "1", Cat.PROD),
    MOOD("Mood", 1, "1", Cat.MOOD), SOCIAL("Sociability", 1, "1", Cat.MOOD), PARTNER("Partner time", 1, "yn", Cat.MOOD),
    PC("PC time", -1, "h", Cat.SCREEN), PHONE("Phone time", -1, "h", Cat.SCREEN), SCREEN("Total screen", -1, "h", Cat.SCREEN), COUNTER("Addiction counter", -1, "1", Cat.SCREEN),
    HABITN("Habits done", 1, "yn", Cat.HABITS),
    SPENT("Spent", -1, "lei", Cat.FIN), IMPULSE("Impulse spent", -1, "lei", Cat.FIN), INCOME("Income", 1, "lei", Cat.FIN), SAVED("Saved", 1, "lei", Cat.FIN);

    /** Category scores share their name with the category, so lists that mix them with metrics say "score". */
    val name2 get() = if (f == "0" && cat != null && !label.endsWith("score")) "$label score" else label
    companion object { fun of(c: Cat) = entries[1 + c.ordinal] }
}

/** Every metric score that feeds a category. */
enum class M(val label: String, val weight: String, val cat: Cat, val stat: S?) {
    SLEEP("Sleep", "w_sleep", Cat.HEALTH, S.SLEEP), WORKOUT("Workout", "w_workout", Cat.HEALTH, S.WORKOUT), STEPS("Steps", "w_steps", Cat.HEALTH, S.STEPS),
    EXER("Exercise", "w_exer", Cat.HEALTH, S.EXER), RUN("Run pace", "w_run", Cat.HEALTH, S.RUN), WEIGHT("Weight", "w_weight", Cat.HEALTH, S.WEIGHT),
    KCAL("Calories", "w_kcal", Cat.NUTR, S.KCAL), PROTEIN("Protein", "w_protein", Cat.NUTR, S.PROTEIN), WATER("Water", "w_water", Cat.NUTR, S.WATER),
    CARBS("Carbs", "w_carbs", Cat.NUTR, S.CARBS), FATS("Fats", "w_fats", Cat.NUTR, S.FATS),
    STUDY("Study", "w_study", Cat.PROD, S.STUDY), FOCUS("Focus", "w_focus", Cat.PROD, S.FOCUS), PROD("Productivity", "w_prod", Cat.PROD, S.PROD),
    MOOD("Mood", "w_mood", Cat.MOOD, S.MOOD), SOCIAL("Sociability", "w_social", Cat.MOOD, S.SOCIAL), PARTNER("Partner time", "w_partner", Cat.MOOD, S.PARTNER),
    COUNTER("Counter", "w_counter", Cat.SCREEN, S.COUNTER), SCREEN("Screen time", "w_screen", Cat.SCREEN, S.SCREEN),
    HABITS("Habits", "w_habits", Cat.HABITS, S.HABITN),
    PACE("Budget pace", "w_pace", Cat.FIN, null), SAVINGS("Savings rate", "w_savings", Cat.FIN, null), IMPULSE("Impulse share", "w_impulse", Cat.FIN, S.IMPULSE), NOSPEND("No-spend days", "w_nospend", Cat.FIN, null),
}

enum class Streak(val label: String, val ms: String) {
    LOG("Logging", "Logging"), SLEEP("Sleep in range", "Sleep in range"), BED("Bedtime on time", "Bedtime on time"), WORKOUT("Workout or rest day", "Workout"),
    STEPS("Step goal", "Step goal"), EXER("Exercise goal", "Exercise goal"), KCAL("Calories on target", "Calories on target"), PROTEIN("Protein on target", "Protein on target"),
    WATER("Water goal", "Water goal"), STUDY("Study goal", "Study goal"), FOCUS("Focus goal", "Focus goal"), PROD("Productivity goal", "Productivity goal"),
    MOOD("Mood goal", "Mood goal"), SOCIAL("Sociability goal", "Sociability goal"), SCREEN("Screen under limit", "Screen under limit"), COUNTER("Counter at 0", "Counter at 0"), NOSPEND("No-spend days", "No-spend days"),
}

object Fmt {
    /** Nothing has no sign: -0.3 lei is 0 lei, not -0. */
    fun String.zero() = if (length > 1 && (this[0] == '-' || this[0] == '+') && all { it in "+-0.," }) drop(1) else this
    fun n0(v: Double): String = if (!v.isFinite()) "–" else String.format(Locale.US, "%,.0f", v).zero()
    fun n1(v: Double): String = if (!v.isFinite()) "–" else String.format(Locale.US, "%,.1f", v).zero()
    fun trim(v: Double): String = if (!v.isFinite()) "–" else if (abs(v - v.roundToLong()) < .05) n0(v) else n1(v)
    /** Money to the last ban: 24, 23.99, 45.50. */
    fun sum(v: Double): String = if (!v.isFinite()) "–" else if (abs(v - v.roundToLong()) < .005) n0(v) else String.format(Locale.US, "%,.2f", v).zero()
    fun pct(v: Double): String = if (!v.isFinite()) "–" else "${(v * 100).roundToInt()}%"
    fun signed(v: Double): String = if (!v.isFinite()) "–" else String.format(Locale.US, "%+.1f", v).zero()
    fun clock(h: Double): String { if (!h.isFinite()) return "–"; val m = Math.floorMod((h * 60).roundToInt(), 1440); return "%02d:%02d".format(m / 60, m % 60) }
    fun dur(h: Double): String { if (!h.isFinite()) return "–"; val m = (h * 60).roundToInt(); return if (abs(m) < 60) "$m min" else if (m % 60 == 0) "${m / 60} h" else "${m / 60} h ${"%02d".format(abs(m % 60))}" }
    fun date(d: Int) = d.date().let { "%02d/%02d/%d".format(it.dayOfMonth, it.monthValue, it.year) }
    val MON = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val WD = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val WDL = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    fun dm(d: Int) = d.date().let { "${it.dayOfMonth} ${MON[it.monthValue - 1]}" }
    fun wdm(d: Int) = "${WD[wd(d) - 1]} ${dm(d)}"
    fun wd(d: Int) = d.date().dayOfWeek.value
    fun month(d: Int) = d.date().let { "${MON[it.monthValue - 1]} ${it.year}" }
    fun stat(s: S, v: Double, unit: Boolean = true): String {
        if (v.isNaN()) return "–"
        return when (s.f) {
            "h" -> dur(v); "clock" -> clock(v); "yn" -> pct(v); "1" -> trim(v)
            "0", "int" -> n0(v); "km" -> n1(v) + if (unit) " km" else ""; "kg" -> n1(v) + if (unit) " kg" else ""; "pc" -> n0(v) + "%"
            else -> n0(v) + if (unit) " " + s.f else ""
        }
    }
}

/** Colour level 1 (red) to 6 (blue); 0 = no data. */
object Level {
    private fun r(x: Double, t: DoubleArray): Int { var l = 1; for (i in 1 until t.size) if (x >= t[i] - 1e-9) l = i + 1; return l }
    private val T6 = doubleArrayOf(0.0, .5, .7, .85, 1.0, 1.1); private val T5 = doubleArrayOf(0.0, .5, .7, .85, 1.0); private val TK = doubleArrayOf(0.0, .5, .7, .85, .95)
    fun higher(v: Double, goal: Double) = if (v.isNaN() || goal.isNaN() || goal <= 0) 0 else r(v / goal, T6)
    fun lower(v: Double, limit: Double) = if (v.isNaN() || limit.isNaN()) 0 else if (v <= 0) 6 else r(limit / v, T6)
    fun sleep(h: Double, lo: Double, hi: Double) = if (h.isNaN() || lo.isNaN()) 0 else if (h < lo) r(h / lo, T5) else if (hi.ok && h > hi) r(hi / h, T5) else 5
    fun late(hours: Double) = if (hours.isNaN()) 0 else if (hours <= 1e-9) 5 else if (hours <= 1) 4 else if (hours <= 1.5) 3 else if (hours <= 2.5) 2 else 1
    fun target(v: Double, t: Double) = if (v.isNaN() || t.isNaN() || v <= 0 || t <= 0) 0 else r(min(v, t) / max(v, t), TK)
    fun rating(v: Double, goal: Double = 7.0) = higher(v, goal)
    fun score(v: Double, target: Double = 80.0) = higher(v, target)
}

/** Port of the workbook's Engine tab: one column per array, one entry per day from [first] to [last]. NaN = blank. */
class Engine(val data: AppData, val today: Int) {
    val first: Int = if (today >= data.start) data.start else min(today, (data.days.keys + data.txs.map { it.date }).filter { it <= today }.minOrNull() ?: today)
    val n = today - first + 1
    val ti = n - 1
    val warmup = today < data.start
    fun idx(d: Int) = d - first
    fun date(i: Int) = first + i

    val stat = Array(S.entries.size) { DoubleArray(n) { NA } }
    val met = Array(M.entries.size) { DoubleArray(n) { NA } }
    val streak = Array(Streak.entries.size) { IntArray(n) }
    operator fun get(s: S) = stat[s.ordinal]
    operator fun get(m: M) = met[m.ordinal]
    operator fun get(s: Streak) = streak[s.ordinal]

    val logged = BooleanArray(n); val use = BooleanArray(n); val event = BooleanArray(n)
    /** Sick days and holidays: a streak neither grows nor breaks. */ val paused = BooleanArray(n)
    val subDur = DoubleArray(n) { NA }; val subBed = DoubleArray(n) { NA }; val subWake = DoubleArray(n) { NA }; val subCons = DoubleArray(n) { NA }
    val sleepDebt = DoubleArray(n) { NA }; val nospend = DoubleArray(n) { NA }
    val kmMtd = DoubleArray(n); val lastWeight = DoubleArray(n) { NA }; val restCount = IntArray(n); val restOk = BooleanArray(n); val trained = BooleanArray(n)
    val spentMtd = DoubleArray(n); val incMtd = DoubleArray(n); val savMtd = DoubleArray(n); val spent7 = DoubleArray(n); val imp7 = DoubleArray(n)
    val screenLimit = DoubleArray(n) { NA }; val studyGoal = DoubleArray(n) { NA }
    val ls7 = DoubleArray(n) { NA }; val base30 = DoubleArray(n) { NA }; val recDays = IntArray(n); val typo = IntArray(n)
    val moodChg = DoubleArray(n) { NA }; val sinceIncome = DoubleArray(n) { NA }
    val wd = IntArray(n) { Fmt.wd(date(it)) }
    val habitNames = Array(HABIT_SLOTS) { s -> val ch = data.habitNames.filter { it.slot == s }.sortedBy { it.date }; Array(n) { i -> ch.lastOrNull { it.date <= date(i) }?.name ?: "" } }
    val habitDone = Array(HABIT_SLOTS) { BooleanArray(n) }
    val habitStreak = Array(HABIT_SLOTS) { IntArray(n) }
    val habitTotal = IntArray(n)
    val moneyInUse = data.txs.any { it.date in first..today }
    private val goalArr = HashMap<String, DoubleArray>()

    fun goal(k: String): DoubleArray = goalArr.getOrPut(k) {
        val ch = (data.goals[k] ?: emptyList()).sortedBy { it.date }; val p = GOALS.first { it.key == k }.preset
        DoubleArray(n) { i -> val c = ch.lastOrNull { it.date <= date(i) }; (if (c != null) c.value else p).na() }
    }
    /** One amount for everything, when somebody has set one. Otherwise all categories together. */ fun totalBudget(d: Int): Double = data.budget(EVERYTHING, d) ?: data.categories.mapNotNull { data.limit(it, d) }.let { if (it.isEmpty()) 0.0 else it.sum() + data.unplanned(d) }

    val cats = data.cats

    init { compute() }

    private class Part(val out: DoubleArray, /** Its values and what each one weighs. */ val of: List<Pair<DoubleArray, Double>>, val weight: Double)
    private fun win(a: DoubleArray, i: Int, k: Int) = (max(0, i - k + 1)..i).map { a[it] }

    private fun compute() {
        val byDay = data.txs.groupBy { it.date }
        val g = GOALS.associate { it.key to goal(it.key) }
        fun gl(k: String, i: Int) = g.getValue(k)[i]
        val evs = data.events
        val budgetByMonth = HashMap<Int, Double>()
        fun ratio(v: Double, t: Double) = if (v.ok && t.ok && t > 0) min(100.0, 100 * v / t) else NA
        fun macro(v: Double, t: Double) = if (v.ok && t.ok && t > 0) clamp(100 - (abs(v - t) / t - .05) / .45 * 100) else NA
        fun rating(v: Double, t: Double) = if (v.isNaN() || !t.ok) NA else if (v >= t) (if (t >= 10) 100.0 else min(100.0, 85 + 15 * (v - t) / (10 - t))) else max(0.0, 85 * (v - 1) / (t - 1))
        fun late(h: Double) = if (h <= 1e-9) 100.0 else if (h <= 1) 100 - 30 * h else max(0.0, 70 - 35 * (h - 1))

        // what each category is made of, and how much it weighs: the same on every day
        val parts = Cat.entries.map { c -> Part(this[S.of(c)], M.entries.filter { it.cat == c && data.shows(it) }.map { this[it] to data.num(it.weight) }, if (data.on(c)) data.num("l_" + c.name) else 0.0) }; val easy = data.easy; val lowShare = data.lowShare

        for (i in 0 until n) {
            val d = date(i); val l = data.days[d] ?: DayLog(); val tx = byDay[d] ?: emptyList()
            val dt = d.date(); val dom = dt.dayOfMonth; val dim = dt.lengthOfMonth()
            logged[i] = !l.isEmpty || tx.any { !it.silent }
            val ev = evs.filter { it.start <= d && (it.end ?: Int.MAX_VALUE) >= d }
            event[i] = ev.isNotEmpty(); paused[i] = ev.any { it.pauses }
            val excl = when (data.eventMode) { "all" -> false; "none" -> ev.isNotEmpty(); else -> ev.any { !it.include } }
            use[i] = (logged[i] || l.auto.isNotEmpty()) && !excl

            // raw stats
            val sleep = if (l.bed != null && l.wake != null) Night.slept(date(i), l.bed, l.wake) else NA
            val bed = l.bed?.let { it / 60.0 + if (it < 720) 24 else 0 }.na()
            val wake = l.wake?.let { it / 60.0 }.na()
            val km = l.distance
            val runMin = l.runMinutes
            val exer = if (l.workoutMin != null || runMin != null) ((l.workoutMin ?: 0) + (runMin ?: 0.0)) / 60 else NA
            trained[i] = l.workout || l.run || (l.workoutMin ?: 0) > 0 || (km ?: 0.0) > 0 || (runMin ?: 0.0) > 0
            val healthAny = l.bed != null || l.wake != null || l.steps != null || l.weight != null || l.workoutMin != null || l.runMin != null || l.runKm != null || trained[i]
            val prevRest = if (wd[i] == 1 || i == 0) 0 else restCount[i - 1]
            restOk[i] = !trained[i] && l.steps != null && gl(G.STEPS, i).ok && l.steps >= gl(G.STEPS, i) && prevRest < 4
            restCount[i] = prevRest + if (restOk[i]) 1 else 0
            kmMtd[i] = (if (dom == 1 || i == 0) 0.0 else kmMtd[i - 1]) + (km ?: 0.0)
            lastWeight[i] = l.weight ?: if (i > 0) lastWeight[i - 1] else NA
            val study = if (l.school != null || l.outside != null) ((l.school ?: 0) + (l.outside ?: 0)) / 60.0 else NA
            val screen = if (l.pc != null || l.phone != null) ((l.pc ?: 0) + (l.phone ?: 0)) / 60.0 else NA
            val done = (0 until HABIT_SLOTS).count { it in l.habits && habitNames[it][i].isNotBlank() }
            val named = (0 until HABIT_SLOTS).count { habitNames[it][i].isNotBlank() && (it in l.habits || it !in l.off) }
            habitTotal[i] = named
            for (h in 0 until HABIT_SLOTS) { habitDone[h][i] = h in l.habits; val was = if (i > 0) habitStreak[h][i - 1] else 0; habitStreak[h][i] = if (h in l.habits) was + 1 else if (paused[i] || h in l.off) was else 0 }
            this[S.SLEEP][i] = sleep; this[S.BED][i] = bed; this[S.WAKE][i] = wake
            this[S.WORKOUT][i] = if (healthAny) (if (trained[i] || restOk[i]) 1.0 else 0.0) else NA
            this[S.STEPS][i] = l.steps.na(); this[S.EXER][i] = exer; this[S.RUN][i] = if ((km ?: 0.0) > 0) km!! else NA; this[S.WEIGHT][i] = l.weight.na()
            this[S.KCAL][i] = l.kcal.na(); this[S.CARBS][i] = l.carbs.na(); this[S.FATS][i] = l.fats.na(); this[S.PROTEIN][i] = l.protein.na(); this[S.WATER][i] = l.water.na()
            this[S.STUDY][i] = study; this[S.SCHOOL][i] = l.school?.div(60.0).na(); this[S.OUTSIDE][i] = l.outside?.div(60.0).na(); this[S.FOCUS][i] = l.focus.na(); this[S.PROD][i] = l.prod.na()
            this[S.MOOD][i] = l.mood.na(); this[S.SOCIAL][i] = l.social.na(); this[S.PARTNER][i] = when (if (data.partnerOn) l.partner else null) { true -> 1.0; false -> 0.0; null -> NA }
            this[S.PC][i] = l.pc?.div(60.0).na(); this[S.PHONE][i] = l.phone?.div(60.0).na(); this[S.SCREEN][i] = screen; this[S.COUNTER][i] = (if (data.counterOn) l.counter else null)?.toDouble().na()
            this[S.HABITN][i] = if (named == 0 || !logged[i]) NA else done.toDouble() / named
            val money = logged[i] && moneyInUse
            fun sum(t: String, f: (Tx) -> Boolean = { true }) = tx.filter { it.type == t && f(it) }.sumOf { it.amount }
            if (money) {
                this[S.SPENT][i] = sum("Expense"); this[S.IMPULSE][i] = sum("Expense") { it.kind == "Impulse" }; this[S.INCOME][i] = sum("Income"); this[S.SAVED][i] = sum("Saving")
                nospend[i] = if (sum("Expense") { !it.auto } == 0.0) 1.0 else 0.0 // a subscription renewing by itself doesn't spoil the day
            }
            val quiet = if (!money && moneyInUse && tx.isNotEmpty()) 1.0 else 0.0 // paid by itself on a day nobody logged: it counts for the month, not as a day
            fun z(s: S) = this[s][i].orNull() ?: 0.0
            val new = dom == 1 || i == 0
            spentMtd[i] = (if (new) 0.0 else spentMtd[i - 1]) + z(S.SPENT) + (if (quiet > 0) sum("Expense") else 0.0); incMtd[i] = (if (new) 0.0 else incMtd[i - 1]) + z(S.INCOME) + (if (quiet > 0) sum("Income") else 0.0); savMtd[i] = (if (new) 0.0 else savMtd[i - 1]) + z(S.SAVED)
            spent7[i] = win(this[S.SPENT], i, 7).valid().sum(); imp7[i] = win(this[S.IMPULSE], i, 7).valid().sum()
            sinceIncome[i] = if (z(S.INCOME) > 0 || quiet > 0 && sum("Income") > 0) 0.0 else if (i > 0) sinceIncome[i - 1] + 1 else NA

            // sleep
            val lo = gl(G.SLEEP_MIN, i); val hi = gl(G.SLEEP_MAX, i)
            if (sleep.ok && lo.ok) {
                val short = lo - sleep; sleepDebt[i] = max(0.0, short)
                subDur[i] = if (short > 1e-9) (if (short <= 1.5 + 1e-9) 100 - 20 * short else max(0.0, 70 - 28 * (short - 1.5))) else if (hi.ok && sleep > hi) max(0.0, 100 - 15 * (sleep - hi)) else 100.0
            }
            val gb = gl(G.BED, i).let { if (it < 720) it / 60 + 24 else it / 60 }
            if (bed.ok && gb.ok) subBed[i] = late(bed - gb)
            if (wake.ok && gl(G.WAKE, i).ok) subWake[i] = if (wake < 4) 70.0 else late(wake - gl(G.WAKE, i) / 60)
            val beds = win(this[S.BED], i, 7)
            if (bed.ok && beds.valid().size >= 3) subCons[i] = clamp(100 - 50 * (sd(beds) - .5))
            if (subDur[i].ok) this[M.SLEEP][i] = .6 * subDur[i] + .25 * (avg(subBed[i], subWake[i]).orNull() ?: subDur[i]) + .15 * (subCons[i].orNull() ?: subDur[i])

            // metric scores
            this[M.WORKOUT][i] = if (!healthAny) NA else if (trained[i] || restOk[i]) 100.0 else 0.0
            this[M.STEPS][i] = ratio(this[S.STEPS][i], gl(G.STEPS, i)); this[M.EXER][i] = ratio(exer, gl(G.EXER, i))
            if (l.hasDaily && gl(G.RUN, i).let { it.ok && it > 0 }) this[M.RUN][i] = min(100.0, 100 * kmMtd[i] / (gl(G.RUN, i) * dom / dim))
            if (l.weight != null && gl(G.WEIGHT, i).ok) this[M.WEIGHT][i] = clamp(100 - 10 * (abs(l.weight - gl(G.WEIGHT, i)) - .5))
            this[M.KCAL][i] = macro(l.kcal.na(), gl(G.KCAL, i)); this[M.PROTEIN][i] = macro(l.protein.na(), gl(G.PROTEIN, i))
            this[M.CARBS][i] = macro(l.carbs.na(), gl(G.CARBS, i)); this[M.FATS][i] = macro(l.fats.na(), gl(G.FATS, i)); this[M.WATER][i] = ratio(l.water.na(), gl(G.WATER, i))
            studyGoal[i] = listOf(gl(G.SCHOOL, i), gl(G.OUTSIDE, i)).valid().let { if (it.isEmpty()) NA else it.sum() }
            screenLimit[i] = listOf(gl(G.PC, i), gl(G.PHONE, i)).valid().let { if (it.isEmpty()) NA else it.sum() }
            this[M.STUDY][i] = ratio(study, studyGoal[i]); this[M.FOCUS][i] = ratio(l.focus.na(), gl(G.FOCUS, i)); this[M.PROD][i] = rating(l.prod.na(), gl(G.PROD, i))
            this[M.MOOD][i] = rating(l.mood.na(), gl(G.MOOD, i)); this[M.SOCIAL][i] = rating(l.social.na(), gl(G.SOCIAL, i)); this[M.PARTNER][i] = this[S.PARTNER][i] * 100
            if (l.counter != null && data.counterOn) this[M.COUNTER][i] = max(0.0, round(100 - 100.0 / 3 * l.counter))
            if (screen.ok && screenLimit[i].ok && screenLimit[i] > 0) this[M.SCREEN][i] = clamp(100 - 100 * (screen - screenLimit[i]) / screenLimit[i])
            this[M.HABITS][i] = this[S.HABITN][i] * 100
            if (money) {
                val b = budgetByMonth.getOrPut(dt.withDayOfMonth(1).ep()) { totalBudget(d) }
                if (b > 0) this[M.PACE][i] = clamp(100 - 100 * ((spentMtd[i] / b) / (dom.toDouble() / dim) - 1) / .5)
                if (incMtd[i] > 0 && gl(G.SAVINGS, i).let { it.ok && it > 0 }) this[M.SAVINGS][i] = clamp(100 * (savMtd[i] / incMtd[i]) / gl(G.SAVINGS, i))
                val ig = gl(G.IMPULSE, i)
                if (ig.ok) this[M.IMPULSE][i] = if (spent7[i] <= 0) 100.0 else if (ig > 0) clamp(100 - 100 * (imp7[i] / spent7[i] - ig) / ig) else NA
                val ng = gl(G.NOSPEND, i)
                if (ng.ok) this[M.NOSPEND][i] = if (ng > 0) min(100.0, 100 * win(nospend, i, 7).count { it == 1.0 } / ng) else 100.0
            }

            // category scores and Life Score
            var tw = 0.0; var lw = 0.0; var sum = 0.0; var low = Double.MAX_VALUE
            for (p in parts) {
                var all = 0.0; var w = 0.0; var top = 0.0; for ((a, k) in p.of) { all += k; val x = a[i]; if (x.ok) { w += k; top += k * x } }
                val v = if (w > 0 && (easy || w >= all / 2 - 1e-9)) top / w else NA
                p.out[i] = v; val cw = p.weight; tw += cw
                if (v.ok) { lw += cw; sum += cw * v; if (cw > 0) low = min(low, v) }
            }
            if (lw > 0 && (easy || lw >= tw / 2 - 1e-9)) this[S.LIFE][i] = (1 - lowShare) * sum / lw + lowShare * low

            // streaks
            fun st(s: Streak, on: Boolean) { val was = if (i > 0) this[s][i - 1] else 0; this[s][i] = if (on) was + 1 else if (paused[i]) was else 0 }
            fun ge(v: Double, t: Double) = v.ok && v >= t - 1e-9
            st(Streak.LOG, logged[i]); st(Streak.SLEEP, ge(subDur[i], 100.0)); st(Streak.BED, ge(subBed[i], 100.0)); st(Streak.WORKOUT, ge(this[M.WORKOUT][i], 100.0))
            st(Streak.STEPS, ge(this[M.STEPS][i], 100.0)); st(Streak.EXER, ge(this[M.EXER][i], 100.0)); st(Streak.KCAL, ge(this[M.KCAL][i], 100.0)); st(Streak.PROTEIN, ge(this[M.PROTEIN][i], 100.0))
            st(Streak.WATER, ge(this[M.WATER][i], 100.0)); st(Streak.STUDY, ge(this[M.STUDY][i], 100.0)); st(Streak.FOCUS, ge(this[M.FOCUS][i], 100.0)); st(Streak.PROD, ge(this[M.PROD][i], 85.0))
            st(Streak.MOOD, ge(this[M.MOOD][i], 85.0)); st(Streak.SOCIAL, ge(this[M.SOCIAL][i], 85.0)); st(Streak.SCREEN, ge(this[M.SCREEN][i], 100.0)); st(Streak.COUNTER, ge(this[M.COUNTER][i], 100.0)); st(Streak.NOSPEND, nospend[i] == 1.0)

            val ls = this[S.LIFE]
            ls7[i] = avg(win(ls, i, 7))
            if (i >= 7) win(ls, i - 7, 30).valid().let { if (it.size >= 10) base30[i] = avg(it) }
            recDays[i] = if (ls[i].ok && base30[i].ok && ls[i] < base30[i] - 10) (if (i > 0) recDays[i - 1] else 0) + 1 else 0
            if (i > 0 && this[S.MOOD][i].ok && this[S.MOOD][i - 1].ok) moodChg[i] = abs(this[S.MOOD][i] - this[S.MOOD][i - 1])
            typo[i] = checks(l, if (i > 0) lastWeight[i - 1] else NA, gl(G.KCAL, i)).size
        }
    }

    // ---------- helpers shared by every screen ----------
    /** Average over the last k days ending [ago] days before today; event days left out. */
    fun mean(a: DoubleArray, k: Int, ago: Int = 0): Double { var s = 0.0; var c = 0
        for (i in max(0, ti - ago - k + 1)..(ti - ago)) if (i >= 0 && use[i] && a[i].ok) { s += a[i]; c++ }; return if (c == 0) NA else s / c }
    fun mean(s: S, k: Int, ago: Int = 0) = mean(this[s], k, ago)
    fun used(a: DoubleArray) = (0 until n).filter { use[it] && a[it].ok }
    fun last(a: DoubleArray, k: Int) = (max(0, ti - k + 1)..ti).map { a[it] }
    val weekdayMeans: Array<DoubleArray> by lazy { Array(S.entries.size) { s -> DoubleArray(7) { w -> avg((0 until n).filter { use[it] && wd[it] == w + 1 }.map { stat[s][it] }) } } }
    /** Weekday pattern removed, event days left out. */
    /** The weekday with the lowest [s], 1 for Monday. Only after three of each, and only when it is further below the others than luck usually manages: some weekday is always the lowest. */
    fun lowWeekday(s: S): Int? { val v = this[s]; val by = (1..7).map { w -> (0 until n).filter { use[it] && wd[it] == w && v[it].ok }.map { v[it] } }; if (by.any { it.size < 3 }) return null; val w = by.indices.minByOrNull { avg(by[it]) }!!; val rest = by.indices.filter { it != w }.flatMap { by[it] }; val se = sqrt(sd(by[w]).pow(2) / by[w].size + sd(rest).pow(2) / rest.size); return if (avg(rest) - avg(by[w]) >= max(if (s.f == "0") 2.0 else 0.0, 2.6 * se)) w + 1 else null }
    fun adj(s: S): DoubleArray = adjCache.getOrPut(s) { val m = weekdayMeans[s.ordinal]; DoubleArray(n) { if (use[it] && this[s][it].ok) this[s][it] - (m[wd[it] - 1].orNull() ?: 0.0) else NA } }
    private val adjCache = java.util.concurrent.ConcurrentHashMap<S, DoubleArray>(); internal val nearCache = java.util.concurrent.ConcurrentHashMap<S, DoubleArray>()
    fun streakNow(s: Streak) = if (logged[ti]) this[s][ti] else this[s][max(0, ti - 1)]
    fun streakBest(s: Streak) = this[s].max()
    fun habitNow(h: Int) = if (habitDone[h][ti]) habitStreak[h][ti] else if (ti > 0) habitStreak[h][ti - 1] else 0
    fun habitBest(h: Int) = habitStreak[h].max()
    /** Last day checked: today if logged, else yesterday. */
    val li = if (logged[ti]) ti else max(0, ti - 1)
    val daysLogged = logged.count { it }
    fun target(c: Cat?) = data.num(if (c == null) "t_LIFE" else "t_" + c.name)

    companion object {
        fun macroOff(l: DayLog): Double { // share off, or NaN
            val k = l.kcal ?: return NA; if (l.carbs == null || l.fats == null || l.protein == null || k <= 0) return NA
            return abs(4 * (l.carbs + l.protein) + 9 * l.fats - k) / k
        }
        /** The data checker: likely typing mistakes in one day. */
        fun checks(l: DayLog, prevWeight: Double, kcalTarget: Double = NA): List<String> = buildList {
            if (l.bed != null && l.wake != null) { val s = Math.floorMod(l.wake - l.bed, 1440) / 60.0; if (s < 3 || s > 14) add("Sleep of ${Fmt.dur(s)} looks unusual") }
            if ((l.steps ?: 0.0) > 60000) add("More than 60,000 steps")
            if (l.kcal != null && (l.kcal < 500 || l.kcal > 7000)) add("Calories outside 500 to 7,000")
            if ((l.water ?: 0.0) > 8000) add("More than 8 litres of water")
            if ((l.focus ?: 0.0) > 100) add("Focus above 100%")
            if ((l.school ?: 0) + (l.outside ?: 0) > 16 * 60) add("More than 16 h of study")
            if ((l.pc ?: 0) + (l.phone ?: 0) > 20 * 60) add("More than 20 h of screen time")
            if ((l.distance ?: 0.0) > 60) add("More than 60 km run")
            if (l.weight != null && prevWeight.ok && abs(l.weight - prevWeight) > 3) add("Weight moved more than 3 kg since the last weigh-in")
            macroOff(l).let { if (it.ok && it > .1) add("Macros and calories differ by ${Fmt.pct(it)}") }
        }
    }
}

/** Progress colour of any stat against the goal in force on day [i]. 0 when it has no goal. */
fun Engine.level(s: S, v: Double, i: Int = ti): Int {
    if (!v.ok) return 0
    fun g(k: String) = goal(k)[i.coerceIn(0, n - 1)]
    return when (s) {
        S.LIFE, S.HEALTH, S.NUTR, S.PRODC, S.MOODC, S.SCREENC, S.HABITC, S.FIN -> Level.score(v, target(s.cat))
        S.SLEEP -> Level.sleep(v, g(G.SLEEP_MIN), g(G.SLEEP_MAX)); S.BED -> Level.late(v - g(G.BED).let { if (it < 720) it / 60 + 24 else it / 60 }); S.WAKE -> if (v < 4) 3 else Level.late(v - g(G.WAKE) / 60)
        S.WORKOUT, S.PARTNER, S.HABITN -> Level.higher(v, 1.0); S.STEPS -> Level.higher(v, g(G.STEPS)); S.EXER -> Level.higher(v, g(G.EXER)); S.WATER -> Level.higher(v, g(G.WATER)); S.FOCUS -> Level.higher(v, g(G.FOCUS))
        S.WEIGHT -> g(G.WEIGHT).let { if (!it.ok) 0 else abs(v - it).let { d -> if (d <= .5) 5 else if (d <= 2) 4 else if (d <= 4) 3 else if (d <= 7) 2 else 1 } }
        S.KCAL -> Level.target(v, g(G.KCAL)); S.CARBS -> Level.target(v, g(G.CARBS)); S.FATS -> Level.target(v, g(G.FATS)); S.PROTEIN -> Level.target(v, g(G.PROTEIN))
        S.STUDY -> Level.higher(v, studyGoal[i.coerceIn(0, n - 1)]); S.SCHOOL -> Level.higher(v, g(G.SCHOOL)); S.OUTSIDE -> Level.higher(v, g(G.OUTSIDE))
        S.PROD -> Level.rating(v, g(G.PROD)); S.MOOD -> Level.rating(v, g(G.MOOD)); S.SOCIAL -> Level.rating(v, g(G.SOCIAL)); S.PC -> Level.lower(v, g(G.PC)); S.PHONE -> Level.lower(v, g(G.PHONE)); S.SCREEN -> Level.lower(v, screenLimit[i.coerceIn(0, n - 1)])
        S.COUNTER -> if (v <= .05) 5 else if (v < 1) 4 else if (v < 2) 3 else if (v < 3) 2 else 1
        S.SPENT -> date(i.coerceIn(0, n - 1)).let { d -> totalBudget(d).let { b -> if (b <= 0) 0 else Level.lower(v, b / d.date().lengthOfMonth()) } }
        S.IMPULSE -> if (v <= 0) 5 else 0; S.INCOME, S.SAVED -> if (v > 0) 5 else 0; S.RUN -> 0
    }
}
/** Green for a change in the good direction, red for a bad one, yellow within 5%. */
fun S.change(p: Double): Int = if (!p.ok) 0 else if (abs(p) <= .05) 3 else if (dir == 0) 0 else if ((p > 0) == (dir > 0)) 5 else 1

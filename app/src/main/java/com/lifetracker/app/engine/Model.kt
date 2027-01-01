package com.lifetracker.app.engine

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID
import kotlin.math.max

fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay().toInt()
fun Int.date(): LocalDate = LocalDate.ofEpochDay(toLong())
fun LocalDate.ep() = toEpochDay().toInt()
fun newId(): String = UUID.randomUUID().toString().take(12)

private fun JSONObject.num(k: String): Double? = if (has(k) && !isNull(k)) getDouble(k) else null
private fun JSONObject.int(k: String): Int? = if (has(k) && !isNull(k)) getInt(k) else null
private fun JSONObject.str(k: String): String = if (has(k) && !isNull(k)) getString(k) else ""
private fun JSONObject.bool(k: String): Boolean? = if (has(k) && !isNull(k)) getBoolean(k) else null
private fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }
private fun JSONArray.strs() = (0 until length()).map { getString(it) }

/** One row of the Daily Log. Null means "not logged"; zero means zero. Times and durations are minutes. */
data class DayLog(
    val bed: Int? = null, val wake: Int? = null, val steps: Double? = null, val weight: Double? = null,
    val workout: Boolean = false, val workoutType: String = "", val workoutMin: Int? = null,
    val run: Boolean = false, /** Minutes, with seconds as the fraction. */ val runMin: Double? = null, val runKm: Double? = null, val runSpeed: Double? = null,
    val kcal: Double? = null, val carbs: Double? = null, val fats: Double? = null, val protein: Double? = null, val water: Double? = null,
    val school: Int? = null, val outside: Int? = null, val focus: Double? = null, val prod: Double? = null,
    val mood: Double? = null, val social: Double? = null, val partner: Boolean? = null,
    val pc: Int? = null, val phone: Int? = null, val counter: Int? = null, val note: String = "",
    val habits: Set<Int> = emptySet(),
    /** What the phone filled in by itself: "steps", "sleep", "food", "water", "phone", "sport", "weight", "heart". It counts in the numbers but not as a day you logged. */ val auto: Set<String> = emptySet(),
    /** Your own trackers: id to value. */ val own: Map<String, Double> = emptyMap(),
    /** The one thing for this day, and whether it got done. Neither makes it a logged day. */ val plan: String = "", val planDone: Boolean? = null,
    /** Habits that have the day off, on purpose: they don't count and their row doesn't break. A tick wins over it. */ val off: Set<Int> = emptySet(),
) {
    /** Ticks only count when on, matching the workbook. */
    /** Every workout of the day; more than one is joined with " + ". */ val workouts: List<String> get() = workoutType.split(" + ").filter { it.isNotBlank() }
    /** Adds a workout to the day, or takes it off. */ fun flip(t: String): DayLog { val l = if (t in workouts) workouts - t else workouts + t; return copy(workoutType = l.joinToString(" + "), workout = workout || l.isNotEmpty()) }
    val hasDaily: Boolean get() = "sleep" !in auto && (bed != null || wake != null) || "steps" !in auto && steps != null || "food" !in auto && (kcal != null || carbs != null || fats != null || protein != null) || "water" !in auto && water != null || "phone" !in auto && phone != null || "weight" !in auto && weight != null || "sport" !in auto && (workout || workoutType.isNotBlank() ||
        workoutMin != null) || run || runMin != null || runKm != null || runSpeed != null || school != null || outside != null || focus != null || prod != null || mood != null ||
        social != null || partner != null || pc != null || counter != null || note.isNotBlank() || own.keys.any { it != HEART || "heart" !in auto }
    /** Nothing logged by hand. */
    val isEmpty get() = !hasDaily && habits.all { "h$it" in auto }
    /** Nothing at all, not even from the phone. */
    val blank get() = isEmpty && auto.isEmpty() && plan.isEmpty() && off.isEmpty()
    /** After an edit: a value you changed yourself is yours, and the phone no longer overwrites it. */
    fun owned(old: DayLog): DayLog { var a = auto; if (steps != old.steps) a = a - "steps"; if (bed != old.bed || wake != old.wake) a = a - "sleep"
        if (kcal != old.kcal || carbs != old.carbs || fats != old.fats || protein != old.protein) a = a - "food"; if (water != old.water) a = a - "water"; if (phone != old.phone) a = a - "phone"; if (weight != old.weight) a = a - "weight"; if (workout != old.workout || workoutType != old.workoutType || workoutMin != old.workoutMin) a = a - "sport"; if (own[HEART] != old.own[HEART]) a = a - "heart"; return if (a == auto) this else copy(auto = a) }

    /** Any two of time, distance and speed give the third. */
    val runMinutes: Double? get() = runMin ?: if (runKm != null && (runSpeed ?: 0.0) > 0) runKm / runSpeed!! * 60 else null
    val distance: Double? get() = runKm ?: if (runMin != null && runSpeed != null) runMin / 60.0 * runSpeed else null
    val speed: Double? get() = runSpeed ?: if (runKm != null && (runMin ?: 0.0) > 0) runKm / (runMin!! / 60.0) else null

    fun json() = JSONObject().apply {
        fun p(k: String, v: Any?) { if (v != null && v != "" && v != false) put(k, v) }
        p("bed", bed); p("wake", wake); p("steps", steps); p("weight", weight); p("wo", workout); p("wt", workoutType); p("wm", workoutMin)
        p("run", run); p("rm", runMin); p("rk", runKm); p("rs", runSpeed); p("kcal", kcal); p("carb", carbs); p("fat", fats); p("prot", protein)
        p("water", water); p("ss", school); p("os", outside); p("focus", focus); p("prod", prod); p("mood", mood); p("soc", social)
        if (partner != null) put("partner", partner)
        p("pc", pc); p("phone", phone); p("cnt", counter); p("note", note)
        if (habits.isNotEmpty()) put("hab", JSONArray(habits.sorted())); if (auto.isNotEmpty()) put("auto", JSONArray(auto.sorted()))
        if (own.isNotEmpty()) put("own", JSONObject().apply { own.forEach { (k, v) -> put(k, v) } }); p("plan", plan); if (planDone != null) put("pd", planDone); if (off.isNotEmpty()) put("off", JSONArray(off.sorted()))
    }
    companion object {
        fun of(o: JSONObject) = DayLog(o.int("bed"), o.int("wake"), o.num("steps"), o.num("weight"), o.bool("wo") == true, o.str("wt"), o.int("wm"),
            o.bool("run") == true, o.num("rm"), o.num("rk"), o.num("rs"), o.num("kcal"), o.num("carb"), o.num("fat"), o.num("prot"), o.num("water"),
            o.int("ss"), o.int("os"), o.num("focus"), o.num("prod"), o.num("mood"), o.num("soc"), o.bool("partner"),
            o.int("pc"), o.int("phone"), o.int("cnt"), o.str("note"),
            o.optJSONArray("hab")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet(), o.optJSONArray("auto")?.strs()?.toSet() ?: emptySet(),
            o.optJSONObject("own")?.let { x -> x.keys().asSequence().associateWith { x.getDouble(it) } } ?: emptyMap(), o.str("plan"), o.bool("pd"), o.optJSONArray("off")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet())
    }
}

/** One row of the Money Log. type: Expense, Income or Saving; Withdraw takes money back out of a pot, Transfer moves it between card and cash ([pay] is where it left), Adjust sets a balance right after a check-in and can be negative. */
data class Tx(
    val id: String = newId(), val date: Int, val type: String = "Expense", val amount: Double = 0.0, val pay: String = "Card",
    val category: String = "", val source: String = "", val pot: String = "", val kind: String = "", val joy: Int? = null,
    val worth: Boolean? = null, val note: String = "",
) {
    /** Logged by a subscription, not by a person. */ val auto get() = id.startsWith("sub-")
    /** Says nothing about whether somebody opened the app that day. */ val silent get() = auto || type == "Adjust" || id.startsWith("bnk-")
    fun json() = JSONObject().put("id", id).put("d", date).put("t", type).put("a", amount).put("p", pay).put("c", category).put("s", source)
        .put("pot", pot).put("k", kind).put("j", joy ?: JSONObject.NULL).put("w", worth ?: JSONObject.NULL).put("n", note)
    companion object {
        fun of(o: JSONObject) = Tx(o.str("id"), o.getInt("d"), o.str("t"), o.getDouble("a"), o.str("p"), o.str("c"), o.str("s"), o.str("pot"), o.str("k"), o.int("j"), o.bool("w"), o.str("n"))
    }
}

data class Event(val id: String = newId(), val type: String = "Vacation", val name: String = "", val experiment: Boolean = false,
                 val start: Int, val end: Int? = null, val include: Boolean = false, val metric: String = "",
                 /** Whether it pauses streaks. Null: as usual for its type. */ val pause: Boolean? = null) {
    fun json() = JSONObject().put("id", id).put("t", type).put("n", name).put("x", experiment).put("s", start).put("e", end ?: JSONObject.NULL).put("i", include).put("m", metric).apply { pause?.let { put("z", it) } }
    companion object { fun of(o: JSONObject) = Event(o.str("id"), o.str("t"), o.str("n"), o.bool("x") == true, o.getInt("s"), o.int("e"), o.bool("i") == true, o.str("m"), o.bool("z")) }
}

data class Pot(val id: String = newId(), val name: String, val target: Double? = null, val by: Int? = null) {
    fun json() = JSONObject().put("id", id).put("n", name).put("t", target ?: JSONObject.NULL).put("b", by ?: JSONObject.NULL)
    companion object { fun of(o: JSONObject) = Pot(o.str("id"), o.str("n"), o.num("t"), o.int("b")) }
}

/** Money that moves by itself. type: "" for a subscription, "Bill" for rent or a phone plan, "Income" for an allowance or a salary. */
data class Sub(val id: String = newId(), val name: String, val amount: Double, val every: String = "Monthly", val first: Int? = null, val pay: String = "Card", val active: Boolean = true,
               val type: String = "", /** Spending category, or the source of an income. */ val cat: String = "", /** Writes each payment into the Money Log by itself. */ val auto: Boolean = false, /** Last payment day already taken care of. */ val paid: Int? = null,
               /** The day a free trial ends. */ val trial: Int? = null, /** Earlier prices, with the day each one began. */ val prices: List<Change> = emptyList(), /** Days it was used, newest last. */ val used: List<Int> = emptyList(), /** The day it was cancelled. */ val ended: Int? = null) {
    val income get() = type == "Income"
    val perMonth get() = when (every) { "Yearly" -> amount / 12; "Every 3 months" -> amount / 3; "Weekly" -> amount * 52 / 12; else -> amount }
    /** Payment days from [a] to [b], both included. The 31st becomes the last day of a shorter month. */
    fun dates(a: Int, b: Int): List<Int> { val f0 = first ?: return emptyList(); if (b < a || b < f0) return emptyList(); val out = ArrayList<Int>()
        if (every == "Weekly") { var d = f0 + maxOf(0, (a - f0 + 6).floorDiv(7)) * 7; while (d <= b) { out += d; d += 7 }; return out }
        val step = when (every) { "Yearly" -> 12L; "Every 3 months" -> 3L; else -> 1L }; val f = f0.date(); var k = maxOf(0L, java.time.temporal.ChronoUnit.MONTHS.between(f, a.date()) / step - 1)
        while (true) { val d = f.plusMonths(k * step).ep(); if (d > b) return out; if (d >= a) out += d; k++ } }
    /** The payment as it goes into the Money Log. The same day always gives the same row, so nothing is ever logged twice. */
    fun pay(d: Int, category: String) = if (income) Tx("sub-$id-$d", d, "Income", amount, pay, source = category, note = name) else Tx("sub-$id-$d", d, "Expense", amount, pay, category, kind = if (type == "Bill") "Need" else "Planned want", note = name)
    fun json() = JSONObject().put("id", id).put("n", name).put("a", amount).put("e", every).put("f", first ?: JSONObject.NULL).put("p", pay).put("on", active).apply { if (type.isNotEmpty()) put("t", type); if (cat.isNotEmpty()) put("c", cat); if (auto) put("au", true); paid?.let { put("pd", it) }; trial?.let { put("tr", it) }; ended?.let { put("en", it) }
        if (prices.isNotEmpty()) put("pr", JSONArray(prices.map { JSONObject().put("d", it.date).put("v", it.value ?: 0.0) })); if (used.isNotEmpty()) put("us", JSONArray(used)) }
    companion object { fun of(o: JSONObject) = Sub(o.str("id"), o.str("n"), o.getDouble("a"), o.str("e"), o.int("f"), o.str("p"), o.bool("on") != false, o.str("t"), o.str("c"), o.bool("au") == true, o.int("pd"), o.int("tr"), o.optJSONArray("pr")?.objs()?.map { Change(it.getInt("d"), it.num("v")) } ?: emptyList(), o.optJSONArray("us")?.let { a -> (0 until a.length()).map { a.getInt(it) } } ?: emptyList(), o.int("en")) }
}

/** Something you'd like to buy, but not today. state: "" waiting, "bought" or "dropped". */
data class Wish(val id: String = newId(), val name: String, val price: Double, val added: Int, val wait: Int = 7, val state: String = "", val done: Int? = null) {
    val ready get() = added + wait
    fun json() = JSONObject().put("id", id).put("n", name).put("a", price).put("d", added).put("w", wait).put("s", state).put("x", done ?: JSONObject.NULL)
    companion object { fun of(o: JSONObject) = Wish(o.str("id"), o.str("n"), o.getDouble("a"), o.getInt("d"), o.int("w") ?: 7, o.str("s"), o.int("x")) }
}
/** Money between you and somebody else. [mine]: you are the one who owes. */
data class Owe(val id: String = newId(), val who: String, val amount: Double, val mine: Boolean = false, val date: Int, val pay: String = "Card", val note: String = "", /** The day it was paid back. */ val settled: Int? = null) {
    fun json() = JSONObject().put("id", id).put("w", who).put("a", amount).put("m", mine).put("d", date).put("p", pay).put("n", note).put("x", settled ?: JSONObject.NULL)
    companion object { fun of(o: JSONObject) = Owe(o.str("id"), o.str("w"), o.getDouble("a"), o.bool("m") == true, o.getInt("d"), o.str("p"), o.str("n"), o.int("x")) }
}

/** Real balances typed on the 1st of a month. */
data class Snapshot(val month: Int, val cash: Double? = null, val card: Double? = null, val savings: Double? = null, val other: Double? = null, /** Cash and card against what the app expected when they were typed. */ val gap: Double? = null) {
    val total: Double? get() = listOfNotNull(cash, card, savings, other).let { if (it.isEmpty()) null else it.sum() }
    fun json() = JSONObject().put("m", month).put("c", cash ?: JSONObject.NULL).put("k", card ?: JSONObject.NULL).put("s", savings ?: JSONObject.NULL).put("o", other ?: JSONObject.NULL).apply { gap?.let { put("g", it) } }
    companion object { fun of(o: JSONObject) = Snapshot(o.getInt("m"), o.num("c"), o.num("k"), o.num("s"), o.num("o"), o.num("g")) }
}

/** A value that applies from [date] until the next change. */
data class Change(val date: Int, val value: Double?, val note: String = "")
data class NameChange(val date: Int, val slot: Int, val name: String)

const val BASE = -100000 // date of preset values

object G {
    const val SLEEP_MIN = "sleepMin"; const val SLEEP_MAX = "sleepMax"; const val BED = "bed"; const val WAKE = "wake"
    const val STEPS = "steps"; const val EXER = "exer"; const val RUN = "run"; const val WEIGHT = "weight"; const val WATER = "water"
    const val KCAL = "kcal"; const val CARBS = "carbs"; const val FATS = "fats"; const val PROTEIN = "protein"
    const val SCHOOL = "school"; const val OUTSIDE = "outside"; const val FOCUS = "focus"; const val PC = "pc"; const val PHONE = "phone"
    const val SAVINGS = "savings"; const val IMPULSE = "impulse"; const val NOSPEND = "nospend"
    const val MOOD = "mood"; const val SOCIAL = "social"; const val PROD = "prod"
}

/** kind: h = hours, clock = minutes of day, n = number, pct = fraction */
/** The budget that counts for all categories together. */ const val EVERYTHING = "*"
data class GoalDef(val key: String, val label: String, val cat: Cat, val kind: String, val unit: String, val preset: Double?, val how: String)

val GOALS = listOf(
    GoalDef(G.SLEEP_MIN, "Sleep at least", Cat.HEALTH, "h", "h", 8.0, "100 inside the range; falls slowly to 70 at 1.5 h short, then to 0 at 4 h short."),
    GoalDef(G.SLEEP_MAX, "Sleep at most", Cat.HEALTH, "h", "h", 10.0, "Loses 15 points for each hour over."),
    GoalDef(G.BED, "In bed by", Cat.HEALTH, "clock", "", 23 * 60.0, "On time is 100. An hour late is 70, three hours late is 0."),
    GoalDef(G.WAKE, "Up by", Cat.HEALTH, "clock", "", 7 * 60.0, "Scored like bedtime. Getting up before 04:00 gives 70."),
    GoalDef(G.STEPS, "Steps per day", Cat.HEALTH, "n", "steps", 10000.0, "Halfway there is half the points. More than the goal adds nothing."),
    GoalDef(G.EXER, "Exercise per day", Cat.HEALTH, "h", "h", 1.0, "Workouts and runs together. Halfway there is half the points."),
    GoalDef(G.RUN, "Run distance per month", Cat.HEALTH, "n", "km", null, "Are you on pace for this month? Leave it empty to not score it."),
    GoalDef(G.WEIGHT, "Goal weight", Cat.HEALTH, "n", "kg", null, "Full points within half a kilo, then 10 less for each kilo. Leave it empty to not score it."),
    GoalDef(G.KCAL, "Calories", Cat.NUTR, "n", "kcal", null, "Full points within 5% of the target. Being half off gives none."),
    GoalDef(G.CARBS, "Carbs", Cat.NUTR, "n", "g", null, "Full points within 5% of the target. Being half off gives none."),
    GoalDef(G.FATS, "Fats", Cat.NUTR, "n", "g", null, "Full points within 5% of the target. Being half off gives none."),
    GoalDef(G.PROTEIN, "Protein", Cat.NUTR, "n", "g", null, "Full points within 5% of the target. Being half off gives none."),
    GoalDef(G.WATER, "Water", Cat.NUTR, "n", "ml", 2500.0, "Halfway there is half the points. More than the goal adds nothing."),
    GoalDef(G.SCHOOL, "School study per day", Cat.PROD, "h", "h", null, "Both study goals count together. Leave it empty to not score it."),
    GoalDef(G.OUTSIDE, "Study at home per day", Cat.PROD, "h", "h", null, "Both study goals count together. Leave it empty to not score it."),
    GoalDef(G.FOCUS, "Focus", Cat.PROD, "n", "%", 80.0, "Halfway there is half the points. More than the goal adds nothing."),
    GoalDef(G.PROD, "Productivity at least", Cat.PROD, "n", "of 10", 7.0, "Reaching it gives 85 points, a 10 gives all 100."),
    GoalDef(G.MOOD, "Mood at least", Cat.MOOD, "n", "of 10", 7.0, "Reaching it gives 85 points, a 10 gives all 100."),
    GoalDef(G.SOCIAL, "Sociability at least", Cat.MOOD, "n", "of 10", 7.0, "Reaching it gives 85 points, a 10 gives all 100."),
    GoalDef(G.PC, "PC time at most", Cat.SCREEN, "h", "h", 4.0, "Added to the phone limit. Only the total counts."),
    GoalDef(G.PHONE, "Phone time at most", Cat.SCREEN, "h", "h", 3.0, "Added to the PC limit. Under the total is 100, twice as much is 0."),
    GoalDef(G.SAVINGS, "Savings rate", Cat.FIN, "pct", "%", 0.2, "How much of this month's income you put aside."),
    GoalDef(G.IMPULSE, "Impulse buys at most", Cat.FIN, "pct", "%", 0.1, "The part of the last 7 days' spending you didn't plan. Twice the limit gives 0."),
    GoalDef(G.NOSPEND, "No-spend days per week", Cat.FIN, "n", "days", 2.0, "Days without buying anything, out of the last 7."),
)

enum class Cat(val label: String, val short: String, val color: Long, val tint: Long, val bullet: String, /** Its colour in the new look, for lines, rings and words on a dark card. See LOOK.md. [color] stays what it was. */ val lit: Long) {
    HEALTH("Health & Fitness", "Health", 0xFF8B4DF0, 0xFFEFE6F5, "H", 0xFF8D53FB),
    NUTR("Nutrition", "Nutrition", 0xFF12883D, 0xFFE4EDDF, "N", 0xFF6BC273),
    PROD("Productivity", "Productivity", 0xFF276DF9, 0xFFDFE7F7, "P", 0xFF35A7FE),
    MOOD("Mood & Social", "Mood", 0xFFCC1F42, 0xFFFFE6E1, "M", 0xFFF43F4E),
    SCREEN("Screen Time", "Screen", 0xFFD46E00, 0xFFFCEDDE, "S", 0xFFD0D7E8),
    HABITS("Habits", "Habits", 0xFFE6399F, 0xFFFAE4F0, "B", 0xFFF859C2),
    FIN("Finances", "Finances", 0xFF007781, 0xFFF8F4DB, "F", 0xFFFFD22D),
}

/** The order everyone starts with. */
val USUAL: List<Cat> = listOf(Cat.FIN) + (Cat.entries - Cat.FIN)

/** Metric weights inside each category. */
val WEIGHTS: List<Triple<String, String, Pair<Cat, Double>>> = listOf(
    Triple("w_sleep", "Sleep", Cat.HEALTH to 35.0), Triple("w_workout", "Workout or rest day", Cat.HEALTH to 25.0), Triple("w_steps", "Steps", Cat.HEALTH to 15.0),
    Triple("w_exer", "Exercise", Cat.HEALTH to 10.0), Triple("w_run", "Run pace", Cat.HEALTH to 10.0), Triple("w_weight", "Weight", Cat.HEALTH to 5.0),
    Triple("w_kcal", "Calories", Cat.NUTR to 30.0), Triple("w_protein", "Protein", Cat.NUTR to 25.0), Triple("w_water", "Water", Cat.NUTR to 25.0),
    Triple("w_carbs", "Carbs", Cat.NUTR to 10.0), Triple("w_fats", "Fats", Cat.NUTR to 10.0),
    Triple("w_study", "Study time", Cat.PROD to 50.0), Triple("w_focus", "Focus", Cat.PROD to 25.0), Triple("w_prod", "Productivity rating", Cat.PROD to 25.0),
    Triple("w_mood", "Mood rating", Cat.MOOD to 34.0), Triple("w_social", "Sociability rating", Cat.MOOD to 33.0), Triple("w_partner", "Partner time", Cat.MOOD to 33.0),
    Triple("w_counter", "Addiction counter", Cat.SCREEN to 50.0), Triple("w_screen", "Total screen", Cat.SCREEN to 50.0),
    Triple("w_habits", "Habits done", Cat.HABITS to 100.0),
    Triple("w_pace", "Budget pace", Cat.FIN to 40.0), Triple("w_savings", "Savings rate", Cat.FIN to 25.0), Triple("w_impulse", "Impulse share", Cat.FIN to 20.0), Triple("w_nospend", "No-spend days", Cat.FIN to 15.0),
)

/** Every other editable number: key, label, default. */
val SETTINGS: List<Triple<String, String, Double>> = listOf(
    Triple("l_HEALTH", "Health & Fitness", 20.0), Triple("l_NUTR", "Nutrition", 15.0), Triple("l_PROD", "Productivity", 20.0), Triple("l_MOOD", "Mood & Social", 10.0),
    Triple("l_SCREEN", "Screen Time", 10.0), Triple("l_HABITS", "Habits", 15.0), Triple("l_FIN", "Finances", 10.0),
    Triple("t_LIFE", "Life Score", 80.0), Triple("t_HEALTH", "Health & Fitness", 80.0), Triple("t_NUTR", "Nutrition", 80.0), Triple("t_PROD", "Productivity", 80.0),
    Triple("t_MOOD", "Mood & Social", 80.0), Triple("t_SCREEN", "Screen Time", 80.0), Triple("t_HABITS", "Habits", 80.0), Triple("t_FIN", "Finances", 80.0),
    Triple("shareAvg", "Share of the weighted average", 0.8), Triple("shareMin", "Share of the lowest category", 0.2),
    Triple("a_run", "Days in a row (early warning, red run, sleep, late nights)", 3.0),
    Triple("a_screen", "Screen spike: above the 30-day average by", 0.5), Triple("a_debt", "Sleep debt: hours short over 7 nights", 5.0),
    Triple("a_balance", "Balance: points under the other categories", 30.0), Triple("a_event", "Event coming: days ahead", 3.0),
    Triple("a_lawr", "Personal law: r of at least", 0.3), Triple("a_lawn", "Personal law: days of data", 30.0),
    Triple("a_ladder", "Goal ladder: share of days met over 30 days", 0.9), Triple("a_impulse", "Impulse spike: above the 30-day average by", 0.5),
    Triple("a_risk", "Risk radar: chance of a red day tomorrow", 0.5), Triple("a_red", "Red run: metric score under", 40.0),
    Triple("a_sub", "Subscription renewal: days ahead", 3.0),
    Triple("moneyMin", "Money laws: minimum difference", 0.25), Triple("momentum", "Momentum window (days)", 14.0),
    Triple("startCash", "Starting cash balance", 0.0), Triple("startCard", "Starting card balance", 0.0),
)
private val SETDEF = SETTINGS.associate { it.first to it.third } + WEIGHTS.associate { it.first to it.third.second }

/** What a number is before anyone changes it. */
fun presetNum(k: String) = SETDEF.getValue(k)

val DEFAULT_HABITS = emptyList<String>()
const val HABIT_SLOTS = 20

data class AppData(
    val days: Map<Int, DayLog> = emptyMap(),
    val txs: List<Tx> = emptyList(),
    val start: Int = day(2027, 1, 1),
    val goals: Map<String, List<Change>> = emptyMap(),
    val budgets: Map<String, List<Change>> = emptyMap(),
    val habitNames: List<NameChange> = emptyList(),
    val events: List<Event> = emptyList(),
    val pots: List<Pot> = emptyList(),
    val subs: List<Sub> = emptyList(),
    val snaps: List<Snapshot> = emptyList(),
    val nums: Map<String, Double> = emptyMap(),
    val balanceDate: Int = day(2027, 1, 1),
    val eventMode: String = "each", // each, all, none
    val workoutTypes: List<String> = listOf("Gym Push", "Gym Pull", "Gym Legs", "Gym Lower", "Gym Upper", "Gym Full", "Volleyball"),
    val categories: List<String> = listOf("Food & groceries", "Eating out", "Transport", "School", "Fun & going out", "Clothes", "Health & sport", "Subscriptions", "Gifts", "Tech", "Other"),
    val sources: List<String> = listOf("Allowance", "Job", "Freelance", "Scholarship", "Gift", "Sale", "Other"),
    val eventTypes: List<String> = listOf("Vacation", "Sick", "Exams", "School holiday", "Travel", "Competition", "Family event", "Other"),
    val prefs: Map<String, String> = emptyMap(),
    /** Achievements handed out, with the day. */ val feats: Map<String, Int> = emptyMap(),
    /** Small things done in the app, counted. */ val marks: Map<String, Int> = emptyMap(),
    /** People you compared with, latest first. */ val rivals: List<Rival> = emptyList(),
    val wishes: List<Wish> = emptyList(), val owes: List<Owe> = emptyList(),
    /** Things you track yourself. */ val trackers: List<Tracker> = emptyList(), /** Experiments with on and off days. */ val trials: List<Trial> = emptyList(),
) {
    /** What the app calls you. Empty when not given. */
    val name: String get() = prefs["name"] ?: ""
    fun num(k: String) = nums[k] ?: SETDEF.getValue(k)
    /** Categories the user follows. A hidden one keeps its data but leaves the screens and the Life Score. */
    fun on(c: Cat) = nums["off_" + c.name] != 1.0
    /** The addiction counter is off until switched on in Settings. Values logged earlier are kept. */
    val featsOn get() = nums["feats_off"] != 1.0
    val counterOn get() = nums["counter"] == 1.0
    /** Whatever is logged counts, however little. Set for people who start with the Lite version, which asks for less. */ val easy get() = nums["easy"] == 1.0
    /** Partner time is off until switched on in Settings. Values logged earlier are kept. */ val partnerOn get() = nums["partner"] == 1.0
    fun shows(s: S) = (s != S.COUNTER || counterOn) && (s != S.PARTNER || partnerOn)
    fun shows(m: M) = m.stat == null || shows(m.stat)
    /** The Life Score is part average, part lowest category. The two parts always make up the whole, so it never passes 100. */
    val lowShare: Double get() { val a = max(0.0, num("shareAvg")); val b = max(0.0, num("shareMin")); return if (a + b > 0) b / (a + b) else 0.0 }
    val cats: List<Cat> get() = order.filter { on(it) }
    /** Every category, in the order you put them. Money comes first until you say otherwise. */
    val order: List<Cat> get() = prefs["order"]?.split(",")?.mapNotNull { n -> Cat.entries.firstOrNull { it.name == n } }?.distinct()?.let { it + (USUAL - it.toSet()) } ?: USUAL

    /** The goal in force on a day: the latest change on or before it, else the preset. */
    fun goal(k: String, d: Int): Double? {
        val c = goals[k]?.filter { it.date <= d }?.maxByOrNull { it.date }
        return if (c != null) c.value else GOALS.first { it.key == k }.preset
    }
    /** Budgets apply per month and carry forward. */
    fun budget(cat: String, d: Int): Double? {
        val m = d.date().withDayOfMonth(1).ep()
        return budgets[cat]?.filter { it.date <= m }?.maxByOrNull { it.date }?.value
    }
    /** Money moved into a category (or out of it, when negative) for one month only. */
    fun moved(cat: String, d: Int): Double { val m = d.date().withDayOfMonth(1).ep(); return budgets["+$cat"]?.firstOrNull { it.date == m }?.value ?: 0.0 }
    /** The month a category started to carry over what is left, or null. */
    fun carries(cat: String): Int? = nums["roll:$cat"]?.toInt()?.takeIf { it > 0 }
    /** What earlier months left over. Overspending is taken off the same way. */
    fun carried(cat: String, d: Int): Double { val from = carries(cat) ?: return 0.0; val end = d.date().withDayOfMonth(1); var m = from.date().withDayOfMonth(1); var sum = 0.0; if (!m.isBefore(end)) return 0.0
        val by = HashMap<Int, Double>(); txs.forEach { if (it.type == "Expense" && it.category == cat && it.date >= from && it.date < end.ep()) by.merge(it.date.date().withDayOfMonth(1).ep(), it.amount, Double::plus) }
        while (m.isBefore(end)) { val k = m.ep(); val b = budget(cat, k); if (b != null) sum += b + moved(cat, k) - (by[k] ?: 0.0); m = m.plusMonths(1) }; return sum }
    /** What a category may spend in the month of [d], with everything counted. Null without a budget. */
    fun limit(cat: String, d: Int): Double? { val b = budget(cat, d); val x = moved(cat, d); return if (b == null && x == 0.0) null else (b ?: 0.0) + x + (if (b != null) carried(cat, d) else 0.0) }
    /** The monthly balance check-in can be switched off. */ val checkinOn get() = nums["checkin_off"] != 1.0
    /** True from the 1st to the 10th, until the balances are typed or the month is skipped. */
    fun checkinDue(d: Int): Boolean { val m = d.date().withDayOfMonth(1).ep(); return d >= LOCK && on(Cat.FIN) && checkinOn && d.date().dayOfMonth <= 10 && nums["checkin_skip"] != m.toDouble() && snaps.none { it.month == m && it.total != null } }
    /** The habits that count on a day: all of them, without those that have the day off. */ fun habitsDue(d: Int, l: DayLog = days[d] ?: DayLog()): List<Int> = habitSlots(d).filter { it in l.habits || it !in l.off }
    fun habitName(slot: Int, d: Int): String = habitNames.filter { it.slot == slot && it.date <= d }.maxByOrNull { it.date }?.name ?: ""

    fun docs(): Map<String, JSONObject> {
        fun changes(m: Map<String, List<Change>>) = JSONObject().apply {
            m.forEach { (k, l) -> put(k, JSONArray(l.map { JSONObject().put("d", it.date).put("v", it.value ?: JSONObject.NULL).put("n", it.note) })) }
        }
        return mapOf(
            "goals" to changes(goals), "budgets" to changes(budgets),
            "habits" to JSONObject().put("l", JSONArray(habitNames.map { JSONObject().put("d", it.date).put("s", it.slot).put("n", it.name) })),
            "events" to JSONObject().put("l", JSONArray(events.map { it.json() })).put("mode", eventMode),
            "pots" to JSONObject().put("l", JSONArray(pots.map { it.json() })),
            "subs" to JSONObject().put("l", JSONArray(subs.map { it.json() })),
            "snaps" to JSONObject().put("l", JSONArray(snaps.map { it.json() })),
            "wishes" to JSONObject().put("l", JSONArray(wishes.map { it.json() })), "owes" to JSONObject().put("l", JSONArray(owes.map { it.json() })),
            "trackers" to JSONObject().put("l", JSONArray(trackers.map { it.json() })), "trials" to JSONObject().put("l", JSONArray(trials.map { it.json() })),
            "nums" to JSONObject().apply { nums.forEach { (k, v) -> put(k, v) } },
            "lists" to JSONObject().put("wt", JSONArray(workoutTypes)).put("cat", JSONArray(categories)).put("src", JSONArray(sources)).put("ev", JSONArray(eventTypes)),
            "meta" to JSONObject().put("start", start).put("bal", balanceDate),
            "feats" to JSONObject().put("got", JSONObject().apply { feats.forEach { (k, v) -> put(k, v) } }).put("marks", JSONObject().apply { marks.forEach { (k, v) -> put(k, v) } }),
            "rivals" to JSONObject().put("l", JSONArray(rivals.map { it.json() })),
            "prefs" to JSONObject().apply { prefs.forEach { (k, v) -> put(k, v) } },
        )
    }

    companion object {
        fun of(days: Map<Int, DayLog>, txs: List<Tx>, docs: Map<String, JSONObject>): AppData {
            fun changes(o: JSONObject?): Map<String, List<Change>> = o?.keys()?.asSequence()?.associateWith { k ->
                o.getJSONArray(k).objs().map { Change(it.getInt("d"), it.num("v"), it.str("n")) } } ?: emptyMap()
            fun list(k: String) = docs[k]?.optJSONArray("l")?.objs() ?: emptyList()
            fun counts(k: String): Map<String, Int> = docs["feats"]?.optJSONObject(k)?.let { o -> o.keys().asSequence().associateWith { o.optInt(it) } } ?: emptyMap()
            val d = AppData()
            val lists = docs["lists"]; val meta = docs["meta"]
            return AppData(days, txs, meta?.int("start") ?: d.start, changes(docs["goals"]), changes(docs["budgets"]),
                list("habits").map { NameChange(it.getInt("d"), it.getInt("s"), it.str("n")) }, list("events").map(Event::of), list("pots").map(Pot::of),
                list("subs").map(Sub::of), list("snaps").map(Snapshot::of),
                docs["nums"]?.let { o -> o.keys().asSequence().associateWith { o.getDouble(it) } } ?: emptyMap(),
                meta?.int("bal") ?: d.balanceDate, docs["events"]?.str("mode")?.ifBlank { null } ?: "each",
                lists?.optJSONArray("wt")?.strs() ?: d.workoutTypes, lists?.optJSONArray("cat")?.strs() ?: d.categories,
                lists?.optJSONArray("src")?.strs() ?: d.sources, lists?.optJSONArray("ev")?.strs() ?: d.eventTypes,
                docs["prefs"]?.let { o -> o.keys().asSequence().associateWith { o.getString(it) } } ?: emptyMap(), counts("got"), counts("marks"), list("rivals").mapNotNull(Rival::of), list("wishes").map(Wish::of), list("owes").map(Owe::of), list("trackers").map(Tracker::of), list("trials").map(Trial::of))
        }
        fun backup(a: AppData): String = JSONObject().put("app", "Life Tracker").put("version", BACKUP)
            .put("days", JSONObject().apply { a.days.forEach { (k, v) -> put(k.toString(), v.json()) } })
            .put("tx", JSONArray(a.txs.map { it.json() }))
            .put("docs", JSONObject().apply { a.docs().forEach { (k, v) -> put(k, v) } }).toString()
        fun restore(s: String): AppData = openBackup(s).data
    }
}

/** For exports: practice days before the start date are part of the file too. */
fun exportable(a: AppData) = a.copy(start = minOf(a.start, (a.days.keys + a.txs.map { it.date }).minOrNull() ?: a.start))

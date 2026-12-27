// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

/** One relaxed sentence about the data. mood: 1 good, 0 neutral, -1 could use care. key: a word that picks its icon. */
data class Brief(val text: String, val mood: Int, val key: String, val cat: Cat? = null)

/** Turns the numbers into a few plain conclusions. Every sentence is checked against the data; none is said without it. */
class Briefs(val sn: Snap) {
    private val e = sn.e; private val i = e.li; private val now = i == e.ti; private val word = if (now) "today" else "yesterday"; private val lawR = e.data.num("a_lawr")

    /** The headline, with your name in it on some days. */
    val headline: String by lazy { called(plainHeadline, e.data.name, e.today) }
    private val plainHeadline: String by lazy { val v = e[S.LIFE][i]
        if (e.daysLogged == 0) "Welcome. Log one small thing and we're rolling." else if (!v.ok) "Nothing to judge yet. Add a little and see." else when (Level.score(v, e.target(null))) {
            6 -> if (now) "What a day. Enjoy it." else "Yesterday was a great one."
            5 -> if (now) "Good day. You're right on target." else "Yesterday was a good day."
            4 -> if (now) "Pretty solid. Almost on target." else "Yesterday was pretty solid."
            3 -> if (now) "An okay day. Nothing to worry about." else "Yesterday was okay."
            2 -> if (now) "A slower day. It happens." else "Yesterday was slow. It happens."
            else -> if (now) "A rough one. Be kind to yourself." else "Yesterday was rough. Today is a clean page." } }

    /** The metric whose missing points weigh most in a category. */
    fun weakest(c: Cat): M? = M.entries.filter { it.cat == c && e[it][i].ok && e[it][i] < 85 && e.data.num(it.weight) > 0 }.maxByOrNull { e.data.num(it.weight) * (100 - e[it][i]) }
    fun best(c: Cat): M? = M.entries.filter { it.cat == c && e[it][i].ok && e[it][i] >= 99.9 && e.data.num(it.weight) > 0 }.maxByOrNull { e.data.num(it.weight) }

    val home: List<Brief> by lazy { buildList {
        val cs = e.cats.filter { e[S.of(it)][i].ok }.sortedBy { e[S.of(it)][i] }; fun v(c: Cat) = Fmt.n0(e[S.of(c)][i])
        cs.lastOrNull()?.takeIf { e[S.of(it)][i] >= e.target(it) }?.let { add(Brief("${it.label} ${be(it)} your strong side $word, at ${v(it)}.", 1, it.label, it)) }
        cs.firstOrNull()?.let { c -> if (e[S.of(c)][i] < .85 * e.target(c)) add(Brief("${c.label} ${be(c)} a bit quiet $word, at ${v(c)}." + (weakest(c)?.let { " " + TIPS.getValue(it) } ?: ""), -1, c.label, c)) else if (cs.size > 1) add(Brief(if (now) "Nothing is falling behind today." else "Nothing was falling behind yesterday.", 1, "Balance")) }
        val m = sn.money; if (Cat.FIN in e.cats && m.totalBudget.ok) add(if (m.safeToSpend > 0) Brief("You can spend about ${Fmt.n0(m.safeToSpend)} lei today and stay on budget.", 1, "Money", Cat.FIN) else Brief("The budget is used up for now. A no-spend day would help.", -1, "Money", Cat.FIN))
        trend(S.LIFE, "This week")?.let { add(it) }
        helps.firstOrNull()?.let { add(Brief(it.first, 1, "Personal law")) }
        Streak.entries.maxByOrNull { e.streakNow(it) }?.let { s -> val n = e.streakNow(s); if (n >= 3) add(Brief("${s.label}: $n days in a row. Nice.", 1, "Streak")) }
        if (sn.fc.hasEnough && sn.fc[S.LIFE].value.ok) add(Brief("Tomorrow looks like about ${Fmt.n0(sn.fc[S.LIFE].value)}.", 0, "Tomorrow"))
    }.take(4) }

    private fun trend(s: S, lead: String): Brief? { val p = sn.ins.trends[s.ordinal].weekPulse; return if (!p.ok) null else if (abs(p) <= .05) Brief("$lead is about the same as last week.", 0, "Trend") else if (p > 0) Brief("$lead is going ${Fmt.pct(p)} better than last week.", 1, "Trend") else Brief("$lead is ${Fmt.pct(-p)} lower than last week. No drama, just good to know.", -1, "Trend") }

    fun of(c: Cat): List<Brief> = buildList { val v = e[S.of(c)][i]; val t = e.target(c)
        if (!v.ok) { add(Brief("Not enough logged for a score yet.", 0, c.label, c)); return@buildList }
        add(if (v >= t) Brief("On target $word. Keep it easy.", 1, "Goal", c) else if (v >= .85 * t) Brief("Close to your target $word.", 1, "Goal", c) else Brief("Below your target $word. One small step is enough.", -1, "Goal", c))
        best(c)?.let { add(Brief("${it.label}: goal met.", 1, it.label, c)) }
        weakest(c)?.let { add(Brief("${it.label} ${if (it in MANY) "have" else "has"} the most room to grow. ${TIPS.getValue(it)}", -1, it.label, c)) }
        trend(S.of(c), "This week")?.let { add(it) }
        (helps + hurts).firstOrNull { l -> l.second.about.any { it.cat == c } }?.let { add(Brief(it.first, it.second.good, "Personal law", c)) }
    }

    /** Laws in one short sentence, strongest first, without repeats. */
    private fun plain(g: Int) = (sn.ins.sameDay + sn.ins.nextDay).filter { l -> l.good == g && l.strength >= lawR && l.about.all { it.cat == null || it.cat in e.cats } }.sortedByDescending { it.strength }.map { simple(it) to it }.distinctBy { it.first }
    val helps by lazy { plain(1) }
    val hurts by lazy { plain(-1) }

    private fun be(c: Cat) = (c == Cat.HABITS || c == Cat.FIN).let { many -> if (now) (if (many) "are" else "is") else if (many) "were" else "was" }
    companion object {
        private val MANY = setOf(M.STEPS, M.KCAL, M.CARBS, M.FATS, M.HABITS, M.NOSPEND)
        /** "More sleep tends to go with a better mood the next day." */
        fun simple(l: Law): String { val (x, y) = l.about; val up = l.good * y.dir > 0
            return "${Insights.more(x).replaceFirstChar { it.uppercase() }} tends to go with ${if (y == S.LIFE) (if (up) "a higher Life Score" else "a lower Life Score") else if (up) Insights.more(y) else less(y)}${if (l.text.startsWith("After")) " the next day" else ""}." }
        fun less(s: S) = when (s) { S.HABITC -> "a lower habits score"; S.SLEEP -> "less sleep"; S.BED -> "an earlier bedtime"; S.STEPS -> "fewer steps"; S.EXER -> "less exercise"; S.KCAL -> "fewer calories"; S.PROTEIN -> "less protein"; S.WATER -> "less water"; S.STUDY -> "less study"; S.FOCUS -> "lower focus"; S.PROD -> "a lower productivity rating"
            S.MOOD -> "a lower mood"; S.SOCIAL -> "lower sociability"; S.PARTNER -> "less partner time"; S.SCREEN -> "less screen time"; S.COUNTER -> "a lower addiction counter"; S.SPENT -> "less spending"; else -> "less impulse spending" }
        val TIPS = mapOf(M.SLEEP to "Try an earlier night.", M.WORKOUT to "Ten minutes of movement counts.", M.STEPS to "A 20-minute walk adds roughly 2,000 steps.", M.EXER to "A short walk or stretch is a fine start.", M.RUN to "One easy run gets you moving again.", M.WEIGHT to "Slow and steady is fine.",
            M.KCAL to "Aim close to your target, not far under it.", M.PROTEIN to "Add one protein food to the next meal.", M.WATER to "Keep a bottle where you can see it.", M.CARBS to "A small change is enough.", M.FATS to "A small change is enough.",
            M.STUDY to "Start with one 25-minute block.", M.FOCUS to "Try one block with the phone out of reach.", M.PROD to "Pick one thing and finish it.", M.MOOD to "Do one small thing you enjoy.", M.SOCIAL to "Send someone a message.", M.PARTNER to "Plan a little time together.",
            M.COUNTER to "A clean stretch can start this hour.", M.SCREEN to "Swap one scroll for a short walk.", M.HABITS to "Tick the easiest one first.", M.PACE to "One no-spend day helps.", M.SAVINGS to "Move a small amount to a pot.", M.IMPULSE to "Wait a day before the next impulse buy.", M.NOSPEND to "Pick one no-spend day this week.")
    }
}

/** Something still possible today, with the points it would add to the Life Score. */
data class Boost(val text: String, val gain: Double, val key: String, val cat: Cat, val after: DayLog)

/** Life Score of [day] if its log were [l]. Runs the real engine, so it can never disagree with it. */
fun whatIf(a: AppData, day: Int, l: DayLog): Double = Engine(a.copy(days = a.days + (day to l)), day)[S.LIFE].last()

/** The three steps that would lift today's score most, each kept to something one evening can hold. Empty until today has a score. */
fun boosts(a: AppData, today: Int): List<Boost> { val l = a.days[today] ?: return emptyList(); val cur = whatIf(a, today, l); if (!cur.ok) return emptyList(); val c = ArrayList<Triple<String, Pair<String, Cat>, DayLog>>()
    fun g(k: String) = a.goal(k, today)?.takeIf { it > 0 }
    g(G.STEPS)?.let { t -> val m = minOf(6000.0, t - (l.steps ?: 0.0)); if (m >= 100) c += Triple("Walk ${Fmt.n0(ceil(m / 100) * 100)} more steps", "Steps" to Cat.HEALTH, l.copy(steps = (l.steps ?: 0.0) + m)) }
    g(G.EXER)?.let { t -> val m = (t * 60 - (l.workoutMin ?: 0) - (l.runMinutes ?: 0.0)).roundToInt().coerceAtMost(60); if (m >= 5) c += Triple("Move for ${Fmt.dur(m / 60.0)}", "Exercise" to Cat.HEALTH, l.copy(workout = true, workoutMin = (l.workoutMin ?: 0) + m)) }
    g(G.WATER)?.let { t -> val m = minOf(1000.0, t - (l.water ?: 0.0)); if (m >= 50) c += Triple("Drink ${Fmt.n0(ceil(m / 50) * 50)} ml of water", "Water" to Cat.NUTR, l.copy(water = (l.water ?: 0.0) + m)) }
    g(G.PROTEIN)?.let { t -> val m = t - (l.protein ?: 0.0); if (l.protein != null && m >= 5) c += Triple("Eat ${Fmt.n0(m)} g more protein", "Protein" to Cat.NUTR, l.copy(protein = t)) }
    val sg = (g(G.SCHOOL) ?: 0.0) + (g(G.OUTSIDE) ?: 0.0); val sm = (sg * 60 - (l.school ?: 0) - (l.outside ?: 0)).roundToInt().coerceAtMost(120); if (sg > 0 && sm >= 5) c += Triple("Study for ${Fmt.dur(sm / 60.0)}", "Study" to Cat.PROD, l.copy(outside = (l.outside ?: 0) + sm))
    val hs = (0 until HABIT_SLOTS).filter { a.habitName(it, today).isNotBlank() }; val left = hs.count { it !in l.habits }; if (left > 0) c += Triple(if (left == 1) "Tick your last habit" else "Tick $left more habits", "Habits" to Cat.HABITS, l.copy(habits = l.habits + hs))
    return c.filter { a.on(it.second.second) }.map { (t, k, x) -> Boost(t, whatIf(a, today, x) - cur, k.first, k.second, x) }.filter { it.gain >= .5 }.sortedByDescending { it.gain }.take(3) }

/** Puts a name into a sentence: "Good day. Keep going." becomes "Good day, Ana. Keep going." With a seed only on two days of three, so it stays special. */
fun called(s: String, name: String, seed: Int? = null): String { if (name.isBlank() || s.isBlank() || seed != null && floorMod(seed * 7919 / 3, 3) == 0) return s; val i = s.indexOfFirst { it == '.' || it == '!' || it == '?' }; return if (i < 0) "$s, $name" else s.substring(0, i) + ", $name" + s.substring(i) }

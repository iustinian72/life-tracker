package com.lifetracker.app.engine

import kotlin.math.*

data class TrendRow(val s: S, val today: Double, val d7: Double, val d30: Double, val all: Double, val best: Double, val bestOn: Int?,
                    val dayPulse: Double, val weekPulse: Double, val monthPulse: Double, val momentum: Double, val momentumWord: String,
                    val consistency: Double, val days: Int, val weekday: DoubleArray, val bestWeekday: Int?, val change: Double)

data class Law(val text: String, val strength: Double, val days: Int, val status: String, val value: String, val x: DoubleArray? = null, val y: DoubleArray? = null, val xl: String = "", val yl: String = "",
               /** 1 goes with better results, -1 with worse, 0 neither. */ val good: Int = 0, /** Stats it is about, to file it under a category. */ val about: List<S> = emptyList(), /** The test it passed, for links between days. */ val test: Tested? = null)
data class SweetSpot(val text: String, val title: String, val ranges: List<String>, val avgs: List<Double>, val counts: List<Int>, val best: Int?)
data class RecipeRow(val s: S, val best: Double, val usual: Double, val worst: Double)
data class TypeRow(val name: String, val days: Int, val life: Double, val mood: Double, val prod: Double, val diff: Double)
data class Stability(val label: String, val avgChange: Double, val sd: Double, val swing: Double, val steady: Double, val word: String)
data class Period(val start: Int, val label: String, val avgs: DoubleArray, val days: Int)

/** Trends, Correlations and mood stability. */
class Insights(val e: Engine) {
    private val d = e.data

    // ---------- Trends ----------
    private fun pulse(a: Double, b: Double) = if (a.ok && b.ok && b != 0.0) a / b - 1 else NA
    val trends: List<TrendRow> by lazy { S.entries.map { trend(it) } }
    /** Days with a value among the [n] days that ended [skip] days ago. A week with one day in it is no week to compare with. */
    private fun count(a: DoubleArray, skip: Int, n: Int) = (max(0, e.n - skip - n) until max(0, e.n - skip)).count { e.use[it] && a[it].ok }
    private fun trend(s: S): TrendRow {
        val a = e[s]; val t = e.ti
        val used = e.used(a); val vals = used.map { a[it] }
        val d30 = e.mean(a, 30); val d7 = e.mean(a, 7); val p30 = e.mean(a, 30, 30)
        val best = if (vals.isEmpty() || s.dir == 0) NA else if (s.dir > 0) vals.max() else vals.min()
        val w = d.num("momentum").toInt()
        val win = e.last(a, w); val sl = if (win.valid().size < 5) null else slope((0 until win.size).map { it.toDouble() }, win)?.first?.times(7)
        val word = if (sl == null) "" else if (abs(sl * w / 7) <= .05 * abs(d30.orNull() ?: 0.0)) "steady" else if (sl > 0) "rising" else "falling"
        val l30 = e.last(a, 30).valid()
        val cons = if (l30.size < 5) NA else if (s == S.BED || s == S.WAKE) clamp(100 - 50 * (sd(l30) - .5)) else { val m = avg(l30); if (m == 0.0) NA else clamp(100 * (1 - sd(l30) / abs(m))) }
        val wk = e.weekdayMeans[s.ordinal]
        val bw = if (used.size < 21 || wk.count { it.ok } < 4) null else (0..6).filter { wk[it].ok }.let { l -> if (s.dir < 0) l.minBy { wk[it] } else l.maxBy { wk[it] } }
        val change = if (used.size >= 20 && d30.ok && p30.ok && p30 != 0.0 && s.dir != 0) s.dir * (d30 / p30 - 1) else NA
        return TrendRow(s, a[t], d7, d30, avg(vals), best, if (best.ok) e.date(used.first { a[it] == best }) else null,
            if (t > 0) pulse(a[t], a[t - 1]) else NA, if (count(a, 0, 7) >= 3 && count(a, 7, 7) >= 3) pulse(d7, e.mean(a, 7, 7)) else NA, if (count(a, 0, 30) >= 7 && count(a, 30, 30) >= 7) pulse(d30, p30) else NA, sl.na(), word, cons, used.size, wk, bw, change)
    }
    val improved by lazy { trends.filter { it.change.ok && it.change > .02 }.sortedByDescending { it.change }.take(5) }
    val slipping by lazy { trends.filter { it.change.ok && it.change < -.02 }.sortedBy { it.change }.take(5) }

    private fun periods(key: (Int) -> Int, label: (Int) -> String): List<Period> = (0 until e.n).groupBy { key(e.date(it)) }.map { (k, ix) ->
        Period(k, label(k), DoubleArray(S.entries.size) { s -> avg(ix.filter { e.use[it] }.map { e.stat[s][it] }) }, ix.count { e.logged[it] }) }.sortedBy { it.start }
    val weeks by lazy { periods({ it - Fmt.wd(it) + 1 }, { "Week of ${Fmt.dm(it)}" }) }
    val months by lazy { periods({ it.date().withDayOfMonth(1).ep() }, { Fmt.month(it) }) }
    val years by lazy { periods({ it.date().withDayOfYear(1).ep() }, { it.date().year.toString() }) }

    /** Average number of days the Life Score stays more than 10 points under its usual level. */
    val bounceBack: Double by lazy { val runs = (0 until e.n).filter { e.recDays[it] > 0 && (it == e.n - 1 || e.recDays[it + 1] == 0) }.map { e.recDays[it].toDouble() }; avg(runs) }

    // ---------- Correlations ----------
    private val lawN = d.num("a_lawn").toInt(); private val lawR = d.num("a_lawr")
    private fun status(r: Double) = if (abs(r) >= lawR) "Personal law" else "Weak link"
    /** Keeps what passes the chance filter, given how many were checked together. */
    private fun List<Pair<Law, Tested>>.real(checked: List<Double> = map { it.second.p }): List<Law> { val c = cutoff(checked); return filter { it.second.p <= c }.map { it.first.copy(test = it.second) } }

    companion object {
        val INPUTS = listOf(S.HABITC, S.SLEEP, S.BED, S.STEPS, S.EXER, S.KCAL, S.PROTEIN, S.WATER, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.PARTNER, S.SCREEN, S.COUNTER, S.SPENT, S.IMPULSE)
        val OUT = listOf(S.LIFE, S.MOOD, S.PROD, S.SLEEP, S.SOCIAL, S.STUDY, S.SCREEN)
        val GRID = listOf(S.LIFE, S.HEALTH, S.NUTR, S.PRODC, S.MOODC, S.SCREENC, S.HABITC, S.FIN, S.SLEEP, S.BED, S.STEPS, S.EXER, S.KCAL, S.PROTEIN, S.WATER, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.PARTNER, S.SCREEN, S.COUNTER, S.SPENT, S.IMPULSE)
        private val SKIP = setOf(S.SLEEP to S.BED, S.STEPS to S.EXER, S.KCAL to S.PROTEIN, S.SPENT to S.IMPULSE)
        fun more(s: S) = when (s) {
            S.HABITC -> "a higher habits score"; S.SLEEP -> "more sleep"; S.BED -> "a later bedtime"; S.STEPS -> "more steps"; S.EXER -> "more exercise"; S.KCAL -> "more calories"
            S.PROTEIN -> "more protein"; S.WATER -> "more water"; S.STUDY -> "more study"; S.FOCUS -> "higher focus"; S.PROD -> "a higher productivity rating"; S.MOOD -> "a better mood"
            S.SOCIAL -> "higher sociability"; S.PARTNER -> "more partner time"; S.SCREEN -> "more screen time"; S.COUNTER -> "a higher addiction counter"; S.SPENT -> "more spending"; else -> "more impulse spending"
        }
        fun outcome(s: S, v: Double): String {
            val hi = if (v >= 0) "higher" else "lower"; val a = abs(v)
            return when (s) {
                S.LIFE -> "the Life Score is ${Fmt.n1(a)} $hi"; S.SLEEP -> "sleep is ${Fmt.n1(a)} h ${if (v >= 0) "longer" else "shorter"}"; S.BED -> "bedtime is ${Fmt.n0(a * 60)} min ${if (v >= 0) "later" else "earlier"}"
                S.STEPS -> "you walk ${Fmt.n0(a)} ${if (v >= 0) "more" else "fewer"} steps"; S.EXER -> "exercise is ${Fmt.n1(a)} h $hi"; S.KCAL -> "calories are ${Fmt.n0(a)} kcal $hi"; S.PROTEIN -> "protein is ${Fmt.n0(a)} g $hi"
                S.WATER -> "water is ${Fmt.n0(a)} ml $hi"; S.STUDY -> "study time is ${Fmt.n1(a)} h $hi"; S.FOCUS -> "focus is ${Fmt.n1(a)} points $hi"; S.PROD -> "the productivity rating is ${Fmt.n1(a)} $hi"
                S.MOOD -> "mood is ${Fmt.n1(a)} $hi"; S.SOCIAL -> "sociability is ${Fmt.n1(a)} $hi"; S.PARTNER -> "the chance of partner time is ${Fmt.n0(a * 100)} points $hi"
                S.SCREEN -> "screen time is ${Fmt.n1(a)} h $hi"; S.COUNTER -> "the addiction counter is ${Fmt.n1(a)} $hi"; S.SPENT -> "spending is ${Fmt.n0(a)} lei $hi"; else -> "impulse spending is ${Fmt.n0(a)} lei $hi"
            }
        }
    }

    private val like = HashMap<S, Double>()
    private fun like(s: S) = like.getOrPut(s) { dayToDay(e.near(s)) }
    /** Same-day and next-day links are checked together, so a long list of questions doesn't produce answers by itself. */
    private val checked: Map<Triple<S, S, Int>, Tested> by lazy { buildMap { fun put(x: S, y: S, lag: Int) { linkOf(e.near(x), e.near(y), lag, like(x), like(y))?.takeIf { it.n >= lawN }?.let { put(Triple(x, y, lag), it) } }
        for (i in INPUTS.indices) for (j in i + 1 until INPUTS.size) if (INPUTS[i] to INPUTS[j] !in SKIP) put(INPUTS[i], INPUTS[j], 0)
        for (x in INPUTS) for (y in OUT) if (x != y && !(x == S.BED && y == S.SLEEP)) put(x, y, 1) } }
    private val bar by lazy { cutoff(checked.values.map { it.p }) }
    private fun law(k: Triple<S, S, Int>): Law? { val (x, y, lag) = k; val q = checked.getValue(k); val r = q.r; val n = q.n
        if (q.p > bar || abs(r) < .15) return null; val a = e.near(x); val b = e.near(y)
        val hi = ArrayList<Double>(); val lo = ArrayList<Double>()
        for (i in 0 until e.n - lag) if (a[i].ok && b[i + lag].ok) (if (a[i] >= 0) hi else lo).add(b[i + lag])
        val diff = avg(hi) - avg(lo); if (!diff.ok) return null
        val t = if (lag == 0) "On days with ${more(x)} than usual for that weekday, ${outcome(y, diff)}." else "After days with ${more(x)} than usual for that weekday, ${outcome(y, diff)} the next day."
        val xs = e[x]; val ys = e[y]; val ok = (0 until e.n - lag).filter { a[it].ok && b[it + lag].ok }
        return Law(t, abs(r), n, status(r), Fmt.signed2(r), DoubleArray(ok.size) { xs[ok[it]] }, DoubleArray(ok.size) { ys[ok[it] + lag] }, x.label, y.label + if (lag == 1) ", next day" else "", if (y.dir == 0) 0 else y.dir * (if (diff >= 0) 1 else -1), listOf(x, y), q)
    }
    val sameDay: List<Law> by lazy { checked.keys.filter { it.third == 0 }.mapNotNull(::law).sortedByDescending { it.strength } }
    val nextDay: List<Law> by lazy { checked.keys.filter { it.third == 1 }.mapNotNull(::law).sortedByDescending { it.strength } }
    val grid: Array<DoubleArray> by lazy { Array(GRID.size) { i -> DoubleArray(GRID.size) { j -> if (i == j) NA else { val (r, n) = corr(e.near(GRID[i]), e.near(GRID[j])); if (n >= lawN) r else NA } } } }
    /** Next-day grid: rows are today's inputs, columns tomorrow's outcomes. */
    val nextGrid: Array<DoubleArray> by lazy { Array(INPUTS.size) { i -> DoubleArray(OUT.size) { j -> val (r, n) = corr(e.near(INPUTS[i]), e.near(OUT[j]), 1); if (n >= lawN) r else NA } } }

    // ---------- habits ----------
    private val slots by lazy { (0 until HABIT_SLOTS).filter { e.habitNames[it][e.ti].isNotBlank() } }
    fun habitName(h: Int) = "\u201C${e.habitNames[h][e.ti]}\u201D"
    val habitLaws: List<Law> by lazy {
        val outs = listOf(S.LIFE to "your Life Score is", S.MOOD to "your mood is", S.PROD to "your productivity rating is", S.SCREEN to "your screen time is", S.HEALTH to "your Health & Fitness score is")
        val ps = ArrayList<Double>(); val hd = slots.associateWith { e.calm(e.habitDays(it)) }
        buildList { for (h in slots) for ((s, t) in outs) {
            val q = linkOf(hd.getValue(h), e.near(s))?.takeIf { it.n >= lawN } ?: continue; ps += q.p
            val on = ArrayList<Double>(); val off = ArrayList<Double>()
            for (i in 0 until e.n) if (e.use[i] && e.habitNames[h][i].isNotBlank() && e[s][i].ok) (if (e.habitDone[h][i]) on else off).add(e[s][i])
            if (on.size < 5 || off.size < 5) continue
            val diff = avg(on) - avg(off); val eff = diff / sd(e[s].asIterable()); if (!eff.ok || abs(eff) < .2) continue
            val p = if (s == S.LIFE || s == S.HEALTH) Fmt.n0(abs(diff)) + " points" else if (s == S.SCREEN) Fmt.n1(abs(diff)) + " h" else Fmt.n1(abs(diff))
            fun f(v: Double) = if (s == S.LIFE || s == S.HEALTH) Fmt.n0(v) else Fmt.n1(v)
            add(Law("On days you tick ${habitName(h)}, $t $p ${if (diff >= 0) "higher" else "lower"} (${f(avg(on))} against ${f(avg(off))}).", abs(eff), on.size + off.size, if (abs(eff) >= .8) "Large" else if (abs(eff) >= .5) "Medium" else "Small", Fmt.signed2(eff), good = s.dir * (if (diff >= 0) 1 else -1), about = listOf(S.HABITC, s)) to q)
        } }.real(ps).sortedByDescending { it.strength }.take(10)
    }
    /** Logged days on which these habits existed. A day without any tick is a day they weren't done. */
    private fun habitDays(vararg hs: Int) = (0 until e.n).filter { i -> e.use[i] && e.logged[i] && hs.all { e.habitNames[it][i].isNotBlank() } }
    val anchors: List<Law> by lazy { val ps = ArrayList<Double>(); slots.mapNotNull { h ->
        val rest = DoubleArray(e.n) { i -> val o = (0 until HABIT_SLOTS).filter { it != h && e.habitNames[it][i].isNotBlank() }; if (o.isEmpty() || !e.use[i] || !e.logged[i]) NA else o.count { e.habitDone[it][i] }.toDouble() / o.size }
        val z = linkOf(e.calm(e.habitDays(h)), e.calm(rest))?.takeIf { it.n >= lawN } ?: return@mapNotNull null; ps += z.p
        val ds = habitDays(h); val on = ds.filter { e.habitDone[h][it] }; val off = ds - on.toSet(); if (on.size < 5 || off.size < 5) return@mapNotNull null
        fun others(l: List<Int>): Double { var a = 0; var b = 0; for (i in l) for (k in 0 until HABIT_SLOTS) if (k != h && e.habitNames[k][i].isNotBlank()) { b++; if (e.habitDone[k][i]) a++ }; return if (b == 0) NA else a.toDouble() / b }
        val p = others(on); val q = others(off); val pull = p - q; if (!pull.ok || pull < .1) return@mapNotNull null
        Law("${habitName(h)} pulls the rest along: on days you do it, you finish ${Fmt.pct(p)} of your other habits, against ${Fmt.pct(q)} on days you skip it.", pull, on.size, "Anchor", "+" + Fmt.pct(pull), good = 1, about = listOf(S.HABITC)) to z
    }.real(ps).sortedByDescending { it.strength }.take(10) }
    /** Habits that come and go together, from 60 days. */
    val groups: List<HabitGroup> by lazy { habitGroups(e) }
    val split by lazy { ScoreSplit(e) }
    /** Your own trackers and what goes with them. */ val own by lazy { OwnStats(e) }
    val habitPairs: List<Law> by lazy { buildList { for ((k, q) in HabitLinks(e, lawN).real) { val (a, b) = k; if (q.r <= 0) continue
        val ds = habitDays(a, b); val na = ds.count { e.habitDone[a][it] }; val nb = ds.count { e.habitDone[b][it] }; val both = ds.count { e.habitDone[a][it] && e.habitDone[b][it] }
        fun lift(x: Int, y: Int) = if (x < 5 || ds.size - x < 5) NA else both.toDouble() / x - (y - both).toDouble() / (ds.size - x)
        val la = lift(na, nb); val lb = lift(nb, na); val m = listOf(la, lb).valid().maxOrNull() ?: continue; if (m < .15) continue
        val (x, y, nx) = if (la == m) Triple(a, b, na) else Triple(b, a, nb); val ny = if (x == a) nb else na
        add(Law("On days you do ${habitName(x)}, you also do ${habitName(y)} ${Fmt.pct(both.toDouble() / nx)} of the time, against ${Fmt.pct((ny - both).toDouble() / (ds.size - nx))} on days you skip it.", m, both, "Pair", "+" + Fmt.pct(m), good = 1, about = listOf(S.HABITC), test = q))
    } }.sortedByDescending { it.strength }.take(10) }

    // ---------- sweet spots ----------
    val sweetSpots: List<SweetSpot> by lazy {
        val sl = listOf("under 6 h", "6 to 7 h", "7 to 8 h", "8 to 9 h", "9 h or more")
        listOf(
            spot(S.SLEEP, S.MOOD, "sleep of", "mood", doubleArrayOf(6.0, 7.0, 8.0, 9.0), sl), spot(S.SLEEP, S.LIFE, "sleep of", "Life Score", doubleArrayOf(6.0, 7.0, 8.0, 9.0), sl),
            spot(S.BED, S.LIFE, "a bedtime of", "Life Score", doubleArrayOf(22.5, 23.5, 24.5, 25.5), listOf("before 22:30", "22:30 to 23:30", "23:30 to 00:30", "00:30 to 01:30", "after 01:30")),
            spot(S.SCREEN, S.LIFE, "screen time of", "Life Score", doubleArrayOf(3.0, 5.0, 7.0, 9.0), listOf("under 3 h", "3 to 5 h", "5 to 7 h", "7 to 9 h", "9 h or more")),
            spot(S.STEPS, S.MOOD, "steps of", "mood", doubleArrayOf(5000.0, 8000.0, 11000.0, 14000.0), listOf("under 5,000", "5,000 to 8,000", "8,000 to 11,000", "11,000 to 14,000", "14,000 or more")),
            spot(S.STUDY, S.PROD, "study of", "productivity rating", doubleArrayOf(1.0, 3.0, 5.0, 7.0), listOf("under 1 h", "1 to 3 h", "3 to 5 h", "5 to 7 h", "7 h or more")),
            spot(S.EXER, S.MOOD, "exercise of", "mood", doubleArrayOf(.5, 1.0, 1.5, 2.0), listOf("under 30 min", "30 to 60 min", "1 to 1.5 h", "1.5 to 2 h", "2 h or more")),
            spot(S.PHONE, S.MOODC, "phone time of", "Mood & Social score", doubleArrayOf(2.0, 3.0, 4.0, 6.0), listOf("under 2 h", "2 to 3 h", "3 to 4 h", "4 to 6 h", "6 h or more")))
    }
    private fun spot(x: S, y: S, xt: String, yt: String, cut: DoubleArray, names: List<String>): SweetSpot {
        val b = Array(5) { ArrayList<Double>() }
        for (i in 0 until e.n) if (e.use[i] && e[x][i].ok && e[y][i].ok) b[cut.count { e[x][i] >= it - 1e-9 }].add(e[y][i])
        val a = b.map { if (it.size < 5) NA else avg(it) }; val v = a.valid(); val f = { q: Double -> if (y == S.LIFE || y == S.MOODC) Fmt.n0(q) else Fmt.n1(q) }
        val top = if (v.size < 2) null else a.indexOfFirst { it == v.max() }
        // one of five ranges is always the best one: it has to beat the rest by more than luck usually manages
        val rest = b.indices.filter { it != top }.flatMap { b[it] }; val far = top != null && b.sumOf { it.size } >= 30 && rest.size >= 5 && avg(b[top]) - avg(rest) >= 2.6 * sqrt(sd(b[top]).pow(2) / b[top].size + sd(rest).pow(2) / rest.size); val best = if (far) top else null
        return SweetSpot(if (b.sumOf { it.size } < 30 || top == null) "Needs 30 days, with at least 5 in two ranges." else if (best == null) "No range stands out so far." else "Your best $yt goes with $xt ${names[best]} (average ${f(v.max())}, against ${f(v.min())} in your weakest range).",
            "${x.label} and $yt", names, a, b.map { it.size }, best)
    }

    // ---------- best-day recipe ----------
    val recipe: List<RecipeRow>? by lazy {
        val ls = e[S.LIFE]; val u = e.used(ls); if (u.size < 20) return@lazy null
        val v = u.map { ls[it] }; val hi = pctl(v, .9); val lo = pctl(v, .1); val top = u.filter { ls[it] >= hi }; val bot = u.filter { ls[it] <= lo }
        listOf(S.SLEEP, S.BED, S.WAKE, S.STEPS, S.EXER, S.WORKOUT, S.KCAL, S.PROTEIN, S.WATER, S.STUDY, S.FOCUS, S.SCREEN, S.PHONE, S.COUNTER, S.HABITN, S.PARTNER, S.SOCIAL, S.SPENT)
            .map { s -> RecipeRow(s, avg(top.map { e[s][it] }), avg((0 until e.n).filter { e.use[it] }.map { e[s][it] }), avg(bot.map { e[s][it] })) }
    }
    /** The inputs that set your best and worst days apart most, in standard deviations. */
    private fun apart(f: (RecipeRow) -> Double) = recipe?.map { it to f(it) / sd(e[it.s].asIterable()) }?.filter { it.second.ok && abs(it.second) >= .3 }?.sortedByDescending { abs(it.second) }?.take(3)
    val recipeText: String? by lazy { apart { it.best - it.usual }?.takeIf { it.isNotEmpty() }?.joinToString(", ", "On your best days: ", ".") { (r, _) -> "${r.s.label.lowercase()} ${Fmt.stat(r.s, r.best)} (usual ${Fmt.stat(r.s, r.usual)})" } }
    val warningText: String? by lazy { apart { it.worst - it.usual }?.takeIf { it.isNotEmpty() }?.joinToString(", ", "Before and on your worst days: ", ".") { (r, _) -> "${r.s.label.lowercase()} ${Fmt.stat(r.s, r.worst)} (usual ${Fmt.stat(r.s, r.usual)})" } }

    val workoutTypes: List<TypeRow> by lazy {
        val none = (0 until e.n).filter { e.use[it] && !e.trained[it] && e[S.WORKOUT][it].ok }; val base = avg(none.map { e[S.LIFE][it] })
        val by = HashMap<String, ArrayList<Int>>(); for (k in 0 until e.n) if (e.use[k]) d.days[e.date(k)]?.workouts?.forEach { by.getOrPut(it) { ArrayList() } += k }
        // a type taken off the list still counts on the days that have it
        (d.workoutTypes + by.keys.filter { it !in d.workoutTypes }).mapNotNull { t -> val ix = by[t] ?: emptyList(); if (ix.isEmpty()) null else {
            val l = if (ix.size >= 3) avg(ix.map { e[S.LIFE][it] }) else NA
            TypeRow(t, ix.size, l, if (ix.size >= 3) avg(ix.map { e[S.MOOD][it] }) else NA, if (ix.size >= 3) avg(ix.map { e[S.PROD][it] }) else NA, l - base) } }
    }

    // ---------- two-factor laws ----------
    private class Side(val factor: Int, val text: String, val on: (Int) -> Boolean) { var effect = NA }
    private val pairsAll: List<Pair<Law, Double>> by lazy {
        val ls = e[S.LIFE]; val days = e.used(ls); if (days.size < 16) return@lazy emptyList()
        fun med(s: S, step: Double) = median(e[s].toList()).let { if (it.ok) round(it / step) * step else NA }
        val out = ArrayList<Side>()
        fun two(s: S, m: Double, lo: String, hi: String) { if (m.ok) { val k = out.size; val a = e[s]; out += Side(k, lo) { a[it].ok && a[it] < m - 1e-9 }; out += Side(k, hi) { a[it].ok && a[it] >= m - 1e-9 } } }
        med(S.SLEEP, .5).let { two(S.SLEEP, it, "you sleep under ${Fmt.n1(it)} h", "you sleep ${Fmt.n1(it)} h or more") }
        med(S.BED, .5).let { two(S.BED, it, "you go to bed before ${Fmt.clock(it)}", "you go to bed at ${Fmt.clock(it)} or later") }
        med(S.STEPS, 1000.0).let { two(S.STEPS, it, "you walk under ${Fmt.n0(it)} steps", "you walk ${Fmt.n0(it)} steps or more") }
        two(S.WORKOUT, 1.0, "you skip training", "you train or take an earned rest day")
        max(.5, med(S.STUDY, .5).orNull() ?: .5).let { two(S.STUDY, it, "you study under ${Fmt.n1(it)} h", "you study ${Fmt.n1(it)} h or more") }
        med(S.SCREEN, .5).let { two(S.SCREEN, it, "screen time stays under ${Fmt.n1(it)} h", "screen time is ${Fmt.n1(it)} h or more") }
        med(S.HABITC, 10.0).let { two(S.HABITC, it, "you do under ${Fmt.n0(it)}% of your habits", "you do ${Fmt.n0(it)}% or more of your habits") }
        two(S.PARTNER, 1.0, "you have no partner time", "you have partner time")
        two(S.COUNTER, 1.0, "the addiction counter stays at 0", "the addiction counter is 1 or more")
        val tot = days.sumOf { ls[it] }; val nn = days.size
        fun eff(on: List<Int>) = if (on.size < 8 || nn - on.size < 8) NA else { val s = on.sumOf { ls[it] }; s / on.size - (tot - s) / (nn - on.size) }
        for (s in out) s.effect = eff(days.filter(s.on))
        val v = days.map { ls[it] }; val q1 = pctl(v, .25); val q3 = pctl(v, .75)
        val ps = ArrayList<Double>(); val found = buildList { for (i in out.indices) for (j in i + 1 until out.size) { val a = out[i]; val b = out[j]; if (a.factor == b.factor) continue
            val on = days.filter { a.on(it) && b.on(it) }; val ef = eff(on); if (!ef.ok) continue
            val here = on.toSet(); val q = linkOf(e.calm(DoubleArray(e.n) { k -> if (e.use[k] && ls[k].ok) (if (k in here) 1.0 else 0.0) else NA }), e.near(S.LIFE)) ?: continue; ps += q.p
            val ea = a.effect.orNull() ?: 0.0; val eb = b.effect.orNull() ?: 0.0
            val extra = if (ef >= 0) ef - max(0.0, max(ea, eb)) else min(0.0, min(ea, eb)) - ef
            if (abs(ef) < 3 || extra < 1.5) continue
            val m = avg(on.map { ls[it] }); val rest = (tot - m * on.size) / (nn - on.size); val top = on.count { if (ef >= 0) ls[it] >= q3 else ls[it] <= q1 } * 10.0 / on.size
            add(Law("When ${a.text} and ${b.text}, your Life Score averages ${Fmt.n0(m)}, against ${Fmt.n0(rest)} on other days. ${top.roundToInt()} in 10 of these days are among your ${if (ef >= 0) "best" else "worst"} quarter. Alone, neither factor moves it by more than ${Fmt.n0(max(abs(ea), abs(eb)))} points.",
                abs(ef), on.size, if (ef >= 0) "Winning" else "Danger", Fmt.signed(ef), good = if (ef >= 0) 1 else -1, about = listOf(S.LIFE), test = q) to ef)
        } }
        val c = cutoff(ps); found.filter { it.first.test!!.p <= c }
    }
    val winning by lazy { pairsAll.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }.take(8) }
    val danger by lazy { pairsAll.filter { it.second < 0 }.sortedBy { it.second }.map { it.first }.take(8) }

    // ---------- mood stability ----------
    val stability: List<Stability> by lazy {
        fun row(l: String, r: IntRange): Stability {
            val c = r.filter { it >= 0 }.map { e.moodChg[it] }.valid(); val m = r.filter { it >= 0 }.map { e[S.MOOD][it] }.valid(); val a = if (c.size < 5) NA else avg(c)
            return Stability(l, a, if (m.size < 5) NA else sd(m), c.maxOrNull() ?: NA, if (c.isEmpty()) NA else c.count { it <= 1 }.toDouble() / c.size, if (!a.ok) "Not enough data" else if (a <= .75) "Very steady" else if (a <= 1.25) "Steady" else if (a <= 2) "Up and down" else "Big swings")
        }
        listOf(row("Last 30 days", e.ti - 29..e.ti), row("The 30 days before", e.ti - 59..e.ti - 30), row("All days", 0..e.ti))
    }
    /** What goes with a steadier mood: average mood change on days with a condition against other days. */
    val steadier: List<Law> by lazy {
        val c = listOf<Pair<String, (Int) -> Double>>(
            "nights in your sleep range" to { i -> e.subDur[i].let { if (it.ok) (if (it >= 100) 1.0 else 0.0) else NA } }, "an on-time bedtime" to { i -> e.subBed[i].let { if (it.ok) (if (it >= 100) 1.0 else 0.0) else NA } },
            "a workout or earned rest day" to { i -> e[S.WORKOUT][i] }, "your step goal met" to { i -> e[M.STEPS][i].let { if (it.ok) (if (it >= 100) 1.0 else 0.0) else NA } },
            "partner time" to { i -> e[S.PARTNER][i] }, "sociability of 7 or higher" to { i -> e[S.SOCIAL][i].let { if (it.ok) (if (it >= 7) 1.0 else 0.0) else NA } },
            "screen time under your limit" to { i -> e[M.SCREEN][i].let { if (it.ok) (if (it >= 100) 1.0 else 0.0) else NA } }, "the addiction counter at 0" to { i -> e[S.COUNTER][i].let { if (it.ok) (if (it == 0.0) 1.0 else 0.0) else NA } },
            "80% or more of your habits done" to { i -> e[S.HABITC][i].let { if (it.ok) (if (it >= 80) 1.0 else 0.0) else NA } })
        val ps = ArrayList<Double>(); val mood = e.calm(DoubleArray(e.n) { if (e.use[it]) e.moodChg[it] else NA })
        c.mapNotNull { (t, f) -> val on = ArrayList<Double>(); val off = ArrayList<Double>(); for (i in 0 until e.n) if (e.use[i] && e.moodChg[i].ok) { val x = f(i); if (x.ok) (if (x == 1.0) on else off).add(e.moodChg[i]) }
            val q = linkOf(e.calm(DoubleArray(e.n) { if (mood[it].ok) f(it) else NA }), mood)?.takeIf { it.n >= lawN }; if (q != null) ps += q.p
            if (on.size < 5 || off.size < 5 || q == null) null else { val diff = avg(on) - avg(off)
                Law("On days with $t, your mood moves ${Fmt.n1(avg(on))} points from the day before, against ${Fmt.n1(avg(off))} on other days.", abs(diff), on.size + off.size, if (abs(diff) < .1) "No difference" else if (diff < 0) "Steadier" else "Less steady", Fmt.signed(diff), good = if (abs(diff) < .1) 0 else if (diff < 0) 1 else -1, about = listOf(S.MOOD)) to q } }.real(ps).sortedByDescending { it.strength }
    }

    /** The strongest three laws of any kind for the dashboard. */
    val topLaws: List<Law> by lazy { (sameDay + nextDay).filter { it.strength >= lawR }.sortedByDescending { it.strength }.take(3) }
    /** The strongest law that would not have passed a week ago. */
    val newLaw: Law? by lazy { val end = e.ti - 7; if (end < lawN) sameDay.firstOrNull { it.strength >= lawR } else sameDay.firstOrNull { l -> l.strength >= lawR && l.about.let { (x, y) -> fun cut(s: S) = e.near(s).copyOf(end + 1)
        val q = linkOf(cut(x), cut(y)); q == null || q.n < lawN || q.p > bar } } }
}

fun Fmt.signed2(v: Double): String = if (!v.isFinite()) "–" else String.format(java.util.Locale.US, "%+.2f", v).zero()

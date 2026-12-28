package com.lifetracker.app.engine

import kotlin.math.*

data class Alert(val no: Int, val name: String, val level: Int, val rule: String, val detail: String?) { val on get() = detail != null }
data class EventRow(val ev: Event, val status: String, val length: Int?, val before: Double, val during: Double, val after: Double, val change: Double, val bounce: String, val usual: Double,
                    val base: Double, val exp: Double, val effect: Double, val verdict: String)
data class LadderRow(val g: GoalDef, val current: Double, val met: Double, val suggestion: Double?)

/** Events, alerts, goal ladder and records. */
class Watch(val e: Engine, val ins: Insights, val fc: Forecasts, val money: Money, val plan: Plan = Plan(money)) {
    private val d = e.data; private val t = e.today; private val ti = e.ti; private val li = e.li

    // ---------- events ----------
    val events: List<EventRow> by lazy {
        fun mean(s: S, a: Int, b: Int) = avg((max(a, e.first)..min(b, t)).map { e.idx(it) }.filter { e.logged[it] }.map { e[s][it] })
        val raw = d.events.sortedByDescending { it.start }.map { v ->
            val end = v.end ?: Int.MAX_VALUE; val st = if (v.start > t) "Upcoming" else if (end >= t) "Active" else "Ended"; val len = if (v.start > t) v.end?.let { it - v.start + 1 } else min(end, t) - v.start + 1
            val b = mean(S.LIFE, v.start - 14, v.start - 1); val u = if (v.start > t) NA else mean(S.LIFE, v.start, min(end, t)); val af = if (st == "Ended") mean(S.LIFE, end + 1, end + 14) else NA
            val bounce = if (st != "Ended" || !b.ok) "" else ((end + 1)..t).firstOrNull { it >= e.first && e.ls7[e.idx(it)].let { q -> q.ok && q >= b } }?.let { "${it - end} days" } ?: "not yet"
            val m = S.entries.firstOrNull { it.name == v.metric }; val x = v.experiment && m != null; val base = if (x) mean(m!!, v.start - 14, v.start - 1) else NA; val ex = if (x && v.start <= t) mean(m!!, v.start, min(end, t)) else NA; val ef = ex - base
            val verdict = if (!v.experiment) "" else if (v.start > t) "Not started" else if ((len ?: 0) < 14) "Running: day $len of 14" else if (!ef.ok) "Not enough data" else if (abs(ef) < .25 * sd(e[m!!].asIterable())) "No clear effect" else if (m.dir == 0) "Changed by ${Fmt.signed(ef)}" else if (ef * m.dir > 0) "Helped" else "Made it worse"
            EventRow(v, st, len, b, u, af, u - b, bounce, NA, base, ex, ef, verdict) }
        raw.map { r -> r.copy(usual = avg(raw.filter { it.ev.type == r.ev.type && it.status == "Ended" }.map { it.change })) }
    }

    // ---------- goal ladder ----------
    val ladder: List<LadderRow> by lazy {
        listOf(G.STEPS to M.STEPS, G.EXER to M.EXER, G.WATER to M.WATER, G.SCHOOL to M.STUDY, G.OUTSIDE to M.STUDY, G.FOCUS to M.FOCUS).mapNotNull { (k, m) ->
            val v = e.last(e[m], 30).valid(); if (v.size < 20) return@mapNotNull null; val met = v.count { it >= 99.9 }.toDouble() / v.size; val cur = d.goal(k, t) ?: return@mapNotNull null
            val step = when (k) { G.STEPS -> 500.0; G.WATER -> 100.0; G.FOCUS -> 5.0; else -> .25 }
            val up = ceil(cur * 1.1 / step - 1e-9) * step; LadderRow(GOALS.first { it.key == k }, cur, met, if (met >= d.num("a_ladder")) (if (k == G.FOCUS) min(100.0, up) else up).takeIf { it > cur } else null) }
    }
    /** Pace and expected date for the run and weight goals. */
    val runPace: String? by lazy { val g = d.goal(G.RUN, t)?.takeIf { it > 0 } ?: return@lazy null; val dt = t.date(); val km = e.kmMtd[ti]; val pace = km / dt.dayOfMonth * dt.lengthOfMonth(); val need = max(0.0, g - km) / max(1, dt.lengthOfMonth() - dt.dayOfMonth + 1)
        if (km >= g) "Reached: ${Fmt.n1(km)} km this month." else "${Fmt.n1(km)} of ${Fmt.n0(g)} km. At this pace: ${Fmt.n0(pace)} km by month end. Needed: ${Fmt.n1(need)} km a day." }
    val weightPace: String? by lazy { weightText() }
    private fun weightText(): String? { val g = d.goal(G.WEIGHT, t) ?: return null; val w = e.lastWeight[ti]; if (!w.ok) return "Log your weight to see the pace."; if (abs(w - g) <= .5) return "At goal: ${Fmt.n1(w)} kg."
        val sl = weightSlope(); return if (sl == null) "Needs 5 weigh-ins in 30 days for a pace." else if (sign(sl) != sign(g - w) || abs(sl) < 1e-4) "Moving away from the goal (${Fmt.signed2(sl * 7)} kg a week)." else {
            val n = (g - w) / sl; fun dd(k: Double) = if (n / k > 1500) "over 4 years" else Fmt.date(t + (n / k).toInt())
 "${Fmt.signed2(sl * 7)} kg a week. Goal around ${dd(1.0)} (best ${dd(1.25)}, worst ${dd(.75)})." } }
    private fun weightSlope(): Double? { val v = e.last(e[S.WEIGHT], 30); if (v.valid().size < 5) return null; return slope(v.indices.map { it.toDouble() }, v)?.first }

    // ---------- 24 alerts ----------
    val alerts: List<Alert> by lazy {
        val k = d.num("a_run").toInt()
        fun seq(a: DoubleArray, n: Int) = if (li - n + 1 < 0) emptyList() else (li - n + 1..li).map { a[it] }
        fun allRun(a: DoubleArray, f: (Double) -> Boolean) = seq(a, k).let { it.size == k && it.all { v -> v.ok && f(v) } }
        fun falling(s: S): Boolean { val v = seq(e[s], k + 1); return v.size == k + 1 && v.all { it.ok } && (1..k).all { if (s == S.SCREEN) v[it] > v[it - 1] else v[it] < v[it - 1] } }
        fun list(p: String, l: List<String>) = if (l.isEmpty()) null else p + l.joinToString(", ")
        val scores = listOf(S.LIFE) + e.cats.map { S.of(it) }
        fun cl(s: S) = if (s == S.LIFE) "Life Score" else s.cat!!.label
        buildList {
            fun a(name: String, lv: Int, rule: String, f: () -> String?) { add(Alert(size + 1, name, lv, rule, f())) }
            a("Early warning", 2, "Sleep, mood, sociability, productivity or screen time gets worse $k days in a row") { list("Slipping for $k days: ", listOf(S.SLEEP to "Sleep", S.MOOD to "Mood", S.SOCIAL to "Sociability", S.PROD to "Productivity", S.SCREEN to "Screen time").filter { it.first.cat in e.cats && falling(it.first) }.map { it.second }) }
            a("Risk radar", 1, "A category's chance of a red day tomorrow passes ${Fmt.pct(d.num("a_risk"))}") { list("Likely red tomorrow: ", fc.risks.filter { (it.s.cat == null || it.s.cat in e.cats) && it.pRed.ok && it.pRed >= d.num("a_risk") }.map { cl(it.s) }) }
            a("Red run", 1, "Any metric stays in red $k days in a row") { list("In red for $k days: ", M.entries.filter { m -> m.cat in e.cats && allRun(e[m]) { it < d.num("a_red") } }.map { it.label }) }
            a("Sleep debt", 1, "Sleep under goal $k nights in a row, or more than ${Fmt.trim(d.num("a_debt"))} h short over 7 nights") { val s = seq(e.sleepDebt, min(7, li + 1)).valid().sum(); if (allRun(e.sleepDebt) { it > 0 } || s > d.num("a_debt")) "Short by ${Fmt.n1(s)} h over the last 7 nights" else null }
            a("Late nights", 2, "Bedtime after 00:00 on $k nights in a row") { if (allRun(e[S.BED]) { it > 24 }) "Bedtime after midnight $k nights in a row" else null }
            a("Screen spike", 2, "Total screen time ${Fmt.pct(d.num("a_screen"))} above its 30-day average") { val b = (max(0, li - 30) until li).map { e[S.SCREEN][it] }.valid(); val v = e[S.SCREEN][li]; if (v.ok && b.size >= 7 && v > (1 + d.num("a_screen")) * avg(b)) "Screen time ${Fmt.n1(v)} h against a usual ${Fmt.n1(avg(b))} h" else null }
            a("Addiction counter", 1, "Counter at 2 or more for $k days in a row") { if (allRun(e[S.COUNTER]) { it >= 2 }) "Counter at 2 or more for $k days" else null }
            a("Balance alert", 2, "One category ${Fmt.n0(d.num("a_balance"))}+ points under the others for 7 days") { list("Lagging behind: ", e.cats.filter { c -> val v = seq(e[S.of(c)], min(7, li + 1)).valid(); val o = e.cats.filter { it != c }.flatMap { seq(e[S.of(it)], min(7, li + 1)) }.valid(); v.size >= 5 && o.isNotEmpty() && avg(v) < avg(o) - d.num("a_balance") }.map { it.label }) }
            a("Goal off pace", 2, "Run distance or weight is behind the pace needed") { val dt = t.date(); val g = d.goal(G.RUN, t) ?: 0.0; val w = d.goal(G.WEIGHT, t); val lw = e.lastWeight[ti]; val sl = weightSlope()
                val r = if (g > 0 && e.kmMtd[ti] < .9 * g * dt.dayOfMonth / dt.lengthOfMonth()) "Run: ${Fmt.n1(e.kmMtd[ti])} km so far this month. " else ""; val q = if (w != null && lw.ok && sl != null && abs(lw - w) > .5 && sign(sl) != sign(w - lw)) "Weight is moving away from ${Fmt.n1(w)} kg." else ""; (r + q).trim().ifEmpty { null } }
            a("Streak at risk", 1, "Today is still empty") { if (!e.logged[ti] && ti > 0 && e[Streak.LOG][ti - 1] > 0) "Log today to keep your ${e[Streak.LOG][ti - 1]}-day logging streak" else null }
            a("Missing days", 2, "Any day in the last 7 is blank") { val f = e.logged.indexOfFirst { it }; val m = if (f < 0) 0 else (max(f, ti - 7) until ti).count { !e.logged[it] }; if (m > 0) "$m blank ${if (m == 1) "day" else "days"} in the last 7" else null }
            a("Event coming", 2, "An event starts within ${Fmt.n0(d.num("a_event"))} days") { events.filter { it.ev.start > t && it.ev.start - t <= d.num("a_event") }.minByOrNull { it.ev.start }?.let { "${it.ev.name.ifBlank { it.ev.type }} starts ${Fmt.wdm(it.ev.start)}" + if (it.usual.ok) "; usual effect ${Fmt.signed(it.usual)}" else "" } }
            a("Weekday trap", 2, "Tomorrow is your weekday with the lowest Life Score") { val w = e.weekdayMeans[0]; if (w.count { it.ok } >= 5 && w.indices.filter { w[it].ok }.minBy { w[it] } + 1 == Fmt.wd(t + 1)) "Tomorrow is usually your lowest day (${Fmt.n0(w.filter { it.ok }.min())})" else null }
            a("Data checker", 1, "A likely typo, or macros and calories differ by more than 10%") { val c = d.days[t]?.let { Engine.checks(it, if (ti > 0) e.lastWeight[ti - 1] else NA) } ?: emptyList(); if (c.isEmpty()) null else "Check today: " + c.joinToString("; ") }
            a("New personal record", 3, "A best day for the Life Score or a category") { list("Best day ever: ", scores.filter { s -> val u = e.used(e[s]); e[s].count { it.ok } >= 14 && e[s][li].ok && u.isNotEmpty() && e[s][li] >= u.maxOf { e[s][it] } }.map { cl(it) }) }
            a("Streak milestone", 3, "A streak reaches 7, 30, 66, 100 or 365 days") { list("Milestone: ", Streak.entries.filter { e[it][li] in listOf(7, 30, 66, 100, 365) }.map { "${it.ms} (${e[it][li]})" }) }
            a("New personal law", 3, "A link reaches r of ${d.num("a_lawr")} or more with ${Fmt.n0(d.num("a_lawn"))} days of data") { ins.newLaw?.text }
            a("Goal ladder", 3, "A goal was met on ${Fmt.pct(d.num("a_ladder"))} of days for a month, so it can be raised") { list("Ready to raise: ", ladder.filter { it.suggestion != null }.map { it.g.label }) }
            a("Budget almost used", 2, "80% of a budget is gone well before the month is") { val s = money.dom.toDouble() / money.dim; if (s >= .8) null else money.budgets.filter { it.budget > 0 && it.used >= .8 && it.spent <= it.budget }.maxByOrNull { it.used }?.let { "${it.cat}: ${Fmt.pct(it.used)} used, ${Fmt.n0(it.left)} lei left for ${money.daysLeft + 1} days" } }
            val over = money.budgets.filter { it.status == "Over budget" }; val early = money.budgets.filter { it.status == "Runs out early" }
            a("Over budget", 1, "A category's spending this month passes its budget") { if (over.isEmpty()) null else "Over budget: ${over[0].cat}" + if (over.size > 1) " and ${over.size - 1} more" else "" }
            a("Budget runway", 2, "The month-end forecast says a budget will run out early") { if (early.isEmpty()) null else early.take(2).joinToString(", ") { "${it.cat} runs out around ${Fmt.dm(it.runsOut!!)}" } + if (early.size > 2) " and ${early.size - 2} more" else "" }
            a("Impulse spike", 2, "Impulse spending over 7 days is ${Fmt.pct(d.num("a_impulse"))} above its 30-day average") { val v = e.imp7[ti]; if (v > 0 && v > (1 + d.num("a_impulse")) * e.last(e[S.IMPULSE], 30).valid().sum() / 30 * 7) "Impulse spending ${Fmt.n0(v)} lei in 7 days" else null }
            a("Worth-it check", 2, "Yesterday's purchases still have no worth-it answer") { val c = money.exp.count { it.date == t - 1 && it.worth == null }; if (c > 0) "$c ${if (c == 1) "purchase" else "purchases"} from yesterday to rate" else null }
            a("Savings pot reached", 3, "A savings pot reaches its target") { list("At target: ", money.pots.filter { it.pot.target != null && it.saved >= it.pot.target }.map { it.pot.name }) }
            a("Subscription renewal", 2, "A subscription renews within ${Fmt.n0(d.num("a_sub"))} days") { val s = money.subs.filter { it.next != null && it.next - t <= d.num("a_sub") }; if (s.isEmpty()) null else "${s[0].sub.name} ${s[0].status.replaceFirstChar { it.lowercase() }.let { if (it.startsWith("in ")) "renews $it" else it }} (${Fmt.n0(s[0].sub.amount)} lei)" + if (s.size > 1) ", and ${s.size - 1} more soon" else "" }
            a("Low balance ahead", 1, "The balance is heading below zero in the next two weeks") { plan.dry?.takeIf { it - t <= 14 }?.let { if (it == t) "Your card and cash are below zero" else "Bills and usual spending take you below zero around ${Fmt.dm(it)}" } }
            a("Free trial ending", 1, "A free trial turns into a payment within 3 days") { plan.trials.firstOrNull { it.sub.trial!! - t <= 3 }?.let { "${it.sub.name} starts charging ${Fmt.trim(it.sub.amount)} lei ${when (val n = it.sub.trial!! - t) { 0 -> "today"; 1 -> "tomorrow"; else -> "in $n days" }}" } }
            a("Unused subscription", 2, "Nothing marked as used for six weeks") { plan.idles.firstOrNull()?.let { "${it.name} costs ${Fmt.n0(plan.yearly(it))} lei a year and was last used ${t - it.used.max()} days ago" } }
        }.filter { d.counterOn || it.name != "Addiction counter" }
    }
    val open by lazy { alerts.filter { it.on }.sortedWith(compareBy({ it.level }, { it.no })) }

    // ---------- records and goals met ----------
    val records: List<Rec> by lazy {
        val u = e.used(e[S.LIFE]); fun <T> r(l: String, v: String, x: String) = Rec(l, v, x)
        val bd = u.maxByOrNull { e[S.LIFE][it] }; val w7 = (6 until e.n).filter { i -> (i - 6..i).count { e[S.LIFE][it].ok } >= 5 }.maxByOrNull { e.ls7[it] }; val bm = ins.months.filter { it.days >= 10 && it.avgs[0].ok }.maxByOrNull { it.avgs[0] }
        val sp = e.used(e[S.STEPS]).maxByOrNull { e[S.STEPS][it] }; val st = e.used(e[S.STUDY]).maxByOrNull { e[S.STUDY][it] }; val fn = e.used(e[S.FIN]).maxByOrNull { e[S.FIN][it] }
        listOf(Rec("Best day", bd?.let { Fmt.n0(e[S.LIFE][it]) } ?: "–", bd?.let { Fmt.date(e.date(it)) } ?: ""), Rec("Best 7-day average", w7?.let { Fmt.n1(e.ls7[it]) } ?: "–", w7?.let { "up to " + Fmt.dm(e.date(it)) } ?: ""),
            Rec("Best month", bm?.let { Fmt.n1(it.avgs[0]) } ?: "–", bm?.label ?: "needs 10 logged days"), Rec("Longest logging streak", "${e.streakBest(Streak.LOG)} days", ""), Rec("Longest workout streak", "${e.streakBest(Streak.WORKOUT)} days", ""),
            Rec("Most steps", sp?.let { Fmt.n0(e[S.STEPS][it]) } ?: "–", sp?.let { Fmt.date(e.date(it)) } ?: ""), Rec("Most study", st?.let { Fmt.dur(e[S.STUDY][it]) } ?: "–", st?.let { Fmt.date(e.date(it)) } ?: ""), Rec("Best Finance score", fn?.let { Fmt.n0(e[S.FIN][it]) } ?: "–", fn?.let { Fmt.date(e.date(it)) } ?: ""))
    }
    /** Share of the last 30 days each goal was met. */
    val goalsMet: List<Triple<String, Cat, Double>> by lazy {
        fun f(l: String, c: Cat, a: DoubleArray, t: Double) = Triple(l, c, e.last(a, 30).valid().let { v -> if (v.isEmpty()) NA else v.count { it >= t - 1e-9 }.toDouble() / v.size })
        listOf(f("Sleep in range", Cat.HEALTH, e.subDur, 100.0), f("Bedtime", Cat.HEALTH, e.subBed, 100.0), f("Wake time", Cat.HEALTH, e.subWake, 100.0), f("Workout or rest day", Cat.HEALTH, e[M.WORKOUT], 100.0), f("Steps", Cat.HEALTH, e[M.STEPS], 100.0), f("Exercise", Cat.HEALTH, e[M.EXER], 100.0),
            f("Calories", Cat.NUTR, e[M.KCAL], 100.0), f("Protein", Cat.NUTR, e[M.PROTEIN], 100.0), f("Water", Cat.NUTR, e[M.WATER], 100.0), f("Study", Cat.PROD, e[M.STUDY], 100.0), f("Focus", Cat.PROD, e[M.FOCUS], 100.0), f("Productivity goal", Cat.PROD, e[M.PROD], 85.0),
            f("Mood goal", Cat.MOOD, e[M.MOOD], 85.0), f("Sociability goal", Cat.MOOD, e[M.SOCIAL], 85.0), f("Screen under limit", Cat.SCREEN, e[M.SCREEN], 100.0), f("Counter at 0", Cat.SCREEN, e[M.COUNTER], 100.0), f("All habits", Cat.HABITS, e[M.HABITS], 100.0)).filter { it.third.ok }
    }
}

/** One immutable snapshot of data and everything calculated from it. */
class Snap(val data: AppData, val today: Int) {
    val e = Engine(data, today); val ins = Insights(e); val fc = Forecasts(e); val money = Money(e); val plan = Plan(money); val w = Watch(e, ins, fc, money, plan)
    /** The same numbers in plain words. */
    val say = Briefs(this)
    /** Achievements earned but not handed out yet. */
    val wins by lazy { wins(this) }
}

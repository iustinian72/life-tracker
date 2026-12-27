// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

/** Who you were in a period. icon is a word that picks a symbol. */
data class Persona(val name: String, val text: String, val icon: String, val cat: Cat)
data class Move(val cat: Cat, val before: Double, val after: Double) { val diff get() = after - before }
data class HabitRow(val name: String, val done: Int, val days: Int, val streak: Int) { val rate get() = if (days == 0) NA else done.toDouble() / days }

/** One week, month or year, counted from the same engine as every other screen. Practice days before the start are not part of it. */
class Recap(val sn: Snap, from: Int, to: Int) {
    val e = sn.e; val from = max(from, e.first); val to = min(to, e.today); val days = to - from + 1
    val ix = (e.idx(this.from)..e.idx(this.to)).filter { it in 0 until e.n }; val cats = e.cats
    fun vals(a: DoubleArray) = ix.map { a[it] }.valid(); fun vals(s: S) = vals(e[s]); fun has(s: S, k: Int = 1) = vals(s).size >= k
    fun sum(s: S) = vals(s).sum(); fun mean(s: S) = avg(vals(s))
    fun on(c: Cat) = c in cats
    val logged = ix.count { e.logged[it] }
    fun top(s: S, high: Boolean = true) = ix.filter { e[s][it].ok }.let { l -> if (high) l.maxByOrNull { e[s][it] } else l.minByOrNull { e[s][it] } }
    val best = top(S.LIFE); val life = mean(S.LIFE)
    /** Average per calendar month: month start, value, days. */
    fun months(s: S): List<Triple<Int, Double, Int>> = ix.groupBy { e.date(it).date().withDayOfMonth(1).ep() }.inOrder().map { (m, l) -> l.filter { e[s][it].ok }.let { Triple(m, avg(it.map { i -> e[s][i] }), it.size) } }
    val bestMonth = months(S.LIFE).filter { it.second.ok && it.third >= 5 }.maxByOrNull { it.second }
    fun weekday(s: S) = (1..7).map { w -> avg(ix.filter { e.wd[it] == w && e[s][it].ok }.map { e[s][it] }) }
    val bestCat = cats.filter { has(S.of(it)) }.maxByOrNull { mean(S.of(it)) }; val lowCat = cats.filter { has(S.of(it)) }.minByOrNull { mean(S.of(it)) }.takeIf { it != bestCat }
    /** Longest run inside the period, never counting days before it. */
    fun run(a: IntArray) = ix.maxOfOrNull { min(a[it], it - ix.first() + 1) } ?: 0
    val streaks = Streak.entries.filter { s -> STREAK_CAT[s]?.let { it in cats } != false }.map { it to run(e[it]) }.filter { it.second >= 2 }.sortedByDescending { it.second }
    val habits = if (!on(Cat.HABITS)) emptyList() else (0 until HABIT_SLOTS).flatMap { h -> ix.filter { e.habitNames[h][it].isNotBlank() && e.logged[it] }.groupBy { e.habitNames[h][it] }.map { (n, l) -> HabitRow(n, l.count { e.habitDone[h][it] }, l.size, run(e.habitStreak[h])) } }.filter { it.done > 0 }.sortedByDescending { it.done }
    val cleanDays = ix.count { e[S.COUNTER][it] == 0.0 }; val noSpend = ix.count { e.nospend[it] == 1.0 }; val workouts = ix.count { e.trained[it] }
    val txs = if (!on(Cat.FIN)) emptyList() else e.data.txs.filter { it.date in this.from..this.to }; val spends = txs.filter { it.type == "Expense" }
    val topSpend = spends.groupBy { it.category }.mapValues { (_, l) -> l.sumOf { it.amount } }.maxByOrNull { it.value }; val joy = spends.filter { (it.joy ?: 0) >= 4 }.maxWithOrNull(compareBy({ it.joy!! }, { -it.amount }))
    val notes = ix.map { e.date(it) }.filter { !e.data.days[it]?.note.isNullOrBlank() }; val partnerDays = ix.count { e[S.PARTNER][it] == 1.0 }
    /** Category averages against an earlier stretch. */
    fun against(o: Recap) = cats.map { Move(it, o.mean(S.of(it)), mean(S.of(it))) }.filter { it.before.ok && it.after.ok }.sortedByDescending { it.diff }
    /** First half against second half. */
    val halves: List<Move> by lazy { val mid = ix.size / 2; if (ix.size < 28) emptyList() else cats.map { c -> val a = e[S.of(c)]; Move(c, avg(ix.take(mid).map { a[it] }.valid()), avg(ix.drop(mid).map { a[it] }.valid())) }.filter { it.before.ok && it.after.ok }.sortedByDescending { it.diff } }
    val law: String? by lazy { sn.say.helps.firstOrNull()?.first }

    // things people can picture
    val km get() = sum(S.STEPS) * STEP_M / 1000; val marathons get() = km / 42.195; val sleepDays get() = sum(S.SLEEP) / 24; val screenDays get() = sum(S.SCREEN) / 24; val studyDays get() = sum(S.STUDY) / 24; val tubs get() = sum(S.WATER) / 1000 / TUB_L

    /** The pattern that stands out most, by how far it sits past its own bar. */
    val persona: Persona by lazy { val c = ArrayList<Pair<Double, Persona>>(); fun g(k: String) = e.data.goal(k, this.to) ?: NA
        fun add(x: Double, cat: Cat, n: String, t: String, i: String) { if (x.ok && on(cat)) c += x to Persona(n, t, i, cat) }; val least = max(3, days / 10); fun m(s: S) = if (has(s, least)) mean(s) else NA
        m(S.BED).let { if (it.ok) { add((it - 24.5) / 1.5, Cat.HEALTH, "The Night Owl", "Your days end when others are asleep. Around ${Fmt.clock(it)}, to be exact.", "late nights") } }; m(S.WAKE).let { if (it.ok) add((6.75 - it) / 1.0, Cat.HEALTH, "The Early Bird", "Up around ${Fmt.clock(it)}. The morning is yours.", "wake") }
        m(S.STEPS).let { if (it.ok) add((it / g(G.STEPS) - 1) * 3, Cat.HEALTH, "The Explorer", "${Fmt.n0(it)} steps on an average day. You don't sit still.", "steps") }; add((workouts.toDouble() / max(1, logged) - .4) * 3, Cat.HEALTH, "The Athlete", "You trained on ${Fmt.pct(workouts.toDouble() / max(1, logged))} of your days.", "workout")
        m(S.STUDY).let { if (it.ok) { val t = listOf(g(G.SCHOOL), g(G.OUTSIDE)).valid().sum(); add(if (t > 0) (it / t - .9) * 3 else (it - 5) / 3, Cat.PROD, "The Scholar", "${Fmt.dur(it)} of study a day. That adds up.", "study") } }; m(S.FOCUS).let { if (it.ok) add((it - 82) / 15, Cat.PROD, "The Laser", "${Fmt.n0(it)}% focus on average. Distractions had a hard time.", "focus") }
        m(S.MOOD).let { if (it.ok) add((it - 7.3) / 1.5, Cat.MOOD, "The Sunshine", "A mood of ${Fmt.n1(it)} on average. People notice that.", "mood") }; m(S.SOCIAL).let { if (it.ok) add((it - 7) / 1.5, Cat.MOOD, "The Social Butterfly", "Your days are full of people.", "sociability") }
        m(S.SCREEN).let { if (it.ok) add((.75 - it / listOf(g(G.PC), g(G.PHONE)).valid().sum()) * 3, Cat.SCREEN, "The Unplugged", "Well under your screen limit. Real life won.", "counter") }; m(S.HABITN).let { if (it.ok) add((it - .75) * 4, Cat.HABITS, "The Machine", "${Fmt.pct(it)} of your habits done, day after day.", "habit") }
        if (sum(S.INCOME) > 0) add((sum(S.SAVED) / sum(S.INCOME) - .25) * 3, Cat.FIN, "The Squirrel", "You put away ${Fmt.pct(sum(S.SAVED) / sum(S.INCOME))} of what came in.", "saving")
        c.filter { it.first > 0 }.maxByOrNull { it.first }?.second ?: Persona("The All-Rounder", "No single thing runs your life. You keep all the lines moving.", "balance", bestCat ?: cats.first()) }

    /** What you guessed for each category before the year began, next to what happened. */
    val guesses: List<Triple<Cat, Double, Double>> get() = cats.mapNotNull { c -> e.data.nums["guess_" + c.name]?.let { g -> mean(S.of(c)).takeIf { it.ok }?.let { Triple(c, g, it) } } }

    companion object { const val STEP_M = .75; const val TUB_L = 150.0
        val STREAK_CAT = mapOf(Streak.SLEEP to Cat.HEALTH, Streak.BED to Cat.HEALTH, Streak.WORKOUT to Cat.HEALTH, Streak.STEPS to Cat.HEALTH, Streak.EXER to Cat.HEALTH, Streak.KCAL to Cat.NUTR, Streak.PROTEIN to Cat.NUTR, Streak.WATER to Cat.NUTR, Streak.STUDY to Cat.PROD, Streak.FOCUS to Cat.PROD, Streak.PROD to Cat.PROD, Streak.MOOD to Cat.MOOD, Streak.SOCIAL to Cat.MOOD, Streak.SCREEN to Cat.SCREEN, Streak.COUNTER to Cat.SCREEN, Streak.NOSPEND to Cat.FIN)
        fun year(sn: Snap, y: Int) = Recap(sn, day(y, 1, 1), day(y, 12, 31))
        fun month(sn: Snap, start: Int) = start.date().withDayOfMonth(1).let { Recap(sn, it.ep(), it.plusMonths(1).ep() - 1) }
        fun week(sn: Snap, monday: Int) = Recap(sn, monday, monday + 6) } }

/** Finished periods with enough days, newest first. In sample data the running year counts too, so there is something to look at. */
class RecapList(val sn: Snap, val demo: Boolean) { private val e = sn.e; private val days = (0 until e.n).filter { e.logged[it] }.map { e.date(it) }; val today = e.today
    val years: List<Int> = days.groupBy { it.date().year }.filter { (y, l) -> l.size >= MIN_YEAR && (demo || y >= 2027 && y < today.date().year) }.keys.sortedDescending()
    val months: List<Int> = days.groupBy { it.date().withDayOfMonth(1).ep() }.filter { (m, l) -> l.size >= MIN_MONTH && m.date().plusMonths(1).ep() <= today }.keys.sortedDescending()
    val weeks: List<Int> = days.groupBy { it - Fmt.wd(it) + 1 }.filter { (w, l) -> l.size >= MIN_WEEK && w + 7 <= today }.keys.sortedDescending()
    /** The year shown on Home from 1 to 15 January. Never before January 2028, because 2027 is the first year with data. */
    val onHome: Int? = today.date().let { d -> (d.year - 1).takeIf { d.monthValue == 1 && d.dayOfMonth <= 15 && it >= 2027 && it in years } } }

package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Levels, worked out from your days with a handful of formulas. Nothing is stored: the same days always give the same level, on the phone and on the computer,
 * and nothing can get lost. Everything the pages show about levels comes from here, the formulas themselves included.
 */
object Xp {
    /** What a logged day is worth by itself, what a perfect one adds, and how strongly good days count more than half-good ones. */
    const val LOG = 12.0; const val SHINE = 18.0; const val POWER = 1.5
    /** A long run is worth up to half as much again. After [LONG] days about two thirds of that are reached. */
    const val EXTRA = .5; const val LONG = 30.0
    fun base(score: Double): Double = LOG + if (score.ok) SHINE * (score.coerceIn(0.0, 100.0) / 100).pow(POWER) else 0.0
    fun boost(run: Int): Double = 1 + EXTRA * (1 - exp(-max(0, run - 1) / LONG))
    fun day(score: Double, run: Int): Int = (base(score) * boost(run)).roundToInt()
    /** Points level [l] begins at. */ fun start(l: Int): Int = if (l <= 1) 0 else (5 * (l - 1.0).pow(1.8)).roundToInt() * 10
    /** The same for a single skill, which only grows with its own category. */ fun skill(score: Double): Double = if (score.ok) 10 * (score.coerceIn(0.0, 100.0) / 100).pow(POWER) else 0.0
    fun skillStart(l: Int): Int = if (l <= 1) 0 else (20 * (l - 1.0).pow(1.6)).roundToInt()
    fun level(xp: Int, start: (Int) -> Int): Int { var a = 1; var b = 999; while (a < b) { val m = (a + b + 1) / 2; if (xp >= start(m)) a = m else b = m - 1 }; return a }
}
/** The material of a level: two colours, and the level it begins at. */
enum class Tier(val label: String, val from: Int, val a: Long, val b: Long) { PAPER("Paper", 1, 0xFF8A97A6, 0xFFC9D2DC), CLAY("Clay", 3, 0xFF7A4636, 0xFFD79A84), COPPER("Copper", 5, 0xFF9A4F2B, 0xFFE59A6B), BRONZE("Bronze", 10, 0xFF7A5120, 0xFFD9A45B), IRON("Iron", 14, 0xFF3C444D, 0xFFA9B4BF), SILVER("Silver", 18, 0xFF5E6E80, 0xFFDCE6F0), GOLD("Gold", 26, 0xFF9A6A00, 0xFFFFD75E), AMBER("Amber", 30, 0xFF8A3B00, 0xFFFFB347), EMERALD("Emerald", 35, 0xFF04603F, 0xFF4BE3A3),
    JADE("Jade", 40, 0xFF0C5C55, 0xFF7FEBD2), SAPPHIRE("Sapphire", 45, 0xFF123C9C, 0xFF6FB1FF), AMETHYST("Amethyst", 50, 0xFF4B1D8C, 0xFFC79BFF), RUBY("Ruby", 56, 0xFF8C0F35, 0xFFFF7A9C), OPAL("Opal", 62, 0xFF6A5C8F, 0xFFFFD9F2), DIAMOND("Diamond", 68, 0xFF2B7F9E, 0xFFC4F6FF), TITANIUM("Titanium", 75, 0xFF2A3B4D, 0xFFB9D8EE), OBSIDIAN("Obsidian", 82, 0xFF17131F, 0xFF8A6BE8), METEORITE("Meteorite", 91, 0xFF2B1A12, 0xFFFF8A4C), AURORA("Aurora", 100, 0xFF5B2BD9, 0xFF36F0C0), NEBULA("Nebula", 115, 0xFF6B1B6E, 0xFFFF8AD8), PULSAR("Pulsar", 135, 0xFF0A2E6E, 0xFF7DF3FF), SUPERNOVA("Supernova", 160, 0xFF8C1C00, 0xFFFFE27A), GALAXY("Galaxy", 190, 0xFF1B1464, 0xFFB7A6FF), SINGULARITY("Singularity", 230, 0xFF050507, 0xFFFFFFFF);
    val next get() = entries.getOrNull(ordinal + 1); /** Stones that change colour as they turn. */ val shifts get() = this == AURORA || this == OPAL || this == NEBULA || this == GALAXY; companion object { fun of(l: Int) = entries.last { it.from <= l } } }

/** One category as a skill. [now] is its average over the last 30 days. */
class Skill(val cat: Cat, val xp: Int, val now: Double) { val level = Xp.level(xp, Xp::skillStart); val into get() = xp - Xp.skillStart(level); val size get() = Xp.skillStart(level + 1) - Xp.skillStart(level); val tier get() = Tier.of(level) }

/** Something to do in a week. [met] says whether a day counts. */
class Aim(val id: String, val label: String, val need: Int, val xp: Int, val cat: Cat?, val met: (Engine, Int) -> Boolean)
class Quest(val aim: Aim, val have: Int, /** The day it was reached, as a place in the engine, or -1. */ val at: Int) { val done get() = at >= 0 }
private fun kept(s: Streak): (Engine, Int) -> Boolean = { e, i -> e.logged[i] && e[s][i] > 0 }
val AIMS = listOf(
    Aim("log", "Log every day of the week", 7, 60, null) { e, i -> e.logged[i] }, Aim("target", "Three days at your target", 3, 50, null) { e, i -> e.logged[i] && e[S.LIFE][i] >= e.target(null) },
    Aim("sleep", "Five nights in your sleep range", 5, 50, Cat.HEALTH, kept(Streak.SLEEP)), Aim("bed", "Four evenings in bed on time", 4, 45, Cat.HEALTH, kept(Streak.BED)), Aim("steps", "Four days at your step goal", 4, 45, Cat.HEALTH, kept(Streak.STEPS)), Aim("train", "Train three times", 3, 45, Cat.HEALTH) { e, i -> e.trained[i] },
    Aim("water", "Five days at your water goal", 5, 40, Cat.NUTR, kept(Streak.WATER)), Aim("food", "Three days on target with calories", 3, 45, Cat.NUTR, kept(Streak.KCAL)), Aim("study", "Three days at your study goal", 3, 45, Cat.PROD, kept(Streak.STUDY)), Aim("focus", "Four days at your focus goal", 4, 40, Cat.PROD, kept(Streak.FOCUS)),
    Aim("mood", "Four days at your mood goal", 4, 40, Cat.MOOD, kept(Streak.MOOD)), Aim("screen", "Five days under your screen limit", 5, 50, Cat.SCREEN, kept(Streak.SCREEN)), Aim("habits", "Three days with 80 or more in habits", 3, 45, Cat.HABITS) { e, i -> e.logged[i] && e[S.HABITC][i] >= 80 },
    Aim("spend", "Two days without spending", 2, 40, Cat.FIN, kept(Streak.NOSPEND)), Aim("note", "Write a line on three days", 3, 35, null) { e, i -> !e.data.days[e.date(i)]?.note.isNullOrBlank() })
/** Three a week, the same for everyone with the same categories: one about being there, two from what you track. */
fun aimsOf(monday: Int, cats: Collection<Cat>): List<Aim> { val r = java.util.Random(monday * 7919L); val first = AIMS[r.nextInt(2)]; return listOf(first) + AIMS.drop(2).filter { it.cat == null || it.cat in cats }.sortedBy { it.id }.shuffled(r).take(2) }
/** All three in one week. */ const val SWEEP = 40

/** A formula with your own numbers in it. */
class Formula(val name: String, val rule: String, val now: String, val why: String)

class Levels(val sn: Snap) { private val e = sn.e; private val a = sn.data
    /** Points of each day, from being logged alone, and what the run added. */ val plain = IntArray(e.n); val extra = IntArray(e.n)
    private val quests = IntArray(e.n); private val medals = IntArray(e.n); private val trials = IntArray(e.n); private val wars = IntArray(e.n)
    /** The quests of the week a day lies in. */ fun week(day: Int = sn.today): List<Quest> { val mon = day - (Fmt.wd(day) - 1); return aimsOf(mon, e.cats).map { q -> var n = 0; var at = -1; for (d in mon..mon + 6) { val i = d - e.first; if (i in 0 until e.n && q.met(e, i)) { n++; if (n == q.need) at = i } }; Quest(q, min(n, q.need), at) } }
    init {
        for (i in 0 until e.n) if (e.logged[i]) { val b = Xp.base(e[S.LIFE][i]); plain[i] = b.roundToInt(); extra[i] = Xp.day(e[S.LIFE][i], e[Streak.LOG][i]) - plain[i] }
        var mon = e.first - (Fmt.wd(e.first) - 1); while (mon <= sn.today) { val w = week(mon); w.forEach { if (it.done) quests[it.at] += it.aim.xp }; if (w.isNotEmpty() && w.all { it.done }) quests[w.maxOf { it.at }] += SWEEP; mon += 7 }
        fun at(day: Int) = (day - e.first).coerceIn(0, e.n - 1)
        if (a.featsOn) a.feats.forEach { (k, d) -> feat(k)?.let { medals[at(d)] += worth(it.rarity) } }
        a.trials.filter { a.opened(it) }.forEach { trials[at(a.nums["labopen_${it.id}"]?.toInt()?.takeIf { d -> d in e.first..sn.today } ?: sn.today)] += 80 }
        a.conquests().filter { it.over != null }.forEach { c -> wars[at(c.over!!)] += Campaign(sn, c).worth } }
    val points = Points(listOf("Days logged" to plain.sum(), "Bonus for days in a row" to extra.sum(), "Weekly quests" to quests.sum(), "Experiments finished" to trials.sum(), "Moonshots flown" to wars.sum(), "Achievements" to medals.sum()).filter { it.second > 0 })
    /** Points for quests finished on a day. */ fun quested(i: Int) = quests[i]
    /** Everything a day brought. */ fun gained(i: Int) = plain[i] + extra[i] + quests[i] + medals[i] + trials[i] + wars[i]
    /** Points at the end of each day. */ val sum = IntArray(e.n).also { s -> var t = 0; for (i in s.indices) { t += gained(i); s[i] = t } }
    /** Every level with the day it was reached, the first one left out. */ val ups: List<Pair<Int, Int>> = buildList { var l = 1; for (i in sum.indices) { val n = Xp.level(sum[i], Xp::start); while (l < n) { l++; add(l to e.date(i)) } } }
    val level get() = points.level; val tier get() = Tier.of(level)
    val skills = e.cats.map { c -> val v = e[S.of(c)]; var x = 0.0; for (i in 0 until e.n) if (e.logged[i]) x += Xp.skill(v[i]); val l = (max(0, e.ti - 29)..e.ti).filter { e.logged[it] && v[it].ok }; Skill(c, x.roundToInt(), if (l.isEmpty()) NA else l.sumOf { v[it] } / l.size) }
    /** Points a day over the last two weeks, medals left out because they come in lumps. */ val pace: Double = (max(0, e.ti - 13)..e.ti).let { r -> if (r.none { e.logged[it] }) 0.0 else r.sumOf { (plain[it] + extra[it] + quests[it]).toDouble() } / r.count() }
    /** Days until the next level at this pace, or null when there is none. */ fun daysTo(l: Int = level + 1): Int? = if (pace < 1) null else ceil((Xp.start(l) - points.all) / pace).toInt().coerceAtLeast(1).takeIf { it < 3650 }
    /** How you are doing right now: recent days count more, and each one fades by an eighth a day. */ val form = DoubleArray(e.n) { NA }.also { f -> var x = NA; for (i in f.indices) { val v = e[S.LIFE][i]; if (e.logged[i] && v.ok) x = if (x.ok) x + FADE * (v - x) else v; f[i] = x } }
    val formNow get() = form.lastOrNull() ?: NA
    private val month = (max(0, e.ti - 29)..e.ti).filter { e.logged[it] && e[S.LIFE][it].ok }.map { e[S.LIFE][it] }
    /** 100 when every day of the last 30 is the same, less the more they jump about. */ val steady: Double = if (month.size < 7) NA else { val m = month.average(); if (m <= 0) NA else 100 * exp(-3 * sqrt(month.sumOf { (it - m).pow(2) } / month.size) / m) }
    /** 100 when no category is left behind. */ val balance: Double = skills.mapNotNull { it.now.takeIf { v -> v.ok } }.map { max(1.0, it) }.let { l -> if (l.size < 3) NA else 100 * exp(l.sumOf { ln(it) } / l.size) / l.average() }
    /** The formulas, each with today's numbers. */ fun formulas(): List<Formula> = buildList { val i = if (e.logged[e.ti]) e.ti else (e.ti - 1).coerceAtLeast(0); val s = e[S.LIFE][i]; val run = e[Streak.LOG][i]; fun n(v: Double, d: Int = 1) = "%.${d}f".format(v)
        val on = e.logged[i] && s.ok; add(Formula("A day", "(12 + 18 \u00B7 (score / 100)^1.5) \u00B7 bonus", if (on) "(12 + 18 \u00B7 ${n(s / 100, 2)}^1.5) \u00B7 ${n(Xp.boost(run), 2)} = ${Xp.day(s, run)}" else "", "Being there is worth 12. The rest grows faster than the score, so good days count extra."))
        add(Formula("Bonus for days in a row", "1 + 0.5 \u00B7 (1 \u2212 e^(\u2212(days \u2212 1) / 30))", if (run > 0) "1 + 0.5 \u00B7 (1 \u2212 e^(\u2212${run - 1} / 30)) = ${n(Xp.boost(run), 2)}" else "", "It grows fast at first and never passes 1.5, so one missed day is no disaster."))
        add(Formula("A level", "50 \u00B7 (level \u2212 1)^1.8", "50 \u00B7 ${level}^1.8 = ${Fmt.n0(Xp.start(level + 1).toDouble())}", "Where the next level begins. Each one is a little longer than the one before."))
        add(Formula("A skill", "\u03A3 10 \u00B7 (score / 100)^1.5", skills.maxByOrNull { it.xp }?.let { "\u03A3 = ${Fmt.n0(it.xp.toDouble())}" } ?: "", "Each category adds up its own days. Only good days move it far."))
        if (formNow.ok) add(Formula("Form", "form + (score \u2212 form) / 8", form.getOrNull(i - 1)?.takeIf { on && it.ok }?.let { "${n(it)} + (${n(s)} \u2212 ${n(it)}) / 8 = ${n(form[i])}" } ?: n(formNow), "Recent days weigh more. What happened a month ago has almost faded."))
        if (steady.ok) add(Formula("Steadiness", "100 \u00B7 e^(\u22123 \u00B7 spread / average)", "100 \u00B7 e^(\u22123 \u00B7 ${n(sqrt(month.average().let { m -> month.sumOf { (it - m).pow(2) } / month.size }))} / ${n(month.average())}) = ${Fmt.n0(steady)}", "How little your days jump about."))
        if (balance.ok) add(Formula("Balance", "100 \u00B7 geometric mean / average", "= ${Fmt.n0(balance)}", "It drops when one category is left behind, however good the others are.")) }
    companion object { const val FADE = .125 } }

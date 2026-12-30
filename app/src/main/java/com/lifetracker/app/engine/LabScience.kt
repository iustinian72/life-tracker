package com.lifetracker.app.engine

import kotlin.math.*

/*
 * What stands around an experiment: how it could work and how well that is known, how solid the experiment itself was,
 * how likely it is that it helps, and a tier list of everything somebody has tested on themselves.
 */

// ---------- what others found ----------

/** How well something is known, from many studies down to nobody. */
enum class Proof(val label: String, val text: String, val level: Int) {
    META("Many studies", "Several experiments were put together and point the same way.", 5), TRIAL("Controlled experiment", "People were put into groups by chance, or did both.", 4),
    SMALL("Small experiment", "Controlled, but with only a few people.", 3), MIXED("Studies disagree", "Some found it, others didn't.", 2), WATCH("Only observed", "It goes together. Nobody can say which one makes the other.", 2), NONE("Not tested like this", "It sounds sensible, but there is no study in this app. You would be the first.", 1) }
/** Where in the body it begins. */ enum class Organ(val label: String) { BRAIN("Brain"), EYES("Eyes"), HEART("Heart"), LUNGS("Lungs"), STOMACH("Stomach"), LEGS("Legs"), HANDS("Hands") }
/** How a change could work: where it begins, two steps in between, and how well that is known. [size]: how large the evidence is. */
class Mech(val from: Organ, val to: Organ, val first: String, val second: String, val proof: Proof = Proof.NONE, val size: String = "", val source: String = "") { val steps get() = listOf(first, second).filter { it.isNotEmpty() } }
private val MECHS: Map<String, Mech> = mapOf(
    "No phone after 22:00" to Mech(Organ.EYES, Organ.BRAIN, "Less bright light reaches your eyes", "Nothing new keeps your brain awake", Proof.SMALL, "12 people"),
    "No coffee after 14:00" to Mech(Organ.STOMACH, Organ.BRAIN, "Caffeine needs hours to leave your body", "The signal that makes you tired gets through again", Proof.SMALL, "12 people", "Drake et al., 2013, Journal of Clinical Sleep Medicine"),
    "Ten minutes of reading in bed" to Mech(Organ.EYES, Organ.BRAIN, "Paper gives off no light", "Your head slows down to the speed of a page", Proof.SMALL, "12 people"),
    "Lights out at the same time" to Mech(Organ.EYES, Organ.BRAIN, "Your inner clock learns the hour", "Tiredness comes on time", Proof.WATCH, "61 students"),
    "Phone outside the bedroom" to Mech(Organ.HANDS, Organ.BRAIN, "Nothing lights up next to you", "You don't check it when you wake up"),
    "A walk after dinner" to Mech(Organ.LEGS, Organ.STOMACH, "Light movement after the meal", "The evening gets a clear end"),
    "A 20-minute walk" to Mech(Organ.LEGS, Organ.BRAIN, "Your heart beats faster for a while", "Many people feel better for half an hour or more", Proof.META, "158 studies", "Reed and Ones, 2006, Psychology of Sport and Exercise"),
    "Write down three good things" to Mech(Organ.HANDS, Organ.BRAIN, "You look for good moments during the day", "They stay in your memory", Proof.TRIAL),
    "Message a friend first" to Mech(Organ.HANDS, Organ.HEART, "A conversation begins that wouldn't have happened", "You feel part of something", Proof.WATCH, "222 students"),
    "At most 30 minutes of social media" to Mech(Organ.EYES, Organ.BRAIN, "You compare yourself with others less often", "Time comes back for other things", Proof.TRIAL, "143 students"),
    "Buy something small for someone else" to Mech(Organ.HANDS, Organ.HEART, "You see somebody happy because of you", "You feel closer to them", Proof.SMALL, "46 people"),
    "Go outside before noon" to Mech(Organ.EYES, Organ.BRAIN, "Daylight is far brighter than any lamp", "Your inner clock gets its morning signal"),
    "Phone in another room while studying" to Mech(Organ.HANDS, Organ.BRAIN, "Nothing can call for your attention", "More of your mind stays with the page", Proof.MIXED),
    "Study before noon" to Mech(Organ.BRAIN, Organ.BRAIN, "You begin rested", "The day hasn't brought anything in between yet"),
    "Rounds of 25 minutes" to Mech(Organ.BRAIN, Organ.BRAIN, "A short goal is easy to begin", "The break comes before your mind wanders", Proof.WATCH, "2,250 people"),
    "Test myself instead of rereading" to Mech(Organ.BRAIN, Organ.BRAIN, "Your brain has to fetch the answer", "What was fetched once stays longer", Proof.TRIAL),
    "A short walk before studying" to Mech(Organ.LEGS, Organ.BRAIN, "Your heart beats faster for a while", "You sit down with a clearer head", Proof.TRIAL, "176 people"),
    "Write down tomorrow's three tasks" to Mech(Organ.HANDS, Organ.BRAIN, "You decide before you are tired", "In the morning you only have to begin", Proof.META, "94 experiments"),
    "Grey screen all day" to Mech(Organ.EYES, Organ.BRAIN, "Colours stop calling for you", "The apps feel less rewarding", Proof.TRIAL, "161 students", "Holte and Ferraro, 2020, The Social Science Journal"),
    "No phone for the first hour" to Mech(Organ.HANDS, Organ.BRAIN, "The day begins with your plan, not with messages", "You reach for it later"),
    "All notifications off" to Mech(Organ.EYES, Organ.BRAIN, "Nothing asks you to pick it up", "You look when you want to"),
    "Phone in a drawer after dinner" to Mech(Organ.HANDS, Organ.BRAIN, "Reaching for it takes a decision", "The evening fills up with something else"),
    "Shoes ready by the door" to Mech(Organ.EYES, Organ.LEGS, "You see the next step before you think about it", "Starting costs nothing", Proof.META, "94 experiments"),
    "Get off one stop earlier" to Mech(Organ.LEGS, Organ.HEART, "The walk is part of a trip you make anyway", "Nothing extra to plan", Proof.WATCH, "15 long studies"),
    "A walk during every call" to Mech(Organ.LEGS, Organ.LUNGS, "Talking needs no chair", "Minutes turn into steps"),
    "Eat one meal with somebody" to Mech(Organ.STOMACH, Organ.HEART, "You stay at the table longer", "Talking comes by itself", Proof.WATCH, "148 studies"),
    "Say yes to the first plan of the day" to Mech(Organ.HEART, Organ.BRAIN, "You don't wait until you feel like it", "One yes often brings the next one"))
/** Where a change of this stat shows. */ fun organOf(metric: String): Organ = when (metric) { "SLEEP", "MOOD", "PROD", "FOCUS", "STUDY" -> Organ.BRAIN; "STEPS" -> Organ.LEGS; "SOCIAL" -> Organ.HEART; "WATER" -> Organ.STOMACH; "PHONE", "SCREEN" -> Organ.EYES; else -> Organ.HEART }
/** The ready idea behind [what], also when it was saved in another language. */ fun ideaOf(what: String): TrialIdea? = what.trim().let { w -> TRIAL_IDEAS.firstOrNull { it.what.equals(w, true) || tr(it.what).equals(w, true) } }
/** Null for something nobody wrote about here. */ fun mechOf(what: String): Mech? = ideaOf(what)?.let { MECHS[it.what] }
/** Who found it. */ fun sourceOf(what: String): String = mechOf(what)?.let { m -> m.source.ifEmpty { ideaOf(what)?.study?.takeIf { it.isNotEmpty() }?.let { s -> STUDIES.firstOrNull { it.title == s }?.source } ?: "" } } ?: ""
fun studyOf(what: String): Study? = ideaOf(what)?.study?.takeIf { it.isNotEmpty() }?.let { s -> STUDIES.firstOrNull { it.title == s } }

// ---------- how likely it is ----------

/** What to believe now. It begins with the cautious guess that most things do little, and lets your days move it. In the unit of the stat. */
class Belief(val mean: Double, val sd: Double, /** That the days with it were really the better ones. */ val helps: Double, /** That it is more than a small difference. */ val matters: Double, /** Where "small" ends. */ val small: Double)
/** [good]: 1 if more is better, -1 if less is, 0 if neither. Then the direction that came out counts. */
fun belief(r: LabReport, good: Int): Belief { val se = ((r.high - r.low) / 3.92).coerceAtLeast(1e-9); val s = if (r.spread > 0) r.spread else abs(r.diff).coerceAtLeast(1e-9); val first = .4 * s; val v = 1 / (1 / (first * first) + 1 / (se * se)); val m = v * r.diff / (se * se); val sd = sqrt(v); val way = if (good == 0) (if (r.diff < 0) -1 else 1) else good; val small = .2 * s
    return Belief(m, sd, phi(way * m / sd), phi((way * m - small) / sd), small) }
/** How often a day with it beats a day without, when both are picked by chance. .5 is a coin. */
fun beats(r: LabReport, good: Int): Double { val a = r.points.filter { it.on }.map { it.value }; val b = r.points.filter { !it.on }.map { it.value }; if (a.isEmpty() || b.isEmpty()) return .5; var n = 0.0; for (x in a) for (y in b) n += if (abs(x - y) < 1e-9) .5 else if ((x > y) == (good >= 0)) 1.0 else 0.0; return n / (a.size * b.size) }
enum class Fade(val label: String, val text: String) { HOLDS("It holds", "The second half looks like the first."), FADES("It wears off", "The second half shows clearly less than the first."), GROWS("It grows", "The second half shows clearly more than the first."), OPEN("Too early to say", "It takes at least six pairs in each half.") }
/** The first half of the pairs against the second. */
class Halves(val early: Double, val late: Double, val fade: Fade)
fun halves(r: LabReport): Halves { val p = r.pairs.sortedBy { it.index }.map { it.diff }; val k = p.size / 2; if (k < 2) return Halves(NA, NA, Fade.OPEN); val a = p.take(k); val b = p.takeLast(k); val x = avg(a); val y = avg(b); if (k < 6) return Halves(x, y, Fade.OPEN)
    val se = sqrt((sd(a).pow(2) + sd(b).pow(2)) / k); val z = if (se > 1e-9) (y - x) / se else 0.0; val way = if (r.diff < 0) -1 else 1; return Halves(x, y, if (abs(z) < 2) Fade.HOLDS else if (z * way < 0) Fade.FADES else Fade.GROWS) }

// ---------- was it a fair fight ----------

/** Something that was already decided before the day began. [gap]: how far on and off days were apart in it, in normal swings. Chance alone stays within [band] 19 times out of 20. */
class Fair(val label: String, val gap: Double, val band: Double) { val even get() = abs(gap) <= band }
fun Engine.fairness(t: Trial): List<Fair> { val pts = labPoints(t); fun of(label: String, f: (Int) -> Double): Fair? { val a = pts.filter { it.on }.map { f(it.day) }.filter { it.ok }; val b = pts.filter { !it.on }.map { f(it.day) }.filter { it.ok }; if (a.size < 5 || b.size < 5) return null; val s = sd(a + b); if (!s.ok || s < 1e-9) return null; return Fair(label, (avg(a) - avg(b)) / s, 1.96 * sqrt(1.0 / a.size + 1.0 / b.size)) }
    fun before(s: S): (Int) -> Double = { d -> val i = idx(d) - 1; if (i in 0 until n && use[i]) this[s][i] else NA }
    return listOfNotNull(of("Weekend") { d -> if (Fmt.wd(d) >= 6) 1.0 else 0.0 }, of("Sleep the night before") { d -> val i = idx(d); if (i in 0 until n && use[i]) this[S.SLEEP][i] else NA }, of("Mood the day before", before(S.MOOD)), of("Steps the day before", before(S.STEPS)), of("Phone time the day before", before(S.PHONE)), of("Study the day before", before(S.STUDY))) }
/** One point of the check list. [has] of [of]. */ class Check(val label: String, val has: Int, val of: Int, val text: String)
/** How solid an experiment was, whatever came out of it. */
class Rigor(val checks: List<Check>) { val score = checks.sumOf { it.has } * 100 / checks.sumOf { it.of }; val word get() = if (score >= 85) "Very solid" else if (score >= 70) "Solid" else if (score >= 50) "Usable" else "A first hint" }
fun Engine.rigor(t: Trial): Rigor { val r = labReport(t); val pairs = r?.pairs?.size ?: 0; val kept = if (r == null || r.over == 0) 0.0 else r.kept.toDouble() / r.over; val f = fairness(t); val even = f.count { it.even }; val seen = labPoints(t).size.toDouble() / max(1, r?.kept ?: t.days); val tries = labTries(t).size
    return Rigor(listOf(Check("Chance picked the days", 25, 25, "You couldn't save it for good days."), Check("Enough back and forth", (pairs * 20 / 14).coerceAtMost(20), 20, if (pairs >= 14) "$pairs pairs" else "$pairs pairs, 14 are enough"), Check("Done as planned", ((kept - .5) * 40).roundToInt().coerceIn(0, 20), 20, "${Fmt.pct(kept)} of the days"),
        Check("Every day has a value", (seen * 10).roundToInt().coerceIn(0, 10), 10, Fmt.pct(seen.coerceAtMost(1.0))), Check("Nothing else was different", if (f.isEmpty()) 0 else even * 10 / f.size, 10, if (f.isEmpty()) "Too few days to check" else "$even of ${f.size} things were even"), Check("You said what you expect", if (data.guess(t) != null) 5 else 0, 5, if (data.guess(t) != null) "Before it began" else "Not this time"), Check("Tried more than once", if (tries >= 2) 10 else 0, 10, if (tries >= 2) "$tries times" else "Once so far"))) }

// ---------- the tier list ----------

/** Where something ends up after you tested it. */
enum class Mark(val sign: String, val label: String, val text: String, val tone: Long) { S("S", "Big and proven", "A clear change for the better, nearly as large as your normal ups and downs.", 0xFFFF5C5C), A("A", "Proven", "It helps you. The change is there, but smaller.", 0xFFFFA23F), B("B", "Promising", "Probably good, but luck isn't ruled out. Worth a second try.", 0xFFFFD84D), C("C", "No difference found", "Nothing you would notice. Save the effort.", 0xFF6FCF7F), F("F", "Worse for you", "Your days without it were better.", 0xFF8C7BFF), N("?", "It changes something", "There is a difference, but no better or worse for this one.", 0xFF9AA8B8) }
fun markOf(r: LabReport, good: Int): Mark = if (r.real) (if (good == 0) Mark.N else if (r.better < 0) Mark.F else if (abs(r.size) >= .8) Mark.S else Mark.A) else if (good != 0 && belief(r, good).helps >= .9) Mark.B else Mark.C
/** One question with everything you know about it. All tries at it count together. [d], [low] and [high] are in normal swings, and to the right is always the better side. */
class LabRow(val trial: Trial, val report: LabReport, val mark: Mark, val tries: Int, val rigor: Int, good: Int) { private val s = (if (report.spread > 0) report.spread else 1.0) * (if (good < 0) -1 else 1); val d = report.diff / s; val low = min(report.low / s, report.high / s); val high = max(report.low / s, report.high / s) }
/** Everything that was opened or stopped, the best first. */
fun labBoard(sn: Snap): List<LabRow> { val a = sn.data; val t = sn.today; return a.trials.filter { it.ended != null || it.done(t) && a.opened(it) }.groupBy { Triple(it.what.trim().lowercase(), it.metric, it.next) }.values.mapNotNull { l -> val x = l.maxBy { it.start }; val r = (if (l.size > 1) sn.e.labTogether(x) else null) ?: sn.e.labReport(x) ?: return@mapNotNull null; val g = sn.e.goodWay(x); LabRow(x, r, markOf(r, g), sn.e.labTries(x).size, sn.e.rigor(x).score, g) }.sortedWith(compareBy({ it.mark.ordinal }, { -it.d })) }
/** Ideas you haven't tested, the best known first. */
fun untested(sn: Snap): List<TrialIdea> { val done = sn.data.trials.mapNotNull { ideaOf(it.what)?.what }.toSet(); return TRIAL_IDEAS.filter { it.what !in done && sn.data.shows(it.metric) && (it.metric.cat == null || sn.data.on(it.metric.cat!!)) }.sortedByDescending { MECHS[it.what]?.proof?.level ?: 0 } }
fun Engine.wayOf(t: Trial) = goodWay(t)
/** Starts a ready idea on day [start]. Unchanged while another experiment runs or waits to begin: one at a time, or nobody knows which of them did it. */
fun AppData.startIdea(i: TrialIdea, start: Int, pairs: Int = 14, expect: Int? = null): AppData { if (trials.any { it.ended == null && it.shows(it.end) >= start }) return this; val t = Trial(what = tr(i.what), metric = i.metric.name, start = start, pairs = max(LEAST_PAIRS, pairs), next = i.next); return setTrial(t).guessed(t, expect) }

// ---------- the sample ----------

/** Four more finished experiments for the sample, with days that really answer to them. */
fun labDemo(a: AppData, today: Int): AppData { val l = listOf(Trial("y1", "Phone in another room while studying", S.FOCUS.name, today - 121, 1, 21, seed = 4), Trial("y2", "Write down three good things", S.MOOD.name, today - 170, 1, 21, seed = 9), Trial("y3", "Grey screen all day", S.PHONE.name, today - 219, 1, 21, seed = 2, missed = setOf(today - 200, today - 190)), Trial("y4", "Rounds of 25 minutes", S.FOCUS.name, today - 262, 1, 18, seed = 6)).filter { it.start >= a.start }
    val days = a.days.mapValues { (d, x) -> var y = x; for (t in l) if (t.on(d) == true && d !in t.missed) y = when (t.id) { "y1" -> y.copy(focus = y.focus?.let { min(100.0, it + 9) }); "y2" -> y.copy(mood = y.mood?.let { min(10.0, it + .6) }); "y3" -> y.copy(phone = y.phone?.let { max(10, it - 38) }); else -> y.copy(focus = y.focus?.let { max(0.0, it - 11) }) }; y }
    return copyLab(a, l, days) }
private fun copyLab(a: AppData, l: List<Trial>, days: Map<Int, DayLog>): AppData { var b = a.copy(days = days, trials = a.trials + l); l.forEach { b = b.open(it) }; l.firstOrNull { it.id == "y1" }?.let { b = b.guessed(it, 1) }; l.firstOrNull { it.id == "y4" }?.let { b = b.guessed(it, 1) }; return b }

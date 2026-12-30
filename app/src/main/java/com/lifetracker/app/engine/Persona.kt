package com.lifetracker.app.engine

import kotlin.math.*

/*
 * Everything a profile can wear: signs, frames, backgrounds, titles and the numbers under the name. Names only. How they look is up to each app.
 */

/** Signs for a picture, in groups. */
val SIGNS: List<Pair<String, List<String>>> = listOf(
    "Space" to listOf("rocket", "moon", "planet", "star", "sparkle", "satellite", "bolt", "fire", "sun", "night", "orbit", "telescope"),
    "Sport" to listOf("run", "lift", "ball", "basket", "bike", "swim", "ski", "fight", "yoga", "tennis", "hike", "medal"),
    "Mind" to listOf("brain", "book", "school", "pen", "science", "code", "puzzle", "idea", "eye", "target", "compass", "hourglass"),
    "Nature" to listOf("leaf", "tree", "flower", "paw", "bird", "water", "snow", "mountain", "wave", "cloud", "rainbow", "bug"),
    "Play" to listOf("game", "music", "guitar", "piano", "camera", "palette", "movie", "dice", "chess", "mic", "headset", "party"),
    "Life" to listOf("heart", "home", "coffee", "food", "cake", "plane", "car", "money", "gift", "crown", "shield", "anchor"),
    "Attitude" to listOf("smile", "cool", "calm", "ghost", "robot", "skull", "mask", "king", "gem", "infinity", "key", "flag"))
/** What goes around a picture. Some wait for a tier. */
class Frame(val id: String, val label: String, val from: Int = 1)
val FRAMES = listOf(Frame("ring", "Level ring"), Frame("none", "Nothing"), Frame("line", "Fine line"), Frame("double", "Two rings"), Frame("dots", "Dots"), Frame("gem", "Stone", 5), Frame("ticks", "Dial", 10), Frame("orbit", "Orbits", 14), Frame("rays", "Rays", 18), Frame("laurel", "Laurel", 26), Frame("flame", "Corona", 35), Frame("prism", "Prism", 50))
/** What lies behind the name. */
val ARTS = listOf("pxcity" to "Pixel city", "pxsea" to "Pixel sea", "pxforest" to "Pixel forest", "pxspace" to "Pixel space", "glow" to "Glow", "stars" to "Stars", "aurora" to "Northern lights", "orbit" to "Orbits", "waves" to "Waves", "peaks" to "Mountains", "grid" to "Grid", "rain" to "Light rain", "tide" to "Contours", "sun" to "Sunrise", "facets" to "Facets", "plain" to "Plain")

/** A number to show under your name. [open]: fine for a card that only shows the level and medals. */
class Fact(val key: String, val label: String, val icon: String, val group: String, val open: Boolean, val of: (Snap) -> Double, val say: (Double) -> String)
private fun whole(v: Double) = Fmt.n0(v)
private fun Snap.sum(s: S) = e[s].filter { it.ok }.sum()
val FACTS: List<Fact> = listOf(
    Fact("streak", "days in a row", "fire", "Your log", true, { it.e.streakNow(Streak.LOG).toDouble() }, ::whole), Fact("best", "longest streak", "medal", "Your log", true, { it.e.streakBest(Streak.LOG).toDouble() }, ::whole), Fact("days", "days logged", "book", "Your log", true, { it.e.daysLogged.toDouble() }, ::whole),
    Fact("words", "words in the journal", "pen", "Your log", false, { s -> s.data.days.values.sumOf { d -> d.note.split(' ', '\n').count { it.isNotBlank() } }.toDouble() }, ::whole), Fact("habits", "habits ticked", "target", "Your log", false, { s -> s.e.habitDone.sumOf { h -> h.count { it } }.toDouble() }, ::whole),
    Fact("points", "points in all", "gem", "Game", true, { it.levels.points.all.toDouble() }, ::whole), Fact("feats", "achievements", "crown", "Game", true, { it.data.feats.size.toDouble() }, ::whole), Fact("legend", "legendary medals", "king", "Game", true, { s -> s.data.feats.keys.count { feat(it)?.rarity == Rarity.LEGENDARY }.toDouble() }, ::whole), Fact("friends", "friends", "heart", "Game", false, { it.data.rivals.size.toDouble() }, ::whole),
    Fact("life", "average Life Score", "infinity", "Scores", false, { it.e.mean(S.LIFE, 30) }, ::whole), Fact("top", "best day ever", "star", "Scores", false, { s -> s.e[S.LIFE].filter { it.ok }.maxOrNull() ?: NA }, ::whole), Fact("form", "form", "bolt", "Scores", false, { it.levels.formNow }, ::whole), Fact("steady", "steadiness", "anchor", "Scores", false, { it.levels.steady }, ::whole), Fact("balance", "balance", "yoga", "Scores", false, { it.levels.balance }, ::whole),
    Fact("sleep", "sleep a night", "night", "Body", false, { it.e.mean(S.SLEEP, 30) }, { Fmt.dur(it) }), Fact("steps", "steps a day", "hike", "Body", false, { it.e.mean(S.STEPS, 30) }, ::whole), Fact("stepsall", "steps in all", "mountain", "Body", false, { it.sum(S.STEPS) }, ::whole), Fact("run", "kilometres run", "run", "Body", false, { it.sum(S.RUN) }, ::whole), Fact("sport", "hours of sport", "lift", "Body", false, { it.sum(S.EXER) }, ::whole), Fact("water", "litres of water", "water", "Body", false, { it.sum(S.WATER) / 1000 }, ::whole),
    Fact("study", "hours studied", "school", "Mind", false, { it.sum(S.STUDY) }, ::whole), Fact("mood", "average mood", "smile", "Mind", false, { it.e.mean(S.MOOD, 30) }, { Fmt.n1(it) }), Fact("trials", "experiments finished", "science", "Mind", false, { s -> s.data.trials.count { it.done(s.today) }.toDouble() }, ::whole),
    Fact("flights", "moonshots flown", "rocket", "Space", true, { it.data.conquests().size.toDouble() }, ::whole), Fact("landings", "landings", "flag", "Space", true, { s -> s.data.conquests().count { it.over != null && reached(Campaign(s, it).ground, 1.0) }.toDouble() }, ::whole), Fact("space", "kilometres in space", "orbit", "Space", true, { s -> s.data.conquests().sumOf { Campaign(s, it).km } }, ::whole))
private val FACT_BY by lazy { FACTS.associateBy { it.key } }
fun fact(k: String): Fact? = FACT_BY[k]
/** How many of them fit under a name. */ const val SHOWN = 3
/** A line about you, in your own words. It stays on your devices. */
val AppData.motto: String get() = prefs["pf.bio"] ?: ""
const val MOTTO = 80
fun AppData.motto(t: String): AppData = t.replace("\n", " ").trim().take(MOTTO).let { copy(prefs = if (it.isEmpty()) prefs - "pf.bio" else prefs + ("pf.bio" to it)) }
/** The numbers somebody shows, theirs or the usual three. */
fun AppData.shown(): List<Fact> = (prefs["pf.stats"] ?: "").split(",").mapNotNull(::fact).distinct().take(SHOWN).ifEmpty { listOf("days", "streak", "best").mapNotNull(::fact) }
/** Adds a number, or takes it off. A fourth pushes out the oldest. */
fun AppData.show(key: String): AppData { val l = shown().map { it.key }; return look("stats", (if (key in l) (l - key).ifEmpty { l } else (l + key).takeLast(SHOWN)).joinToString(",")) }

/** A title to wear. [how]: what opens it. */
class Title(val id: String, val text: String, val how: String, val open: Boolean)
private val GRADES = listOf(5, 15, 30, 50)
private val CRAFT: Map<Cat, List<String>> = mapOf(
    Cat.HEALTH to listOf("Warmed up", "Well rested", "Built to last", "Made of iron and sleep"), Cat.NUTR to listOf("Label reader", "Home cook", "Clean plate", "Chef of the ship"), Cat.PROD to listOf("On task", "Deep worker", "Quiet machine", "Bender of hours"),
    Cat.MOOD to listOf("Good company", "Warm light", "Calm sea", "Weather maker"), Cat.SCREEN to listOf("Looks up", "Half offline", "Free hands", "Ghost of the feed"), Cat.HABITS to listOf("Ticks boxes", "Clockwork", "Creature of habit", "Law of nature"), Cat.FIN to listOf("Coin counter", "Budget keeper", "Treasurer", "Vault"))
private val RUNS = listOf(7 to "One good week", 30 to "Month keeper", 100 to "Centurion", 200 to "Unbroken", 365 to "Full circle", 1000 to "Thousand and one days")
private val TITLE_WORDS: Map<String, String> by lazy { RANKS.associate { (l, t) -> "r:$l" to t } + CRAFT.flatMap { (c, l) -> l.mapIndexed { i, t -> "k:${c.name}:$i" to t } } + RUNS.associate { (n, t) -> "s:$n" to t } + mapOf("m:cadet" to "Space cadet", "m:pilot" to "Pilot", "m:walker" to "Moonwalker", "m:mars" to "First on Mars", "m:commander" to "Commander", "m:admiral" to "Fleet admiral") + mapOf("x:1" to "Lab assistant", "x:3" to "Researcher", "x:10" to "Professor of one") }
/** The words of a title, or null when there is none like it. Achievements lend their names. */
fun titleText(id: String): String? = TITLE_WORDS[id] ?: feat(id)?.name
/** Every title in groups, the open ones with [Title.open]. */
fun titles(sn: Snap): List<Pair<String, List<Title>>> { val a = sn.data; val lv = sn.levels; val best = sn.e.streakBest(Streak.LOG); val fl = a.conquests().filter { it.over != null }.map { it to Campaign(sn, it).ground }; val ex = a.trials.count { it.done(sn.today) }; fun t(id: String, how: String, open: Boolean) = Title(id, TITLE_WORDS.getValue(id), how, open)
    return buildList { add("Ranks" to RANKS.map { (l, _) -> t("r:$l", "From level $l", lv.level >= l) }); add("Skills" to lv.skills.flatMap { s -> GRADES.mapIndexed { i, g -> t("k:${s.cat.name}:$i", "${s.cat.label}, level $g", s.level >= g) } }); add("Streaks" to RUNS.map { (n, _) -> t("s:$n", "$n days in a row", best >= n) })
        add("Space" to listOf(t("m:cadet", "Launch a moonshot", a.conquests().isNotEmpty()), t("m:pilot", "End a flight in orbit or higher", fl.any { reached(it.second, .4) }), t("m:walker", "Land on the Moon", fl.any { it.first.goal == Goal.MOON && reached(it.second, 1.0) }), t("m:commander", "End three flights in orbit or higher", fl.count { reached(it.second, .4) } >= 3), t("m:mars", "Land on Mars", fl.any { it.first.goal == Goal.MARS && reached(it.second, 1.0) }), t("m:admiral", "Fly six moonshots to the end", fl.size >= 6)))
        add("Science" to listOf(t("x:1", "Finish an experiment", ex >= 1), t("x:3", "Finish three experiments", ex >= 3), t("x:10", "Finish ten experiments", ex >= 10)))
        if (a.featsOn) Rarity.entries.reversed().forEach { r -> val l = a.feats.keys.mapNotNull(::feat).filter { it.rarity == r }.sortedBy { it.name }; if (l.isNotEmpty()) add(r.label to l.map { Title(it.id, it.name, it.how, true) }) } } }
/** Whether [id] may be worn. */ fun titleOpen(sn: Snap, id: String) = titles(sn).any { (_, l) -> l.any { it.id == id && it.open } }

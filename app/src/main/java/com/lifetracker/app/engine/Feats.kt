package com.lifetracker.app.engine

import kotlin.math.*

/** How special an achievement is. Decides its colour, its shape and how loudly it arrives. */
enum class Rarity(val label: String, val color: Long) { COMMON("Common", 0xFF5F7480), UNCOMMON("Uncommon", 0xFF1E8A4A), RARE("Rare", 0xFF2468D8), EPIC("Epic", 0xFF8B3FD6), LEGENDARY("Legendary", 0xFFC27A00) }

/** What achievements look at: the numbers, and small things done inside the app. */
class Deeds(val sn: Snap) { val e = sn.e; val d = sn.data; val marks get() = d.marks
    fun mark(k: String) = marks[k] ?: 0
    /** Hours flown so far. */ val flown: Int by lazy { Hours(sn).total.toInt() }
    fun ok(c: Cat?) = c == null || c in e.cats
    /** Days that count: logged, up to today. */
    val ix: List<Int> by lazy { (0 until e.n).filter { e.logged[it] } }
    fun l(i: Int) = logs.getOrNull(i) ?: d.days[e.date(i)] ?: NONE
    private val logs by lazy { Array(e.n) { d.days[e.date(it)] ?: NONE } }
    /** The workouts of a day, taken apart once: a hundred achievements ask for them. */ fun sports(i: Int): List<String> = taken[i] ?: l(i).workouts.also { taken[i] = it }
    private val taken = arrayOfNulls<List<String>>(e.n)
    /** What was bought on a day. Sorted once: looking through years of purchases for every single day took longer each year. */ fun bought(i: Int): List<Tx> = shop[e.date(i)] ?: emptyList()
    private val shop by lazy { d.txs.filter { it.type == "Expense" }.groupBy { it.date } }
    /** How far somebody is with [f]. The sizes of one idea share their sum, so each is worked out once and not once per size. */
    fun got(f: Feat): Int = known[f.have] ?: runCatching { f.have(this) }.getOrDefault(0).also { known[f.have] = it }
    private val known = java.util.IdentityHashMap<(Deeds) -> Int, Int>(FEATS_ROOM)
    /** Notes by day, and their words in small letters. Read once, because dozens of achievements look at them. */
    val notes: Map<Int, String> by lazy { ix.map { it to l(it).note.trim() }.filter { it.second.isNotEmpty() }.toMap() }
    val words: Map<Int, List<String>> by lazy { val w = Regex("""[\p{L}\p{N}][\p{L}\p{N}'’\-]*"""); notes.mapValues { (_, t) -> w.findAll(t.lowercase()).map { it.value }.toList() } }
    fun best(a: IntArray) = a.maxOrNull() ?: 0
    val sums = HashMap<S, Double>(); fun sum(s: S) = sums.getOrPut(s) { e[s].filter { it.ok }.sum() }
    fun days(f: (Int) -> Boolean) = ix.count(f)
    /** Longest stretch of neighbouring days for which f holds. */
    fun row(f: (Int) -> Boolean): Int { var b = 0; var n = 0; for (i in 0 until e.n) { n = if (e.logged[i] && f(i)) n + 1 else 0; b = max(b, n) }; return b }
}

private val NONE = DayLog(); private const val FEATS_ROOM = 1024

/** have and need: progress. A secret one shows only a hint until it is earned. */
class Feat(val id: String, val name: String, val how: String, val joke: String, val rarity: Rarity, val cat: Cat?, val icon: String, val group: String, val secret: Boolean, val need: Int, val have: (Deeds) -> Int)

private val R = Rarity.entries
internal class B { val l = ArrayList<Feat>()
    fun one(id: String, name: String, how: String, joke: String, r: Int, cat: Cat? = null, icon: String = name, group: String = "Moments", secret: Boolean = false, need: Int = 1, have: (Deeds) -> Int) { l += Feat(id, name, how, joke, R[r], cat, icon, group, secret, need, have) }
    fun day(id: String, name: String, how: String, joke: String, r: Int, cat: Cat? = null, icon: String = name, secret: Boolean = false, f: Deeds.(Int) -> Boolean) = one(id, name, how, joke, r, cat, icon, if (secret) "Secrets" else "Moments", secret) { d -> if (d.ix.any { d.f(it) }) 1 else 0 }
    fun app(id: String, name: String, how: String, joke: String, r: Int, icon: String, secret: Boolean = false, need: Int = 1) = one("m$id", name, how, joke, r, null, icon, if (secret) "Secrets" else "Exploring", secret, need) { it.mark(id) }
    /** One idea in several sizes. Each line: need, rarity, name, joke. */
    fun tiers(id: String, group: String, cat: Cat?, icon: String, how: (String) -> String, vararg t: List<Any>, have: (Deeds) -> Int) { t.forEach { x -> val n = x[0] as Int; one("$id$n", x[2] as String, how(Fmt.n0(n.toDouble())), x[3] as String, x[1] as Int, cat, icon, group, false, n, have) } } }

val FEATS: List<Feat> by lazy { B().apply {
    // ---------- showing up ----------
    tiers("log", "Showing up", null, "streak", { "Log $it days in a row" }, listOf(2, 0, "Twice Is a Pattern", "Scientists call this a trend. Barely."), listOf(3, 0, "Three-Peat", "Your phone is starting to believe in you."), listOf(5, 0, "High Five", "One for every finger. Don't log with your feet."), listOf(7, 1, "Week One, Done", "Seven days. Even God rested by now."), listOf(10, 1, "Double Digits", "Your streak just needed a wider font."), listOf(14, 1, "Fortnight", "The time period, not the game. Sadly."), listOf(21, 1, "Legal Drinking Streak", "Celebrate with water. It counts double here."), listOf(30, 2, "Monthly Subscriber", "Free of charge, unlike your other ones."), listOf(45, 2, "Suspiciously Consistent", "Are you a very small robot?"), listOf(60, 2, "Two Moons", "The tides are taking notes."), listOf(75, 2, "Three Quarters of a Hundred", "We ran out of round numbers."), listOf(100, 3, "Triple Digits", "Your streak now needs a parking permit."), listOf(125, 3, "Still Here?", "We were sure you'd get bored. We were wrong."), listOf(150, 3, "Creature of Habit", "Biologists want a word."), listOf(200, 3, "Bicentennial", "Older than some houseplants."), listOf(250, 3, "Quarter Thousand", "It sounds bigger that way. It is big."), listOf(300, 4, "This Is Sparta", "All three hundred showed up."), listOf(365, 4, "Around the Sun", "940 million kilometres and you logged every one."), listOf(500, 4, "Unreasonable", "Reasonable people stopped 493 days ago."), listOf(730, 4, "Two Suns", "Tatooine called."), listOf(1000, 4, "A Thousand and One Nights", "One more night and it's literature.")) { it.best(it.e[Streak.LOG]) }
    tiers("days", "Showing up", null, "logging", { if (it == "1") "Log your first day" else "Log $it days in total" }, listOf(1, 0, "Hello, World", "Every empire starts with a slider."), listOf(12, 0, "A Dozen", "Eggs optional."), listOf(25, 1, "Silver Jubilee", "The queen would approve."), listOf(40, 1, "Forty Winks", "And forty logs about them."), listOf(66, 2, "Officially a Habit", "Science says it sticks now. Good luck stopping."), listOf(90, 2, "Season Finale", "Renewed for another season."), listOf(120, 2, "A Third of a Year", "The good third."), listOf(175, 3, "Data Hoarder", "It's not clutter if it's organised."), listOf(225, 3, "Regular", "The usual, please."), listOf(275, 3, "Nine-Month Project", "It has your eyes."), listOf(330, 3, "Almost a Year", "Don't blink."), listOf(400, 4, "Overtime", "The year ended. You didn't."), listOf(600, 4, "Archivist", "Historians will find this. And your snack habits."), listOf(800, 4, "Old Friends", "We finish each other's sandwiches.")) { it.ix.size }
    tiers("notes", "Showing up", null, "journal", { if (it == "1") "Write your first note" else "Write a note on $it days" }, listOf(1, 0, "Dear Diary", "It was a day. The end."), listOf(10, 1, "Pen Pal", "To yourself. Healthy."), listOf(50, 2, "Memoirist", "Chapter 50: still alive."), listOf(150, 3, "Shakes Peer", "To log or not to log.")) { d -> d.ix.count { d.l(it).note.isNotBlank() } }

    // ---------- goal streaks ----------
    fun goal(s: Streak, cat: Cat, what: String, icon: String, vararg n: Pair<String, String>) { val t = listOf(3 to 0, 7 to 1, 14 to 2, 30 to 3, 60 to 3, 100 to 4); n.forEachIndexed { i, (a, j) -> val (k, r) = t[i]; one("g${s.name}$k", a, "$what, $k days in a row", j, r, cat, icon, "Goal streaks", false, k) { it.best(it.e[s]) } } }
    goal(Streak.SLEEP, Cat.HEALTH, "Sleep inside your range", "sleep", "Pillow Talk" to "Your pillow says hi.", "Sleeping Beauty" to "No prince required. Just a bedtime.", "Professional Napper" to "Except you did it at night, like a pro.", "Hibernation Expert" to "Bears are asking for tips.", "Melatonin Millionaire" to "Rich in the only currency that matters at 3 am.", "The Sandman's Boss" to "He reports to you now.")
    goal(Streak.BED, Cat.HEALTH, "In bed on time", "bedtime", "Curfew Kid" to "Nobody even had to yell.", "Grandma Mode" to "Dinner at five, bed by ten, unbothered.", "Cinderella" to "Home before midnight, both shoes on.", "Lights Out" to "The moon misses you.", "Swiss Bedtime" to "Clocks are set by you.", "Father Time's Favourite" to "Punctual, even while unconscious.")
    goal(Streak.STEPS, Cat.HEALTH, "Step goal reached", "steps", "Baby Steps" to "Lots of them, actually.", "Walk This Way" to "Aerosmith is proud.", "Pavement Inspector" to "The pavement passed.", "These Boots Were Made" to "And that's just what they did.", "Human Pedometer" to "Your shoes have filed a complaint.", "Forrest" to "You just felt like walking.")
    goal(Streak.WORKOUT, Cat.HEALTH, "Workout or earned rest", "workout", "Warm-Up" to "The dumbbells noticed.", "Gym Rat Cub" to "Tiny. Determined. Slightly sweaty.", "Do You Even Lift" to "Yes. The data says yes.", "Swole Patrol" to "Doors are getting narrower.", "Protein Shaken, Not Stirred" to "The name's Bicep. Big Bicep.", "Olympus Has Called" to "They want their body back.")
    goal(Streak.EXER, Cat.HEALTH, "Exercise goal reached", "exercise", "Moving Target" to "Hard to hit when you never sit.", "Perpetual Motion" to "Physicists hate this trick.", "Kinetic Energy" to "Half m v squared, all you.", "Unstoppable Force" to "Immovable objects are nervous.", "Energizer" to "No bunny was harmed.", "Machine" to "Please oil regularly.")
    goal(Streak.WATER, Cat.NUTR, "Water goal reached", "water", "Hydrated-ish" to "Your kidneys sent a thumbs up.", "Hydro Homie" to "Stay moist. Sorry.", "Human Aquarium" to "Fish not included.", "Camel Envy" to "They store it. You just keep going.", "Poseidon's Intern" to "Unpaid, but soaked.", "Ninety Percent Water" to "The other ten is bathroom trips.")
    goal(Streak.KCAL, Cat.NUTR, "Calories on target", "calories", "Goldilocks" to "Not too much, not too little.", "Portion Wizard" to "You shall not pass. Seconds.", "Calorie Whisperer" to "They tell you everything.", "Macro Manager" to "Micromanagement, but tasty.", "Kitchen Accountant" to "The fridge has been audited.", "Perfectly Balanced" to "As all plates should be.")
    goal(Streak.PROTEIN, Cat.NUTR, "Protein on target", "protein", "Egg-cellent" to "We're not sorry.", "Chicken Fan" to "Not mutual.", "Whey to Go" to "Still not sorry.", "Amino Amigo" to "Twenty friends, all acids.", "Bro Science" to "Peer reviewed by bros.", "The Lentil Lord" to "Bow before the bean.")
    goal(Streak.STUDY, Cat.PROD, "Study goal reached", "study", "Open Book" to "And it was even the right one.", "Teacher's Pet" to "Good human.", "Library Ghost" to "They've started leaving you snacks.", "Big Brain Time" to "Hats no longer fit.", "Professor in Training" to "Tweed jacket ships in 60 days.", "Knows Too Much" to "They are coming. With exams.")
    goal(Streak.FOCUS, Cat.PROD, "Focus goal reached", "focus", "Tunnel Vision" to "Wait, was there a doorbell?", "Do Not Disturb" to "The sign on the door is you.", "Laser Pointer" to "Cats are chasing you.", "Flow State" to "Population: one.", "Monk Mode" to "Robe optional.", "Black Hole of Focus" to "Not even memes escape.")
    goal(Streak.MOOD, Cat.MOOD, "Mood 7 or better", "mood", "Good Vibes" to "Only? No. But mostly.", "Sunny Side Up" to "Like an egg, but emotional.", "Contagious" to "In the good way.", "Certified Ray of Sunshine" to "Wear SPF around this one.", "Serotonin Supplier" to "Wholesale only.", "Suspiciously Happy" to "What did you do?")
    goal(Streak.SOCIAL, Cat.MOOD, "Sociability 7 or better", "sociability", "People Person" to "You've met some. Good.", "Chatterbox" to "Batteries included.", "Social Butterfly" to "Caterpillar phase: over.", "Group Chat Admin" to "With great power comes great muting.", "Mayor of Everywhere" to "Kissing babies is optional.", "Knows a Guy" to "For everything.")
    goal(Streak.SCREEN, Cat.SCREEN, "Screen time under the limit", "screen", "Touch Grass" to "It was real. It was green.", "Offline and Fine" to "The feed survived without you.", "Notification Orphan" to "They'll find someone else.", "Airplane Mode" to "No planes involved.", "Digital Hermit" to "The cave has great reception. You don't care.", "Who Needs Pixels" to "Reality has better resolution.")
    goal(Streak.NOSPEND, Cat.FIN, "No spending", "no-spend", "Wallet on Vacation" to "It sends a postcard.", "Moth Farmer" to "They live in there now.", "Dragon Hoard" to "Sleeping on it is uncomfortable but worth it.", "Economy Class Hero" to "Banks fear you.", "Money? What Money" to "Exactly.", "The Final Boss of Budgeting" to "Even discounts give up.")

    // ---------- habits ----------
    tiers("hab", "Habits", Cat.HABITS, "habit", { "Keep one habit going for $it days" }, listOf(5, 0, "Sticky", "Like gum, but good for you."), listOf(12, 1, "It's Becoming a Thing", "People are starting to ask."), listOf(28, 2, "Autopilot", "Please keep your hands inside the routine."), listOf(66, 3, "Muscle Memory", "Your brain has outsourced this."), listOf(120, 3, "Second Nature", "First nature is jealous."), listOf(240, 4, "It's Just Who You Are Now", "There is no before.")) { d -> d.e.habitStreak.maxOf { it.maxOrNull() ?: 0 } }
    tiers("full", "Habits", Cat.HABITS, "all done", { "Tick every habit on $it ${if (it == "1") "day" else "days"}" }, listOf(1, 0, "Clean Sweep", "Not a crumb left."), listOf(8, 1, "Box Ticker", "In the best sense."), listOf(25, 2, "Overachiever", "We didn't want to say it."), listOf(60, 3, "Completionist", "One hundred percent. Including side quests."), listOf(150, 4, "The Checklist Fears You", "It trembles, item by item.")) { d -> d.days { i -> d.e.habitTotal[i] > 0 && d.e[S.HABITN][i] >= .999 } }

    // ---------- adding up ----------
    tiers("st", "Adding up", Cat.HEALTH, "steps", { "Walk $it steps in total" }, listOf(50000, 0, "Around the Block", "It was a big block."), listOf(250000, 1, "Nice Little Stroll", "About 190 km. As one does."), listOf(750000, 2, "Bucharest to Vienna", "Next time, take the train."), listOf(1500000, 3, "Boots, Retired", "They served with honour."), listOf(3000000, 4, "Across a Continent", "Border guards know you by name.")) { it.sum(S.STEPS).toInt() }
    tiers("wa", "Adding up", Cat.NUTR, "water", { "Drink $it litres in total" }, listOf(20, 0, "Bucket List", "One bucket. Listed."), listOf(150, 1, "Drank a Bathtub", "Hopefully a clean one."), listOf(400, 2, "Hot Tub Time", "Now you're the hot tub."), listOf(800, 3, "Small Pond", "Ducks are moving in.")) { (it.sum(S.WATER) / 1000).toInt() }
    tiers("sl", "Adding up", Cat.HEALTH, "sleep", { "Sleep $it hours in total" }, listOf(50, 0, "Two Days Unconscious", "And proud of it."), listOf(300, 1, "Lunar Month in Bed", "Well, almost half. Still impressive."), listOf(900, 2, "Koala Apprentice", "They do 20 hours a day. Goals."), listOf(2000, 3, "Sleeping Giant", "Do not wake.")) { it.sum(S.SLEEP).toInt() }
    tiers("sy", "Adding up", Cat.PROD, "study", { "Study $it hours in total" }, listOf(10, 0, "First Chapter", "The plot thickens."), listOf(50, 1, "Highlighter Empty", "Everything was important."), listOf(150, 2, "Coffee-Powered Scholar", "Running on beans and fear."), listOf(400, 3, "Honorary Degree", "Not legally binding."), listOf(1000, 4, "Ten Percent to Mastery", "Only 9,000 hours left. Chill.")) { it.sum(S.STUDY).toInt() }
    tiers("km", "Adding up", Cat.HEALTH, "run", { "Run $it km in total" }, listOf(5, 0, "Runner, Technically", "Nobody can take this away."), listOf(42, 1, "Marathon, Eventually", "Nobody said it had to be in one go."), listOf(150, 2, "Running From Problems", "150 km away and they're still in your pocket."), listOf(400, 3, "Zombie-Proof", "Cardio is rule number one.")) { it.sum(S.RUN).toInt() }
    tiers("sv", "Adding up", Cat.FIN, "saving", { if (it == "1") "Put money aside for the first time" else "Put money aside on $it days" }, listOf(1, 0, "Piggy Bank", "Oink."), listOf(10, 2, "Squirrel Energy", "Winter can come."), listOf(30, 3, "Future You Says Thanks", "With a yacht, maybe.")) { d -> d.days { i -> d.e[S.SAVED][i] > 0 } }

    // ---------- good days ----------
    tiers("top", "Good days", null, "life score", { "Reach a Life Score of $it" }, listOf(60, 0, "Passing Grade", "D is for done."), listOf(75, 1, "Main Character", "Cue the soundtrack."), listOf(85, 2, "Glow Up", "Sunglasses recommended."), listOf(92, 3, "Built Different", "By you, apparently."), listOf(97, 4, "Is This Even Legal", "We checked. Barely.")) { d -> d.ix.maxOfOrNull { d.e[S.LIFE][it].let { v -> if (v.ok) v.roundToInt() else 0 } } ?: 0 }
    tiers("green", "Good days", null, "goal", { if (it == "1") "Hit your Life Score target for the first time" else "Hit your Life Score target on $it days" }, listOf(1, 0, "Green Day", "Not the band. The feeling."), listOf(10, 1, "Green Thumb", "Things grow around you."), listOf(35, 2, "Evergreen", "Seasons could never."), listOf(100, 3, "Greenhouse", "Tropical in here."), listOf(200, 4, "Photosynthesis", "You basically run on sunlight.")) { d -> d.days { d.e[S.LIFE][it] >= d.e.target(null) - 1e-9 } }
    one("all80", "Seven for Seven", "Every category you follow at 80 or more on one day", "Balanced, as all things should be.", 3, icon = "balance", group = "Good days") { d -> if (d.e.cats.size >= 4 && d.ix.any { i -> d.e.cats.all { d.e[S.of(it)][i] >= 80 } }) 1 else 0 }
    one("comeback", "Plot Twist", "Go up 30 points from one day to the next", "Previously, on your life.", 2, icon = "bounce", group = "Good days") { d -> if (d.ix.any { it > 0 && d.e[S.LIFE][it] - d.e[S.LIFE][it - 1] >= 30 }) 1 else 0 }
    one("rise5", "Stonks", "Life Score up five days in a row", "Line goes up.", 2, icon = "trend", group = "Good days", need = 5) { d -> d.row { it > 0 && d.e[S.LIFE][it] > d.e[S.LIFE][it - 1] } }
    one("law1", "Eureka", "Discover your first personal law", "Newton had an apple. You had data.", 2, icon = "personal law", group = "Good days") { d -> if (d.e.daysLogged >= 30 && d.sn.ins.topLaws.isNotEmpty()) 1 else 0 }

    // ---------- single days, mostly questionable ----------
    day("allnight", "Sleep Is for the Weekend", "Don't sleep at all for a night", "Your eye bags have eye bags. Please nap.", 2, Cat.HEALTH, "late nights", true) { e[S.SLEEP][it] < .5 }
    day("sleep3", "Coffee Is a Personality", "Sleep less than four hours", "Held together by caffeine and denial.", 1, Cat.HEALTH, "coffee", true) { e[S.SLEEP][it].let { v -> v >= .5 && v < 4 } }
    day("sleep12", "Mini Coma", "Sleep twelve hours or more", "What year is it?", 1, Cat.HEALTH, "sleep") { e[S.SLEEP][it] >= 12 }
    day("vampire", "Vampire Hours", "Go to bed after four in the morning", "Garlic bread is still allowed.", 1, Cat.HEALTH, "bedtime", true) { l(it).bed.let { b -> b != null && b in 240..660 } }
    day("rooster", "You Woke the Rooster", "Get up before five", "He's furious.", 1, Cat.HEALTH, "wake") { l(it).wake.let { w -> w != null && w in 120 until 300 } }
    day("eight", "Textbook Eight", "Sleep exactly eight hours", "Doctors wept with joy.", 0, Cat.HEALTH, "sleep") { abs(e[S.SLEEP][it] - 8) < .01 }
    day("scrsl", "Pixels Over Pillows", "More screen time than sleep in one day", "Your phone slept better than you did.", 1, Cat.SCREEN, "phone", true) { e[S.SCREEN][it].ok && e[S.SLEEP][it].ok && e[S.SCREEN][it] > e[S.SLEEP][it] }
    day("scr10", "One With the Screen", "Ten hours of screen time in a day", "Blink twice if you need help. Actually, just blink.", 1, Cat.SCREEN, "screen", true) { e[S.SCREEN][it] >= 10 }
    day("scr1", "Off the Grid", "Less than one hour of screen time", "And yet you came here to tell us.", 2, Cat.SCREEN, "screen") { e[S.SCREEN][it].let { v -> v.ok && v < 1 } }
    day("st20", "Lost, Probably", "Walk 20,000 steps in a day", "Did you find the car?", 1, Cat.HEALTH, "steps") { e[S.STEPS][it] >= 20000 }
    day("st30", "Frodo Would Be Tired", "Walk 30,000 steps in a day", "One does not simply take the bus.", 3, Cat.HEALTH, "steps") { e[S.STEPS][it] >= 30000 }
    day("st45", "Are You Okay", "Walk 45,000 steps in a day", "Genuinely. Sit down.", 4, Cat.HEALTH, "steps", true) { e[S.STEPS][it] >= 45000 }
    day("couch", "Furniture", "Fewer than 500 steps in a day", "The couch has accepted you as one of its own.", 1, Cat.HEALTH, "bed", true) { l(it).let { x -> x.steps != null && x.steps < 500 && "steps" !in x.auto } }
    day("exact", "Exactly", "Log exactly 10,000 steps", "Sure. Exactly. We believe you.", 1, Cat.HEALTH, "steps", true) { l(it).steps == 10000.0 }
    day("wa4", "Mermaid Transition", "Drink four litres in a day", "Gills loading.", 2, Cat.NUTR, "water") { e[S.WATER][it] >= 4000 }
    day("wa0", "Desert Mode", "Log zero water", "Cacti look up to you.", 1, Cat.NUTR, "water", true) { l(it).water == 0.0 }
    day("feast", "All You Can Eat", "Eat 4,000 kcal in a day", "And you could.", 1, Cat.NUTR, "eating out", true) { e[S.KCAL][it] >= 4000 }
    day("k404", "Meal Not Found", "Log exactly 404 kcal", "Have you tried turning the oven off and on?", 2, Cat.NUTR, "calories", true) { l(it).kcal == 404.0 }
    day("sniper", "Sniper", "Land within 1% of your calorie target", "Wind: zero. Snacks: zero.", 1, Cat.NUTR, "calories") { val t = e.goal(G.KCAL)[it]; t.ok && t > 0 && abs(e[S.KCAL][it] / t - 1) <= .01 }
    day("study8", "Brain on Fire", "Study eight hours in a day", "Smoke is normal.", 2, Cat.PROD, "study") { e[S.STUDY][it] >= 8 }
    day("focus100", "Zero Tabs Open", "Log 100% focus", "We both know. But okay.", 1, Cat.PROD, "focus") { e[S.FOCUS][it] >= 100 }
    day("mood10", "Peak Human", "Rate your mood 10", "Screenshot this feeling.", 1, Cat.MOOD, "mood") { e[S.MOOD][it] >= 10 }
    day("mood1", "Tomorrow Exists", "Log a really hard day anyway", "Showing up today counted more than most. We're glad you did.", 1, Cat.MOOD, "partner", true) { e[S.MOOD][it].let { v -> v.ok && v <= 2 } }
    day("moodup", "Emotional Rollercoaster", "Mood changes by five or more overnight", "Please keep your arms inside.", 2, Cat.MOOD, "stability", true) { it > 0 && abs(e[S.MOOD][it] - e[S.MOOD][it - 1]) >= 5 }
    day("hermit", "Do Not Perceive Me", "Rate your sociability 1", "Goblin mode, respectfully.", 1, Cat.MOOD, "sociability", true) { e[S.SOCIAL][it].let { v -> v.ok && v <= 1 } }
    day("nice", "Nice", "A Life Score of exactly 69", "Nice.", 1, null, "life score", true) { e[S.LIFE][it].let { v -> v.ok && v.roundToInt() == 69 } }
    day("answer", "The Answer", "A Life Score of exactly 42", "Now, what was the question?", 2, null, "life score", true) { e[S.LIFE][it].let { v -> v.ok && v.roundToInt() == 42 } }
    day("half", "Perfectly Mediocre", "A Life Score of exactly 50", "Thanos nods.", 1, null, "balance", true) { e[S.LIFE][it].let { v -> v.ok && v.roundToInt() == 50 } }
    day("splurge", "Treat Yourself", "Spend 500 lei in one day", "Your wallet needs a hug.", 1, Cat.FIN, "spend", true) { e[S.SPENT][it] >= Coins.about(500.0) }
    day("payday", "Money Printer", "Income of 2,000 lei in a day", "Brrr.", 2, Cat.FIN, "income") { e[S.INCOME][it] >= Coins.about(2000.0) }
    day("impulse", "It Was on Sale", "Log an impulse purchase", "You saved so much by spending it.", 0, Cat.FIN, "impulse", true) { e[S.IMPULSE][it] > 0 }
    day("fri13", "Not Superstitious", "Log on a Friday the 13th", "Just a little stitious.", 2, null, "early warning", true) { e.date(it).date().let { t -> t.dayOfMonth == 13 && t.dayOfWeek.value == 5 } }
    day("nye", "New Year, Same Legend", "Log on 1 January", "Resolutions: pending.", 1, null, "event") { e.date(it).date().dayOfYear == 1 }
    day("xmas", "Ho Ho Log", "Log on Christmas Day", "Santa saw your data. Nice list.", 1, null, "gift", true) { e.date(it).date().let { t -> t.monthValue == 12 && t.dayOfMonth == 25 } }
    day("fool", "No Joke", "Log on 1 April", "This achievement is real. Or is it.", 1, null, "fun", true) { e.date(it).date().let { t -> t.monthValue == 4 && t.dayOfMonth == 1 } }
    day("vday", "Self-Love", "Log on Valentine's Day", "The longest relationship you'll ever have.", 1, null, "partner", true) { e.date(it).date().let { t -> t.monthValue == 2 && t.dayOfMonth == 14 } }
    day("leap", "Glitch in the Calendar", "Log on 29 February", "See you in four years.", 4, null, "year", true) { e.date(it).date().let { t -> t.monthValue == 2 && t.dayOfMonth == 29 } }
    day("pi", "Irrational", "Log on 14 March", "3.14159 and so on, forever, like your streak.", 1, null, "data checker", true) { e.date(it).date().let { t -> t.monthValue == 3 && t.dayOfMonth == 14 } }
    day("triath", "Triathlon-ish", "Workout, run and 10,000 steps in one day", "Swimming in sweat counts.", 2, Cat.HEALTH, "competition") { l(it).workout && (l(it).distance ?: 0.0) > 0 && e[S.STEPS][it] >= 10000 }
    day("wifey", "Everything Everywhere", "Study 4 h, train and see friends in one day", "All at once.", 2, null, "everything") { e[S.STUDY][it] >= 4 && e.trained[it] && e[S.SOCIAL][it] >= 7 }
    day("couchpr", "Productive Procrastination", "Productivity 8 with six hours of screen", "We have questions.", 2, Cat.PROD, "productivity", true) { e[S.PROD][it] >= 8 && e[S.SCREEN][it] >= 6 }
    one("samemood", "Emotionally a Brick", "The same mood seven days in a row", "Steady. Very steady. Hello?", 2, Cat.MOOD, "stability", "Secrets", true, 7) { d -> var b = 0; var n = 0; var p = NA; for (i in 0 until d.e.n) { val v = d.e[S.MOOD][i]; n = if (v.ok && v == p) n + 1 else if (v.ok) 1 else 0; p = v; b = max(b, n) }; b }
    one("weekend", "Weekend Warrior", "Train on both days of a weekend", "Monday will hurt.", 1, Cat.HEALTH, "workout", "Moments") { d -> if (d.ix.any { it > 0 && d.e.wd[it] == 7 && d.e.trained[it] && d.e.trained[it - 1] }) 1 else 0 }
    one("nightowls", "Owl Convention", "Three bedtimes after 02:00 in a row", "Whoo's tired?", 2, Cat.HEALTH, "late nights", "Secrets", true, 3) { d -> d.row { d.l(it).bed.let { b -> b != null && b in 120..660 } } }

    // ---------- playing with the app ----------
    tiers("dare", "Exploring", null, "challenge", { "Finish $it daily ${if (it == "1") "challenge" else "challenges"}" }, listOf(1, 0, "Dare Accepted", "It begins."), listOf(7, 1, "Daredevil", "Cape sold separately."), listOf(25, 2, "Side Quest Addict", "The main quest can wait."), listOf(75, 3, "Quest Log: Empty", "The villagers have nothing left to ask.")) { it.d.dares.size }
    app("breathe", "Still Breathing", "Finish a minute of breathing", "Keep doing that, by the way.", 0, "breath"); app("breathe", "Zen Garden", "Breathe with the app ten times", "The gravel is raked.", 2, "breath", need = 10); app("timer", "Against the Clock", "Save something with the timer", "The clock lost.", 0, "time"); app("timer", "Time Lord", "Use the timer 20 times", "It's bigger on the inside.", 2, "time", need = 20)
    app("theme", "Interior Designer", "Change the theme", "Bold. We like it.", 0, "theme"); app("icon", "Identity Crisis", "Change the app icon", "Same you, new face.", 0, "theme"); app("backup", "Belt and Braces", "Save a backup", "Future you just exhaled.", 0, "backup"); app("guide", "Reads the Manual", "Open the guide", "You're the one. We knew someone would.", 1, "guide"); app("rewind", "Nostalgia Trip", "Rewind thirty days or more", "Those were the days. Literally.", 0, "history"); app("whatif", "Parallel Universe", "Play with What if", "In another life, you slept eight hours.", 0, "forecast"); app("wrapped", "Roll Credits", "Watch a Wrapped to the end", "Starring: you. Also you. And you.", 1, "recipe"); app("early", "Early Bird Special", "Set the app up before 1 January 2027", "You were here before it was cool.", 3, "event")
    app("poke", "Stop Poking Me", "Poke the Life Score twenty times", "It has feelings. They're all numbers.", 1, "life score", true, 20); app("version", "Developer? No.", "Tap the version number seven times", "Nothing unlocked. Except this.", 1, "code", true, 7); app("hello", "It Talks Back", "Say hello to the search", "Hi. Now go drink some water.", 1, "sociability", true); app("cake", "The Cake Is a Lie", "Search for cake", "But we logged the calories.", 1, "sugar", true); app("fortytwo", "Don't Panic", "Search for 42", "And always know where your towel is.", 2, "everything", true); app("night", "Nothing Good Happens After 2 AM", "Open the app between 2 and 4 at night", "Except this achievement. Go to bed.", 1, "late nights", true); app("undo", "Commitment Issues", "Use undo ten times", "Or did you? Undo.", 1, "bounce", true, 10); app("moon", "Moonwalker", "Tap the sun or moon on Home", "Hee-hee.", 1, "bedtime", true)
    one("vs1", "It's On", "Finish your first Versus battle", "Friendship: under review.", 1, null, "competition", "Exploring") { d -> d.d.rivals.count { it.met.isNotEmpty() } }
    one("vs5", "Tournament Arc", "Battle five different people", "This is where the training montage goes.", 3, null, "competition", "Exploring", need = 5) { d -> d.d.rivals.count { it.met.isNotEmpty() } }
    one("vswin", "Get Wrecked, Respectfully", "Win a battle by five rounds or more", "Buy them a coffee.", 2, null, "competition", "Exploring") { d -> if (d.d.rivals.any { r -> r.met.any { it.won - it.lost >= 5 } }) 1 else 0 }
    one("vslose", "Character Development", "Lose a battle", "The sequel will be great.", 1, null, "bounce", "Secrets", true) { d -> if (d.d.rivals.any { r -> r.met.any { it.won < it.lost } }) 1 else 0 }
    one("vsclone", "Copy, Paste", "Be 90% alike with someone", "One of you is the simulation.", 3, null, "social", "Secrets", true) { d -> if (d.d.rivals.any { r -> r.met.any { it.alike >= 90 } }) 1 else 0 }
    odd(); wild(); sporty(); pages(); cash(); fresh()
    tiers("own", "Exploring", null, "record", { "Collect $it achievements" }, listOf(10, 1, "Shiny Things", "Magpie behaviour."), listOf(30, 2, "Trophy Cabinet", "It needs dusting."), listOf(60, 3, "Collector", "Gotta log 'em all."), listOf(100, 4, "Hall of Fame", "The hall is just pictures of you.")) { it.d.feats.size }
}.l.mapIndexed { i, f -> f }.let { l -> val seen = HashSet<String>(); l.map { f -> if (seen.add(f.id)) f else Feat(f.id + "x" + f.need, f.name, f.how, f.joke, f.rarity, f.cat, f.icon, f.group, f.secret, f.need, f.have).also { seen.add(it.id) } } } }

// ---------- when they arrive ----------
/** At most this many are unwrapped on one day. The rest wait as presents, so nothing is a flood and quiet weeks still have something. */
const val PER_DAY = 2
/** And at most this many in any seven days (what came while waiting for 1 January 2027 is not held against the first week): a little more while everything is new, then a pace that lasts all year. */
fun perWeek(have: Int) = if (have < 12) 4 else if (have < 36) 3 else 2
class Wins(/** Earned but not shown yet, easiest first. */ val waiting: List<Feat>, /** How many may still be opened today. */ val today: Int)
/** Everything earned by now that hasn't been handed out. */
fun earned(d: Deeds): List<Feat> = FEATS.filter { it.id !in d.d.feats && d.ok(it.cat) && d.got(it) >= it.need }.sortedWith(compareBy({ it.rarity }, { it.need })).let { l -> val (now, old) = l.partition { it.need > 1 && d.got(it) == it.need }; now + old.indices.map { k -> if (k % 2 == 0) old[k / 2] else old[old.size - 1 - k / 2] } } // just reached first, then the easiest and the rarest in turn, so a rare one never waits behind fifty common ones
/** The sample year with what it would have earned by now, spread over its days. */
fun medals(a: AppData, today: Int): Map<String, Int> = earned(Deeds(Snap(a, today))).withIndex().associate { (i, f) -> f.id to today - (i * 37) % (today - a.start + 1).coerceIn(1, 380) }
fun wins(sn: Snap): Wins { if (!sn.data.featsOn) return Wins(emptyList(), 0); val l = earned(Deeds(sn)); val had = sn.data.feats.values; val n = minOf(PER_DAY - had.count { it == sn.today }, perWeek(sn.data.feats.size) - had.count { it > sn.today - 7 && it <= sn.today && (sn.today < LOCK || it >= LOCK) }).coerceAtLeast(0)
    // while waiting for 1 January the balloons are the whole game, so their achievements open at once
    if (sn.today >= LOCK) return Wins(l, n); val (pops, rest) = l.partition { it.balloon }; return Wins(pops + rest, max(n, pops.size)) }
val Feat.balloon get() = id.startsWith("mpop")
/** The ones closest to being earned, for "almost there". */
fun nearly(d: Deeds, n: Int = 3): List<Pair<Feat, Int>> = FEATS.filter { it.need > 1 && !it.hidden && it.id !in d.d.feats && d.ok(it.cat) }.map { it to d.got(it) }.filter { it.second in 1 until it.first.need }.groupBy { it.first.group + it.first.icon }.map { (_, l) -> l.minByOrNull { it.first.need }!! }.sortedByDescending { it.second.toDouble() / it.first.need }.take(n)
/** People who already have a history get the old ones quietly, all at once. */
fun AppData.catchUp(l: List<Feat>, day: Int) = copy(feats = feats + l.associate { it.id to day - 8 })

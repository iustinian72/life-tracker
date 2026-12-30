package com.lifetracker.app.engine

private val KIND: Map<String, String> = SPORTS.flatMap { (g, l) -> l.map { it to g } }.toMap()
private val GYM = KIND.filter { it.value == "Gym" }.keys
private val RUNS = setOf("Outdoor running", "Treadmill", "Trail running")
private val BIKES = setOf("Cycling", "Mountain biking", "Spinning")
private val BALLS = setOf("Football", "Futsal", "Basketball", "Volleyball", "Beach volleyball", "Handball", "Water polo", "Tennis", "Table tennis", "Padel", "Squash")
private fun Deeds.did(i: Int) = sports(i)
private fun Deeds.did(i: Int, vararg s: String) = sports(i).any { it in s }
private fun Deeds.ran(i: Int) = l(i).run || sports(i).any { it in RUNS }
private fun Deeds.of(i: Int, g: String) = sports(i).any { KIND[it] == g }
private fun Deeds.month(i: Int) = e.date(i).date().monthValue
/** Different sports so far, only those from the list, so a renamed one isn't counted twice. */
private fun Deeds.tried() = ix.flatMapTo(HashSet()) { did(it) }.filter { it in KIND }
/** The most different things done in any seven days in a row. */
private fun <T> Deeds.week(f: (Int) -> Collection<T>): Int { val by = arrayOfNulls<Collection<T>>(e.n); for (i in ix) f(i).let { if (it.isNotEmpty()) by[i] = it }; var best = 0
    for (i in ix) { val from = maxOf(0, i - 6); var most = 0; for (j in from..i) most += by[j]?.size ?: 0; if (most <= best) continue // these seven days can't beat it
        val s = HashSet<T>(); for (j in from..i) by[j]?.let(s::addAll); best = maxOf(best, s.size) }; return best }

/** Sport: ten long roads, and what happens when you leave them. */
internal fun B.sporty() {
    fun road(id: String, g: String, icon: String, how: String, vararg t: List<Any>) = tiers("x_$id", "Sport", Cat.HEALTH, icon, { "$how on $it days" }, *t) { d -> d.days { d.of(it, g) } }
    fun a(id: String, name: String, how: String, joke: String, r: Int, icon: String, need: Int = 1, secret: Boolean = false, f: (Deeds) -> Int) = one("x_$id", name, how, joke, r, Cat.HEALTH, icon, if (secret) "Secrets" else "Sport", secret, need, f)
    fun on(id: String, name: String, how: String, joke: String, r: Int, icon: String, secret: Boolean = true, f: Deeds.(Int) -> Boolean) = a(id, name, how, joke, r, icon, 1, secret) { d -> if (d.ix.any { d.f(it) }) 1 else 0 }
    // ---------- long roads ----------
    tiers("x_try", "Sport", Cat.HEALTH, "Athletics", { "Try $it different sports" }, listOf(3, 0, "Tasting Menu", "Just a little of everything, thanks."), listOf(6, 1, "Just Browsing", "It's not you, badminton. It's me."), listOf(12, 2, "The Whole PE Curriculum", "Including the ones that need a permission slip."), listOf(20, 3, "Swiss Army Athlete", "One of you folds out into a corkscrew."), listOf(35, 4, "Your Own Olympic Committee", "Opening ceremony in the kitchen at eight.")) { it.tried().size }
    tiers("x_hrs", "Sport", Cat.HEALTH, "timer", { "Train for $it hours in total" }, listOf(5, 0, "Warm-Up Complete", "That was the warm-up?"), listOf(25, 1, "A Full Day and Then Some", "Nobody paid you overtime."), listOf(75, 2, "Sweat by the Bucket", "Please return the bucket."), listOf(150, 3, "Six Days of Suffering", "Voluntary. We checked."), listOf(300, 4, "Built, Not Bought", "Though the shoes were expensive.")) { d -> (d.ix.sumOf { d.l(it).workoutMin ?: 0 } / 60) }
    road("gym", "Gym", "Gym Push", "Lift or do a gym session", listOf(10, 0, "Knows Where the Locker Is", "And has forgotten the code."), listOf(35, 1, "Regular at the Rack", "The squat rack saves you a seat."), listOf(80, 2, "Iron Deficiency Cured", "You eat it with your hands now."), listOf(160, 4, "The Mirror Waved First", "It knows your name and your left side."))
    road("card", "Cardio", "Cycling", "Do cardio", listOf(5, 0, "Heart Says Hello", "It had been trying to reach you."), listOf(25, 1, "Out of Breath, in Good Shape", "Conversations resume shortly."), listOf(75, 3, "Resting Heart Rate: Bored", "It would like a second job."))
    road("team", "Team sports", "Football", "Play a team sport", listOf(3, 0, "Picked First", "Or at least not last."), listOf(15, 1, "Locker Room Legend", "Mostly for the snacks."), listOf(45, 3, "Transfer Window Rumours", "Your group chat is holding a press conference."))
    road("rack", "Racket sports", "Tennis", "Play a racket sport", listOf(3, 0, "What a Racket", "The neighbours said the same."), listOf(15, 1, "Love Means Nothing", "Only in tennis. Call your mother."), listOf(40, 3, "Strings Attached", "Fifty-six of them, slightly loose."))
    road("fight", "Combat sports", "Boxing", "Train a combat sport", listOf(3, 0, "First Rule Broken", "You told an app about it."), listOf(15, 1, "Handles Conflict Well", "HR had a different idea of it."), listOf(40, 3, "The Bag Asked for a Break", "It has a family."))
    road("wet", "Water sports", "Swimming", "Get in or on the water", listOf(3, 0, "Prune Fingers", "A sign of quality."), listOf(15, 1, "Smells Like a Pool", "Eau de Chlorine, by you."), listOf(40, 3, "Evolution in Reverse", "Gills expected by autumn."))
    road("snow", "Winter sports", "Skiing", "Do a winter sport", listOf(2, 1, "Pizza, French Fries", "The two words that stop you before the lodge."), listOf(8, 2, "Falls With Style", "The snow filed a complaint."), listOf(20, 4, "Part Penguin", "The waddle was already there."))
    road("out", "Outdoors", "Hiking", "Do an outdoor sport", listOf(3, 0, "Touched Grass", "It remembered you."), listOf(15, 1, "Signal Lost, Self Found", "Two bars of each by the car park."), listOf(45, 3, "The Mountain Knows You", "It still didn't move."))
    road("calm", "Body and mind", "Yoga", "Stretch, dance or do yoga", listOf(3, 0, "Can Almost Touch Toes", "They're waving at each other."), listOf(20, 1, "Bends Before Breaking", "Also in arguments."), listOf(60, 3, "Made of Rubber", "Bounces when dropped. Don't test it."))
    // ---------- worth trying ----------
    a("legs", "Leg Day Survivor", "Train legs on 10 days", "Stairs down remain unsolved.", 1, "Gym Legs", 10) { d -> d.days { d.did(it, "Gym Legs") } }
    a("ppl", "The Holy Trinity", "Push, pull and legs within seven days", "In the name of the bench, the bar and the holy squat.", 1, "Gym Pull", 3) { d -> d.week { i -> d.did(i).filter { it in setOf("Gym Push", "Gym Pull", "Gym Legs") } } }
    a("gymall", "Muscle Bingo", "Do 10 different kinds of gym session", "There's a muscle back there nobody told you about.", 3, "Gym Full", 10) { d -> d.tried().count { it in GYM } }
    a("two", "Double Feature", "Do two sports in one day", "Intermission: one banana.", 0, "Basketball", 2) { d -> d.ix.maxOfOrNull { d.did(it).size } ?: 0 }
    a("three", "Couldn't Decide", "Do three sports in one day", "Tomorrow the decision will be the sofa.", 2, "Volleyball", 3) { d -> d.ix.maxOfOrNull { d.did(it).size } ?: 0 }
    a("village", "Olympic Village", "Five different sports within seven days", "The beds are made of cardboard.", 2, "Gymnastics", 5) { d -> d.week { d.did(it) } }
    a("racks", "Grand Slam, Sort Of", "Try four racket sports", "Four rackets. One backhand. Still missing.", 3, "Badminton", 4) { d -> d.tried().count { KIND[it] == "Racket sports" } }
    a("belts", "Mixed Marital Arts", "Try four combat sports", "Please read the title again.", 3, "Judo", 4) { d -> d.tried().count { KIND[it] == "Combat sports" } }
    a("ball", "Ball Is Life", "Play six different ball games", "Round, bouncy, always under a parked car.", 3, "Handball", 6) { d -> d.tried().count { it in BALLS } }
    a("tri", "Triathlon in Instalments", "Swim, cycle and run within seven days", "Zero interest, three easy payments.", 2, "Triathlon", 3) { d -> d.week { i -> buildList { if (d.did(i, "Swimming")) add(1); if (d.did(i).any { it in BIKES }) add(2); if (d.ran(i)) add(3) } } }
    a("mwf", "Monday, Wednesday, Friday", "Train on all three in the same week", "The classic. Never goes out of print.", 1, "Kettlebells") { d -> if (d.ix.any { it >= 4 && d.e.wd[it] == 5 && d.e.trained[it] && d.e.trained[it - 2] && d.e.trained[it - 4] }) 1 else 0 }
    a("same", "It's Getting Serious", "Do the same sport on 40 days", "You should meet its parents.", 2, "Rowing", 40) { d -> d.ix.flatMap { d.did(it).distinct() }.groupingBy { it }.eachCount().values.maxOrNull() ?: 0 }
    a("roww", "Rest Day? In This Economy?", "Train seven days in a row", "Your muscles have contacted a union.", 2, "HIIT", 7) { d -> d.row { d.e.trained[it] } }
    on("hello", "The Prodigal Dumbbell", "Train for the first time after two weeks off", "The dumbbells pretended not to recognise you.", 1, "Home workout", false) { i -> e.trained[i] && i >= 14 && (i - 14 until i).none { e.trained[it] } && (0 until i - 14).any { e.trained[it] } }
    // ---------- they find you ----------
    on("iron", "Pocket-Size Ironman", "Swim, cycle and run in one day", "The suit is at the dry cleaner's.", 4, "Triathlon") { i -> did(i, "Swimming") && did(i).any { it in BIKES } && ran(i) }
    on("bee", "Float Like a Butterfly", "Ballet and boxing within seven days", "Sting like someone in tights.", 4, "Ballet") { i -> did(i, "Ballet") && (maxOf(0, i - 6)..minOf(e.n - 1, i + 6)).any { did(it, "Boxing", "Kickboxing") } }
    on("polar", "Polar Bear Certified", "Swim in January", "Indoors counts. The bear doesn't check.", 3, "Swimming") { month(it) == 1 && did(it, "Swimming") }
    on("glacier", "Wrong Hemisphere", "Ski or snowboard between June and August", "We're not asking where. We're asking how.", 4, "Snowboarding") { month(it) in 6..8 && did(it, "Skiing", "Snowboarding", "Cross-country skiing") }
    on("ref", "The Referee Was Blind", "Play football on a day with a mood of 4 or less", "Everyone in the pub agrees with you.", 3, "Football") { i -> did(i, "Football", "Futsal") && e[S.MOOD][i].let { it.ok && it <= 4 } }
    on("cup", "We Won, Probably", "Play a team sport on a day with a mood of 9 or more", "Nobody asked for the score. You told them.", 3, "Volleyball") { of(it, "Team sports") && e[S.MOOD][it] >= 9 }
    on("zombie", "Powered by Bad Decisions", "Train after less than five hours of sleep", "The bar was heavy. The eyelids were heavier.", 3, "Weightlifting") { i -> e.trained[i] && e[S.SLEEP][i].let { it.ok && it < 5 } }
    on("five", "The Five-Minute Hero", "Log a workout of five minutes or less", "Tying the shoes took four.", 2, "Jump rope") { i -> l(i).workoutMin.let { it != null && it in 1..5 } }
    on("m42", "The Answer Is Forty-Two", "Train for exactly 42 minutes", "The question was: how long until you quit?", 3, "timer") { l(it).workoutMin == 42 }
    on("cancel", "Accounting Trick", "Eat over 3,500 kcal and train on the same day", "They cancel out. That's how maths works.", 3, "Core and abs") { e.trained[it] && e[S.KCAL][it] >= 3500 }
    on("fish", "Gone Fishin'", "Log fishing as a workout", "It was this big. We believe you.", 3, "Fishing") { did(it, "Fishing") }
    on("dart", "An Athlete in Every Sense", "Log darts, bowling or billiards as a workout", "Hydration was available at the bar.", 2, "Darts") { did(it, "Darts", "Bowling", "Billiards") }
    on("oina", "National Treasure", "Play oina", "Eminescu would have written the match report.", 4, "Oina") { did(it, "Oina") }
    on("weeds", "Man Versus Weed", "Log gardening as a workout", "The dandelions want a rematch.", 2, "Gardening") { did(it, "Gardening") }
    on("sled", "Gravity Did Most of It", "Go sledding", "Walking back up is the workout.", 3, "Sledding") { did(it, "Sledding") }
    on("robin", "Robin Hood, Tax Free", "Try archery or shooting", "Took aim. Took a while.", 3, "Archery") { did(it, "Archery", "Shooting") }
    on("pe", "Forgot the Gym Kit", "Log physical education", "The excuse note was a masterpiece.", 2, "Physical education") { did(it, "Physical education") }
    on("icar", "Icarus, but Insured", "Go paragliding", "Not too close to the sun, please.", 4, "Paragliding") { did(it, "Paragliding") }
    on("kart", "Technically Sitting", "Log karting or motorsport as a workout", "Your heart rate says otherwise.", 3, "Karting") { did(it, "Karting", "Motorsport") }
    on("horse", "The Horse Did the Cardio", "Go horse riding", "Split the calories fairly.", 3, "Horse riding") { did(it, "Horse riding") }
    on("wave", "Mostly Paddling", "Go surfing, kitesurfing or paddleboarding", "Four seconds of glory, one litre of sea.", 3, "Surfing") { did(it, "Surfing", "Kitesurfing", "Paddleboarding") }
    on("climb", "Up Is a Direction", "Climb or boulder on a Monday", "Everybody else was going down.", 3, "Climbing") { e.wd[it] == 1 && did(it, "Climbing", "Bouldering") }
    on("dance", "Dance Like Nobody's Logging", "Dance on a Saturday", "Somebody was logging. It was you.", 2, "Dancing") { e.wd[it] == 6 && did(it, "Dancing", "Zumba", "Ballet") }
    on("yin", "Yin and Bang", "A combat sport and yoga on the same day", "Namaste, now guard up.", 4, "Yoga") { of(it, "Combat sports") && did(it, "Yoga", "Tai chi", "Pilates") }
    on("wall", "Everybody Was Table Tennis Fighting", "Table tennis and a combat sport within seven days", "The paddle was never the dangerous part.", 4, "Table tennis") { i -> did(i, "Table tennis") && (maxOf(0, i - 6)..minOf(e.n - 1, i + 6)).any { of(it, "Combat sports") } }
    on("amph", "Amphibian", "A water sport and a winter sport within seven days", "Same molecule. Different bruises.", 4, "Ice skating") { i -> of(i, "Winter sports") && (maxOf(0, i - 6)..minOf(e.n - 1, i + 6)).any { of(it, "Water sports") } }
    on("nye", "One Last Rep", "Train on 31 December", "Closing the year with bad form.", 3, "Gym Arms") { i -> e.trained[i] && e.date(i).date().let { it.monthValue == 12 && it.dayOfMonth == 31 } }
    on("f13", "What Could Go Wrong", "Train on a Friday the 13th", "Nothing did. Suspicious.", 3, "Skateboarding") { i -> e.trained[i] && e.wd[i] == 5 && e.date(i).date().dayOfMonth == 13 }
}

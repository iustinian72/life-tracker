// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

/** From Epic on, and for every secret one, only the name and the rarity are shown until it is earned. */
val Feat.hidden get() = secret || rarity >= Rarity.EPIC

private fun Deeds.on(i: Int, m: Int, d: Int) = e.date(i).date().let { it.monthValue == m && it.dayOfMonth == d }
private fun Deeds.life(i: Int) = e[S.LIFE][i].let { if (it.ok) it.roundToInt() else -1 }
private fun Deeds.asleep(i: Int) = e[S.SLEEP][i]
private fun Deeds.buys(i: Int) = d.txs.filter { it.date == e.date(i) && it.type == "Expense" }
private fun Deeds.pace(i: Int) = l(i).let { x -> val km = x.distance ?: 0.0; val m = x.runMin ?: 0.0; if (km > 0 && m > 0) m / km else NA }
/** The last Sunday of a month, when the clocks change. */
private fun lastSunday(d: Int, month: Int) = d.date().let { it.monthValue == month && it.dayOfWeek.value == 7 && it.dayOfMonth > 24 }
private fun Deeds.wrote(vararg w: String) = ix.count { i -> l(i).note.lowercase().let { n -> w.any { it in n } } }

/** Very particular situations. Nobody gets these on purpose, which is the point: they are rare and stay hidden. */
internal fun B.odd() {
    // ---------- nights ----------
    day("midnight", "The Stroke of Midnight", "Go to bed at exactly 00:00", "Your carriage is a pumpkin now.", 3, Cat.HEALTH, "bedtime", true) { l(it).bed.let { b -> b == 0 || b == 1440 } }
    day("wish", "Eleven Eleven", "Go to bed at 23:11 or wake up at 11:11", "You wished for more sleep, didn't you.", 4, Cat.HEALTH, "sleep", true) { l(it).bed == 1391 || l(it).wake == 671 }
    day("pijama", "Pi-jamas", "Sleep exactly 3 h 14", "An irrational amount of sleep.", 4, Cat.HEALTH, "sleep", true) { abs(asleep(it) - (3 + 14 / 60.0)) < .004 }
    day("fumes", "Running on Fumes", "Sleep under five hours and still score 80", "Science would like a sample.", 3, Cat.HEALTH, "coffee", true) { asleep(it).let { v -> v.ok && v < 5 } && life(it) >= 80 }
    day("cat", "Actually a Cat", "Sleep fourteen hours or more", "Knock something off a table to confirm.", 3, Cat.HEALTH, "dog", true) { asleep(it) >= 14 }
    day("sunday", "Sunday, As Intended", "Ten hours of sleep and under 3,000 steps on a Sunday", "Even the couch took a nap.", 3, Cat.HEALTH, "bed", true) { e.wd[it] == 7 && asleep(it) >= 10 && e[S.STEPS][it].let { v -> v.ok && v < 3000 } }
    day("solstice", "The Longest Night", "Sleep nine hours on 21 December", "You used all of it.", 4, Cat.HEALTH, "late nights", true) { on(it, 12, 21) && asleep(it) >= 9 }
    day("stolen", "They Stole an Hour", "Log the day the clocks jump forward", "We want it back. With interest.", 3, null, "time", true) { lastSunday(e.date(it), 3) }
    day("free", "The Free Hour", "Log the day the clocks go back", "Best gift of the year. You slept through it.", 3, null, "time", true) { lastSunday(e.date(it), 10) }
    one("atomic", "Atomic Clock", "Bedtimes within ten minutes of each other, seven nights in a row", "Greenwich called. They're setting theirs by you.", 4, Cat.HEALTH, "bedtime", "Secrets", true, 7) { d -> var b = 0; var n = 0; var p: Int? = null; for (i in 0 until d.e.n) { val x = d.l(i).bed?.let { if (it < 720) it + 1440 else it }; n = if (x == null) 0 else if (p != null && abs(x - p!!) <= 10) n + 1 else 1; p = x; b = max(b, n) }; b }
    // ---------- steps and sport ----------
    day("palin", "Palindrome Pedestrian", "Log a step count that reads the same backwards", "Never odd or even.", 3, Cat.HEALTH, "steps", true) { l(it).steps?.toInt()?.let { s -> s >= 1000 && "$s" == "$s".reversed() && "steps" !in l(it).auto } == true }
    day("s12345", "One Two Three Four Five", "Log exactly 12,345 steps", "Same as the code on your luggage.", 4, Cat.HEALTH, "steps", true) { l(it).steps == 12345.0 }
    day("jackpot", "Jackpot", "Log 7,777 or 11,111 steps", "Please collect your sore feet at the counter.", 4, Cat.HEALTH, "steps", true) { l(it).steps.let { s -> s == 7777.0 || s == 11111.0 } }
    day("resolve", "The 1 January Gym Crowd", "Work out on 1 January", "See you on the second?", 3, Cat.HEALTH, "gym", true) { on(it, 1, 1) && l(it).workout }
    day("santa", "Santa's Personal Trainer", "Work out on Christmas Day", "He cancelled. You didn't.", 4, Cat.HEALTH, "gym", true) { on(it, 12, 25) && l(it).workout }
    day("gym3", "Pays Rent at the Gym", "Train for three hours in one day", "Your mail gets delivered there now.", 3, Cat.HEALTH, "gym", true) { (l(it).workoutMin ?: 0) >= 180 }
    day("five", "To the Metre", "Run exactly 5.00 km", "You circled the block for that, admit it.", 3, Cat.HEALTH, "run", true) { l(it).runKm == 5.0 }
    day("halfm", "Half Mad", "Run 21.1 km in one go", "The other half is the marathon.", 3, Cat.HEALTH, "run", true) { (l(it).distance ?: 0.0) >= 21.0975 }
    day("maraton", "Pheidippides", "Run a full marathon in one day", "He didn't have an app. Or knees, afterwards.", 4, Cat.HEALTH, "competition", true) { (l(it).distance ?: 0.0) >= 42.195 }
    day("thief", "What Did You Steal", "Run 3 km or more, faster than 4:00 per km", "Officer, they went that way. Fast.", 4, Cat.HEALTH, "speed", true) { (l(it).distance ?: 0.0) >= 3 && pace(it).let { p -> p.ok && p < 4 } }
    day("scenic", "The Scenic Route", "Finish a run slower than 10:00 per km", "A snail waved. You waved back.", 3, Cat.HEALTH, "run", true) { pace(it).let { p -> p.ok && p > 10 } }
    day("onek", "It Still Counts", "Log a run shorter than one kilometre", "To the fridge is also a distance.", 3, Cat.HEALTH, "run", true) { (l(it).distance ?: 0.0).let { k -> k > 0 && k < 1 } }
    // ---------- food and water ----------
    day("leet", "Leet Eats", "Log exactly 1,337 kcal", "H4ck3d your lunch.", 4, Cat.NUTR, "code", true) { l(it).kcal == 1337.0 }
    day("feast5", "Thanksgiving for One", "Eat 5,000 kcal in a day", "The turkey never stood a chance.", 3, Cat.NUTR, "eating out", true) { e[S.KCAL][it] >= 5000 }
    day("sub", "Submarine", "Drink five litres in a day", "Periscope up. Bathroom's on the left.", 3, Cat.NUTR, "water", true) { e[S.WATER][it] >= 5000 }
    day("chicken", "Chicken Extinction Event", "Eat 250 g of protein in a day", "The survivors have formed a union.", 3, Cat.NUTR, "protein", true) { (l(it).protein ?: 0.0) >= 250 }
    day("pasta", "Pasta la Vista", "Eat 600 g of carbs in a day", "You'll be back. For seconds.", 4, Cat.NUTR, "carbs", true) { (l(it).carbs ?: 0.0) >= 600 }
    day("treat", "Trick and Treat", "Go 500 kcal over your target on Halloween", "Taxes on the children's candy.", 4, Cat.NUTR, "candy", true) { on(it, 10, 31) && e.goal(G.KCAL)[it].let { t -> t.ok && e[S.KCAL][it] >= t + 500 } }
    // ---------- head ----------
    day("party", "Party Animal", "Study five hours on a Saturday", "The books had bottle service.", 3, Cat.PROD, "study", true) { e.wd[it] == 6 && e[S.STUDY][it] >= 5 }
    day("grinch", "The Grinch's Homework", "Study on Christmas Day", "Your heart grew three credits that day.", 4, Cat.PROD, "homework", true) { on(it, 12, 25) && e[S.STUDY][it] > 0 }
    day("study10", "Send Help and Snacks", "Study ten hours in a day", "Snacks first.", 3, Cat.PROD, "study", true) { e[S.STUDY][it] >= 10 }
    day("study13", "Human Textbook", "Study thirteen hours in a day", "Please don't let anyone highlight you.", 4, Cat.PROD, "study", true) { e[S.STUDY][it] >= 13 }
    day("absent", "Physically Present", "Study two hours with 20% focus or less", "The chair learned a lot.", 3, Cat.PROD, "focus", true) { e[S.STUDY][it] >= 2 && e[S.FOCUS][it].let { f -> f.ok && f <= 20 } }
    day("monday", "Case of the Mondays, Cured", "Mood 10 on a Monday", "Garfield has blocked you.", 3, Cat.MOOD, "mood", true) { e.wd[it] == 1 && e[S.MOOD][it] >= 10 }
    day("tuesday", "Tuesday Is the New Friday", "Sociability 10 on a Tuesday", "Wednesday is worried.", 3, Cat.MOOD, "social", true) { e.wd[it] == 2 && e[S.SOCIAL][it] >= 10 }
    day("triple7", "Lucky Sevens", "Mood, sociability and productivity all exactly 7", "Three cherries, emotionally.", 3, Cat.MOOD, "joy", true) { l(it).let { x -> x.mood == 7.0 && x.social == 7.0 && x.prod == 7.0 } }
    one("yoyo", "Yo-Yo", "Mood up, down, up, down for six days", "Walk the dog. It might help.", 3, Cat.MOOD, "stability", "Secrets", true, 6) { d -> var b = 0; var n = 0; var s = 0.0; for (i in 1 until d.e.n) { val x = d.e[S.MOOD][i] - d.e[S.MOOD][i - 1]; n = if (!x.ok || abs(x) < 1) 0 else if (sign(x) == -s) n + 1 else 2; s = if (x.ok) sign(x) else 0.0; b = max(b, n) }; b }
    // ---------- screens ----------
    day("fifty", "Fifty-Fifty", "Exactly as much screen time as sleep", "Perfectly balanced. Terribly balanced.", 4, Cat.SCREEN, "balance", true) { asleep(it).let { v -> v.ok && v > 0 && abs(v - e[S.SCREEN][it]) < .009 } }
    day("nophone", "What Phone", "Zero minutes of phone time", "And how did you log this? Exactly.", 4, Cat.SCREEN, "phone", true) { l(it).phone == 0 && "phone" !in l(it).auto }
    day("vitd", "Vitamin D, Denied", "Eight hours of screen on 21 June", "The longest day of the year asked about you.", 4, Cat.SCREEN, "wake", true) { on(it, 6, 21) && e[S.SCREEN][it] >= 8 }
    // ---------- money ----------
    day("onebuck", "Big Spender", "Buy something for one leu or less", "Easy there, moneybags.", 3, Cat.FIN, "cash", true) { buys(it).any { t -> t.amount > 0 && t.amount <= 1 } }
    one("p99", "They Got You With the 99", "Three purchases that end in .99", "It was basically free. Plus one ban.", 3, Cat.FIN, "sale", "Secrets", true, 3) { d -> d.d.txs.count { it.type == "Expense" && (it.amount * 100).roundToLong() % 100 == 99L } }
    day("cardio", "Retail Cardio", "Six purchases in one day", "Your card is sweating.", 3, Cat.FIN, "card", true) { buys(it).size >= 6 }
    day("shop", "Did You Buy the Shop", "Spend 4,000 lei in one day", "Do you at least get a name tag?", 4, Cat.FIN, "spend", true) { e[S.SPENT][it] >= 4000 }
    day("hands", "Look, Don't Touch", "Get paid and spend nothing that day", "It's still warm. Leave it.", 3, Cat.FIN, "income", true) { e[S.INCOME][it] > 0 && buys(it).isEmpty() && e.nospend[it] == 1.0 }
    one("remorse", "Buyer's Remorse", "Log an impulse purchase with a joy of 1", "It looked different in the shop. So did you.", 3, Cat.FIN, "regret", "Secrets", true) { d -> d.d.txs.count { it.kind == "Impulse" && it.joy == 1 } }
    // ---------- habits ----------
    day("zombie", "Disciplined Zombie", "Tick every habit after less than five hours of sleep", "Braaains. And ten pages.", 4, Cat.HABITS, "all done", true) { asleep(it).let { v -> v.ok && v < 5 } && e.habitTotal[it] > 0 && e[S.HABITN][it] >= .999 }
    day("rebel", "Rules Are Suggestions", "Tick no habit at all and still score 60", "Don't tell the others.", 3, Cat.HABITS, "habit", true) { e.habitTotal[it] >= 2 && e[S.HABITN][it].let { v -> v.ok && v <= 0.0 } && life(it) >= 60 }
    // ---------- the score ----------
    day("life100", "Suspiciously Perfect", "A Life Score of exactly 100", "Internal Affairs would like a word.", 4, null, "life score", true) { life(it) >= 100 }
    day("icarus", "Icarus", "Drop 35 points from one day to the next", "Great view up there, though.", 3, null, "red run", true) { it > 0 && e[S.LIFE][it - 1] - e[S.LIFE][it] >= 35 }
    one("groundhog", "Groundhog Day", "The same Life Score four days in a row", "The same Life Score four days in a row. The same Life Score...", 4, null, "bounce", "Secrets", true, 4) { d -> var b = 0; var n = 0; var p = -2; for (i in 0 until d.e.n) { val v = d.life(i); n = if (v < 0) 0 else if (v == p) n + 1 else 1; p = v; b = max(b, n) }; b }
    day("twin", "Calendar Twin", "A Life Score that matches the day of the month", "Not a great score. A great coincidence.", 4, null, "today", true) { life(it) == e.date(it).date().dayOfMonth }
    one("fullhouse", "Royal Flush", "Every category at 90 or more on one day", "The house does not always win.", 4, icon = "competition", group = "Secrets", secret = true) { d -> if (d.e.cats.size >= 4 && d.ix.any { i -> d.e.cats.all { d.e[S.of(it)][i] >= 90 } }) 1 else 0 }
    day("blackcat", "Black Cat Whisperer", "Score 85 on a Friday the 13th", "You walked under a ladder and it apologised.", 4, null, "early warning", true) { life(it) >= 85 && e.date(it).date().let { t -> t.dayOfMonth == 13 && t.dayOfWeek.value == 5 } }
    // ---------- the calendar ----------
    day("may4", "May the Log Be With You", "Log on 4 May", "Do or do not. You did.", 3, null, "fun", true) { on(it, 5, 4) }
    day("dec1", "La Mulți Ani, România", "Log on 1 December", "Fasole cu ciolan counts as protein.", 3, null, "gift", true) { on(it, 12, 1) }
    day("dec31", "Last One Out", "Log on 31 December", "Turn off the year when you leave.", 3, null, "event", true) { on(it, 12, 31) }
    // ---------- notes ----------
    one("novel", "War and Peace", "Write a note of 600 characters", "Mostly peace, we hope.", 3, null, "journal", "Secrets", true, 600) { d -> d.ix.maxOfOrNull { d.l(it).note.trim().length } ?: 0 }
    one("haiku", "Poet of Few Words", "Write a note that is a single word", "Yes.", 3, null, "note", "Secrets", true) { d -> d.ix.count { d.l(it).note.trim().let { n -> n.isNotEmpty() && n.none(Char::isWhitespace) } } }
    one("pizza", "Pizza Is a Love Language", "Mention pizza in five notes", "And you speak it fluently.", 3, null, "eating out", "Secrets", true, 5) { it.wrote("pizza") }
    one("tired", "We Noticed", "Write that you're tired in ten notes", "Go to bed. That's the whole achievement.", 4, null, "late nights", "Secrets", true, 10) { it.wrote("tired", "exhausted", "sleepy", "obosit", "somn") }
    // ---------- the app itself ----------
    app("pop", "Pop Quiz", "Pop 10 bubbles", "Question one: was that fun?", 0, "joy", true, 10); app("pop", "Bubble Wrap Therapist", "Pop 100 bubbles", "Cheaper than the real thing.", 2, "joy", true, 100); app("pop", "The Last Bubble Bender", "Pop 1,000 bubbles", "Somewhere, a bathtub is very flat.", 4, "joy", true, 1000)
    app("share", "Look at Me", "Share a recap as a picture", "And they did look.", 1, "social"); app("share", "Influencer, Unpaid", "Share ten recap pictures", "Use code LIFE for zero percent off.", 3, "social", need = 10)
    app("lang", "Polyglot, Sort Of", "Switch the language five times", "Bună. Hi. Bună again.", 3, "language", true, 5); app("sample", "Living Someone Else's Life", "Open the sample data three times", "Their life isn't real. Yours is better.", 3, "sample", true, 3); app("wishes", "Make a Wish", "Open the app at exactly 11:11", "We'd tell you ours, but then it won't ship.", 4, "time", true)
    app("knock", "Patience Is a Virtue", "Knock on the lock ten times", "It's a calendar, not a door.", 3, "reset", true, 10); app("later", "Tomorrow, Definitely", "Say you'll transform your life tomorrow", "And yet, here we are. Today.", 3, "tomorrow", true); app("sudo", "Permission Denied", "Try to become the admin", "This incident will be reported. To nobody.", 4, "code", true); app("theme", "Commitment Issues, Now in Colour", "Change the theme fifteen times", "It was fine the first time.", 3, "theme", true, 15)
}

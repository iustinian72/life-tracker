package com.lifetracker.app.engine

import kotlin.math.*

private fun Deeds.at(i: Int, m: Int, d: Int) = e.date(i).date().let { it.monthValue == m && it.dayOfMonth == d }
/** Bedtime in minutes with the small hours counted after midnight. */
private fun Deeds.bed(i: Int) = l(i).bed?.let { if (it < 720) it + 1440 else it }
private fun Deeds.spent(i: Int) = d.txs.filter { it.date == e.date(i) && it.type == "Expense" }
private fun Deeds.said(vararg w: String) = ix.count { i -> l(i).note.lowercase().let { n -> w.any { it in n } } }

/** Achievements that would tell a friend more than Versus promises: money, hard days and what was written in notes. */
val Feat.quiet get() = cat == Cat.FIN || id.startsWith("j_") || id in setOf("mood1", "hermit", "tired", "pizza", "coffee10", "bday", "snow", "novel", "haiku")

/** The third batch: a few long roads that stay visible, and many small coincidences that don't. */
internal fun B.wild() {
    // ---------- long roads ----------
    tiers("wk", "Showing up", null, "week", { if (it == "1") "Log a full week, Monday to Sunday" else "Log $it full weeks, Monday to Sunday" }, listOf(1, 0, "Full Set of Socks", "One for every day. All of them matching."), listOf(4, 1, "Four for Four", "A month of not losing track."), listOf(12, 2, "Quarterly Report", "Shareholders are pleased. You're the shareholder."), listOf(26, 3, "Half a Year of Mondays", "And the other six days, to be fair."), listOf(52, 4, "Calendar, Completed", "There is no day left to discover.")) { d -> d.ix.count { i -> i >= 6 && d.e.wd[i] == 7 && (i - 6..i).all { d.e.logged[it] } } }
    tiers("mon", "Showing up", null, "early warning", { "Log on $it Mondays" }, listOf(5, 0, "Monday, Defeated", "It will be back in six days."), listOf(20, 1, "Mondays Fear You", "They've started arriving quietly."), listOf(45, 2, "Garfield's Nemesis", "He wanted you to hate them. You didn't.")) { d -> d.days { d.e.wd[it] == 1 } }
    tiers("ww", "Adding up", Cat.HEALTH, "workout", { "Train on $it days" }, listOf(5, 0, "Sweat Equity", "Invest early."), listOf(25, 1, "Sore Subject", "Stairs are a topic we avoid now."), listOf(75, 2, "Gravity's Rival", "It keeps pulling. You keep lifting."), listOf(150, 3, "Part-Time Superhero", "The cape is in the wash.")) { d -> d.days { d.l(it).workout } }
    tiers("up", "Adding up", Cat.HEALTH, "wake", { "Get up before seven on $it days" }, listOf(5, 0, "Worm Located", "The early bird sends regards."), listOf(25, 1, "Worm Supplier", "Bulk orders welcome."), listOf(80, 2, "Worm Monopoly", "The other birds have hired lawyers.")) { d -> d.days { i -> d.l(i).wake.let { it != null && it in 120 until 420 } } }
    tiers("joy", "Adding up", Cat.MOOD, "mood", { "Mood 8 or better on $it days" }, listOf(5, 0, "Smile Lines", "The good kind of wrinkle."), listOf(30, 1, "Golden Retriever Energy", "Who's a good human?"), listOf(100, 2, "Professional Optimist", "The glass is full. It's half air.")) { d -> d.days { d.e[S.MOOD][it] >= 8 } }
    tiers("ns", "Adding up", Cat.FIN, "no-spend", { "Spend nothing on $it days" }, listOf(5, 0, "Window Shopper", "The windows were lovely."), listOf(30, 1, "Frugal Gourmet", "Tap water, vintage this year."), listOf(100, 2, "The Bank Sends Flowers", "They miss your transactions.")) { d -> d.days { d.e.nospend[it] == 1.0 } }
    tiers("fo", "Adding up", Cat.PROD, "focus", { "Focus of 90% or more on $it days" }, listOf(5, 0, "Phone, Face Down", "It thinks it did something wrong."), listOf(30, 1, "Blinkers On", "Horses recommend them."), listOf(90, 2, "Nobody's Home", "Please leave a message after the exam.")) { d -> d.days { d.e[S.FOCUS][it] >= 90 } }
    tiers("far", "Moments", Cat.HEALTH, "run", { "Run $it km in one go" }, listOf(3, 0, "Past the Corner", "The neighbours waved."), listOf(8, 1, "Past the Town Sign", "Technically you emigrated."), listOf(12, 2, "Past the Point of Sense", "Your legs would like a meeting.")) { d -> d.ix.maxOfOrNull { (d.l(it).distance ?: 0.0).toInt() } ?: 0 }
    one("own200", "Museum Wing", "Collect 200 achievements", "Named after you. Entry is free.", 4, null, "record", "Exploring", need = 200) { it.d.feats.size }

    // ---------- the calendar ----------
    day("martie", "String Attached", "Log on 1 March", "A red one and a white one.", 3, null, "gift", true) { at(it, 3, 1) }
    day("cupid", "Cupid's Lucky Shot", "Mood 9 or better on Valentine's Day", "He was aiming at someone else.", 4, Cat.MOOD, "partner", true) { at(it, 2, 14) && e[S.MOOD][it] >= 9 }
    day("roses", "Roses Are Red, My Wallet Is Safe", "Spend nothing on Valentine's Day", "Love is free. Dinner isn't.", 4, Cat.FIN, "no-spend", true) { at(it, 2, 14) && e.nospend[it] == 1.0 }
    day("sarmale", "Stack Overflow, but Sarmale", "Eat 4,000 kcal on Christmas Day", "Grandma still asked if you were hungry.", 4, Cat.NUTR, "eating out", true) { at(it, 12, 25) && e[S.KCAL][it] >= 4000 }
    day("witch", "The Witching Hour", "Go to bed after two on the night of Halloween", "The broom was parked outside.", 3, Cat.HEALTH, "late nights", true) { (at(it, 10, 31) || at(it, 11, 1)) && bed(it).let { b -> b != null && b in 1560..2000 } }
    day("jan1", "First Mistake of the Year", "Go to bed after three on New Year's night", "An excellent start.", 3, Cat.HEALTH, "bedtime", true) { at(it, 1, 1) && bed(it).let { b -> b != null && b in 1620..2100 } }
    day("june21", "Endless Day", "Walk 15,000 steps on 21 June", "The sun clocked out before you did.", 4, Cat.HEALTH, "steps", true) { at(it, 6, 21) && e[S.STEPS][it] >= 15000 }
    // ---------- numbers that shouldn't happen ----------
    day("s3141", "Easy as Pi", "Log exactly 3,141 steps", "You stopped walking at the decimal point.", 4, Cat.HEALTH, "steps", true) { l(it).steps == 3141.0 }
    day("s10001", "One More for Luck", "Log exactly 10,001 steps", "Nobody does this by accident.", 4, Cat.HEALTH, "steps", true) { l(it).steps == 10001.0 }
    day("s9999", "So Close It Hurts", "End a day between 9,900 and 9,999 steps", "The kitchen was right there.", 3, Cat.HEALTH, "steps", true) { l(it).steps.let { s -> s != null && s >= 9900 && s < 10000 } }
    day("samelegs", "Copy-Paste Legs", "The same step count two days in a row", "We have questions. The legs have none.", 4, Cat.HEALTH, "steps", true) { it > 0 && l(it).steps.let { s -> s != null && s >= 1000 && s == l(it - 1).steps && s % 100 != 0.0 } }
    day("ten", "Ten Out of Ten", "Run exactly 10.00 km", "The last ten metres were in the hallway.", 3, Cat.HEALTH, "run", true) { l(it).runKm == 10.0 }
    day("scr404", "Screen Time Not Found", "Spend exactly 4 h 04 on your phone", "Please refresh your evening.", 4, Cat.SCREEN, "phone", true) { l(it).phone == 244 }
    day("piano", "Grand Piano", "A Life Score of exactly 88", "One for every key.", 3, null, "life score", true) { val v = e[S.LIFE][it]; v.ok && v.roundToInt() == 88 }
    day("hundred", "Not a Cent out of Place", "Buy something for exactly 100 lei", "The card reader sighed with relief.", 3, Cat.FIN, "cash", true) { spent(it).any { t -> t.amount == 100.0 } }
    day("devil", "The Cashier Blinked Twice", "Buy something for exactly 66.60 lei", "They still said have a nice day.", 4, Cat.FIN, "card", true) { spent(it).any { t -> abs(t.amount - 66.6) < .001 } }
    one("usual", "The Usual, Please", "Five purchases for the same amount", "They know your name by now.", 3, Cat.FIN, "sale", "Secrets", true, 5) { d -> d.d.txs.filter { it.type == "Expense" && it.amount >= 2 }.groupingBy { it.amount }.eachCount().values.maxOrNull() ?: 0 }
    // ---------- sleep and mood ----------
    day("jetlag", "Jet Lag Without the Jet", "Bedtime moves by five hours from one night to the next", "Your suitcase is confused.", 3, Cat.HEALTH, "bedtime", true) { i -> i > 0 && bed(i).let { a -> val b = bed(i - 1); a != null && b != null && abs(a - b) >= 300 } }
    day("debt", "Compound Interest", "Sleep ten hours after a night under five", "Debt repaid. The bank says thank you.", 3, Cat.HEALTH, "sleep", true) { it > 0 && e[S.SLEEP][it] >= 10 && e[S.SLEEP][it - 1].let { v -> v.ok && v < 5 } }
    day("friday", "Friday Night Lights Out", "In bed before ten on a Friday", "The party was the pillow.", 3, Cat.HEALTH, "bed", true) { e.wd[it] == 5 && l(it).bed.let { b -> b != null && b in 1080 until 1320 } }
    day("shrug", "The Shrug", "Mood, sociability and productivity all exactly 5", "A day. It occurred.", 3, Cat.MOOD, "balance", true) { l(it).let { x -> x.mood == 5.0 && x.social == 5.0 && x.prod == 5.0 } }
    day("straight", "A Small Straight", "Mood, sociability and productivity one after another, like 6, 7, 8", "Poker face optional.", 3, Cat.MOOD, "trend", true) { l(it).let { x -> x.mood != null && x.social == x.mood + 1 && x.prod == x.mood + 2 } }
    day("tens", "Please Bottle This", "Mood, sociability and productivity all 10", "Keep one for February.", 4, Cat.MOOD, "joy", true) { l(it).let { x -> x.mood == 10.0 && x.social == 10.0 && x.prod == 10.0 } }
    day("back", "Look Who's Back", "Come back after two weeks away", "We kept your seat warm.", 2, null, "bounce", true) { i -> ix.indexOf(i).let { k -> k > 0 && i - ix[k - 1] >= 15 } }
    // ---------- notes ----------
    one("coffee10", "Espresso Yourself", "Mention coffee in ten notes", "In italics, for the aroma.", 3, null, "coffee", "Secrets", true, 10) { it.said("coffee", "cafea") }
    one("bday", "Level Up", "Write about a birthday", "+1 wisdom. -1 knees.", 3, null, "gift", "Secrets", true) { it.said("birthday", "ziua mea", "ziua de naștere") }
    one("snow", "Let It Log", "Write about snow", "The cold never bothered your streak anyway.", 3, null, "note", "Secrets", true) { it.said("snow", "zăpad", "zapad", "ninge", "ninsoare") }
    // ---------- the app itself ----------
    one("editions", "One of Them Is the Real You", "Try all four versions of the app", "The other three are understudies.", 2, null, "theme", "Secrets", true, 4) { d -> listOf("PICO", "LITE", "CORE", "ACE").count { d.mark("ed$it") > 0 } }
    app("changes", "Reads the Patch Notes", "Open the changelog", "All one of you. We appreciate it.", 1, "guide"); app("discard", "On Second Thought", "Discard a change five times instead of applying it", "It's fine. We saw nothing.", 2, "bounce", true, 5)
    one("rematch", "Unfinished Business", "Battle the same person on five different days", "At this point it's a tradition.", 3, null, "competition", "Exploring", need = 5) { d -> d.d.rivals.maxOfOrNull { it.met.size } ?: 0 }
    one("photo", "Photo Finish", "End a battle in a draw", "Both of you win. Both of you are annoyed.", 4, null, "competition", "Secrets", true) { d -> if (d.d.rivals.any { r -> r.met.any { it.won == it.lost && it.won > 0 } }) 1 else 0 }
}

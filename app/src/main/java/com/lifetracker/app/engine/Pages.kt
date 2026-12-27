package com.lifetracker.app.engine

/** Days with a note that uses one of these words. A star at the end means any ending. */
private fun Deeds.wrote(vararg w: String): Int { val whole = w.filter { !it.endsWith("*") }.toSet(); val start = w.filter { it.endsWith("*") }.map { it.dropLast(1) }; return words.values.count { l -> l.any { x -> x in whole || start.any { x.startsWith(it) } } } }
private fun Deeds.date(i: Int, m: Int, d: Int) = e.date(i).date().let { it.monthValue == m && it.dayOfMonth == d }
private fun Deeds.mood(i: Int) = l(i).mood

/** The journal. What somebody wrote is private, so none of these ever show up in Versus. */
internal fun B.pages() {
    fun a(id: String, name: String, how: String, joke: String, r: Int, need: Int = 1, icon: String = "journal", secret: Boolean = false, f: (Deeds) -> Int) = one("j_$id", name, how, joke, r, null, icon, if (secret) "Secrets" else "Journal", secret, need, f)
    fun note(id: String, name: String, how: String, joke: String, r: Int, f: Deeds.(Int, String) -> Boolean) = a(id, name, how, joke, r, 1, "note", true) { d -> if (d.notes.any { (i, t) -> d.f(i, t) }) 1 else 0 }
    fun word(id: String, name: String, how: String, joke: String, r: Int, n: Int, vararg w: String) = a(id, name, how, joke, r, n, "note", true) { it.wrote(*w) }
    // ---------- long roads ----------
    tiers("j_words", "Journal", null, "journal", { "Write $it words in total" }, listOf(200, 0, "Ink on the Fingers", "Digitally speaking."), listOf(2500, 1, "Short Story", "Based on true events. Loosely."), listOf(10000, 2, "Novella", "The main character is relatable."), listOf(25000, 3, "Looking for a Publisher", "One rejection letter so far, from you."), listOf(50000, 4, "The Great Personal Novel", "Critics call it very specific.")) { d -> d.words.values.sumOf { it.size } }
    tiers("j_row", "Journal", null, "streak", { "Write a note $it days in a row" }, listOf(3, 0, "Trilogy", "The third one is always the weakest."), listOf(7, 1, "Seven Chapters", "Some of them were mostly lunch."), listOf(14, 2, "Can't Put It Down", "It's your own diary. Of course."), listOf(30, 3, "Method Writer", "You live it first. Impressive research."), listOf(100, 4, "The Pen Is Tired", "It asked for a weekend.")) { d -> d.row { it in d.notes } }
    tiers("j_tags", "Journal", null, "tag", { "Use $it different tags" }, listOf(3, 0, "#started", "#nofilter #notes"), listOf(10, 1, "Filing Cabinet", "Third drawer sticks a little."), listOf(25, 2, "Librarian of Yourself", "Shhh."), listOf(50, 4, "Dewey Would Be Proud", "Decimals coming soon.")) { d -> d.notes.values.flatMapTo(HashSet()) { Diary.tags(it) }.size }
    tiers("j_one", "Journal", null, "note", { "Write $it words in one note" }, listOf(40, 0, "A Whole Paragraph", "Your teacher just felt something."), listOf(150, 1, "It Was a Long Day", "And here is all of it."), listOf(300, 2, "Page Two", "Turn over. There's more."), listOf(700, 3, "The Extended Cut", "With commentary by the director.")) { d -> d.words.values.maxOfOrNull { it.size } ?: 0 }
    // ---------- worth trying ----------
    a("month", "Nothing Left Unsaid", "Write a note on every day of a calendar month", "Even the boring Tuesday. Especially the boring Tuesday.", 3) { d -> if (d.notes.keys.groupingBy { d.e.date(it).date().let { x -> x.year * 100 + x.monthValue } }.eachCount().any { (k, n) -> n == java.time.YearMonth.of(k / 100, k % 100).lengthOfMonth() }) 1 else 0 }
    a("cast", "Recurring Character", "Use the same tag on 15 days", "They're asking for a raise this season.", 2, 15, "tag") { d -> d.notes.values.flatMap { Diary.tags(it) }.groupingBy { it }.eachCount().values.maxOrNull() ?: 0 }
    a("five", "Hashtag Blessed", "Put five tags in one note", "#so #many #thoughts", 1, 5, "tag") { d -> d.notes.values.maxOfOrNull { Diary.tags(it).size } ?: 0 }
    a("good", "Found the Good Stuff", "Have a tag whose days average a mood of 8 or more, over five days", "Do more of that. That was the science.", 2, 1, "joy") { d -> if (d.notes.entries.flatMap { (i, t) -> Diary.tags(t).map { it to d.mood(i) } }.filter { it.second != null }.groupBy({ it.first }, { it.second!! }).any { it.value.size >= 5 && it.value.average() >= 8 }) 1 else 0 }
    a("hard", "The Page Can Take It", "Write on five days with a mood of 4 or less", "Good place to put it down.", 1) { d -> d.notes.keys.count { i -> d.mood(i).let { it != null && it <= 4 } }.let { if (it >= 5) 1 else 0 } }
    a("rainy", "For the Rainy Days", "Write on 10 days with a mood of 8 or more", "Stored in a cool, dry place.", 1, 10, "joy") { d -> d.notes.keys.count { i -> d.mood(i).let { it != null && it >= 8 } } }
    a("year", "Same Time Last Year", "Write on the same date in two different years", "You had worse hair. We assume.", 3, 1, "calendar") { d -> if (d.notes.keys.map { d.e.date(it).date() }.groupBy { it.monthValue * 100 + it.dayOfMonth }.any { it.value.size > 1 }) 1 else 0 }
    a("first", "Chapter One", "Write a note on 1 January", "It was a cold and slightly hungover morning.", 1, 1, "journal") { d -> if (d.notes.keys.any { d.date(it, 1, 1) }) 1 else 0 }
    a("last", "The End of Volume One", "Write a note on 31 December", "The sequel starts in a few hours.", 2, 1, "journal") { d -> if (d.notes.keys.any { d.date(it, 12, 31) }) 1 else 0 }
    a("ask", "Since You Asked", "Answer one of the journal's questions", "It's a good listener. No ears, though.", 0, 1, "question") { it.mark("asked") }
    a("press", "Press Conference", "Answer 20 of the journal's questions", "No further questions. Until tomorrow.", 2, 20, "question") { it.mark("asked") }
    a("find", "I Know I Wrote It Somewhere", "Search your notes", "It was under the sofa cushions of March.", 0, 1, "search") { it.mark("notefind") }
    a("flash", "Previously, on Your Life", "Open the note from a month, half a year or a year ago", "The plot makes more sense now.", 1, 1, "history") { it.mark("flashback") }
    // ---------- they find you ----------
    a("next", "Next Question, Please", "Ask the journal for other questions 10 times", "It's running out of ways to say how are you.", 2, 10, "question", true) { it.mark("otherq") }
    note("caps", "Inside Voice, Please", "Write a whole note in capital letters", "THE NEIGHBOURS KNOW ABOUT YOUR DAY NOW.", 3) { _, t -> t.count { it.isLetter() } >= 12 && t.none { it.isLowerCase() } }
    note("bang", "Somebody Had Coffee", "Use five exclamation marks in one note", "We're excited too!!!!!", 2) { _, t -> t.count { it == '!' } >= 5 }
    note("emoji", "Hieroglyphs", "Write a note without a single letter or number", "Archaeologists will argue about this one.", 3) { _, t -> t.none { it.isLetterOrDigit() } }
    note("digits", "The Vault Is Open", "Write a note that is only a number", "We won't ask what it unlocks.", 3) { _, t -> t.any { it.isDigit() } && t.none { it.isLetter() } }
    note("dots", "To Be Continued", "End a note with three dots", "And then...", 2) { _, t -> t.endsWith("...") || t.endsWith("…") }
    note("ques", "Asking for a Friend", "End a note with a question mark", "The diary doesn't know either.", 2) { _, t -> t.endsWith("?") }
    note("three", "Almost a Haiku", "Write a note of exactly three lines", "Syllables were not counted. They never are.", 3) { _, t -> t.lines().filter { it.isNotBlank() }.size == 3 }
    note("drabble", "Exactly One Hundred", "Write a note of exactly 100 words", "Not one word more. Not even this", 4) { i, _ -> words.getValue(i).size == 100 }
    note("noth", "An Episode About Nothing", "Write that nothing happened, in four words or fewer", "Ratings went up.", 3) { i, _ -> words.getValue(i).let { w -> w.size in 1..4 && w.any { it == "nothing" || it == "nimic" } } }
    note("obv", "Captain Obvious", "Mention Monday in a note, on a Monday", "Thank you, Captain.", 3) { i, _ -> e.wd[i] == 1 && words.getValue(i).any { it == "monday" || it == "luni" || it == "lunea" } }
    note("longw", "Swallowed a Dictionary", "Use a word of 18 letters or more", "Bless you.", 3) { i, _ -> words.getValue(i).any { w -> w.count { it.isLetter() } >= 18 && w.all { it.isLetter() } } }
    note("fox", "The Quick Brown Fox", "Use all 26 letters of the alphabet in one note", "The lazy dog sends regards.", 4) { _, t -> t.lowercase().filter { it in 'a'..'z' }.toSet().size == 26 }
    note("dear", "Old School", "Start a note with Dear", "Sealed with wax and an update.", 3) { i, _ -> words.getValue(i).firstOrNull() in setOf("dear", "dragă", "draga", "dragul") }
    note("haha", "Audience of One", "Laugh in a note", "You had to be there. You were.", 2) { i, _ -> words.getValue(i).any { "haha" in it || "hihi" in it } }
    a("copy", "Copy, Paste, Live", "Write the same note on two different days", "The days were identical. Prove otherwise.", 3, 1, "note", true) { d -> if (d.notes.values.filter { it.length >= 4 }.groupingBy { it.lowercase() }.eachCount().any { it.value > 1 }) 1 else 0 }
    word("dream", "It Was All a Dream", "Write about a dream", "The teeth fell out again, didn't they?", 2, 1, "dream", "dreams", "dreamed", "dreamt", "visat", "visul", "visez", "coșmar*", "cosmar*", "nightmare*")
    word("cat", "The Cat Walked over This", "Mention a cat in three notes", "asdfghjkl;", 3, 3, "cat", "cats", "kitten*", "pisic*", "motan*")
    word("dog", "Goodest Entry", "Mention a dog in three notes", "Who's a good diary? You are.", 3, 3, "dog", "dogs", "puppy", "puppies", "câine*", "caine*", "câini*", "cățel*", "catel*")
    word("rain", "Dramatic Weather", "Mention rain in five notes", "It always rains when the hero is thinking.", 3, 5, "rain*", "plou*", "ploaie", "ploaia", "ploi")
    word("exam", "Academic Weapon", "Mention an exam in five notes", "Slightly dull. Being sharpened.", 3, 5, "exam*", "teză", "teza", "teze", "bac", "bacul", "midterm*")
    word("beach", "Sand in the Keyboard", "Write about the beach", "It will be there until October.", 3, 1, "beach*", "seaside", "plaj*", "litoral*")
    word("hill", "The View Was Worth It", "Write about the mountains", "The knees would like to comment.", 3, 1, "mountain*", "munte*", "munți*", "munti*")
    word("gran", "Grandma-Approved", "Write about a grandmother", "You look thin. Eat something.", 3, 1, "grandma*", "grandmother*", "granny", "nana", "bunica*", "bunicii", "buni")
    word("pals", "Supporting Cast", "Mention friends in 10 notes", "They'd like better lines.", 2, 10, "friend*", "prieten*")
    word("thanks", "Counted Blessings", "Be grateful in 10 notes", "You're welcome. Wait, it wasn't us.", 2, 10, "grateful", "thankful", "gratitude", "recunoscăt*", "recunoscat*", "recunoștin*", "recunostin*")
    word("tomo", "Future You's Problem", "Mention tomorrow in 10 notes", "Future you has seen the message.", 3, 10, "tomorrow", "mâine", "maine")
    word("fin", "About Time", "Write finally in five notes", "We were starting to worry.", 3, 5, "finally", "sfârșit", "sfarsit")
    word("music", "Now Playing", "Mention a song or a concert in five notes", "It's stuck in our head too.", 3, 5, "song*", "concert*", "melodi*", "piesă", "piesa", "cântec*", "cantec*")
    word("trip", "Are We There Yet", "Write about a trip", "Window seat, obviously.", 2, 1, "trip", "trips", "travel*", "excursi*", "vacanț*", "vacant*", "holiday*", "călători*", "calatori*")
}

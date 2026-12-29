package com.lifetracker.app.engine

/*
 * More of what the two say. Pets.kt draws them and holds the lines of their first day; everything about flying, praise and the time of day is here.
 */

/** Words for special moments. [top]: a new flight record. [won]: you earned something, from small to large. */
class Air(val flying: List<String>, val bump: List<String>, val roof: List<String>, val clean: List<String>, val flop: List<String>, val caught: List<String>, val top: List<String>, val won: List<String>, val swapped: List<String>, val times: Map<String, List<String>>)

/** A name for the moment: "late", "early", "monday", "friday", "weekend", or a day of the year they care about. */
fun momentOf(day: Int, hour: Int): String { val d = day.date(); return when { d.monthValue == 8 && d.dayOfMonth == 8 -> "catday"; d.monthValue == 8 && d.dayOfMonth == 26 -> "dogday"; d.monthValue == 12 && d.dayOfMonth in 24..26 -> "xmas"; d.monthValue == 1 && d.dayOfMonth == 1 -> "newyear"; hour in 0..4 -> "late"; fullMoon(day) && hour >= 19 -> "moon"; hour in 5..6 -> "early"; d.dayOfWeek.value == 1 -> "monday"; d.dayOfWeek.value == 5 -> "friday"; d.dayOfWeek.value > 5 -> "weekend"; hour >= 22 -> "night"; else -> "day" } }

/** Hands out lines in a mixed order and starts again only after the last one, so nothing is heard twice in a row. */
class Bag(private val r: java.util.Random = java.util.Random()) { private val left = HashMap<Any, ArrayDeque<String>>(); private val last = HashMap<Any, String>()
    fun next(l: List<String>): String { if (l.isEmpty()) return ""; val q = left.getOrPut(l) { ArrayDeque() }; if (q.isEmpty()) { q += l.shuffled(r); if (l.size > 1 && q.first() == last[l]) q.addLast(q.removeFirst()) }; return q.removeFirst().also { last[l] = it } } }

val TSAR_AIR = Air(
    flying = listOf("I was not consulted.", "A tsar does not fly. A tsar is flown.", "The view is excellent. The service is not.", "My nose will land first. It always does.", "Tell my story.", "I regret nothing. I regret this."),
    bump = listOf("That was a wall.", "Noted.", "Walls are firmer than they look.", "Oof. With dignity."),
    roof = listOf("The ceiling and I have met.", "So that's where the top is.", "I have reached my highest point. Literally."),
    clean = listOf("As intended.", "Four paws. Full marks.", "One does practise.", "You may applaud quietly."),
    flop = listOf("I meant to lie down.", "Leave me. I live here now.", "The floor caught me. Good floor.", "I'll get up in a minute. Or a week.", "My curls broke the fall."),
    caught = listOf("You came back for me.", "Good hands. I said so before.", "I never doubted you. Briefly, I did."),
    top = listOf("A new record. Kindly write it down.", "Further than any borzoi before me.", "History will remember this. So will my back."),
    won = listOf("Well done. I saw the whole thing.", "That one took patience. I know about patience.", "I would wag, but this calls for a bow.", "Exceptional. I have written to the other tsars."),
    swapped = listOf("You called?", "I'm back. Did the cat behave?", "I kept your seat warm. Well, my seat."),
    times = mapOf("late" to listOf("It is very late. The work will be the same size tomorrow.", "Even wolves are asleep by now."), "early" to listOf("You are up early. I am merely still up.", "The morning belongs to us and the birds."), "monday" to listOf("A Monday is only a day with a bad reputation.", "Start with the smallest thing. The rest follows it."), "friday" to listOf("Friday. You carried the week. Put it down now.", "Leave something undone. It keeps."), "weekend" to listOf("No bells today. Only naps.", "A long walk is a plan too."), "night" to listOf("Dim the lights. Your eyes have worked enough.", "The day is over. You may stop holding it."), "moon" to listOf("Full moon tonight. If I howl, that is between me and the moon."), "xmas" to listOf("There is a tree indoors. I have questions, but I like it."), "newyear" to listOf("A new year. Same you, more pages."), "catday" to listOf("They gave the cat a holiday. I see."), "dogday" to listOf("Today is International Dog Day. I accept your congratulations."), "day" to listOf("Stretch. I'll wait.", "Drink something. Not coffee. The other one."))
)
val JENICA_AIR = Air(
    flying = listOf("I CAN FLY. I KNEW IT.", "WHEEEEE. AAAAA. WHEEEEE.", "I left my stomach over there.", "TELL THE HAM I LOVED IT.", "This is illegal in most kitchens.", "I am a bird now. Birds, be afraid of me. I mean of us."),
    bump = listOf("Ow. The wall started it.", "BONK.", "I meant to do that.", "The wall has my face on it now."),
    roof = listOf("I touched the sky. It's hard and white.", "There's dust up here. You should know that.", "BONK, but upstairs."),
    clean = listOf("Feet. All of them. Count them. Seventeen.", "Nailed it. Pay me in fish.", "Cats always land on their feet. I read that on me.", "Ten out of ten. Again. No. Yes. Again."),
    flop = listOf("I'm a rug.", "That's fine. I was going to lie down anyway.", "Five more minutes on this floor.", "Physics is a scam."),
    caught = listOf("MY HERO. Now drop me again.", "You caught me! What do I win?", "Your hands smell like keyboard."),
    top = listOf("NEW RECORD. I am the fastest loaf alive.", "Nobody threw me further. Please don't try. Please try.", "Put it on the fridge."),
    won = listOf("You got a thing! I want a thing.", "Ooh, shiny. Can I knock it over?", "That was hard and you did it. I'm not even joking. Weird.", "LEGEND. I'm telling everyone. I know two people."),
    swapped = listOf("I'm back! Did you miss me? Say yes.", "The dog is gone? The dog is gone. PARTY.", "Move over. This is my spot now."),
    times = mapOf("late" to listOf("It's the middle of the night. This is my time. Go to bed.", "You should sleep. I should run through the hallway screaming. Let's both do our jobs."), "early" to listOf("WAKE UP. Oh, you are. Then feed me.", "Why is the sun doing that already?"), "monday" to listOf("Monday again? Who keeps ordering these?", "I scratched Monday. It didn't help."), "friday" to listOf("Friday! I did nothing all week and I still feel free.", "Close the laptop. I want to sit on it while it's warm."), "weekend" to listOf("It's the weekend. My plan is the couch. Your plan is me.", "No work today. I checked. I sat on it."), "night" to listOf("Bed is just a big cat bed. Come.", "You look tired. I say this as your cat and your doctor."), "moon" to listOf("The moon is full. Same, honestly."), "xmas" to listOf("There's a TREE. INSIDE. With BALLS on it. Who did this? I love them."), "newyear" to listOf("New year, new me. I'm joking. Look at me."), "catday" to listOf("It's International Cat Day. Bow. No, lower."), "dogday" to listOf("Dog Day? Every day is Dog Day. When is Ham Day?"), "day" to listOf("Do one thing. Then come and tell me I'm pretty.", "You've been sitting there a while. I respect it, but your back doesn't."))
)
val TSAR_CHAT = listOf(
    "I was painted once. They ran out of canvas at the nose.", "Do the thing you are avoiding for five minutes. Then you may avoid it again.", "Nobody remembers the perfect plan. They remember who went.", "I have never once regretted a walk.", "You are allowed to do it badly. That is how it gets done.", "Write it down, and your head may lie down too.", "A habit is a path. The grass takes a while.", "I judge people by how they treat their mornings. And dogs.", "Comparing yourself to others is like racing a borzoi. Unwise and unnecessary.", "The numbers are not a verdict. They are a window.", "Some days the win is dinner.", "If it takes two minutes, do it before I finish this yawn.", "You can begin again at any hour. I begin again after every nap.", "I trust slow people. They notice the smells.", "An empty day in the log is still a day you lived.", "Ambition is good. So is lunch.", "Your past self left you a note. It says: thank you for continuing.", "I once chased a hare for an hour. The hare had better reasons.",
)
val JENICA_CHAT = listOf(
    "I pushed your problems off the table. They were in a glass. Sorry about the glass.", "Studies show. I didn't read what.", "You're doing great. I have nothing to compare it to.", "I'd die for you. Not today, I have a nap.", "If you ignore it, it goes away. That's how I lost a mouse.", "Your to-do list is long. I shortened it with my teeth.", "I have two moods: asleep, and who's that.", "You can't fail if you're lying down.", "You're not lazy. You're scared it won't be good. Do it ugly. I'm right here, being ugly.", "Hot take: you could just start.", "Every expert was once a confused kitten.", "I stared at the wall for an hour. The wall blinked first.", "You talk to a pixel cat. I'm not judging. I'm a little bit judging.", "The secret to happiness is a box.", "You've survived all of your worst days. That's a perfect score. Even I can do that math.", "I stepped on the keyboard and wrote a poem. It's called gggggggg.", "Your sleep schedule looks like my handwriting.", "Go outside. Tell me what a tree is.", "I ate a receipt. You're over budget by one receipt.", "Being consistent is just being stubborn, but nicely.",
)

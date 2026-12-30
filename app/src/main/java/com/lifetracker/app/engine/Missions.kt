package com.lifetracker.app.engine

/* Written by .overnight/new/gen_missions.py from one list of missions, so that both languages stay together. */

/** An objective you can take as it is: a name, what winning looks like, and what carries you. A target of null comes from your own days. */
class Objective(val name: String, val vow: String, val fronts: List<Pair<S, Double?>>)

internal val NEW_DRIVES: List<Course> = listOf(
    Course("run", "Long Haul", "Run further than you thought", 0xFF7A2417, 0xFFFFA58C, "run", listOf(S.RUN, S.EXER, S.SLEEP)),
    Course("lift", "Heavy Lift", "Build muscle and strength", 0xFF4B2E12, 0xFFF2BE7E, "lift", listOf(S.EXER, S.PROTEIN, S.SLEEP, S.WEIGHT)),
    Course("money", "Treasury Run", "Spend less, keep more", 0xFF0F4F45, 0xFF86EBCB, "money", listOf(S.SPENT, S.IMPULSE)),
    Course("morning", "Sunrise", "Own the first hour", 0xFF7A3E08, 0xFFFFCF87, "morning", listOf(S.WAKE, S.BED, S.PROD)),
    Course("social", "First Contact", "Be closer to people", 0xFF6B1B4A, 0xFFFFA6D2, "social", listOf(S.SOCIAL, S.MOOD, S.PHONE)),
    Course("exam", "Countdown", "Be ready for the exam", 0xFF1B3A7A, 0xFF9CC6FF, "exam", listOf(S.STUDY, S.FOCUS, S.SLEEP)),
    Course("quit", "Zero Gravity", "Let go of something", 0xFF3A1F5E, 0xFFC9A8FF, "quit", listOf(S.COUNTER, S.MOOD, S.SLEEP), "Is it alcohol, pills or something similar? Stopping suddenly can be dangerous. Talk to a doctor first, and fly with them."),
    Course("reset", "Re-entry", "Get back on your feet", 0xFF174A5C, 0xFF9EE4F5, "reset", listOf(S.SLEEP, S.STEPS, S.MOOD, S.WATER), "If it has been dark for weeks, or you think about hurting yourself, talk to a doctor or a crisis line today. This map can come along, it can't replace them."),
    Course("skill", "New Frontier", "Learn something new", 0xFF2B4A12, 0xFFC8F08C, "skill", listOf(S.FOCUS, S.PROD, S.PHONE)),
    Course("words", "Captain's Log", "Read and write more", 0xFF5A2222, 0xFFFFB9A8, "words", listOf(S.PHONE, S.FOCUS, S.MOOD)),
    Course("home", "Clean Ship", "A home that runs itself", 0xFF24485A, 0xFFA9D8F0, "home", listOf(S.PROD, S.MOOD)),
    Course("make", "Supernova", "Make something of your own", 0xFF7A1F4F, 0xFFFFB3DC, "make", listOf(S.PROD, S.FOCUS, S.MOOD)),
    Course("order", "Clear Signal", "Tidy your digital life", 0xFF1C4B5E, 0xFFA5E8FF, "order", listOf(S.PROD, S.PHONE, S.MOOD)),
    Course("wild", "Off Course", "Do things you've never done", 0xFF2F5A1C, 0xFFD6F59A, "wild", listOf(S.STEPS, S.MOOD, S.SOCIAL)))

/** Ready-made objectives for each mission. */
val OBJECTIVES: Map<String, List<Objective>> = mapOf(
    "run" to listOf(Objective("My first 5 km", "I run five kilometres without stopping", listOf(S.RUN to 5.0, S.EXER to null)), Objective("Ten kilometres", "I run ten kilometres and smile at the end", listOf(S.RUN to 10.0, S.EXER to null, S.SLEEP to null)), Objective("Run three times a week", "Running is something I simply do", listOf(S.RUN to null, S.STEPS to null))),
    "lift" to listOf(Objective("Three workouts, every week", "I never miss a week", listOf(S.EXER to null, S.PROTEIN to null)), Objective("Gain good weight", "I am stronger and it shows", listOf(S.WEIGHT to null, S.PROTEIN to null, S.SLEEP to null)), Objective("Protein every day", "I reach my protein without thinking about it", listOf(S.PROTEIN to null, S.EXER to null))),
    "money" to listOf(Objective("Halve impulse buying", "I only buy what I wanted yesterday, too", listOf(S.IMPULSE to null, S.SPENT to null)), Objective("Save for something big", "The money for it is lying there", listOf(S.SPENT to null)), Objective("Reach the end of the month", "On the last day there is something left", listOf(S.SPENT to null, S.IMPULSE to null))),
    "morning" to listOf(Objective("Up at six", "At six I am standing at the window", listOf(S.WAKE to 6.0, S.BED to null)), Objective("Up before seven", "I have time for breakfast", listOf(S.WAKE to 6.75, S.BED to null, S.PROD to null)), Objective("A calm start", "I leave the house without running", listOf(S.WAKE to null, S.MOOD to null))),
    "social" to listOf(Objective("See friends every week", "Every week has an evening with friends", listOf(S.SOCIAL to null, S.MOOD to null)), Objective("Shyness down", "I speak first", listOf(S.SOCIAL to null)), Objective("More family", "We eat together again", listOf(S.SOCIAL to null, S.PHONE to null))),
    "exam" to listOf(Objective("Final exams", "I sit down and know where to begin", listOf(S.STUDY to null, S.FOCUS to null, S.SLEEP to null)), Objective("Four hours a day", "Four good hours, then I am free", listOf(S.STUDY to 4.0, S.FOCUS to null)), Objective("Better grades", "One grade higher than last time", listOf(S.STUDY to null, S.FOCUS to null, S.PHONE to null))),
    "quit" to listOf(Objective("Down to zero", "I don't need it anymore", listOf(S.COUNTER to 0.0, S.MOOD to null)), Objective("Half as often", "It has become rare", listOf(S.COUNTER to null, S.MOOD to null, S.SLEEP to null))),
    "reset" to listOf(Objective("After an illness", "I have my strength back", listOf(S.SLEEP to null, S.STEPS to null, S.WATER to null)), Objective("After a hard time", "Most days are good days again", listOf(S.MOOD to null, S.SLEEP to null, S.SOCIAL to null)), Objective("After the holidays", "I am back in my rhythm", listOf(S.SLEEP to null, S.WAKE to null, S.STUDY to null))),
    "skill" to listOf(Objective("A language", "I can talk for five minutes", listOf(S.FOCUS to null, S.PROD to null)), Objective("An instrument", "I play one whole song", listOf(S.FOCUS to null, S.MOOD to null)), Objective("Programming", "Something of mine runs", listOf(S.FOCUS to null, S.PROD to null, S.PHONE to null))),
    "words" to listOf(Objective("A book a month", "The pile gets smaller", listOf(S.PHONE to null, S.FOCUS to null)), Objective("Write every day", "My journal has no gaps", listOf(S.MOOD to null, S.FOCUS to null))),
    "home" to listOf(Objective("A tidy room", "I would let anyone in", listOf(S.PROD to null, S.MOOD to null)), Objective("Less stuff", "I know what I own", listOf(S.PROD to null))),
    "make" to listOf(Objective("Finish one thing", "It stands in front of me, and it's done", listOf(S.PROD to null, S.FOCUS to null)), Objective("Make something every day", "A day without it feels incomplete", listOf(S.PROD to null, S.MOOD to null))),
    "order" to listOf(Objective("An empty inbox", "I open my mail and nothing pulls at me", listOf(S.PROD to null, S.PHONE to null)), Objective("Find everything", "Ten seconds, and I have it", listOf(S.PROD to null, S.MOOD to null))),
    "wild" to listOf(Objective("See more of the world", "I know places nobody showed me", listOf(S.STEPS to null, S.MOOD to null)), Objective("More stories", "I have something to tell again", listOf(S.SOCIAL to null, S.MOOD to null))),
    "sleep" to listOf(Objective("Sleep eight hours", "I wake up before the alarm and I am not tired", listOf(S.SLEEP to 8.0, S.BED to null)), Objective("In bed by eleven", "At eleven the lights are out", listOf(S.BED to 23.0, S.SLEEP to null)), Objective("The same rhythm every day", "Weekends feel like weekdays, only nicer", listOf(S.BED to null, S.WAKE to null, S.MOOD to null))),
    "body" to listOf(Objective("10,000 steps a day", "I walk without thinking about it", listOf(S.STEPS to 10000.0, S.EXER to null)), Objective("An hour of sport", "I look forward to it", listOf(S.EXER to 1.0, S.SLEEP to null)), Objective("Reach my weight", "I feel light on the stairs", listOf(S.WEIGHT to null, S.STEPS to null, S.KCAL to null))),
    "mind" to listOf(Objective("More good days", "Most evenings I say: that was a good day", listOf(S.MOOD to null, S.SOCIAL to null)), Objective("Less stress", "I breathe out before I answer", listOf(S.MOOD to null, S.SLEEP to null, S.PHONE to null))),
    "study" to listOf(Objective("Three hours a day", "Three hours, and then I am free", listOf(S.STUDY to 3.0, S.FOCUS to null)), Objective("Deep work", "I forget the time", listOf(S.FOCUS to null, S.PHONE to null, S.PROD to null))),
    "screen" to listOf(Objective("Under two hours of phone", "The evening is long again", listOf(S.PHONE to 2.0, S.SLEEP to null)), Objective("Half the screen time", "I have hours I didn't have before", listOf(S.SCREEN to null, S.FOCUS to null))),
    "food" to listOf(Objective("Two litres of water", "The bottle is always with me", listOf(S.WATER to 2000.0, S.KCAL to null)), Objective("Eat enough protein", "Every meal has some", listOf(S.PROTEIN to null, S.KCAL to null)), Objective("Lose weight slowly", "Half a kilo a week, and I am not hungry", listOf(S.WEIGHT to null, S.KCAL to null, S.STEPS to null))),
    "free" to listOf(Objective("Everything a little better", "My average day got better", listOf(S.LIFE to null))))

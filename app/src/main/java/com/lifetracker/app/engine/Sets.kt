package com.lifetracker.app.engine

/**
 * "What are you here for?" A new person can't judge seven parts of life yet, but knows what they came for. A set only switches parts on.
 * [hull]: the ship on its card. [about]: what it looks after, in the words of the log.
 */
enum class StartSet(val label: String, val why: String, val about: String, val hull: Int, val cats: Set<Cat>) {
    DEEP("Deep Work", "Get the big thing done", "study, screen time", 10, setOf(Cat.PROD, Cat.SCREEN)),
    IRON("Iron Body", "Get stronger", "sleep, sport, food", 4, setOf(Cat.HEALTH, Cat.NUTR)),
    LIGHTS("Lights Out", "Wake up rested", "sleep, screen time", 14, setOf(Cat.HEALTH, Cat.SCREEN)),
    MONEY("Money Moves", "Know where it goes", "money, habits", 6, setOf(Cat.FIN, Cat.HABITS)),
    SKIES("Clear Skies", "Feel lighter", "mood, sleep", 8, setOf(Cat.MOOD, Cat.HEALTH)),
    MONK("Monk Mode", "Fewer things, but every day", "habits, study, sleep, screen time", 16, setOf(Cat.HABITS, Cat.PROD, Cat.SCREEN, Cat.HEALTH)),
    EXAMS("Final Boss", "I have exams", "study, sleep, screen time", 12, setOf(Cat.PROD, Cat.HEALTH, Cat.SCREEN)),
    GRID("Off the Grid", "Less time on my phone", "screen time, mood, habits", 3, setOf(Cat.SCREEN, Cat.MOOD, Cat.HABITS)),
    FRESH("Fresh Start", "I just want to begin", "habits, mood", 2, setOf(Cat.HABITS, Cat.MOOD)),
    FULL("Full Throttle", "Everything", "all seven parts", 20, Cat.entries.toSet());
    companion object { /** How many can be taken together. */ const val MOST = 2
        fun parts(l: Collection<StartSet>): Set<Cat> = l.flatMap { it.cats }.toSet()
        /** What is taken after a tap: once more puts it back, and a third one takes the place of the oldest. */
        fun tap(l: List<StartSet>, x: StartSet): List<StartSet> = if (x in l) l - x else (l + x).takeLast(MOST)
        fun read(s: String): List<StartSet> = s.split(',').mapNotNull { n -> entries.firstOrNull { it.name == n } }.distinct().takeLast(MOST) } }

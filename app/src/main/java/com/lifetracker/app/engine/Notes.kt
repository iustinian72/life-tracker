package com.lifetracker.app.engine

/** Everything the daily notification is allowed to know. */
data class NoteState(val name: String = "", /** Logged days, newest last. */ val days: Set<Int> = emptySet(), /** Year to logged days. */ val years: Map<Int, Int> = emptyMap(), val streak: Int = 0, /** Day of the last notification. */ val last: Int = 0, /** Wrapped years already announced or opened. */ val wrapped: Set<Int> = emptySet(),
    val backupAge: Int? = null, val autoBackup: Boolean = false, val off: Set<String> = emptySet(), val cats: List<Cat> = Cat.entries, val since: Int = LOCK, /** Number, name and detail of an alert at its highest level that was neither seen nor announced. */ val alert: Triple<Int, String, String>? = null, /** The balance check-in is switched on. */ val money: Boolean = false, val bills: List<BillNote> = emptyList(), /** Sick or away: no reminder to log. */ val rest: Boolean = false, /** The one thing planned for today that is still open. */ val plan: String = "")
/** A payment the notification may mention the day before. */
data class BillNote(val date: Int, val name: String, val amount: Double, val trial: Boolean = false)
/** open: where a tap leads. */
data class Note1(val kind: String, val title: String, val text: String, val open: String)

/** Alerts worth a notification. An empty day has its own reminder, and the addiction counter never leaves the app. */
val LOUD = setOf("Risk radar", "Red run", "Sleep debt", "Over budget", "Low balance ahead")
const val MIN_YEAR = 10; const val MIN_MONTH = 5; const val MIN_WEEK = 3
/** Kinds that can be switched off, with their labels. */
val NOTE_KINDS = listOf("log" to "Evening reminder", "week" to "Weekly recap", "month" to "Monthly recap", "year" to "Yearly Wrapped", "alert" to "Important alerts", "money" to "Monthly check-in", "bill" to "Bills and free trials")

/** The one notification for a day, or none. Never two in a day, silent once the day is logged, and quieter the longer you stay away. */
fun noteFor(d: Int, s: NoteState): Note1? { if (s.last >= d || d < LOCK) return null; val dt = d.date()
    fun on(k: String) = k !in s.off
    fun c(t: String) = called(t, s.name)
    if (d == LOCK) return Note1("open", c("It's time"), "Life Tracker is open. Day one starts now.", "home")
    val y = dt.year - 1; if (on("year") && dt.monthValue == 1 && dt.dayOfMonth <= 15 && y >= 2027 && y !in s.wrapped && (s.years[y] ?: 0) >= MIN_YEAR) return Note1("year", c("Your $y Wrapped is here"), "Your whole year, one card at a time.", "wrapped:$y")
    if (on("month") && dt.dayOfMonth == 1) { val a = dt.minusMonths(1).ep(); if (s.days.count { it in a until d } >= MIN_MONTH) return Note1("month", "${dt.minusMonths(1).month.name.lowercase().replaceFirstChar { it.uppercase() }} is wrapped up", if (on("money") && s.money) "See it in cards, then check your balances and plan the new month." else c("Your month in cards is ready"), "month:$a") }
    if (on("money") && s.money && dt.dayOfMonth == 1 && d > LOCK) return Note1("money", "A new month for your money", "Type what you have, look at the bills and plan the month. One minute.", "checkin")
    if (on("week") && Fmt.wd(d) == 1 && s.days.count { it in d - 7 until d } >= MIN_WEEK) return Note1("week", c("Your week is ready"), "Seven days, a few quick cards.", "week:${d - 7}")
    if (on("alert")) s.alert?.let { return Note1("alert", it.second, it.third, "alerts") }
    if (on("bill")) s.bills.firstOrNull { it.trial && it.date - d in 1..2 }?.let { return Note1("bill", "${it.name} stops being free", "It costs ${Fmt.trim(it.amount)} lei from ${Fmt.dm(it.date)}. Cancel now if you don't want it.", "bills") } ?: s.bills.firstOrNull { it.date == d + 1 }?.let { return Note1("bill", "Tomorrow: ${it.name}", "${Fmt.trim(it.amount)} lei leave your account.", "bills") }
    if (!on("log") || d in s.days || s.rest) return null
    val gone = d - maxOf(s.since, (s.days.maxOrNull() ?: s.since)); if (gone > 2 && gone !in setOf(4, 7, 14, 30)) return null
    if (gone > 2) return Note1("log", c("No pressure"), "Whenever you feel like it, one minute is enough to start again.", "log")
    if (!s.autoBackup && s.backupAge != null && s.backupAge > 21 && Fmt.wd(d) == 7) return Note1("log", c("How was today?"), "Log the day. It's also a good moment for a backup.", "log")
    var run = 0; while (d - 1 - run in s.days) run++; val streak = if (run == 0) 0 else maxOf(run, s.streak) // a run that broke since the app was last open is never praised
    if (s.plan.isNotBlank()) return Note1("log", c("Did it happen?"), "\u201C${s.plan}\u201D was your one thing for today.", "home")
    val st = studyOf(d, s.cats); val l = buildList { if (streak >= 3) { add(c("$streak days in a row") to "One minute keeps it going."); add(c("Still warm") to "Your $streak-day streak is waiting for today.") }
        add(c("How was today?") to "Log it while you still remember it."); add(c("One minute for you") to "Slide in the day and you're done."); add(c("Quick check-in") to "Mood, sleep, steps. That's plenty."); add(st.title to st.todo) }
    return l[Math.floorMod(d, l.size)].let { Note1("log", it.first, it.second, "log") } }

package com.lifetracker.app.engine

import kotlin.math.max

/** How close the last seven days came to a personal best. [best] is the best before them. */
class Chase(val label: String, val stat: S?, val best: Double, val now: Double, /** The day of the try, from the calendar. */ val day: Int, val text: (Double) -> String) {
    val beaten get() = now > best + 1e-9; val share get() = if (best <= 0) 0.0 else (now / best).coerceIn(0.0, 1.0) }

/** The bests worth chasing, the closest first. Needs three weeks, so an early day isn't a record. */
fun chases(e: Engine): List<Chase> { val from = max(0, e.ti - 6); fun of(label: String, s: S, f: (Double) -> String): Chase? { val a = e[s]; /* the same days as in Records: without trips and other days that don't count */ val days = e.used(a).filter { a[it] > 0 }; val old = days.filter { it < from }; if (old.size < 14) return null
        val day = days.filter { it >= from }.maxByOrNull { a[it] } ?: return null; return Chase(label, s, old.maxOf { a[it] }, a[day], e.date(day), f) }
    val l = listOfNotNull(of("Best day", S.LIFE) { Fmt.n0(it) }, of("Most steps", S.STEPS) { Fmt.n0(it) }, of("Most study", S.STUDY) { Fmt.dur(it) }, of("Farthest run", S.RUN) { "${Fmt.trim((it * 10).toInt() / 10.0)} km" })
    return l.sortedWith(compareByDescending<Chase> { it.beaten }.thenByDescending { it.share }) }

/** How many parts of a day came by themselves, out of all that are filled in. */
fun byItself(l: DayLog): Pair<Int, Int> { val parts = listOf("steps" to (l.steps != null), "sleep" to (l.bed != null || l.wake != null), "food" to (l.kcal != null || l.protein != null || l.carbs != null || l.fats != null), "water" to (l.water != null), "phone" to (l.phone != null), "sport" to (l.workout || l.run), "weight" to (l.weight != null), "heart" to (HEART in l.own)); val own = listOf(l.mood, l.social, l.prod, l.focus, l.school, l.outside, l.pc).count { it != null }
    val ticks = l.habits.size; return parts.count { (k, on) -> on && k in l.auto } + l.habits.count { "h$it" in l.auto } to parts.count { it.second } + own + ticks }

/** A month of the journal as a book: thick when there is much in it, coloured by how those days felt. */
class Book(/** The first of the month. */ val month: Int, val notes: Int, val words: Int, val mood: Double)
fun books(l: List<Diary.Entry>): List<Book> = l.groupBy { it.day.date().withDayOfMonth(1).ep() }.map { (m, x) -> val f = x.mapNotNull { it.mood }; Book(m, x.size, x.sumOf { n -> n.text.split(Regex("\\s+")).count { it.isNotBlank() } }, if (f.isEmpty()) NA else f.average()) }.sortedBy { it.month }

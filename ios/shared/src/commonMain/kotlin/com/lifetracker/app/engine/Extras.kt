// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

// ---------- one small challenge a day ----------
class Dare(val text: String, val cat: Cat?)
val DARES = listOf(
    Dare("Take the stairs every time today", Cat.HEALTH), Dare("Stretch for two minutes right now", Cat.HEALTH), Dare("Walk while you take your next call", Cat.HEALTH), Dare("Lights off 20 minutes earlier tonight", Cat.HEALTH), Dare("Do ten squats before you sit down again", Cat.HEALTH), Dare("Get ten minutes of daylight", Cat.HEALTH),
    Dare("Drink a glass of water before every meal", Cat.NUTR), Dare("Eat one fruit you haven't had this week", Cat.NUTR), Dare("Put a vegetable in your next meal", Cat.NUTR), Dare("Eat one meal without a screen", Cat.NUTR), Dare("Swap one sweet drink for water", Cat.NUTR),
    Dare("Do the task you keep postponing, for five minutes", Cat.PROD), Dare("Write tomorrow's three most important things", Cat.PROD), Dare("One 25-minute block with the phone in another room", Cat.PROD), Dare("Clear your desk before you start", Cat.PROD), Dare("Finish one small thing completely", Cat.PROD),
    Dare("Message someone you haven't talked to in a month", Cat.MOOD), Dare("Give one honest compliment", Cat.MOOD), Dare("Write down one good thing from today", Cat.MOOD), Dare("Listen to a song you loved years ago", Cat.MOOD), Dare("Ask someone how they really are", Cat.MOOD),
    Dare("No phone for the first 20 minutes tomorrow", Cat.SCREEN), Dare("Delete one app you don't need", Cat.SCREEN), Dare("Turn off notifications for one app", Cat.SCREEN), Dare("Keep the phone out of the bathroom today", Cat.SCREEN), Dare("Leave your phone charging outside the bedroom", Cat.SCREEN),
    Dare("Do your easiest habit right now", Cat.HABITS), Dare("Do one habit earlier than usual", Cat.HABITS), Dare("Tie a habit to something you already do", Cat.HABITS),
    Dare("Buy nothing you didn't plan today", Cat.FIN), Dare("Check one subscription: do you still use it?", Cat.FIN), Dare("Put 10 lei aside", Cat.FIN), Dare("Wait a day before your next want", Cat.FIN),
    Dare("Take a photo of something beautiful", null), Dare("Take a different way home", null), Dare("Tidy one drawer", null), Dare("Learn one new word", null), Dare("Spend five minutes doing nothing at all", null))
/** The same challenge all day. skip moves on to another one. Neighbouring days never repeat. */
fun dareFor(day: Int, cats: List<Cat>, skip: Int = 0): Dare { val l = DARES.filter { it.cat == null || it.cat in cats }; var k = 7; while (gcd(k, l.size) != 1) k++; return l[floorMod((day + skip) * k, l.size)] }
private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
/** Days with a finished challenge, kept with the data so a backup has them too. */
val AppData.dares: Set<Int> get() = prefs["dares"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
fun AppData.dared(day: Int, done: Boolean) = copy(prefs = prefs + ("dares" to (if (done) dares + day else dares - day).sorted().takeLast(800).joinToString(",")))

// ---------- on this day ----------
class Memory(val ago: String, val day: Int, val score: Double, val note: String)
/** The oldest of a year, six months, three months or a month ago that has something to show. A day with a note wins. */
fun memoryOf(e: Engine): Memory? { val t = e.today.date(); val l = listOf("A year ago" to t.minusYears(1), "Six months ago" to t.minusMonths(6), "Three months ago" to t.minusMonths(3), "A month ago" to t.minusMonths(1)).mapNotNull { (n, d) -> val i = e.idx(d.ep()); if (i !in 0 until e.n || !e.logged[i]) null else Memory(n, d.ep(), e[S.LIFE][i], e.data.days[d.ep()]?.note?.trim() ?: "") }.filter { it.note.isNotEmpty() || it.score.ok }
    return l.firstOrNull { it.note.isNotEmpty() } ?: l.firstOrNull() }

// ---------- stopwatch ----------
enum class Clock(val label: String, val cat: Cat) { SCHOOL("School study", Cat.PROD), OUTSIDE("Study outside school", Cat.PROD), WORKOUT("Workout", Cat.HEALTH), RUN("Run", Cat.HEALTH) }
/** Adds a stopped timer to a day. Runs keep their seconds, the rest rounds to minutes. Null when it was too short to count. */
fun Clock.add(l: DayLog, ms: Long): DayLog? { val min = (ms / 60000.0).roundToInt().coerceAtMost(1439); if (if (this == Clock.RUN) ms < 10000 else min < 1) return null; fun plus(a: Int?) = ((a ?: 0) + min).coerceAtMost(1439)
    return when (this) { Clock.SCHOOL -> l.copy(school = plus(l.school)); Clock.OUTSIDE -> l.copy(outside = plus(l.outside)); Clock.WORKOUT -> l.copy(workout = true, workoutMin = plus(l.workoutMin)); Clock.RUN -> l.runTime((l.runMin ?: 0.0) + ms / 1000 / 60.0) } }

// ---------- search ----------
/** Every word has to appear somewhere. Names that start with the text come first. */
fun <A> find(q: String, all: List<A>, text: (A) -> String): List<A> { val w = q.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }; if (w.isEmpty()) return emptyList(); return all.filter { a -> val t = text(a).lowercase(); w.all { it in t } }.sortedBy { a -> val t = text(a).lowercase(); if (t.startsWith(w[0])) 0 else if (" ${w[0]}" in t) 1 else 2 } }

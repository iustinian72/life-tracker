package com.lifetracker.app.engine

import org.json.JSONArray
import org.json.JSONObject

/** Something you eat often, saved so it takes one tap. Values you don't know stay empty. */
data class Meal(val name: String, val kcal: Double? = null, val protein: Double? = null, val carbs: Double? = null, val fats: Double? = null) { val empty get() = kcal == null && protein == null && carbs == null && fats == null }
const val MEALS = 30
val AppData.meals: List<Meal> get() = runCatching { JSONArray(prefs["meals"] ?: "[]").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { o -> fun n(k: String) = o.optDouble(k).takeIf { it.isFinite() && it >= 0 }
    Meal(o.getString("n"), n("k"), n("p"), n("c"), n("f")) } } }.getOrDefault(emptyList())
fun AppData.withMeals(l: List<Meal>) = copy(prefs = prefs + ("meals" to JSONArray(l.take(MEALS).map { m -> JSONObject().put("n", m.name).also { o -> m.kcal?.let { o.put("k", it) }; m.protein?.let { o.put("p", it) }; m.carbs?.let { o.put("c", it) }; m.fats?.let { o.put("f", it) } } }).toString()))
/** Adds a meal to what the day already has. */
fun DayLog.eat(m: Meal): DayLog { fun plus(a: Double?, b: Double?, max: Double) = if (b == null) a else minOf(max, (a ?: 0.0) + b)
    return copy(kcal = plus(kcal, m.kcal, 10000.0), protein = plus(protein, m.protein, 1000.0), carbs = plus(carbs, m.carbs, 1000.0), fats = plus(fats, m.fats, 1000.0)) }
/** How much one tap on the glass adds, in ml. */
val AppData.cup: Int get() = nums["cup"]?.toInt()?.coerceIn(50, 1500) ?: 250

/** Habits in the order you chose, new ones at the end. The slots themselves never move, so streaks and history stay with their habit. */
fun AppData.habitSlots(day: Int): List<Int> { val o = prefs["hord"]?.split(",")?.mapNotNull { it.toIntOrNull() } ?: emptyList(); return (0 until HABIT_SLOTS).filter { habitName(it, day).isNotBlank() }.sortedBy { h -> o.indexOf(h).let { if (it < 0) 1000 + h else it } } }
/** Moves a habit one place up (-1) or down (1). */
fun AppData.moveHabit(slot: Int, by: Int, day: Int): AppData { val l = habitSlots(day).toMutableList(); val i = l.indexOf(slot); val j = i + by; if (i < 0 || j !in l.indices) return this; l[i] = l[j]; l[j] = slot; return copy(prefs = prefs + ("hord" to l.joinToString(","))) }

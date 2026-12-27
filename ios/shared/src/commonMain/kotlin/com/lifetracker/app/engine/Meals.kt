// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine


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

// Made by ios/port.py from the Android engine. Change it there.
package com.lifetracker.app.engine

import kotlin.math.*

/** One picture made from a recap: a big thing, what it is, and a line below. own: big was written by the user and is never translated. */
data class Shot(val id: String, val big: String, val unit: String, val say: String, val icon: String, val cat: Cat?, val own: Boolean = false)

/** Pictures a week, month or year can turn into. Other people will see them, so money, notes, weight, partner time and the addiction counter are never on one. */
fun shots(r: Recap, kind: String): List<Shot> = buildList { val yr = kind == "year"; val k = if (yr) 10 else if (kind == "month") 5 else 2; fun can(s: S, c: Cat) = r.on(c) && r.has(s, k)
    add(Shot("all", "", "", "", "score", null)); add(Shot("map", "${r.logged}", if (r.logged == 1) "day logged" else "days logged", "", "calendar", null))
    if (kind != "week") r.persona.let { add(Shot("who", it.name, "", if (it.cat == Cat.FIN) "" else it.text, it.icon, it.cat)) }
    openStreaks(r).firstOrNull()?.takeIf { it.second >= 3 }?.let { (s, n) -> add(Shot("streak", "$n", "days in a row", if (s == Streak.LOG) "Every single day logged." else s.label, "streak", null)) }
    if (can(S.STEPS, Cat.HEALTH)) add(Shot("steps", Fmt.n0(r.sum(S.STEPS)), "steps", if (r.marathons >= 2) "Roughly ${Fmt.n0(r.km)} km, or ${Fmt.n0(r.marathons)} marathons in ordinary shoes." else "Roughly ${Fmt.n0(r.km)} km.", "steps", Cat.HEALTH))
    if (can(S.SLEEP, Cat.HEALTH)) add(Shot("sleep", Fmt.dur(r.mean(S.SLEEP)), "of sleep a night", if (yr) "${Fmt.n0(r.sleepDays)} whole days with eyes closed." else "", "sleep", Cat.HEALTH))
    if (can(S.STUDY, Cat.PROD) && r.sum(S.STUDY) >= 1) add(Shot("study", Fmt.n0(r.sum(S.STUDY)) + " h", "of studying", "About ${Fmt.dur(r.mean(S.STUDY))} a day.", "study", Cat.PROD))
    if (can(S.WATER, Cat.NUTR) && r.sum(S.WATER) >= 1000) add(Shot("water", Fmt.n0(r.sum(S.WATER) / 1000), "litres of water", r.tubs.roundToInt().let { if (it < 1) "" else "Enough to fill ${if (it == 1) "a bathtub" else "$it bathtubs"}." }, "water", Cat.NUTR))
    r.habits.firstOrNull()?.takeIf { it.done >= 2 }?.let { add(Shot("habit", it.name, "Done on ${it.done} days", if (it.streak >= 2) "Best run: ${it.streak} days." else "", it.name, Cat.HABITS, true)) } }

private fun openStreaks(r: Recap) = r.streaks.filter { it.first != Streak.COUNTER && it.first != Streak.NOSPEND }
/** The small numbers on the summary picture: what it is, the value, and whether the value was written by the user. */
fun shotFacts(r: Recap, habit: Boolean): List<Triple<String, String, Boolean>> = listOfNotNull(Triple("Days logged", "${r.logged}", false), if (r.life.ok) Triple("Life Score", Fmt.n0(r.life), false) else null,
    if (r.on(Cat.HEALTH) && r.has(S.STEPS)) Triple("Steps", Fmt.n0(r.sum(S.STEPS)), false) else null, if (r.on(Cat.HEALTH) && r.has(S.SLEEP)) Triple("Sleep a night", Fmt.dur(r.mean(S.SLEEP)), false) else null,
    if (habit) r.habits.firstOrNull()?.let { Triple("Top habit", it.name, true) } else null, openStreaks(r).firstOrNull()?.let { Triple("Longest streak", "${it.second} days", false) },
    if (r.on(Cat.PROD) && r.has(S.STUDY)) Triple("Study", Fmt.n0(r.sum(S.STUDY)) + " h", false) else null, if (r.on(Cat.NUTR) && r.has(S.WATER)) Triple("Water", Fmt.n0(r.sum(S.WATER) / 1000) + " L", false) else null).take(6)

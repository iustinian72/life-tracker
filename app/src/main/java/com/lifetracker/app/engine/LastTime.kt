package com.lifetracker.app.engine

/** Something that happens now and then, and when it did last. [usual]: the middle number of days between two times, once there were four. [raw]: a name somebody typed. */
class Last(val key: String, val label: String, val raw: Boolean, val cat: Cat, val day: Int, val today: Int, val times: Int, val usual: Int?) {
    val ago get() = today - day
    /** How far past its usual rhythm: 2 means twice as long as usual. */ val late: Double get() = if (usual == null || usual < 1) 0.0 else ago.toDouble() / usual
    val whenText get() = when (ago) { 0 -> "Today"; 1 -> "Yesterday"; else -> "$ago days ago, ${Fmt.wdm(day)}" }
    val usualText get() = if (usual == null) "" else if (usual == 1) "Usually every day" else "Usually every $usual days"
}

/** When did I last…? Everything that has a day: sports, habits, purchases by kind, trackers with a yes, tags in the journal, and really good days. What is latest compared to its own rhythm comes first. */
fun lasts(a: AppData, today: Int): List<Last> { val on = LinkedHashMap<String, Triple<String, Boolean, Cat>>(); val days = HashMap<String, java.util.TreeSet<Int>>()
    fun hit(key: String, label: String, raw: Boolean, c: Cat, d: Int) { if (d > today || label.isBlank()) return; on[key] = Triple(label, raw, c); days.getOrPut(key) { java.util.TreeSet() } += d }
    val names = HashMap<Pair<Int, Int>, String>(); val yes = a.trackers.filter { it.kind == "yes" || it.kind == "count" }
    a.days.toSortedMap().forEach { (d, x) -> x.workouts.forEach { w -> hit("sport:$w", w, false, Cat.HEALTH, d) }; if (x.run || (x.runKm ?: 0.0) > 0) hit("run", "Run", false, Cat.HEALTH, d); if ((x.mood ?: 0.0) >= 9) hit("best", "A day with a mood of 9 or more", false, Cat.MOOD, d)
        if (x.weight != null && "weight" !in x.auto) hit("weight", "Weighed yourself", false, Cat.HEALTH, d)
        x.habits.forEach { h -> val n = names.getOrPut(h to d) { a.habitName(h, d) }; hit("habit:${n.lowercase()}", n, true, Cat.HABITS, d) }; yes.forEach { t -> if ((x.own[t.id] ?: 0.0) > 0) hit("own:${t.id}", t.name, true, Cat.HABITS, d) }
        Diary.tags(x.note).forEach { t -> hit("tag:$t", "#$t", true, Cat.MOOD, d) } }
    a.txs.forEach { t -> if (t.type == "Expense" && !t.auto) hit("buy:${t.category}", t.category, false, Cat.FIN, t.date) }
    return on.map { (k, v) -> val l = days.getValue(k).toList(); val gaps = l.zipWithNext { x, y -> y - x }.sorted(); Last(k, v.first, v.second, v.third, l.last(), today, l.size, if (l.size < 4) null else gaps[gaps.size / 2]) }
        .filter { a.on(it.cat) }.sortedWith(compareByDescending<Last> { if (it.late > 1.3) it.late else 0.0 }.thenByDescending { it.day }.thenBy { it.label }) }

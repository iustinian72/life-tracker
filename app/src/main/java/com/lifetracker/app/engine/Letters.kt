package com.lifetracker.app.engine

/** A letter to yourself. It stays closed until its day. Kept with your name in the settings part of the backup. */
class Letter(val written: Int, val opens: Int, val read: Boolean, val text: String) { val key get() = "$PRE$written:$opens"
    companion object { const val PRE = "letter:"; const val DONE = "letterread:"
        fun ready(l: List<Letter>, today: Int) = l.filter { it.opens <= today && !it.read }
        /** A quarter, half a year, New Year's Eve and a year from now. */
        fun choices(today: Int): List<Pair<String, Int>> { val t = today.date(); return listOf("In 3 months" to t.plusMonths(3).ep(), "In 6 months" to t.plusMonths(6).ep(), "On New Year's Eve" to t.withMonth(12).withDayOfMonth(31).ep(), "In a year" to t.plusYears(1).ep()).filter { it.second > today } } } }

fun AppData.letters(): List<Letter> = prefs.filterKeys { it.startsWith(Letter.PRE) }.mapNotNull { (k, v) -> val p = k.removePrefix(Letter.PRE).split(":").mapNotNull { it.toIntOrNull() }; if (p.size != 2) null else Letter(p[0], p[1], Letter.DONE + p[0] + ":" + p[1] in prefs, v) }.sortedBy { it.opens }
/** A second letter written and opened on the same days joins the first. */
fun AppData.send(today: Int, opens: Int, text: String): AppData { val t = text.trim(); if (t.isEmpty() || opens <= today) return this; val k = "${Letter.PRE}$today:$opens"; return copy(prefs = prefs + (k to (prefs[k]?.let { "$it\n\n$t" } ?: t))) }
fun AppData.open(l: Letter) = copy(prefs = prefs + (Letter.DONE + l.key.removePrefix(Letter.PRE) to "1"))
fun AppData.drop(l: Letter) = copy(prefs = prefs - l.key - (Letter.DONE + l.key.removePrefix(Letter.PRE)))

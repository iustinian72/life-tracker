package com.lifetracker.app.engine

import org.json.JSONArray
import org.json.JSONObject

/*
 * Reading what is stored, one row at a time. A row that makes no sense is put aside with its original text,
 * and everything else opens as usual. Suggested by Andrei Pana in "Notes on Life Tracker 1.15".
 */

/** A row that could not be read. [table]: days, tx or docs. [text]: exactly what was stored. */
data class BadRow(val table: String, val key: String, val text: String, val why: String) {
    /** What it was, in words. */
    val what: String
        get() = when (table) {
            "days" -> key.toIntOrNull()?.let { "The day ${Fmt.date(it)}" } ?: "A day"
            "tx" -> "A money entry"
            else -> NAMES[key.substringBefore('/')] ?: "A setting"
        }

    fun json(): JSONObject = JSONObject().put("table", table).put("key", key).put("text", text).put("why", why)

    companion object {
        private val NAMES = mapOf(
            "goals" to "A goal", "budgets" to "A budget", "habits" to "A habit", "events" to "An event", "pots" to "A savings pot",
            "subs" to "A subscription", "snaps" to "A balance check-in", "wishes" to "A wish", "owes" to "A loan", "lists" to "A list",
            "rivals" to "A Versus rival", "feats" to "Achievements", "trackers" to "A tracker", "trials" to "An experiment",
        )
        fun of(o: JSONObject) = BadRow(o.getString("table"), o.getString("key"), o.getString("text"), o.optString("why"))
    }
}

/** What could be read, and what could not. */
class Loaded(val data: AppData, val bad: List<BadRow>)

/** Puts the data together from stored text: date to day, id to money row, name to everything else. */
fun load(days: List<Pair<String, String>>, txs: List<Pair<String, String>>, docs: List<Pair<String, String>>): Loaded {
    val bad = ArrayList<BadRow>()
    fun <T> row(table: String, key: String, text: String, read: () -> T): T? = try {
        read()
    } catch (x: Exception) {
        bad += BadRow(table, key, text, x.message ?: x.javaClass.simpleName); null
    }
    val d = HashMap<Int, DayLog>()
    days.forEach { (k, v) -> row("days", k, v) { k.toInt() to DayLog.of(JSONObject(v)) }?.let { d[it.first] = it.second } }
    val t = txs.mapNotNull { (k, v) -> row("tx", k, v) { Tx.of(JSONObject(v)) } }
    val o = LinkedHashMap<String, JSONObject>()
    docs.forEach { (k, v) -> row("docs", k, v) { JSONObject(v) }?.let { o[k] = sound(k, it, bad) } }
    return Loaded(AppData.of(d, t, o), bad)
}

private fun reads(k: String, o: JSONObject): String? =
    try { AppData.of(emptyMap(), emptyList(), mapOf(k to o)); null } catch (x: Exception) { x.message ?: x.javaClass.simpleName }

/** Leaves out only the parts of a document that can't be read. */
private fun sound(k: String, o: JSONObject, bad: MutableList<BadRow>): JSONObject {
    if (reads(k, o) == null) return o
    val out = JSONObject()
    o.keys().asSequence().toList().forEach { f ->
        val v = o.get(f)
        fun one(x: Any?) = reads(k, JSONObject().put(f, x))
        if (one(v) == null) { out.put(f, v); return@forEach }
        if (v !is JSONArray) { bad += BadRow("docs", "$k/$f", v.toString(), one(v)!!); return@forEach }
        val good = JSONArray()
        for (i in 0 until v.length()) {
            val why = one(JSONArray().put(v.get(i)))
            if (why == null) good.put(v.get(i)) else bad += BadRow("docs", "$k/$f", v.get(i).toString(), why)
        }
        out.put(f, good)
    }
    return if (reads(k, out) == null) out else JSONObject().also { bad += BadRow("docs", k, o.toString(), "unreadable") }
}

// ---------- backups ----------

/** Goes up when a backup holds something an older app would drop. 2: trackers, experiments and the plan of a day (1.16). */
const val BACKUP = 2

/** Says what is wrong with a backup in words the person can act on. */
class BackupProblem(message: String) : Exception(message)

/** Opens a backup. Rows that can't be read are left out and listed. Nothing is replaced yet. */
fun openBackup(s: String): Loaded {
    val o = try { JSONObject(s) } catch (_: Exception) { throw BackupProblem("That file is not a Life Tracker backup") }
    if (o.optString("app") != "Life Tracker") throw BackupProblem("That file is not a Life Tracker backup")
    if (o.has("locked")) throw BackupProblem("This backup has a password")
    if (o.optInt("version", 1) > BACKUP) throw BackupProblem("This backup comes from a newer version. Update the app first")
    val dj = o.optJSONObject("days"); val docs = o.optJSONObject("docs"); val tx = o.optJSONArray("tx")
    if (dj == null || docs == null || tx == null) throw BackupProblem("This backup is damaged and can't be opened")
    fun rows(x: JSONObject) = x.keys().asSequence().map { it to x.get(it).toString() }.toList()
    return load(rows(dj), (0 until tx.length()).map { i -> (tx.optJSONObject(i)?.optString("id") ?: "$i") to tx.get(i).toString() }, rows(docs))
}

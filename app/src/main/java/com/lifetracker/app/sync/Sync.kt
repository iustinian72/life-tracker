package com.lifetracker.app.sync

import com.lifetracker.app.engine.*
import org.json.*

/*
 * How two devices agree. Everything someone keeps is cut into small pieces with a name ("day/20454/mood", "tx/ab12", "goal/-100000/steps"), and every piece remembers when and where it was last changed.
 * The phone sends what changed since last time. The PC compares piece by piece, the newest change wins, and it answers with what the phone doesn't have. Only the PC decides, so both always end up the same.
 */

/** When a piece last changed, on this device's clock. [seq] counts changes on this device; [dev] is where the change was made. */
class Stamp(val at: Long, val dev: String, val seq: Long)
/** A value that lost against a newer one, kept so it can be brought back. */
class Lost(val key: String, val value: String?, val kept: String?, val at: Long, /** true: the phone's value lost. */ val phone: Boolean)
/** 2: subscriptions that log themselves, wishes and loans. 3: trackers, experiments and the plan of a day. A side that doesn't know them would drop them, so it has to update first. */
const val SYNC = 3

/** The same text for the same value on every device: sorted names, plain numbers. */
fun canon(v: Any?): String = when (v) { null, JSONObject.NULL -> "null"; is Boolean -> v.toString(); is Number -> v.toDouble().let { if (it == Math.rint(it) && Math.abs(it) < 1e15) it.toLong().toString() else it.toString() }
    is JSONObject -> v.keys().asSequence().toList().sorted().joinToString(",", "{", "}") { quote(it) + ":" + canon(v.get(it)) }; is JSONArray -> (0 until v.length()).joinToString(",", "[", "]") { canon(v.get(it)) }; else -> quote(v.toString()) }
private fun quote(s: String) = buildString { append('"'); s.forEach { c -> when { c == '"' || c == '\\' -> append('\\').append(c); c == '\n' -> append("\\n"); c == '\r' -> append("\\r"); c == '\t' -> append("\\t"); c < ' ' || c == '\u2028' || c == '\u2029' -> append("\\u%04x".format(c.code)); else -> append(c) } }; append('"') }
private fun value(s: String): Any = JSONTokener(s).nextValue()

/** One day in pieces. */
private fun pieces(d: Int, l: DayLog, put: (String, String) -> Unit) { val o = l.json(); o.keys().forEach { k -> if (k == "hab") l.habits.forEach { put("day/$d/hab/$it", "1") } else if (k == "own") l.own.forEach { (t, v) -> put("day/$d/own/$t", canon(v)) } else put("day/$d/$k", canon(o.get(k))) } }
private fun rest(a: AppData, put: (String, String) -> Unit) {
    fun changes(n: String, m: Map<String, List<Change>>) = m.forEach { (k, l) -> l.forEach { put("$n/${it.date}/$k", canon(JSONObject().put("v", it.value ?: JSONObject.NULL).put("n", it.note))) } }
    changes("goal", a.goals); changes("budget", a.budgets); a.habitNames.forEach { put("habit/${it.date}/${it.slot}", canon(it.name)) }
    a.events.forEach { put("event/${it.id}", canon(it.json())) }; a.pots.forEach { put("pot/${it.id}", canon(it.json())) }; a.subs.forEach { put("sub/${it.id}", canon(it.json())) }; a.snaps.forEach { put("snap/${it.month}", canon(it.json())) }
    a.wishes.forEach { put("wish/${it.id}", canon(it.json())) }; a.owes.forEach { put("owe/${it.id}", canon(it.json())) }; a.trackers.forEach { put("tracker/${it.id}", canon(it.json())) }; a.trials.forEach { put("trial/${it.id}", canon(it.json())) }
    a.nums.forEach { (k, v) -> put("num/$k", canon(v)) }; a.prefs.forEach { (k, v) -> put("pref/$k", canon(v)) }; a.feats.forEach { (k, v) -> put("feat/$k", canon(v)) }; a.marks.forEach { (k, v) -> put("mark/$k", canon(v)) }; a.rivals.forEach { put("rival/${it.id}", canon(it.json())) }
    val d = AppData(); if (a.start != d.start) put("meta/start", canon(a.start)); if (a.balanceDate != d.balanceDate) put("meta/bal", canon(a.balanceDate)); if (a.eventMode != d.eventMode) put("meta/mode", canon(a.eventMode))
    if (a.workoutTypes != d.workoutTypes) put("list/wt", canon(JSONArray(a.workoutTypes))); if (a.categories != d.categories) put("list/cat", canon(JSONArray(a.categories))); if (a.sources != d.sources) put("list/src", canon(JSONArray(a.sources))); if (a.eventTypes != d.eventTypes) put("list/ev", canon(JSONArray(a.eventTypes)))
}
/** Everything, in pieces. */
fun flat(a: AppData): HashMap<String, String> { val m = HashMap<String, String>(a.days.size * 20 + 200); val put = { k: String, v: String -> m[k] = v }; a.days.forEach { (d, l) -> pieces(d, l, put) }; a.txs.forEach { put("tx/${it.id}", canon(it.json())) }; rest(a, put); return m }
/** What changed between two states: the new value of each piece, null when it is gone. Days and purchases that are the same object are skipped, so this is quick after a single edit. */
fun changes(old: AppData, new: AppData): Map<String, String?> { val a = HashMap<String, String>(); val b = HashMap<String, String>()
    if (old.days !== new.days) { (old.days.keys + new.days.keys).forEach { d -> val x = old.days[d]; val y = new.days[d]; if (x !== y && x != y) { x?.let { pieces(d, it) { k, v -> a[k] = v } }; y?.let { pieces(d, it) { k, v -> b[k] = v } } } } }
    if (old.txs !== new.txs) { val x = old.txs.associateBy { it.id }; val y = new.txs.associateBy { it.id }; x.forEach { (k, v) -> if (y[k] != v) a["tx/$k"] = canon(v.json()) }; y.forEach { (k, v) -> if (x[k] != v) b["tx/$k"] = canon(v.json()) } }
    rest(old) { k, v -> a[k] = v }; rest(new) { k, v -> b[k] = v }
    val out = HashMap<String, String?>(); b.forEach { (k, v) -> if (a[k] != v) out[k] = v }; a.keys.forEach { if (it !in b) out[it] = null }; return out }

/** Puts pieces back together. [like] keeps the order things had. */
fun whole(m: Map<String, String>, like: AppData = AppData()): AppData {
    val days = HashMap<Int, JSONObject>(); val habs = HashMap<Int, ArrayList<Int>>(); val tx = ArrayList<Tx>(); val goals = JSONObject(); val budgets = JSONObject(); val l = HashMap<String, ArrayList<JSONObject>>(); val nums = JSONObject(); val prefs = JSONObject(); val got = JSONObject(); val marks = JSONObject(); val lists = JSONObject(); val meta = JSONObject(); var mode = "each"
    fun into(o: JSONObject, name: String, x: JSONObject) { (o.optJSONArray(name) ?: JSONArray().also { o.put(name, it) }).put(x) }
    m.toSortedMap().forEach { (k, v) -> val p = k.split("/", limit = 3); when (p[0]) {
        "day" -> { val d = p[1].toInt(); val o = days.getOrPut(d) { JSONObject() }; if (p[2].startsWith("hab/")) habs.getOrPut(d) { ArrayList() } += p[2].drop(4).toInt() else if (p[2].startsWith("own/")) (o.optJSONObject("own") ?: JSONObject().also { o.put("own", it) }).put(p[2].drop(4), value(v)) else o.put(p[2], value(v)) }
        "tx" -> tx += Tx.of(value(v) as JSONObject)
        "goal", "budget" -> into(if (p[0] == "goal") goals else budgets, p[2], (value(v) as JSONObject).put("d", p[1].toInt()))
        "habit" -> l.getOrPut("habits") { ArrayList() } += JSONObject().put("d", p[1].toInt()).put("s", p[2].toInt()).put("n", value(v).toString())
        "event", "pot", "sub", "snap", "rival", "owe", "wish", "tracker", "trial" -> l.getOrPut(if (p[0] == "wish") "wishes" else p[0] + "s") { ArrayList() } += value(v) as JSONObject
        "num" -> nums.put(k.drop(4), value(v)); "pref" -> prefs.put(k.drop(5), value(v).toString()); "feat" -> got.put(k.drop(5), value(v)); "mark" -> marks.put(k.drop(5), value(v)); "list" -> lists.put(p[1], value(v)); "meta" -> if (p[1] == "mode") mode = value(v).toString() else meta.put(p[1], value(v)) } }
    habs.forEach { (d, h) -> days.getValue(d).put("hab", JSONArray(h.sorted())) }
    fun arr(k: String) = JSONObject().put("l", JSONArray(l[k] ?: emptyList<JSONObject>()))
    val a = AppData.of(days.mapValues { DayLog.of(it.value) }.filterValues { !it.blank }, tx, mapOf("goals" to goals, "budgets" to budgets, "habits" to arr("habits"), "events" to arr("events").put("mode", mode), "pots" to arr("pots"), "subs" to arr("subs"), "snaps" to arr("snaps"), "nums" to nums, "lists" to lists, "meta" to meta, "feats" to JSONObject().put("got", got).put("marks", marks), "rivals" to arr("rivals"), "wishes" to arr("wishes"), "owes" to arr("owes"), "trackers" to arr("trackers"), "trials" to arr("trials"), "prefs" to prefs))
    fun <T> List<T>.as_(o: List<T>, id: (T) -> Any): List<T> { val at = o.withIndex().associate { id(it.value) to it.index }; return sortedBy { at[id(it)] ?: Int.MAX_VALUE } }
    return a.copy(txs = a.txs.as_(like.txs) { it.id }.sortedBy { it.date }, events = a.events.as_(like.events) { it.id }, pots = a.pots.as_(like.pots) { it.id }, subs = a.subs.as_(like.subs) { it.id }, rivals = a.rivals.as_(like.rivals) { it.id }, wishes = a.wishes.as_(like.wishes) { it.id }, owes = a.owes.as_(like.owes) { it.id }, trackers = a.trackers.as_(like.trackers) { it.id }, trials = a.trials.as_(like.trials) { it.id }, days = a.days.mapValues { (d, x) -> like.days[d]?.takeIf { it == x } ?: x })
}

/** Changes some pieces and leaves the rest untouched. Only the days that are named get rebuilt. */
fun patch(a: AppData, c: Map<String, String?>): AppData { if (c.isEmpty()) return a; val ds = c.keys.filter { it.startsWith("day/") }.mapTo(HashSet()) { it.split("/", limit = 3)[1].toInt() }; val m = HashMap<String, String>(); ds.forEach { d -> a.days[d]?.let { pieces(d, it) { k, v -> m[k] = v } } }; val other = c.keys.any { !it.startsWith("day/") }; if (other) { a.txs.forEach { m["tx/${it.id}"] = canon(it.json()) }; rest(a) { k, v -> m[k] = v } }
    c.forEach { (k, v) -> if (v == null) m.remove(k) else m[k] = v }; val w = whole(m, a); val days = if (ds.isEmpty()) a.days else (a.days - ds) + w.days; return if (other) w.copy(days = days) else a.copy(days = days) }

/** Two versions of something that is a list: the held days of a focus, the days left out of an experiment, the workouts of a day. Null for everything else, where the newest wins. Something taken off on one side while the other side added to the list comes back: losing it is worse. */
internal fun joined(k: String, x: String, y: String): String? = runCatching { when {
    k.startsWith("pref/cqi:") -> { val l = listOf(x, y).map { value(it).toString().split("|") }; canon(l.minOf { it[0].toInt() }.toString() + "|" + l.flatMap { it[1].split(",") }.mapNotNull { it.toIntOrNull() }.distinct().sorted().joinToString(",")) }
    k.startsWith("day/") && k.endsWith("/wt") -> canon(listOf(x, y).flatMap { value(it).toString().split(" + ") }.filter { it.isNotBlank() }.distinct().joinToString(" + "))
    k.startsWith("day/") && k.endsWith("/off") -> canon(JSONArray(listOf(x, y).flatMap { v -> (value(v) as JSONArray).let { l -> (0 until l.length()).map(l::getInt) } }.distinct().sorted()))
    k.startsWith("trial/") -> { val a = Trial.of(value(x) as JSONObject); val b = Trial.of(value(y) as JSONObject); if (a.copy(missed = emptySet(), ended = null) != b.copy(missed = emptySet(), ended = null)) null else canon(a.copy(missed = a.missed + b.missed, ended = listOfNotNull(a.ended, b.ended).minOrNull()).json()) }
    else -> null } }.getOrNull()

/** One device's side: its data and what it remembers about every piece. Data and stamps are saved by whoever owns this. */
class Side2(var data: AppData, val stamps: HashMap<String, Stamp>, var seq: Long, val me: String) {
    /** After an edit here, which turned [old] into [new]. Something may have arrived from the other device since [old]; that stays. Returns the stamps to save. */
    fun edited(new: AppData, now: Long, old: AppData = data): Map<String, Stamp> { val c = changes(old, new); data = if (old === data) new else patch(data, c); if (c.isEmpty()) return emptyMap(); val out = c.keys.associateWith { Stamp(now, me, ++seq) }; stamps.putAll(out); return out }
    /** What the other side hasn't seen: changes made here after [acked]. The first time it is everything there is, but nothing that was deleted: two devices that just met only add to each other. */
    fun news(acked: Long, first: Boolean): JSONArray { val f = flat(data); val out = JSONArray(); if (first) f.forEach { (k, v) -> out.put(JSONArray().put(k).put(v).put(stamps[k]?.at ?: 0L)) }; if (!first) stamps.forEach { (k, s) -> if (s.seq > acked && s.dev == me) out.put(JSONArray().put(k).put(f[k] ?: JSONObject.NULL).put(s.at)) }; return out }

    /** The PC's part. [since] is the last change of ours the phone has. Returns the answer; [lost] gets what was overwritten although both had changed it. */
    fun merge(ask: JSONObject, peer: String, now: Long, last: Long, saved: (Map<String, Stamp>) -> Unit, lost: (Lost) -> Unit): JSONObject {
        val off = now - ask.getLong("now"); val since = ask.getLong("since"); val first = ask.getBoolean("first"); val how = ask.optString("how", "merge"); val f = flat(data); val ch = ask.getJSONArray("ch"); val out = HashMap<String, Stamp>(); val back = LinkedHashSet<String>(); var touched = false
        if (how == "pc") { val o = JSONArray(); f.forEach { (k, v) -> o.put(JSONArray().put(k).put(v)) }; return JSONObject().put("v", SYNC).put("whole", true).put("set", o).put("top", seq).put("got", ask.getLong("top")) }
        if (how == "phone") { val mine = f.keys.toSet(); val theirs = HashSet<String>(); for (i in 0 until ch.length()) if (!ch.getJSONArray(i).isNull(1)) theirs += ch.getJSONArray(i).getString(0); (mine - theirs).forEach { f.remove(it); out[it] = Stamp(now, peer, ++seq) }; touched = true }
        for (i in 0 until ch.length()) { val c = ch.getJSONArray(i); val k = c.getString(0); val v = if (c.isNull(1)) null else c.getString(1); val at = c.getLong(2).let { if (it == 0L) 0 else minOf(it + off, now) }; val here = f[k]; val s = stamps[k]
            if (here == v) { if (s == null || at > s.at) out[k] = Stamp(at, peer, ++seq); continue }
            // some things only grow: an achievement keeps its first day, a counter its highest number
            if (v != null && here != null && (k.startsWith("feat/") || k.startsWith("mark/"))) { val a = here.toDouble(); val b = v.toDouble(); val keep = if (k[0] == 'f') minOf(a, b) else maxOf(a, b); if (keep == b) { f[k] = v; touched = true; out[k] = Stamp(maxOf(at, s?.at ?: 0), peer, ++seq) } else back += k; continue }
            // both changed it since they last met: a list keeps what both added
            if (v != null && here != null && !first && how != "phone" && s != null && s.dev == me && s.at > last) joined(k, here, v)?.let { j -> f[k] = j; touched = true; out[k] = Stamp(now, me, ++seq); back += k } ?.let { continue }
            val mine = if (here == null && (s == null || first)) -1L else s?.at ?: 0L; // what is here came from the phone itself: then its newer word counts, even if its clock was set back in between
            val theirs = how == "phone" || !first && s?.dev == peer || at >= mine // the phone wins when nobody knows
            if (theirs) { if (s != null && s.at > last && s.dev == me && !first) lost(Lost(k, here, v, s.at, false)); if (v == null) f.remove(k) else f[k] = v; touched = true; out[k] = Stamp(at, peer, ++seq) } else { if (at > last && !first) lost(Lost(k, v, here, at, true)); back += k } }
        val said = HashSet<String>(); for (i in 0 until ch.length()) said += ch.getJSONArray(i).getString(0)
        if (first) f.keys.forEach { if (it !in said) back += it } else stamps.forEach { (k, s) -> if (s.seq > since && s.dev != peer && k !in out) back += k }
        if (touched) { data = whole(f, data); val one = data.oneAtATime(); if (one !== data) { changes(data, one).forEach { (k, v) -> if (v == null) f.remove(k) else f[k] = v; out[k] = Stamp(now, me, ++seq); back += k }; data = one } }
        stamps.putAll(out); saved(out); val set = JSONArray(); back.forEach { set.put(JSONArray().put(it).put(f[it] ?: JSONObject.NULL)) }
        return JSONObject().put("v", SYNC).put("set", set).put("top", seq).put("got", ask.getLong("top")) }

    /** The phone's part: takes the PC's answer. A piece changed here while the answer was on its way is left alone and sent next time. */
    fun take(answer: JSONObject, peer: String, now: Long, saved: (Map<String, Stamp>) -> Unit): Int { val set = answer.getJSONArray("set"); val sent = answer.getLong("got"); val f = flat(data); val out = HashMap<String, Stamp>(); var n = 0
        if (answer.optBoolean("whole")) { val keep = HashSet<String>(); for (i in 0 until set.length()) keep += set.getJSONArray(i).getString(0); f.keys.toList().forEach { if (it !in keep) { f.remove(it); out[it] = Stamp(now, peer, ++seq); n++ } } }
        for (i in 0 until set.length()) { val c = set.getJSONArray(i); val k = c.getString(0); val v = if (c.isNull(1)) null else c.getString(1); val s = stamps[k]; if (s != null && s.dev == me && s.seq > sent) continue; if (f[k] != v) { n++; if (v == null) f.remove(k) else f[k] = v }; out[k] = Stamp(s?.at ?: now, peer, ++seq) }
        stamps.putAll(out); if (n > 0) data = whole(f, data); saved(out); return n }
    fun ask(since: Long, acked: Long, first: Boolean, how: String, name: String, now: Long): JSONObject = JSONObject().put("v", SYNC).put("now", now).put("name", name).put("since", since).put("first", first).put("how", how).put("ch", news(acked, first)).put("top", seq)
}

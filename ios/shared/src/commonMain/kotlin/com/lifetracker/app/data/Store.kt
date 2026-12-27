package com.lifetracker.app.data

import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.os.*
import kotlinx.coroutines.*

/** Loads the chosen language. */
object Words { private var now = ""; /** Changes with the language, so everything on screen is written again. */ val turn = mutableIntStateOf(0)
    fun ready() { val want = (Native.get("ui.lang") ?: "").ifEmpty { "en" }; Lang.name = Native.get("ui.name") ?: ""; if (want == now) return; if (want == "ro") runCatching { Lang.load(Native.asset("ro.json")) }.onFailure { Lang.off() } else Lang.off(); now = want; turn.intValue++ } }
class Copy(val name: String, private val size: Long) { fun length() = size; fun readText() = Native.read("copies/$name") ?: error("gone") }

/** Owns the data on the iPhone, with the same doors as the Android one. Edits apply to memory at once, one file is written shortly after, and the engine recalculates in the background. */
class Store { private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main); private val io = Dispatchers.Default.limitedParallelism(1); private var job: Job? = null; private var saving: Job? = null
    init { live = this }
    var data by mutableStateOf(AppData()); private set
    var snap by mutableStateOf<Snap?>(null); private set
    var demo by mutableStateOf(Native.get("demo") == "1"); private set
    var today by mutableStateOf(dayNow()); private set
    var onboarded by mutableStateOf(Native.get("onboarded") == "1"); private set
    var error by mutableStateOf<String?>(null)
    private val file get() = if (demo) "demo.json" else "life.json"
    private var loaded = false
    init { load() }
    private fun load() { loaded = false; snap = null; job?.cancel(); val f = file; scope.launch { try { val a = withContext(io) { Native.read(f)?.let(AppData::restore) ?: AppData() }; if (f == file) { data = a; loaded = true; recompute(); keepCopy(a) } } catch (x: Exception) { error = "Your data could not be opened: ${x.message}" } } }
    private fun recompute() { job?.cancel(); val a = data; val t = today; job = scope.launch { if (snap != null) delay(40); val s = withContext(Dispatchers.Default) { Snap(a, t).also { it.w.open; it.ins.topLaws; it.wins } }; snap = s; if (!demo) plan() } }
    /** Written half a second after the last change, and at once when the app is left. */
    private fun save() { if (!loaded) return; if (!demo) Native.set("changed", "1"); saving?.cancel(); saving = scope.launch { delay(500); write() } }
    private suspend fun write() { val f = file; val a = data; val ok = withContext(io) { Native.write(f, AppData.backup(a)) }; if (!ok) error = "Saving failed" }
    fun flush() { if (loaded && saving?.isActive == true) { saving?.cancel(); if (!Native.write(file, AppData.backup(data))) error = "Saving failed" } }

    fun day(d: Int) = data.days[d] ?: DayLog()
    fun setDay(d: Int, l0: DayLog) { val l = l0.owned(day(d)); data = data.copy(days = if (l.blank) data.days - d else data.days + (d to l)); recompute(); save() }
    fun saveTx(t: Tx) { data = data.copy(txs = if (data.txs.any { it.id == t.id }) data.txs.map { if (it.id == t.id) t else it } else data.txs + t); recompute(); save() }
    fun deleteTx(id: String) { data = data.copy(txs = data.txs.filter { it.id != id }); recompute(); save() }
    fun edit(f: (AppData) -> AppData) { data = f(data); recompute(); save() }
    fun setGoal(key: String, value: Double?, from: Int) = edit { a -> val l = (a.goals[key] ?: emptyList()).filter { it.date != from }; a.copy(goals = a.goals + (key to (l + Change(from, value)).sortedBy { it.date })) }
    fun setHabit(slot: Int, name: String, from: Int) = edit { a -> a.copy(habitNames = a.habitNames.filterNot { it.slot == slot && it.date == from } + NameChange(from, slot, name)) }
    fun setNum(k: String, v: Double) = edit { it.copy(nums = it.nums + (k to v)) }

    /** Interface choices belong to the phone, not to the data. */
    private val ui = mutableStateMapOf<String, String>().apply { Native.keys().filter { it.startsWith("ui.") }.forEach { k -> Native.get(k)?.let { put(k, it) } } }
    fun pref(k: String) = ui["ui.$k"] ?: ""
    fun setPref(k: String, v: String) { val old = pref(k); ui["ui.$k"] = v; Native.set("ui.$k", v); if (k == "lang") { Words.ready(); if (old != v) mark("lang") }; if (k == "scheme" && old != v) mark("theme") }
    fun mark(k: String, by: Int = 1) { if (demo || !onboarded || !data.featsOn) return; val n = data.marks[k] ?: 0; if (n < (MARKS[k] ?: 0)) edit { it.copy(marks = it.marks + (k to minOf(n + by, MARKS[k] ?: 0))) } }
    fun clearFeats() = edit { it.copy(feats = emptyMap(), marks = emptyMap()) }
    fun hand(l: List<Feat>) { if (l.isNotEmpty()) edit { a -> a.copy(feats = a.feats + l.associate { it.id to today }) } }
    companion object { var live: Store? = null; private val MARKS: Map<String, Int> by lazy { FEATS.filter { it.id.startsWith("m") && it.group in setOf("Exploring", "Secrets") }.groupBy { it.id.drop(1).substringBefore("x" + it.need) }.mapValues { (_, l) -> l.maxOf { it.need } } } }

    private fun replaceAll(a: AppData) { data = a; loaded = true; recompute(); save() }
    fun restore(json: String) { val a = AppData.restore(json); if (a.name.isNotEmpty()) setPref("name", a.name); keepCopy(data, "before-restore"); replaceAll(a); if (!onboarded) finishOnboarding() }
    private fun keepCopy(a: AppData, why: String = "") { if (demo || a.days.isEmpty() && a.txs.isEmpty()) return; val v = version; val old = Native.get("version") ?: v; Native.set("version", v); val n = "copies/${dayNow().date()}" + (if (why.isNotEmpty()) "-$why" else if (old != v) "-before-$v" else "") + ".json"
        scope.launch { withContext(io) { runCatching { val l = Native.list("copies"); if (why.isNotEmpty() || l.none { "copies/${it.name}" == n }) Native.write(n, AppData.backup(a)); Native.list("copies").sortedByDescending { it.changed }.drop(8).forEach { Native.delete("copies/${it.name}") } } } } }
    fun copyList(): List<Copy> = Native.list("copies").filter { it.name.endsWith(".json") }.sortedByDescending { it.changed }.map { Copy(it.name, it.size) }
    /** An iPhone keeps the app's files in its own backup, so there is no folder to pick. */
    val folder get() = ""; val folderFailed get() = false
    fun setFolder(@Suppress("UNUSED_PARAMETER") u: Uri?) {}
    fun autoBackup() = flush()
    fun shareIntent() = Intent("life-tracker-${dayNow().date()}.json", backup().encodeToByteArray())
    fun shareVersus(s: Side) = Intent("versus-card.json", s.json().toString().encodeToByteArray())
    fun backup() = AppData.backup(data)
    fun putBack(a: AppData) = replaceAll(a)
    fun clearDay(d: Int, money: Boolean) { if (!demo) setPref("hcSkip", (pref("hcSkip").split(",").filter { it.isNotEmpty() } + "$d").takeLast(60).joinToString(",")); setDay(d, DayLog()); if (money) data.txs.filter { it.date == d }.forEach { deleteTx(it.id) } }
    fun reset() { saving?.cancel(); listOf("life.json", "demo.json").forEach(Native::delete); Native.list("copies").forEach { Native.delete("copies/${it.name}") }; ui.clear(); Native.keys().forEach { Native.set(it, null) }; Native.plan(emptyList()); data = AppData(); onboarded = false; loaded = true; recompute() }
    fun switchDemo(on: Boolean) { if (on == demo) return; flush(); Native.set("demo", if (on) "1" else null); val me = data.name; demo = on; if (on) { snap = null; replaceAll(Demo.make(today).let { it.copy(prefs = if (me.isEmpty()) it.prefs else it.prefs + ("name" to me), nums = it.nums + mapOf("guess_HEALTH" to 85.0, "guess_NUTR" to 60.0, "guess_PROD" to 72.0, "guess_MOOD" to 80.0, "guess_SCREEN" to 50.0, "guess_HABITS" to 90.0, "guess_FIN" to 65.0)) }) } else load() }
    fun account(): String = data.prefs["id"] ?: if (demo) "0".repeat(16) else newAccount().also { id -> edit { it.copy(prefs = it.prefs + ("id" to id)) } }
    val version: String get() = Native.version
    fun setName(n: String) { edit { it.copy(prefs = if (n.isBlank()) it.prefs - "name" else it.prefs + ("name" to n.trim())) }; setPref("name", n.trim()); Words.ready() }

    // ---------- Apple Health ----------
    val phoneOn get() = pref("hc") == "1"; val foodOn get() = pref("hcFood") == "1"; val usageOn get() = false
    fun phoneSync(done: (Int) -> Unit = {}) { if (demo || !(phoneOn || foodOn) || snap == null) return; if (today < LOCK) { done(0); return }; val from = maxOf(today - 28, data.start.coerceAtMost(today)); val t = today
        Native.readHealth(from, t, phoneOn, foodOn) { m, sleep -> scope.launch { if (m == null) { setPref("hcErr", "1"); done(-1); return@launch }; setPref("hcErr", ""); val got = HashMap<Int, PhoneDay>(); m.forEach { (d, h) -> got[d] = PhoneDay(steps = h.steps, kcal = h.kcal, carbs = h.carbs, fats = h.fats, protein = h.protein, water = h.water) }
            fun min(at: Long) = localMillis(at).floorDiv(60000L)
            nights(sleep.map { min(it[0]) to min(it[1]) }).forEach { (d, n) -> if (d in from..t) got[d] = (got[d] ?: PhoneDay()).copy(bed = n.first, wake = n.second) }; val n = fill(got); setPref("hcAt", "${Native.millis()}"); done(n) } } }
    private fun fill(got: Map<Int, PhoneDay>): Int { if (demo) return 0; val skip = pref("hcSkip").split(",").toSet(); val new = got.filterKeys { "$it" !in skip }.mapNotNull { (d, p) -> val old = day(d); val l = merge(old, p); if (l == old) null else d to l }.toMap(); if (new.isNotEmpty()) { data = data.copy(days = data.days + new); recompute(); save() }; return new.size }
    fun fillPhone(m: Map<Int, Int>) = fill(m.filterKeys { it in data.start..today }.mapValues { PhoneDay(phone = it.value) })

    val backupAge: Int? get() = pref("backup").toIntOrNull()?.let { today - it }
    fun finishOnboarding() { Native.set("onboarded", "1"); onboarded = true }
    fun tick() { val t = dayNow(); if (t != today) { today = t; recompute() } }

    /** Plans one notification a day for the next two weeks, as if nothing more was logged. Logging or opening the app plans them again, so an old one never arrives. */
    fun plan() { if (demo) return; val m = Native.get("reminder")?.toIntOrNull() ?: -1; if (m < 0) { Native.plan(emptyList()); return }; val e = snap?.e ?: return; val days = (0 until e.n).filter { e.logged[it] }.map { e.date(it) }
        val st = NoteState(data.name, days.toSet(), days.groupBy { it.date().year }.mapValues { it.value.size }, e.streakNow(Streak.LOG), 0, pref("wrapped").split(",").mapNotNull { it.toIntOrNull() }.toSet(), backupAge, false, Reminder.off(Os), data.cats); val now = hourNow().let { it.hour * 60 + it.minute }
        Native.plan((maxOf(today, LOCK)..maxOf(today, LOCK) + 14).mapNotNull { d -> noteFor(d, st)?.let { n -> val at = if (d == LOCK) 540 else if (n.kind != "log" && d.date().dayOfMonth == 1) 660 else m; if (d == today && at <= now) null else Planned(d, at, tr(n.title), tr(n.text), n.open) } }) }

    private fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
    fun csvDays(): String { val e = Engine(exportable(data), today); val b = StringBuilder("Date," + S.entries.joinToString(",") { it.label } + ",Workout type,Note\n")
        for (i in 0 until e.n) if (e.logged[i] || data.days[e.date(i)]?.blank == false) { val l = data.days[e.date(i)]; b.append(Fmt.date(e.date(i))); S.entries.forEach { s -> val v = if (s == S.COUNTER) l?.counter?.toDouble() ?: Double.NaN else e[s][i]; b.append(',').append(if (v.isNaN()) "" else if (s.f == "clock") Fmt.clock(v) else fixed(v, 2, false)) }; b.append(',').append(q(l?.workoutType ?: "")).append(',').append(q(l?.note ?: "")).append('\n') }; return b.toString() }
    fun csvMoney(): String = "Date,Type,Amount,Paid with,Category,Source,Pot,Kind,Joy,Worth it,Note\n" + data.txs.sortedBy { it.date }.joinToString("") { t -> listOf(Fmt.date(t.date), t.type, fixed(t.amount, 2, false), t.pay, q(t.category), q(t.source), q(t.pot), t.kind, t.joy?.toString() ?: "", when (t.worth) { true -> "Yes"; false -> "No"; null -> "" }, q(t.note)).joinToString(",") + "\n" }
}

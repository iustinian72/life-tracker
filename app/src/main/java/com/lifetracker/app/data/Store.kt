package com.lifetracker.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

private class Db(c: Context, name: String) : SQLiteOpenHelper(c, name, null, 2, { /* Android would delete a damaged file here. It stays, so it can still be saved. */ }) {
    override fun onCreate(d: SQLiteDatabase) {
        d.execSQL("CREATE TABLE days(date INTEGER PRIMARY KEY, json TEXT NOT NULL)")
        d.execSQL("CREATE TABLE tx(id TEXT PRIMARY KEY, date INTEGER NOT NULL, json TEXT NOT NULL)")
        d.execSQL("CREATE TABLE docs(k TEXT PRIMARY KEY, json TEXT NOT NULL)"); times(d)
    }
    /** 1.13: when each piece last changed, for the computer. */
    private fun times(d: SQLiteDatabase) = d.execSQL("CREATE TABLE IF NOT EXISTS sync(k TEXT PRIMARY KEY, at INTEGER NOT NULL, dev TEXT NOT NULL, seq INTEGER NOT NULL)")
    override fun onUpgrade(d: SQLiteDatabase, a: Int, b: Int) { if (a < 2) times(d) }
}

/** Owns the data. Edits apply to memory at once, are written to SQLite in order, and the engine recalculates in the background. */
class Store(private val app: Context) {
    private val flags = app.getSharedPreferences("app", Context.MODE_PRIVATE)
    init { if (!flags.getBoolean("clean14", false)) flags.edit().putBoolean("clean14", true).putBoolean("demo", false).commit() } // 1.4 opens on your own page, not on sample data
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val io = Dispatchers.IO.limitedParallelism(1)
    private var db = Db(app, dbName())
    private var job: Job? = null
    /** One at a time: when somebody taps quickly, the numbers of an older tap stop halfway instead of slowing down the newest. */
    @OptIn(ExperimentalCoroutinesApi::class) private val sums = Dispatchers.Default.limitedParallelism(1)

    var data by mutableStateOf(AppData()); private set
    var snap by mutableStateOf<Snap?>(null); private set
    var demo by mutableStateOf(flags.getBoolean("demo", false)); private set
    var today by mutableStateOf(LocalDate.now().ep()); private set
    var onboarded by mutableStateOf(flags.getBoolean("onboarded", false)); private set
    var error by mutableStateOf<String?>(null)
    /** Why nothing could be opened. Null when all is well. */
    var broken by mutableStateOf<String?>(null); private set
    /** Rows that were left out this time, until the person has seen the list. */
    var damaged by mutableStateOf<List<BadRow>>(emptyList())

    private fun dbName() = if (flags.getBoolean("demo", false)) "demo.db" else "life.db"

    init { load() }

    private fun load() {
        val d = db; snap = null; job?.cancel()
        scope.launch {
            try {
                val bad = ArrayList<BadRow>()
                val a = withContext(io) { read(d, bad).also { x -> if (!demo) { val m = HashMap<String, Stamp>(); d.readableDatabase.rawQuery("SELECT k,at,dev,seq FROM sync", null).use { while (it.moveToNext()) m[it.getString(0)] = Stamp(it.getLong(1), it.getString(2), it.getLong(3)) }; side = Side2(x, m, m.values.maxOfOrNull { it.seq } ?: 0L, "ph") } } }
                if (d === db) { broken = null; if (bad.isNotEmpty() && !demo) { putAside(bad); damaged = bad }; if (demo && a.days.isEmpty()) { /* closed while the sample was still being written: make it again instead of showing nothing */ turn(false); switchDemo(true); return@launch }; data = a; recompute(); keepCopy(a); renew(); if (!demo) petTried?.let { /* only now, when these are the real days again */ petTried = null; if (it !== pet) choosePet(it) } }
            } catch (x: Exception) { if (d === db) broken = x.message ?: x.javaClass.simpleName }
        }
    }
    /** One row at a time: a row that can't be read lands in [bad], the rest opens. */
    private fun read(d: Db, bad: MutableList<BadRow>): AppData {
        val days = ArrayList<Pair<String, String>>(); val tx = ArrayList<Pair<String, String>>(); val docs = ArrayList<Pair<String, String>>()
        fun all(sql: String, table: String, to: MutableList<Pair<String, String>>) = d.readableDatabase.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) { val k = runCatching { c.getString(0) }.getOrNull() ?: "?"
                try { to += k to c.getString(1) } catch (x: Exception) { bad += BadRow(table, k, "", x.message ?: "unreadable") } } }
        all("SELECT date,json FROM days", "days", days); all("SELECT id,json FROM tx ORDER BY date, rowid", "tx", tx); all("SELECT k,json FROM docs", "docs", docs)
        return load(days, tx, docs).let { bad += it.bad; it.data }
    }

    // ---------- when something is damaged ----------
    private val aside = File(app.filesDir, "damaged")
    /** Keeps the original text of rows that were left out. Nothing here is ever deleted by itself. */
    private fun putAside(l: List<BadRow>) { runCatching { aside.mkdirs(); val f = File(aside, "rows.json"); val old = if (f.exists()) org.json.JSONArray(f.readText()) else org.json.JSONArray()
        val have = (0 until old.length()).map { old.getJSONObject(it).toString() }.toSet(); l.map { it.json() }.filter { it.toString() !in have }.forEach { old.put(it) }; f.writeText(old.toString()) } }
    /** The raw data as one zip: the database as it is and every row that was put aside. */
    fun rawData(o: java.io.OutputStream) { java.util.zip.ZipOutputStream(o).use { z ->
        val files = listOf("", "-wal", "-journal").map { File(app.getDatabasePath("life.db").path + it) } + (aside.listFiles()?.toList() ?: emptyList())
        files.filter { it.isFile }.forEach { f -> z.putNextEntry(java.util.zip.ZipEntry(f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry() } } }
    /** Moves a file that can't be opened aside and starts a new one, so a backup has somewhere to go. */
    private fun freshFile() { runCatching { db.close() }; aside.mkdirs(); val stamp = System.currentTimeMillis()
        listOf("", "-wal", "-shm", "-journal").forEach { x -> val f = File(app.getDatabasePath("life.db").path + x); if (f.exists() && !f.renameTo(File(aside, "life-$stamp.db$x"))) f.copyTo(File(aside, "life-$stamp.db$x"), true).also { f.delete() } }
        db = Db(app, dbName()); data = AppData(); side = Side2(AppData(), HashMap(), 0, "ph"); broken = null }

    private fun recompute() {
        job?.cancel(); val a = data; val t = today; com.lifetracker.app.engine.Lang.mine(a); if (!demo) a.prefs["coin"].orEmpty().let { if (it != pref("coin")) setPref("coin", it) }; if (com.lifetracker.app.engine.Coins.use(pref("coin"))) Words.turn.intValue++
        job = scope.launch { if (snap != null) delay(40); val s = withContext(sums) { ensureActive(); Snap(a, t).also { ensureActive(); it.w.open; ensureActive(); it.ins.topLaws; ensureActive(); it.wins } }; snap = s; if (!demo) { facts(s); withContext(Dispatchers.Default) { runCatching { plan(s) } }; withContext(io) { runCatching { com.lifetracker.app.saveFace(app, com.lifetracker.app.faceOf(s)); com.lifetracker.app.refreshWidgets(app) } } }; saves++ }
    }

    /** Alerts already looked at. One that ends and comes back counts as new. */
    private val seenKey get() = if (demo) "seenDemo" else "seen"
    private fun nos(v: String) = v.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    fun see(l: Collection<Int>) { val old = nos(pref(seenKey)); val now = old + l; if (now != old) { setPref(seenKey, now.joinToString(",")); if (!demo) snap?.let(::note) } }
    fun unseen(s: Snap) = nos(pref(seenKey)).let { o -> s.w.open.filter { it.level == 1 && it.no !in o } }
    /** The alert the evening notification may mention. */
    private fun note(s: Snap) { val told = nos(flags.getString("n.alerted", "")!!).filter { n -> s.w.open.any { it.no == n } }; val a = unseen(s).firstOrNull { it.name in LOUD && it.no !in told && s.today >= LOCK }; flags.edit().putString("n.alerted", told.joinToString(",")).putString("n.alert", if (a == null || pref("edition") == "PICO") "" else "${a.no}\n${a.name}\n${a.detail}").apply() }

    /** Plans the messages of the next two weeks from these days. Written down in the background, so the phone can speak without opening the app. */
    private fun plan(s: Snap) { val v = com.lifetracker.app.Cues.voices(app); val setup = CueSetup(v, flags.getString("n.logAt", "")!!.split(",").mapNotNull { it.toIntOrNull() }, runCatching { usualHours(s.today) }.getOrNull(), flags.getInt("remind", -1).let { if (it == com.lifetracker.app.Reminder.USUAL) -1 else it }, s.data.name)
        com.lifetracker.app.Cues.setPlan(app, if (pref("edition") == "PICO" || s.today < LOCK) emptyList() else plan3(s, setup)); val g = s.campaign()?.takeIf { it.c.over == null && !it.due }; val q = g?.goal; com.lifetracker.app.Cues.live(app, if (g == null) "" else if (q == null) g.c.name else "${q.title}, day ${minOf((g.by[q.id]?.n ?: 0) + 1, g.by[q.id]?.len ?: 1)} of ${g.by[q.id]?.len}", if (g == null) "" else if (g.now?.held == true) "Held. ${g.nextText()?.let { "Tomorrow: $it" } ?: ""}" else (g.aimText() ?: ""), g?.ground ?: -1.0, if (g == null) "" else "${way(g.c.goal.km * (1 - g.ground))} to go", g?.tree?.filter { it.stand == Stand.DONE && it.end != null }?.map { x -> g.history.getOrElse(x.end!! - g.c.start) { 0.0 } }?.distinct() ?: emptyList(), g?.now?.held == true) }
    /** Plans anew, after a setting changed. */ fun replan() { snap?.let { x -> if (!demo) scope.launch(Dispatchers.Default) { runCatching { plan(x) } } } }
    /** Usual seconds on the phone in each hour, when the app may see them. */
    private fun usualHours(today: Int): List<Double>? { if (!Usage.allowed(app)) return null; val l = Usage.days(app, today - 10, today - 1).values.map { it.hours }; return if (l.size < 3) null else List(24) { h -> l.map { it[h] }.average() } }
    /** Remembers when somebody writes the day down, to ask at the right moment and not at any. */
    private fun clocked(d: Int) { if (demo || d != today) return; val n = java.time.LocalTime.now().let { it.hour * 60 + it.minute }; val key = "$d:"; val l = flags.getString("n.logDays", "")!!.split(",").filter { it.isNotEmpty() && !it.startsWith(key) } + "$key$n"; val k = l.takeLast(14); flags.edit().putString("n.logDays", k.joinToString(",")).putString("n.logAt", k.joinToString(",") { it.substringAfter(':') }).apply() }

    /** The few numbers the daily notification needs, so it never has to open the database. */
    private fun facts(s: Snap) { val was = nos(pref(seenKey)); val still = was.filter { n -> s.w.open.any { it.no == n } }; if (still.size != was.size) setPref(seenKey, still.joinToString(",")); note(s); val e = s.e; val days = (0 until e.n).filter { e.logged[it] }.map { e.date(it) }; flags.edit().putString("n.days", days.takeLast(70).joinToString(",")).putString("n.years", days.groupBy { it.date().year }.entries.joinToString(",") { "${it.key}:${it.value.size}" }).putInt("n.streak", e.streakNow(Streak.LOG)).putString("n.name", s.data.name).putString("n.cats", s.data.cats.joinToString(",") { it.name }).putBoolean("n.rest", s.data.breakOn(s.today) != null).putString("n.habits", s.data.habitSlots(s.today).joinToString("\n") { "$it\t${s.data.habitName(it, s.today)}" }).putString("n.ticked", "${s.today}:" + (s.data.days[s.today]?.habits?.joinToString(",") ?: "")).putString("n.plan", s.data.days[s.today]?.takeIf { it.planDone == null }?.plan ?: "").putInt("n.planDay", s.today).putBoolean("n.money", Cat.FIN in s.data.cats && s.data.checkinOn && pref("edition") != "PICO")
        .putString("n.bills", if (Cat.FIN !in s.data.cats) "" else s.money.coming.filter { !it.income && it.sub.every != "Weekly" }.joinToString("\n") { "${it.date}\t${it.name.replace('\t', ' ').replace('\n', ' ')}\t${it.amount}\t${if (it.sub.trial == it.date) 1 else 0}" }).apply() }

    /** [old] is what the data was before this edit. */
    private fun write(old: AppData, f: (SQLiteDatabase) -> Unit) {
        val d = db; val real = !demo; val new = data; if (real) flags.edit().putBoolean("changed", true).putBoolean("cloudDue", true).apply()
        scope.launch { try { withContext(io) { val w = d.writableDatabase; w.beginTransaction(); try { f(w); if (real) side?.let { s -> val same = s.data === old; val t = s.edited(new, System.currentTimeMillis(), old); if (!same) w.change(new, s.data); w.stamps(t) }; w.setTransactionSuccessful() } finally { w.endTransaction() } }; if (real) nudge() } catch (x: Exception) { error = "Saving failed: ${x.message}" } }
    }
    // ---------- a computer on the same Wi-Fi ----------
    /** The data as the computer will see it, with the time of every change. Only used on [io]. */
    private var side: Side2? = null
    private fun SQLiteDatabase.stamps(m: Map<String, Stamp>) = m.forEach { (k, s) -> execSQL("INSERT OR REPLACE INTO sync VALUES(?,?,?,?)", arrayOf<Any>(k, s.at, s.dev, s.seq)) }
    /** Writes the rows in which two states differ. */
    private fun SQLiteDatabase.change(a: AppData, b: AppData) { (a.days.keys - b.days.keys).forEach { delete("days", "date=?", arrayOf(it.toString())) }; b.days.forEach { (d, l) -> if (a.days[d] != l) put("days", "date" to d, "json" to l.json().toString()) }
        val was = a.txs.associateBy { it.id }; (was.keys - b.txs.map { it.id }.toSet()).forEach { delete("tx", "id=?", arrayOf(it)) }; b.txs.forEach { if (was[it.id] != it) put("tx", "id" to it.id, "date" to it.date, "json" to it.json().toString()) }; val o = a.docs(); b.docs().forEach { (k, v) -> val s = v.toString(); if (s != o[k].toString()) put("docs", "k" to k, "json" to s) } }
    private var soon: Job? = null
    /** A few seconds after the last edit, so a row of edits travels together. */
    private fun nudge() { if (pref("pc.key").isEmpty()) return; soon?.cancel(); soon = scope.launch { delay(4000); Computer.sync(app, this@Store) } }
    /** What to send. Null when there is nothing to work with yet. */
    suspend fun askComputer(since: Long, acked: Long, first: Boolean, name: String): JSONObject? = withContext(io) { side?.ask(since, acked, first, "merge", name, System.currentTimeMillis()) }
    /** Takes in what the computer answered. Returns how many pieces changed here. */
    suspend fun fromComputer(answer: JSONObject, first: Boolean): Int { if (first) keepCopy(data, "before-computer"); val d = db; val r = withContext(io) { val s = side ?: return@withContext null; val was = s.data; var t: Map<String, Stamp> = emptyMap(); val n = s.take(answer, "pc", System.currentTimeMillis()) { t = it }; val w = d.writableDatabase; w.beginTransaction(); try { w.change(was, s.data); w.stamps(t); w.setTransactionSuccessful() } finally { w.endTransaction() }; Triple(n, was, s.data) } ?: return 0
        if (r.first > 0 && !demo) { data = if (data === r.second) r.third else patch(data, changes(r.second, r.third)); flags.edit().putBoolean("changed", true).putBoolean("cloudDue", true).apply(); recompute() }; return r.first }

    private fun SQLiteDatabase.put(t: String, vararg p: Pair<String, Any>) = insertWithOnConflict(t, null, ContentValues().apply { p.forEach { (k, v) -> if (v is Int) put(k, v) else put(k, v as String) } }, SQLiteDatabase.CONFLICT_REPLACE).also { check(it >= 0) { "the database refused the row" } }

    fun day(d: Int) = data.days[d] ?: DayLog()
    fun setDay(d: Int, l0: DayLog) { clocked(d);
        val was = data; val l = was.selfTicked(d, l0.owned(day(d)), today); data = data.copy(days = if (l.blank) data.days - d else data.days + (d to l)); recompute(); if (d == today && !demo) setPref("lastLog", if (l.isEmpty) "" else "$d")
        write(was) { if (l.blank) it.delete("days", "date=?", arrayOf(d.toString())) else it.put("days", "date" to d, "json" to l.json().toString()) }
    }
    fun saveTx(t: Tx) { com.lifetracker.app.ui.Sound.of(Snd.COIN)
        val was = data; data = data.copy(txs = if (data.txs.any { it.id == t.id }) data.txs.map { if (it.id == t.id) t else it } else data.txs + t); recompute()
        write(was) { it.put("tx", "id" to t.id, "date" to t.date, "json" to t.json().toString()) }
    }
    fun deleteTx(id: String) { val was = data; data = data.copy(txs = data.txs.filter { it.id != id }); recompute(); write(was) { it.delete("tx", "id=?", arrayOf(id)) } }
    /** Everything except days and money rows. */
    fun edit(f: (AppData) -> AppData) {
        val was = data; val old = data.docs(); data = f(data); val new = data.docs(); recompute()
        write(was) { w -> new.forEach { (k, v) -> val s = v.toString(); if (s != old[k].toString()) w.put("docs", "k" to k, "json" to s) } }
    }
    fun setGoal(key: String, value: Double?, from: Int) = edit { a -> val l = (a.goals[key] ?: emptyList()).filter { it.date != from }; a.copy(goals = a.goals + (key to (l + Change(from, value)).sortedBy { it.date })) }
    /** A new habit also switches the category on: whoever left it out in the setup would otherwise never see it in the log. */
    fun setHabit(slot: Int, name: String, from: Int) = edit { a -> a.copy(nums = if (name.isBlank()) a.nums else a.nums - "off_HABITS", habitNames = a.habitNames.filterNot { it.slot == slot && it.date == from } + NameChange(from, slot, name)) }
    fun setNum(k: String, v: Double) = edit { it.copy(nums = it.nums + (k to v)) }
    /** Interface choices belong to the phone, not to the data, so sample data and backups never change them. */
    private val ui = mutableStateMapOf<String, String>().apply { flags.all.forEach { (k, v) -> if (k.startsWith("ui.") && v is String) put(k, v) } }
    // seasons follow the calendar by themselves; whoever had picked a colour of their own keeps it
    init { if (pref("scheme").isEmpty() && (pref("accent").isNotEmpty() || pref("black") == "1")) { ui["ui.scheme"] = "Classic"; flags.edit().putString("ui.scheme", "Classic").apply() } }
    fun pref(k: String) = ui["ui.$k"] ?: ""
    /** For phones that updated before the app kept its own note of this. */
    val hadVersion: String by lazy { flags.getString("had", null) ?: flags.getString("version", null)?.takeIf { it != version } ?: "1.7.3" }
    /** The currency everything is shown in. Kept with the data, so the computer uses the same one. Sums stay the numbers they are. */
    fun setCoin(code: String) { if (demo) { setPref("coin", code); recompute() } else edit { it.copy(prefs = it.prefs + ("coin" to code)) } }
    fun setPref(k: String, v: String) { val old = pref(k); ui["ui.$k"] = v; flags.edit().putString("ui.$k", v).apply(); if (k == "lang") { Words.ready(app); if (old != v) mark("lang") }; if (k in LOOKS && old != v) { if (k == "scheme") mark("theme"); paintWidgets() } }
    private var repaint: Job? = null
    /** Draws the widgets again in the colours of now. */ private fun paintWidgets() { repaint?.cancel(); repaint = scope.launch { delay(400); withContext(io) { runCatching { com.lifetracker.app.refreshWidgets(app) } } } }
    /** Grows after every finished calculation. Widgets wait for it. */
    var saves = 0; private set
    /** Counts something done in the app for achievements, but only as far as one of them needs it. */
    fun mark(k: String, by: Int = 1) { if (demo || !onboarded || !data.featsOn) return; val n = data.marks[k] ?: 0; if (n < (MARKS[k] ?: 0)) edit { it.copy(marks = it.marks + (k to minOf(n + by, MARKS[k] ?: 0))) } }
    /** Achievements and what was counted for them start over. Challenges you finished are part of your days and stay. */
    fun clearFeats() = edit { it.copy(feats = emptyMap(), marks = emptyMap()) }
    /** Hands out achievements, dated today. */
    fun hand(l: List<Feat>) { if (l.isNotEmpty()) edit { a -> a.copy(feats = a.feats + l.associate { it.id to today }) } }
    companion object { private val LOOKS = setOf("scheme", "theme", "accent", "black", "catcol", "lang", "eyes"); private val MARKS: Map<String, Int> by lazy { FEATS.filter { it.id.startsWith("m") && it.group in setOf("Exploring", "Secrets", "Company") }.groupBy { it.id.drop(1).substringBefore("x" + it.need) }.mapValues { (_, l) -> l.maxOf { it.need } } + mapOf("asked" to 20, "otherq" to 10, "notefind" to 1, "flashback" to 1) }
        /** The store of the open app, so widgets change the same data. */ @Volatile var live: Store? = null }

    private fun replaceAll(a: AppData) {
        val was = data; data = a; recompute()
        write(was) { w -> w.delete("days", null, null); w.delete("tx", null, null); w.delete("docs", null, null)
            a.days.forEach { (k, v) -> w.put("days", "date" to k, "json" to v.json().toString()) }
            a.txs.forEach { w.put("tx", "id" to it.id, "date" to it.date, "json" to it.json().toString()) }
            a.docs().forEach { (k, v) -> w.put("docs", "k" to k, "json" to v.toString()) } }
    }
    /** Reads the file first, keeps a copy of what is here now, then replaces it. */
    fun restore(json: String) { val a = AppData.restore(json); if (broken != null) freshFile(); if (a.name.isNotEmpty()) setPref("name", a.name); keepCopy(data, "before-restore"); replaceAll(a); if (!onboarded) finishOnboarding() }

    // ---------- backups ----------
    private val copies = File(app.filesDir, "copies")
    /** Copies kept inside the app: one per day of use, one before every update and restore. The newest eight stay. */
    private fun keepCopy(a: AppData, why: String = "") { if (demo || a.days.isEmpty() && a.txs.isEmpty()) return; val v = app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""; val old = flags.getString("version", "1.1"); if (old != v) flags.edit().putString("version", v).putString("had", old).apply()
        val name = "${LocalDate.now()}" + (if (why.isNotEmpty()) "-$why" else if (old != v) "-before-$v" else "") + ".json"
        scope.launch { try { withContext(io) { copies.mkdirs(); val f = File(copies, name); if (why.isNotEmpty() || !f.exists()) { val t = File(copies, "tmp"); t.writeText(AppData.backup(a)); t.renameTo(f) }; copies.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() } } } catch (_: Exception) { } } }
    fun copyList(): List<File> = copies.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() } ?: emptyList()

    /** Folder picked for automatic backups, or "". */
    val folder get() = pref("folder")
    val folderFailed get() = pref("folderErr") == "1"
    /** The copy in Documents, which needs no folder. A folder of your own takes its place. */
    val shelf get() = pref("shelf") == "1" && SafeCopy.works
    fun setShelf(on: Boolean) { setPref("shelf", if (on) "1" else ""); setPref("folderErr", ""); if (on) { flags.edit().putBoolean("changed", true).apply(); autoBackup() } }
    /** Whether anything makes copies by itself. */
    val copying get() = folder.isNotEmpty() || cloud.isNotEmpty() || shelf
    fun setFolder(u: Uri?) { val cr = app.contentResolver; val rw = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        if (u == null) { runCatching { cr.releasePersistableUriPermission(Uri.parse(folder), rw) }; setPref("folder", ""); setPref("folderErr", ""); return }
        cr.takePersistableUriPermission(u, rw); setPref("folder", u.toString()); setPref("folderErr", ""); flags.edit().putBoolean("changed", true).putBoolean("cloudDue", true).apply(); autoBackup() }
    // ---------- a copy in the cloud ----------
    /** The file picked for the cloud copy, or "". It is written by Android's own file service, so the app itself never signs in anywhere. */
    val cloud get() = pref("cloud"); val cloudFailed get() = pref("cloudErr") == "1"; /** Day of the last copy that arrived. */ val cloudDay get() = pref("cloudDay").toIntOrNull()
    /** Whether that file really lies in Google Drive, and not on the phone. */ val cloudIsDrive get() = cloud.isNotEmpty() && Uri.parse(cloud).authority.orEmpty().startsWith("com.google.android.apps.docs")
    fun setCloud(u: Uri?) { val cr = app.contentResolver; val rw = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION; if (cloud.isNotEmpty()) runCatching { cr.releasePersistableUriPermission(Uri.parse(cloud), rw) }; setPref("cloudErr", ""); setPref("cloudDay", ""); if (u == null) { setPref("cloud", ""); return }
        cr.takePersistableUriPermission(u, rw); setPref("cloud", u.toString()); mark("cloud"); flags.edit().putBoolean("cloudDue", true).apply(); cloudBackup() }
    /** Makes the next copy go out even when nothing changed. */ fun touchCloud() { flags.edit().putBoolean("cloudDue", true).apply() }
    /** Sends today's copy when something changed. A failed try is repeated the next time the app goes to the background. */
    fun cloudBackup(done: (Boolean) -> Unit = {}) { val to = cloud; val a = data; if (demo || to.isEmpty() || a.days.isEmpty() && a.txs.isEmpty() || !flags.getBoolean("cloudDue", true) && cloudDay == today) return; flags.edit().putBoolean("cloudDue", false).apply()
        scope.launch { val ok = try { withContext(io) { val b = closed(AppData.backup(a)).toByteArray(); (app.contentResolver.openOutputStream(Uri.parse(to), "wt") ?: error("file not opened")).use { it.write(b) } }; true } catch (_: Exception) { false }; if (ok) { setPref("cloudDay", "$today"); setPref("cloudErr", ""); setPref("backup", "$today") } else { setPref("cloudErr", "1"); flags.edit().putBoolean("cloudDue", true).apply() }; done(ok) } }
    /** Writes today's file into the chosen folder when something changed. Runs when the app goes to the background. */
    fun autoBackup(done: (Boolean) -> Unit = {}) { val dir = folder; val a = data; if (demo || dir.isEmpty() && !shelf || a.days.isEmpty() && a.txs.isEmpty()) return; if (!flags.getBoolean("changed", true) && pref("backup") == "$today") return
        flags.edit().putBoolean("changed", false).apply()
        scope.launch { val ok = try { withContext(io) { val name = "$AUTO${LocalDate.now()}.json"; val lock = Vault.read(pref("vault")); val plain = AppData.backup(a); val text = lock?.lock(plain) ?: plain; val back = if (dir.isEmpty()) SafeCopy.save(app, name, text) else intoFolder(Uri.parse(dir), name, text); GoodCopy.read(lock?.reopen(back) ?: back, a, System.currentTimeMillis()) }.let { setPref("proof", it.text()) }; true } catch (_: Exception) { false }
            if (ok) { setPref("backup", "$today"); setPref("folderErr", "") } else { setPref("folderErr", "1"); flags.edit().putBoolean("changed", true).putBoolean("cloudDue", true).apply() }; done(ok) } }
    /** The last copy that was read back and found complete. */ val proof get() = GoodCopy.of(pref("proof"))
    private fun intoFolder(tree: Uri, name: String, text: String): String { val cr = app.contentResolver; val id = DocumentsContract.getTreeDocumentId(tree); val have = HashMap<String, String>()
        cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, id), arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { while (it.moveToNext()) have[it.getString(1) ?: ""] = it.getString(0) } ?: error("folder not readable")
        val u = have[name]?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it) } ?: DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, id), "application/json", name) ?: error("file not created")
        (cr.openOutputStream(u, "wt") ?: error("file not opened")).use { it.write(text.toByteArray()) }; val back = (cr.openInputStream(u) ?: error("file not opened")).use { it.readBytes().decodeToString() }
        // only files this app named itself, and only beyond the newest seven
        have.keys.filter { Regex(Regex.escape(AUTO) + "\\d{4}-\\d\\d-\\d\\d\\.json").matches(it) && it != name }.sortedDescending().drop(6).forEach { runCatching { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, have.getValue(it))) } }; return back }
    /** A copy to hand to another app, such as mail to yourself. */
    fun shareIntent(): Intent { val f = File(app.cacheDir, "share").apply { mkdirs() }.let { File(it, "life-tracker-${LocalDate.now()}.json") }; f.writeText(backup()); val u = FileProvider.getUriForFile(app, app.packageName + ".files", f)
        return Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_SUBJECT, "Life Tracker backup ${LocalDate.now()}").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = android.content.ClipData.newRawUri("", u) }, tr("Send your backup")) }
    fun backup() = closed(AppData.backup(data))
    /** Backups that leave the app are locked when a password is set. The key stays on this phone, the password is never kept. */
    private fun closed(text: String) = Vault.read(pref("vault"))?.lock(text) ?: text
    val hasPassword get() = pref("vault").isNotEmpty()
    /** Takes about a second, so it runs in the background. Null removes the password for new backups. */
    suspend fun setPassword(p: String?) { val v = if (p == null) "" else withContext(Dispatchers.Default) { Vault.of(p).text() }; setPref("vault", v); flags.edit().putBoolean("changed", true).putBoolean("cloudDue", true).apply() }
    /** Undo: puts an earlier state of the data back. */
    fun putBack(a: AppData) = replaceAll(a)
    /** Empties one day: values, habit ticks and note, and its purchases when [money] is on. */
    fun clearDay(d: Int, money: Boolean) { if (!demo) setPref("hcSkip", (pref("hcSkip").split(",").filter { it.isNotEmpty() } + "$d").takeLast(60).joinToString(",")); setDay(d, DayLog()); if (money) data.txs.filter { it.date == d }.forEach { deleteTx(it.id) } }
    /** Back to a fresh install: every day, purchase, goal, habit and preference. */
    fun reset() { setPref("pc.key", ""); replaceAll(AppData()); val d = db; scope.launch(io) { runCatching { d.writableDatabase.delete("sync", null, null); side = Side2(AppData(), HashMap(), 0, "ph") } }; app.deleteDatabase("demo.db"); copies.deleteRecursively(); Catch.set(app, false); Catch.unmute(app); File(app.cacheDir, "share").deleteRecursively(); if (folder.isNotEmpty()) setFolder(null); if (cloud.isNotEmpty()) setCloud(null); ui.clear(); flags.edit().clear().apply(); onboarded = false; paintWidgets() }

    private var turning = false
    /** The sample is made in the background, so a slow phone never stands still. Until it is there, the loading picture shows. */
    fun switchDemo(on: Boolean) {
        if (on == demo || turning) return
        if (!on) { turn(false); load(); return }
        turning = true; job?.cancel(); snap = null; val me = data.name; val t = today
        scope.launch { val x = withContext(Dispatchers.Default) { Demo.make(t).let { it.copy(prefs = if (me.isEmpty()) it.prefs else it.prefs + ("name" to me), nums = it.nums + mapOf("guess_HEALTH" to 85.0, "guess_NUTR" to 60.0, "guess_PROD" to 72.0, "guess_MOOD" to 80.0, "guess_SCREEN" to 50.0, "guess_HABITS" to 90.0, "guess_FIN" to 65.0)) } }
            turn(true); turning = false; replaceAll(x); val d = data; val m = withContext(Dispatchers.Default) { medals(d, today) }; if (demo && data === d) edit { it.copy(feats = m) } }
    }
    private fun turn(on: Boolean) { flags.edit().putBoolean("demo", on).commit(); demo = on; db = Db(app, dbName()) /* pending writes keep their own database object */ }
    /** The code friends' phones know this account by. Made once and kept in the backup. */
    fun account(): String = data.prefs["id"] ?: if (demo) "0".repeat(16) else newAccount().also { id -> edit { it.copy(prefs = it.prefs + ("id" to id)) } }
    val version: String by lazy { app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "" }
    /** Notes as a text file for another app. */
    fun shareNotes(text: String): Intent { val f = File(File(app.cacheDir, "share").apply { mkdirs() }, "journal-${LocalDate.now()}.txt"); f.writeText(text); val u = FileProvider.getUriForFile(app, app.packageName + ".files", f)
        return Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = android.content.ClipData.newRawUri("", u) }, tr("Send your notes")) }
    fun shareVersus(s: Side): Intent { val f = File(File(app.cacheDir, "share").apply { mkdirs() }, "versus-card.json"); f.writeText(s.json().toString()); val u = FileProvider.getUriForFile(app, app.packageName + ".files", f)
        return Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = android.content.ClipData.newRawUri("", u) }, tr("Send your Versus card")) }
    /** The one who keeps you company, the same on your computer. */
    val pet: Pet get() = petOf(if (demo) pref("pet") else data.prefs["pet"] ?: pref("pet"))
    private var petTried: Pet? = null
    fun choosePet(p: Pet) { setPref("pet", p.key); if (demo) petTried = p else edit { it.copy(prefs = it.prefs + ("pet" to p.key)) } }
    fun setName(n: String) { edit { it.copy(prefs = if (n.isBlank()) it.prefs - "name" else it.prefs + ("name" to n.trim())) }; setPref("name", n.trim()); Words.ready(app) }

    // ---------- what the phone already knows ----------
    val phoneOn get() = pref("hc") == "1"
    val foodOn get() = pref("hcFood") == "1"
    val moveOn get() = pref("hcMove") == "1"
    val pulseOn get() = pref("hcPulse") == "1"
    /** Reads the resting heart rate from now on, into a tracker of its own. */
    fun pulse(on: Boolean) { setPref("hcPulse", if (on) "1" else ""); if (on) { edit { a -> if (a.trackers.any { it.id == HEART }) a.copy(trackers = a.trackers.map { if (it.id == HEART) it.copy(off = false) else it }) else a.copy(trackers = a.trackers + heartTracker(today)) }; phoneSync() } }
    val usageOn get() = pref("usage") == "1"
    /** Apps left out of phone time, such as the ones used for study. */
    val usageOff get() = pref("usageOff").split(",").filter { it.isNotEmpty() }.toSet()
    /** What each day of the phone was made of. Stays in a file on this phone: never in a backup, never synced. */
    var phoneUse by mutableStateOf<Map<Int, PhoneUse>?>(null); private set
    private val useFile = File(app.filesDir, "phone_use.json")
    private suspend fun keepUse(new: Map<Int, PhoneUse>) { val t = today; phoneUse = withContext(Dispatchers.IO) { synchronized(useFile) { val old = phoneUse ?: readUse(); val m = phoneMerge(old, new, t); if (new.isNotEmpty()) runCatching { val f = File(useFile.path + ".new"); f.writeText(org.json.JSONObject().also { o -> m.forEach { (d, u) -> o.put("$d", u.json()) } }.toString()); f.renameTo(useFile) }; m } } }
    private fun readUse(): Map<Int, PhoneUse> = runCatching { val o = org.json.JSONObject(useFile.readText()); o.keys().asSequence().associate { it.toInt() to PhoneUse.of(o.getJSONObject(it)) } }.getOrDefault(emptyMap())
    fun openUse() { if (phoneUse == null) scope.launch { keepUse(emptyMap()) } }
    fun forgetUse() { useFile.delete(); phoneUse = emptyMap() }
    /** What an app is for, where you said so yourself. */
    val usageKinds: Map<String, AppKind> get() = pref("usageKinds").split(",").mapNotNull { x -> val (a, k) = x.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null; AppKind.entries.firstOrNull { it.name == k }?.let { a to it } }.toMap()
    fun setKind(a: String, k: AppKind?) = setPref("usageKinds", (if (k == null) usageKinds - a else usageKinds + (a to k)).entries.joinToString(",") { "${it.key}=${it.value.name}" })
    fun setCounts(a: String, on: Boolean) { setPref("usageOff", (if (on) usageOff - a else usageOff + a).joinToString(",")); phoneSync() }
    /** Brings in the last days. Blank values are filled and earlier imports refreshed; anything you typed stays yours. Reports changed days, or -1 when something didn't answer. */
    fun phoneSync(done: (Int) -> Unit = {}) { if (demo || !(phoneOn || foodOn || moveOn || pulseOn || usageOn) || snap == null) return; val from = maxOf(today - 28, data.start.coerceAtMost(today)); val t = today; val skip = usageOff; scope.launch { var bad = false; val got = HashMap<Int, PhoneDay>()
        if (usageOn) { val u = try { withContext(Dispatchers.IO) { if (Usage.allowed(app)) Usage.days(app, t - 6, t) else null } } catch (_: Exception) { null }; setPref("usageErr", if (u == null) "1" else ""); if (u == null) bad = true else { keepUse(u)
            u.forEach { (d, m) -> if (d >= from) got[d] = PhoneDay(phone = Math.round(m.without(skip).total / 60.0).toInt()) } } }
        if (t < LOCK) { done(if (bad) -1 else 0); return@launch }
        val beat = pulseOn && data.trackers.any { it.id == HEART && !it.off }; if (phoneOn || foodOn || moveOn || beat) { val h = try { withContext(Dispatchers.IO) { Phone.read(app, from, t, phoneOn, foodOn, moveOn, beat) } } catch (_: Exception) { null }; setPref("hcErr", if (h == null) "1" else ""); if (h == null) bad = true else h.forEach { (d, p) -> got[d] = p.copy(phone = got[d]?.phone) } }
        val n = fill(got); if (!bad) setPref("hcAt", "${System.currentTimeMillis()}"); done(if (bad) -1 else n) } }
    private fun fill(got: Map<Int, PhoneDay>): Int { if (demo) return 0; val skip = pref("hcSkip").split(",").toSet()
        val new = got.filterKeys { "$it" !in skip }.mapNotNull { (d, p) -> val old = day(d); val l = data.selfTicked(d, merge(old, p), today); if (l == old) null else d to l }.toMap()
        if (new.isNotEmpty()) { val was = data; data = data.copy(days = data.days + new); recompute(); write(was) { w -> new.forEach { (d, l) -> w.put("days", "date" to d, "json" to l.json().toString()) } } }; return new.size }
    /** Habits with a rule that had to wait for the end of the day. */
    fun selfTick() { if (demo || !onboarded) return; val new = data.selfDue(today); if (new.isEmpty()) return; val was = data; data = data.copy(days = data.days + new); recompute(); write(was) { w -> new.forEach { (d, l) -> w.put("days", "date" to d, "json" to l.json().toString()) } } }
    /** What another app knew: days, habits and trackers, in one go. Only blanks are filled. */
    fun bring(p: Past) { keepCopy(data, "before-import"); replaceAll(data.bring(p, today)) }
    /** Days from a StayFree file. Only days since tracking began, and never over a value you typed. */
    fun fillPhone(m: Map<Int, Int>) = fill(m.filterKeys { it in data.start..today }.mapValues { PhoneDay(phone = it.value) })

    /** Days since the last saved backup, or null when there is none. */
    val backupAge: Int? get() = pref("backup").toIntOrNull()?.let { today - it }
    fun finishOnboarding() { flags.edit().putBoolean("onboarded", true).apply(); onboarded = true }
    /** Called on resume so the app follows midnight. */
    fun tick() { val t = LocalDate.now().ep(); if (t != today) { if (t > today && gone == null) gone = today; today = t; recompute(); renew(); selfTick() } }
    /** A day that ended while its log may still be open. */ private var gone: Int? = null
    /** Set when somebody comes back to the app on a new day: the log of that old day should not wait for them. */ var turned by mutableStateOf<Int?>(null)
    /** Back after [away] milliseconds. Who is only gone for a moment around midnight finds the page as it was. */
    fun back(away: Long) { tick(); if (gone != null && away >= 600_000) { turned = gone; gone = null } }
    /** The last day the app was used, when so much time went by that the phone's clock may be wrong. Payments wait for an answer. */
    var jump by mutableStateOf<Int?>(null); private set
    fun rightDate() { setPref("daySeen", "$today"); jump = null; renew() }
    fun wrongDate() { jump = null }
    /** Subscriptions that log themselves. */
    fun renew() { if (demo || !onboarded || today < LOCK) return; val last = pref("daySeen").toIntOrNull()
        if (last != null && today - last > 60 && data.subs.any { it.active && it.auto }) { jump = last; return }; jump = null; if (last != today) setPref("daySeen", "$today"); flex(); val (t, s) = data.renew(today); if (t.isEmpty() && s == data.subs) return; all { it.copy(subs = s, txs = it.txs + t) } }
    /** Goals that adjust themselves take their step, when it is time. */
    fun flex() { if (demo) return; val f = data.flex(today); if (f.isNotEmpty()) all { a -> a.copy(goals = a.goals + f.map { (k, v) -> k to ((a.goals[k] ?: emptyList()).filter { it.date != today } + Change(today, v)).sortedBy { it.date } }) } }
    /** Several rows at once, such as a check-in: one calculation, one write. */
    fun all(f: (AppData) -> AppData) { val was = data; val a = f(was); if (a == was) return; data = a; recompute(); write(was) { it.change(was, a) } }

    fun csvDays(): String {
        val a = exportable(data); val e = Engine(a, today); val own = a.trackers.map { it to e.own(it) }
        fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        fun num(v: Double) = if (v.isNaN()) "" else String.format(java.util.Locale.US, "%.2f", v)
        val b = StringBuilder("Date," + S.entries.joinToString(",") { it.label } + own.joinToString("") { "," + q(it.first.name) } + ",Workout type,One thing,Done,Note\n")
        for (i in 0 until e.n) if (e.logged[i] || data.days[e.date(i)]?.blank == false) {
            val l = data.days[e.date(i)]; b.append(Fmt.date(e.date(i)))
            S.entries.forEach { s ->
                val v = if (s == S.COUNTER) l?.counter?.toDouble() ?: Double.NaN else if (s == S.PARTNER) l?.partner?.let { if (it) 1.0 else 0.0 } ?: Double.NaN else e[s][i]
                b.append(',').append(if (!v.isNaN() && s.f == "clock") Fmt.clock(v) else num(v))
            }
            own.forEach { (_, v) -> b.append(',').append(num(v[i])) }
            b.append(',').append(q(l?.workoutType ?: "")).append(',').append(q(l?.plan ?: "")).append(',').append(when (l?.planDone) { true -> "Yes"; false -> "No"; null -> "" }).append(',').append(q(l?.note ?: "")).append('\n')
        }
        return b.toString()
    }
    fun csvMoney(): String { fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        return "Date,Type,Amount,Paid with,Category,Source,Pot,Kind,Joy,Worth it,Note\n" + data.txs.sortedBy { it.date }.joinToString("") { t -> listOf(Fmt.date(t.date), t.type, String.format(java.util.Locale.US, "%.2f", t.amount), t.pay, q(t.category), q(t.source), q(t.pot), t.kind, t.joy?.toString() ?: "", when (t.worth) { true -> "Yes"; false -> "No"; null -> "" }, q(t.note)).joinToString(",") + "\n" } }
}

/** Start of the names of automatic backup files. */
const val AUTO = "life-tracker-auto-"

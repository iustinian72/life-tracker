package com.lifetracker.app.data

import android.content.Context
import android.net.*
import android.os.Build
import android.util.Base64
import androidx.compose.runtime.*
import com.lifetracker.app.engine.newId
import com.lifetracker.app.sync.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import org.json.JSONObject
import java.io.IOException

/** The one computer this phone shares its data with, over the home Wi-Fi. Nothing else is ever contacted. */
object Computer {
    enum class Step { OFF, SEARCH, COMPARE, WAIT, FAILED }
    var step by mutableStateOf(Step.OFF); private set
    var digits by mutableStateOf(""); private set
    var why by mutableStateOf(""); private set
    var busy by mutableStateOf(false); private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main); private var job: Job? = null; private var line: Wire? = null; private var yes: CompletableDeferred<Boolean>? = null; private val one = Mutex(); private var again = false
    fun paired(s: Store) = s.pref("pc.key").isNotEmpty()
    private fun wifi(c: Context) = c.getSystemService(ConnectivityManager::class.java)?.let { m -> m.getNetworkCapabilities(m.activeNetwork)?.let { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) || it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) } } == true
    fun phoneName(): String = Build.MODEL.let { if (it.startsWith(Build.MANUFACTURER, true)) it else "${Build.MANUFACTURER.replaceFirstChar(Char::uppercase)} $it" }.take(40)

    /** Looks for a computer that is waiting, or calls [address] when it was typed. */
    fun connect(c: Context, s: Store, address: String = "") { stop(); val a = c.applicationContext; if (!wifi(a)) { fail("Connect to your Wi-Fi first."); return }; step = Step.SEARCH; job = scope.launch { try {
            val me = s.pref("pc.me").ifEmpty { newId().also { s.setPref("pc.me", it) } }; val at = withContext(Dispatchers.IO) { if (address.isNotBlank()) address.trim().substringBefore(':') to (address.trim().substringAfter(':', "").toIntOrNull() ?: LAN_PORT) else findHost(null, 6000)?.let { it.first to it.second } } ?: run { fail("No computer found. Check that it says \"Waiting for your phone\", or type its address."); return@launch }
            val w = withContext(Dispatchers.IO) { Wire.call(at.first, at.second, me, null) }; line = w; digits = w.digits; step = Step.COMPARE; val answer = CompletableDeferred<Boolean>().also { yes = it }
            if (!withTimeout(120_000) { answer.await() }) { stop(); return@launch }; step = Step.WAIT; val (key, name) = withContext(Dispatchers.IO) { val k = w.confirm(); w.send(JSONObject().put("name", phoneName()).toString()); k to JSONObject(w.read(20_000)).optString("name", "PC") }
            s.setPref("pc.id", w.peer); s.setPref("pc.name", name.take(40)); s.setPref("pc.host", at.first); s.setPref("pc.port", "${at.second}"); s.setPref("pc.since", "0"); s.setPref("pc.acked", "0"); s.setPref("pc.first", "1"); s.setPref("pc.at", ""); s.setPref("pc.err", ""); s.setPref("pc.key", Base64.encodeToString(key, Base64.NO_WRAP)); w.close(); line = null; step = Step.OFF; sync(a, s)
        } catch (x: CancellationException) { if (step != Step.OFF) fail("It took too long. Try again.") } catch (x: Exception) { fail(if (step == Step.WAIT) "Not accepted on the computer." else if (x is LinkRefused) "That computer isn't waiting for a phone." else "The computer could not be reached. Are both on the same Wi-Fi?") } finally { if (step != Step.OFF) runCatching { line?.close() } } } }
    fun say(ok: Boolean) { yes?.complete(ok) }
    fun stop() { step = Step.OFF; val l = line; line = null; job?.cancel(); scope.launch(Dispatchers.IO) { runCatching { l?.close() } } }
    private fun fail(s: String) { why = s; step = Step.FAILED }
    fun forget(s: Store) { stop(); listOf("pc.key", "pc.id", "pc.name", "pc.host", "pc.port", "pc.since", "pc.acked", "pc.first", "pc.at", "pc.err").forEach { s.setPref(it, "") } }

    /** Sends what changed and takes what the computer has. Quiet when it isn't there: it is tried again after the next edit and when the app opens. */
    fun sync(c: Context, s: Store, done: (Int) -> Unit = {}) { if (!paired(s) || s.demo) return; val a = c.applicationContext; if (!wifi(a)) { done(-1); return }; if (!one.tryLock()) { again = true; return }; busy = true
        scope.launch { var n = -1; try { val key = Base64.decode(s.pref("pc.key"), Base64.NO_WRAP); val me = s.pref("pc.me"); val id = s.pref("pc.id"); val first = s.pref("pc.first") == "1"; val ask = s.askComputer(s.pref("pc.since").toLongOrNull() ?: 0, s.pref("pc.acked").toLongOrNull() ?: 0, first, phoneName()) ?: return@launch; ask.put("app", s.version)
                val r = withContext(Dispatchers.IO) { fun talk(h: String, p: Int) = Wire.call(h, p, me, key, 1500).use { w -> w.send(ask.toString()); JSONObject(w.read(130_000)) }
                    try { talk(s.pref("pc.host"), s.pref("pc.port").toIntOrNull() ?: LAN_PORT) } catch (x: IOException) { val f = findHost(id, 2500) ?: throw x; talk(f.first, f.second).also { withContext(Dispatchers.Main) { s.setPref("pc.host", f.first); s.setPref("pc.port", "${f.second}") } } } }
                if (r.has("error")) { s.setPref("pc.err", "version"); return@launch }; if (!paired(s)) return@launch
                n = s.fromComputer(r, first); s.setPref("pc.since", "${r.getLong("top")}"); s.setPref("pc.acked", "${r.getLong("got")}"); s.setPref("pc.first", ""); s.setPref("pc.at", "${System.currentTimeMillis()}"); s.setPref("pc.err", "")
            } catch (x: CancellationException) { throw x } catch (_: Exception) { s.setPref("pc.err", "away") } finally { busy = false; one.unlock(); done(n); if (again) { again = false; if (n >= 0) sync(a, s) } } } }
}

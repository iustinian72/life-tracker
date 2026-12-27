package com.lifetracker.app.data

import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.os.*
import kotlinx.coroutines.*

/** Versus on the iPhone. The same steps and messages as on Android, with Apple's Bluetooth underneath. */
object Versus { enum class Step { OFF, SEARCH, FOUND, SENDING, DONE, OLD, SELF, LOST }
    var step by mutableStateOf(Step.OFF); private set
    var peer by mutableStateOf<Hello?>(null); private set
    var yes by mutableStateOf(false); private set
    var open by mutableStateOf(false); private set
    var side: Side? = null; private set
    var ready by mutableStateOf<Boolean?>(null); private set
    var refused by mutableStateOf(false); private set
    private val radio by lazy { Radio() }; private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main); private var job: Job? = null; private var agreed: String? = null; private var table: Table? = null; private val guests = HashMap<String, Answer>()
    /** Asks for Bluetooth the first time. */
    fun wake() { radio.start { scope.launch { ready = radio.ready; refused = radio.refused } } }
    fun open(me: Side) { close(); val packed = pack(me); val t = object : Table { override val me = Hello(me.id, me.name, me.ver); override fun card() = packed.also { scope.launch { if (step == Step.FOUND) step = Step.SENDING } }; override fun agreed(id: String) = agreed == id
            override fun met(h: Hello) { scope.launch { if (step == Step.DONE || step == Step.SENDING || step == Step.FOUND && peer?.id == h.id) return@launch; agreed = null; yes = false; peer = h; step = if (h.id == me.id) Step.SELF else if (h.ver != me.ver) Step.OLD else Step.FOUND } }
            override fun got(s: Side) { scope.launch { if (table != null && step != Step.DONE) { side = s; step = Step.DONE } } } }; table = t
        radio.open(airId(versusCode(me.id)), AIR_ASK, AIR_REPLY, { who, b -> guests.getOrPut(who) { Answer(t) }.reply(b) }, { who -> guests.remove(who); scope.launch { if (job == null && (step == Step.FOUND || step == Step.SENDING)) step = Step.LOST } }) { up -> scope.launch { open = up } } }
    fun close() { cancel(); if (table != null) radio.close(); guests.clear(); table = null; open = false }
    fun accept() { agreed = peer?.id; yes = true }
    fun cancel() { job?.cancel(); job = null; agreed = null; yes = false; peer = null; side = null; step = Step.OFF; guests.values.forEach { it.reset() } }
    fun find(code: String) { val t = table ?: return; cancel(); step = Step.SEARCH; job = scope.launch { val end = Native.uptime() + 30000; var done = false
        while (!done && isActive && Native.uptime() < end) { try { val send = withTimeout(end - Native.uptime()) { radio.find(airId(code), AIR_ASK, AIR_REPLY) }; val swapped = ask(t, send, { step != Step.DONE }, { delay(250) }); delay(50); done = swapped || step == Step.OLD || step == Step.SELF; if (!swapped) delay(300) } catch (e: TimeoutCancellationException) { } catch (e: CancellationException) { throw e } catch (_: Exception) { } finally { radio.hangUp() }
            delay(150); if (step == Step.DONE || step == Step.OLD || step == Step.SELF) done = true else if (!done && yes) { step = Step.SEARCH; peer = null; agreed = null; yes = false } else if (!done && step != Step.SEARCH) { step = Step.LOST; done = true } }
        if (step == Step.SEARCH) step = Step.LOST; job = null } }
}

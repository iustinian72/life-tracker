package com.lifetracker.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.*
import android.content.pm.PackageManager
import android.os.*
import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.Meeting
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.util.UUID

/** Finds a friend's phone by its six digits over Bluetooth and swaps cards once both people accept. Android and iPhone speak the same messages (engine/Link.kt).
 *  While the Versus page is open this phone can be found; the friend who types the code asks, the other answers. */
@SuppressLint("MissingPermission") // every entry point checks allowed() first
object Versus {
    enum class Step { OFF, SEARCH, FOUND, SENDING, DONE, OLD, SELF, LOST }
    var step by mutableStateOf(Step.OFF); private set
    var peer by mutableStateOf<Hello?>(null); private set
    var yes by mutableStateOf(false); private set
    /** True while friends can find this phone. */
    var open by mutableStateOf(false); private set
    var side: Side? = null; private set
    /** What a friend types to find this phone. It changes after every battle. */
    var code by mutableStateOf(newCode()); private set
    private val ASK: UUID = UUID.fromString(AIR_ASK); private val REPLY: UUID = UUID.fromString(AIR_REPLY); private fun air(code: String) = ParcelUuid(UUID.fromString(airId(code)))
    private val main = Handler(Looper.getMainLooper()); private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main); private var job: Job? = null
    @Volatile private var agreed: String? = null; private var table: Table? = null; private var server: BluetoothGattServer? = null; private var sign: AdvertiseCallback? = null; private var app: Context? = null
    private class Guest(val answer: Answer) { var reply = ByteArray(0); var long = ByteArray(0); var mtu = 23 }
    private val guests = java.util.concurrent.ConcurrentHashMap<String, Guest>()

    // ---------- may we, can we ----------
    val needs: Array<String> = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun manager(c: Context) = c.getSystemService(BluetoothManager::class.java)
    fun has(c: Context) = c.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE) && manager(c)?.adapter != null
    fun allowed(c: Context) = needs.all { c.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    fun enabled(c: Context) = runCatching { manager(c)?.adapter?.isEnabled == true }.getOrDefault(false)
    /** Up to Android 11 phones only see others while location is on. */
    fun placed(c: Context) = Build.VERSION.SDK_INT >= 31 || Build.VERSION.SDK_INT >= 28 && c.getSystemService(android.location.LocationManager::class.java)?.isLocationEnabled == true || Build.VERSION.SDK_INT < 28

    // ---------- being found ----------
    fun open(c: Context, me: Side) { close(); val a = c.applicationContext; app = a; if (!allowed(a) || !enabled(a)) return; val packed = pack(me)
        table = object : Table { override val me = Hello(me.id, me.name, me.ver); override fun card() = packed.also { main.post { if (step == Step.FOUND) step = Step.SENDING } }; override fun agreed(id: String) = agreed == id; override fun keys(): Sealer = Meeting()
            override fun met(h: Hello) { main.post { if (step == Step.DONE || step == Step.SENDING || step == Step.FOUND && peer?.id == h.id) return@post; agreed = null; yes = false; peer = h; step = if (h.id == me.id) Step.SELF else if (h.ver != me.ver) Step.OLD else Step.FOUND } }
            override fun got(s: Side) { main.post { if (table != null && step != Step.DONE) { side = s; step = Step.DONE; code = newCode() } } } }
        runCatching { val m = manager(a)!!; val s = m.openGattServer(a, Desk) ?: return; server = s
            s.addService(BluetoothGattService(air(code).uuid, BluetoothGattService.SERVICE_TYPE_PRIMARY).apply { addCharacteristic(BluetoothGattCharacteristic(ASK, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)); addCharacteristic(BluetoothGattCharacteristic(REPLY, BluetoothGattCharacteristic.PROPERTY_READ, BluetoothGattCharacteristic.PERMISSION_READ)) })
            val cb = object : AdvertiseCallback() { override fun onStartSuccess(x: AdvertiseSettings?) { main.post { if (sign === this) open = true } }; override fun onStartFailure(why: Int) { main.post { if (sign === this) open = false } } }; sign = cb
            m.adapter.bluetoothLeAdvertiser?.startAdvertising(AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY).setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH).setConnectable(true).setTimeout(0).build(), AdvertiseData.Builder().addServiceUuid(air(code)).setIncludeDeviceName(false).build(), cb) } }
    fun close() { cancel(); val a = app; val m = a?.let { manager(it) }; sign?.let { runCatching { m?.adapter?.bluetoothLeAdvertiser?.stopAdvertising(it) } }; sign = null; runCatching { server?.close() }; server = null; guests.clear(); table = null; open = false }
    fun accept() { agreed = peer?.id; yes = true }
    /** Ends this meeting. The phone can still be found while the page is open. */
    fun cancel() { job?.cancel(); job = null; agreed = null; yes = false; peer = null; side = null; step = Step.OFF; guests.values.forEach { it.answer.reset() } }

    /** Answers whoever typed this phone's code. */
    private object Desk : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(d: BluetoothDevice, status: Int, now: Int) { if (now == BluetoothProfile.STATE_CONNECTED) table?.let { guests[d.address] = Guest(Answer(it)) } else if (guests.remove(d.address) != null) main.post { if (job == null && (step == Step.FOUND || step == Step.SENDING)) step = Step.LOST } }
        override fun onMtuChanged(d: BluetoothDevice, mtu: Int) { guests[d.address]?.mtu = mtu }
        private fun hear(d: BluetoothDevice, b: ByteArray) { guests[d.address]?.let { it.reply = it.answer.reply(b) } }
        override fun onCharacteristicWriteRequest(d: BluetoothDevice, id: Int, ch: BluetoothGattCharacteristic, prepared: Boolean, answer: Boolean, at: Int, v: ByteArray?) { val b = v ?: ByteArray(0); val g = guests[d.address]; if (prepared) { if (g != null && g.long.size + b.size < 600) g.long += b } else if (ch.uuid == ASK) hear(d, b); if (answer) server?.sendResponse(d, id, BluetoothGatt.GATT_SUCCESS, at, b) }
        override fun onExecuteWrite(d: BluetoothDevice, id: Int, run: Boolean) { guests[d.address]?.let { g -> val b = g.long; g.long = ByteArray(0); if (run) hear(d, b) }; server?.sendResponse(d, id, BluetoothGatt.GATT_SUCCESS, 0, null) }
        override fun onCharacteristicReadRequest(d: BluetoothDevice, id: Int, at: Int, ch: BluetoothGattCharacteristic) { val g = guests[d.address]; val r = g?.reply ?: Link.BAD; if (at > r.size) server?.sendResponse(d, id, BluetoothGatt.GATT_INVALID_OFFSET, at, null) else server?.sendResponse(d, id, BluetoothGatt.GATT_SUCCESS, at, r.copyOfRange(at, minOf(r.size, at + (g?.mtu ?: 23) - 1))) }
    }

    // ---------- finding ----------
    /** Looks for the phone with these digits for half a minute. */
    fun find(code: String) { val a = app ?: return; val t = table ?: return; cancel(); step = Step.SEARCH
        job = scope.launch { val end = SystemClock.elapsedRealtime() + 30000; var done = false
            while (!done && isActive && SystemClock.elapsedRealtime() < end) { val d = withTimeoutOrNull(end - SystemClock.elapsedRealtime()) { look(a, code) } ?: break; val w = Wire(a, d)
                try { withContext(Dispatchers.IO) { w.connect(code); val swapped = ask(t, { w.send(it) }, { step != Step.DONE }, { delay(250) }); done = swapped || step == Step.OLD || step == Step.SELF; if (!swapped) delay(300) } } catch (e: CancellationException) { if (e !is TimeoutCancellationException) throw e } catch (_: Exception) { } finally { w.close() }
                delay(150); if (step == Step.DONE || step == Step.OLD || step == Step.SELF) done = true else if (!done && yes) { step = Step.SEARCH; peer = null; agreed = null; yes = false } else if (!done && step != Step.SEARCH) { step = Step.LOST; done = true } }
            if (step == Step.SEARCH) step = Step.LOST; job = null } }
    private suspend fun look(a: Context, code: String): BluetoothDevice { val s = manager(a)!!.adapter.bluetoothLeScanner ?: error("off"); val hit = CompletableDeferred<BluetoothDevice>(); val cb = object : ScanCallback() { override fun onScanResult(k: Int, r: ScanResult) { hit.complete(r.device) }; override fun onScanFailed(why: Int) { hit.completeExceptionally(IllegalStateException("scan $why")) } }
        s.startScan(listOf(ScanFilter.Builder().setServiceUuid(air(code)).build()), ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), cb); try { return hit.await() } finally { runCatching { s.stopScan(cb) } } }

    /** One connection to a friend's phone: write a message, read the answer. */
    private class Wire(val a: Context, val d: BluetoothDevice) : BluetoothGattCallback() { private val ev = Channel<Pair<Char, ByteArray>>(Channel.UNLIMITED); private var g: BluetoothGatt? = null; private var q: BluetoothGattCharacteristic? = null; private var r: BluetoothGattCharacteristic? = null
        private suspend fun wait(k: Char, ms: Long = 6000) = withTimeout(ms) { while (true) { val (c, b) = ev.receive(); if (c == '!') error("gone"); if (c == k) return@withTimeout b }; @Suppress("UNREACHABLE_CODE") ByteArray(0) }
        private fun tell(k: Char, st: Int, b: ByteArray = ByteArray(0)) { ev.trySend(if (st == BluetoothGatt.GATT_SUCCESS) k to b else '!' to b) }
        suspend fun connect(code: String) { val x = d.connectGatt(a, false, this, BluetoothDevice.TRANSPORT_LE) ?: error("no link"); g = x; wait('c', 10000); if (x.requestMtu(517)) runCatching { wait('m', 3000) }; x.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH); check(x.discoverServices()); wait('s'); val s = x.getService(air(code).uuid) ?: error("no Versus here"); q = s.getCharacteristic(ASK); r = s.getCharacteristic(REPLY); check(q != null && r != null) }
        @Suppress("DEPRECATION") suspend fun send(b: ByteArray): ByteArray { val x = g!!; if (Build.VERSION.SDK_INT >= 33) check(x.writeCharacteristic(q!!, b, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothStatusCodes.SUCCESS) else { q!!.value = b; q!!.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT; check(x.writeCharacteristic(q)) }; wait('w'); check(x.readCharacteristic(r)); return wait('r') }
        fun close() { runCatching { g?.disconnect() }; runCatching { g?.close() }; g = null; ev.close() }
        override fun onConnectionStateChange(x: BluetoothGatt, st: Int, now: Int) { ev.trySend((if (now == BluetoothProfile.STATE_CONNECTED && st == 0) 'c' else '!') to ByteArray(0)) }
        override fun onMtuChanged(x: BluetoothGatt, mtu: Int, st: Int) { ev.trySend('m' to ByteArray(0)) }
        override fun onServicesDiscovered(x: BluetoothGatt, st: Int) = tell('s', st)
        override fun onCharacteristicWrite(x: BluetoothGatt, c: BluetoothGattCharacteristic, st: Int) = tell('w', st)
        override fun onCharacteristicRead(x: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray, st: Int) = tell('r', st, v)
        @Suppress("DEPRECATION") @Deprecated("Android 12 and older") override fun onCharacteristicRead(x: BluetoothGatt, c: BluetoothGattCharacteristic, st: Int) { if (Build.VERSION.SDK_INT < 33) tell('r', st, c.value ?: ByteArray(0)) } }
}

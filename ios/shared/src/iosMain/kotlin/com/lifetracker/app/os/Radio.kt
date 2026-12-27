@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package com.lifetracker.app.os

import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import platform.CoreBluetooth.*
import platform.Foundation.*
import platform.darwin.NSObject

private fun id(s: String) = CBUUID.UUIDWithString(s)
/** Apple's Bluetooth. Everything happens on the main thread. */
actual class Radio { private var tell: () -> Unit = {}; private var desk: Desk? = null; private var seek: Seek? = null
    actual val ready: Boolean? get() = seek?.let { when (it.central.state) { CBManagerStatePoweredOn -> true; CBManagerStateUnknown, CBManagerStateResetting -> null; else -> false } }
    actual val refused: Boolean get() = CBManager.authorization.let { it == CBManagerAuthorizationDenied || it == CBManagerAuthorizationRestricted }
    actual fun start(changed: () -> Unit) { tell = changed; if (seek == null) { seek = Seek { tell() }; desk = Desk() }; tell() }
    actual fun open(service: String, ask: String, reply: String, hear: (String, ByteArray) -> ByteArray, gone: (String) -> Unit, up: (Boolean) -> Unit) { desk?.open(service, ask, reply, hear, up) }
    actual fun close() { desk?.close() }
    actual suspend fun find(service: String, ask: String, reply: String): suspend (ByteArray) -> ByteArray = seek!!.find(service, ask, reply)
    actual fun hangUp() { seek?.hangUp() }

    /** Can be found, and answers. */
    private class Desk : NSObject(), CBPeripheralManagerDelegateProtocol { private val m = CBPeripheralManager(this, null); private var want: CBMutableService? = null; private var hear: ((String, ByteArray) -> ByteArray)? = null; private var up: (Boolean) -> Unit = {}; private var ask = ""; private val said = HashMap<String, ByteArray>()
        fun open(service: String, ask: String, reply: String, hear: (String, ByteArray) -> ByteArray, up: (Boolean) -> Unit) { this.hear = hear; this.up = up; this.ask = ask.uppercase(); want = CBMutableService(id(service), true).apply { setCharacteristics(listOf(CBMutableCharacteristic(id(ask), CBCharacteristicPropertyWrite, null, CBAttributePermissionsWriteable), CBMutableCharacteristic(id(reply), CBCharacteristicPropertyRead, null, CBAttributePermissionsReadable))) }; go() }
        private fun go() { val s = want ?: return; if (m.state != CBManagerStatePoweredOn) return; m.stopAdvertising(); m.removeAllServices(); m.addService(s) }
        fun close() { want = null; hear = null; said.clear(); if (m.state == CBManagerStatePoweredOn) { m.stopAdvertising(); m.removeAllServices() } }
        override fun peripheralManagerDidUpdateState(peripheral: CBPeripheralManager) { if (peripheral.state == CBManagerStatePoweredOn) go() else up(false) }
        override fun peripheralManager(peripheral: CBPeripheralManager, didAddService: CBService, error: NSError?) { if (error == null && want != null) m.startAdvertising(mapOf<Any?, Any?>(CBAdvertisementDataServiceUUIDsKey to listOf(didAddService.UUID))) else up(false) }
        override fun peripheralManagerDidStartAdvertising(peripheral: CBPeripheralManager, error: NSError?) { up(error == null) }
        /** A long message arrives in pieces, each with its place. */
        override fun peripheralManager(peripheral: CBPeripheralManager, didReceiveWriteRequests: List<*>) { val l = didReceiveWriteRequests.mapNotNull { it as? CBATTRequest }; val first = l.firstOrNull() ?: return; val who = first.central.identifier.UUIDString; val b = l.sortedBy { it.offset }.fold(ByteArray(0)) { x, r -> x + (r.value?.copied() ?: ByteArray(0)) }; hear?.let { said[who] = it(who, b) }; m.respondToRequest(first, CBATTErrorSuccess) }
        override fun peripheralManager(peripheral: CBPeripheralManager, didReceiveReadRequest: CBATTRequest) { val r = didReceiveReadRequest; val b = said[r.central.identifier.UUIDString] ?: ByteArray(0); val at = r.offset.toInt(); if (at > b.size) m.respondToRequest(r, CBATTErrorInvalidOffset) else { r.value = b.copyOfRange(at, b.size).data(); m.respondToRequest(r, CBATTErrorSuccess) } }
    }

    /** Looks for someone, and asks. */
    private class Seek(val tell: () -> Unit) : NSObject(), CBCentralManagerDelegateProtocol, CBPeripheralDelegateProtocol { val central = CBCentralManager(this, null); private var ev = Channel<Pair<Char, ByteArray>>(Channel.UNLIMITED); private var hit: CompletableDeferred<CBPeripheral>? = null; private var p: CBPeripheral? = null; private var q: CBCharacteristic? = null; private var r: CBCharacteristic? = null
        private suspend fun wait(k: Char, ms: Long = 6000): ByteArray = withTimeout(ms) { var out: ByteArray? = null; while (out == null) { val (c, b) = ev.receive(); if (c == '!') error("gone"); if (c == k) out = b }; out }
        suspend fun find(service: String, ask: String, reply: String): suspend (ByteArray) -> ByteArray { hangUp(); ev = Channel(Channel.UNLIMITED); val h = CompletableDeferred<CBPeripheral>(); hit = h; central.scanForPeripheralsWithServices(listOf(id(service)), null); val x = try { h.await() } finally { central.stopScan(); hit = null }
            p = x; x.delegate = this; central.connectPeripheral(x, null); wait('c', 10000); x.discoverServices(listOf(id(service))); wait('s'); val s = x.services?.firstOrNull() as? CBService ?: error("no Versus here"); x.discoverCharacteristics(listOf(id(ask), id(reply)), s); wait('k'); val l = s.characteristics?.mapNotNull { it as? CBCharacteristic } ?: emptyList(); q = l.firstOrNull { it.UUID == id(ask) }; r = l.firstOrNull { it.UUID == id(reply) }; check(q != null && r != null)
            return { b -> x.writeValue(b.data(), q!!, CBCharacteristicWriteWithResponse); wait('w'); x.readValueForCharacteristic(r!!); wait('r') } }
        fun hangUp() { p?.let { central.cancelPeripheralConnection(it) }; p = null; q = null; r = null }
        private fun say(k: Char, e: NSError?, b: ByteArray = ByteArray(0)) { ev.trySend(if (e == null) k to b else '!' to b) }
        override fun centralManagerDidUpdateState(central: CBCentralManager) = tell()
        override fun centralManager(central: CBCentralManager, didDiscoverPeripheral: CBPeripheral, advertisementData: Map<Any?, *>, RSSI: NSNumber) { hit?.complete(didDiscoverPeripheral) }
        override fun centralManager(central: CBCentralManager, didConnectPeripheral: CBPeripheral) = say('c', null)
        @ObjCSignatureOverride override fun centralManager(central: CBCentralManager, didFailToConnectPeripheral: CBPeripheral, error: NSError?) { ev.trySend('!' to ByteArray(0)) }
        @ObjCSignatureOverride override fun centralManager(central: CBCentralManager, didDisconnectPeripheral: CBPeripheral, error: NSError?) { ev.trySend('!' to ByteArray(0)) }
        override fun peripheral(peripheral: CBPeripheral, didDiscoverServices: NSError?) = say('s', didDiscoverServices)
        override fun peripheral(peripheral: CBPeripheral, didDiscoverCharacteristicsForService: CBService, error: NSError?) = say('k', error)
        @ObjCSignatureOverride override fun peripheral(peripheral: CBPeripheral, didWriteValueForCharacteristic: CBCharacteristic, error: NSError?) = say('w', error)
        @ObjCSignatureOverride override fun peripheral(peripheral: CBPeripheral, didUpdateValueForCharacteristic: CBCharacteristic, error: NSError?) = say('r', error, didUpdateValueForCharacteristic.value?.copied() ?: ByteArray(0))
    }
}

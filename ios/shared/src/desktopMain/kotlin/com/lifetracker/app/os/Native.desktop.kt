package com.lifetracker.app.os

import java.io.File

/** A stand-in phone, so the iPhone screens can be opened and tested on a computer. Keeps everything in one folder. */
actual object Native {
    var root = File(System.getProperty("lt.root") ?: "build/phone"); var now: Long? = null; var picked: ByteArray? = null; val shared = ArrayList<Pair<String, ByteArray>>(); var planned: List<Planned> = emptyList(); var barsLight = false; var healthDays: Map<Int, HealthDay> = emptyMap(); var sleep: List<LongArray> = emptyList()
    actual val version = "1.0"; actual val phone = false
    actual fun millis() = now ?: System.currentTimeMillis()
    actual fun uptime() = System.nanoTime() / 1_000_000
    actual fun offset(at: Long) = java.util.TimeZone.getDefault().getOffset(at).toLong()
    private fun f(n: String) = File(root, n).also { it.parentFile.mkdirs() }
    actual fun read(name: String) = f(name).takeIf { it.exists() }?.readText()
    actual fun write(name: String, text: String) = runCatching { val t = f("$name.tmp"); t.writeText(text); f(name).delete(); t.renameTo(f(name)) }.getOrDefault(false)
    actual fun list(folder: String) = (File(root, folder).listFiles() ?: emptyArray()).map { Found(it.name, it.length(), it.lastModified()) }
    actual fun delete(name: String) { f(name).delete() }
    private val prefs = HashMap<String, String>()
    actual fun get(k: String) = prefs[k]
    actual fun set(k: String, v: String?) { if (v == null) prefs.remove(k) else prefs[k] = v }
    actual fun keys(): Set<String> = prefs.keys.toSet()
    actual fun asset(name: String) = listOf("../../app/src/main/assets", "../app/src/main/assets", "app/src/main/assets").map { File(it, name) }.first { it.exists() }.readText()
    actual fun shareText(text: String) { shared += "text" to text.toByteArray() }
    actual fun shareFile(name: String, bytes: ByteArray) { shared += name to bytes }
    actual fun pickFile(done: (ByteArray?) -> Unit) = done(picked)
    actual fun savePicture(png: ByteArray, done: (Boolean) -> Unit) { shared += "gallery.png" to png; done(true) }
    actual fun askNotes(done: (Boolean) -> Unit) { set("notesok", "1"); done(true) }
    actual fun plan(l: List<Planned>) { planned = l }
    actual fun bars(light: Boolean) { barsLight = light }
    actual fun awake(on: Boolean) {}
    actual fun canLock() = true
    actual fun askLock(title: String, done: (Boolean) -> Unit) = done(true)
    private var ic: String? = null
    actual fun icon(name: String?) { ic = name }
    actual fun iconNow() = ic
    actual val health = true
    actual fun askHealth(food: Boolean, done: (Boolean) -> Unit) = done(true)
    actual fun readHealth(from: Int, to: Int, body: Boolean, food: Boolean, done: (Map<Int, HealthDay>?, List<LongArray>) -> Unit) = done(healthDays.filterKeys { it in from..to }, sleep)
    actual fun openSettings() {}
}
/** Phones in the same process, for testing Versus without Bluetooth. */
actual class Radio { companion object { val air = HashMap<String, (String, ByteArray) -> ByteArray>() }
    private var mine: String? = null
    actual val ready: Boolean? = true; actual val refused = false
    actual fun start(changed: () -> Unit) = changed()
    actual fun open(service: String, ask: String, reply: String, hear: (String, ByteArray) -> ByteArray, gone: (String) -> Unit, up: (Boolean) -> Unit) { mine = service; air[service] = hear; up(true) }
    actual fun close() { mine?.let(air::remove); mine = null }
    actual suspend fun find(service: String, ask: String, reply: String): suspend (ByteArray) -> ByteArray { while (service !in air) kotlinx.coroutines.delay(50); return { b -> air.getValue(service)("me", b) } }
    actual fun hangUp() {}
}

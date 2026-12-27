package com.lifetracker.app.os

import com.lifetracker.app.engine.*

class Found(val name: String, val size: Long, val changed: Long)
class Planned(val day: Int, val minute: Int, val title: String, val text: String, val open: String)
/** Steps, sleep, food and water of one day, as Apple Health has them. Nights are start and end in milliseconds. */
class HealthDay(val steps: Double?, val kcal: Double?, val carbs: Double?, val fats: Double?, val protein: Double?, val water: Double?)

/** Everything the shared app asks the phone for. The iPhone answers with Apple's frameworks; the desktop version is only for looking at the screens. */
expect object Native {
    val version: String; val phone: Boolean
    fun millis(): Long
    fun uptime(): Long
    /** Local time minus UTC at that moment, in milliseconds. */ fun offset(at: Long): Long
    fun read(name: String): String?
    /** Writes beside the old file and swaps, so a crash never leaves half a file. */ fun write(name: String, text: String): Boolean
    fun list(folder: String): List<Found>
    fun delete(name: String)
    fun get(k: String): String?
    fun set(k: String, v: String?)
    fun keys(): Set<String>
    /** A text file that ships with the app. */ fun asset(name: String): String
    fun shareText(text: String)
    fun shareFile(name: String, bytes: ByteArray)
    fun pickFile(done: (ByteArray?) -> Unit)
    fun savePicture(png: ByteArray, done: (Boolean) -> Unit)
    fun askNotes(done: (Boolean) -> Unit)
    /** Replaces all planned notifications. */ fun plan(l: List<Planned>)
    fun bars(light: Boolean)
    fun awake(on: Boolean)
    fun canLock(): Boolean
    fun askLock(title: String, done: (Boolean) -> Unit)
    fun icon(name: String?)
    fun iconNow(): String?
    val health: Boolean
    fun askHealth(food: Boolean, done: (Boolean) -> Unit)
    fun readHealth(from: Int, to: Int, body: Boolean, food: Boolean, done: (Map<Int, HealthDay>?, List<LongArray>) -> Unit)
    fun openSettings()
}
/** Bluetooth, the way Versus needs it: be found under one number, answer questions, and ask someone else. */
expect class Radio() {
    /** null while unknown, then whether Bluetooth is on and allowed. */ val ready: Boolean?
    val refused: Boolean
    fun start(changed: () -> Unit)
    fun open(service: String, ask: String, reply: String, hear: (who: String, b: ByteArray) -> ByteArray, gone: (who: String) -> Unit, up: (Boolean) -> Unit)
    fun close()
    /** Looks for that number and connects. The pipe throws when the phones lose each other. */
    suspend fun find(service: String, ask: String, reply: String): suspend (ByteArray) -> ByteArray
    fun hangUp()
}

// ---------- the clock ----------
class Hour(val hour: Int, val minute: Int, val second: Int)
fun localMillis(at: Long = Native.millis()) = at + Native.offset(at)
fun dayNow(): Int = localMillis().floorDiv(86400000L).toInt()
fun hourNow(): Hour { val s = (localMillis().mod(86400000L) / 1000).toInt(); return Hour(s / 3600, s / 60 % 60, s % 60) }
/** Milliseconds until a local midnight. */
fun untilDay(day: Int): Long = day * 86400000L - localMillis()

package com.lifetracker.app

import android.app.Notification
import android.content.*
import android.graphics.Bitmap
import androidx.compose.ui.graphics.toArgb
import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.Hue

/** The dog in the corner of a message, on a ground in the colour of what it is about. Lite and Pico get the words without a picture. */
object DogNote { /** Steps of the grid on each side. */ const val SIZE = 56
    fun on(c: Context): Boolean { val p = c.getSharedPreferences("app", Context.MODE_PRIVATE); return p.getString("ui.lite", "") != "1" && p.getString("ui.edition", "") !in setOf("LITE", "PICO") && "tsar" !in p.getString("ui.homeOff", "")!!.split(",") }
    /** How he sits for a kind of message, and where: a number of the grounds in [Hue.sets]. */
    fun scene(kind: String, minute: Int = 0): Pair<String, Int> = when { kind == "bill" || kind == "money" -> "sit_money" to 3; kind == "week" || kind == "month" || kind == "year" -> "sit_read" to 0; minute >= 22 * 60 -> "lie" to 2; kind == "flight" -> "suit:sit" to 2; kind == "habit" -> "sit_flag" to 4; kind == "alert" -> "tilt" to 6; else -> "sit" to 5 }
    fun pixels(pose: String, ground: Int): IntArray { val n = SIZE; val o = IntArray(n * n); for (y in 0 until n) for (x in 0 until n) { val a = minOf(x, n - 1 - x); val b = minOf(y, n - 1 - y); if (a + b >= 6 && (a > 0 || b > 5) && (b > 0 || a > 5)) o[y * n + x] = ground }
        val g = TSAR.pose(pose); val left = (n - Pet.W) / 2; val top = n - 9 - g.size; val floor = n - 9; for (x in 5 until n - 5) o[floor * n + x] = Hue.dim.copy(alpha = 1f).toArgb()
        for (y in g.indices) for (x in 0 until Pet.W) { val v = TSAR.colors[g[y][x]] ?: continue; val px = left + x; val py = top + y; if (px in 0 until n && py in 0 until n && o[py * n + px] != 0 && (v ushr 24) > 200) o[py * n + px] = v.toInt() }; return o }
    fun picture(kind: String, minute: Int = 0): Bitmap { val (pose, i) = scene(kind, minute); return Bitmap.createScaledBitmap(Bitmap.createBitmap(pixels(pose, Hue.sets[i].first.toArgb()), SIZE, SIZE, Bitmap.Config.ARGB_8888), SIZE * 4, SIZE * 4, false) }
    /** What a lock screen may show when it hides private things: that there is something, never what. */ fun secret(c: Context) = tr(if (on(c)) "Tsar has something for you." else "A reminder for you") }
fun Notification.Builder.dog(c: Context, kind: String, minute: Int = 0): Notification.Builder { if (DogNote.on(c)) setLargeIcon(DogNote.picture(kind, minute)); return this }

package com.lifetracker.app.data

import android.app.Notification
import android.content.*
import android.provider.Settings
import android.service.notification.*
import androidx.compose.runtime.*
import com.lifetracker.app.engine.*

/** Hears payment notifications once the user allows it in Android's settings. Only the sum, the shop and the app's name are kept, and only until they are answered. */
class PaymentListener : NotificationListenerService() {
    override fun onNotificationPosted(n: StatusBarNotification?) { val x = n ?: return; if (x.packageName == packageName || x.isOngoing || !Catch.on(this) || java.time.LocalDate.now().ep() < LOCK) return; if (x.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = x.notification.extras; val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(); val text = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty(); if (x.packageName in Catch.muted(this)) return
        val (v, shop) = runCatching { caughtIn(title, text) }.getOrNull() ?: return; val app = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(x.packageName, 0)).toString() }.getOrDefault(x.packageName)
        Catch.add(this, Caught("${x.postTime.toString(36)}${(v * 100).toLong().toString(36)}", x.postTime, v, shop, "${x.packageName}\n$app")) } }

object Catch { private fun p(c: Context) = c.getSharedPreferences("caught", Context.MODE_PRIVATE)
    /** Grows when something new came in, so an open page notices. */ var news by mutableIntStateOf(0); private set
    /** False in the build that can't read notifications. */ fun exists(c: Context) = runCatching { c.packageManager.getServiceInfo(ComponentName(c, PaymentListener::class.java), 0) }.isSuccess
    fun on(c: Context) = p(c).getBoolean("on", false); fun set(c: Context, on: Boolean) { p(c).edit().putBoolean("on", on).apply(); if (!on) clear(c) }
    fun allowed(c: Context) = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners").orEmpty().split(":").any { it.startsWith(c.packageName + "/") }
    fun ask(c: Context) = c.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    fun all(c: Context) = Caught.list(p(c).getString("l", "[]")!!)
    @Synchronized fun add(c: Context, x: Caught) { p(c).edit().putString("l", Caught.text(all(c).plusOne(x))).apply(); news++ }
    @Synchronized fun drop(c: Context, ids: Set<String>) { p(c).edit().putString("l", Caught.text(all(c).filter { it.id !in ids })).apply(); news++ }
    @Synchronized fun put(c: Context, l: List<Caught>) { p(c).edit().putString("l", Caught.text((all(c) + l).distinctBy { it.id })).apply(); news++ }
    fun clear(c: Context) { p(c).edit().remove("l").apply(); news++ }
    fun muted(c: Context): Set<String> = p(c).getStringSet("mute", emptySet())!!
    fun mute(c: Context, pack: String) { p(c).edit().putStringSet("mute", muted(c) + pack).apply(); drop(c, all(c).filter { it.app.startsWith(pack + "\n") }.map { it.id }.toSet()) }
    fun unmute(c: Context) = p(c).edit().remove("mute").apply() }

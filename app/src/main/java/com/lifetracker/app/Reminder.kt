package com.lifetracker.app

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import com.lifetracker.app.engine.*
import java.time.*

/** At most one notification a day. Inexact on purpose, so no special alarm permission is needed. */
object Reminder {
    const val USUAL = 20 * 60 + 30
    private fun prefs(c: Context) = c.getSharedPreferences("app", Context.MODE_PRIVATE)
    fun minutes(c: Context) = prefs(c).getInt("remind", -1)
    private fun pi(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, ReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun set(c: Context, min: Int) { prefs(c).edit().putInt("remind", min).apply(); schedule(c) }
    fun off(c: Context): Set<String> = prefs(c).getString("n.off", "")!!.split(",").filter { it.isNotEmpty() }.toSet()
    fun setOff(c: Context, s: Set<String>) = prefs(c).edit().putString("n.off", s.joinToString(",")).apply()

    /** News of the month and year comes in the late morning of the 1st, everything else in the evening. */
    fun next(now: LocalDateTime, m: Int): LocalDateTime = (0L..1L).flatMap { k -> val d = now.toLocalDate().plusDays(k); listOfNotNull(if (d.ep() == LOCK) d.atTime(9, 0) else if (d.dayOfMonth == 1) d.atTime(11, 0) else null, d.atTime(m / 60, m % 60)) }.filter { it.isAfter(now.plusSeconds(30)) }.min()
    fun schedule(c: Context) { val am = c.getSystemService(AlarmManager::class.java); val m = minutes(c); if (m < 0) { am.cancel(pi(c)); return }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(LocalDateTime.now(), m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi(c)) }
    /** The evening reminder can wait an hour. It carries its own words, so nothing has to be worked out again. */
    private fun waitTap(c: Context, n: Note1): PendingIntent = PendingIntent.getBroadcast(c, 3, Intent(c, ReminderReceiver::class.java).setAction(LATER).putExtra("title", n.title).putExtra("text", n.text).putExtra("open", n.open), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun wait(c: Context, i: Intent) { c.getSystemService(NotificationManager::class.java).cancel(1)
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 3600_000L, PendingIntent.getBroadcast(c, 4, Intent(c, ReminderReceiver::class.java).setAction(AGAIN).putExtras(i), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)) }
    /** An hour later: only if the day is still empty and still the same one. */
    fun again(c: Context, i: Intent) { com.lifetracker.app.data.Words.ready(c); val today = LocalDate.now().ep(); if (!allowed(c) || minutes(c) < 0 || prefs(c).getInt("n.last", 0) != today || today in state(c).days) return
        post(c, Note1("log", i.getStringExtra("title") ?: return, i.getStringExtra("text") ?: "", i.getStringExtra("open") ?: "log")) }
    const val LATER = "com.lifetracker.app.LATER"; const val AGAIN = "com.lifetracker.app.AGAIN"
    fun allowed(c: Context) = Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun state(c: Context): NoteState { val p = prefs(c); fun ints(k: String) = p.getString(k, "")!!.split(",").mapNotNull { it.toIntOrNull() }
        val today = LocalDate.now().ep()
        return NoteState(p.getString("n.name", "")!!, ints("n.days").toSet(), p.getString("n.years", "")!!.split(",").mapNotNull { x -> x.split(":").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap(), p.getInt("n.streak", 0), p.getInt("n.last", 0), ints("ui.wrapped").toSet() + ints("n.wrapped"),
            p.getString("ui.backup", "")!!.toIntOrNull()?.let { today - it }, (!p.getString("ui.folder", "").isNullOrEmpty() || !p.getString("ui.cloud", "").isNullOrEmpty()), off(c), p.getString("n.cats", "")!!.split(",").mapNotNull { n -> Cat.entries.firstOrNull { it.name == n } }.ifEmpty { Cat.entries }, alert = p.getString("n.alert", "")!!.split("\n").takeIf { it.size == 3 && it[0] !in p.getString("n.alerted", "")!!.split(",") }?.let { Triple(it[0].toInt(), it[1], it[2]) }, money = p.getBoolean("n.money", false), rest = p.getBoolean("n.rest", false), plan = if (p.getInt("n.planDay", 0) == today) p.getString("n.plan", "")!! else "",
            bills = p.getString("n.bills", "")!!.split("\n").mapNotNull { l -> l.split("\t").takeIf { it.size == 4 }?.let { BillNote(it[0].toInt(), it[1], it[2].toDouble(), it[3] == "1") } }) }
    fun show(c: Context) { com.lifetracker.app.data.Words.ready(c); if (!allowed(c)) return; val today = LocalDate.now().ep(); val n = noteFor(today, state(c)) ?: return; val now = LocalTime.now(); if (n.kind == "log" && now.hour * 60 + now.minute < minutes(c) - 5) return // an evening message never comes in the morning
        post(c, n)
        val e = prefs(c).edit().putInt("n.last", today); if (n.kind == "alert") e.putString("n.alerted", (prefs(c).getString("n.alerted", "") + "," + prefs(c).getString("n.alert", "")!!.substringBefore("\n")).trim(',')); if (n.kind == "year") e.putString("n.wrapped", (prefs(c).getString("n.wrapped", "") + "," + n.open.substringAfter(":")).trim(',')); e.apply() }
    private fun post(c: Context, n: Note1) { val nm = c.getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("daily", "One a day", NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(1, Notification.Builder(c, "daily").setSmallIcon(R.drawable.ic_fg).setColor(0xFF0B8A4D.toInt()).setContentTitle(tr(n.title)).setContentText(tr(n.text)).setStyle(Notification.BigTextStyle().bigText(tr(n.text))).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, 2, Intent(c, AppActivity::class.java).putExtra("go", n.open).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).also { b -> if (n.kind == "log") b.addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, tr("In an hour"), waitTap(c, n)).build()) }.build()) }
}
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { when (i.action) { null -> Reminder.show(c); Reminder.LATER -> { Reminder.wait(c, i); return }; Reminder.AGAIN -> { Reminder.again(c, i); return } }; Reminder.schedule(c) }
}

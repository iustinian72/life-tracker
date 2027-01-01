package com.lifetracker.app

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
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
    fun schedule(c: Context) { val am = c.getSystemService(AlarmManager::class.java); val m = minutes(c); val now = System.currentTimeMillis(); val p = prefs(c)
        // one that should have come long ago and never did: the phone's battery saver is the usual reason
        val due = p.getLong("n.next", 0); if (due > 0 && due < now - LATE && p.getLong("n.came", 0) < due) p.edit().putInt("n.missed", p.getInt("n.missed", 0) + 1).putLong("n.next", 0).apply()
        habits(c).forEach { habitAlarm(c, it) }
        if (m < 0) { am.cancel(pi(c)); p.edit().putLong("n.next", 0).apply(); return }
        val at = millis(next(LocalDateTime.now(), m)); am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c)); p.edit().putLong("n.next", at).apply() }
    private const val LATE = 90 * 60_000L
    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    /** How many evening reminders the phone kept back since somebody last looked. */
    fun missed(c: Context) = prefs(c).getInt("n.missed", 0)
    fun forgive(c: Context) = prefs(c).edit().putInt("n.missed", 0).apply()
    /** The phone was off or its clock was changed: nothing was kept back. */
    fun excuse(c: Context) = prefs(c).edit().putLong("n.next", 0).apply()

    // ---------- a try ----------
    /** Sends one in a minute, the same way as the real ones, so it shows whether this phone lets them through. */
    fun test(c: Context) { prefs(c).edit().putLong("n.try", System.currentTimeMillis()).putLong("n.tried", 0).apply(); c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 60_000L, PendingIntent.getBroadcast(c, 5, Intent(c, ReminderReceiver::class.java).setAction(TRY), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)) }
    fun tried(c: Context) { com.lifetracker.app.data.Words.ready(c); prefs(c).edit().putLong("n.tried", System.currentTimeMillis()).apply(); if (allowed(c)) post(c, Note1("test", "It works", "Reminders reach you on this phone.", "home"), 6) }
    /** When the last try was asked for, and when it arrived. 0 for never. */
    fun trial(c: Context): Pair<Long, Long> = prefs(c).let { it.getLong("n.try", 0) to it.getLong("n.tried", 0) }

    // ---------- one habit ----------
    /** A reminder for the habit in [slot], [min] minutes after midnight. */
    class Nudge(val slot: Int, val min: Int)
    fun habits(c: Context): List<Nudge> = prefs(c).getString("n.nudge", "")!!.split(",").mapNotNull { x -> x.split(":").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 }?.let { Nudge(it[0], it[1]) } }
    fun habit(c: Context, slot: Int, min: Int?) { val l = habits(c).filter { it.slot != slot } + listOfNotNull(min?.let { Nudge(slot, it) }); prefs(c).edit().putString("n.nudge", l.joinToString(",") { "${it.slot}:${it.min}" }).apply(); if (min == null) c.getSystemService(AlarmManager::class.java).cancel(habitPi(c, slot)) else habitAlarm(c, Nudge(slot, min)) }
    private fun habitPi(c: Context, slot: Int) = PendingIntent.getBroadcast(c, 100 + slot, Intent(c, ReminderReceiver::class.java).setAction(HABIT + slot).putExtra("slot", slot), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun habitAlarm(c: Context, n: Nudge) { val now = LocalDateTime.now(); val t = now.toLocalDate().atTime(n.min / 60, n.min % 60).let { if (it.isAfter(now.plusSeconds(30))) it else it.plusDays(1) }; c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis(t), habitPi(c, n.slot)) }
    /** Only when the habit still exists, isn't ticked yet and nobody is on a break. */
    fun habitDue(c: Context, slot: Int) { com.lifetracker.app.data.Words.ready(c); val n = habits(c).firstOrNull { it.slot == slot } ?: return; habitAlarm(c, n); val p = prefs(c); val today = LocalDate.now().ep(); if (!allowed(c) || today < LOCK || p.getBoolean("n.rest", false)) return
        val name = p.getString("n.habits", "")!!.split("\n").firstOrNull { it.startsWith("$slot\t") }?.substringAfter('\t')?.takeIf { it.isNotBlank() } ?: return; val done = p.getString("n.ticked", "")!!; if (done.substringBefore(':') == "$today" && "$slot" in done.substringAfter(':').split(',')) return
        val nm = c.getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("habits", tr("Your habits"), NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(100 + slot, Notification.Builder(c, "habits").setSmallIcon(R.drawable.ic_fg).setColor(com.lifetracker.app.ui.Hue.btn.toArgb()).setContentTitle(name).setContentText(tr("You asked to be reminded.")).quietly(c, "habits").dog(c, "habit").setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, 100 + slot, Intent(c, AppActivity::class.java).putExtra("go", "log").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, tr("Done"), PendingIntent.getBroadcast(c, 300 + slot, Intent(c, WidgetTap::class.java).setAction("ticked:$slot"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()).build()) }
    const val TRY = "com.lifetracker.app.TRY"; const val HABIT = "com.lifetracker.app.HABIT"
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
            p.getString("ui.backup", "")!!.toIntOrNull()?.let { today - it }, (!p.getString("ui.folder", "").isNullOrEmpty() || !p.getString("ui.cloud", "").isNullOrEmpty() || p.getString("ui.shelf", "") == "1"), off(c), p.getString("n.cats", "")!!.split(",").mapNotNull { n -> Cat.entries.firstOrNull { it.name == n } }.ifEmpty { Cat.entries }, alert = p.getString("n.alert", "")!!.split("\n").takeIf { it.size == 3 && it[0] !in p.getString("n.alerted", "")!!.split(",") }?.let { Triple(it[0].toInt(), it[1], it[2]) }, money = p.getBoolean("n.money", false), rest = p.getBoolean("n.rest", false), plan = if (p.getInt("n.planDay", 0) == today) p.getString("n.plan", "")!! else "",
            bills = p.getString("n.bills", "")!!.split("\n").mapNotNull { l -> l.split("\t").takeIf { it.size == 4 }?.let { BillNote(it[0].toInt(), it[1], it[2].toDouble(), it[3] == "1") } }) }
    fun show(c: Context) { com.lifetracker.app.data.Words.ready(c); prefs(c).edit().putLong("n.came", System.currentTimeMillis()).apply(); if (!allowed(c)) return; val today = LocalDate.now().ep(); val n = noteFor(today, state(c)) ?: return; if (n.kind == "log" && Cues.voices(c) != Voices.OFF) return /* the planned messages ask for the day themselves */; val now = LocalTime.now(); if (n.kind == "log" && now.hour * 60 + now.minute < minutes(c) - 5) return // an evening message never comes in the morning
        post(c, n)
        val e = prefs(c).edit().putInt("n.last", today); if (n.kind == "alert") e.putString("n.alerted", (prefs(c).getString("n.alerted", "") + "," + prefs(c).getString("n.alert", "")!!.substringBefore("\n")).trim(',')); if (n.kind == "year") e.putString("n.wrapped", (prefs(c).getString("n.wrapped", "") + "," + n.open.substringAfter(":")).trim(',')); e.apply() }
    private fun post(c: Context, n: Note1, id: Int = 1) { val nm = c.getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("daily", "One a day", NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(id, Notification.Builder(c, "daily").setSmallIcon(R.drawable.ic_fg).setColor(com.lifetracker.app.ui.Hue.btn.toArgb()).setContentTitle(tr(n.title)).setContentText(tr(n.text)).setStyle(Notification.BigTextStyle().bigText(tr(n.text))).quietly(c, "daily").dog(c, n.kind).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, if (id == 1) 2 else 6, Intent(c, AppActivity::class.java).putExtra("go", n.open).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).also { b -> if (n.kind == "log") b.addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, tr("In an hour"), waitTap(c, n)).build()); if (n.kind == "log" && Cat.MOOD.name in prefs(c).getString("n.cats", Cat.MOOD.name)!!) listOf("Good day" to 8, "Low day" to 4).forEach { (t, v) -> b.addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, tr(t), PendingIntent.getBroadcast(c, 400 + v, Intent(c, WidgetTap::class.java).setAction("felt:$v"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()) } }.build()) }
}
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { val a = i.action; if (a != null && a.startsWith(Reminder.HABIT)) { Reminder.habitDue(c, i.getIntExtra("slot", -1)); return }; when (a) { null -> Reminder.show(c); Reminder.TRY -> { Reminder.tried(c); return }; com.lifetracker.app.ui.RoundBell.ACTION -> { com.lifetracker.app.ui.RoundBell.ring(c); return }; Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Reminder.excuse(c); Reminder.LATER -> { Reminder.wait(c, i); return }; Reminder.AGAIN -> { Reminder.again(c, i); return } }; Reminder.schedule(c) }
}

/** A lock screen that hides private things shows only that there is something, not which habit or what about. */
private fun Notification.Builder.quietly(c: Context, channel: String) = setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_fg).setColor(com.lifetracker.app.ui.Hue.btn.toArgb()).setContentTitle("Life Tracker").setContentText(DogNote.secret(c)).build())

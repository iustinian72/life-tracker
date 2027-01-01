package com.lifetracker.app

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.RemoteViews
import com.lifetracker.app.engine.*
import java.time.*
import kotlin.math.*

/*
 * The messages of the flight on the phone: each one planned for its own minute (engine/Cues.kt says when and what), with the way to the Moon as a bar,
 * the ship on it, and buttons that work without opening the app.
 */
object Cues { const val CH = "flight"; const val LIVE = "live"; private const val ID = 20; private const val LIVE_ID = 21; const val ACTION = "com.lifetracker.app.CUE"
    private const val NIGHT = 0xFF10141B.toInt(); private const val INK = 0xFFF2F4F7.toInt(); private const val DIM = 0xFF9AA4B5.toInt(); private const val LINE = 0xFF343E4C.toInt(); private const val HOT = 0xFFFF6A3D.toInt()
    private fun prefs(c: Context) = c.getSharedPreferences("app", Context.MODE_PRIVATE)
    /** Off until somebody says yes. Who already had the evening reminder keeps exactly that, at the same time. */
    fun voices(c: Context): Voices = prefs(c).getString("n.voices", null)?.let { v -> Voices.entries.firstOrNull { it.name == v } } ?: Voices.OFF
    /** Somebody has said how much may come. */ fun chosen(c: Context) = prefs(c).contains("n.voices")
    fun setVoices(c: Context, v: Voices) { prefs(c).edit().putString("n.voices", v.name).apply() }
    fun plan(c: Context): List<Cue> = Cue.unpack(prefs(c).getString("n.cues", "")!!)
    fun setPlan(c: Context, l: List<Cue>) { prefs(c).edit().putString("n.cues", Cue.pack(l)).apply(); schedule(c) }
    private fun at(q: Cue) = LocalDate.ofEpochDay(q.day.toLong()).atStartOfDay().plusMinutes(q.min.toLong()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun pi(c: Context) = PendingIntent.getBroadcast(c, ID, Intent(c, CueReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    /** Sets the alarm for the next message. A little late is fine for the phone, so no special permission is needed. */
    fun schedule(c: Context) { val am = c.getSystemService(AlarmManager::class.java); val now = System.currentTimeMillis(); val q = plan(c).firstOrNull { at(it) > now + 20_000 }; if (q == null || voices(c) == Voices.OFF) { am.cancel(pi(c)); return }; am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at(q), pi(c)) }
    /** Shows what is due. One that is more than two hours late belongs to a moment that is over, and stays away. */
    fun show(c: Context) { val now = System.currentTimeMillis(); val p = prefs(c); val last = p.getLong("n.cueAt", 0); val q = plan(c).lastOrNull { at(it) in (now - 2 * 3_600_000L)..(now + 60_000L) && at(it) > last }; if (q != null && voices(c) != Voices.OFF && Reminder.allowed(c) && !p.getBoolean("n.rest", false)) { p.edit().putLong("n.cueAt", at(q)).apply(); com.lifetracker.app.data.Words.ready(c); post(c, q) }; schedule(c) }
    private fun open(c: Context, to: String, n: Int) = PendingIntent.getActivity(c, n, Intent(c, AppActivity::class.java).putExtra("go", if (to == "moon") "page:Moonshot" else to).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun act(c: Context, k: String, n: Int) = PendingIntent.getBroadcast(c, n, Intent(c, WidgetTap::class.java).setAction("cue:$k"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun channel(c: Context, id: String, name: String, level: Int) = c.getSystemService(NotificationManager::class.java).also { m -> m.createNotificationChannel(NotificationChannel(id, tr(name), level).apply { if (id == LIVE) setShowBadge(false) }) }
    private fun hidden(c: Context, ch: String) = Notification.Builder(c, ch).setSmallIcon(R.drawable.n_ship).setColor(HOT).setContentTitle("Life Tracker").setContentText(DogNote.secret(c)).build()

    fun post(c: Context, q: Cue, id: Int = ID) { val m = channel(c, CH, "Your flight", NotificationManager.IMPORTANCE_DEFAULT); val b = Notification.Builder(c, CH).setSmallIcon(R.drawable.n_ship).setColor(HOT).setContentTitle(tr(q.title)).setContentText(tr(q.text)).setAutoCancel(true).setContentIntent(open(c, q.open, 520)).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(hidden(c, CH)).setCategory(Notification.CATEGORY_REMINDER)
        if (q.sub.isNotEmpty()) b.setSubText(tr(q.sub)); b.dog(c, if (q.part >= 0) "flight" else q.kind, q.min); dress(c, b, q.title, q.text, q.part, q.sub, q.marks)
        q.acts.forEachIndexed { i, a -> val t = when (a) { "held" -> "Held it"; "small" -> "Enough today"; else -> "In an hour" }; b.addAction(Notification.Action.Builder(null as Icon?, tr(t), if (a == "later") PendingIntent.getBroadcast(c, 530, Intent(c, CueReceiver::class.java).setAction("$ACTION.LATER").putExtra("q", q.json().toString()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) else act(c, a, 531 + i)).build()) }
        m.notify(id, b.build()) }
    /** The bar: Android 16 has one of its own with the ship travelling on it, older versions get ours as a picture. */
    private fun dress(c: Context, b: Notification.Builder, title: String, text: String, part: Double, sub: String, marks: List<Double>) { if (part < 0) { b.setStyle(Notification.BigTextStyle().bigText(tr(text))); return }
        if (Build.VERSION.SDK_INT >= 36) { val at = (part * 1000).roundToInt().coerceIn(1, 999); b.setStyle(Notification.ProgressStyle().setProgressSegments(listOf(Notification.ProgressStyle.Segment(at).setColor(HOT), Notification.ProgressStyle.Segment(1000 - at).setColor(LINE))).setProgressPoints(marks.map { Notification.ProgressStyle.Point((it * 1000).roundToInt().coerceIn(1, 999)).setColor(INK) }.take(4)).setProgress(at).setProgressTrackerIcon(Icon.createWithResource(c, R.drawable.n_ship))) }
        else { val v = RemoteViews(c.packageName, R.layout.n_flight); v.setTextViewText(R.id.n_title, tr(title)); v.setTextViewText(R.id.n_text, tr(text)); v.setImageViewBitmap(R.id.n_bar, course(part, sub, marks)); v.setContentDescription(R.id.n_bar, tr(sub)); b.setStyle(Notification.DecoratedCustomViewStyle()).setCustomBigContentView(v) } }
    /** The way as a picture: ticks, what is behind, the days on which something was finished, the ship, and the Moon at the end. */
    fun course(part: Double, sub: String, marks: List<Double>, w: Int = 960, h: Int = 132): Bitmap { val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val k = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = NIGHT; k.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 26f, 26f, p); val r = java.util.Random(4); p.color = INK; repeat(46) { p.alpha = 30 + r.nextInt(110); k.drawCircle(r.nextFloat() * w, r.nextFloat() * h, .8f + r.nextFloat() * 1.5f, p) }; p.alpha = 255; val x0 = 34f; val x1 = w - 92f; val y = h * .60f; val x = x0 + (x1 - x0) * part.toFloat()
        p.strokeWidth = 5f; p.strokeCap = Paint.Cap.ROUND; p.color = LINE; k.drawLine(x0, y, x1, y, p); for (i in 0..20) k.drawLine(x0 + (x1 - x0) * i / 20, y - if (i % 5 == 0) 15 else 8, x0 + (x1 - x0) * i / 20, y, p.also { it.strokeWidth = 2.5f }); p.strokeWidth = 7f; p.color = INK; k.drawLine(x0, y, x, y, p); marks.forEach { if (it <= part + .001) k.drawCircle(x0 + (x1 - x0) * it.toFloat(), y, 8f, p) }
        p.color = 0xFFC9CDD3.toInt(); k.drawCircle(w - 50f, y, 28f, p); p.color = 0xFFA3A8B0.toInt(); k.drawCircle(w - 58f, y - 8, 6f, p); k.drawCircle(w - 42f, y + 7, 8f, p); k.drawCircle(w - 50f, y + 17, 4f, p); p.color = HOT; k.drawPath(Path().apply { moveTo(x + 20, y); lineTo(x - 13, y - 14); lineTo(x - 6, y); lineTo(x - 13, y + 14); close() }, p)
        p.color = DIM; p.textSize = 26f; p.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); k.drawText(tr(sub), x0, h * .28f, p); val t = Fmt.pct(part); k.drawText(t, x1 - p.measureText(t), h * .28f, p); return b }

    // ---------- the flight on the lock screen, as long as it lasts ----------
    /** A quiet card that stays: how far, which day, what today asks. Only for those who switch it on. */
    fun live(c: Context, title: String, text: String, part: Double, sub: String, marks: List<Double>, held: Boolean) { val m = channel(c, LIVE, "The flight on the lock screen", NotificationManager.IMPORTANCE_LOW); if (prefs(c).getString("ui.live", "") != "1" || !Reminder.allowed(c) || part < 0) { m.cancel(LIVE_ID); return }
        val b = Notification.Builder(c, LIVE).setSmallIcon(R.drawable.n_ship).setColor(HOT).setContentTitle(tr(title)).setContentText(tr(text)).setSubText(tr(sub)).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setContentIntent(open(c, "home", 540)).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(hidden(c, LIVE)).setCategory(Notification.CATEGORY_PROGRESS); dress(c, b, title, text, part, sub, marks); if (!held) b.addAction(Notification.Action.Builder(null as Icon?, tr("Held it"), act(c, "held", 541)).build()); m.notify(LIVE_ID, b.build()) }
    fun done(c: Context) = c.getSystemService(NotificationManager::class.java).cancel(ID)
    /** An hour later, if the day is still open. */
    fun later(c: Context, s: String) { done(c); c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 3_600_000L, PendingIntent.getBroadcast(c, 532, Intent(c, CueReceiver::class.java).setAction("$ACTION.AGAIN").putExtra("q", s), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)) }
    fun again(c: Context, s: String) { val q = runCatching { Cue.of(org.json.JSONObject(s)) }.getOrNull() ?: return; val today = LocalDate.now().toEpochDay().toInt(); com.lifetracker.app.data.Words.ready(c); if (q.day == today && plan(c).any { it.day == today && it.kind == q.kind } && Reminder.allowed(c)) post(c, Cue(q.day, q.min, q.kind, q.title, q.text, q.open, q.acts - "later", q.part, q.sub, q.marks)) }
}
class CueReceiver : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { when (i.action) { Cues.ACTION -> Cues.show(c); "${Cues.ACTION}.LATER" -> Cues.later(c, i.getStringExtra("q") ?: return); "${Cues.ACTION}.AGAIN" -> Cues.again(c, i.getStringExtra("q") ?: return); else -> Cues.schedule(c) } } }

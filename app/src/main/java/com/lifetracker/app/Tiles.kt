package com.lifetracker.app

import android.app.PendingIntent
import android.content.*
import android.os.Build
import android.service.quicksettings.*
import com.lifetracker.app.engine.*
import java.time.LocalDate

/** Buttons for the quick settings panel. */
abstract class QuickTile : TileService() { protected fun today() = LocalDate.now().ep()
    protected fun paint(label: String, sub: String, on: Boolean) { val t = qsTile ?: return; com.lifetracker.app.data.Words.ready(this); t.label = tr(label); if (Build.VERSION.SDK_INT >= 29) t.subtitle = tr(sub); t.state = if (today() < LOCK) Tile.STATE_UNAVAILABLE else if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; t.updateTile() } }
class LogTile : QuickTile() {
    override fun onStartListening() { val p = getSharedPreferences("app", Context.MODE_PRIVATE); val d = p.getString("n.days", "")!!.split(","); val done = "${today()}" in d; val n = p.getInt("n.streak", 0); paint("Log today", if (done) (if (n > 1) "$n days in a row" else "Done") else "Not yet", done) }
    @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated") override fun onClick() { val i = Intent(this, AppActivity::class.java).setAction("com.lifetracker.app.ADD_log").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP); if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 31, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)) else startActivityAndCollapse(i) } }
class WaterTile : QuickTile() {
    private fun cup() = runCatching { org.json.JSONObject(java.io.File(filesDir, "widget.json").readText()).optInt("cup", 250) }.getOrDefault(250)
    private fun ml() = runCatching { org.json.JSONObject(java.io.File(filesDir, "widget.json").readText()).let { if (it.optInt("day") == today()) it.optDouble("water", 0.0) else 0.0 } }.getOrDefault(0.0)
    override fun onStartListening() = ml().let { paint("+${cup()} ml water", "${Fmt.n0(it)} ml today", it > 0) }
    override fun onClick() { val v = ml() + cup(); sendBroadcast(Intent(this, WidgetTap::class.java).setAction("water:${cup()}")); paint("+${cup()} ml water", "${Fmt.n0(v)} ml today", true) } }

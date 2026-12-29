package com.lifetracker.app.data

import android.app.AppOpsManager
import android.app.usage.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import com.lifetracker.app.engine.*
import com.lifetracker.app.ui.ICONS
import java.time.ZoneId

/** Phone time from Android's own usage log. Android keeps the details for only a few days, so the app copies the totals over whenever it opens. */
object Usage {
    fun allowed(c: Context): Boolean { val m = c.getSystemService(AppOpsManager::class.java); @Suppress("DEPRECATION") val r = if (Build.VERSION.SDK_INT >= 29) m.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) else m.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        return if (r == AppOpsManager.MODE_DEFAULT) c.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED else r == AppOpsManager.MODE_ALLOWED }
    /** The page with this app's own switch where Android has one, else the list. */
    fun open(c: Context) { val i = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS); runCatching { c.startActivity(Intent(i).setData(Uri.parse("package:" + c.packageName))) }.onFailure { c.startActivity(i) } }
    /** Home screens are left out: looking at your wallpaper isn't an app. */
    private fun homes(c: Context) = c.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY).map { it.activityInfo.packageName }.toSet() - "com.android.settings"

    /** Each day the log still covers from midnight on, taken apart by app and hour. */
    fun days(c: Context, from: Int, to: Int): Map<Int, PhoneUse> { val z = ZoneId.systemDefault(); val now = System.currentTimeMillis(); val a = from.date().atStartOfDay(z).toInstant().toEpochMilli()
        val ev = c.getSystemService(UsageStatsManager::class.java).queryEvents(a - 86400000L, now) ?: return emptyMap(); val l = ArrayList<Use>(); val keys = ArrayList<Long>(); val e = UsageEvents.Event(); var first = Long.MAX_VALUE
        while (ev.hasNextEvent()) { ev.getNextEvent(e); first = minOf(first, e.timeStamp); if (e.eventType == 18) keys += e.timeStamp; val k = when (e.eventType) { 1 -> 1; 2, 23 -> 2; 16, 17, 26 -> 0; else -> continue }; l += Use(e.timeStamp, e.packageName ?: "", e.className ?: "", k) } // resumed; paused, stopped; screen off, locked, shut down. 18: unlocked
        return phoneDays(l, keys, now, z, homes(c) + "com.android.systemui").filterKeys { it in from..to && it.date().atStartOfDay(z).toInstant().toEpochMilli() >= first } }
    /** What the app says it is for, or -1. */
    fun declared(c: Context, app: String) = if (Build.VERSION.SDK_INT < 26) -1 else runCatching { c.packageManager.getApplicationInfo(app, 0).category }.getOrDefault(-1)
    fun name(c: Context, app: String) = runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(app, 0)).toString() }.getOrDefault(app)
}

/** The launcher icon. Android swaps it by switching one launcher entry on and the others off. */
object AppIcon {
    private fun comp(c: Context, a: String) = ComponentName(c.packageName, "com.lifetracker.app$a")
    fun now(c: Context): String = ICONS.firstOrNull { c.packageManager.getComponentEnabledSetting(comp(c, it.alias)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }?.alias ?: ICONS[0].alias
    /** Had its own entry until 1.11.3 and is now the default. Switched off for good once another icon is chosen. */
    private const val OLD = ".icon.PulseSpectrum"
    fun set(c: Context, alias: String) { val pm = c.packageManager; pm.setComponentEnabledSetting(comp(c, alias), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        if (pm.getComponentEnabledSetting(comp(c, OLD)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) pm.setComponentEnabledSetting(comp(c, OLD), PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)
        ICONS.filter { it.alias != alias }.forEach { val s = pm.getComponentEnabledSetting(comp(c, it.alias)); val off = if (it === ICONS[0]) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT; if (s != off) pm.setComponentEnabledSetting(comp(c, it.alias), off, PackageManager.DONT_KILL_APP) } }
}

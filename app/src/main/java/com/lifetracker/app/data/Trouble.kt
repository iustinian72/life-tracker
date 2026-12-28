package com.lifetracker.app.data

import android.content.Context
import android.os.Build
import java.io.File
import java.time.LocalDateTime

/** Unexpected errors go into one small file on this phone. Nothing sends it: a report is shown first, and the person decides. */
object Trouble {
    private const val MOST = 20_000
    private fun file(c: Context) = File(c.filesDir, "problems.txt")

    /** Writes the error down and then lets Android do what it always does. */
    fun watch(c: Context) {
        val app = c.applicationContext; val usual = Thread.getDefaultUncaughtExceptionHandler()
        if (usual is Watcher) return
        Thread.setDefaultUncaughtExceptionHandler(Watcher(app, usual))
    }

    private class Watcher(val app: Context, val usual: Thread.UncaughtExceptionHandler?) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) { note(app, e); usual?.uncaughtException(t, e) }
    }

    fun note(c: Context, e: Throwable) {
        runCatching {
            val f = file(c); val old = if (f.exists()) f.readText().takeLast(MOST) else ""
            f.writeText(old + "\n" + LocalDateTime.now().withNano(0) + ", version " + version(c) + "\n" + e.stackTraceToString().take(5000) + "\n")
        }
    }

    private fun version(c: Context) = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "?"

    /** Versions and the last errors, and nothing that was logged. */
    fun report(c: Context, edition: String): String {
        val last = runCatching { file(c).takeIf { it.exists() }?.readText()?.takeLast(5000) }.getOrNull()
        return "Life Tracker ${version(c)}, $edition\nAndroid ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\n\n" +
            if (last.isNullOrBlank()) "No errors were written down." else "Last errors:\n${last.trim()}"
    }
}

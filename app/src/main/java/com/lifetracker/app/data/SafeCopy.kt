package com.lifetracker.app.data

import android.content.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore

/**
 * The automatic copy that needs no folder: a file a day in Documents, Life Tracker. Android lets an app write its own files there
 * without any permission from version 10 on, and they stay when the app is removed. Older phones pick a folder instead.
 */
object SafeCopy {
    const val PLACE = "Documents, Life Tracker"
    private const val DIR = "Documents/Life Tracker/"
    private val NAME = Regex(Regex.escape(AUTO) + """\d{4}-\d\d-\d\d\.json""")
    val works get() = Build.VERSION.SDK_INT >= 29
    private fun table(): Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    /** Files this app put there, by name. Files of an earlier installation belong to nobody and are left alone. */
    private fun mine(r: ContentResolver): Map<String, Uri> { val m = LinkedHashMap<String, Uri>()
        r.query(table(), arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME), "${MediaStore.MediaColumns.RELATIVE_PATH}=?", arrayOf(DIR), null)?.use { while (it.moveToNext()) m[it.getString(1) ?: continue] = ContentUris.withAppendedId(table(), it.getLong(0)) }
        return m }

    /** Writes [text] as [name], over an older one of the same day, keeps the newest seven, and says what is really there afterwards. Throws when it can't. */
    fun save(c: Context, name: String, text: String): String { check(works); val r = c.contentResolver; val have = mine(r)
        val u = have[name] ?: r.insert(table(), ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, "application/json"); put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/Life Tracker") }) ?: error("file not created")
        (r.openOutputStream(u, "wt") ?: error("file not opened")).use { it.write(text.toByteArray()) }; val back = (r.openInputStream(u) ?: error("file not opened")).use { it.readBytes().decodeToString() }
        have.filterKeys { NAME.matches(it) && it != name }.toSortedMap(reverseOrder()).values.drop(6).forEach { runCatching { r.delete(it, null, null) } }; return back }
}

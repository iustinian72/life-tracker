package com.lifetracker.app.data

import android.content.*
import android.graphics.Bitmap
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.lifetracker.app.engine.tr
import java.io.File

/** Hands recap pictures to other apps. The other app gets this one picture and nothing else. */
object Share {
    class To(val pkg: String, val name: String, val comp: ComponentName?, val icon: Bitmap?)
    private const val INSTA = "com.instagram.android"
    private val KNOWN = listOf(INSTA, "com.whatsapp", "com.whatsapp.w4b", "com.snapchat.android", "org.telegram.messenger", "com.facebook.orca", "com.facebook.katana")
    private fun send() = Intent(Intent.ACTION_SEND).setType("image/png")

    /** Installed apps people send pictures with. Instagram has its own entry for Stories; its documented Stories link needs a Facebook app ID, so that entry is looked up instead. */
    fun apps(c: Context): List<To> { val pm = c.packageManager; return KNOWN.mapNotNull { p -> runCatching { val l = pm.queryIntentActivities(send().setPackage(p), 0).map { it.activityInfo }.filter { it.exported }; if (l.isEmpty()) return@runCatching null
        val story = if (p == INSTA) l.firstOrNull { "story" in it.name.lowercase() } else null; val info = pm.getApplicationInfo(p, 0); val d = pm.getApplicationIcon(info); val b = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888); d.setBounds(0, 0, 144, 144); d.draw(android.graphics.Canvas(b))
        To(p, pm.getApplicationLabel(info).toString(), story?.let { ComponentName(p, it.name) }, b) }.getOrNull() }.take(5) }

    /** Every picture has its own name, because some apps show an old one again when the name repeats. Pictures older than an hour are removed. */
    fun write(c: Context, b: Bitmap): Uri { val dir = File(c.cacheDir, "share").apply { mkdirs() }; val now = System.currentTimeMillis(); dir.listFiles { f -> f.name.endsWith(".png") && now - f.lastModified() > 3_600_000 }?.forEach { it.delete() }
        val f = File(dir, "life-tracker-$now.png"); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; return FileProvider.getUriForFile(c, c.packageName + ".files", f) }
    /** to = null opens Android's own list of apps. */
    fun intent(u: Uri, to: To?): Intent { val i = send().putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = ClipData.newRawUri("", u) }
        return if (to == null) Intent.createChooser(i, tr("Share your recap")) else if (to.comp != null) i.setComponent(to.comp) else i.setPackage(to.pkg) }

    /** Saving needs no permission from Android 10 on. Before that the button is hidden. */
    val canSave get() = Build.VERSION.SDK_INT >= 29
    fun save(c: Context, b: Bitmap) { if (Build.VERSION.SDK_INT < 29) return; val r = c.contentResolver; val v = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "life-tracker-${System.currentTimeMillis()}.png"); put(MediaStore.Images.Media.MIME_TYPE, "image/png"); put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Life Tracker"); put(MediaStore.Images.Media.IS_PENDING, 1) }
        val u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: error("no gallery")
        try { (r.openOutputStream(u) ?: error("no file")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; r.update(u, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) } catch (e: Exception) { r.delete(u, null, null); throw e } }
}

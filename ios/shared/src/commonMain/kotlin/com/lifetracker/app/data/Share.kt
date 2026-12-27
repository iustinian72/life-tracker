package com.lifetracker.app.data

import androidx.compose.ui.graphics.ImageBitmap
import com.lifetracker.app.os.*

expect fun ImageBitmap.png(): ByteArray
/** Hands recap pictures to other apps through the iPhone's share page, where Instagram and WhatsApp show up by themselves. */
object Share { class To(val pkg: String, val name: String, val comp: String?, val icon: ImageBitmap?)
    fun apps(@Suppress("UNUSED_PARAMETER") c: Os): List<To> = emptyList()
    fun write(@Suppress("UNUSED_PARAMETER") c: Os, b: ImageBitmap): Uri = Uri(b.png())
    fun intent(u: Uri, @Suppress("UNUSED_PARAMETER") to: To?) = Intent("life-tracker-${Native.millis()}.png", u.bytes)
    val canSave get() = true
    fun save(@Suppress("UNUSED_PARAMETER") c: Os, b: ImageBitmap) = Native.savePicture(b.png()) {} }

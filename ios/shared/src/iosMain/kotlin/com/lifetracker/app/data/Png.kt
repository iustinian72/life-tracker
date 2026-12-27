package com.lifetracker.app.data

import androidx.compose.ui.graphics.*
import org.jetbrains.skia.*

actual fun ImageBitmap.png(): ByteArray = Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes

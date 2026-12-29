package com.lifetracker.app.engine

import java.util.Locale

/**
 * Numbers always in the digits 0 to 9 and with a point, whatever language the phone or PC speaks.
 * Kotlin's own [format] follows the device: an Arabic one would write "٢٣:٣٠", and the app could not read its own text back.
 * This one is found first wherever the engine is imported.
 */
fun String.format(vararg args: Any?): String = java.lang.String.format(Locale.ROOT, this, *args)
/** Where the code names a language itself. */
fun String.format(locale: Locale, vararg args: Any?): String = java.lang.String.format(locale, this, *args)

/** What somebody typed, with the digits of any script turned into 0 to 9. */
fun plainDigits(s: String): String = if (s.all { it.code < 128 }) s else buildString { s.forEach { c -> if (c.isDigit()) append(Character.getNumericValue(c)) else if (c == '٫') append('.') else append(c) } }

private val MARKS = Regex("\\p{Mn}+")
/** For searching: small letters without their accents, so "paine" finds "Pâine". */
fun bare(s: String): String = if (s.all { it.code < 128 }) s.lowercase(Locale.ROOT) else MARKS.replace(java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD), "").lowercase(Locale.ROOT)

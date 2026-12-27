package com.lifetracker.app.data

import com.lifetracker.app.os.*
import com.lifetracker.app.ui.ICONS

/** An iPhone changes its icon at once and tells you so itself. The first design is the one the app comes with. */
object AppIcon { private fun name(a: String) = a.substringAfterLast('.')
    fun now(@Suppress("UNUSED_PARAMETER") c: Os): String = Native.iconNow().let { n -> ICONS.firstOrNull { name(it.alias) == n }?.alias } ?: ICONS[0].alias
    fun set(@Suppress("UNUSED_PARAMETER") c: Os, a: String) = Native.icon(if (a == ICONS[0].alias) null else name(a)) }

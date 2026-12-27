package com.lifetracker.app

import androidx.compose.ui.window.ComposeUIViewController
import com.lifetracker.app.os.Bars
import com.lifetracker.app.ui.*
import platform.UIKit.UIViewController

/** What the Swift part of the app talks to. */
object LifeTracker { private val shell by lazy { Shell() }
    fun page(): UIViewController = ComposeUIViewController { Root(shell) }
    fun came() = shell.came()
    fun went() = shell.went()
    /** A tapped notification says where to go. */
    fun open(where: String) { shell.open = where }
    val lightBars: Boolean get() = Bars.light
    fun barsChanged(f: () -> Unit) { Bars.changed = f } }

package com.lifetracker.app.data

import android.app.*
import android.content.Context
import android.hardware.biometrics.*
import android.os.*
import com.lifetracker.app.engine.tr

/** The phone's own fingerprint, face or PIN check in front of the app. The app never sees any of it, only yes or no. */
object Lock {
    fun can(c: Context) = Build.VERSION.SDK_INT >= 29 && c.getSystemService(KeyguardManager::class.java).isDeviceSecure
    fun ask(a: Activity, title: String, no: () -> Unit = {}, yes: () -> Unit) { if (Build.VERSION.SDK_INT < 29) return yes()
        val b = BiometricPrompt.Builder(a).setTitle(tr(title)); if (Build.VERSION.SDK_INT >= 30) b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL) else @Suppress("DEPRECATION") b.setDeviceCredentialAllowed(true)
        runCatching { b.build().authenticate(CancellationSignal(), a.mainExecutor, object : BiometricPrompt.AuthenticationCallback() { override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult?) = yes() }) }.onFailure { no() } }
}

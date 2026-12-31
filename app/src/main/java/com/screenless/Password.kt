package com.screenless

import android.app.Activity
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

fun Activity.hasPassword() = getSystemService(KeyguardManager::class.java).isDeviceSecure

/** Device password, PIN or pattern, no biometrics. An error or cancellation does nothing. */
fun Activity.askPassword(title: String, success: () -> Unit) {
    BiometricPrompt.Builder(this)
        .setTitle(title)
        .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        .build()
        .authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = success()
        })
}

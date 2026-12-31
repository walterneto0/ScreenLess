package com.screenless

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File

/** Saída oficial: pedido com senha, 24 h de espera e 1 h para confirmar. */
class Exit(private val context: Context) {
    private val prefs = context.getSharedPreferences("uninstall", Context.MODE_PRIVATE)
    private val store = BlockStore(context)
    private val admin = ComponentName(context, AdminReceiver::class.java)
    private val policy = context.getSystemService(DevicePolicyManager::class.java)

    private fun request() = prefs.getString("request", null)?.let { decodeBlock("uninstall", it) }

    fun phase() = Rules.exitPhase(request(), store.now())

    fun ask() {
        if (phase() != ExitPhase.None) return
        prefs.edit().clear().putString("request", Rules.newBlock("uninstall", store.now()).encode()).commit()
    }

    fun cancel() { prefs.edit().clear().commit() }

    /** Proteção suspensa: desinstalação confirmada na janela ou emergência por adb. */
    fun released() = File(context.filesDir, "emergencia").exists() ||
        (prefs.getBoolean("confirmed", false) && phase() is ExitPhase.Open)

    fun confirm(): Boolean {
        if (phase() !is ExitPhase.Open) return false
        prefs.edit().putBoolean("confirmed", true).commit()
        policy.removeActiveAdmin(admin)
        return true
    }

    fun adminActive() = policy.isAdminActive(admin)

    fun uninstallIntent() = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", context.packageName, null))
}

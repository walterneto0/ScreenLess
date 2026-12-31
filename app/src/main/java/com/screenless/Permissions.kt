package com.screenless

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/** O que ainda falta habilitar para o bloqueio funcionar. */
data class Missing(val accessibility: Boolean, val admin: Boolean, val popup: Boolean)

class Permissions(private val context: Context) {
    fun missing() = Missing(!accessibility(), !admin(), !popup())

    private fun accessibility() = context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }

    private fun admin() = context.getSystemService(DevicePolicyManager::class.java)
        .isAdminActive(ComponentName(context, AdminReceiver::class.java))

    /** Só o Xiaomi exige. Sem API pública: se a consulta falhar, considera que falta e mantém o atalho. */
    private fun popup(): Boolean {
        if (!Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)) return true
        return try {
            val int = Int::class.javaPrimitiveType
            AppOpsManager::class.java.getMethod("checkOpNoThrow", int, int, String::class.java).invoke(
                context.getSystemService(AppOpsManager::class.java),
                MIUI_BACKGROUND_START, Process.myUid(), context.packageName
            ) == AppOpsManager.MODE_ALLOWED
        } catch (e: ReflectiveOperationException) {
            false
        }
    }

    /** Abre "Outras permissões" do Xiaomi; se não existir, a tela de informações do app. */
    fun openPopupSettings() {
        try {
            context.startActivity(Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", context.packageName))
        } catch (e: ActivityNotFoundException) {
            openAppDetails()
        } catch (e: SecurityException) {
            openAppDetails()
        }
    }

    private fun openAppDetails() = context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )

    private companion object { const val MIUI_BACKGROUND_START = 10021 }
}

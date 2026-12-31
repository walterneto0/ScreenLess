package com.screenless

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/** What still has to be granted for blocking to work. */
data class Missing(val accessibility: Boolean, val admin: Boolean, val popup: Boolean,
    val notices: Boolean, val restart: Boolean)

class Permissions(private val context: Context) {
    fun missing() = Missing(!accessibility(), !admin(), !popup(),
        !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled(), !Keeper(context).canRestart())

    private fun accessibility() = context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }

    private fun admin() = context.getSystemService(DevicePolicyManager::class.java)
        .isAdminActive(ComponentName(context, AdminReceiver::class.java))

    /** Xiaomi only. No public API: if the check fails, treats it as missing and keeps the shortcut. */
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

    /** Opens Xiaomi's "Other permissions"; if unavailable, Settings (the app info page is protected). */
    fun openPopupSettings() {
        try {
            context.startActivity(Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", context.packageName))
        } catch (e: ActivityNotFoundException) {
            openSettings()
        } catch (e: SecurityException) {
            openSettings()
        }
    }

    private fun openSettings() = context.startActivity(Intent(Settings.ACTION_SETTINGS))

    fun openNoticeSettings() = context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )

    private companion object { const val MIUI_BACKGROUND_START = 10021 }
}

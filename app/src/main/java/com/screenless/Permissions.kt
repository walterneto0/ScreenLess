package com.screenless

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/** What still has to be granted for blocking to work. */
data class Missing(val accessibility: Boolean, val admin: Boolean, val popup: Boolean,
    val notices: Boolean, val restart: Boolean, val battery: Boolean, val usage: Boolean,
    /** Accessibility is on in Settings, but Android is not running it. */
    val stopped: Boolean,
    /** Android may refuse accessibility until "restricted settings" is allowed. */
    val restricted: Boolean)

class Permissions(private val context: Context) {
    fun missing() = Missing(!accessibility(), !admin(), !popup(),
        !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled(), !Keeper(context).canRestart(),
        !context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName), !usage(),
        !accessibility() && Keeper(context).listed(), !accessibility() && !Keeper(context).listed() && restricted())

    fun usage() = context.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED

    private fun accessibility() = context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }

    /**
     * From Android 13 on, for apps installed from a file. An app cannot read whether it was already allowed,
     * so this only tells how it was installed.
     */
    private fun restricted() = Build.VERSION.SDK_INT >= 33 && runCatching {
        context.packageManager.getInstallSourceInfo(context.packageName).packageSource in
            setOf(PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE, PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
    }.getOrDefault(false)

    private fun admin() = context.getSystemService(DevicePolicyManager::class.java)
        .isAdminActive(ComponentName(context, AdminReceiver::class.java))

    /** Xiaomi only, and not on its stock Android phones. No public API: if the check fails, treats it as missing. */
    private fun popup(): Boolean {
        if (!Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
            popupEditor().resolveActivity(context.packageManager) == null) return true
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
            context.startActivity(popupEditor())
        } catch (e: ActivityNotFoundException) {
            openSettings()
        } catch (e: SecurityException) {
            openSettings()
        }
    }

    private fun popupEditor() =
        Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", context.packageName)

    fun openBatterySettings() = try {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    } catch (e: ActivityNotFoundException) {
        openSettings()
    }

    /** The option is in the menu of the app info page. */
    fun openAppInfo() = open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)

    fun openInstallSettings() = open(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)

    private fun open(page: String) = try {
        context.startActivity(Intent(page, Uri.fromParts("package", context.packageName, null)))
    } catch (e: ActivityNotFoundException) {
        openSettings()
    }

    fun openUsageSettings() = try {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    } catch (e: ActivityNotFoundException) {
        openSettings()
    }

    private fun openSettings() = context.startActivity(Intent(Settings.ACTION_SETTINGS))

    fun openNoticeSettings() = context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )

    private companion object { const val MIUI_BACKGROUND_START = 10021 }
}

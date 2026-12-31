package com.screenless

/** Screens where ScreenLess could be turned off or removed. When in doubt, does not block. */
object Barrier {
    // System labels in the supported languages (Portuguese and English)
    private val STOP = listOf("Forçar parada", "Forçar interrupção", "Force stop")
    private val UNINSTALL = listOf("desinstalar", "uninstall")

    fun watches(pkg: String) =
        pkg == "com.android.settings" || pkg == "com.miui.securitycenter" || pkg.endsWith("packageinstaller")

    /** has: the window shows a text containing this one, ignoring case. */
    fun guarded(pkg: String, className: String, adminActive: Boolean, description: String, has: (String) -> Boolean): Boolean {
        if (!watches(pkg)) return false
        // Only the service's own page shows its description
        if (pkg == "com.android.settings" && has(description)) return true
        if (!has("ScreenLess")) return false
        if (pkg.endsWith("packageinstaller")) return className.contains("Uninstall") || UNINSTALL.any(has)
        return Rules.isAdminScreen(className, true, adminActive) ||
            className.contains("ApplicationsDetails") || STOP.any(has)
    }
}

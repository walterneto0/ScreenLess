package com.screenless

/** Screens where ScreenLess could be turned off or removed. When in doubt, does not block. */
object Barrier {
    // Used together with the labels read from the phone
    private val STOP = setOf("Forçar parada", "Forçar interrupção", "Force stop")
    private val UNINSTALL = setOf("desinstalar", "uninstall")
    private val SETTINGS = setOf("com.android.settings", "com.miui.securitycenter")

    private fun installer(pkg: String, system: SystemTexts) = pkg.endsWith("packageinstaller") || pkg in system.installers

    fun watches(pkg: String, system: SystemTexts) = pkg in SETTINGS || pkg in system.packages || installer(pkg, system)

    /** has: the window shows a text containing this one, ignoring case. */
    fun guarded(
        pkg: String, className: String, adminActive: Boolean, description: String, system: SystemTexts,
        has: (String) -> Boolean
    ): Boolean {
        if (!watches(pkg, system)) return false
        // Only the service's own page shows its description
        if (!installer(pkg, system) && has(description)) return true
        if (!has("ScreenLess")) return false
        if (installer(pkg, system)) return className.contains("Uninstall") || (UNINSTALL + system.uninstall).any(has)
        return Rules.isAdminScreen(className, true, adminActive) ||
            className.contains("ApplicationsDetails") || (STOP + system.stop).any(has)
    }
}

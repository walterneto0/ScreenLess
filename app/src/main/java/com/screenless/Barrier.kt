package com.screenless

/** Telas por onde o ScreenLess poderia ser desligado ou removido. Na dúvida, não bloqueia. */
object Barrier {
    private val STOP = listOf("Forçar parada", "Forçar interrupção", "Force stop")
    private val UNINSTALL = listOf("desinstalar", "uninstall")

    fun watches(pkg: String) =
        pkg == "com.android.settings" || pkg == "com.miui.securitycenter" || pkg.endsWith("packageinstaller")

    /** has: a janela mostra um texto que contém este, sem diferenciar maiúsculas. */
    fun guarded(pkg: String, className: String, adminActive: Boolean, description: String, has: (String) -> Boolean): Boolean {
        if (!watches(pkg)) return false
        // Só a página do próprio serviço mostra a descrição dele
        if (pkg == "com.android.settings" && has(description)) return true
        if (!has("ScreenLess")) return false
        if (pkg.endsWith("packageinstaller")) return className.contains("Uninstall") || UNINSTALL.any(has)
        return Rules.isAdminScreen(className, true, adminActive) ||
            className.contains("ApplicationsDetails") || STOP.any(has)
    }
}

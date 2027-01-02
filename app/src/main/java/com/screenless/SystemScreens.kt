package com.screenless

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.LocaleList
import android.provider.Settings

/** Packages and labels of the screens that could stop or remove the app, as this phone has them. */
data class SystemTexts(val packages: Set<String>, val installers: Set<String>, val stop: Set<String>, val uninstall: Set<String>)

/** Asks the system instead of assuming one manufacturer or language. */
class SystemScreens(private val context: Context) {
    private var locales: LocaleList? = null
    /** The service description, as Settings shows it. */
    var description = ""
        private set
    private var cached = SystemTexts(emptySet(), emptySet(), emptySet(), emptySet())

    /** Labels follow the phone's language, not the app's, so they are read again when it changes. */
    fun texts(): SystemTexts {
        val now = Languages(context).phone()
        if (now != locales) {
            cached = read(now)
            description = context.inLocales(now).getString(R.string.service_description)
            locales = now
        }
        return cached
    }

    /** Apps where the person is still following the setup. */
    fun settings() = setOfNotNull(handler(Intent(Settings.ACTION_SETTINGS)), "com.android.settings")

    /** A button of Settings as this phone names it, or the fallback. */
    fun settingsLabel(fallback: String, vararg names: String): String {
        val settings = settings()
        return names.firstNotNullOfOrNull { labels(Languages(context).phone(), settings, it).firstOrNull() } ?: fallback
    }

    /** Xiaomi replaces the app info page with its own, where the option is a row. */
    fun restrictedOption(): RestrictedOption {
        val phone = Languages(context).phone()
        val row = labels(phone, setOf("com.miui.securitycenter"), "app_manager_restricted_settings_title").firstOrNull()
        return if (row != null) RestrictedOption(row, menu = false)
        else RestrictedOption(settingsLabel("Allow restricted settings", "app_restricted_settings_lockscreen_title"), menu = true)
    }

    private fun read(phone: LocaleList): SystemTexts {
        val self = Uri.fromParts("package", context.packageName, null)
        val settings = listOf(
            Intent(Settings.ACTION_SETTINGS), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, self), Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        ).mapNotNull(::handler).toSet()
        val installers = setOfNotNull(handler(Intent(Intent.ACTION_DELETE, self)))
        return SystemTexts(settings + installers, installers,
            labels(phone, settings, "force_stop"), labels(phone, settings + installers, "uninstall_text", "uninstall"))
    }

    /** "android" is the chooser, not a screen. */
    private fun handler(intent: Intent) =
        context.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName?.takeIf { it != "android" }

    private fun labels(phone: LocaleList, packages: Set<String>, vararg names: String) = packages.flatMap { pkg ->
        val resources = runCatching { context.createPackageContext(pkg, 0).inLocales(phone).resources }.getOrNull()
            ?: return@flatMap emptyList()
        names.mapNotNull { name ->
            @Suppress("DiscouragedApi") // The resource belongs to another package
            val id = resources.getIdentifier(name, "string", pkg)
            if (id == 0) null else runCatching { resources.getString(id) }.getOrNull()?.takeIf { it.isNotBlank() }
        }
    }.toSet()
}

package com.screenless

import android.content.Context

/**
 * What the person grants before using the app, in this order. Accessibility and admin come last: together they hold back
 * uninstalling, so nobody gets stuck halfway with an app that neither works nor leaves.
 */
enum class Grant { Notices, Battery, Usage, Popup, Restart, Accessibility, Admin }

fun Missing.has(grant: Grant) = when (grant) {
    Grant.Notices -> notices
    Grant.Battery -> battery
    Grant.Usage -> usage
    Grant.Popup -> popup
    Grant.Restart -> restart
    Grant.Accessibility -> accessibility
    Grant.Admin -> admin
}

/** position: of this grant, starting at 1, among the total this phone asks for. */
data class Progress(val grant: Grant, val position: Int, val total: Int)

object Onboarding {
    /** popup: only some phones have it. null: everything was granted. */
    fun next(missing: Missing, popup: Boolean): Progress? {
        val all = Grant.entries.filter { it != Grant.Popup || popup }
        val index = all.indexOfFirst { missing.has(it) }
        return if (index < 0) null else Progress(all[index], index + 1, all.size)
    }
}

/** Android's "restricted settings": holds back some permissions of apps installed from a file, until the person allows it. */
object Restricted {
    fun holds(grant: Grant, sdk: Int, fromFile: Boolean) = fromFile && when (grant) {
        Grant.Accessibility -> sdk >= 33
        Grant.Usage, Grant.Admin -> sdk >= 35
        else -> false
    }
}

/** The option that lifts it, in the app info page, as this phone names it. menu: inside ⋮; otherwise, a row of the page. */
data class RestrictedOption(val name: String, val menu: Boolean)

/** Once everything was granted, the app stays open: what is lost later shows under "Needs setup". */
class Ready(context: Context) {
    private val prefs = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
    var started get() = prefs.getBoolean("started", false); set(value) = prefs.edit().putBoolean("started", value).apply()
    var done get() = prefs.getBoolean("done", false); set(value) = prefs.edit().putBoolean("done", value).apply()
}

/** open: no password, or a page to sign in: anyone can be on it. */
data class Wifi(val id: Long, val open: Boolean)

/** What the person said about the Wi-Fi with this id. Another Wi-Fi is asked about again. */
data class Trust(val id: Long, val home: Boolean)

enum class RestartStep { Why, How, Connect, Open, Ask, Public, Developer, Security, Wireless, Pair }

object Restart {
    /** security: the extra option of Xiaomi was not confirmed yet. wireless: wireless debugging is on. */
    fun step(read: Boolean, started: Boolean, wifi: Wifi?, trust: Trust?, developer: Boolean, security: Boolean, wireless: Boolean) = when {
        !read -> RestartStep.Why
        !started -> RestartStep.How
        wifi == null -> RestartStep.Connect
        wifi.open -> RestartStep.Open
        trust?.id != wifi.id -> RestartStep.Ask
        !trust.home -> RestartStep.Public
        !developer -> RestartStep.Developer
        security -> RestartStep.Security
        !wireless -> RestartStep.Wireless
        else -> RestartStep.Pair
    }

    /** Wireless debugging only on a Wi-Fi that has a password and the person trusts. */
    fun safe(wifi: Wifi?, trust: Trust?) = wifi != null && !wifi.open && trust?.id == wifi.id && trust.home
}

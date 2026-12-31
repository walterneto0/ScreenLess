package com.screenless

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Versions {
    private fun parts(version: String): List<Int>? =
        version.trim().removePrefix("v").substringBefore("-").split(".").map { it.toIntOrNull() ?: return null }

    /** Compares number by number: 0.10 is newer than 0.9. A version that cannot be read is never newer. */
    fun newer(remote: String, current: String): Boolean {
        val a = parts(remote) ?: return false
        val b = parts(current) ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val diff = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (diff != 0) return diff > 0
        }
        return false
    }
}

/** available: a newer version, if any. failed: the last check had no answer. */
data class UpdateState(val current: String, val available: String?, val failed: Boolean, val ask: Boolean)

/** Compares this version with the latest GitHub release. The only use of the internet in the app. */
class Updates(context: Context) {
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val current = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    fun state(): UpdateState {
        val available = prefs.getString("latest", null)?.takeIf { Versions.newer(it, current) }?.removePrefix("v")
        val later = prefs.getString("laterVersion", null) == available && recent("later", DAY)
        return UpdateState(current, available, prefs.getBoolean("failed", true), available != null && !later)
    }

    fun later() { prefs.edit().putString("laterVersion", state().available).putLong("later", now()).apply() }

    /** Blocks the thread. force: even if it was checked a short while ago. */
    fun check(force: Boolean) {
        if (!force && recent("checked", WAIT)) return
        val latest = runCatching(::fetch).getOrNull()
        prefs.edit().putLong("checked", now()).putBoolean("failed", latest == null)
            .apply { if (latest != null) putString("latest", latest) }.commit()
    }

    /** Tag of the latest release, empty when none was published. */
    private fun fetch(): String {
        val connection = URL("https://api.github.com/repos/$REPOSITORY/releases/latest").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            // The default would tell the phone model
            connection.setRequestProperty("User-Agent", "ScreenLess")
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return ""
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getString("tag_name")
        } finally {
            connection.disconnect()
        }
    }

    private fun now() = System.currentTimeMillis()
    // A clock set back does not count as recent
    private fun recent(key: String, time: Long) = now() - prefs.getLong(key, 0) in 0 until time

    companion object {
        private const val REPOSITORY = "walterneto0/ScreenLess"
        const val PAGE = "https://github.com/$REPOSITORY/releases/latest"
        private const val WAIT = 6 * 3_600_000L
        private const val DAY = 24 * 3_600_000L
    }
}

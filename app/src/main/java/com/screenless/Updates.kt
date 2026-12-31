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

/** sha256: null when GitHub does not give it. */
data class Apk(val url: String, val size: Long, val sha256: String?)

data class Release(val tag: String, val apk: Apk)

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
        // Empty: no release to install
        val latest = runCatching { release()?.tag.orEmpty() }.getOrNull()
        prefs.edit().putLong("checked", now()).putBoolean("failed", latest == null)
            .apply { if (latest != null) putString("latest", latest) }.commit()
    }

    /** The latest release with an APK. null when there is none. */
    fun release(): Release? {
        val connection = connect("https://api.github.com/repos/$REPOSITORY/releases/latest")
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val files = json.getJSONArray("assets")
            return (0 until files.length()).map(files::getJSONObject).firstOrNull {
                it.getString("name").endsWith(".apk") && it.getString("state") == "uploaded" &&
                    it.getString("browser_download_url").startsWith("https://github.com/$REPOSITORY/releases/download/")
            }?.let {
                Release(json.getString("tag_name"), Apk(it.getString("browser_download_url"), it.getLong("size"),
                    it.optString("digest").takeIf { d -> d.startsWith("sha256:") }?.removePrefix("sha256:")))
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun now() = System.currentTimeMillis()
    // A clock set back does not count as recent
    private fun recent(key: String, time: Long) = now() - prefs.getLong(key, 0) in 0 until time

    companion object {
        private const val REPOSITORY = "walterneto0/ScreenLess"
        private const val WAIT = 6 * 3_600_000L
        private const val DAY = 24 * 3_600_000L

        fun connect(address: String) = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            // The default would tell the phone model
            setRequestProperty("User-Agent", "ScreenLess")
        }
    }
}

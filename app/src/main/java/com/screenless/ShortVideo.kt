package com.screenless

import android.content.Context
import androidx.annotation.StringRes
import java.time.LocalDate

/** What to block in a short-video app. */
sealed interface Target {
    /** Only the player, recognized by a view id. */
    data class Player(val viewId: String) : Target
    data object WholeApp : Target
    /** Browser pages, recognized by the address bar. */
    data class Address(val viewId: String) : Target
}

/** One blocking option. View ids live in one file per app. */
data class ShortVideo(val pkgs: List<String>, @param:StringRes val nameRes: Int, val target: Target) {
    val key get() = pkgs.first()
}

/** Turning on takes effect now; turning off, the next day. offFrom: first day without the block. */
object ShortRules {
    const val ON = Long.MAX_VALUE

    fun blocked(offFrom: Long, day: Long) = day < offFrom

    /** Turning off again neither delays nor advances a previous request. */
    fun turnOff(offFrom: Long, today: Long) = minOf(offFrom, today + 1)
}

class ShortVideos(context: Context) {
    private val prefs = context.getSharedPreferences("shorts", Context.MODE_PRIVATE)
    private val pm = context.packageManager

    private fun today() = LocalDate.now().toEpochDay()

    fun installed() = ALL_APPS.filter { v -> v.pkgs.any { pm.getLaunchIntentForPackage(it) != null } }

    /** The installed app the option belongs to. */
    fun app(video: ShortVideo) = video.pkgs.firstOrNull { pm.getLaunchIntentForPackage(it) != null } ?: video.key

    fun offFrom(video: ShortVideo) = prefs.getLong(video.key, 0)

    fun blocked(video: ShortVideo) = ShortRules.blocked(offFrom(video), today())

    fun turnOn(video: ShortVideo) { prefs.edit().putLong(video.key, ShortRules.ON).commit() }

    fun turnOff(video: ShortVideo) {
        prefs.edit().putLong(video.key, ShortRules.turnOff(offFrom(video), today())).commit()
    }

    companion object {
        private val ALL_APPS = listOf(YouTubeShorts, InstagramReels, TikTok, Kwai, Browser)
        fun of(pkg: String) = ALL_APPS.firstOrNull { pkg in it.pkgs }
    }
}

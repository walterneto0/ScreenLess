package com.screenless

import android.content.Context
import java.time.LocalDate

/** O que bloquear em um app de vídeos curtos. */
sealed interface Target {
    /** Só o player, reconhecido por um identificador da tela. */
    data class Player(val viewId: String) : Target
    data object WholeApp : Target
    /** Páginas de um navegador, reconhecidas pela barra de endereço. */
    data class Address(val viewId: String) : Target
}

/** Uma opção de bloqueio. Os identificadores ficam em um arquivo por app. */
data class ShortVideo(val pkgs: List<String>, val name: String, val target: Target) {
    val key get() = pkgs.first()
}

/** Ligar vale na hora; desligar, no dia seguinte. offFrom: primeiro dia sem bloqueio. */
object ShortRules {
    const val ON = Long.MAX_VALUE

    fun blocked(offFrom: Long, day: Long) = day < offFrom

    /** Desligar de novo não adia nem antecipa o que já foi pedido. */
    fun turnOff(offFrom: Long, today: Long) = minOf(offFrom, today + 1)
}

class ShortVideos(context: Context) {
    private val prefs = context.getSharedPreferences("shorts", Context.MODE_PRIVATE)
    private val pm = context.packageManager

    private fun today() = LocalDate.now().toEpochDay()

    fun installed() = ALL_APPS.filter { v -> v.pkgs.any { pm.getLaunchIntentForPackage(it) != null } }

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

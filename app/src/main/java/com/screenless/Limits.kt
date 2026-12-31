package com.screenless

import android.content.Context
import java.util.TimeZone

/** Limite diário: criar ou diminuir vale na hora; aumentar ou apagar, no próximo ciclo de uso. */
object LimitRules {
    fun change(v: List<Version>, minutes: Int?, today: Long): List<Version> {
        val current = Schedule.at(v, today)?.start
        val from = if (minutes != null && (current == null || minutes < current)) today else today + 1
        return (v.filter { it.from < from } + Version(from, minutes?.let { Window(it, 0) })).takeLast(3)
    }
}

class Limits(context: Context, private val store: BlockStore) {
    private val limits = context.getSharedPreferences("limits", Context.MODE_PRIVATE)
    private val usage = context.getSharedPreferences("usage", Context.MODE_PRIVATE)

    fun versions(pkg: String) = Schedule.decode(limits.getString(pkg, null))

    private fun window(pkg: String) = read(pkg)?.second
        ?: Rules.newQuotaWindow(store.now(), TimeZone.getDefault(), store.resetAt())

    /** Dia do limite: só avança quando o uso do app zera. */
    fun day(pkg: String) = Rules.cycleDay(window(pkg), TimeZone.getDefault())

    fun current(pkg: String) = Schedule.at(versions(pkg), day(pkg))?.start

    fun set(pkg: String, minutes: Int?) {
        // Fixa o ciclo atual: mudar o horário geral depois não o desloca
        if (read(pkg) == null) add(pkg, 0)
        val today = day(pkg)
        limits.edit().putString(pkg, Schedule.encode(LimitRules.change(versions(pkg), minutes, today))).commit()
    }

    private fun read(pkg: String): Pair<Long, Block>? {
        val p = usage.getString(pkg, null)?.split(";") ?: return null
        val window = Block(pkg, p[1].toLong(), p[2].toLong(), p[3].toInt())
        return if (Rules.remaining(window, store.now()) > 0) p[0].toLong() to window else null
    }

    fun add(pkg: String, millis: Long) {
        val w = window(pkg)
        val used = (read(pkg)?.first ?: 0) + millis
        usage.edit().putString(pkg, "$used;${w.endWall};${w.endElapsed};${w.boot}").apply()
    }

    /** Minutos até zerar, se o limite de hoje já foi atingido. */
    fun exceeded(pkg: String): Long? {
        val limit = current(pkg) ?: return null
        val (used, window) = read(pkg) ?: return null
        return if (used >= limit * 60_000L) (Rules.remaining(window, store.now()) + 59_999) / 60_000 else null
    }
}

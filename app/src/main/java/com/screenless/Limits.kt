package com.screenless

import android.content.Context
import java.util.TimeZone

/** Limite diário: criar ou diminuir vale na hora; aumentar ou apagar, amanhã. */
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

    fun set(pkg: String, minutes: Int?, today: Long) {
        limits.edit().putString(pkg, Schedule.encode(LimitRules.change(versions(pkg), minutes, today))).commit()
    }

    private fun read(pkg: String): Pair<Long, Block>? {
        val p = usage.getString(pkg, null)?.split(";") ?: return null
        val window = Block(pkg, p[1].toLong(), p[2].toLong(), p[3].toInt())
        return if (Rules.remaining(window, store.now()) > 0) p[0].toLong() to window else null
    }

    fun add(pkg: String, millis: Long) {
        val old = read(pkg)
        val w = old?.second ?: Rules.newQuotaWindow(store.now(), TimeZone.getDefault(), store.resetAt())
        val used = (old?.first ?: 0) + millis
        usage.edit().putString(pkg, "$used;${w.endWall};${w.endElapsed};${w.boot}").apply()
    }

    /** Minutos até zerar, se o limite de hoje já foi atingido. */
    fun exceeded(pkg: String, today: Long): Long? {
        val limit = Schedule.at(versions(pkg), today)?.start ?: return null
        val (used, window) = read(pkg) ?: return null
        return if (used >= limit * 60_000L) (Rules.remaining(window, store.now()) + 59_999) / 60_000 else null
    }
}

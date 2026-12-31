package com.screenless

import java.time.Instant
import java.util.Calendar
import java.util.TimeZone

data class Block(val pkg: String, val endWall: Long, val endElapsed: Long, val boot: Int)

data class Now(val wall: Long, val elapsed: Long, val boot: Int)

/** Why an app is blocked: minutes left and what the password must unlock. */
data class Reason(val minutes: Long, val keys: List<String>)

/** Rules of one app. limitLeft: minutes until reset, if the daily limit was reached. */
data class AppRules(
    val pkg: String,
    val block: Block? = null,
    val unlock: Block? = null,
    val schedule: List<Version> = emptyList(),
    val limitLeft: Long? = null,
    val freeFrom: Long = Long.MAX_VALUE
)

/** Progress of the uninstall request. */
sealed interface ExitPhase {
    data object None : ExitPhase
    data class Waiting(val left: Long) : ExitPhase
    data class Open(val left: Long) : ExitPhase
}

object Rules {
    const val DAY = 24 * 60 * 60 * 1000L

    fun newBlock(pkg: String, now: Now) = Block(pkg, now.wall + DAY, now.elapsed + DAY, now.boot)

    /** Uses the monotonic clock within the same boot; after a reboot, the system time. */
    fun remaining(block: Block, now: Now): Long = signed(block, now).coerceAtLeast(0)

    /** Negative after the end. */
    private fun signed(block: Block, now: Now) =
        if (block.boot == now.boot) block.endElapsed - now.elapsed else block.endWall - now.wall

    const val EXIT_WINDOW = 60 * 60 * 1000L

    /** 24 h wait and 1 h to confirm; then the request expires. */
    fun exitPhase(request: Block?, now: Now): ExitPhase {
        val left = signed(request ?: return ExitPhase.None, now)
        return when {
            left > 0 -> ExitPhase.Waiting(left)
            left > -EXIT_WINDOW -> ExitPhase.Open(left + EXIT_WINDOW)
            else -> ExitPhase.None
        }
    }

    private fun running(block: Block?, now: Now) = block != null && remaining(block, now) > 0

    /** Central decision. exempt is only evaluated when the whole-phone block would reach the app. */
    fun reason(
        app: AppRules, general: List<Version>, generalUnlock: Block?,
        now: Now, today: Long, minute: Int, exempt: () -> Boolean
    ): Reason? {
        val minutes = mutableListOf<Long>()
        val keys = mutableListOf<String>()
        if (!running(app.unlock, now)) {
            app.block?.let { remaining(it, now) }?.takeIf { it > 0 }?.let { minutes += (it + 59_999) / 60_000 }
            Schedule.active(app.schedule, today, minute).forEach { minutes += it.left.toLong() }
            app.limitLeft?.let { minutes += it }
            if (minutes.isNotEmpty()) keys += app.pkg
        }
        if (!running(generalUnlock, now)) {
            val hits = Schedule.active(general, today, minute).filter { app.freeFrom > it.day }
            if (hits.isNotEmpty() && !exempt()) {
                hits.forEach { minutes += it.left.toLong() }
                keys += ALL
            }
        }
        return minutes.maxOrNull()?.let { Reason(it, keys) }
    }

    const val UNLOCK_TIME = 5 * 60 * 1000L
    const val MAX_UNLOCKS = 2

    fun newUnlock(pkg: String, now: Now) =
        Block(pkg, now.wall + UNLOCK_TIME, now.elapsed + UNLOCK_TIME, now.boot)

    /** Counter window: runs until the next reset time (6 am by default). */
    fun newQuotaWindow(now: Now, zone: TimeZone, resetAt: Int = 360): Block {
        val c = Calendar.getInstance(zone)
        c.timeInMillis = now.wall
        c.set(Calendar.HOUR_OF_DAY, resetAt / 60)
        c.set(Calendar.MINUTE, resetAt % 60)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= now.wall) c.add(Calendar.DAY_OF_MONTH, 1)
        return Block("quota", c.timeInMillis, now.elapsed + c.timeInMillis - now.wall, now.boot)
    }

    /** Usage cycle day: changes when the counter resets, not at midnight. */
    fun cycleDay(window: Block, zone: TimeZone): Long =
        Instant.ofEpochMilli(window.endWall).atZone(zone.toZoneId()).toLocalDate().toEpochDay() - 1

    fun unlocksLeft(used: Int, window: Block?, now: Now): Int =
        if (window == null || remaining(window, now) == 0L) MAX_UNLOCKS
        else (MAX_UNLOCKS - used).coerceAtLeast(0)

    fun isAdminScreen(className: String, showsAppName: Boolean, adminActive: Boolean): Boolean =
        adminActive && showsAppName && className.contains("DeviceAdmin")
}

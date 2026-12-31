package com.screenless

import java.util.Calendar
import java.util.TimeZone

data class Block(val pkg: String, val endWall: Long, val endElapsed: Long, val boot: Int)

data class Now(val wall: Long, val elapsed: Long, val boot: Int)

object Rules {
    const val DAY = 24 * 60 * 60 * 1000L

    fun newBlock(pkg: String, now: Now) = Block(pkg, now.wall + DAY, now.elapsed + DAY, now.boot)

    /** No mesmo boot usa o relógio monotônico; após reiniciar, a hora do sistema. */
    fun remaining(block: Block, now: Now): Long {
        val left = if (block.boot == now.boot) block.endElapsed - now.elapsed else block.endWall - now.wall
        return left.coerceAtLeast(0)
    }

    fun isBlocked(pkg: String, block: Block?, unlock: Block?, now: Now, dialer: String?): Boolean =
        pkg != dialer && block != null && remaining(block, now) > 0 &&
            (unlock == null || remaining(unlock, now) == 0L)

    const val UNLOCK_TIME = 5 * 60 * 1000L
    const val MAX_UNLOCKS = 2

    fun newUnlock(pkg: String, now: Now) =
        Block(pkg, now.wall + UNLOCK_TIME, now.elapsed + UNLOCK_TIME, now.boot)

    /** Janela do contador: vai até as próximas 6h. */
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

    fun unlocksLeft(used: Int, window: Block?, now: Now): Int =
        if (window == null || remaining(window, now) == 0L) MAX_UNLOCKS
        else (MAX_UNLOCKS - used).coerceAtLeast(0)

    fun isAdminScreen(className: String, showsAppName: Boolean, adminActive: Boolean): Boolean =
        adminActive && showsAppName && className.contains("DeviceAdmin")
}

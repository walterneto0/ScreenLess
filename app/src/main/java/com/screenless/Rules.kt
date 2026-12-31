package com.screenless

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

    fun isBlocked(pkg: String, block: Block?, now: Now, dialer: String?): Boolean =
        pkg != dialer && block != null && remaining(block, now) > 0

    fun isAdminScreen(className: String, showsAppName: Boolean, adminActive: Boolean): Boolean =
        adminActive && showsAppName && className.contains("DeviceAdmin")
}

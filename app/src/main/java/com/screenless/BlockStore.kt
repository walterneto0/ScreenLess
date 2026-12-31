package com.screenless

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import java.util.TimeZone

fun Block.encode() = "$endWall;$endElapsed;$boot"

fun decodeBlock(key: String, s: String): Block {
    val p = s.split(";")
    return Block(key, p[0].toLong(), p[1].toLong(), p[2].toInt())
}

class BlockStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("blocks", Context.MODE_PRIVATE)

    fun now() = Now(
        System.currentTimeMillis(),
        SystemClock.elapsedRealtime(),
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    )

    fun get(pkg: String): Block? {
        return decodeBlock(pkg, prefs.getString(pkg, null) ?: return null)
    }

    private val quota = context.getSharedPreferences("unlocks", Context.MODE_PRIVATE)

    private fun read(key: String): Block? {
        return decodeBlock(key, quota.getString(key, null) ?: return null)
    }

    fun unlockOf(pkg: String) = read(pkg)

    fun left() = Rules.unlocksLeft(quota.getInt("used", 0), read("quota"), now())

    fun unlock(keys: List<String>): Boolean {
        val left = left()
        if (left == 0) return false
        val now = now()
        val edit = quota.edit()
        if (left == Rules.MAX_UNLOCKS) {
            edit.putString("quota", Rules.newQuotaWindow(now, TimeZone.getDefault(), resetAt()).encode())
        }
        edit.putInt("used", Rules.MAX_UNLOCKS - left + 1)
        keys.forEach { edit.putString(it, Rules.newUnlock(it, now).encode()) }
        return edit.commit()
    }

    /** End of today's whole-phone block; without one, 6 am. */
    fun resetAt(): Int {
        val s = context.getSharedPreferences("schedules", Context.MODE_PRIVATE).getString("*", null)
        return Schedule.at(Schedule.decode(s), java.time.LocalDate.now().toEpochDay())?.end ?: 360
    }

    fun active(): List<Block> {
        val now = now()
        return prefs.all.keys.mapNotNull { get(it) }.filter { Rules.remaining(it, now) > 0 }
    }

    /** An active block is never replaced or removed. */
    fun start(pkg: String) {
        val now = now()
        val current = get(pkg)
        if (current != null && Rules.remaining(current, now) > 0) return
        val b = Rules.newBlock(pkg, now)
        prefs.edit().putString(pkg, b.encode()).commit()
    }
}

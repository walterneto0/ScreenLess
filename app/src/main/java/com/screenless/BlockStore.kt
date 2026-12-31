package com.screenless

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

class BlockStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("blocks", Context.MODE_PRIVATE)

    fun now() = Now(
        System.currentTimeMillis(),
        SystemClock.elapsedRealtime(),
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    )

    fun get(pkg: String): Block? {
        val p = prefs.getString(pkg, null)?.split(";") ?: return null
        return Block(pkg, p[0].toLong(), p[1].toLong(), p[2].toInt())
    }

    fun active(): List<Block> {
        val now = now()
        return prefs.all.keys.mapNotNull { get(it) }.filter { Rules.remaining(it, now) > 0 }
    }

    /** Um bloqueio ativo nunca é substituído nem removido. */
    fun start(pkg: String) {
        val now = now()
        val current = get(pkg)
        if (current != null && Rules.remaining(current, now) > 0) return
        val b = Rules.newBlock(pkg, now)
        prefs.edit().putString(pkg, "${b.endWall};${b.endElapsed};${b.boot}").commit()
    }
}

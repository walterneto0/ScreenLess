package com.screenless

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import java.time.LocalDate
import java.time.LocalTime

/** Por que um app está bloqueado: minutos restantes e o que a senha precisa liberar. */
data class Reason(val minutes: Long, val keys: List<String>)

const val ALL = "*"

class Policy(private val context: Context) {
    val store = BlockStore(context)
    private val schedules = context.getSharedPreferences("schedules", Context.MODE_PRIVATE)
    private val free = context.getSharedPreferences("free", Context.MODE_PRIVATE)
    private val pm = context.packageManager
    val autoFree = AutoFree(context)
    val limits = Limits(context, store)
    private val cachedFree by lazy { alwaysFree() }

    fun today() = LocalDate.now().toEpochDay()

    fun versions(key: String) = Schedule.decode(schedules.getString(key, null))

    fun setWindow(key: String, window: Window?) {
        val new = Schedule.change(versions(key), window, today())
        schedules.edit().putString(key, Schedule.encode(new)).commit()
    }

    /** Dia a partir do qual o app fica fora do bloqueio geral. */
    fun freeFrom(pkg: String) = free.getLong(pkg, Long.MAX_VALUE)

    fun setFree(pkg: String, value: Boolean) {
        if (!value) { free.edit().remove(pkg).commit(); return }
        val delay = if (Schedule.at(versions(ALL), today()) == null) -1 else 1
        free.edit().putLong(pkg, today() + delay).commit()
    }

    private fun dialer() = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage

    fun alwaysFree(): Set<String> {
        fun default(i: Intent) = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val keyboards = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS)
            .orEmpty().split(":").map { it.substringBefore("/") }
        return keyboards.toSet() + setOfNotNull(
            context.packageName, dialer(),
            default(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)),
            default(Intent(AlarmClock.ACTION_SHOW_ALARMS)),
            "com.android.deskclock", "com.google.android.deskclock",
            "com.android.phone", "com.android.emergency", "com.android.systemui"
        )
    }

    fun apps(): List<Pair<String, String>> {
        val excluded = alwaysFree() + "com.android.settings"
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first !in excluded }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    fun reason(pkg: String): Reason? {
        if (pkg == dialer()) return null
        val now = store.now()
        val minute = LocalTime.now().let { it.hour * 60 + it.minute }
        fun unlocked(key: String) = store.unlockOf(key)?.let { Rules.remaining(it, now) > 0 } == true
        val minutes = mutableListOf<Long>()
        val keys = mutableListOf<String>()
        if (!unlocked(pkg)) {
            store.get(pkg)?.let { Rules.remaining(it, now) }?.takeIf { it > 0 }
                ?.let { minutes += (it + 59_999) / 60_000 }
            Schedule.active(versions(pkg), today(), minute)?.let { minutes += it.left.toLong() }
            limits.exceeded(pkg, today())?.let { minutes += it }
            if (minutes.isNotEmpty()) keys += pkg
        }
        val general = Schedule.active(versions(ALL), today(), minute)
        // Só apps com ícone (e Configurações): evita travar telas do sistema
        if (general != null && !unlocked(ALL) && pkg !in cachedFree && !autoFree.contains(pkg) && freeFrom(pkg) > general.day &&
            pm.getLaunchIntentForPackage(pkg) != null
        ) {
            minutes += general.left.toLong()
            keys += ALL
        }
        return minutes.maxOrNull()?.let { Reason(it, keys) }
    }
}

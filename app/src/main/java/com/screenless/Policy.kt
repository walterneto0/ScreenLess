package com.screenless

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import java.time.LocalDate
import java.time.LocalDateTime

const val ALL = "*"

class Policy(private val context: Context) {
    val store = BlockStore(context)
    private val schedules = context.getSharedPreferences("schedules", Context.MODE_PRIVATE)
    private val free = context.getSharedPreferences("free", Context.MODE_PRIVATE)
    private val pm = context.packageManager
    val autoFree = AutoFree(context)
    val limits = Limits(context, store)

    fun today() = LocalDate.now().toEpochDay()

    fun versions(key: String) = Schedule.decode(schedules.getString(key, null))

    fun setWindow(key: String, window: Window?) {
        val time = LocalDateTime.now()
        val new = Schedule.change(versions(key), window, time.toLocalDate().toEpochDay(), minuteOf(time))
        schedules.edit().putString(key, Schedule.encode(new)).commit()
    }

    /** Dia a partir do qual o app fica fora do bloqueio geral. */
    fun freeFrom(pkg: String) = free.getLong(pkg, Long.MAX_VALUE)

    fun setFree(pkg: String, value: Boolean) {
        if (!value) { free.edit().remove(pkg).commit(); return }
        val time = LocalDateTime.now()
        val from = Schedule.startDay(versions(ALL), time.toLocalDate().toEpochDay(), minuteOf(time))
        free.edit().putLong(pkg, from).commit()
    }

    private fun dialer() = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage

    fun alwaysFree(): Set<String> {
        fun default(i: Intent) = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val keyboards = context.getSystemService(InputMethodManager::class.java)
            .enabledInputMethodList.map { it.packageName }
        // Todas as telas iniciais: sem uma padrão definida, o Android pergunta qual abrir
        val homes = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY
        ).map { it.activityInfo.packageName }
        return keyboards.toSet() + homes + setOfNotNull(
            context.packageName, dialer(),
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

    /** Minutos do bloqueio do próprio app (24 h, horário ou limite), sem contar o geral. */
    fun ownLeft(pkg: String): Long? {
        val time = LocalDateTime.now()
        val app = AppRules(pkg, store.get(pkg), store.unlockOf(pkg), versions(pkg), limits.exceeded(pkg))
        return Rules.reason(app, emptyList(), null, store.now(), time.toLocalDate().toEpochDay(), minuteOf(time)) { true }
            ?.minutes
    }

    /** Minutos do bloqueio geral em andamento, se não estiver desbloqueado pela senha. */
    fun generalLeft(): Long? {
        val time = LocalDateTime.now()
        return Rules.reason(AppRules(ALL), versions(ALL), store.unlockOf(ALL), store.now(),
            time.toLocalDate().toEpochDay(), minuteOf(time)) { false }?.minutes
    }

    fun reason(pkg: String): Reason? {
        if (pkg == dialer()) return null
        val time = LocalDateTime.now()
        val app = AppRules(
            pkg, store.get(pkg), store.unlockOf(pkg), versions(pkg), limits.exceeded(pkg), freeFrom(pkg)
        )
        return Rules.reason(
            app, versions(ALL), store.unlockOf(ALL), store.now(),
            time.toLocalDate().toEpochDay(), minuteOf(time)
        ) {
            // Só apps com ícone: evita travar telas do sistema. Lista sempre atual: launcher e teclado podem mudar
            autoFree.contains(pkg) || pm.getLaunchIntentForPackage(pkg) == null || pkg in alwaysFree()
        }
    }

    private fun minuteOf(time: LocalDateTime) = time.hour * 60 + time.minute
}

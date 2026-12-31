package com.screenless

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Notification
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/** Lista de serviços do Android: componentes separados por ":". */
object ServiceList {
    fun without(list: String?, pkg: String) =
        list.orEmpty().split(":").filter { it.isNotBlank() && it.substringBefore("/") != pkg }

    fun contains(list: String?, pkg: String) = list.orEmpty().split(":").any { it.substringBefore("/") == pkg }

    fun with(list: String?, pkg: String, service: String) = (without(list, pkg) + service).joinToString(":")
}

/** Religa o serviço de acessibilidade quando ele é desligado ou trava. */
class Keeper(private val context: Context) {
    private val resolver = context.contentResolver
    private val state = context.getSharedPreferences("keeper", Context.MODE_PRIVATE)
    private val notices = context.getSystemService(NotificationManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private fun list() = Settings.Secure.getString(resolver, KEY)

    fun canRestart() =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun connected() {
        state.edit().putBoolean("wasOn", true).apply()
        notices.cancel(OFF)
    }

    /** checkBound: também religa se está na lista, mas não está rodando (travou). */
    fun ensure(checkBound: Boolean) {
        if (!state.getBoolean("wasOn", false) || Exit(context).released()) return
        val listed = ServiceList.contains(list(), context.packageName)
        if (listed && (!checkBound || BlockerService.running)) return
        if (!canRestart()) {
            notify(OFF, "O ScreenLess está desligado", "Toque para ativar a acessibilidade.")
            return
        }
        if (listed) {
            // O Android só religa um serviço travado depois de vê-lo sair da lista
            put(ServiceList.without(list(), context.packageName).joinToString(":"))
            handler.postDelayed({ turnOn() }, 1_000)
        } else turnOn()
    }

    private fun turnOn() {
        val service = ComponentName(context, BlockerService::class.java).flattenToString()
        put(ServiceList.with(list(), context.packageName, service))
        Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        notify(BACK, "O ScreenLess foi religado", "A acessibilidade estava desligada.")
    }

    private fun put(value: String) { Settings.Secure.putString(resolver, KEY, value) }

    private fun notify(id: Int, title: String, text: String) {
        notices.createNotificationChannel(
            NotificationChannel("protecao", "Proteção", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        notices.notify(id, Notification.Builder(context, "protecao")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock).setContentTitle(title).setContentText(text)
            .setContentIntent(open).setAutoCancel(true).setOnlyAlertOnce(true).build())
    }

    /** O job periódico sobrevive a reinício; o que vigia a configuração precisa ser rearmado. */
    fun schedule() {
        val jobs = context.getSystemService(JobScheduler::class.java)
        if (jobs.getPendingJob(PERIODIC) == null) {
            jobs.schedule(job(PERIODIC).setPeriodic(15 * 60_000L).setPersisted(true).build())
        }
        if (jobs.getPendingJob(WATCH) == null) watch()
    }

    fun watch() {
        context.getSystemService(JobScheduler::class.java).schedule(job(WATCH)
            .addTriggerContentUri(JobInfo.TriggerContentUri(Settings.Secure.getUriFor(KEY), 0))
            .setTriggerContentUpdateDelay(0).setTriggerContentMaxDelay(1_000).build())
    }

    /** Após um travamento. Se repetir em menos de 1 min, espera o job periódico para não travar em ciclo. */
    fun afterCrash() {
        val now = System.currentTimeMillis()
        val last = state.getLong("crash", 0)
        state.edit().putLong("crash", now).commit()
        if (now - last in 0 until 60_000) return
        context.getSystemService(JobScheduler::class.java)
            .schedule(job(CRASH).setMinimumLatency(10_000).setOverrideDeadline(15_000).build())
    }

    private fun job(id: Int) = JobInfo.Builder(id, ComponentName(context, KeeperJob::class.java))

    companion object {
        const val KEY = Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        const val PERIODIC = 1
        const val WATCH = 2
        const val CRASH = 3
        private const val OFF = 1
        private const val BACK = 2
    }
}

class KeeperJob : JobService() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters): Boolean {
        val keeper = Keeper(this)
        keeper.ensure(checkBound = false)
        // O processo pode ter acabado de nascer: dá tempo de o Android ligar o serviço
        handler.postDelayed({ keeper.ensure(checkBound = true) }, 5_000)
        handler.postDelayed({
            jobFinished(params, false)
            if (params.jobId == Keeper.WATCH) keeper.watch()
        }, 7_000)
        return true
    }

    override fun onStopJob(params: JobParameters) = true
}

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val keeper = Keeper(this)
        val default = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try { keeper.afterCrash() } catch (e: Exception) { } finally { default?.uncaughtException(thread, error) }
        }
        contentResolver.registerContentObserver(Settings.Secure.getUriFor(Keeper.KEY), false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = keeper.ensure(checkBound = false)
            })
        keeper.schedule()
        keeper.ensure(checkBound = false)
    }
}

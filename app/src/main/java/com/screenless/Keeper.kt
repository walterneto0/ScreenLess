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
import kotlin.concurrent.thread

/** Android service list: components separated by ":". */
object ServiceList {
    fun without(list: String?, pkg: String) =
        list.orEmpty().split(":").filter { it.isNotBlank() && it.substringBefore("/") != pkg }

    fun contains(list: String?, pkg: String) = list.orEmpty().split(":").any { it.substringBefore("/") == pkg }

    fun with(list: String?, pkg: String, service: String) = (without(list, pkg) + service).joinToString(":")
}

/** Turns the accessibility service back on when it is disabled or crashes. */
class Keeper(private val context: Context) {
    private val resolver = context.contentResolver
    private val state = context.getSharedPreferences("keeper", Context.MODE_PRIVATE)
    private val notices = context.getSystemService(NotificationManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val texts by lazy { context.localized() }

    private fun list() = Settings.Secure.getString(resolver, KEY)

    /** On in Settings, even if Android stopped it: some phones do when the app is swiped away from recents. */
    fun listed() = ServiceList.contains(list(), context.packageName)

    fun canRestart() =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun connected() {
        state.edit().putBoolean("wasOn", true).apply()
        notices.cancel(OFF)
    }

    /** checkBound: also restarts it when listed but not running (crashed). */
    fun ensure(checkBound: Boolean) {
        if (BankPause.active || !state.getBoolean("wasOn", false) || Exit(context).released()) return
        val listed = listed()
        if (listed && (!checkBound || BlockerService.running)) return
        if (!canRestart()) {
            notify(OFF, R.string.off_title, texts.getString(if (listed) R.string.accessibility_stopped else R.string.off_text))
            return
        }
        if (listed) {
            // Android only restarts a crashed service after seeing it leave the list
            put(ServiceList.without(list(), context.packageName).joinToString(":"))
            handler.postDelayed({ turnOn() }, 1_000)
        } else turnOn()
    }

    /** After a bank closes. Without a notification: the person did not turn anything off. */
    fun resume() { if (canRestart() && !Exit(context).released()) turnOn(tell = false) }

    /** The person asked for it in the app. */
    fun turnOnNow() {
        if (!canRestart()) return
        if (!listed()) return turnOn(tell = false)
        put(ServiceList.without(list(), context.packageName).joinToString(":"))
        handler.postDelayed({ turnOn(tell = false) }, 1_000)
    }

    private fun turnOn(tell: Boolean = true) {
        val service = ComponentName(context, BlockerService::class.java).flattenToString()
        put(ServiceList.with(list(), context.packageName, service))
        Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        if (tell) notify(BACK, R.string.restarted_title, texts.getString(R.string.restarted_text))
    }

    private fun put(value: String) { Settings.Secure.putString(resolver, KEY, value) }

    private fun notify(id: Int, title: Int, text: String) {
        notices.createNotificationChannel(
            NotificationChannel(CHANNEL, texts.getString(R.string.channel_protection), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        notices.notify(id, Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(texts.getString(title)).setContentText(text)
            .setContentIntent(open).setAutoCancel(true).setOnlyAlertOnce(true).build())
    }

    /** Installing closes the app: tells that it finished. */
    fun updated() {
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        notify(UPDATED, R.string.updated_title, texts.getString(R.string.updated_text, version))
    }

    /** The periodic job survives a reboot; the one watching the setting must be armed again. */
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

    /** After a crash. If it repeats within 1 min, waits for the periodic job to avoid a crash loop. */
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
        private const val CHANNEL = "protection"
        private const val OFF = 1
        private const val BACK = 2
        private const val UPDATED = 3
    }
}

class KeeperJob : JobService() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters): Boolean {
        val keeper = Keeper(this)
        keeper.ensure(checkBound = false)
        DebugReminder(this).check()
        // Android deletes old usage events: saves each day even if the app is never opened
        if (params.jobId == Keeper.PERIODIC) thread { UsageReader(this).record() }
        // The process may have just started: gives Android time to bind the service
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
        Languages(this).migrate()
        val keeper = Keeper(this)
        val default = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try { keeper.afterCrash() } catch (e: Exception) { } finally { default?.uncaughtException(thread, error) }
        }
        contentResolver.registerContentObserver(Settings.Secure.getUriFor(Keeper.KEY), false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = keeper.ensure(checkBound = false)
            })
        contentResolver.registerContentObserver(Settings.Global.getUriFor(DebugReminder.KEY), false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = DebugReminder(this@App).check()
            })
        keeper.schedule()
        keeper.ensure(checkBound = false)
        // Opened after being killed: recovers now instead of at the next periodic job
        Handler(Looper.getMainLooper()).postDelayed({ keeper.ensure(checkBound = true) }, 5_000)
    }
}

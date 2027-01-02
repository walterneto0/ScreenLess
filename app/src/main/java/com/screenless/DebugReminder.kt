package com.screenless

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Wireless debugging is on only for the setup. ScreenLess turns it off when it finishes; if the person leaves before that,
 * it has no permission to, so a notice stays until they do.
 */
class DebugReminder(private val context: Context) {
    private val prefs = context.getSharedPreferences("debug_reminder", Context.MODE_PRIVATE)
    private val notices = context.getSystemService(NotificationManager::class.java)

    fun on() = runCatching { Settings.Global.getInt(context.contentResolver, KEY, 0) == 1 }.getOrDefault(false)

    /** The setup sent the person to turn it on. One that was already on for another reason is not ours. */
    fun began() { if (!on()) prefs.edit().putBoolean(OURS, true).apply() }

    fun finished() {
        prefs.edit().remove(OURS).apply()
        notices.cancel(NOTICE)
    }

    /** The person left the setup without finishing it. */
    fun left() {
        if (!on() || !prefs.getBoolean(OURS, false)) return
        val texts = context.localized()
        val name = SetupState.read(context).wirelessName
        val title = texts.getString(R.string.debug_on_title, name)
        val text = texts.getString(R.string.debug_on_text)
        notices.createNotificationChannel(
            NotificationChannel(CHANNEL, texts.getString(R.string.needs_setup), NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(context, NOTICE, wirelessPage(),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        notices.notify(NOTICE, Notification.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).build())
        watch()
    }

    /** Back in the setup: the notice would only be in the way. */
    fun returned() = notices.cancel(NOTICE)

    /** Turned off by the person or by Android, which also does it when the Wi-Fi changes. */
    fun check() {
        if (!on()) notices.cancel(NOTICE)
        else if (notices.activeNotifications.any { it.id == NOTICE }) watch()
    }

    /** Runs even if Android closed the app meanwhile. */
    private fun watch() {
        context.getSystemService(JobScheduler::class.java).schedule(
            JobInfo.Builder(JOB, ComponentName(context, KeeperJob::class.java))
                .addTriggerContentUri(JobInfo.TriggerContentUri(Settings.Global.getUriFor(KEY), 0))
                .setTriggerContentUpdateDelay(0).setTriggerContentMaxDelay(1_000).build())
    }

    companion object {
        const val KEY = "adb_wifi_enabled"
        const val JOB = 4
        private const val OURS = "ours"
        private const val CHANNEL = "setup_help"
        private const val NOTICE = 7
    }
}

package com.screenless

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Reads Android's usage events and keeps one total per day, only on this phone. Slow: use off the main thread. */
class UsageReader(private val context: Context) {
    // Left out of backups. First line: last day already checked; format
    private val file = File(context.noBackupFilesDir, "usage")

    fun load(): UsageData {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val saved = record(today, zone)
        val now = System.currentTimeMillis()
        // Starts earlier to catch an app that was already open at midnight
        val activity = Usage.read(events(start(today, zone) - 6 * HOUR, now), now)
        return UsageData(today.toEpochDay(), saved + (today.toEpochDay() to Usage.day(today, activity, zone, now))) {
            Usage.hours(today, activity, zone, it.takeIf { key -> key != ALL })
        }
    }

    /** Saves the full days not saved yet, before Android deletes their events. */
    fun record() { record(LocalDate.now(), ZoneId.systemDefault()) }

    private fun record(today: LocalDate, zone: ZoneId): Map<Long, DayUsage> = synchronized(LOCK) {
        val lines = if (file.exists()) file.readLines() else emptyList()
        val saved = lines.drop(1).mapNotNull(Usage::decode).toMap()
        val yesterday = today.toEpochDay() - 1
        // In the previous format: reads again the days Android still has
        val checked = lines.firstOrNull()?.split(";")?.takeIf { it.getOrNull(1) == FORMAT }?.first()?.toLongOrNull() ?: 0
        if (checked >= yesterday) return saved
        val now = System.currentTimeMillis()
        val events = events(start(today.minusDays(KEPT_BY_ANDROID), zone), now)
        // Without permission or before the first unlock: tries again later
        val oldest = events.firstOrNull() ?: return saved
        val first = Instant.ofEpochMilli(oldest.time).atZone(zone).toLocalDate().toEpochDay() + 1
        val activity = Usage.read(events, now)
        val days = saved + (maxOf(first, checked + 1)..yesterday).associateWith { Usage.day(LocalDate.ofEpochDay(it), activity, zone) }
        val kept = days.filterKeys { it > yesterday - KEPT_HERE }
        val new = File(file.path + ".new")
        new.writeText((listOf("$yesterday;$FORMAT") + kept.map { (day, usage) -> Usage.encode(day, usage) }).joinToString("\n"))
        new.renameTo(file)
        return kept
    }

    private fun start(day: LocalDate, zone: ZoneId) = day.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun homes() = context.packageManager.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY
    ).map { it.activityInfo.packageName }.toSet() - "com.android.settings" // Settings has a fallback home

    private fun events(from: Long, to: Long): List<UsageEvent> {
        val found: UsageEvents = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, to) ?: return emptyList()
        val homes = homes()
        val event = UsageEvents.Event()
        val list = mutableListOf<UsageEvent>()
        while (found.getNextEvent(event)) {
            val moment = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> Moment.Resumed
                UsageEvents.Event.ACTIVITY_PAUSED -> Moment.Paused
                UsageEvents.Event.ACTIVITY_STOPPED -> Moment.Stopped
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> Moment.ScreenOff
                UsageEvents.Event.DEVICE_SHUTDOWN -> Moment.Shutdown
                UsageEvents.Event.DEVICE_STARTUP -> Moment.Startup
                UsageEvents.Event.KEYGUARD_HIDDEN -> Moment.Unlocked
                NOTIFICATION_INTERRUPTION -> Moment.Notified
                else -> continue
            }
            // Going home ends the previous app's turn, but the time there does not count
            val pkg = event.packageName.orEmpty()
            list += UsageEvent(moment, event.timeStamp, if (pkg in homes) HOME_SCREEN else pkg, event.className.orEmpty())
        }
        return list
    }

    companion object {
        /** Apps that came to the front in that time, in order. Empty without usage access. */
        fun opened(context: Context, from: Long, to: Long): List<String> {
            val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, to) ?: return emptyList()
            val event = UsageEvents.Event()
            val found = mutableListOf<String>()
            while (events.getNextEvent(event)) {
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) event.packageName?.let(found::add)
            }
            return found
        }

        private val LOCK = Any()
        private const val HOUR = 3_600_000L
        private const val KEPT_BY_ANDROID = 9L
        private const val FORMAT = "2"
        // Notification that made a sound, vibrated or popped up. Android sends the event but hides its constant
        private const val NOTIFICATION_INTERRUPTION = 12
        private const val KEPT_HERE = 62
    }
}

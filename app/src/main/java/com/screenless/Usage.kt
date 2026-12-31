package com.screenless

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class Moment { Resumed, Paused, Stopped, ScreenOff, Shutdown, Startup, Unlocked, Notified }

data class UsageEvent(val moment: Moment, val time: Long, val pkg: String = "", val screen: String = "")

data class Span(val pkg: String, val start: Long, val end: Long)

/** What the events say: when each app was in front, opened or sent a notification, and when the phone was unlocked. */
data class Activity(val spans: List<Span>, val opens: List<Pair<String, Long>>, val unlocks: List<Long>,
    val notified: List<Pair<String, Long>>)

data class AppDay(val millis: Long, val opens: Int, val notices: Int = 0)

/**
 * total and night count split-screen time once, so they can be less than the sum of the apps.
 * first and last: minute of the first use after the night and of the last use, null without use.
 * away: longest time without use. notices: null in days saved before notifications were counted.
 */
data class DayUsage(val total: Long, val unlocks: Int, val night: Long, val apps: Map<String, AppDay>,
    val first: Int? = null, val last: Int? = null, val away: Long? = null, val notices: Int? = null)

/** Package given to every launcher: it is read, but its time does not count. */
const val HOME_SCREEN = "home"

object Usage {
    const val NIGHT_START = 23
    const val NIGHT_END = 5

    /** until: apps still in front are counted up to this time. */
    fun read(events: List<UsageEvent>, until: Long): Activity {
        val spans = mutableListOf<Span>()
        val opens = mutableListOf<Pair<String, Long>>()
        val unlocks = mutableListOf<Long>()
        val notified = mutableListOf<Pair<String, Long>>()
        val front = HashMap<String, MutableSet<String>>()
        val since = HashMap<String, Long>()
        // A recreated screen resumes before the old one stops: that stop must not end it
        val stopping = HashMap<Pair<String, String>, Int>()
        var last: String? = null
        fun close(pkg: String, time: Long) {
            front.remove(pkg)
            since.remove(pkg)?.let { if (time > it && pkg != HOME_SCREEN) spans += Span(pkg, it, time) }
        }
        fun leave(e: UsageEvent) {
            val screens = front[e.pkg] ?: return
            if (screens.remove(e.screen) && screens.isEmpty()) close(e.pkg, e.time)
        }
        fun closeAll(time: Long) { front.keys.toList().forEach { close(it, time) }; last = null }
        for (e in events) when (e.moment) {
            Moment.Resumed -> {
                if (front.getOrPut(e.pkg) { mutableSetOf() }.add(e.screen)) since.putIfAbsent(e.pkg, e.time)
                if (last != e.pkg) opens += e.pkg to e.time
                last = e.pkg
            }
            Moment.Paused -> { stopping.merge(e.pkg to e.screen, 1, Int::plus); leave(e) }
            Moment.Stopped -> {
                val key = e.pkg to e.screen
                val waiting = stopping[key] ?: 0
                if (waiting > 0) stopping[key] = waiting - 1 else leave(e)
            }
            Moment.ScreenOff, Moment.Shutdown -> closeAll(e.time)
            // Without a shutdown before, the end is unknown
            Moment.Startup -> { front.clear(); since.clear(); stopping.clear(); last = null }
            Moment.Unlocked -> unlocks += e.time
            Moment.Notified -> notified += e.pkg to e.time
        }
        closeAll(until)
        return Activity(spans, opens, unlocks, notified)
    }

    private fun clip(spans: List<Span>, from: Long, to: Long) = spans.mapNotNull {
        val start = maxOf(it.start, from)
        val end = minOf(it.end, to)
        if (end > start) Span(it.pkg, start, end) else null
    }

    /** Time covered by at least one span. */
    private fun covered(spans: List<Span>): Long {
        var sum = 0L
        var reached = Long.MIN_VALUE
        spans.sortedBy { it.start }.forEach {
            if (it.end > reached) sum += it.end - maxOf(it.start, reached)
            reached = maxOf(reached, it.end)
        }
        return sum
    }

    private fun millis(day: LocalDate, hour: Int, zone: ZoneId) =
        (if (hour == 24) day.plusDays(1).atStartOfDay(zone) else day.atTime(LocalTime.of(hour, 0)).atZone(zone))
            .toInstant().toEpochMilli()

    private fun longestGap(spans: List<Span>, from: Long, to: Long): Long {
        var reached = from
        var gap = 0L
        spans.sortedBy { it.start }.forEach {
            gap = maxOf(gap, it.start - reached)
            reached = maxOf(reached, it.end)
        }
        return maxOf(gap, to - reached)
    }

    /** until: now, when the day is not over. */
    fun day(day: LocalDate, activity: Activity, zone: ZoneId, until: Long = Long.MAX_VALUE): DayUsage {
        val from = millis(day, 0, zone)
        val to = millis(day, 24, zone)
        val spans = clip(activity.spans, from, to)
        val times = spans.groupBy { it.pkg }.mapValues { (_, own) -> own.sumOf { it.end - it.start } }
        fun count(list: List<Pair<String, Long>>) = list.filter { it.second in from until to }.groupingBy { it.first }.eachCount()
        val opens = count(activity.opens)
        val notices = count(activity.notified)
        fun minute(time: Long) = Instant.ofEpochMilli(time).atZone(zone).let { it.hour * 60 + it.minute }
        val morning = millis(day, NIGHT_END, zone)
        return DayUsage(
            covered(spans), activity.unlocks.count { it in from until to },
            covered(clip(spans, from, millis(day, NIGHT_END, zone))) + covered(clip(spans, millis(day, NIGHT_START, zone), to)),
            (times.keys + notices.keys).associateWith { AppDay(times[it] ?: 0, opens[it] ?: 0, notices[it] ?: 0) },
            spans.filter { it.end > morning }.minOfOrNull { maxOf(it.start, morning) }?.let(::minute),
            // A use that goes past midnight ends in the last minute of the day
            spans.maxOfOrNull { it.end }?.let { minute(it - 1) },
            longestGap(spans, from, minOf(to, until)), notices.values.sum()
        )
    }

    /** Time in each hour of the day. pkg null: the whole phone. */
    fun hours(day: LocalDate, activity: Activity, zone: ZoneId, pkg: String?): List<Long> {
        val own = activity.spans.filter { pkg == null || it.pkg == pkg }
        return List(24) { covered(clip(own, millis(day, it, zone), millis(day, it + 1, zone))) }
    }

    fun encode(day: Long, u: DayUsage) =
        "$day|" + listOf(u.total, u.unlocks, u.night, u.first, u.last, u.away, u.notices).joinToString(";") { it?.toString().orEmpty() } +
            u.apps.entries.joinToString("") { (pkg, a) -> "|$pkg=${a.millis};${a.opens};${a.notices}" }

    /** null when the line is damaged. */
    fun decode(line: String): Pair<Long, DayUsage>? = runCatching {
        val parts = line.split("|")
        val all = parts[1].split(";")
        val (total, unlocks, night) = all
        parts[0].toLong() to DayUsage(total.toLong(), unlocks.toInt(), night.toLong(), parts.drop(2).associate {
            val own = it.substringAfter("=").split(";")
            it.substringBefore("=") to AppDay(own[0].toLong(), own[1].toInt(), own.getOrNull(2)?.toInt() ?: 0)
        }, all.getOrNull(3)?.toIntOrNull(), all.getOrNull(4)?.toIntOrNull(), all.getOrNull(5)?.toLongOrNull(), all.getOrNull(6)?.toIntOrNull())
    }.getOrNull()
}

/** days: by epoch day, today included. hours: today's, by package; ALL is the whole phone. */
class UsageData(val today: Long, val days: Map<Long, DayUsage>, private val hoursOf: (String) -> List<Long>) {
    fun time(key: String, day: Long): Long? =
        days[day]?.let { if (key == ALL) it.total else it.apps[key]?.millis ?: 0 }

    fun hours(key: String) = hoursOf(key)

    fun range(length: Int) = today - length + 1..today

    /** Notifications in a period. null if none of its days counted them. */
    fun notices(key: String, length: Int): Int? = range(length).mapNotNull { days[it] }.filter { it.notices != null }
        .ifEmpty { null }?.sumOf { if (key == ALL) it.notices ?: 0 else it.apps[key]?.notices ?: 0 }

    /** Full days with data; today only when there is nothing else. */
    fun counted(length: Int) = range(length).filter { it != today && it in days }.ifEmpty { listOf(today) }

    fun average(key: String, length: Int): Long = counted(length).map { time(key, it) ?: 0 }.average().toLong()

    /** 0.1 = 10% more than the period before. null without full data for it, or when it was zero. */
    fun change(key: String, length: Int): Double? {
        val before = (today - 2 * length + 1..today - length).map { time(key, it) ?: return null }.average()
        return if (before < 60_000 || range(length).count { it != today && it in days } < length - 1) null
        else average(key, length) / before - 1
    }

    /** The full days of the week, the same ones its average uses. */
    val recent = range(7).filter { it != today }.mapNotNull { days[it] }

    val since = days.keys.minOrNull() ?: today
}

package com.screenless

import android.content.Context

/** Weekly goal: use the phone percent less than baseline, the daily average when it was chosen. start: its first day. */
data class Goal(val percent: Int, val baseline: Long, val start: Long) {
    /** Time per day that meets the goal. */
    val daily get() = target(baseline, percent)
    val weekly get() = daily * 7

    fun week(today: Long) = start + Math.floorDiv(today - start, 7L) * 7

    /** Whole-phone time in the running week, today included. */
    fun used(data: UsageData) = (week(data.today)..data.today).sumOf { data.time(ALL, it) ?: 0 }

    /** Time in the previous week. null in the first week or if a day has no data. */
    fun lastWeek(data: UsageData): Long? {
        val week = week(data.today)
        return if (week <= start) null else (week - 7..<week).sumOf { data.time(ALL, it) ?: return null }
    }

    companion object {
        const val DAYS_NEEDED = 3
        val OPTIONS = listOf(10, 20, 30)
        fun target(baseline: Long, percent: Int) = baseline * (100 - percent) / 100
    }
}

class GoalStore(context: Context) {
    private val prefs = context.getSharedPreferences("goal", Context.MODE_PRIVATE)

    fun get() = prefs.getInt("percent", 0).takeIf { it > 0 }
        ?.let { Goal(it, prefs.getLong("baseline", 0), prefs.getLong("start", 0)) }

    /** Changing the percentage keeps the baseline, so the goal does not tighten by itself. */
    fun set(percent: Int?, data: UsageData) {
        val now = get()
        if (percent == null) prefs.edit().clear().apply()
        else prefs.edit().putInt("percent", percent)
            .putLong("baseline", now?.baseline ?: data.average(ALL, Period.Week.days))
            .putLong("start", now?.start ?: data.today).apply()
    }
}

package com.screenless

/** 1320 -> "22:00". */
fun clock(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

/** Daily window in minutes of the day. May cross midnight. */
data class Window(val start: Int, val end: Int)

data class Version(val from: Long, val window: Window?)

/** Running occurrence: the day it started and the minutes left. */
data class Occurrence(val day: Long, val left: Int)

object Schedule {
    fun at(versions: List<Version>, day: Long) = versions.lastOrNull { it.from <= day }?.window

    /**
     * Creating takes effect now (including the occurrence started yesterday); changing or deleting, tomorrow.
     * If yesterday's block is still running, the new one starts today and does not replace it.
     */
    fun change(versions: List<Version>, window: Window?, today: Long, minute: Int): List<Version> {
        val from = if (window == null) today + 1 else startDay(versions, today, minute)
        return (versions.filter { it.from < from } + Version(from, window)).takeLast(3)
    }

    /** First day a change can apply without shortening the running block. */
    fun startDay(versions: List<Version>, today: Long, minute: Int) = when {
        at(versions, today) != null -> today + 1
        active(versions, today, minute).isNotEmpty() -> today
        else -> today - 1
    }

    /** There can be two: yesterday's, under the old rules, and today's. */
    fun active(versions: List<Version>, today: Long, minute: Int): List<Occurrence> =
        listOf(today, today - 1).mapNotNull { day ->
            val w = at(versions, day) ?: return@mapNotNull null
            val since = ((today - day) * 1440).toInt() + minute - w.start
            val length = (w.end - w.start + 1440) % 1440
            if (since in 0 until length) Occurrence(day, length - since) else null
        }

    fun encode(v: List<Version>) =
        v.joinToString("|") { "${it.from}:${it.window?.start ?: -1}:${it.window?.end ?: -1}" }

    fun decode(s: String?) = s?.split("|")?.map {
        val (from, start, end) = it.split(":").map(String::toLong)
        Version(from, if (start < 0) null else Window(start.toInt(), end.toInt()))
    } ?: emptyList()
}

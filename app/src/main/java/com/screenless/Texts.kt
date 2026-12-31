package com.screenless

import android.content.Context
import java.text.Normalizer

private val MARKS = Regex("\\p{M}+")

private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(MARKS, "").lowercase().trim()

/** Search that ignores accents and case. */
fun matches(query: String, name: String) = fold(query) in fold(name)

/** 200 -> "3 h 20 min". */
fun duration(minutes: Long): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0L -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

/** Rounds up: never shows 0 min while a block is running. */
fun minutesLeft(millis: Long) = (millis + 59_999) / 60_000

fun Context.unlocksText(left: Int) =
    if (left == 0) getString(R.string.unlocks_none) else resources.getQuantityString(R.plurals.unlocks_left, left, left)

fun Context.windowText(window: Window) = getString(R.string.window_range, clock(window.start), clock(window.end))

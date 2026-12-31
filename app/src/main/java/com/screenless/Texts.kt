package com.screenless

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.text.Normalizer

private val MARKS = Regex("\\p{M}+")

private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(MARKS, "").lowercase().trim()

/** Search that ignores accents and case. */
fun matches(query: String, name: String) = fold(query) in fold(name)

/** 200 -> "3 h 20 min", in the app's language and digits. */
fun Context.duration(minutes: Long): String = when {
    minutes < 60 -> getString(R.string.minutes, minutes)
    minutes % 60 == 0L -> getString(R.string.hours, minutes / 60)
    else -> getString(R.string.hours_minutes, minutes / 60, minutes % 60)
}

@Composable
fun durationText(minutes: Long) = LocalContext.current.duration(minutes)

fun Context.clock(minute: Int) =
    "%02d:%02d".format(resources.configuration.locales[0], minute / 60, minute % 60)

/** Rounds up: never shows 0 min while a block is running. */
fun minutesLeft(millis: Long) = (millis + 59_999) / 60_000

fun Context.unlocksText(left: Int) =
    if (left == 0) getString(R.string.unlocks_none) else resources.getQuantityString(R.plurals.unlocks_left, left, left)

fun Context.windowText(window: Window) = getString(R.string.window_range, clock(window.start), clock(window.end))

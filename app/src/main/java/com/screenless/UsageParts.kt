package com.screenless

import android.icu.text.NumberFormat
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.absoluteValue

enum class Period(val label: Int, val days: Int) {
    Day(R.string.day, 1), Week(R.string.week, 7), Month(R.string.month, 30)
}

@Composable
fun locale(): Locale = LocalConfiguration.current.locales[0]

/** Used time, rounded down: a full minute has to pass to count. */
@Composable
fun spent(millis: Long) = durationText(millis / 60_000)

@Composable
fun percent(value: Double): String = NumberFormat.getPercentInstance(locale()).format(value)

@Composable
fun date(day: Long, skeleton: String): String = locale().let {
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, skeleton), it).format(LocalDate.ofEpochDay(day))
}

/** Shown wherever usage would be, while Android's permission is missing. */
@Composable
fun usageAccessRow(fix: Fix) = GroupRow(R.drawable.ic_usage, stringResource(R.string.usage_access),
    stringResource(R.string.usage_access_note), warns = true, onClick = fix::usage)

/** One column: its time (null without data), what it is, and the label under it, if any. */
private class Bar(val millis: Long?, val name: String, val label: String?)

@Composable
private fun bars(data: UsageData, key: String, period: Period): List<Bar> = if (period == Period.Day) {
    val context = LocalContext.current
    data.hours(key).mapIndexed { hour, time -> context.clock(hour * 60).let { Bar(time, it, it.takeIf { hour % 6 == 0 }) } }
} else data.range(period.days).map { day ->
    Bar(data.time(key, day), date(day, "EEEdMMM"), when {
        period == Period.Week -> LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale())
        // Counted back from today, so the last one is always labeled
        (data.today - day) % 7 == 0L -> date(day, "d")
        else -> null
    })
}

/** Dashed line on the charts by day: minutes, and what it means. */
class Mark(val minutes: Long, val text: String)

/**
 * Time used in a period: number, chart and how it compares with the period before.
 * key: an app, or ALL. chosen: index of the touched bar.
 */
@Composable
fun UsageSummary(
    data: UsageData, key: String, period: Period, onPeriod: (Period) -> Unit, limit: Mark?, chosen: Int?, choose: (Int?) -> Unit
) {
    val mark = limit.takeIf { period != Period.Day }
    val bars = bars(data, key, period)
    val bar = chosen?.let(bars::get)
    Column(Modifier.padding(horizontal = 16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Period.entries.forEachIndexed { i, p ->
                SegmentedButton(period == p, { onPeriod(p) }, SegmentedButtonDefaults.itemShape(i, Period.entries.size),
                    icon = {}) { Text(stringResource(p.label)) }
            }
        }
        val total = if (period == Period.Day) data.time(key, data.today) ?: 0 else data.average(key, period.days)
        Text(if (bar != null && bar.millis == null) stringResource(R.string.usage_none) else spent(bar?.millis ?: total),
            Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.headlineMedium)
        Text(bar?.name ?: stringResource(if (period == Period.Day) R.string.today else R.string.daily_average),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Chart(bars, period == Period.Day, chosen, if (period == Period.Month) 2 else 4, mark?.minutes) { choose(if (chosen == it) null else it) }
        mark?.let { MarkLegend(it.text) }
        val days = data.range(period.days).mapNotNull { data.days[it] }
        val count = days.sumOf { if (key == ALL) it.unlocks else it.apps[key]?.opens ?: 0 }
        val lines = listOfNotNull(
            pluralStringResource(if (key == ALL) R.plurals.unlocks_total else R.plurals.opens, count, count),
            if (key == ALL) null else data.notices(key, period.days)?.let { pluralStringResource(R.plurals.notifications_count, it, it) },
            data.change(key, period.days)?.takeIf { period != Period.Day && it.absoluteValue >= 0.01 }?.let {
                stringResource(if (it < 0) R.string.usage_less else R.string.usage_more, percent(it.absoluteValue))
            },
            if (data.since > data.range(period.days).first) stringResource(R.string.usage_since, date(data.since, "dMMMM")) else null
        )
        lines.forEach {
            Text(it, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val STEPS = listOf(2, 10, 20, 30, 60, 120, 240, 360, 480, 720, 960, 1440)

@Composable
private fun Chart(bars: List<Bar>, hours: Boolean, chosen: Int?, gap: Int, mark: Long?, choose: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Whole phone in split screen never passes the day, so the last step always fits
    val top = STEPS.first { step -> step == STEPS.last() || (mark ?: 0) <= step && bars.all { (it.millis ?: 0) <= step * 60_000L } }
    val small = MaterialTheme.typography.labelSmall
    Row(Modifier.padding(top = 16.dp)) {
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().height(128.dp)) {
                Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween) {
                    repeat(3) { HorizontalDivider(color = colors.outlineVariant) }
                }
                Row(Modifier.fillMaxHeight()) {
                    bars.forEachIndexed { i, bar ->
                        val value = bar.millis?.let { spent(it) } ?: stringResource(R.string.usage_none)
                        // The whole column takes the touch, not only the bar
                        Box(Modifier.weight(1f).fillMaxHeight()
                            .clickable(remember { MutableInteractionSource() }, null) { choose(i) }
                            .semantics { contentDescription = "${bar.name}: $value"; selected = i == chosen }
                            .padding(horizontal = (gap / 2).dp), Alignment.BottomCenter) {
                            val part = ((bar.millis ?: 0) / (top * 60_000f)).coerceAtMost(1f)
                            if (part > 0) Box(Modifier.widthIn(max = 24.dp).fillMaxWidth().fillMaxHeight(part.coerceAtLeast(0.015f))
                                .background(colors.secondary.copy(alpha = if (chosen == null || chosen == i) 1f else 0.4f),
                                    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)))
                        }
                    }
                }
                if (mark != null) Dashes(Modifier.fillMaxWidth().align(BiasAlignment(0f, 1 - 2f * mark / top)))
            }
            Row(Modifier.padding(top = 4.dp)) {
                bars.forEach {
                    Box(Modifier.weight(1f)) {
                        // An hour labels the start of its bar; a day, its middle
                        Text(it.label.orEmpty(), Modifier.fillMaxWidth().wrapContentWidth(if (hours) Alignment.Start else Alignment.CenterHorizontally, unbounded = true), softWrap = false,
                            color = colors.onSurfaceVariant, style = small)
                    }
                }
            }
        }
        Column(Modifier.padding(start = 8.dp).height(128.dp), Arrangement.SpaceBetween) {
            listOf(top, top / 2).forEach { Text(durationText(it.toLong()), color = colors.onSurfaceVariant, style = small) }
            Text("")
        }
    }
}

@Composable
private fun Dashes(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.height(2.dp)) {
        val dash = 6.dp.toPx()
        drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash / 2)))
    }
}

@Composable
private fun MarkLegend(text: String) = Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Dashes(Modifier.width(24.dp))
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

/** The 24 hours at a glance, without values: a thin track marks the hours without use. */
@Composable
fun DayBars(hours: List<Long>) = Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(40.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) {
    val colors = MaterialTheme.colorScheme
    val top = maxOf(hours.max(), 10 * 60_000L)
    hours.forEach {
        val shape = RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
        if (it < 60_000) Box(Modifier.weight(1f).height(2.dp).background(colors.outlineVariant))
        else Box(Modifier.weight(1f).fillMaxHeight((it.toFloat() / top).coerceAtLeast(0.1f)).background(colors.secondary, shape))
    }
}

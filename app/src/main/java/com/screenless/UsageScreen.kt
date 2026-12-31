package com.screenless

import android.content.ActivityNotFoundException
import android.content.Intent
import android.icu.text.NumberFormat
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Numbers taken from the sources below; docs/specs/usage.md says where each one comes from. */
private object Research {
    const val STUDENTS = 58
    const val LIMIT = 120L
    const val BEFORE = 285L
    const val DURING = 129L
    const val DEPRESSION = 0.27
    const val INSOMNIA = 0.18
    const val STRESS = 0.16
    const val PROBLEMATIC = 0.23
    const val REVIEWED = 41
    const val ADULTS = 10_000
    const val BEFORE_BED = 30L
    const val AWAKE = 16L

    // Citations stay as published, in every language
    val SOURCES = listOf(
        "Pieh et al., BMC Medicine, 2025" to "https://doi.org/10.1186/s12916-025-03944-z",
        "Sohn et al., BMC Psychiatry, 2019" to "https://doi.org/10.1186/s12888-019-2350-x",
        "Winbush et al., PNAS, 2025" to "https://doi.org/10.1073/pnas.2427311122",
        "American Academy of Sleep Medicine" to "https://aasm.org/wp-content/uploads/2026/11/healthy-sleep-habits-AASM.pdf"
    )
}

/** What the usage screen needs to know about an app. name: null if uninstalled. category: null if it has none. */
class AppLookup(
    val name: (String) -> String?, val category: (String) -> String?, val listed: (String) -> Boolean, val open: (String) -> Unit
)

/** The whole phone. data: null while loading; allowed: Android's usage access was granted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageScreen(
    data: UsageData?, allowed: Boolean, period: Period, onPeriod: (Period) -> Unit,
    apps: AppLookup, goal: Goal?, setGoal: (Int?) -> Unit, fix: Fix, back: () -> Unit
) {
    BackHandler(onBack = back)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(topBar = { BackBar(stringResource(R.string.screen_time), back) }) { inner ->
        Column(Modifier.padding(top = inner.calculateTopPadding())) {
            val bottom = inner.calculateBottomPadding() + 16.dp
            if (!allowed) {
                Group(listOf(usageAccessRow(fix)))
                return@Column
            }
            val colors = MaterialTheme.colorScheme
            PrimaryTabRow(tab, containerColor = Color.Transparent, contentColor = colors.secondary, indicator = {
                TabRowDefaults.PrimaryIndicator(Modifier.tabIndicatorOffset(tab, matchContentSize = true), color = colors.secondary)
            }) {
                listOf(R.string.your_use, R.string.comparison).forEachIndexed { i, label ->
                    Tab(tab == i, { tab = i }, text = { Text(stringResource(label)) }, unselectedContentColor = colors.onSurfaceVariant)
                }
            }
            if (data == null) return@Column
            if (tab == 0) PhoneUsage(data, period, onPeriod, apps, goal, setGoal, bottom.value.toInt())
            else Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = bottom)) { Comparison(data) }
        }
    }
}

@Composable
private fun PhoneUsage(
    data: UsageData, period: Period, onPeriod: (Period) -> Unit, apps: AppLookup, goal: Goal?, setGoal: (Int?) -> Unit, bottom: Int
) {
    var chosen by remember(period) { mutableStateOf<Int?>(null) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val used = data.range(period.days).flatMap { data.days[it]?.apps?.keys.orEmpty() }.distinct()
        .map { it to if (period == Period.Day) data.time(it, data.today) ?: 0 else data.average(it, period.days) }
        .sortedByDescending { it.second }
    // Without use, only apps the user can open: the system also sends notifications
    val shown = used.filter { (pkg, time) -> time >= 60_000 || apps.listed(pkg) && (data.notices(pkg, period.days) ?: 0) > 0 }
        .mapNotNull { (pkg, time) -> apps.name(pkg)?.let { Triple(pkg, it, time) } }
    val categories = used.groupBy({ apps.category(it.first) }, { it.second }).mapValues { it.value.sum() / 60_000 }
        .filterValues { it > 0 }.toList().sortedByDescending { it.second }
    val mark = goal?.let { Mark(it.daily / 60_000, "${stringResource(R.string.weekly_goal)}: ${stringResource(R.string.per_day, spent(it.daily))}") }
    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottom.dp)) {
        item { UsageSummary(data, ALL, period, onPeriod, mark, chosen) { chosen = it } }
        item { DayFacts(data, period, chosen) }
        item {
            Section(stringResource(R.string.weekly_goal))
            GoalRow(data, goal) { asking = true }
        }
        if (categories.isNotEmpty()) item {
            Section(stringResource(R.string.categories))
            Column(Modifier.padding(horizontal = 16.dp)) {
                categories.forEach { (name, time) ->
                    Meter(name ?: stringResource(R.string.other_apps), time, categories.first().second, MaterialTheme.colorScheme.secondary)
                }
            }
        }
        if (shown.isNotEmpty()) item { Section(stringResource(R.string.apps)) }
        items(shown, { it.first }) { (pkg, name, time) ->
            val notices = data.notices(pkg, period.days)?.takeIf { it > 0 }
            Line(name, notices?.let { pluralStringResource(R.plurals.notifications_count, it, it) }, spent(time),
                icon = { AppIcon(pkg) }) { apps.open(pkg) }
        }
    }
    if (asking) GoalDialog(data, goal, { asking = false }) { setGoal(it); asking = false }
}

/** First and last use, longest break and notifications: of the touched day, of today, or the average. */
@Composable
private fun DayFacts(data: UsageData, period: Period, chosen: Int?) {
    val context = LocalContext.current
    val picked = chosen?.takeIf { period != Period.Day }?.let { data.range(period.days).first + it }
    val single = picked ?: data.today.takeIf { period == Period.Day }
    val days = (single?.let(::listOf) ?: data.counted(period.days)).mapNotNull { data.days[it] }
    fun average(value: (DayUsage) -> Number?) = days.mapNotNull { value(it)?.toDouble() }.ifEmpty { null }?.average()
    fun clock(minute: Double?) = minute?.let { context.clock(it.toInt()) }
    // Today's last use is always now: yesterday's says more
    val last = if (single == data.today) data.days[data.today - 1]?.last?.toDouble() else average { it.last }
    val rows = listOfNotNull(
        clock(average { it.first })?.let { GroupRow(null, stringResource(R.string.first_use),
            stringResource(R.string.first_use_note, context.clock(Usage.NIGHT_END * 60)), value = it) },
        clock(last)?.let { GroupRow(null, stringResource(if (single == data.today) R.string.last_use_yesterday else R.string.last_use), value = it) },
        average { it.away }?.let { GroupRow(null, stringResource(R.string.longest_break), value = spent(it.toLong())) },
        average { it.notices }?.let { GroupRow(null, stringResource(R.string.notifications), stringResource(R.string.notifications_note),
            value = NumberFormat.getIntegerInstance(locale()).format(it)) }
    )
    if (rows.isEmpty()) return
    Section(when {
        picked != null -> date(picked, "EEEdMMM")
        single != null -> stringResource(R.string.today)
        else -> stringResource(R.string.daily_average)
    })
    Group(rows)
}

@Composable
private fun GoalRow(data: UsageData, goal: Goal?, ask: () -> Unit) = Group(listOf(when {
    goal != null -> {
        val used = goal.used(data)
        val last = goal.lastWeek(data)?.let {
            stringResource(if (it <= goal.weekly) R.string.goal_met else R.string.goal_missed, spent(it))
        }
        GroupRow(null, stringResource(R.string.goal_progress, spent(used), spent(goal.weekly)), last, extra = {
            Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant)) {
                Box(Modifier.fillMaxWidth((used.toFloat() / goal.weekly.coerceAtLeast(1)).coerceIn(0f, 1f)).height(8.dp)
                    .background(MaterialTheme.colorScheme.secondary))
            }
        }, onClick = ask)
    }
    data.recent.size < Goal.DAYS_NEEDED -> GroupRow(null, stringResource(R.string.goal_none), stringResource(R.string.goal_wait, Goal.DAYS_NEEDED))
    else -> GroupRow(null, stringResource(R.string.goal_none), stringResource(R.string.goal_pick), onClick = ask)
}))

@Composable
private fun GoalDialog(data: UsageData, goal: Goal?, close: () -> Unit, save: (Int?) -> Unit) {
    val baseline = goal?.baseline ?: data.average(ALL, Period.Week.days)
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.weekly_goal)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Goal.OPTIONS.forEach {
                    Choice(stringResource(R.string.goal_option, percent(it / 100.0), spent(Goal.target(baseline, it))), it == goal?.percent) { save(it) }
                }
                Choice(stringResource(R.string.goal_none), goal == null) { save(null) }
                Text(stringResource(R.string.goal_note, spent(baseline)), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { LinkButton(close) { Text(stringResource(R.string.back)) } }
    )
}

@Composable
private fun Comparison(data: UsageData) {
    val context = LocalContext.current
    val days = data.recent
    if (days.isEmpty()) Note(stringResource(R.string.comparison_wait)) else {
        val average = days.map { it.total }.average().toLong() / 60_000
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(durationText(average), Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.days_counted, days.size), Modifier.padding(bottom = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            val most = maxOf(average, Research.BEFORE)
            Meter(stringResource(R.string.you), average, most, MaterialTheme.colorScheme.secondary)
            Meter(stringResource(R.string.study_before), Research.BEFORE, most, MaterialTheme.colorScheme.outline)
            Meter(stringResource(R.string.study_during), Research.DURING, most, MaterialTheme.colorScheme.outline)
        }
        Note(stringResource(R.string.study_text, Research.STUDENTS, durationText(Research.LIMIT), percent(Research.DEPRESSION),
            percent(Research.INSOMNIA), percent(Research.STRESS)))
        val year = (average * 365 / (Research.AWAKE * 60)).toInt()
        Section(stringResource(R.string.pace))
        Group(listOf(
            GroupRow(null, stringResource(R.string.pace_month), value = durationText(average * 30 / 60 * 60)),
            GroupRow(null, stringResource(R.string.pace_year), stringResource(R.string.pace_year_note, durationText(Research.AWAKE * 60)),
                value = pluralStringResource(R.plurals.days, year, year))
        ))
        Section(stringResource(R.string.daily_average))
        Group(listOf(
            GroupRow(null, stringResource(R.string.night_use), stringResource(R.string.night_note, context.clock(Usage.NIGHT_START * 60),
                context.clock(Usage.NIGHT_END * 60), durationText(Research.BEFORE_BED)), value = spent(days.map { it.night }.average().toLong())),
            GroupRow(null, stringResource(R.string.unlocks_day),
                value = NumberFormat.getIntegerInstance(locale()).format(days.map { it.unlocks }.average()))
        ))
    }
    Section(stringResource(R.string.signs))
    Group(listOf(R.string.sign_anxiety, R.string.sign_control, R.string.sign_neglect, R.string.sign_more, R.string.sign_harm)
        .map { GroupRow(null, stringResource(it)) })
    Note(stringResource(R.string.signs_note, percent(Research.PROBLEMATIC), Research.REVIEWED))
    Section(stringResource(R.string.caution))
    Note(stringResource(R.string.caution_text, NumberFormat.getIntegerInstance(locale()).format(Research.ADULTS)))
    Section(stringResource(R.string.sources))
    Group(Research.SOURCES.map { (name, link) ->
        GroupRow(null, name) {
            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) } catch (e: ActivityNotFoundException) { }
        }
    })
}

/** One bar of the comparison, with its name and value above it. */
@Composable
private fun Meter(name: String, minutes: Long, most: Long, color: Color) = Column(Modifier.padding(vertical = 8.dp)) {
    Text("$name · ${durationText(minutes)}", style = MaterialTheme.typography.bodyMedium)
    Box(Modifier.padding(top = 4.dp).fillMaxWidth((minutes.toFloat() / most).coerceIn(0.01f, 1f)).height(12.dp)
        .background(color, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)))
}

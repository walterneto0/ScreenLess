package com.screenless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Rules of one app or, when app is null, of the whole phone. next: what applies later. */
data class RuleState(
    val app: AppInfo?, val left: Long?, val dayBlock: Boolean,
    val window: Window?, val nextWindow: Window?,
    val limit: Int?, val nextLimit: Int?, val free: Boolean, val leaving: Boolean
)

interface RuleActions {
    fun window(value: Window?)
    fun limit(minutes: Int?)
    fun free(value: Boolean)
    fun blockDay()
}

private enum class Ask { Window, Limit, Day }

@Composable
private fun limitText(minutes: Int?) = minutes?.let { durationText(it.toLong()) } ?: stringResource(R.string.no_limit)

@Composable
fun AppScreen(
    state: RuleState, actions: RuleActions, usage: UsageData?, allowed: Boolean, period: Period, onPeriod: (Period) -> Unit,
    fix: Fix, back: () -> Unit
) {
    BackHandler(onBack = back)
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    val app = state.app
    val context = LocalContext.current
    Scaffold(
        topBar = { BackBar(app?.name ?: stringResource(R.string.whole_phone), back) },
        bottomBar = {
            if (app != null && !state.dayBlock) {
                Button({ ask = Ask.Day }, Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.block_day, durationText(minutesLeft(Rules.DAY)))) }
            }
        }
    ) { inner ->
        Column(Modifier.padding(inner).verticalScroll(rememberScrollState())) {
            state.left?.let {
                Text(stringResource(R.string.blocked_for, durationText(it)), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
            }
            if (app != null) {
                if (!allowed) Group(listOf(usageAccessRow(fix)))
                var chosen by remember(period) { mutableStateOf<Int?>(null) }
                val limit = state.limit?.toLong()?.let { Mark(it, "${stringResource(R.string.daily_limit)}: ${durationText(it)}") }
                usage?.let { UsageSummary(it, app.pkg, period, onPeriod, limit, chosen) { bar -> chosen = bar } }
                Section(stringResource(R.string.rules))
            }
            Line(stringResource(R.string.blocked_hours),
                if (state.nextWindow == state.window) null
                else state.nextWindow?.let { stringResource(R.string.tomorrow, context.windowText(it)) } ?: stringResource(R.string.tomorrow_none),
                state.window?.let(context::windowText) ?: stringResource(R.string.none)) { ask = Ask.Window }
            if (app == null) {
                Note(stringResource(R.string.whole_phone_note))
            } else {
                Line(stringResource(R.string.daily_limit),
                    if (state.nextLimit == state.limit) null
                    else state.nextLimit?.let { stringResource(R.string.limit_next, durationText(it.toLong())) }
                        ?: stringResource(R.string.limit_next_none),
                    limitText(state.limit)) { ask = Ask.Limit }
                SwitchLine(stringResource(R.string.include_whole_phone), when {
                    app.auto -> stringResource(R.string.always_free)
                    state.leaving -> stringResource(R.string.leaving_tomorrow)
                    else -> null
                }, !app.auto && !state.free && !state.leaving, enabled = !app.auto) { actions.free(!it) }
            }
        }
    }
    val close = { ask = null }
    when (ask) {
        Ask.Window -> WindowDialog(state, close) { actions.window(it); close() }
        Ask.Limit -> LimitDialog(state.nextLimit, close) { actions.limit(it); close() }
        Ask.Day -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.block_confirm_title, app?.name.orEmpty())) },
            text = { Text(stringResource(R.string.block_confirm_text, durationText(minutesLeft(Rules.DAY)))) },
            confirmButton = { DangerButton(stringResource(R.string.block)) { actions.blockDay(); close() } },
            dismissButton = { LinkButton(close) { Text(stringResource(R.string.back)) } }
        )
        null -> Unit
    }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit) = TextButton(
    onClick, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
) { Text(text) }

/** Start and end in one dialog, to compare both before saving. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowDialog(state: RuleState, close: () -> Unit, save: (Window?) -> Unit) {
    val context = LocalContext.current
    val initial = state.nextWindow ?: Window(22 * 60, 6 * 60)
    val start = rememberTimePickerState(initial.start / 60, initial.start % 60, true)
    val end = rememberTimePickerState(initial.end / 60, initial.end % 60, true)
    var second by rememberSaveable { mutableStateOf(false) }
    val chosen = Window(start.hour * 60 + start.minute, end.hour * 60 + end.minute)
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.blocked_hours)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp),
                Alignment.CenterHorizontally) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(stringResource(R.string.start_at, context.clock(chosen.start)),
                        stringResource(R.string.end_at, context.clock(chosen.end))).forEachIndexed { i, label ->
                        SegmentedButton(second == (i == 1), { second = i == 1 }, SegmentedButtonDefaults.itemShape(i, 2),
                            icon = {}) { Text(label) }
                    }
                }
                val time = if (second) end else start
                // In landscape the dial does not fit the dialog
                if (LocalConfiguration.current.screenHeightDp < 500) TimeInput(time) else TimePicker(time)
                Text(when {
                    chosen.start == chosen.end -> stringResource(R.string.window_invalid)
                    state.window == null -> stringResource(R.string.starts_now)
                    else -> stringResource(R.string.starts_tomorrow)
                }, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            LinkButton({ if (chosen.start != chosen.end) save(chosen) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (state.nextWindow != null) DangerButton(stringResource(R.string.remove)) { save(null) }
                LinkButton(close) { Text(stringResource(R.string.back)) }
            }
        }
    )
}

@Composable
private fun LimitDialog(current: Int?, close: () -> Unit, save: (Int?) -> Unit) = AlertDialog(
    onDismissRequest = close,
    title = { Text(stringResource(R.string.daily_limit)) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            listOf(1, 15, 30, 60, 120, null).forEach { option ->
                Choice(limitText(option), option == current) { save(option) }
            }
            Text(stringResource(R.string.limit_note), Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium)
        }
    },
    confirmButton = { LinkButton(close) { Text(stringResource(R.string.back)) } }
)

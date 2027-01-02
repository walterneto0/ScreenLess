package com.screenless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Opens the system screen where each permission is granted. */
interface Fix {
    fun accessibility()
    fun admin()
    fun popup()
    fun notices()
    fun battery()
    fun usage()
    fun restricted()
}

/** Without these, blocking fails or can be removed: they also show on the home screen. */
val Missing.essential get() = accessibility || admin || popup

/** What blocks or protects less while missing. */
@Composable
private fun essentialRows(missing: Missing, fix: Fix) = listOfNotNull(
    // Before accessibility: without it, Android refuses to turn that on
    if (missing.restricted) GroupRow(R.drawable.ic_admin, stringResource(R.string.restricted),
        stringResource(R.string.restricted_note), warns = true, onClick = fix::restricted) else null,
    if (missing.accessibility) GroupRow(R.drawable.ic_accessibility, stringResource(R.string.accessibility),
        stringResource(if (missing.stopped) R.string.accessibility_stopped else R.string.accessibility_note), warns = true, onClick = fix::accessibility) else null,
    if (missing.admin) GroupRow(R.drawable.ic_admin, stringResource(R.string.admin),
        stringResource(R.string.admin_note), warns = true, onClick = fix::admin) else null,
    if (missing.popup) GroupRow(R.drawable.ic_popup, stringResource(R.string.popup),
        stringResource(R.string.popup_note), warns = true, onClick = fix::popup) else null
)

/** On the home screen. */
@Composable
fun Essentials(missing: Missing, bank: String?, fix: Fix, openSetup: () -> Unit) =
    Group(essentialRows(missing, fix) + listOfNotNull(bank?.let { bankRow(it, missing, fix, openSetup) }))

/** A bank closed by itself: the option that prevents it. */
@Composable
private fun bankRow(bank: String, missing: Missing, fix: Fix, openSetup: () -> Unit) = GroupRow(
    if (missing.restart) R.drawable.ic_restart else R.drawable.ic_usage,
    stringResource(if (missing.restart) R.string.restart else R.string.usage_access),
    stringResource(R.string.bank_closed_note, bank), warns = true, onClick = if (missing.restart) openSetup else fix::usage)

@Composable
private fun setupRows(missing: Missing, fix: Fix, openSetup: () -> Unit) = essentialRows(missing, fix) + listOfNotNull(
    if (missing.notices) GroupRow(R.drawable.ic_notices, stringResource(R.string.notices),
        stringResource(R.string.notices_note), warns = true, onClick = fix::notices) else null,
    if (missing.battery) GroupRow(R.drawable.ic_battery, stringResource(R.string.battery),
        stringResource(R.string.battery_note), warns = true, onClick = fix::battery) else null,
    if (missing.usage) usageAccessRow(fix) else null,
    if (missing.restart) GroupRow(R.drawable.ic_restart, stringResource(R.string.restart),
        stringResource(R.string.restart_note), warns = true, onClick = openSetup) else null
)

@Composable
private fun exitRows(phase: ExitPhase, ask: () -> Unit, cancel: () -> Unit, uninstall: () -> Unit) = listOfNotNull(
    when (phase) {
        ExitPhase.None -> GroupRow(R.drawable.ic_delete, stringResource(R.string.uninstall_ask),
            stringResource(R.string.uninstall_ask_note, durationText(minutesLeft(Rules.DAY))), onClick = ask)
        is ExitPhase.Waiting -> GroupRow(R.drawable.ic_delete,
            stringResource(R.string.uninstall_waiting, durationText(minutesLeft(phase.left))),
            stringResource(R.string.uninstall_waiting_note, durationText(minutesLeft(Rules.EXIT_WINDOW))))
        is ExitPhase.Open -> GroupRow(R.drawable.ic_delete, stringResource(R.string.uninstall_now),
            stringResource(R.string.uninstall_now_note, durationText(minutesLeft(phase.left))),
            danger = true, onClick = uninstall)
    },
    if (phase == ExitPhase.None) null
    else GroupRow(R.drawable.ic_close, stringResource(R.string.uninstall_cancel), onClick = cancel)
)

/** Tapping starts the update or, without one, checks again. */
@Composable
private fun versionRow(update: UpdateState, checking: Boolean, onClick: () -> Unit) = GroupRow(
    R.drawable.ic_update, stringResource(R.string.version, update.current), when {
        checking -> stringResource(R.string.update_checking)
        update.available != null -> stringResource(R.string.update_available, update.available)
        update.failed -> stringResource(R.string.update_failed)
        else -> stringResource(R.string.update_none)
    }, warns = update.available != null, onClick = onClick
)

/** Asks, then follows the update to the end. hide: the update goes on without the dialog. */
@Composable
fun UpdateDialog(update: UpdateState, step: UpdateStep, later: () -> Unit, start: () -> Unit, allow: () -> Unit, hide: () -> Unit) {
    val working = step is UpdateStep.Downloading || step == UpdateStep.Installing
    val leave = if (working) hide else later
    AlertDialog(
        onDismissRequest = leave,
        title = { Text(stringResource(R.string.update_available, update.available.orEmpty())) },
        text = {
            Column {
                Text(when (step) {
                    UpdateStep.Idle -> stringResource(R.string.update_text, update.current)
                    UpdateStep.NeedsPermission -> stringResource(R.string.update_permission)
                    is UpdateStep.Downloading -> stringResource(R.string.update_downloading, percent(step.done.toDouble()))
                    UpdateStep.Installing -> stringResource(R.string.update_installing)
                    UpdateStep.Failed -> stringResource(R.string.update_error)
                })
                if (working) {
                    val bar = Modifier.padding(top = 16.dp).fillMaxWidth()
                    val color = MaterialTheme.colorScheme.secondary
                    val track = MaterialTheme.colorScheme.outlineVariant
                    if (step is UpdateStep.Downloading) LinearProgressIndicator({ step.done }, bar, color, track)
                    else LinearProgressIndicator(bar, color, track)
                }
            }
        },
        confirmButton = {
            when {
                working -> LinkButton(hide) { Text(stringResource(R.string.back)) }
                step == UpdateStep.NeedsPermission -> LinkButton(allow) { Text(stringResource(R.string.allow)) }
                else -> LinkButton(start) { Text(stringResource(R.string.update)) }
            }
        },
        dismissButton = if (working) null else { { LinkButton(later) { Text(stringResource(R.string.update_later)) } } }
    )
}

/** missing: null during the first setup, which already asks for it. */
@Composable
fun SettingsScreen(
    missing: Missing?, phase: ExitPhase, fix: Fix, language: String?, openLanguage: () -> Unit, openSetup: () -> Unit,
    openSite: () -> Unit, update: UpdateState, checking: Boolean, onVersion: () -> Unit,
    ask: () -> Unit, cancel: () -> Unit, uninstall: () -> Unit, back: () -> Unit
) {
    BackHandler(onBack = back)
    Scaffold(topBar = { BackBar(stringResource(R.string.settings), back) }) { inner ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(inner).padding(bottom = 16.dp)) {
            val setup = missing?.let { setupRows(it, fix, openSetup) }.orEmpty()
            if (setup.isNotEmpty()) {
                Section(stringResource(R.string.needs_setup))
                Group(setup)
                Spacer(Modifier.height(16.dp))
            }
            Group(listOf(GroupRow(R.drawable.ic_language, stringResource(R.string.language),
                LANGUAGES.toMap()[language] ?: stringResource(R.string.language_system), onClick = openLanguage),
                versionRow(update, checking, onVersion),
                GroupRow(R.drawable.ic_web, stringResource(R.string.website), "screenless-app.github.io", onClick = openSite)))
            Section(stringResource(R.string.uninstall))
            Group(exitRows(phase, ask, cancel, uninstall))
        }
    }
}

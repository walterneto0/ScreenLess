package com.screenless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Opens the system screen where each permission is granted. */
interface Fix {
    fun accessibility()
    fun admin()
    fun popup()
    fun notices()
    fun battery()
    fun usage()
}

/** Without these, blocking fails or can be removed: they also show on the home screen. */
val Missing.essential get() = accessibility || admin || popup

/** What blocks or protects less while missing. */
@Composable
private fun essentialRows(missing: Missing, fix: Fix) = listOfNotNull(
    if (missing.accessibility) GroupRow(R.drawable.ic_accessibility, stringResource(R.string.accessibility),
        stringResource(R.string.accessibility_note), warns = true, onClick = fix::accessibility) else null,
    if (missing.admin) GroupRow(R.drawable.ic_admin, stringResource(R.string.admin),
        stringResource(R.string.admin_note), warns = true, onClick = fix::admin) else null,
    if (missing.popup) GroupRow(R.drawable.ic_popup, stringResource(R.string.popup),
        stringResource(R.string.popup_note), warns = true, onClick = fix::popup) else null
)

/** On the home screen, in the same flat style as its other rows. */
@Composable
fun EssentialLines(missing: Missing, fix: Fix) = Column {
    essentialRows(missing, fix).forEach {
        Line(it.title, it.detail, titleColor = MaterialTheme.colorScheme.tertiary, onClick = it.onClick)
    }
}

@Composable
private fun setupRows(missing: Missing, fix: Fix) = essentialRows(missing, fix) + listOfNotNull(
    if (missing.notices) GroupRow(R.drawable.ic_notices, stringResource(R.string.notices),
        stringResource(R.string.notices_note), warns = true, onClick = fix::notices) else null,
    if (missing.battery) GroupRow(R.drawable.ic_battery, stringResource(R.string.battery),
        stringResource(R.string.battery_note), warns = true, onClick = fix::battery) else null,
    if (missing.usage) usageAccessRow(fix) else null,
    if (missing.restart) GroupRow(R.drawable.ic_restart, stringResource(R.string.restart),
        stringResource(R.string.restart_note), warns = true, extra = { Command() }) else null
)

@Composable
private fun Command() = SelectionContainer(Modifier.padding(top = 8.dp)) {
    Text("adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS",
        color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace,
        style = MaterialTheme.typography.bodySmall)
}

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

@Composable
fun SettingsScreen(
    missing: Missing, phase: ExitPhase, fix: Fix, language: String?, openLanguage: () -> Unit,
    ask: () -> Unit, cancel: () -> Unit, uninstall: () -> Unit, back: () -> Unit
) {
    BackHandler(onBack = back)
    Scaffold(topBar = { BackBar(stringResource(R.string.settings), back) }) { inner ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(inner).padding(bottom = 16.dp)) {
            val setup = setupRows(missing, fix)
            if (setup.isNotEmpty()) {
                Section(stringResource(R.string.needs_setup))
                Group(setup)
                Spacer(Modifier.height(16.dp))
            }
            Group(listOf(GroupRow(R.drawable.ic_language, stringResource(R.string.language),
                LANGUAGES.toMap()[language] ?: stringResource(R.string.language_system), onClick = openLanguage)))
            Section(stringResource(R.string.uninstall))
            Group(exitRows(phase, ask, cancel, uninstall))
        }
    }
}

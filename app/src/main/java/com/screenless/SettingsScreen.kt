package com.screenless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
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
}

/** Without these, blocking fails or can be removed: they also show on the home screen. */
val Missing.essential get() = accessibility || admin || popup

@Composable
fun EssentialLines(missing: Missing, fix: Fix) = Column {
    val color = MaterialTheme.colorScheme.tertiary
    if (missing.accessibility) Line(stringResource(R.string.accessibility), stringResource(R.string.accessibility_note),
        titleColor = color, onClick = fix::accessibility)
    if (missing.admin) Line(stringResource(R.string.admin), stringResource(R.string.admin_note),
        titleColor = color, onClick = fix::admin)
    if (missing.popup) Line(stringResource(R.string.popup), stringResource(R.string.popup_note),
        titleColor = color, onClick = fix::popup)
}

@Composable
fun SettingsScreen(
    missing: Missing, phase: ExitPhase, fix: Fix, language: String?, openLanguage: () -> Unit,
    ask: () -> Unit, cancel: () -> Unit, uninstall: () -> Unit, back: () -> Unit
) {
    BackHandler(onBack = back)
    val color = MaterialTheme.colorScheme.tertiary
    Scaffold(topBar = { BackBar(stringResource(R.string.settings), back) }) { inner ->
        Column(Modifier.padding(inner).verticalScroll(rememberScrollState())) {
            if (missing.essential || missing.notices || missing.battery || missing.restart) {
                Section(stringResource(R.string.needs_setup))
                EssentialLines(missing, fix)
                if (missing.notices) Line(stringResource(R.string.notices), stringResource(R.string.notices_note),
                    titleColor = color, onClick = fix::notices)
                if (missing.battery) Line(stringResource(R.string.battery), stringResource(R.string.battery_note),
                    titleColor = color, onClick = fix::battery)
                if (missing.restart) {
                    Line(stringResource(R.string.restart), stringResource(R.string.restart_note),
                        titleColor = color)
                    SelectionContainer(Modifier.padding(horizontal = 16.dp)) {
                        Text("adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS",
                            fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Section(stringResource(R.string.language))
            Line(LANGUAGES.toMap()[language] ?: stringResource(R.string.language_system), onClick = openLanguage)
            Section(stringResource(R.string.uninstall))
            when (phase) {
                ExitPhase.None -> Line(stringResource(R.string.uninstall_ask), stringResource(R.string.uninstall_ask_note, durationText(minutesLeft(Rules.DAY))),
                    onClick = ask)
                is ExitPhase.Waiting -> Line(stringResource(R.string.uninstall_waiting, durationText(minutesLeft(phase.left))),
                    stringResource(R.string.uninstall_waiting_note, durationText(minutesLeft(Rules.EXIT_WINDOW))))
                is ExitPhase.Open -> Line(stringResource(R.string.uninstall_now),
                    stringResource(R.string.uninstall_now_note, durationText(minutesLeft(phase.left))),
                    titleColor = MaterialTheme.colorScheme.error, onClick = uninstall)
            }
            if (phase != ExitPhase.None) Line(stringResource(R.string.uninstall_cancel), onClick = cancel)
        }
    }
}

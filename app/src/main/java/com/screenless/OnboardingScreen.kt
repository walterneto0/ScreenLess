package com.screenless

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay

/** What the steps do. The shortcuts to Settings are the same ones the app uses later. */
interface Granting : Fix {
    fun askBattery()
    fun confirmPopup()
    fun turnOnAccessibility()
    fun start()
    fun finish()
}

/** started: the welcome was read. progress: null when everything was granted. restricted: Android may refuse this step. */
data class OnboardingState(val started: Boolean, val progress: Progress?, val missing: Missing, val popupUnknown: Boolean, val setup: SetupState,
    val restricted: RestrictedOption?)

/** First use: one permission per screen. Settings stays reachable for the language and to uninstall. */
@Composable
fun OnboardingScreen(state: OnboardingState, granting: Granting, openSettings: () -> Unit) {
    var part by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val progress = state.progress.takeIf { state.started }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                if (progress != null) {
                    val inner = part?.takeIf { progress.grant == Grant.Restart }
                    val label = stringResource(R.string.step_of, progress.position, progress.total) + (inner?.let { " · ${it.first}/${it.second}" } ?: "")
                    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                    Segments(progress.position, progress.total, Modifier.padding(top = 8.dp).fillMaxWidth().semantics { stateDescription = label })
                }
            }
            Action(R.drawable.ic_settings, stringResource(R.string.settings), openSettings)
        }
        // The restart step turns its own pages
        Turn(if (!state.started) null else progress?.grant ?: Unit) { shown ->
            when (shown) {
                null -> Welcome(granting::start)
                Grant.Restart -> RestartSteps(state.setup) { now, total -> LaunchedEffect(now, total) { part = now to total } }
                is Grant -> GrantPage(shown, state, granting)
                else -> Finished(state.setup, granting::finish)
            }
        }
    }
}

@Composable
private fun Welcome(start: () -> Unit) = StepPage(stringResource(R.string.welcome_title), stringResource(R.string.welcome_text),
    stringResource(R.string.start), start, mascot = true) {
    Point(stringResource(R.string.welcome_private), stringResource(R.string.service_description))
    Point(stringResource(R.string.welcome_time), stringResource(R.string.welcome_time_text))
}

@Composable
private fun Finished(setup: SetupState, finish: () -> Unit) {
    val context = LocalContext.current
    StepPage(stringResource(R.string.finished_title), stringResource(R.string.finished_text), stringResource(R.string.finished_action), finish,
        stringResource(R.string.open_settings).takeIf { setup.developer },
        { context.openPage(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) }, mascot = true) {
        if (setup.developer) Point(setup.developerName, stringResource(R.string.setup_after, setup.developerName))
    }
}

@Composable
private fun GrantPage(grant: Grant, state: OnboardingState, granting: Granting) {
    val app = LocalContext.current.packageName
    val settings = stringResource(R.string.open_settings)
    val allow = stringResource(R.string.allow)
    when (grant) {
        Grant.Notices -> {
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (!it) granting.notices() }
            StepPage(stringResource(R.string.notices_title), stringResource(R.string.notices_text), allow,
                { if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else granting.notices() }) {
                Preview(stringResource(R.string.off_title), stringResource(R.string.off_text))
            }
        }
        Grant.Battery -> StepPage(stringResource(R.string.battery_title), stringResource(R.string.battery_text), allow, granting::askBattery,
            settings, granting::battery)
        Grant.Usage -> MayRefuse(state.restricted, granting::usage, granting::restricted) { open ->
            StepPage(stringResource(R.string.usage_title), stringResource(R.string.usage_text), settings, open) {
                Sketch("ScreenLess", SketchEnd.Switch, app)
                if (state.restricted != null) Quiet(stringResource(R.string.restricted_hint))
            }
        }
        Grant.Popup -> StepPage(stringResource(R.string.popup_title), stringResource(R.string.popup_note), settings, granting::popup,
            stringResource(R.string.already_on).takeIf { state.popupUnknown }, granting::confirmPopup)
        Grant.Restart -> Unit
        Grant.Accessibility -> MayRefuse(state.restricted, granting::accessibility, granting::restricted) { open ->
            // Android normally answers in a moment: only then offers the long way
            var tried by remember { mutableStateOf(false) }
            var failed by remember { mutableStateOf(false) }
            if (tried) LaunchedEffect(Unit) { delay(5_000); failed = true }
            StepPage(stringResource(R.string.accessibility_title), stringResource(R.string.accessibility_text), stringResource(R.string.turn_on),
                { tried = true; granting.turnOnAccessibility() }, settings.takeIf { failed }, open,
                warning = if (failed) stringResource(R.string.accessibility_failed) else null) {
                Preview(stringResource(R.string.app_blocked, stringResource(R.string.example_app)), stringResource(R.string.remaining), durationText(24 * 60))
            }
        }
        Grant.Admin -> MayRefuse(state.restricted, granting::admin, granting::restricted) { open ->
            StepPage(stringResource(R.string.admin_title), stringResource(R.string.admin_text, durationText(24 * 60)), settings, open)
        }
    }
}

private enum class Away { No, Permission, AppInfo }

/**
 * Coming back from Settings without the permission: Android may have refused it, and it does not tell the app. Shows how to
 * allow it; coming back from there, the permission again.
 */
@Composable
private fun MayRefuse(option: RestrictedOption?, grant: () -> Unit, appInfo: () -> Unit, page: @Composable (open: () -> Unit) -> Unit) {
    var away by rememberSaveable { mutableStateOf(Away.No) }
    var help by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (away != Away.No) help = away == Away.Permission
        away = Away.No
        onPauseOrDispose { }
    }
    val open = { away = Away.Permission; grant() }
    Turn(option.takeIf { help }) { shown ->
        if (shown == null) page(open)
        else StepPage(stringResource(R.string.restricted_title), stringResource(R.string.restricted_why), stringResource(R.string.restricted_open),
            { away = Away.AppInfo; appInfo() }, stringResource(R.string.try_again), open) {
            Text(stringResource(if (shown.menu) R.string.restricted_menu else R.string.restricted_row, shown.name),
                Modifier.padding(bottom = 16.dp), style = MaterialTheme.typography.titleMedium)
            if (shown.menu) MenuSketch(shown.name) else Sketch(shown.name, SketchEnd.Switch)
            Quiet(stringResource(R.string.restricted_missing))
        }
    }
}

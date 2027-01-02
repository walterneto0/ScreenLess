package com.screenless

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Names are the ones this phone shows in Settings. securityOption: only Xiaomi has it. */
data class SetupState(
    val ready: Boolean, val developer: Boolean, val wireless: Boolean, val wifi: Wifi?,
    val developerName: String, val buildName: String, val wirelessName: String, val codeName: String, val securityOption: String?
) {
    companion object {
        private var names: Pair<Any, List<String>>? = null

        fun read(context: Context): SetupState {
            val phone = Languages(context).phone()
            // Opening another app's texts is slow, and this runs every 2 s
            val labels = names?.takeIf { it.first == phone }?.second ?: SystemScreens(context).run {
                listOf(settingsLabel("Developer options", "development_settings_title"),
                    settingsLabel("Build number", *(if (xiaomi()) arrayOf("os_version", "device_miui_version") else emptyArray()), "build_number"),
                    settingsLabel("Wireless debugging", "enable_adb_wireless", "adb_wireless_settings"),
                    settingsLabel("Pair device with pairing code", "adb_pair_method_code_title"),
                    settingsLabel("", "usb_adb_input"))
            }.also { names = phone to it }
            return SetupState(Keeper(context).canRestart(),
                Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1,
                DebugReminder(context).on(), WifiReader(context).now(),
                labels[0], labels[1], labels[2], labels[3], labels[4].takeIf { it.isNotEmpty() && xiaomi() })
        }

        private fun xiaomi() = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)
    }
}

/** Opened later, when the permission was lost. In the first setup, RestartSteps is one of the steps. */
@Composable
fun SetupScreen(state: SetupState, back: () -> Unit) {
    BackHandler(onBack = back)
    Scaffold(topBar = { BackBar(stringResource(R.string.restart), back) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            if (state.ready) StepPage(stringResource(R.string.setup_done), stringResource(R.string.setup_after, state.developerName),
                stringResource(R.string.back), back)
            else RestartSteps(state) { _, _ -> }
        }
    }
}

/** One thing to do at a time, moving on by itself as the phone changes. part: tells which of the parts is showing. */
@Composable
fun RestartSteps(state: SetupState, part: @Composable (Int, Int) -> Unit) {
    val context = LocalContext.current
    val progress = RestartProgress
    val settings = stringResource(R.string.open_settings)
    val wireless = state.wirelessName
    fun trust(home: Boolean) { state.wifi?.let { progress.trust = Trust(it.id, home) } }
    val openWireless = {
        DebugReminder(context).began()
        PhoneSetup.start(context)
        context.startActivity(wirelessPage())
    }
    val shown = Restart.step(progress.read, progress.started, state.wifi, progress.trust, state.developer, state.securityOption != null && !progress.security, state.wireless)
    val total = if (state.securityOption == null) 4 else 5
    when (shown) {
        RestartStep.Why, RestartStep.How -> Unit
        RestartStep.Connect, RestartStep.Open, RestartStep.Ask, RestartStep.Public -> part(1, total)
        RestartStep.Developer -> part(2, total)
        RestartStep.Security -> part(3, total)
        RestartStep.Wireless -> part(total - 1, total)
        RestartStep.Pair -> part(total, total)
    }
    Turn(shown) { step ->
        when (step) {
            RestartStep.Why -> StepPage(stringResource(R.string.why_title), stringResource(R.string.why_text),
                stringResource(R.string.next), { progress.read = true }) {
                BankCycle()
                Quiet(stringResource(R.string.why_also))
            }
            RestartStep.How -> How(state, { progress.read = false }) { progress.started = true }
            RestartStep.Connect -> StepPage(stringResource(R.string.wifi_connect_title), stringResource(R.string.wifi_connect_text),
                stringResource(R.string.wifi_choose), { context.openPage(Settings.ACTION_WIFI_SETTINGS) })
            RestartStep.Open -> StepPage(stringResource(R.string.wifi_public_title), stringResource(R.string.wifi_open_text),
                stringResource(R.string.wifi_choose), { context.openPage(Settings.ACTION_WIFI_SETTINGS) })
            RestartStep.Ask -> StepPage(stringResource(R.string.wifi_ask_title), stringResource(R.string.wifi_ask_text, wireless),
                stringResource(R.string.wifi_home), { trust(true) }, stringResource(R.string.wifi_public), { trust(false) }, even = true)
            RestartStep.Public -> StepPage(stringResource(R.string.wifi_public_title), stringResource(R.string.wifi_public_text),
                stringResource(R.string.wifi_choose), { context.openPage(Settings.ACTION_WIFI_SETTINGS) },
                stringResource(R.string.back), { progress.trust = null })
            RestartStep.Developer -> StepPage(stringResource(R.string.developer_title), stringResource(R.string.developer_text, state.buildName),
                settings, { context.openPage(Settings.ACTION_DEVICE_INFO_SETTINGS) }) { Sketch(state.buildName, SketchEnd.Taps) }
            RestartStep.Security -> StepPage(stringResource(R.string.security_title), stringResource(R.string.security_text, state.securityOption.orEmpty()),
                settings, { context.openPage(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
                stringResource(R.string.already_on), { progress.security = true }) { Sketch(state.securityOption.orEmpty(), SketchEnd.Switch) }
            RestartStep.Wireless -> StepPage(stringResource(R.string.wireless_title, wireless), stringResource(R.string.wireless_text),
                settings, openWireless) { Sketch(wireless, SketchEnd.Switch) }
            RestartStep.Pair -> Pair(state, settings, openWireless)
        }
    }
}

/** What the person will do, named as the next screens are, and what it does and does not allow. */
@Composable
private fun How(state: SetupState, back: () -> Unit, start: () -> Unit) {
    BackHandler(onBack = back)
    StepPage(stringResource(R.string.how_title), stringResource(R.string.how_text), stringResource(R.string.start), start,
        stringResource(R.string.back), back) {
        Numbered(listOfNotNull(stringResource(R.string.wifi_ask_title), stringResource(R.string.developer_title),
            state.securityOption?.let { stringResource(R.string.security_title) },
            stringResource(R.string.wireless_title, state.wirelessName), stringResource(R.string.setup_type)))
        Checks(stringResource(R.string.why_safe), listOf(stringResource(R.string.safe_self), stringResource(R.string.safe_only),
            stringResource(R.string.safe_bank), stringResource(R.string.safe_off, state.wirelessName)))
        More(stringResource(R.string.setup_computer)) {
            Text(stringResource(R.string.setup_command), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            SelectionContainer(Modifier.padding(top = 8.dp)) {
                Text("adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS",
                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Pair(state: SetupState, settings: String, open: () -> Unit) {
    val context = LocalContext.current
    val step = PhoneSetup.step
    if (step == SetupStep.Working) {
        StepPage(stringResource(R.string.setup_working), stringResource(R.string.setup_working_text)) {
            LinearProgressIndicator(Modifier.padding(top = 8.dp), MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.outlineVariant)
        }
        return
    }
    val refused = step == SetupStep.Refused
    StepPage(stringResource(R.string.setup_type), stringResource(R.string.pair_text, state.wirelessName, state.codeName),
        if (refused) stringResource(R.string.try_again) else settings, if (refused) { { PhoneSetup.retry(context) } } else open,
        settings.takeIf { refused }, { context.openPage(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
        warning = when (step) {
            SetupStep.Wrong -> stringResource(R.string.setup_wrong, state.codeName)
            SetupStep.Refused -> stringResource(R.string.setup_refused, state.securityOption ?: state.developerName)
            else -> null
        }) { Sketch(state.codeName, SketchEnd.Code) }
}

fun Context.openPage(page: String) = try {
    startActivity(Intent(page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
} catch (e: ActivityNotFoundException) {
    startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Developer options, scrolled to wireless debugging where Settings supports that. */
fun wirelessPage(): Intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    .putExtra(HIGHLIGHT, WIRELESS).putExtra(":settings:show_fragment_args", Bundle().apply { putString(HIGHLIGHT, WIRELESS) })

private const val HIGHLIGHT = ":settings:fragment_args_key"
private const val WIRELESS = "toggle_adb_wireless"

package com.screenless

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Names are the ones this phone shows in Settings. securityOption: only Xiaomi has it. */
data class SetupState(
    val ready: Boolean, val notices: Boolean, val developer: Boolean,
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
            val missing = Permissions(context).missing()
            return SetupState(!missing.restart, !missing.notices,
                Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1,
                labels[0], labels[1], labels[2], labels[3], labels[4].takeIf { it.isNotEmpty() && xiaomi() })
        }

        private fun xiaomi() = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)
    }
}

/** Only the next thing to do is a button. */
@Composable
fun SetupScreen(state: SetupState, back: () -> Unit) {
    BackHandler(onBack = back)
    val context = LocalContext.current
    val allow = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (!it) Permissions(context).openNoticeSettings()
    }
    val step = PhoneSetup.step
    Scaffold(topBar = { BackBar(stringResource(R.string.restart), back) }) { inner ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(inner).padding(bottom = 16.dp)) {
            if (state.ready) {
                Group(listOf(GroupRow(R.drawable.ic_restart, stringResource(R.string.setup_done), stringResource(R.string.setup_after, state.developerName))))
                return@Column
            }
            Note(stringResource(R.string.setup_intro, state.wirelessName))
            Group(listOfNotNull(
                if (!state.notices) GroupRow(R.drawable.ic_notices, stringResource(R.string.notices), stringResource(R.string.setup_notices), warns = true) {
                    if (Build.VERSION.SDK_INT >= 33) allow.launch(Manifest.permission.POST_NOTIFICATIONS) else Permissions(context).openNoticeSettings()
                } else null,
                if (!state.developer) GroupRow(R.drawable.ic_phone, state.developerName, stringResource(R.string.setup_developer, state.buildName), warns = true) {
                    open(context, Settings.ACTION_DEVICE_INFO_SETTINGS, null)
                } else null,
                state.securityOption?.takeIf { state.developer }?.let {
                    GroupRow(R.drawable.ic_admin, it, stringResource(R.string.setup_security), warns = step == SetupStep.Refused) {
                        open(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, null)
                    }
                },
                if (state.developer && state.notices) GroupRow(R.drawable.ic_restart, state.wirelessName,
                    stringResource(R.string.setup_pair, state.wirelessName, state.codeName), warns = step != SetupStep.Refused) {
                    PhoneSetup.start(context)
                    open(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "toggle_adb_wireless")
                } else null
            ))
            if (step != SetupStep.Idle) Group(listOf(GroupRow(R.drawable.ic_notices, stringResource(step.text),
                warns = step == SetupStep.Wrong || step == SetupStep.Refused,
                onClick = if (step == SetupStep.Refused) { { PhoneSetup.retry(context) } } else null)))
            Section(stringResource(R.string.setup_computer))
            Note(stringResource(R.string.setup_command))
            SelectionContainer(Modifier.padding(horizontal = 16.dp)) {
                Text("adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS",
                    color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** highlight: the row Settings scrolls to, where it supports that. */
private fun open(context: Context, page: String, highlight: String?) = try {
    context.startActivity(Intent(page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply {
        if (highlight != null) {
            putExtra(":settings:fragment_args_key", highlight)
            putExtra(":settings:show_fragment_args", Bundle().apply { putString(":settings:fragment_args_key", highlight) })
        }
    })
} catch (e: ActivityNotFoundException) {
    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

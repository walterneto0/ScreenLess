package com.screenless

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = BlockStore(this)
        val policy = Policy(this)
        val permissions = Permissions(this)
        val exit = Exit(this)
        setContent {
            MaterialTheme {
                var blocks by remember { mutableStateOf(store.active()) }
                var missing by remember { mutableStateOf(permissions.missing()) }
                var phase by remember { mutableStateOf(exit.phase()) }
                var left by remember { mutableStateOf(store.left()) }
                val apps by produceState(emptyList<Pair<String, String>>()) {
                    value = withContext(Dispatchers.Default) { policy.apps() }
                }
                var chosen by remember { mutableStateOf<Pair<String, String>?>(null) }
                LaunchedEffect(Unit) {
                    while (true) {
                        blocks = store.active()
                        left = store.left()
                        missing = permissions.missing()
                        phase = exit.phase()
                        delay(2_000)
                    }
                }
                val blocked = blocks.associateBy { it.pkg }
                LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
                    item {
                        Text("ScreenLess", style = MaterialTheme.typography.headlineMedium)
                        if (missing.accessibility) {
                            Button(onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                                Text("Ativar acessibilidade")
                            }
                        }
                        if (missing.admin) Button(onClick = { askAdmin() }) { Text("Ativar administrador") }
                        if (missing.popup) {
                            Button(onClick = { permissions.openPopupSettings() }) { Text("Permitir tela de bloqueio") }
                            Text("Ative \"Abrir novas janelas enquanto executa em segundo plano\".")
                        }
                        if (missing.notices) {
                            Button(onClick = { permissions.openNoticeSettings() }) { Text("Permitir avisos") }
                        }
                        if (missing.restart) {
                            Text("Para religar sozinho, rode uma vez no computador: " +
                                "adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS")
                        }
                        Button(onClick = {
                            startActivity(Intent(this@MainActivity, ScheduleActivity::class.java))
                        }) { Text("Horários") }
                        Text("Bloqueados", style = MaterialTheme.typography.titleLarge)
                        if (blocks.isEmpty()) Text("Nenhum app bloqueado.")
                        Text("Desbloqueios restantes hoje: $left")
                    }
                    items(blocks) { b ->
                        val minutes = (Rules.remaining(b, store.now()) + 59_999) / 60_000
                        val name = apps.firstOrNull { it.first == b.pkg }?.second ?: b.pkg
                        Text("$name: faltam ${minutes / 60} h ${minutes % 60} min", Modifier.padding(vertical = 8.dp))
                    }
                    item {
                        ExitSection(phase,
                            ask = { askExit { exit.ask(); phase = exit.phase() } },
                            cancel = { exit.cancel(); phase = exit.phase() },
                            confirm = { uninstall(exit) })
                    }
                    item {
                        Text("Toque para bloquear por 24 h", style = MaterialTheme.typography.titleLarge)
                    }
                    items(apps.filter { it.first !in blocked }, key = { it.first }) { app ->
                        Text(app.second, Modifier.fillMaxWidth().clickable { chosen = app }.padding(vertical = 14.dp))
                    }
                }
                chosen?.let { app ->
                    AlertDialog(
                        onDismissRequest = { chosen = null },
                        title = { Text("Bloquear ${app.second}?") },
                        text = { Text("Por 24 horas, sem cancelamento pelo app.") },
                        confirmButton = {
                            TextButton(onClick = {
                                store.start(app.first)
                                blocks = store.active()
                                chosen = null
                            }) { Text("Bloquear") }
                        },
                        dismissButton = { TextButton(onClick = { chosen = null }) { Text("Voltar") } }
                    )
                }
            }
        }
    }

    @Composable
    private fun ExitSection(phase: ExitPhase, ask: () -> Unit, cancel: () -> Unit, confirm: () -> Unit) {
        fun time(ms: Long) = ((ms + 59_999) / 60_000).let { "${it / 60} h ${it % 60} min" }
        Text("Desinstalar", style = MaterialTheme.typography.titleLarge)
        when (phase) {
            ExitPhase.None -> {
                Text("O pedido leva 24 horas; os bloqueios continuam valendo.")
                TextButton(onClick = ask) { Text("Pedir desinstalação") }
            }
            is ExitPhase.Waiting -> Text("Liberada em ${time(phase.left)}, por 1 hora.")
            is ExitPhase.Open -> {
                Text("Confirme em até ${time(phase.left)}.")
                Button(onClick = confirm) { Text("Desinstalar agora") }
            }
        }
        if (phase != ExitPhase.None) TextButton(onClick = cancel) { Text("Cancelar pedido") }
    }

    private fun askExit(done: () -> Unit) =
        if (hasPassword()) askPassword("Pedir desinstalação", done) else done()

    /** A remoção do administrador é assíncrona: espera até 5 s antes de abrir a desinstalação. */
    private fun uninstall(exit: Exit) {
        if (!exit.confirm()) return
        lifecycleScope.launch {
            repeat(25) { if (exit.adminActive()) delay(200) }
            startActivity(exit.uninstallIntent())
        }
    }

    private fun askAdmin() {
        startActivity(
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                ComponentName(this, AdminReceiver::class.java)
            )
        )
    }
}

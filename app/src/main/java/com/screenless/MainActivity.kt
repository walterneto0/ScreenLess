package com.screenless

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = BlockStore(this)
        val apps = launchableApps()
        setContent {
            MaterialTheme {
                var blocks by remember { mutableStateOf(store.active()) }
                var left by remember { mutableStateOf(store.left()) }
                var chosen by remember { mutableStateOf<Pair<String, String>?>(null) }
                LaunchedEffect(Unit) {
                    while (true) { blocks = store.active(); left = store.left(); delay(2_000) }
                }
                val blocked = blocks.associateBy { it.pkg }
                LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
                    item {
                        Text("ScreenLess", style = MaterialTheme.typography.headlineMedium)
                        Button(onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                            Text("Ativar acessibilidade")
                        }
                        Button(onClick = { askAdmin() }) { Text("Ativar administrador") }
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
                        Text("Toque para bloquear por 24 h", style = MaterialTheme.typography.titleLarge)
                    }
                    items(apps.filter { it.first !in blocked }) { app ->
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

    /** Pares (pacote, nome), sem telefone, Configurações, telas iniciais e o próprio app. */
    private fun launchableApps(): List<Pair<String, String>> {
        fun query(category: String) =
            packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
        val excluded = query(Intent.CATEGORY_HOME).map { it.activityInfo.packageName }.toSet() +
            setOfNotNull(packageName, "com.android.settings",
                getSystemService(TelecomManager::class.java)?.defaultDialerPackage)
        return query(Intent.CATEGORY_LAUNCHER)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first !in excluded }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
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

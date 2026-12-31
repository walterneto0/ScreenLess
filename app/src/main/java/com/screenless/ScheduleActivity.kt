package com.screenless

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class ScheduleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val policy = Policy(this)
        setContent {
            MaterialTheme {
                var changes by remember { mutableIntStateOf(0) }
                // Lista e categorias carregadas fora da tela principal
                val apps by produceState(emptyList<Triple<String, String, Boolean>>()) {
                    value = withContext(Dispatchers.Default) {
                        policy.apps().map { Triple(it.first, it.second, policy.autoFree.contains(it.first)) }
                    }
                }
                LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
                    item {
                        Text("Celular todo", style = MaterialTheme.typography.titleLarge)
                        Editor(policy, ALL, changes) { changes++ }
                        Text("Apps", style = MaterialTheme.typography.titleLarge)
                    }
                    items(apps, key = { it.first }) { (pkg, name, auto) ->
                        val free = changes.let { policy.freeFrom(pkg) }
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Editor(policy, pkg, changes) { changes++ }
                        val limit = changes.let { policy.limits.versions(pkg) }
                        val today = Schedule.at(limit, policy.limits.day(pkg))?.start
                        val next = Schedule.at(limit, policy.limits.day(pkg) + 1)?.start
                        TextButton(onClick = { pickLimit(pkg, policy) { changes++ } }) {
                            Text("Limite diário: ${today?.let { "$it min" } ?: "nenhum"}" +
                                if (next != today) " (quando o uso zerar: ${next?.let { "$it min" } ?: "nenhum"})" else "")
                        }
                        if (auto) Text("Liberado automaticamente no bloqueio geral")
                        else TextButton(onClick = { policy.setFree(pkg, free == Long.MAX_VALUE); changes++ }) {
                            Text(when {
                                free == Long.MAX_VALUE -> "Retirar do bloqueio geral"
                                free > policy.today() -> "Liberado a partir de amanhã (cancelar)"
                                else -> "Fora do bloqueio geral (incluir)"
                            })
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Editor(policy: Policy, key: String, changes: Int, done: () -> Unit) {
        val versions = changes.let { policy.versions(key) }
        val current = Schedule.at(versions, policy.today())
        val next = Schedule.at(versions, policy.today() + 1)
        Text("Hoje: ${current ?: "sem horário"}")
        if (next != current) Text("Amanhã: ${next ?: "sem horário"}")
        Row {
            TextButton(onClick = { pick(key, policy, done) }) { Text("Definir horário") }
            if (next != null) TextButton(onClick = { policy.setWindow(key, null); done() }) { Text("Apagar") }
        }
    }

    private fun pickLimit(pkg: String, policy: Policy, done: () -> Unit) {
        val options = listOf(1, 15, 30, 60, 120, null)
        AlertDialog.Builder(this)
            .setTitle("Tempo por dia")
            .setItems(options.map { it?.let { m -> "$m min" } ?: "Sem limite (quando o uso zerar)" }.toTypedArray()) { _, i ->
                policy.limits.set(pkg, options[i])
                done()
            }
            .show()
    }

    private fun pick(key: String, policy: Policy, done: () -> Unit) {
        fun ask(title: String, hour: Int, result: (Int) -> Unit) =
            TimePickerDialog(this, { _, h, m -> result(h * 60 + m) }, hour, 0, true)
                .apply { setMessage(title) }.show()
        ask("Início", 22) { start ->
            ask("Fim", 6) { end ->
                if (start != end) { policy.setWindow(key, Window(start, end)); done() }
            }
        }
    }
}

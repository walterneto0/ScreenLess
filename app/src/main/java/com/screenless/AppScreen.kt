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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Regras de um app ou, com app nulo, do celular todo. next: o que passa a valer depois. */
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

private fun limitText(minutes: Int?) = minutes?.let { duration(it.toLong()) } ?: "Sem limite"

@Composable
fun AppScreen(state: RuleState, actions: RuleActions, back: () -> Unit) {
    BackHandler(onBack = back)
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    val app = state.app
    Scaffold(
        topBar = { BackBar(app?.name ?: "Celular todo", back) },
        bottomBar = {
            if (app != null && !state.dayBlock) {
                Button({ ask = Ask.Day }, Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp)) { Text("Bloquear por 24 h") }
            }
        }
    ) { inner ->
        Column(Modifier.padding(inner).verticalScroll(rememberScrollState())) {
            state.left?.let {
                Text("Bloqueado por mais ${duration(it)}", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
            }
            Line("Horário bloqueado",
                if (state.nextWindow != state.window) "Amanhã: ${state.nextWindow ?: "nenhum"}" else null,
                state.window?.toString() ?: "Nenhum") { ask = Ask.Window }
            if (app == null) {
                Note("Bloqueia os apps todos os dias nesse horário. Telefone, relógio, bancos e ferramentas do " +
                    "celular ficam liberados. Para liberar outro app, abra-o na lista.")
            } else {
                Line("Limite diário",
                    if (state.nextLimit != state.limit) "Quando o uso zerar: ${limitText(state.nextLimit).lowercase()}" else null,
                    limitText(state.limit)) { ask = Ask.Limit }
                SwitchLine("Incluir em Celular todo", when {
                    app.auto -> "Este app sempre fica liberado"
                    state.leaving -> "Sai do bloqueio amanhã"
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
            title = { Text("Bloquear ${app?.name}?") },
            text = { Text("Por 24 horas, sem cancelamento pelo app.") },
            confirmButton = { DangerButton("Bloquear") { actions.blockDay(); close() } },
            dismissButton = { LinkButton(close) { Text("Voltar") } }
        )
        null -> Unit
    }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit) = TextButton(
    onClick, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
) { Text(text) }

/** Início e fim em uma só janela, para comparar os dois antes de salvar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowDialog(state: RuleState, close: () -> Unit, save: (Window?) -> Unit) {
    val initial = state.nextWindow ?: Window(22 * 60, 6 * 60)
    val start = rememberTimePickerState(initial.start / 60, initial.start % 60, true)
    val end = rememberTimePickerState(initial.end / 60, initial.end % 60, true)
    var second by rememberSaveable { mutableStateOf(false) }
    val chosen = Window(start.hour * 60 + start.minute, end.hour * 60 + end.minute)
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Horário bloqueado") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp),
                Alignment.CenterHorizontally) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Início ${clock(chosen.start)}", "Fim ${clock(chosen.end)}").forEachIndexed { i, label ->
                        SegmentedButton(second == (i == 1), { second = i == 1 }, SegmentedButtonDefaults.itemShape(i, 2),
                            icon = {}) { Text(label) }
                    }
                }
                val time = if (second) end else start
                // Deitado, o relógio não cabe na janela
                if (LocalConfiguration.current.screenHeightDp < 500) TimeInput(time) else TimePicker(time)
                Text(when {
                    chosen.start == chosen.end -> "Início e fim precisam ser diferentes."
                    state.window == null -> "Vale a partir de agora."
                    else -> "Vale a partir de amanhã."
                }, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            LinkButton({ if (chosen.start != chosen.end) save(chosen) }) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (state.nextWindow != null) DangerButton("Remover") { save(null) }
                LinkButton(close) { Text("Voltar") }
            }
        }
    )
}

@Composable
private fun LimitDialog(current: Int?, close: () -> Unit, save: (Int?) -> Unit) = AlertDialog(
    onDismissRequest = close,
    title = { Text("Limite diário") },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            listOf(1, 15, 30, 60, 120, null).forEach { option ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(option == current, role = Role.RadioButton) { save(option) },
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    RadioButton(option == current, null,
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary))
                    Text(limitText(option), color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text("Aumentar ou tirar o limite só vale quando o uso zerar.", Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium)
        }
    },
    confirmButton = { LinkButton(close) { Text("Voltar") } }
)

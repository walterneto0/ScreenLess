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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Abre a tela do celular em que cada permissão é ativada. */
interface Fix {
    fun accessibility()
    fun admin()
    fun popup()
    fun notices()
}

/** Sem estas, o bloqueio não funciona ou pode ser removido: aparecem também no início. */
val Missing.essential get() = accessibility || admin || popup

@Composable
fun EssentialLines(missing: Missing, fix: Fix) = Column {
    val color = MaterialTheme.colorScheme.tertiary
    if (missing.accessibility) Line("Acessibilidade", "Sem ela, nada é bloqueado", titleColor = color, onClick = fix::accessibility)
    if (missing.admin) Line("Administrador", "Impede a desinstalação direta", titleColor = color, onClick = fix::admin)
    if (missing.popup) Line("Tela de bloqueio", "Ative \"Abrir novas janelas enquanto executa em segundo plano\"",
        titleColor = color, onClick = fix::popup)
}

@Composable
fun SettingsScreen(
    missing: Missing, phase: ExitPhase, fix: Fix,
    ask: () -> Unit, cancel: () -> Unit, uninstall: () -> Unit, back: () -> Unit
) {
    BackHandler(onBack = back)
    val color = MaterialTheme.colorScheme.tertiary
    Scaffold(topBar = { BackBar("Ajustes", back) }) { inner ->
        Column(Modifier.padding(inner).verticalScroll(rememberScrollState())) {
            if (missing.essential || missing.notices || missing.restart) {
                Section("Falta ativar")
                EssentialLines(missing, fix)
                if (missing.notices) Line("Avisos", "Para saber se o bloqueio for desligado", titleColor = color, onClick = fix::notices)
                if (missing.restart) {
                    Line("Religar sozinho", "Com o celular no computador, rode uma vez:", titleColor = color)
                    SelectionContainer(Modifier.padding(horizontal = 16.dp)) {
                        Text("adb shell pm grant com.screenless android.permission.WRITE_SECURE_SETTINGS",
                            fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Section("Desinstalar")
            when (phase) {
                ExitPhase.None -> Line("Pedir desinstalação", "Leva 24 horas; os bloqueios continuam valendo", onClick = ask)
                is ExitPhase.Waiting -> Line("Liberada em ${duration(minutesLeft(phase.left))}", "Depois, você tem 1 hora para confirmar")
                is ExitPhase.Open -> Line("Desinstalar agora", "Confirme em até ${duration(minutesLeft(phase.left))}",
                    titleColor = MaterialTheme.colorScheme.error, onClick = uninstall)
            }
            if (phase != ExitPhase.None) Line("Cancelar pedido", onClick = cancel)
        }
    }
}

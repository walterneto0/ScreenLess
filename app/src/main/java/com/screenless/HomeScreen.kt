package com.screenless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

data class AppInfo(val pkg: String, val name: String, val auto: Boolean)

/** left: minutos de bloqueio próprio em andamento. rule: resumo das regras, se houver. */
data class AppStatus(val app: AppInfo, val left: Long?, val rule: String?)

data class VideoStatus(val video: ShortVideo, val blocked: Boolean, val ending: Boolean)

/** Tudo o que a tela inicial mostra, lido de uma vez. */
data class HomeState(
    val missing: Missing, val general: Window?, val generalLeft: Long?, val unlocks: Int,
    val videos: List<VideoStatus>, val apps: List<AppStatus>
)

@Composable
fun HomeScreen(
    state: HomeState, query: String, onQuery: (String) -> Unit, list: LazyListState,
    openApp: (String) -> Unit, openSettings: () -> Unit, fix: Fix, setVideo: (ShortVideo, Boolean) -> Unit
) {
    BackHandler(query.isNotEmpty()) { onQuery("") }
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Status(state, openSettings)
        SearchField(query, onQuery)
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val padding = PaddingValues(bottom = bottom + 16.dp)
        if (query.isBlank()) {
            LazyColumn(Modifier.fillMaxSize(), list, padding) { overview(state, openApp, fix, setVideo) }
        } else {
            // Lista própria: ao limpar, a tela inicial volta à posição em que estava
            LazyColumn(Modifier.fillMaxSize(), rememberLazyListState(), padding) {
                results(state, query, onQuery, openApp, setVideo)
            }
        }
    }
}

@Composable
private fun Status(state: HomeState, openSettings: () -> Unit) {
    val blocked = state.apps.count { it.left != null }
    val title = when {
        state.missing.accessibility -> "Bloqueio desligado"
        state.generalLeft != null -> "Celular bloqueado"
        blocked == 1 -> "1 app bloqueado"
        blocked > 1 -> "$blocked apps bloqueados"
        else -> "Nada bloqueado"
    }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 16.dp, bottom = 16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.headlineMedium)
            Text(listOfNotNull(state.generalLeft?.takeIf { !state.missing.accessibility }?.let { "Faltam ${duration(it)}" }, unlocksText(state.unlocks))
                .joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Action(R.drawable.ic_settings, "Ajustes", openSettings)
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val container = MaterialTheme.colorScheme.surfaceVariant
    TextField(
        query, onQuery, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        placeholder = { Text("Buscar app") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
        trailingIcon = if (query.isEmpty()) null else {
            { Action(R.drawable.ic_close, "Limpar busca") { onQuery("") } }
        },
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        singleLine = true, shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container, unfocusedContainerColor = container,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.secondary
        )
    )
}

private fun LazyListScope.overview(
    state: HomeState, openApp: (String) -> Unit, fix: Fix, setVideo: (ShortVideo, Boolean) -> Unit
) {
    if (state.missing.essential) {
        item { Section("Falta ativar") }
        item { EssentialLines(state.missing, fix) }
    }
    item { Section("Bloqueios") }
    item(ALL) { Line("Celular todo", value = state.general?.toString() ?: "Sem horário") { openApp(ALL) } }
    items(state.videos, { "video ${it.video.key}" }) { VideoLine(it, setVideo) }
    val (ruled, others) = state.apps.partition { it.left != null || it.rule != null }
    if (ruled.isNotEmpty()) {
        item { Section("Apps com regra") }
        // Bloqueados primeiro; a ordem alfabética se mantém dentro de cada grupo
        items(ruled.sortedBy { it.left == null }, { it.app.pkg }) { AppLine(it, openApp) }
    }
    if (others.isNotEmpty()) {
        item { Section(if (ruled.isEmpty()) "Apps" else "Outros apps") }
        items(others, { it.app.pkg }) { AppLine(it, openApp) }
    }
}

private fun LazyListScope.results(
    state: HomeState, query: String, onQuery: (String) -> Unit,
    openApp: (String) -> Unit, setVideo: (ShortVideo, Boolean) -> Unit
) {
    val apps = state.apps.filter { matches(query, it.app.name) }
    val videos = state.videos.filter { matches(query, it.video.name) }
    items(apps, { it.app.pkg }) { AppLine(it, openApp) }
    items(videos, { "video ${it.video.key}" }) { VideoLine(it, setVideo) }
    if (apps.isEmpty() && videos.isEmpty()) {
        item {
            Note("Nenhum app com \"${query.trim()}\".")
            Row(Modifier.padding(start = 4.dp)) { LinkButton({ onQuery("") }) { Text("Limpar busca") } }
        }
    }
}

@Composable
private fun AppLine(s: AppStatus, open: (String) -> Unit) = Line(
    s.app.name, s.rule, s.left?.let(::duration), valueColor = MaterialTheme.colorScheme.error,
    icon = { AppIcon(s.app.pkg) }
) { open(s.app.pkg) }

@Composable
private fun VideoLine(s: VideoStatus, set: (ShortVideo, Boolean) -> Unit) = SwitchLine(
    s.video.name, if (s.ending) "Bloqueado até o fim do dia" else null, s.blocked && !s.ending
) { set(s.video, it) }

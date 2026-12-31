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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

data class AppInfo(val pkg: String, val name: String, val auto: Boolean)

/** left: minutes left in the app's own running block. rule: summary of its rules, if any. */
data class AppStatus(val app: AppInfo, val left: Long?, val rule: String?)

data class VideoStatus(val video: ShortVideo, val name: String, val blocked: Boolean, val ending: Boolean)

/** Everything the home screen shows, read in one go. */
data class HomeState(
    val missing: Missing, val general: Window?, val generalLeft: Long?, val unlocks: Int,
    val videos: List<VideoStatus>, val apps: List<AppStatus>
)

/** Opened with the whole phone's time today, null while unknown. */
class UsageEntry(val today: Long?, val open: () -> Unit)

@Composable
fun HomeScreen(
    state: HomeState, usage: UsageEntry, query: String, onQuery: (String) -> Unit, list: LazyListState,
    openApp: (String) -> Unit, openSettings: () -> Unit, fix: Fix, setVideo: (ShortVideo, Boolean) -> Unit
) {
    BackHandler(query.isNotEmpty()) { onQuery("") }
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Status(state, openSettings)
        SearchField(query, onQuery)
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val padding = PaddingValues(bottom = bottom + 16.dp)
        if (query.isBlank()) {
            LazyColumn(Modifier.fillMaxSize(), list, padding) { overview(state, usage, openApp, fix, setVideo) }
        } else {
            // Separate list: clearing the search restores the home scroll position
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
        state.missing.accessibility -> stringResource(R.string.status_off)
        state.generalLeft != null -> stringResource(R.string.status_phone_blocked)
        blocked > 0 -> pluralStringResource(R.plurals.apps_blocked, blocked, blocked)
        else -> stringResource(R.string.status_none)
    }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 16.dp, bottom = 16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.headlineMedium)
            Text(listOfNotNull(state.generalLeft?.takeIf { !state.missing.accessibility }?.let { stringResource(R.string.time_left, durationText(it)) },
                LocalContext.current.unlocksText(state.unlocks))
                .joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Action(R.drawable.ic_settings, stringResource(R.string.settings), openSettings)
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val container = MaterialTheme.colorScheme.surfaceVariant
    TextField(
        query, onQuery, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        placeholder = { Text(stringResource(R.string.search_app)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
        trailingIcon = if (query.isEmpty()) null else {
            { Action(R.drawable.ic_close, stringResource(R.string.clear_search)) { onQuery("") } }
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
    state: HomeState, usage: UsageEntry, openApp: (String) -> Unit, fix: Fix, setVideo: (ShortVideo, Boolean) -> Unit
) {
    if (state.missing.essential) {
        item { Section(stringResource(R.string.needs_setup)) }
        item { EssentialLines(state.missing, fix) }
    }
    item { Section(stringResource(R.string.today)) }
    item { Line(stringResource(R.string.screen_time), value = usage.today?.let { spent(it) }, onClick = usage.open) }
    item { Section(stringResource(R.string.blocks)) }
    item(ALL) { Line(stringResource(R.string.whole_phone),
        value = state.general?.let { LocalContext.current.windowText(it) } ?: stringResource(R.string.no_schedule)) { openApp(ALL) } }
    items(state.videos, { "video ${it.video.key}" }) { VideoLine(it, setVideo) }
    val (ruled, others) = state.apps.partition { it.left != null || it.rule != null }
    if (ruled.isNotEmpty()) {
        item { Section(stringResource(R.string.ruled_apps)) }
        // Blocked first; alphabetical order is kept within each group
        items(ruled.sortedBy { it.left == null }, { it.app.pkg }) { AppLine(it, openApp) }
    }
    if (others.isNotEmpty()) {
        item { Section(stringResource(if (ruled.isEmpty()) R.string.apps else R.string.other_apps)) }
        items(others, { it.app.pkg }) { AppLine(it, openApp) }
    }
}

private fun LazyListScope.results(
    state: HomeState, query: String, onQuery: (String) -> Unit,
    openApp: (String) -> Unit, setVideo: (ShortVideo, Boolean) -> Unit
) {
    val apps = state.apps.filter { matches(query, it.app.name) }
    val videos = state.videos.filter { matches(query, it.name) }
    items(apps, { it.app.pkg }) { AppLine(it, openApp) }
    items(videos, { "video ${it.video.key}" }) { VideoLine(it, setVideo) }
    if (apps.isEmpty() && videos.isEmpty()) {
        item {
            Note(stringResource(R.string.no_results, query.trim()))
            Row(Modifier.padding(start = 4.dp)) { LinkButton({ onQuery("") }) { Text(stringResource(R.string.clear_search)) } }
        }
    }
}

@Composable
private fun AppLine(s: AppStatus, open: (String) -> Unit) = Line(
    s.app.name, s.rule, s.left?.let { durationText(it) }, valueColor = MaterialTheme.colorScheme.error,
    icon = { AppIcon(s.app.pkg) }
) { open(s.app.pkg) }

@Composable
private fun VideoLine(s: VideoStatus, set: (ShortVideo, Boolean) -> Unit) = SwitchLine(
    s.name, if (s.ending) stringResource(R.string.until_day_end) else null, s.blocked && !s.ending
) { set(s.video, it) }

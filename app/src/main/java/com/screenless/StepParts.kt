package com.screenless

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Moves to the next step in reading direction. */
@Composable
fun <T> Turn(step: T, content: @Composable (T) -> Unit) = AnimatedContent(step, transitionSpec = {
    (fadeIn(tween(200, 60)) + slideIntoContainer(SlideDirection.Start, tween(260)) { it / 8 }) togetherWith fadeOut(tween(90))
}, label = "step") { content(it) }

/** One step: what and why on top, the action within reach of the thumb. even: both answers weigh the same, so neither is suggested. */
@Composable
fun StepPage(
    title: String, text: String, action: String? = null, onAction: () -> Unit = {}, other: String? = null, onOther: () -> Unit = {},
    warning: String? = null, mascot: Boolean = false, even: Boolean = false, content: @Composable ColumnScope.() -> Unit = {}
) = Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 24.dp, bottom = 16.dp)) {
        if (mascot) Box(Modifier.padding(bottom = 24.dp)) { AppIcon(LocalContext.current.packageName, 88.dp) }
        Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.headlineMedium)
        Text(text, Modifier.padding(top = 12.dp), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        warning?.let {
            Text(it, Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = colors.tertiary, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(24.dp))
        content()
    }
    if (even) listOf(action to onAction, other to onOther).forEach { (label, answer) ->
        FilledTonalButton(answer, Modifier.fillMaxWidth().padding(bottom = 8.dp).heightIn(min = 56.dp)) {
            Text(label.orEmpty(), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        }
    } else action?.let {
        Button(onAction, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(it, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        }
    }
    if (even) Spacer(Modifier.height(16.dp))
    else Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), Alignment.Center) {
        other?.let { LinkButton(onOther) { Text(it, textAlign = TextAlign.Center) } }
    }
}

/** A question the person may have, answered below it. */
@Composable
fun Point(title: String, text: String, extra: @Composable () -> Unit = {}) = Column(Modifier.padding(bottom = 20.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    Text(text, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    extra()
}

enum class SketchEnd { Switch, Taps, Code }

/** A piece of the Settings screen that is about to open, showing what to tap. Says nothing the text does not. */
@Composable
fun Sketch(name: String, end: SketchEnd, pkg: String? = null) {
    val colors = MaterialTheme.colorScheme
    val moving = remember { ValueAnimator.areAnimatorsEnabled() }
    val last = if (end == SketchEnd.Taps) 7 else 1
    var taps by remember { mutableIntStateOf(if (moving) 0 else last) }
    if (moving) LaunchedEffect(Unit) {
        while (true) {
            delay(if (end == SketchEnd.Taps && taps in 1 until last) 280 else 1_500)
            taps = if (taps == last) 0 else taps + 1
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainer)
        .padding(vertical = 8.dp).clearAndSetSemantics { }) {
        Ghost(120.dp)
        Row(Modifier.fillMaxWidth().background(colors.primaryContainer).heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            pkg?.let { AppIcon(it) }
            Text(name, Modifier.weight(1f), color = colors.onPrimaryContainer, style = MaterialTheme.typography.bodyLarge)
            when (end) {
                SketchEnd.Switch -> Switch(taps == 1, onCheckedChange = null)
                SketchEnd.Taps -> Text("$taps/7", color = colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleLarge)
                SketchEnd.Code -> Unit
            }
        }
        if (end == SketchEnd.Code) Text("123 456", Modifier.fillMaxWidth().padding(vertical = 20.dp), textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.displaySmall)
        else Ghost(168.dp)
    }
}

/** A row that does not matter here. */
@Composable
private fun Ghost(width: Dp) = Box(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp), Alignment.CenterStart) {
    Box(Modifier.width(width).height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
}

/** What the person gets with this permission, drawn as the app shows it. */
@Composable
fun Preview(title: String, text: String, value: String? = null) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(16.dp).clearAndSetSemantics { }, Arrangement.spacedBy(16.dp), Alignment.CenterVertically
) {
    AppIcon(LocalContext.current.packageName)
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    value?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium) }
}

/** A detail below the main content. */
@Composable
fun Quiet(text: String) = Text(text, Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium)

/** The app info page: the ⋮ at the top and the option it shows. */
@Composable
fun MenuSketch(option: String) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainer).padding(16.dp).clearAndSetSemantics { },
        Arrangement.spacedBy(8.dp), Alignment.End) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            AppIcon(LocalContext.current.packageName)
            Text("ScreenLess", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.primaryContainer), Alignment.Center) {
                Icon(painterResource(R.drawable.ic_more), null, tint = colors.onPrimaryContainer)
            }
        }
        Text(option, Modifier.clip(RoundedCornerShape(8.dp)).background(colors.primaryContainer).padding(16.dp),
            color = colors.onPrimaryContainer, style = MaterialTheme.typography.bodyLarge)
    }
}

/** When blocking is on around a bank visit. The highlight walks through the moments; without animations, it rests on the bank. */
@Composable
fun BankCycle() {
    val colors = MaterialTheme.colorScheme
    val moments = listOf(
        Triple(R.drawable.ic_phone, R.string.cycle_phone, true),
        Triple(R.drawable.ic_bank, R.string.cycle_bank, false),
        Triple(R.drawable.ic_restart, R.string.cycle_leave, true))
    val moving = remember { ValueAnimator.areAnimatorsEnabled() }
    var now by remember { mutableIntStateOf(if (moving) 0 else 1) }
    if (moving) LaunchedEffect(Unit) { while (true) { delay(1_800); now = (now + 1) % moments.size } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainer)) {
        moments.forEachIndexed { i, (icon, title, on) ->
            val back by animateColorAsState(if (i == now) colors.primaryContainer else colors.surfaceContainer, tween(300), label = "moment")
            val ink = if (i == now) colors.onPrimaryContainer else colors.onSurface
            Row(Modifier.fillMaxWidth().background(back).heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics(mergeDescendants = true) { }, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Icon(painterResource(icon), null, tint = ink)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(title), color = ink, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(if (on) R.string.cycle_on else R.string.cycle_off),
                        color = if (i == now) ink else colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                Box(Modifier.clearAndSetSemantics { }) { Switch(on, onCheckedChange = null) }
            }
        }
    }
}

/** Steps to come, in order. */
@Composable
fun Numbered(steps: List<String>) = Column(Modifier.padding(bottom = 32.dp), Arrangement.spacedBy(12.dp)) {
    val colors = MaterialTheme.colorScheme
    steps.forEachIndexed { i, step ->
        Row(Modifier.semantics(mergeDescendants = true) { }, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Box(Modifier.sizeIn(32.dp, 32.dp).clip(CircleShape).background(colors.secondaryContainer), Alignment.Center) {
                Text("${i + 1}", color = colors.onSecondaryContainer, style = MaterialTheme.typography.labelLarge)
            }
            Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun Checks(title: String, items: List<String>) = Column(Modifier.padding(bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    items.forEach {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
            Text(it, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** For the few who want it: closed until tapped. */
@Composable
fun More(title: String, content: @Composable ColumnScope.() -> Unit) = Column {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().toggleable(open, role = Role.DropdownList) { open = it }.heightIn(min = 48.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Icon(painterResource(R.drawable.ic_expand), null, Modifier.rotate(if (open) 180f else 0f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) content()
}

/** One segment per step: full for what is done, half for the current one. */
@Composable
fun Segments(position: Int, total: Int, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(4.dp)) {
    val colors = MaterialTheme.colorScheme
    repeat(total) { i ->
        val color = when { i + 1 < position -> colors.secondary; i + 1 == position -> colors.primary; else -> colors.outlineVariant }
        Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
    }
}

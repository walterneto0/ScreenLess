package com.screenless

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val icons = LruCache<String, Bitmap>(200)

/** App icon, loaded off the main thread. Its space is reserved while loading. */
@Composable
fun AppIcon(pkg: String, size: Dp = 40.dp) {
    val pm = LocalContext.current.packageManager
    val bitmap by produceState(icons.get(pkg), pkg) {
        value = icons.get(pkg) ?: withContext(Dispatchers.IO) {
            runCatching {
                val icon = pm.getApplicationIcon(pkg)
                Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).also {
                    icon.setBounds(0, 0, ICON_PX, ICON_PX)
                    icon.draw(Canvas(it))
                    icons.put(pkg, it)
                }
            }.getOrNull()
        }
    }
    Box(Modifier.size(size)) { bitmap?.let { Image(it.asImageBitmap(), null, Modifier.size(size)) } }
}

private const val ICON_PX = 144

@Composable
fun Section(text: String) = Text(
    text, Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp).semantics { heading() },
    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall
)

/** Supporting text outside the rows. */
@Composable
fun Note(text: String) = Text(
    text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium
)

@Composable
fun Line(
    title: String, detail: String? = null, value: String? = null, modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icon: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null
) = ListItem(
    headlineContent = { Text(title) },
    modifier = if (onClick == null) modifier else modifier.clickable(role = Role.Button, onClick = onClick),
    supportingContent = detail?.let { { Text(it) } },
    leadingContent = icon,
    trailingContent = value?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent, headlineColor = titleColor,
        trailingIconColor = valueColor)
)

/**
 * One row of a Group. extra goes below the detail, for what is not plain text.
 * pkg: shows the app's icon instead of icon. checked: makes the row a switch.
 */
class GroupRow(
    @param:DrawableRes val icon: Int?, val title: String, val detail: String? = null, val warns: Boolean = false,
    val value: String? = null, val pkg: String? = null, val checked: Boolean? = null,
    val danger: Boolean = false, val extra: (@Composable () -> Unit)? = null, val onClick: (() -> Unit)? = null
)

/** Related rows on one tonal surface. Color marks only the icon of what is missing, and removal. */
@Composable
fun Group(rows: List<GroupRow>) = Column(
    Modifier.padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.spacedBy(2.dp)
) {
    val colors = MaterialTheme.colorScheme
    rows.forEachIndexed { i, row ->
        val top = if (i == 0) 16.dp else 4.dp
        val bottom = if (i == rows.lastIndex) 16.dp else 4.dp
        val shaped = Modifier.clip(RoundedCornerShape(top, top, bottom, bottom))
        ListItem(
            headlineContent = { Text(row.title) },
            modifier = when {
                row.onClick == null -> shaped
                row.checked != null -> shaped.toggleable(row.checked, role = Role.Switch) { row.onClick() }
                else -> shaped.clickable(role = Role.Button, onClick = row.onClick)
            },
            supportingContent = if (row.detail == null && row.extra == null) null else {
                { Column { row.detail?.let { Text(it) }; row.extra?.invoke() } }
            },
            leadingContent = if (row.pkg != null) { { AppIcon(row.pkg, 24.dp) } } else row.icon?.let { { Icon(painterResource(it), null) } },
            trailingContent = if (row.checked != null) { { Switch(row.checked, onCheckedChange = null) } }
                else row.value?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
            colors = ListItemDefaults.colors(
                containerColor = colors.surfaceContainer,
                headlineColor = if (row.danger) colors.error else colors.onSurface,
                leadingIconColor = when {
                    row.danger -> colors.error
                    row.warns -> colors.tertiary
                    else -> colors.onSurfaceVariant
                }
            )
        )
    }
}

@Composable
fun SwitchLine(title: String, detail: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) =
    ListItem(
        headlineContent = { Text(title) },
        modifier = Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        supportingContent = detail?.let { { Text(it) } },
        trailingContent = { Switch(checked, onCheckedChange = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )

/** One option of a list where only one can be on. */
@Composable
fun Choice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick)
        .then(modifier).heightIn(min = 48.dp).padding(vertical = 4.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    RadioButton(selected, null, colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary))
    Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun Action(@DrawableRes icon: Int, label: String, onClick: () -> Unit) = IconButton(onClick) {
    Icon(painterResource(icon), label, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackBar(title: String, back: () -> Unit) = TopAppBar(
    title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
    navigationIcon = { Action(R.drawable.ic_back, stringResource(R.string.back), back) }
)

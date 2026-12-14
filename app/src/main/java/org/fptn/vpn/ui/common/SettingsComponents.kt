package org.fptn.vpn.ui.common

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R

@Composable
fun ScreenTitle(text: String) {
    Text(
        text,
        modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
    )
}

@Composable
fun PageHeader(
    title: String,
    backEnabled: Boolean = true,
    action: @Composable (() -> Unit)? = null,
) {
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = { back?.onBackPressed() }, enabled = backEnabled) {
            Icon(
                painterResource(R.drawable.fptn_ms_arrow_back),
                stringResource(R.string.navigate_back),
                Modifier.mirrorForRtl(),
            )
        }
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        action?.invoke()
    }
}

@Composable
internal fun Modifier.mirrorForRtl(): Modifier =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) scale(-1f, 1f) else this

@Composable
fun SectionTitle(text: String) {
    Text(
        text.removeSuffix(":"),
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
fun SupportingText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

// Clip the entire group, so even conditional rows get the correct outer corners.
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

@Composable
fun TonalCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun SettingsRow(
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    hasValue: Boolean = false,
    selected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val palette = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) palette.primaryContainer else palette.surfaceContainer,
        contentColor = if (selected) palette.onPrimaryContainer else palette.onSurface,
    ) {
        Row(
            modifier
                .fillMaxWidth()
                .heightIn(
                    min = if (hasValue) 72.dp else 56.dp,
                ).padding(horizontal = if (largeText) 10.dp else 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (largeText) 8.dp else 12.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
            trailing?.invoke()
        }
    }
}

@Composable
fun RowIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
) {
    Icon(painterResource(icon), null, modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
}

@Composable
fun ActionRow(
    title: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
    description: String? = null,
    enabled: Boolean = true,
    expanded: Boolean? = null,
    destructive: Boolean = false,
    navigates: Boolean = !destructive && expanded == null,
) {
    SettingsRow(
        hasValue = description != null,
        modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        leading =
            icon?.let {
                {
                    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    Icon(
                        painterResource(it),
                        null,
                        Modifier.size(24.dp),
                        tint = if (enabled) tint else tint.copy(alpha = 0.38f),
                    )
                }
            },
        trailing = {
            if (expanded != null) {
                RowIcon(R.drawable.fptn_ms_expand_more, Modifier.rotate(if (expanded) 180f else 0f))
            } else if (navigates) {
                Icon(
                    painterResource(R.drawable.fptn_ms_chevron_right),
                    null,
                    Modifier.mirrorForRtl(),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) color else color.copy(alpha = 0.38f),
        )
        description?.let { SupportingText(it) }
    }
}

@Composable
fun SwitchRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    linkText: String? = null,
    onLinkClick: (() -> Unit)? = null,
) {
    SettingsRow(
        hasValue = description != null,
        modifier = Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        leading = icon?.let { { RowIcon(it) } },
        trailing = {
            Switch(
                checked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent =
                    if (checked) {
                        { Icon(painterResource(R.drawable.fptn_ms_check), null, Modifier.size(16.dp)) }
                    } else {
                        null
                    },
            )
        },
    ) {
        if (linkText != null && onLinkClick != null) {
            LinkifiedText(text, linkText, onLinkClick)
        } else {
            Text(text, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f))
        }
        description?.let { SupportingText(it) }
    }
}

@Composable
fun CheckRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsRow(
        modifier = Modifier.toggleable(checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        leading = { Checkbox(checked, onCheckedChange = null, modifier = Modifier.size(24.dp)) },
    ) { Text(text) }
}

@Composable
fun RadioRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    enabled: Boolean = true,
    info: String? = null,
) {
    val details = info?.takeUnless { it == label }
    SettingsRow(
        selected = selected,
        hasValue = details != null,
        modifier = Modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        leading = { RadioButton(selected, onClick = null, enabled = enabled) },
    ) {
        Text(label, color = LocalContentColor.current.copy(alpha = if (enabled) 1f else 0.38f))
        details?.let { SupportingText(it) }
    }
}

@Composable
fun <T> ChoiceRow(
    title: String,
    items: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    var open by remember(enabled) { mutableStateOf(false) }
    ActionRow(title, { open = true }, icon = icon, description = label(selected), enabled = enabled, expanded = open)
    if (open) {
        AppDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                SettingsGroup(Modifier.selectableGroup()) {
                    items.forEach { item ->
                        RadioRow(label(item), selected == item, onSelect = {
                            onSelect(item)
                            open = false
                        })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    text: @Composable () -> Unit,
    title: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        // The M3 dialog body is weighted and needs a bounded parent. Scroll inside
        // that slot, including long titles so the actions stay reachable.
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (title != null) {
                    Box(Modifier.padding(bottom = 16.dp).semantics { heading() }) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                            ProvideTextStyle(MaterialTheme.typography.headlineSmall, title)
                        }
                    }
                }
                text()
            }
        },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        shape = RoundedCornerShape(28.dp),
    )
}

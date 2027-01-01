package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.component.FintrackLabelMediumText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.localizedDigits
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun ListOptionsMenu(
    title: String,
    onFilter: (() -> Unit)? = null,
    onSort: (() -> Unit)? = null,
    onReorder: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    additionalActions: @Composable (dismiss: () -> Unit) -> Unit = {}
) {
    HeaderActionMenu(stringResource(Res.string.entity_actions, title)) { dismiss ->
        onSearch?.let {
            ActionMenuItem(stringResource(Res.string.label_search), DesignIcons.Search) { dismiss(); it() }
        }
        onFilter?.let {
            ActionMenuItem(stringResource(Res.string.filter), DesignIcons.ListFilter) { dismiss(); it() }
        }
        onSort?.let {
            ActionMenuItem(stringResource(Res.string.list_sort), DesignIcons.ArrowLeftRight) { dismiss(); it() }
        }
        onReorder?.let {
            ActionMenuItem(stringResource(Res.string.reorder_list), DesignIcons.GripVertical) { dismiss(); it() }
        }
        additionalActions(dismiss)
    }
}

@Composable
fun ListFilterButton(
    count: Int,
    onClick: () -> Unit,
    label: String = stringResource(Res.string.filter)
) {
    val colors = LocalFintrackColors.current
    val active = count > 0
    val localizedCount = localizedDigits(count.toString())
    val selection = if (active) stringResource(Res.string.bulk_count, localizedCount) else null
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) colors.accentSoft else colors.cardSurface)
            .semantics { if (selection != null) stateDescription = selection }
    ) {
        BadgedBox(
            badge = {
                if (active) {
                    Badge(
                        modifier = Modifier.clearAndSetSemantics {},
                        containerColor = colors.action,
                        contentColor = colors.onAction
                    ) { Text(localizedCount) }
                }
            }
        ) {
            Icon(DesignIcons.ListFilter, label, tint = if (active) colors.accent else colors.text)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ListSortSheet(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(title = stringResource(Res.string.list_sort), onDismiss = onDismiss) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, label) ->
                FintrackCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(value == selected, role = Role.RadioButton) {
                                onSelected(value)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        FintrackBodyMediumText(label)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListFilterSheet(
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.filter),
        sub = stringResource(Res.string.msg_filters_combined),
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxHeight(0.90f),
        isFullScreen = true,
        trailingContent = {
            TextButton(onClick = onReset) {
                FintrackLabelMediumText(
                    stringResource(Res.string.btn_clear_all), color = MaterialTheme.colorScheme.error
                )
            }
        },
        primaryButtonText = stringResource(Res.string.save_),
        onPrimaryClick = { onApply(); onDismiss() }
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            content = content
        )
    }
}

@Composable
fun ListFilterSection(title: String, content: @Composable () -> Unit) {
    val colors = LocalFintrackColors.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(6.dp).background(colors.accent, CircleShape))
            FintrackLabelMediumText(title, color = colors.text, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

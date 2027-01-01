@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** Shared management actions; picker rows keep showActions=false at their owner. */
@Composable
fun EntityActionsBottomSheet(
    name: String,
    isDefault: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: (() -> Unit)? = null,
    onFilter: (() -> Unit)? = null
) {
    fun perform(action: () -> Unit) { onDismiss(); action() }
    ActionMenuSheet(title = name, onDismiss = onDismiss) {
        if (!isDefault) onSetDefault?.let { action ->
            ActionMenuItem(stringResource(Res.string.entity_set_default), DesignIcons.Star) { perform(action) }
        }
        onFilter?.let { action ->
            ActionMenuItem(stringResource(Res.string.entity_view_transactions), DesignIcons.ListFilter) { perform(action) }
        }
        ActionMenuItem(stringResource(Res.string.edit), DesignIcons.Pencil) { perform(onEdit) }
        if (!isDefault) ActionMenuItem(stringResource(Res.string.delete), DesignIcons.Trash2, destructive = true) { perform(onDelete) }
    }
}

@Composable
fun HeaderActionMenu(
    label: String,
    content: @Composable (dismiss: () -> Unit) -> Unit
) {
    var open by rememberSaveable { mutableStateOf(false) }
    HeaderIcon(DesignIcons.Ellipsis, label) { open = true }
    if (open) {
        val dismiss = { open = false }
        ActionMenuSheet(title = label, onDismiss = dismiss) { content(dismiss) }
    }
}

@Composable
private fun ActionMenuSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    SheetFrame(title = title, onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
fun ActionMenuItem(label: String, icon: ImageVector, destructive: Boolean = false, onClick: () -> Unit) {
    val color = if (destructive) MaterialTheme.colorScheme.error else LocalFintrackColors.current.text
    FintrackCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            FintrackBodyLargeText(label, color = color, modifier = Modifier.weight(1f))
        }
    }
}

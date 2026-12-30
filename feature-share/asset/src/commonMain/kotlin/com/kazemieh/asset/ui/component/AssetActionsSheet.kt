package com.kazemieh.asset.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kazemieh.asset.ui.list.getLabel
import com.kazemieh.common.model.Asset
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.action_delete_asset
import fintrack.core.designsystem.generated.resources.action_edit_asset
import fintrack.core.designsystem.generated.resources.action_view_history
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetActionsSheet(
    asset: Asset,
    onDismiss: () -> Unit,
    onEdit: (Asset) -> Unit,
    onViewHistory: (Asset) -> Unit,
    onDelete: (Asset) -> Unit
) {
    SheetFrame(
        title = asset.name.ifBlank { asset.type.getLabel() },
        sub = asset.type.getLabel(),
        onDismiss = onDismiss,
        isFullScreen = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionItem(
                icon = Icons.Default.Edit,
                title = stringResource(Res.string.action_edit_asset),
                onClick = {
                    onEdit(asset)
                    onDismiss()
                }
            )

            ActionItem(
                icon = Icons.Default.History,
                title = stringResource(Res.string.action_view_history),
                onClick = {
                    onViewHistory(asset)
                    onDismiss()
                }
            )

            ActionItem(
                icon = Icons.Default.Delete,
                title = stringResource(Res.string.action_delete_asset),
                color = MaterialTheme.colorScheme.error,
                onClick = {
                    onDelete(asset)
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun ActionItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color)
        FintrackBodyLargeText(text = title, color = color)
    }
}

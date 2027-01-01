package com.kazemieh.asset.ui.component

import androidx.compose.runtime.Composable
import com.kazemieh.asset.ui.list.getLabel
import com.kazemieh.common.model.Asset
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.ActionMenuItem
import com.kazemieh.designsystem.component.surface.RecordActionsSheet
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.action_view_history
import fintrack.core.designsystem.generated.resources.action_edit_asset
import fintrack.core.designsystem.generated.resources.action_delete_asset
import org.jetbrains.compose.resources.stringResource

@Composable
fun AssetActionsSheet(
    asset: Asset,
    onDismiss: () -> Unit,
    onEdit: (Asset) -> Unit,
    onViewHistory: (Asset) -> Unit,
    onDelete: (Asset) -> Unit
) {
    RecordActionsSheet(
        name = asset.name.ifBlank { asset.type.getLabel() },
        onDismiss = onDismiss,
        onEdit = { onEdit(asset) },
        onDelete = { onDelete(asset) },
        editLabel = stringResource(Res.string.action_edit_asset),
        deleteLabel = stringResource(Res.string.action_delete_asset)
    ) {
        ActionMenuItem(stringResource(Res.string.action_view_history), DesignIcons.History) {
            onDismiss()
            onViewHistory(asset)
        }
    }
}

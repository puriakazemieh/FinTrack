package com.kazemieh.designsystem.component.surface

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackGreen
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.entity_actions
import fintrack.core.designsystem.generated.resources.label_done
import fintrack.core.designsystem.generated.resources.reorder_list
import org.jetbrains.compose.resources.stringResource

/** Shared actions and reorder mode for entity management lists. */
@Composable
fun ReorderableEntityScaffold(
    title: String,
    onBack: () -> Unit,
    isReorderMode: Boolean,
    onStartReorder: () -> Unit,
    onConfirmReorder: () -> Unit,
    content: @Composable () -> Unit
) {
    FintrackScreen(
        title = title,
        onBack = onBack,
        actions = if (isReorderMode) {
            listOf(
                HeaderAction(
                    icon = rememberVectorPainter(DesignIcons.Check),
                    label = stringResource(Res.string.label_done),
                    onClick = onConfirmReorder,
                    color = FintrackGreen
                )
            )
        } else {
            emptyList()
        },
        trailingContent = {
            if (!isReorderMode) {
                HeaderActionMenu(stringResource(Res.string.entity_actions, title)) { dismiss ->
                    ActionMenuItem(stringResource(Res.string.reorder_list), DesignIcons.GripVertical) {
                        dismiss()
                        onStartReorder()
                    }
                }
            }
        }
    ) {
        content()
    }
}

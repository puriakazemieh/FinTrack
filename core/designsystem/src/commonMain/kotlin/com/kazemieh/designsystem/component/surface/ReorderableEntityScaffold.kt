package com.kazemieh.designsystem.component.surface

import fintrack.core.designsystem.generated.resources.record_manage

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.entity_actions
import fintrack.core.designsystem.generated.resources.label_done
import fintrack.core.designsystem.generated.resources.reorder_list
import org.jetbrains.compose.resources.stringResource

/**
 * Shared scaffold for entity-list screens that support drag-to-reorder.
 *
 * Encapsulates the "reorder mode + overflow menu + Done action" chrome that was
 * previously copy-pasted across Persons/Sources/Categories/Tags screens, so the
 * four screens stay visually and behaviourally identical.
 *
 * When [isReorderMode] is active a green "Done" header action is shown that calls
 * [onConfirmReorder]; otherwise an overflow menu offers a "reorder" entry that
 * calls [onStartReorder]. The actual list (typically an [EntityList] in reorder
 * mode) is provided via [content].
 */
@Composable
fun ReorderableEntityScaffold(
    title: String,
    onBack: () -> Unit,
    isReorderMode: Boolean,
    onStartReorder: () -> Unit,
    onManage: (() -> Unit)? = null,
    onConfirmReorder: () -> Unit,
    sub: String? = null,
    menuIcon: androidx.compose.ui.graphics.vector.ImageVector = DesignIcons.EllipsisVertical,
    content: @Composable () -> Unit
) {
    FintrackScreen(
        title = title,
        sub = sub,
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
                var showMenu by remember { mutableStateOf(false) }
                val surfaceColors = LocalFintrackColors.current
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(menuIcon, contentDescription = stringResource(Res.string.entity_actions, title), tint = surfaceColors.text2)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = surfaceColors.bg1,
                        border = BorderStroke(1.dp, surfaceColors.border),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        if (onManage != null) {
                            DropdownMenuItem(
                                text = { FintrackBodyMediumText(stringResource(Res.string.record_manage)) },
                                leadingIcon = { Icon(DesignIcons.Settings2, null, tint = FintrackGreen) },
                                onClick = { showMenu = false; onManage() }
                            )
                        }
                        DropdownMenuItem(
                            text = { FintrackBodyMediumText(text = stringResource(Res.string.reorder_list)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = DesignIcons.GripVertical,
                                    contentDescription = null,
                                    tint = FintrackGreen
                                )
                            },
                            colors = MenuDefaults.itemColors(textColor = surfaceColors.text),
                            onClick = {
                                onStartReorder()
                                showMenu = false
                            }
                        )
                    }
                }
            }
        }
    ) {
        content()
    }
}

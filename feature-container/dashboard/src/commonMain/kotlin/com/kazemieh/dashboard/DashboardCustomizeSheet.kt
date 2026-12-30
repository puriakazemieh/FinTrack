package com.kazemieh.dashboard

import fintrack.core.designsystem.generated.resources.label_done
import fintrack.core.designsystem.generated.resources.shopping_move_up
import fintrack.core.designsystem.generated.resources.shopping_move_down
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Switch
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.dashboard_customize_hint
import fintrack.core.designsystem.generated.resources.dashboard_customize_title
import org.jetbrains.compose.resources.stringResource

/**
 * Lets the user reorder (up/down) and show/hide each dashboard widget. Every edit
 * is applied immediately via [onApply], which persists the new layout, so the
 * dashboard updates live behind the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardCustomizeSheet(
    items: List<DashboardWidgetItem>,
    onApply: (List<DashboardWidgetItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    var local by remember { mutableStateOf(items) }

    fun update(newList: List<DashboardWidgetItem>) {
        local = newList
        onApply(newList)
    }

    fun move(from: Int, to: Int) {
        if (to !in local.indices) return
        update(local.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun toggle(index: Int) {
        update(local.toMutableList().apply { this[index] = this[index].copy(visible = !this[index].visible) })
    }

    SheetFrame(
        title = stringResource(Res.string.dashboard_customize_title),
        sub = stringResource(Res.string.dashboard_customize_hint),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.label_done),
        onPrimaryClick = onDismiss,
        isFullScreen = false,
        // Keep this as a compact, draggable sheet instead of expanding it to the full screen.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            local.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { move(index, index - 1) },
                        enabled = index > 0
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(Res.string.shopping_move_up),
                            tint = if (index > 0) surfaceColors.text2 else surfaceColors.text3
                        )
                    }
                    IconButton(
                        onClick = { move(index, index + 1) },
                        enabled = index < local.size - 1
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(Res.string.shopping_move_down),
                            tint = if (index < local.size - 1) surfaceColors.text2 else surfaceColors.text3
                        )
                    }
                    FintrackBodyLargeText(
                        text = stringResource(item.widget.label),
                        modifier = Modifier.weight(1f),
                        color = if (item.visible) surfaceColors.text else surfaceColors.text3
                    )
                    Switch(
                        on = item.visible,
                        onToggle = { toggle(index) }
                    )
                }
            }
        }
    }
}

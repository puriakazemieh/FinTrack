package com.kazemieh.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.zIndex
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.Switch
import fintrack.core.designsystem.generated.resources.*
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardCustomizeSheet(
    items: List<DashboardWidgetItem>,
    onApply: (List<DashboardWidgetItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFintrackColors.current
    var local by remember { mutableStateOf(items) }
    fun update(next: List<DashboardWidgetItem>) {
        local = next
        onApply(next)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
        containerColor = colors.bg0,
        scrimColor = colors.bg0,
        dragHandle = null
    ) {
        AddFrame(
            title = stringResource(Res.string.dashboard_customize_title),
            onClose = onDismiss,
            primaryLabel = stringResource(Res.string.bottombar_save_order),
            onPrimaryClick = onDismiss,
            backInsteadOfClose = true,
            showHero = false,
            trailingContent = {
                IconButton(onClick = { update(DashboardWidget.defaultConfig()) }) {
                    Icon(Icons.Default.Refresh, stringResource(Res.string.dashboard_reset_layout))
                }
            }
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 5.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FintrackBodyMediumText(
                    stringResource(Res.string.dashboard_reorder_tip),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large)
                        .padding(14.dp)
                )
                FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        local.forEachIndexed { index, item ->
                            key(item.widget) {
                                WidgetOrderRow(
                                    item = item,
                                    first = index == 0,
                                    last = index == local.lastIndex,
                                    onToggle = {
                                        update(local.map { if (it.widget == item.widget) it.copy(visible = !it.visible) else it })
                                    },
                                    onMove = { delta ->
                                        val from = local.indexOfFirst { it.widget == item.widget }
                                        val to = from + delta
                                        if (from < 0 || to !in local.indices) false
                                        else {
                                            update(local.toMutableList().apply { add(to, removeAt(from)) })
                                            true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetOrderRow(
    item: DashboardWidgetItem,
    first: Boolean,
    last: Boolean,
    onToggle: () -> Unit,
    onMove: (Int) -> Boolean
) {
    val colors = LocalFintrackColors.current
    var expanded by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(0) }
    var offset by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { delta ->
        offset += delta
        // Consume a full row for each swap, including fast multi-row pointer events.
        while (height > 0 && kotlin.math.abs(offset) > height / 2f) {
            val direction = if (offset > 0) 1 else -1
            if (!onMove(direction)) {
                offset = 0f
                break
            }
            offset -= direction * height
        }
    }
    val title = stringResource(when (item.widget) {
        DashboardWidget.RECENT_TRANSACTIONS -> Res.string.dashboard_recent_label
        DashboardWidget.AI_ADVISOR -> Res.string.tool_short_ai_advisor_title
        DashboardWidget.CHECK -> Res.string.tool_short_title_check_management
        else -> item.widget.label
    })
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .onSizeChanged { height = it.height }
            .zIndex(if (offset == 0f) 0f else 1f)
            .offset { IntOffset(0, offset.roundToInt()) }
            .background(colors.cardSurface),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            IconButton(
                onClick = { expanded = true },
                modifier = Modifier.draggable(drag, Orientation.Vertical, onDragStopped = { offset = 0f })
            ) {
                Icon(Icons.Default.DragIndicator, stringResource(Res.string.dashboard_move_widget, title),
                    Modifier.size(20.dp), tint = colors.text2)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { FintrackBodyMediumText(stringResource(Res.string.shopping_move_up)) },
                    enabled = !first, onClick = { expanded = false; onMove(-1) }
                )
                DropdownMenuItem(
                    text = { FintrackBodyMediumText(stringResource(Res.string.shopping_move_down)) },
                    enabled = !last, onClick = { expanded = false; onMove(1) }
                )
            }
        }
        FintrackBodyLargeText(title, modifier = Modifier.weight(1f), fontSize = 15.sp, color = colors.text)
        Switch(on = item.visible, onToggle = { onToggle() }, modifier = Modifier.semantics { contentDescription = title })
    }
}

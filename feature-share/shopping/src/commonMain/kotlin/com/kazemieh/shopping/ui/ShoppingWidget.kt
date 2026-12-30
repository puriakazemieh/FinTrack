package com.kazemieh.shopping.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ShoppingWidget(
    modifier: Modifier = Modifier,
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    onEdit: (com.kazemieh.common.model.ShoppingItem) -> Unit = {},
    viewModel: ShoppingViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val items = state.items
    val purchased = items.count { it.isChecked }
    var visibleCount by remember { mutableStateOf(3) }
    var expandedNote by remember { mutableStateOf<Long?>(null) }

    WidgetCard(
        title = stringResource(Res.string.shopping_list),
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        if (items.isEmpty()) {
            WidgetEmptyState(icon = DesignIcons.ShoppingCart, text = stringResource(Res.string.shopping_list_empty))
        } else {
            WidgetSummary(
                stringResource(Res.string.shopping_purchased),
                stringResource(Res.string.widget_items_done, localizedInteger(purchased), localizedInteger(items.size))
            )
            WidgetProgress(purchased.toFloat() / items.size)
            items.sortedBy { it.isChecked }.take(visibleCount).forEach { item ->
                val note = item.note.orEmpty()
                val expanded = expandedNote == item.id
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WidgetRecord(
                        title = item.name,
                        subtitle = if (item.isChecked) stringResource(Res.string.shopping_purchased) else note,
                        icon = if (item.isChecked) DesignIcons.Check else DesignIcons.ShoppingCart,
                        checked = item.isChecked,
                        onToggle = { viewModel.onIntent(ShoppingIntent.OnToggleItem(item)) },
                        value = if (item.estimatedPrice > 0) widgetAmount(item.estimatedPrice.toLong(), item.currencyCode) else null,
                        valueColor = if (item.isChecked) LocalFintrackColors.current.accent else LocalFintrackColors.current.text,
                        modifier = Modifier.weight(1f).clickable { onEdit(item) }
                    )
                    if (note.isNotBlank()) {
                        IconButton(onClick = { expandedNote = if (expanded) null else item.id }) {
                            Icon(if (expanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown,
                                stringResource(Res.string.more_details))
                        }
                    }
                }
                if (expanded && note.isNotBlank()) {
                    Text(note, color = LocalFintrackColors.current.text2, fontSize = 13.sp)
                }
            }
            if (items.size > visibleCount) {
                TextButton(onClick = { visibleCount += 5 }) { Text(stringResource(Res.string.more_details)) }
            }
            items.filterNot { it.isChecked }.groupBy { it.currencyCode }.forEach { (code, pending) ->
                WidgetSummary(stringResource(Res.string.total_sum),
                    widgetAmount(pending.sumOf { it.estimatedPrice }.toLong(), code), LocalFintrackColors.current.accent)
            }
        }
    }
}

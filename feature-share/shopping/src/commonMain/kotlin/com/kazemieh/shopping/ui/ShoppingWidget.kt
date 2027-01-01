package com.kazemieh.shopping.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import com.kazemieh.designsystem.component.ContentText
import com.kazemieh.designsystem.component.localizedDigits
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
        dashboard = true,
        bodyPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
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
                stringResource(Res.string.dashboard_shopping_summary),
                stringResource(Res.string.widget_items_done, localizedInteger(purchased), localizedInteger(items.size))
            )
            WidgetProgress(purchased.toFloat() / items.size, thickness = 7.dp)
            items.sortedBy { it.isChecked }.take(visibleCount).forEach { item ->
                val note = item.note.orEmpty()
                val expanded = expandedNote == item.id
                val quantity = item.quantity?.let {
                    listOfNotNull(localizedDigits(shoppingNumber(it)), item.unit?.takeIf(String::isNotBlank)).joinToString(" ")
                } ?: note
                WidgetRecord(
                    title = item.name,
                    subtitle = listOfNotNull(
                        quantity.takeIf(String::isNotBlank),
                        stringResource(Res.string.shopping_purchased).takeIf { item.isChecked }
                    ).joinToString(" • "),
                    icon = if (item.isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    checked = item.isChecked,
                    onToggle = { viewModel.onIntent(ShoppingIntent.OnToggleItem(item)) },
                    value = if (item.estimatedPrice > 0) widgetAmount(item.estimatedPrice.toLong(), item.currencyCode) else null,
                    valueColor = if (item.isChecked) LocalFintrackColors.current.accent else LocalFintrackColors.current.text,
                    modifier = Modifier.combinedClickable(
                        onClick = { onEdit(item) },
                        onLongClickLabel = stringResource(Res.string.more_details),
                        onLongClick = if (note.isNotBlank()) ({ expandedNote = if (expanded) null else item.id }) else null
                    )
                )
                if (expanded && note.isNotBlank()) {
                    ContentText(note, Modifier.fillMaxWidth(), color = LocalFintrackColors.current.text2,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontSize = 13.sp))
                }
            }
            if (items.size > visibleCount) {
                TextButton(onClick = { visibleCount += 5 }) { Text(stringResource(Res.string.more_details)) }
            }
            if (visibleCount > 3 || expandedNote != null) items.filterNot { it.isChecked }.groupBy { it.currencyCode }.forEach { (code, pending) ->
                WidgetSummary(stringResource(Res.string.total_sum),
                    widgetAmount(pending.sumOf { it.estimatedPrice }.toLong(), code), LocalFintrackColors.current.accent)
            }
        }
    }
}

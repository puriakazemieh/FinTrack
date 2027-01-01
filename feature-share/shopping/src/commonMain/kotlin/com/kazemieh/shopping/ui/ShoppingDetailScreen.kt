package com.kazemieh.shopping.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.ShoppingItem
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.RecordDescription
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShoppingDetailSheet(
    item: ShoppingItem,
    category: String?,
    onDismiss: () -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    moveUp: (() -> Unit)?,
    moveDown: (() -> Unit)?
) {
    SheetFrame(
        title = item.name,
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(if (item.isChecked) Res.string.shopping_mark_unpurchased else Res.string.shopping_mark_purchased),
        onPrimaryClick = onToggle,
        trailingContent = {
            IconButton(onClick = onEdit) { Icon(DesignIcons.Pencil, stringResource(Res.string.edit)) }
            IconButton(onClick = onDelete) {
                Icon(DesignIcons.Trash2, stringResource(Res.string.delete), tint = MaterialTheme.colorScheme.error)
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RecordGroup {
                ShoppingDetailRow(stringResource(Res.string.record_purchase_sum),
                    shoppingMoney(item.estimatedPrice, item.currencyCode))
                item.quantity?.let { ShoppingDetailRow(stringResource(Res.string.shopping_quantity), shoppingNumber(it)) }
                item.unit?.let { ShoppingDetailRow(stringResource(Res.string.shopping_unit), it) }
                item.unitPrice?.let {
                    ShoppingDetailRow(stringResource(Res.string.shopping_unit_price), shoppingMoney(it, item.currencyCode))
                }
                category?.let { ShoppingDetailRow(stringResource(Res.string.review_expense_category), it) }
                ShoppingDetailRow(stringResource(Res.string.shopping_status),
                    stringResource(if (item.isChecked) Res.string.shopping_purchased else Res.string.shopping_not_purchased))
                if (item.tags.isNotEmpty()) {
                    ShoppingDetailRow(stringResource(Res.string.tags), item.tags.joinToString { it.name })
                }
                item.note?.takeIf { it.isNotBlank() }?.let { RecordDescription(stringResource(Res.string.label_note), it) }
                if (item.priority > 0) ShoppingDetailRow(stringResource(Res.string.shopping_sort_priority),
                    stringResource(Res.string.priority_high))
                item.reminderTime?.let { ShoppingDetailRow(stringResource(Res.string.reminder), DateUtils.formatTimestamp(it)) }
            }
            if (moveUp != null) TextButton(onClick = moveUp) {
                FintrackBodyMediumText(stringResource(Res.string.shopping_move_up))
            }
            if (moveDown != null) TextButton(onClick = moveDown) {
                FintrackBodyMediumText(stringResource(Res.string.shopping_move_down))
            }
        }
    }
}

@Composable
private fun ShoppingDetailRow(label: String, value: String) {
    RecordRow(label, showArrow = false) { FintrackBodyMediumText(value) }
}

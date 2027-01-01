package com.kazemieh.transaction.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.transaction.ui.add.AddTransactionBottomSheet
import com.kazemieh.transaction.ui.delete.DeleteTransactionBottomSheet

private enum class ReceiptAction { VIEW, EDIT, DELETE }

@Composable
fun TransactionReceiptFlow(
    transaction: TransactionWithRelations?,
    onDismiss: () -> Unit,
    onEdited: () -> Unit = {}
) {
    if (transaction == null) return
    var action by rememberSaveable(transaction.transaction.id) { mutableStateOf(ReceiptAction.VIEW) }

    if (action == ReceiptAction.EDIT) {
        AddTransactionBottomSheet(
            transactionWithRelations = transaction,
            onDismiss = onDismiss,
            transactionAdded = {
                onDismiss()
                onEdited()
            }
        )
    } else {
        TransactionDetailBottomSheet(
            transactionWithRelations = transaction,
            onEdit = { action = ReceiptAction.EDIT },
            onDelete = { action = ReceiptAction.DELETE },
            onDismiss = onDismiss
        )

        if (action == ReceiptAction.DELETE) {
            DeleteTransactionBottomSheet(
                transactionWithRelations = transaction,
                onDismiss = { action = ReceiptAction.VIEW },
                transactionDeleted = onDismiss
            )
        }
    }
}

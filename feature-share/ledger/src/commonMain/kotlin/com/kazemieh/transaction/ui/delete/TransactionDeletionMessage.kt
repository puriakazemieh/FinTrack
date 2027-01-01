package com.kazemieh.transaction.ui.delete

import androidx.compose.runtime.Composable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.TransactionSummary
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** Describe the saved record being deleted, never an unsaved edit of that record. */
@Composable
internal fun transactionDeletionMessage(
    transaction: Transaction,
    categoryName: String? = null,
    sourceName: String? = null,
    destinationName: String? = null
): String {
    val unit = Currency.valueOf(transaction.currencyCode).symbol
    val amount = if (LocalHideBalance.current) "••••••" else stringResource(Res.string.label_amount_with_unit, transaction.amount.toPersianPrice(), unit)
    val type = stringResource(when (transaction.type) {
        TransactionType.INCOME -> Res.string.income
        TransactionType.EXPENSE -> Res.string.payment
        TransactionType.TRANSFER -> Res.string.transfer
        TransactionType.ALL -> Res.string.transaction
    })
    val date = formatCalendarDate(transaction.timeStamp, LocalCalendarSystem.current)
    val summary = if (categoryName != null && sourceName != null) {
        val source = if (transaction.type == TransactionType.TRANSFER && destinationName != null)
            stringResource(Res.string.transfer_from_to_label, sourceName, destinationName) else sourceName
        stringResource(Res.string.delete_transaction_summary, type, amount, categoryName, source, date)
    } else {
        listOf(type, amount, date).joinToString(" • ")
    }
    return listOfNotNull(summary, transaction.description?.trim()?.takeIf { it.isNotEmpty() }).joinToString("\n")
}

@Composable
internal fun transactionDeletionWarning(transaction: Transaction?): String {
    if (transaction == null || transaction.type != TransactionType.EXPENSE || LocalHideBalance.current) {
        return stringResource(Res.string.delete_balance_warning)
    }
    val unit = Currency.valueOf(transaction.currencyCode).symbol
    val amount = stringResource(Res.string.label_amount_with_unit, transaction.amount.toPersianPrice(), unit)
    return stringResource(Res.string.delete_expense_warning, amount)
}

@Composable
internal fun TransactionRemovalSummary(saved: TransactionWithRelations) {
    FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        TransactionSummary(saved, recent = true)
    }
}

@Composable
internal fun transactionDeleteButtonColors() = ButtonDefaults.buttonColors(
    containerColor = LocalFintrackColors.current.destructiveAction,
    contentColor = Color.White
)

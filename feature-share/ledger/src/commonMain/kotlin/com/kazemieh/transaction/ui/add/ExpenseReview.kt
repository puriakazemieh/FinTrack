package com.kazemieh.transaction.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.balanceImpact
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** Preview only a new expense in the account currency, using the same delta as persistence. */
internal fun AddTransactionState.balanceAfterExpense(currency: String): Long? {
    if (transactionType != TransactionType.EXPENSE || oldTransaction != null || isSourceError) return null
    val account = source?.takeIf { it.currencyCode == currency } ?: return null
    val id = account.id ?: return null
    val amountValue = amount.toLongOrNull()?.takeIf { it > 0 } ?: return null
    val delta = Transaction(
        id = 0, amount = amountValue, currencyCode = currency, type = transactionType,
        categoryId = category?.id ?: 0, sourceId = id, timeStamp = timeStamp
    ).balanceImpact()[id] ?: return null
    if (delta < 0 && account.balance < Long.MIN_VALUE - delta) return null
    return account.balance + delta
}

@Composable
internal fun TransactionBalanceNote(state: AddTransactionState) {
    val currency = LocalCurrency.current
    val note = when (state.transactionType) {
        TransactionType.ALL -> null
        TransactionType.TRANSFER -> stringResource(Res.string.entry_transfer_note)
        TransactionType.INCOME -> state.source?.let { stringResource(Res.string.entry_income_note, it.name) }
        TransactionType.EXPENSE -> if (LocalHideBalance.current) null else {
            state.balanceAfterExpense(currency.code)?.let { projected ->
                stringResource(
                    Res.string.review_expense_after,
                    state.source?.name.orEmpty(),
                    MoneyFormatter.format(projected, currency = currency).withLRM()
                )
            }
        }
    } ?: return
    FintrackBodyMediumText(
        text = note,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large)
            .padding(14.dp)
    )
}

@Composable
internal fun TransferFeeField(state: AddTransactionState, onIntent: (AddTransactionIntent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val feeLabel = stringResource(Res.string.entry_fee)
        FintrackBodyMediumText(feeLabel, color = LocalFintrackColors.current.text2)
        BasicTextField(
            value = state.amountTransfer.orEmpty(),
            onValueChange = { value ->
                if (value.length <= 12 && value.all(Char::isDigit)) {
                    onIntent(AddTransactionIntent.SetAmountTransfer(value))
                }
            },
            enabled = !state.isLoading,
            singleLine = true,
            modifier = Modifier.weight(1f).padding(start = 12.dp).semantics { contentDescription = feeLabel },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            visualTransformation = NumberCommaTransformation(),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = LocalFintrackColors.current.text, textAlign = TextAlign.End
            ),
            cursorBrush = SolidColor(LocalFintrackColors.current.accent),
            decorationBox = { input ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
                    if (state.amountTransfer.isNullOrEmpty()) FintrackBodyMediumText(localizedDigits("0"))
                    input()
                }
            }
        )
    }
}

package com.kazemieh.transaction.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.NorthWest
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.balanceImpact
import com.kazemieh.common.util.DateUtils
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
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
internal fun ExpenseReview(state: AddTransactionState, onIntent: (AddTransactionIntent) -> Unit) {
    val colors = LocalFintrackColors.current
    val currency = LocalCurrency.current
    val space = LocalSpacing.current
    val projected = if (LocalHideBalance.current) null else state.balanceAfterExpense(currency.code)
    fun open(sheet: AddTransactionSheet) = onIntent(AddTransactionIntent.ToggleSheet(sheet))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(space.large)
    ) {
        FinancialSummaryCard(
            title = state.source?.let { stringResource(Res.string.review_expense_from, it.name) }
                ?: stringResource(Res.string.select_source),
            value = state.amount.toLongOrNull()?.let {
                MoneyFormatter.format(it, currency = currency, includeSymbol = false).withLRM()
            }.orEmpty(),
            modifier = Modifier.clickable(enabled = !state.isLoading) { open(AddTransactionSheet.SourcePicker) },
            titleIcon = { Icon(Icons.Default.NorthWest, null, Modifier.size(20.dp), tint = colors.onBalance) }
        )
        FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            Column(Modifier.padding(horizontal = space.large, vertical = 6.dp)) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    horizontalArrangement = Arrangement.spacedBy(space.mediumLarge),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FintrackBodyMediumText(stringResource(Res.string.review_expense_description), color = colors.text2)
                    BasicTextField(
                        value = state.description,
                        onValueChange = { if (it.length <= 250) onIntent(AddTransactionIntent.SetDescription(it)) },
                        enabled = !state.isLoading,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.text, fontSize = 15.sp, textAlign = TextAlign.End),
                        cursorBrush = SolidColor(colors.accent),
                        decorationBox = { input ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                if (state.description.isEmpty()) {
                                    FintrackBodyMediumText(stringResource(Res.string.hint_transaction_description), color = colors.text2)
                                }
                                input()
                            }
                        }
                    )
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(17.dp), tint = colors.text2)
                }
                ReviewPicker(stringResource(Res.string.review_expense_category),
                    state.category?.name ?: stringResource(Res.string.select_category),
                    !state.isLoading, state.isCategoryError) { open(AddTransactionSheet.CategoryPicker) }
                ReviewPicker(stringResource(Res.string.date), state.date ?: stringResource(Res.string.dp_today),
                    !state.isLoading) { open(AddTransactionSheet.DatePicker) }
                ReviewPicker(stringResource(Res.string.review_expense_time), DateUtils.formatTime(state.timeStamp),
                    !state.isLoading) { open(AddTransactionSheet.TimePicker) }
                ReviewPicker(stringResource(Res.string.review_expense_person),
                    state.persons.orEmpty().joinToString { it.name }.ifEmpty { stringResource(Res.string.review_expense_person_hint) },
                    !state.isLoading) { open(AddTransactionSheet.PersonPicker) }
                ReviewPicker(stringResource(Res.string.review_expense_tag),
                    state.tags.orEmpty().joinToString { it.name }.ifEmpty { stringResource(Res.string.select_tag) },
                    !state.isLoading) { open(AddTransactionSheet.TagPicker) }
            }
        }
        if (projected != null) {
            FintrackBodyMediumText(
                text = stringResource(Res.string.review_expense_after, state.source?.name.orEmpty(),
                    MoneyFormatter.format(projected, currency = currency).withLRM()),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().background(
                    MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large
                ).padding(14.dp)
            )
        }
    }
}

@Composable
internal fun ReviewPicker(label: String, value: String, enabled: Boolean, error: Boolean = false, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.mediumLarge),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyMediumText(label, color = colors.text2)
        FintrackBodyMediumText(value, modifier = Modifier.weight(1f), fontSize = 15.sp,
            textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold,
            color = if (error) MaterialTheme.colorScheme.error else colors.text)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(17.dp), tint = colors.text2)
    }
}

@Composable
internal fun EntrySelectors(state: AddTransactionState, onIntent: (AddTransactionIntent) -> Unit) {
    val transfer = state.transactionType == TransactionType.TRANSFER
    val enabled = !state.isLoading
    fun open(sheet: AddTransactionSheet) = onIntent(AddTransactionIntent.ToggleSheet(sheet))
    FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            if (!transfer) {
                ReviewPicker(stringResource(Res.string.review_expense_category),
                    state.category?.name ?: stringResource(Res.string.select_category),
                    enabled, state.isCategoryError) { open(AddTransactionSheet.CategoryPicker) }
            }
            ReviewPicker(stringResource(if (transfer) Res.string.entry_from else Res.string.entry_source),
                state.source?.name ?: stringResource(Res.string.select_source),
                enabled, state.isSourceError) { open(AddTransactionSheet.SourcePicker) }
            if (transfer) {
                ReviewPicker(stringResource(Res.string.label_to),
                    state.sourceEnd?.name ?: stringResource(Res.string.select_source),
                    enabled, state.isSourceEndError) { open(AddTransactionSheet.SourceEndPicker) }
                if (state.isReviewing) {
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
                            enabled = enabled,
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
            }
            ReviewPicker(stringResource(if (state.isReviewing) Res.string.date else Res.string.label_time),
                state.date ?: stringResource(Res.string.dp_today), enabled) { open(AddTransactionSheet.DatePicker) }
            if (state.isReviewing) {
                ReviewPicker(stringResource(Res.string.review_expense_time), DateUtils.formatTime(state.timeStamp),
                    enabled) { open(AddTransactionSheet.TimePicker) }
                if (!transfer) {
                    ReviewPicker(stringResource(Res.string.review_expense_tag),
                        state.tags.orEmpty().joinToString { it.name }.ifEmpty { stringResource(Res.string.select_tag) },
                        enabled) { open(AddTransactionSheet.TagPicker) }
                }
            }
        }
    }
}

@Composable
internal fun TransferOrIncomeReview(state: AddTransactionState, onIntent: (AddTransactionIntent) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FintrackSegmentedSelector(
            modifier = Modifier.padding(top = 2.dp),
            selectedType = state.transactionType,
            onTypeSelected = { if (it != state.transactionType) onIntent(AddTransactionIntent.SelectedType(it)) }
        )
        Box(Modifier.fillMaxWidth().clickable(enabled = !state.isLoading) {
            onIntent(AddTransactionIntent.ReturnToAmount)
        }) { AmountReadout(state) }
        EntrySelectors(state, onIntent)
        val note = if (state.transactionType == TransactionType.TRANSFER) stringResource(Res.string.entry_transfer_note)
            else state.source?.let { stringResource(Res.string.entry_income_note, it.name) }
        if (note != null) {
            FintrackBodyMediumText(
                text = note,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large)
                    .padding(14.dp)
            )
        }
    }
}

package com.kazemieh.debt.ui.list

import com.kazemieh.domain.usecase.ObserveMostUsedSourcesUseCase
import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.domain.usecase.ObserveMostUsedCategoriesUseCase
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.*
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
internal fun DebtSummaryCard(
    label: String,
    items: List<DebtWithRelations>,
    modifier: Modifier = Modifier,
    additionalReceivables: List<DebtWithRelations> = emptyList()
) {
    val colors = LocalFintrackColors.current
    val hidden = LocalHideBalance.current
    val totals = items.groupBy { it.debt.currencyCode }.entries.toList()
    val primary = totals.firstOrNull()
    FinancialSummaryCard(
        title = label,
        value = if (hidden) "••••••" else (primary?.value?.sumOf { it.debt.amount } ?: 0L).toPersianPrice(),
        unit = primary?.key?.let { localizedCurrencyUnit(Currency.valueOf(it)) } ?: localizedCurrencyUnit(),
        modifier = modifier,
        titleIcon = { Icon(DesignIcons.Handshake, null, tint = colors.onBalance) }
    ) {
        totals.drop(1).forEach { (code, records) ->
            FintrackLabelMediumText(debtMoney(records.sumOf { it.debt.amount }, code), color = colors.onBalance)
        }
        additionalReceivables.groupBy { it.debt.currencyCode }.forEach { (code, records) ->
            FintrackLabelMediumText(
                stringResource(Res.string.debt_list_receivable_total) + " · " +
                    debtMoney(records.sumOf { it.debt.amount }, code),
                color = colors.onBalance
            )
        }
    }
}

@Composable
internal fun DebtRecordCard(item: DebtWithRelations, onOpen: () -> Unit) {
    val colors = LocalFintrackColors.current
    val debt = item.debt
    val state = when {
        debt.isSettled && debt.type == DebtType.OWED_TO_ME -> Res.string.credit_collected
        debt.isSettled -> Res.string.debt_paid
        debt.type == DebtType.OWED_TO_ME -> Res.string.debt_list_receivable_label
        else -> Res.string.debt_list_payable_label
    }
    FintrackCard(Modifier.fillMaxWidth(), padding = 14.dp, onClick = onOpen) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(44.dp).background(colors.accentSoft, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) {
                Icon(if (debt.isSettled) DesignIcons.Check else DesignIcons.Handshake, null, tint = colors.accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FintrackTitleSmallText(item.person.name, fontWeight = FontWeight.Bold)
                FintrackLabelSmallText(
                    (debt.description?.takeIf { it.isNotBlank() } ?: stringResource(state)) +
                        " · " + debtDate(debt.dueDate ?: debt.date, short = true),
                    color = colors.text2, maxLines = 2
                )
                if (debt.isSettled && !debt.description.isNullOrBlank()) {
                    FintrackLabelSmallText(stringResource(state), color = colors.text2)
                }
            }
            FintrackLabelMediumText(widgetAmount(debt.amount, debt.currencyCode), fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(max = 125.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtDetailSheet(
    item: DebtWithRelations,
    onDismiss: () -> Unit,
    onPerson: (() -> Unit)?,
    onSettle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val debt = item.debt
    val receivable = debt.type == DebtType.OWED_TO_ME
    SheetFrame(
        title = item.person.name,
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = if (debt.isSettled) null
            else stringResource(if (receivable) Res.string.action_collect_credit else Res.string.action_pay_debt),
        onPrimaryClick = onSettle,
        trailingContent = {
            IconButton(onClick = onEdit) { Icon(DesignIcons.Pencil, stringResource(Res.string.edit)) }
            IconButton(onClick = onDelete) {
                Icon(DesignIcons.Trash2, stringResource(Res.string.delete), tint = MaterialTheme.colorScheme.error)
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RecordGroup {
                DebtDetailRow(stringResource(Res.string.debt_amount), debtMoney(debt.amount, debt.currencyCode))
                DebtDetailRow(stringResource(Res.string.label_type),
                    stringResource(if (receivable) Res.string.debt_list_receivable_label else Res.string.debt_list_payable_label))
                DebtDetailRow(stringResource(Res.string.date), debtDate(debt.date))
                debt.dueDate?.let { DebtDetailRow(stringResource(Res.string.debt_form_due), debtDate(it)) }
                item.source?.let { DebtDetailRow(stringResource(Res.string.entry_source), it.name) }
                item.category?.let { DebtDetailRow(stringResource(Res.string.review_expense_category), it.name) }
                debt.description?.takeIf { it.isNotBlank() }?.let { RecordDescription(stringResource(Res.string.debt_form_description), it) }
                if (item.tags.isNotEmpty()) DebtDetailRow(stringResource(Res.string.tags), item.tags.joinToString { it.name })
                if (debt.isSettled) DebtDetailRow(stringResource(Res.string.debt_status), stringResource(Res.string.debt_settled_tab))
            }
            if (onPerson != null) TextButton(onClick = onPerson) { Text(stringResource(Res.string.debt_person_profile)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtSettlementBottomSheet(
    sheetState: DebtSettlementSheetState,
    onSelectMode: (Boolean) -> Unit,
    onAmountChange: (String) -> Unit,
    onPostAsTransactionChange: (Boolean) -> Unit,
    onSourceSelected: (Source) -> Unit,
    onCategorySelected: (Category) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val item = sheetState.debt
    val debt = item.debt
    val colors = LocalFintrackColors.current
    val receivable = debt.type == DebtType.OWED_TO_ME
    val paymentDate = remember(debt.id) { Clock.System.now().toEpochMilliseconds() }
    var showSourcePicker by remember(debt.id) { mutableStateOf(false) }
    var showCategoryPicker by remember(debt.id) { mutableStateOf(false) }
    val editable = !sheetState.isSubmitting && !sheetState.stale
    val transactionType = if (receivable) TransactionType.INCOME else TransactionType.EXPENSE
    val observeMostUsedCategories = koinInject<ObserveMostUsedCategoriesUseCase>()
    val observeMostUsedSources = koinInject<ObserveMostUsedSourcesUseCase>()
    val mostUsedCategories by remember(observeMostUsedCategories, transactionType) {
        observeMostUsedCategories(transactionType)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val mostUsedSources by remember(observeMostUsedSources) { observeMostUsedSources() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    SheetFrame(
        title = stringResource(Res.string.debt_settlement_title, item.person.name),
        onDismiss = onDismiss,
        isFullScreen = true,
        closeAtEnd = true,
        gesturesEnabled = false,
        primaryButtonText = stringResource(if (receivable) Res.string.debt_collection_confirm else Res.string.debt_payment_confirm),
        primaryEnabled = editable && sheetState.amountToSettle != null,
        onPrimaryClick = onConfirm
    ) {
        Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FinancialSummaryCard(
                title = stringResource(if (receivable) Res.string.credit_current_amount else Res.string.debt_current_amount),
                value = if (LocalHideBalance.current) "••••••" else debt.amount.toPersianPrice(),
                unit = localizedCurrencyUnit(Currency.valueOf(debt.currencyCode)),
                titleIcon = { Icon(DesignIcons.Handshake, null, tint = colors.onBalance) }
            )
            if (debt.amount > 1) {
                Tabs(
                    listOf(stringResource(Res.string.debt_full_payment), stringResource(Res.string.debt_partial_payment)),
                    active = if (sheetState.partial) 1 else 0,
                    onChange = { if (editable) onSelectMode(it == 1) }
                )
            }
            RecordGroup {
                if (sheetState.partial && editable) {
                    RecordInput(
                        label = stringResource(Res.string.debt_payment_amount),
                        value = sheetState.partialAmount,
                        keyboard = androidx.compose.ui.text.input.KeyboardType.Number,
                        allowNumberCalculator = true,
                        transformation = NumberCommaTransformation(),
                        placeholder = stringResource(Res.string.label_zero),
                        showKeyboardOnRowTap = true,
                        onChange = onAmountChange
                    )
                } else {
                    DebtDetailRow(
                        stringResource(Res.string.debt_payment_amount),
                        debtMoney(sheetState.amountToSettle ?: 0, debt.currencyCode)
                    )
                }
                if (sheetState.postAsTransaction) {
                    RecordRow(stringResource(Res.string.loan_payment_account), onClick = if (editable) {
                        { showSourcePicker = true }
                    } else null) {
                        FintrackBodyMediumText(sheetState.selectedSource?.name ?: stringResource(Res.string.select_source))
                    }
                    RecordQuickChoices(
                        items = mostUsedSources.filter { it.currencyCode == debt.currencyCode },
                        name = { it.name },
                        selected = { it.id == sheetState.selectedSource?.id },
                        enabled = editable,
                        onSelect = onSourceSelected
                    )
                    sheetState.sourceError?.let { FintrackInlineFeedback(it.asString(), isError = true) }
                    RecordRow(stringResource(Res.string.review_expense_category), onClick = if (editable) {
                        { showCategoryPicker = true }
                    } else null) {
                        FintrackBodyMediumText(sheetState.selectedCategory?.name ?: stringResource(Res.string.select_category))
                    }
                    RecordQuickChoices(
                        items = mostUsedCategories,
                        name = { it.name },
                        selected = { it.id == sheetState.selectedCategory?.id },
                        enabled = editable,
                        onSelect = onCategorySelected
                    )
                    sheetState.categoryError?.let { FintrackInlineFeedback(it.asString(), isError = true) }
                }
                DebtDetailRow(stringResource(Res.string.date), debtDate(paymentDate, short = true))
                if (sheetState.partial && sheetState.partialAmount.isNotBlank() && sheetState.amountToSettle == null && !sheetState.stale) {
                    FintrackInlineFeedback(stringResource(Res.string.debt_payment_invalid_amount), isError = true)
                }
                RecordRow(
                    label = stringResource(Res.string.debt_register_transaction),
                    onClick = if (editable) { { onPostAsTransactionChange(!sheetState.postAsTransaction) } } else null
                ) {
                    FintrackBodyMediumText(stringResource(if (sheetState.postAsTransaction)
                        Res.string.debt_option_yes else Res.string.debt_option_no))
                }
            }
            sheetState.amountToSettle?.let { amount ->
                FintrackBodyMediumText(
                    stringResource(if (receivable) Res.string.credit_remaining_after_collection else Res.string.debt_remaining_after_payment) +
                        " · " + debtMoney(debt.amount - amount, debt.currencyCode),
                    Modifier.fillMaxWidth().background(colors.accentSoft, MaterialTheme.shapes.large).padding(14.dp),
                    color = colors.accent
                )
            }
            sheetState.formError?.let { FintrackInlineFeedback(it.asString(), isError = true) }
        }
    }

    if (showSourcePicker) SourcePickerBottomSheet(
        onSourceClick = { onSourceSelected(it); showSourcePicker = false },
        onDismiss = { showSourcePicker = false },
        showEditButton = false
    )
    if (showCategoryPicker) CategoryPickerBottomSheet(
        transactionType = transactionType,
        onCategoryClick = { onCategorySelected(it); showCategoryPicker = false },
        onDismiss = { showCategoryPicker = false },
        showEditButton = false
    )
}

@Composable
private fun DebtDetailRow(label: String, value: String) {
    RecordRow(label) { FintrackBodyMediumText(value) }
}

@Composable
private fun debtMoney(amount: Long, code: String) =
    if (LocalHideBalance.current) "••••••" else localizedDigits(amount.toPersianPrice()) + " " +
        localizedCurrencyUnit(Currency.valueOf(code))

@Composable
private fun debtDate(timestamp: Long, short: Boolean = false): String {
    val value = formatCalendarDate(timestamp, LocalCalendarSystem.current)
    return localizedDigits((if (short) value.substringBeforeLast(" / ") else value).replace(" / ", " "))
}

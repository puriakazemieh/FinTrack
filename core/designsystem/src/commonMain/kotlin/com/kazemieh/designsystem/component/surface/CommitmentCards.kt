package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.*
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T> RelatedRecordList(
    records: List<T>,
    id: ((T) -> Long)? = null,
    header: (@Composable () -> Unit)? = null,
    card: @Composable (T) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (header != null) item { header() }
        if (records.isEmpty()) item {
            FintrackBodyMediumText(
                stringResource(Res.string.msg_empty_list),
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                color = LocalFintrackColors.current.text2,
                textAlign = TextAlign.Center
            )
        }
        items(records, key = id) { card(it) }
    }
}

@Composable
fun CommitmentCard(
    title: String,
    icon: ImageVector,
    detail: String?,
    onOpen: (() -> Unit)?,
    amount: Long? = null,
    currencyCode: String = LocalCurrency.current.code,
    status: String? = null,
    progress: Float? = null,
    actions: (@Composable () -> Unit)? = null
) {
    val colors = LocalFintrackColors.current
    FintrackCard(Modifier.fillMaxWidth(), padding = 14.dp, onClick = onOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(44.dp).background(colors.accentSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, Modifier.size(21.dp), tint = colors.accent)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FintrackTitleSmallText(title, fontWeight = FontWeight.Bold, maxLines = 2)
                    detail?.takeIf(String::isNotBlank)?.let {
                        FintrackLabelSmallText(it, color = colors.text2, maxLines = 2)
                    }
                    status?.let { FintrackLabelSmallText(it, color = colors.text2) }
                }
                if (amount != null || actions != null) {
                    Column(
                        Modifier.widthIn(max = 112.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (amount != null) {
                            val hidden = LocalHideBalance.current
                            FintrackLabelMediumText(
                                if (hidden) "••••••" else localizedDigits(amount.toPersianPrice()),
                                fontWeight = FontWeight.Bold
                            )
                            if (!hidden) {
                                FintrackLabelSmallText(
                                    localizedCurrencyUnit(Currency.valueOf(currencyCode)), color = colors.text2
                                )
                            }
                        }
                        actions?.invoke()
                    }
                }
            }
            progress?.let {
                LinearProgressIndicator(
                    progress = { it.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = if (it > 1f) MaterialTheme.colorScheme.error else colors.accent,
                    trackColor = colors.divider
                )
            }
        }
    }
}

@Composable
fun DebtRecordCard(
    item: DebtWithRelations,
    compactPersonPreview: Boolean = false,
    actions: (@Composable () -> Unit)? = null,
    onOpen: () -> Unit
) {
    val debt = item.debt
    val status = stringResource(when {
        debt.isSettled && debt.type == DebtType.OWED_TO_ME -> Res.string.credit_collected
        debt.isSettled -> Res.string.debt_paid
        debt.type == DebtType.OWED_TO_ME -> Res.string.debt_list_receivable_label
        else -> Res.string.debt_list_payable_label
    })
    val description = debt.description?.takeIf(String::isNotBlank)
    val date = commitmentDate(debt.dueDate ?: debt.date)
    CommitmentCard(
        title = if (compactPersonPreview) description ?: status else item.person.name,
        icon = if (debt.isSettled) DesignIcons.Check else DesignIcons.Handshake,
        detail = if (compactPersonPreview) date else listOfNotNull(description, date).joinToString(" · "),
        status = if (compactPersonPreview) null else status,
        amount = debt.amount,
        currencyCode = debt.currencyCode,
        onOpen = onOpen,
        actions = actions
    )
}

@Composable
fun CheckRecordCard(check: Check, onOpen: () -> Unit) {
    val title = check.description?.takeIf(String::isNotBlank)
        ?: check.personName ?: stringResource(Res.string.label_unknown_person)
    val serial = check.serialNumber?.let { stringResource(Res.string.check_serial_short, localizedDigits(it)) }
    val status = stringResource(when (check.status) {
        CheckStatus.PENDING -> if (check.isIncoming) Res.string.check_in_tab else Res.string.check_out_tab
        CheckStatus.PASSED -> Res.string.check_paid_tab
        CheckStatus.REJECTED -> Res.string.label_check_status_returned
        CheckStatus.CANCELLED -> Res.string.label_check_status_cancelled
    })
    CommitmentCard(
        title, DesignIcons.Banknote, listOfNotNull(serial, commitmentDate(check.dueDate)).joinToString(" · "),
        onOpen, check.amount, check.currencyCode, status
    )
}

@Composable
fun FixedExpenseCard(
    expense: FixedExpense,
    dueDate: Long? = null,
    showFrequency: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val title = expense.title.ifBlank {
        expense.description?.takeIf(String::isNotBlank) ?: expense.categoryName ?: stringResource(Res.string.label_unknown)
    }
    val date = commitmentDate(dueDate ?: expense.nextDueDate)
    val frequency = if (showFrequency) stringResource(when (expense.recurrence) {
        RecurrenceType.DAILY -> Res.string.frequency_daily
        RecurrenceType.WEEKLY -> Res.string.frequency_weekly
        RecurrenceType.MONTHLY -> Res.string.frequency_monthly
        RecurrenceType.YEARLY -> Res.string.frequency_yearly
        RecurrenceType.CUSTOM -> Res.string.custom_date
        else -> Res.string.recurrence_none
    }) else null
    CommitmentCard(
        title, DesignIcons.Repeat,
        frequency?.let { stringResource(Res.string.fixed_posting_due, it, date) } ?: date,
        onClick, expense.amount, expense.currencyCode,
        status = if (expense.isActive) null else stringResource(Res.string.label_inactive)
    )
}

@Composable
fun InstallmentCommitmentCard(installment: Installment, onOpen: () -> Unit) {
    val total = installment.totalInstallments.coerceAtLeast(1)
    val paid = installment.paidInstallments.coerceIn(0, total)
    val detail = if (installment.isCompleted) stringResource(Res.string.installment_paid)
    else stringResource(
        Res.string.installment_number_of_total, localizedDigits((paid + 1).coerceAtMost(total).toString()),
        localizedDigits(total.toString())
    ) + " · " + commitmentDate(installment.nextDueDate)
    CommitmentCard(
        installment.title, DesignIcons.CalendarDays, detail, onOpen,
        installment.installmentAmount, installment.currencyCode, progress = paid.toFloat() / total
    )
}

@Composable
fun BudgetCommitmentCard(item: BudgetWithProgress, onOpen: (() -> Unit)?) {
    val budget = item.budget
    val remaining = budget.amount - item.spentAmount
    val status = if (LocalHideBalance.current) null else stringResource(
        if (remaining < 0) Res.string.budget_form_over else Res.string.budget_form_left,
        widgetAmount(kotlin.math.abs(remaining), budget.currencyCode)
    )
    CommitmentCard(
        item.category?.name ?: stringResource(Res.string.label_budgets), DesignIcons.Wallet, status, onOpen,
        budget.amount, budget.currencyCode, progress = item.progress
    )
}

@Composable
fun ShoppingCommitmentCard(item: ShoppingItem, onOpen: () -> Unit) {
    CommitmentCard(
        item.name, if (item.isChecked) DesignIcons.Check else DesignIcons.ShoppingCart, item.note, onOpen,
        item.estimatedPrice.toLong().takeIf { it != 0L }, item.currencyCode,
        status = if (item.isChecked) stringResource(Res.string.label_done) else null
    )
}

@Composable
private fun commitmentDate(timestamp: Long): String =
    localizedDigits(formatCalendarDayAndMonth(timestamp, LocalCalendarSystem.current))

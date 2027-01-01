package com.kazemieh.fixed_expense.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.FixedExpense
import com.kazemieh.common.model.RecurrenceType
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.RecordDescription
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.fixed_expense.ui.component.FixedExpensePostingAction
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
private fun FixedExpense.displayTitle(): String =
    title.ifBlank { description?.takeIf { it.isNotBlank() } ?: categoryName ?: stringResource(Res.string.label_unknown) }

@Composable
internal fun FixedExpenseCard(
    expense: FixedExpense,
    dueDate: Long?,
    showFrequency: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalFintrackColors.current
    val date = localizedDigits(formatCalendarDate(dueDate ?: expense.nextDueDate, LocalCalendarSystem.current)
        .substringBeforeLast(" / ").replace(" / ", " "))
    FintrackCard(Modifier.fillMaxWidth(), padding = 14.dp, onClick = onClick) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(44.dp).background(colors.accentSoft, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) {
                Icon(DesignIcons.Repeat, null, Modifier.size(21.dp), tint = colors.accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FintrackTitleSmallText(expense.displayTitle(), fontWeight = FontWeight.Bold)
                FintrackLabelSmallText(
                    when {
                        !expense.isActive -> stringResource(Res.string.label_inactive)
                        showFrequency -> stringResource(Res.string.fixed_posting_due, frequency(expense.recurrence), date)
                        else -> date
                    },
                    color = colors.text2
                )
            }
            FintrackLabelMediumText(widgetAmount(expense.amount, expense.currencyCode),
                Modifier.widthIn(max = 112.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FixedExpenseDetailSheet(
    expense: FixedExpense,
    state: FixedExpenseListState,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRegister: () -> Unit
) {
    val status = state.postingStatuses[expense.id]
    SheetFrame(
        title = expense.displayTitle(),
        onDismiss = onDismiss,
        closeAtEnd = true,
        trailingContent = {
            IconButton(onClick = onEdit) { Icon(DesignIcons.Pencil, stringResource(Res.string.edit)) }
            IconButton(onClick = onDelete) {
                Icon(DesignIcons.Trash2, stringResource(Res.string.delete), tint = MaterialTheme.colorScheme.error)
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FixedExpenseCard(expense, status?.periodDueDate, showFrequency = true)
            RecordGroup {
                FixedExpenseMetadata(expense)
                DetailRow(stringResource(Res.string.start), expenseDate(expense.startDate))
                expense.endDate?.let { DetailRow(stringResource(Res.string.label_end_date), expenseDate(it)) }
                if (expense.reminderEnabled) expense.reminderTime?.let {
                    DetailRow(stringResource(Res.string.reminder), expenseDate(it))
                }
                if (expense.tagNames.isNotEmpty()) DetailRow(stringResource(Res.string.tags), expense.tagNames.joinToString())
                if (expense.personNames.isNotEmpty()) {
                    DetailRow(stringResource(Res.string.label_related_persons), expense.personNames.joinToString())
                }
                expense.description?.takeIf { it.isNotBlank() }?.let { RecordDescription(stringResource(Res.string.description), it) }
            }
            FixedExpensePostingAction(
                status = status,
                busy = expense.id in state.postingIds,
                enabled = state.postingIds.isEmpty(),
                statusFailed = state.postingStatusFailed,
                feedback = state.postingMessages[expense.id],
                failed = expense.id in state.postingFailures,
                onRegister = onRegister
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FixedExpenseReviewSheet(
    expense: FixedExpense,
    dueDate: Long?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.review_fixed),
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.review_record),
        onPrimaryClick = onConfirm
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FixedExpenseCard(expense, dueDate)
            RecordGroup { FixedExpenseMetadata(expense) }
        }
    }
}

@Composable
private fun FixedExpenseMetadata(expense: FixedExpense) {
    DetailRow(stringResource(Res.string.entry_source), expense.sourceName ?: stringResource(Res.string.label_unknown))
    DetailRow(stringResource(Res.string.review_expense_category), expense.categoryName ?: stringResource(Res.string.label_unknown))
}

@Composable
private fun DetailRow(label: String, value: String) {
    RecordRow(label, showArrow = false) { FintrackBodyMediumText(value) }
}

@Composable
private fun expenseDate(timestamp: Long): String =
    localizedDigits(formatCalendarDate(timestamp, LocalCalendarSystem.current).replace(" / ", " "))

@Composable
private fun frequency(recurrence: RecurrenceType): String = stringResource(when (recurrence) {
    RecurrenceType.DAILY -> Res.string.frequency_daily
    RecurrenceType.WEEKLY -> Res.string.frequency_weekly
    RecurrenceType.MONTHLY -> Res.string.frequency_monthly
    RecurrenceType.YEARLY -> Res.string.frequency_yearly
    RecurrenceType.CUSTOM -> Res.string.custom_date
    else -> Res.string.recurrence_none
})

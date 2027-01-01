package com.kazemieh.check.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.check.ui.add.checkReminderLabel
import com.kazemieh.common.model.*
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
private fun checkTitle(check: Check) = check.description?.takeIf(String::isNotBlank)
    ?: check.personName ?: stringResource(Res.string.label_unknown_person)

@Composable
internal fun CheckRecordCard(check: Check, onOpen: () -> Unit) {
    val colors = LocalFintrackColors.current
    FintrackCard(Modifier.fillMaxWidth(), padding = 14.dp, onClick = onOpen) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(44.dp).background(colors.accentSoft, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) {
                Icon(DesignIcons.Banknote, null, tint = colors.accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FintrackTitleSmallText(checkTitle(check), fontWeight = FontWeight.Bold)
                val serial = check.serialNumber?.let {
                    stringResource(Res.string.check_serial_short, localizedDigits(it))
                }
                FintrackLabelSmallText(listOfNotNull(serial, checkDate(check.dueDate, short = true)).joinToString(" · "),
                    color = colors.text2)
                if (check.status != CheckStatus.PENDING) {
                    FintrackLabelSmallText(checkStatusLabel(check.status), color = colors.text2)
                }
            }
            FintrackLabelMediumText(widgetAmount(check.amount, check.currencyCode),
                modifier = Modifier.widthIn(max = 120.dp), fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckDetailSheet(
    check: Check,
    source: Source?,
    category: Category?,
    tags: List<Tag>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatus: () -> Unit
) {
    SheetFrame(
        title = checkTitle(check),
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxHeight(0.85f).navigationBarsPadding(),
        isFullScreen = true,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.label_check_change_status),
        onPrimaryClick = onStatus,
        trailingContent = {
            IconButton(onClick = onEdit) { Icon(DesignIcons.Pencil, stringResource(Res.string.edit)) }
            IconButton(onClick = onDelete) {
                Icon(DesignIcons.Trash2, stringResource(Res.string.delete), tint = MaterialTheme.colorScheme.error)
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RecordGroup {
                CheckDetailRow(stringResource(Res.string.amount), widgetAmount(check.amount, check.currencyCode))
                CheckDetailRow(stringResource(Res.string.label_type),
                    stringResource(if (check.isIncoming) Res.string.check_in_tab else Res.string.check_out_tab))
                check.serialNumber?.let { CheckDetailRow(stringResource(Res.string.check_serial_number), localizedDigits(it)) }
                check.personName?.let {
                    CheckDetailRow(stringResource(if (check.isIncoming) Res.string.check_issuer else Res.string.check_payee), it)
                }
                CheckDetailRow(stringResource(Res.string.label_issue_date), checkDate(check.date))
                CheckDetailRow(stringResource(Res.string.check_collection_date), checkDate(check.dueDate))
                source?.let { CheckDetailRow(stringResource(Res.string.entry_source), it.name) }
                category?.let { CheckDetailRow(stringResource(Res.string.review_expense_category), it.name) }
                if (tags.isNotEmpty()) CheckDetailRow(stringResource(Res.string.tags), tags.joinToString { it.name })
                CheckDetailRow(stringResource(Res.string.label_check_status_title), checkStatusLabel(check.status))
                if (check.reminderEnabled) CheckDetailRow(stringResource(Res.string.reminder), checkReminderLabel(check.reminderDaysBefore))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckStatusBottomSheet(
    check: Check,
    source: Source?,
    onStatusSelected: (CheckStatus, Boolean?) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by rememberSaveable(check.id, check.status) { mutableStateOf(check.status) }
    var record by rememberSaveable(check.id) { mutableStateOf(false) }
    val canRecord = check.status == CheckStatus.PENDING && selected == CheckStatus.PASSED
    val options = listOf(CheckStatus.PENDING, CheckStatus.PASSED, CheckStatus.REJECTED)
    SheetFrame(
        title = stringResource(Res.string.check_change_title),
        closeAtEnd = true,
        onDismiss = onDismiss,
        primaryButtonText = stringResource(if (selected == CheckStatus.PASSED) Res.string.check_confirm_clear else Res.string.check_confirm),
        primaryEnabled = selected != check.status,
        onPrimaryClick = { onStatusSelected(selected, record.takeIf { canRecord }) }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Tabs(
                tabs = listOf(Res.string.check_open_status_short, Res.string.check_clear_status_short, Res.string.check_return_status_short)
                    .map { stringResource(it) },
                active = options.indexOf(selected),
                onChange = { selected = options[it] }
            )
            RecordGroup {
                CheckDetailRow(stringResource(Res.string.check_serial_number),
                    check.serialNumber?.let { localizedDigits(it) } ?: stringResource(Res.string.check_no_number))
                CheckDetailRow(stringResource(Res.string.amount), widgetAmount(check.amount, check.currencyCode))
                source?.let { CheckDetailRow(stringResource(Res.string.entry_source), it.name) }
                if (source == null) check.personName?.let {
                    CheckDetailRow(stringResource(Res.string.label_counterparty), it)
                }
            }
            if (canRecord) {
                RecordGroup {
                    RecordSwitch(stringResource(Res.string.check_record_payment), record) { record = it }
                }
            }
            if (selected == CheckStatus.CANCELLED) {
                FintrackLabelMediumText(checkStatusLabel(selected), color = LocalFintrackColors.current.text2)
            } else if (selected == check.status && check.status != CheckStatus.CANCELLED) {
                TextButton(onClick = { selected = CheckStatus.CANCELLED }) {
                    Text(checkStatusLabel(CheckStatus.CANCELLED))
                }
            }
        }
    }
}

@Composable
private fun CheckDetailRow(label: String, value: String) {
    RecordRow(label, showArrow = false) { FintrackBodyMediumText(value) }
}

@Composable
private fun checkDate(timestamp: Long, short: Boolean = false): String {
    val value = formatCalendarDate(timestamp, LocalCalendarSystem.current)
    return localizedDigits((if (short) value.substringBeforeLast(" / ") else value).replace(" / ", " "))
}

@Composable
private fun checkStatusLabel(status: CheckStatus): String = stringResource(when (status) {
    CheckStatus.PENDING -> Res.string.label_check_status_ongoing
    CheckStatus.PASSED -> Res.string.check_paid_tab
    CheckStatus.REJECTED -> Res.string.label_check_status_returned
    CheckStatus.CANCELLED -> Res.string.label_check_status_cancelled
})

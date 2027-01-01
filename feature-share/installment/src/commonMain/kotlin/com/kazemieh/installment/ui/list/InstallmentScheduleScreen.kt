package com.kazemieh.installment.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.Installment
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.installment.ui.InstallmentIntent
import com.kazemieh.installment.ui.ScheduleRowStatus
import com.kazemieh.installment.ui.buildFullInstallmentSchedule
import com.kazemieh.installment.ui.remainingLoanBalance
import com.kazemieh.installment.ui.toDisplayInfo
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun InstallmentScheduleScreen(
    installment: Installment,
    canPay: Boolean,
    onRequestReview: (InstallmentIntent.MarkAsPaid) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFintrackColors.current
    val inset = LocalSpacing.current.pageInset
    val info = installment.toDisplayInfo()
    val rows = remember(installment) {
        val (paid, outstanding) = buildFullInstallmentSchedule(installment).partition { it.status == ScheduleRowStatus.PAID }
        outstanding + paid
    }
    val lastPaid = rows.lastOrNull { it.status == ScheduleRowStatus.PAID }
    val firstOutstanding = rows.firstOrNull { it.status != ScheduleRowStatus.PAID }
    var showActions by remember { mutableStateOf(false) }
    val payment = InstallmentIntent.MarkAsPaid(
        installment.id,
        stringResource(Res.string.payment_for, installment.title),
        stringResource(Res.string.notif_installment_title),
        stringResource(Res.string.notif_installment_desc, installment.title)
    )
    PlatformBackHandler(onBack = onDismiss)
    FintrackScreen(
        title = stringResource(Res.string.schedule_overview),
        onBack = onDismiss,
        trailingContent = {
            Box {
                IconButton(onClick = { showActions = true }) {
                    Icon(DesignIcons.Ellipsis, stringResource(Res.string.entity_actions, installment.title))
                }
                DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.edit)) }, onClick = {
                        showActions = false
                        onEdit()
                    })
                    DropdownMenuItem(text = { Text(stringResource(Res.string.delete)) }, onClick = {
                        showActions = false
                        onDelete()
                    })
                }
            }
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = inset, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                item {
                    FinancialSummaryCard(
                        title = stringResource(Res.string.loan_remaining) + " " + installment.title,
                        value = if (LocalHideBalance.current) "••••••" else installment.remainingLoanBalance.toPersianPrice(),
                        unit = localizedCurrencyUnit(Currency.valueOf(installment.currencyCode)),
                        modifier = Modifier.padding(bottom = 14.dp),
                        titleIcon = { Icon(DesignIcons.Calendar, null, tint = colors.onBalance) }
                    )
                }
                item {
                    FintrackCard(Modifier.fillMaxWidth().padding(bottom = 14.dp), padding = 12.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            WidgetSummary(
                                stringResource(Res.string.schedule_progress, localizedDigits(info.paidCount.toString()),
                                    localizedDigits(installment.totalInstallments.toString())),
                                stringResource(Res.string.percentage_format, localizedDigits(info.percentage.toString()))
                            )
                            Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(colors.divider)) {
                                Box(Modifier.fillMaxWidth(info.progress).fillMaxHeight().background(colors.accent))
                            }
                            lastPaid?.let {
                                FintrackLabelSmallText(stringResource(Res.string.loan_last_payment, installmentShortDate(it.dueDate)))
                            }
                        }
                    }
                }
                itemsIndexed(rows, key = { _, row -> row.number }) { index, row ->
                    val paid = row.status == ScheduleRowStatus.PAID
                    if (paid && rows.getOrNull(index - 1)?.status != ScheduleRowStatus.PAID) {
                        FintrackBodyMediumText(stringResource(Res.string.paid_installments),
                            Modifier.padding(vertical = 8.dp), fontWeight = FontWeight.Bold)
                    }
                    val previousInGroup = rows.getOrNull(index - 1)?.let { (it.status == ScheduleRowStatus.PAID) == paid } ?: false
                    val nextInGroup = rows.getOrNull(index + 1)?.let { (it.status == ScheduleRowStatus.PAID) == paid } ?: false
                    val shape = androidx.compose.foundation.shape.RoundedCornerShape(
                        topStart = if (previousInGroup) 0.dp else 22.dp,
                        topEnd = if (previousInGroup) 0.dp else 22.dp,
                        bottomStart = if (nextInGroup) 0.dp else 22.dp,
                        bottomEnd = if (nextInGroup) 0.dp else 22.dp
                    )
                    FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp, shape = shape) {
                        WidgetRecord(
                            title = stringResource(Res.string.loan_installment_label, localizedDigits(row.number.toString())),
                            modifier = Modifier.padding(horizontal = 14.dp),
                            subtitle = installmentShortDate(row.dueDate) +
                                if (paid) " · " + stringResource(Res.string.installment_status_paid) else "",
                            icon = if (paid) DesignIcons.Check else DesignIcons.Calendar,
                            value = widgetAmount(row.amount, installment.currencyCode)
                        )
                    }
                }
            }
            if (canPay && firstOutstanding != null) {
                ListAddButton(
                    label = stringResource(Res.string.loan_review_title, localizedDigits(firstOutstanding.number.toString())),
                    onClick = { onRequestReview(payment) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InstallmentPaymentReview(
    title: String,
    name: String,
    amount: Long,
    currency: Currency,
    dueDate: Long,
    source: String?,
    remaining: Long,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalFintrackColors.current
    val hidden = LocalHideBalance.current
    val unit = localizedCurrencyUnit(currency)
    SheetFrame(
        title = title,
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.review_pay),
        onPrimaryClick = onConfirm
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FintrackBodyMediumText(stringResource(Res.string.entry_amount_unit, unit), color = colors.text2)
                FintrackDisplayLargeText(if (hidden) "••••••" else amount.toPersianPrice(), color = colors.accentDeep)
            }
            RecordGroup {
                RecordRow(stringResource(Res.string.loan_review_name)) { FintrackBodyMediumText(name) }
                RecordRow(stringResource(Res.string.date)) { FintrackBodyMediumText(installmentShortDate(dueDate)) }
                source?.let { RecordRow(stringResource(Res.string.loan_payment_account)) { FintrackBodyMediumText(it) } }
            }
            FintrackBodyMediumText(
                stringResource(Res.string.review_balance) + " · " +
                    if (hidden) "••••••" else "${remaining.toPersianPrice()} $unit",
                Modifier.fillMaxWidth().background(colors.accentSoft, MaterialTheme.shapes.large).padding(14.dp),
                color = colors.accent
            )
        }
    }
}

@Composable
internal fun installmentShortDate(time: Long) =
    localizedDigits(formatCalendarDate(time, LocalCalendarSystem.current).substringBeforeLast(" / ").replace(" / ", " "))

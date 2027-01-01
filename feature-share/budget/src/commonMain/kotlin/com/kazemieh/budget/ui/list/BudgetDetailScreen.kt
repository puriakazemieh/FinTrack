package com.kazemieh.budget.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.designsystem.component.surface.TransactionSummary
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.calendarMonthName
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.util.DateUtils
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.ActionMenuItem
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.HeaderActionMenu
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.*
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal fun dailyAllowance(remaining: Long, from: Long, until: Long, now: Long, zone: TimeZone): Long? {
    if (now >= until || from >= until || remaining < 0) return null
    fun date(millis: Long) = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
    val days = date(maxOf(from, now)).daysUntil(date(until - 1)) + 1
    return remaining / days
}

@Composable
internal fun BudgetDetailScreen(
    item: BudgetWithProgress,
    expenses: List<TransactionWithRelations>?,
    failed: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit,
    onRetry: () -> Unit,
    onAll: (() -> Unit)?
) {
    val budget = item.budget
    val name = item.category?.name ?: stringResource(Res.string.label_unknown)
    val title = stringResource(Res.string.budget_detail_title, name)
    val colors = LocalFintrackColors.current
    val hidden = LocalHideBalance.current
    val currency = Currency.valueOf(budget.currencyCode)
    fun money(amount: Long, unit: Boolean = true) =
        if (hidden) "••••••" else MoneyFormatter.format(amount, currency, unit).withLRM()
    val periodEnd = if (budget.period == BudgetPeriod.MONTHLY) calendarMonthName(budget.startAt, CalendarSystem.JALALI) else null
    val remaining = budget.amount - item.spentAmount
    val percent = item.exactPercentage()
    val zone = TimeZone.currentSystemDefault()
    val (from, until) = budgetPeriodRange(budget.startAt, budget.period, zone)
    val daily = dailyAllowance(remaining, from, until, Clock.System.now().toEpochMilliseconds(), zone)
    val tint = when {
        remaining < 0 -> MaterialTheme.colorScheme.error
        percent > 80 -> com.kazemieh.designsystem.FintrackBudgetWarning
        else -> colors.accent
    }
    PlatformBackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().background(colors.bg0)) {
        FintrackScreen(
            title = title,
            onBack = onDismiss,
            trailingContent = {
                HeaderActionMenu(stringResource(Res.string.entity_actions, title)) { dismiss ->
                    ActionMenuItem(stringResource(Res.string.delete), DesignIcons.Trash2, destructive = true) {
                        dismiss()
                        onDelete()
                    }
                }
            }
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 2.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FinancialSummaryCard(
                        stringResource(Res.string.budget_detail_through, periodEnd ?: DateUtils.formatDate(until - 1)),
                        money(remaining, false), currency.symbol,
                        titleIcon = {
                            Icon(painterResource(FinTrackIcons.findIcon(item.category?.iconId).resource),
                                null, Modifier.size(22.dp), tint = colors.onBalance)
                        }
                    )
                    FintrackCard(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FintrackBodyLargeText(
                                    stringResource(Res.string.budget_detail_spent, money(item.spentAmount, false), money(budget.amount)),
                                    modifier = Modifier.weight(1f)
                                )
                                FintrackBodyMediumText(
                                    stringResource(Res.string.budget_detail_percent, percent.toLong().toPersianDigits(), "%"),
                                    color = tint
                                )
                            }
                            BudgetProgress(item, tint)
                            FintrackLabelSmallText(
                                stringResource(Res.string.budget_detail_left, (100L - percent).coerceAtLeast(0).toPersianDigits(), "%"),
                                color = colors.text2
                            )
                        }
                    }
                    if (daily != null && !hidden) {
                        FintrackBodyMediumText(
                            stringResource(Res.string.budget_detail_daily, money(daily), name),
                            modifier = Modifier.fillMaxWidth().background(
                                colors.accentSoft, MaterialTheme.shapes.large
                            ).padding(14.dp),
                            color = colors.accent
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FintrackBodyLargeText(
                            stringResource(Res.string.budget_detail_latest),
                            modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold
                        )
                        if (onAll != null) Text(stringResource(Res.string.all), Modifier.clickable(onClick = onAll), color = colors.accent)
                    }
                    when {
                        failed -> TextButton(onClick = onRetry) { Text(stringResource(Res.string.btn_retry)) }
                        expenses == null -> CircularProgressIndicator()
                        expenses.isEmpty() -> FintrackBodyMediumText(stringResource(Res.string.msg_no_transaction_found))
                        else -> FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) {
                                expenses.forEach { entry ->
                                    TransactionSummary(entry, Modifier.clickable { onTransactionClick(entry) }, recent = true)
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = onEdit, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.action, contentColor = colors.onAction)
                ) { Text(stringResource(Res.string.label_edit_budget), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

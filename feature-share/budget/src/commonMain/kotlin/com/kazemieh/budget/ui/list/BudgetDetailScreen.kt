package com.kazemieh.budget.ui.list

import androidx.compose.foundation.background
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
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.util.DateUtils
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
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
    onRetry: () -> Unit,
    onAll: (() -> Unit)?
) {
    val budget = item.budget
    val name = item.category?.name ?: stringResource(Res.string.label_unknown)
    val colors = LocalFintrackColors.current
    val hidden = LocalHideBalance.current
    val currency = Currency.valueOf(budget.currencyCode)
    fun money(amount: Long, unit: Boolean = true) =
        if (hidden) "••••••" else MoneyFormatter.format(amount, currency, unit).withLRM()
    val remaining = budget.amount - item.spentAmount
    val percent = item.exactPercentage()
    val zone = TimeZone.currentSystemDefault()
    val (from, until) = budgetPeriodRange(budget.startAt, budget.period, zone)
    val daily = dailyAllowance(remaining, from, until, Clock.System.now().toEpochMilliseconds(), zone)
    val tint = when {
        remaining < 0 -> MaterialTheme.colorScheme.error
        percent >= 80 -> com.kazemieh.designsystem.FintrackAmber
        else -> colors.accent
    }
    PlatformBackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().background(colors.bg0)) {
        FintrackScreen(title = stringResource(Res.string.budget_detail_title, name), onBack = onDismiss) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FinancialSummaryCard(
                        stringResource(Res.string.budget_detail_through, DateUtils.formatDate(until - 1)),
                        money(remaining, false), currency.symbol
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
                            Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp)).background(colors.divider)) {
                                Box(Modifier.fillMaxWidth(item.progress.coerceIn(0f, 1f)).fillMaxHeight().background(tint))
                            }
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
                                MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large
                            ).padding(14.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FintrackBodyLargeText(
                            stringResource(Res.string.budget_detail_latest),
                            modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold
                        )
                        if (onAll != null) TextButton(onClick = onAll) { Text(stringResource(Res.string.all)) }
                    }
                    when {
                        failed -> TextButton(onClick = onRetry) { Text(stringResource(Res.string.btn_retry)) }
                        expenses == null -> CircularProgressIndicator()
                        expenses.isEmpty() -> FintrackBodyMediumText(stringResource(Res.string.msg_no_transaction_found))
                        else -> FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) {
                                expenses.forEach { entry ->
                                    val tx = entry.transaction
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 62.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            painterResource(FinTrackIcons.findIcon(entry.category.iconId).resource), null,
                                            Modifier.size(42.dp).background(MaterialTheme.colorScheme.surfaceVariant,
                                                MaterialTheme.shapes.medium).padding(10.dp), tint = colors.text
                                        )
                                        Column(Modifier.weight(1f)) {
                                            FintrackBodyMediumText(tx.description?.takeIf { it.isNotBlank() } ?: name)
                                            FintrackLabelSmallText(
                                                entry.source.name + " • " + DateUtils.formatDate(tx.timeStamp) + " " + DateUtils.formatTime(tx.timeStamp),
                                                color = colors.text2
                                            )
                                        }
                                        FintrackBodyMediumText(
                                            if (hidden) "••••••" else MoneyFormatter.format(-tx.amount, Currency.valueOf(tx.currencyCode),
                                                includeSymbol = tx.currencyCode != budget.currencyCode).withLRM(),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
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

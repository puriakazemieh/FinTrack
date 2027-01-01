package com.kazemieh.designsystem.component.surface

import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.picker.FinTrackIcons
import androidx.compose.material3.Icon
import org.jetbrains.compose.resources.painterResource
import fintrack.core.designsystem.generated.resources.expense_widget
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.separateWithCommas
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_expense
import fintrack.core.designsystem.generated.resources.label_income
import fintrack.core.designsystem.generated.resources.this_month
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun currentActivityWindow(): LongRange =
    monthWindow(Clock.System.now(), LocalCalendarSystem.current, TimeZone.currentSystemDefault())

internal fun monthWindow(now: Instant, system: CalendarSystem, zone: TimeZone): LongRange {
    val date = now.toLocalDateTime(zone).date
    fun first(year: Int, month: Int): Long {
        val y = if (month == 13) year + 1 else year
        val m = if (month == 13) 1 else month
        return when (system) {
            CalendarSystem.JALALI -> JalaliCalendar(y, m, 1).toTimestamp(zone)
            CalendarSystem.GREGORIAN -> LocalDate(y, m, 1).atStartOfDayIn(zone).toEpochMilliseconds()
        }
    }
    val (year, month) = when (system) {
        CalendarSystem.JALALI -> JalaliCalendar.fromTimestamp(now.toEpochMilliseconds(), zone).let { it.year to it.month }
        CalendarSystem.GREGORIAN -> date.year to date.month.ordinal + 1
    }
    return first(year, month) until first(year, month + 1)
}

internal fun monthlyTotal(
    rows: Sequence<Transaction>, type: TransactionType, currencyCode: String, window: LongRange
): Long? {
    var total = 0L
    for (row in rows) {
        if (row.type != type || row.currencyCode != currencyCode || row.timeStamp !in window) continue
        if (row.amount < 0 || total > Long.MAX_VALUE - row.amount) return null
        total += row.amount
    }
    return total
}

@Composable
fun MonthlyActivityCard(items: List<TransactionWithRelations>, type: TransactionType, modifier: Modifier = Modifier, categoryIcon: Int? = null,
    symbol: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val currency = LocalCurrency.current
    val window = monthWindow(Clock.System.now(), LocalCalendarSystem.current, TimeZone.currentSystemDefault())
    val total = remember(items, type, currency.code, window) {
        monthlyTotal(items.asSequence().map { it.transaction }, type, currency.code, window)
    }
    val hasSymbol = categoryIcon != null || symbol != null
    val label = when {
        type == TransactionType.INCOME -> Res.string.label_income
        hasSymbol -> Res.string.expense_widget
        else -> Res.string.label_expense
    }
    val period = if (hasSymbol) activityMonthLabel(window.first) else stringResource(Res.string.this_month)
    FinancialSummaryCard(
        title = stringResource(label) + " " + period,
        titleIcon = symbol?.let { vector ->
            @Composable { Icon(vector, null, tint = LocalFintrackColors.current.onBalance) }
        } ?: categoryIcon?.let { id ->
            @Composable { Icon(painterResource(FinTrackIcons.findIcon(id).resource), null,
                tint = LocalFintrackColors.current.onBalance) }
        },
        value = when {
            LocalHideBalance.current -> "••••••"
            total == null -> "—"
            else -> localizedDigits(total.separateWithCommas())
        },
        unit = currency.symbol,
        modifier = modifier
    )
}

@Composable
fun activityCurrencyCode(): String = LocalCurrency.current.code

@Composable
fun activityMonthLabel(timestamp: Long): String {
    val zone = TimeZone.currentSystemDefault()
    return when (LocalCalendarSystem.current) {
        CalendarSystem.JALALI -> JalaliCalendar.fromTimestamp(timestamp, zone).monthString
        CalendarSystem.GREGORIAN -> localizedDigits(Instant.fromEpochMilliseconds(timestamp)
            .toLocalDateTime(zone).monthNumber.toString().padStart(2, '0'))
    }
}

package com.kazemieh.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.DateFilterHelper
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.common.model.ExpenseCategoryTotal
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackAmber
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.calendarMonthName
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.PieChart
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.component.PieChartItem
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import androidx.compose.material3.CircularProgressIndicator
import fintrack.core.designsystem.generated.resources.*
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExpenseReportScreen(
    onBack: () -> Unit,
    exportSheet: @Composable (TransactionFilterParams, () -> Unit) -> Unit,
    viewModel: ExpenseReportViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalFintrackColors.current
    val spacing = LocalSpacing.current
    val hidden = LocalHideBalance.current
    val preferredCurrency = LocalCurrency.current.code
    val currencyGroups = state.totals.groupBy { it.currencyCode }.entries
        .sortedWith(compareBy({ it.key != preferredCurrency }, { it.key }))
    val calendar = LocalCalendarSystem.current
    val periods = listOf(DateFilterType.THIS_WEEK, DateFilterType.THIS_MONTH, DateFilterType.THIS_YEAR)
    var selected by rememberSaveable { mutableStateOf(DateFilterType.THIS_MONTH) }
    var showExport by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(selected, calendar) {
        val (start, end) = expensePeriodBounds(selected, calendar)
        viewModel.onIntent(ExpenseReportIntent.ShowPeriod(start, end))
    }

    val labels = listOf(stringResource(Res.string.label_week), stringResource(Res.string.label_month_short),
        stringResource(Res.string.expense_report_year))
    val periodName = if (selected == DateFilterType.THIS_MONTH) {
        calendarMonthName(Clock.System.now().toEpochMilliseconds(), calendar)
    } else labels[periods.indexOf(selected)]

    FintrackScreen(title = stringResource(Res.string.expense_report_title), onBack = onBack) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = spacing.pageInset, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { Tabs(labels, periods.indexOf(selected), onChange = { selected = periods[it] }) }
                if (state.loading) item { CircularProgressIndicator() }
                if (state.failed) item {
                    FintrackButton(text = stringResource(Res.string.label_retry), onClick = {
                        val (start, end) = expensePeriodBounds(selected, calendar)
                        viewModel.onIntent(ExpenseReportIntent.ShowPeriod(start, end))
                    })
                }
                if (state.totals.isEmpty() && !state.loading && !state.failed) item {
                    FintrackCard(tone = CardTone.Strong, padding = 16.dp) {
                        Text(stringResource(Res.string.msg_no_transaction_found), color = colors.text2)
                    }
                }
                for ((code, totals) in currencyGroups) {
                    val currency = Currency.valueOf(code)
                    item(key = "total-$code") {
                        val total = sumExpenseAmounts(totals)
                        FinancialSummaryCard(
                            title = stringResource(Res.string.expense_report_period, periodName),
                            value = if (hidden) "••••••" else total?.let {
                                localizedDigits(MoneyFormatter.format(it, currency, false))
                            } ?: stringResource(Res.string.source_balance_out_of_range),
                            unit = localizedCurrencyUnit(currency),
                            titleIcon = { Icon(DesignIcons.Calendar, null, tint = colors.onBalance) }
                        )
                    }
                    if (!hidden && totals.any { it.amount > 0 }) item(key = "chart-$code") {
                        ExpenseBreakdown(totals.filter { it.amount > 0 })
                    }
                    item(key = "categories-$code") {
                        FintrackCard(padding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (item in totals) {
                                    Row(
                                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        val icon = FinTrackIcons.findIcon(item.iconId)
                                        Box(
                                            Modifier.size(36.dp).background(colors.accentSoft, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painterResource(icon.resource), null, Modifier.size(21.dp),
                                                tint = if (icon.isTintable) colors.accent else Color.Unspecified
                                            )
                                        }
                                        Text(item.name, modifier = Modifier.weight(1f))
                                        Text(widgetAmount(item.amount, code), style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FintrackButton(
                text = stringResource(Res.string.expense_report_export),
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.pageInset, vertical = 12.dp),
                enabled = !state.loading && !state.failed && state.query != null,
                onClick = { showExport = true }
            )
        }

        if (showExport) state.query?.let { exportSheet(it) { showExport = false } }
    }
}

@Composable
private fun ExpenseBreakdown(totals: List<ExpenseCategoryTotal>) {
    val colors = LocalFintrackColors.current
    val legendPalette = listOf(colors.accentDeep, FintrackAmber, FintrackBlue)
    val chart = totals.mapIndexed { index, item ->
        PieChartItem(
            item.categoryId, item.name, item.amount,
            color = legendPalette.getOrElse(index) {
                FinTrackPickerColors.rainbow().find { it.id == item.colorId }?.color ?: colors.accent
            }
        )
    }

    FintrackCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PieChart(
                data = chart,
                modifier = Modifier.weight(1f),
                radiusOuter = 64.dp,
                chartBarWidth = 18.dp,
                textDistanceExtra = 0.dp,
                showLegend = false,
                enableAnimation = false,
                showSliceLabels = false
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (category in chart) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).background(category.color ?: colors.accent, CircleShape))
                        Text(category.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun sumExpenseAmounts(totals: List<ExpenseCategoryTotal>): Long? {
    var total = 0L
    for (entry in totals) {
        if (entry.amount > 0L && total > Long.MAX_VALUE - entry.amount) return null
        if (entry.amount < 0L && total < Long.MIN_VALUE - entry.amount) return null
        total += entry.amount
    }
    return total
}

private fun expensePeriodBounds(type: DateFilterType, calendar: CalendarSystem): Pair<Long, Long> {
    val zone = TimeZone.currentSystemDefault()
    if (calendar == CalendarSystem.JALALI || type == DateFilterType.THIS_WEEK) {
        val range = checkNotNull(DateFilterHelper.getRange(type, timeZone = zone))
        return range.start to (range.end + 1)
    }
    val today = Clock.System.now().toLocalDateTime(zone).date
    val (start, end) = when {
        type == DateFilterType.THIS_YEAR ->
            LocalDate(today.year, 1, 1) to LocalDate(today.year + 1, 1, 1)
        today.monthNumber == 12 ->
            LocalDate(today.year, 12, 1) to LocalDate(today.year + 1, 1, 1)
        else -> LocalDate(today.year, today.monthNumber, 1) to LocalDate(today.year, today.monthNumber + 1, 1)
    }
    return start.atStartOfDayIn(zone).toEpochMilliseconds() to end.atStartOfDayIn(zone).toEpochMilliseconds()
}

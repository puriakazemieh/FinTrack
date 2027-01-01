package com.kazemieh.transaction.ui.report

import com.kazemieh.designsystem.LocalHideBalance
import androidx.compose.foundation.layout.heightIn
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.localizedInteger
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.LeadingIconStyle
import com.kazemieh.designsystem.component.surface.FintrackCard
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_amount_with_unit
import fintrack.core.designsystem.generated.resources.label_cashflow_calendar
import fintrack.core.designsystem.generated.resources.weekday_initials
import fintrack.core.designsystem.generated.resources.label_expense
import fintrack.core.designsystem.generated.resources.label_income
import fintrack.core.designsystem.generated.resources.label_monthly_trend
import fintrack.core.designsystem.generated.resources.label_net
import fintrack.core.designsystem.generated.resources.label_summary_period
import fintrack.core.designsystem.generated.resources.type_transfer
import fintrack.core.designsystem.generated.resources.unit_transaction
import fintrack.core.designsystem.generated.resources.transaction
import org.jetbrains.compose.resources.stringResource

@Composable
fun SummaryCard(
    state: TransactionReportState
) {
    val surfaceColors = LocalFintrackColors.current

    FintrackCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 16.dp
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintrackTitleLargeText(
                    text = stringResource(Res.string.label_summary_period),
                    modifier = Modifier.weight(1f)
                )
                FintrackLabelMediumText(
                    text = localizedCurrencyUnit(),
                    color = surfaceColors.accent
                )
            }

            Spacer(Modifier.height(10.dp))

            val filterType = state.filterParams.type
            if (filterType == null || filterType == TransactionType.ALL.count) {
                val chart: @Composable () -> Unit = {
                    Box(contentAlignment = Alignment.Center) {
                        MiniDonut(
                            income = state.totalIncome,
                            expense = state.totalExpense,
                            transfer = state.totalTransfer,
                            modifier = Modifier.size(106.dp)
                        )
                        if (state.endReached) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                FintrackTitleLargeText(localizedInteger(state.items.size))
                                FintrackLabelSmallText(stringResource(if (state.items.size == 1) Res.string.transaction else Res.string.unit_transaction).trim())
                            }
                        }
                    }
                }
                val summary: @Composable (Modifier) -> Unit = { modifier ->
                    Column(
                        modifier = modifier,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryRow(
                            label = stringResource(Res.string.label_income),
                            value = state.totalIncome,
                            color = surfaceColors.accent
                        )
                        SummaryRow(
                            label = stringResource(Res.string.label_expense),
                            value = state.totalExpense,
                            color = MaterialTheme.colorScheme.error
                        )
                        SummaryRow(
                            label = stringResource(Res.string.type_transfer),
                            value = state.totalTransfer,
                            color = FintrackBlue
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 4.dp),
                            color = surfaceColors.divider
                        )
                        SummaryRow(
                            label = stringResource(Res.string.label_net),
                            valueStr = state.balance,
                            color = if (state.isPositiveBalance) surfaceColors.accent else MaterialTheme.colorScheme.error,
                            isBold = true
                        )
                    }
                }
                val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                    if (maxWidth < 122.dp + 173.dp * fontScale) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            chart()
                            summary(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            chart()
                            summary(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                val (label, value, color) = when (filterType) {
                    TransactionType.INCOME.count -> Triple(
                        stringResource(Res.string.label_income),
                        state.totalIncome,
                        surfaceColors.accent
                    )

                    TransactionType.EXPENSE.count -> Triple(
                        stringResource(Res.string.label_expense),
                        state.totalExpense,
                        MaterialTheme.colorScheme.error
                    )

                    TransactionType.TRANSFER.count -> Triple(
                        stringResource(Res.string.type_transfer),
                        state.totalTransfer,
                        FintrackBlue
                    )

                    else -> Triple("", 0L, surfaceColors.text)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                        FintrackTitleSmallText(text = label, color = surfaceColors.text)
                    }
                    FintrackTitleLargeText(
                        text = stringResource(
                            Res.string.label_amount_with_unit,
                            value.toPersianPrice(),
                            localizedCurrencyUnit()
                        ),
                        color = color,
                        fontWeight = FontWeight.W700
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: Long = 0,
    valueStr: String? = null,
    color: Color,
    isBold: Boolean = false
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        FintrackLabelSmallText(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = surfaceColors.text,
            modifier = Modifier.weight(1f)
        )
        val text = valueStr ?: value.toPersianPrice()
        FintrackTitleSmallText(
            text = localizedDigits(text),
            fontSize = 14.sp,
            fontWeight = if (isBold) FontWeight.W700 else FontWeight.W600,
            color = color
        )
    }
}

@Composable
private fun MiniDonut(income: Long, expense: Long, transfer: Long, modifier: Modifier = Modifier) {
    val surfaceColors = LocalFintrackColors.current
    val total = (income + expense + transfer).coerceAtLeast(1)
    val incomePct = (income.toFloat() / total).coerceIn(0f, 1f)
    val expensePct = (expense.toFloat() / total).coerceIn(0f, 1f)
    val transferPct = (transfer.toFloat() / total).coerceIn(0f, 1f)

    val expenseColor = MaterialTheme.colorScheme.error
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeWidth = 11.dp.toPx()
        drawArc(
            color = surfaceColors.divider,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth)
        )

        var currentAngle = -90f

        // Income arc
        if (incomePct > 0) {
            drawArc(
                color = surfaceColors.accent,
                startAngle = currentAngle,
                sweepAngle = incomePct * 360f * 0.95f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            currentAngle += (incomePct * 360f * 0.95f) + (if (expensePct > 0 || transferPct > 0) 5f else 0f)
        }

        // Expense arc
        if (expensePct > 0) {
            drawArc(
                color = expenseColor,
                startAngle = currentAngle,
                sweepAngle = expensePct * 360f * 0.95f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            currentAngle += (expensePct * 360f * 0.95f) + (if (transferPct > 0) 5f else 0f)
        }

        // Transfer arc
        if (transferPct > 0) {
            drawArc(
                color = FintrackBlue,
                startAngle = currentAngle,
                sweepAngle = transferPct * 360f * 0.95f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun CategoryStrip(
    state: TransactionReportState
) {
    val surfaceColors = LocalFintrackColors.current
    val topCats = state.categorySums.sortedByDescending { it.totalAmount }
    if (topCats.isEmpty()) return

    val maxAmount = topCats.first().totalAmount.coerceAtLeast(1)

    FintrackCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            topCats.forEach { cat ->
                val isIncome = cat.type == TransactionType.INCOME
                val isTransfer = cat.type == TransactionType.TRANSFER
                val amountColor = when {
                    isIncome -> surfaceColors.accent
                    isTransfer -> FintrackBlue
                    else -> MaterialTheme.colorScheme.error
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FinTrackLeadingIcon(
                            colorId = cat.colorId,
                            iconId = cat.iconId,
                            style = LeadingIconStyle.TintOnly,
                            size = 18.dp,
                            iconSize = 17.dp
                        )
                        FintrackLabelSmallText(
                            text = cat.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = surfaceColors.text,
                            modifier = Modifier.weight(1f)
                        )
                        FintrackLabelSmallText(
                            text = localizedDigits(cat.totalAmount.toPersianPrice()),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = amountColor
                        )
                    }

                    val progress = (cat.totalAmount.toFloat() / maxAmount).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(surfaceColors.divider)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(amountColor)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Grouped income/expense bars for the last few Persian months, so the user can see the trend at a
 * glance. Hidden until there is at least one month with activity. Built with plain layout (bar
 * heights via fractional fillMaxHeight) rather than a Canvas, so it stays theme-aware and cheap.
 */
@Composable
fun MonthlyTrendCard(
    state: TransactionReportState
) {
    val surfaceColors = LocalFintrackColors.current
    val trend = state.monthlyTrend
    if (trend.isEmpty() || trend.all { it.income == 0L && it.expense == 0L }) return

    val maxValue = trend.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L)

    FintrackCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FintrackLabelMediumText(
                text = stringResource(Res.string.label_monthly_trend),
                color = surfaceColors.text2
            )

            // Keep the whole year visible at the reference width. Larger text can still scroll.
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                val gap = 5.dp
                val monthWidth = ((maxWidth - gap * (trend.size - 1)) / trend.size)
                    .coerceAtLeast(21.dp * fontScale.coerceAtLeast(1f))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(154.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.Bottom
                ) {
                    trend.forEach { point ->
                        val summary = listOf(
                            point.label,
                            stringResource(Res.string.label_income), point.income.toPersianPrice(),
                            stringResource(Res.string.label_expense), point.expense.toPersianPrice()
                        ).joinToString(" ")
                        Column(
                            modifier = Modifier.width(monthWidth).fillMaxHeight().semantics {
                                contentDescription = summary
                            },
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                TrendBar(
                                    fraction = point.income.toFloat() / maxValue,
                                    color = surfaceColors.accent,
                                    modifier = Modifier.weight(1f)
                                )
                                TrendBar(
                                    fraction = point.expense.toFloat() / maxValue,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            FintrackLabelSmallText(
                                text = localizedInteger(point.month),
                                fontSize = 11.sp,
                                color = surfaceColors.text3
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TrendLegend(color = surfaceColors.accent, label = stringResource(Res.string.label_income))
                TrendLegend(color = MaterialTheme.colorScheme.error, label = stringResource(Res.string.label_expense))
            }
        }
    }
}

@Composable
private fun TrendBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    // Give any non-zero month a visible sliver so a tiny month isn't indistinguishable from empty.
    val f = fraction.coerceIn(0f, 1f)
    val height = if (f > 0f) f.coerceAtLeast(0.03f) else 0f
    Box(
        modifier = modifier
            .fillMaxHeight(height)
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
            .background(color)
    )
}

@Composable
private fun TrendLegend(color: Color, label: String) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        FintrackLabelSmallText(text = label, fontSize = 12.sp, color = surfaceColors.text3)
    }
}

/**
 * A compact cashflow entry point for the selected Persian month. Expanding it reveals the
 * per-day calendar, keeping the transaction page focused while preserving calendar detail.
 */
@Composable
fun CashflowCalendarCard(
    state: TransactionReportState
) {
    val surfaceColors = LocalFintrackColors.current
    val cashflow = state.monthlyCashflow ?: return
    var expanded by remember(cashflow.year, cashflow.month) { mutableStateOf(false) }

    val weekdays = stringResource(Res.string.weekday_initials).split(",")
    // Leading blanks for the offset, then one cell per day, padded to a full final week.
    val totalCells = cashflow.firstWeekdayOffset + cashflow.daysInMonth
    val rows = ((totalCells + 6) / 7)

    FintrackCard(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        padding = 14.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(DesignIcons.CalendarDays, null, tint = surfaceColors.accent)
                Spacer(Modifier.width(10.dp))
                FintrackLabelMediumText(
                    text = stringResource(Res.string.label_cashflow_calendar, cashflow.monthLabel),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    color = surfaceColors.text
                )
                Icon(
                    imageVector = if (expanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown,
                    contentDescription = null,
                    tint = surfaceColors.accent
                )
            }

            if (expanded) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEachIndexed { index, wd ->
                        FintrackLabelSmallText(
                            text = wd,
                            fontSize = 15.sp,
                            color = if (index == 6) MaterialTheme.colorScheme.error else surfaceColors.text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val day = cellIndex - cashflow.firstWeekdayOffset + 1
                            if (day in 1..cashflow.daysInMonth) {
                                CashflowDayCell(
                                    day = day,
                                    net = if (LocalHideBalance.current) null else cashflow.netByDay[day],
                                    friday = col == 6,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashflowDayCell(day: Int, net: Long?, friday: Boolean, modifier: Modifier = Modifier) {
    val surfaceColors = LocalFintrackColors.current
    val (bg, fg) = when {
        net == null || net == 0L -> surfaceColors.cardSurface to
            (if (friday) MaterialTheme.colorScheme.error else surfaceColors.text)
        net > 0L -> surfaceColors.action to surfaceColors.onAction
        else -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    }
    val label = localizedInteger(day)
    val description = localizedDigits(listOfNotNull(label, net?.toPersianPrice()).joinToString(" "))
    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .semantics {
                contentDescription = description
            }
            .clip(RoundedCornerShape(14.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        FintrackLabelSmallText(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}


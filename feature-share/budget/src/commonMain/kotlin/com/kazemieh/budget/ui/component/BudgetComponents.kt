package com.kazemieh.budget.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.persiandatetime.extensions.dayOfWeekIndex
import com.kazemieh.common.persiandatetime.extensions.isLeapYear
import com.kazemieh.common.persiandatetime.extensions.monthLength
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.WidgetProgress
import com.kazemieh.designsystem.component.surface.WidgetSummary
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.MoneyText
import fintrack.core.designsystem.generated.resources.*
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
fun BudgetHero(
    totalBudget: Long,
    usedBudget: Long,
    period: BudgetPeriod,
    modifier: Modifier = Modifier
) {
    val progress = if (totalBudget > 0) usedBudget.toFloat() / totalBudget else 0f
    val remaining = (totalBudget - usedBudget).coerceAtLeast(0)
    val daysRemaining = remember(period) { calculateDaysRemaining(period) }

    FintrackCard(
        modifier = modifier.fillMaxWidth(),
        padding = 18.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
                CircularProgress(progress = progress)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FintrackTitleLargeText(
                        text = (progress * 100).toInt().toLong().toPersianDigits(),
                        fontWeight = FontWeight.Bold
                    )
                    FintrackLabelSmallText(text = stringResource(Res.string.label_budget_consumed))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                FintrackLabelSmallText(text = stringResource(Res.string.label_total_budget))
                MoneyText(amount = totalBudget, size = 20)

                Spacer(modifier = Modifier.height(8.dp))

                FintrackLabelSmallText(text = stringResource(Res.string.label_remaining))
                MoneyText(amount = remaining, size = 16, color = FintrackGreen)

                Spacer(modifier = Modifier.height(6.dp))
                FintrackLabelSmallText(
                    text = stringResource(Res.string.label_days_remaining, daysRemaining.toLong().toPersianDigits()),
                    color = FintrackAmber
                )
            }
        }
    }
}

private fun calculateDaysRemaining(period: BudgetPeriod): Int {
    val now = Clock.System.now()
    val timeZone = TimeZone.currentSystemDefault()
    val pNow = now.toPersianDateTime(timeZone)

    return when (period) {
        BudgetPeriod.DAILY -> 1
        BudgetPeriod.WEEKLY -> {
            val daysToSaturday = (pNow.dayOfWeekIndex) % 7
            7 - daysToSaturday
        }
        BudgetPeriod.MONTHLY -> {
            pNow.monthLength() - pNow.day + 1
        }
        BudgetPeriod.YEARLY -> {
            // Simplified: calculate days until end of year
            val daysInMonths = if (pNow.isLeapYear()) {
                listOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 30)
            } else {
                listOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
            }
            var remaining = daysInMonths[pNow.month - 1] - pNow.day + 1
            for (m in pNow.month until 12) {
                remaining += daysInMonths[m]
            }
            remaining
        }
    }
}

@Composable
fun BudgetPeriodSelector(
    selectedPeriod: BudgetPeriod,
    onPeriodSelected: (BudgetPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    FintrackCard(padding = 14.dp, modifier = modifier) {
        Column {
            FintrackLabelMediumText(text = stringResource(Res.string.label_budget_period))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BudgetPeriod.entries.forEach { period ->
                    val labelRes = when (period) {
                        BudgetPeriod.DAILY -> Res.string.label_budget_period_daily
                        BudgetPeriod.WEEKLY -> Res.string.label_budget_period_weekly
                        BudgetPeriod.MONTHLY -> Res.string.label_budget_period_monthly
                        BudgetPeriod.YEARLY -> Res.string.label_budget_period_yearly
                    }
                    Chip(
                        active = selectedPeriod == period,
                        onClick = { onPeriodSelected(period) },
                        modifier = Modifier.weight(1f)
                    ) {
                        FintrackLabelSmallText(text = stringResource(labelRes))
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetRow(
    budgetProgress: BudgetWithProgress,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFintrackColors.current
    val ink = when {
        budgetProgress.progress > 1f -> MaterialTheme.colorScheme.error
        budgetProgress.progress >= 0.8f -> FintrackAmber
        else -> colors.accent
    }
    Column(modifier.fillMaxWidth().clickable(onClick = onEdit).heightIn(min = 48.dp)) {
        WidgetSummary(
            budgetProgress.category?.name ?: stringResource(Res.string.label_unknown),
            stringResource(Res.string.percentage_format, localizedInteger(budgetProgress.exactPercentage())),
            if (budgetProgress.progress >= 0.8f) ink else colors.text
        )
        val fill = if (budgetProgress.progress in 0.8f..1f) FintrackBudgetWarning else ink
        WidgetProgress(budgetProgress.progress, fill, thickness = 7.dp)
    }
}

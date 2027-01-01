package com.kazemieh.budget.ui

import androidx.compose.runtime.Composable
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.model.BudgetPeriod
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun periodLabel(period: BudgetPeriod) = stringResource(when (period) {
    BudgetPeriod.DAILY -> Res.string.label_budget_period_daily
    BudgetPeriod.WEEKLY -> Res.string.label_budget_period_weekly
    BudgetPeriod.MONTHLY -> Res.string.label_budget_period_monthly
    BudgetPeriod.YEARLY -> Res.string.label_budget_period_yearly
})

internal fun BudgetPeriod.filterType() = when (this) {
    BudgetPeriod.DAILY -> DateFilterType.TODAY
    BudgetPeriod.WEEKLY -> DateFilterType.THIS_WEEK
    BudgetPeriod.MONTHLY -> DateFilterType.THIS_MONTH
    BudgetPeriod.YEARLY -> DateFilterType.THIS_YEAR
}

internal fun DateFilterType?.period() = when (this) {
    DateFilterType.TODAY, DateFilterType.YESTERDAY, DateFilterType.TOMORROW -> BudgetPeriod.DAILY
    DateFilterType.THIS_WEEK, DateFilterType.LAST_WEEK, DateFilterType.NEXT_WEEK -> BudgetPeriod.WEEKLY
    DateFilterType.THIS_YEAR, DateFilterType.LAST_YEAR, DateFilterType.NEXT_YEAR -> BudgetPeriod.YEARLY
    else -> BudgetPeriod.MONTHLY
}

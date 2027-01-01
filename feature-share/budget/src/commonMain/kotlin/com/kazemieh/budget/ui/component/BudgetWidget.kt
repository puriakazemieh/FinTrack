package com.kazemieh.budget.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.toPersianDigits
import com.kazemieh.budget.ui.list.BudgetViewModel
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.formatCalendarDayAndMonth
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BudgetWidget(
    viewModel: BudgetViewModel = koinViewModel(),
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    onEditBudget: (com.kazemieh.common.model.BudgetWithProgress) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAllBudgets by remember { mutableStateOf(false) }

    val budgets = state.dailyBudgets + state.weeklyBudgets + state.monthlyBudgets + state.yearlyBudgets
    val overCount = budgets.count { it.progress > 1f }
    // Surface the budgets closest to (or over) their limit first — that's what needs attention.
    val mostUsed = budgets.sortedByDescending { it.progress }

    WidgetCard(
        dashboard = true,
        bodyPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        title = stringResource(Res.string.label_budgets),
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        if (budgets.isEmpty()) {
            WidgetEmptyState(
                icon = Icons.Default.PieChart,
                text = stringResource(Res.string.budget_empty)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val expandLabel = stringResource(if (showAllBudgets) Res.string.a11y_close else Res.string.view_all)
                Column(
                    Modifier.fillMaxWidth().clickable(enabled = mostUsed.size > 2, onClickLabel = expandLabel) {
                        showAllBudgets = !showAllBudgets
                    },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val calendar = LocalCalendarSystem.current
                    if (overCount > 0) {
                        FintrackLabelSmallText(stringResource(Res.string.label_over_count, overCount), color = FintrackRed)
                    }
                    budgets.groupBy { it.budget.currencyCode }.forEach { (code, group) ->
                        val total = group.sumOf { it.budget.amount }
                        val spent = group.sumOf { it.spentAmount }
                        val ink = if (spent > total) MaterialTheme.colorScheme.error else LocalFintrackColors.current.accent
                        val periodLabel = if (calendar == CalendarSystem.JALALI &&
                            group.all { it.budget.period == BudgetPeriod.MONTHLY }) {
                            val month = formatCalendarDayAndMonth(group.first().budget.startAt, calendar).substringAfter(' ')
                            stringResource(Res.string.dashboard_budget_month_left, month)
                        } else stringResource(Res.string.widget_budget_left)
                        WidgetSummary(periodLabel, widgetAmount(total - spent, code), ink)
                        WidgetProgress(if (total > 0) spent.toFloat() / total else 0f, ink, thickness = 7.dp)
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.budget_detail_spent, widgetAmount(spent, code), widgetAmount(total, code)),
                            fontSize = 12.sp, color = LocalFintrackColors.current.text2
                        )
                    }
                }
                val itemsToShow = if (showAllBudgets) mostUsed.size else 2
                mostUsed.take(itemsToShow).forEach { budgetProgress ->
                    BudgetRow(
                        budgetProgress = budgetProgress,
                        onEdit = { onEditBudget(budgetProgress) }
                    )
                }


            }
        }
    }
}

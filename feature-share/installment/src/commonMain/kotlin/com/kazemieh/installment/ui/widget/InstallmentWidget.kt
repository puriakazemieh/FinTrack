package com.kazemieh.installment.ui.widget

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.WidgetSummary
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.formatCalendarDayAndMonth
import com.kazemieh.installment.ui.InstallmentIntent
import com.kazemieh.installment.ui.InstallmentViewModel
import com.kazemieh.installment.ui.ScheduledInstallment
import com.kazemieh.installment.ui.remainingLoanBalance
import com.kazemieh.installment.ui.toDisplayInfo
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.installment_number_of_total
import fintrack.core.designsystem.generated.resources.installment_widget_title
import fintrack.core.designsystem.generated.resources.msg_empty_list
import fintrack.core.designsystem.generated.resources.widget_loan_remaining
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InstallmentWidget(
    viewModel: InstallmentViewModel = koinViewModel(),
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onIntent(InstallmentIntent.Init)
    }

    WidgetCard(
        dashboard = true,
        bodyPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        title = stringResource(Res.string.installment_widget_title),
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        // The widget shows one actionable, nearest due date per installment plan.
        val displayItems = (state.overdue + state.upcomingMonth + state.future)
            .sortedBy { it.dueDate }
            .distinctBy { it.installmentWithRelations.installment.id }
            .take(3)
        if (displayItems.isEmpty()) {
            WidgetEmptyState(
                icon = DesignIcons.CalendarDays,
                text = stringResource(Res.string.msg_empty_list)
            )
        } else {
            displayItems.forEach { item ->
                InstallmentRowMinimal(item)
            }
        }
    }
}

@Composable
private fun InstallmentRowMinimal(scheduledInstallment: ScheduledInstallment) {
    val installment = scheduledInstallment.installmentWithRelations.installment
    val displayInfo = installment.toDisplayInfo()

    WidgetRecord(
        title = installment.title,
        subtitle = localizedDigits(stringResource(Res.string.installment_number_of_total,
            scheduledInstallment.installmentNumber.toString(), installment.totalInstallments.toString()) +
            " • " + formatCalendarDayAndMonth(scheduledInstallment.dueDate, LocalCalendarSystem.current)),
        icon = DesignIcons.CalendarDays,
        tone = ToolTone.Debt,
        value = widgetAmount(displayInfo.installmentAmount, installment.currencyCode),
        progress = displayInfo.progress
    )
    WidgetSummary(stringResource(Res.string.widget_loan_remaining),
        widgetAmount(installment.remainingLoanBalance, installment.currencyCode))
}

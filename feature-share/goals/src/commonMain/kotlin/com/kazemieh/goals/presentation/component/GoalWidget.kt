package com.kazemieh.goals.presentation.component

import com.kazemieh.common.model.GoalType
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.WidgetSummary
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.goals.presentation.GoalViewModel
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.goal_progress_amount
import fintrack.core.designsystem.generated.resources.goal_progress_million
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GoalWidget(
    viewModel: GoalViewModel = koinViewModel(),
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    WidgetCard(
        dashboard = true,
        bodyPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        title = stringResource(Res.string.dashboard_goals),
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        if (state.goals.isEmpty()) {
            WidgetEmptyState(DesignIcons.Target, stringResource(Res.string.label_roundup_no_goals_yet))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.goals.take(2).forEach { goal ->
                    val progress = if (goal.targetAmount > 0) goal.savedAmount.toFloat() / goal.targetAmount else 0f
                    val useMillions = goal.targetAmount >= 1_000_000L &&
                        goal.targetAmount % 1_000_000L == 0L && goal.savedAmount % 1_000_000L == 0L
                    val divisor = if (useMillions) 1_000_000L else 1L
                    WidgetRecord(
                        title = goal.name,
                        subtitle = if (LocalHideBalance.current) "••••••" else localizedDigits(stringResource(
                            if (useMillions) Res.string.goal_progress_million else Res.string.goal_progress_amount,
                            (goal.savedAmount / divisor).toPersianPrice(),
                            (goal.targetAmount / divisor).toPersianPrice(),
                            localizedCurrencyUnit(Currency.valueOf(goal.currencyCode))
                        )),
                        icon = when (goal.type) {
                            GoalType.EMERGENCY_FUND -> DesignIcons.ShieldCheck
                            GoalType.INVESTMENT -> DesignIcons.ChartLine
                            GoalType.BIG_PURCHASE -> DesignIcons.ShoppingCart
                            else -> DesignIcons.Target
                        },
                        iconResource = goal.iconId.takeIf { it != 1 }?.let { FinTrackIcons.findIcon(it).resource },
                        value = localizedDigits(stringResource(Res.string.percentage_format, (progress * 100).toInt())),
                        valueColor = LocalFintrackColors.current.accent,
                        progress = progress
                    )
                }
            }
        }
    }
}

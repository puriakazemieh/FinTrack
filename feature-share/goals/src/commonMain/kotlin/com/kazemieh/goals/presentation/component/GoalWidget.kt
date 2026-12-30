package com.kazemieh.goals.presentation.component

import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.goals.presentation.GoalViewModel
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.MoneyText
import com.kazemieh.designsystem.component.surface.WidgetCard
import fintrack.core.designsystem.generated.resources.*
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
        title = stringResource(Res.string.title_savings_goals),
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        if (state.goals.isEmpty()) {
            WidgetEmptyState(DesignIcons.Target, stringResource(Res.string.label_roundup_no_goals_yet))
        } else {
            state.goals.take(2).forEach { goal ->
                val progress = if (goal.targetAmount > 0) goal.savedAmount.toFloat() / goal.targetAmount else 0f
                WidgetRecord(
                    title = goal.name,
                    subtitle = widgetAmount(goal.savedAmount, goal.currencyCode) + " / " +
                        widgetAmount(goal.targetAmount, goal.currencyCode),
                    icon = DesignIcons.Target,
                    value = localizedDigits(stringResource(Res.string.percentage_format, (progress * 100).toInt())),
                    progress = progress
                )
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                FintrackLabelSmallText(stringResource(Res.string.label_total_saved), Modifier.weight(1f))
                MoneyText(amount = state.totalSavedAmount, size = 14)
            }
        }
    }
}

package com.kazemieh.ai_insights.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.money.Currency
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.MoneyText
import com.kazemieh.designsystem.component.surface.WidgetCard
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.kazemieh.common.toPersianDigits

@Composable
fun AIAdvisorWidget(
    viewModel: AIAdvisorViewModel = koinViewModel(),
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    modifier: Modifier = Modifier,
    budget: BudgetWithProgress? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val surfaceColors = LocalFintrackColors.current

    WidgetCard(
        dashboard = true,
        leadingChevron = true,
        bodyPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        tone = com.kazemieh.designsystem.component.surface.CardTone.Strong,
        title = stringResource(Res.string.dashboard_advisor),
        onMore = onMore,
        onMenu = onMenu,
        modifier = modifier
    ) {
        val category = budget?.category?.name
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val range = budget?.budget?.let { budgetPeriodRange(it.startAt, it.period, zone) }
        val days = range?.let { (from, until) ->
            if (now.toEpochMilliseconds() >= from && now.toEpochMilliseconds() < until) {
                now.toLocalDateTime(zone).date.daysUntil(Instant.fromEpochMilliseconds(until).toLocalDateTime(zone).date)
            } else 0
        } ?: 0
        val remaining = budget?.let { (it.budget.amount - it.spentAmount).coerceAtLeast(0L) } ?: 0
        if (budget != null && category != null && days > 0 && remaining > 0 && !LocalHideBalance.current) {
            val currency = Currency.valueOf(budget.budget.currencyCode)
            fun amount(value: Long): String = com.kazemieh.money.MoneyFormatter.format(value, currency, includeSymbol = true)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(DesignIcons.Sparkles, null, Modifier.size(22.dp), tint = surfaceColors.accent)
                    FintrackLabelSmallText(
                        stringResource(Res.string.dashboard_daily_budget, com.kazemieh.designsystem.component.localizedDigits(amount(remaining / days)), category),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = surfaceColors.text
                    )
                }
                FintrackLabelSmallText(
                    stringResource(Res.string.dashboard_budget_days_left,
                        com.kazemieh.designsystem.component.localizedDigits(amount(remaining)), category, localizedInteger(days)),
                    fontSize = 14.sp,
                    color = surfaceColors.text
                )
            }
        } else if (state.isEmpty) {
            Box(
                modifier = Modifier.fillMaxWidth().height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    text = stringResource(Res.string.ai_empty_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = surfaceColors.text3
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    FintrackLabelSmallText(
                        text = stringResource(Res.string.ai_saving_potential_label),
                        color = surfaceColors.text2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MoneyText(amount = state.savingPotentialAmount, size = 18)
                }

                Box(
                    modifier = Modifier
                        .size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Text(
                        text = stringResource(
                            Res.string.label_percentage,
                            state.savingPotentialPercentage.toPersianDigits()
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

package com.kazemieh.ai_insights.ui

import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.plan_advisor
import fintrack.core.designsystem.generated.resources.plan_device
import fintrack.core.designsystem.generated.resources.plan_cloud
import fintrack.core.designsystem.generated.resources.settings_more
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.kazemieh.designsystem.component.surface.DesignEffects
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.LinearProgressIndicator
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.HeaderActionMenu
import com.kazemieh.designsystem.component.surface.ActionMenuItem
import com.kazemieh.designsystem.component.surface.widgetAmount
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.common.persiandatetime.extensions.toDateString
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackAmber
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.PieChart
import com.kazemieh.designsystem.component.PieChartItem
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.domain.usecase.DetectedSubscription
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.action_save
import fintrack.core.designsystem.generated.resources.ai_active_suggestions_label
import fintrack.core.designsystem.generated.resources.ai_advisor_sub
import fintrack.core.designsystem.generated.resources.ai_advisor_title
import fintrack.core.designsystem.generated.resources.ai_analysis_body
import fintrack.core.designsystem.generated.resources.ai_analysis_days
import fintrack.core.designsystem.generated.resources.ai_analysis_title
import fintrack.core.designsystem.generated.resources.ai_cloud_insight_loading
import fintrack.core.designsystem.generated.resources.ai_cloud_insight_title
import fintrack.core.designsystem.generated.resources.ai_empty_title
import fintrack.core.designsystem.generated.resources.ai_month_summary_title
import fintrack.core.designsystem.generated.resources.ai_month_top_category
import fintrack.core.designsystem.generated.resources.label_percentage
import fintrack.core.designsystem.generated.resources.ai_settings_api_key
import fintrack.core.designsystem.generated.resources.ai_settings_base_url
import fintrack.core.designsystem.generated.resources.ai_settings_enable
import fintrack.core.designsystem.generated.resources.ai_settings_hint
import fintrack.core.designsystem.generated.resources.ai_settings_model
import fintrack.core.designsystem.generated.resources.ai_settings_title
import fintrack.core.designsystem.generated.resources.ai_subscription_next_payment
import fintrack.core.designsystem.generated.resources.ai_subscription_occurrences
import fintrack.core.designsystem.generated.resources.ai_subscriptions_label
import fintrack.core.designsystem.generated.resources.ai_suggestion_return
import fintrack.core.designsystem.generated.resources.ai_suggestion_risk
import fintrack.core.designsystem.generated.resources.confirm
import fintrack.core.designsystem.generated.resources.ic_92
import fintrack.core.designsystem.generated.resources.label_expense
import fintrack.core.designsystem.generated.resources.label_income
import fintrack.core.designsystem.generated.resources.label_net
import fintrack.core.designsystem.generated.resources.label_retry
import fintrack.core.designsystem.generated.resources.risk_high
import fintrack.core.designsystem.generated.resources.risk_low
import fintrack.core.designsystem.generated.resources.risk_medium
import fintrack.core.designsystem.generated.resources.unit_toman_short
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIAdvisorScreen(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit = {},
    onOpenBudget: (Long) -> Unit = {},
    viewModel: AIAdvisorViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val surfaceColors = LocalFintrackColors.current
    var selectedSuggestion by remember { mutableStateOf<InvestmentSuggestion?>(null) }

    val spacing = LocalSpacing.current
    val hidden = LocalHideBalance.current
    val budget = state.suggestedBudget?.takeIf { state.aiConfig.localEnabled && !hidden }
    val budgetId = budget?.budget?.id
    val category = budget?.category?.name

    FintrackScreen(
        title = stringResource(Res.string.dashboard_advisor),
        onBack = onBack,
        trailingContent = {
            HeaderActionMenu(stringResource(Res.string.entity_actions, stringResource(Res.string.dashboard_advisor))) { dismiss ->
                ActionMenuItem(stringResource(Res.string.ai_settings_title), DesignIcons.SlidersHorizontal) {
                    dismiss()
                    viewModel.onIntent(AIAdvisorIntent.ToggleAiSettings)
                }
                ActionMenuItem(stringResource(Res.string.label_retry), DesignIcons.RotateCcw) {
                    dismiss()
                    viewModel.onIntent(AIAdvisorIntent.Refresh)
                }
                ActionMenuItem(stringResource(Res.string.add_transaction), DesignIcons.Plus) {
                    dismiss()
                    onAddTransaction()
                }
            }
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = surfaceColors.accent)
                }
            } else if (state.isEmpty && budget == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyList(title = stringResource(Res.string.ai_empty_title))
                }
                FintrackButton(
                    text = stringResource(Res.string.add_transaction),
                    modifier = Modifier.fillMaxWidth().padding(spacing.pageInset),
                    onClick = onAddTransaction
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = spacing.pageInset, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { AdvisorSummary(state) }
                    if (budget != null && category != null) {
                        item { AdvisorBudget(budget, category) }
                    } else if (state.aiConfig.localEnabled) {
                        item { AnalysisCard(state) }
                    }

                    if (state.cloudEnabled && (state.cloudInsightLoading || state.cloudInsight != null)) {
                        item {
                            CloudInsightCard(state)
                        }
                    }

                    if (state.subscriptions.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(Res.string.ai_subscriptions_label) + " · " + state.subscriptions.size.toPersianDigits(),
                                style = MaterialTheme.typography.labelMedium,
                                color = surfaceColors.text2,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }

                        items(state.subscriptions) { subscription ->
                            SubscriptionCard(subscription)
                        }
                    }

                    if (state.aiConfig.localEnabled) item {
                        Text(
                            text = stringResource(Res.string.ai_active_suggestions_label) + " · " + state.suggestions.size.toPersianDigits(),
                            style = MaterialTheme.typography.labelMedium,
                            color = surfaceColors.text2,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }

                    items(state.suggestions) { suggestion ->
                        SuggestionCard(
                            suggestion = suggestion,
                            onClick = { selectedSuggestion = suggestion }
                        )
                    }
                }
                if (budgetId != null && category != null) {
                    FintrackButton(
                        text = stringResource(Res.string.advisor_view_budget, category),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.pageInset, vertical = 12.dp),
                        onClick = { onOpenBudget(budgetId) }
                    )
                }
            }

            if (selectedSuggestion != null) {
                DetailBottomSheet(
                    suggestion = selectedSuggestion!!,
                    onDismiss = { selectedSuggestion = null }
                )
            }

            if (state.showAiSettings) {
                AiSettingsSheet(
                    config = state.aiConfig,
                    onSave = { viewModel.onIntent(AIAdvisorIntent.SaveAiConfig(it)) },
                    onDismiss = { viewModel.onIntent(AIAdvisorIntent.ToggleAiSettings) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiSettingsSheet(
    config: com.kazemieh.domain.repository.AiConfig,
    onSave: (com.kazemieh.domain.repository.AiConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    var enabled by remember { mutableStateOf(config.enabled) }
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var apiKey by remember { mutableStateOf(config.apiKey) }
    var model by remember { mutableStateOf(config.model) }

    var local by remember { mutableStateOf(config.localEnabled) }
    var expanded by remember { mutableStateOf(false) }
    SheetFrame(
        title = stringResource(Res.string.plan_advisor), onDismiss = onDismiss,
        trailingContent = {
            androidx.compose.material3.IconButton(onClick = { expanded = !expanded }) {
                androidx.compose.material3.Icon(com.kazemieh.designsystem.DesignIcons.SlidersHorizontal,
                    contentDescription = stringResource(Res.string.settings_more))
            }
        },
        primaryButtonText = stringResource(Res.string.action_save),
        primaryEnabled = !enabled || (baseUrl.isNotBlank() && apiKey.isNotBlank()),
        onPrimaryClick = { onSave(config.copy(enabled = enabled, baseUrl = baseUrl,
            apiKey = apiKey, model = model, localEnabled = local)) }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FintrackCard(Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.plan_device), Modifier.weight(1f))
                        Switch(checked = local, onCheckedChange = { local = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.plan_cloud), Modifier.weight(1f))
                        Switch(checked = enabled, onCheckedChange = { enabled = it; expanded = it })
                    }
                }
            }
            FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong) {
                Text(stringResource(Res.string.ai_settings_hint),
                    style = MaterialTheme.typography.bodyMedium, color = surfaceColors.text)
            }
            if (expanded) {
                OutlinedTextField(baseUrl, { baseUrl = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.ai_settings_base_url)) }, singleLine = true)
                OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.ai_settings_api_key)) },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.ai_settings_model)) }, singleLine = true)
            }
        }
    }
}

@Composable
private fun AnalysisCard(state: AIAdvisorState) {
    val surfaceColors = LocalFintrackColors.current

    val animatedPercentage = remember { Animatable(0f) }
    LaunchedEffect(state.savingPotentialPercentage) {
        animatedPercentage.animateTo(
            targetValue = state.savingPotentialPercentage.toFloat(),
            animationSpec = tween(durationMillis = 1500)
        )
    }

    FintrackCard(
        tone = CardTone.Strong,
        padding = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                MaterialTheme.colorScheme.tertiary
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_92), // Spark icon
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.ai_analysis_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = surfaceColors.text
                        )
                        Text(
                            text = stringResource(
                                Res.string.ai_analysis_days,
                                state.activeDays.toPersianDigits()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaceColors.text2
                        )
                    }

                    // Simple Pie/Donut Chart
                    Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                        PieChart(
                            data = listOf(
                                PieChartItem(
                                    label = "",
                                    value = state.savingPotentialPercentage.toLong(),
                                    color = MaterialTheme.colorScheme.tertiary
                                ),
                                PieChartItem(
                                    label = "",
                                    value = (100 - state.savingPotentialPercentage).toLong(),
                                    color = surfaceColors.divider
                                )
                            ),
                            radiusOuter = 24.dp,
                            chartBarWidth = 6.dp,
                            textDistanceExtra = 0.dp,
                            showLegend = false,
                            enableAnimation = true
                        )
                        Text(
                            text = stringResource(
                                Res.string.label_percentage,
                                animatedPercentage.value.toInt().toPersianDigits()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(
                        Res.string.ai_analysis_body,
                        stringResource(
                            Res.string.label_percentage,
                            state.savingPotentialPercentage.toPersianDigits()
                        ),
                        state.savingPotentialAmount.toPersianPrice()
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = surfaceColors.text
                )
            }
        }
    }
}

@Composable
private fun CloudInsightCard(state: AIAdvisorState) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_92), // Spark icon
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(Res.string.ai_cloud_insight_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = surfaceColors.text
                )
            }
            if (state.cloudInsightLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = stringResource(Res.string.ai_cloud_insight_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = surfaceColors.text2
                    )
                }
            } else {
                state.cloudInsight?.let { insight ->
                    Text(
                        text = insight,
                        style = MaterialTheme.typography.bodyMedium,
                        color = surfaceColors.text
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvisorSummary(state: AIAdvisorState) {
    val colors = LocalFintrackColors.current
    val hidden = LocalHideBalance.current
    FinancialSummaryCard(
        title = stringResource(Res.string.advisor_month_surplus),
        value = if (hidden) "••••••" else (state.monthIncome - state.monthExpense).toPersianPrice(),
        titleIcon = { Icon(DesignIcons.Sparkles, null, tint = colors.onBalance) }
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.label_income), color = colors.onBalance,
                    style = MaterialTheme.typography.labelMedium)
                Text(if (hidden) "••••••" else localizedDigits(state.monthIncome.toPersianPrice()),
                    color = colors.onBalance, style = MaterialTheme.typography.titleSmall)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.label_expense), color = colors.onBalance,
                    style = MaterialTheme.typography.labelMedium)
                Text(if (hidden) "••••••" else localizedDigits(state.monthExpense.toPersianPrice()),
                    color = colors.onBalance, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun AdvisorBudget(item: BudgetWithProgress, category: String) {
    val colors = LocalFintrackColors.current
    val now = Clock.System.now()
    val zone = TimeZone.currentSystemDefault()
    val (start, end) = budgetPeriodRange(item.budget.startAt, item.budget.period, zone)
    val days = if (now.toEpochMilliseconds() in start until end) {
        now.toLocalDateTime(zone).date.daysUntil(Instant.fromEpochMilliseconds(end).toLocalDateTime(zone).date)
    } else 0
    val remaining = (item.budget.amount - item.spentAmount).coerceAtLeast(0)
    val progress = item.progress.coerceIn(0f, 1f)
    val progressColor = if (progress >= 0.8f) FintrackAmber else colors.accentDeep
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(Res.string.advisor_budget_suggestion), style = MaterialTheme.typography.titleSmall)
        FintrackCard(padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(category, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(Res.string.label_percentage, localizedInteger((progress * 100).toInt())),
                        color = progressColor)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = progressColor,
                    trackColor = colors.divider
                )
                Text(stringResource(Res.string.advisor_budget_remaining, widgetAmount(remaining, item.budget.currencyCode)),
                    color = colors.text2, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (days > 0 && remaining > 0) {
            FintrackCard(padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.advisor_daily_question), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(
                            Res.string.dashboard_budget_days_left,
                            widgetAmount(remaining, item.budget.currencyCode), category, localizedInteger(days)
                        ),
                        color = colors.text2,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(Res.string.dashboard_daily_budget,
                            widgetAmount(remaining / days, item.budget.currencyCode), category),
                        color = colors.accentDeep,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        FintrackCard(tone = CardTone.Strong, padding = 12.dp) {
            Text(stringResource(Res.string.advisor_on_device), color = colors.accentDeep,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SubscriptionCard(subscription: DetectedSubscription) {
    val surfaceColors = LocalFintrackColors.current
    val nextDate = remember(subscription.nextEstimatedTimestamp) {
        PersianDateTime.parse(subscription.nextEstimatedTimestamp).toDateString()
    }

    FintrackCard(padding = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Autorenew,
                    contentDescription = null,
                    tint = FintrackBlue,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subscription.categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = surfaceColors.text
                )
                Text(
                    text = stringResource(
                        Res.string.ai_subscription_next_payment,
                        nextDate.toPersianDigits()
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = surfaceColors.text2
                )
                Text(
                    text = stringResource(
                        Res.string.ai_subscription_occurrences,
                        subscription.occurrences
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = surfaceColors.text3
                )
            }

            Text(
                text = subscription.amount.toPersianPrice(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = FintrackBlue
            )
        }
    }
}

@Composable
private fun SuggestionCard(
    suggestion: InvestmentSuggestion,
    onClick: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val color = Color(suggestion.colorHex)

    FintrackCard(
        padding = 0.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(suggestion.icon),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                suggestion.title,
                                *suggestion.titleArgs.toTypedArray()
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = surfaceColors.text
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                suggestion.body,
                                *suggestion.bodyArgs.toTypedArray()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaceColors.text2
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = surfaceColors.text3,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = surfaceColors.divider)
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoChip(
                        label = stringResource(
                            Res.string.ai_suggestion_risk,
                            stringResource(suggestion.risk.toStringResource())
                        ),
                        color = color
                    )
                    InfoChip(
                        label = stringResource(
                            Res.string.ai_suggestion_return,
                            stringResource(suggestion.returnRate).toPersianDigits()
                        ),
                        color = color
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailBottomSheet(
    suggestion: InvestmentSuggestion,
    onDismiss: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val color = Color(suggestion.colorHex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = surfaceColors.bg0,
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        dragHandle = { DesignEffects.SheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(suggestion.icon),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = stringResource(suggestion.title, *suggestion.titleArgs.toTypedArray()),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = surfaceColors.text
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoChip(
                    label = stringResource(
                        Res.string.ai_suggestion_risk,
                        stringResource(suggestion.risk.toStringResource())
                    ),
                    color = color
                )
                InfoChip(
                    label = stringResource(
                        Res.string.ai_suggestion_return,
                        stringResource(suggestion.returnRate).toPersianDigits()
                    ),
                    color = color
                )
            }

            HorizontalDivider(color = surfaceColors.divider)

            Text(
                text = stringResource(suggestion.detail),
                style = MaterialTheme.typography.bodyLarge,
                color = surfaceColors.text,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = color,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(Res.string.confirm))
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun RiskLevel.toStringResource() = when (this) {
    RiskLevel.Low -> Res.string.risk_low
    RiskLevel.Medium -> Res.string.risk_medium
    RiskLevel.High -> Res.string.risk_high
}

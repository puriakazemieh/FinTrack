package com.kazemieh.goals.presentation

import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.WidgetProgress
import com.kazemieh.designsystem.component.surface.WidgetSummary
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.common.model.GoalType
import com.kazemieh.designsystem.component.surface.ListAddButton
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.common.separateWithCommas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalHapticFeedback
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.designsystem.component.surface.SheetFrame
import androidx.compose.foundation.verticalScroll
import com.kazemieh.common.model.Goal
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.designsystem.component.FintrackDisplayLargeText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.CheckCircle
import com.kazemieh.goals.presentation.add.AddGoalBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GoalScreen(
    viewModel: GoalViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current
    val haptics = LocalHapticFeedback.current

    var showAddAmountDialog by rememberSaveable { mutableStateOf(false) }
    var selectedGoalId by rememberSaveable { mutableLongStateOf(0L) }
    var amountToAdd by rememberSaveable { mutableStateOf("") }

    var detailGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showStages by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showBaskets by rememberSaveable { mutableStateOf(false) }
    var createBasket by rememberSaveable { mutableStateOf(false) }
    val fund = state.goals.firstOrNull { it.type == GoalType.EMERGENCY_FUND }

    FintrackScreen(
        title = stringResource(when (state.currentTab) {
            GoalTab.ROADMAP -> Res.string.freedom_title
            GoalTab.BASKET -> Res.string.savings_baskets
            GoalTab.GOALS -> Res.string.title_savings_goals
        }),
        trailingContent = {
            if (state.currentTab == GoalTab.ROADMAP) {
                IconButton(onClick = { showStages = true }) {
                    Icon(DesignIcons.Ellipsis, stringResource(Res.string.label_roadmap))
                }
            } else if (state.currentTab == GoalTab.GOALS) {
                IconButton(onClick = {
                    if (showSearch) viewModel.onIntent(GoalIntent.UpdateSearchQuery(""))
                    showSearch = !showSearch
                }) {
                    Icon(if (showSearch) DesignIcons.X else DesignIcons.Ellipsis,
                        stringResource(if (showSearch) Res.string.a11y_close else Res.string.label_search))
                }
            }
        },
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GoalTabs(
                selected = state.currentTab,
                onSelect = { viewModel.onIntent(GoalIntent.SelectTab(it)) }
            )

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = space.pageInset, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(space.medium)
            ) {
                when (state.currentTab) {
                    GoalTab.GOALS -> {
                        item {
                            GoalSummaryHero(state)
                        }

                        if (showSearch) {
                            item {
                                SearchBar(
                                    query = state.searchQuery,
                                    onQueryChange = { viewModel.onIntent(GoalIntent.UpdateSearchQuery(it)) },
                                    placeholder = stringResource(Res.string.hint_search_in, stringResource(Res.string.title_savings_goals))
                                )
                            }

                        }
                        val results = state.visibleGoals
                        if (results.isEmpty() && state.searchQuery.isNotBlank()) {
                            item { FintrackBodyMediumText(stringResource(Res.string.search_no_results_title)) }
                        }
                        items(results, key = { it.id }) { goal ->
                            GoalCard(
                                goal = goal,
                                onClick = { detailGoalId = goal.id }
                            )
                        }
                        item {
                            RoundUpSummaryCard(
                                state = state,
                                onClick = { viewModel.onIntent(GoalIntent.ToggleRoundUpSettings) }
                            )
                        }

                    }

                    GoalTab.ROADMAP -> {
                        item {
                            FreedomRoadmap(state)
                        }
                    }

                    GoalTab.BASKET -> {
                        item {
                            FinancialBasketView(state) {
                                createBasket = false
                                showBaskets = true
                            }
                        }
                    }
                }

            }

            ListAddButton(
                label = stringResource(when (state.currentTab) {
                    GoalTab.BASKET -> Res.string.savings_create_basket
                    GoalTab.ROADMAP -> if (fund == null) Res.string.list_create_goal else Res.string.savings_view_fund
                    GoalTab.GOALS -> Res.string.list_create_goal
                }),
                onClick = {
                    when (state.currentTab) {
                        GoalTab.BASKET -> {
                            createBasket = true
                            showBaskets = true
                        }
                        GoalTab.ROADMAP -> viewModel.onIntent(GoalIntent.ShowAddGoal(fund))
                        GoalTab.GOALS -> viewModel.onIntent(GoalIntent.ShowAddGoal())
                    }
                }
            )

        }

        if (showStages) {
            RoadmapStages(state) { showStages = false }
        }
        if (showBaskets) {
            ManageBasketsBottomSheet(
                baskets = state.baskets,
                createImmediately = createBasket,
                onAdd = { viewModel.onIntent(GoalIntent.AddBasket(it)) },
                onUpdate = { viewModel.onIntent(GoalIntent.UpdateBasket(it)) },
                onDelete = { viewModel.onIntent(GoalIntent.DeleteBasket(it)) },
                onDismiss = { showBaskets = false }
            )
        }

        if (state.isAddGoalShow) {
            AddGoalBottomSheet(
                goal = state.selectedGoal,
                onDismiss = { viewModel.onIntent(GoalIntent.ShowAddGoal()) }
            )
        }

        state.goals.firstOrNull { it.id == detailGoalId }?.let { goal ->
            GoalDetailSheet(
                goal = goal,
                basket = state.baskets.find { it.id == goal.basketId }?.name,
                onDismiss = { detailGoalId = null },
                onEdit = {
                    detailGoalId = null
                    viewModel.onIntent(GoalIntent.ShowAddGoal(goal))
                },
                onContribution = {
                    detailGoalId = null
                    selectedGoalId = goal.id
                    amountToAdd = ""
                    showAddAmountDialog = true
                }
            )
        }

        if (showAddAmountDialog) {
            state.goals.firstOrNull { it.id == selectedGoalId }?.let { goal ->
                AddAmountDialog(
                    goal = goal,
                    onDismiss = { showAddAmountDialog = false },
                    onConfirm = {
                        amountToAdd.toLongOrNull()?.let {
                            viewModel.onIntent(GoalIntent.AddAmountToGoal(selectedGoalId, it))
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        }
                        showAddAmountDialog = false
                    },
                    amountValue = amountToAdd,
                    onAmountChange = { amountToAdd = it }
                )
            }
        }

        if (state.showRoundUpSettings) {
            RoundUpSettingsSheet(
                state = state,
                onDismiss = { viewModel.onIntent(GoalIntent.ToggleRoundUpSettings) },
                onToggleEnabled = { viewModel.onIntent(GoalIntent.ToggleRoundUpEnabled) },
                onSelectGoal = { viewModel.onIntent(GoalIntent.SetRoundUpGoal(it)) },
                onSelectUnit = { viewModel.onIntent(GoalIntent.SetRoundUpUnit(it)) }
            )
        }
    }
}

@Composable
private fun RoundUpSummaryCard(state: GoalState, onClick: () -> Unit) {
    val surfaceColors = LocalFintrackColors.current
    val goalName = state.goals.find { it.id == state.roundUpGoalId }?.name
    val subtitle = when {
        !state.isRoundUpEnabled -> stringResource(Res.string.label_roundup_off)
        goalName != null -> stringResource(Res.string.label_roundup_unit_amount, state.roundUpUnit.toString().toPersianDigits()) + " · " + goalName
        else -> stringResource(Res.string.label_roundup_no_goal)
    }

    FintrackCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(surfaceColors.accentSoft),
                contentAlignment = Alignment.Center) {
                Icon(DesignIcons.Coins, null, tint = surfaceColors.accent)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                FintrackTitleMediumText(text = stringResource(Res.string.savings_auto))
                FintrackBodyMediumText(text = subtitle, color = surfaceColors.text2)
            }
            Icon(DesignIcons.ChevronRight, null, Modifier.size(16.dp), tint = surfaceColors.text2)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoundUpSettingsSheet(
    state: GoalState,
    onDismiss: () -> Unit,
    onToggleEnabled: () -> Unit,
    onSelectGoal: (Long) -> Unit,
    onSelectUnit: (Long) -> Unit
) {
    var enabled by rememberSaveable { mutableStateOf(state.isRoundUpEnabled) }
    var selected by rememberSaveable { mutableStateOf(state.roundUpGoalId) }
    var unit by rememberSaveable { mutableLongStateOf(state.roundUpUnit) }
    val goal = state.goals.find { it.id == selected }
    SheetFrame(
        title = stringResource(Res.string.savings_auto),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.save_),
        primaryEnabled = !enabled || goal != null,
        onPrimaryClick = {
            if (enabled) {
                goal?.let { if (it.id != state.roundUpGoalId) onSelectGoal(it.id) }
                if (unit != state.roundUpUnit) onSelectUnit(unit)
            }
            if (enabled != state.isRoundUpEnabled) onToggleEnabled()
            onDismiss()
        }
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FintrackCard(Modifier.fillMaxWidth(), onClick = { enabled = !enabled }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FintrackTitleMediumText(stringResource(Res.string.label_roundup_title), Modifier.weight(1f))
                    com.kazemieh.designsystem.component.surface.Switch(
                        on = enabled, onToggle = { enabled = it }
                    )
                }
            }
            FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Column {
                    SavingsChoice(
                        label = stringResource(Res.string.label_roundup_unit),
                        value = stringResource(Res.string.label_roundup_unit_amount, localizedDigits(unit.separateWithCommas())),
                        choices = listOf(1_000L, 5_000L, 10_000L),
                        enabled = enabled,
                        text = { stringResource(Res.string.label_roundup_unit_amount, localizedDigits(it.separateWithCommas())) },
                        select = { unit = it }
                    )
                    SavingsChoice(
                        label = stringResource(Res.string.label_roundup_target_goal),
                        value = goal?.name ?: stringResource(if (state.goals.isEmpty()) Res.string.label_roundup_no_goals_yet
                            else Res.string.label_roundup_no_goal),
                        choices = state.goals,
                        enabled = enabled && state.goals.isNotEmpty(),
                        text = { it.name },
                        select = { selected = it.id }
                    )
                }
            }
            FintrackBodyMediumText(
                text = stringResource(Res.string.label_roundup_desc),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large)
                    .padding(14.dp)
            )
        }
    }
}

@Composable
private fun <T> SavingsChoice(
    label: String,
    value: String,
    choices: List<T>,
    enabled: Boolean,
    text: @Composable (T) -> String,
    select: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(enabled = enabled) { open = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FintrackBodyMediumText(label, Modifier.weight(1f), color = LocalFintrackColors.current.text2)
            FintrackBodyMediumText(value, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEach { option ->
                DropdownMenuItem(text = { FintrackBodyMediumText(text(option)) }, onClick = {
                    select(option)
                    open = false
                })
            }
        }
    }
}

@Composable
private fun GoalTabs(selected: GoalTab, onSelect: (GoalTab) -> Unit) {
    val order = listOf(GoalTab.GOALS, GoalTab.BASKET, GoalTab.ROADMAP)
    Tabs(
        tabs = listOf(
            stringResource(Res.string.tool_short_title_savings_goals),
            stringResource(Res.string.savings_baskets_tab),
            stringResource(Res.string.freedom_title)
        ),
        active = order.indexOf(selected),
        onChange = { onSelect(order[it]) },
        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp)
    )
}

private val freedomStages = listOf(
    Res.string.freedom_stage_1,
    Res.string.freedom_stage_2,
    Res.string.freedom_stage_3,
    Res.string.freedom_stage_4,
    Res.string.freedom_stage_5,
    Res.string.freedom_stage_6,
    Res.string.freedom_stage_7
)

@Composable
private fun FreedomRoadmap(state: GoalState) {
    val surfaceColors = LocalFintrackColors.current
    val space = LocalSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(space.medium)) {
        val level = state.freedomStage.level
        val fund = state.goals.firstOrNull { it.type == GoalType.EMERGENCY_FUND }
        val hidden = LocalHideBalance.current
        val expenses = state.fundExpenses
        val coverage = if (fund != null && expenses != null) fund.savedAmount.toDouble() / expenses else null
        FinancialSummaryCard(
            title = stringResource(Res.string.fund_coverage),
            value = when {
                fund == null -> stringResource(freedomStages[level - 1])
                hidden -> "••••••"
                coverage != null -> stringResource(Res.string.fund_months,
                    localizedDigits((kotlin.math.round(coverage * 10) / 10).toString()))
                else -> widgetAmount(fund.savedAmount, fund.currencyCode)
            },
            unit = if (fund != null && coverage == null && fund.currencyCode == LocalCurrency.current.code)
                LocalCurrency.current.symbol else null,
            titleIcon = { Icon(DesignIcons.ShieldCheck, null, tint = surfaceColors.onBalance) }
        )
        if (fund != null) {
            val target = expenses?.times(3) ?: fund.targetAmount
            val progress = if (target > 0) fund.savedAmount.toDouble() / target else 0.0
            FintrackCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetSummary(
                        if (expenses != null) stringResource(Res.string.fund_reserve) else fund.name,
                        stringResource(Res.string.percentage_format, localizedDigits((progress * 100).toInt().toString()))
                    )
                    WidgetProgress(progress.toFloat())
                    FintrackBodyMediumText(stringResource(Res.string.budget_detail_spent,
                        widgetAmount(fund.savedAmount, fund.currencyCode), widgetAmount(target, fund.currencyCode)))
                }
            }
            if (!hidden && expenses != null) {
                FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong) {
                    Column {
                        FintrackBodyMediumText(stringResource(Res.string.fund_cost,
                            widgetAmount(expenses, fund.currencyCode)), color = surfaceColors.accentDeep)
                        if (target > fund.savedAmount) {
                            FintrackBodyMediumText(stringResource(Res.string.fund_remaining,
                                widgetAmount(target - fund.savedAmount, fund.currencyCode)), color = surfaceColors.accentDeep)
                        }
                    }
                }
            }
        } else {
            FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong) {
                FintrackBodyMediumText(stringResource(Res.string.savings_fund_target))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoadmapStages(state: GoalState, onDismiss: () -> Unit) {
    val level = state.freedomStage.level
    SheetFrame(
        title = stringResource(Res.string.label_roadmap),
        sub = stringResource(Res.string.freedom_step,
            localizedDigits(level.toString()), localizedDigits(freedomStages.size.toString())),
        onDismiss = onDismiss
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            freedomStages.forEachIndexed { index, stage ->
                RoadmapStageCard(
                    stage = stringResource(stage),
                    step = index + 1,
                    isCompleted = level > index + 1,
                    isCurrent = level == index + 1
                )
            }
        }
    }
}

@Composable
private fun RoadmapStageCard(
    stage: String,
    step: Int,
    isCompleted: Boolean,
    isCurrent: Boolean
) {
    val surfaceColors = LocalFintrackColors.current
    val color = when {
        isCompleted -> FintrackGreen
        isCurrent -> MaterialTheme.colorScheme.primary
        else -> surfaceColors.text3
    }

    FintrackCard(
        tone = if (isCurrent) CardTone.Strong else CardTone.Default
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                FintrackLabelMediumText(text = step.toString().toPersianDigits(), color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(16.dp))
            FintrackBodyMediumText(
                text = stage,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = if (isCurrent) surfaceColors.text else surfaceColors.text2
            )
            Spacer(modifier = Modifier.weight(1f))
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = FintrackGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FinancialBasketView(state: GoalState, onManage: () -> Unit) {
    val code = LocalCurrency.current.code
    val colors = LocalFintrackColors.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FinancialSummaryCard(
            title = stringResource(Res.string.label_total_saved),
            value = widgetAmount(state.basketItems.sumOf { it.amount }, code),
            titleIcon = {
                IconButton(onClick = onManage) {
                    Icon(DesignIcons.Settings2, stringResource(Res.string.label_management), tint = colors.onBalance)
                }
            }
        )
        if (state.basketItems.isNotEmpty()) {
            FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Column {
                    state.basketItems.forEach { item ->
                        val title = if (state.baskets.isNotEmpty()) item.name else stringResource(when (item.colorId) {
                            1 -> Res.string.section_security
                            2 -> Res.string.savings_growth
                            else -> Res.string.savings_dream
                        })
                        val names = state.goals.filter { it.basketId == item.id }.joinToString { it.name }
                        val share = stringResource(Res.string.percentage_format, localizedDigits(item.percent.toString()))
                        WidgetRecord(
                            title = title,
                            subtitle = listOf(names, share).filter { it.isNotBlank() }.joinToString(" • "),
                            icon = when (item.colorId) {
                                1 -> DesignIcons.ShieldCheck
                                2 -> DesignIcons.ChartLine
                                else -> DesignIcons.Target
                            },
                            value = widgetAmount(item.amount, code),
                            modifier = Modifier.clickable(onClick = onManage)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageBasketsBottomSheet(
    createImmediately: Boolean,
    baskets: List<com.kazemieh.common.model.GoalBasket>,
    onAdd: (com.kazemieh.common.model.GoalBasket) -> Unit,
    onUpdate: (com.kazemieh.common.model.GoalBasket) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddDialog by rememberSaveable { mutableStateOf(createImmediately) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingBasket = baskets.find { it.id == editingId }
    var name by rememberSaveable { mutableStateOf("") }

    val colors = LocalFintrackColors.current
    val dismiss: () -> Unit = {
        if (showAddDialog && !createImmediately) showAddDialog = false else onDismiss()
    }
    SheetFrame(
        title = stringResource(when {
            !showAddDialog -> Res.string.savings_baskets
            editingId != null -> Res.string.edit
            else -> Res.string.savings_create_basket
        }),
        onDismiss = dismiss,
        primaryButtonText = stringResource(if (showAddDialog) Res.string.save_ else Res.string.savings_create_basket),
        primaryEnabled = !showAddDialog || (name.isNotBlank() && (editingId == null || editingBasket != null)),
        onPrimaryClick = {
            if (!showAddDialog) {
                editingId = null
                name = ""
                showAddDialog = true
            } else if (name.isNotBlank()) {
                if (editingBasket != null) onUpdate(editingBasket.copy(name = name.trim()))
                else if (editingId == null) onAdd(com.kazemieh.common.model.GoalBasket(name = name.trim()))
                dismiss()
            }
        }
    ) {
        if (showAddDialog) {
            com.kazemieh.designsystem.component.FintrackOutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.label_title)) },
                containerColor = colors.cardSurface
            )
        } else {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                baskets.forEach { basket ->
                    FintrackCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FintrackBodyMediumText(text = basket.name, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                editingId = basket.id
                                name = basket.name
                                showAddDialog = true
                            }) {
                                Icon(DesignIcons.Pencil, stringResource(Res.string.edit), tint = colors.accent)
                            }
                            IconButton(onClick = { onDelete(basket.id) }) {
                                Icon(DesignIcons.Trash2, stringResource(Res.string.delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalSummaryHero(state: GoalState) {
    val hidden = LocalHideBalance.current
    val colors = LocalFintrackColors.current
    val goal = state.goals.firstOrNull { it.progress < 1f } ?: state.goals.firstOrNull()
    FinancialSummaryCard(
        title = goal?.let { stringResource(Res.string.goal_list_saved_for, it.name) }
            ?: stringResource(Res.string.label_total_saved),
        value = if (hidden) "••••••" else (goal?.savedAmount ?: 0).separateWithCommas(),
        unit = goal?.let { localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(it.currencyCode)) },
        titleIcon = { Icon(DesignIcons.Target, null, tint = colors.onBalance) }
    ) {
        if (goal != null) {
            FintrackLabelMediumText(
                stringResource(Res.string.goal_list_target, widgetAmount(goal.targetAmount, goal.currencyCode)) +
                    (goal.endDate?.let { " · " + DateUtils.formatDate(it) } ?: ""),
                color = colors.onBalance
            )
        }
    }
}

@Composable
private fun GoalCard(goal: Goal, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    FintrackCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FintrackTitleMediumText(goal.name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                FintrackLabelMediumText(
                    stringResource(Res.string.percentage_format, localizedDigits(goal.percent.toString())),
                    color = colors.text, fontWeight = FontWeight.Bold
                )
            }
            GoalProgress(goal.progress)
            FintrackLabelMediumText(
                stringResource(Res.string.goal_list_remaining,
                    widgetAmount((goal.targetAmount - goal.savedAmount).coerceAtLeast(0), goal.currencyCode)),
                color = colors.text2
            )
        }
    }
}

@Composable
private fun GoalProgress(progress: Float) {
    val colors = LocalFintrackColors.current
    Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(colors.divider)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape)
            .background(colors.accent))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDetailSheet(
    goal: Goal,
    basket: String?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onContribution: () -> Unit
) {
    SheetFrame(
        title = goal.name,
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.savings_increase),
        onPrimaryClick = onContribution,
        trailingContent = {
            IconButton(onClick = onEdit) { Icon(DesignIcons.Pencil, stringResource(Res.string.edit)) }
        }
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GoalCard(goal, onClick = onEdit)
            RecordGroup {
                RecordRow(stringResource(Res.string.label_target_amount)) {
                    FintrackBodyMediumText(widgetAmount(goal.targetAmount, goal.currencyCode))
                }
                RecordRow(stringResource(Res.string.label_saved_amount)) {
                    FintrackBodyMediumText(widgetAmount(goal.savedAmount, goal.currencyCode))
                }
                goal.endDate?.let { date ->
                    RecordRow(stringResource(Res.string.goal_form_date)) {
                        FintrackBodyMediumText(DateUtils.formatDate(date))
                    }
                }
                basket?.let {
                    RecordRow(stringResource(Res.string.savings_baskets_tab)) { FintrackBodyMediumText(it) }
                }
                if (goal.description.isNotBlank()) {
                    RecordRow(stringResource(Res.string.description)) { FintrackBodyMediumText(goal.description) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAmountDialog(
    goal: Goal,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    amountValue: String,
    onAmountChange: (String) -> Unit
) {
    val colors = LocalFintrackColors.current
    val unit = localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(goal.currencyCode))
    val amount = amountValue.toLongOrNull()
    val projected = balanceAfterContribution(goal.savedAmount, amount)
    val valid = projected != null
    val after = projected ?: goal.savedAmount
    val progress = if (goal.targetAmount > 0) (after.toDouble() / goal.targetAmount).coerceIn(0.0, 1.0).toFloat() else 0f
    val hidden = LocalHideBalance.current
    SheetFrame(
        title = stringResource(Res.string.savings_increase),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.label_add_to_goal),
        primaryEnabled = valid,
        onPrimaryClick = { if (valid) onConfirm() }
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FintrackBodyMediumText(stringResource(Res.string.entry_amount_unit, unit), color = colors.text2)
            androidx.compose.foundation.text.BasicTextField(
                value = amountValue,
                visualTransformation = com.kazemieh.designsystem.component.NumberCommaTransformation(),
                onValueChange = { input ->
                    if (input.length <= 19 && input.all(Char::isDigit)) {
                        onAmountChange(input.map { it.digitToInt().digitToChar() }.joinToString(""))
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                ),
                textStyle = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (amountValue.length > 10) 28.sp else 37.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = colors.accentDeep, fontWeight = FontWeight.Bold
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                decorationBox = { input ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (amountValue.isEmpty()) FintrackDisplayLargeText(localizedDigits("0"))
                        input()
                    }
                }
            )
            if (!valid && amountValue.isNotEmpty()) {
                FintrackBodyMediumText(stringResource(Res.string.savings_invalid), color = MaterialTheme.colorScheme.error)
            }
            RecordGroup {
                RecordRow(stringResource(Res.string.goal_contribution_goal), showArrow = false) {
                    FintrackTitleMediumText(goal.name)
                }
            }
            FintrackCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FintrackBodyMediumText(stringResource(Res.string.savings_after))
                        FintrackBodyMediumText(stringResource(Res.string.percentage_format,
                            localizedDigits((progress * 100).toInt().toString())))
                    }
                    GoalProgress(progress)
                    if (!hidden) {
                        FintrackBodyMediumText(
                            stringResource(Res.string.budget_detail_spent,
                                widgetAmount(after, goal.currencyCode), widgetAmount(goal.targetAmount, goal.currencyCode))
                        )
                    }
                }
            }
        }
    }
}

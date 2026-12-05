package com.kazemieh.budget.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.budget.ui.add.AddBudgetBottomSheet
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.Direction
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.Category
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.glass.*
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.material.icons.automirrored.filled.ReceiptLong

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BudgetScreen(
    viewModel: BudgetViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToTransactions: ((Category) -> Unit)? = null,
    initialBudgetId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var initialBudgetHandled by rememberSaveable(initialBudgetId) { mutableStateOf(false) }
    var showPeriodOptions by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val cloneSuccessMessage = stringResource(Res.string.budget_clone_success)

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is BudgetEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
                BudgetEffect.BudgetsCloned -> snackbarHostState.showSnackbar(cloneSuccessMessage)
            }
        }
    }

    LaunchedEffect(initialBudgetId) {
        if (initialBudgetId != null && initialBudgetId > 0L) {
            if (!initialBudgetHandled) {
                initialBudgetHandled = true
                viewModel.onIntent(BudgetIntent.OpenBudgetById(initialBudgetId))
            }
        } else {
            viewModel.onIntent(BudgetIntent.RestoreSavedRange)
        }
    }

    val totalBudget = (state.dailyBudgets + state.weeklyBudgets + state.monthlyBudgets + state.yearlyBudgets).sumOf { it.budget.amount }
    val totalSpent = (state.dailyBudgets + state.weeklyBudgets + state.monthlyBudgets + state.yearlyBudgets).sumOf { it.spentAmount }
    val totalRemaining = (totalBudget - totalSpent).coerceAtLeast(0)

    val displayLabel = dateRangeLabelText(state.dateRange?.label)
    val range = state.dateRange
    val periodSubLabel = if (range != null && range.start > 0L && range.end > 0L) {
        val startText = DateUtils.formatDate(range.start)
        val endText = DateUtils.formatDate(range.end)
        if (startText == endText) {
            startText
        } else {
            stringResource(Res.string.label_date_range_span, startText, endText)
        }
    } else {
        ""
    }

    val periodButtonColor = MaterialTheme.colorScheme.primary
    val periodButtonContentDescription = stringResource(Res.string.label_budget_period) + ": " + displayLabel

    FintrackScreen(
        title = stringResource(Res.string.title_my_budgets),
        sub = periodSubLabel.ifEmpty { null },
        onBack = onBack,
        trailingContent = {
            Chip(
                active = true,
                color = periodButtonColor,
                onClick = { showPeriodOptions = !showPeriodOptions },
                modifier = Modifier
                    .padding(end = 10.dp)
                    .semantics { contentDescription = periodButtonContentDescription }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FintrackLabelMediumText(
                        text = displayLabel,
                        fontWeight = FontWeight.Bold,
                        color = periodButtonColor,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = if (showPeriodOptions) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = periodButtonColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = showPeriodOptions) {
                PeriodNavigator(
                    currentPeriod = state.dateRange?.filterType ?: DateFilterType.THIS_MONTH,
                    periodLabel = displayLabel,
                    periodSubLabel = periodSubLabel,
                    onPeriodSelected = { viewModel.onIntent(BudgetIntent.ChangeFilterType(it)) },
                    onPrevClick = { viewModel.onIntent(BudgetIntent.ShiftRange(Direction.PREVIOUS)) },
                    onNextClick = { viewModel.onIntent(BudgetIntent.ShiftRange(Direction.NEXT)) },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    excludeCustomRange = true
                )
            }

            SummaryHeader(
                totalBudget = totalBudget,
                totalSpent = totalSpent,
                totalRemaining = totalRemaining
            )

            SearchBar(
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(BudgetIntent.UpdateSearchQuery(it)) },
                placeholder = stringResource(Res.string.hint_search_in, stringResource(Res.string.title_my_budgets)),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // DAILY SECTION
                if (state.dailyBudgets.isNotEmpty() || state.canCloneDaily) {
                    stickyHeader(key = "header_daily") {
                        SectionHeader(
                            title = stringResource(Res.string.label_budget_period_daily),
                            cloneLabel = if (state.canCloneDaily) stringResource(Res.string.budget_clone_daily) else null,
                            onClone = { viewModel.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.DAILY)) }
                        )
                    }
                    items(
                        items = state.dailyBudgets,
                        key = { "daily_${it.budget.id ?: "${it.budget.categoryId}_${it.budget.startAt}"}" }
                    ) { BudgetRow(it, viewModel, onNavigateToTransactions) }
                }

                // WEEKLY SECTION
                if (state.weeklyBudgets.isNotEmpty() || state.canCloneWeekly) {
                    stickyHeader(key = "header_weekly") {
                        SectionHeader(
                            title = stringResource(Res.string.label_budget_period_weekly),
                            cloneLabel = if (state.canCloneWeekly) stringResource(Res.string.budget_clone_weekly) else null,
                            onClone = { viewModel.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.WEEKLY)) }
                        )
                    }
                    items(
                        items = state.weeklyBudgets,
                        key = { "weekly_${it.budget.id ?: "${it.budget.categoryId}_${it.budget.startAt}"}" }
                    ) { BudgetRow(it, viewModel, onNavigateToTransactions) }
                }

                // MONTHLY SECTION
                if (state.monthlyBudgets.isNotEmpty() || state.canCloneMonthly) {
                    stickyHeader(key = "header_monthly") {
                        SectionHeader(
                            title = stringResource(Res.string.label_budget_period_monthly),
                            cloneLabel = if (state.canCloneMonthly) stringResource(Res.string.budget_clone_monthly) else null,
                            onClone = { viewModel.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.MONTHLY)) }
                        )
                    }
                    items(
                        items = state.monthlyBudgets,
                        key = { "monthly_${it.budget.id ?: "${it.budget.categoryId}_${it.budget.startAt}"}" }
                    ) { BudgetRow(it, viewModel, onNavigateToTransactions) }
                }

                // YEARLY SECTION
                if (state.yearlyBudgets.isNotEmpty() || state.canCloneYearly) {
                    stickyHeader(key = "header_yearly") {
                        SectionHeader(
                            title = stringResource(Res.string.label_budget_period_yearly),
                            cloneLabel = if (state.canCloneYearly) stringResource(Res.string.budget_clone_yearly) else null,
                            onClone = { viewModel.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.YEARLY)) }
                        )
                    }
                    items(
                        items = state.yearlyBudgets,
                        key = { "yearly_${it.budget.id ?: "${it.budget.categoryId}_${it.budget.startAt}"}" }
                    ) { BudgetRow(it, viewModel, onNavigateToTransactions) }
                }
            }
        }

        Fab(
            label = stringResource(Res.string.label_add_specific_new_entity, stringResource(Res.string.label_new_budget)),
            icon = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Default.Add),
            onClick = { viewModel.onIntent(BudgetIntent.ShowAddBudget()) },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        )

        if (state.isAddBudgetShow) {
            AddBudgetBottomSheet(
                budgetWithProgress = state.selectedBudget,
                defaultStartAt = state.dateRange?.start,
                defaultRangeEnd = state.dateRange?.end,
                onDismiss = { viewModel.onIntent(BudgetIntent.ShowAddBudget()) }
            )
        }

        state.pendingDeleteBudget?.let { pending ->
            var selectedScope by remember(pending.budget.id) { mutableStateOf<BudgetDeleteScope?>(null) }
            DeleteBottomSheet(
                title = stringResource(Res.string.budget_delete_title),
                itemName = pending.category?.name ?: "",
                message = stringResource(Res.string.budget_delete_message, pending.category?.name ?: ""),
                confirmButtonText = stringResource(Res.string.delete),
                confirmEnabled = selectedScope != null,
                dismissButtonText = stringResource(Res.string.cancell_),
                dismissClicked = { viewModel.onIntent(BudgetIntent.CancelDeleteBudget) },
                confirmClicked = {
                    val scope = selectedScope ?: return@DeleteBottomSheet
                    viewModel.onIntent(
                        BudgetIntent.ConfirmDeleteBudget(
                            deleteAllSeries = scope == BudgetDeleteScope.ALL_SERIES
                        )
                    )
                },
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FintrackLabelMediumText(
                            text = stringResource(Res.string.budget_delete_scope_hint),
                            fontWeight = FontWeight.SemiBold,
                            color = LocalGlassColors.current.text2
                        )
                        BudgetDeleteScopeOption(
                            title = stringResource(Res.string.budget_delete_single_period),
                            description = stringResource(Res.string.budget_delete_single_period_desc),
                            selected = selectedScope == BudgetDeleteScope.SINGLE_PERIOD,
                            onClick = { selectedScope = BudgetDeleteScope.SINGLE_PERIOD }
                        )
                        BudgetDeleteScopeOption(
                            title = stringResource(Res.string.budget_delete_all_series),
                            description = stringResource(Res.string.budget_delete_all_series_desc),
                            selected = selectedScope == BudgetDeleteScope.ALL_SERIES,
                            onClick = { selectedScope = BudgetDeleteScope.ALL_SERIES }
                        )
                    }
                }
            )
        }

        state.cloneCandidates?.let { candidates ->
            val glassColors = LocalGlassColors.current
            SheetFrame(
                title = stringResource(Res.string.budget_clone_dialog_title),
                sub = stringResource(Res.string.budget_clone_dialog_message),
                onDismiss = { viewModel.onIntent(BudgetIntent.CancelCloneBudgets) },
                isFullScreen = false
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FintrackLabelMediumText(
                        text = stringResource(
                            Res.string.budget_clone_count_summary,
                            candidates.size.toLong().toPersianDigits(),
                            state.selectedCloneBudgetIds.size.toLong().toPersianDigits()
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = glassColors.text2
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        candidates.forEach { candidate ->
                            val isSelected = candidate.budget.id in state.selectedCloneBudgetIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(glassColors.glass)
                                    .border(
                                        1.dp,
                                        if (isSelected) GlassGreen else glassColors.glassEdge,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        candidate.budget.id?.let {
                                            viewModel.onIntent(BudgetIntent.ToggleCloneSelection(it))
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        candidate.budget.id?.let {
                                            viewModel.onIntent(BudgetIntent.ToggleCloneSelection(it))
                                        }
                                    }
                                )
                                FintrackBodyLargeText(
                                    text = candidate.category?.name ?: stringResource(Res.string.label_unknown),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                MoneyText(amount = candidate.budget.amount, size = 13)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.onIntent(BudgetIntent.CancelCloneBudgets) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            FintrackTitleSmallText(
                                text = stringResource(Res.string.cancell_),
                                fontWeight = FontWeight.W500,
                                color = LocalContentColor.current
                            )
                        }
                        Button(
                            onClick = { viewModel.onIntent(BudgetIntent.ConfirmCloneBudgets) },
                            enabled = state.selectedCloneBudgetIds.isNotEmpty() && !state.isLoading,
                            modifier = Modifier.weight(1.4f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            FintrackBodyLargeText(
                                text = stringResource(
                                    Res.string.budget_clone_confirm_btn,
                                    state.selectedCloneBudgetIds.size.toLong().toPersianDigits()
                                ),
                                color = LocalContentColor.current,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    cloneLabel: String? = null,
    onClone: () -> Unit = {}
) {
    val glassColors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .stickyHeaderSurface()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyLargeText(text = title, fontWeight = FontWeight.Bold, color = glassColors.text)
        if (cloneLabel != null) {
            CloneChip(label = cloneLabel, onClick = onClone)
        }
    }
}

@Composable
private fun CloneChip(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(GlassGreen.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        androidx.compose.material3.Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = null,
            tint = GlassGreen,
            modifier = Modifier.size(13.dp)
        )
        FintrackLabelSmallText(
            text = label,
            color = GlassGreen,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BudgetRow(
    item: BudgetWithProgress,
    viewModel: BudgetViewModel,
    onNavigateToTransactions: ((Category) -> Unit)?
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val glassColors = LocalGlassColors.current
    val color = FinTrackPickerColors.getColorById(item.category?.colorId ?: 1, isDark)
    val icon = FinTrackIcons.findIcon(item.category?.iconId ?: 1).resource
    val progress = (item.spentAmount.toFloat() / item.budget.amount).coerceIn(0f, 1f)
    val isOver = item.progress > 1f

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp),
        padding = 8.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Row 1: Icon + Name ... Spent of Total
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(color.copy(alpha = 0.15f))
                        .border(0.5.dp, color.copy(alpha = 0.25f), MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(15.dp)
                    )
                }

                FintrackLabelMediumText(
                    text = item.category?.name ?: stringResource(Res.string.label_unknown),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                FintrackLabelSmallText(
                    text = stringResource(
                        Res.string.label_spent_of_budget,
                        item.spentAmount.toPersianPrice(),
                        item.budget.amount.toPersianPrice()
                    ),
                    color = if (isOver) GlassRed else LocalGlassColors.current.text3,
                    fontSize = 11.sp
                )
            }

            // Row 2: Progress Bar + Percentage
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(LocalGlassColors.current.text.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.6f))))
                    )
                }

                FintrackLabelSmallText(
                    text = stringResource(
                        Res.string.percentage_format,
                        (item.progress * 100).toInt().toLong().toPersianDigits()
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) GlassRed else LocalGlassColors.current.text,
                    fontSize = 11.sp
                )
            }

            // Row 3: Readable Transactions action + Edit / Delete icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                onNavigateToTransactions?.let { callback ->
                    val enabled = item.category != null
                    Row(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(GlassGreen.copy(alpha = 0.12f))
                            .border(1.dp, GlassGreen.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                            .clickable(enabled = enabled) { item.category?.let { callback(it) } }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = GlassGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.navigation_transactions),
                            color = GlassGreen,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                ActionIcon(
                    icon = Icons.Default.Edit,
                    contentDescription = stringResource(Res.string.edit),
                    onClick = { viewModel.onIntent(BudgetIntent.ShowAddBudget(item)) },
                    color = glassColors.text2
                )
                ActionIcon(
                    icon = Icons.Default.Delete,
                    contentDescription = stringResource(Res.string.delete),
                    onClick = { viewModel.onIntent(BudgetIntent.DeleteBudget(item)) },
                    color = Color.Red
                )
            }
        }
    }
}

@Composable
private fun SummaryHeader(totalBudget: Long, totalSpent: Long, totalRemaining: Long) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        tone = GlassTone.Strong,
        padding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            SummaryItem(stringResource(Res.string.title_my_budgets), totalBudget.toPersianPrice())
            SummaryItem(stringResource(Res.string.label_budget_consumed), totalSpent.toPersianPrice(), GlassGreen)
            SummaryItem(stringResource(Res.string.label_remaining), totalRemaining.toPersianPrice(), MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String, color: androidx.compose.ui.graphics.Color? = null) {
    val glassColors = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FintrackLabelSmallText(text = label, color = glassColors.text3)
        FintrackBodyLargeText(text = value, fontWeight = FontWeight.Bold, color = color ?: glassColors.text)
    }
}

@Composable
private fun ActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    color: androidx.compose.ui.graphics.Color
) {
    val glassColors = LocalGlassColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(glassColors.glass)
            .border(1.dp, glassColors.glassEdge, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = color, modifier = Modifier.size(14.dp))
    }
}

private enum class BudgetDeleteScope {
    SINGLE_PERIOD,
    ALL_SERIES
}

@Composable
private fun BudgetDeleteScopeOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    val borderColor = if (selected) MaterialTheme.colorScheme.error else glassColors.glassEdge
    val containerColor = if (selected) MaterialTheme.colorScheme.error.copy(alpha = 0.08f) else glassColors.glass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FintrackBodyLargeText(
                text = title,
                fontWeight = FontWeight.SemiBold,
                color = glassColors.text
            )
            FintrackLabelSmallText(
                text = description,
                color = glassColors.text3
            )
        }
    }
}

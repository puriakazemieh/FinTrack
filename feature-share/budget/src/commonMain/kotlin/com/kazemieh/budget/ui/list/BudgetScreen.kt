package com.kazemieh.budget.ui.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import com.kazemieh.budget.ui.filterType
import com.kazemieh.budget.ui.period
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.clone_selected
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BudgetScreen(
    viewModel: BudgetViewModel = koinViewModel(),
    onBack: () -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit,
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

    state.pendingDeleteBudget?.let { pending ->
        BudgetDeleteConfirmation(
            item = pending,
            onDismiss = { viewModel.onIntent(BudgetIntent.CancelDeleteBudget) },
            onConfirm = { allPeriods -> viewModel.onIntent(BudgetIntent.ConfirmDeleteBudget(allPeriods)) }
        )
    }

    val listState = rememberLazyListState()
    state.detailId?.let { id ->
        val item = (state.dailyBudgets + state.weeklyBudgets + state.monthlyBudgets + state.yearlyBudgets)
            .firstOrNull { it.budget.id == id }
        if (item != null) {
            val close = { viewModel.onIntent(BudgetIntent.ShowDetail(null)) }
            BudgetDetailScreen(
                item = item,
                expenses = state.recentExpenses,
                failed = state.expenseLoadFailed,
                onDismiss = close,
                onEdit = { close(); viewModel.onIntent(BudgetIntent.ShowAddBudget(item)) },
                onDelete = { viewModel.onIntent(BudgetIntent.DeleteBudget(item)) },
                onTransactionClick = onTransactionClick,
                onRetry = { viewModel.onIntent(BudgetIntent.ShowDetail(item)) },
                onAll = onNavigateToTransactions?.let { navigate ->
                    item.category?.let { category -> { close(); navigate(category) } }
                }
            )
            return
        }
    }

    val period = state.dateRange?.filterType.period()
    val rows = when (period) {
        BudgetPeriod.DAILY -> state.dailyBudgets
        BudgetPeriod.WEEKLY -> state.weeklyBudgets
        BudgetPeriod.MONTHLY -> state.monthlyBudgets
        BudgetPeriod.YEARLY -> state.yearlyBudgets
    }.orderedBySeries(state.displayOrder[period].orEmpty())
    val cloneLabel = when (period) {
        BudgetPeriod.DAILY -> if (state.canCloneDaily) Res.string.budget_clone_daily else null
        BudgetPeriod.WEEKLY -> if (state.canCloneWeekly) Res.string.budget_clone_weekly else null
        BudgetPeriod.MONTHLY -> if (state.canCloneMonthly) Res.string.budget_form_copy else null
        BudgetPeriod.YEARLY -> if (state.canCloneYearly) Res.string.budget_clone_yearly else null
    }
    val colors = LocalFintrackColors.current
    val inset = LocalSpacing.current.pageInset
    val hidden = LocalHideBalance.current
    val range = state.dateRange
    val displayLabel = dateRangeLabelText(range?.label, range?.start)
    var actions by remember { mutableStateOf<BudgetWithProgress?>(null) }
    LaunchedEffect(period, range?.start, state.searchQuery) { listState.scrollToItem(0) }

    val title = stringResource(Res.string.label_budgets)
    val reorderDraft = state.reorderDraft
    val cancelReorder = { viewModel.onIntent(BudgetIntent.CancelReorder) }
    PlatformBackHandler(enabled = reorderDraft != null, onBack = cancelReorder)
    FintrackScreen(
        title = title,
        onBack = if (reorderDraft != null) cancelReorder else onBack,
        actions = if (reorderDraft == null) emptyList() else listOf(
            HeaderAction(
                icon = rememberVectorPainter(DesignIcons.Check),
                label = stringResource(Res.string.label_done),
                onClick = { viewModel.onIntent(BudgetIntent.ConfirmReorder) },
                color = FintrackGreen
            )
        ),
        trailingContent = {
            if (reorderDraft == null) {
                HeaderActionMenu(stringResource(Res.string.entity_actions, title)) { dismiss ->
                    ActionMenuItem(stringResource(Res.string.filter), DesignIcons.SlidersHorizontal) {
                        dismiss()
                        showPeriodOptions = !showPeriodOptions
                    }
                    ActionMenuItem(stringResource(Res.string.reorder_list), DesignIcons.GripVertical) {
                        dismiss()
                        viewModel.onIntent(BudgetIntent.StartReorder)
                    }
                }
            }
        }
    ) {
        if (reorderDraft != null) {
            if (reorderDraft.isEmpty()) {
                EmptyList()
            } else {
                EntityList(
                    title = title,
                    query = "",
                    onQueryChange = {},
                    onAddClick = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    showActions = false,
                    showAddFab = false,
                    isReorderMode = true,
                    dockAddButton = true,
                    onMove = { from, to -> viewModel.onIntent(BudgetIntent.MoveBudget(from, to)) },
                    items = reorderDraft.map { item ->
                        EntityItem(
                            id = requireNotNull(item.budget.id),
                            name = item.category?.name ?: stringResource(Res.string.label_unknown),
                            symbol = DesignIcons.ChartPie,
                            tone = ToolTone.Default
                        )
                    }
                )
            }
            return@FintrackScreen
        }

        Column(Modifier.fillMaxSize()) {
            if (showPeriodOptions || state.searchQuery.isNotBlank()) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(BudgetIntent.UpdateSearchQuery(it)) },
                    placeholder = stringResource(Res.string.hint_search_in, stringResource(Res.string.label_budgets)),
                    modifier = Modifier.padding(horizontal = inset, vertical = 6.dp)
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = inset, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showPeriodOptions) item {
                    CollapsiblePeriodNavigator(
                        visible = true,
                        currentPeriod = range?.filterType ?: DateFilterType.THIS_MONTH,
                        periodLabel = displayLabel,
                        periodSubLabel = range?.let { stringResource(Res.string.label_date_range_span,
                            DateUtils.formatDate(it.start), DateUtils.formatDate(it.end)) }.orEmpty(),
                        onPeriodSelected = { viewModel.onIntent(BudgetIntent.ChangeFilterType(it)) },
                        onPrevClick = { viewModel.onIntent(BudgetIntent.ShiftRange(Direction.PREVIOUS)) },
                        onNextClick = { viewModel.onIntent(BudgetIntent.ShiftRange(Direction.NEXT)) },
                        modifier = Modifier.fillMaxWidth(), excludeCustomRange = true
                    )
                }
                item {
                    val total = rows.sumOf { it.budget.amount }
                    val spent = rows.sumOf { it.spentAmount }
                    FinancialSummaryCard(
                        title = stringResource(Res.string.budget_form_remaining, displayLabel),
                        titleIcon = { Icon(DesignIcons.ChartPie, null, tint = colors.onBalance) },
                        value = if (hidden) "••••••" else localizedDigits((total - spent).coerceAtLeast(0).toPersianPrice())
                    ) {
                        if (!hidden) FintrackBodySmallText(
                            stringResource(Res.string.budget_form_spent, localizedDigits(spent.toPersianPrice()),
                                localizedDigits(total.toPersianPrice())), color = colors.onBalance
                        )
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.budget_form_breakdown), Modifier.weight(1f),
                            color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        if (cloneLabel != null) TextButton(onClick = {
                            viewModel.onIntent(BudgetIntent.CloneFromPrevious(period))
                        }) { Text(stringResource(cloneLabel), color = colors.accent) }
                    }
                }
                if (rows.isEmpty() && !state.isLoading) item { EmptyList() }
                items(rows, key = { it.budget.id ?: "${it.budget.categoryId}_${it.budget.startAt}" }) { item ->
                    BudgetRow(item,
                        onClick = { viewModel.onIntent(BudgetIntent.ShowDetail(item)) },
                        onActions = { actions = item })
                }
            }
            ListAddButton(stringResource(Res.string.list_create_budget), { viewModel.onIntent(BudgetIntent.ShowAddBudget()) })
        }
        actions?.let { item ->
            EntityActionsBottomSheet(
                name = item.category?.name ?: stringResource(Res.string.label_unknown),
                isDefault = false, onDismiss = { actions = null },
                onEdit = { viewModel.onIntent(BudgetIntent.ShowAddBudget(item)) },
                onDelete = { viewModel.onIntent(BudgetIntent.DeleteBudget(item)) },
                onFilter = onNavigateToTransactions?.let { navigate -> item.category?.let { category -> { navigate(category) } } }
            )
        }

        if (state.isAddBudgetShow) {
            AddBudgetBottomSheet(
                budgetWithProgress = state.selectedBudget,
                defaultStartAt = state.dateRange?.start,
                defaultRangeEnd = state.dateRange?.end,
                defaultPeriod = period,
                onSaved = { savedPeriod, start -> viewModel.onIntent(BudgetIntent.Saved(savedPeriod, start)) },
                onDismiss = { viewModel.onIntent(BudgetIntent.ShowAddBudget()) }
            )
        }

        state.cloneCandidates?.let { candidates ->
            SheetFrame(
                title = stringResource(when (state.cloneTargetPeriod) {
                    BudgetPeriod.DAILY -> Res.string.budget_clone_daily
                    BudgetPeriod.WEEKLY -> Res.string.budget_clone_weekly
                    BudgetPeriod.MONTHLY -> Res.string.budget_form_copy_title
                    BudgetPeriod.YEARLY -> Res.string.budget_clone_yearly
                    null -> Res.string.budget_clone_dialog_title
                }),
                onDismiss = { viewModel.onIntent(BudgetIntent.CancelCloneBudgets) },
                primaryButtonText = stringResource(
                    Res.string.clone_selected,
                    state.selectedCloneBudgetIds.size.toLong().toPersianDigits()
                ),
                primaryEnabled = state.selectedCloneBudgetIds.isNotEmpty() && !state.isLoading,
                onPrimaryClick = { viewModel.onIntent(BudgetIntent.ConfirmCloneBudgets) }
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FintrackCard(Modifier.fillMaxWidth(), padding = 6.dp) {
                        Column(Modifier.padding(horizontal = 10.dp)) {
                            candidates.forEach { candidate ->
                                val id = candidate.budget.id
                                val selected = id in state.selectedCloneBudgetIds
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                        .toggleable(
                                            value = selected,
                                            enabled = id != null && !state.isLoading,
                                            role = androidx.compose.ui.semantics.Role.Switch,
                                            onValueChange = { id?.let { viewModel.onIntent(BudgetIntent.ToggleCloneSelection(it)) } }
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        FintrackBodyLargeText(
                                            text = candidate.category?.name ?: stringResource(Res.string.label_unknown),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        com.kazemieh.designsystem.component.surface.Switch(
                                            on = selected, onToggle = {}, interactive = false,
                                            checkedTrackColor = colors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FintrackBodyMediumText(
                        stringResource(Res.string.clone_budget_note),
                        color = colors.accent,
                        modifier = Modifier.fillMaxWidth()
                            .background(colors.accentSoft, MaterialTheme.shapes.large)
                            .padding(14.dp)
                    )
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
private fun BudgetRow(item: BudgetWithProgress, onClick: () -> Unit, onActions: () -> Unit) {
    val colors = LocalFintrackColors.current
    val percent = item.exactPercentage()
    val remaining = item.budget.amount - item.spentAmount
    val tint = when {
        remaining < 0 -> MaterialTheme.colorScheme.error
        percent > 80 -> FintrackBudgetWarning
        else -> colors.accent
    }
    val hidden = LocalHideBalance.current
    FintrackCard(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .combinedClickable(onClick = onClick, onLongClick = onActions,
                onLongClickLabel = stringResource(Res.string.edit)),
        padding = 16.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(item.category?.name ?: stringResource(Res.string.label_unknown), Modifier.weight(1f),
                    fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.text)
                Text(stringResource(Res.string.budget_detail_percent, percent.toString(), "%"),
                    color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            BudgetProgress(item, tint)
            FintrackLabelMediumText(
                if (hidden) "••••••" else stringResource(
                    if (remaining < 0) Res.string.budget_form_over else Res.string.budget_form_left,
                    localizedDigits(kotlin.math.abs(remaining).toPersianPrice()) + " " +
                        com.kazemieh.money.Currency.valueOf(item.budget.currencyCode).symbol
                ), color = colors.text2
            )
        }
    }
}

@Composable
internal fun BudgetProgress(item: BudgetWithProgress, tint: Color) {
    val fraction = if (item.budget.amount > 0)
        (item.spentAmount.toFloat() / item.budget.amount).coerceIn(0f, 1f) else 0f
    Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(LocalFintrackColors.current.divider)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(tint))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetDeleteConfirmation(
    item: BudgetWithProgress,
    onDismiss: () -> Unit,
    onConfirm: (allPeriods: Boolean) -> Unit
) {
    var selectedScope by remember(item.budget.id) { mutableStateOf<BudgetDeleteScope?>(null) }
    DeleteBottomSheet(
        title = stringResource(Res.string.budget_delete_title),
        itemName = item.category?.name ?: "",
        message = stringResource(Res.string.budget_delete_message, item.category?.name ?: ""),
        confirmButtonText = stringResource(Res.string.delete),
        confirmEnabled = selectedScope != null,
        dismissButtonText = stringResource(Res.string.cancell_),
        dismissClicked = onDismiss,
        confirmClicked = {
            val scope = selectedScope ?: return@DeleteBottomSheet
            onConfirm(scope == BudgetDeleteScope.ALL_SERIES)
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
                    color = LocalFintrackColors.current.text2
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

@Composable
private fun BudgetDeleteScopeOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val borderColor = if (selected) MaterialTheme.colorScheme.error else surfaceColors.border
    val containerColor = if (selected) MaterialTheme.colorScheme.errorContainer else surfaceColors.cardSurface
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
                color = surfaceColors.text
            )
            FintrackLabelSmallText(
                text = description,
                color = surfaceColors.text3
            )
        }
    }
}

private enum class BudgetDeleteScope { SINGLE_PERIOD, ALL_SERIES }

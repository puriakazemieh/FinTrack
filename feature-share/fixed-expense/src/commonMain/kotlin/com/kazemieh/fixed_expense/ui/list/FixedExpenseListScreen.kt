package com.kazemieh.fixed_expense.ui.list

import com.kazemieh.designsystem.component.surface.datePeriodLabelText
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.Tabs
import fintrack.core.designsystem.generated.resources.fixed_already_recorded
import fintrack.core.designsystem.generated.resources.this_month
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.Direction
import com.kazemieh.common.model.*
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.model.resolveString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.fixed_expense.ui.component.FixedExpenseRepeatConfirmation
import com.kazemieh.fixed_expense.ui.detail.AddFixedExpenseBottomSheet
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FixedExpenseListScreen(
    onBack: () -> Unit,
    viewModel: FixedExpenseListViewModel = koinViewModel(),
    initialExpenseId: Long? = null
) {
    var pending by remember { mutableStateOf<FixedExpense?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddExpense by rememberSaveable(initialExpenseId) { mutableStateOf(initialExpenseId != null) }
    var selectedExpenseId by rememberSaveable(initialExpenseId) { mutableStateOf(initialExpenseId) }
    var showPeriodOptions by rememberSaveable { mutableStateOf(false) }
    val surfaceColors = LocalFintrackColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val activeFilterCount = state.filterCategories.size + state.filterSources.size +
        state.filterTags.size + state.filterPersons.size

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is FixedExpenseListEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message.resolveString())
                }
            }
        }
    }

    val displayLabel = dateRangeLabelText(state.dateRange?.label, state.dateRange?.start)
    val range = state.dateRange
    var recordedOnly by rememberSaveable { mutableStateOf(false) }
    val groups = if (!recordedOnly) state.grouped else state.grouped.mapValues { (_, expenses) ->
        expenses.filter { state.postingStatuses[it.id]?.hasPrimaryPosting == true }
    }
    val calendar = LocalCalendarSystem.current
    val monthGroups = groups.values.flatten().sortedBy {
        state.postingStatuses[it.id]?.periodDueDate ?: it.nextDueDate
    }.groupBy {
        val due = state.postingStatuses[it.id]?.periodDueDate ?: it.nextDueDate
        localizedDigits(formatCalendarDate(due, calendar).substringAfter(" / ").replace(" / ", " "))
    }
    val visibleCurrencies = groups.values.flatten().filter { it.isActive }.groupBy { it.currencyCode }
    val selectedPeriod = when {
        recordedOnly -> 2
        range?.filterType == DateFilterType.THIS_MONTH -> 0
        range?.filterType == DateFilterType.NEXT_MONTH -> 1
        else -> -1
    }
    val periodSubLabel = if (range != null && range.start > 0L && range.end > 0L) {
        val startText = DateUtils.formatDate(range.start)
        val endText = DateUtils.formatDate(range.end)
        if (startText == endText) startText
        else stringResource(Res.string.label_date_range_span, startText, endText)
    } else ""

    FintrackScreen(
        title = stringResource(Res.string.title_fixed_expense_management),
        onBack = onBack,
        trailingContent = {
            IconButton(onClick = { showPeriodOptions = !showPeriodOptions }) {
                Icon(Icons.Default.Tune, stringResource(Res.string.filter))
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CollapsiblePeriodNavigator(
                visible = showPeriodOptions,
                currentPeriod = state.dateRange?.filterType ?: DateFilterType.THIS_MONTH,
                periodLabel = displayLabel,
                periodSubLabel = periodSubLabel,
                onPeriodSelected = {
                    recordedOnly = false
                    viewModel.onIntent(FixedExpenseListIntent.ChangeFilterType(it))
                },
                onPrevClick = { viewModel.onIntent(FixedExpenseListIntent.ShiftRange(Direction.PREVIOUS)) },
                onNextClick = { viewModel.onIntent(FixedExpenseListIntent.ShiftRange(Direction.NEXT)) },
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                excludeCustomRange = true
            )

            val totals = visibleCurrencies.entries.toList()
            val firstTotal = totals.firstOrNull()
            val firstCurrency = firstTotal?.let { Currency.valueOf(it.key) }
            FinancialSummaryCard(
                titleIcon = { Icon(DesignIcons.Repeat, null, tint = surfaceColors.onBalance) },
                title = stringResource(Res.string.fixed_month_commitment),
                unit = firstCurrency?.let { localizedCurrencyUnit(it) } ?: localizedCurrencyUnit(),
                value = if (LocalHideBalance.current) "••••••"
                    else (firstTotal?.value?.sumOf { it.amount } ?: 0L).toPersianPrice(),
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp)
            ) {
                if (!LocalHideBalance.current) totals.drop(1).forEach { (code, expenses) ->
                    val currency = Currency.valueOf(code)
                    FintrackBodyMediumText(
                        localizedDigits(MoneyFormatter.format(expenses.sumOf { it.amount }, currency)),
                        color = surfaceColors.onBalance
                    )
                }
            }
            Tabs(
                tabs = listOf(
                    datePeriodLabelText(DateFilterType.THIS_MONTH),
                    stringResource(Res.string.fixed_upcoming),
                    stringResource(Res.string.fixed_already_recorded)
                ),
                active = selectedPeriod,
                onChange = { tab ->
                    recordedOnly = tab == 2
                    if (!recordedOnly) {
                        val type = if (tab == 0) DateFilterType.THIS_MONTH else DateFilterType.NEXT_MONTH
                        viewModel.onIntent(FixedExpenseListIntent.ChangeFilterType(type))
                    }
                },
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(FixedExpenseListIntent.UpdateSearchQuery(it)) },
                    placeholder = stringResource(Res.string.label_search),
                    modifier = Modifier.weight(1f)
                )
                if (showPeriodOptions || activeFilterCount > 0) {
                    FixedExpenseFilterButton(activeFilterCount) {
                        viewModel.onIntent(FixedExpenseListIntent.OnFilterClick)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = LocalSpacing.current.pageInset, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (monthGroups.isEmpty() && (recordedOnly || !state.canCloneOnce)) item { EmptyList() }
                monthGroups.forEach { (month, expenses) ->
                    item(key = month) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            FintrackBodyLargeText(month, fontWeight = FontWeight.Bold)
                            val currency = expenses.map { it.currencyCode }.distinct().singleOrNull()
                            if (currency != null) {
                                FintrackLabelMediumText(localizedCurrencyUnit(Currency.valueOf(currency)),
                                    color = surfaceColors.accent)
                            }
                        }
                    }
                    items(expenses, key = { it.id }) { expense ->
                        FixedExpenseCard(expense, state.postingStatuses[expense.id]?.periodDueDate, showFrequency = true) {
                            detailId = expense.id
                        }
                    }
                }
                if (!recordedOnly && state.canCloneOnce) {
                    item {
                        TextButton(onClick = { viewModel.onIntent(FixedExpenseListIntent.CloneOnceFromPrevious) }) {
                            Text(stringResource(Res.string.fixed_expense_clone_once))
                        }
                    }
                }
            }
            ListAddButton(
                label = stringResource(Res.string.list_create_fixed),
                onClick = { selectedExpenseId = null; showAddExpense = true }
            )
        }

        val detail = state.expenses.firstOrNull { it.id == detailId }
        if (detail != null && pending == null && !state.isDeleteShow && !showAddExpense) {
            FixedExpenseDetailSheet(
                expense = detail,
                state = state,
                onDismiss = { detailId = null },
                onEdit = {
                    selectedExpenseId = detail.id
                    showAddExpense = true
                },
                onDelete = { viewModel.onIntent(FixedExpenseListIntent.OnDeleteClick(detail)) },
                onRegister = {
                    if (state.postingStatuses[detail.id]?.hasPrimaryPosting == true) {
                        viewModel.onIntent(FixedExpenseListIntent.RegisterAsTransaction(detail))
                    } else {
                        pending = detail
                    }
                }
            )
        }

        if (showAddExpense) {
            AddFixedExpenseBottomSheet(
                expenseId = selectedExpenseId,
                onDismiss = { showAddExpense = false; selectedExpenseId = null }
            )
        }

        if (state.isDeleteShow && state.selectedExpense != null) {
            DeleteBottomSheet(
                itemName = state.selectedExpense?.title?.takeIf { it.isNotBlank() }
                    ?: state.selectedExpense?.categoryName
                    ?: state.selectedExpense?.description,
                dismissClicked = { viewModel.onIntent(FixedExpenseListIntent.OnDeleteClick(null)) },
                confirmClicked = { viewModel.onIntent(FixedExpenseListIntent.ConfirmDelete) }
            )
        }

        pending?.let { expense ->
            FixedExpenseReviewSheet(
                expense = expense,
                dueDate = state.postingStatuses[expense.id]?.periodDueDate,
                onDismiss = { pending = null },
                onConfirm = {
                    pending = null
                    viewModel.onIntent(FixedExpenseListIntent.RegisterAsTransaction(expense))
                }
            )
        }

        state.repeatConfirmation?.let { command ->
            FixedExpenseRepeatConfirmation(
                command = command,
                busy = command.expense.id in state.postingIds,
                error = state.postingMessages[command.expense.id].takeIf { command.expense.id in state.postingFailures },
                onDismiss = { viewModel.onIntent(FixedExpenseListIntent.DismissRepeat) },
                onConfirm = { viewModel.onIntent(FixedExpenseListIntent.ConfirmRepeat) }
            )
        }

        if (state.showFilterSheet) {
            FixedExpenseFilterBottomSheet(
                selectedCategories = state.filterCategories,
                selectedSources = state.filterSources,
                selectedTags = state.filterTags,
                selectedPersons = state.filterPersons,
                onReset = { viewModel.onIntent(FixedExpenseListIntent.OnFilterReset) },
                onDismiss = { viewModel.onIntent(FixedExpenseListIntent.OnFilterSheetDismiss) },
                onUpdate = { cats: Set<Category>, srcs: Set<Source>, tags: Set<Tag>, pers: Set<Person> ->
                    viewModel.onIntent(FixedExpenseListIntent.OnFilterUpdate(cats, srcs, tags, pers))
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp)
        )
    }
}


@Composable
private fun FixedExpenseFilterButton(count: Int, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    val active = count > 0
    val localizedCount = localizedDigits(count.toString())
    val selection = if (active) stringResource(Res.string.bulk_count, localizedCount) else null
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) colors.accentSoft else colors.cardSurface)
            .semantics { if (selection != null) stateDescription = selection }
    ) {
        BadgedBox(
            badge = {
                if (active) {
                    Badge(
                        modifier = Modifier.clearAndSetSemantics {},
                        containerColor = colors.action,
                        contentColor = colors.onAction
                    ) {
                        Text(localizedCount)
                    }
                }
            }
        ) {
            Icon(
                Icons.Default.FilterList,
                contentDescription = stringResource(Res.string.fixed_advanced_filters),
                tint = if (active) colors.accent else colors.text
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FixedExpenseFilterBottomSheet(
    selectedCategories: Set<Category>,
    selectedSources: Set<Source>,
    selectedTags: Set<Tag>,
    selectedPersons: Set<Person>,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onUpdate: (Set<Category>, Set<Source>, Set<Tag>, Set<Person>) -> Unit
) {
    var cats by remember { mutableStateOf(selectedCategories) }
    var srcs by remember { mutableStateOf(selectedSources) }
    var tags by remember { mutableStateOf(selectedTags) }
    var pers by remember { mutableStateOf(selectedPersons) }

    SheetFrame(
        title = stringResource(Res.string.filter),
        sub = stringResource(Res.string.msg_filters_combined),
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxHeight(0.90f),
        isFullScreen = true,
        horizontalPadding = 20.dp,
        trailingContent = {
            TextButton(onClick = {
                cats = emptySet()
                srcs = emptySet()
                tags = emptySet()
                pers = emptySet()
                onReset()
            }) {
                FintrackLabelMediumText(
                    text = stringResource(Res.string.btn_clear_all),
                    color = FintrackRed
                )
            }
        },
        primaryButtonText = stringResource(Res.string.save_),
        onPrimaryClick = {
            onUpdate(cats, srcs, tags, pers)
            onDismiss()
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            FilterSection(title = stringResource(Res.string.category)) {
                CategoryFilterSelectionContent(
                    selectedCategories = cats,
                    selectedTransactionType = TransactionType.EXPENSE,
                    isAllSelected = cats.isEmpty(),
                    onSelectionChanged = { selected, _ ->
                        cats = selected
                    }
                )
            }

            FilterSection(title = stringResource(Res.string.source)) {
                SourceFilterSelectionContent(
                    selectedSources = srcs,
                    isAllSelected = srcs.isEmpty(),
                    onSelectionChanged = { selected, _ ->
                        srcs = selected
                    }
                )
            }

            FilterSection(title = stringResource(Res.string.tags)) {
                TagFilterSelectionContent(
                    selectedTags = tags,
                    isAllSelected = tags.isEmpty(),
                    onSelectionChanged = { selected, _ ->
                        tags = selected
                    }
                )
            }

            FilterSection(title = stringResource(Res.string.persons)) {
                PersonFilterSelectionContent(
                    selectedPersons = pers,
                    isAllSelected = pers.isEmpty(),
                    onSelectionChanged = { selected, _ ->
                        pers = selected
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(FintrackGreen)
            )
            FintrackLabelMediumText(
                text = title,
                color = surfaceColors.text,
                fontWeight = FontWeight.Bold
            )
        }
        content()
    }
}

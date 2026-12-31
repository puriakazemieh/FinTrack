package com.kazemieh.fixed_expense.ui.list

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.DesignIcons
import fintrack.core.designsystem.generated.resources.label_next_due
import com.kazemieh.designsystem.component.surface.Tabs
import fintrack.core.designsystem.generated.resources.fixed_already_recorded
import fintrack.core.designsystem.generated.resources.next_month
import fintrack.core.designsystem.generated.resources.this_month
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.kazemieh.fixed_expense.ui.component.FixedExpensePostingAction
import com.kazemieh.fixed_expense.ui.component.FixedExpenseRepeatConfirmation
import com.kazemieh.fixed_expense.ui.detail.AddFixedExpenseBottomSheet
import com.kazemieh.money.Currency
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val SECTION_ORDER = listOf(
    RecurrenceType.DAILY,
    RecurrenceType.WEEKLY,
    RecurrenceType.MONTHLY,
    RecurrenceType.YEARLY,
    RecurrenceType.CUSTOM,
    RecurrenceType.ONCE
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FixedExpenseListScreen(
    onBack: () -> Unit,
    viewModel: FixedExpenseListViewModel = koinViewModel(),
    initialExpenseId: Long? = null
) {
    var pending by remember { mutableStateOf<FixedExpense?>(null) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddExpense by rememberSaveable(initialExpenseId) { mutableStateOf(initialExpenseId != null) }
    var selectedExpenseId by rememberSaveable(initialExpenseId) { mutableStateOf(initialExpenseId) }
    var showPeriodOptions by rememberSaveable { mutableStateOf(false) }
    val surfaceColors = LocalFintrackColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is FixedExpenseListEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message.resolveString())
                }
            }
        }
    }

    val displayLabel = dateRangeLabelText(state.dateRange?.label)
    val range = state.dateRange
    var recordedOnly by rememberSaveable { mutableStateOf(false) }
    val groups = if (!recordedOnly) state.grouped else state.grouped.mapValues { (_, expenses) ->
        expenses.filter { state.postingStatuses[it.id]?.hasPrimaryPosting == true }
    }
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
        sub = periodSubLabel.ifEmpty { displayLabel },
        onBack = onBack,
        trailingContent = {
            PeriodToggleChip(
                label = displayLabel,
                expanded = showPeriodOptions,
                onToggle = { showPeriodOptions = !showPeriodOptions }
            )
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

            FinancialSummaryCard(
                titleIcon = {
                    androidx.compose.material3.Icon(com.kazemieh.designsystem.DesignIcons.Repeat, null,
                        tint = com.kazemieh.designsystem.LocalFintrackColors.current.onBalance)
                },
                title = stringResource(Res.string.label_approx_monthly_total),
                value = if (LocalHideBalance.current) "••••••" else state.totalApprox.toPersianPrice(),
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
            )
            Tabs(
                tabs = listOf(Res.string.this_month, Res.string.next_month, Res.string.fixed_already_recorded)
                    .map { stringResource(it) },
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(FixedExpenseListIntent.UpdateSearchQuery(it)) },
                    placeholder = stringResource(Res.string.hint_search_in, stringResource(Res.string.title_fixed_expense_management)),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { viewModel.onIntent(FixedExpenseListIntent.OnFilterClick) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() || state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty())
                                MaterialTheme.colorScheme.primaryContainer else surfaceColors.cardSurface
                        )
                        .border(
                            1.dp,
                            if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() || state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty())
                                FintrackGreen else surfaceColors.border,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() || state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty())
                            FintrackGreen else surfaceColors.text2
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                if (groups.values.all { it.isEmpty() } && (recordedOnly || !state.canCloneOnce)) {
                    item { EmptyList() }
                }
                SECTION_ORDER.forEach { recurrence ->
                    val expenses = groups[recurrence].orEmpty()
                    val showClone = !recordedOnly && recurrence == RecurrenceType.ONCE && state.canCloneOnce
                    if (expenses.isNotEmpty() || showClone) {
                        stickyHeader {
                            SectionHeader(
                                title = recurrenceLabel(recurrence),
                                cloneLabel = if (showClone) stringResource(Res.string.fixed_expense_clone_once) else null,
                                onClone = { viewModel.onIntent(FixedExpenseListIntent.CloneOnceFromPrevious) }
                            )
                        }
                        if (expenses.isEmpty()) item { EmptyList() }
                        items(expenses, key = { it.id }) { expense ->
                            FixedExpenseRow(
                                expense = expense,
                                postingState = state,
                                onEdit = { selectedExpenseId = expense.id; showAddExpense = true },
                                onDelete = {
                                    viewModel.onIntent(
                                        FixedExpenseListIntent.OnDeleteClick(
                                            expense
                                        )
                                    )
                                },
                                onRegister = {
                                    if (state.postingStatuses[expense.id]?.hasPrimaryPosting == true) {
                                        viewModel.onIntent(FixedExpenseListIntent.RegisterAsTransaction(expense))
                                    } else {
                                        pending = expense
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        ListAddButton(
            label = stringResource(Res.string.list_create_fixed),
            onClick = { selectedExpenseId = null; showAddExpense = true },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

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
            PaymentReviewSheet(
                title = stringResource(Res.string.review_fixed),
                name = expense.title.ifBlank { expense.description.orEmpty() },
                amount = expense.amount,
                currency = Currency.valueOf(expense.currencyCode),
                dueDate = state.postingStatuses[expense.id]?.periodDueDate ?: expense.nextDueDate,
                source = expense.sourceName,
                category = expense.categoryName,
                action = stringResource(Res.string.review_record),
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
private fun recurrenceLabel(recurrence: RecurrenceType): String = when (recurrence) {
    RecurrenceType.DAILY -> stringResource(Res.string.frequency_daily)
    RecurrenceType.WEEKLY -> stringResource(Res.string.frequency_weekly)
    RecurrenceType.MONTHLY -> stringResource(Res.string.frequency_monthly)
    RecurrenceType.YEARLY -> stringResource(Res.string.frequency_yearly)
    RecurrenceType.CUSTOM -> stringResource(Res.string.custom_date)
    RecurrenceType.ONCE -> stringResource(Res.string.dp_today)
    else -> stringResource(Res.string.all)
}

@Composable
private fun SectionHeader(
    title: String,
    cloneLabel: String? = null,
    onClone: () -> Unit = {}
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = Modifier
            .stickyHeaderSurface()
            .padding(horizontal = LocalSpacing.current.pageInset, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyLargeText(text = title, fontWeight = FontWeight.Bold, color = surfaceColors.text)
        if (cloneLabel != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onClone)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = FintrackGreen,
                    modifier = Modifier.size(13.dp)
                )
                FintrackLabelSmallText(
                    text = cloneLabel,
                    color = FintrackGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FixedExpenseRow(
    expense: FixedExpense,
    postingState: FixedExpenseListState,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRegister: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    var expanded by rememberSaveable(expense.id) { mutableStateOf(false) }
    val title = expense.title.ifBlank {
        expense.categoryName ?: expense.description?.takeIf { it.isNotBlank() }
            ?: stringResource(Res.string.label_unknown_person)
    }
    val due = postingState.postingStatuses[expense.id]?.periodDueDate ?: expense.nextDueDate
    val feedback = postingState.postingMessages[expense.id]
    LaunchedEffect(feedback) {
        if (feedback != null) expanded = true
    }
    FintrackCard(
        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp),
        padding = 12.dp
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).toggleable(
                    expanded, role = Role.Button, onValueChange = { expanded = it }
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,
                    RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
                    Icon(DesignIcons.Repeat, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f)) {
                    FintrackTitleSmallText(title, fontWeight = FontWeight.SemiBold,
                        color = if (expense.isActive) surfaceColors.text else surfaceColors.text3)
                    FintrackLabelSmallText(
                        stringResource(Res.string.label_next_due,
                            localizedDigits(formatCalendarDate(due, LocalCalendarSystem.current))),
                        color = surfaceColors.text2
                    )
                }
                FintrackLabelMediumText(widgetAmount(expense.amount, expense.currencyCode),
                    modifier = Modifier.widthIn(max = 116.dp), fontWeight = FontWeight.Bold)
                Icon(if (expanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown,
                    null, Modifier.size(18.dp), tint = surfaceColors.text2)
            }
            if (!expanded) return@Column
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (expense.tagNames.isNotEmpty() || expense.personNames.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            expense.tagNames.forEach { name ->
                                FintrackLabelSmallText(
                                    text = "#$name",
                                    color = FintrackGreen,
                                    fontSize = 10.sp
                                )
                            }
                            expense.personNames.forEach { name ->
                                FintrackLabelSmallText(
                                    text = name,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    val rangeText = expense.endDate?.let {
                        stringResource(
                            Res.string.label_date_range_span,
                            DateUtils.formatDate(expense.startDate),
                            DateUtils.formatDate(it)
                        )
                    } ?: stringResource(
                        Res.string.label_date_range_from,
                        DateUtils.formatDate(expense.startDate)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = surfaceColors.text3,
                            modifier = Modifier.size(12.dp)
                        )
                        FintrackLabelSmallText(
                            text = rangeText,
                            color = surfaceColors.text3,
                            maxLines = 1
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RowActionIcon(icon = Icons.Default.Edit, tint = surfaceColors.text2, onClick = onEdit)
                        RowActionIcon(icon = Icons.Default.Delete, tint = FintrackRed, onClick = onDelete)
                    }
                }
            }
            FixedExpensePostingAction(
                status = postingState.postingStatuses[expense.id],
                busy = expense.id in postingState.postingIds,
                enabled = postingState.postingIds.isEmpty(),
                statusFailed = postingState.postingStatusFailed,
                feedback = feedback,
                failed = expense.id in postingState.postingFailures,
                onRegister = onRegister,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun RowActionIcon(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(surfaceColors.cardSurface)
            .border(1.dp, surfaceColors.border, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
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
        title = stringResource(Res.string.report),
        sub = stringResource(Res.string.msg_filters_combined),
        onDismiss = onDismiss,
        horizontalPadding = 20.dp,
        trailingContent = {
            TextButton(onClick = onReset) {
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

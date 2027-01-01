package com.kazemieh.debt.ui.list

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.*
import com.kazemieh.common.toPersianPrice
import com.kazemieh.debt.ui.add.AddDebtBottomSheet
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackInlineFeedback
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    onBack: () -> Unit,
    onNavigateToPersonDetail: (Long) -> Unit,
    viewModel: DebtViewModel = koinViewModel(),
    initialDebtId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val surfaceColors = LocalFintrackColors.current

    LaunchedEffect(Unit) {
        viewModel.onIntent(DebtIntent.ObserveAllDebts)
    }

    var selectedDebtForEdit by rememberSaveable(initialDebtId) { mutableStateOf<Long?>(null) }
    var selectedDebtForDelete by remember { mutableStateOf<DebtWithRelations?>(null) }
    var showAddDebt by rememberSaveable(initialDebtId) { mutableStateOf(false) }
    var showModes by rememberSaveable { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var initialDebtOpened by rememberSaveable(initialDebtId) { mutableStateOf(false) }

    LaunchedEffect(initialDebtId, state.debts) {
        if (!initialDebtOpened && initialDebtId != null && initialDebtId > 0L) {
            val match = state.debts.firstOrNull { it.debt.id == initialDebtId }
            if (match != null) {
                initialDebtOpened = true
                selectedDebtForEdit = initialDebtId
                showAddDebt = true
            }
        }
    }

    FintrackScreen(
        title = stringResource(Res.string.navigation_debts),
        onBack = onBack,
        trailingContent = {
            IconButton(onClick = { showModes = !showModes }) {
                Icon(com.kazemieh.designsystem.DesignIcons.SlidersHorizontal, stringResource(Res.string.filter))
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val visibleDebts = state.filteredDebts.filter { state.tab.accepts(it.debt) }
            val inset = LocalSpacing.current.pageInset
            val calendar = LocalCalendarSystem.current
            val grouped = visibleDebts.groupBy { item ->
                localizedDigits(formatCalendarDate(item.debt.dueDate ?: item.debt.date, calendar)
                    .substringAfter(" / ").replace(" / ", " "))
            }
            val tabs = listOf(DebtTab.PAYABLE, DebtTab.RECEIVABLE, DebtTab.SETTLED)
            val summary = state.debts.filter { state.tab.accepts(it.debt) }
            val label = when (state.tab) {
                DebtTab.PAYABLE -> Res.string.debt_list_payable_total
                DebtTab.RECEIVABLE -> Res.string.debt_list_receivable_total
                DebtTab.SETTLED -> Res.string.debt_settled_tab
                DebtTab.ALL -> Res.string.debt_list_payable_total
            }
            DebtSummaryCard(
                label = stringResource(label),
                items = if (state.tab == DebtTab.ALL) {
                    summary.filter { !it.debt.isSettled && it.debt.type == DebtType.OWED_BY_ME }
                } else summary,
                modifier = Modifier.padding(horizontal = inset, vertical = 6.dp),
                additionalReceivables = if (state.tab == DebtTab.ALL) summary.filter {
                    !it.debt.isSettled && it.debt.type == DebtType.OWED_TO_ME
                } else emptyList()
            )
            Tabs(
                tabs = listOf(Res.string.debt_tab_payable, Res.string.debt_tab_receivable, Res.string.debt_settled_tab)
                    .map { stringResource(it) },
                active = tabs.indexOf(state.tab),
                onChange = { viewModel.onIntent(DebtIntent.SelectTab(tabs[it])) },
                modifier = Modifier.padding(horizontal = inset, vertical = 8.dp)
            )
            SearchBar(
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(DebtIntent.UpdateSearchQuery(it)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 4.dp)
            )
            if (showModes || state.tab == DebtTab.ALL) {
                Row(Modifier.fillMaxWidth().padding(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = state.tab == DebtTab.ALL,
                        onClick = { viewModel.onIntent(DebtIntent.SelectTab(
                            if (state.tab == DebtTab.ALL) DebtTab.PAYABLE else DebtTab.ALL
                        )) },
                        label = { Text(stringResource(Res.string.all)) }
                    )
                    FilterChip(
                        selected = state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() ||
                            state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty(),
                        onClick = { viewModel.onIntent(DebtIntent.OnFilterClick) },
                        label = { Text(stringResource(Res.string.filter)) }
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = inset, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (visibleDebts.isEmpty() && !state.isLoading) {
                    item { com.kazemieh.designsystem.component.EmptyList() }
                }
                grouped.forEach { (month, items) ->
                    item(key = month) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            FintrackBodyMediumText(month, fontWeight = FontWeight.Bold)
                            items.map { it.debt.currencyCode }.distinct().singleOrNull()?.let {
                                FintrackLabelMediumText(localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(it)),
                                    color = surfaceColors.accent)
                            }
                        }
                    }
                    items(items.size, key = { index -> items[index].debt.id }) { index ->
                        val record = items[index]
                        DebtRecordCard(record) { detailId = record.debt.id }
                    }
                }
            }
            ListAddButton(
                label = stringResource(if (state.tab == DebtTab.RECEIVABLE) Res.string.debt_form_register_credit
                    else Res.string.list_create_debt),
                onClick = {
                    selectedDebtForEdit = null
                    showAddDebt = true
                }
            )
        }

        val detail = state.debts.firstOrNull { it.debt.id == detailId }
        if (detail != null && !showAddDebt && selectedDebtForDelete == null && state.settlementSheet == null) {
            DebtDetailSheet(
                item = detail,
                onDismiss = { detailId = null },
                onPerson = detail.person.id?.let { id -> { detailId = null; onNavigateToPersonDetail(id) } },
                onSettle = { viewModel.onIntent(DebtIntent.OpenSettlementSheet(detail)) },
                onEdit = { selectedDebtForEdit = detail.debt.id; showAddDebt = true },
                onDelete = { selectedDebtForDelete = detail }
            )
        }

        if (showAddDebt) {
            AddDebtBottomSheet(
                debtId = selectedDebtForEdit,
                initialType = if (state.tab == DebtTab.RECEIVABLE) DebtType.OWED_TO_ME else DebtType.OWED_BY_ME,
                onDismiss = { showAddDebt = false }
            )
        }

        selectedDebtForDelete?.let { item ->
            DeleteBottomSheet(
                itemName = item.person.name + (item.debt.description?.let { " ($it)" } ?: ""),
                dismissClicked = { selectedDebtForDelete = null },
                confirmClicked = {
                    viewModel.onIntent(DebtIntent.DeleteDebt(item.debt.id))
                    selectedDebtForDelete = null
                }
            )
        }

        if (state.showFilterSheet) {
            DebtFilterBottomSheet(
                selectedCategories = state.filterCategories,
                selectedSources = state.filterSources,
                selectedTags = state.filterTags,
                selectedPersons = state.filterPersons,
                onReset = { viewModel.onIntent(DebtIntent.OnFilterReset) },
                onDismiss = { viewModel.onIntent(DebtIntent.OnFilterSheetDismiss) },
                onUpdate = { cats, srcs, tags, pers ->
                    viewModel.onIntent(DebtIntent.OnFilterUpdate(cats, srcs, tags, pers))
                }
            )
        }

        state.settlementSheet?.let { sheetState ->
            val defaultSettlementDesc = sheetState.debt.debt.description?.takeIf { it.isNotBlank() }
                ?: stringResource(Res.string.settle_debt_desc, sheetState.debt.person.name)
            DebtSettlementBottomSheet(
                sheetState = sheetState,
                onSelectMode = { viewModel.onIntent(DebtIntent.SelectSettlementMode(it)) },
                onAmountChange = { viewModel.onIntent(DebtIntent.SetSettlementAmount(it)) },
                onPostAsTransactionChange = {
                    viewModel.onIntent(DebtIntent.UpdateSettlementPostAsTransaction(it))
                },
                onSourceSelected = { viewModel.onIntent(DebtIntent.SelectSettlementSource(it)) },
                onCategorySelected = { viewModel.onIntent(DebtIntent.SelectSettlementCategory(it)) },
                onConfirm = { viewModel.onIntent(DebtIntent.ConfirmSettlement(defaultSettlementDesc)) },
                onDismiss = { viewModel.onIntent(DebtIntent.DismissSettlementSheet) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtFilterBottomSheet(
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

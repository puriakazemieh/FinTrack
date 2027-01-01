package com.kazemieh.check.ui.list

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.widthIn
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.surface.CheckRecordCard
import com.kazemieh.designsystem.component.surface.ListAddButton
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.money.Currency
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.check.ui.add.AddCheckBottomSheet
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Check
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.extensions.persianMonth
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityItemGroup
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.WidgetSummary
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckListScreen(
    onBack: () -> Unit,
    viewModel: CheckListViewModel = koinViewModel(),
    initialCheckId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var byStatus by rememberSaveable { mutableStateOf(false) }
    var direction by rememberSaveable { mutableStateOf(0) }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddCheck by rememberSaveable(initialCheckId) { mutableStateOf(false) }
    var selectedCheckId by rememberSaveable(initialCheckId) { mutableStateOf<Long?>(null) }
    var initialCheckOpened by rememberSaveable(initialCheckId) { mutableStateOf(false) }

    LaunchedEffect(initialCheckId, state.checks) {
        if (!initialCheckOpened && initialCheckId != null && initialCheckId > 0L) {
            val match = state.checks.firstOrNull { it.id == initialCheckId }
            if (match != null) {
                initialCheckOpened = true
                byStatus = true
                selectedTab = CheckStatus.entries.indexOf(match.status).coerceAtLeast(0)
                selectedCheckId = initialCheckId
                showAddCheck = true
            }
        }
    }
    val filtersActive = state.filterCategories.isNotEmpty() || state.filterSources.isNotEmpty() ||
        state.filterTags.isNotEmpty() || state.filterPersons.isNotEmpty()

    val tabs = listOf(
        stringResource(Res.string.label_check_status_ongoing),
        stringResource(Res.string.label_check_status_passed),
        stringResource(Res.string.label_check_status_returned),
        stringResource(Res.string.label_check_status_cancelled)
    )
    var selectedCheckForStatus by remember { mutableStateOf<Check?>(null) }
    val currentStatus = CheckStatus.entries[selectedTab]
    val filteredChecks = state.filteredChecks.filter { check ->
        if (byStatus) check.status == currentStatus
        else when (direction) {
            0 -> !check.isIncoming && check.status == CheckStatus.PENDING
            1 -> check.isIncoming && check.status == CheckStatus.PENDING
            else -> check.status == CheckStatus.PASSED
        }
    }
    val calendar = LocalCalendarSystem.current
    val totals = filteredChecks.groupBy { it.currencyCode }.entries.toList()
    val checkGroups = filteredChecks.sortedByDescending { it.dueDate }.groupBy {
        localizedDigits(formatCalendarDate(it.dueDate, calendar).substringAfter(" / ").replace(" / ", " "))
    }
    val detail = state.checks.firstOrNull { it.id == detailId }
    val relatedCheck = selectedCheckForStatus ?: detail
    LaunchedEffect(relatedCheck?.id, relatedCheck?.sourceId, relatedCheck?.categoryId, relatedCheck?.tagIds) {
        viewModel.onIntent(CheckListIntent.LoadDetails(relatedCheck?.id))
    }

    FintrackScreen(
        title = stringResource(Res.string.notif_cheque_label),
        trailingContent = {
            IconButton(onClick = { showOptions = !showOptions }) {
                Icon(DesignIcons.SlidersHorizontal,
                    stringResource(Res.string.filter))
            }
        },
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val inset = LocalSpacing.current.pageInset
            val hidden = LocalHideBalance.current
            val first = totals.firstOrNull()
            FinancialSummaryCard(
                titleIcon = { Icon(DesignIcons.Banknote, null, tint = LocalFintrackColors.current.onBalance) },
                title = stringResource(when {
                    byStatus -> Res.string.label_total_amount
                    direction == 0 -> Res.string.check_out_total
                    direction == 1 -> Res.string.check_in_total
                    else -> Res.string.check_cleared_total
                }),
                unit = first?.key?.let { localizedCurrencyUnit(Currency.valueOf(it)) } ?: localizedCurrencyUnit(),
                value = if (hidden) "••••••" else (first?.value?.sumOf { it.amount } ?: 0L).toPersianPrice(),
                modifier = Modifier.padding(horizontal = inset, vertical = 6.dp)
            ) {
                if (!hidden) totals.drop(1).forEach { (code, checks) ->
                    FintrackLabelMediumText(
                        localizedDigits(checks.sumOf { it.amount }.toPersianPrice()) + " " + localizedCurrencyUnit(Currency.valueOf(code)),
                        color = LocalFintrackColors.current.onBalance
                    )
                }
            }
            Tabs(
                tabs = if (byStatus) tabs else listOf(Res.string.check_out_tab,
                    Res.string.check_in_tab, Res.string.check_paid_tab).map { stringResource(it) },
                active = if (byStatus) selectedTab else direction,
                onChange = { if (byStatus) selectedTab = it else direction = it },
                modifier = Modifier.padding(horizontal = inset, vertical = 8.dp)
            )
            SearchBar(
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(CheckListIntent.UpdateSearchQuery(it)) },
                placeholder = stringResource(Res.string.check_find),
                modifier = Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 4.dp)
            )
            if (showOptions || byStatus || filtersActive) {
                Row(Modifier.fillMaxWidth().padding(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = byStatus,
                        onClick = { byStatus = !byStatus },
                        label = { Text(stringResource(Res.string.check_status_modes)) }
                    )
                    FilterChip(
                        selected = filtersActive,
                        onClick = { viewModel.onIntent(CheckListIntent.OpenFilters) },
                        label = { Text(stringResource(Res.string.filter)) }
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = inset, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredChecks.isEmpty() && !state.isLoading) item { com.kazemieh.designsystem.component.EmptyList() }
                checkGroups.forEach { (month, checks) ->
                    item(key = month) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            FintrackBodyLargeText(month, fontWeight = FontWeight.Bold)
                            checks.map { it.currencyCode }.distinct().singleOrNull()?.let {
                                FintrackLabelMediumText(localizedCurrencyUnit(Currency.valueOf(it)),
                                    color = LocalFintrackColors.current.accent)
                            }
                        }
                    }
                    items(checks.size, key = { index -> checks[index].id }) { index ->
                        val check = checks[index]
                        CheckRecordCard(check) { detailId = check.id }
                    }
                }
            }
            ListAddButton(
                label = stringResource(Res.string.list_create_check),
                onClick = { selectedCheckId = null; showAddCheck = true }
            )
        }
        if (detail != null && !showAddCheck && selectedCheckForStatus == null && deleteId == null) {
            CheckDetailSheet(
                check = detail,
                source = state.detailSource?.takeIf { state.detailsForId == detail.id },
                category = state.detailCategory?.takeIf { state.detailsForId == detail.id },
                tags = state.detailTags.takeIf { state.detailsForId == detail.id }.orEmpty(),
                onDismiss = { detailId = null },
                onEdit = { selectedCheckId = detail.id; showAddCheck = true },
                onDelete = { deleteId = detail.id },
                onStatus = { selectedCheckForStatus = detail }
            )
        }
        deleteId?.let { id ->
            DeleteBottomSheet(
                itemName = state.checks.firstOrNull { it.id == id }?.let {
                    it.description?.takeIf(String::isNotBlank) ?: it.personName
                },
                dismissClicked = { deleteId = null },
                confirmClicked = {
                    viewModel.onIntent(CheckListIntent.DeleteCheck(id))
                    deleteId = null
                    detailId = null
                }
            )
        }
        if (showAddCheck) {
            AddCheckBottomSheet(
                checkId = selectedCheckId,
                onDismiss = { showAddCheck = false; selectedCheckId = null }
            )
        }
        if (state.showFilterSheet) {
            CheckFilterBottomSheet(
                categories = state.filterCategories,
                sources = state.filterSources,
                tags = state.filterTags,
                persons = state.filterPersons,
                onReset = { viewModel.onIntent(CheckListIntent.ResetFilters) },
                onDismiss = { viewModel.onIntent(CheckListIntent.DismissFilters) },
                onUpdate = { categories, sources, tags, persons ->
                    viewModel.onIntent(CheckListIntent.UpdateFilters(categories, sources, tags, persons))
                }
            )
        }
        selectedCheckForStatus?.let { check ->
            CheckStatusBottomSheet(
                check = check,
                source = state.detailSource?.takeIf { state.detailsForId == check.id },
                onStatusSelected = { status, record ->
                    viewModel.onIntent(CheckListIntent.UpdateStatus(check.id, status, record))
                    selectedCheckForStatus = null
                },
                onDismiss = { selectedCheckForStatus = null }
            )
        }
        if (state.confirmTransactionForCheckId != null && state.confirmTransactionForNewStatus != null) {
            CheckTransactionConfirmBottomSheet(
                onDismiss = { viewModel.onIntent(CheckListIntent.CancelStatusUpdate) },
                onConfirm = { createTransaction ->
                    viewModel.onIntent(CheckListIntent.SubmitStatusUpdate(state.confirmTransactionForCheckId!!, state.confirmTransactionForNewStatus!!, createTransaction))
                }
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CheckTransactionConfirmBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.check_record_transaction_title),
        sub = stringResource(Res.string.check_record_transaction_message),
        onDismiss = onDismiss,
        isFullScreen = false
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            androidx.compose.material3.Button(
                onClick = { onConfirm(true) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                FintrackLabelMediumText(
                    stringResource(Res.string.check_record_transaction_yes),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            androidx.compose.material3.TextButton(
                onClick = { onConfirm(false) },
                modifier = Modifier.fillMaxWidth()
            ) {
                FintrackLabelMediumText(
                    stringResource(Res.string.check_record_transaction_no),
                    color = LocalFintrackColors.current.text
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckFilterBottomSheet(
    categories: Set<Category>,
    sources: Set<Source>,
    tags: Set<Tag>,
    persons: Set<Person>,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onUpdate: (Set<Category>, Set<Source>, Set<Tag>, Set<Person>) -> Unit
) {
    var selectedCategories by remember(categories) { mutableStateOf(categories) }
    var selectedSources by remember(sources) { mutableStateOf(sources) }
    var selectedTags by remember(tags) { mutableStateOf(tags) }
    var selectedPersons by remember(persons) { mutableStateOf(persons) }
    SheetFrame(
        title = stringResource(Res.string.report),
        sub = stringResource(Res.string.msg_filters_combined),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.save_),
        onPrimaryClick = {
            onUpdate(selectedCategories, selectedSources, selectedTags, selectedPersons)
            onDismiss()
        },
        trailingContent = {
            TextButton(onClick = {
                selectedCategories = emptySet()
                selectedSources = emptySet()
                selectedTags = emptySet()
                selectedPersons = emptySet()
                onReset()
            }) {
                FintrackLabelMediumText(stringResource(Res.string.btn_clear_all), color = FintrackRed)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            CheckFilterSection(stringResource(Res.string.category)) {
                CategoryFilterSelectionContent(
                    selectedCategories = selectedCategories,
                    selectedTransactionType = TransactionType.ALL,
                    isAllSelected = selectedCategories.isEmpty(),
                    onSelectionChanged = { selected, _ -> selectedCategories = selected }
                )
            }
            CheckFilterSection(stringResource(Res.string.source)) {
                SourceFilterSelectionContent(
                    selectedSources = selectedSources,
                    isAllSelected = selectedSources.isEmpty(),
                    onSelectionChanged = { selected, _ -> selectedSources = selected }
                )
            }
            CheckFilterSection(stringResource(Res.string.tags)) {
                TagFilterSelectionContent(
                    selectedTags = selectedTags,
                    isAllSelected = selectedTags.isEmpty(),
                    onSelectionChanged = { selected, _ -> selectedTags = selected }
                )
            }
            CheckFilterSection(stringResource(Res.string.persons)) {
                PersonFilterSelectionContent(
                    selectedPersons = selectedPersons,
                    isAllSelected = selectedPersons.isEmpty(),
                    onSelectionChanged = { selected, _ -> selectedPersons = selected }
                )
            }
        }
    }
}

@Composable
private fun CheckFilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelMediumText(title, color = LocalFintrackColors.current.text)
        content()
    }
}

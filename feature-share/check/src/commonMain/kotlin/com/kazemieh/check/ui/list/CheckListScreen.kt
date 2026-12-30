package com.kazemieh.check.ui.list

import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityItemGroup
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.EntitySummary
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.*
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CheckListScreen(
    onBack: () -> Unit,
    viewModel: CheckListViewModel = koinViewModel(),
    initialCheckId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(0) }
    var showAddCheck by rememberSaveable(initialCheckId) { mutableStateOf(false) }
    var selectedCheckId by rememberSaveable(initialCheckId) { mutableStateOf<Long?>(null) }
    var initialCheckOpened by rememberSaveable(initialCheckId) { mutableStateOf(false) }

    LaunchedEffect(initialCheckId, state.checks) {
        if (!initialCheckOpened && initialCheckId != null && initialCheckId > 0L) {
            val match = state.checks.firstOrNull { it.id == initialCheckId }
            if (match != null) {
                initialCheckOpened = true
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
    val filteredChecks = state.filteredChecks.filter { it.status == currentStatus }
    val totalAmount = filteredChecks.sumOf { it.amount }
    val checkGroups = filteredChecks
        .sortedByDescending { it.dueDate }
        .groupBy { it.dueDate.monthHeader() }
        .map { (month, checks) ->
            EntityItemGroup(
                title = month,
                items = checks.map {
                    EntityItem(
                        id = it.id,
                        name = it.personName ?: stringResource(Res.string.label_unknown_person),
                        sub = it.description,
                        badge = it.amount.toPersianPrice(),
                        color = if (it.isIncoming) FintrackGreen else FintrackRed,
                        trailingContent = {
                            CheckStatusAction(status = it.status, onClick = { selectedCheckForStatus = it })
                        }
                    )
                }
            )
        }

    FintrackScreen(
        title = stringResource(Res.string.title_check_management),
        sub = stringResource(Res.string.sub_check_list_management_desc),
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Tabs(
                tabs = tabs,
                active = selectedTab,
                onChange = { selectedTab = it },
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                counts = CheckStatus.entries.map { status -> state.filteredChecks.count { it.status == status } }
            )
            EntityList(
                title = stringResource(Res.string.title_check_management),
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(CheckListIntent.UpdateSearchQuery(it)) },
                onAddClick = { selectedCheckId = null; showAddCheck = true },
                items = checkGroups.flatMap { it.items },
                onEditClick = { selectedCheckId = it.id; showAddCheck = true },
                onDeleteClick = { viewModel.onIntent(CheckListIntent.DeleteCheck(it.id)) },
                showActions = true,
                itemGroups = checkGroups,
                searchTrailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactSummaryCard(total = totalAmount)

                        IconButton(
                            onClick = { viewModel.onIntent(CheckListIntent.OpenFilters) },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (filtersActive) MaterialTheme.colorScheme.primaryContainer else LocalFintrackColors.current.cardSurface)
                                .border(1.dp, if (filtersActive) FintrackGreen else LocalFintrackColors.current.border, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = if (filtersActive) FintrackGreen else LocalFintrackColors.current.text2
                            )
                        }
                    }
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
                currentStatus = check.status,
                onStatusSelected = {
                    viewModel.onIntent(CheckListIntent.UpdateStatus(check.id, it))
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

@Composable
private fun CompactSummaryCard(total: Long) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceColors.balanceSurface)
            .border(1.dp, surfaceColors.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FintrackLabelSmallText(text = stringResource(Res.string.label_total_amount), fontSize = 12.sp, color = surfaceColors.onBalance)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FintrackLabelMediumText(
                    text = total.toPersianPrice(),
                    fontWeight = FontWeight.Bold,
                    color = surfaceColors.highlight
                )
                FintrackLabelSmallText(
                    text = com.kazemieh.designsystem.LocalCurrency.current.symbol,
                    fontSize = 12.sp,
                    color = surfaceColors.onBalance,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CheckStatusAction(status: CheckStatus, onClick: () -> Unit) {
    val surfaceColors = LocalFintrackColors.current
    val color = when (status) {
        CheckStatus.PENDING -> FintrackBlue
        CheckStatus.PASSED -> FintrackGreen
        CheckStatus.REJECTED -> FintrackRed
        CheckStatus.CANCELLED -> surfaceColors.text3
    }
    Box(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, color, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        FintrackLabelSmallText(
            text = stringResource(Res.string.label_check_change_status),
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckStatusBottomSheet(
    currentStatus: CheckStatus,
    onStatusSelected: (CheckStatus) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.label_check_status_title),
        sub = stringResource(Res.string.sub_check_list_management_desc),
        onDismiss = onDismiss,
        isFullScreen = false
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CheckStatus.entries.forEach { status ->
                val label = when (status) {
                    CheckStatus.PENDING -> Res.string.label_check_status_ongoing
                    CheckStatus.PASSED -> Res.string.label_check_status_passed
                    CheckStatus.REJECTED -> Res.string.label_check_status_returned
                    CheckStatus.CANCELLED -> Res.string.label_check_status_cancelled
                }
                val color = when (status) {
                    CheckStatus.PENDING -> FintrackBlue
                    CheckStatus.PASSED -> FintrackGreen
                    CheckStatus.REJECTED -> FintrackRed
                    CheckStatus.CANCELLED -> LocalFintrackColors.current.text3
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (currentStatus == status) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .clickable { onStatusSelected(status) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FintrackBodyLargeText(
                        text = stringResource(label),
                        color = if (currentStatus == status) color else LocalFintrackColors.current.text,
                        fontWeight = if (currentStatus == status) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

private fun Long.monthHeader(): String {
    val date = Instant.fromEpochMilliseconds(this).toPersianDateTime(TimeZone.currentSystemDefault())
    return "${date.persianMonth().displayName} ${date.year.toString().toPersianDigits()}"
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

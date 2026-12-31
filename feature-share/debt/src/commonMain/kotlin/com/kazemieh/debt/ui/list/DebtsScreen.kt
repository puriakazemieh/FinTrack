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
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val hide = com.kazemieh.designsystem.LocalHideBalance.current
            val visibleDebts = remember(state.filteredDebts, state.tab) {
                state.filteredDebts.filter { state.tab.accepts(it.debt) }
            }
            val unit = localizedCurrencyUnit()
            val debts = EntitySummary(
                label = UiText.StringResourceText(Res.string.total_debts),
                value = if (hide) "••••••" else state.totalDebts.toPersianPrice(),
                unit = unit,
                symbol = com.kazemieh.designsystem.DesignIcons.Handshake
            )
            val credits = EntitySummary(
                label = UiText.StringResourceText(Res.string.total_credits),
                value = if (hide) "••••••" else state.totalCredits.toPersianPrice(),
                unit = unit,
                symbol = com.kazemieh.designsystem.DesignIcons.Handshake
            )
            SummaryHeader(
                when (state.tab) {
                    DebtTab.PAYABLE -> listOf(debts)
                    DebtTab.RECEIVABLE -> listOf(credits)
                    DebtTab.SETTLED, DebtTab.ALL -> listOf(debts, credits)
                }
            )
            val tabs = listOf(DebtTab.PAYABLE, DebtTab.RECEIVABLE, DebtTab.SETTLED, DebtTab.ALL)
            Tabs(
                tabs = tabs.map { tab ->
                    stringResource(when (tab) {
                        DebtTab.ALL -> Res.string.all
                        DebtTab.PAYABLE -> Res.string.debt_tab_payable
                        DebtTab.RECEIVABLE -> Res.string.debt_tab_receivable
                        DebtTab.SETTLED -> Res.string.debt_settled
                    })
                },
                active = tabs.indexOf(state.tab),
                onChange = { viewModel.onIntent(DebtIntent.SelectTab(tabs[it])) },
                modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(DebtIntent.UpdateSearchQuery(it)) },
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { viewModel.onIntent(DebtIntent.OnFilterClick) },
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
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (visibleDebts.isEmpty() && !state.isLoading) {
                    item { com.kazemieh.designsystem.component.EmptyList() }
                }
                items(
                    count = visibleDebts.size,
                    key = { index -> visibleDebts[index].debt.id }
                ) { index ->
                    val item = visibleDebts[index]
                    val typeColor = if (item.debt.type == DebtType.OWED_TO_ME) FintrackGreen else FintrackRed
                    val typeLabel = stringResource(
                        if (item.debt.type == DebtType.OWED_TO_ME) Res.string.debt_owed_to_me
                        else Res.string.debt_owed_by_me
                    )

                    EntityRow(
                        item = EntityItem(
                            tone = com.kazemieh.designsystem.component.surface.ToolTone.Default,
                            symbol = com.kazemieh.designsystem.DesignIcons.Handshake,
                            id = item.debt.id,
                            name = item.person.name,
                            sub = listOfNotNull(
                                typeLabel.takeIf { state.tab == DebtTab.ALL || state.tab == DebtTab.SETTLED },
                                item.debt.dueDate?.let { localizedDigits(formatCalendarDate(it, LocalCalendarSystem.current)) },
                                item.debt.description?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { null },
                            sub2 = if (item.debt.isSettled) {
                                stringResource(
                                    if (item.debt.type == DebtType.OWED_TO_ME) Res.string.credit_collected
                                    else Res.string.debt_paid
                                )
                            } else {
                                null
                            },
                            badge = if (hide) "••••••" else localizedDigits(item.debt.amount.toPersianPrice()),
                            color = typeColor,
                            trailingContent = {
                                if (!item.debt.isSettled) {
                                    SettleDebtAction(
                                        debtType = item.debt.type,
                                        onClick = { viewModel.onIntent(DebtIntent.OpenSettlementSheet(item)) }
                                    )
                                }
                            }
                        ),
                        mainColor = typeColor,
                        showActions = true,
                        onEdit = {
                            selectedDebtForEdit = item.debt.id
                            showAddDebt = true
                        },
                        onDelete = { selectedDebtForDelete = item },
                        onClick = { onNavigateToPersonDetail(item.person.id ?: 0L) }
                    )
                }
            }
        }

        ListAddButton(
            label = stringResource(Res.string.list_create_debt),
            onClick = {
                selectedDebtForEdit = null
                showAddDebt = true
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (showAddDebt) {
            AddDebtBottomSheet(
                debtId = selectedDebtForEdit,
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

@Composable
private fun SettleDebtAction(
    debtType: DebtType,
    onClick: () -> Unit
) {
    val color = if (debtType == DebtType.OWED_TO_ME) FintrackGreen else FintrackRed
    val label = stringResource(
        if (debtType == DebtType.OWED_TO_ME) Res.string.action_collect_credit
        else Res.string.action_pay_debt
    )
    Row(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, color, RoundedCornerShape(9.dp))
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        FintrackLabelSmallText(
            text = label,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtSettlementBottomSheet(
    sheetState: DebtSettlementSheetState,
    onPostAsTransactionChange: (Boolean) -> Unit,
    onSourceSelected: (Source) -> Unit,
    onCategorySelected: (Category) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val debt = sheetState.debt
    val sheetTitle = stringResource(
        if (debt.debt.type == DebtType.OWED_TO_ME) Res.string.transaction_credit_collection
        else Res.string.transaction_debt_payment
    )
    val surfaceColors = LocalFintrackColors.current
    val rainbowColors = FinTrackPickerColors.rainbow()

    var showSourcePicker by remember(debt.debt.id) { mutableStateOf(false) }
    var showCategoryPicker by remember(debt.debt.id) { mutableStateOf(false) }

    SheetFrame(
        title = sheetTitle,
        sub = stringResource(Res.string.debt_settle_confirm),
        onDismiss = onDismiss,
        isFullScreen = false,
        primaryButtonText = stringResource(Res.string.confirm),
        onPrimaryClick = onConfirm,
        secondaryButtonText = stringResource(Res.string.cancell_),
        onSecondaryClick = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FintrackCard(
                modifier = Modifier.fillMaxWidth(),
                padding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FintrackLabelMediumText(
                        text = stringResource(Res.string.label_post_as_transaction),
                        color = surfaceColors.text,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        on = sheetState.postAsTransaction,
                        onToggle = onPostAsTransactionChange,
                        enabled = !sheetState.isSubmitting
                    )
                }
            }

            AnimatedVisibility(visible = sheetState.postAsTransaction) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Field(
                            label = stringResource(Res.string.source),
                            required = true,
                            error = sheetState.sourceError != null,
                            enabled = !sheetState.isSubmitting,
                            onClick = { showSourcePicker = true }
                        ) {
                            val selectedSource = sheetState.selectedSource
                            SettlementPickerValue(
                                label = selectedSource?.name ?: stringResource(Res.string.select_source),
                                color = if (selectedSource != null) FintrackBlue else surfaceColors.text3,
                                iconRes = FinTrackIcons.findIcon(selectedSource?.iconId).resource
                            )
                        }
                        sheetState.sourceError?.let { errorText ->
                            FintrackLabelSmallText(
                                text = errorText.asString(),
                                color = FintrackRed,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Field(
                            label = stringResource(Res.string.category),
                            required = true,
                            error = sheetState.categoryError != null,
                            enabled = !sheetState.isSubmitting,
                            onClick = { showCategoryPicker = true }
                        ) {
                            val selectedCategory = sheetState.selectedCategory
                            val categoryColor = if (selectedCategory != null) {
                                rainbowColors.firstOrNull { it.id == selectedCategory.colorId }?.color ?: FintrackGreen
                            } else {
                                surfaceColors.text3
                            }
                            SettlementPickerValue(
                                label = selectedCategory?.name ?: stringResource(Res.string.select_category),
                                color = categoryColor,
                                iconRes = FinTrackIcons.findIcon(selectedCategory?.iconId).resource
                            )
                        }
                        sheetState.categoryError?.let { errorText ->
                            FintrackLabelSmallText(
                                text = errorText.asString(),
                                color = FintrackRed,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            sheetState.formError?.let { errorText ->
                FintrackInlineFeedback(
                    text = errorText.asString(),
                    isError = true
                )
            }
        }
    }

    if (showSourcePicker) {
        SourcePickerBottomSheet(
            onSourceClick = { source ->
                onSourceSelected(source)
                showSourcePicker = false
            },
            onDismiss = { showSourcePicker = false },
            showEditButton = false
        )
    }

    if (showCategoryPicker) {
        val transactionType = if (debt.debt.type == DebtType.OWED_TO_ME) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }
        CategoryPickerBottomSheet(
            transactionType = transactionType,
            onCategoryClick = { category ->
                onCategorySelected(category)
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false },
            showEditButton = false
        )
    }
}

@Composable
private fun SettlementPickerValue(
    label: String,
    color: Color,
    iconRes: org.jetbrains.compose.resources.DrawableResource
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackBodyMediumText(
            text = label,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = surfaceColors.text3,
            modifier = Modifier.size(16.dp)
        )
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

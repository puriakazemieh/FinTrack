package com.kazemieh.installment.ui.list

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.common.model.*
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.common.persiandatetime.domain.PersianMonth
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.installment.ui.InstallmentIntent
import com.kazemieh.installment.ui.InstallmentViewModel
import com.kazemieh.installment.ui.ScheduleRowStatus
import com.kazemieh.installment.ui.ScheduledInstallment
import com.kazemieh.installment.ui.add.AddInstallmentBottomSheet
import com.kazemieh.installment.ui.buildFullInstallmentSchedule
import com.kazemieh.installment.ui.remainingLoanBalance
import com.kazemieh.installment.ui.summarizeInstallmentTotalsByCurrency
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.installment.ui.toDisplayInfo
import com.kazemieh.money.Currency
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.installment_modes
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InstallmentsScreen(
    viewModel: InstallmentViewModel = koinViewModel(),
    onBack: () -> Unit,
    initialInstallmentId: Long? = null
) {
    var payment by remember { mutableStateOf<InstallmentIntent.MarkAsPaid?>(null) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current

    var selectedTabIndex by rememberSaveable { mutableStateOf(0) }
    var showModes by rememberSaveable { mutableStateOf(false) }
    var showContractsView by rememberSaveable { mutableStateOf(false) }
    var includeFuture by rememberSaveable { mutableStateOf(false) }
    var scheduleInstallment by remember { mutableStateOf<Installment?>(null) }
    var showAddInstallment by rememberSaveable(initialInstallmentId) { mutableStateOf(false) }
    var selectedInstallmentId by rememberSaveable(initialInstallmentId) { mutableStateOf<Long?>(null) }
    var initialInstallmentOpened by rememberSaveable(initialInstallmentId) { mutableStateOf(false) }
    var installmentToDelete by remember { mutableStateOf<com.kazemieh.common.model.Installment?>(null) }

    val tabs = listOf(
        stringResource(Res.string.installment_upcoming_month),
        stringResource(Res.string.installment_overdue),
        stringResource(Res.string.loan_paid_tab)
    )

    LaunchedEffect(Unit) {
        viewModel.onIntent(InstallmentIntent.Init)
    }

    // Wait for the observed records before opening; a deleted reminder must not open a new draft.
    LaunchedEffect(initialInstallmentId, state.upcomingMonth, state.future, state.overdue, state.completed) {
        if (!initialInstallmentOpened && initialInstallmentId != null && initialInstallmentId > 0L) {
            val exists = (state.upcomingMonth + state.future + state.overdue + state.completed)
                .any { it.installmentWithRelations.installment.id == initialInstallmentId }
            if (exists) {
                initialInstallmentOpened = true
                selectedInstallmentId = initialInstallmentId
                showAddInstallment = true
            }
        }
    }

    val allScheduled = state.upcomingMonth + state.future + state.overdue + state.completed
    val schedule = scheduleInstallment?.let { selection ->
        allScheduled.firstOrNull { it.installmentWithRelations.installment.id == selection.id }
            ?.installmentWithRelations?.installment ?: selection
    }
    Box(Modifier.fillMaxSize()) {
        if (schedule != null) {
            InstallmentScheduleScreen(
                installment = schedule,
                canPay = allScheduled.any { it.installmentWithRelations.installment.id == schedule.id && it.isPayable },
                onRequestReview = { payment = it },
                onEdit = { selectedInstallmentId = schedule.id; showAddInstallment = true },
                onDelete = { installmentToDelete = schedule },
                onDismiss = { scheduleInstallment = null }
            )
        } else FintrackScreen(
            title = stringResource(Res.string.navigation_installment),
            trailingContent = {
                IconButton(onClick = { showModes = !showModes }) {
                    Icon(com.kazemieh.designsystem.DesignIcons.SlidersHorizontal,
                        stringResource(Res.string.installment_modes))
                }
            },
            onBack = onBack
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                val totals = summarizeInstallmentTotalsByCurrency(allScheduled.map {
                    it.installmentWithRelations.installment
                }.filterNot { it.isCompleted }.map { it.copy(totalAmount = it.remainingLoanBalance) })
                val hidden = LocalHideBalance.current
                val fallback = com.kazemieh.designsystem.LocalCurrency.current.symbol
                FinancialSummaryCard(
                    titleIcon = {
                        androidx.compose.material3.Icon(com.kazemieh.designsystem.DesignIcons.Calendar, null,
                            tint = com.kazemieh.designsystem.LocalFintrackColors.current.onBalance)
                    },
                    title = stringResource(Res.string.loan_remaining),
                    unit = totals.firstOrNull()?.currencySymbol ?: fallback,
                    value = if (hidden) "••••••" else totals.firstOrNull()?.formattedTotal() ?: 0L.toPersianPrice(),
                    modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
                ) {
                    totals.drop(1).forEach { entry ->
                        val amount = if (hidden) "••••••" else entry.formattedTotal()
                        FintrackLabelMediumText(
                            text = "$amount ${entry.currencySymbol}",
                            color = LocalFintrackColors.current.onBalance
                        )
                    }
                }
                if (!showContractsView) {
                    Tabs(
                        tabs = tabs,
                        active = selectedTabIndex,
                        onChange = { selectedTabIndex = it },
                        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SearchBar(
                        query = state.searchQuery,
                        onQueryChange = { viewModel.onIntent(InstallmentIntent.UpdateSearchQuery(it)) },
                        modifier = Modifier.weight(1f)
                    )

                    if (showModes || state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() ||
                        state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty()) IconButton(
                        onClick = { viewModel.onIntent(InstallmentIntent.OnFilterClick) },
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
                            contentDescription = stringResource(Res.string.filter),
                            tint = if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() || state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty())
                                FintrackGreen else surfaceColors.text2
                        )
                    }
                }

                if (showModes || showContractsView) Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViewModePill(
                        label = stringResource(Res.string.installment_view_by_due),
                        selected = !showContractsView,
                        onClick = { showContractsView = false },
                        modifier = Modifier.weight(1f)
                    )
                    ViewModePill(
                        label = stringResource(Res.string.installment_view_by_contract),
                        selected = showContractsView,
                        onClick = { showContractsView = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showModes && !showContractsView && selectedTabIndex == 0) {
                    FilterChip(
                        selected = includeFuture,
                        onClick = { includeFuture = !includeFuture },
                        label = { Text(stringResource(Res.string.installment_upcoming)) },
                        modifier = Modifier.padding(horizontal = space.pageInset)
                    )
                }
                if (showContractsView) {
                    val contracts = (state.filteredOverdue + state.filteredUpcomingMonth + state.filteredFuture + state.filteredCompleted)
                        .distinctBy { it.installmentWithRelations.installment.id }
                        .sortedBy { it.installmentWithRelations.installment.nextDueDate }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (contracts.isEmpty()) item { EmptyList() }
                        items(contracts.size) { index ->
                            InstallmentContractCard(
                                installment = contracts[index].installmentWithRelations.installment,
                                onShowSchedule = { scheduleInstallment = it },
                                onPay = { inst, paymentDesc, reminderTitle, reminderMsg ->
                                    payment = InstallmentIntent.MarkAsPaid(
                                        installmentId = inst.id,
                                        transactionDescription = paymentDesc,
                                        reminderTitle = reminderTitle,
                                        reminderMessage = reminderMsg
                                    )
                                },
                                onEdit = { selectedInstallmentId = it; showAddInstallment = true },
                                onDelete = { installmentToDelete = it }
                            )
                        }
                    }
                } else {
                    val items = when (selectedTabIndex) {
                        0 -> if (includeFuture) state.filteredUpcomingMonth + state.filteredFuture else state.filteredUpcomingMonth
                        1 -> state.filteredOverdue
                        else -> state.filteredCompleted
                    }

                    val calendar = LocalCalendarSystem.current
                    val groupedItems = items.sortedBy { it.dueDate }.groupBy { item ->
                        localizedDigits(formatCalendarDate(item.dueDate, calendar).substringAfter(" / ").replace(" / ", " "))
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (groupedItems.isEmpty()) item { EmptyList() }
                        groupedItems.forEach { (monthYear, monthItems) ->
                            item(key = monthYear) {
                                val currency = monthItems.map { it.installmentWithRelations.installment.currencyCode }.distinct().singleOrNull()
                                SectionHeader(monthYear, currency?.let { localizedCurrencyUnit(Currency.valueOf(it)) })
                            }
                            items(monthItems.size, key = { index ->
                                val record = monthItems[index]
                                "${record.installmentWithRelations.installment.id}-${record.installmentNumber}"
                            }) { index ->
                                InstallmentItemRow(monthItems[index], onClick = { scheduleInstallment = it })
                            }
                        }
                    }
                }
                ListAddButton(
                    label = stringResource(Res.string.list_create_loan),
                    onClick = { selectedInstallmentId = null; showAddInstallment = true }
                )
            }
        }

        if (showAddInstallment) {
            AddInstallmentBottomSheet(
                installmentId = selectedInstallmentId,
                onDismiss = { showAddInstallment = false; selectedInstallmentId = null },
                onSuccess = { viewModel.onIntent(InstallmentIntent.Init) }
            )
        }

        installmentToDelete?.let { installment ->
            DeleteBottomSheet(
                itemName = installment.title,
                dismissClicked = { installmentToDelete = null },
                confirmClicked = {
                    viewModel.onIntent(InstallmentIntent.Delete(installment.id))
                    installmentToDelete = null
                    if (scheduleInstallment?.id == installment.id) scheduleInstallment = null
                }
            )
        }

        payment?.let { request ->
            val item = (state.upcomingMonth + state.future + state.overdue)
                .firstOrNull { it.installmentWithRelations.installment.id == request.installmentId && it.isPayable }
            if (item != null) {
                val loan = item.installmentWithRelations.installment
                InstallmentPaymentReview(
                    title = stringResource(Res.string.loan_review_title, localizedDigits(item.installmentNumber.toString())),
                    name = loan.title,
                    amount = loan.installmentAmount,
                    currency = Currency.valueOf(loan.currencyCode),
                    dueDate = item.dueDate,
                    source = item.installmentWithRelations.source?.name,
                    remaining = (loan.totalAmount - item.installmentNumber.toLong() * loan.installmentAmount)
                        .coerceAtLeast(0L),
                    onDismiss = { payment = null },
                    onConfirm = {
                        payment = null
                        scheduleInstallment = null
                        viewModel.onIntent(request)
                    }
                )
            }
        }

        if (state.showFilterSheet) {
            InstallmentFilterBottomSheet(
                selectedCategories = state.filterCategories,
                selectedSources = state.filterSources,
                selectedTags = state.filterTags,
                selectedPersons = state.filterPersons,
                onReset = { viewModel.onIntent(InstallmentIntent.OnFilterReset) },
                onDismiss = { viewModel.onIntent(InstallmentIntent.OnFilterSheetDismiss) },
                onUpdate = { cats, srcs, tags, pers ->
                    viewModel.onIntent(InstallmentIntent.OnFilterUpdate(cats, srcs, tags, pers))
                }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, unit: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        FintrackBodyLargeText(title, fontWeight = FontWeight.Bold)
        if (unit != null) FintrackLabelMediumText(unit, color = LocalFintrackColors.current.accent)
    }
}

@Composable
private fun ViewModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else surfaceColors.cardSurface
    val border = if (selected) MaterialTheme.colorScheme.primary else surfaceColors.border
    val textColor = if (selected) MaterialTheme.colorScheme.primary else surfaceColors.text2
    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        FintrackLabelMediumText(
            text = label,
            color = textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun InstallmentItemRow(scheduled: ScheduledInstallment, onClick: (Installment) -> Unit) {
    val loan = scheduled.installmentWithRelations.installment
    FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp, onClick = { onClick(loan) }) {
        WidgetRecord(
            title = loan.title,
            subtitle = stringResource(Res.string.installment_number_of_total,
                localizedDigits(scheduled.installmentNumber.toString()), localizedDigits(loan.totalInstallments.toString())) +
                " · " + installmentShortDate(scheduled.dueDate),
            icon = DesignIcons.Calendar,
            value = widgetAmount(loan.installmentAmount, loan.currencyCode)
        )
    }
}

@Composable
private fun InstallmentContractCard(
    installment: Installment,
    onShowSchedule: (Installment) -> Unit,
    onPay: (Installment, String, String, String) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Installment) -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val displayInfo = installment.toDisplayInfo()
    val mainColor = if (installment.isCompleted) FintrackGreen else MaterialTheme.colorScheme.primary
    val paymentDesc = stringResource(Res.string.payment_for, installment.title)
    val reminderTitle = stringResource(Res.string.notif_installment_title)
    val reminderMsg = stringResource(Res.string.notif_installment_desc, installment.title)
    val remainingAmount = installment.remainingLoanBalance
    val progressFraction = (displayInfo.percentage / 100f).coerceIn(0f, 1f)
    var menuExpanded by remember(installment.id) { mutableStateOf(false) }

    FintrackCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onShowSchedule(installment) },
        padding = 14.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FintrackTitleSmallText(
                        text = installment.title,
                        fontWeight = FontWeight.Bold,
                        color = surfaceColors.text,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        FintrackLabelSmallText(
                            text = "${displayInfo.percentage}%",
                            color = mainColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(Res.string.entity_actions, installment.title),
                            tint = surfaceColors.text2
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { FintrackBodyMediumText(stringResource(Res.string.edit)) },
                            onClick = { menuExpanded = false; onEdit(installment.id) }
                        )
                        DropdownMenuItem(
                            text = { FintrackBodyMediumText(stringResource(Res.string.delete), color = FintrackRed) },
                            onClick = { menuExpanded = false; onDelete(installment) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FacilityInfoRow(
                    label = stringResource(Res.string.installment_total_repayment, "").trim().trimEnd(':'),
                    value = "${installment.totalAmount.toPersianPrice()} ${displayInfo.currencySymbol}"
                )
                FacilityInfoRow(
                    label = stringResource(Res.string.total_installments),
                    value = installment.totalInstallments.toString().toPersianDigits()
                )
                FacilityInfoRow(
                    label = stringResource(Res.string.installment_amount),
                    value = displayInfo.formattedAmount()
                )
                FacilityInfoRow(
                    label = stringResource(Res.string.installment_first_due_date, "").trim().trimEnd(':'),
                    value = DateUtils.formatDate(installment.startDate)
                )
                FacilityInfoRow(
                    label = stringResource(
                        Res.string.installment_paid_of_total,
                        displayInfo.paidCount.toString().toPersianDigits(),
                        installment.totalInstallments.toString().toPersianDigits()
                    ),
                    value = "${remainingAmount.toPersianPrice()} ${displayInfo.currencySymbol}",
                    valueColor = if (remainingAmount > 0L) mainColor else FintrackGreen
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = mainColor,
                trackColor = surfaceColors.border
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(surfaceColors.cardSurface)
                        .border(1.dp, surfaceColors.border, RoundedCornerShape(10.dp))
                        .clickable { onShowSchedule(installment) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FintrackLabelMediumText(
                        text = stringResource(Res.string.installment_schedule_action),
                        color = surfaceColors.text,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                if (!installment.isCompleted && displayInfo.remainingCount > 0) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.dp, FintrackGreen, RoundedCornerShape(10.dp))
                            .clickable { onPay(installment, paymentDesc, reminderTitle, reminderMsg) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FintrackLabelMediumText(
                            text = stringResource(Res.string.installment_action_pay),
                            color = FintrackGreen,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FacilityInfoRow(
    label: String,
    value: String,
    valueColor: Color = LocalFintrackColors.current.text
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackLabelSmallText(text = label, color = surfaceColors.text3)
        FintrackLabelSmallText(text = value, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentFilterBottomSheet(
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

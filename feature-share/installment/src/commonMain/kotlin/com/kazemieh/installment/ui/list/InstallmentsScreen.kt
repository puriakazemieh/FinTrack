package com.kazemieh.installment.ui.list

import com.kazemieh.money.Currency
import com.kazemieh.designsystem.component.EmptyList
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.common.model.*
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material.icons.filled.*
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.common.persiandatetime.domain.PersianMonth
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.installment.ui.InstallmentIntent
import com.kazemieh.installment.ui.InstallmentViewModel
import com.kazemieh.installment.ui.InstallmentCurrencyTotal
import com.kazemieh.installment.ui.ScheduledInstallment
import com.kazemieh.installment.ui.ScheduleRowStatus
import com.kazemieh.installment.ui.buildFullInstallmentSchedule
import com.kazemieh.installment.ui.toDisplayInfo
import com.kazemieh.installment.ui.add.AddInstallmentBottomSheet
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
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

    var selectedTabIndex by remember { mutableStateOf(0) }
    var showContractsView by rememberSaveable { mutableStateOf(false) }
    var scheduleInstallment by remember { mutableStateOf<Installment?>(null) }
    var showAddInstallment by rememberSaveable(initialInstallmentId) { mutableStateOf(false) }
    var selectedInstallmentId by rememberSaveable(initialInstallmentId) { mutableStateOf<Long?>(null) }
    var initialInstallmentOpened by rememberSaveable(initialInstallmentId) { mutableStateOf(false) }
    var installmentToDelete by remember { mutableStateOf<com.kazemieh.common.model.Installment?>(null) }

    val tabs = listOf(
        stringResource(Res.string.installment_upcoming_month),
        stringResource(Res.string.installment_upcoming),
        stringResource(Res.string.installment_overdue),
        stringResource(Res.string.installment_paid)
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

    FintrackScreen(
        title = stringResource(Res.string.navigation_installment),
        onBack = onBack
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {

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

                CompactSummaryCard(totals = state.totalsByCurrency)

                IconButton(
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
                        contentDescription = null,
                        tint = if (state.filterCategories.isNotEmpty() || state.filterTags.isNotEmpty() || state.filterSources.isNotEmpty() || state.filterPersons.isNotEmpty())
                            FintrackGreen else surfaceColors.text2
                    )
                }
            }

            Row(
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

            if (showContractsView) {
                val contracts = (state.filteredOverdue + state.filteredUpcomingMonth + state.filteredFuture + state.filteredCompleted)
                    .distinctBy { it.installmentWithRelations.installment.id }
                    .sortedBy { it.installmentWithRelations.installment.nextDueDate }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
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
                Tabs(
                    tabs = tabs,
                    active = selectedTabIndex,
                    onChange = { selectedTabIndex = it },
                    modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                    counts = listOf(
                        state.filteredUpcomingMonth.size,
                        state.filteredFuture.size,
                        state.filteredOverdue.size,
                        state.filteredCompleted.size
                    )
                )

                val items = when (selectedTabIndex) {
                    0 -> state.filteredUpcomingMonth
                    1 -> state.filteredFuture
                    2 -> state.filteredOverdue
                    else -> state.filteredCompleted
                }

                val groupedItems = items
                    .sortedBy { it.dueDate }
                    .groupBy { item ->
                        val pdt = PersianDateTime.parse(item.dueDate)
                        val monthName = PersianMonth.values().getOrNull(pdt.month)?.displayName ?: ""
                        "$monthName ${pdt.year}".toPersianDigits()
                    }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (groupedItems.isEmpty()) item { EmptyList() }
                    groupedItems.forEach { (monthYear, monthItems) ->
                        stickyHeader { SectionHeader(title = monthYear) }
                        items(monthItems.size) { index ->
                            InstallmentItemRow(
                                monthItems[index],
                                onPay = { payment = it },
                                onShowSchedule = { scheduleInstallment = it },
                                onEdit = { selectedInstallmentId = it; showAddInstallment = true },
                                onDelete = { installmentToDelete = it }
                            )
                        }
                    }
                }
            }
        }

        Fab(
            label = stringResource(Res.string.add_installment),
            icon = rememberVectorPainter(Icons.Default.Add),
            onClick = { selectedInstallmentId = null; showAddInstallment = true },
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
        )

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
                }
            )
        }

        scheduleInstallment?.let { installment ->
            InstallmentScheduleBottomSheet(
                installment = installment,
                onDismiss = { scheduleInstallment = null }
            )
        }

        payment?.let { request ->
            val item = (state.upcomingMonth + state.future + state.overdue)
                .firstOrNull { it.installmentWithRelations.installment.id == request.installmentId && it.isPayable }
            if (item != null) {
                val loan = item.installmentWithRelations.installment
                PaymentReviewSheet(
                    title = stringResource(
                        Res.string.installment_number_of_total,
                        item.installmentNumber.toString().toPersianDigits(),
                        loan.totalInstallments.toString().toPersianDigits()
                    ),
                    name = loan.title,
                    amount = loan.installmentAmount,
                    currency = Currency.valueOf(loan.currencyCode),
                    dueDate = item.dueDate,
                    source = item.installmentWithRelations.source?.name,
                    action = stringResource(Res.string.review_pay),
                    remaining = (loan.totalAmount - item.installmentNumber.toLong() * loan.installmentAmount)
                        .coerceAtLeast(0L),
                    onDismiss = { payment = null },
                    onConfirm = {
                        payment = null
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
private fun SectionHeader(title: String) {
    val surfaceColors = LocalFintrackColors.current
    FintrackLabelMediumText(
        text = title,
        color = surfaceColors.text,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .stickyHeaderSurface()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    )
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
private fun InstallmentItemRow(
    scheduledInstallment: ScheduledInstallment,
    onPay: (InstallmentIntent.MarkAsPaid) -> Unit,
    onShowSchedule: (Installment) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Installment) -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val item = scheduledInstallment.installmentWithRelations
    val installment = item.installment
    val displayInfo = installment.toDisplayInfo()
    val percentage = displayInfo.percentage
    val occurrenceLabel = stringResource(
        Res.string.installment_number_of_total,
        scheduledInstallment.installmentNumber.toString().toPersianDigits(),
        installment.totalInstallments.toString().toPersianDigits()
    )
    
    val paymentDesc = stringResource(Res.string.payment_for, installment.title)
    val reminderTitle = stringResource(Res.string.notif_installment_title)
    val reminderMsg = stringResource(Res.string.notif_installment_desc, installment.title)
    val mainColor = if (installment.isCompleted) FintrackGreen else MaterialTheme.colorScheme.primary

    EntityRow(
        item = EntityItem(
            id = installment.id,
            name = installment.title,
            sub = "$occurrenceLabel  ·  " + stringResource(
                Res.string.remaining_installments,
                displayInfo.remainingCount
            ),
            badge = "$percentage%",
            color = mainColor,
            sub2 = DateUtils.formatDate(scheduledInstallment.dueDate) + "  |  " +
                    displayInfo.formattedAmount(),
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(surfaceColors.cardSurface)
                            .border(1.dp, surfaceColors.border, RoundedCornerShape(9.dp))
                            .clickable { onShowSchedule(installment) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.installment_schedule_action),
                            color = surfaceColors.text2,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    if (scheduledInstallment.isPayable && !installment.isCompleted) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.dp, FintrackGreen, RoundedCornerShape(9.dp))
                                .clickable {
                                    onPay(InstallmentIntent.MarkAsPaid(
                                        installmentId = installment.id,
                                        transactionDescription = paymentDesc,
                                        reminderTitle = reminderTitle,
                                        reminderMessage = reminderMsg
                                    ))
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.installment_action_pay),
                                color = FintrackGreen,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        ),
        mainColor = mainColor,
        showActions = true,
        onEdit = { onEdit(installment.id) },
        onDelete = { onDelete(installment) },
        onClick = { onEdit(installment.id) }
    )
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
    val remainingAmount = (installment.totalAmount - (installment.paidInstallments.toLong() * installment.installmentAmount)).coerceAtLeast(0L)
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
private fun InstallmentScheduleBottomSheet(
    installment: Installment,
    onDismiss: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val displayInfo = installment.toDisplayInfo()
    val rows = remember(installment) { buildFullInstallmentSchedule(installment) }

    SheetFrame(
        title = stringResource(Res.string.installment_schedule_title),
        sub = installment.title,
        onDismiss = onDismiss,
        isFullScreen = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { row ->
                val (statusText, statusColor) = when (row.status) {
                    ScheduleRowStatus.PAID -> Res.string.installment_status_paid to FintrackGreen
                    ScheduleRowStatus.PAYABLE -> Res.string.installment_status_due to FintrackBlue
                    ScheduleRowStatus.UPCOMING -> Res.string.installment_status_pending to surfaceColors.text3
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, statusColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FintrackLabelMediumText(
                            text = stringResource(
                                Res.string.installment_number_of_total,
                                row.number.toString().toPersianDigits(),
                                installment.totalInstallments.toString().toPersianDigits()
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = surfaceColors.text
                        )
                        FintrackLabelSmallText(
                            text = DateUtils.formatDate(row.dueDate),
                            color = surfaceColors.text2
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FintrackLabelMediumText(
                            text = "${row.amount.toPersianPrice()} ${displayInfo.currencySymbol}",
                            fontWeight = FontWeight.Bold,
                            color = surfaceColors.text
                        )
                        FintrackLabelSmallText(
                            text = stringResource(statusText),
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CompactSummaryCard(totals: List<InstallmentCurrencyTotal>) {
    val surfaceColors = LocalFintrackColors.current
    val fallbackSymbol = com.kazemieh.designsystem.LocalCurrency.current.symbol
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceColors.balanceSurface)
            .border(1.dp, surfaceColors.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FintrackLabelSmallText(
                text = stringResource(Res.string.installments_total),
                fontSize = 12.sp,
                color = surfaceColors.onBalance
            )
            if (totals.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FintrackLabelMediumText(
                        text = 0L.toPersianPrice(),
                        fontWeight = FontWeight.Bold,
                        color = surfaceColors.highlight
                    )
                    FintrackLabelSmallText(
                        text = fallbackSymbol,
                        fontSize = 12.sp,
                        color = surfaceColors.onBalance,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
            } else {
                totals.forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FintrackLabelMediumText(
                            text = entry.formattedTotal(),
                            fontWeight = FontWeight.Bold,
                            color = surfaceColors.highlight
                        )
                        FintrackLabelSmallText(
                            text = entry.currencySymbol,
                            fontSize = 12.sp,
                            color = surfaceColors.onBalance,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }
            }
        }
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

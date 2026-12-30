package com.kazemieh.transaction.ui.report

import com.kazemieh.designsystem.component.TxRow
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.localizedInteger
import fintrack.core.designsystem.generated.resources.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.SwipeableTxRow
import com.kazemieh.designsystem.component.surface.stickyHeaderSurface
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.btn_retry
import fintrack.core.designsystem.generated.resources.label_amount_with_unit
import fintrack.core.designsystem.generated.resources.msg_no_transaction_found
import fintrack.core.designsystem.generated.resources.unit_toman_short
import fintrack.core.designsystem.generated.resources.unit_transaction
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.kazemieh.common.DateFilterType

@Composable
fun TransactionListByFilterScreen(
    dateFilterType: DateFilterType = DateFilterType.THIS_MONTH,
    selectedSources: Set<Source>,
    isAllSources: Boolean = true,
    selectedCategories: Set<Category>,
    isAllCategories: Boolean = true,
    selectedTags: Set<Tag>,
    isAllTags: Boolean = true,
    selectedPersons: Set<Person>,
    isAllPersons: Boolean = true,
    selectedTransactionType: TransactionType,
    fromTimestamp: Long? = null,
    toTimestamp: Long? = null,
    minAmount: Long? = null,
    maxAmount: Long? = null,
    query: String? = null,
    onDelete: (TransactionWithRelations) -> Unit = {},
    onEdit: (TransactionWithRelations) -> Unit = {},
    viewModel: TransactionReportViewModel = koinViewModel()
) {
    LaunchedEffect(
        selectedSources, isAllSources, selectedCategories, isAllCategories,
        selectedTags, isAllTags, selectedPersons, isAllPersons,
        selectedTransactionType, fromTimestamp, toTimestamp,
        minAmount, maxAmount, query
    ) {
        viewModel.onIntent(
            TransactionReportIntent.SetFilters(
                sources = selectedSources,
                isAllSources = isAllSources,
                categories = selectedCategories,
                isAllCategories = isAllCategories,
                tags = selectedTags,
                isAllTags = isAllTags,
                persons = selectedPersons,
                isAllPersons = isAllPersons,
                type = selectedTransactionType,
                query = query,
                fromTimestamp = fromTimestamp,
                toTimestamp = toTimestamp,
                minAmount = minAmount,
                maxAmount = maxAmount
            )
        )
    }

    val state = viewModel.state.collectAsStateWithLifecycle().value
    val listState = rememberLazyListState()

    TransactionListByFilterContent(
        onIntent = viewModel::onIntent,
        dateFilterType = dateFilterType,
        state = state,
        listState = listState,
        onDelete = onDelete,
        onEdit = onEdit,
        onLoadMore = { viewModel.onIntent(TransactionReportIntent.LoadNextPage) },
        onRetry = { viewModel.onIntent(TransactionReportIntent.RetryRefresh) },
    )
}


@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TransactionListByFilterContent(
    dateFilterType: com.kazemieh.common.DateFilterType,
    state: TransactionReportState,
    listState: LazyListState,
    onDelete: (TransactionWithRelations) -> Unit = {},
    onEdit: (TransactionWithRelations) -> Unit = {},
    onLoadMore: () -> Unit,
    onRetry: () -> Unit = {},
    onIntent: (TransactionReportIntent) -> Unit = {},
) {

    LaunchedEffect(state.items.size, state.endReached, state.isAppending, state.isRefreshing) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { lastVisible ->
                val shouldLoadMore = lastVisible >= (state.items.size - 5).coerceAtLeast(0)
                if (shouldLoadMore && !state.endReached && !state.isAppending && !state.isRefreshing) {
                    onLoadMore()
                }
            }
    }

    val calendarSystem = LocalCalendarSystem.current
    val groupedItems = remember(state.items, calendarSystem) {
        state.items.groupBy { formatCalendarDate(it.transaction.timeStamp, calendarSystem) }
    }

    val selection = state.selection
    com.kazemieh.designsystem.component.PlatformBackHandler(enabled = selection != null && !state.confirming) {
        onIntent(TransactionReportIntent.CancelSelection)
    }
    if (state.confirming) {
        DeleteBottomSheet(
            title = stringResource(Res.string.bulk_delete),
            message = stringResource(Res.string.bulk_confirm, localizedInteger(selection.orEmpty().size)),
            confirmButtonText = stringResource(Res.string.delete),
            confirmEnabled = !state.deleting && !selection.isNullOrEmpty(),
            dismissEnabled = !state.deleting,
            isLoading = state.deleting,
            errorText = if (state.deleteFailed) stringResource(Res.string.transaction_delete_failed) else null,
            dismissClicked = { onIntent(TransactionReportIntent.DismissDeletion) },
            confirmClicked = { onIntent(TransactionReportIntent.DeleteSelected) }
        )
    }
    Column(Modifier.fillMaxSize()) {
        if (selection != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onIntent(TransactionReportIntent.CancelSelection) }) {
                    FintrackBodyMediumText(stringResource(Res.string.cancell_))
                }
                FintrackBodyMediumText(stringResource(Res.string.bulk_count, localizedInteger(selection.size)), Modifier.weight(1f))
                TextButton(enabled = selection.isNotEmpty(), onClick = { onIntent(TransactionReportIntent.ReviewDeletion) }) {
                    FintrackBodyMediumText(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            if (state.selection == null) item {
                SummaryCard(state)
                Spacer(Modifier.height(16.dp))

                if (dateFilterType in setOf(
                        com.kazemieh.common.DateFilterType.THIS_YEAR,
                        com.kazemieh.common.DateFilterType.LAST_YEAR,
                        com.kazemieh.common.DateFilterType.NEXT_YEAR
                    )) {
                    MonthlyTrendCard(state)
                    Spacer(Modifier.height(16.dp))
                }

                if (dateFilterType in setOf(
                        com.kazemieh.common.DateFilterType.THIS_MONTH,
                        com.kazemieh.common.DateFilterType.LAST_MONTH,
                        com.kazemieh.common.DateFilterType.NEXT_MONTH
                    )) {
                    CashflowCalendarCard(state)
                    Spacer(Modifier.height(16.dp))
                }

                CategoryStrip(state)
                Spacer(Modifier.height(24.dp))
            }

            if (state.items.isNotEmpty() && selection == null) {
                item {
                    TextButton(onClick = { onIntent(TransactionReportIntent.StartSelection) }) {
                        FintrackBodyMediumText(stringResource(Res.string.bulk_select), color = LocalFintrackColors.current.accent)
                    }
                }
            }

            if (state.refreshError != null && state.items.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.layout.Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.msg_no_transaction_found),
                                color = LocalFintrackColors.current.text3
                            )
                            Spacer(Modifier.height(12.dp))
                            FintrackBodyMediumText(
                                text = stringResource(Res.string.btn_retry),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onRetry() }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            } else if (state.isRefreshing && state.items.isEmpty()) {
                item {
                    com.kazemieh.designsystem.component.SkeletonList(
                        modifier = Modifier.fillMaxWidth(),
                        count = 6
                    )
                }
            } else if (state.items.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        FintrackBodyMediumText(
                            text = stringResource(Res.string.msg_no_transaction_found),
                            color = LocalFintrackColors.current.text3
                        )
                    }
                }
            } else {
                groupedItems.forEach { (date, items) ->
                    val totalNet = items.sumOf {
                        when (it.transaction.type) {
                            TransactionType.INCOME -> it.transaction.amount.toLong()
                            TransactionType.EXPENSE -> -it.transaction.amount.toLong()
                            TransactionType.TRANSFER -> -(it.transaction.amountTransfer.toLong())
                            else -> 0L
                        }
                    }

                    stickyHeader {
                        DayHeader(date = date, count = items.size, netAmount = totalNet)
                    }

                    items(items, key = { it.transaction.id }) { item ->
                        val id = item.transaction.id
                        val toggle = { onIntent(TransactionReportIntent.ToggleSelection(id)) }
                        if (selection == null) {
                            SwipeableTxRow(
                                item = item,
                                onClick = { onEdit(item) },
                                onEdit = { onEdit(item) },
                                onDelete = { onDelete(item) },
                                onLongClick = toggle
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = id in selection, onCheckedChange = { toggle() })
                                TxRow(item, onClick = { toggle() }, selectionMode = true)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            if (state.isAppending) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(date: String, count: Int, netAmount: Long) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = Modifier
            .stickyHeaderSurface()
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FintrackBodyLargeText(text = date, fontWeight = FontWeight.Bold, color = surfaceColors.text)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(surfaceColors.cardSurface)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                FintrackLabelSmallText(
                    text = count.toLong()
                        .toPersianDigits() + " " + stringResource(Res.string.unit_transaction),
                    fontSize = 12.sp,
                    color = surfaceColors.text3
                )
            }
        }

        FintrackTitleSmallText(
            text = stringResource(
                Res.string.label_amount_with_unit,
                netAmount.toSignedPersianPrice(),
                com.kazemieh.designsystem.LocalCurrency.current.symbol
            ),
            fontWeight = FontWeight.W700,
            color = if (netAmount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}

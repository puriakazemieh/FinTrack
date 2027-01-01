package com.kazemieh.transaction.ui.report

import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.first
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.CategorySum
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.component.PieChartItem
import com.kazemieh.domain.usecase.GetMonthlyCashflowUseCase
import com.kazemieh.domain.usecase.GetMonthlyTrendUseCase
import com.kazemieh.domain.usecase.MonthlyCashflow
import com.kazemieh.domain.usecase.MonthlyTrendPoint
import com.kazemieh.domain.usecase.TransactionUseCaseGroup
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TransactionReportViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val transactionUseCaseGroup: TransactionUseCaseGroup,
    private val getMonthlyTrendUseCase: GetMonthlyTrendUseCase,
    private val getMonthlyCashflowUseCase: GetMonthlyCashflowUseCase
) : ViewModel() {

    private val pageSize = 20

    private val _state = MutableStateFlow(TransactionReportState(currentLimit = pageSize))
    val state: StateFlow<TransactionReportState> = _state.asStateFlow()

    private val requestFlow = MutableStateFlow(PageRequest(limit = pageSize, offset = 0))

    private val refreshTrigger = MutableSharedFlow<Unit>(replay = 1)

    // A report end date includes the whole day. Repository bounds are exclusive.
    private fun queryFor(state: TransactionReportState): TransactionFilterParams {
        val filter = state.filterParams
        return TransactionFilterParams(
            query = filter.query, categories = filter.categories,
            sources = filter.sources, isAllSources = filter.isAllSources,
            tags = filter.tags, isAllTags = filter.isAllTags,
            persons = filter.persons, isAllPersons = filter.isAllPersons,
            fromTimestamp = filter.fromTimestamp,
            minAmount = filter.minAmount, maxAmount = filter.maxAmount,
            type = filter.type?.takeUnless { it == 0 },
            isAllCategories = filter.isAllCategories || filter.type == TransactionType.TRANSFER.count,
            toTimestamp = filter.toTimestamp?.let {
                // Presets supply the last millisecond, custom dates can supply midnight.
                val zone = TimeZone.currentSystemDefault()
                Instant.fromEpochMilliseconds(it).toLocalDateTime(zone).date
                    .plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
            }
        )
    }

    fun currentQuery(): TransactionFilterParams = queryFor(state.value)

    private val filterParamsFlow: Flow<TransactionFilterParams> = state
        .map(::queryFor)
        .distinctUntilChanged()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000),
            replay = 1
        )

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.TransactionReportViewed)
        observeTransactions()
        observeCategorySums()
        observeCharts()
        refresh()
    }

    // Use the exact same normalized filters as the list. Chart totals span the period,
    // independently of how many rows the user has scrolled into view.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCharts() {
        viewModelScope.launch {
            combine(filterParamsFlow, refreshTrigger.onStart { emit(Unit) }) { params, _ -> params }
                .flatMapLatest { params ->
                    flow {
                        emit(ReportCharts())
                        val date = params.fromTimestamp?.let { PersianDateTime.parse(it) }
                        val trend = getMonthlyTrendUseCase(year = date?.year)
                        val calendar = getMonthlyCashflowUseCase(date?.year, date?.month)
                        val filtered = params.type != null || !params.query.isNullOrBlank() ||
                            !params.isAllCategories || !params.isAllSources || !params.isAllTags ||
                            !params.isAllPersons || params.minAmount != null || params.maxAmount != null
                        if (!filtered) {
                            emit(ReportCharts(trend, calendar))
                        } else {
                            // The first page observes changes to the whole filtered query. Read the
                            // remaining pages once per emission and retain only the chart buckets.
                            val batchSize = 256
                            fun page(offset: Int) = transactionUseCaseGroup.observeTransactionsUseCase(
                                params, PageRequest(limit = batchSize, offset = offset)
                            )
                            emitAll(page(0).mapLatest { firstPage ->
                                accumulateReportCharts(trend, calendar, batchSize) { offset ->
                                    val batch = if (offset == 0) firstPage else page(offset).first()
                                    batch.items.map { it.transaction }
                                }
                            })
                        }
                    }.flowOn(Dispatchers.Default).catch { emit(ReportCharts()) }
                }
                .collectLatest { charts ->
                    _state.update { it.copy(monthlyTrend = charts.trend, monthlyCashflow = charts.calendar) }
                }
        }
    }

    fun onIntent(intent: TransactionReportIntent) {
        when (intent) {
            TransactionReportIntent.StartSelection -> _state.update { it.copy(selection = emptySet()) }
            TransactionReportIntent.CancelSelection -> _state.update {
                if (it.deleting) it else it.copy(selection = null, confirming = false, deleteFailed = false)
            }
            is TransactionReportIntent.ToggleSelection -> _state.update { current ->
                if (current.confirming || current.items.none { it.transaction.id == intent.id }) return@update current
                val ids = current.selection.orEmpty()
                current.copy(selection = if (intent.id in ids) ids - intent.id else ids + intent.id)
            }
            TransactionReportIntent.ReviewDeletion -> _state.update {
                if (it.selection.isNullOrEmpty()) it else it.copy(confirming = true, deleteFailed = false)
            }
            TransactionReportIntent.DismissDeletion -> _state.update {
                if (it.deleting) it else it.copy(confirming = false, deleteFailed = false)
            }
            TransactionReportIntent.DeleteSelected -> deleteSelection()

            is TransactionReportIntent.SelectedType -> {
                _state.update { s ->
                    s.copy(filterParams = s.filterParams.copy(type = intent.selectedTransactionType.count))
                }
                resetPaging()
            }

            is TransactionReportIntent.SelectedSource -> {
                _state.update { s ->
                    s.copy(filterParams = s.filterParams.copy(sources = intent.selectedSource))
                }
                resetPaging()
            }

            is TransactionReportIntent.SelectedCategory -> {
                _state.update { s ->
                    s.copy(filterParams = s.filterParams.copy(categories = intent.selectedCategories))
                }
                resetPaging()
            }

            is TransactionReportIntent.SelectedTag -> {
                _state.update { s ->
                    s.copy(filterParams = s.filterParams.copy(tags = intent.selectedTag))
                }
                resetPaging()
            }

            is TransactionReportIntent.SelectedPerson -> {
                _state.update { s ->
                    s.copy(filterParams = s.filterParams.copy(persons = intent.selectedPerson))
                }
                resetPaging()
            }

            is TransactionReportIntent.SelectedDate -> {
                _state.update { s ->
                    s.copy(
                        filterParams = s.filterParams.copy(
                            fromTimestamp = intent.fromTimestamp,
                            toTimestamp = intent.toTimestamp
                        )
                    )
                }
                resetPaging()
            }

            is TransactionReportIntent.SetFilters -> {
                _state.update { s ->
                    s.copy(
                        filterParams = s.filterParams.copy(
                            sources = intent.sources,
                            isAllSources = intent.isAllSources,
                            categories = intent.categories,
                            isAllCategories = intent.isAllCategories,
                            tags = intent.tags,
                            isAllTags = intent.isAllTags,
                            persons = intent.persons,
                            isAllPersons = intent.isAllPersons,
                            type = intent.type.count,
                            query = intent.query,
                            fromTimestamp = intent.fromTimestamp,
                            toTimestamp = intent.toTimestamp,
                            minAmount = intent.minAmount,
                            maxAmount = intent.maxAmount
                        )
                    )
                }
                resetPaging()
            }

            TransactionReportIntent.LoadNextPage -> loadNextPage()
            TransactionReportIntent.RetryRefresh -> refresh()
            TransactionReportIntent.RetryAppend -> loadNextPage()
        }
    }

    private fun deleteSelection() {
        val current = _state.value
        val ids = current.selection.orEmpty()
        if (!current.confirming || current.deleting || ids.isEmpty()) return
        _state.update { it.copy(deleting = true, deleteFailed = false) }
        viewModelScope.launch {
            try {
                transactionUseCaseGroup.deleteTransactionUseCase.deleteSelected(ids)
                _state.update { it.copy(selection = null, deleting = false, confirming = false) }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(deleting = false, deleteFailed = true) }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTransactions() {
        viewModelScope.launch {
            combine(
                filterParamsFlow,
                requestFlow,
                refreshTrigger.onStart { emit(Unit) }
            ) { params, req, _ -> params to req }
                .flatMapLatest { (params, req) ->
                    transactionUseCaseGroup.observeTransactionsUseCase(
                        transactionFilterParams = params,
                        request = req
                    )
                }
                .catch { e ->
                    val msg = e.message ?: "Unknown error"
                    _state.update { s ->
                        if (s.isAppending) s.copy(isAppending = false, appendError = msg)
                        else s.copy(isRefreshing = false, refreshError = msg)
                    }
                }
                .collectLatest { page ->
                    val items = page.items
                    val limit = page.request.limit

                    _state.update { s ->
                        s.copy(
                            items = items,
                            selection = s.selection?.intersect(items.mapTo(mutableSetOf()) { it.transaction.id }),
                            confirming = s.confirming && items.any { it.transaction.id in s.selection.orEmpty() },
                            endReached = items.size < limit,
                            isRefreshing = false,
                            isAppending = false,
                            refreshError = null,
                            appendError = null
                        )
                    }
                }
        }
    }

    private fun refresh() {
        val s = _state.value
        if (s.isRefreshing) return

        _state.update {
            it.copy(
                isRefreshing = true,
                isAppending = false,
                refreshError = null,
                appendError = null,
                items = emptyList(),
                currentLimit = pageSize,
                endReached = false
            )
        }

        requestFlow.value = PageRequest(limit = pageSize, offset = 0)
        refreshTrigger.tryEmit(Unit)
    }

    private fun loadNextPage() {
        val s = _state.value
        if (s.isRefreshing || s.isAppending || s.endReached) return

        val newLimit = s.currentLimit + pageSize

        _state.update {
            it.copy(
                isAppending = true,
                appendError = null,
                currentLimit = newLimit
            )
        }

        requestFlow.value = PageRequest(limit = newLimit, offset = 0)
    }

    private fun resetPaging() {
        _state.update {
            it.copy(
                selection = null, confirming = false, deleteFailed = false,
                isRefreshing = true,
                isAppending = false,
                refreshError = null,
                appendError = null,
                items = emptyList(),
                currentLimit = pageSize,
                endReached = false
            )
        }
        requestFlow.value = PageRequest(limit = pageSize, offset = 0)
        refreshTrigger.tryEmit(Unit)
    }

    private fun observeCategorySums() {
        viewModelScope.launch {
            filterParamsFlow
                .flatMapLatest { params -> transactionUseCaseGroup.observeCategorySumsUseCase(params) }
                .catch { e -> _state.update { it.copy(error = e.message) } }
                .collectLatest { updateCategorySums(it) }
        }
    }

    private fun updateCategorySums(categorySums: List<CategorySum>) {
        var totalIncome: Long = 0
        var totalExpense: Long = 0
        var totalTransfer: Long = 0
        val pieChartItems = categorySums.map { c ->
            when (c.type) {
                TransactionType.INCOME -> totalIncome += c.totalAmount
                TransactionType.EXPENSE -> totalExpense += c.totalAmount
                TransactionType.TRANSFER -> totalTransfer += c.totalAmount
                else -> Unit
            }
            PieChartItem(
                id = c.categoryId,
                label = c.name,
                value = c.totalAmount,
                colorId = c.colorId,
                iconId = c.iconId
            )
        }

        val balanceValue = totalIncome - totalExpense

        _state.update {
            it.copy(
                balance = balanceValue.toSignedPersianPrice(),
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                totalTransfer = totalTransfer,
                isPositiveBalance = balanceValue >= 0L,
                pieChartData = pieChartItems,
                categorySums = categorySums
            )
        }
    }
}

sealed interface TransactionReportIntent {
    data object StartSelection : TransactionReportIntent
    data object CancelSelection : TransactionReportIntent
    data class ToggleSelection(val id: Long) : TransactionReportIntent
    data object ReviewDeletion : TransactionReportIntent
    data object DismissDeletion : TransactionReportIntent
    data object DeleteSelected : TransactionReportIntent
    data class SelectedType(val selectedTransactionType: TransactionType = TransactionType.ALL) :
        TransactionReportIntent

    data class SelectedSource(val selectedSource: Set<Source> = emptySet()) :
        TransactionReportIntent

    data class SelectedTag(val selectedTag: Set<Tag> = emptySet()) : TransactionReportIntent
    data class SelectedPerson(val selectedPerson: Set<Person> = emptySet()) :
        TransactionReportIntent

    data class SelectedCategory(val selectedCategories: Set<Category> = emptySet()) :
        TransactionReportIntent

    data class SelectedDate(val fromTimestamp: Long? = null, val toTimestamp: Long? = null) :
        TransactionReportIntent

    data class SetFilters(
        val sources: Set<Source>,
        val isAllSources: Boolean = true,
        val categories: Set<Category>,
        val isAllCategories: Boolean = true,
        val tags: Set<Tag>,
        val isAllTags: Boolean = true,
        val persons: Set<Person>,
        val isAllPersons: Boolean = true,
        val type: TransactionType,
        val query: String? = null,
        val fromTimestamp: Long?,
        val toTimestamp: Long?,
        val minAmount: Long? = null,
        val maxAmount: Long? = null
    ) : TransactionReportIntent

    data object LoadNextPage : TransactionReportIntent
    data object RetryRefresh : TransactionReportIntent
    data object RetryAppend : TransactionReportIntent
}

data class TransactionFilterParamsState(
    val type: Int? = null,
    val query: String? = null,
    val sources: Set<Source> = emptySet(),
    val isAllSources: Boolean = true,
    val categories: Set<Category> = emptySet(),
    val isAllCategories: Boolean = true,
    val tags: Set<Tag> = emptySet(),
    val isAllTags: Boolean = true,
    val persons: Set<Person> = emptySet(),
    val isAllPersons: Boolean = true,
    val fromTimestamp: Long? = null,
    val toTimestamp: Long? = null,
    val minAmount: Long? = null,
    val maxAmount: Long? = null
)

data class TransactionReportState(
    val selection: Set<Long>? = null,
    val confirming: Boolean = false,
    val deleting: Boolean = false,
    val deleteFailed: Boolean = false,
    val filterParams: TransactionFilterParamsState = TransactionFilterParamsState(),
    val balance: String = "۰",
    val totalIncome: Long = 0,
    val totalExpense: Long = 0,
    val totalTransfer: Long = 0,
    val isPositiveBalance: Boolean = true,
    val pieChartData: List<PieChartItem> = emptyList(),
    val categorySums: List<CategorySum> = emptyList(),
    val monthlyTrend: List<MonthlyTrendPoint> = emptyList(),
    val monthlyCashflow: MonthlyCashflow? = null,

    // list/reactive paging
    val items: List<TransactionWithRelations> = emptyList(),
    val currentLimit: Int = 20,
    val endReached: Boolean = false,
    val isRefreshing: Boolean = false,
    val isAppending: Boolean = false,
    val refreshError: String? = null,
    val appendError: String? = null,

    val error: String? = null,
)

package com.kazemieh.budget.ui.list

import androidx.lifecycle.ViewModel
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.domain.usecase.ObserveBudgetExpenses
import kotlinx.coroutines.flow.catch
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.DateFilterHelper
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.DateRange
import com.kazemieh.budget.ui.filterType
import com.kazemieh.budget.ui.period
import com.kazemieh.common.Direction
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.DuplicateBudgetException
import com.kazemieh.common.model.SyncStatus
import com.kazemieh.domain.usecase.AddBudgetUseCase
import com.kazemieh.domain.usecase.DeleteBudgetUseCase
import com.kazemieh.domain.usecase.GetBudgetWithProgressByIdUseCase
import com.kazemieh.domain.usecase.ObserveBudgetsWithProgressUseCase
import com.kazemieh.domain.usecase.HasAnyBudgetsUseCase
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.preferences.FinTrackPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json

data class BudgetState(
    val dailyBudgets: List<BudgetWithProgress> = emptyList(),
    val weeklyBudgets: List<BudgetWithProgress> = emptyList(),
    val monthlyBudgets: List<BudgetWithProgress> = emptyList(),
    val yearlyBudgets: List<BudgetWithProgress> = emptyList(),
    val isLoading: Boolean = false,
    val isAddBudgetShow: Boolean = false,
    val detailId: Long? = null,
    val recentExpenses: List<TransactionWithRelations>? = null,
    val expenseLoadFailed: Boolean = false,
    val selectedBudget: BudgetWithProgress? = null,
    val searchQuery: String = "",
    val pendingDeleteBudget: BudgetWithProgress? = null,
    val dateRange: DateRange? = DateFilterHelper.getRange(DateFilterType.THIS_MONTH),
    val showCloneButton: Boolean = false, // Global or per section? Let's do global for now as fallback
    val canCloneDaily: Boolean = false,
    val canCloneWeekly: Boolean = false,
    val canCloneMonthly: Boolean = false,
    val canCloneYearly: Boolean = false,
    val cloneCandidates: List<BudgetWithProgress>? = null,
    val selectedCloneBudgetIds: Set<Long> = emptySet(),
    val cloneTargetPeriod: BudgetPeriod? = null,
    val displayOrder: Map<BudgetPeriod, List<String>> = emptyMap(),
    val reorderableBudgets: List<BudgetWithProgress> = emptyList(),
    val reorderDraft: List<BudgetWithProgress>? = null
)

sealed interface BudgetIntent {
    data class ShowDetail(val item: BudgetWithProgress?) : BudgetIntent
    data object LoadBudgets : BudgetIntent
    data object RestoreSavedRange : BudgetIntent
    data class UpdateSearchQuery(val query: String) : BudgetIntent
    data class DeleteBudget(val budget: BudgetWithProgress) : BudgetIntent
    data class ConfirmDeleteBudget(val deleteAllSeries: Boolean = false) : BudgetIntent
    data object CancelDeleteBudget : BudgetIntent
    data class ShowAddBudget(val budget: BudgetWithProgress? = null) : BudgetIntent
    data class OpenBudgetById(val budgetId: Long, val showEditor: Boolean = true) : BudgetIntent
    data class Saved(val period: BudgetPeriod, val startAt: Long) : BudgetIntent
    data class ChangeFilterType(val type: DateFilterType) : BudgetIntent
    data class ShiftRange(val direction: Direction) : BudgetIntent
    data class CloneFromPrevious(val period: BudgetPeriod? = null) : BudgetIntent
    data class ToggleCloneSelection(val budgetId: Long) : BudgetIntent
    data object ConfirmCloneBudgets : BudgetIntent
    data object CancelCloneBudgets : BudgetIntent
    data object StartReorder : BudgetIntent
    data class MoveBudget(val from: Int, val to: Int) : BudgetIntent
    data object ConfirmReorder : BudgetIntent
    data object CancelReorder : BudgetIntent
}

sealed interface BudgetEffect {
    data class ShowError(val message: String) : BudgetEffect
    data object BudgetsCloned : BudgetEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val observeBudgetsWithProgressUseCase: ObserveBudgetsWithProgressUseCase,
    private val deleteBudgetUseCase: DeleteBudgetUseCase,
    private val addBudgetUseCase: AddBudgetUseCase,
    private val hasAnyBudgetsUseCase: HasAnyBudgetsUseCase,
    private val getBudgetWithProgressByIdUseCase: GetBudgetWithProgressByIdUseCase,
    private val observeExpenses: ObserveBudgetExpenses,
    private val preferenceUseCases: PreferenceUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(
        BudgetState(displayOrder = BudgetPeriod.entries.associateWith { period ->
            val stored = preferenceUseCases.getStringPreference(orderPreferenceKey(period), "[]")
            runCatching { Json.decodeFromString<List<String>>(stored).distinct() }.getOrDefault(emptyList())
        })
    )
    val state = _state.asStateFlow()

    private val _effect = Channel<BudgetEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _dateRange = MutableStateFlow(_state.value.dateRange)

    private var observeJob: Job? = null
    private var savedRangeRestored = false
    private var isCloningInProgress = false

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.BudgetListViewed)
        observeBudgets()
    }

    private var detailJob: Job? = null

    private fun showDetail(item: BudgetWithProgress?) {
        detailJob?.cancel()
        _state.update { it.copy(detailId = item?.budget?.id, recentExpenses = null, expenseLoadFailed = false) }
        if (item?.budget?.id == null) return
        detailJob = viewModelScope.launch {
            observeExpenses(item)
                .catch { _state.update { it.copy(expenseLoadFailed = true) } }
                .collect { expenses -> _state.update { it.copy(recentExpenses = expenses) } }
        }
    }

    fun onIntent(intent: BudgetIntent) {
        when (intent) {
            is BudgetIntent.ShowDetail -> showDetail(intent.item)
            BudgetIntent.LoadBudgets -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("budget_list"))
                observeBudgets()
            }
            BudgetIntent.RestoreSavedRange -> restoreSavedRange()
            is BudgetIntent.UpdateSearchQuery -> {
                _searchQuery.value = intent.query
                _state.update { it.copy(searchQuery = intent.query) }
                preferenceUseCases.setStringPreference(FinTrackPreferences.PREF_BUDGET_SEARCH_QUERY, intent.query)
            }
            is BudgetIntent.DeleteBudget -> _state.update { it.copy(pendingDeleteBudget = intent.budget) }
            is BudgetIntent.ConfirmDeleteBudget -> deleteBudget(intent.deleteAllSeries)
            BudgetIntent.CancelDeleteBudget -> _state.update { it.copy(pendingDeleteBudget = null) }
            is BudgetIntent.ShowAddBudget -> {
                _state.update { it.copy(isAddBudgetShow = !it.isAddBudgetShow, selectedBudget = intent.budget) }
            }
            is BudgetIntent.OpenBudgetById -> openBudgetById(intent.budgetId, intent.showEditor)
            is BudgetIntent.Saved -> {
                val type = intent.period.filterType()
                val (from, until) = budgetPeriodRange(intent.startAt, intent.period)
                val range = DateRange(start = from, end = until - 1, filterType = type,
                    label = DateFilterHelper.getDateRangeLabel(from, until - 1, type))
                _dateRange.value = range
                _state.update { it.copy(dateRange = range) }
                persistSelectedRange(range)
                onIntent(BudgetIntent.UpdateSearchQuery(""))
            }
            is BudgetIntent.ChangeFilterType -> {
                val newRange = DateFilterHelper.getRange(intent.type) ?: return
                savedRangeRestored = true
                _dateRange.value = newRange
                _state.update { it.copy(dateRange = newRange) }
                persistSelectedRange(newRange)
            }
            is BudgetIntent.ShiftRange -> {
                val current = _dateRange.value ?: return
                val newRange = DateFilterHelper.shiftDateRange(current.start, current.end, current.filterType, intent.direction)
                savedRangeRestored = true
                _dateRange.value = newRange
                _state.update { it.copy(dateRange = newRange) }
                persistSelectedRange(newRange)
            }
            is BudgetIntent.CloneFromPrevious -> prepareCloneFromPrevious(intent.period)
            is BudgetIntent.ToggleCloneSelection -> toggleCloneSelection(intent.budgetId)
            BudgetIntent.ConfirmCloneBudgets -> confirmCloneBudgets()
            BudgetIntent.CancelCloneBudgets -> _state.update {
                it.copy(cloneCandidates = null, selectedCloneBudgetIds = emptySet(), cloneTargetPeriod = null)
            }
            BudgetIntent.StartReorder -> _state.update {
                val period = it.dateRange?.filterType.period()
                it.copy(reorderDraft = it.reorderableBudgets.orderedBySeries(it.displayOrder[period].orEmpty()))
            }
            is BudgetIntent.MoveBudget -> _state.update {
                val draft = it.reorderDraft ?: return@update it
                if (intent.from !in draft.indices || intent.to !in draft.indices) return@update it
                it.copy(reorderDraft = draft.toMutableList().apply { add(intent.to, removeAt(intent.from)) })
            }
            BudgetIntent.ConfirmReorder -> saveDisplayOrder()
            BudgetIntent.CancelReorder -> _state.update { it.copy(reorderDraft = null) }
        }
    }

    private fun saveDisplayOrder() {
        val current = _state.value
        val draft = current.reorderDraft ?: return
        val period = current.dateRange?.filterType.period()
        val oldOrder = current.displayOrder[period].orEmpty()
        val original = current.reorderableBudgets.orderedBySeries(oldOrder)
        if (draft == original) {
            _state.update { it.copy(reorderDraft = null) }
            return
        }

        val visible = draft.map { it.budget.resolvedSeriesId() }.distinct()
        val visibleKeys = visible.toSet()
        val moved = visible.iterator()
        val order = buildList {
            // Preserve the relative positions of series from other date ranges.
            oldOrder.forEach { key -> add(if (key in visibleKeys) moved.next() else key) }
            while (moved.hasNext()) add(moved.next())
        }
        preferenceUseCases.setStringPreference(orderPreferenceKey(period), Json.encodeToString(order))
        _state.update { it.copy(displayOrder = it.displayOrder + (period to order), reorderDraft = null) }
    }

    private fun orderPreferenceKey(period: BudgetPeriod): String = "pref_budget_display_order_${period.name}"

    private fun restoreSavedRange() {
        if (savedRangeRestored) return
        savedRangeRestored = true
        // Only the list restores its search; dashboard widget instances keep their unfiltered view.
        val query = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_BUDGET_SEARCH_QUERY, "")
        _searchQuery.value = query
        _state.update { it.copy(searchQuery = query) }
        val raw = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_BUDGET_SELECTED_RANGE, "")
        if (raw.isBlank()) return
        val parts = raw.split('|')
        if (parts.size != 3) return
        val filterType = runCatching { DateFilterType.valueOf(parts[0]) }.getOrNull() ?: return
        val start = parts[1].toLongOrNull() ?: return
        val end = parts[2].toLongOrNull() ?: return
        val label = DateFilterHelper.getDateRangeLabel(start, end, filterType)
        val restored = DateRange(start = start, end = end, filterType = filterType, label = label)
        _dateRange.value = restored
        _state.update { it.copy(dateRange = restored) }
    }

    private fun persistSelectedRange(range: DateRange) {
        preferenceUseCases.setStringPreference(
            FinTrackPreferences.PREF_BUDGET_SELECTED_RANGE,
            "${range.filterType.name}|${range.start}|${range.end}"
        )
    }

    private fun openBudgetById(budgetId: Long, showEditor: Boolean) {
        if (budgetId <= 0L) return
        savedRangeRestored = true
        viewModelScope.launch {
            val budgetWithProgress = getBudgetWithProgressByIdUseCase(budgetId) ?: return@launch
            val targetRange = dateRangeForBudget(budgetWithProgress.budget)
            _dateRange.value = targetRange
            _state.update {
                it.copy(
                    dateRange = targetRange,
                    selectedBudget = budgetWithProgress.takeIf { showEditor },
                    isAddBudgetShow = showEditor
                )
            }
            if (!showEditor) showDetail(budgetWithProgress)
        }
    }

    private fun dateRangeForBudget(
        budget: Budget,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): DateRange {
        val baseType = when (budget.period) {
            BudgetPeriod.DAILY -> DateFilterType.TODAY
            BudgetPeriod.WEEKLY -> DateFilterType.THIS_WEEK
            BudgetPeriod.MONTHLY -> DateFilterType.THIS_MONTH
            BudgetPeriod.YEARLY -> DateFilterType.THIS_YEAR
        }
        var range = requireNotNull(DateFilterHelper.getRange(baseType, timeZone = timeZone))
        var steps = 0
        while (budget.startAt < range.start && steps < 120) {
            range = DateFilterHelper.shiftDateRange(range.start, range.end, range.filterType, Direction.PREVIOUS, timeZone)
            steps++
        }
        while (budget.startAt > range.end && steps < 120) {
            range = DateFilterHelper.shiftDateRange(range.start, range.end, range.filterType, Direction.NEXT, timeZone)
            steps++
        }
        return range
    }

    private fun observeBudgets() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            _dateRange.flatMapLatest { range ->
                val inRangeFlow = observeBudgetsWithProgressUseCase(
                    range?.start ?: 0L,
                    range?.end ?: Long.MAX_VALUE
                )
                val allBudgetsFlow = observeBudgetsWithProgressUseCase(0L, Long.MAX_VALUE)

                combine(inRangeFlow, allBudgetsFlow) { budgets, allBudgets ->
                    budgets to allBudgets
                }.combine(_searchQuery) { (budgets, allBudgets), query ->
                    val normalizedQuery = query.trim()
                    val filtered = if (normalizedQuery.isEmpty()) {
                        budgets
                    } else {
                        budgets.filter {
                            it.category?.name?.contains(normalizedQuery, ignoreCase = true) == true
                        }
                    }

                    val daily = filtered.filter { it.budget.period == BudgetPeriod.DAILY }
                    val weekly = filtered.filter { it.budget.period == BudgetPeriod.WEEKLY }
                    val monthly = filtered.filter { it.budget.period == BudgetPeriod.MONTHLY }
                    val yearly = filtered.filter { it.budget.period == BudgetPeriod.YEARLY }

                    val timeZone = TimeZone.currentSystemDefault()
                    fun canCloneFor(period: BudgetPeriod): Boolean {
                        if (range == null) return false
                        if (budgets.any { it.budget.period == period }) return false
                        val hasCoveringPeriod = allBudgets.any { candidate ->
                            if (candidate.budget.period != period) return@any false
                            val (pFrom, pTo) = budgetPeriodRange(candidate.budget.startAt, candidate.budget.period, timeZone)
                            pFrom <= range.end && pTo > range.start
                        }
                        if (hasCoveringPeriod) return false
                        return allBudgets.any { candidate ->
                            if (candidate.budget.period != period) return@any false
                            val (_, pTo) = budgetPeriodRange(candidate.budget.startAt, candidate.budget.period, timeZone)
                            pTo <= range.start
                        }
                    }

                    val canCloneDaily = canCloneFor(BudgetPeriod.DAILY)
                    val canCloneWeekly = canCloneFor(BudgetPeriod.WEEKLY)
                    val canCloneMonthly = canCloneFor(BudgetPeriod.MONTHLY)
                    val canCloneYearly = canCloneFor(BudgetPeriod.YEARLY)

                    val allWarned = mutableSetOf<Long>()
                    filtered.forEach { bw ->
                        if (bw.spentAmount > bw.budget.amount && !allWarned.contains(bw.budget.id)) {
                            analytics.track(com.kazemieh.common.analytics.ProductEvent.BudgetExceededWarning)
                            allWarned.add(bw.budget.id ?: 0L)
                        }
                    }

                    BudgetGroups(
                        daily, weekly, monthly, yearly, canCloneDaily, canCloneWeekly, canCloneMonthly, canCloneYearly,
                        reorderable = budgets.filter { it.budget.period == range?.filterType.period() && it.budget.id != null }
                    )
                }
            }.collect { groups ->
                _state.update {
                    it.copy(
                        dailyBudgets = groups.daily,
                        weeklyBudgets = groups.weekly,
                        monthlyBudgets = groups.monthly,
                        yearlyBudgets = groups.yearly,
                        reorderableBudgets = groups.reorderable,
                        canCloneDaily = groups.canCloneDaily,
                        canCloneWeekly = groups.canCloneWeekly,
                        canCloneMonthly = groups.canCloneMonthly,
                        canCloneYearly = groups.canCloneYearly,
                        isLoading = false,
                        searchQuery = _searchQuery.value
                    )
                }
            }
        }
    }

    private data class BudgetGroups(
        val daily: List<BudgetWithProgress>,
        val weekly: List<BudgetWithProgress>,
        val monthly: List<BudgetWithProgress>,
        val yearly: List<BudgetWithProgress>,
        val canCloneDaily: Boolean,
        val canCloneWeekly: Boolean,
        val canCloneMonthly: Boolean,
        val canCloneYearly: Boolean,
        val reorderable: List<BudgetWithProgress>
    )

    private fun prepareCloneFromPrevious(period: BudgetPeriod?) {
        val currentRange = _dateRange.value ?: return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            val timeZone = TimeZone.currentSystemDefault()
            val allBudgets = observeBudgetsWithProgressUseCase(0L, Long.MAX_VALUE).first()
            val existingSeriesStarts = allBudgets.map {
                it.budget.resolvedSeriesId() to budgetPeriodRange(it.budget.startAt, it.budget.period, timeZone).first
            }.toSet()
            val existingCategoryPeriods = allBudgets.map {
                Triple(
                    it.budget.categoryId,
                    it.budget.period,
                    budgetPeriodRange(it.budget.startAt, it.budget.period, timeZone).first
                )
            }.toSet()

            val earlier = allBudgets.filter { candidate ->
                val (_, pTo) = budgetPeriodRange(candidate.budget.startAt, candidate.budget.period, timeZone)
                pTo <= currentRange.start
            }
            val candidates = if (period == null) earlier else earlier.filter { it.budget.period == period }
            val toClone = candidates.groupBy { it.budget.period }.flatMap { (_, list) ->
                val maxPeriodStart = list.maxOfOrNull {
                    budgetPeriodRange(it.budget.startAt, it.budget.period, timeZone).first
                } ?: return@flatMap emptyList()
                list.filter {
                    budgetPeriodRange(it.budget.startAt, it.budget.period, timeZone).first == maxPeriodStart
                }
            }.filter { candidate ->
                val targetStartAt = budgetPeriodRange(currentRange.start, candidate.budget.period, timeZone).first
                val seriesKey = candidate.budget.resolvedSeriesId() to targetStartAt
                val categoryKey = Triple(candidate.budget.categoryId, candidate.budget.period, targetStartAt)
                seriesKey !in existingSeriesStarts && categoryKey !in existingCategoryPeriods
            }.distinctBy { candidate ->
                candidate.budget.categoryId to candidate.budget.period
            }

            if (toClone.isEmpty()) {
                _state.update { it.copy(isLoading = false) }
                return@launch
            }

            _state.update {
                it.copy(
                    isLoading = false,
                    cloneCandidates = toClone,
                    selectedCloneBudgetIds = toClone.mapNotNull { item -> item.budget.id }.toSet(),
                    cloneTargetPeriod = period
                )
            }
        }
    }

    private fun toggleCloneSelection(budgetId: Long) {
        _state.update { current ->
            val set = current.selectedCloneBudgetIds.toMutableSet()
            if (set.contains(budgetId)) set.remove(budgetId) else set.add(budgetId)
            current.copy(selectedCloneBudgetIds = set)
        }
    }

    private fun confirmCloneBudgets() {
        if (isCloningInProgress) return
        val currentRange = _dateRange.value ?: return
        val candidates = _state.value.cloneCandidates ?: return
        val selectedIds = _state.value.selectedCloneBudgetIds
        if (selectedIds.isEmpty()) return

        isCloningInProgress = true
        _state.update {
            it.copy(
                isLoading = true,
                cloneCandidates = null,
                selectedCloneBudgetIds = emptySet(),
                cloneTargetPeriod = null
            )
        }

        viewModelScope.launch {
            try {
                val timeZone = TimeZone.currentSystemDefault()
                val existingBudgets = observeBudgetsWithProgressUseCase(0L, Long.MAX_VALUE).first()
                val existingSeriesStarts = existingBudgets.map {
                    it.budget.resolvedSeriesId() to budgetPeriodRange(it.budget.startAt, it.budget.period, timeZone).first
                }.toMutableSet()
                val existingCategoryPeriods = existingBudgets.map {
                    Triple(
                        it.budget.categoryId,
                        it.budget.period,
                        budgetPeriodRange(it.budget.startAt, it.budget.period, timeZone).first
                    )
                }.toMutableSet()

                val toClone = candidates.filter { it.budget.id in selectedIds }
                toClone.forEach { item ->
                    val seriesKey = item.budget.resolvedSeriesId()
                    val targetStartAt = budgetPeriodRange(currentRange.start, item.budget.period, timeZone).first
                    val categoryKey = Triple(item.budget.categoryId, item.budget.period, targetStartAt)
                    if (existingCategoryPeriods.add(categoryKey) && existingSeriesStarts.add(seriesKey to targetStartAt)) {
                        val newBudget = item.budget.copy(
                            id = null,
                            startAt = targetStartAt,
                            seriesId = seriesKey,
                            updatedAt = 0,
                            syncStatus = SyncStatus.MODIFIED
                        )
                        try {
                            addBudgetUseCase(newBudget)
                        } catch (_: DuplicateBudgetException) {
                            // Another writer created the same category+period concurrently; skip cleanly.
                        }
                    }
                }

                _state.update { it.copy(isLoading = false) }
                _effect.send(BudgetEffect.BudgetsCloned)
            } finally {
                isCloningInProgress = false
            }
        }
    }

    private fun deleteBudget(deleteAllSeries: Boolean) {
        val budgetToDelete = _state.value.pendingDeleteBudget ?: return
        viewModelScope.launch {
            if (deleteAllSeries) {
                deleteBudgetUseCase.deleteSeries(budgetToDelete.budget.resolvedSeriesId())
            } else {
                budgetToDelete.budget.id?.let { deleteBudgetUseCase(it) }
            }
            if (_state.value.detailId == budgetToDelete.budget.id) showDetail(null)
            analytics.track(com.kazemieh.common.analytics.ProductEvent.BudgetDeleted)
            _state.update { it.copy(pendingDeleteBudget = null) }
        }
    }
}


internal fun List<BudgetWithProgress>.orderedBySeries(order: List<String>): List<BudgetWithProgress> {
    if (order.isEmpty()) return this
    val ranks = order.withIndex().associate { (index, series) -> series to index }
    return sortedBy { ranks[it.budget.resolvedSeriesId()] ?: Int.MAX_VALUE }
}

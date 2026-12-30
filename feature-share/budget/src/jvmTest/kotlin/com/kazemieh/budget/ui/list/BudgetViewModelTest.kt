package com.kazemieh.budget.ui.list

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.DateFilterHelper
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.Direction
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.domain.usecase.AddBudgetUseCase
import com.kazemieh.domain.usecase.ClearPreferencesUseCase
import com.kazemieh.domain.usecase.DeleteBudgetUseCase
import com.kazemieh.domain.usecase.GetBooleanPreferenceUseCase
import com.kazemieh.domain.usecase.GetBudgetWithProgressByIdUseCase
import com.kazemieh.domain.usecase.GetStringFlowUseCase
import com.kazemieh.domain.usecase.GetStringPreferenceUseCase
import com.kazemieh.domain.usecase.HasAnyBudgetsUseCase
import com.kazemieh.domain.usecase.ObserveBudgetsWithProgressUseCase
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.domain.usecase.SetBooleanPreferenceUseCase
import com.kazemieh.domain.usecase.SetStringPreferenceUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var budgetRepository: InMemoryBudgetRepository
    private lateinit var preferenceRepository: InMemoryPreferenceRepository
    private val viewModels = mutableListOf<BudgetViewModel>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        budgetRepository = InMemoryBudgetRepository()
        preferenceRepository = InMemoryPreferenceRepository()
    }

    @AfterTest
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        viewModels.clear()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): BudgetViewModel {
        val prefUseCases = PreferenceUseCases(
            getBooleanPreference = GetBooleanPreferenceUseCase(preferenceRepository),
            setBooleanPreference = SetBooleanPreferenceUseCase(preferenceRepository),
            getStringPreference = GetStringPreferenceUseCase(preferenceRepository),
            setStringPreference = SetStringPreferenceUseCase(preferenceRepository),
            getStringFlow = GetStringFlowUseCase(preferenceRepository),
            clearPreferences = ClearPreferencesUseCase(preferenceRepository)
        )
        return BudgetViewModel(
            analytics = NoOpAnalyticsService(),
            observeBudgetsWithProgressUseCase = ObserveBudgetsWithProgressUseCase(budgetRepository),
            deleteBudgetUseCase = DeleteBudgetUseCase(budgetRepository),
            addBudgetUseCase = AddBudgetUseCase(budgetRepository),
            hasAnyBudgetsUseCase = HasAnyBudgetsUseCase(budgetRepository),
            getBudgetWithProgressByIdUseCase = GetBudgetWithProgressByIdUseCase(budgetRepository),
            observeExpenses = { kotlinx.coroutines.flow.flowOf(emptyList()) },
            preferenceUseCases = prefUseCases
        ).also { viewModels += it }
    }

    @Test
    fun allowanceCountsCalendarDaysIncludingTodayAndExcludesTheEnd() {
        val zone = kotlinx.datetime.TimeZone.UTC
        val day = 86_400_000L
        assertEquals(50_000L, dailyAllowance(600_000, 0, 12 * day, day - 1, zone))
        assertEquals(600_000L, dailyAllowance(600_000, 0, 12 * day, 12 * day - 1, zone))
        assertEquals(null, dailyAllowance(600_000, 0, 12 * day, 12 * day, zone))
        assertEquals(null, dailyAllowance(-1, 0, day, 0, zone))
        assertEquals(33L, dailyAllowance(100, day, 4 * day, 0, zone))
    }

    @Test
    fun closingBudgetDetailClearsSelectionAndRecentExpenses() = runTest(dispatcher) {
        val vm = createViewModel()
        val budget = Budget(12, 1, 100, BudgetPeriod.MONTHLY, 0)
        vm.onIntent(BudgetIntent.ShowDetail(BudgetWithProgress(budget, null, 0, 0f)))
        runCurrent()
        assertEquals(12L, vm.state.value.detailId)
        assertTrue(vm.state.value.recentExpenses?.isEmpty() == true)
        vm.onIntent(BudgetIntent.ShowDetail(null))
        assertEquals(null, vm.state.value.detailId)
        assertEquals(null, vm.state.value.recentExpenses)
    }

    @Test
    fun searchSurvivesScreenReopenWithoutChangingWidgetAndClearingIsRemembered() = runTest(dispatcher) {
        val screen = createViewModel()
        screen.onIntent(BudgetIntent.RestoreSavedRange)
        screen.onIntent(BudgetIntent.UpdateSearchQuery("تست"))
        runCurrent()

        val widget = createViewModel()
        val reopened = createViewModel()
        reopened.onIntent(BudgetIntent.RestoreSavedRange)
        runCurrent()
        assertEquals("", widget.state.value.searchQuery)
        assertEquals("تست", reopened.state.value.searchQuery)

        reopened.onIntent(BudgetIntent.UpdateSearchQuery(""))
        val cleared = createViewModel()
        cleared.onIntent(BudgetIntent.RestoreSavedRange)
        runCurrent()
        assertEquals("", cleared.state.value.searchQuery)
    }

    @Test
    fun savedRangePersistsAcrossScreenReopenWithoutHijackingDefaultWidget() = runTest(dispatcher) {
        val thisYear = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_YEAR))
        val thisMonth = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_MONTH))
        budgetRepository.setBudgets(
            listOf(
                BudgetWithProgress(
                    budget = Budget(
                        id = 1L,
                        categoryId = 6L,
                        amount = 180_000L,
                        period = BudgetPeriod.YEARLY,
                        startAt = thisYear.start
                    ),
                    category = Category(id = 6L, name = "خوراکی", colorId = 1, iconId = 1, type = TransactionType.EXPENSE),
                    spentAmount = 137_000L,
                    progress = 137_000f / 180_000f
                )
            )
        )

        val screenVm1 = createViewModel()
        screenVm1.onIntent(BudgetIntent.RestoreSavedRange)
        runCurrent()
        assertEquals(DateFilterType.THIS_MONTH, screenVm1.state.value.dateRange?.filterType)

        screenVm1.onIntent(BudgetIntent.ChangeFilterType(DateFilterType.THIS_YEAR))
        runCurrent()
        assertEquals(DateFilterType.THIS_YEAR, screenVm1.state.value.dateRange?.filterType)
        assertEquals(1, screenVm1.state.value.yearlyBudgets.size)

        // Dashboard widget VM does not call RestoreSavedRange and stays on THIS_MONTH.
        val widgetVm = createViewModel()
        runCurrent()
        assertEquals(DateFilterType.THIS_MONTH, widgetVm.state.value.dateRange?.filterType)

        // Reopening BudgetScreen restores the saved range and shifted month/year.
        val screenVm2 = createViewModel()
        screenVm2.onIntent(BudgetIntent.RestoreSavedRange)
        runCurrent()
        assertEquals(DateFilterType.THIS_YEAR, screenVm2.state.value.dateRange?.filterType)
        assertEquals(thisYear.start, screenVm2.state.value.dateRange?.start)
        assertEquals(1, screenVm2.state.value.yearlyBudgets.size)

        // Shifting range also persists across reopen.
        screenVm2.onIntent(BudgetIntent.ShiftRange(Direction.PREVIOUS))
        runCurrent()
        val shiftedStart = screenVm2.state.value.dateRange?.start
        val screenVm3 = createViewModel()
        screenVm3.onIntent(BudgetIntent.RestoreSavedRange)
        runCurrent()
        assertEquals(shiftedStart, screenVm3.state.value.dateRange?.start)
        assertTrue(shiftedStart != thisMonth.start)
    }

    @Test
    fun rapidPersianSearchUpdatesSynchronouslyAndDoesNotTriggerSpuriousClone() = runTest(dispatcher) {
        val thisMonth = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_MONTH))
        budgetRepository.setBudgets(
            listOf(
                BudgetWithProgress(
                    budget = Budget(
                        id = 10L,
                        categoryId = 1L,
                        amount = 500_000L,
                        period = BudgetPeriod.MONTHLY,
                        startAt = thisMonth.start
                    ),
                    category = Category(id = 1L, name = "خوراک روزانه", colorId = 1, iconId = 1, type = TransactionType.EXPENSE),
                    spentAmount = 120_000L,
                    progress = 0.24f
                ),
                BudgetWithProgress(
                    budget = Budget(
                        id = 11L,
                        categoryId = 2L,
                        amount = 300_000L,
                        period = BudgetPeriod.MONTHLY,
                        startAt = thisMonth.start
                    ),
                    category = Category(id = 2L, name = "حمل‌ونقل", colorId = 2, iconId = 2, type = TransactionType.EXPENSE),
                    spentAmount = 50_000L,
                    progress = 50_000f / 300_000f
                ),
                BudgetWithProgress(
                    budget = Budget(
                        id = 12L,
                        categoryId = 3L,
                        amount = 200_000L,
                        period = BudgetPeriod.MONTHLY,
                        startAt = DateFilterHelper.shiftDateRange(
                            thisMonth.start,
                            thisMonth.end,
                            thisMonth.filterType,
                            Direction.PREVIOUS
                        ).start
                    ),
                    category = Category(id = 3L, name = "موبایل", colorId = 3, iconId = 3, type = TransactionType.EXPENSE),
                    spentAmount = 20_000L,
                    progress = 0.1f
                )
            )
        )

        val vm = createViewModel()
        runCurrent()
        assertEquals(2, vm.state.value.monthlyBudgets.size)
        assertFalse(vm.state.value.canCloneMonthly)

        // Simulate rapid typing before flow emissions settle
        vm.onIntent(BudgetIntent.UpdateSearchQuery("خ"))
        assertEquals("خ", vm.state.value.searchQuery)
        vm.onIntent(BudgetIntent.UpdateSearchQuery("خو"))
        assertEquals("خو", vm.state.value.searchQuery)
        vm.onIntent(BudgetIntent.UpdateSearchQuery("خوراک"))
        assertEquals("خوراک", vm.state.value.searchQuery)

        runCurrent()
        assertEquals("خوراک", vm.state.value.searchQuery)
        assertEquals(1, vm.state.value.monthlyBudgets.size)
        assertEquals(500_000L, vm.state.value.monthlyBudgets.single().budget.amount)
        assertFalse(vm.state.value.canCloneMonthly)

        // Searching a non-matching term must keep canCloneMonthly false because this month already has budgets
        vm.onIntent(BudgetIntent.UpdateSearchQuery("موردناموجود"))
        assertEquals("موردناموجود", vm.state.value.searchQuery)
        runCurrent()
        assertTrue(vm.state.value.monthlyBudgets.isEmpty())
        assertFalse(vm.state.value.canCloneMonthly)
    }

    @Test
    fun activeCoveringYearlyBudgetDoesNotOfferCloneInsideThisMonth() = runTest(dispatcher) {
        val thisYear = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_YEAR))
        budgetRepository.setBudgets(
            listOf(
                BudgetWithProgress(
                    budget = Budget(
                        id = 1L,
                        categoryId = 6L,
                        amount = 180_000L,
                        period = BudgetPeriod.YEARLY,
                        startAt = thisYear.start
                    ),
                    category = Category(id = 6L, name = "تفریح", colorId = 1, iconId = 1, type = TransactionType.EXPENSE),
                    spentAmount = 137_000L,
                    progress = 137_000f / 180_000f
                )
            )
        )

        val vm = createViewModel()
        runCurrent()
        assertEquals(DateFilterType.THIS_MONTH, vm.state.value.dateRange?.filterType)
        assertFalse(vm.state.value.canCloneYearly)

        // Switching to next year (where no yearly budget exists yet) should allow cloning the completed year.
        vm.onIntent(BudgetIntent.ChangeFilterType(DateFilterType.NEXT_YEAR))
        runCurrent()
        assertTrue(vm.state.value.canCloneYearly)
    }

    @Test
    fun selectiveCloneUnchecksCandidateCancelsCleanlyAndGuardsAgainstRepeatRequests() = runTest(dispatcher) {
        val aban = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_MONTH))
        val mehr = DateFilterHelper.shiftDateRange(aban.start, aban.end, aban.filterType, Direction.PREVIOUS)
        val foodCat = Category(id = 6L, name = "خوراک", colorId = 1, iconId = 1, type = TransactionType.EXPENSE)
        val transportCat = Category(id = 7L, name = "حمل‌ونقل", colorId = 2, iconId = 2, type = TransactionType.EXPENSE)
        budgetRepository.setBudgets(
            listOf(
                BudgetWithProgress(
                    budget = Budget(
                        id = 101L,
                        categoryId = 6L,
                        amount = 180_000L,
                        period = BudgetPeriod.MONTHLY,
                        startAt = mehr.start,
                        seriesId = "ser_food"
                    ),
                    category = foodCat,
                    spentAmount = 40_000L,
                    progress = 40_000f / 180_000f
                ),
                BudgetWithProgress(
                    budget = Budget(
                        id = 102L,
                        categoryId = 7L,
                        amount = 250_000L,
                        period = BudgetPeriod.MONTHLY,
                        startAt = mehr.start,
                        seriesId = "ser_transport"
                    ),
                    category = transportCat,
                    spentAmount = 0L,
                    progress = 0f
                )
            )
        )

        val vm = createViewModel()
        runCurrent()
        assertTrue(vm.state.value.monthlyBudgets.isEmpty())
        assertTrue(vm.state.value.canCloneMonthly)

        // Cancel must be a complete no-op
        vm.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.MONTHLY))
        runCurrent()
        val candidates = vm.state.value.cloneCandidates
        assertEquals(2, candidates?.size)
        assertEquals(setOf(101L, 102L), vm.state.value.selectedCloneBudgetIds)

        vm.onIntent(BudgetIntent.CancelCloneBudgets)
        runCurrent()
        assertEquals(null, vm.state.value.cloneCandidates)
        assertTrue(vm.state.value.selectedCloneBudgetIds.isEmpty())
        assertTrue(vm.state.value.monthlyBudgets.isEmpty())

        // Re-open, uncheck transport, and submit ConfirmCloneBudgets twice rapidly
        vm.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.MONTHLY))
        runCurrent()
        vm.onIntent(BudgetIntent.ToggleCloneSelection(102L))
        assertEquals(setOf(101L), vm.state.value.selectedCloneBudgetIds)

        vm.onIntent(BudgetIntent.ConfirmCloneBudgets)
        vm.onIntent(BudgetIntent.ConfirmCloneBudgets)
        runCurrent()

        assertEquals(1, vm.state.value.monthlyBudgets.size)
        val cloned = vm.state.value.monthlyBudgets.single().budget
        assertEquals(6L, cloned.categoryId)
        assertEquals(180_000L, cloned.amount)
        assertEquals(aban.start, cloned.startAt)
        assertEquals("ser_food", cloned.seriesId)
        assertFalse(vm.state.value.canCloneMonthly)

        // Even triggering CloneFromPrevious again must not propose already-cloned food budget
        vm.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.MONTHLY))
        runCurrent()
        val remainingCandidates = vm.state.value.cloneCandidates
        assertEquals(listOf(102L), remainingCandidates?.mapNotNull { it.budget.id })
        vm.onIntent(BudgetIntent.CancelCloneBudgets)

        // Sequential clone into the next period (Azar) must also succeed without blocking even if effect isn't collected
        vm.onIntent(BudgetIntent.ShiftRange(Direction.NEXT))
        runCurrent()
        assertTrue(vm.state.value.canCloneMonthly)
        vm.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.MONTHLY))
        runCurrent()
        assertEquals(1, vm.state.value.cloneCandidates?.size)
        vm.onIntent(BudgetIntent.ConfirmCloneBudgets)
        runCurrent()
        assertEquals(1, vm.state.value.monthlyBudgets.size)
        assertEquals("ser_food", vm.state.value.monthlyBudgets.single().budget.seriesId)
    }

    @Test
    fun deleteSinglePeriodLeavesOtherPeriodUntouchedAndDeleteSeriesTargetsOnlySameSeries() = runTest(dispatcher) {
        val aban = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_MONTH))
        val mehr = DateFilterHelper.shiftDateRange(aban.start, aban.end, aban.filterType, Direction.PREVIOUS)
        val foodCat = Category(id = 6L, name = "خوراک", colorId = 1, iconId = 1, type = TransactionType.EXPENSE)

        val mehrFood = BudgetWithProgress(
            budget = Budget(
                id = 201L,
                categoryId = 6L,
                amount = 180_000L,
                period = BudgetPeriod.MONTHLY,
                startAt = mehr.start,
                seriesId = "ser_food_main"
            ),
            category = foodCat,
            spentAmount = 0L,
            progress = 0f
        )
        val abanFood = BudgetWithProgress(
            budget = mehrFood.budget.copy(id = 202L, startAt = aban.start),
            category = foodCat,
            spentAmount = 0L,
            progress = 0f
        )
        val abanFoodSeparateCardSeries = BudgetWithProgress(
            budget = Budget(
                id = 203L,
                categoryId = 6L,
                amount = 90_000L,
                period = BudgetPeriod.MONTHLY,
                startAt = aban.start,
                sourceId = 2L,
                seriesId = "ser_food_card2"
            ),
            category = foodCat,
            spentAmount = 0L,
            progress = 0f
        )
        budgetRepository.setBudgets(listOf(mehrFood, abanFood, abanFoodSeparateCardSeries))

        val vm = createViewModel()
        vm.onIntent(BudgetIntent.ShiftRange(Direction.PREVIOUS))
        runCurrent()
        assertEquals(listOf(201L), vm.state.value.monthlyBudgets.mapNotNull { it.budget.id })

        // Delete only Mehr period
        vm.onIntent(BudgetIntent.DeleteBudget(mehrFood))
        vm.onIntent(BudgetIntent.ConfirmDeleteBudget(deleteAllSeries = false))
        runCurrent()
        assertTrue(vm.state.value.monthlyBudgets.isEmpty())

        // Aban must still retain both 202L (same series) and 203L (different series, same category)
        vm.onIntent(BudgetIntent.ShiftRange(Direction.NEXT))
        runCurrent()
        assertEquals(setOf(202L, 203L), vm.state.value.monthlyBudgets.mapNotNull { it.budget.id }.toSet())

        // Delete entire series for 202L -> must remove 202L only and keep 203L intact
        vm.onIntent(BudgetIntent.DeleteBudget(abanFood))
        vm.onIntent(BudgetIntent.ConfirmDeleteBudget(deleteAllSeries = true))
        runCurrent()
        assertEquals(listOf(203L), vm.state.value.monthlyBudgets.mapNotNull { it.budget.id })
    }

    @Test
    fun cloneFromPreviousDeduplicatesSameCategoryLegacyBudgetsAndSkipsExistingTargetCategory() = runTest(dispatcher) {
        val aban = requireNotNull(DateFilterHelper.getRange(DateFilterType.THIS_MONTH))
        val mehr = DateFilterHelper.shiftDateRange(aban.start, aban.end, aban.filterType, Direction.PREVIOUS)
        val commuteCat = Category(id = 7L, name = "رفت و آمد", colorId = 2, iconId = 2, type = TransactionType.EXPENSE)
        val eduCat = Category(id = 8L, name = "آموزش", colorId = 3, iconId = 3, type = TransactionType.EXPENSE)

        // Previous month has two legacy duplicate budgets for the same category (commute) plus one for edu
        budgetRepository.setBudgets(
            listOf(
                BudgetWithProgress(
                    budget = Budget(id = 301L, categoryId = 7L, amount = 65_546L, period = BudgetPeriod.MONTHLY, startAt = mehr.start, seriesId = "ser_commute_1"),
                    category = commuteCat, spentAmount = 0L, progress = 0f
                ),
                BudgetWithProgress(
                    budget = Budget(id = 302L, categoryId = 7L, amount = 94_346L, period = BudgetPeriod.MONTHLY, startAt = mehr.start, seriesId = "ser_commute_2"),
                    category = commuteCat, spentAmount = 0L, progress = 0f
                ),
                BudgetWithProgress(
                    budget = Budget(id = 303L, categoryId = 8L, amount = 6_565_673L, period = BudgetPeriod.MONTHLY, startAt = mehr.start, seriesId = "ser_edu_1"),
                    category = eduCat, spentAmount = 0L, progress = 0f
                ),
                // Current month already has an education budget under a different seriesId
                BudgetWithProgress(
                    budget = Budget(id = 304L, categoryId = 8L, amount = 7_000_000L, period = BudgetPeriod.MONTHLY, startAt = aban.start, seriesId = "ser_edu_manual"),
                    category = eduCat, spentAmount = 0L, progress = 0f
                )
            )
        )

        val vm = createViewModel()
        runCurrent()

        vm.onIntent(BudgetIntent.CloneFromPrevious(BudgetPeriod.MONTHLY))
        runCurrent()

        // Only ONE commute candidate should be offered (edu skipped because target already has categoryId=8; duplicate 302 deduplicated)
        val candidates = vm.state.value.cloneCandidates
        assertEquals(1, candidates?.size)
        assertEquals(7L, candidates?.single()?.budget?.categoryId)

        vm.onIntent(BudgetIntent.ConfirmCloneBudgets)
        runCurrent()

        val monthlyCategoryIds = vm.state.value.monthlyBudgets.map { it.budget.categoryId }
        assertEquals(listOf(8L, 7L), monthlyCategoryIds)
    }

    private class InMemoryBudgetRepository : BudgetRepository {
        private val items = MutableStateFlow<List<BudgetWithProgress>>(emptyList())

        fun setBudgets(value: List<BudgetWithProgress>) {
            items.value = value
        }

        override fun observeBudgetsWithProgress(from: Long, to: Long): Flow<List<BudgetWithProgress>> =
            items.map { list -> list.filter { it.budget.startAt in from..to } }

        override suspend fun getBudgetWithProgressByCategory(categoryId: Long): BudgetWithProgress? =
            items.value.firstOrNull { it.budget.categoryId == categoryId }

        override suspend fun getBudgetWithProgressById(id: Long): BudgetWithProgress? =
            items.value.firstOrNull { it.budget.id == id }

        override suspend fun getBudgetByCategoryId(categoryId: Long): Budget? =
            items.value.firstOrNull { it.budget.categoryId == categoryId }?.budget

        override suspend fun addBudget(budget: Budget): Long {
            val nextId = (items.value.maxOfOrNull { it.budget.id ?: 0L } ?: 0L) + 1L
            items.value = items.value + BudgetWithProgress(
                budget = budget.copy(id = nextId, seriesId = budget.resolvedSeriesId()),
                category = null,
                spentAmount = 0L,
                progress = 0f
            )
            return nextId
        }

        override suspend fun updateBudget(budget: Budget): Int = 1

        override suspend fun deleteBudget(id: Long) {
            items.value = items.value.filterNot { it.budget.id == id }
        }

        override suspend fun deleteBudgetsBySeriesId(seriesId: String) {
            items.value = items.value.filterNot { it.budget.resolvedSeriesId() == seriesId }
        }

        override suspend fun getSpentAmountByCategory(categoryId: Long, from: Long, to: Long): Long = 0L

        override suspend fun hasAnyBudgets(): Boolean = items.value.isNotEmpty()
    }

    private class InMemoryPreferenceRepository : PreferenceRepository {
        private val strings = mutableMapOf<String, String>()
        private val booleans = mutableMapOf<String, Boolean>()
        private val ints = mutableMapOf<String, Int>()
        private val longs = mutableMapOf<String, Long>()
        private val flows = mutableMapOf<String, MutableStateFlow<String>>()

        override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue

        override fun putString(key: String, value: String) {
            strings[key] = value
            flows[key]?.value = value
        }

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
        override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
        override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue
        override fun putInt(key: String, value: Int) { ints[key] = value }
        override fun getLong(key: String, defaultValue: Long): Long = longs[key] ?: defaultValue
        override fun putLong(key: String, value: Long) { longs[key] = value }

        override fun getStringFlow(key: String, defaultValue: String): Flow<String> =
            flows.getOrPut(key) { MutableStateFlow(getString(key, defaultValue)) }

        override fun remove(key: String) {
            strings.remove(key)
            booleans.remove(key)
            ints.remove(key)
            longs.remove(key)
        }

        override fun clear() {
            strings.clear()
            booleans.clear()
            ints.clear()
            longs.clear()
            flows.clear()
        }
    }
}

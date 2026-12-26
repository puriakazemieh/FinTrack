package com.kazemieh.budget.ui.add

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.DuplicateBudgetException
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.AddBudgetUseCase
import com.kazemieh.domain.usecase.HasDuplicateBudgetUseCase
import com.kazemieh.domain.usecase.ObserveCategoriesUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedCategoriesUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedPersonsUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedSourcesUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedTagsUseCase
import com.kazemieh.domain.usecase.ObservePersonsUseCase
import com.kazemieh.domain.usecase.ObserveSourcesUseCase
import com.kazemieh.domain.usecase.ObserveTagsUseCase
import com.kazemieh.domain.usecase.UpdateBudgetUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddBudgetViewModelDuplicateTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var budgetRepo: FakeBudgetRepo
    private val viewModels = mutableListOf<AddBudgetViewModel>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        budgetRepo = FakeBudgetRepo()
    }

    @AfterTest
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        viewModels.clear()
        Dispatchers.resetMain()
    }

    private fun createVm(): AddBudgetViewModel {
        val txRepo = emptyTransactionRepo()
        return AddBudgetViewModel(
            analytics = NoOpAnalyticsService(),
            addBudgetUseCase = AddBudgetUseCase(budgetRepo),
            updateBudgetUseCase = UpdateBudgetUseCase(budgetRepo),
            hasDuplicateBudgetUseCase = HasDuplicateBudgetUseCase(budgetRepo),
            observeCategoriesUseCase = ObserveCategoriesUseCase(txRepo),
            observeTagsUseCase = ObserveTagsUseCase(txRepo),
            observeSourcesUseCase = ObserveSourcesUseCase(txRepo),
            observePersonsUseCase = ObservePersonsUseCase(txRepo),
            observeMostUsedCategoriesUseCase = ObserveMostUsedCategoriesUseCase(txRepo),
            observeMostUsedSourcesUseCase = ObserveMostUsedSourcesUseCase(txRepo),
            observeMostUsedTagsUseCase = ObserveMostUsedTagsUseCase(txRepo),
            observeMostUsedPersonsUseCase = ObserveMostUsedPersonsUseCase(txRepo)
        ).also { viewModels += it }
    }

    @Test
    fun duplicateCategoryBudgetShowsErrorAndDoesNotSave() = runTest(dispatcher) {
        val food = Category(id = 1L, name = "خوراک", type = TransactionType.EXPENSE, colorId = 1, iconId = 1)
        val commute = Category(id = 2L, name = "رفت و آمد", type = TransactionType.EXPENSE, colorId = 2, iconId = 2)

        val vm = createVm()
        val effects = mutableListOf<AddBudgetEffect>()
        val collectJob = launch { vm.effect.collect { effects += it } }

        vm.onIntent(AddBudgetIntent.InitialData(budget = null, category = null))
        vm.onIntent(AddBudgetIntent.SelectCategory(food))
        vm.onIntent(AddBudgetIntent.UpdateAmount("1500000"))
        vm.onIntent(AddBudgetIntent.SaveBudget)
        runCurrent()

        assertEquals(1, budgetRepo.saved.size)
        assertTrue(effects.last() is AddBudgetEffect.BudgetSaved)

        // Attempt creating a second budget for food in the same monthly period
        vm.onIntent(AddBudgetIntent.InitialData(budget = null, category = null))
        vm.onIntent(AddBudgetIntent.SelectCategory(food))
        vm.onIntent(AddBudgetIntent.UpdateAmount("2000000"))
        vm.onIntent(AddBudgetIntent.SaveBudget)
        runCurrent()

        assertEquals(1, budgetRepo.saved.size)
        assertNotNull(vm.state.value.errorMessage)
        assertTrue(effects.last() is AddBudgetEffect.ShowError)

        // Switching to a different category clears the error and saves cleanly
        vm.onIntent(AddBudgetIntent.SelectCategory(commute))
        assertNull(vm.state.value.errorMessage)
        vm.onIntent(AddBudgetIntent.SaveBudget)
        runCurrent()

        assertEquals(2, budgetRepo.saved.size)
        assertTrue(effects.last() is AddBudgetEffect.BudgetSaved)
        collectJob.cancel()
    }

    private class FakeBudgetRepo : BudgetRepository {
        val saved = mutableListOf<Budget>()

        override fun observeBudgetsWithProgress(from: Long, to: Long): Flow<List<BudgetWithProgress>> = emptyFlow()
        override suspend fun getBudgetWithProgressByCategory(categoryId: Long): BudgetWithProgress? = null
        override suspend fun getBudgetByCategoryId(categoryId: Long): Budget? = saved.firstOrNull { it.categoryId == categoryId }

        override suspend fun hasDuplicateBudget(
            categoryId: Long,
            period: BudgetPeriod,
            startAt: Long,
            excludeId: Long?
        ): Boolean {
            val tz = TimeZone.currentSystemDefault()
            val targetStart = budgetPeriodRange(startAt, period, tz).first
            return saved.any { existing ->
                existing.id != excludeId &&
                    existing.categoryId == categoryId &&
                    existing.period == period &&
                    budgetPeriodRange(existing.startAt, period, tz).first == targetStart
            }
        }

        override suspend fun addBudget(budget: Budget): Long {
            if (hasDuplicateBudget(budget.categoryId, budget.period, budget.startAt, null)) {
                throw DuplicateBudgetException()
            }
            val id = (saved.maxOfOrNull { it.id ?: 0L } ?: 0L) + 1L
            saved += budget.copy(id = id)
            return id
        }

        override suspend fun updateBudget(budget: Budget): Int {
            if (hasDuplicateBudget(budget.categoryId, budget.period, budget.startAt, budget.id)) {
                throw DuplicateBudgetException()
            }
            val idx = saved.indexOfFirst { it.id == budget.id }
            if (idx >= 0) saved[idx] = budget
            return if (idx >= 0) 1 else 0
        }

        override suspend fun deleteBudget(id: Long) { saved.removeAll { it.id == id } }
        override suspend fun getSpentAmountByCategory(categoryId: Long, from: Long, to: Long): Long = 0L
        override suspend fun hasAnyBudgets(): Boolean = saved.isNotEmpty()
    }

    private fun emptyTransactionRepo(): TransactionRepository =
        java.lang.reflect.Proxy.newProxyInstance(
            TransactionRepository::class.java.classLoader,
            arrayOf(TransactionRepository::class.java),
            java.lang.reflect.InvocationHandler { _, method, _ ->
                when (method.returnType) {
                    Flow::class.java -> flowOf(emptyList<Any>())
                    Boolean::class.java -> false
                    Int::class.java -> 0
                    Long::class.java -> 0L
                    List::class.java -> emptyList<Any>()
                    else -> null
                }
            }
        ) as TransactionRepository
}

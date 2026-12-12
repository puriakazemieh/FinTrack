package com.kazemieh.category.ui.add

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Category
import com.kazemieh.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.flowOf
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.usecase.ObserveCategoriesUseCase
import com.kazemieh.domain.usecase.AddCategoryUseCase
import com.kazemieh.domain.usecase.UpdateCategoryUseCase
import java.lang.reflect.Proxy
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CategorySaveIdentityTest {
    private val dispatcher = StandardTestDispatcher()
    private val saved = mutableListOf<Category>()
    private var updateResult = 1
    private var insertResult = 91L
    private lateinit var vm: AddCategoryViewModel

    @BeforeTest fun setup() {
        Dispatchers.setMain(dispatcher)
        val repository = Proxy.newProxyInstance(TransactionRepository::class.java.classLoader,
            arrayOf(TransactionRepository::class.java)) { _, method, args ->
            when (method.name) {
                "observeCategories" -> flowOf(emptyList<Category>())
                "updateCategory" -> { saved += args[0] as Category; updateResult }
                "addCategory" -> { saved += args[0] as Category; insertResult }
                else -> error("Unexpected repository call: $method")
            }
        } as TransactionRepository
        vm = AddCategoryViewModel(NoOpAnalyticsService(), AddCategoryUseCase(repository), UpdateCategoryUseCase(repository), ObserveCategoriesUseCase(repository))
    }

    @AfterTest fun cleanup() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }


    @Test fun editReportsOriginalIdentityInsteadOfAffectedRowCount() = runTest(dispatcher) {
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddCategoryIntent.StartEdit(Category(id = 17, name = "Edited", position = 7, colorId = 1, iconId = 1)))
        vm.onIntent(AddCategoryIntent.Save)
        advanceUntilIdle()
        assertEquals(17L, (result.await() as AddCategoryEffect.SavedCategory).category.id)
        assertEquals(7, saved.single().position)
    }

    @Test fun zeroUpdatedRowsKeepDraftAndDoNotReportSuccess() = runTest(dispatcher) {
        updateResult = 0
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddCategoryIntent.StartEdit(Category(id = 17, name = "Keep draft", colorId = 1, iconId = 1)))
        vm.onIntent(AddCategoryIntent.Save)
        advanceUntilIdle()
        assertFalse(result.isCompleted)
        assertNotNull(vm.state.value.saveError)
        assertEquals(AddCategoryMode.Edit(17), vm.state.value.mode)
        assertEquals("Keep draft", vm.state.value.draft.name)
        vm.onIntent(AddCategoryIntent.UpdateName("Retry draft"))
        assertNull(vm.state.value.saveError)
    }

    @Test fun insertReportsGeneratedIdentity() = runTest(dispatcher) {
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddCategoryIntent.StartAdd(TransactionType.EXPENSE))
        vm.onIntent(AddCategoryIntent.UpdateName("New"))
        vm.onIntent(AddCategoryIntent.Save)
        advanceUntilIdle()
        assertEquals(91L, (result.await() as AddCategoryEffect.SavedCategory).category.id)
    }

    @Test fun zeroInsertIdentityKeepsDraftAndDoesNotReportSuccess() = runTest(dispatcher) {
        insertResult = 0
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddCategoryIntent.StartAdd(TransactionType.EXPENSE))
        vm.onIntent(AddCategoryIntent.UpdateName("Keep draft"))
        vm.onIntent(AddCategoryIntent.Save)
        advanceUntilIdle()
        assertFalse(result.isCompleted)
        assertNotNull(vm.state.value.saveError)
        assertEquals("Keep draft", vm.state.value.draft.name)
        vm.onIntent(AddCategoryIntent.UpdateName("Retry draft"))
        assertNull(vm.state.value.saveError)
    }
}

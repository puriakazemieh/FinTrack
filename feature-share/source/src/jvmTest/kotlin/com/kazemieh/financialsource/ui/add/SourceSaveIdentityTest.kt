package com.kazemieh.financialsource.ui.add

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Source
import com.kazemieh.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.flowOf
import com.kazemieh.domain.usecase.ObserveSourceUseCase
import com.kazemieh.domain.usecase.SourceUseCases
import com.kazemieh.domain.usecase.AddSourceUseCase
import com.kazemieh.domain.usecase.UpdateSourceUseCase
import java.lang.reflect.Proxy
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SourceSaveIdentityTest {
    private val dispatcher = StandardTestDispatcher()
    private val saved = mutableListOf<Source>()
    private var updateResult = 1
    private var insertResult = 91L
    private lateinit var vm: AddSourceViewModel

    @BeforeTest fun setup() {
        Dispatchers.setMain(dispatcher)
        val repository = Proxy.newProxyInstance(TransactionRepository::class.java.classLoader,
            arrayOf(TransactionRepository::class.java)) { _, method, args ->
            when (method.name) {
                "observeSource" -> flowOf(null)
                "updateSource" -> { saved += args[0] as Source; updateResult }
                "addSource" -> { saved += args[0] as Source; insertResult }
                else -> error("Unexpected repository call: $method")
            }
        } as TransactionRepository
        vm = AddSourceViewModel(NoOpAnalyticsService(), SourceUseCases(UpdateSourceUseCase(repository), AddSourceUseCase(repository), ObserveSourceUseCase(repository)))
    }

    @AfterTest fun cleanup() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }


    @Test fun editReportsOriginalIdentityInsteadOfAffectedRowCount() = runTest(dispatcher) {
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddSourceIntent.StartEdit(Source(id = 17, name = "Edited", position = 7, colorId = 1, iconId = 1)))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertEquals(17L, (result.await() as AddSourceEffect.SavedSource).source.id)
        assertEquals(7, saved.single().position)
    }

    @Test fun zeroUpdatedRowsKeepDraftAndDoNotReportSuccess() = runTest(dispatcher) {
        updateResult = 0
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddSourceIntent.StartEdit(Source(id = 17, name = "Keep draft", colorId = 1, iconId = 1)))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertFalse(result.isCompleted)
        assertNotNull(vm.state.value.saveError)
        assertEquals(AddSourceMode.Edit(17), vm.state.value.mode)
        assertEquals("Keep draft", vm.state.value.draft.name)
        vm.onIntent(AddSourceIntent.UpdateName("Retry draft"))
        assertNull(vm.state.value.saveError)
    }

    @Test fun insertReportsGeneratedIdentity() = runTest(dispatcher) {
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddSourceIntent.StartAdd("IRT"))
        vm.onIntent(AddSourceIntent.UpdateName("New"))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertEquals(91L, (result.await() as AddSourceEffect.SavedSource).source.id)
    }

    @Test fun zeroInsertIdentityKeepsDraftAndDoesNotReportSuccess() = runTest(dispatcher) {
        insertResult = 0
        val result = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { vm.effect.first() }
        vm.onIntent(AddSourceIntent.StartAdd("IRT"))
        vm.onIntent(AddSourceIntent.UpdateName("Keep draft"))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertFalse(result.isCompleted)
        assertNotNull(vm.state.value.saveError)
        assertEquals("Keep draft", vm.state.value.draft.name)
        vm.onIntent(AddSourceIntent.UpdateName("Retry draft"))
        assertNull(vm.state.value.saveError)
    }
}

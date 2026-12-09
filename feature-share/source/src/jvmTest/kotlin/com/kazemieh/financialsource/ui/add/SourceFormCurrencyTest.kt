package com.kazemieh.financialsource.ui.add

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Source
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.AddSourceUseCase
import com.kazemieh.domain.usecase.ObserveSourceUseCase
import com.kazemieh.domain.usecase.SourceUseCases
import com.kazemieh.domain.usecase.UpdateSourceUseCase
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SourceFormCurrencyTest {
    private val dispatcher = StandardTestDispatcher()
    private val writes = mutableListOf<Source>()
    private var existing: Source? = null
    private lateinit var vm: AddSourceViewModel

    @BeforeTest fun setup() {
        Dispatchers.setMain(dispatcher)
        val repo = Proxy.newProxyInstance(TransactionRepository::class.java.classLoader,
            arrayOf(TransactionRepository::class.java)) { _, method, args ->
            when (method.name) {
                "addSource" -> { writes += args[0] as Source; 99L }
                "updateSource" -> { writes += args[0] as Source; 1 }
                "observeSource" -> flowOf(existing)
                else -> error("Unexpected repository call: $method")
            }
        } as TransactionRepository
        vm = AddSourceViewModel(NoOpAnalyticsService(),
            SourceUseCases(UpdateSourceUseCase(repo), AddSourceUseCase(repo), ObserveSourceUseCase(repo)))
    }

    @AfterTest fun cleanup() { vm.viewModelScope.cancel(); Dispatchers.resetMain() }

    @Test fun newUsdBalanceIsPersistedInTheDisplayedCurrency() = runTest(dispatcher) {
        vm.onIntent(AddSourceIntent.StartAdd("USD"))
        vm.onIntent(AddSourceIntent.UpdateName("USD cash"))
        vm.onIntent(AddSourceIntent.UpdateBalance(50))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertEquals("USD", writes.single().currencyCode)
        assertEquals(50L, writes.single().balance)
    }

    @Test fun anotherSelectedCurrencyDoesNotFallBackToToman() = runTest(dispatcher) {
        vm.onIntent(AddSourceIntent.StartAdd("EUR"))
        vm.onIntent(AddSourceIntent.UpdateName("Euro account"))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertEquals("EUR", writes.single().currencyCode)
    }

    @Test fun editingKeepsRecordCurrencyInDraftAndPersistence() = runTest(dispatcher) {
        existing = Source(id = 17, name = "USD account", balance = 50, currencyCode = "USD", position = 8, isDefault = true, colorId = 1, iconId = 1)
        vm.onIntent(AddSourceIntent.StartEdit(existing!!))
        advanceUntilIdle()
        assertEquals("USD", vm.state.value.draft.currencyCode)
        vm.onIntent(AddSourceIntent.UpdateName("Renamed USD"))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertEquals("USD", writes.single().currencyCode)
        assertEquals(17L, writes.single().id)
        assertEquals(8, writes.single().position)
        assertTrue(writes.single().isDefault)
    }

    @Test fun addingAfterEditUsesNewSelectionAndClearsOldIdentity() = runTest(dispatcher) {
        existing = Source(id = 17, name = "USD account", balance = 50, currencyCode = "USD", colorId = 1, iconId = 1)
        vm.onIntent(AddSourceIntent.StartEdit(existing!!))
        advanceUntilIdle()
        vm.onIntent(AddSourceIntent.StartAdd("IRT"))
        assertEquals("IRT", vm.state.value.draft.currencyCode)
        assertEquals("", vm.state.value.draft.name)
        vm.onIntent(AddSourceIntent.UpdateName("Toman account"))
        vm.onIntent(AddSourceIntent.Save)
        advanceUntilIdle()
        assertEquals("IRT", writes.single().currencyCode)
        assertNull(writes.single().id)
    }
}

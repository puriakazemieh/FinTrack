package com.kazemieh.debt.ui.list

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtSettlementResult
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.DebtWithRelations
import com.kazemieh.common.model.FixedExpensePostingRequest
import com.kazemieh.common.model.InstallmentPaymentRequest
import com.kazemieh.common.model.Page
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.model.CategorySum
import com.kazemieh.domain.repository.DebtRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.AddDebtUseCase
import com.kazemieh.domain.usecase.DebtUseCaseGroup
import com.kazemieh.domain.usecase.DeleteDebtUseCase
import com.kazemieh.domain.usecase.GetDebtByIdUseCase
import com.kazemieh.domain.usecase.GetDebtWithRelationsUseCase
import com.kazemieh.domain.usecase.GetPersonByIdUseCase
import com.kazemieh.domain.usecase.GetSourceByIdUseCase
import com.kazemieh.domain.usecase.ObserveDebtsByPersonUseCase
import com.kazemieh.domain.usecase.ObserveDebtsUseCase
import com.kazemieh.domain.usecase.SettleDebtUseCase
import com.kazemieh.domain.usecase.UpdateDebtUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DebtViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var debtRepository: InMemoryDebtRepository
    private lateinit var transactionRepository: RecordingTransactionRepository
    private val viewModels = mutableListOf<DebtViewModel>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        debtRepository = InMemoryDebtRepository()
        transactionRepository = RecordingTransactionRepository(debtRepository)
    }

    @AfterTest
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        viewModels.clear()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DebtViewModel {
        val noOpScheduler = object : com.kazemieh.domain.notification.NotificationScheduler {
            override fun scheduleReminder(
                id: String,
                title: String,
                message: String,
                scheduledTime: kotlinx.datetime.LocalDateTime,
                channelId: String,
                extraId: Long?
            ) = Unit

            override fun cancelReminder(id: String) = Unit
        }
        val group = DebtUseCaseGroup(
            addDebtUseCase = AddDebtUseCase(debtRepository, noOpScheduler),
            observeDebtsUseCase = ObserveDebtsUseCase(debtRepository),
            observeDebtsByPersonUseCase = ObserveDebtsByPersonUseCase(debtRepository),
            settleDebtUseCase = SettleDebtUseCase(debtRepository, transactionRepository, noOpScheduler),
            deleteDebtUseCase = DeleteDebtUseCase(debtRepository, noOpScheduler),
            updateDebtUseCase = UpdateDebtUseCase(debtRepository, noOpScheduler),
            getDebtByIdUseCase = GetDebtByIdUseCase(debtRepository),
            getDebtWithRelationsUseCase = GetDebtWithRelationsUseCase(debtRepository),
            getPersonByIdUseCase = GetPersonByIdUseCase(transactionRepository),
            getSourceByIdUseCase = GetSourceByIdUseCase(transactionRepository)
        )
        return DebtViewModel(NoOpAnalyticsService(), group).also { viewModels += it }
    }

    @Test
    fun switchDisabledUntilSourceWasMissingNowAlwaysEnabledAndValidatesFields() = runTest(dispatcher) {
        val noSourceDebt = DebtWithRelations(
            debt = Debt(id = 1L, personId = 1L, amount = 50_000L, sourceId = null, categoryId = null, type = DebtType.OWED_BY_ME),
            person = Person(id = 1L, name = "رضا"),
            category = null,
            source = null
        )
        debtRepository.setDebts(listOf(noSourceDebt))
        val vm = createViewModel()
        vm.onIntent(DebtIntent.ObserveAllDebts)
        runCurrent()

        vm.onIntent(DebtIntent.OpenSettlementSheet(noSourceDebt))
        val initialSheet = assertNotNull(vm.state.value.settlementSheet)
        assertFalse(initialSheet.postAsTransaction)
        assertNull(initialSheet.selectedSource)
        assertNull(initialSheet.selectedCategory)

        // Toggle switch ON even without pre-existing source, and try Confirm with missing fields.
        vm.onIntent(DebtIntent.UpdateSettlementPostAsTransaction(true))
        vm.onIntent(DebtIntent.ConfirmSettlement("Pay"))
        runCurrent()

        val errorSheet = assertNotNull(vm.state.value.settlementSheet)
        assertNotNull(errorSheet.sourceError)
        assertNotNull(errorSheet.categoryError)
        assertEquals(0, transactionRepository.calls.size)
        assertFalse(debtRepository.getDebtById(1L)!!.isSettled)

        // Picking source clears only sourceError; categoryError persists until category selected.
        val src = Source(id = 10L, name = "کارت", balance = 200_000L, currencyCode = "IRT", colorId = 0, iconId = 0)
        vm.onIntent(DebtIntent.SelectSettlementSource(src))
        assertNull(vm.state.value.settlementSheet?.sourceError)
        assertNotNull(vm.state.value.settlementSheet?.categoryError)

        val cat = Category(id = 20L, name = "تسویه", colorId = 0, iconId = 0, type = TransactionType.EXPENSE)
        vm.onIntent(DebtIntent.SelectSettlementCategory(cat))
        assertNull(vm.state.value.settlementSheet?.categoryError)

        vm.onIntent(DebtIntent.ConfirmSettlement("تسویه بدهی رضا"))
        advanceUntilIdle()

        assertNull(vm.state.value.settlementSheet)
        assertTrue(debtRepository.getDebtById(1L)!!.isSettled)
        assertEquals(1, transactionRepository.calls.size)
        assertEquals(10L, transactionRepository.calls.single().sourceId)
        assertEquals(20L, transactionRepository.calls.single().categoryId)
    }

    @Test
    fun preExistingSourceAndCategoryCanBeChangedRightInsideSheet() = runTest(dispatcher) {
        val oldSrc = Source(id = 1L, name = "قدیمی", balance = 100_000L, currencyCode = "IRT", colorId = 0, iconId = 0)
        val newSrc = Source(id = 2L, name = "جدید", balance = 500_000L, currencyCode = "IRT", colorId = 0, iconId = 0)
        val oldCat = Category(id = 3L, name = "دسته قدیم", colorId = 0, iconId = 0, type = TransactionType.INCOME)
        val newCat = Category(id = 4L, name = "دسته جدید", colorId = 0, iconId = 0, type = TransactionType.INCOME)
        val credit = DebtWithRelations(
            debt = Debt(id = 2L, personId = 2L, amount = 80_000L, sourceId = 1L, categoryId = 3L, type = DebtType.OWED_TO_ME),
            person = Person(id = 2L, name = "مریم"),
            category = oldCat,
            source = oldSrc
        )
        debtRepository.setDebts(listOf(credit))
        val vm = createViewModel()
        vm.onIntent(DebtIntent.OpenSettlementSheet(credit))
        vm.onIntent(DebtIntent.UpdateSettlementPostAsTransaction(true))
        assertEquals(oldSrc, vm.state.value.settlementSheet?.selectedSource)
        assertEquals(oldCat, vm.state.value.settlementSheet?.selectedCategory)

        vm.onIntent(DebtIntent.SelectSettlementSource(newSrc))
        vm.onIntent(DebtIntent.SelectSettlementCategory(newCat))
        vm.onIntent(DebtIntent.ConfirmSettlement("وصول طلب"))
        advanceUntilIdle()

        assertNull(vm.state.value.settlementSheet)
        assertTrue(debtRepository.getDebtById(2L)!!.isSettled)
        val recorded = transactionRepository.calls.single()
        assertEquals(2L, recorded.sourceId)
        assertEquals(4L, recorded.categoryId)
        assertTrue(recorded.postAsTransaction)
    }

    @Test
    fun dismissAndSwitchOffBehaveCleanlyAndDoubleTapSubmitsOnce() = runTest(dispatcher) {
        val src = Source(id = 1L, name = "کارت", balance = 100_000L, currencyCode = "IRT", colorId = 0, iconId = 0)
        val cat = Category(id = 3L, name = "بدهی", colorId = 0, iconId = 0, type = TransactionType.EXPENSE)
        val debt = DebtWithRelations(
            debt = Debt(id = 5L, personId = 1L, amount = 40_000L, sourceId = 1L, categoryId = 3L, type = DebtType.OWED_BY_ME),
            person = Person(id = 1L, name = "سارا"),
            category = cat,
            source = src
        )
        debtRepository.setDebts(listOf(debt))
        val vm = createViewModel()

        // Open and cancel -> nothing changes
        vm.onIntent(DebtIntent.OpenSettlementSheet(debt))
        vm.onIntent(DebtIntent.UpdateSettlementPostAsTransaction(true))
        vm.onIntent(DebtIntent.DismissSettlementSheet)
        assertNull(vm.state.value.settlementSheet)
        assertFalse(debtRepository.getDebtById(5L)!!.isSettled)
        assertEquals(0, transactionRepository.calls.size)

        // Hold first confirm in flight -> second tap ignored
        val gate = CompletableDeferred<Unit>()
        transactionRepository.gate = gate
        vm.onIntent(DebtIntent.OpenSettlementSheet(debt))
        vm.onIntent(DebtIntent.ConfirmSettlement("تسویه بدون تراکنش"))
        vm.onIntent(DebtIntent.ConfirmSettlement("تکرار"))
        assertTrue(vm.state.value.settlementSheet?.isSubmitting == true)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, transactionRepository.calls.size)
        assertFalse(transactionRepository.calls.single().postAsTransaction)
        assertTrue(debtRepository.getDebtById(5L)!!.isSettled)
    }

    private class InMemoryDebtRepository : DebtRepository {
        private val items = MutableStateFlow<List<DebtWithRelations>>(emptyList())

        fun setDebts(list: List<DebtWithRelations>) {
            items.value = list
        }

        override fun observeAllDebts(): Flow<List<DebtWithRelations>> = items
        override fun observeDebtsByPerson(personId: Long): Flow<List<DebtWithRelations>> =
            items.map { list -> list.filter { it.person.id == personId } }

        override suspend fun getDebtById(id: Long): Debt? = items.value.firstOrNull { it.debt.id == id }?.debt

        override suspend fun insertDebt(debt: Debt, tagIds: List<Long>): Long = debt.id
        override suspend fun updateDebt(debt: Debt, tagIds: List<Long>): Int = 1
        override suspend fun deleteDebt(id: Long) {
            items.value = items.value.filterNot { it.debt.id == id }
        }

        override suspend fun settleDebt(id: Long) {
            items.value = items.value.map {
                if (it.debt.id == id) it.copy(debt = it.debt.copy(isSettled = true)) else it
            }
        }
    }

    private data class RecordedCall(
        val debtId: Long,
        val postAsTransaction: Boolean,
        val sourceId: Long?,
        val categoryId: Long?,
        val description: String
    )

    private class RecordingTransactionRepository(
        private val debtRepo: InMemoryDebtRepository
    ) : TransactionRepository {
        override fun observeGroupBills() = kotlinx.coroutines.flow.flowOf(emptyList<com.kazemieh.common.model.GroupBill>())
        override suspend fun saveGroupBill(bill: com.kazemieh.common.model.GroupBill) = error("Unexpected bill")
        override suspend fun settleGroupShare(id: Long, member: Int) = error("Unexpected settlement")
        val calls = mutableListOf<RecordedCall>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun settleDebtAtomically(
            debtId: Long,
            postAsTransaction: Boolean,
            sourceId: Long?,
            categoryId: Long?,
            description: String,
            timeStamp: Long,
            settlementAmount: Long?,
            expectedDebt: com.kazemieh.common.model.Debt?
            ): DebtSettlementResult {
            gate?.await()
            calls += RecordedCall(debtId, postAsTransaction, sourceId, categoryId, description)
            debtRepo.settleDebt(debtId)
            return DebtSettlementResult.Settled(transactionId = if (postAsTransaction) 1L else null)
        }

        override suspend fun completeInstallmentPayment(request: InstallmentPaymentRequest, transaction: Transaction?): Boolean = false
        override suspend fun addFixedExpenseTransactionWithBalance(request: FixedExpensePostingRequest, transaction: Transaction): Long = 0L
        override suspend fun addSmsTransactionWithBalance(smsDraftId: Long, transaction: Transaction, tagIds: List<Long>, personIds: List<Long>, balanceDeltas: Map<Long, Long>): Long = 0L
        override suspend fun addTransactionWithBalance(transaction: Transaction, tagIds: List<Long>, personIds: List<Long>, balanceDeltas: Map<Long, Long>): Long = 0L
        override suspend fun updateTransactionWithBalance(transaction: Transaction, tagIds: List<Long>, personIds: List<Long>, balanceDeltas: Map<Long, Long>): Long = 0L
        override suspend fun deleteTransactionsWithBalance(ids: Set<Long>) = error("Unexpected bulk delete")

        override suspend fun deleteTransactionWithBalance(transaction: Transaction, balanceDeltas: Map<Long, Long>) = Unit
        override fun observeTransactions(transactionFilterParams: TransactionFilterParams, request: PageRequest): Flow<Page<TransactionWithRelations>> = emptyFlow()
        override suspend fun addCategory(category: Category): Long = 0L
        override suspend fun setDefaultCategory(id: Long): Boolean = false
        override suspend fun updateCategory(category: Category): Int = 0
        override suspend fun deleteCategory(category: Category, moveCategory: Category?) = Unit
        override fun observeExpenseCategoryTotals(from: Long, until: Long) =
            emptyFlow<List<com.kazemieh.common.model.ExpenseCategoryTotal>>()

        override fun observeCategorySums(transactionFilterParams: TransactionFilterParams): Flow<List<CategorySum>> = emptyFlow()
        override fun observeCategories(type: TransactionType?, parentId: Long?): Flow<List<Category>> = emptyFlow()
        override fun observeCategoriesFlat(type: TransactionType?): Flow<List<Category>> = emptyFlow()
        override suspend fun getCategoryById(id: Long): Category? = null
        override suspend fun getDefaultCategory(type: TransactionType): Category = error("unused")
        override suspend fun getTransferCategory(): Category = error("unused")
        override suspend fun addTag(tag: Tag): Long = 0L
        override suspend fun updateTag(tag: Tag): Int = 0
        override suspend fun deleteTag(from: Tag, to: Tag?) = Unit
        override fun observeTags(): Flow<List<Tag>> = emptyFlow()
        override suspend fun getTagById(id: Long): Tag? = null
        override suspend fun addPerson(person: Person): Long = 0L
        override suspend fun updatePerson(person: Person): Int = 0
        override suspend fun deletePerson(from: Person, to: Person?) = Unit
        override fun observePersons(): Flow<List<Person>> = emptyFlow()
        override suspend fun getPersonById(id: Long): Person? = null
        override suspend fun addSource(source: Source): Long = 0L
        override suspend fun setDefaultSource(id: Long): Boolean = false
        override suspend fun updateSource(source: Source): Int = 0
        override suspend fun deleteSource(from: Source, to: Source?) = Unit
        override fun observeSources(): Flow<List<Source>> = emptyFlow()
        override fun observeSource(sourceId: Long): Flow<Source?> = emptyFlow()
        override suspend fun getSourceById(id: Long): Source? = null
        override suspend fun getSourceByIdentifier(identifier: String): Source? = null
        override suspend fun getDefaultSource(): Source? = null
        override fun observeMostUsedCategories(type: TransactionType?, limit: Long): Flow<List<Category>> = emptyFlow()
        override fun observeMostUsedSources(limit: Long): Flow<List<Source>> = emptyFlow()
        override fun observeMostUsedTags(limit: Long): Flow<List<Tag>> = emptyFlow()
        override fun observeMostUsedPersons(limit: Long): Flow<List<Person>> = emptyFlow()
        override fun searchCategories(query: String): Flow<List<Category>> = emptyFlow()
        override fun searchSources(query: String): Flow<List<Source>> = emptyFlow()
        override fun searchPersons(query: String): Flow<List<Person>> = emptyFlow()
        override fun searchTags(query: String): Flow<List<Tag>> = emptyFlow()
        override fun getRecentSearches(): Flow<List<String>> = emptyFlow()
        override suspend fun saveRecentSearch(query: String) = Unit
        override suspend fun deleteRecentSearch(query: String) = Unit
        override suspend fun updateCategoryPositions(positions: Map<Long, Int>) = Unit
        override suspend fun updateSourcePositions(positions: Map<Long, Int>) = Unit
        override suspend fun updateTagPositions(positions: Map<Long, Int>) = Unit
        override suspend fun updatePersonPositions(positions: Map<Long, Int>) = Unit
        override suspend fun getTransactionAmountRange(): Pair<Long, Long> = 0L to 0L
        override suspend fun getTransactionCount(): Long = 0L
        override suspend fun getAllTransactions(): List<Transaction> = emptyList()
    }
}

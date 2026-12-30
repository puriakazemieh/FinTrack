package com.kazemieh.transaction.ui.add

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.ImageStorage
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.SmsDraft
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.AchievementRepository
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.domain.repository.GoalRepository
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.domain.repository.SmsDraftRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.AddTransactionUseCase
import com.kazemieh.domain.usecase.CheckAchievementsUseCase
import com.kazemieh.domain.usecase.ClearPreferencesUseCase
import com.kazemieh.domain.usecase.DeleteTransactionUseCase
import com.kazemieh.domain.usecase.GetBooleanPreferenceUseCase
import com.kazemieh.domain.usecase.GetCategoryUseCase
import com.kazemieh.domain.usecase.GetDefaultCategoryUseCase
import com.kazemieh.domain.usecase.GetDefaultFinancialSourceUseCase
import com.kazemieh.domain.usecase.GetSourceByIdentifierUseCase
import com.kazemieh.domain.usecase.GetStringFlowUseCase
import com.kazemieh.domain.usecase.GetStringPreferenceUseCase
import com.kazemieh.domain.usecase.GetTransactionAmountRangeUseCase
import com.kazemieh.domain.usecase.GetTransferCategoryUseCase
import com.kazemieh.domain.usecase.ObserveCategoriesUseCase
import com.kazemieh.domain.usecase.ObserveCategorySumsUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedCategoriesUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedPersonsUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedSourcesUseCase
import com.kazemieh.domain.usecase.ObserveMostUsedTagsUseCase
import com.kazemieh.domain.usecase.ObservePersonsUseCase
import com.kazemieh.domain.usecase.ObserveSourceUseCase
import com.kazemieh.domain.usecase.ObserveSourcesUseCase
import com.kazemieh.domain.usecase.ObserveTagsUseCase
import com.kazemieh.domain.usecase.ObserveTransactionsUseCase
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.domain.usecase.SetBooleanPreferenceUseCase
import com.kazemieh.domain.usecase.SetStringPreferenceUseCase
import com.kazemieh.domain.usecase.TransactionUseCaseGroup
import com.kazemieh.domain.usecase.UpdateStreakUseCase
import com.kazemieh.domain.usecase.UpdateTransactionUseCase
import com.kazemieh.domain.usecase.UpdateXPUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.lang.reflect.Proxy
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModelRegressionTest {
    private val dispatcher = StandardTestDispatcher()
    private val source = Source(id = 1L, name = "Card", balance = 500_000L, colorId = 0, iconId = 0)
    private val category = Category(id = 1L, name = "Food", type = TransactionType.EXPENSE, colorId = 0, iconId = 0)

    private var deleteCalls = 0
    private var addCalls = 0
    private var lastAddedTransaction: Transaction? = null
    private var lastBalanceDeltas: Map<Long, Long> = emptyMap()
    private var deleteGate: CompletableDeferred<Unit>? = null
    private var addGate: CompletableDeferred<Unit>? = null
    private var photoLoadGate: CompletableDeferred<ByteArray>? = null
    private var shouldThrowOnDelete = false
    private var shouldThrowOnUpdate = false
    private var shouldThrowOnPhotoSave = false
    private var shouldThrowOnPhotoDelete = false
    private var updateCalls = 0
    private var lastUpdatedTransaction: Transaction? = null
    private val savedPhotos = mutableListOf<String>()
    private val deletedPhotos = mutableListOf<String>()

    private lateinit var vm: AddTransactionViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(dispatcher)
        deleteCalls = 0
        addCalls = 0
        lastAddedTransaction = null
        lastBalanceDeltas = emptyMap()
        deleteGate = null
        addGate = null
        photoLoadGate = null
        shouldThrowOnDelete = false
        shouldThrowOnUpdate = false
        shouldThrowOnPhotoSave = false
        shouldThrowOnPhotoDelete = false
        updateCalls = 0
        lastUpdatedTransaction = null
        savedPhotos.clear()
        deletedPhotos.clear()

        val fallbackTx = proxy<TransactionRepository> { name, args ->
            when (name) {
                "observeMostUsedCategories", "observeMostUsedSources", "observeMostUsedTags", "observeMostUsedPersons" -> flowOf(emptyList<Any>())
                "observeSources" -> flowOf(listOf(source))
                "getDefaultSource" -> source
                "getDefaultCategory" -> category.copy(type = args.first() as TransactionType)
                "getTransferCategory" -> Category(id = 15L, name = "Transfer", type = TransactionType.TRANSFER, colorId = 0, iconId = 0)
                "getTransactionCount" -> 1L
                else -> error("Unexpected repo call: $name")
            }
        }
        val transactions = object : TransactionRepository by fallbackTx {
            override suspend fun addTransactionWithBalance(
                transaction: Transaction,
                tagIds: List<Long>,
                personIds: List<Long>,
                balanceDeltas: Map<Long, Long>
            ): Long {
                addCalls++
                lastAddedTransaction = transaction
                lastBalanceDeltas = balanceDeltas
                addGate?.await()
                return 10L
            }

            override suspend fun updateTransactionWithBalance(
                transaction: Transaction,
                tagIds: List<Long>,
                personIds: List<Long>,
                balanceDeltas: Map<Long, Long>
            ): Long {
                if (shouldThrowOnUpdate) error("Simulated DB failure on update")
                updateCalls++
                lastUpdatedTransaction = transaction
                return 10L
            }

            override suspend fun deleteTransactionWithBalance(
                transaction: Transaction,
                balanceDeltas: Map<Long, Long>
            ) {
                deleteCalls++
                deleteGate?.await()
                if (shouldThrowOnDelete) error("Simulated DB failure on delete")
            }
        }
        val achievements = proxy<AchievementRepository> { name, _ ->
            when {
                name.startsWith("get") || name.startsWith("observe") -> null
                else -> Unit
            }
        }
        val budgets = proxy<BudgetRepository> { name, _ ->
            when (name) {
                "getMatchingBudgetsWithProgress" -> emptyList<Any>()
                else -> Unit
            }
        }
        val xp = UpdateXPUseCase(achievements)
        val group = TransactionUseCaseGroup(
            AddTransactionUseCase(
                transactions, budgets, proxy<NotificationManager>(),
                UpdateStreakUseCase(achievements),
                CheckAchievementsUseCase(achievements, transactions, budgets, xp), xp
            ),
            GetDefaultCategoryUseCase(transactions), GetTransferCategoryUseCase(transactions),
            GetDefaultFinancialSourceUseCase(transactions), DeleteTransactionUseCase(transactions),
            UpdateTransactionUseCase(transactions), ObserveTransactionsUseCase(transactions),
            ObserveCategorySumsUseCase(transactions), ObserveSourcesUseCase(transactions),
            ObserveMostUsedCategoriesUseCase(transactions), ObserveMostUsedSourcesUseCase(transactions),
            ObserveMostUsedTagsUseCase(transactions), ObserveMostUsedPersonsUseCase(transactions),
            GetCategoryUseCase(transactions), ObserveTagsUseCase(transactions), ObservePersonsUseCase(transactions),
            ObserveCategoriesUseCase(transactions), GetTransactionAmountRangeUseCase(transactions),
            GetSourceByIdentifierUseCase(transactions), ObserveSourceUseCase(transactions)
        )
        val preferences = proxy<PreferenceRepository> { name, _ ->
            when (name) {
                "getString" -> "IRT"
                "getBoolean" -> false
                else -> error("Unexpected pref call: $name")
            }
        }
        val prefCases = PreferenceUseCases(
            GetBooleanPreferenceUseCase(preferences), SetBooleanPreferenceUseCase(preferences),
            GetStringPreferenceUseCase(preferences), SetStringPreferenceUseCase(preferences),
            GetStringFlowUseCase(preferences), ClearPreferencesUseCase(preferences)
        )
        val sms = proxy<SmsDraftRepository> { name, _ ->
            when (name) {
                "observeUnusedSmsDrafts" -> flowOf(emptyList<SmsDraft>())
                else -> Unit
            }
        }
        val imageStorage = object : ImageStorage {
            private var seq = 0
            override suspend fun saveImage(bytes: ByteArray): String {
                if (shouldThrowOnPhotoSave) error("Photo storage unavailable")
                val path = "img_${++seq}.jpg"
                savedPhotos.add(path)
                return path
            }
            override suspend fun loadImage(path: String): ByteArray = photoLoadGate?.await() ?: byteArrayOf(1, 2, 3)
            override suspend fun deleteImage(path: String) {
                if (shouldThrowOnPhotoDelete) error("Photo cleanup unavailable")
                deletedPhotos.add(path)
            }
        }
        vm = AddTransactionViewModel(NoOpAnalyticsService(), group, imageStorage, sms, proxy<GoalRepository>(), prefCases)
    }

    @AfterTest
    fun cleanup() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun dashboardShortcutAndManualCategoryTakePriorityOverPendingDefaults() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        vm.onIntent(AddTransactionIntent.SelectedType(TransactionType.INCOME))
        assertEquals(TransactionType.INCOME, vm.state.value.transactionType)
        runCurrent()
        assertEquals(TransactionType.INCOME, vm.state.value.category?.type)
        assertEquals(source, vm.state.value.source)

        vm.onIntent(AddTransactionIntent.SelectedType(TransactionType.TRANSFER))
        vm.onIntent(AddTransactionIntent.SelectedType(TransactionType.EXPENSE))
        val chosen = category.copy(id = 42L)
        vm.onIntent(AddTransactionIntent.SetCategory(chosen))
        runCurrent()
        assertEquals(TransactionType.EXPENSE, vm.state.value.transactionType)
        assertEquals(chosen, vm.state.value.category)
    }

    @Test
    fun applyingIncomeSmsToExpenseFormSwitchesCategory() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        runCurrent()
        val draft = com.kazemieh.common.model.SmsDraft(
            sender = "Bank", body = "Deposit", amount = 10000L, bankName = "Bank",
            type = TransactionType.INCOME, timeStamp = 1000L, date = "1405/01/01"
        )
        vm.onIntent(AddTransactionIntent.ApplySmsDraft(draft))
        runCurrent()
        assertEquals(TransactionType.INCOME, vm.state.value.category?.type)
        assertEquals(source, vm.state.value.source)
    }

    @Test
    fun consecutiveKeyTapsUseLatestAmountBeforeRecomposition() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        runCurrent()
        vm.onIntent(AddTransactionIntent.Review)
        assertTrue(vm.state.value.isAmountError)
        listOf("1", "2", "5", "000").forEach { vm.onIntent(AddTransactionIntent.AmountKey(it)) }
        assertEquals("125000", vm.state.value.amount)
        assertFalse(vm.state.value.isAmountError)
        vm.onIntent(AddTransactionIntent.AmountKey(null))
        vm.onIntent(AddTransactionIntent.AmountKey("7"))
        assertEquals("125007", vm.state.value.amount)
        vm.onIntent(AddTransactionIntent.Review)
        vm.onIntent(AddTransactionIntent.AmountKey("9"))
        assertEquals("125007", vm.state.value.amount)
        assertEquals(0, addCalls)
    }

    @Test
    fun keypadRejectsOverflowAndInvalidKeysButAlwaysAllowsCorrection() {
        assertEquals("0", "".afterKey("000"))
        assertEquals("8", "0".afterKey("8"))
        assertEquals("", "".afterKey(null))
        assertEquals("12", "12".afterKey("-"))
        assertEquals("1234567890", "1234567890".afterKey("000"))
        assertEquals("123456789000", "123456789".afterKey("000"))
        assertEquals("123456789012", "1234567890123".afterKey(null))
    }

    @Test
    fun reviewRequiresPositiveAmountAndNeverCommits() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        runCurrent()
        for (invalid in listOf("", "0", "-1", "abc")) {
            vm.onIntent(AddTransactionIntent.SetAmount(invalid))
            vm.onIntent(AddTransactionIntent.Review)
            assertTrue(vm.state.value.isAmountError)
            assertFalse(vm.state.value.isReviewing)
        }
        vm.onIntent(AddTransactionIntent.SetAmount("480000"))
        vm.onIntent(AddTransactionIntent.Review)
        assertTrue(vm.state.value.isReviewing)
        vm.onIntent(AddTransactionIntent.ReturnToAmount)
        advanceUntilIdle()
        assertFalse(vm.state.value.isReviewing)
        assertEquals("480000", vm.state.value.amount)
        assertEquals(0, addCalls)
    }

    @Test
    fun `late old photo load cannot overwrite a newer user selection`() = runTest(dispatcher) {
        val pending = CompletableDeferred<ByteArray>().also { photoLoadGate = it }
        val oldTx = Transaction(id = 5L, amount = 10000L, categoryId = 1L, sourceId = 1L,
            photoPath = "old_receipt.jpg", type = TransactionType.EXPENSE, timeStamp = 1000L)
        vm.onIntent(AddTransactionIntent.FetchDefaultData(
            TransactionWithRelations(oldTx, category, source, null, emptyList(), emptyList())))
        runCurrent()
        vm.onIntent(AddTransactionIntent.SetPhoto(byteArrayOf(9, 8)))
        runCurrent()
        pending.complete(byteArrayOf(1, 2, 3))
        advanceUntilIdle()
        assertTrue(vm.state.value.photoBytes!!.contentEquals(byteArrayOf(9, 8)))
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()
        assertEquals(savedPhotos.single(), lastUpdatedTransaction?.photoPath)
        assertEquals(listOf("old_receipt.jpg"), deletedPhotos)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `unchanged existing photo is retained without re-saving or deleting it`() = runTest(dispatcher) {
        val oldTx = Transaction(id = 5L, amount = 10000L, categoryId = 1L, sourceId = 1L,
            photoPath = "old_receipt.jpg", type = TransactionType.EXPENSE, timeStamp = 1000L)
        vm.onIntent(AddTransactionIntent.FetchDefaultData(
            TransactionWithRelations(oldTx, category, source, null, emptyList(), emptyList())))
        runCurrent()
        shouldThrowOnPhotoSave = true
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()
        assertEquals("old_receipt.jpg", lastUpdatedTransaction?.photoPath)
        assertTrue(savedPhotos.isEmpty())
        assertTrue(deletedPhotos.isEmpty())
        assertFalse(vm.state.value.isLoading)
        assertEquals(null, vm.state.value.submissionError)
    }

    @Test
    fun `photo save failure resets loading and does not commit a transaction`() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        runCurrent()
        vm.onIntent(AddTransactionIntent.SetAmount("15000"))
        vm.onIntent(AddTransactionIntent.SetPhoto(byteArrayOf(1, 2)))
        shouldThrowOnPhotoSave = true
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()
        assertEquals(0, addCalls)
        assertFalse(vm.state.value.isLoading)
        assertNotNull(vm.state.value.submissionError)
    }

    @Test
    fun `failed old photo cleanup cannot delete the replacement referenced by committed row`() = runTest(dispatcher) {
        val oldTx = Transaction(id = 5L, amount = 10000L, categoryId = 1L, sourceId = 1L,
            photoPath = "old_receipt.jpg", type = TransactionType.EXPENSE, timeStamp = 1000L)
        vm.onIntent(AddTransactionIntent.FetchDefaultData(
            TransactionWithRelations(oldTx, category, source, null, emptyList(), emptyList())))
        runCurrent()
        shouldThrowOnPhotoDelete = true
        vm.onIntent(AddTransactionIntent.SetPhoto(byteArrayOf(9, 8)))
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()
        assertEquals(1, updateCalls)
        assertEquals(savedPhotos.single(), lastUpdatedTransaction?.photoPath)
        assertTrue(deletedPhotos.isEmpty())
        assertFalse(vm.state.value.isLoading)
        assertEquals(null, vm.state.value.submissionError)
    }

    @Test
    fun `double-tap delete triggers only once and failed delete preserves photo and clears loading`() = runTest(dispatcher) {
        val oldTx = Transaction(
            id = 5L, amount = 10_000L, categoryId = 1L, sourceId = 1L,
            photoPath = "old_receipt.jpg", type = TransactionType.EXPENSE, timeStamp = 1000L
        )
        vm.onIntent(
            AddTransactionIntent.FetchDefaultData(
                TransactionWithRelations(oldTx, category, source, null, emptyList(), emptyList())
            )
        )
        runCurrent()

        deleteGate = CompletableDeferred()
        shouldThrowOnDelete = true

        vm.onIntent(AddTransactionIntent.Delete)
        vm.onIntent(AddTransactionIntent.Delete)
        runCurrent()
        assertTrue(vm.state.value.isLoading)

        deleteGate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, deleteCalls, "Double-tap delete must only run once while in flight")
        assertFalse(vm.state.value.isLoading, "Loading flag must reset on delete failure")
        assertNotNull(vm.state.value.submissionError)
        assertTrue(deletedPhotos.isEmpty(), "Failed delete must NOT delete receipt photo on disk")
    }

    @Test
    fun `mid-flight update failure keeps old photo and cleans up orphaned new photo`() = runTest(dispatcher) {
        val oldTx = Transaction(
            id = 5L, amount = 10_000L, categoryId = 1L, sourceId = 1L,
            photoPath = "old_receipt.jpg", type = TransactionType.EXPENSE, timeStamp = 1000L
        )
        vm.onIntent(
            AddTransactionIntent.FetchDefaultData(
                TransactionWithRelations(oldTx, category, source, null, emptyList(), emptyList())
            )
        )
        runCurrent()

        shouldThrowOnUpdate = true
        vm.onIntent(AddTransactionIntent.SetPhoto(byteArrayOf(9, 8, 7)))
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()

        assertEquals(1, savedPhotos.size)
        assertEquals(listOf(savedPhotos.single()), deletedPhotos, "New photo should be cleaned up while old_receipt.jpg remains intact")
        assertFalse(vm.state.value.isLoading)
        assertNotNull(vm.state.value.submissionError)
    }

    @Test
    fun `double-tap submit only commits one transaction`() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        runCurrent()
        vm.onIntent(AddTransactionIntent.SetAmount("25000"))

        addGate = CompletableDeferred()
        vm.onIntent(AddTransactionIntent.Submit)
        vm.onIntent(AddTransactionIntent.Submit)
        runCurrent()

        addGate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, addCalls)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `transfer without separate fee defaults amountTransfer to zero and debits source once`() = runTest(dispatcher) {
        val destination = Source(id = 2L, name = "Dest", balance = 0L, colorId = 0, iconId = 0)
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        runCurrent()
        vm.onIntent(AddTransactionIntent.SelectedType(TransactionType.TRANSFER))
        runCurrent()
        vm.onIntent(AddTransactionIntent.SetSourceEnd(destination))
        vm.onIntent(AddTransactionIntent.SetAmount("15000"))
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()

        assertEquals(1, addCalls)
        assertEquals(15_000L, lastAddedTransaction?.amount)
        assertEquals(0L, lastAddedTransaction?.amountTransfer)
        assertEquals(mapOf(1L to -15_000L, 2L to 15_000L), lastBalanceDeltas)
    }

    @Test
    fun reviewedTransferIncludesFeeOnlyOnTheSendingAccount() = runTest(dispatcher) {
        vm.onIntent(AddTransactionIntent.FetchDefaultData(null))
        vm.onIntent(AddTransactionIntent.SelectedType(TransactionType.TRANSFER))
        runCurrent()
        vm.onIntent(AddTransactionIntent.SetSourceEnd(source.copy(id = 2L)))
        vm.onIntent(AddTransactionIntent.SetAmount("15000"))
        vm.onIntent(AddTransactionIntent.Review)
        vm.onIntent(AddTransactionIntent.SetAmountTransfer("350"))
        assertEquals(0, addCalls)
        vm.onIntent(AddTransactionIntent.Submit)
        advanceUntilIdle()
        assertEquals(1, addCalls)
        assertEquals(350L, lastAddedTransaction?.amountTransfer)
        assertEquals(mapOf(1L to -15_350L, 2L to 15_000L), lastBalanceDeltas)
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T> proxy(
        crossinline handler: (String, Array<out Any?>) -> Any? = { name, _ -> error("Unexpected call: $name") }
    ): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
        if (method.name == "toString") return@newProxyInstance T::class.java.simpleName
        val safeArgs = args ?: emptyArray()
        val unwrapped = if (safeArgs.isNotEmpty() && safeArgs.last()?.javaClass?.name?.contains("Continuation") == true) {
            safeArgs.copyOf(safeArgs.size - 1)
        } else {
            safeArgs
        }
        handler(method.name, unwrapped)
    } as T
}

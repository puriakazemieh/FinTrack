package com.kazemieh.asset.ui

import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.AchievementRepository
import com.kazemieh.domain.repository.AssetRepository
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.AddAssetUseCase
import com.kazemieh.domain.usecase.AddTransactionUseCase
import com.kazemieh.domain.usecase.AssetUseCases
import com.kazemieh.domain.usecase.CheckAchievementsUseCase
import com.kazemieh.domain.usecase.DeleteAssetUseCase
import com.kazemieh.domain.usecase.ObserveAssetHistoryUseCase
import com.kazemieh.domain.usecase.ObserveAssetRatesUseCase
import com.kazemieh.domain.usecase.ObserveAssetsUseCase
import com.kazemieh.domain.usecase.SyncAssetRatesUseCase
import com.kazemieh.domain.usecase.UpdateAssetUseCase
import com.kazemieh.domain.usecase.UpdateStreakUseCase
import com.kazemieh.domain.usecase.UpdateXPUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class AssetViewModelRegressionTest {
    private val dispatcher = StandardTestDispatcher()
    private val assetsFlow = MutableStateFlow<List<Asset>>(emptyList())
    private val storedTransactions = mutableListOf<Transaction>()

    private var addAssetCalls = 0
    private var addAssetGate: CompletableDeferred<Unit>? = null
    private var recordedTagIds: List<Long> = emptyList()
    private var recordedPersonIds: List<Long> = emptyList()
    private var recordedDeleteDeltas: Map<Long, Long>? = null

    private lateinit var vm: AssetViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(dispatcher)
        assetsFlow.value = emptyList()
        storedTransactions.clear()
        addAssetCalls = 0
        addAssetGate = null
        recordedTagIds = emptyList()
        recordedPersonIds = emptyList()
        recordedDeleteDeltas = null

        val fallbackAsset = proxy<AssetRepository> { name, _ ->
            when (name) {
                "observeAssets" -> assetsFlow
                "observeRates" -> flowOf(emptyList<AssetRate>())
                "syncRates" -> emptyList<AssetRate>()
                else -> error("Unexpected AssetRepository call: $name")
            }
        }
        val assetRepo = object : AssetRepository by fallbackAsset {
            override suspend fun addAsset(asset: Asset): Long {
                addAssetCalls++
                addAssetGate?.await()
                val inserted = asset.copy(id = 42L)
                assetsFlow.value = listOf(inserted)
                return 42L
            }

            override suspend fun deleteAsset(assetId: Long) {
                assetsFlow.value = assetsFlow.value.filterNot { it.id == assetId }
            }
        }

        val fallbackTx = proxy<TransactionRepository> { name, _ ->
            when (name) {
                "getDefaultCategory" -> Category(id = 1L, name = "Asset", type = TransactionType.EXPENSE, colorId = 0, iconId = 0)
                "getDefaultSource" -> Source(id = 2L, name = "Card", balance = 500_000L, colorId = 0, iconId = 0)
                "observeMostUsedCategories", "observeMostUsedSources", "observeMostUsedPersons", "observeMostUsedTags" -> flowOf(emptyList<Any>())
                "getTransactionCount" -> 1L
                "getAllTransactions" -> storedTransactions.toList()
                else -> error("Unexpected TransactionRepository call: $name")
            }
        }
        val txRepo = object : TransactionRepository by fallbackTx {
            override suspend fun addTransactionWithBalance(
                transaction: Transaction,
                tagIds: List<Long>,
                personIds: List<Long>,
                balanceDeltas: Map<Long, Long>
            ): Long {
                recordedTagIds = tagIds
                recordedPersonIds = personIds
                storedTransactions.add(transaction.copy(id = 77L))
                return 77L
            }

            override suspend fun deleteTransactionWithBalance(
                transaction: Transaction,
                balanceDeltas: Map<Long, Long>
            ) {
                recordedDeleteDeltas = balanceDeltas
            }
        }

        val assetUseCases = AssetUseCases(
            observeAssets = ObserveAssetsUseCase(assetRepo),
            addAsset = AddAssetUseCase(assetRepo),
            updateAsset = UpdateAssetUseCase(assetRepo),
            deleteAsset = DeleteAssetUseCase(assetRepo),
            syncAssetRates = SyncAssetRatesUseCase(assetRepo),
            observeAssetRates = ObserveAssetRatesUseCase(assetRepo),
            observeAssetHistory = ObserveAssetHistoryUseCase(assetRepo)
        )
        val achievements = proxy<AchievementRepository> { name, _ ->
            if (name.startsWith("get") || name.startsWith("observe")) null else Unit
        }
        val budgets = proxy<BudgetRepository> { name, _ ->
            if (name == "getMatchingBudgetsWithProgress") emptyList<Any>() else Unit
        }
        val xp = UpdateXPUseCase(achievements)
        val addTxUseCase = AddTransactionUseCase(
            txRepo, budgets, proxy<NotificationManager>(),
            UpdateStreakUseCase(achievements),
            CheckAchievementsUseCase(achievements, txRepo, budgets, xp), xp
        )

        vm = AssetViewModel(NoOpAnalyticsService(), assetUseCases, txRepo, addTxUseCase)
    }

    @AfterTest
    fun cleanup() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `addAsset passes tags and persons in correct order and blocks double-tap`() = runTest(dispatcher) {
        runCurrent()
        addAssetGate = CompletableDeferred()
        val asset = Asset(
            id = null,
            name = "Gold Coin",
            type = AssetType.GOLD,
            quantity = 2.0,
            purchasePrice = 100_000L,
            colorId = 1,
            iconId = 1
        )
        val category = Category(id = 1L, name = "Asset", type = TransactionType.EXPENSE, colorId = 0, iconId = 0)
        val source = Source(id = 2L, name = "Card", balance = 500_000L, colorId = 0, iconId = 0)
        val tag = Tag(id = 10L, name = "Investment", colorId = 0, iconId = 0)
        val person = Person(id = 20L, name = "Reza")

        val intent = AssetIntent.AddAsset(
            asset = asset,
            registerTransaction = true,
            category = category,
            source = source,
            persons = setOf(person),
            tags = setOf(tag),
            isBuy = true
        )
        vm.onIntent(intent)
        vm.onIntent(intent)
        runCurrent()

        addAssetGate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, addAssetCalls, "Rapid double-tap must not insert duplicate assets or transactions")
        assertEquals(listOf(10L), recordedTagIds)
        assertEquals(listOf(20L), recordedPersonIds)
    }

    @Test
    fun `deleteAsset with linked transaction restores source balance`() = runTest(dispatcher) {
        val asset = Asset(
            id = 42L,
            name = "USD",
            type = AssetType.FX,
            quantity = 10.0,
            purchasePrice = 50_000L,
            colorId = 1,
            iconId = 1
        )
        assetsFlow.value = listOf(asset)
        storedTransactions.add(
            Transaction(
                id = 77L,
                amount = 500_000L,
                categoryId = 1L,
                sourceId = 2L,
                description = "خرید دارایی USD\u2063asset:42\u2063",
                type = TransactionType.EXPENSE
            )
        )
        runCurrent()

        vm.onIntent(AssetIntent.DeleteAsset(id = 42L, deleteTransaction = true))
        advanceUntilIdle()

        assertEquals(mapOf(2L to 500_000L), recordedDeleteDeltas)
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

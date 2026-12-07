package com.kazemieh.data.repository

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.cash.sqldelight.async.coroutines.synchronous
import com.kazemieh.common.model.*
import com.kazemieh.database.FinTrackDatabase
import com.kazemieh.database.datasource.*
import com.kazemieh.domain.repository.BackupData
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupRestoreTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: FinTrackDatabase
    private lateinit var backupRepository: BackupRepositoryImpl
    private lateinit var transactionDataSource: TransactionLocalDataSourceImpl
    
    @Before
    fun setup() {
        val dbFile = java.io.File("test.db")
        if (dbFile.exists()) dbFile.delete()
        val props = java.util.Properties()
        props.setProperty("foreign_keys", "true")
        driver = JdbcSqliteDriver("jdbc:sqlite:test.db", props)
        FinTrackDatabase.Schema.synchronous().create(driver)
        
        database = FinTrackDatabase(
            driver = driver,
            assetAdapter = com.kazemieh.database.Asset.Adapter(
                typeAdapter = EnumColumnAdapter()
            ),
            rate_cacheAdapter = com.kazemieh.database.Rate_cache.Adapter(
                typeAdapter = EnumColumnAdapter()
            )
        )
        
        
        transactionDataSource = TransactionLocalDataSourceImpl(database)
        
        backupRepository = BackupRepositoryImpl(
            transactionLocalDataSource = transactionDataSource,
            assetLocalDataSource = AssetLocalDataSourceImpl(database),
            budgetLocalDataSource = BudgetLocalDataSourceImpl(database),
            checkLocalDataSource = CheckLocalDataSourceImpl(database),
            debtLocalDataSource = DebtLocalDataSourceImpl(database),
            fixedExpenseLocalDataSource = FixedExpenseLocalDataSourceImpl(database),
            installmentLocalDataSource = InstallmentLocalDataSourceImpl(database),
            noteLocalDataSource = NoteLocalDataSourceImpl(database),
            shoppingLocalDataSource = ShoppingLocalDataSourceImpl(database),
            syncHistoryLocalDataSource = SyncHistoryLocalDataSourceImpl(database),
            databaseTransactionProvider = DatabaseTransactionProviderImpl(database)
        )
    }
    
    @After
    fun teardown() {
        driver.close()
    }
    
    @Test
    fun `test corrupted backup restoration throws exception and rolls back`() = runBlocking {
        // First, add some valid initial data
        val initialCategory = Category(id = 1L, name = "Food", description = "", type = TransactionType.EXPENSE, colorId = 0, iconId = 0, position = 0, parentId = null, updatedAt = 0L, syncStatus = SyncStatus.SYNCED)
        transactionDataSource.insertFullCategory(initialCategory)
        
        val initialCount = transactionDataSource.getAllCategories().size
        assertEquals(1, initialCount)
        
        // Create corrupted backup data (Transaction references non-existent category 99 and source 99)
        val badTransaction = Transaction(
            id = 1L, amount = 100L, amountTransfer = 0L, categoryId = 99L, sourceId = 99L, sourceEndId = null, relatedDebtId = null, description = "", photoPath = null, timeStamp = 0L, type = TransactionType.EXPENSE, updatedAt = 0L, syncStatus = SyncStatus.SYNCED
        )
        
        val newCategory = Category(id = 2L, name = "Should Not Exist", description = "", type = TransactionType.EXPENSE, colorId = 0, iconId = 0, position = 0, parentId = null, updatedAt = 0L, syncStatus = SyncStatus.SYNCED)
        
        val corruptedBackup = BackupData(
            transactions = listOf(badTransaction),
            categories = listOf(newCategory), // Note: Category 99 is missing!
            sources = emptyList(),
            tags = emptyList(),
            persons = emptyList(),
            assets = emptyList(),
            budgets = emptyList(),
            checks = emptyList(),
            debts = emptyList(),
            fixedExpenses = emptyList(),
            installments = emptyList(),
            notes = emptyList(),
            shoppingItems = emptyList(),
            backupTimestamp = 0L
        )
        
        // We expect an exception because of foreign key constraint failure
        assertFailsWith<Exception> {
            backupRepository.restoreBackupData(corruptedBackup)
        }
        
        // VERIFY: The database should be rolled back! 
        // "Should Not Exist" category should NOT be in the database, because the transaction failed and everything should roll back.
        val categoriesAfterFailedRestore = transactionDataSource.getAllCategories()
        assertEquals(1, categoriesAfterFailedRestore.size, "Database was not rolled back after corrupted restore! Found: ${categoriesAfterFailedRestore.map { it.name }}")
    }

    @Test
    fun `in-place restore updates parents without cascade-deleting child tables or join relations`() = runBlocking {
        val cat = Category(id = 1L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, updatedAt = 10L, syncStatus = SyncStatus.SYNCED)
        val src = Source(id = 1L, name = "Card", balance = 500_000L, colorId = 1, iconId = 1, updatedAt = 10L, syncStatus = SyncStatus.SYNCED)
        val tag = Tag(id = 1L, name = "Urgent", colorId = 1, iconId = 1, updatedAt = 10L, syncStatus = SyncStatus.SYNCED)
        val person = Person(id = 1L, name = "Ali", updatedAt = 10L, syncStatus = SyncStatus.SYNCED)

        transactionDataSource.insertFullCategory(cat)
        transactionDataSource.insertFullSource(src)
        transactionDataSource.insertFullTag(tag)
        transactionDataSource.insertFullPerson(person)

        val txId = transactionDataSource.addTransactionWithBalance(
            Transaction(id = 0L, amount = 50_000L, categoryId = 1L, sourceId = 1L, description = "Lunch", timeStamp = 1000L, type = TransactionType.EXPENSE),
            tagIds = listOf(1L),
            personIds = listOf(1L),
            balanceDeltas = emptyMap()
        )
        val debtId = DebtLocalDataSourceImpl(database).insertDebt(
            Debt(id = 0L, personId = 1L, amount = 100_000L, categoryId = 1L, sourceId = 1L, date = 1000L, type = DebtType.OWED_BY_ME),
            tagIds = listOf(1L)
        )
        val instId = InstallmentLocalDataSourceImpl(database).insertInstallment(
            Installment(
                id = 0L, title = "Phone", totalAmount = 1_200_000L, installmentAmount = 100_000L,
                totalInstallments = 12, paidInstallments = 0, categoryId = 1L, sourceId = 1L,
                startDate = 1000L, nextDueDate = 2000L, frequency = InstallmentFrequency.MONTHLY
            ),
            tagIds = listOf(1L),
            personIds = listOf(1L)
        )
        val assetId = AssetLocalDataSourceImpl(database).addAsset(
            Asset(id = 0L, name = "Gold", type = AssetType.GOLD, quantity = 1.0, purchasePrice = 100_000L, colorId = 1, iconId = 1)
        )
        AssetLocalDataSourceImpl(database).updateAssetPrice(assetId, 120_000L)
        val shoppingDs = ShoppingLocalDataSourceImpl(database)
        val shoppingId = shoppingDs.addShoppingItem(
            ShoppingItem(id = 0L, name = "Milk", tags = listOf(tag))
        )

        // Restore/delta payload that updates parent records without re-sending join tables or children
        val existingTx = transactionDataSource.getAllTransactions().single { it.id == txId }
        val deltaUpdate = BackupData(
            transactions = listOf(existingTx.copy(description = "Updated Lunch", updatedAt = 2000L)),
            categories = listOf(cat.copy(name = "Groceries", updatedAt = 2000L)),
            sources = listOf(src.copy(name = "Primary Card", updatedAt = 2000L)),
            tags = listOf(tag.copy(name = "Priority", updatedAt = 2000L)),
            persons = listOf(person.copy(name = "Reza", updatedAt = 2000L)),
            assets = listOf(AssetLocalDataSourceImpl(database).getAllAssets().single { it.id == assetId }.copy(name = "Coin", updatedAt = 2000L)),
            budgets = emptyList(),
            checks = emptyList(),
            debts = listOf(DebtLocalDataSourceImpl(database).getAllDebts().single { it.id == debtId }.copy(description = "Updated Debt", updatedAt = 2000L)),
            fixedExpenses = emptyList(),
            installments = listOf(InstallmentLocalDataSourceImpl(database).getAllInstallments().single { it.id == instId }.copy(title = "Updated Phone", updatedAt = 2000L)),
            notes = emptyList(),
            shoppingItems = listOf(shoppingDs.getShoppingItemById(shoppingId)!!.copy(name = "Oat Milk", updatedAt = 2000L)),
            backupTimestamp = 2000L
        )

        backupRepository.restoreBackupData(deltaUpdate)

        assertEquals(1, transactionDataSource.getAllTransactions().size)
        assertEquals("Updated Lunch", transactionDataSource.getAllTransactions().single().description)
        assertEquals(1, database.transactionTagQueries.getTagsForTransaction(txId).executeAsList().size)
        assertEquals(1, database.transactionPersonQueries.getPersonsForTransaction(txId).executeAsList().size)
        assertEquals(1, database.debtTagQueries.getTagIdsForDebt(debtId).executeAsList().size)
        assertEquals(1, database.installmentTagQueries.getTagsForInstallment(instId).executeAsList().size)
        assertEquals(1, database.installmentPersonQueries.getPersonsForInstallment(instId).executeAsList().size)
        assertEquals(1, AssetLocalDataSourceImpl(database).getAllAssetHistory().size)
        assertEquals(1, shoppingDs.getAllShoppingItems().single().tags.size)
    }

    @Test
    fun `remote deletion of shopping item physically removes it locally`() = runBlocking {
        val shoppingDs = ShoppingLocalDataSourceImpl(database)
        val id = shoppingDs.addShoppingItem(ShoppingItem(id = 0L, name = "Bread"))
        assertEquals(1, shoppingDs.getAllShoppingItems().size)

        val deletePayload = BackupData(
            transactions = emptyList(),
            categories = emptyList(),
            sources = emptyList(),
            tags = emptyList(),
            persons = emptyList(),
            assets = emptyList(),
            budgets = emptyList(),
            checks = emptyList(),
            debts = emptyList(),
            fixedExpenses = emptyList(),
            installments = emptyList(),
            notes = emptyList(),
            shoppingItems = listOf(ShoppingItem(id = id, name = "Bread", syncStatus = SyncStatus.DELETED)),
            backupTimestamp = 5000L
        )

        backupRepository.restoreBackupData(deletePayload)
        assertEquals(0, shoppingDs.getAllShoppingItems().size)
        assertEquals(null, shoppingDs.getShoppingItemById(id))
    }
}

package com.kazemieh.data.repository

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Check
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.FixedExpense
import com.kazemieh.common.model.FixedExpensePosting
import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.model.Note
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.RecurrenceType
import com.kazemieh.common.model.ShoppingItem
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.SyncStatus
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.database.FinTrackDatabase
import com.kazemieh.database.datasource.AssetLocalDataSourceImpl
import com.kazemieh.database.datasource.BudgetLocalDataSourceImpl
import com.kazemieh.database.datasource.CheckLocalDataSourceImpl
import com.kazemieh.database.datasource.DatabaseTransactionProviderImpl
import com.kazemieh.database.datasource.DebtLocalDataSourceImpl
import com.kazemieh.database.datasource.FixedExpenseLocalDataSourceImpl
import com.kazemieh.database.datasource.InstallmentLocalDataSourceImpl
import com.kazemieh.database.datasource.NoteLocalDataSourceImpl
import com.kazemieh.database.datasource.ShoppingLocalDataSourceImpl
import com.kazemieh.database.datasource.SyncHistoryLocalDataSourceImpl
import com.kazemieh.database.datasource.SyncLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import com.kazemieh.domain.repository.BackupData
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncRegressionTest {

    @Test
    fun `hasAnyData and delta capture detect every non-core entity domain`() = runBlocking {
        withFixture { f ->
            val empty = f.backupRepository.getDeltaBackupData(0L)
            assertFalse(empty.hasAnyData())

            // Seed synced core entities (timestamp 10)
            f.tx.insertFullCategory(Category(id = 1L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1, updatedAt = 10L, syncStatus = SyncStatus.SYNCED))
            f.tx.insertFullSource(Source(id = 1L, name = "Card", balance = 500_000L, colorId = 1, iconId = 1, updatedAt = 10L, syncStatus = SyncStatus.SYNCED))
            f.tx.insertFullPerson(Person(id = 1L, name = "Ali", updatedAt = 10L, syncStatus = SyncStatus.SYNCED))
            f.tx.insertFullTag(Tag(id = 1L, name = "Tag1", colorId = 1, iconId = 1, updatedAt = 10L, syncStatus = SyncStatus.SYNCED))

            val budgetDs = BudgetLocalDataSourceImpl(f.database)
            budgetDs.addBudget(Budget(id = 0L, categoryId = 1L, amount = 200_000L, period = BudgetPeriod.MONTHLY, startAt = 1000L, sourceId = 1L))
            val deltaAfterBudget = f.backupRepository.getDeltaBackupData(100L)
            assertTrue(deltaAfterBudget.transactions.isEmpty())
            assertTrue(deltaAfterBudget.categories.isEmpty())
            assertTrue(deltaAfterBudget.sources.isEmpty())
            assertTrue(deltaAfterBudget.hasAnyData(), "Budget-only change must still trigger sync upload")

            DebtLocalDataSourceImpl(f.database).insertDebt(
                Debt(id = 0L, personId = 1L, amount = 50_000L, categoryId = 1L, sourceId = 1L, date = 2000L, type = DebtType.OWED_BY_ME),
                emptyList()
            )
            CheckLocalDataSourceImpl(f.database).insertCheck(
                Check(id = 0L, amount = 75_000L, date = 2000L, dueDate = 3000L, status = CheckStatus.PENDING, personId = 1L)
            )
            FixedExpenseLocalDataSourceImpl(f.database).insertFixedExpense(
                FixedExpense(id = 0L, title = "Internet", amount = 30_000L, categoryId = 1L, sourceId = 1L, recurrence = RecurrenceType.MONTHLY, startDate = 1000L, nextDueDate = 2000L)
            )
            InstallmentLocalDataSourceImpl(f.database).insertInstallment(
                Installment(id = 0L, title = "Laptop", totalAmount = 1_200_000L, installmentAmount = 100_000L, totalInstallments = 12, paidInstallments = 0, categoryId = 1L, sourceId = 1L, startDate = 1000L, nextDueDate = 2000L, frequency = InstallmentFrequency.MONTHLY),
                emptyList(), emptyList()
            )
            AssetLocalDataSourceImpl(f.database).addAsset(
                Asset(id = 0L, name = "Gold", type = AssetType.GOLD, quantity = 1.0, purchasePrice = 100_000L, colorId = 1, iconId = 1)
            )
            NoteLocalDataSourceImpl(f.database).addNote(Note(id = 0L, title = "Memo", content = "Check"))
            ShoppingLocalDataSourceImpl(f.database).addShoppingItem(ShoppingItem(id = 0L, name = "Coffee"))

            val fullDelta = f.backupRepository.getDeltaBackupData(100L)
            assertEquals(1, fullDelta.budgets.size)
            assertEquals(1, fullDelta.debts.size)
            assertEquals(1, fullDelta.checks.size)
            assertEquals(1, fullDelta.fixedExpenses.size)
            assertEquals(1, fullDelta.installments.size)
            assertEquals(1, fullDelta.assets.size)
            assertEquals(1, fullDelta.notes.size)
            assertEquals(1, fullDelta.shoppingItems.size)
            assertTrue(fullDelta.hasAnyData())

            val modifiedMap = f.syncLocalDataSource.getModifiedEntities()
            assertEquals(1, modifiedMap["budgets"]?.size)
            assertEquals(1, modifiedMap["debts"]?.size)
            assertEquals(1, modifiedMap["checks"]?.size)
            assertEquals(1, modifiedMap["fixedExpenses"]?.size)
            assertEquals(1, modifiedMap["installments"]?.size)
            assertEquals(1, modifiedMap["assets"]?.size)
            assertEquals(1, modifiedMap["notes"]?.size)
            assertEquals(1, modifiedMap["shoppingItems"]?.size)
        }
    }

    @Test
    fun `BackupData hasAnyData returns true individually for each entity list`() {
        val base = BackupData(
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptyList(), 0L
        )
        assertFalse(base.hasAnyData())
        val cases = listOf(
            "transactions" to base.copy(transactions = listOf(Transaction(
                id = 1, amount = 1, categoryId = 1, sourceId = 1, type = TransactionType.EXPENSE))),
            "categories" to base.copy(categories = listOf(Category(name = "C", colorId = 1, iconId = 1))),
            "sources" to base.copy(sources = listOf(Source(name = "S", colorId = 1, iconId = 1))),
            "tags" to base.copy(tags = listOf(Tag(id = 1L, name = "T", colorId = 1, iconId = 1))),
            "persons" to base.copy(persons = listOf(Person(id = 1L, name = "P"))),
            "assets" to base.copy(assets = listOf(Asset(name = "A", type = AssetType.GOLD,
                quantity = 1.0, purchasePrice = 1, colorId = 1, iconId = 1))),
            "budgets" to base.copy(budgets = listOf(Budget(categoryId = 1, amount = 1,
                period = BudgetPeriod.MONTHLY, startAt = 1))),
            "checks" to base.copy(checks = listOf(Check(id = 1, amount = 1, date = 1,
                dueDate = 2, status = CheckStatus.PENDING, personId = 1))),
            "debts" to base.copy(debts = listOf(Debt(id = 1, personId = 1, amount = 1,
                categoryId = 1, sourceId = 1, date = 1, type = DebtType.OWED_BY_ME))),
            "fixedExpenses" to base.copy(fixedExpenses = listOf(FixedExpense(title = "F", amount = 1,
                categoryId = 1, sourceId = 1, recurrence = RecurrenceType.MONTHLY,
                startDate = 1, nextDueDate = 2))),
            "fixedExpensePostings" to base.copy(fixedExpensePostings = listOf(
                FixedExpensePosting("operation", 1, 1, 1, 1))),
            "installments" to base.copy(installments = listOf(Installment(id = 1, title = "I",
                totalAmount = 2, installmentAmount = 1, totalInstallments = 2, paidInstallments = 0,
                categoryId = 1, sourceId = 1, startDate = 1, nextDueDate = 2,
                frequency = InstallmentFrequency.MONTHLY))),
            "notes" to base.copy(notes = listOf(Note(id = 1L, title = "N", content = "C"))),
            "shoppingItems" to base.copy(shoppingItems = listOf(ShoppingItem(id = 1L, name = "S")))
        )
        assertEquals(14, cases.size)
        cases.forEach { (name, data) -> assertTrue(data.hasAnyData(), "$name-only backup must not be empty") }
    }

    private fun withFixture(block: suspend (Fixture) -> Unit) = runBlocking {
        val f = Fixture()
        try { block(f) } finally { f.close() }
    }

    private class Fixture : AutoCloseable {
        private val dir = Files.createTempDirectory("fintrack-sync-regression-")
        private val driver = JdbcSqliteDriver("jdbc:sqlite:${dir.resolve("qa.db")}", Properties().apply {
            setProperty("foreign_keys", "true")
            setProperty("busy_timeout", "5000")
        })
        val database: FinTrackDatabase
        val tx: TransactionLocalDataSourceImpl
        val backupRepository: BackupRepositoryImpl
        val syncLocalDataSource: SyncLocalDataSourceImpl

        init {
            FinTrackDatabase.Schema.synchronous().create(driver)
            database = FinTrackDatabase(
                driver,
                com.kazemieh.database.Asset.Adapter(EnumColumnAdapter()),
                com.kazemieh.database.Rate_cache.Adapter(EnumColumnAdapter())
            )
            tx = TransactionLocalDataSourceImpl(database)
            val noteDs = NoteLocalDataSourceImpl(database)
            val assetDs = AssetLocalDataSourceImpl(database)
            val budgetDs = BudgetLocalDataSourceImpl(database)
            val checkDs = CheckLocalDataSourceImpl(database)
            val debtDs = DebtLocalDataSourceImpl(database)
            val fixedDs = FixedExpenseLocalDataSourceImpl(database)
            val instDs = InstallmentLocalDataSourceImpl(database)
            val shopDs = ShoppingLocalDataSourceImpl(database)
            backupRepository = BackupRepositoryImpl(
                tx, assetDs, budgetDs, checkDs, debtDs, fixedDs, instDs, noteDs, shopDs,
                SyncHistoryLocalDataSourceImpl(database),
                DatabaseTransactionProviderImpl(database)
            )
            syncLocalDataSource = SyncLocalDataSourceImpl(tx, noteDs, assetDs, budgetDs, checkDs, debtDs, fixedDs, instDs, shopDs)
        }

        override fun close() {
            driver.close()
            for (suffix in listOf("", "-wal", "-shm", "-journal")) Files.deleteIfExists(dir.resolve("qa.db$suffix"))
            Files.deleteIfExists(dir)
        }
    }
}

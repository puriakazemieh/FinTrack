package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.SyncStatus
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import com.kazemieh.database.datasource.AssetLocalDataSourceImpl
import com.kazemieh.database.datasource.DebtLocalDataSourceImpl
import com.kazemieh.database.datasource.InstallmentLocalDataSourceImpl
import com.kazemieh.database.datasource.SmsDraftLocalDataSourceImpl
import com.kazemieh.common.model.Asset as AssetModel
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.Installment as InstallmentModel
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.model.SmsDraft
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TransactionAtomicRegressionTest {

    @Test
    fun `full parent upserts preserve transaction relationships and asset history`() = fixture { db, ds ->
        val tx = Transaction(0, 100, categoryId = 1, sourceId = 1, type = TransactionType.EXPENSE)
        val id = ds.addTransactionWithBalance(tx, listOf(1), listOf(1), mapOf(1L to -100L))
        val assets = AssetLocalDataSourceImpl(db)
        val asset = AssetModel(name = "Owned asset", type = AssetType.CUSTOM, quantity = 1.0,
            purchasePrice = 100, colorId = 1, iconId = 1)
        val assetId = assets.addAsset(asset)
        db.assetQueries.addAssetHistory(assetId, 150, 1000, 1000, 1)
        ds.insertFullSource(ds.getSourceById(1)!!.copy(name = "Renamed source"))
        ds.insertFullCategory(Category(id = 1, name = "Renamed category", type = TransactionType.EXPENSE, colorId = 1, iconId = 1))
        ds.insertFullTag(Tag(id = 1, name = "Renamed tag", colorId = 1, iconId = 1))
        ds.insertFullPerson(Person(id = 1, name = "Renamed person"))
        ds.insertFullTransaction(tx.copy(id = id, description = "Metadata only"))
        assets.insertFullAsset(asset.copy(id = assetId, name = "Renamed asset"))
        assertEquals(listOf(1L), db.transactionTagQueries.getTagsForTransaction(id).awaitAsList().map { it.id })
        assertEquals(listOf(1L), db.transactionPersonQueries.getPersonsForTransaction(id).awaitAsList().map { it.id })
        assertEquals(1, db.assetQueries.getAllAssetHistory().awaitAsList().count { it.assetId == assetId })
        assertEquals(99900, ds.getSourceById(1)!!.balance)
        assertEquals("Metadata only", ds.getAllTransactions().single { it.id == id }.description)
    }

    @Test
    fun `full debt and installment upserts preserve children and sms update keeps identity`() = fixture { db, _ ->
        val debts = DebtLocalDataSourceImpl(db)
        val debt = Debt(personId = 1, amount = 100, categoryId = 1, sourceId = 1, type = DebtType.OWED_BY_ME)
        val debtId = debts.insertDebt(debt, listOf(1))
        debts.insertFullDebt(debt.copy(id = debtId, description = "Updated debt"))
        assertEquals(listOf(1L), db.debtTagQueries.getTagIdsForDebt(debtId).awaitAsList())
        val installments = InstallmentLocalDataSourceImpl(db)
        val installment = InstallmentModel(0, "Owned installment", 300, 100, 3, 0, 1, 1,
            1000, 1000, InstallmentFrequency.MONTHLY, reminderEnabled = false)
        val installmentId = installments.insertInstallment(installment, listOf(1), listOf(1))
        installments.insertFullInstallment(installment.copy(id = installmentId, title = "Updated installment"))
        assertEquals(listOf(1L), db.installmentTagQueries.getTagsForInstallment(installmentId).awaitAsList().map { it.id })
        assertEquals(listOf(1L), db.installmentPersonQueries.getPersonsForInstallment(installmentId).awaitAsList().map { it.id })
        val drafts = SmsDraftLocalDataSourceImpl(db)
        val draft = SmsDraft(sender = "QA", body = "Original", amount = 100, bankName = "QA",
            type = TransactionType.EXPENSE, categoryId = 1, sourceId = 1, timeStamp = 1000, date = "")
        val draftId = drafts.insertSmsDraft(draft)
        drafts.updateSmsDraft(draft.copy(id = draftId, body = "Updated"))
        val stored = drafts.getSmsDraftById(draftId)!!
        assertEquals("Updated", stored.body)
        assertEquals(1L, stored.sourceId)
        assertEquals(1L, stored.categoryId)
        assertEquals(draftId, stored.id)
    }

    @Test
    fun `stale second editor uses persisted impact and stale delete reverses latest amount`() = fixture { _, ds ->
        val original = Transaction(id = 0L, amount = 10000L, categoryId = 1L, sourceId = 1L,
            type = TransactionType.EXPENSE, timeStamp = 1700000000000L)
        val id = ds.addTransactionWithBalance(original, emptyList(), emptyList(), mapOf(1L to -10000L))
        val snapshot = original.copy(id = id)
        ds.updateTransactionWithBalance(snapshot.copy(amount = 20000L), emptyList(), emptyList(), mapOf(1L to -10000L))
        ds.updateTransactionWithBalance(snapshot.copy(amount = 30000L), emptyList(), emptyList(), mapOf(1L to -20000L))
        assertEquals(70000L, ds.getSourceById(1L)!!.balance)
        ds.deleteTransactionWithBalance(snapshot, mapOf(1L to 10000L))
        assertEquals(100000L, ds.getSourceById(1L)!!.balance)
        ds.deleteTransactionWithBalance(snapshot, mapOf(1L to 10000L))
        assertEquals(100000L, ds.getSourceById(1L)!!.balance)
    }

    @Test
    fun `stale transfer edit and delete preserve fee and both account balances`() = fixture { _, ds ->
        ds.insertFullSource(Source(id = 2L, name = "Destination", balance = 0L, colorId = 1, iconId = 1))
        val original = Transaction(id = 0L, amount = 10000L, amountTransfer = 100L, categoryId = 1L,
            sourceId = 1L, sourceEndId = 2L, type = TransactionType.TRANSFER, timeStamp = 1700000000000L)
        val id = ds.addTransactionWithBalance(original, emptyList(), emptyList(), mapOf(1L to -10100L, 2L to 10000L))
        val snapshot = original.copy(id = id)
        ds.updateTransactionWithBalance(snapshot.copy(amount = 20000L, amountTransfer = 200L),
            emptyList(), emptyList(), mapOf(1L to -10100L, 2L to 10000L))
        ds.updateTransactionWithBalance(snapshot.copy(amount = 30000L, amountTransfer = 300L),
            emptyList(), emptyList(), mapOf(1L to -20200L, 2L to 20000L))
        assertEquals(69700L, ds.getSourceById(1L)!!.balance)
        assertEquals(30000L, ds.getSourceById(2L)!!.balance)
        ds.deleteTransactionWithBalance(snapshot, mapOf(1L to 10100L, 2L to -10000L))
        assertEquals(100000L, ds.getSourceById(1L)!!.balance)
        assertEquals(0L, ds.getSourceById(2L)!!.balance)
    }

    @Test
    fun `double delete reverses source balance only once`() = fixture { _, ds ->
        val tx = Transaction(
            id = 0L, amount = 25_000L, categoryId = 1L, sourceId = 1L,
            type = TransactionType.EXPENSE, timeStamp = 1700000000000L
        )
        val id = ds.addTransactionWithBalance(tx, emptyList(), emptyList(), mapOf(1L to -25_000L))
        assertEquals(75_000L, ds.getSourceById(1L)!!.balance)

        val stored = tx.copy(id = id)
        ds.deleteTransactionWithBalance(stored, mapOf(1L to 25_000L))
        ds.deleteTransactionWithBalance(stored, mapOf(1L to 25_000L))

        assertEquals(100_000L, ds.getSourceById(1L)!!.balance)
        assertEquals(SyncStatus.DELETED, ds.getAllTransactions().single { it.id == id }.syncStatus)
    }

    @Test
    fun `update on deleted transaction fails without corrupting balance`() = fixture { _, ds ->
        val tx = Transaction(
            id = 0L, amount = 20_000L, categoryId = 1L, sourceId = 1L,
            type = TransactionType.EXPENSE, timeStamp = 1700000000000L
        )
        val id = ds.addTransactionWithBalance(tx, emptyList(), emptyList(), mapOf(1L to -20_000L))
        ds.deleteTransactionWithBalance(tx.copy(id = id), mapOf(1L to 20_000L))
        assertEquals(100_000L, ds.getSourceById(1L)!!.balance)

        assertFailsWith<IllegalStateException> {
            ds.updateTransactionWithBalance(
                tx.copy(id = id, amount = 50_000L),
                emptyList(),
                emptyList(),
                mapOf(1L to -50_000L)
            )
        }
        assertEquals(100_000L, ds.getSourceById(1L)!!.balance)
    }

    @Test
    fun `mid-flight failure during add rolls back transaction row and balance`() = fixture { _, ds ->
        val tx = Transaction(
            id = 0L, amount = 40_000L, categoryId = 1L, sourceId = 1L,
            type = TransactionType.EXPENSE, timeStamp = 1700000000000L
        )
        val failed = runCatching {
            // Non-existent personId=999 triggers FK violation after transaction & tag insert
            ds.addTransactionWithBalance(tx, tagIds = listOf(1L), personIds = listOf(999L), balanceDeltas = mapOf(1L to -40_000L))
        }
        assertTrue(failed.isFailure)
        assertEquals(0L, ds.getTransactionCount())
        assertEquals(100_000L, ds.getSourceById(1L)!!.balance)
    }

    @Test
    fun `mid-flight failure during update rolls back edit, join tables, and balance`() = fixture { db, ds ->
        val original = Transaction(
            id = 0L, amount = 15_000L, categoryId = 1L, sourceId = 1L,
            description = "Before fail", type = TransactionType.EXPENSE, timeStamp = 1700000000000L
        )
        val id = ds.addTransactionWithBalance(original, tagIds = listOf(1L), personIds = listOf(1L), balanceDeltas = mapOf(1L to -15_000L))
        assertEquals(85_000L, ds.getSourceById(1L)!!.balance)

        val failed = runCatching {
            ds.updateTransactionWithBalance(
                original.copy(id = id, amount = 50_000L, description = "Should roll back"),
                tagIds = emptyList(),
                personIds = listOf(999L),
                balanceDeltas = mapOf(1L to -35_000L)
            )
        }
        assertTrue(failed.isFailure)
        val stored = ds.getAllTransactions().single { it.id == id }
        assertEquals(15_000L, stored.amount)
        assertEquals("Before fail", stored.description)
        assertEquals(listOf(1L), db.transactionTagQueries.getTagsForTransaction(id).awaitAsList().map { it.id })
        assertEquals(listOf(1L), db.transactionPersonQueries.getPersonsForTransaction(id).awaitAsList().map { it.id })
        assertEquals(85_000L, ds.getSourceById(1L)!!.balance)
    }

    private fun fixture(block: suspend (FinTrackDatabase, TransactionLocalDataSourceImpl) -> Unit) = runBlocking {
        val dir = Files.createTempDirectory("tx-atomic-regression-")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dir.resolve("qa.db")}", Properties().apply { setProperty("foreign_keys", "true") })
        try {
            FinTrackDatabase.Schema.synchronous().create(driver)
            val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            val ds = TransactionLocalDataSourceImpl(db)
            ds.insertFullSource(Source(id = 1L, name = "Main", balance = 100_000L, colorId = 1, iconId = 1))
            ds.insertFullCategory(Category(id = 1L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1))
            ds.insertFullTag(Tag(id = 1L, name = "Tag1", colorId = 1, iconId = 1))
            ds.insertFullPerson(Person(id = 1L, name = "Person1"))
            block(db, ds)
        } finally {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(dir.resolve("qa.db$suffix"))
            Files.deleteIfExists(dir)
        }
    }
}

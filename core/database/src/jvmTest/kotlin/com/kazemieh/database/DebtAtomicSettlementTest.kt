package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtSettlementResult
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.database.datasource.DebtLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import java.nio.file.Files
import java.util.Properties
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DebtAtomicSettlementTest {

    @Test
    fun switchOffSettlesOnlyWithoutCreatingTransactionOrChangingBalance() = fixture { f ->
        val debtId = f.insertDebt(
            type = DebtType.OWED_BY_ME,
            amount = 250_000L,
            sourceId = 1L,
            categoryId = 1L
        )

        val result = f.tx.settleDebtAtomically(
            debtId = debtId,
            postAsTransaction = false,
            sourceId = 1L,
            categoryId = 1L,
            description = "Settle only",
            timeStamp = 5_000L
        )

        val settled = assertIs<DebtSettlementResult.Settled>(result)
        assertNull(settled.transactionId)
        assertTrue(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(0L, f.tx.getTransactionCount())
        assertEquals(1_000_000L, f.tx.getSourceById(1L)!!.balance)
    }

    @Test
    fun switchOnPayDebtDebitsChosenSourceCopiesTagsLinksPersonAndMarksSettled() = fixture { f ->
        val debtId = f.insertDebt(
            type = DebtType.OWED_BY_ME,
            amount = 250_000L,
            sourceId = 1L,
            categoryId = 1L,
            tagIds = listOf(1L, 2L)
        )

        val result = f.tx.settleDebtAtomically(
            debtId = debtId,
            postAsTransaction = true,
            sourceId = 1L,
            categoryId = 1L,
            description = "Pay debt",
            timeStamp = 9_000L
        )

        val settled = assertIs<DebtSettlementResult.Settled>(result)
        val txId = assertNotNull(settled.transactionId)
        val createdTx = f.tx.getAllTransactions().single()
        assertEquals(txId, createdTx.id)
        assertEquals(TransactionType.EXPENSE, createdTx.type)
        assertEquals(250_000L, createdTx.amount)
        assertEquals(1L, createdTx.sourceId)
        assertEquals(1L, createdTx.categoryId)
        assertEquals(debtId, createdTx.relatedDebtId)
        assertEquals(750_000L, f.tx.getSourceById(1L)!!.balance)
        assertEquals(setOf(1L, 2L), f.db.transactionTagQueries.getTagsForTransaction(txId).awaitAsList().map { it.id }.toSet())
        assertEquals(listOf(1L), f.db.transactionPersonQueries.getPersonsForTransaction(txId).awaitAsList().map { it.id })
        assertTrue(f.debts.getDebtById(debtId)!!.isSettled)
    }

    @Test
    fun switchOnCollectCreditCreditsChosenSourceAndCreatesIncomeTransaction() = fixture { f ->
        val debtId = f.insertDebt(
            type = DebtType.OWED_TO_ME,
            amount = 300_000L,
            sourceId = null,
            categoryId = null
        )

        val result = f.tx.settleDebtAtomically(
            debtId = debtId,
            postAsTransaction = true,
            sourceId = 2L,
            categoryId = 2L,
            description = "Collect credit",
            timeStamp = 10_000L
        )

        val settled = assertIs<DebtSettlementResult.Settled>(result)
        val txId = assertNotNull(settled.transactionId)
        val createdTx = f.tx.getAllTransactions().single()
        assertEquals(txId, createdTx.id)
        assertEquals(TransactionType.INCOME, createdTx.type)
        assertEquals(300_000L, createdTx.amount)
        assertEquals(2L, createdTx.sourceId)
        assertEquals(2L, createdTx.categoryId)
        assertEquals(debtId, createdTx.relatedDebtId)
        assertEquals(800_000L, f.tx.getSourceById(2L)!!.balance)
        assertTrue(f.debts.getDebtById(debtId)!!.isSettled)
    }

    @Test
    fun overridesPreExistingSourceAndCategoryWithSheetSelection() = fixture { f ->
        f.tx.insertFullCategory(Category(id = 3L, name = "Food", type = TransactionType.EXPENSE, colorId = 0, iconId = 0))
        val debtId = f.insertDebt(
            type = DebtType.OWED_BY_ME,
            amount = 120_000L,
            sourceId = 1L,
            categoryId = 1L
        )

        val result = f.tx.settleDebtAtomically(
            debtId = debtId,
            postAsTransaction = true,
            sourceId = 2L,
            categoryId = 3L,
            description = "Override source and category",
            timeStamp = 11_000L
        )

        assertIs<DebtSettlementResult.Settled>(result)
        val createdTx = f.tx.getAllTransactions().single()
        assertEquals(2L, createdTx.sourceId)
        assertEquals(3L, createdTx.categoryId)
        assertEquals(1_000_000L, f.tx.getSourceById(1L)!!.balance)
        assertEquals(380_000L, f.tx.getSourceById(2L)!!.balance)
        assertTrue(f.debts.getDebtById(debtId)!!.isSettled)
    }

    @Test
    fun missingSourceOrCategoryRejectedWithoutHalfSettlement() = fixture { f ->
        val debtId = f.insertDebt(type = DebtType.OWED_BY_ME, amount = 100_000L, sourceId = null, categoryId = null)

        val noSource = f.tx.settleDebtAtomically(debtId, true, null, 1L, "desc", 12_000L)
        assertEquals(DebtSettlementResult.MissingSource, noSource)
        assertFalse(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(0L, f.tx.getTransactionCount())

        val noCategory = f.tx.settleDebtAtomically(debtId, true, 1L, null, "desc", 12_000L)
        assertEquals(DebtSettlementResult.MissingCategory, noCategory)
        assertFalse(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(0L, f.tx.getTransactionCount())
        assertEquals(1_000_000L, f.tx.getSourceById(1L)!!.balance)
    }

    @Test
    fun currencyMismatchAndWrongCategoryTypeRejectedWithoutPartialWrite() = fixture { f ->
        f.tx.insertFullSource(Source(id = 3L, name = "Dollar", balance = 500L, currencyCode = "USD", colorId = 0, iconId = 0))
        val debtId = f.insertDebt(type = DebtType.OWED_BY_ME, amount = 50_000L, sourceId = null, categoryId = null)

        val mismatch = f.tx.settleDebtAtomically(debtId, true, 3L, 1L, "desc", 13_000L)
        assertEquals(DebtSettlementResult.CurrencyMismatch, mismatch)
        assertFalse(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(0L, f.tx.getTransactionCount())
        assertEquals(500L, f.tx.getSourceById(3L)!!.balance)

        // Category 2 is INCOME, while OWED_BY_ME requires EXPENSE.
        val wrongCat = f.tx.settleDebtAtomically(debtId, true, 1L, 2L, "desc", 13_000L)
        assertEquals(DebtSettlementResult.InvalidSourceOrCategory, wrongCat)
        assertFalse(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(0L, f.tx.getTransactionCount())
        assertEquals(1_000_000L, f.tx.getSourceById(1L)!!.balance)
    }

    @Test
    fun concurrentSettlementAttemptsHaveOnlyOneEffect() = fixture { f ->
        val debtId = f.insertDebt(type = DebtType.OWED_BY_ME, amount = 100_000L, sourceId = 1L, categoryId = 1L)

        val results = coroutineScope {
            (1..8).map {
                async {
                    runCatching {
                        f.tx.settleDebtAtomically(debtId, true, 1L, 1L, "concurrent", 14_000L)
                    }
                }
            }.awaitAll()
        }

        assertEquals(1, results.count { it.getOrNull() is DebtSettlementResult.Settled })
        assertEquals(
            DebtSettlementResult.AlreadySettledOrNotFound,
            f.tx.settleDebtAtomically(debtId, true, 1L, 1L, "retry", 14_500L)
        )
        assertEquals(1L, f.tx.getTransactionCount())
        assertEquals(900_000L, f.tx.getSourceById(1L)!!.balance)
        assertTrue(f.debts.getDebtById(debtId)!!.isSettled)
    }

    @Test
    fun lastWriteFailureRollsBackTransactionTagsPersonAndBalanceAndCanRetry() = fixture { f ->
        val debtId = f.insertDebt(
            type = DebtType.OWED_BY_ME,
            amount = 150_000L,
            sourceId = 1L,
            categoryId = 1L,
            tagIds = listOf(1L)
        )
        f.driver.execute(null, "CREATE TRIGGER fail_debt_settle BEFORE UPDATE ON debt BEGIN SELECT RAISE(ABORT, 'last write'); END", 0)
        assertFailsWith<Exception> {
            f.tx.settleDebtAtomically(debtId, true, 1L, 1L, "will rollback", 15_000L)
        }
        assertFalse(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(0L, f.tx.getTransactionCount())
        assertEquals(1_000_000L, f.tx.getSourceById(1L)!!.balance)
        assertTrue(f.db.transactionTagQueries.getTagsForTransaction(1L).awaitAsList().isEmpty())
        assertTrue(f.db.transactionPersonQueries.getPersonsForTransaction(1L).awaitAsList().isEmpty())

        f.driver.execute(null, "DROP TRIGGER fail_debt_settle", 0)
        val retry = f.tx.settleDebtAtomically(debtId, true, 1L, 1L, "retry ok", 16_000L)
        assertIs<DebtSettlementResult.Settled>(retry)
        assertTrue(f.debts.getDebtById(debtId)!!.isSettled)
        assertEquals(1L, f.tx.getTransactionCount())
        assertEquals(850_000L, f.tx.getSourceById(1L)!!.balance)
    }

    @Test
    fun missingOrDeletedDebtRejected() = fixture { f ->
        assertEquals(
            DebtSettlementResult.AlreadySettledOrNotFound,
            f.tx.settleDebtAtomically(999L, true, 1L, 1L, "missing", 17_000L)
        )
        val debtId = f.insertDebt(type = DebtType.OWED_BY_ME, amount = 50_000L, sourceId = 1L, categoryId = 1L)
        f.debts.deleteDebt(debtId)
        assertEquals(
            DebtSettlementResult.AlreadySettledOrNotFound,
            f.tx.settleDebtAtomically(debtId, true, 1L, 1L, "deleted", 18_000L)
        )
        assertEquals(0L, f.tx.getTransactionCount())
    }

    @Test
    fun observeAllDebtsHidesSoftDeletedSourceAndMapsActiveSourceCurrencyAndCategoryType() = fixture { f ->
        f.tx.insertFullSource(Source(id = 4L, name = "SoftDeletedSrc", balance = 0L, currencyCode = "USD", colorId = 0, iconId = 0))
        f.tx.deleteSource(f.tx.getSourceById(4L)!!, null)
        val deletedSrcDebtId = f.insertDebt(type = DebtType.OWED_BY_ME, amount = 40_000L, sourceId = 4L, categoryId = 1L)

        f.tx.insertFullSource(Source(id = 5L, name = "UsdSrc", balance = 100L, currencyCode = "USD", colorId = 0, iconId = 0))
        val activeSrcDebtId = f.insertDebt(type = DebtType.OWED_TO_ME, amount = 20_000L, sourceId = 5L, categoryId = 2L)

        val rows = f.debts.observeAllDebts().first()
        val firstRow = rows.first { it.debt.id == deletedSrcDebtId }
        assertNull(firstRow.source)
        assertEquals(TransactionType.EXPENSE, firstRow.category?.type)

        val secondRow = rows.first { it.debt.id == activeSrcDebtId }
        assertEquals("USD", secondRow.source?.currencyCode)
        assertEquals(TransactionType.INCOME, secondRow.category?.type)
    }

    private fun fixture(block: suspend (Fixture) -> Unit) = runBlocking {
        val fixture = Fixture()
        try {
            fixture.seed()
            block(fixture)
        } finally {
            fixture.close()
        }
    }

    private class Fixture : AutoCloseable {
        private val directory = Files.createTempDirectory("debt-atomic-")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${directory.resolve("qa.db")}", Properties().apply {
            setProperty("foreign_keys", "true")
            setProperty("busy_timeout", "5000")
        })
        val db: FinTrackDatabase
        val tx: TransactionLocalDataSourceImpl
        val debts: DebtLocalDataSourceImpl

        init {
            FinTrackDatabase.Schema.synchronous().create(driver)
            db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            tx = TransactionLocalDataSourceImpl(db)
            debts = DebtLocalDataSourceImpl(db)
        }

        suspend fun seed() {
            tx.insertFullCategory(Category(id = 1L, name = "ExpenseCat", type = TransactionType.EXPENSE, colorId = 0, iconId = 0))
            tx.insertFullCategory(Category(id = 2L, name = "IncomeCat", type = TransactionType.INCOME, colorId = 0, iconId = 0))
            tx.insertFullSource(Source(id = 1L, name = "Bank1", balance = 1_000_000L, currencyCode = "IRT", colorId = 0, iconId = 0))
            tx.insertFullSource(Source(id = 2L, name = "Bank2", balance = 500_000L, currencyCode = "IRT", colorId = 0, iconId = 0))
            tx.insertFullPerson(Person(id = 1L, name = "Ali"))
            tx.insertFullTag(Tag(id = 1L, name = "Tag1", colorId = 0, iconId = 0))
            tx.insertFullTag(Tag(id = 2L, name = "Tag2", colorId = 0, iconId = 0))
        }

        suspend fun insertDebt(
            type: DebtType,
            amount: Long,
            sourceId: Long?,
            categoryId: Long?,
            tagIds: List<Long> = emptyList()
        ): Long = debts.insertDebt(
            Debt(
                personId = 1L,
                amount = amount,
                categoryId = categoryId,
                sourceId = sourceId,
                date = 1_000L,
                description = "Test debt",
                type = type,
                isSettled = false,
                reminderEnabled = false,
                currencyCode = "IRT"
            ),
            tagIds
        )

        override fun close() {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) {
                Files.deleteIfExists(directory.resolve("qa.db$suffix"))
            }
            Files.deleteIfExists(directory)
        }
    }
}

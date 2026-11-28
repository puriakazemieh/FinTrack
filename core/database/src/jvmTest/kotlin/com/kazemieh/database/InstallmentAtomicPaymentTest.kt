package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.*
import com.kazemieh.common.model.Installment
import com.kazemieh.database.datasource.InstallmentLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import java.nio.file.Files
import java.util.Properties
import kotlinx.coroutines.*
import kotlin.test.*

class InstallmentAtomicPaymentTest {
    @Test fun replayPaysTheSelectedVersionOnlyOnce() = fixture { f ->
        val request = f.request()
        assertTrue(f.pay(request)); assertFalse(f.pay(request))
        f.assertState(1, 900, 1, 200)
    }
    @Test fun concurrentAttemptsAndRetryHaveOnlyOneEffect() = fixture { f ->
        val request = f.request()
        val results = coroutineScope { (1..8).map { async { runCatching { f.pay(request) } } }.awaitAll() }
        assertEquals(1, results.count { it.getOrNull() == true })
        assertFalse(f.pay(request)); f.assertState(1, 900, 1, 200)
    }
    @Test fun lastWriteFailureRollsBackMoneyRelationsAndPeriodAndCanRetry() = fixture { f ->
        f.tx.insertFullTag(Tag(id = 1, name = "Tag", colorId = 0, iconId = 0))
        f.tx.insertFullPerson(Person(id = 1, name = "Person"))
        f.db.installmentTagQueries.insertInstallmentTag(1, 1)
        f.db.installmentPersonQueries.insertInstallmentPerson(1, 1)
        val request = f.request()
        f.driver.execute(null, "CREATE TRIGGER fail_installment_update BEFORE UPDATE ON installment BEGIN SELECT RAISE(ABORT, 'last write'); END", 0)
        assertFailsWith<Exception> { f.pay(request) }
        f.assertState(0, 1000, 0, 100)
        assertTrue(f.db.transactionTagQueries.getTagsForTransaction(1).awaitAsList().isEmpty())
        assertTrue(f.db.transactionPersonQueries.getPersonsForTransaction(1).awaitAsList().isEmpty())
        f.driver.execute(null, "DROP TRIGGER fail_installment_update", 0)
        assertTrue(f.pay(request))
        val id = f.tx.getAllTransactions().single().id
        assertEquals(1, f.db.transactionTagQueries.getTagsForTransaction(id).awaitAsList().size)
        assertEquals(1, f.db.transactionPersonQueries.getPersonsForTransaction(id).awaitAsList().size)
        f.assertState(1, 900, 1, 200)
    }
    @Test fun finalPaymentCompletesWithoutAdvancingAgain() = fixture { f ->
        f.edit(f.current().copy(paidInstallments = 2))
        val request = f.request(next = 100)
        assertTrue(f.pay(request)); assertFalse(f.pay(request))
        f.assertState(1, 900, 3, 100)
        assertTrue(f.current().isCompleted)
    }
    @Test fun paymentWithoutTransactionOnlyChangesThePeriod() = fixture { f ->
        f.edit(f.current().copy(postAsTransaction = false))
        val request = f.request()
        assertFalse(f.pay(request)) // A transaction cannot override the saved preference.
        assertTrue(f.pay(request, null)); assertFalse(f.pay(request, null))
        f.assertState(0, 1000, 1, 200)
    }
    @Test fun requiredTransactionCannotBeOmitted() = fixture { f ->
        assertFalse(f.pay(f.request(), null)); f.assertState(0, 1000, 0, 100)
    }
    @Test fun editedVersionAndOldPeriodCannotBePaid() = fixture { f ->
        val old = f.request()
        f.edit(f.current().copy(title = "Edited", installmentAmount = 200))
        assertFalse(f.pay(old)); f.assertState(0, 1000, 0, 100)
    }
    @Test fun missingDeletedCompletedAndFullyPaidRowsAreRejected() = fixture { f ->
        assertFalse(f.pay(f.request().copy(installment = f.current().copy(id = 999))))
        for (model in listOf(f.current().copy(isCompleted = true), f.current().copy(paidInstallments = 3),
            f.current().copy(paidInstallments = -1), f.current().copy(totalInstallments = 0))) {
            f.edit(model); assertFalse(f.pay(f.request()))
        }
        f.installments.deleteInstallment(1)
        assertFalse(f.pay(InstallmentPaymentRequest(f.original, 200)))
        assertEquals(0L, f.tx.getTransactionCount()); assertEquals(1000L, f.tx.getSourceById(1)!!.balance)
    }
    @Test fun invalidNextDueAndTransactionIdentityCannotWrite() = fixture { f ->
        for (next in listOf(99L, 100L)) assertFalse(f.pay(f.request(next)))
        for (bad in listOf(f.transaction.copy(amount = 101), f.transaction.copy(currencyCode = "USD"),
            f.transaction.copy(sourceId = 2), f.transaction.copy(categoryId = 2),
            f.transaction.copy(id = 8), f.transaction.copy(type = TransactionType.INCOME),
            f.transaction.copy(amountTransfer = 1), f.transaction.copy(sourceEndId = 1),
            f.transaction.copy(relatedDebtId = 1))) assertFalse(f.pay(f.request(), bad))
        f.assertState(0, 1000, 0, 100)
    }
    @Test fun sourceCurrencyAndBalanceOverflowAreValidatedUnderTheTransaction() = fixture { f ->
        f.tx.updateSource(f.tx.getSourceById(1)!!.copy(currencyCode = "USD"))
        assertFalse(f.pay(f.request()))
        f.tx.updateSource(f.tx.getSourceById(1)!!.copy(currencyCode = "IRT", balance = Long.MIN_VALUE + 99))
        assertFalse(f.pay(f.request())); assertEquals(0L, f.tx.getTransactionCount())
        assertEquals(0, f.current().paidInstallments)
    }
    @Test fun usdPaymentKeepsItsStoredUnit() = fixture { f ->
        f.edit(f.current().copy(currencyCode = "USD"))
        f.tx.updateSource(f.tx.getSourceById(1)!!.copy(currencyCode = "USD"))
        assertTrue(f.pay(f.request(), f.transaction.copy(currencyCode = "USD")))
        assertEquals("USD", f.tx.getAllTransactions().single().currencyCode)
        f.assertState(1, 900, 1, 200)
    }
    @Test fun followingPeriodCanBePaidWithItsOwnFreshSnapshot() = fixture { f ->
        assertTrue(f.pay(f.request()))
        assertTrue(f.pay(f.request(next = 300)))
        f.assertState(2, 800, 2, 300)
    }
    private fun fixture(block: suspend (Fixture) -> Unit) = runBlocking {
        val fixture = Fixture()
        try { fixture.seed(); block(fixture) } finally { fixture.close() }
    }
    private class Fixture : AutoCloseable {
        private val directory = Files.createTempDirectory("installment-atomic-")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${directory.resolve("qa.db")}", Properties().apply {
            setProperty("foreign_keys", "true"); setProperty("busy_timeout", "5000")
        })
        val db: FinTrackDatabase
        val tx: TransactionLocalDataSourceImpl
        val installments: InstallmentLocalDataSourceImpl
        val original = Installment(id = 1, title = "QA", totalAmount = 300, installmentAmount = 100,
            totalInstallments = 3, paidInstallments = 0, categoryId = 1, sourceId = 1, startDate = 100,
            nextDueDate = 100, frequency = InstallmentFrequency.MONTHLY, reminderEnabled = false)
        val transaction = Transaction(id = 0, amount = 100, categoryId = 1, sourceId = 1, type = TransactionType.EXPENSE)
        init {
            FinTrackDatabase.Schema.synchronous().create(driver)
            db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            tx = TransactionLocalDataSourceImpl(db); installments = InstallmentLocalDataSourceImpl(db)
        }
        suspend fun seed() {
            tx.insertFullCategory(Category(id = 1, name = "Expense", type = TransactionType.EXPENSE, colorId = 0, iconId = 0))
            tx.insertFullSource(Source(id = 1, name = "Source", balance = 1000, colorId = 0, iconId = 0))
            installments.insertFullInstallment(original)
        }
        suspend fun current() = installments.getInstallmentById(1)!!
        suspend fun edit(model: Installment) = installments.updateInstallment(model, emptyList(), emptyList())
        suspend fun request(next: Long = 200) = InstallmentPaymentRequest(current(), next)
        suspend fun pay(request: InstallmentPaymentRequest, transaction: Transaction? = this.transaction) =
            tx.completeInstallmentPayment(request, transaction)
        suspend fun assertState(count: Long, balance: Long, paid: Int, due: Long) {
            assertEquals(count, tx.getTransactionCount()); assertEquals(balance, tx.getSourceById(1)!!.balance)
            assertEquals(paid, current().paidInstallments); assertEquals(due, current().nextDueDate)
        }
        override fun close() {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(directory.resolve("qa.db$suffix"))
            Files.deleteIfExists(directory)
        }
    }
}

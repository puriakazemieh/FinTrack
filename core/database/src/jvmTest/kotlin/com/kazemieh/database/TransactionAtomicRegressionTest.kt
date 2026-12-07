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
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TransactionAtomicRegressionTest {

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

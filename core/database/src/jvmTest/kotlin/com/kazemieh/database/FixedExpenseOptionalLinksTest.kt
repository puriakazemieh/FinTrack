package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.*
import com.kazemieh.database.datasource.FixedExpenseLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class FixedExpenseOptionalLinksTest {
    @Test fun absentLinksRoundTripAcrossInsertUpdateAndFullUpsertWithoutLosingChildren() = fixture { db, expenses ->
        val original = FixedExpense(title = "No selected links", amount = 125, categoryId = 0, sourceId = 0,
            recurrence = RecurrenceType.MONTHLY, startDate = 1000, nextDueDate = 2000,
            currencyCode = "USD", reminderEnabled = false, tagIds = listOf(1), personIds = listOf(1))
        val id = expenses.insertFixedExpense(original)
        fun stored() = db.fixedExpenseQueries.getFixedExpenseById(id).executeAsOne()
        assertNull(stored().categoryId)
        assertNull(stored().sourceId)
        val saved = expenses.getFixedExpenseById(id)!!
        assertEquals(0L, saved.categoryId)
        assertEquals(0L, saved.sourceId)
        assertEquals("USD", saved.currencyCode)
        expenses.updateFixedExpense(saved.copy(categoryId = 1, sourceId = 1,
            tagIds = listOf(1), personIds = listOf(1)))
        assertEquals(1L, stored().categoryId)
        expenses.updateFixedExpense(saved.copy(title = "Unselected again", tagIds = listOf(1), personIds = listOf(1)))
        assertNull(stored().categoryId)
        assertNull(stored().sourceId)
        expenses.insertFullFixedExpense(saved.copy(title = "Imported metadata"))
        assertNull(stored().categoryId)
        assertNull(stored().sourceId)
        assertEquals(listOf(1L), db.fixedExpenseTagQueries.getTagsForFixedExpense(id).awaitAsList().map { it.id })
        assertEquals(listOf(1L), db.fixedExpensePersonQueries.getPersonsForFixedExpense(id).awaitAsList().map { it.id })
        assertEquals(0L, expenses.getAllFixedExpenses().single().sourceId)
        assertEquals(0L, expenses.observeAllFixedExpenses().first().single().categoryId)
        assertEquals(0L, expenses.observeFixedExpensesFiltered("Imported", emptyList(), emptyList(), emptyList(), emptyList())
            .first().single().sourceId)
    }

    @Test fun invalidNonzeroReferencesAreNotReclassifiedAsUnselected() = fixture { _, expenses ->
        val original = FixedExpense(title = "Invalid link", amount = 1, categoryId = 1, sourceId = 1,
            recurrence = RecurrenceType.ONCE, startDate = 1000, nextDueDate = 2000, reminderEnabled = false)
        for (invalid in listOf(-1L, 999L)) {
            assertFailsWith<Exception> { expenses.insertFixedExpense(original.copy(sourceId = invalid)) }
            assertFailsWith<Exception> { expenses.insertFixedExpense(original.copy(categoryId = invalid)) }
        }
        assertEquals(0, expenses.getAllFixedExpenses().size)
    }

    private fun fixture(block: suspend (FinTrackDatabase, FixedExpenseLocalDataSourceImpl) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("fixed-optional-links-")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${directory.resolve("qa.db")}", Properties().apply { setProperty("foreign_keys", "true") })
        try {
            FinTrackDatabase.Schema.synchronous().create(driver)
            val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            val parents = TransactionLocalDataSourceImpl(db)
            parents.insertFullSource(Source(id = 1, name = "Owned", balance = 1000, colorId = 0, iconId = 0))
            parents.insertFullCategory(Category(id = 1, name = "Owned", type = TransactionType.EXPENSE, colorId = 0, iconId = 0))
            parents.insertFullTag(Tag(id = 1, name = "Owned", colorId = 0, iconId = 0))
            parents.insertFullPerson(Person(id = 1, name = "Owned"))
            block(db, FixedExpenseLocalDataSourceImpl(db))
        } finally {
            driver.close()
            for (suffix in listOf("", "-wal", "-shm", "-journal")) Files.deleteIfExists(directory.resolve("qa.db$suffix"))
            Files.deleteIfExists(directory)
        }
    }
}

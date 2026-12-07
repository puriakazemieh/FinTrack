package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.TransactionType
import com.kazemieh.database.datasource.InstallmentLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InstallmentInsertIdentityTest {
    @Test fun noRelationsReturnsInstallmentId() = assertIdentity(emptyList(), emptyList())
    @Test fun tagRelationsDoNotShadowInstallmentId() = assertIdentity(listOf(1L, 2L), emptyList())
    @Test fun personRelationsDoNotShadowInstallmentId() = assertIdentity(emptyList(), listOf(1L, 2L, 3L))
    @Test fun mixedRelationsKeepInstallmentIdentityAndAssociations() = assertIdentity(listOf(1L, 2L), listOf(1L, 2L))

    @Test fun invalidRelationRollsBackInstallmentBeforeRetry() = fixture { db, installments ->
        val failed = runCatching {
            installments.insertInstallment(sampleInstallment(), tagIds = listOf(1L), personIds = listOf(999L))
        }
        assertTrue(failed.isFailure)
        assertNull(installments.getInstallmentById(101L))
        assertTrue(db.installmentTagQueries.getTagsForInstallment(101L).awaitAsList().isEmpty())

        val id = installments.insertInstallment(sampleInstallment(), tagIds = listOf(1L), personIds = listOf(1L))
        assertEquals(101L, id)
        assertEquals(listOf(1L), db.installmentTagQueries.getTagsForInstallment(id).awaitAsList().map { it.id })
        assertEquals(listOf(1L), db.installmentPersonQueries.getPersonsForInstallment(id).awaitAsList().map { it.id })
    }

    private fun assertIdentity(tags: List<Long>, persons: List<Long>) = fixture { db, installments ->
        val id = installments.insertInstallment(sampleInstallment(), tagIds = tags, personIds = persons)
        assertEquals(101L, id, "Return the installment ID rather than join-table rowid")
        assertEquals("Car Loan", installments.getInstallmentById(id)!!.title)
        assertEquals(tags.sorted(), db.installmentTagQueries.getTagsForInstallment(id).awaitAsList().map { it.id }.sorted())
        assertEquals(persons.sorted(), db.installmentPersonQueries.getPersonsForInstallment(id).awaitAsList().map { it.id }.sorted())
    }

    private fun sampleInstallment() = Installment(
        id = 0L,
        title = "Car Loan",
        totalAmount = 12_000_000L,
        installmentAmount = 1_000_000L,
        totalInstallments = 12,
        paidInstallments = 0,
        categoryId = 1L,
        sourceId = 1L,
        startDate = 1700000000000L,
        nextDueDate = 1702592000000L,
        frequency = InstallmentFrequency.MONTHLY
    )

    private fun fixture(block: suspend (FinTrackDatabase, InstallmentLocalDataSourceImpl) -> Unit) = runBlocking {
        val dir = Files.createTempDirectory("installment-identity-")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dir.resolve("qa.db")}", Properties().apply { setProperty("foreign_keys", "true") })
        try {
            FinTrackDatabase.Schema.synchronous().create(driver)
            val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            val tx = TransactionLocalDataSourceImpl(db)
            val installments = InstallmentLocalDataSourceImpl(db)
            tx.insertFullSource(Source(id = 1L, name = "Card", balance = 10_000L, colorId = 1, iconId = 1))
            tx.insertFullCategory(Category(id = 1L, name = "Loan", type = TransactionType.EXPENSE, colorId = 1, iconId = 1))
            for (id in 1L..2L) tx.insertFullTag(Tag(id = id, name = "Tag $id", colorId = 1, iconId = 1))
            for (id in 1L..3L) tx.insertFullPerson(Person(id = id, name = "Person $id"))
            installments.insertFullInstallment(sampleInstallment().copy(id = 100L, title = "Seeded"))
            block(db, installments)
        } finally {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(dir.resolve("qa.db$suffix"))
            Files.deleteIfExists(dir)
        }
    }
}

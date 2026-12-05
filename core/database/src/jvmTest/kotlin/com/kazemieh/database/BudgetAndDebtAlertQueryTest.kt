package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Check
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.database.datasource.BudgetLocalDataSourceImpl
import com.kazemieh.database.datasource.CheckLocalDataSourceImpl
import com.kazemieh.database.datasource.DebtLocalDataSourceImpl
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BudgetAndDebtAlertQueryTest {

    @Test
    fun observeBudgetsWithProgressUsesEachBudgetsOwnPeriodRangeAndExcludesDeleted() = fixture { db, transactions, budgets, _, _ ->
        val tz = TimeZone.currentSystemDefault()
        val yearStart = LocalDateTime(2026, 3, 21, 0, 0, 0).toInstant(tz).toEpochMilliseconds()
        val yearEnd = LocalDateTime(2027, 3, 20, 23, 59, 59).toInstant(tz).toEpochMilliseconds()
        // Monthly budget starting in Azar 1405 (2026-11-22)
        val azarStart = LocalDateTime(2026, 11, 22, 0, 0, 0).toInstant(tz).toEpochMilliseconds()
        val insideAzar = LocalDateTime(2026, 11, 29, 12, 0, 0).toInstant(tz).toEpochMilliseconds()
        val earlierMonth = LocalDateTime(2026, 10, 25, 12, 0, 0).toInstant(tz).toEpochMilliseconds()

        val monthlyId = budgets.addBudget(
            Budget(
                categoryId = 1L,
                amount = 100_000L,
                period = BudgetPeriod.MONTHLY,
                startAt = azarStart
            )
        )

        // Transaction inside Azar
        transactions.addTransactionWithBalance(
            transaction = Transaction(
                id = 0L,
                amount = 40_000L,
                sourceId = 1L,
                categoryId = 1L,
                type = TransactionType.EXPENSE,
                timeStamp = insideAzar,
                date = "1405/09/08"
            ),
            tagIds = emptyList(),
            personIds = emptyList(),
            balanceDeltas = mapOf(1L to -40_000L)
        )
        // Soft-deleted transaction inside Azar (must be ignored)
        val deletedTx = Transaction(
            id = 0L,
            amount = 25_000L,
            sourceId = 1L,
            categoryId = 1L,
            type = TransactionType.EXPENSE,
            timeStamp = insideAzar,
            date = "1405/09/08"
        )
        val deletedTxId = transactions.addTransactionWithBalance(
            transaction = deletedTx,
            tagIds = emptyList(),
            personIds = emptyList(),
            balanceDeltas = mapOf(1L to -25_000L)
        )
        transactions.deleteTransactionWithBalance(deletedTx.copy(id = deletedTxId), mapOf(1L to 25_000L))

        // Transaction in Aban (must NOT count toward Azar's monthly budget even when observing THIS_YEAR)
        transactions.addTransactionWithBalance(
            transaction = Transaction(
                id = 0L,
                amount = 55_000L,
                sourceId = 1L,
                categoryId = 1L,
                type = TransactionType.EXPENSE,
                timeStamp = earlierMonth,
                date = "1405/08/03"
            ),
            tagIds = emptyList(),
            personIds = emptyList(),
            balanceDeltas = mapOf(1L to -55_000L)
        )

        val observedInYear = budgets.observeBudgetsWithProgress(yearStart, yearEnd).first()
        assertEquals(1, observedInYear.size)
        assertEquals(monthlyId, observedInYear.single().budget.id)
        assertEquals(40_000L, observedInYear.single().spentAmount)
    }

    @Test
    fun annualAndFilteredBudgetsMatchAcrossFullPeriodAndPreserveCurrency() = fixture { db, transactions, budgets, _, _ ->
        val tz = TimeZone.currentSystemDefault()
        val yearStart = LocalDateTime(2026, 3, 21, 0, 0, 0).toInstant(tz).toEpochMilliseconds()
        val txTime = LocalDateTime(2026, 11, 29, 10, 0, 0).toInstant(tz).toEpochMilliseconds()

        val annualId = budgets.addBudget(
            Budget(
                categoryId = 1L,
                amount = 180_000L,
                period = BudgetPeriod.YEARLY,
                startAt = yearStart,
                sourceId = 1L,
                tagIds = listOf(1L),
                personIds = listOf(1L),
                isAlertEnabled = true,
                currencyCode = "USD"
            )
        )

        transactions.addTransactionWithBalance(
            transaction = Transaction(
                id = 0L,
                amount = 150_000L,
                sourceId = 1L,
                categoryId = 1L,
                type = TransactionType.EXPENSE,
                timeStamp = txTime,
                date = "1405/09/08",
                currencyCode = "USD"
            ),
            tagIds = listOf(1L),
            personIds = listOf(1L),
            balanceDeltas = mapOf(1L to -150_000L)
        )

        val matched = budgets.getMatchingBudgetsWithProgress(
            categoryId = 1L,
            transactionTimeMillis = txTime,
            sourceId = 1L,
            tagIds = listOf(1L),
            personIds = listOf(1L)
        )
        assertEquals(1, matched.size)
        assertEquals(annualId, matched.single().budget.id)
        assertEquals(150_000L, matched.single().spentAmount)
        assertEquals("USD", matched.single().budget.currencyCode)
        assertTrue(matched.single().progress >= 0.8f)

        val byId = budgets.getBudgetWithProgressById(annualId)
        assertNotNull(byId)
        assertEquals(listOf(1L), byId.budget.tagIds)
        assertEquals(listOf(1L), byId.budget.personIds)
        assertEquals(1L, byId.budget.sourceId)
        assertEquals("USD", byId.budget.currencyCode)

        val wrongSource = budgets.getMatchingBudgetsWithProgress(
            categoryId = 1L,
            transactionTimeMillis = txTime,
            sourceId = 2L,
            tagIds = listOf(1L),
            personIds = listOf(1L)
        )
        assertTrue(wrongSource.isEmpty())
    }

    @Test
    fun insertDebtWithTagsReturnsParentDebtIdAndPreservesCurrency() = fixture { _, _, _, debts, checks ->
        debts.insertDebt(
            Debt(
                personId = 1L,
                amount = 50_000L,
                type = DebtType.OWED_BY_ME,
                date = 1_000L,
                currencyCode = "USD"
            ),
            tagIds = emptyList()
        )
        val idWithTags = debts.insertDebt(
            Debt(
                personId = 1L,
                amount = 90_000L,
                type = DebtType.OWED_TO_ME,
                date = 2_000L,
                dueDate = 3_000L,
                reminderEnabled = true,
                currencyCode = "EUR"
            ),
            tagIds = listOf(1L, 2L)
        )
        assertEquals(2L, idWithTags)
        val savedDebt = debts.getDebtById(idWithTags)
        assertNotNull(savedDebt)
        assertEquals(90_000L, savedDebt.amount)
        assertEquals("EUR", savedDebt.currencyCode)

        val checkId = checks.insertCheck(
            Check(
                amount = 120_000L,
                date = 1_000L,
                dueDate = 2_000L,
                personId = 1L,
                currencyCode = "EUR"
            )
        )
        val savedCheck = checks.getCheckById(checkId)
        assertNotNull(savedCheck)
        assertEquals("EUR", savedCheck.currencyCode)
    }

    private fun fixture(
        block: suspend (
            FinTrackDatabase,
            TransactionLocalDataSourceImpl,
            BudgetLocalDataSourceImpl,
            DebtLocalDataSourceImpl,
            CheckLocalDataSourceImpl
        ) -> Unit
    ) = runBlocking {
        val directory = Files.createTempDirectory("budget-debt-alert-")
        val driver = JdbcSqliteDriver(
            "jdbc:sqlite:" + directory.resolve("qa.db"),
            Properties().apply { setProperty("foreign_keys", "true") }
        )
        try {
            FinTrackDatabase.Schema.synchronous().create(driver)
            val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            val transactions = TransactionLocalDataSourceImpl(db)
            val budgets = BudgetLocalDataSourceImpl(db)
            val debts = DebtLocalDataSourceImpl(db)
            val checks = CheckLocalDataSourceImpl(db)
            transactions.insertFullSource(Source(id = 1L, name = "Card 1", balance = 500_000L, colorId = 1, iconId = 1))
            transactions.insertFullSource(Source(id = 2L, name = "Card 2", balance = 500_000L, colorId = 1, iconId = 1))
            transactions.insertFullCategory(Category(id = 1L, name = "Food", type = TransactionType.EXPENSE, colorId = 1, iconId = 1))
            transactions.insertFullTag(Tag(id = 1L, name = "Tag 1", colorId = 1, iconId = 1))
            transactions.insertFullTag(Tag(id = 2L, name = "Tag 2", colorId = 1, iconId = 1))
            transactions.insertFullPerson(Person(id = 1L, name = "Person 1"))
            block(db, transactions, budgets, debts, checks)
        } finally {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(directory.resolve("qa.db$suffix"))
            Files.deleteIfExists(directory)
        }
    }
}

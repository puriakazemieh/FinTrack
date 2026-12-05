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
    fun annualBudgetAggregatesAcrossMonthsAndMatchesAlongsideMonthlyBudget() = fixture { _, transactions, budgets, _, _ ->
        val tz = TimeZone.currentSystemDefault()
        val yearStart = LocalDateTime(2026, 3, 21, 0, 0, 0).toInstant(tz).toEpochMilliseconds()
        val abanTime = LocalDateTime(2026, 10, 25, 12, 0, 0).toInstant(tz).toEpochMilliseconds()
        val azarStart = LocalDateTime(2026, 11, 22, 0, 0, 0).toInstant(tz).toEpochMilliseconds()
        val azarTime = LocalDateTime(2026, 12, 5, 12, 0, 0).toInstant(tz).toEpochMilliseconds()

        val annualId = budgets.addBudget(
            Budget(
                categoryId = 1L,
                amount = 180_000L,
                period = BudgetPeriod.YEARLY,
                startAt = yearStart,
                sourceId = 1L,
                isAlertEnabled = true
            )
        )
        val monthlyId = budgets.addBudget(
            Budget(
                categoryId = 1L,
                amount = 20_000L,
                period = BudgetPeriod.MONTHLY,
                startAt = azarStart,
                sourceId = 1L,
                isAlertEnabled = true
            )
        )

        // Prior month expenses on source 1 (137,000) + wrong-source expense in Azar (50,000 on source 2)
        transactions.addTransactionWithBalance(
            Transaction(id = 0L, amount = 137_000L, sourceId = 1L, categoryId = 1L, type = TransactionType.EXPENSE, timeStamp = abanTime, date = "1405/08/03"),
            emptyList(), emptyList(), mapOf(1L to -137_000L)
        )
        transactions.addTransactionWithBalance(
            Transaction(id = 0L, amount = 50_000L, sourceId = 2L, categoryId = 1L, type = TransactionType.EXPENSE, timeStamp = azarTime, date = "1405/09/14"),
            emptyList(), emptyList(), mapOf(2L to -50_000L)
        )

        // Matching Azar expense (17,000) pushes annual to 154,000 (85%) and monthly to 17,000 (85%)
        transactions.addTransactionWithBalance(
            Transaction(id = 0L, amount = 17_000L, sourceId = 1L, categoryId = 1L, type = TransactionType.EXPENSE, timeStamp = azarTime, date = "1405/09/14"),
            emptyList(), emptyList(), mapOf(1L to -17_000L)
        )

        val matched = budgets.getMatchingBudgetsWithProgress(1L, azarTime, 1L, emptyList(), emptyList())
            .associateBy { it.budget.id }
        assertEquals(2, matched.size)
        assertEquals(154_000L, matched[annualId]?.spentAmount)
        assertEquals(85, matched[annualId]?.exactPercentage())
        assertEquals(17_000L, matched[monthlyId]?.spentAmount)
        assertEquals(85, matched[monthlyId]?.exactPercentage())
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

    @Test
    fun migration37To38BackfillsLegacySeriesAndSeriesDeleteKeepsOtherSeriesAndTransactions() = runBlocking {
        val directory = Files.createTempDirectory("budget-series-migration-")
        val url = "jdbc:sqlite:" + directory.resolve("legacy37.db")
        val driver = JdbcSqliteDriver(
            url,
            Properties().apply { setProperty("foreign_keys", "true") }
        )
        try {
            driver.execute(null, "CREATE TABLE category(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL DEFAULT '', description TEXT NOT NULL DEFAULT '', type INTEGER NOT NULL DEFAULT 0, colorId INTEGER NOT NULL DEFAULT 1, iconId INTEGER NOT NULL DEFAULT 1, position INTEGER NOT NULL DEFAULT 0, parentId INTEGER, isDefault INTEGER NOT NULL DEFAULT 0, updatedAt INTEGER NOT NULL DEFAULT 0, syncStatus INTEGER NOT NULL DEFAULT 0)", 0)
            driver.execute(null, "CREATE TABLE source(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL DEFAULT '', balance INTEGER NOT NULL DEFAULT 0, colorId INTEGER NOT NULL DEFAULT 1, iconId INTEGER NOT NULL DEFAULT 1, position INTEGER NOT NULL DEFAULT 0, cardNumber TEXT, iban TEXT, bankName TEXT, isDefault INTEGER NOT NULL DEFAULT 0, updatedAt INTEGER NOT NULL DEFAULT 0, syncStatus INTEGER NOT NULL DEFAULT 0, currencyCode TEXT NOT NULL DEFAULT 'IRT', smsSender TEXT)", 0)
            driver.execute(null, "CREATE TABLE transactions(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, amount INTEGER NOT NULL, amountTransfer INTEGER NOT NULL DEFAULT 0, categoryId INTEGER NOT NULL, sourceId INTEGER NOT NULL, sourceEndId INTEGER, relatedDebtId INTEGER, description TEXT NOT NULL DEFAULT '', photoPath TEXT, timeStamp INTEGER NOT NULL, date TEXT NOT NULL DEFAULT '', type INTEGER NOT NULL DEFAULT 0, updatedAt INTEGER NOT NULL DEFAULT 0, syncStatus INTEGER NOT NULL DEFAULT 0, currencyCode TEXT NOT NULL DEFAULT 'IRT')", 0)
            driver.execute(null, "CREATE TABLE transaction_tag(transactionId INTEGER NOT NULL, tagId INTEGER NOT NULL, PRIMARY KEY(transactionId, tagId))", 0)
            driver.execute(null, "CREATE TABLE transaction_person(transactionId INTEGER NOT NULL, personId INTEGER NOT NULL, PRIMARY KEY(transactionId, personId))", 0)
            driver.execute(null, """
                CREATE TABLE budget (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    categoryId INTEGER NOT NULL,
                    amount INTEGER NOT NULL,
                    period TEXT NOT NULL,
                    startAt INTEGER NOT NULL,
                    tagIds TEXT,
                    sourceId INTEGER,
                    personIds TEXT,
                    isAlertEnabled INTEGER NOT NULL DEFAULT 1,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0,
                    currencyCode TEXT NOT NULL DEFAULT 'IRT',
                    FOREIGN KEY (categoryId) REFERENCES category(id) ON DELETE CASCADE,
                    FOREIGN KEY (sourceId) REFERENCES source(id) ON DELETE SET NULL
                )
            """.trimIndent(), 0)

            driver.execute(null, "INSERT INTO category(id, name, type) VALUES(6, 'Food', 1)", 0)
            driver.execute(null, "INSERT INTO source(id, name, balance) VALUES(1, 'Main Card', 500000), (2, 'Second Card', 300000)", 0)
            driver.execute(null, "INSERT INTO transactions(id, amount, categoryId, sourceId, timeStamp, date, type, syncStatus) VALUES(101, 45000, 6, 1, 1790500000000, '1405/07/05', 1, 0)", 0)

            // Two legacy monthly budgets in category 6 (Mehr & Aban) -> same legacy series
            driver.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt, tagIds, sourceId, personIds, isAlertEnabled, updatedAt, syncStatus, currencyCode) VALUES(1, 6, 180000, 'MONTHLY', 1790022600000, NULL, NULL, NULL, 1, 100, 1, 'IRT')", 0)
            driver.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt, tagIds, sourceId, personIds, isAlertEnabled, updatedAt, syncStatus, currencyCode) VALUES(2, 6, 180000, 'MONTHLY', 1792614600000, NULL, NULL, NULL, 1, 200, 1, 'IRT')", 0)
            // Distinct series in SAME category 6 (yearly & sourceId=2 monthly)
            driver.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt, tagIds, sourceId, personIds, isAlertEnabled, updatedAt, syncStatus, currencyCode) VALUES(3, 6, 2000000, 'YEARLY', 1774038600000, NULL, NULL, NULL, 1, 300, 1, 'IRT')", 0)
            driver.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt, tagIds, sourceId, personIds, isAlertEnabled, updatedAt, syncStatus, currencyCode) VALUES(4, 6, 90000, 'MONTHLY', 1792614600000, NULL, 2, NULL, 1, 400, 1, 'USD')", 0)
            driver.execute(null, "PRAGMA user_version=37", 0)

            FinTrackDatabase.Schema.synchronous().migrate(driver, 37, 38)

            val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            val budgets = BudgetLocalDataSourceImpl(db)
            val txSource = TransactionLocalDataSourceImpl(db)

            val migratedAll = budgets.getAllBudgets().sortedBy { it.id }
            assertEquals(4, migratedAll.size)
            val b1 = migratedAll[0]
            val b2 = migratedAll[1]
            val b3 = migratedAll[2]
            val b4 = migratedAll[3]
            assertEquals(b1.seriesId, b2.seriesId)
            assertTrue(b1.seriesId.isNotBlank())
            assertTrue(b3.seriesId != b1.seriesId)
            assertTrue(b4.seriesId != b1.seriesId)
            assertEquals("USD", b4.currencyCode)

            // Deleting series of b1 deletes ONLY b1 and b2, keeping b3, b4, and historical transaction 101 intact
            budgets.deleteBudgetsBySeriesId(b1.seriesId)

            val remaining = budgets.getAllBudgets().sortedBy { it.id }
            assertEquals(listOf(3L, 4L), remaining.map { it.id })
            val allTransactions = txSource.getAllTransactions()
            assertEquals(listOf(101L), allTransactions.map { it.id })
            assertEquals(45_000L, allTransactions.single().amount)
        } finally {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(directory.resolve("legacy37.db$suffix"))
            Files.deleteIfExists(directory)
        }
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

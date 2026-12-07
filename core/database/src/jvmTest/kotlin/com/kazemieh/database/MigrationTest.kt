package com.kazemieh.database

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.sql.DriverManager
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MigrationTest {

    @Test
    fun `test all database migrations execute successfully`() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        FinTrackDatabase.Schema.synchronous().create(driver)
        FinTrackDatabase(
            driver = driver,
            assetAdapter = com.kazemieh.database.Asset.Adapter(
                typeAdapter = app.cash.sqldelight.EnumColumnAdapter()
            ),
            rate_cacheAdapter = com.kazemieh.database.Rate_cache.Adapter(
                typeAdapter = app.cash.sqldelight.EnumColumnAdapter()
            )
        )
        driver.close()
    }

    @Test
    fun `populated v32 schema migrates to v38 preserving financial records, balances, and integrity`() {
        val directory = Files.createTempDirectory("fintrack-migration-32-38-")
        val url = "jdbc:sqlite:" + directory.resolve("legacy32.db")
        val driver = JdbcSqliteDriver(url, Properties().apply { setProperty("foreign_keys", "true") })
        try {
            // Legacy v32 tables (pre-ignoredAt sms_draft, pre-reminderEnabled fixed_expense, pre-seriesId budget)
            driver.execute(null, """
                CREATE TABLE category (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    description TEXT,
                    type INTEGER NOT NULL,
                    colorId INTEGER NOT NULL DEFAULT 1,
                    iconId INTEGER NOT NULL DEFAULT 1,
                    position INTEGER NOT NULL DEFAULT 0,
                    parentId INTEGER REFERENCES category(id),
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0,
                    isDefault INTEGER NOT NULL DEFAULT 0
                )
            """.trimIndent(), 0)
            driver.execute(null, """
                CREATE TABLE source (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    balance INTEGER NOT NULL DEFAULT 0,
                    cardNumber TEXT,
                    description TEXT,
                    type INTEGER NOT NULL,
                    colorId INTEGER NOT NULL DEFAULT 1,
                    iconId INTEGER NOT NULL DEFAULT 1,
                    shabaNumber TEXT,
                    accountNumber TEXT,
                    cvv2 TEXT,
                    expirationMonth TEXT,
                    expirationYear TEXT,
                    branchCode TEXT,
                    branchName TEXT,
                    position INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0,
                    currencyCode TEXT NOT NULL DEFAULT 'IRT',
                    isDefault INTEGER NOT NULL DEFAULT 0,
                    smsSender TEXT
                )
            """.trimIndent(), 0)
            driver.execute(null, """
                CREATE TABLE tag (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    description TEXT,
                    colorId INTEGER NOT NULL DEFAULT 1,
                    iconId INTEGER NOT NULL DEFAULT 1,
                    position INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0
                )
            """.trimIndent(), 0)
            driver.execute(null, """
                CREATE TABLE person (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    description TEXT,
                    position INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0
                )
            """.trimIndent(), 0)
            driver.execute(null, """
                CREATE TABLE transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    amount INTEGER NOT NULL,
                    amountTransfer INTEGER,
                    categoryId INTEGER NOT NULL,
                    sourceId INTEGER NOT NULL,
                    sourceEndId INTEGER,
                    relatedDebtId INTEGER,
                    description TEXT,
                    photoPath TEXT,
                    timeStamp INTEGER NOT NULL,
                    type INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0,
                    currencyCode TEXT NOT NULL DEFAULT 'IRT',
                    FOREIGN KEY (categoryId) REFERENCES category(id) ON DELETE CASCADE,
                    FOREIGN KEY (sourceId) REFERENCES source(id) ON DELETE CASCADE,
                    FOREIGN KEY (sourceEndId) REFERENCES source(id) ON DELETE CASCADE
                )
            """.trimIndent(), 0)
            driver.execute(null, """
                CREATE TABLE sms_draft (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    sender TEXT NOT NULL,
                    body TEXT NOT NULL,
                    amount INTEGER NOT NULL,
                    bankName TEXT NOT NULL,
                    type INTEGER NOT NULL,
                    sourceId INTEGER,
                    sourceIdentifier TEXT,
                    timeStamp INTEGER NOT NULL,
                    date TEXT NOT NULL,
                    categoryId INTEGER,
                    confidence INTEGER NOT NULL DEFAULT 100,
                    isUsed INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY (sourceId) REFERENCES source(id) ON DELETE SET NULL,
                    FOREIGN KEY (categoryId) REFERENCES category(id) ON DELETE SET NULL
                )
            """.trimIndent(), 0)
            driver.execute(null, """
                CREATE TABLE fixed_expense (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL DEFAULT '',
                    amount INTEGER NOT NULL,
                    categoryId INTEGER NOT NULL,
                    sourceId INTEGER NOT NULL,
                    description TEXT,
                    recurrence TEXT NOT NULL,
                    startDate INTEGER NOT NULL,
                    nextDueDate INTEGER NOT NULL,
                    endDate INTEGER,
                    isAutoPostEnabled INTEGER NOT NULL DEFAULT 0,
                    isActive INTEGER NOT NULL DEFAULT 1,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    syncStatus INTEGER NOT NULL DEFAULT 0,
                    currencyCode TEXT NOT NULL DEFAULT 'IRT',
                    FOREIGN KEY (categoryId) REFERENCES category(id) ON DELETE CASCADE,
                    FOREIGN KEY (sourceId) REFERENCES source(id) ON DELETE CASCADE
                )
            """.trimIndent(), 0)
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

            // Seed legacy rows
            driver.execute(null, "INSERT INTO category(id, name, type, position, updatedAt, syncStatus, isDefault) VALUES (1, 'Food', 2, 0, 100, 0, 1)", 0)
            driver.execute(null, "INSERT INTO category(id, name, type, position, updatedAt, syncStatus, isDefault) VALUES (2, 'Transport', 2, 2, 100, 0, 1)", 0)
            driver.execute(null, "INSERT INTO source(id, name, balance, type, position, updatedAt, syncStatus, currencyCode, isDefault) VALUES (1, 'Main Card', 2500000, 1, 0, 100, 0, 'IRT', 1)", 0)
            driver.execute(null, "INSERT INTO transactions(id, amount, amountTransfer, categoryId, sourceId, description, timeStamp, type, updatedAt, syncStatus, currencyCode) VALUES (10, 50000, 0, 1, 1, 'Legacy expense', 1700000000000, 2, 100, 0, 'IRT')", 0)
            driver.execute(null, "INSERT INTO sms_draft(id, sender, body, amount, bankName, type, sourceId, timeStamp, date, categoryId) VALUES (5, 'Bank', 'Paid 100000', 100000, 'Blu', 2, 1, 1700000000000, '1403/08/10', 1)", 0)
            driver.execute(null, "INSERT INTO fixed_expense(id, title, amount, categoryId, sourceId, recurrence, startDate, nextDueDate, isAutoPostEnabled, isActive, currencyCode) VALUES (7, 'Rent', 1200000, 1, 1, 'MONTHLY', 1700000000000, 1702592000000, 1, 1, 'IRT')", 0)
            driver.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt, sourceId, tagIds, personIds, isAlertEnabled, currencyCode) VALUES (3, 1, 500000, 'MONTHLY', 1700000000000, 1, '1,2', NULL, 1, 'IRT')", 0)
            driver.execute(null, "PRAGMA user_version=32", 0)

            FinTrackDatabase.Schema.synchronous().migrate(driver, 32, 38)

            DriverManager.getConnection(url).use { conn ->
                conn.createStatement().use { st ->
                    // Foreign key integrity clean
                    st.executeQuery("PRAGMA foreign_key_check").use { rs ->
                        assertTrue(!rs.next(), "Migration introduced foreign key violations")
                    }
                    // Transaction & balance preserved
                    st.executeQuery("SELECT amount, description, currencyCode FROM transactions WHERE id = 10").use { rs ->
                        assertTrue(rs.next())
                        assertEquals(50000L, rs.getLong("amount"))
                        assertEquals("Legacy expense", rs.getString("description"))
                        assertEquals("IRT", rs.getString("currencyCode"))
                    }
                    st.executeQuery("SELECT balance FROM source WHERE id = 1").use { rs ->
                        assertTrue(rs.next())
                        assertEquals(2500000L, rs.getLong("balance"))
                    }
                    // Duplicate defaults deduplicated: id=1 kept, id=2 cleared
                    st.executeQuery("SELECT id, isDefault FROM category ORDER BY id").use { rs ->
                        assertTrue(rs.next()); assertEquals(1L, rs.getLong("isDefault"))
                        assertTrue(rs.next()); assertEquals(0L, rs.getLong("isDefault"))
                    }
                    // fixed_expense has reminderEnabled = 1 default
                    st.executeQuery("SELECT reminderEnabled, reminderTime FROM fixed_expense WHERE id = 7").use { rs ->
                        assertTrue(rs.next())
                        assertEquals(1L, rs.getLong("reminderEnabled"))
                        assertEquals(null, rs.getObject("reminderTime"))
                    }
                    // sms_draft has ignoredAt = NULL
                    st.executeQuery("SELECT ignoredAt FROM sms_draft WHERE id = 5").use { rs ->
                        assertTrue(rs.next())
                        assertEquals(null, rs.getObject("ignoredAt"))
                    }
                    // budget has deterministic seriesId
                    st.executeQuery("SELECT seriesId FROM budget WHERE id = 3").use { rs ->
                        assertTrue(rs.next())
                        assertEquals("1|MONTHLY|1|1,2|", rs.getString("seriesId"))
                    }
                    // fixed_expense_posting table created
                    st.executeQuery("SELECT COUNT(*) FROM fixed_expense_posting").use { rs ->
                        assertTrue(rs.next())
                        assertEquals(0L, rs.getLong(1))
                    }
                }
            }
        } finally {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(directory.resolve("legacy32.db$suffix"))
            Files.deleteIfExists(directory)
        }
    }
}

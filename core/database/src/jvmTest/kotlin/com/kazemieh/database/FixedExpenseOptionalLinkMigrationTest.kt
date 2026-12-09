package com.kazemieh.database

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.sql.DriverManager
import java.util.Properties
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FixedExpenseOptionalLinkMigrationTest {
    @Test fun upgradeNormalizesOnlyMissingZeroLinksAndPreservesChildrenReceiptsAndSequence() = legacy { driver, url ->
        val old = rows(url, "fixed_expense")
        val preserved = listOf("source", "category", "tag", "person", "marker", "fixed_expense_tag",
            "fixed_expense_person", "fixed_expense_posting", "sqlite_sequence").associateWith { rows(url, it) }
        migrate(driver)
        assertEquals(old.map { if (it["id"] == "1") it + mapOf("sourceId" to null, "categoryId" to null) else it }, rows(url, "fixed_expense"))
        assertEquals(preserved, preserved.keys.associateWith { rows(url, it) })
        DriverManager.getConnection(url).use { c -> c.createStatement().use { q ->
            q.executeQuery("PRAGMA foreign_key_check").use { assertTrue(!it.next()) }
            q.executeQuery("PRAGMA integrity_check").use { assertTrue(it.next()); assertEquals("ok", it.getString(1)) }
        } }
        driver.execute(null, "INSERT INTO fixed_expense(title,amount,recurrence,startDate,nextDueDate) VALUES('New absent',5,'ONCE',1,2)", 0)
        assertEquals("101", rows(url, "fixed_expense").last()["id"])
    }

    @Test fun existingZeroParentsAreNotGuessedAway() = legacy(zeroParents = true) { driver, url ->
        val old = rows(url, "fixed_expense")
        migrate(driver)
        assertEquals(old, rows(url, "fixed_expense"))
    }

    @Test fun invalidPositiveChildRollsBackTheWholeMigrationWithoutErasingData() = legacy(badChild = true) { driver, url ->
        val names = listOf("fixed_expense", "fixed_expense_tag", "fixed_expense_person", "fixed_expense_posting", "sqlite_sequence", "marker")
        val old = names.associateWith { rows(url, it) }
        val failure = assertFailsWith<Exception> { migrate(driver) }
        assertTrue(failure.message.orEmpty().contains("FOREIGN KEY constraint failed"))
        assertEquals(old, names.associateWith { rows(url, it) })
        DriverManager.getConnection(url).use { c -> c.createStatement().use { q ->
            q.executeQuery("SELECT name FROM sqlite_master WHERE name LIKE '_fixed_expense_38_%'").use { assertTrue(!it.next()) }
        } }
    }

    private fun migrate(driver: JdbcSqliteDriver) = runBlocking {
        val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
        db.transaction {
            FinTrackDatabase.Schema.synchronous().migrate(driver, 38, 39)
        }
    }

    private fun legacy(zeroParents: Boolean = false, badChild: Boolean = false,
        block: (JdbcSqliteDriver, String) -> Unit) {
        val directory = Files.createTempDirectory("fixed-optional-migration-")
        val url = "jdbc:sqlite:${directory.resolve("qa.db")}"
        var driver = JdbcSqliteDriver(url, Properties().apply { setProperty("foreign_keys", "false") })
        fun sql(value: String) { driver.execute(null, value, 0) }
        try {
            for (name in listOf("category", "source", "tag", "person")) {
                sql("CREATE TABLE $name(id INTEGER PRIMARY KEY)")
                sql("INSERT INTO $name VALUES(1)")
            }
            if (zeroParents) { sql("INSERT INTO category VALUES(0)"); sql("INSERT INTO source VALUES(0)") }
            sql("CREATE TABLE marker(id INTEGER PRIMARY KEY,value TEXT)")
            sql("INSERT INTO marker VALUES(1,'untouched')")
            sql("""CREATE TABLE fixed_expense (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL DEFAULT '', amount INTEGER NOT NULL,
                categoryId INTEGER NOT NULL, sourceId INTEGER NOT NULL, description TEXT, recurrence TEXT NOT NULL,
                startDate INTEGER NOT NULL,nextDueDate INTEGER NOT NULL,endDate INTEGER,
                isAutoPostEnabled INTEGER NOT NULL DEFAULT 0,isActive INTEGER NOT NULL DEFAULT 1,
                updatedAt INTEGER NOT NULL DEFAULT 0,syncStatus INTEGER NOT NULL DEFAULT 0,currencyCode TEXT NOT NULL DEFAULT 'IRT',
                reminderEnabled INTEGER NOT NULL DEFAULT 1,reminderTime INTEGER,
                FOREIGN KEY(categoryId) REFERENCES category(id) ON DELETE CASCADE,
                FOREIGN KEY(sourceId) REFERENCES source(id) ON DELETE CASCADE)""")
            sql("CREATE INDEX idx_fixed_expense_category ON fixed_expense(categoryId)")
            sql("CREATE INDEX idx_fixed_expense_source ON fixed_expense(sourceId)")
            sql("CREATE TABLE fixed_expense_tag(fixedExpenseId INTEGER NOT NULL,tagId INTEGER NOT NULL,PRIMARY KEY(fixedExpenseId,tagId),FOREIGN KEY(fixedExpenseId) REFERENCES fixed_expense(id) ON DELETE CASCADE,FOREIGN KEY(tagId) REFERENCES tag(id) ON DELETE CASCADE)")
            sql("CREATE TABLE fixed_expense_person(fixedExpenseId INTEGER NOT NULL,personId INTEGER NOT NULL,PRIMARY KEY(fixedExpenseId,personId),FOREIGN KEY(fixedExpenseId) REFERENCES fixed_expense(id) ON DELETE CASCADE,FOREIGN KEY(personId) REFERENCES person(id) ON DELETE CASCADE)")
            sql("CREATE TABLE fixed_expense_posting(operationId TEXT PRIMARY KEY,expenseId INTEGER,transactionId INTEGER,periodDueDate INTEGER,postedAt INTEGER,isRepeat INTEGER)")
            sql("INSERT INTO fixed_expense VALUES(1,'Unselected',125,0,0,'Keep','MONTHLY',1000,2000,NULL,0,1,1234,1,'USD',1,1800000000000)")
            sql("INSERT INTO fixed_expense VALUES(2,'Selected',25,1,1,NULL,'YEARLY',1000,3000,4000,1,0,5678,2,'IRT',0,NULL)")
            sql("INSERT INTO fixed_expense_tag VALUES(1,${if (badChild) 999 else 1})")
            sql("INSERT INTO fixed_expense_person VALUES(1,1)")
            sql("INSERT INTO fixed_expense_posting VALUES('old-receipt',1,777,2000,2001,0)")
            sql("UPDATE sqlite_sequence SET seq=100 WHERE name='fixed_expense'")
            sql("PRAGMA user_version=38")
            driver.close()
            driver = JdbcSqliteDriver(url, Properties().apply { setProperty("foreign_keys", "true") })
            block(driver, url)
        } finally {
            driver.close()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) Files.deleteIfExists(directory.resolve("qa.db$suffix"))
            Files.deleteIfExists(directory)
        }
    }

    private fun rows(url: String, table: String): List<Map<String, String?>> = DriverManager.getConnection(url).use { c ->
        c.createStatement().use { q -> q.executeQuery("SELECT * FROM \"$table\" ORDER BY rowid").use { r ->
            val columns = (1..r.metaData.columnCount).map { r.metaData.getColumnName(it) }
            buildList { while (r.next()) add(columns.associateWith { r.getString(it) }) }
        } }
    }
}

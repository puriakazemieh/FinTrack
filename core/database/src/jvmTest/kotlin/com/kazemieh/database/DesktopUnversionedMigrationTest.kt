package com.kazemieh.database

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

class DesktopUnversionedMigrationTest {
    @Test fun recognizesCompleteUnversionedSchemaWithoutRepeatingMigration() = withTemporaryHome { path ->
        val seed = JdbcSqliteDriver("jdbc:sqlite:$path")
        FinTrackDatabase.Schema.synchronous().create(seed)
        seed.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt, seriesId) VALUES(42, 1, 5000, 'MONTHLY', 0, 'kept')", 0)
        seed.close()
        val app = koinApplication { modules(module { single<SqlDriver> { createDriver() } }) }
        try {
            val driver = app.koin.get<SqlDriver>()
            assertEquals(FinTrackDatabase.Schema.version, scalar(driver, "PRAGMA user_version"))
            assertEquals(1L, scalar(driver, "SELECT COUNT(*) FROM budget WHERE id=42 AND amount=5000 AND seriesId='kept'"))
            driver.close()
        } finally { app.close() }
    }

    @Test fun upgradesKnownUnversionedPreSeriesSchemaWithoutLosingBudget() = withTemporaryHome { path ->
        val seed = JdbcSqliteDriver("jdbc:sqlite:$path")
        FinTrackDatabase.Schema.synchronous().create(seed)
        seed.execute(null, "DROP INDEX idx_budget_series", 0)
        seed.execute(null, "ALTER TABLE budget DROP COLUMN seriesId", 0)
        seed.execute(null, "INSERT INTO budget(id, categoryId, amount, period, startAt) VALUES(42, 1, 5000, 'MONTHLY', 0)", 0)
        seed.close()
        val app = koinApplication { modules(module { single<SqlDriver> { createDriver() } }) }
        try {
            val driver = app.koin.get<SqlDriver>()
            assertEquals(FinTrackDatabase.Schema.version, scalar(driver, "PRAGMA user_version"))
            assertEquals(5000L, scalar(driver, "SELECT amount FROM budget WHERE id=42"))
            assertEquals(1L, scalar(driver, "SELECT COUNT(*) FROM budget WHERE id=42 AND seriesId <> ''"))
            driver.close()
        } finally { app.close() }
    }

    @Test fun refusesUnknownUnversionedSchemaWithoutChangingFile() = withTemporaryHome { path ->
        val seed = JdbcSqliteDriver("jdbc:sqlite:$path")
        seed.execute(null, "CREATE TABLE category(id INTEGER PRIMARY KEY)", 0)
        seed.close()
        val before = java.io.File(path).readBytes()
        val app = koinApplication { modules(module { single<SqlDriver> { createDriver() } }) }
        try {
            val failure = assertFails { app.koin.get<SqlDriver>() }
            assertTrue(failure.stackTraceToString().contains("Cannot safely migrate unversioned"))
            assertTrue(before.contentEquals(java.io.File(path).readBytes()))
        } finally { app.close() }
    }

    private fun scalar(driver: SqlDriver, sql: String): Long = driver.executeQuery(null, sql, { cursor ->
        check(cursor.next().value)
        QueryResult.Value(requireNotNull(cursor.getLong(0)))
    }, 0).value

    private fun withTemporaryHome(block: (String) -> Unit) {
        val old = System.getProperty("user.home")
        val dir = Files.createTempDirectory("fintrack-desktop-migration").toFile()
        val database = java.io.File(dir, ".fintrack/fin_track.db")
        database.parentFile.mkdirs()
        try { System.setProperty("user.home", dir.absolutePath); block(database.absolutePath) }
        finally { System.setProperty("user.home", old); dir.deleteRecursively() }
    }
}

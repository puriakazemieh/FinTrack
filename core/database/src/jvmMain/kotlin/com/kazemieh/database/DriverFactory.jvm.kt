package com.kazemieh.database

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.koin.core.scope.Scope
import java.io.File

actual fun Scope.createDriver(): SqlDriver {
    val databasePath = File(System.getProperty("user.home"), ".fintrack/fin_track.db")
    databasePath.parentFile?.mkdirs()

    return JdbcSqliteDriver("jdbc:sqlite:${databasePath.absolutePath}").also { driver ->
        val schema = FinTrackDatabase.Schema.synchronous()
        val currentVersion = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version",
            mapper = { cursor ->
                val value = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(value)
            },
            parameters = 0
        ).value
        val hasCategoryTable = driver.executeQuery(
            identifier = null,
            sql = "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='category'",
            mapper = { cursor ->
                val count = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(count > 0L)
            },
            parameters = 0
        ).value

        if (!hasCategoryTable) {
            schema.create(driver)
            driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
        } else if (currentVersion in 1 until schema.version) {
            schema.migrate(driver, currentVersion, schema.version)
            driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
        }
    }
}

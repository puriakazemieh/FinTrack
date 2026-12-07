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
        try {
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

            var migrationVersion = currentVersion
            if (hasCategoryTable && currentVersion == 0L) {
                // Older desktop builds created the schema without setting user_version. Recognize
                // only the complete current schema or its exact pre-series predecessor; never guess
                // the version of an arbitrary user database from a single table.
                val reference = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
                try {
                    schema.create(reference)
                    val expected = schemaColumns(reference)
                    val actual = schemaColumns(driver)
                    val predecessor = expected.mapValues { (table, columns) ->
                        if (table == "budget") columns.filterNot { it.startsWith("seriesId|") } else columns
                    }
                    migrationVersion = when (actual) {
                        expected -> schema.version
                        predecessor -> 37L
                        else -> {
                            error("Cannot safely migrate unversioned FinTrack database: ${databasePath.absolutePath}. Preserve this file for recovery.")
                        }
                    }
                } finally {
                    reference.close()
                }
            }
            object : app.cash.sqldelight.TransacterImpl(driver) {}.transaction {
                if (!hasCategoryTable) {
                    schema.create(driver)
                    driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
                } else if (migrationVersion in 1 until schema.version) {
                    schema.migrate(driver, migrationVersion, schema.version)
                    driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
                } else if (currentVersion == 0L) {
                    driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
                }
            }
        } catch (error: Throwable) {
            driver.close()
            throw error
        }
    }
}

private fun schemaColumns(driver: SqlDriver): Map<String, List<String>> {
    val tables = driver.executeQuery(null,
        "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
        { cursor ->
            val names = mutableListOf<String>()
            while (cursor.next().value) names += requireNotNull(cursor.getString(0))
            QueryResult.Value(names)
        }, 0).value
    return tables.associateWith { table ->
        driver.executeQuery(null, "PRAGMA table_info(\"${table.replace("\"", "\"\"")}\")", { cursor ->
            val columns = mutableListOf<String>()
            while (cursor.next().value) {
                columns += listOf(cursor.getString(1), cursor.getString(2), cursor.getLong(3)?.toString(),
                    cursor.getString(4), cursor.getLong(5)?.toString()).joinToString("|")
            }
            QueryResult.Value(columns)
        }, 0).value
    }
}

package com.kazemieh.database

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.database.datasource.TransactionLocalDataSourceImpl
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class EntityStaleEditTest {
    @Test fun missingSourceReportsZeroAndKeepsDefault() = checkEdit("source", false)
    @Test fun deletedSourceCannotBeResurrectedOrClearDefault() = checkEdit("source", true)
    @Test fun missingCategoryReportsZeroAndKeepsDefault() = checkEdit("category", false)
    @Test fun deletedCategoryCannotBeResurrectedOrClearDefault() = checkEdit("category", true)
    @Test fun missingTagReportsZero() = checkEdit("tag", false)
    @Test fun deletedTagCannotBeResurrected() = checkEdit("tag", true)
    @Test fun missingPersonReportsZero() = checkEdit("person", false)
    @Test fun deletedPersonCannotBeResurrected() = checkEdit("person", true)

    private fun checkEdit(kind: String, deleted: Boolean) = runBlocking {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            FinTrackDatabase.Schema.synchronous().create(driver)
            val db = FinTrackDatabase(driver, Asset.Adapter(EnumColumnAdapter()), Rate_cache.Adapter(EnumColumnAdapter()))
            val data = TransactionLocalDataSourceImpl(db)
            data.insertFullSource(Source(id = 1, name = "Default", balance = 900, colorId = 1, iconId = 1, isDefault = true))
            data.insertFullCategory(Category(id = 1, name = "Default", colorId = 1, iconId = 1, isDefault = true))
            val source = Source(id = 2, name = "Old", balance = 500, colorId = 1, iconId = 1)
            val category = Category(id = 2, name = "Old", colorId = 1, iconId = 1)
            val tag = Tag(id = 2, name = "Old", colorId = 1, iconId = 1)
            val person = Person(id = 2, name = "Old")
            if (deleted) when (kind) {
                "source" -> { data.insertFullSource(source); db.sourceQueries.deleteSource(10, 2) }
                "category" -> { data.insertFullCategory(category); db.categoryQueries.deleteCategory(10, 2) }
                "tag" -> { data.insertFullTag(tag); db.tagQueries.deleteTag(10, 2) }
                "person" -> { data.insertFullPerson(person); db.personQueries.deletePerson(10, 2) }
            }
            val affected = when (kind) {
                "source" -> data.updateSource(source.copy(name = "Must not save", isDefault = true))
                "category" -> data.updateCategory(category.copy(name = "Must not save", isDefault = true))
                "tag" -> data.updateTag(tag.copy(name = "Must not save"))
                "person" -> data.updatePerson(person.copy(name = "Must not save"))
                else -> error(kind)
            }
            assertEquals(0, affected)
            assertTrue(data.getSourceById(1)!!.isDefault)
            assertTrue(data.getCategoryById(1)!!.isDefault)
            assertEquals(900L, data.getSourceById(1)!!.balance)
            assertFalse(data.getAllSources().any { it.id == 2L })
            assertFalse(data.getAllCategories().any { it.id == 2L })
            assertNull(data.getTagById(2))
            assertNull(data.getPersonById(2))
        } finally { driver.close() }
    }
}

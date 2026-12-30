package com.kazemieh.fintrack

import android.app.Instrumentation
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Bundle
import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.koin.java.KoinJavaComponent.getKoin

/** Opt-in API31 probe. Host must retain an owned recovery snapshot; no personal source is used. */
class TransactionAcceptanceInstrumentation : Instrumentation() {
    private var snapshotOwned = false
    override fun onCreate(arguments: Bundle?) {
        snapshotOwned = arguments?.getString("snapshotOwned") == "true"
        super.onCreate(arguments); start()
    }

    override fun onStart() {
        val failures = mutableListOf<String>()
        val passed = mutableListOf<String>()
        var database: SQLiteDatabase? = null
        var tests = 0
        try {
            check(snapshotOwned && Build.HARDWARE in setOf("ranchu", "goldfish"))
            var repository: TransactionRepository? = null
            repeat(100) {
                if (repository == null) repository = runCatching { getKoin().get<TransactionRepository>() }.getOrNull()
                if (repository == null) Thread.sleep(100)
            }
            val repo = checkNotNull(repository)
            val cases = getKoin().get<TransactionUseCaseGroup>()
            val editorA = UpdateTransactionUseCase(repo)
            val editorB = UpdateTransactionUseCase(repo)
            val deleterA = DeleteTransactionUseCase(repo)
            val deleterB = DeleteTransactionUseCase(repo)
            val sql = SQLiteDatabase.openDatabase(targetContext.getDatabasePath("fintrack.db").path,
                null, SQLiteDatabase.OPEN_READWRITE).also { database = it }
            val marker = "PP03-${System.currentTimeMillis()}"
            fun balance(id: Long) = runBlocking { checkNotNull(repo.getSourceById(id)).balance }
            fun source(suffix: String, amount: Long) = runBlocking {
                repo.addSource(Source(name = "$marker-$suffix", balance = amount, colorId = 0, iconId = 0))
            }
            val a = source("A", 1000)
            val b = source("B", 0)
            val expense = runBlocking { cases.getDefaultCategoryUseCase(TransactionType.EXPENSE) }
            val income = runBlocking { cases.getDefaultCategoryUseCase(TransactionType.INCOME) }
            val transfer = runBlocking { cases.getTransferCategoryUseCase() }
            val tag = runBlocking { repo.addTag(Tag(name = marker, colorId = 0, iconId = 0)) }
            val person = runBlocking { repo.addPerson(Person(name = marker)) }
            fun amountRow(id: Long) = runBlocking { repo.getAllTransactions().single { it.id == id } }
            fun scalar(query: String, id: Long): Long = sql.rawQuery(query, arrayOf(id.toString())).use {
                check(it.moveToFirst()); it.getLong(0)
            }
            fun scenario(name: String, action: suspend () -> Unit) {
                tests++
                try { runBlocking { action() }; passed += name }
                catch (error: Throwable) { failures += "$name: ${error.stackTraceToString()}" }
            }
            scenario("stale expense editors and repeated stale delete") {
                val initial = Transaction(0, 100, categoryId = expense.id!!, sourceId = a, type = TransactionType.EXPENSE)
                val id = cases.addTransactionUseCase(initial, emptyList(), emptyList())
                val stale = initial.copy(id = id)
                check(balance(a) == 900L)
                editorA(stale, stale.copy(amount = 200), emptyList(), emptyList()); check(balance(a) == 800L)
                editorB(stale, stale.copy(amount = 300), emptyList(), emptyList()); check(balance(a) == 700L)
                deleterA(stale); check(balance(a) == 1000L)
                deleterB(stale); check(balance(a) == 1000L)
                check(runCatching { editorB(stale, stale.copy(amount = 400), emptyList(), emptyList()) }.isFailure)
                check(balance(a) == 1000L)
            }
            scenario("stale transfer with fee and stale delete") {
                val initial = Transaction(0, 100, amountTransfer = 10, categoryId = transfer.id!!,
                    sourceId = a, sourceEndId = b, type = TransactionType.TRANSFER)
                val id = cases.addTransactionUseCase(initial, emptyList(), emptyList())
                val stale = initial.copy(id = id)
                check(balance(a) == 890L && balance(b) == 100L)
                editorB(stale, stale.copy(amount = 200, amountTransfer = 20), emptyList(), emptyList())
                check(balance(a) == 780L && balance(b) == 200L)
                deleterA(stale); check(balance(a) == 1000L && balance(b) == 0L)
            }
            scenario("transfer without fee and same-source rejection") {
                val initial = Transaction(0, 100, categoryId = transfer.id!!,
                    sourceId = a, sourceEndId = b, type = TransactionType.TRANSFER)
                val id = cases.addTransactionUseCase(initial, emptyList(), emptyList())
                check(balance(a) == 900L && balance(b) == 100L)
                deleterB(initial.copy(id = id)); check(balance(a) == 1000L && balance(b) == 0L)
                check(runCatching { cases.addTransactionUseCase(initial.copy(sourceEndId = a), emptyList(), emptyList()) }.isFailure)
                check(balance(a) == 1000L && balance(b) == 0L)
            }
            scenario("income metadata edit keeps money and relations") {
                val initial = Transaction(0, 100, categoryId = income.id!!, sourceId = a,
                    description = marker, type = TransactionType.INCOME)
                val id = cases.addTransactionUseCase(initial, listOf(tag), listOf(person))
                val old = initial.copy(id = id)
                editorA(old, old.copy(description = "$marker-edited"), listOf(tag), listOf(person))
                check(balance(a) == 1100L && amountRow(id).amount == 100L)
                check(scalar("SELECT count(*) FROM transaction_tag WHERE transactionId=?", id) == 1L)
                check(scalar("SELECT count(*) FROM transaction_person WHERE transactionId=?", id) == 1L)
                deleterA(old); check(balance(a) == 1000L)
            }
            scenario("last balance write failure rolls back add and joins then retry succeeds") {
                val initial = Transaction(0, 100, categoryId = expense.id!!, sourceId = a,
                    description = "$marker-rollback", type = TransactionType.EXPENSE)
                val count = repo.getTransactionCount()
                sql.execSQL("CREATE TRIGGER pp03_fail_balance BEFORE UPDATE OF balance ON source WHEN NEW.id=$a BEGIN SELECT RAISE(ABORT, 'PP03 final write'); END")
                try {
                    check(runCatching { cases.addTransactionUseCase(initial, listOf(tag), listOf(person)) }.isFailure)
                    check(repo.getTransactionCount() == count && balance(a) == 1000L)
                    check(repo.getAllTransactions().none { it.description == initial.description })
                } finally { sql.execSQL("DROP TRIGGER IF EXISTS pp03_fail_balance") }
                val id = cases.addTransactionUseCase(initial, listOf(tag), listOf(person))
                check(balance(a) == 900L && repo.getTransactionCount() == count + 1)
                deleterA(initial.copy(id = id)); check(balance(a) == 1000L)
            }
            scenario("last balance write failure rolls back edit and relations") {
                val initial = Transaction(0, 100, categoryId = expense.id!!, sourceId = a,
                    description = "$marker-original", type = TransactionType.EXPENSE)
                val id = cases.addTransactionUseCase(initial, listOf(tag), listOf(person))
                val old = initial.copy(id = id)
                sql.execSQL("CREATE TRIGGER pp03_fail_balance BEFORE UPDATE OF balance ON source WHEN NEW.id=$a BEGIN SELECT RAISE(ABORT, 'PP03 final write'); END")
                try {
                    check(runCatching { editorB(old, old.copy(amount = 200, description = "must rollback"), emptyList(), emptyList()) }.isFailure)
                    check(balance(a) == 900L && amountRow(id).amount == 100L && amountRow(id).description == initial.description)
                    check(scalar("SELECT count(*) FROM transaction_tag WHERE transactionId=?", id) == 1L)
                    check(scalar("SELECT count(*) FROM transaction_person WHERE transactionId=?", id) == 1L)
                } finally { sql.execSQL("DROP TRIGGER IF EXISTS pp03_fail_balance") }
                deleterA(old); check(balance(a) == 1000L)
            }
            scenario("missing and soft-deleted entity edits do not resurrect records or clear defaults") {
                val oldDefaultSource = repo.observeSources().first().filter { it.isDefault }.map { it.id }
                val oldDefaultCategories = repo.observeCategoriesFlat(null).first().filter { it.isDefault }.map { it.id }
                val beforeCount = repo.getTransactionCount()
                val sourceId = source("removed", 77)
                val removedSource = checkNotNull(repo.getSourceById(sourceId))
                check(repo.updateSource(removedSource.copy(id = Long.MAX_VALUE, isDefault = true)) == 0)
                repo.deleteSource(removedSource, null)
                check(repo.updateSource(removedSource.copy(name = "Must not return", isDefault = true)) == 0)
                check(repo.observeSources().first().none { it.id == sourceId })

                val categoryId = repo.addCategory(Category(name = "$marker-removed", type = TransactionType.EXPENSE,
                    colorId = 0, iconId = 0))
                val removedCategory = checkNotNull(repo.getCategoryById(categoryId))
                check(repo.updateCategory(removedCategory.copy(id = Long.MAX_VALUE, isDefault = true)) == 0)
                repo.deleteCategory(removedCategory, null)
                check(repo.updateCategory(removedCategory.copy(name = "Must not return", isDefault = true)) == 0)
                check(repo.observeCategoriesFlat(null).first().none { it.id == categoryId })

                val tagId = repo.addTag(Tag(name = "$marker-removed", colorId = 0, iconId = 0))
                val removedTag = checkNotNull(repo.getTagById(tagId))
                check(repo.updateTag(removedTag.copy(id = Long.MAX_VALUE)) == 0)
                repo.deleteTag(removedTag, null)
                check(repo.updateTag(removedTag.copy(name = "Must not return")) == 0)
                check(repo.getTagById(tagId) == null)

                val personId = repo.addPerson(Person(name = "$marker-removed"))
                val removedPerson = checkNotNull(repo.getPersonById(personId))
                check(repo.updatePerson(removedPerson.copy(id = Long.MAX_VALUE)) == 0)
                repo.deletePerson(removedPerson, null)
                check(repo.updatePerson(removedPerson.copy(name = "Must not return")) == 0)
                check(repo.getPersonById(personId) == null)
                check(repo.observeSources().first().filter { it.isDefault }.map { it.id } == oldDefaultSource)
                check(repo.observeCategoriesFlat(null).first().filter { it.isDefault }.map { it.id } == oldDefaultCategories)
                check(repo.getTransactionCount() == beforeCount)
            }
            scenario("batch delete rolls back on second row and retries only once") {
                val from = source("batchA", 1000)
                val to = source("batchB", 0)
                val one = cases.addTransactionUseCase(
                    Transaction(0, 100, categoryId = expense.id!!, sourceId = from, type = TransactionType.EXPENSE),
                    emptyList(), emptyList()
                )
                val two = cases.addTransactionUseCase(
                    Transaction(0, 200, amountTransfer = 5, categoryId = transfer.id!!,
                        sourceId = from, sourceEndId = to, type = TransactionType.TRANSFER),
                    emptyList(), emptyList()
                )
                val ids = linkedSetOf(one, two)
                check(balance(from) == 695L && balance(to) == 200L)
                sql.execSQL("CREATE TRIGGER pp03_batch_rollback BEFORE UPDATE OF syncStatus ON transactions " +
                    "WHEN NEW.id=$two AND NEW.syncStatus=2 BEGIN SELECT RAISE(ABORT,'batch'); END")
                try {
                    check(runCatching { deleterA.deleteSelected(ids) }.isFailure)
                    check(balance(from) == 695L && balance(to) == 200L)
                    check(scalar("SELECT syncStatus FROM transactions WHERE id=?", one) != 2L)
                } finally {
                    sql.execSQL("DROP TRIGGER IF EXISTS pp03_batch_rollback")
                }
                deleterA.deleteSelected(ids)
                deleterB.deleteSelected(ids)
                check(balance(from) == 1000L && balance(to) == 0L)
                ids.forEach { check(scalar("SELECT syncStatus FROM transactions WHERE id=?", it) == 2L) }
            }
            scenario("category and tag summaries respect currency, period and deletion") {
                val window = 1700000000000L..1700000000999L
                val tx = Transaction(0, 263, categoryId = expense.id!!, sourceId = a,
                    type = TransactionType.EXPENSE, timeStamp = window.first)
                val ledger = cases.observeTransactionsUseCase
                val before = ledger.recordActivity(window, tx.currencyCode, false).first()[tx.categoryId]?.amount ?: 0L
                val id = cases.addTransactionUseCase(tx, listOf(tag), emptyList())
                val outside = cases.addTransactionUseCase(tx.copy(timeStamp = window.last + 1), listOf(tag), emptyList())
                try {
                    check(ledger.recordActivity(window, tx.currencyCode, false).first()[tx.categoryId]?.amount == before + 263)
                    check(ledger.recordActivity(window, tx.currencyCode, true).first()[tag] == RecordActivity(263, false))
                    check(tag !in ledger.recordActivity(window, "USD", true).first())
                } finally {
                    deleterA.deleteSelected(setOf(id, outside))
                }
                check(tag !in ledger.recordActivity(window, tx.currencyCode, true).first())
                check(balance(a) == 1000L)
            }
            scenario("SQLite integrity and foreign keys") {
                sql.rawQuery("PRAGMA integrity_check", null).use { check(it.moveToFirst() && it.getString(0) == "ok") }
                sql.rawQuery("PRAGMA foreign_key_check", null).use { check(!it.moveToFirst()) }
            }
        } catch (error: Throwable) { failures += error.stackTraceToString() }
        finally {
            database?.let { sql ->
                try { sql.execSQL("DROP TRIGGER IF EXISTS pp03_fail_balance") } finally { sql.close() }
            }
        }
        finish(if (tests == 10 && failures.isEmpty()) -1 else 0, Bundle().apply {
            putInt("tests", tests); putInt("failures", failures.size)
            putString("passed_scenarios", passed.joinToString("\n"))
            putString("failure_details", failures.joinToString("\n"))
        })
    }
}

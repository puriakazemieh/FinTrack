package com.kazemieh.fintrack

import android.app.Instrumentation
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Bundle
import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.SmsDraftRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.koin.java.KoinJavaComponent.getKoin

/** Real Android repositories and SQLite faults; the host retains the complete QA snapshot. */
class SmsBatchAcceptanceInstrumentation : Instrumentation() {
    private var snapshotOwned = false
    override fun onCreate(arguments: Bundle?) {
        snapshotOwned = arguments?.getString("snapshotOwned") == "true"
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val passed = mutableListOf<String>()
        val failures = mutableListOf<String>()
        var tests = 0
        var database: SQLiteDatabase? = null
        try {
            check(snapshotOwned && Build.VERSION.SDK_INT in setOf(31, 37) && Build.HARDWARE in setOf("ranchu", "goldfish"))
            repeat(100) {
                if (runCatching { getKoin().get<SmsDraftRepository>() }.isFailure) Thread.sleep(100)
            }
            val drafts = getKoin().get<SmsDraftRepository>()
            val tx = getKoin().get<TransactionRepository>()
            val register = getKoin().get<RegisterSmsDraftsUseCase>()
            val sql = SQLiteDatabase.openDatabase(targetContext.getDatabasePath("fintrack.db").path,
                null, SQLiteDatabase.OPEN_READWRITE).also { database = it }
            val marker = "PP06-BATCH-${System.currentTimeMillis()}"
            val category = runBlocking { tx.addCategory(Category(name = marker, type = TransactionType.EXPENSE, colorId = 0, iconId = 0)) }
            fun source(label: String, currency: String = "IRT") = runBlocking {
                val id = tx.addSource(Source(name = "$marker-$label", balance = 100000, colorId = 0, iconId = 0))
                // Creation intentionally uses the active preference; edit an owned stored-currency fixture.
                if (currency != "IRT") check(tx.updateSource(tx.getSourceById(id)!!.copy(currencyCode = currency)) > 0)
                check(tx.getSourceById(id)!!.currencyCode == currency)
                id
            }
            fun draft(source: Long, amount: Long, complete: Boolean = true) = runBlocking {
                drafts.addSmsDraft(SmsDraft(sender = marker, body = "بلوبانک برداشت $amount ریال کارت 2222",
                    amount = amount, bankName = "Blu", type = TransactionType.EXPENSE,
                    categoryId = if (complete) category else null, sourceId = source,
                    timeStamp = System.currentTimeMillis(), date = "1405/09/21"))
            }
            fun test(name: String, action: suspend () -> Unit) {
                tests++
                try { runBlocking { action() }; passed += name }
                catch (error: Throwable) { failures += "$name: ${error.stackTraceToString()}" }
            }
            test("three ready plus incomplete: third balance write fails after two commits, retry posts only remaining") {
                val source = source("fault")
                val ids = listOf(draft(source, 10000), draft(source, 20000), draft(source, 30000), draft(source, 40000, false))
                val count = tx.getTransactionCount()
                sql.execSQL("CREATE TRIGGER pp06_batch_fault BEFORE UPDATE OF balance ON source WHEN OLD.id=$source AND NEW.balance=94000 BEGIN SELECT RAISE(ABORT, 'PP06 owned fault'); END")
                try {
                    val result = register(ids, "IRT")
                    check(result.posted == 2 && result.failed == 1 && result.incomplete == 1)
                    check(tx.getSourceById(source)!!.balance == 97000L)
                    check(tx.getTransactionCount() == count + 2)
                    check(ids.take(2).all { drafts.getSmsDraftById(it)!!.isUsed })
                    check(ids.drop(2).none { drafts.getSmsDraftById(it)!!.isUsed })
                } finally { sql.execSQL("DROP TRIGGER IF EXISTS pp06_batch_fault") }
                val retry = register(ids, "IRT")
                check(retry.posted == 1 && retry.unavailable == 2 && retry.incomplete == 1)
                check(tx.getSourceById(source)!!.balance == 94000L && tx.getTransactionCount() == count + 3)
            }
            test("cancel after second commit retains progress; fresh invocation cannot duplicate prior commits") {
                val source = source("cancel")
                val ids = listOf(draft(source, 10000), draft(source, 20000), draft(source, 30000), draft(source, 40000, false))
                val count = tx.getTransactionCount()
                var cancelled = false
                try {
                    register(ids, "IRT") { if (it.posted == 2) throw CancellationException("PP06 owned cancellation") }
                } catch (_: CancellationException) { cancelled = true }
                check(cancelled && tx.getSourceById(source)!!.balance == 97000L)
                val retry = register(ids, "IRT")
                check(retry.posted == 1 && retry.unavailable == 2 && retry.incomplete == 1)
                check(tx.getSourceById(source)!!.balance == 94000L && tx.getTransactionCount() == count + 3)
            }
            test("delete-confirmation ID snapshot preserves newly arrived and already consumed drafts") {
                val source = source("delete")
                val first = draft(source, 10000)
                val second = draft(source, 20000)
                val consumed = draft(source, 30000)
                check(register.registerOne(consumed, "IRT").status == SmsRegistrationStatus.POSTED)
                val snapshot = listOf(first, second, consumed)
                val arrived = draft(source, 40000)
                val count = tx.getTransactionCount()
                val balance = tx.getSourceById(source)!!.balance
                check(drafts.deleteUnusedSmsDrafts(snapshot).toSet() == setOf(first, second))
                check(drafts.getSmsDraftById(arrived) != null && !drafts.getSmsDraftById(arrived)!!.isUsed)
                check(drafts.getSmsDraftById(consumed)!!.isUsed)
                check(tx.getTransactionCount() == count && tx.getSourceById(source)!!.balance == balance)
            }
            test("IRR SMS cannot post to USD source") {
                val source = source("USD", "USD")
                val id = draft(source, 10000)
                val count = tx.getTransactionCount()
                val result = register.registerOne(id, "IRT")
                check(result.status == SmsRegistrationStatus.INCOMPLETE && result.issue == SmsPreparationIssue.CURRENCY)
                check(!drafts.getSmsDraftById(id)!!.isUsed && tx.getSourceById(source)!!.balance == 100000L)
                check(tx.getTransactionCount() == count)
            }
            test("form submission and quick registration race consumes one draft exactly once") {
                val source = source("form-quick-race")
                val id = draft(source, 10000)
                val original = checkNotNull(drafts.getSmsDraftById(id))
                val transaction = Transaction(id = 0, amount = 1000, currencyCode = "IRT",
                    categoryId = category, sourceId = source, type = TransactionType.EXPENSE,
                    description = original.body, timeStamp = original.timeStamp, date = original.date)
                val add = getKoin().get<AddTransactionUseCase>()
                val count = tx.getTransactionCount()
                val winners = coroutineScope {
                    val start = CompletableDeferred<Unit>()
                    val attempts = (0 until 8).map { index -> async(Dispatchers.IO) {
                        start.await()
                        if (index % 2 == 0) {
                            val result = register.registerOne(id, "IRT")
                            check(result.status in setOf(SmsRegistrationStatus.POSTED, SmsRegistrationStatus.UNAVAILABLE))
                            result.status == SmsRegistrationStatus.POSTED
                        } else add(transaction, emptyList(), emptyList(), smsDraftId = id) > 0
                    } }
                    start.complete(Unit)
                    attempts.awaitAll()
                }
                check(winners.count { it } == 1)
                check(drafts.getSmsDraftById(id)!!.isUsed)
                check(tx.getTransactionCount() == count + 1 && tx.getSourceById(source)!!.balance == 99000L)
                check(register.registerOne(id, "IRT").status == SmsRegistrationStatus.UNAVAILABLE)
                check(add(transaction, emptyList(), emptyList(), smsDraftId = id) == 0L)
                check(tx.getTransactionCount() == count + 1 && tx.getSourceById(source)!!.balance == 99000L)
            }
            test("Android SQLite remains consistent") {
                sql.rawQuery("PRAGMA foreign_key_check", null).use { check(!it.moveToFirst()) }
                sql.rawQuery("PRAGMA integrity_check", null).use { check(it.moveToFirst() && it.getString(0) == "ok") }
            }
        } catch (error: Throwable) { failures += error.stackTraceToString() }
        finally {
            runCatching { database?.execSQL("DROP TRIGGER IF EXISTS pp06_batch_fault") }
            database?.close()
        }
        finish(if (failures.isEmpty() && tests == 6) -1 else 0, Bundle().apply {
            putInt("tests", tests)
            putInt("failures", failures.size)
            putString("passed_scenarios", passed.joinToString("\n"))
            putString("failure_details", failures.joinToString("\n"))
        })
    }
}

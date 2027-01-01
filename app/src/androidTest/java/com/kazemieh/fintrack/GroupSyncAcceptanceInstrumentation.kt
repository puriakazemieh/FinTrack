package com.kazemieh.fintrack

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Build
import android.os.Bundle
import com.kazemieh.common.model.GroupBill
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.sync.ServerSyncManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.java.KoinJavaComponent.getKoin

/** Uses a disposable Android install and a local synthetic sync service. */
class GroupSyncAcceptanceInstrumentation : Instrumentation() {
    private var disposable = false
    private var scenario = ""
    private var baselineBalance = 0L

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        disposable = arguments?.getString("disposableFixture") == "true"
        scenario = arguments?.getString("scenario").orEmpty()
        baselineBalance = arguments?.getString("baselineBalance")?.toLongOrNull() ?: 0L
        start()
    }

    override fun onStart() {
        val result = runCatching {
            check(disposable && Build.HARDWARE in setOf("ranchu", "goldfish"))
            startActivitySync(Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            val repository = getKoin().get<TransactionRepository>()
            val sync = getKoin().get<ServerSyncManager>()
            runBlocking {
                when (scenario) {
                    "publish" -> {
                        val source = checkNotNull(repository.getSourceById(1))
                        val bill = repository.saveGroupBill(GroupBill(
                            id = 991234, name = "QA group sync", title = "QA group sync", currency = source.currencyCode,
                            account = source.name, transactionId = null, timestamp = System.currentTimeMillis(),
                            payer = 0, members = listOf("QA payer", "QA member"), shares = listOf(6000, 6000),
                            sourceId = source.id
                        ))
                        sync.syncWithServer(0)
                        repository.settleGroupShare(bill.id, 1)
                        sync.syncWithServer(0)
                        verifySettled(repository)
                    }
                    "read" -> {
                        sync.restoreFromServer()
                        verifySettled(repository)
                        val count = repository.getTransactionCount()
                        sync.restoreFromServer()
                        verifySettled(repository)
                        check(repository.getTransactionCount() == count)
                    }
                    "reject" -> {
                        val failure = runCatching { sync.syncWithServer(0) }.exceptionOrNull()
                        check(failure?.message == "HTTP 503") { "Sync unexpectedly succeeded or failed for another reason" }
                    }
                    else -> error("Unknown group sync test scenario")
                }
            }
        }
        finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED, Bundle().apply {
            putInt("failures", if (result.isSuccess) 0 else 1)
            putString("failure_details", result.exceptionOrNull()?.stackTraceToString())
        })
    }

    private suspend fun verifySettled(repository: TransactionRepository) {
        val bill = repository.observeGroupBills().first().single { it.name == "QA group sync" }
        check(bill.received.keys == setOf(1) && bill.remaining == 0L)
        check(repository.getSourceById(1)?.balance == baselineBalance - 6000L)
    }
}

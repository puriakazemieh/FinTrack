package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.NotificationManager as SystemNotifications
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import com.kazemieh.common.model.*
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.InstallmentRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.GetDefaultCategoryUseCase
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.koin.java.KoinJavaComponent.getKoin

/** Real captured PendingIntent replay. Requires a guarded full emulator snapshot on the host. */
class InstallmentPaymentReplayInstrumentation : Instrumentation() {
    private var snapshotOwned = false

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        snapshotOwned = arguments?.getString("snapshotOwned") == "true"
        start()
    }

    override fun onStart() {
        val failures = mutableListOf<String>()
        val report = JSONObject()
        var publisher: NotificationManager? = null
        var expenseId = 0L
        try {
            check(Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish"))
            check(Build.VERSION.SDK_INT == 31 || (Build.VERSION.SDK_INT == 37 && snapshotOwned))
            check(targetContext.getSystemService(SystemNotifications::class.java).areNotificationsEnabled()) {
                "Enable notifications on the test emulator before replay"
            }
            val owned = File(targetContext.filesDir, "qa-installment-payment-owned.json")
            check(!owned.exists()) { "Recover previous owned fixture before re-running" }
            var repository: TransactionRepository? = null
            repeat(100) {
                if (repository == null) repository = runCatching { getKoin().get<TransactionRepository>() }.getOrNull()
                if (repository == null) Thread.sleep(100)
            }
            val tx = checkNotNull(repository)
            val installments = getKoin().get<InstallmentRepository>()
            val notifications = getKoin().get<NotificationManager>().also { publisher = it }
            val system = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as SystemNotifications
            val marker = System.currentTimeMillis().toString()
            val source = runBlocking { tx.addSource(Source(name = "QA-INSTALLMENT-PAYMENT-$marker", balance = 10000, colorId = 0, iconId = 0)) }
            owned.writeText(JSONObject().put("source", source).put("marker", marker).toString())
            val category = runBlocking { getKoin().get<GetDefaultCategoryUseCase>()(TransactionType.EXPENSE).id }!!
            val due = System.currentTimeMillis() - 1000
            expenseId = runBlocking { installments.insertInstallment(Installment(id = 0,
                title = "QA-INSTALLMENT-PAYMENT-$marker", totalAmount = 3000, installmentAmount = 1000,
                totalInstallments = 3, paidInstallments = 0, categoryId = category, sourceId = source,
                startDate = due, nextDueDate = due, frequency = InstallmentFrequency.MONTHLY,
                reminderEnabled = false, postAsTransaction = true), emptyList(), emptyList()) }
            owned.writeText(JSONObject().put("source", source).put("marker", marker).put("installment", expenseId).toString())
            val cardId = "installment_$expenseId".hashCode()
            check(system.activeNotifications.none { it.id == cardId }) { "Owned notification collision" }
            fun awaitAction(previous: android.app.PendingIntent? = null): android.app.PendingIntent {
                val deadline = SystemClock.elapsedRealtime() + 5000
                do {
                    val action = system.activeNotifications.singleOrNull { it.id == cardId }
                        ?.notification?.actions?.firstOrNull()?.actionIntent
                    if (action != null && action != previous) return action
                    Thread.sleep(50)
                } while (SystemClock.elapsedRealtime() < deadline)
                error("No installment action published with a new PendingIntent for card $cardId")
            }
            notifications.showInstallmentNotification(cardId, "آزمون پرداخت قسط", "آزمون مصنوعی همان دوره", expenseId)
            val action = awaitAction()
            action.send()
            val until = SystemClock.elapsedRealtime() + 15000
            while (SystemClock.elapsedRealtime() < until && runBlocking {
                installments.getInstallmentById(expenseId)?.paidInstallments != 1
            }) Thread.sleep(100)
            check(runBlocking { installments.getInstallmentById(expenseId)?.paidInstallments } == 1)
            action.send() // Same captured action, after the ordinary payment has completed.
            Thread.sleep(4000)
            val current = runBlocking { installments.getInstallmentById(expenseId) }!!
            val balance = runBlocking { tx.getSourceById(source) }!!.balance
            val posted = runBlocking { tx.getAllTransactions() }.count { it.sourceId == source }
            report.put("installment", expenseId).put("source", source).put("paid", current.paidInstallments)
                .put("balance", balance).put("transactions", posted).put("initialDue", due).put("nextDue", current.nextDueDate)
            check(current.paidInstallments == 1 && balance == 9000L && posted == 1) { "Captured action paid another period: $report" }
            // Publishing another period must not rewrite the extras of a previously captured action.
            notifications.showInstallmentNotification(cardId, "آزمون دوره بعد", "آزمون مصنوعی نسخه جدید", expenseId)
            val fresh = awaitAction(action)
            action.send()
            Thread.sleep(2000)
            check(runBlocking { installments.getInstallmentById(expenseId) }!!.paidInstallments == 1)
            check(system.activeNotifications.any { it.id == cardId }) { "Old action cancelled the new period card" }
            fresh.send()
            val secondUntil = SystemClock.elapsedRealtime() + 15000
            while (SystemClock.elapsedRealtime() < secondUntil && runBlocking {
                installments.getInstallmentById(expenseId)?.paidInstallments != 2
            }) Thread.sleep(100)
            check(runBlocking { installments.getInstallmentById(expenseId) }!!.paidInstallments == 2)
            fresh.send()
            Thread.sleep(2000)
            check(runBlocking { installments.getInstallmentById(expenseId) }!!.paidInstallments == 2)
            check(runBlocking { tx.getSourceById(source) }!!.balance == 8000L)
            check(runBlocking { tx.getAllTransactions() }.count { it.sourceId == source } == 2)
            report.put("oldActionAfterNewPublicationRejected", true).put("newPeriodPaidExactlyOnce", true)
        } catch (error: Throwable) { failures += error.stackTraceToString() }
        finally { if (expenseId > 0) runCatching {
            publisher?.cancelNotification("installment_$expenseId".hashCode(), NotificationManager.CHANNEL_INSTALLMENT, expenseId)
        } }
        finish(if (failures.isEmpty()) -1 else 0, Bundle().apply {
            putInt("tests", 1); putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n")); putString("result", report.toString())
        })
    }
}

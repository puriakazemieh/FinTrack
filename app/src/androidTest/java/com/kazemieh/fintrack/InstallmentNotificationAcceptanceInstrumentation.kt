package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.Notification
import android.app.NotificationManager as SystemNotifications
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.work.WorkManager
import androidx.work.WorkInfo
import com.kazemieh.common.model.*
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.notification.canonicalNotificationChannel
import com.kazemieh.domain.repository.InstallmentRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.GetDefaultCategoryUseCase
import com.kazemieh.domain.usecase.InstallmentUseCaseGroup
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.koin.java.KoinJavaComponent.getKoin

/** Emulator-only fixture; host must own a full snapshot before using this runner. */
class InstallmentNotificationAcceptanceInstrumentation : Instrumentation() {
    private var arguments = Bundle()
    override fun onCreate(arguments: Bundle?) {
        this.arguments = arguments ?: Bundle(); super.onCreate(arguments); start()
    }
    override fun onStart() {
        val failures = mutableListOf<String>()
        var report = JSONObject()
        try {
            check(Build.VERSION.SDK_INT == 31 && (Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")))
            var tx: TransactionRepository? = null
            await("application DI") { tx = runCatching { getKoin().get<TransactionRepository>() }.getOrNull(); tx != null }
            val transactions = checkNotNull(tx)
            val installments = getKoin().get<InstallmentRepository>()
            val cases = getKoin().get<InstallmentUseCaseGroup>()
            val publisher = getKoin().get<NotificationManager>()
            val system = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as SystemNotifications
            val work = WorkManager.getInstance(targetContext)
            val manifest = File(targetContext.filesDir, "qa-installment-notification-owned.json")
            val mode = arguments.getString("mode") ?: "prepare"
            val delay = (arguments.getString("delaySeconds") ?: "30").toLong()
            require(delay in 10..180)
            val owned: JSONObject
            if (mode == "prepare") {
                check(!manifest.exists()) { "Recover unfinished fixture first" }
                check(arguments.getString("snapshotOwned") == "true") { "Host snapshot acknowledgement required" }
                val marker = System.currentTimeMillis().toString()
                val source = runBlocking { transactions.addSource(Source(name = "QA-N4-$marker", balance = 10000,
                    colorId = 0, iconId = 0)) }
                owned = JSONObject().put("marker", marker).put("source", source).put("records", JSONArray())
                manifest.writeText(owned.toString())
                val category = runBlocking { getKoin().get<GetDefaultCategoryUseCase>()(TransactionType.EXPENSE).id }!!
                for ((index, kind) in listOf("A", "B").withIndex()) {
                    val due = System.currentTimeMillis() + 300000
                    val id = runBlocking { installments.insertInstallment(Installment(id = 0,
                        title = "QA-N4-$marker-$kind", totalAmount = 3000L * (index + 1),
                        installmentAmount = 1000L * (index + 1), totalInstallments = 3, paidInstallments = 0,
                        categoryId = category, sourceId = source, startDate = due, nextDueDate = due,
                        frequency = InstallmentFrequency.MONTHLY, reminderEnabled = false, postAsTransaction = true),
                        emptyList(), emptyList()) }
                    owned.getJSONArray("records").put(id); manifest.writeText(owned.toString())
                }
                // Isolate only this app's cards; the host restores the entire original notification state.
                system.cancelAll()
            } else {
                check(manifest.exists()) { "Owned fixture missing" }
                owned = JSONObject(manifest.readText())
            }
            val marker = owned.getString("marker")
            check(marker.matches(Regex("\\d+")))
            check(runBlocking { transactions.getSourceById(owned.getLong("source")) }?.name == "QA-N4-$marker")
            val models = (0 until owned.getJSONArray("records").length()).map { index ->
                val id = owned.getJSONArray("records").getLong(index)
                runBlocking { installments.getInstallmentById(id) }!!.also {
                    check(it.title == "QA-N4-$marker-${if (index == 0) "A" else "B"}" && it.sourceId == owned.getLong("source"))
                }
            }
            if (mode == "prepare" || mode == "reschedule") {
                for (model in models) {
                    work.cancelUniqueWork("installment_${model.id}").result.get(15, TimeUnit.SECONDS)
                    publisher.cancelNotification("installment_${model.id}".hashCode(), NotificationManager.CHANNEL_INSTALLMENT, model.id)
                }
                val target = arguments.getString("target") ?: "both"
                val selected = when (target) { "A" -> models.take(1); "B" -> models.takeLast(1); "both" -> models; else -> error("Unknown target") }
                val due = System.currentTimeMillis() + delay * 1000
                for (model in selected) runBlocking {
                    cases.updateInstallmentUseCase(model.copy(nextDueDate = due, reminderEnabled = true),
                        emptyList(), emptyList(), "STALE QA TITLE", "STALE QA BODY")
                }
                owned.put("due", due).put("scheduled", JSONArray(selected.map { it.id }))
                manifest.writeText(owned.toString())
            } else if (mode == "inspect") {
                val selected = owned.getJSONArray("scheduled")
                for (index in 0 until selected.length()) await("real queued reminder completed") {
                    val jobs = work.getWorkInfosForUniqueWork("installment_${selected.getLong(index)}").get(15, TimeUnit.SECONDS)
                    jobs.isNotEmpty() && jobs.all { it.state == WorkInfo.State.SUCCEEDED }
                }
                val cards = system.activeNotifications.filter { card -> models.any { card.id == "installment_${it.id}".hashCode() } }
                for (card in cards) {
                    check(canonicalNotificationChannel(card.notification.channelId) == NotificationManager.CHANNEL_INSTALLMENT)
                    check(card.notification.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR) == 0)
                    check(card.notification.actions.size == 2)
                    check(card.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("QA-N4-$marker"))
                }
                report.put("active", JSONArray(cards.map { JSONObject().put("id", it.id).put("tag", it.tag)
                    .put("title", it.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
                    .put("body", it.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()) }))
            } else if (mode != "money") error("Unknown mode")
            check(runBlocking { transactions.getSourceById(owned.getLong("source")) }!!.balance == 10000L)
            check(runBlocking { transactions.getAllTransactions() }.none { it.sourceId == owned.getLong("source") })
            for (model in models) check(runBlocking { installments.getInstallmentById(model.id) }!!.paidInstallments == 0)
            report.put("owned", owned).put("noFinancialEffect", true).put("mode", mode)
        } catch (error: Throwable) { failures += error.stackTraceToString() }
        finish(if (failures.isEmpty()) -1 else 0, Bundle().apply {
            putInt("tests", 1); putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n")); putString("result", report.toString())
        })
    }
    private fun await(label: String, ready: () -> Boolean) {
        val until = SystemClock.elapsedRealtime() + 60000
        while (SystemClock.elapsedRealtime() < until) { if (ready()) return; Thread.sleep(100) }
        error("Timed out: $label")
    }
}

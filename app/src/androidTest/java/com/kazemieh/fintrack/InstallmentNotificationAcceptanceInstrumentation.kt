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
import com.kazemieh.domain.notification.notificationTag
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
            val recordIds = (0 until owned.getJSONArray("records").length()).map { owned.getJSONArray("records").getLong(it) }
            val allowMutatedState = mode in listOf("inspect-state", "delete-record", "edit-record") ||
                arguments.getString("allowMutated") == "true"
            val models = if (allowMutatedState) {
                recordIds.mapNotNull { id ->
                    runBlocking { installments.getInstallmentById(id) }?.also {
                        check(it.sourceId == owned.getLong("source"))
                    }
                }
            } else {
                recordIds.mapIndexed { index, id ->
                    runBlocking { installments.getInstallmentById(id) }!!.also {
                        check(it.title == "QA-N4-$marker-${if (index == 0) "A" else "B"}" && it.sourceId == owned.getLong("source"))
                    }
                }
            }
            if (mode == "prepare" || mode == "reschedule") {
                val previousWorkIds = models.associate { model ->
                    model.id to work.getWorkInfosForUniqueWork("installment_${model.id}")
                        .get(15, TimeUnit.SECONDS).map { it.id }.toSet()
                }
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
                // scheduleReminder enqueues asynchronously. finish() may kill this process;
                // an old SUCCEEDED request must not stand in for the new occurrence.
                for (model in selected) await("new occurrence durably enqueued: ${model.id}") {
                    work.getWorkInfosForUniqueWork("installment_${model.id}")
                        .get(15, TimeUnit.SECONDS).any { info ->
                            info.id !in previousWorkIds.getValue(model.id) && info.state != WorkInfo.State.CANCELLED
                        }
                }
                owned.put("due", due).put("scheduled", JSONArray(selected.map { it.id }))
                manifest.writeText(owned.toString())
            } else if (mode in listOf("publish", "publish-control", "publish-pair", "publish-pair-control")) {
                // Gesture isolation reuses actual Worker text and the unchanged record version.
                // It is deliberately reported separately from real Scheduler/Worker delivery.
                val index = when (arguments.getString("target") ?: "A") {
                    "A" -> 0
                    "B" -> 1
                    else -> error("One owned record is required")
                }
                val model = models[index]
                val cached = owned.getJSONObject("delivered").getJSONObject(model.id.toString())
                check(cached.getLong("updatedAt") == model.updatedAt && cached.getLong("due") == model.nextDueDate)
                for (item in models) publisher.cancelNotification("installment_${item.id}".hashCode(),
                    NotificationManager.CHANNEL_INSTALLMENT, item.id)
                val id = "installment_${model.id}".hashCode()
                val postedAfter = System.currentTimeMillis()
                if (mode == "publish" || mode == "publish-pair") publisher.showInstallmentNotification(id,
                    cached.getString("title"), cached.getString("body"), model.id)
                else system.notify(notificationTag(NotificationManager.CHANNEL_INSTALLMENT, id, model.id), id,
                    Notification.Builder(targetContext, cached.getString("channelId"))
                        .setSmallIcon(targetContext.applicationInfo.icon)
                        .setContentTitle(cached.getString("title")).setContentText(cached.getString("body"))
                        .setCategory(Notification.CATEGORY_REMINDER).setVisibility(Notification.VISIBILITY_PRIVATE)
                        // API31 uses the saved channel; DEFAULT_LIGHTS would add an extra flag here.
                        .setPriority(Notification.PRIORITY_HIGH).setDefaults(0)
                        .setAutoCancel(true).setOnlyAlertOnce(true).build())
                await("fresh gesture card") { system.activeNotifications.any { it.id == id && it.postTime >= postedAfter } }
                if (mode == "publish-pair" || mode == "publish-pair-control") {
                    check(index == 0)
                    val other = models[1]
                    val otherCached = owned.getJSONObject("delivered").getJSONObject(other.id.toString())
                    check(otherCached.getLong("updatedAt") == other.updatedAt && otherCached.getLong("due") == other.nextDueDate)
                    Thread.sleep(25) // Deterministic ordering: B above A, matching the failed second-row probe.
                    val otherPostedAfter = System.currentTimeMillis()
                    publisher.showInstallmentNotification("installment_${other.id}".hashCode(),
                        otherCached.getString("title"), otherCached.getString("body"), other.id)
                    await("second owned card") { system.activeNotifications.any {
                        it.id == "installment_${other.id}".hashCode() && it.postTime >= otherPostedAfter
                    } }
                }
                val card = system.activeNotifications.single { it.id == id }
                check(card.notification.channelId == cached.getString("channelId"))
                check(card.notification.flags == cached.getInt("flags"))
                report.put("publicationKind", mode).put("recordId", model.id).put("notificationId", id)
                    .put("flags", card.notification.flags).put("postTime", card.postTime)
                    .put("defaults", card.notification.defaults)
            } else if (mode == "inspect") {
                val selected = owned.getJSONArray("scheduled")
                for (index in 0 until selected.length()) await("real queued reminder completed") {
                    val jobs = work.getWorkInfosForUniqueWork("installment_${selected.getLong(index)}").get(15, TimeUnit.SECONDS)
                    jobs.isNotEmpty() && jobs.all { it.state == WorkInfo.State.SUCCEEDED }
                }
                val cards = system.activeNotifications.filter { card -> models.any { card.id == "installment_${it.id}".hashCode() } }
                val delivered = owned.optJSONObject("delivered") ?: JSONObject()
                for (card in cards) {
                    check(canonicalNotificationChannel(card.notification.channelId) == NotificationManager.CHANNEL_INSTALLMENT)
                    check(card.notification.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR) == 0)
                    check(card.notification.actions.size == 2)
                    check(card.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("QA-N4-$marker"))
                    val model = models.single { card.id == "installment_${it.id}".hashCode() }
                    delivered.put(model.id.toString(), JSONObject().put("updatedAt", model.updatedAt)
                        .put("due", model.nextDueDate)
                        .put("channelId", card.notification.channelId).put("flags", card.notification.flags)
                        .put("title", card.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
                        .put("body", card.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()))
                }
                if (cards.isNotEmpty()) { owned.put("delivered", delivered); manifest.writeText(owned.toString()) }
                report.put("active", JSONArray(cards.map { JSONObject().put("id", it.id).put("tag", it.tag)
                    .put("title", it.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
                    .put("body", it.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()) }))
            } else if (mode == "delete-record") {
                val targetIndex = when (arguments.getString("target") ?: "A") { "A" -> 0; "B" -> 1; else -> error("Unknown target") }
                val targetId = recordIds[targetIndex]
                runBlocking { cases.deleteInstallmentUseCase(targetId) }
                report.put("deletedRecordId", targetId)
            } else if (mode == "edit-record") {
                val targetIndex = when (arguments.getString("target") ?: "A") { "A" -> 0; "B" -> 1; else -> error("Unknown target") }
                val targetId = recordIds[targetIndex]
                val current = runBlocking { installments.getInstallmentById(targetId) }!!
                val newAmount = (arguments.getString("newAmount") ?: "1500").toLong()
                val newTitle = arguments.getString("newTitle") ?: "${current.title}-EDITED"
                val shiftDueMillis = (arguments.getString("shiftDueMillis") ?: "60000").toLong()
                runBlocking {
                    installments.updateInstallment(
                        current.copy(
                            title = newTitle,
                            installmentAmount = newAmount,
                            nextDueDate = current.nextDueDate + shiftDueMillis
                        ),
                        emptyList(),
                        emptyList()
                    )
                }
                val updated = runBlocking { installments.getInstallmentById(targetId) }!!
                report.put("editedRecordId", targetId).put("newTitle", updated.title)
                    .put("newAmount", updated.installmentAmount).put("newDue", updated.nextDueDate)
            } else if (mode == "inspect-state") {
                if (arguments.getString("awaitWork") == "true") {
                    val selected = owned.getJSONArray("scheduled")
                    for (index in 0 until selected.length()) await("real queued reminder completed") {
                        val jobs = work.getWorkInfosForUniqueWork("installment_${selected.getLong(index)}").get(15, TimeUnit.SECONDS)
                        jobs.isNotEmpty() && jobs.all { it.state == WorkInfo.State.SUCCEEDED }
                    }
                }
            } else if (mode != "money") error("Unknown mode")

            val sourceObj = runBlocking { transactions.getSourceById(owned.getLong("source")) }!!
            val sourceTxs = runBlocking { transactions.getAllTransactions() }.filter { it.sourceId == owned.getLong("source") }
            val currentModels = recordIds.map { id -> id to runBlocking { installments.getInstallmentById(id) } }
            val cards = system.activeNotifications.filter { card -> recordIds.any { card.id == "installment_$it".hashCode() } }
            val noFinancialEffect = sourceObj.balance == 10000L && sourceTxs.isEmpty() &&
                currentModels.all { (_, item) -> item == null || item.paidInstallments == 0 }
            if (!allowMutatedState) {
                check(sourceObj.balance == 10000L)
                check(sourceTxs.isEmpty())
                for ((_, item) in currentModels) check(item!!.paidInstallments == 0)
            }
            report.put("owned", owned).put("noFinancialEffect", noFinancialEffect).put("mode", mode)
                .put("sourceBalance", sourceObj.balance)
                .put("sourceTransactionCount", sourceTxs.size)
                .put("sourceTransactions", JSONArray(sourceTxs.map {
                    JSONObject().put("id", it.id).put("amount", it.amount).put("description", it.description)
                }))
                .put("recordsState", JSONArray(currentModels.map { (id, item) ->
                    JSONObject().put("id", id).put("present", item != null)
                        .put("title", item?.title).put("amount", item?.installmentAmount)
                        .put("paidInstallments", item?.paidInstallments)
                        .put("isCompleted", item?.isCompleted).put("nextDueDate", item?.nextDueDate)
                        .put("updatedAt", item?.updatedAt)
                }))
                .put("activeCards", JSONArray(cards.map {
                    JSONObject().put("id", it.id).put("tag", it.tag)
                        .put("title", it.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
                        .put("body", it.notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
                }))
                .put("activeIds", JSONArray(system.activeNotifications.map { it.id }))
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

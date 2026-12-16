package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.NotificationManager as SystemNotifications
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.work.WorkManager
import com.kazemieh.common.model.*
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.notification.NotificationScheduler
import com.kazemieh.domain.repository.*
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.json.JSONArray
import org.json.JSONObject
import org.koin.java.KoinJavaComponent.getKoin

/** Host-operated gesture fixtures. Real repositories, scheduler and Workers; no UI acceptance assertions. */
class ReminderCohortInstrumentation : Instrumentation() {
    private lateinit var args: Bundle
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); args = arguments ?: Bundle(); start() }
    override fun onStart() {
        val report = JSONObject()
        val failures = mutableListOf<String>()
        try {
            check(Build.VERSION.SDK_INT == 31 && (Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")))
            check(args.getString("snapshotOwned") == "true")
            repeat(100) {
                if (runCatching { getKoin().get<NotificationScheduler>() }.isFailure) Thread.sleep(100)
            }
            val notes = getKoin().get<NoteRepository>()
            val shopping = getKoin().get<ShoppingRepository>()
            val checks = getKoin().get<CheckRepository>()
            val debts = getKoin().get<DebtRepository>()
            val transactions = getKoin().get<TransactionRepository>()
            val scheduler = getKoin().get<NotificationScheduler>()
            val publisher = getKoin().get<NotificationManager>()
            val system = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as SystemNotifications
            val work = WorkManager.getInstance(targetContext)
            val file = File(targetContext.filesDir, "qa-reminder-cohort-owned.json")
            val mode = args.getString("mode") ?: "prepare"
            val owned: JSONObject
            if (mode == "prepare") {
                check(!file.exists()) { "Preserve/recover previous cohort before preparing another" }
                val marker = "PP08-COHORT-${System.currentTimeMillis()}"
                owned = JSONObject().put("marker", marker).put("records", JSONArray())
                file.writeText(owned.toString())
                fun remember(kind: String, prefix: String, channel: String, id: Long) {
                    owned.getJSONArray("records").put(JSONObject().put("kind", kind).put("prefix", prefix)
                        .put("channel", channel).put("id", id))
                    file.writeText(owned.toString())
                }
                runBlocking {
                    val note = notes.getNoteById(2)!!
                    check(note.title == "PUSHQA.Note")
                    remember("note", "note", NotificationManager.CHANNEL_NOTE,
                        notes.addNote(note.copy(id = 0, title = "$marker-note", content = "$marker-body", reminderTime = null)))
                    remember("locked-note", "note", NotificationManager.CHANNEL_NOTE,
                        notes.addNote(note.copy(id = 0, title = "$marker-SECRET", content = "$marker-SECRET-BODY", isLocked = true, reminderTime = null)))
                    val item = shopping.getShoppingItemById(5)!!
                    check(item.name == "PUSHQA.Shopping")
                    remember("shopping", "shopping", NotificationManager.CHANNEL_SHOPPING,
                        shopping.addShoppingItem(item.copy(id = 0, name = "$marker-shopping", reminderTime = null)))
                    val checkModel = checks.getCheckById(2)!!
                    check(checkModel.sourceId == 5L && checkModel.personId == 4L)
                    remember("check", "check", NotificationManager.CHANNEL_CHEQUE,
                        checks.insertCheck(checkModel.copy(id = 0, description = marker, reminderEnabled = false)))
                    val debt = debts.getDebtById(1)!!
                    check(debt.description == "QA BASE Debt")
                    for (type in listOf(DebtType.OWED_BY_ME, DebtType.OWED_TO_ME)) {
                        remember(if (type == DebtType.OWED_BY_ME) "debt" else "receivable", "debt", NotificationManager.CHANNEL_DEBT,
                            debts.insertDebt(debt.copy(id = 0, type = type, amount = if (type == DebtType.OWED_BY_ME) 3100 else 4200,
                                description = marker, isSettled = false, reminderEnabled = false)))
                    }
                }
            } else {
                check(file.exists())
                owned = JSONObject(file.readText())
            }
            val rows = owned.getJSONArray("records")
            if (mode == "prepare" || mode == "reschedule") {
                val selected = args.getString("kind") ?: "all"
                val delay = (args.getString("delaySeconds") ?: "20").toLong()
                require(delay in 10..120)
                val due = System.currentTimeMillis() + delay * 1000
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONObject(i)
                    if (selected != "all" && selected != row.getString("kind")) continue
                    val id = row.getLong("id")
                    val prefix = row.getString("prefix")
                    val channel = row.getString("channel")
                    val name = "${prefix}_$id"
                    val previousWorkIds = work.getWorkInfosForUniqueWork(name)
                        .get(15, TimeUnit.SECONDS).map { it.id }.toSet()
                    scheduler.cancelReminder("${prefix}_$id")
                    publisher.cancelNotification("${prefix}_$id".hashCode(), channel, id)
                    runBlocking {
                        when (prefix) {
                            "note" -> notes.updateNote(notes.getNoteById(id)!!.copy(reminderTime = due))
                            "shopping" -> shopping.updateShoppingItem(shopping.getShoppingItemById(id)!!.copy(reminderTime = due))
                            "check" -> checks.updateCheck(checks.getCheckById(id)!!.copy(dueDate = due, reminderEnabled = true))
                            "debt" -> debts.updateDebt(debts.getDebtById(id)!!.copy(dueDate = due, reminderEnabled = true))
                        }
                    }
                    scheduler.scheduleReminder("${prefix}_$id", "STALE QA TITLE", "STALE QA BODY",
                        Instant.fromEpochMilliseconds(due).toLocalDateTime(TimeZone.currentSystemDefault()), channel, id)
                    val deadline = android.os.SystemClock.elapsedRealtime() + 15000
                    var enqueued = false
                    while (!enqueued && android.os.SystemClock.elapsedRealtime() < deadline) {
                        enqueued = work.getWorkInfosForUniqueWork(name).get(15, TimeUnit.SECONDS)
                            .any { it.id !in previousWorkIds && it.state != androidx.work.WorkInfo.State.CANCELLED }
                        if (!enqueued) Thread.sleep(25)
                    }
                    check(enqueued) { "New occurrence was not durably enqueued: $name" }
                    row.put("due", due)
                }
                file.writeText(owned.toString())
            } else check(mode == "inspect")
            val states = JSONArray()
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val name = "${row.getString("prefix")}_${row.getLong("id")}"
                val jobs = work.getWorkInfosForUniqueWork(name).get(15, TimeUnit.SECONDS)
                states.put(JSONObject().put("kind", row.getString("kind")).put("jobs", JSONArray(jobs.map { it.state.name })))
            }
            val ids = (0 until rows.length()).map { rows.getJSONObject(it).let { r -> "${r.getString("prefix")}_${r.getLong("id")}".hashCode() } }
            report.put("owned", owned).put("work", states)
                .put("cards", JSONArray(system.activeNotifications.filter { it.id in ids }.map { card ->
                    JSONObject().put("id", card.id).put("tag", card.tag).put("channel", card.notification.channelId)
                        .put("title", card.notification.extras.getCharSequence("android.title").toString())
                        .put("body", card.notification.extras.getCharSequence("android.text").toString())
                }))
                .put("transactionCount", runBlocking { transactions.getAllTransactions() }.size)
        } catch (error: Throwable) { failures += error.stackTraceToString() }
        finish(if (failures.isEmpty()) -1 else 0, Bundle().apply {
            putInt("tests", 1); putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n")); putString("result", report.toString())
        })
    }
}

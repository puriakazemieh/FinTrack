package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.NotificationManager as SystemNotifications
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import com.kazemieh.common.model.*
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.AddTransactionUseCase
import com.kazemieh.domain.usecase.UpdateTransactionUseCase
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.koin.java.KoinJavaComponent.getKoin

/** Creates a real 80% crossing for host-operated budget notification gestures. */
class BudgetNotificationAcceptanceInstrumentation : Instrumentation() {
    private lateinit var args: Bundle
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); args = arguments ?: Bundle(); start() }
    override fun onStart() {
        val failures = mutableListOf<String>()
        val result = JSONObject()
        try {
            check(Build.VERSION.SDK_INT == 31 && (Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")))
            check(args.getString("snapshotOwned") == "true")
            repeat(100) {
                if (runCatching { getKoin().get<BudgetRepository>() }.isFailure) Thread.sleep(100)
            }
            val budgets = getKoin().get<BudgetRepository>()
            val tx = getKoin().get<TransactionRepository>()
            val publisher = getKoin().get<NotificationManager>()
            val system = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as SystemNotifications
            val file = File(targetContext.filesDir, "qa-budget-gesture-owned.json")
            val manifest = if (file.exists()) JSONObject(file.readText()) else JSONObject().put("records", JSONArray())
            val mode = args.getString("mode") ?: "prepare"
            if (args.getString("clearOwnCards") == "true") {
                val previousCards = system.activeNotifications.size
                system.cancelAll() // Only this target app, protected by the acknowledged host snapshot.
                val deadline = SystemClock.elapsedRealtime() + 5000
                while (system.activeNotifications.isNotEmpty() && SystemClock.elapsedRealtime() < deadline) Thread.sleep(25)
                check(system.activeNotifications.isEmpty())
                result.put("clearedOwnCards", previousCards)
            }
            if (mode == "prepare") runBlocking {
                val marker = "PP08-BUDGET-${System.currentTimeMillis()}"
                val template = budgets.getBudgetWithProgressById(4)!!.budget
                check(template.categoryId == 17L && template.amount == 100000L && template.period == BudgetPeriod.MONTHLY)
                check(tx.getTagById(11) != null && tx.getPersonById(4) != null)
                val source = tx.addSource(Source(name = marker, balance = 100000, colorId = 0, iconId = 0))
                val row = JSONObject().put("marker", marker).put("source", source)
                manifest.getJSONArray("records").put(row)
                file.writeText(manifest.toString())
                val sourceModel = tx.getSourceById(source)!!
                check(sourceModel.currencyCode == "IRT")
                val id = budgets.addBudget(Budget(categoryId = 6, amount = 10000, period = BudgetPeriod.MONTHLY,
                    startAt = template.startAt, sourceId = source, tagIds = listOf(11), personIds = listOf(4),
                    isAlertEnabled = true, currencyCode = "IRT", seriesId = Budget.generateSeriesId()))
                check(id > 0)
                row.put("budget", id)
                file.writeText(manifest.toString())
                val transaction = getKoin().get<AddTransactionUseCase>()(Transaction(id = 0, amount = 8000,
                    type = TransactionType.EXPENSE, categoryId = 6, sourceId = source, description = marker,
                    currencyCode = "IRT"), listOf(11), listOf(4))
                check(transaction > 0)
                row.put("transaction", transaction)
                file.writeText(manifest.toString())
                val progress = budgets.getBudgetWithProgressById(id)!!
                check(progress.exactPercentage() == 80 && progress.spentAmount == 8000L)
                check(tx.getSourceById(source)!!.balance == 92000L)
                val tag = "fintrack:${NotificationManager.CHANNEL_BUDGET}:$id"
                val expectCard = args.getString("expectCard") != "false"
                val deadline = SystemClock.elapsedRealtime() + if (expectCard) 5000 else 400
                while (SystemClock.elapsedRealtime() < deadline &&
                    (!expectCard || system.activeNotifications.none { it.tag == tag })) Thread.sleep(25)
                val card = system.activeNotifications.singleOrNull { it.tag == tag }
                check((card != null) == expectCard) { "Budget card expectation=$expectCard, actual=${card != null}" }
                row.put("tag", tag)
                if (card != null) row.put("notificationId", card.id)
                file.writeText(manifest.toString())
                result.put("current", row).put("percentage", progress.exactPercentage()).put("balance", 92000)
                    .put("expectedCard", expectCard).put("cardVisible", card != null)
                if (card != null) result
                    .put("title", card.notification.extras.getCharSequence("android.title").toString())
                    .put("body", card.notification.extras.getCharSequence("android.text").toString())
            } else if (mode == "thresholds") {
                runBlocking { verifyThresholds(budgets, tx, system, manifest, file, result) }
            } else check(mode == "inspect")
            result.put("owned", manifest)
        } catch (error: Throwable) { failures += error.stackTraceToString() }
        finish(if (failures.isEmpty()) -1 else 0, Bundle().apply {
            putInt("tests", 1); putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n")); putString("result", result.toString())
        })
    }

    private suspend fun verifyThresholds(
        budgets: BudgetRepository,
        transactions: TransactionRepository,
        system: SystemNotifications,
        manifest: JSONObject,
        file: File,
        result: JSONObject,
    ) {
        val koin = getKoin()
        val add = koin.get<AddTransactionUseCase>()
        val update = koin.get<UpdateTransactionUseCase>()
        val now = System.currentTimeMillis()
        val marker = "QA-N3-threshold-$now"
        suspend fun source(label: String) =
            transactions.addSource(Source(name = "$marker-$label", balance = 100000, colorId = 0, iconId = 0))
        val matching = source("matching")
        val other = source("other")
        val muted = source("muted")
        suspend fun budget(sourceId: Long, alerts: Boolean) =
            budgets.addBudget(Budget(categoryId = 6, amount = 10000, period = BudgetPeriod.MONTHLY,
                startAt = now - 3600000, sourceId = sourceId, isAlertEnabled = alerts, currencyCode = "IRT",
                seriesId = Budget.generateSeriesId()))
        val activeBudget = budget(matching, true)
        val mutedBudget = budget(muted, false)
        manifest.getJSONArray("records").put(JSONObject().put("marker", marker).put("source", matching)
            .put("otherSource", other).put("mutedSource", muted).put("budget", activeBudget)
            .put("mutedBudget", mutedBudget))
        file.writeText(manifest.toString())
        fun card(id: Long) = system.activeNotifications.singleOrNull {
            it.tag == "fintrack:${NotificationManager.CHANNEL_BUDGET}:$id"
        }
        fun awaitCard(after: Long): Long {
            val deadline = SystemClock.elapsedRealtime() + 6000
            do {
                val postTime = card(activeBudget)?.postTime
                if (postTime != null && postTime > after) return postTime
                Thread.sleep(50)
            } while (SystemClock.elapsedRealtime() < deadline)
            error("No fresh card for budget $activeBudget after $after")
        }
        fun expense(sourceId: Long, amount: Long) = Transaction(id = 0, amount = amount,
            type = TransactionType.EXPENSE, categoryId = 6, sourceId = sourceId,
            description = marker, currencyCode = "IRT")
        suspend fun percentage(id: Long): Int {
            val progress: BudgetWithProgress = checkNotNull(budgets.getBudgetWithProgressById(id))
            return progress.exactPercentage()
        }
        check(add(expense(other, 8500), emptyList(), emptyList()) > 0)
        check(add(expense(muted, 8500), emptyList(), emptyList()) > 0)
        check(percentage(activeBudget) == 0 && percentage(mutedBudget) == 85)
        val initial = expense(matching, 7900)
        var saved = initial.copy(id = add(initial, emptyList(), emptyList()))
        check(saved.id > 0 && percentage(activeBudget) == 79)
        Thread.sleep(450)
        check(card(activeBudget) == null && card(mutedBudget) == null)
        suspend fun change(amount: Long, expectedPercent: Int) {
            val next = saved.copy(amount = amount)
            check(update(saved, next, emptyList(), emptyList()) > 0)
            saved = next
            check(percentage(activeBudget) == expectedPercent)
        }
        change(8100, 81)
        val first = awaitCard(0)
        change(8400, 84)
        Thread.sleep(450)
        check(card(activeBudget)?.postTime == first) { "Repeated level replaced the first card" }
        change(12300, 123)
        val second = awaitCard(first)
        check(card(mutedBudget) == null)
        check(transactions.getSourceById(matching)?.balance == 87700L)
        result.put("thresholds", JSONObject().put("budget", activeBudget).put("mutedBudget", mutedBudget)
            .put("wrongSourceIgnored", true).put("alertsOffIgnored", true)
            .put("percentages", JSONArray(listOf(79, 81, 84, 123))).put("firstPost", first)
            .put("secondPost", second).put("balance", 87700))
    }
}

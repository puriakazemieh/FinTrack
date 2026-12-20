package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.ToolFeature
import com.kazemieh.debt.ui.add.AddDebtIntent
import com.kazemieh.debt.ui.add.AddDebtViewModel
import com.kazemieh.domain.notification.NotificationScheduler
import com.kazemieh.domain.repository.DebtRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.DebtUseCaseGroup
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.preferences.FinTrackPreferences
import kotlinx.coroutines.runBlocking
import org.koin.java.KoinJavaComponent.getKoin

/** Opt-in emulator probe: load and description-only save through the real form. */
class DebtReminderFormInstrumentation : Instrumentation() {
    private var arguments = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        this.arguments = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        if (arguments.getString("mode") == "lifecycle") {
            verifyLifecycle()
            return
        }
        val ids = mutableListOf<Long>()
        val failures = mutableListOf<String>()
        var tests = 0
        var cases: DebtUseCaseGroup? = null
        var scheduler: NotificationScheduler? = null
        try {
            check(Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")) { "Emulator only" }
            var repository: DebtRepository? = null
            repeat(100) {
                if (repository == null) repository = runCatching { getKoin().get<DebtRepository>() }.getOrNull()
                if (repository == null) Thread.sleep(100)
            }
            val records = checkNotNull(repository)
            cases = getKoin().get<DebtUseCaseGroup>()
            scheduler = getKoin().get<NotificationScheduler>()
            val work = WorkManager.getInstance(targetContext)
            lateinit var vm: AddDebtViewModel
            runOnMainSync { vm = getKoin().get<AddDebtViewModel>() }
            for (type in DebtType.entries) for (enabled in listOf(true, false)) {
                tests++
                val name = "$type/$enabled"
                try {
                    // Existing BASE-01b fixtures supply real person/category/source relations.
                    val base = runBlocking { records.getDebtById(if (type == DebtType.OWED_BY_ME) 1 else 2) }!!
                    check(base.type == type && !base.isSettled)
                    val original = base.copy(id = 0, description = "QA-DEBT-FORM-${System.currentTimeMillis()}-$name",
                        dueDate = System.currentTimeMillis() + 86400000L, reminderEnabled = enabled)
                    val id = runBlocking { cases!!.addDebtUseCase(original) }
                    ids += id
                    val persisted = runBlocking { records.getDebtById(id) }!!
                    val originalTags = runBlocking { cases!!.getDebtWithRelationsUseCase(id) }!!.tags
                    if (enabled) check(work.getWorkInfosForUniqueWork("debt_$id").get().any { !it.state.isFinished })
                    runOnMainSync { vm.onIntent(AddDebtIntent.LoadDebt(id)) }
                    await("load $name") { vm.state.value.debtId == id }
                    val loadedCorrectly = vm.state.value.reminderEnabled == enabled
                    runOnMainSync {
                        vm.onIntent(AddDebtIntent.SetDescription(original.description + " edited"))
                        vm.onIntent(AddDebtIntent.Submit)
                    }
                    var saved = runBlocking { records.getDebtById(id) }!!
                    await("save $name") {
                        saved = runBlocking { records.getDebtById(id) }!!
                        saved.description == original.description + " edited"
                    }
                    check(loadedCorrectly) { "Loaded reminder flag differs from persisted $enabled" }
                    check(saved.reminderEnabled == enabled) { "Description-only save lost reminder" }
                    check(saved.copy(description = persisted.description, updatedAt = persisted.updatedAt) == persisted) {
                        "Other debt fields changed"
                    }
                    check(runBlocking { cases!!.getDebtWithRelationsUseCase(id) }!!.tags == originalTags)
                    await("work $name") {
                        val active = work.getWorkInfosForUniqueWork("debt_$id").get().filter { !it.state.isFinished }
                        if (enabled) active.size == 1 && active.single().state == WorkInfo.State.ENQUEUED else active.isEmpty()
                    }
                } catch (error: Throwable) { failures += "$name: ${error.stackTraceToString()}" }
            }
        } catch (error: Throwable) { failures += "setup: ${error.stackTraceToString()}" }
        finally {
            ids.forEach { id ->
                runCatching { scheduler?.cancelReminder("debt_$id") }
                runCatching { runBlocking { cases?.deleteDebtUseCase?.invoke(id) } }
            }
        }
        finish(if (failures.isEmpty() && tests == 4) -1 else 0, Bundle().apply {
            putInt("tests", tests); putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n")); putString("record_ids", ids.joinToString(","))
        })
    }
    private fun await(name: String, condition: () -> Boolean) {
        repeat(100) { if (condition()) return; Thread.sleep(100) }
        error("Timed out: $name")
    }

    private fun verifyLifecycle() {
        val ids = mutableListOf<Long>()
        val evidence = mutableListOf<String>()
        var failure = ""
        var cases: DebtUseCaseGroup? = null
        var preferences: PreferenceUseCases? = null
        var originalDisabled = ""
        try {
            check(Build.VERSION.SDK_INT == 31 && Build.HARDWARE.contains("ranchu"))
            check(arguments.getString("snapshotOwned") == "true")
            await("debt dependencies") { runCatching { getKoin().get<DebtRepository>() }.isSuccess }
            val koin = getKoin()
            val debtRepository = koin.get<DebtRepository>()
            val transactions = koin.get<TransactionRepository>()
            val group = koin.get<DebtUseCaseGroup>().also { cases = it }
            val prefs = koin.get<PreferenceUseCases>()
            originalDisabled = prefs.getStringPreference(FinTrackPreferences.PREF_DISABLED_TOOLS, "")
            preferences = prefs
            val disabledTools = ToolFeature.parseDisabled(originalDisabled)
            check(ToolFeature.DEBT !in disabledTools) { "Debt tool must start enabled" }
            val work = WorkManager.getInstance(targetContext)
            val system = targetContext.getSystemService(NotificationManager::class.java)
            val base = runBlocking { checkNotNull(debtRepository.getDebtById(1)) }
            check(base.description == "QA BASE Debt" && !base.isSettled)
            val count = runBlocking { transactions.getTransactionCount() }
            val balance = base.sourceId?.let { id -> runBlocking { transactions.getSourceById(id)?.balance } }
            fun jobs(id: Long) = work.getWorkInfosForUniqueWork("debt_$id").get()
            fun card(id: Long) = system.activeNotifications.singleOrNull {
                it.tag == "fintrack:debt_reminders:$id"
            }
            fun add(type: DebtType, label: String, due: Long): Long = runBlocking {
                group.addDebtUseCase(base.copy(id = 0, type = type, description = "QA-N6-lifecycle-$label-$type",
                    dueDate = due, reminderEnabled = true)).also(ids::add)
            }
            val oldDue = System.currentTimeMillis() + 9000
            val newDue = oldDue + 11000
            val edited = DebtType.entries.map { add(it, "edit", oldDue) }
            val deleted = DebtType.entries.map { add(it, "delete", oldDue) }
            for (id in edited + deleted) await("initial debt_$id") { jobs(id).any { !it.state.isFinished } }
            val previousJobs = edited.associateWith { id -> jobs(id).single { !it.state.isFinished }.id }
            for (id in edited) runBlocking {
                val original = checkNotNull(debtRepository.getDebtById(id))
                group.updateDebtUseCase(original.copy(dueDate = newDue))
            }
            for (id in deleted) runBlocking { group.deleteDebtUseCase(id) }
            for (id in deleted) await("cancel debt_$id") { jobs(id).none { !it.state.isFinished } }
            for (id in edited) await("replace debt_$id") {
                jobs(id).none { it.id == previousJobs[id] && !it.state.isFinished } &&
                    jobs(id).count { !it.state.isFinished } == 1
            }
            val replacementJobs = edited.associateWith { id -> jobs(id).single { !it.state.isFinished }.id }
            while (System.currentTimeMillis() < newDue - 1000) {
                check((edited + deleted).none { card(it) != null }) { "An old occurrence published a card" }
                Thread.sleep(100)
            }
            for (id in edited) await("deliver new debt_$id") {
                jobs(id).any { it.id == replacementJobs[id] && it.state == WorkInfo.State.SUCCEEDED } &&
                    (card(id)?.postTime ?: 0) >= newDue - 1000
            }
            check(deleted.none { card(it) != null })
            evidence += "oldDue=$oldDue newDue=$newDue edited=$edited replacements=$replacementJobs deleted=$deleted"

            prefs.setStringPreference(FinTrackPreferences.PREF_DISABLED_TOOLS,
                ToolFeature.serializeDisabled(disabledTools + ToolFeature.DEBT))
            val blockedDue = System.currentTimeMillis() + 5500
            val blocked = DebtType.entries.map { add(it, "tool-off", blockedDue) }
            for (id in blocked) await("suppressed debt_$id") {
                jobs(id).any { it.state == WorkInfo.State.SUCCEEDED }
            }
            check(blocked.none { card(it) != null })
            check(runBlocking { transactions.getTransactionCount() } == count)
            check(base.sourceId?.let { id -> runBlocking { transactions.getSourceById(id)?.balance } } == balance)
            check(runBlocking { (edited + blocked).all { debtRepository.getDebtById(it)?.isSettled == false } })
            evidence += "toolOff=$blocked allSuppressed=true transactions=$count balance=$balance"
        } catch (error: Throwable) {
            failure = error.stackTraceToString()
        } finally {
            preferences?.setStringPreference(FinTrackPreferences.PREF_DISABLED_TOOLS, originalDisabled)
            val system = targetContext.getSystemService(NotificationManager::class.java)
            for (id in ids) {
                system.cancel("fintrack:debt_reminders:$id", "debt_$id".hashCode())
                runCatching { runBlocking { cases?.deleteDebtUseCase?.invoke(id) } }
            }
        }
        finish(if (failure.isEmpty()) -1 else 0, Bundle().apply {
            putInt("failures", if (failure.isEmpty()) 0 else 1)
            putString("failure_details", failure)
            putString("lifecycle", evidence.joinToString("\n"))
        })
    }
}

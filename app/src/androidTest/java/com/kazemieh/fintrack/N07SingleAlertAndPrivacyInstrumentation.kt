package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.Notification
import android.app.NotificationManager as SystemNotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.work.ForegroundInfo
import androidx.work.ForegroundUpdater
import androidx.work.ListenableWorker
import androidx.work.ProgressUpdater
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.impl.utils.SerialExecutorImpl
import androidx.work.impl.utils.taskexecutor.TaskExecutor
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.common.model.Note
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.notification.NotificationScheduler
import com.kazemieh.domain.notification.notificationTag
import com.kazemieh.domain.repository.InstallmentRepository
import com.kazemieh.domain.repository.NoteRepository
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.notifications.AndroidNotificationManager
import com.kazemieh.notifications.NotificationWorker
import com.kazemieh.notifications.ui.NotificationSettingsIntent
import com.kazemieh.notifications.ui.NotificationSettingsViewModel
import com.kazemieh.preferences.FinTrackPreferences
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.json.JSONObject
import org.koin.java.KoinJavaComponent.getKoin

/**
 * Verifies N-07 requirements on the selected emulator:
 * 1) Single alert per fresh event across Activity recreation, same-card update, budget tiers, and Work retry.
 * 2) Lockscreen privacy settings across SMS, amounts, and locked notes regardless of lock state at arrival.
 */
class N07SingleAlertAndPrivacyInstrumentation : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    @Suppress("RestrictedApi")
    override fun onStart() {
        val failures = mutableListOf<String>()
        val report = JSONObject()
        var tests = 0

        fun test(name: String, block: () -> Unit) {
            tests++
            try {
                block()
            } catch (t: Throwable) {
                failures += "$name: ${t.stackTraceToString()}"
            }
        }

        var prefsOrNull: PreferenceUseCases? = null
        repeat(100) {
            if (prefsOrNull == null) prefsOrNull = runCatching { getKoin().get<PreferenceUseCases>() }.getOrNull()
            if (prefsOrNull == null) Thread.sleep(100)
        }
        val prefs = checkNotNull(prefsOrNull) { "Koin DI unavailable" }
        val installments = getKoin().get<InstallmentRepository>()
        val notes = getKoin().get<NoteRepository>()
        val scheduler = getKoin().get<NotificationScheduler>()
        val system = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as SystemNotificationManager
        val deliveryPrefs = targetContext.getSharedPreferences(AndroidNotificationManager.DELIVERY_PREFERENCES, Context.MODE_PRIVATE)
        val publisher = AndroidNotificationManager(targetContext, prefs, NoOpAnalyticsService(), installments)
        publisher.createChannels()
        check(publisher.hasPermission()) { "POST_NOTIFICATIONS permission required" }

        val prevQuickAdd = prefs.getBooleanPreference(FinTrackPreferences.PREF_QUICK_ADD_NOTIF_ENABLED, false)
        val prevHideLock = prefs.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, false)
        val prevHideBalance = prefs.getStringPreference(FinTrackPreferences.PREF_HIDE_BALANCE, "false")
        val hadQuickDismissed = deliveryPrefs.contains(AndroidNotificationManager.QUICK_ADD_DISMISSED)
        val prevQuickDismissed = deliveryPrefs.getBoolean(AndroidNotificationManager.QUICK_ADD_DISMISSED, false)

        val cleanupNoteIds = mutableListOf<Long>()
        val cleanupCards = mutableListOf<Triple<Int, String, Long?>>()
        val cleanupWorkKeys = mutableListOf<String>()
        val cleanupDeliveryKeys = mutableListOf<String>()

        try {
            // 1. Activity recreation keeps QuickAdd single-alert (FLAG_ONLY_ALERT_ONCE) & respects dismissed flag
            test("activity_recreation_quick_add_no_realert") {
                prefs.setBooleanPreference(FinTrackPreferences.PREF_QUICK_ADD_NOTIF_ENABLED, true)
                deliveryPrefs.edit().remove(AndroidNotificationManager.QUICK_ADD_DISMISSED).commit()
                val activity = startActivitySync(
                    Intent(targetContext, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                ) as MainActivity
                try {
                    val qaTag = notificationTag(NotificationManager.CHANNEL_QUICK_ADD, NotificationManager.ID_QUICK_ADD)
                    val first = awaitCardByTag(system, NotificationManager.ID_QUICK_ADD, qaTag)
                    check(first.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) {
                        "QuickAdd missing FLAG_ONLY_ALERT_ONCE"
                    }
                    runOnMainSync { activity.recreate() }
                    Thread.sleep(1500)
                    val afterRecreate = system.activeNotifications.filter { it.id == NotificationManager.ID_QUICK_ADD && it.tag == qaTag }
                    check(afterRecreate.size == 1) { "Expected 1 QuickAdd after recreate, got ${afterRecreate.size}" }
                    check(afterRecreate.single().notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) {
                        "QuickAdd lost FLAG_ONLY_ALERT_ONCE after recreate"
                    }
                    // When dismissed, recreating MainActivity must NOT re-post QuickAdd
                    deliveryPrefs.edit().putBoolean(AndroidNotificationManager.QUICK_ADD_DISMISSED, true).commit()
                    publisher.cancelNotification(NotificationManager.ID_QUICK_ADD, NotificationManager.CHANNEL_QUICK_ADD)
                    Thread.sleep(300)
                    runOnMainSync { activity.recreate() }
                    Thread.sleep(1200)
                    check(system.activeNotifications.none { it.id == NotificationManager.ID_QUICK_ADD && it.tag == qaTag }) {
                        "Dismissed QuickAdd returned on Activity recreate"
                    }
                    report.put("activityRecreationQuickAddSingleAlert", true)
                } finally {
                    runOnMainSync { activity.finish() }
                }
            }

            // 2. Updating the same card sets FLAG_ONLY_ALERT_ONCE and Budget same-tier dedupes
            test("same_card_update_and_budget_dedupe") {
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, false)
                prefs.setStringPreference(FinTrackPreferences.PREF_HIDE_BALANCE, "false")

                val id = 787001
                val tag = notificationTag(NotificationManager.CHANNEL_DEBT, id, 787001L)
                cleanupCards += Triple(id, NotificationManager.CHANNEL_DEBT, 787001L)
                publisher.showNotification(id, "QA Update", "First payload 100", NotificationManager.CHANNEL_DEBT, 787001L)
                val c1 = awaitCardByTag(system, id, tag)
                check(c1.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
                check(c1.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString() == "First payload 100")

                publisher.showNotification(id, "QA Update", "Second payload 200", NotificationManager.CHANNEL_DEBT, 787001L)
                Thread.sleep(400)
                val updated = system.activeNotifications.filter { it.id == id && it.tag == tag }
                check(updated.size == 1) { "Same-card update duplicated cards: ${updated.size}" }
                check(updated.single().notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
                check(updated.single().notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString() == "Second payload 200")

                // Budget same-tier dedupe vs Tier 2 escalation
                val budgetId = 787004L
                val bKey = "budget_alert_${budgetId}_1000"
                cleanupDeliveryKeys += bKey
                deliveryPrefs.edit().remove(bKey).commit()
                val bTag = notificationTag(NotificationManager.CHANNEL_BUDGET, budgetId.toInt(), budgetId)
                cleanupCards += Triple(budgetId.toInt(), NotificationManager.CHANNEL_BUDGET, budgetId)

                publisher.showBudgetAlert(budgetId, 6, "خوراک", 84, 1000L, 180_000L)
                val b1 = awaitCardByTag(system, budgetId.toInt(), bTag)
                val t1Text = b1.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                val t1When = b1.notification.`when`
                check(b1.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)

                // Same tier (92%): must suppress completely without re-posting
                publisher.showBudgetAlert(budgetId, 6, "خوراک", 92, 1000L, 180_000L)
                Thread.sleep(300)
                val b2 = awaitCardByTag(system, budgetId.toInt(), bTag)
                check(b2.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString() == t1Text) {
                    "Same-tier budget updated unexpectedly"
                }
                check(b2.notification.`when` == t1When) { "Same-tier budget re-posted!" }

                // Tier 2 escalation (103%): alerts once with FLAG_ONLY_ALERT_ONCE = 0
                publisher.showBudgetAlert(budgetId, 6, "خوراک", 103, 1000L, 180_000L)
                Thread.sleep(300)
                val b3 = awaitCardByTag(system, budgetId.toInt(), bTag)
                val t2Text = b3.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(t2Text != t1Text) { "Tier 2 escalation did not update text" }
                check(b3.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE == 0) {
                    "Tier 2 escalation unexpectedly suppressed alert"
                }

                // Same Tier 2 (110%): suppressed completely
                publisher.showBudgetAlert(budgetId, 6, "خوراک", 110, 1000L, 180_000L)
                Thread.sleep(300)
                val b4 = awaitCardByTag(system, budgetId.toInt(), bTag)
                check(b4.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString() == t2Text) {
                    "Same Tier 2 budget re-alerted"
                }
                report.put("sameCardUpdateOnlyAlertOnce", true).put("budgetSameTierDeduped", true)
            }

            // 3. Scheduled Work retry (runAttemptCount > 0 after delivery) does not re-post or re-alert
            test("scheduled_work_retry_suppresses_duplicate_alert") {
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, false)
                val due = System.currentTimeMillis() - 1_000
                val noteId = runBlocking {
                    notes.addNote(Note(title = "QA-N07-RETRY-NOTE", content = "retry body", isLocked = false, reminderTime = due))
                }
                cleanupNoteIds += noteId
                val key = "note_$noteId"
                val notifId = key.hashCode()
                val tag = notificationTag(NotificationManager.CHANNEL_NOTE, notifId, noteId)
                cleanupCards += Triple(notifId, NotificationManager.CHANNEL_NOTE, noteId)

                val workId = UUID.randomUUID()
                val deliveryKey = "delivered_work_$workId"
                cleanupDeliveryKeys += deliveryKey
                deliveryPrefs.edit().remove(deliveryKey).commit()

                val input = NotificationWorker.createInputData(
                    title = "یادداشت",
                    message = "QA-N07-RETRY-NOTE",
                    channelId = NotificationManager.CHANNEL_NOTE,
                    notificationId = notifId,
                    extraId = noteId,
                    scheduledTimeMillis = due
                )
                val bgExecutor = Executors.newSingleThreadExecutor()
                val taskExecutor = object : TaskExecutor {
                    private val serial = SerialExecutorImpl(bgExecutor)
                    override fun getMainThreadExecutor(): Executor = Executor { it.run() }
                    override fun getSerialTaskExecutor(): SerialExecutorImpl = serial
                }
                val progressUpdater = ProgressUpdater { _, _, _ -> Futures.immediateFuture(null) }
                val foregroundUpdater = ForegroundUpdater { _, _, _: ForegroundInfo -> Futures.immediateFuture(null) }
                val workerFactory = object : WorkerFactory() {
                    override fun createWorker(appContext: Context, workerClassName: String, params: WorkerParameters): ListenableWorker? = null
                }

                // Attempt 0: delivers once and records delivered_work_<uuid> = true
                val params0 = WorkerParameters(
                    workId, input, listOf(key), WorkerParameters.RuntimeExtras(),
                    0, 0, bgExecutor, Dispatchers.Default, taskExecutor, workerFactory, progressUpdater, foregroundUpdater
                )
                val res0 = runBlocking { NotificationWorker(targetContext, params0).doWork() }
                check(res0 == ListenableWorker.Result.success()) { "Attempt 0 failed: $res0" }
                check(deliveryPrefs.getBoolean(deliveryKey, false)) { "deliveryKey not marked after attempt 0" }
                awaitCardByTag(system, notifId, tag)

                // Simulate user swiping card before WorkManager retries
                publisher.cancelNotification(notifId, NotificationManager.CHANNEL_NOTE, noteId)
                Thread.sleep(300)
                check(system.activeNotifications.none { it.id == notifId && it.tag == tag })

                // Attempt 1 (retry): MUST return success without re-posting the swiped card!
                val params1 = WorkerParameters(
                    workId, input, listOf(key), WorkerParameters.RuntimeExtras(),
                    1, 0, bgExecutor, Dispatchers.Default, taskExecutor, workerFactory, progressUpdater, foregroundUpdater
                )
                val res1 = runBlocking { NotificationWorker(targetContext, params1).doWork() }
                check(res1 == ListenableWorker.Result.success()) { "Attempt 1 failed: $res1" }
                Thread.sleep(400)
                check(system.activeNotifications.none { it.id == notifId && it.tag == tag }) {
                    "Retry attempt 1 resurrected/re-alerted a previously delivered notification!"
                }
                bgExecutor.shutdownNow()
                report.put("workRetrySuppressedAfterDelivery", true)
            }

            test("enabling_privacy_redacts_existing_cards_without_losing_actions") {
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, false)
                val id = 787015
                val draftId = 787015L
                val tag = notificationTag(NotificationManager.CHANNEL_SMS, id, draftId)
                cleanupCards += Triple(id, NotificationManager.CHANNEL_SMS, draftId)
                publisher.showStickyNotification(id, "پیامک بانکی شناسایی شد", "PRIVATE-EXISTING-SMS ۹۹,۰۰۰", draftId)
                val before = awaitCardByTag(system, id, tag).notification
                check(before.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("PRIVATE-EXISTING-SMS"))
                val channelBefore = system.getNotificationChannel(before.channelId)
                val viewModel = NotificationSettingsViewModel(NoOpAnalyticsService(), prefs, publisher)
                runOnMainSync { viewModel.onIntent(NotificationSettingsIntent.ToggleHideLockscreenSensitive) }
                awaitCondition {
                    system.activeNotifications.singleOrNull { it.id == id && it.tag == tag }?.notification?.let {
                        !it.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("PRIVATE-EXISTING-SMS")
                    } == true
                }
                val after = awaitCardByTag(system, id, tag).notification
                check(after.publicVersion != null)
                check(after.channelId == before.channelId)
                check(system.getNotificationChannel(after.channelId) == channelBefore) { "Privacy changed channel choices" }
                check(after.contentIntent == before.contentIntent && after.deleteIntent == before.deleteIntent)
                check(after.actions.size == before.actions.size)
                check(after.actions.map { it.actionIntent } == before.actions.map { it.actionIntent })
                check(after.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
                report.put("privacyToggleRedactsExistingCards", true)
                    .put("privacyUpdatePreservesActionsAndChannel", true)
            }

            // 4. Lockscreen privacy across SMS, amounts, and locked notes
            test("lockscreen_privacy_controls_sms_amounts_and_locked_notes") {
                // 4A. Toggle OFF: locked note STILL hides title/content via real WorkManager delivery
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, false)
                prefs.setStringPreference(FinTrackPreferences.PREF_HIDE_BALANCE, "false")
                val dueLocked = System.currentTimeMillis() + 2_500
                val lockedId = runBlocking {
                    notes.addNote(Note(title = "SECRET-LOCKED-TITLE", content = "SECRET-LOCKED-BODY", isLocked = true, reminderTime = dueLocked))
                }
                cleanupNoteIds += lockedId
                val lockedKey = "note_$lockedId"
                cleanupWorkKeys += lockedKey
                cleanupCards += Triple(lockedKey.hashCode(), NotificationManager.CHANNEL_NOTE, lockedId)
                scheduler.scheduleReminder(
                    lockedKey, "یادداشت‌ها", "SECRET-LOCKED-TITLE",
                    Instant.fromEpochMilliseconds(dueLocked).toLocalDateTime(TimeZone.currentSystemDefault()),
                    NotificationManager.CHANNEL_NOTE, lockedId
                )
                val work = WorkManager.getInstance(targetContext)
                val deadline = System.currentTimeMillis() + 25_000
                var finished: WorkInfo? = null
                while (System.currentTimeMillis() < deadline) {
                    finished = work.getWorkInfosForUniqueWork(lockedKey).get(5, TimeUnit.SECONDS).singleOrNull()
                    if (finished?.state?.isFinished == true) break
                    Thread.sleep(150)
                }
                check(finished?.state == WorkInfo.State.SUCCEEDED) { "Locked note worker did not succeed: ${finished?.state}" }
                val lockedCard = awaitCardByTag(system, lockedKey.hashCode(), notificationTag(NotificationManager.CHANNEL_NOTE, lockedKey.hashCode(), lockedId))
                val lockedText = lockedCard.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(!lockedText.contains("SECRET-LOCKED")) { "Locked note leaked secret title/body when privacy OFF: $lockedText" }

                // 4B. Toggle ON (even while device is unlocked): SMS, amounts, shopping, and unlocked notes redact + attach publicVersion
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, true)
                val smsId = 787010
                val smsTag = notificationTag(NotificationManager.CHANNEL_SMS, smsId, 787010L)
                cleanupCards += Triple(smsId, NotificationManager.CHANNEL_SMS, 787010L)
                publisher.showStickyNotification(smsId, "پیامک بانکی شناسایی شد", "تراکنش بلو بانک: ۹۹,۰۰۰ تومان", 787010L)
                val smsCard = awaitCardByTag(system, smsId, smsTag)
                val smsText = smsCard.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(!smsText.contains("۹۹,۰۰۰") && !smsText.contains("بلو")) { "Private SMS leaked bank/amount while unlocked: $smsText" }
                check(smsCard.notification.publicVersion != null) { "Private SMS missing publicVersion" }

                val debtId = 787011
                val debtTag = notificationTag(NotificationManager.CHANNEL_DEBT, debtId, 787011L)
                cleanupCards += Triple(debtId, NotificationManager.CHANNEL_DEBT, 787011L)
                publisher.showNotification(debtId, "سررسید پرداخت بدهی", "موعد تسویه علی (۲۵۰,۰۰۰ تومان)", NotificationManager.CHANNEL_DEBT, 787011L)
                val debtCard = awaitCardByTag(system, debtId, debtTag)
                val debtText = debtCard.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(!debtText.contains("۲۵۰,۰۰۰") && !debtText.contains("علی")) { "Private debt leaked amount/person: $debtText" }
                check(debtCard.notification.publicVersion != null)

                val instId = 787012
                val instTag = notificationTag(NotificationManager.CHANNEL_INSTALLMENT, instId, 787012L)
                cleanupCards += Triple(instId, NotificationManager.CHANNEL_INSTALLMENT, 787012L)
                publisher.showInstallmentNotification(instId, "یادآور سررسید قسط", "وام مسکن · ۵۰۰,۰۰۰ تومان", 787012L)
                val instCard = awaitCardByTag(system, instId, instTag)
                val instText = instCard.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(!instText.contains("۵۰۰,۰۰۰") && !instText.contains("وام مسکن")) { "Private installment leaked amount/title: $instText" }
                check(instCard.notification.publicVersion != null)

                val noteId2 = 787013
                val noteTag2 = notificationTag(NotificationManager.CHANNEL_NOTE, noteId2, 787013L)
                cleanupCards += Triple(noteId2, NotificationManager.CHANNEL_NOTE, 787013L)
                publisher.showNotification(noteId2, "یادداشت‌ها", "رمز محرمانه یادداشت", NotificationManager.CHANNEL_NOTE, 787013L)
                val noteCard2 = awaitCardByTag(system, noteId2, noteTag2)
                val noteText2 = noteCard2.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(!noteText2.contains("رمز محرمانه")) { "Private note leaked title: $noteText2" }

                val budgetId2 = 787014L
                val budgetKey2 = "budget_alert_${budgetId2}_2000"
                cleanupDeliveryKeys += budgetKey2
                deliveryPrefs.edit().remove(budgetKey2).commit()
                cleanupCards += Triple(budgetId2.toInt(), NotificationManager.CHANNEL_BUDGET, budgetId2)
                publisher.showBudgetAlert(budgetId2, 6, "خوراک", 88, 2000L, 180_000L)
                val budgetCard2 = awaitCardByTag(system, budgetId2.toInt(), notificationTag(NotificationManager.CHANNEL_BUDGET, budgetId2.toInt(), budgetId2))
                val budgetText2 = budgetCard2.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                check(!budgetText2.contains("88") && !budgetText2.contains("۸۸")) { "Private budget leaked percentage: $budgetText2" }
                check(budgetCard2.notification.publicVersion != null)

                report.put("lockedNoteRedactedEvenWhenPrefOff", true)
                    .put("privateModeRedactsSmsAmountsAndNotesEvenWhenUnlocked", true)
            }
        } catch (t: Throwable) {
            failures += "setup: ${t.stackTraceToString()}"
        } finally {
            cleanupWorkKeys.forEach { runCatching { scheduler.cancelReminder(it) } }
            cleanupCards.forEach { (id, ch, extra) -> runCatching { publisher.cancelNotification(id, ch, extra) } }
            cleanupNoteIds.forEach { id -> runCatching { runBlocking { notes.deleteNote(id) } } }
            cleanupDeliveryKeys.forEach { k -> deliveryPrefs.edit().remove(k).commit() }
            prefs.setBooleanPreference(FinTrackPreferences.PREF_QUICK_ADD_NOTIF_ENABLED, prevQuickAdd)
            prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, prevHideLock)
            prefs.setStringPreference(FinTrackPreferences.PREF_HIDE_BALANCE, prevHideBalance)
            deliveryPrefs.edit().apply {
                if (hadQuickDismissed) putBoolean(AndroidNotificationManager.QUICK_ADD_DISMISSED, prevQuickDismissed)
                else remove(AndroidNotificationManager.QUICK_ADD_DISMISSED)
            }.commit()
        }

        finish(if (failures.isEmpty() && tests == 5) -1 else 0, Bundle().apply {
            putInt("tests", tests)
            putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n"))
            putString("result", report.toString())
        })
    }

    private fun awaitCondition(condition: () -> Boolean) {
        repeat(30) {
            if (condition()) return
            Thread.sleep(100)
        }
        error("Notification update was not observed")
    }

    private fun awaitCardByTag(system: SystemNotificationManager, id: Int, tag: String) =
        run {
            repeat(30) {
                system.activeNotifications.firstOrNull { it.id == id && it.tag == tag }?.let { return@run it }
                Thread.sleep(100)
            }
            error("Card ($id, $tag) not posted")
        }
}

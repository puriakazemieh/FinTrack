package com.kazemieh.fintrack

import android.app.Instrumentation
import android.app.NotificationChannel
import android.app.NotificationManager as SystemNotificationManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.setContent
import com.kazemieh.designsystem.FintrackTheme
import com.kazemieh.notifications.ui.NotificationSettingsScreen
import com.kazemieh.notifications.ui.NotificationSettingsViewModel
import com.kazemieh.notifications.ui.NotificationSettingsIntent
import java.util.concurrent.atomic.AtomicBoolean
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import com.kazemieh.common.analytics.NoOpAnalyticsService
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.InstallmentRepository
import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.notifications.AndroidNotificationManager
import com.kazemieh.preferences.FinTrackPreferences
import org.json.JSONObject
import org.koin.java.KoinJavaComponent.getKoin

/** Verifies channel-upgrade migration, user choice preservation, and quiet-hours suppression on API 31. */
class NotificationUpgradeAndControlsInstrumentation : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val failures = mutableListOf<String>()
        val report = JSONObject()
        try {
            check(Build.VERSION.SDK_INT == 31 && (Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")))
            var preferences: PreferenceUseCases? = null
            repeat(100) {
                if (preferences == null) preferences = runCatching { getKoin().get<PreferenceUseCases>() }.getOrNull()
                if (preferences == null) Thread.sleep(100)
            }
            val prefs = checkNotNull(preferences)
            val installments = getKoin().get<InstallmentRepository>()
            val system = targetContext.getSystemService(Context.NOTIFICATION_SERVICE) as SystemNotificationManager

            // 1. Legacy low/default channel (userLockedFields=0) migrates to _alerts_v1 with IMPORTANCE_HIGH.
            val legacyDefaultChannel = "qa_legacy_default_${System.currentTimeMillis()}"
            val legacyMutedChannel = "qa_legacy_muted_${System.currentTimeMillis()}"
            val upgradeAlertsChannel = "${legacyDefaultChannel}_alerts_v1"
            try {
                val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                system.createNotificationChannel(
                    NotificationChannel(legacyDefaultChannel, "QA Legacy Default", SystemNotificationManager.IMPORTANCE_DEFAULT).apply {
                        setSound(defaultSound, android.app.Notification.AUDIO_ATTRIBUTES_DEFAULT)
                    }
                )
                // Muted (sound=null) low-importance channel must NOT be bypassed by creating _alerts_v1.
                system.createNotificationChannel(
                    NotificationChannel(legacyMutedChannel, "QA Legacy Muted", SystemNotificationManager.IMPORTANCE_LOW).apply {
                        setSound(null, null)
                    }
                )
                val publisher = AndroidNotificationManager(targetContext, prefs, NoOpAnalyticsService(), installments) { 12 * 60 }
                val prevQuiet = prefs.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, false)
                try {
                    prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, false)
                    publisher.showNotification(88101, "QA Upgrade Alert", "Legacy default upgraded", legacyDefaultChannel, 88101L)
                    publisher.showNotification(88102, "QA Muted Kept", "Muted channel stays muted", legacyMutedChannel, 88102L)
                    Thread.sleep(500)
                    val migrated = system.getNotificationChannel(upgradeAlertsChannel)
                    check(migrated != null && migrated.importance == SystemNotificationManager.IMPORTANCE_HIGH) {
                        "Legacy default channel did not migrate to HIGH: $migrated"
                    }
                    check(migrated.sound != null) { "Migrated channel lost sound" }
                    val postedUpgrade = system.activeNotifications.singleOrNull { it.id == 88101 }
                    check(postedUpgrade != null && postedUpgrade.notification.channelId == upgradeAlertsChannel) {
                        "Upgraded card did not post on _alerts_v1: $postedUpgrade"
                    }
                    check(system.getNotificationChannel("${legacyMutedChannel}_alerts_v1") == null) {
                        "Muted channel was bypassed with _alerts_v1"
                    }
                    val postedMuted = system.activeNotifications.singleOrNull { it.id == 88102 }
                    check(postedMuted != null && postedMuted.notification.channelId == legacyMutedChannel) {
                        "Muted card did not stay on original muted channel: $postedMuted"
                    }
                    report.put("legacyDefaultMigratedToHigh", true).put("mutedChannelPreserved", true)
                } finally {
                    prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, prevQuiet)
                    publisher.cancelNotification(88101, legacyDefaultChannel, 88101L)
                    publisher.cancelNotification(88102, legacyMutedChannel, 88102L)
                }
            } finally {
                runCatching { system.deleteNotificationChannel(legacyDefaultChannel) }
                runCatching { system.deleteNotificationChannel(upgradeAlertsChannel) }
                runCatching { system.deleteNotificationChannel(legacyMutedChannel) }
                runCatching { system.deleteNotificationChannel("${legacyMutedChannel}_alerts_v1") }
            }

            // 2. Quiet Hours suppresses inside window and allows outside window across publisher paths.
            val prevEnabled = prefs.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, false)
            val prevStart = prefs.getStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_START, "22:00")
            val prevEnd = prefs.getStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_END, "08:00")
            // A nonexistent record would be suppressed even with quiet hours broken.
            val fixture = Installment(88203L, "QA Quiet Installment", 3000, 1000, 3, 0,
                1L, 1L, System.currentTimeMillis(), System.currentTimeMillis(), InstallmentFrequency.MONTHLY)
            val fixtureRepository = object : InstallmentRepository by installments {
                override suspend fun getInstallmentById(id: Long): Installment? =
                    if (id == fixture.id) fixture else installments.getInstallmentById(id)
            }
            val insidePublisher = AndroidNotificationManager(targetContext, prefs, NoOpAnalyticsService(), fixtureRepository) { 23 * 60 + 15 }
            val outsidePublisher = AndroidNotificationManager(targetContext, prefs, NoOpAnalyticsService(), fixtureRepository) { 9 * 60 }
            try {
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, true)
                prefs.setStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_START, "22:00")
                prefs.setStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_END, "08:00")

                outsidePublisher.showInstallmentNotification(88203, "QA Awake Inst", "Positive control", fixture.id)
                val publicationDeadline = android.os.SystemClock.elapsedRealtime() + 5000
                while (system.activeNotifications.none { it.id == 88203 } &&
                    android.os.SystemClock.elapsedRealtime() < publicationDeadline) Thread.sleep(25)
                check(system.activeNotifications.any { it.id == 88203 }) {
                    "Installment fixture must deliver outside quiet hours before testing suppression"
                }
                outsidePublisher.cancelNotification(88203, NotificationManager.CHANNEL_INSTALLMENT, fixture.id)
                insidePublisher.showNotification(88201, "QA Quiet Generic", "Should suppress", NotificationManager.CHANNEL_BUDGET, 88201L)
                insidePublisher.showStickyNotification(88202, "QA Quiet SMS", "Should suppress", 88202L)
                insidePublisher.showInstallmentNotification(88203, "QA Quiet Inst", "Should suppress", 88203L)
                Thread.sleep(400)
                check(system.activeNotifications.none { it.id in listOf(88201, 88202, 88203) }) {
                    "Quiet hours allowed notifications inside 22:00..08:00"
                }

                outsidePublisher.showNotification(88204, "QA Awake Generic", "Should deliver", NotificationManager.CHANNEL_BUDGET, 88204L)
                Thread.sleep(400)
                check(system.activeNotifications.any { it.id == 88204 }) {
                    "Notification outside quiet hours was suppressed"
                }
                report.put("quietHoursSuppressedAllInside", true).put("quietHoursAllowedOutside", true)
                    .put("validInstallmentPositiveControl", true)
            } finally {
                outsidePublisher.cancelNotification(88203, NotificationManager.CHANNEL_INSTALLMENT, fixture.id)
                outsidePublisher.cancelNotification(88204, NotificationManager.CHANNEL_BUDGET, 88204L)
                prefs.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, prevEnabled)
                prefs.setStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_START, prevStart)
                prefs.setStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_END, prevEnd)
            }

            // Exercise the real screen's resume hook with a controlled permission port on API 31.
            // This does not claim to exercise Android 13's runtime permission dialog.
            val granted = AtomicBoolean(false)
            val permissionPort = object : NotificationManager by outsidePublisher {
                override fun hasPermission(): Boolean = granted.get()
            }
            val activity = startActivitySync(Intent(targetContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)) as MainActivity
            lateinit var viewModel: NotificationSettingsViewModel
            try {
                val activityDeadline = android.os.SystemClock.elapsedRealtime() + 10000
                while (!activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) &&
                    android.os.SystemClock.elapsedRealtime() < activityDeadline) Thread.sleep(50)
                check(activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                    "QA activity is not resumed; dismiss the emulator keyguard before this test"
                }
                runOnMainSync {
                    viewModel = NotificationSettingsViewModel(NoOpAnalyticsService(), prefs, permissionPort)
                    activity.setContent {
                        FintrackTheme { NotificationSettingsScreen(onBack = {}, viewModel = viewModel) }
                    }
                }
                val initialDeadline = android.os.SystemClock.elapsedRealtime() + 15000
                while (!viewModel.state.value.showPermissionRationale && android.os.SystemClock.elapsedRealtime() < initialDeadline) Thread.sleep(100)
                check(viewModel.state.value.showPermissionRationale) { "Initial denial was not displayed" }
                runOnMainSync { viewModel.onIntent(NotificationSettingsIntent.OpenSystemSettings) }
                val pauseDeadline = android.os.SystemClock.elapsedRealtime() + 10000
                while (activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) &&
                    android.os.SystemClock.elapsedRealtime() < pauseDeadline) Thread.sleep(100)
                check(!activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) { "Settings did not pause the screen" }
                granted.set(true)
                targetContext.startActivity(Intent(targetContext, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
                val resumeDeadline = android.os.SystemClock.elapsedRealtime() + 15000
                while (viewModel.state.value.showPermissionRationale && android.os.SystemClock.elapsedRealtime() < resumeDeadline) Thread.sleep(100)
                check(!viewModel.state.value.showPermissionRationale) { "Granted permission stayed stale after returning from settings" }
                report.put("permissionRefreshedOnRealResume", true)
            } finally {
                runOnMainSync { activity.finish() }
            }
        } catch (error: Throwable) {
            failures += error.stackTraceToString()
        }
        finish(if (failures.isEmpty()) -1 else 0, Bundle().apply {
            putInt("tests", 1)
            putInt("failures", failures.size)
            putString("failure_details", failures.joinToString("\n"))
            putString("result", report.toString())
        })
    }
}

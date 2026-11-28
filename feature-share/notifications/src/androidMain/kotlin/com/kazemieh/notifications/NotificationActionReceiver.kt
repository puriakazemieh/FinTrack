package com.kazemieh.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.app.NotificationManager as AndroidNotificationManagerSystem
import com.kazemieh.domain.usecase.InstallmentUseCaseGroup
import com.kazemieh.domain.usecase.InstallmentPaymentResult
import com.kazemieh.common.model.Installment
import kotlinx.serialization.json.Json
import kotlinx.serialization.SerializationException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.payment_for
import fintrack.core.designsystem.generated.resources.notif_installment_title
import fintrack.core.designsystem.generated.resources.notif_installment_desc
import org.jetbrains.compose.resources.getString

class NotificationActionReceiver : BroadcastReceiver(), KoinComponent {

    private val installmentUseCases: InstallmentUseCaseGroup by inject()
    private val analytics: com.kazemieh.common.analytics.AnalyticsService by inject()
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra("notification_id", -1)
        val channel = intent.getStringExtra(AndroidNotificationManager.EXTRA_NOTIFICATION_CHANNEL)
            ?: intent.getStringExtra("channel_id") ?: when (intent.action) {
                "com.kazemieh.check.ACTION_IGNORE" -> com.kazemieh.domain.notification.NotificationManager.CHANNEL_CHEQUE
                "com.kazemieh.debt.ACTION_IGNORE" -> com.kazemieh.domain.notification.NotificationManager.CHANNEL_DEBT
                "com.kazemieh.installment.ACTION_IGNORE", "com.kazemieh.installment.ACTION_MARK_PAID" ->
                    com.kazemieh.domain.notification.NotificationManager.CHANNEL_INSTALLMENT
                else -> null
            }
        fun cancelCard() {
            if (intent.hasExtra(AndroidNotificationManager.EXTRA_INSTALLMENT_VERSION)) {
                val manager = context.getSystemService(AndroidNotificationManagerSystem::class.java)
                val active = manager.activeNotifications.firstOrNull {
                    it.id == notificationId && it.tag == intent.getStringExtra(AndroidNotificationManager.EXTRA_NOTIFICATION_TAG)
                } ?: return
                if (active.notification.extras.getString(AndroidNotificationManager.EXTRA_INSTALLMENT_VERSION) !=
                    intent.getStringExtra(AndroidNotificationManager.EXTRA_INSTALLMENT_VERSION)) return
            }
            if (intent.hasExtra("notification_id")) AndroidNotificationManager.cancelDeliveredNotification(
                context, notificationId, channel, intent.getStringExtra(AndroidNotificationManager.EXTRA_NOTIFICATION_TAG))
        }

        when (intent.action) {
            "com.kazemieh.notifications.ACTION_MANAGE" -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationClicked("manage"))
                val uri = intent.getStringExtra("uri")
                if (uri != null) {
                    val launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        `package` = context.packageName
                    }
                    context.startActivity(launchIntent)
                }
                cancelCard()
            }
            "com.kazemieh.notifications.ACTION_CONTENT_CLICK" -> {
                val channelId = intent.getStringExtra("channel_id") ?: "unknown"
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationClicked(channelId))
                val uri = intent.getStringExtra("uri")
                if (uri != null) {
                    val launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        `package` = context.packageName
                    }
                    context.startActivity(launchIntent)
                }
                cancelCard()
            }
            "com.kazemieh.notifications.ACTION_DISMISSED" -> {
                val channelId = intent.getStringExtra("channel_id") ?: "unknown"
                if (channelId == com.kazemieh.domain.notification.NotificationManager.CHANNEL_QUICK_ADD) {
                    context.getSharedPreferences(AndroidNotificationManager.DELIVERY_PREFERENCES, Context.MODE_PRIVATE)
                        .edit().putBoolean(AndroidNotificationManager.QUICK_ADD_DISMISSED, true).apply()
                }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationDismissed(channelId))
            }
            "com.kazemieh.check.ACTION_IGNORE",
            "com.kazemieh.debt.ACTION_IGNORE",
            "com.kazemieh.installment.ACTION_IGNORE" -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationDismissed("ignore"))
                cancelCard()
            }
            "com.kazemieh.installment.ACTION_MARK_PAID" -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationClicked("mark_paid"))
                val installmentId = intent.getLongExtra("installment_id", -1L)
                // Legacy cards lack an occurrence/version: never guess the next payable period.
                val encoded = intent.getStringExtra(AndroidNotificationManager.EXTRA_INSTALLMENT_SNAPSHOT) ?: return
                val expected = try { Json.decodeFromString<Installment>(encoded) }
                    catch (invalid: SerializationException) { return }
                    catch (invalid: IllegalArgumentException) { return }
                if (installmentId <= 0L || expected.id != installmentId) return
                val pending = goAsync()
                scope.launch {
                    try {
                    val paymentDesc = getString(Res.string.payment_for, expected.title)
                    val reminderTitle = getString(Res.string.notif_installment_title)
                    val reminderMsg = getString(Res.string.notif_installment_desc, expected.title)

                    val result = installmentUseCases.markInstallmentAsPaidUseCase(
                        installmentId = installmentId,
                        transactionDescription = paymentDesc,
                        reminderTitle = reminderTitle,
                        reminderMessage = reminderMsg,
                        expectedInstallment = expected
                    )
                    if (result is InstallmentPaymentResult.Applied) {
                        analytics.track(com.kazemieh.common.analytics.ProductEvent.InstallmentPaid)
                        result.reminderFailure?.let { android.util.Log.e("InstallmentPayment", "Payment committed; reminder update failed", it) }
                    }
                    cancelCard()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        // A failed atomic write leaves the original action available for retry.
                        android.util.Log.e("InstallmentPayment", "Atomic payment failed", error)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

package com.kazemieh.notifications

import android.content.Context
import androidx.work.*
import com.kazemieh.common.model.FORECAST_KEY
import com.kazemieh.common.model.ForecastOptions
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.forecastEnd
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.usecase.*
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import com.kazemieh.preferences.FinTrackPreferences
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.*
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant

/** Read live obligations at delivery time, including when Android has restarted the process. */
class BalanceAlertWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params), KoinComponent {
    private val preferences: PreferenceUseCases by inject()
    private val observe: ObserveBalanceSchedule by inject()
    private val notifications: NotificationManager by inject()

    override suspend fun doWork(): Result = try {
        lock.withLock { evaluate() }
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }

    private suspend fun evaluate() {
        val raw = preferences.getStringPreference(FORECAST_KEY, "")
        val options = decode(raw)
        val limit = options?.limit?.toLongOrNull()
        fun clear() {
            notifications.cancelNotification(ID, NotificationManager.CHANNEL_FORECAST)
            if (preferences.getStringPreference(LAST, "").isNotBlank()) preferences.setStringPreference(LAST, "")
        }
        if (options == null || !options.enabled || limit == null) return clear()
        val zone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(zone)
        val calendar = CalendarSystem.fromName(preferences.getStringPreference(
            FinTrackPreferences.PREF_CALENDAR_SYSTEM, CalendarSystem.JALALI.name))
        val end = calendar.forecastEnd(today, options.days)
        val schedule = observe(today.atStartOfDayIn(zone).toEpochMilliseconds(),
            end.atStartOfDayIn(zone).toEpochMilliseconds()).first()
        if (schedule.sources.none { it.currencyCode == options.currency &&
                (options.account == null || it.id == options.account) }) return clear()
        val forecast = schedule.project(options.currency, options.account, options.receipts, emptySet())
        val gap = forecast.shortfall(limit)
        val first = forecast.steps.firstOrNull { it.balance < limit }
        val alreadyLow = forecast.opening < limit
        val timestamp = if (alreadyLow) today.atStartOfDayIn(zone).toEpochMilliseconds()
            else first?.event?.timestamp ?: return clear()
        val day = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(zone).date
        if (gap == 0L || today.daysUntil(day) > options.leadDays) return clear()
        val identity = listOf(options.currency, options.account, limit, if (alreadyLow) "current" else day).joinToString("|")
        if (preferences.getStringPreference(LAST, "") == identity || !notifications.hasPermission()) return
        if ((notifications as? AndroidNotificationManager)?.isChannelAllowed(NotificationManager.CHANNEL_FORECAST) == false) return
        val message = if (preferences.getStringPreference(FinTrackPreferences.PREF_HIDE_BALANCE, "false").toBoolean())
            getString(Res.string.notif_private_public_message)
        else getString(Res.string.plan_notify, formatCalendarDate(timestamp, calendar, zone),
            MoneyFormatter.format(gap, Currency.valueOf(options.currency)))
        if (preferences.getStringPreference(FORECAST_KEY, "") != raw) return
        notifications.showNotification(ID, getString(Res.string.plan_low), message, NotificationManager.CHANNEL_FORECAST)
        preferences.setStringPreference(LAST, identity)
    }

    companion object {
        const val ID = 615008
        private const val LAST = "last_balance_alert_v1"
        private const val WORK = "balance_forecast_periodic"
        private val lock = Mutex()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        private fun decode(value: String) = runCatching { Json.decodeFromString<ForecastOptions>(value) }.getOrNull()

        fun bind(context: Context, preferences: PreferenceUseCases) {
            val work = WorkManager.getInstance(context)
            scope.launch {
                preferences.getStringFlow(FORECAST_KEY, "").distinctUntilChanged().collect { value ->
                    if (decode(value)?.enabled == true) {
                        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP,
                            PeriodicWorkRequestBuilder<BalanceAlertWorker>(15, TimeUnit.MINUTES).build())
                    } else {
                        work.cancelUniqueWork(WORK)
                    }
                    if (value.isNotBlank() || preferences.getStringPreference(LAST, "").isNotBlank()) {
                        work.enqueueUniqueWork("balance_forecast_refresh", ExistingWorkPolicy.KEEP,
                            OneTimeWorkRequestBuilder<BalanceAlertWorker>().build())
                    }
                }
            }
        }
    }
}

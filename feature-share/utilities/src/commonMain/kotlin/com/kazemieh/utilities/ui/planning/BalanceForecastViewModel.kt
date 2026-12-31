package com.kazemieh.utilities.ui.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.domain.usecase.*
import com.kazemieh.jalali.JalaliCalendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

enum class ForecastPage { OVERVIEW, DELAY, SETTINGS, DETAIL }

@Serializable
data class ForecastOptions(
    val currency: String, val account: Long? = null, val days: Int = 0,
    val receipts: Boolean = false, val limit: String = "", val enabled: Boolean = false,
    val leadDays: Int = 2
)

data class ForecastState(
    val options: ForecastOptions? = null, val schedule: BalanceSchedule? = null,
    val page: ForecastPage = ForecastPage.OVERVIEW, val delayed: Set<Long> = emptySet(),
    val failed: Boolean = false, val invalid: Boolean = false
)

sealed interface ForecastIntent {
    data class Start(val currency: String, val calendar: CalendarSystem) : ForecastIntent
    data class Edit(val options: ForecastOptions) : ForecastIntent
    data class Open(val page: ForecastPage) : ForecastIntent
    data class Toggle(val checkId: Long) : ForecastIntent
    data object Save : ForecastIntent
    data object Cancel : ForecastIntent
}

class BalanceForecastViewModel(
    private val observe: ObserveBalanceSchedule, private val preferences: PreferenceUseCases
) : ViewModel() {
    private val _state = MutableStateFlow(ForecastState())
    val state = _state.asStateFlow()
    private var job: Job? = null
    private var calendar = CalendarSystem.JALALI
    private var previous: ForecastState? = null
    private val key = "balance_forecast_v1"

    fun onIntent(intent: ForecastIntent) {
        val current = state.value
        when (intent) {
            is ForecastIntent.Start -> {
                calendar = intent.calendar
                val saved = preferences.getStringPreference(key, "")
                val options = current.options ?: runCatching { Json.decodeFromString<ForecastOptions>(saved) }
                    .getOrNull() ?: ForecastOptions(intent.currency)
                load(options)
            }
            is ForecastIntent.Edit -> {
                val options = intent.options
                _state.update { it.copy(options = options, invalid = false) }
                if (options.days != current.options?.days) load(options)
            }
            is ForecastIntent.Toggle -> _state.update {
                val id = intent.checkId
                it.copy(delayed = if (id in it.delayed) it.delayed - id else it.delayed + id)
            }
            is ForecastIntent.Open -> {
                if (intent.page == ForecastPage.SETTINGS) previous = current
                _state.update { it.copy(page = intent.page, invalid = false,
                    delayed = if (intent.page == ForecastPage.OVERVIEW) emptySet() else it.delayed) }
            }
            ForecastIntent.Cancel -> {
                val old = previous ?: return
                previous = null
                _state.value = old
                load(requireNotNull(old.options))
            }
            ForecastIntent.Save -> {
                val options = current.options ?: return
                if (options.enabled && options.limit.toLongOrNull() == null) {
                    _state.update { it.copy(invalid = true) }
                    return
                }
                preferences.setStringPreference(key, Json.encodeToString(options))
                previous = null
                _state.update { it.copy(page = if (options.enabled) ForecastPage.DETAIL else ForecastPage.OVERVIEW,
                    delayed = emptySet()) }
            }
        }
    }

    private fun load(options: ForecastOptions) {
        job?.cancel()
        val zone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(zone)
        val end = if (options.days > 0) today.plus(options.days, DateTimeUnit.DAY)
        else if (calendar == CalendarSystem.GREGORIAN) LocalDate(today.year, today.month, 1).plus(1, DateTimeUnit.MONTH)
        else {
            fun monthStart(d: LocalDate) = d.minus(
                JalaliCalendar.fromGregorian(d.year, d.monthNumber, d.dayOfMonth).day - 1, DateTimeUnit.DAY)
            monthStart(monthStart(today).plus(32, DateTimeUnit.DAY))
        }
        _state.update { it.copy(options = options, schedule = null, failed = false) }
        job = viewModelScope.launch {
            observe(today.atStartOfDayIn(zone).toEpochMilliseconds(), end.atStartOfDayIn(zone).toEpochMilliseconds())
                .catch { _state.update { it.copy(failed = true) } }
                .collect { schedule ->
                    _state.update { state ->
                        val active = requireNotNull(state.options)
                        val valid = schedule.sources.any { it.currencyCode == active.currency &&
                            (active.account == null || active.account == it.id) }
                        val safe = if (valid || schedule.sources.isEmpty()) active else
                            ForecastOptions(schedule.sources.first().currencyCode, days = active.days)
                        state.copy(schedule = schedule, options = safe)
                    }
                }
        }
    }
}

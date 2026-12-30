package com.kazemieh.utilities.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.domain.usecase.CalendarEntry
import com.kazemieh.domain.usecase.ObserveFinancialCalendar
import com.kazemieh.jalali.JalaliCalendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.time.Instant

data class FinancialCalendarState(
    val selected: LocalDate,
    val first: LocalDate = selected,
    val length: Int = 0,
    val entries: Map<LocalDate, List<CalendarEntry>> = emptyMap(),
    val loading: Boolean = true,
    val failed: Boolean = false
)

sealed interface CalendarIntent {
    data class SetSystem(val system: CalendarSystem) : CalendarIntent
    data class Move(val months: Int) : CalendarIntent
    data class Select(val day: LocalDate) : CalendarIntent
    data object Today : CalendarIntent
    data object Retry : CalendarIntent
}

class FinancialCalendarViewModel(private val observe: ObserveFinancialCalendar) : ViewModel() {
    val zone = TimeZone.currentSystemDefault()
    private var system = CalendarSystem.JALALI
    private val _state = MutableStateFlow(FinancialCalendarState(Clock.System.todayIn(zone)))
    val state = _state.asStateFlow()
    private var job: Job? = null

    fun onIntent(intent: CalendarIntent) {
        val current = _state.value
        when (intent) {
            is CalendarIntent.SetSystem -> {
                system = intent.system
                load(current.selected)
            }
            is CalendarIntent.Select -> _state.update { it.copy(selected = intent.day) }
            is CalendarIntent.Move -> {
                val offset = if (intent.months > 0) current.length else -1
                val adjacent = current.first.plus(offset, DateTimeUnit.DAY)
                load(monthStart(adjacent))
            }
            CalendarIntent.Today -> load(Clock.System.todayIn(zone))
            CalendarIntent.Retry -> load(current.selected)
        }
    }

    private fun monthStart(day: LocalDate): LocalDate = when (system) {
        CalendarSystem.GREGORIAN -> LocalDate(day.year, day.month, 1)
        CalendarSystem.JALALI -> day.minus(
            JalaliCalendar.fromGregorian(day.year, day.monthNumber, day.dayOfMonth).day - 1, DateTimeUnit.DAY
        )
    }

    private fun load(day: LocalDate) {
        val first = monthStart(day)
        val next = monthStart(first.plus(32, DateTimeUnit.DAY))
        job?.cancel()
        _state.value = FinancialCalendarState(day, first, first.daysUntil(next))
        job = viewModelScope.launch {
            observe(first.atStartOfDayIn(zone).toEpochMilliseconds(), next.atStartOfDayIn(zone).toEpochMilliseconds())
                .catch { _state.update { it.copy(loading = false, failed = true) } }
                .collect { entries ->
                    val groups = entries.groupBy { Instant.fromEpochMilliseconds(it.timestamp).toLocalDateTime(zone).date }
                    _state.update { it.copy(entries = groups, loading = false) }
                }
        }
    }
}

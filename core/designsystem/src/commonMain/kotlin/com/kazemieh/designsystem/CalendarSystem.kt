package com.kazemieh.designsystem

import androidx.compose.runtime.Composable
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.gregorian_month_names
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import fintrack.core.designsystem.generated.resources.month_farvardin
import fintrack.core.designsystem.generated.resources.month_ordibehesht
import fintrack.core.designsystem.generated.resources.month_khordad
import fintrack.core.designsystem.generated.resources.month_tir
import fintrack.core.designsystem.generated.resources.month_mordad
import fintrack.core.designsystem.generated.resources.month_shahrivar
import fintrack.core.designsystem.generated.resources.month_mehr
import fintrack.core.designsystem.generated.resources.month_aban
import fintrack.core.designsystem.generated.resources.month_azar
import fintrack.core.designsystem.generated.resources.month_dey
import fintrack.core.designsystem.generated.resources.month_bahman
import fintrack.core.designsystem.generated.resources.month_esfand
import androidx.compose.runtime.staticCompositionLocalOf
import com.kazemieh.common.toPersianDigits
import com.kazemieh.jalali.JalaliCalendar
import kotlinx.datetime.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Calendar used to present and pick dates. Persisted data remains an epoch timestamp. */
enum class CalendarSystem {
    JALALI,
    GREGORIAN;

    companion object {
        fun fromName(value: String): CalendarSystem =
            entries.firstOrNull { it.name == value } ?: JALALI
    }
}

val LocalCalendarSystem = staticCompositionLocalOf { CalendarSystem.JALALI }

/** Formats a persisted epoch timestamp without changing the underlying stored date. */
fun formatCalendarDate(
    timestamp: Long,
    calendarSystem: CalendarSystem,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    longJalaliForm: Boolean = false,
): String = when (calendarSystem) {
    CalendarSystem.JALALI -> JalaliCalendar.fromTimestamp(timestamp, timeZone).let {
        if (longJalaliForm) {
            "${it.dayOfWeekString}، ${it.day.toPersianDigits()} ${it.monthString} ${it.year.toPersianDigits()}"
        } else {
            "${it.day.toPersianDigits()} / ${it.monthString} / ${it.year.toPersianDigits()}"
        }
    }
    CalendarSystem.GREGORIAN -> Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(timeZone).date.let {
        "${it.dayOfMonth.toString().padStart(2, '0')} / ${it.monthNumber.toString().padStart(2, '0')} / ${it.year}"
    }
}

fun formatCalendarDayAndMonth(
    timestamp: Long,
    calendarSystem: CalendarSystem,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): String = when (calendarSystem) {
    CalendarSystem.JALALI -> JalaliCalendar.fromTimestamp(timestamp, timeZone).let {
        "${it.day.toPersianDigits()} ${it.monthString}"
    }
    CalendarSystem.GREGORIAN -> formatCalendarDate(timestamp, calendarSystem, timeZone)
}

fun jalaliMonthNameResource(month: Int): StringResource = when (month) {
    1 -> Res.string.month_farvardin
    2 -> Res.string.month_ordibehesht
    3 -> Res.string.month_khordad
    4 -> Res.string.month_tir
    5 -> Res.string.month_mordad
    6 -> Res.string.month_shahrivar
    7 -> Res.string.month_mehr
    8 -> Res.string.month_aban
    9 -> Res.string.month_azar
    10 -> Res.string.month_dey
    11 -> Res.string.month_bahman
    12 -> Res.string.month_esfand
    else -> error("Invalid Jalali month: $month")
}

@Composable
fun calendarMonthName(
    timestamp: Long,
    calendarSystem: CalendarSystem = LocalCalendarSystem.current,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): String = when (calendarSystem) {
    CalendarSystem.JALALI -> stringResource(jalaliMonthNameResource(JalaliCalendar.fromTimestamp(timestamp, timeZone).month))
    CalendarSystem.GREGORIAN -> {
        val date = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(timeZone).date
        stringArrayResource(Res.array.gregorian_month_names)[date.month.ordinal]
    }
}

/** Month length for the proleptic Gregorian calendar, independent of platform APIs. */
fun gregorianMonthLength(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    else -> error("Invalid Gregorian month: $month")
}

fun CalendarSystem.forecastEnd(today: LocalDate, days: Int): LocalDate {
    val end = if (days > 0) today.plus(days, DateTimeUnit.DAY)
    else if (this == CalendarSystem.GREGORIAN) LocalDate(today.year, today.month, 1).plus(1, DateTimeUnit.MONTH)
    else {
        fun monthStart(d: LocalDate) = d.minus(
            JalaliCalendar.fromGregorian(d.year, d.monthNumber, d.dayOfMonth).day - 1, DateTimeUnit.DAY)
        monthStart(monthStart(today).plus(32, DateTimeUnit.DAY))
    }
    return end
}

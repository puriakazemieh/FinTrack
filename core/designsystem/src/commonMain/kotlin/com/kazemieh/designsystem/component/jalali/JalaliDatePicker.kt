package com.kazemieh.designsystem.component.jalali

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.gregorianMonthLength
import com.kazemieh.designsystem.jalaliMonthNameResource
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.*
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JalaliDatePickerBottomSheet(
    openSheet: MutableState<Boolean>,
    initialDate: JalaliCalendar? = null,
    disableBeforeDate: JalaliCalendar? = null,
    disableAfterDate: JalaliCalendar? = null,
    onConfirm: (JalaliCalendar) -> Unit,
) {
    if (!openSheet.value) return

    val calendar = LocalCalendarSystem.current
    val today = remember { JalaliCalendar.today().toLocalDate() }
    val initial = remember(initialDate) { initialDate?.toLocalDate() ?: today }
    // The public bounds exclude the supplied days. The picker works with the first and last allowed days.
    val first = remember(disableBeforeDate) { disableBeforeDate?.toLocalDate()?.plus(1, DateTimeUnit.DAY) }
    val last = remember(disableAfterDate) { disableAfterDate?.toLocalDate()?.plus(-1, DateTimeUnit.DAY) }
    val hasAvailableDates = first == null || last == null || first <= last
    val start = when {
        first != null && initial < first -> first
        last != null && initial > last -> last
        else -> initial
    }
    val startMonth = start.inCalendar(calendar).copy(day = 1)
    var selected by remember(initial, first, last) { mutableStateOf(start.takeIf { hasAvailableDates }) }
    var month by remember(startMonth, calendar) { mutableStateOf(startMonth) }
    var page: PickerType by remember(startMonth, calendar) { mutableStateOf(PickerType.Day) }

    fun choose(date: LocalDate) {
        selected = date
        month = date.inCalendar(calendar).copy(day = 1)
        page = PickerType.Day
    }

    val confirmText = selected?.inCalendar(calendar)?.let {
        stringResource(Res.string.picker_confirm_date, localizedDigits(it.day.toString()), monthName(calendar, it.month))
    } ?: stringResource(Res.string.dp_confirm)

    SheetFrame(
        title = stringResource(Res.string.action_select_date),
        onDismiss = { openSheet.value = false },
        closeAtEnd = true,
        primaryButtonText = confirmText,
        primaryEnabled = selected != null && page == PickerType.Day,
        onPrimaryClick = {
            selected?.let { onConfirm(JalaliCalendar.fromGregorian(it.year, it.monthNumber, it.dayOfMonth)) }
            openSheet.value = false
        }
    ) {
        val colors = LocalFintrackColors.current
        val compact = LocalWindowInfo.current.containerSize.let { it.width > it.height }
        val leftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr
        val previous = month.adjacentMonth(-1)
        val next = month.adjacentMonth(1)
        fun monthIsAvailable(candidate: PickerDate): Boolean =
            hasAvailableDates &&
                (first == null || candidate.copy(day = candidate.daysInMonth(calendar)).toLocalDate(calendar) >= first) &&
                (last == null || candidate.toLocalDate(calendar) <= last)

        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(22.dp)).background(colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val showDays = page == PickerType.Day
                val leading = if (leftToRight) previous else next
                CalendarArrow(
                    previous = leftToRight,
                    enabled = showDays && monthIsAvailable(leading),
                    visible = showDays,
                    onClick = { month = leading }
                )
                TextButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        page = when (page) {
                            PickerType.Day -> PickerType.Month
                            PickerType.Month -> PickerType.Year
                            PickerType.Year -> PickerType.Month
                        }
                    }
                ) {
                    val year = localizedDigits(month.year.toString())
                    val heading = when (page) {
                        PickerType.Day -> stringResource(Res.string.picker_month_heading, monthName(calendar, month.month), year)
                        PickerType.Month -> stringResource(Res.string.picker_choose_year, year)
                        PickerType.Year -> stringResource(Res.string.dp_select_year)
                    }
                    FintrackBodyMediumText(heading, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                val trailing = if (leftToRight) next else previous
                CalendarArrow(
                    previous = !leftToRight,
                    enabled = showDays && monthIsAvailable(trailing),
                    visible = showDays,
                    onClick = { month = trailing }
                )
            }

            when (page) {
                PickerType.Day -> CalendarDays(
                    calendar, month, today, selected, first, last,
                    onSelectDay = { selected = it }
                )
                PickerType.Month -> {
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..12).chunked(3).forEach { months ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                months.forEach { number ->
                                    val candidate = month.copy(month = number)
                                    CalendarChoice(
                                        label = monthName(calendar, number),
                                        selected = number == month.month,
                                        enabled = monthIsAvailable(candidate),
                                        modifier = Modifier.weight(1f),
                                        onClick = { month = candidate; page = PickerType.Day }
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        enabled = hasAvailableDates && today.isWithin(first, last),
                        onClick = { choose(today) }
                    ) {
                        FintrackBodyMediumText(stringResource(Res.string.dp_today), color = colors.accent)
                    }
                }
                PickerType.Year -> {
                    val defaultYears = if (calendar == CalendarSystem.JALALI) 1..2999 else 622..3621
                    val earliest = first?.inCalendar(calendar)?.year ?: minOf(defaultYears.first, month.year)
                    val latest = last?.inCalendar(calendar)?.year ?: maxOf(defaultYears.last, month.year)
                    val count = (latest - earliest + 1).coerceAtLeast(0)
                    LazyColumn(
                        Modifier.fillMaxWidth().height(if (compact) 158.dp else 216.dp).selectableGroup(),
                        state = rememberLazyListState((month.year - earliest - 2).coerceIn(0, (count - 1).coerceAtLeast(0))),
                    ) {
                        items(count) { index ->
                            val year = earliest + index
                            CalendarChoice(localizedDigits(year.toString()), year == month.year, hasAvailableDates,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    month = month.copy(year = year)
                                    page = PickerType.Month
                                })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDays(
    calendar: CalendarSystem,
    month: PickerDate,
    today: LocalDate,
    selected: LocalDate?,
    first: LocalDate?,
    last: LocalDate?,
    onSelectDay: (LocalDate) -> Unit
) {
    val colors = LocalFintrackColors.current
    val jalali = calendar == CalendarSystem.JALALI
    val weekdays = listOf(Res.string.dp_dow_sun, Res.string.dp_dow_mon, Res.string.dp_dow_tue,
        Res.string.dp_dow_wed, Res.string.dp_dow_thu, Res.string.dp_dow_fri, Res.string.dp_dow_sat)
    val labels = if (jalali) listOf(weekdays.last()) + weekdays.dropLast(1) else weekdays
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEach { label ->
            FintrackBodyMediumText(
                stringResource(label), Modifier.weight(1f),
                color = if (jalali && label == Res.string.dp_dow_fri) MaterialTheme.colorScheme.error else colors.text,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
        }
    }
    val startDay = month.toLocalDate(calendar).dayOfWeek.isoDayNumber
    val offset = (startDay + if (jalali) 1 else 0) % 7
    val days = month.daysInMonth(calendar)
    val rows = (offset + days + 6) / 7
    Column(Modifier.selectableGroup()) {
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(7) { column ->
                    val number = row * 7 + column + 1 - offset
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (number in 1..days) {
                            val date = month.copy(day = number).toLocalDate(calendar)
                            CalendarChoice(
                                label = localizedDigits(number.toString()),
                                selected = date == selected,
                                enabled = date.isWithin(first, last),
                                modifier = Modifier.widthIn(max = 42.dp).fillMaxWidth(),
                                color = when {
                                    date == today -> colors.accent
                                    jalali && column == 6 -> MaterialTheme.colorScheme.error
                                    else -> colors.text
                                },
                                onClick = { onSelectDay(date) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarChoice(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    color: Color = LocalFintrackColors.current.text,
    onClick: () -> Unit
) {
    val colors = LocalFintrackColors.current
    val active = selected && enabled
    Box(
        modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.action else Color.Transparent)
            .selectable(active, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        FintrackBodyMediumText(
            label,
            color = when {
                active -> colors.onAction
                !enabled -> colors.text3
                else -> color
            },
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CalendarArrow(previous: Boolean, enabled: Boolean, visible: Boolean, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    if (visible) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp)) {
            Icon(
                if (previous == (LocalLayoutDirection.current == LayoutDirection.Rtl)) DesignIcons.ChevronRight else DesignIcons.ChevronLeft,
                stringResource(if (previous) Res.string.last_month else Res.string.next_month),
                modifier = Modifier.size(20.dp),
                tint = if (enabled) colors.accent else colors.text3
            )
        }
    } else {
        Box(Modifier.size(44.dp))
    }
}

@Composable
private fun monthName(calendar: CalendarSystem, month: Int): String =
    if (calendar == CalendarSystem.JALALI) stringResource(jalaliMonthNameResource(month))
    else stringArrayResource(Res.array.gregorian_month_names)[month - 1]

private data class PickerDate(val year: Int, val month: Int, val day: Int) {
    fun adjacentMonth(step: Int): PickerDate = when (val next = month + step) {
        0 -> PickerDate(year - 1, 12, 1)
        13 -> PickerDate(year + 1, 1, 1)
        else -> PickerDate(year, next, 1)
    }

    fun toLocalDate(calendar: CalendarSystem): LocalDate =
        if (calendar == CalendarSystem.JALALI) JalaliCalendar(year, month, day).toLocalDate()
        else LocalDate(year, month, day)

    fun daysInMonth(calendar: CalendarSystem): Int =
        if (calendar == CalendarSystem.JALALI) JalaliCalendar(year, month, 1).monthLength
        else gregorianMonthLength(year, month)
}

private fun JalaliCalendar.toLocalDate(): LocalDate = toGregorian().let { (year, month, day) ->
    LocalDate(year, month, day)
}

private fun LocalDate.inCalendar(calendar: CalendarSystem): PickerDate =
    if (calendar == CalendarSystem.JALALI) {
        JalaliCalendar.fromGregorian(year, monthNumber, dayOfMonth).let { PickerDate(it.year, it.month, it.day) }
    } else {
        PickerDate(year, monthNumber, dayOfMonth)
    }

private fun LocalDate.isWithin(first: LocalDate?, last: LocalDate?): Boolean =
    (first == null || this >= first) && (last == null || this <= last)

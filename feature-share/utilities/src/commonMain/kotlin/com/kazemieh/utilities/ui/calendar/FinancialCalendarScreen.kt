package com.kazemieh.utilities.ui.calendar

import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.domain.usecase.CalendarEntry
import com.kazemieh.domain.usecase.CalendarKind
import com.kazemieh.jalali.JalaliCalendar
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.*
import kotlinx.datetime.*
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FinancialCalendarScreen(onBack: () -> Unit, viewModel: FinancialCalendarViewModel = koinViewModel()) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val system = LocalCalendarSystem.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(system) { viewModel.onIntent(CalendarIntent.SetSystem(system)) }
    val entries = state.entries[state.selected].orEmpty()
    Box(Modifier.fillMaxSize()) {
        FintrackScreen(
            title = stringResource(Res.string.financial_calendar_title),
            onBack = onBack,
            trailingContent = {
                TextButton(onClick = {
                    viewModel.onIntent(CalendarIntent.Today)
                    scope.launch { list.scrollToItem(0) }
                }) {
                    FintrackBodyMediumText(stringResource(Res.string.today), color = LocalFintrackColors.current.accent)
                }
            }
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(LocalSpacing.current.pageInset),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.length > 0) item {
                    MonthGrid(state, Clock.System.todayIn(viewModel.zone), viewModel::onIntent)
                }
                item {
                    FintrackTitleMediumText(
                        formatCalendarDate(state.selected.atStartOfDayIn(viewModel.zone).toEpochMilliseconds(), system, viewModel.zone),
                        fontWeight = FontWeight.Bold
                    )
                }
                when {
                    state.loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    state.failed -> item {
                        FintrackBodyMediumText(stringResource(Res.string.calendar_error))
                        TextButton(onClick = { viewModel.onIntent(CalendarIntent.Retry) }) {
                            Text(stringResource(Res.string.btn_retry))
                        }
                    }
                    entries.isEmpty() -> item {
                        FintrackCard(padding = 20.dp) {
                            FintrackBodyMediumText(stringResource(Res.string.calendar_empty), color = LocalFintrackColors.current.text2)
                        }
                    }
                    else -> items(entries) { CalendarRow(it) }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun MonthGrid(state: FinancialCalendarState, today: LocalDate, onIntent: (CalendarIntent) -> Unit) {
    val colors = LocalFintrackColors.current
    val first = state.first
    val monthLabel = if (LocalCalendarSystem.current == CalendarSystem.JALALI) {
        val jalali = JalaliCalendar.fromGregorian(first.year, first.monthNumber, first.dayOfMonth)
        jalali.monthString + " " + localizedInteger(jalali.year)
    } else localizedInteger(first.monthNumber) + " / " + localizedInteger(first.year)
    val weekdays = listOf(Res.string.dp_dow_sat, Res.string.dp_dow_sun, Res.string.dp_dow_mon,
        Res.string.dp_dow_tue, Res.string.dp_dow_wed, Res.string.dp_dow_thu, Res.string.dp_dow_fri)
    val offset = (first.dayOfWeek.isoDayNumber + 1) % 7
    FintrackCard(padding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onIntent(CalendarIntent.Move(-1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(Res.string.calendar_previous))
                }
                FintrackTitleMediumText(monthLabel, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onIntent(CalendarIntent.Move(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(Res.string.calendar_next))
                }
            }
            Row {
                weekdays.forEach {
                    Box(Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) {
                        FintrackLabelMediumText(stringResource(it), color = colors.text2)
                    }
                }
            }
            repeat((offset + state.length + 6) / 7) { week ->
                Row {
                    repeat(7) { column ->
                        val index = week * 7 + column - offset
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (index in 0 until state.length) {
                                val day = first.plus(index, DateTimeUnit.DAY)
                                val chosen = state.selected == day
                                val ink = if (chosen) MaterialTheme.colorScheme.onPrimary else colors.text
                                Box(
                                    Modifier.fillMaxWidth().height(44.dp).clip(MaterialTheme.shapes.medium)
                                        .then(when {
                                            chosen -> Modifier.background(MaterialTheme.colorScheme.primary)
                                            day == today -> Modifier.border(1.dp, colors.accent, MaterialTheme.shapes.medium)
                                            else -> Modifier
                                        })
                                        .semantics { selected = chosen }
                                        .clickable { onIntent(CalendarIntent.Select(day)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    FintrackBodyMediumText(localizedInteger(index + 1), color = ink)
                                    if (day in state.entries) {
                                        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                                            .size(5.dp).background(if (chosen) ink else colors.accent, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarRow(entry: CalendarEntry) {
    val colors = LocalFintrackColors.current
    val label = when (entry.kind) {
        CalendarKind.INCOME -> Res.string.label_income
        CalendarKind.EXPENSE -> Res.string.label_expense
        CalendarKind.TRANSFER -> Res.string.transfer
        CalendarKind.NOTE -> Res.string.notes
        CalendarKind.LOCKED_NOTE -> Res.string.calendar_locked
        CalendarKind.SHOPPING -> Res.string.shopping_list
        CalendarKind.CHECK -> Res.string.tool_short_title_check_management
        CalendarKind.CREDIT -> Res.string.debt_owed_to_me
        CalendarKind.DEBT -> Res.string.debt_owed_by_me
        CalendarKind.INSTALLMENT -> Res.string.navigation_installment
        CalendarKind.FIXED -> Res.string.tool_short_title_fixed_expense_management
    }
    FintrackCard(padding = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FintrackLabelMediumText(stringResource(label), color = colors.accent)
                if (entry.title.isNotBlank()) FintrackBodyMediumText(entry.title)
            }
            entry.amount?.let { value ->
                FintrackBodyMediumText(
                    if (LocalHideBalance.current) "••••••" else MoneyFormatter.format(value, Currency.valueOf(entry.currency.orEmpty())),
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

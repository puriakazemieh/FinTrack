package com.kazemieh.utilities.ui.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.domain.usecase.*
import com.kazemieh.common.model.ForecastOptions
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BalanceForecastScreen(
    vm: BalanceForecastViewModel = koinViewModel(),
    showAlert: Boolean = false,
    onDue: (ScheduledAmount) -> Unit,
    permissionLauncher: @Composable (Boolean, (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var requesting by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    permissionLauncher(requesting) { granted ->
        requesting = false
        denied = !granted
        vm.onIntent(ForecastIntent.Save)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val start = ForecastIntent.Start(LocalCurrency.current.code, LocalCalendarSystem.current)
    LaunchedEffect(start, showAlert) {
        vm.onIntent(start)
        if (showAlert) vm.onIntent(ForecastIntent.Open(ForecastPage.DETAIL))
    }
    val options = state.options
    val schedule = state.schedule
    val page = state.page
    fun open(target: ForecastPage) = vm.onIntent(ForecastIntent.Open(target))
    fun edit(next: ForecastOptions) = vm.onIntent(ForecastIntent.Edit(next))
    fun back() = when (page) {
        ForecastPage.OVERVIEW -> onBack()
        ForecastPage.SETTINGS -> vm.onIntent(ForecastIntent.Cancel)
        else -> open(ForecastPage.OVERVIEW)
    }
    val title = stringResource(when (page) {
        ForecastPage.OVERVIEW -> Res.string.plan_forecast
        ForecastPage.DELAY -> Res.string.plan_delay
        ForecastPage.SETTINGS -> Res.string.plan_alert
        ForecastPage.DETAIL -> Res.string.plan_low
    })
    if (schedule == null || options == null || schedule.sources.isEmpty()) {
        PlanPage(title, ::back) {
            when {
                state.failed -> FintrackButton(stringResource(Res.string.label_retry)) { vm.onIntent(start) }
                schedule == null -> CircularProgressIndicator()
                else -> PlanHint(stringResource(Res.string.plan_account_empty))
            }
        }
        return
    }
    val unit = localizedCurrencyUnit(Currency.valueOf(options.currency))
    val limit = options.limit.toLongOrNull() ?: 0L
    val projection = remember(schedule, options, state.delayed, page) {
        runCatching {
            schedule.project(options.currency, options.account, options.receipts || page == ForecastPage.DELAY,
                state.delayed).also { it.shortfall(limit) }
        }.getOrNull()
    }
    val checks = schedule.entries.filter { it.incomingCheckId != null && it.currency == options.currency &&
        (options.account == null || it.account == options.account) }
    val canDelay = page == ForecastPage.OVERVIEW && checks.isNotEmpty()
    val button = stringResource(when {
        page == ForecastPage.DETAIL -> Res.string.plan_view
        page == ForecastPage.SETTINGS -> Res.string.plan_save
        canDelay -> Res.string.plan_simulate
        else -> Res.string.plan_configure
    })
    key(page) {
        PlanPage(title, ::back, button, submit = {
            when {
                page == ForecastPage.DETAIL -> open(ForecastPage.OVERVIEW)
                page == ForecastPage.SETTINGS -> if (projection != null) {
                    if (options.enabled && options.limit.toLongOrNull() != null) requesting = true
                    else vm.onIntent(ForecastIntent.Save)
                }
                canDelay -> {
                    open(ForecastPage.DELAY)
                    vm.onIntent(ForecastIntent.Toggle(requireNotNull(checks.first().incomingCheckId)))
                }
                else -> open(ForecastPage.SETTINGS)
            }
        }, trailing = {
            if (page != ForecastPage.SETTINGS) IconButton(onClick = { open(ForecastPage.SETTINGS) }) {
                Icon(Icons.Default.Notifications, stringResource(Res.string.plan_alert))
            }
        }) {
            if (denied && options.enabled) PlanHint(stringResource(Res.string.plan_permission))
            if (page == ForecastPage.SETTINGS) {
                PlanField(stringResource(Res.string.plan_limit) + " • " + unit, options.limit, true) {
                    edit(options.copy(limit = it))
                }
                if (state.invalid) FintrackBodyMediumText(stringResource(Res.string.plan_valid), color = MaterialTheme.colorScheme.error)
                PlanCard {
                    val codes = schedule.sources.map { it.currencyCode }.distinct()
                    if (codes.size > 1) PlanChoice(stringResource(Res.string.plan_currency), codes, options.currency,
                        { localizedCurrencyUnit(Currency.valueOf(it)) }) {
                        edit(options.copy(currency = it, account = null, limit = "", enabled = false))
                    }
                    val accounts = schedule.sources.filter { it.currencyCode == options.currency }
                    PlanChoice(stringResource(Res.string.plan_accounts), listOf(null) + accounts.mapNotNull { it.id },
                        options.account, { id -> accounts.find { it.id == id }?.name ?: stringResource(Res.string.plan_all) }) {
                        edit(options.copy(account = it))
                    }
                    PlanChoice(stringResource(Res.string.plan_horizon), listOf(0, 7, 30, 90), options.days,
                        { if (it == 0) stringResource(Res.string.plan_month) else stringResource(Res.string.plan_days, localizedInteger(it)) }) {
                        edit(options.copy(days = it))
                    }
                    PlanChoice(stringResource(Res.string.plan_lead), listOf(0, 1, 2, 3, 7, 14), options.leadDays,
                        { if (it == 0) stringResource(Res.string.plan_now) else stringResource(Res.string.plan_days, localizedInteger(it)) }) {
                        edit(options.copy(leadDays = it))
                    }
                }
                PlanCard {
                    OptionSwitch(stringResource(Res.string.plan_enable), options.enabled) { edit(options.copy(enabled = it)) }
                    OptionSwitch(stringResource(Res.string.plan_include), options.receipts) { edit(options.copy(receipts = it)) }
                }
                PlanHint(stringResource(Res.string.plan_local))
            }
            if (projection == null) {
                PlanHint(stringResource(Res.string.plan_valid))
                return@PlanPage
            }
            val gap = projection.shortfall(limit)
            val first = projection.steps.firstOrNull { it.balance < limit }
            val today = stringResource(Res.string.plan_today)
            val date = if (projection.opening < limit || first == null) today else planDate(first.event.timestamp)
            when (page) {
                ForecastPage.SETTINGS -> {
                    FintrackTitleMediumText(stringResource(Res.string.plan_preview))
                    PlanHint(if (gap == 0L) stringResource(Res.string.plan_safe)
                        else stringResource(Res.string.plan_action, date, amountText(gap) + " " + unit))
                }
                ForecastPage.DETAIL -> {
                    FinancialSummaryCard(stringResource(Res.string.plan_short), amountText(gap), unit)
                    if (gap == 0L) PlanHint(stringResource(Res.string.plan_safe))
                    else {
                        FintrackTitleMediumText(stringResource(Res.string.plan_first))
                        PlanCard {
                            if (projection.opening < limit) PlanRow(today, amountText(projection.opening))
                            else first?.let { PlanRow(it.event.title, amountText(it.event.change), date) { onDue(it.event) } }
                        }
                        PlanCard {
                            PlanRow(stringResource(Res.string.plan_limit), amountText(limit))
                            projection.steps.filter { it.balance < limit && it.event.change != 0L }.forEach {
                                PlanRow(stringResource(Res.string.plan_after, it.event.title), amountText(it.balance), planDate(it.event.timestamp)) { onDue(it.event) }
                            }
                        }
                        PlanHint(stringResource(Res.string.plan_action, date, amountText(gap) + " " + unit))
                    }
                }
                else -> {
                    FinancialSummaryCard(stringResource(Res.string.plan_end), amountText(projection.closing), unit,
                        titleIcon = { Icon(DesignIcons.ChartLine, null, tint = LocalFintrackColors.current.onBalance) }) {
                        FintrackBodyMediumText(today + "  " + amountText(projection.opening), color = LocalFintrackColors.current.onBalance)
                    }
                    if (page == ForecastPage.OVERVIEW) {
                        Tabs(listOf(stringResource(Res.string.plan_without), stringResource(Res.string.plan_with)),
                            if (options.receipts) 1 else 0, { edit(options.copy(receipts = it == 1)) })
                    }
                    val zone = TimeZone.currentSystemDefault()
                    val imminent = projection.opening < limit || first != null && Clock.System.todayIn(zone)
                        .daysUntil(Instant.fromEpochMilliseconds(first.event.timestamp).toLocalDateTime(zone).date) <= options.leadDays
                    if (options.enabled && gap > 0) PlanCard(if (imminent) CardTone.Error else CardTone.Default) {
                        PlanRow(stringResource(Res.string.plan_low), amountText(gap), date) { open(ForecastPage.DETAIL) }
                    }
                    if (!LocalHideBalance.current) ProjectionChart(projection, unit, limit.takeIf { options.enabled })
                    if (checks.isNotEmpty()) PlanCard {
                        checks.forEach { event ->
                            val id = requireNotNull(event.incomingCheckId)
                            OptionSwitch(listOf(stringResource(Res.string.plan_incoming), event.title, amountText(event.change),
                                planDate(event.timestamp)).joinToString(" • "), page == ForecastPage.DELAY &&
                                id !in state.delayed || page == ForecastPage.OVERVIEW && options.receipts) { included ->
                                if (page == ForecastPage.OVERVIEW) {
                                    open(ForecastPage.DELAY)
                                    if (!options.receipts) checks.filter { it != event }.forEach {
                                        vm.onIntent(ForecastIntent.Toggle(requireNotNull(it.incomingCheckId)))
                                    }
                                    if (!included) vm.onIntent(ForecastIntent.Toggle(id))
                                } else vm.onIntent(ForecastIntent.Toggle(id))
                            }
                        }
                    }
                    FintrackTitleMediumText(stringResource(Res.string.plan_dues))
                    PlanCard {
                        val active = projection.steps.filter { it.event.change != 0L }
                        if (active.isEmpty()) FintrackBodyMediumText(stringResource(Res.string.plan_empty))
                        active.forEach { PlanRow(it.event.title, amountText(it.event.change), planDate(it.event.timestamp)) { onDue(it.event) } }
                    }
                    PlanHint(stringResource(Res.string.plan_due_hint))
                }
            }
        }
    }
}

@Composable
private fun OptionSwitch(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FintrackBodyMediumText(label, Modifier.weight(1f))
        Switch(checked, change)
    }
}

@Composable
private fun ProjectionChart(projection: BalanceProjection, unit: String, limit: Long?) {
    val values = listOf(projection.opening) + projection.steps.map { it.balance }
    if (values.size < 2) return
    val colors = LocalFintrackColors.current
    val high = maxOf(0.0, values.max().toDouble())
    val low = minOf(0.0, values.min().toDouble())
    val range = (high - low).coerceAtLeast(1.0)
    val millions = maxOf(high, -low) >= 1_000_000
    PlanCard {
        PlanRow(stringResource(Res.string.plan_chart),
            if (millions) stringResource(Res.string.plan_million, unit) else unit)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxOf(if (millions) 50.dp else 74.dp, maxWidth / values.size)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.Bottom) {
                    values.forEachIndexed { index, value ->
                        val color = when {
                            value < 0 -> MaterialTheme.colorScheme.error
                            limit != null && value < limit -> colors.highlight
                            index == values.lastIndex -> colors.accent
                            else -> colors.selectedSurface
                        }
                        val label = if (millions) {
                            val hundredths = kotlin.math.abs(value / 10_000)
                            val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
                            val digits = (if (value < 0) "-" else "") + (hundredths / 100).toString()
                            localizedDigits(if (fraction.isEmpty()) digits else "$digits.$fraction")
                        } else amountText(value)
                        Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
                            FintrackLabelMediumText(label)
                            val height = (112 * kotlin.math.abs(value.toDouble()) / range).dp
                            val baseline = (112 * high / range).dp
                            Box(Modifier.height(112.dp).width(24.dp)) {
                                Box(Modifier.offset(y = if (value < 0) baseline else baseline - height)
                                    .height(height).fillMaxWidth().background(color, RoundedCornerShape(6.dp)))
                            }
                            FintrackLabelMediumText(if (index == 0) stringResource(Res.string.plan_now)
                                else planDate(projection.steps[index-1].event.timestamp).substringBeforeLast(" / "))
                        }
                    }
                }
            }
        }
    }
}

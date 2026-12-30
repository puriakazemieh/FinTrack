package com.kazemieh.utilities.ui.fx

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.heightIn
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.fillTrend
import com.kazemieh.common.toPersianDigits
import fintrack.core.designsystem.generated.resources.rate_price_unit
import fintrack.core.designsystem.generated.resources.rate_trend
import fintrack.core.designsystem.generated.resources.percentage_format
import fintrack.core.designsystem.generated.resources.rate_high
import fintrack.core.designsystem.generated.resources.rate_low
import fintrack.core.designsystem.generated.resources.rate_received
import fintrack.core.designsystem.generated.resources.rate_convert
import fintrack.core.designsystem.generated.resources.rate_week
import fintrack.core.designsystem.generated.resources.rate_month
import fintrack.core.designsystem.generated.resources.label_exp_year
import fintrack.core.designsystem.generated.resources.label_day
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.CardTone
import fintrack.core.designsystem.generated.resources.rates_update_failed
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.analytics.RefreshTrigger
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.MarketRateHistory
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.FintrackCard
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.action_refresh
import fintrack.core.designsystem.generated.resources.btn_add_rate_as_asset
import fintrack.core.designsystem.generated.resources.currency_toman_full
import fintrack.core.designsystem.generated.resources.label_last_update
import fintrack.core.designsystem.generated.resources.label_retry
import fintrack.core.designsystem.generated.resources.msg_no_rate_results
import fintrack.core.designsystem.generated.resources.msg_rate_history_unavailable
import fintrack.core.designsystem.generated.resources.msg_rates_stale
import fintrack.core.designsystem.generated.resources.msg_rates_unavailable
import fintrack.core.designsystem.generated.resources.sub_fx_rates
import fintrack.core.designsystem.generated.resources.tab_crypto_currency
import fintrack.core.designsystem.generated.resources.tab_gold_and_silver
import fintrack.core.designsystem.generated.resources.tab_physical_currency
import fintrack.core.designsystem.generated.resources.title_fx_rates
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FxRatesScreen(
    viewModel: FxRatesViewModel = koinViewModel(),
    onBackClick: () -> Unit,
    onConvert: (AssetRate) -> Unit,
    onAddAssetClick: (AssetRate) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current

    var selectedTab by remember { mutableStateOf(AssetType.FX) }

    FintrackScreen(
        title = stringResource(Res.string.title_fx_rates),
        sub = stringResource(Res.string.sub_fx_rates),
        onBack = onBackClick,
        trailingContent = {
            IconButton(onClick = { viewModel.onIntent(FxRatesIntent.RefreshRates(RefreshTrigger.MANUAL)) }) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.action_refresh)
                )
            }
        }
    ) {
        when {
            state.isLoading && state.rates.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            state.rates.isEmpty() && !state.isLoading -> {
                RatesUnavailable(onRetry = { viewModel.onIntent(FxRatesIntent.RefreshRates(RefreshTrigger.MANUAL)) })
            }

            else -> {
                Column(Modifier.fillMaxSize()) {
                    // Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = space.pageInset, vertical = space.large)
                            .background(surfaceColors.cardSurface, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            AssetType.FX to stringResource(Res.string.tab_physical_currency),
                            AssetType.GOLD to stringResource(Res.string.tab_gold_and_silver),
                            AssetType.CRYPTO to stringResource(Res.string.tab_crypto_currency)
                        )
                        tabs.forEach { (type, label) ->
                            val isActive = selectedTab == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (isActive) Modifier.background(
                                            MaterialTheme.colorScheme.primaryContainer
                                        ) else Modifier
                                    )
                                    .clickable {
                                        selectedTab = type
                                        viewModel.onIntent(FxRatesIntent.SelectTab(type))
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                FintrackBodyMediumText(
                                    text = label,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else surfaceColors.text3,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    val filteredRates = state.rates
                        .filter { rate ->
                            rate.type == selectedTab &&
                                (selectedTab != AssetType.FX || rate.code !in setOf("btc", "eth", "usdt"))
                        }
                        .sortedWith(compareBy<AssetRate> { if (it.code == "usd") 0 else 1 }.thenBy { it.name })

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = space.medium,
                            vertical = space.small
                        ),
                        verticalArrangement = Arrangement.spacedBy(space.small)
                    ) {
                        state.lastUpdate?.let { updatedAt ->
                            item {
                                Column(Modifier.fillMaxWidth().padding(bottom = space.small)) {
                                    FintrackLabelMediumText(
                                        text = stringResource(
                                            Res.string.label_last_update,
                                            DateUtils.formatTimestamp(updatedAt.toEpochMilliseconds())
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (state.error != null) {
                                        FintrackLabelMediumText(
                                            text = stringResource(Res.string.msg_rates_stale),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredRates.isEmpty()) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FintrackBodyMediumText(
                                        stringResource(Res.string.msg_no_rate_results),
                                        color = surfaceColors.text3
                                    )
                                }
                            }
                        } else {
                            items(filteredRates) { rate ->
                                RateItem(rate) { viewModel.onIntent(FxRatesIntent.SelectRate(rate)) }
                            }
                        }
                    }
                }
            }
        }
    }

    var dismissed by remember(state.error) { mutableStateOf(false) }
    if (state.error != null && !state.isLoading && !dismissed && state.selectedRate == null) {
        SheetFrame(
            title = stringResource(Res.string.rates_update_failed),
            onDismiss = { dismissed = true },
            primaryButtonText = stringResource(Res.string.label_retry),
            onPrimaryClick = {
                dismissed = false
                viewModel.onIntent(FxRatesIntent.RefreshRates(RefreshTrigger.MANUAL))
            }
        ) {
            RateFailureNotice(state.lastUpdate?.toEpochMilliseconds())
        }
    }

    state.selectedRate?.let { selectedRate ->
        RateDetailBottomSheet(
            rate = selectedRate,
            history = state.selectedRateHistory,
            onDismiss = { viewModel.onIntent(FxRatesIntent.DismissRateDetails) },
            onConvert = {
                viewModel.onIntent(FxRatesIntent.DismissRateDetails)
                onConvert(selectedRate)
            },
            onAddAsset = {
                viewModel.onIntent(FxRatesIntent.AddRateAsAsset(selectedRate))
                onAddAssetClick(selectedRate)
                viewModel.onIntent(FxRatesIntent.DismissRateDetails)
            }
        )
    }
}

@Composable
fun RateFailureNotice(lastUpdated: Long?) {
    FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Error) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FintrackBodyMediumText(
                text = stringResource(if (lastUpdated == null) Res.string.msg_rates_unavailable else Res.string.msg_rates_stale),
                color = MaterialTheme.colorScheme.error
            )
            lastUpdated?.let {
                FintrackLabelMediumText(
                    text = stringResource(Res.string.label_last_update, DateUtils.formatTimestamp(it)),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun RatesUnavailable(onRetry: () -> Unit) {
    val space = LocalSpacing.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(space.large),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FintrackBodyMediumText(
            text = stringResource(Res.string.msg_rates_unavailable),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(space.medium))
        FintrackButton(
            text = stringResource(Res.string.label_retry),
            onClick = onRetry
        )
    }
}

@Composable
private fun RateItem(rate: AssetRate, onClick: () -> Unit) {
    val space = LocalSpacing.current
    FintrackCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(space.medium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                FintrackTitleMediumText(
                    text = rate.name,
                    fontWeight = FontWeight.Bold
                )
                FintrackLabelMediumText(
                    text = rate.code.uppercase(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                FintrackTitleMediumText(
                    text = rate.price.toSignedPersianPrice(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Black
                )
                FintrackLabelMediumText(
                    text = stringResource(Res.string.currency_toman_full),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RateDetailBottomSheet(
    rate: AssetRate,
    history: List<MarketRateHistory>,
    onDismiss: () -> Unit,
    onConvert: () -> Unit,
    onAddAsset: () -> Unit
) {
    val colors = LocalFintrackColors.current
    val ranges = listOf(
        1 to Res.string.label_day, 7 to Res.string.rate_week,
        30 to Res.string.rate_month, 365 to Res.string.label_exp_year
    )
    var days by rememberSaveable(rate.code) { mutableStateOf(7) }
    val quotes = remember(history, rate, days) { rate.quotesInWindow(history, days) }
    val unit = stringResource(Res.string.currency_toman_full)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
        containerColor = colors.bg0,
        scrimColor = colors.bg0,
        dragHandle = null
    ) {
        AddFrame(
            title = rate.name,
            onClose = onDismiss,
            showHero = false,
            backInsteadOfClose = true,
            primaryLabel = stringResource(Res.string.rate_convert, rate.name),
            onPrimaryClick = onConvert,
            trailingContent = {
                IconButton(onClick = onAddAsset) {
                    Icon(Icons.Default.Add, stringResource(Res.string.btn_add_rate_as_asset))
                }
            }
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FinancialSummaryCard(
                    title = stringResource(Res.string.rate_price_unit, unit),
                    value = rate.price.toPersianPrice(),
                    unit = null
                ) {
                    if (quotes.size < 2) {
                        Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                            FintrackBodyMediumText(stringResource(Res.string.msg_rate_history_unavailable),
                                color = colors.onBalance)
                        }
                    } else {
                        RateHistoryChart(quotes, Modifier.fillMaxWidth().height(84.dp).padding(vertical = 5.dp))
                        val start = quotes.first().price
                        if (start > 0) {
                            val percent = (quotes.last().price - start) * 100.0 / start
                            val rounded = kotlin.math.round(percent * 10) / 10
                            val change = stringResource(Res.string.percentage_format,
                                rounded.toString().removeSuffix(".0").toPersianDigits())
                            val period = stringResource(ranges.first { it.first == days }.second)
                            FintrackBodyMediumText(stringResource(Res.string.rate_trend, change, period),
                                color = colors.highlight)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(colors.divider, RoundedCornerShape(16.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ranges.forEach { (length, label) ->
                        val active = days == length
                        Box(
                            Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(13.dp))
                                .then(if (active) Modifier.background(colors.action) else Modifier)
                                .selectable(active, role = Role.Tab, onClick = { days = length }),
                            contentAlignment = Alignment.Center
                        ) {
                            FintrackBodyMediumText(stringResource(label), color = if (active) colors.onAction else colors.text2)
                        }
                    }
                }
                FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        RateStat(stringResource(Res.string.rate_high), quotes.maxOf { it.price }.toPersianPrice())
                        RateStat(stringResource(Res.string.rate_low), quotes.minOf { it.price }.toPersianPrice())
                        RateStat(stringResource(Res.string.rate_received), DateUtils.formatTimestamp(rate.lastUpdate.toEpochMilliseconds()))
                    }
                }
            }
        }
    }
}

@Composable
private fun RateStat(label: String, value: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        FintrackBodyMediumText(label, color = LocalFintrackColors.current.text2)
        FintrackBodyMediumText(value, modifier = Modifier.weight(1f),
            textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RateHistoryChart(history: List<MarketRateHistory>, modifier: Modifier = Modifier) {
    val surfaceColors = LocalFintrackColors.current
    val lineColor = surfaceColors.highlight
    Canvas(modifier = modifier) {
        val values = history.map { it.price.toDouble() }
        val min = values.minOrNull() ?: return@Canvas
        val max = values.maxOrNull() ?: return@Canvas
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val step = size.width / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = index * step
            val y = size.height - ((value - min) / range).toFloat() * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val end = Offset(size.width, size.height * (1f - ((values.last() - min) / range).toFloat()))
        fillTrend(path, 0f, size.width)
        drawLine(
            color = surfaceColors.border,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
        )
        drawPath(
            path = path,
            color = lineColor,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                3.dp.toPx(),
                cap = StrokeCap.Round
            )
        )
        drawCircle(surfaceColors.balanceSurface, 6.dp.toPx(), end)
        drawCircle(lineColor, 4.dp.toPx(), end)
    }
}

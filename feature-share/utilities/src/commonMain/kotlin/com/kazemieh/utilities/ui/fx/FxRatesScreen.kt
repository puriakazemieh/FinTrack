package com.kazemieh.utilities.ui.fx

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.analytics.RefreshTrigger
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.MarketRateHistory
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.AddFrame
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.SheetFrame
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import com.kazemieh.designsystem.component.surface.ListAddButton
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.designsystem.component.surface.iconColors
import com.kazemieh.designsystem.formatCalendarDate
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs
import kotlin.math.round

private val priorityCurrencies = listOf("usd", "eur", "gbp", "aed")
private val cryptoCodes = setOf("btc", "eth", "usdt")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FxRatesScreen(
    viewModel: FxRatesViewModel = koinViewModel(),
    onBackClick: () -> Unit,
    onConvert: (AssetRate?) -> Unit,
    onAddAssetClick: (AssetRate) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = LocalSpacing.current
    val colors = LocalFintrackColors.current
    val tabs = listOf(AssetType.FX to Res.string.asset_type_fx,
        AssetType.GOLD to Res.string.asset_type_gold, AssetType.CRYPTO to Res.string.market_tab_crypto)
    val rows = remember(state.rates, state.selectedTab, state.query) {
        val query = state.query.normalizedMarketText().trim()
        state.rates.filter {
            it.type == state.selectedTab &&
                (state.selectedTab != AssetType.FX || it.code.lowercase() !in cryptoCodes) &&
                (it.name.normalizedMarketText().contains(query) || it.code.normalizedMarketText().contains(query))
        }.sortedWith(compareBy<AssetRate> {
            val index = priorityCurrencies.indexOf(it.code.lowercase())
            if (index < 0) Int.MAX_VALUE else index
        }.thenBy { it.name })
    }
    val refresh = { viewModel.onIntent(FxRatesIntent.RefreshRates(RefreshTrigger.MANUAL)) }
    var showRefreshError by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            if (effect is FxRatesEffect.ShowError) showRefreshError = true
        }
    }

    FintrackScreen(
        title = stringResource(Res.string.market_rates_title),
        onBack = onBackClick,
        trailingContent = {
            IconButton(onClick = refresh, enabled = !state.isLoading) {
                Icon(DesignIcons.RotateCcw, stringResource(Res.string.action_refresh))
            }
        }
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = spacing.pageInset, vertical = spacing.small)) {
                    item {
                        SearchBar(state.query, { viewModel.onIntent(FxRatesIntent.Search(it)) },
                            modifier = Modifier.padding(bottom = 14.dp),
                            placeholder = stringResource(Res.string.market_rates_search))
                    }
                    item {
                        Tabs(tabs.map { stringResource(it.second) },
                            tabs.indexOfFirst { it.first == state.selectedTab },
                            onChange = { viewModel.onIntent(FxRatesIntent.SelectTab(tabs[it].first)) })
                    }
                    if (state.isLoading && state.rates.isNotEmpty()) {
                        item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp)) }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FintrackTitleSmallText(stringResource(Res.string.market_rates_price_unit),
                                modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            state.lastUpdate?.let {
                                FintrackLabelSmallText(
                                    stringResource(if (state.error == null) Res.string.market_updated_at else Res.string.market_cached_at,
                                        localizedDigits(DateUtils.formatTime(it.toEpochMilliseconds()))),
                                    color = if (state.error == null) colors.accent else colors.text2
                                )
                            }
                        }
                    }
                    if (rows.isEmpty()) item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when {
                                state.isLoading && state.rates.isEmpty() -> CircularProgressIndicator()
                                state.rates.isEmpty() -> {
                                    FintrackBodyMediumText(stringResource(Res.string.msg_rates_unavailable))
                                    FintrackButton(text = stringResource(Res.string.label_retry), onClick = refresh)
                                }
                                else -> FintrackBodyMediumText(stringResource(Res.string.msg_no_rate_results))
                            }
                        }
                    }
                    itemsIndexed(rows, key = { _, rate -> rate.code }) { index, rate ->
                        val top = if (index == 0) 22.dp else 0.dp
                        val bottom = if (index == rows.lastIndex) 22.dp else 0.dp
                        RateItem(rate, state.previousRates[rate.code], RoundedCornerShape(top, top, bottom, bottom)) {
                            viewModel.onIntent(FxRatesIntent.SelectRate(rate))
                        }
                    }
                }
                ListAddButton(stringResource(Res.string.title_currency_converter), onClick = { onConvert(null) })
            }
        }
    }

    if (showRefreshError) {
        SheetFrame(
            title = stringResource(Res.string.market_refresh_failed),
            onDismiss = { showRefreshError = false },
            primaryButtonText = stringResource(Res.string.label_retry),
            primaryEnabled = !state.isLoading,
            onPrimaryClick = {
                showRefreshError = false
                refresh()
            },
            closeAtEnd = true
        ) {
            val lastUpdate = state.lastUpdate
            FintrackCard(tone = CardTone.Error, padding = 14.dp) {
                FintrackBodyMediumText(
                    if (lastUpdate == null) stringResource(Res.string.msg_rates_unavailable)
                    else stringResource(
                        Res.string.market_refresh_cached_hint,
                        localizedDigits(DateUtils.formatTime(lastUpdate.toEpochMilliseconds()))
                    ),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }

    state.selectedRate?.let { rate ->
        RateDetailBottomSheet(
            rate = rate,
            history = state.selectedRateHistory,
            onDismiss = { viewModel.onIntent(FxRatesIntent.DismissRateDetails) },
            onConvert = {
                viewModel.onIntent(FxRatesIntent.DismissRateDetails)
                onConvert(rate)
            },
            onAddAsset = {
                viewModel.onIntent(FxRatesIntent.AddRateAsAsset(rate))
                viewModel.onIntent(FxRatesIntent.DismissRateDetails)
                onAddAssetClick(rate)
            }
        )
    }
}

internal fun String.normalizedMarketText(): String = lowercase().replace('ي', 'ی').replace('ك', 'ک')
    .map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")

@Composable
internal fun MarketRateBadge(rate: AssetRate) {
    val colors = LocalFintrackColors.current
    val (ink, background) = when (rate.code.lowercase()) {
        "eur" -> ToolTone.Assets.iconColors()
        "gbp" -> ToolTone.Insights.iconColors()
        "aed" -> ToolTone.Debt.iconColors()
        else -> if (rate.type == AssetType.GOLD) ToolTone.Debt.iconColors() else colors.accent to colors.accentSoft
    }
    Box(Modifier.size(42.dp).background(background, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
        val icon = when (rate.type) {
            AssetType.GOLD -> DesignIcons.Gem
            AssetType.CRYPTO -> DesignIcons.Coins
            AssetType.STOCK -> DesignIcons.ChartLine
            else -> DesignIcons.Banknote
        }
        Icon(icon, null, tint = ink, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun RateItem(rate: AssetRate, previous: Long?, shape: RoundedCornerShape, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().clip(shape).background(colors.cardSurface).clickable(onClick = onClick)
            .heightIn(min = 66.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MarketRateBadge(rate)
        Column(Modifier.weight(1f)) {
            FintrackBodyMediumText(rate.name, fontWeight = FontWeight.Bold, maxLines = 2)
            val movement = if (previous == null || previous <= 0) rate.code.uppercase()
                else if (rate.price == previous) stringResource(Res.string.market_rate_flat)
                else {
                    val percent = (rate.price.toDouble() - previous) * 100.0 / previous
                    val label = if (percent > 0) Res.string.market_rate_up else Res.string.market_rate_down
                    stringResource(label, marketPercent(abs(percent)))
                }
            FintrackLabelSmallText(movement, color = colors.text2)
        }
        FintrackBodyMediumText(localizedDigits(rate.price.toPersianPrice()), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun marketPercent(percent: Double): String =
    stringResource(Res.string.market_rate_percent,
        localizedDigits((round(percent * 10) / 10).toString().removeSuffix(".0")))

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
    val periods = listOf(1 to Res.string.label_day, 7 to Res.string.rate_week,
        30 to Res.string.rate_month, 365 to Res.string.label_exp_year)
    var days by rememberSaveable(rate.code) { mutableIntStateOf(7) }
    val quotes = remember(history, rate, days) { rate.quotesInWindow(history, days) }
    val unit = stringResource(Res.string.currency_toman_full)
    val timestamp = rate.lastUpdate.toEpochMilliseconds()
    val date = localizedDigits(formatCalendarDate(timestamp, LocalCalendarSystem.current).replace(" / ", " "))
    val time = localizedDigits(DateUtils.formatTime(timestamp))
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
        containerColor = colors.bg0,
        scrimColor = Color.Transparent,
        dragHandle = null
    ) {
        AddFrame(
            title = rate.name,
            sub = rate.code.uppercase(),
            onClose = onDismiss,
            showHero = false,
            backInsteadOfClose = true,
            primaryLabel = stringResource(Res.string.title_currency_converter),
            onPrimaryClick = onConvert,
            tertiaryLabel = stringResource(Res.string.title_add_asset),
            onTertiaryClick = onAddAsset
        ) {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FinancialSummaryCard(
                    title = stringResource(Res.string.rate_price_unit, unit),
                    value = rate.price.toPersianPrice()
                ) {
                    if (quotes.size >= 2) {
                        val description = stringResource(Res.string.market_quote_history_description, rate.name)
                        RateHistoryChart(quotes, Modifier.fillMaxWidth().height(90.dp).padding(vertical = 5.dp)
                            .semantics { contentDescription = description })
                        val start = quotes.first().price
                        if (start > 0L) {
                            val percent = (quotes.last().price.toDouble() - start) * 100.0 / start
                            val period = stringResource(periods.first { it.first == days }.second)
                            FintrackBodyMediumText(stringResource(Res.string.rate_trend, marketPercent(percent), period),
                                color = colors.highlight)
                        }
                    } else {
                        FintrackBodyMediumText(stringResource(Res.string.msg_rate_history_unavailable),
                            modifier = Modifier.padding(vertical = 10.dp), color = colors.onBalance)
                    }
                }
                Tabs(periods.map { stringResource(it.second) }, active = periods.indexOfFirst { it.first == days },
                    onChange = { days = periods[it].first })
                RecordGroup {
                    RateStat(stringResource(Res.string.rate_high), localizedDigits(quotes.maxOf { it.price }.toPersianPrice()))
                    RateStat(stringResource(Res.string.rate_low), localizedDigits(quotes.minOf { it.price }.toPersianPrice()))
                    RateStat(stringResource(Res.string.rate_received), "$date • $time")
                }
            }
        }
    }
}

@Composable
private fun RateStat(label: String, value: String) {
    RecordRow(label, showArrow = false) { FintrackBodyMediumText(value, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun RateHistoryChart(history: List<MarketRateHistory>, modifier: Modifier) {
    val colors = LocalFintrackColors.current
    Canvas(modifier) {
        val minimum = history.minOf { it.price }.toDouble()
        val maximum = history.maxOf { it.price }.toDouble()
        val range = (maximum - minimum).coerceAtLeast(1.0)
        val first = history.first().date
        val span = (history.last().date - first).inWholeMilliseconds.coerceAtLeast(1L)
        val path = Path()
        var end = Offset.Zero
        history.forEachIndexed { index, quote ->
            val x = (quote.date - first).inWholeMilliseconds.toDouble() / span * size.width
            val y = size.height - ((quote.price - minimum) / range).toFloat() * size.height
            end = Offset(x.toFloat(), y)
            if (index == 0) path.moveTo(end.x, y) else path.lineTo(end.x, y)
        }
        drawPath(path, color = colors.highlight, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(colors.highlight, 4.dp.toPx(), end)
    }
}

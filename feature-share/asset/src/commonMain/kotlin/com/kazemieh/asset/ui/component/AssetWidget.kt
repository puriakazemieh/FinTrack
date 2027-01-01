package com.kazemieh.asset.ui.component

import androidx.compose.foundation.clickable
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.money.Currency
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.asset.ui.AssetViewModel
import com.kazemieh.asset.ui.list.formatAssetQuantity
import com.kazemieh.asset.ui.add.quantityUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.asset.ui.list.formatOneDecimal
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackAssetCompositionGold
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackPurple
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.surface.MoneyText
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.WidgetSummary
import com.kazemieh.designsystem.component.surface.widgetAmount
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AssetWidget(
    viewModel: AssetViewModel = koinViewModel(),
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val analytics = koinInject<com.kazemieh.common.analytics.AnalyticsService>()
    LaunchedEffect(Unit) {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.AssetDashboardPerformanceViewed)
    }
    val positions = state.aggregatedAssets
    val profitOrLoss = state.totalProfitOrLoss
    val profitOrLossPercentage = state.totalProfitOrLossPercentage
    val performanceColor = if (profitOrLoss >= 0L) FintrackGreen else com.kazemieh.designsystem.FintrackRed

    WidgetCard(
        dashboard = true,
        leadingChevron = true,
        bodyPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        title = stringResource(Res.string.title_assets_management),
        onMore = {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.AssetDashboardMoreClicked)
            onMore()
        },
        onMenu = onMenu,
        modifier = modifier
    ) {
        val code = LocalCurrency.current.code
        var expanded by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val toggleDetails = stringResource(if (expanded) Res.string.a11y_close else Res.string.more_details)
            Column(Modifier.fillMaxWidth().clickable(enabled = positions.isNotEmpty(), onClickLabel = toggleDetails) {
                expanded = !expanded
            }) {
                WidgetSummary(stringResource(Res.string.label_total_value) + " • " + localizedCurrencyUnit(Currency.valueOf(code)),
                    widgetAmount(state.totalValue, code))
                AssetCompositionBar(state.composition, Modifier.height(10.dp))
            }

            positions.sortedByDescending { it.totalCurrentValue }.take(2).forEach { asset ->
                val gold = asset.type == AssetType.GOLD
                WidgetRecord(
                    title = asset.name,
                    subtitle = if (LocalHideBalance.current) asset.type.dashboardLabel()
                        else localizedDigits(asset.quantity.formatAssetQuantity()) + " " + asset.type.quantityUnit(asset.marketCode),
                    icon = if (gold) DesignIcons.Gem else DesignIcons.Coins,
                    tone = if (gold) ToolTone.Debt else ToolTone.Default,
                    value = widgetAmount(asset.totalCurrentValue, code)
                )
            }
            if (expanded && positions.isNotEmpty()) {
                Column(horizontalAlignment = Alignment.End) {
                    FintrackLabelSmallText(text = stringResource(Res.string.label_asset_return))
                    FintrackTitleSmallText(
                        text = stringResource(
                            Res.string.label_percentage,
                            profitOrLossPercentage.formatOneDecimal().toPersianDigits()
                        ),
                        color = performanceColor
                    )
                }

                Column {
                    FintrackLabelSmallText(text = stringResource(Res.string.label_asset_profit_loss))
                    MoneyText(amount = profitOrLoss, size = 15, color = performanceColor)
                }

                PortfolioProfitLossChart(assets = positions, color = performanceColor)

                val topComposition = remember(state.composition) { state.composition.entries.toList().take(3) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    topComposition.forEach { entry ->
                        val type = entry.key
                        val percentage = entry.value
                        if (percentage > 0) {
                            val color = when (type) {
                                AssetType.GOLD -> FintrackAssetCompositionGold
                                AssetType.FX -> FintrackGreen
                                AssetType.STOCK -> FintrackBlue
                                AssetType.CUSTOM -> FintrackPurple
                                AssetType.CRYPTO -> com.kazemieh.designsystem.FintrackGold
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(color)
                                )
                                Spacer(Modifier.width(4.dp))
                                FintrackLabelSmallText(
                                    text = "${type.dashboardLabel()} ${
                                        kotlin.math.round(percentage * 100.0).toLong().toString().toPersianDigits()
                                    }%"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetType.dashboardLabel(): String = stringResource(
    when (this) {
        AssetType.GOLD -> Res.string.asset_type_gold
        AssetType.FX -> Res.string.asset_type_fx
        AssetType.STOCK -> Res.string.asset_type_stock
        AssetType.CRYPTO -> Res.string.asset_type_crypto
        AssetType.CUSTOM -> Res.string.asset_type_custom
    }
)

/** A zero-centred chart of each position's actual gain/loss, including fractional holdings. */
@Composable
private fun PortfolioProfitLossChart(assets: List<Asset>, color: Color) {
    val values = remember(assets) { assets.map { it.profitOrLoss }.take(8) }
    val lossColor = MaterialTheme.colorScheme.error
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val chartDescription = stringResource(Res.string.a11y_asset_portfolio_chart)

    if (values.isEmpty()) {
        Spacer(modifier = Modifier.fillMaxWidth().height(44.dp))
        return
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics { contentDescription = chartDescription }
    ) {
        val maxAbs = values.maxOf { kotlin.math.abs(it.toDouble()) }.toFloat().takeIf { it > 0f } ?: 1f
        val baseline = size.height / 2f
        drawLine(
            color = baselineColor,
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 1.dp.toPx()
        )
        val slotWidth = size.width / values.size
        values.forEachIndexed { index, value ->
            val magnitude = (kotlin.math.abs(value.toDouble()).toFloat() / maxAbs) * (size.height / 2f - 2.dp.toPx())
            val top = if (value >= 0) baseline - magnitude else baseline
            drawRect(
                color = if (value >= 0) color else lossColor,
                topLeft = Offset(index * slotWidth + slotWidth * 0.2f, top),
                size = androidx.compose.ui.geometry.Size(slotWidth * 0.6f, magnitude)
            )
        }
    }
}

@Composable
internal fun AssetCompositionBar(composition: Map<AssetType, Double>, modifier: Modifier) {
    if (LocalHideBalance.current || composition.values.none { it > 0 }) return
    Row(modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.CircleShape),
        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        AssetType.entries.forEach { type ->
            val weight = composition[type]?.toFloat() ?: 0f
            if (weight > 0f) {
                val color = when (type) {
                    AssetType.GOLD -> FintrackAssetCompositionGold
                    AssetType.FX -> FintrackGreen
                    AssetType.CRYPTO -> com.kazemieh.designsystem.FintrackGold
                    AssetType.STOCK -> FintrackBlue
                    AssetType.CUSTOM -> FintrackPurple
                }
                Box(Modifier.weight(weight).fillMaxHeight().background(color))
            }
        }
    }
}

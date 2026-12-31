package com.kazemieh.asset.ui.component

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.asset.ui.AssetIntent
import com.kazemieh.asset.ui.AssetViewModel
import com.kazemieh.common.model.Asset
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_asset_history_chart
import fintrack.core.designsystem.generated.resources.action_edit_asset
import fintrack.core.designsystem.generated.resources.label_asset_profit_loss
import fintrack.core.designsystem.generated.resources.msg_empty_list
import fintrack.core.designsystem.generated.resources.title_price_history
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetHistorySheet(
    asset: Asset,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    viewModel: AssetViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(asset.id) {
        asset.id?.let {
            viewModel.onIntent(AssetIntent.LoadHistory(it, asset.type))
        }
    }

    val hidden = LocalHideBalance.current
    var showChart by rememberSaveable(asset.id) { mutableStateOf(false) }
    val snapshots = remember(state.history, asset.id) {
        state.history.filter { it.assetId == asset.id }.sortedByDescending { it.date }
    }
    SheetFrame(
        title = stringResource(Res.string.title_price_history, asset.name),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.action_edit_asset),
        onPrimaryClick = onEdit,
        trailingContent = {
            if (!hidden) {
                IconButton(onClick = { showChart = !showChart }) {
                    Icon(Icons.Default.ShowChart, stringResource(Res.string.a11y_asset_history_chart, asset.name))
                }
            }
        }
    ) {
        LazyColumn(
            // Keep the modal anchor stable while the asynchronous price history arrives.
            modifier = Modifier.fillMaxWidth().height(300.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FinancialSummaryCard(
                    title = asset.name,
                    value = if (hidden) "••••••" else asset.totalCurrentValue.toPersianPrice(),
                    unit = localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(asset.currency)),
                    titleIcon = { Icon(DesignIcons.Gem, null, tint = LocalFintrackColors.current.onBalance) }
                )
            }
            if (showChart && !hidden) {
                item { AssetProfitLossChart(asset = asset, history = snapshots) }
            }
            itemsIndexed(snapshots) { index, snapshot ->
                FintrackCard(Modifier.fillMaxWidth(), padding = 16.dp) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val previous = snapshots.getOrNull(index + 1)
                        Icon(
                            if (previous == null) DesignIcons.Plus else DesignIcons.ChartLine,
                            null, tint = LocalFintrackColors.current.accent
                        )
                        FintrackBodyMediumText(
                            DateUtils.formatTimestamp(snapshot.date.toEpochMilliseconds()),
                            modifier = Modifier.weight(1f), color = LocalFintrackColors.current.text2
                        )
                        FintrackBodyMediumText(if (hidden) "••••••" else localizedDigits(snapshot.price.toPersianPrice()))
                    }
                }
            }
            if (snapshots.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        FintrackBodyMediumText(stringResource(Res.string.msg_empty_list))
                    }
                }
            }
        }
    }
}

/**
 * Profit/loss is calculated from the owner's actual quantity and acquisition cost, not from the
 * unit-price movement alone.  This keeps gold, FX and fractional crypto positions comparable.
 */
@Composable
private fun AssetProfitLossChart(asset: Asset, history: List<com.kazemieh.common.model.AssetHistory>) {
    val points = remember(asset, history) {
        buildList {
            add(0L)
            history.sortedBy { it.date }.forEach { snapshot ->
                add((asset.quantity * snapshot.price).toLong() - asset.totalPurchaseValue)
            }
            val current = asset.profitOrLoss
            if (lastOrNull() != current) add(current)
        }
    }
    val positive = asset.profitOrLoss >= 0
    val lineColor = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val textColor = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val baseline = LocalFintrackColors.current.border
    val chartDescription = stringResource(Res.string.a11y_asset_history_chart, asset.name)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FintrackBodyMediumText(stringResource(Res.string.label_asset_profit_loss))
            FintrackBodyMediumText(
                text = asset.profitOrLoss.toSignedPersianPrice(),
                color = textColor
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .semantics { contentDescription = chartDescription }
        ) {
            val min = minOf(0L, points.minOrNull() ?: 0L).toFloat()
            val max = maxOf(0L, points.maxOrNull() ?: 0L).toFloat()
            val range = (max - min).takeIf { it > 0f } ?: 1f
            fun y(value: Long) = size.height - ((value - min) / range) * size.height
            val baselineY = y(0)
            drawLine(
                color = baseline,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.dp.toPx()
            )
            if (points.size > 1) {
                val lastIndex = points.lastIndex.toFloat()
                points.zipWithNext().forEachIndexed { index, (from, to) ->
                    drawLine(
                        color = lineColor,
                        start = Offset(size.width * index / lastIndex, y(from)),
                        end = Offset(size.width * (index + 1) / lastIndex, y(to)),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(size.width, y(points.last()))
            )
        }
    }
}

package com.kazemieh.asset.ui.component

import com.kazemieh.designsystem.component.surface.RecordActionsMenu
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.asset.ui.AssetIntent
import com.kazemieh.asset.ui.AssetViewModel
import com.kazemieh.asset.ui.add.quantityUnit
import com.kazemieh.asset.ui.list.formatAssetQuantity
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.formatCalendarDate
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetHistorySheet(
    asset: Asset,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (Asset) -> Unit,
    lots: List<Asset>,
    onActions: (Asset) -> Unit,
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
    val calendar = LocalCalendarSystem.current
    val dateLabel: (Long) -> String = { formatCalendarDate(it, calendar).substringBeforeLast(" / ").replace(" / ", " ") }
    val quantity = localizedDigits(asset.quantity.formatAssetQuantity()) + " " + asset.type.quantityUnit(asset.marketCode)
    val historyName = if (asset.type == AssetType.GOLD) stringResource(Res.string.asset_type_gold) else asset.name
    SheetFrame(
        title = stringResource(Res.string.title_price_history, historyName),
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxHeight(if (showChart) 0.74f else 0.55f).navigationBarsPadding(),
        isFullScreen = true,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.action_edit_asset),
        onPrimaryClick = onEdit,
        trailingContent = {
            if (!hidden) {
                IconButton(onClick = { showChart = !showChart }) {
                    Icon(Icons.Default.ShowChart, stringResource(Res.string.a11y_asset_history_chart, asset.name))
                }
            }
            val lot = lots.firstOrNull { it.id == asset.id } ?: asset
            RecordActionsMenu(
                name = lot.name.ifBlank { historyName },
                onEdit = onEdit,
                onDelete = if (lot.id != null) ({ onDelete(lot) }) else null
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FinancialSummaryCard(
                    title = if (hidden) asset.name else stringResource(Res.string.asset_value_today) + " • " + quantity,
                    value = if (hidden) "••••••" else asset.totalCurrentValue.toPersianPrice(),
                    unit = localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(asset.currency)),
                    titleIcon = { Icon(DesignIcons.Gem, null, tint = LocalFintrackColors.current.onBalance) }
                )
            }
            if (showChart && !hidden) item {
                AssetProfitLossChart(asset = asset, history = snapshots)
            }
            item {
                RecordGroup {
                    AssetHistoryRow(
                        stringResource(Res.string.asset_value_today),
                        if (hidden) null else asset.lastUpdate?.toEpochMilliseconds()?.let(dateLabel),
                        asset.totalCurrentValue, hidden, DesignIcons.ChartLine
                    )
                    lots.firstOrNull()?.let { lot ->
                        AssetLotRow(lot, hidden, dateLabel, onActions)
                    }
                }
            }
            items(lots.drop(1), key = { it.id ?: 0L }) { lot ->
                RecordGroup { AssetLotRow(lot, hidden, dateLabel, onActions) }
            }
            items(snapshots) { snapshot ->
                RecordGroup {
                    AssetHistoryRow(
                        stringResource(Res.string.label_unit_price), dateLabel(snapshot.date.toEpochMilliseconds()),
                        snapshot.price, hidden, DesignIcons.ChartLine
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetLotRow(lot: Asset, hidden: Boolean, dateLabel: (Long) -> String, onActions: (Asset) -> Unit) {
    val amount = localizedDigits(kotlin.math.abs(lot.quantity).formatAssetQuantity()) + " " +
        lot.type.quantityUnit(lot.marketCode)
    val title = if (hidden) {
        stringResource(if (lot.quantity >= 0) Res.string.label_asset_purchase else Res.string.label_asset_sale)
    } else {
        stringResource(if (lot.quantity >= 0) Res.string.asset_history_purchase else Res.string.asset_history_sale, amount)
    }
    AssetHistoryRow(title, lot.purchaseDate?.let(dateLabel), lot.totalPurchaseValue, hidden, DesignIcons.Plus,
        onClick = { onActions(lot) })
}

@Composable
private fun AssetHistoryRow(
    label: String, date: String?, amount: Long, hidden: Boolean,
    icon: ImageVector, onClick: (() -> Unit)? = null
) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(38.dp).background(colors.accentSoft, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(19.dp))
        }
        Column(Modifier.weight(1f)) {
            FintrackBodyMediumText(label, fontWeight = FontWeight.SemiBold)
            date?.let { FintrackLabelSmallText(localizedDigits(it), color = colors.text2) }
        }
        FintrackBodyMediumText(if (hidden) "••••••" else localizedDigits(amount.toPersianPrice()),
            fontWeight = FontWeight.SemiBold)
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

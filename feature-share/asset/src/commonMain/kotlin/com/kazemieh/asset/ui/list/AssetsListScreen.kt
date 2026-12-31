package com.kazemieh.asset.ui.list


import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.asset.ui.AssetFilter
import com.kazemieh.asset.ui.AssetIntent
import com.kazemieh.asset.ui.AssetViewModel
import com.kazemieh.asset.ui.component.AssetActionsSheet
import com.kazemieh.asset.ui.component.AssetCompositionBar
import com.kazemieh.asset.ui.component.AssetHistorySheet
import com.kazemieh.asset.ui.component.StocksPortfolio
import com.kazemieh.category.ui.list.CategoryFilterSelectionContent
import com.kazemieh.common.analytics.RefreshTrigger
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.EntitySummary
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.financialsource.ui.list.SourceFilterSelectionContent
import com.kazemieh.person.ui.list.PersonFilterSelectionContent
import com.kazemieh.tag.ui.list.TagFilterSelectionContent
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.asset_type_crypto
import fintrack.core.designsystem.generated.resources.asset_type_custom
import fintrack.core.designsystem.generated.resources.asset_type_fx_physical
import fintrack.core.designsystem.generated.resources.asset_type_gold_extended
import fintrack.core.designsystem.generated.resources.asset_type_stock
import fintrack.core.designsystem.generated.resources.btn_clear_all
import fintrack.core.designsystem.generated.resources.btn_no_asset_only
import fintrack.core.designsystem.generated.resources.btn_yes_delete
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.financial_sources
import fintrack.core.designsystem.generated.resources.label_asset_linked_transaction
import fintrack.core.designsystem.generated.resources.label_asset_profit_loss_short
import fintrack.core.designsystem.generated.resources.label_percentage
import fintrack.core.designsystem.generated.resources.label_retry
import fintrack.core.designsystem.generated.resources.label_total_assets_value
import fintrack.core.designsystem.generated.resources.label_type
import fintrack.core.designsystem.generated.resources.label_units_count
import fintrack.core.designsystem.generated.resources.list_create_asset
import fintrack.core.designsystem.generated.resources.persons
import fintrack.core.designsystem.generated.resources.tags
import fintrack.core.designsystem.generated.resources.title_assets_management
import fintrack.core.designsystem.generated.resources.title_delete_linked_transaction
import fintrack.core.designsystem.generated.resources.title_quick_filters
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AssetType.getLabel(): String = stringResource(
    when (this) {
        AssetType.GOLD -> Res.string.asset_type_gold_extended
        AssetType.FX -> Res.string.asset_type_fx_physical
        AssetType.STOCK -> Res.string.asset_type_stock
        AssetType.CRYPTO -> Res.string.asset_type_crypto
        AssetType.CUSTOM -> Res.string.asset_type_custom
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsListScreen(
    onAddAsset: (Long?) -> Unit,
    onBack: () -> Unit,
    onNavigateToTransactions: ((String) -> Unit)? = null,
    viewModel: AssetViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedAssetForActions by remember { mutableStateOf<Asset?>(null) }
    var selectedAssetForHistory by remember { mutableStateOf<Asset?>(null) }
    var assetPendingDeletion by remember { mutableStateOf<Asset?>(null) }
    var transactionToDelete by remember { mutableStateOf<Asset?>(null) }
    var showAssetFilter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.onIntent(AssetIntent.AssetListOpened)
    }

    FintrackScreen(
        title = stringResource(Res.string.title_assets_management),
        trailingContent = {
            IconButton(onClick = { viewModel.onIntent(AssetIntent.SyncRates(RefreshTrigger.MANUAL)) }) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.label_retry)
                )
            }
        },
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val positions = state.aggregatedAssets
            val hidden = LocalHideBalance.current
            val currencySymbol = localizedCurrencyUnit()
            val totalSummary = listOf(
                EntitySummary(
                    label = UiText.StringResourceText(Res.string.label_total_assets_value),
                    value = if (hidden) "••••••" else state.totalValue.toPersianPrice(),
                    unit = currencySymbol,
                    symbol = DesignIcons.Gem
                )
            )
            var showProfit by rememberSaveable { mutableStateOf(false) }
            val groups = listOf(
                emptySet(), setOf(AssetType.GOLD), setOf(AssetType.FX),
                AssetType.entries.toSet() - AssetType.GOLD - AssetType.FX
            )
            val visibleAssets = state.filteredAssets
            val hasStocks = positions.any { it.type == AssetType.STOCK }

            EntityList(
                title = stringResource(Res.string.title_assets_management),
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(AssetIntent.UpdateSearchQuery(it)) },
                onAddClick = { onAddAsset(null) },
                addLabel = stringResource(Res.string.list_create_asset),
                dockAddButton = true,
                emptyHint = stringResource(Res.string.title_assets_management),
                modifier = if (hasStocks) Modifier.weight(1f) else Modifier.fillMaxSize(),
                summary = totalSummary,
                beforeSearch = {
                    Tabs(
                        tabs = listOf(Res.string.all, Res.string.asset_type_gold, Res.string.asset_type_fx,
                            Res.string.asset_others).map { stringResource(it) },
                        active = groups.indexOf(state.filter.types),
                        onChange = { index ->
                            viewModel.onIntent(AssetIntent.UpdateFilter(state.filter.copy(types = groups[index])))
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                },
                afterSearch = {
                    AssetComposition(state.composition, hidden, currencySymbol, showProfit, state.totalProfitOrLoss) {
                        showProfit = !showProfit
                    }
                },
                items = visibleAssets.map { asset ->
                    val displayName = asset.name.ifBlank { asset.type.getLabel() }
                    EntityItem(
                        id = asset.id ?: 0L,
                        name = displayName,
                        sub = if (hidden) null else stringResource(
                            Res.string.label_units_count, localizedDigits(asset.quantity.formatAssetQuantity())
                        ),
                        badge = if (hidden || !showProfit) null else stringResource(
                            Res.string.label_percentage, localizedDigits(asset.profitOrLossPercentage.formatOneDecimal())
                        ),
                        color = if (asset.profitOrLoss >= 0) FintrackGreen else FintrackRed,
                        tone = if (asset.type == AssetType.GOLD) ToolTone.Debt else ToolTone.Default,
                        symbol = when (asset.type) {
                            AssetType.GOLD -> DesignIcons.Gem
                            AssetType.FX -> DesignIcons.Banknote
                            AssetType.STOCK -> DesignIcons.ChartLine
                            AssetType.CRYPTO -> DesignIcons.Coins
                            AssetType.CUSTOM -> null
                        },
                        iconId = asset.iconId,
                        trailingContent = {
                            FintrackBodyMediumText(if (hidden) "••••••" else localizedDigits(asset.totalCurrentValue.toPersianPrice()))
                        }
                    )
                },
                onItemClick = { item ->
                    state.assets.find { it.id == item.id }?.let { asset ->
                        viewModel.onIntent(AssetIntent.ActionsOpened(asset.type))
                        selectedAssetForActions = asset
                    }
                },
                onFilterClick = null,
                onEditClick = { item ->
                    onAddAsset(item.id)
                },
                onDeleteClick = { item ->
                    assetPendingDeletion = state.assets.find { it.id == item.id }
                },
                searchTrailing = {
                    IconButton(onClick = {
                        viewModel.onIntent(AssetIntent.FilterOpened)
                        showAssetFilter = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = stringResource(Res.string.title_quick_filters),
                            tint = if (state.filter == AssetFilter()) MaterialTheme.colorScheme.onSurfaceVariant else FintrackGreen
                        )
                    }
                },
                showActions = false
            )

            StocksPortfolio(assets = positions)
        }
    }

    selectedAssetForActions?.let { asset ->
        AssetActionsSheet(
            asset = asset,
            onDismiss = { selectedAssetForActions = null },
            onEdit = {
                viewModel.onIntent(AssetIntent.ActionSelected("edit"))
                onAddAsset(it.id)
            },
            onViewHistory = {
                viewModel.onIntent(AssetIntent.ActionSelected("view_history"))
                selectedAssetForHistory = it
                selectedAssetForActions = null
            },
            onDelete = {
                viewModel.onIntent(AssetIntent.ActionSelected("delete"))
                assetPendingDeletion = it
            }
        )
    }

    selectedAssetForHistory?.let { asset ->
        AssetHistorySheet(
            asset = asset,
            onDismiss = { selectedAssetForHistory = null },
            onEdit = {
                selectedAssetForHistory = null
                viewModel.onIntent(AssetIntent.ActionSelected("edit"))
                onAddAsset(asset.id)
            }
        )
    }

    assetPendingDeletion?.let { asset ->
        DeleteBottomSheet(
            itemName = asset.name,
            itemType = stringResource(Res.string.title_assets_management),
            dismissClicked = { assetPendingDeletion = null },
            confirmClicked = {
                assetPendingDeletion = null
                transactionToDelete = asset
            }
        )
    }

    transactionToDelete?.let { asset ->
        DeleteBottomSheet(
            title = stringResource(Res.string.title_delete_linked_transaction),
            itemName = asset.name,
            itemType = stringResource(Res.string.label_asset_linked_transaction),
            confirmButtonText = stringResource(Res.string.btn_yes_delete),
            dismissButtonText = stringResource(Res.string.btn_no_asset_only),
            dismissClicked = {
                viewModel.onIntent(
                    AssetIntent.DeleteAsset(
                        asset.id ?: 0L,
                        deleteTransaction = false
                    )
                )
                transactionToDelete = null
            },
            confirmClicked = {
                viewModel.onIntent(
                    AssetIntent.DeleteAsset(
                        asset.id ?: 0L,
                        deleteTransaction = true
                    )
                )
                transactionToDelete = null
            }
        )
    }

    if (showAssetFilter) {
        AssetFilterBottomSheet(
            filter = state.filter,
            onFilterChanged = { viewModel.onIntent(AssetIntent.UpdateFilter(it)) },
            onDismiss = { showAssetFilter = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AssetFilterBottomSheet(
    filter: AssetFilter,
    onFilterChanged: (AssetFilter) -> Unit,
    onDismiss: () -> Unit
) {
    SheetFrame(
        title = stringResource(Res.string.title_quick_filters),
        sub = stringResource(Res.string.title_assets_management),
        onDismiss = onDismiss,
        horizontalPadding = 20.dp,
        trailingContent = {
            if (filter != AssetFilter()) {
                TextButton(onClick = { onFilterChanged(AssetFilter()) }) {
                    com.kazemieh.designsystem.component.FintrackLabelMediumText(
                        text = stringResource(Res.string.btn_clear_all),
                        color = FintrackRed
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            AssetFilterSection(title = stringResource(Res.string.label_type)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetType.entries.forEach { type ->
                        val active = filter.types.isEmpty() || type in filter.types
                        Chip(
                            active = active,
                            color = FintrackGreen,
                            onClick = {
                                val current =
                                    if (filter.types.isEmpty()) AssetType.entries.toSet() else filter.types
                                val updated =
                                    if (type in current) current - type else current + type
                                onFilterChanged(filter.copy(types = if (updated.size == AssetType.entries.size) emptySet() else updated))
                            }
                        ) {
                            com.kazemieh.designsystem.component.FintrackLabelMediumText(
                                text = type.getLabel(),
                                color = if (active) FintrackGreen else com.kazemieh.designsystem.LocalFintrackColors.current.text
                            )
                        }
                    }
                }
            }

            AssetFilterSection(title = stringResource(Res.string.financial_sources)) {
                SourceFilterSelectionContent(
                    selectedSources = filter.sources,
                    isAllSelected = filter.sources.isEmpty(),
                    onSelectionChanged = { selected, isAll ->
                        onFilterChanged(filter.copy(sources = if (isAll) emptySet() else selected))
                    }
                )
            }

            AssetFilterSection(title = stringResource(Res.string.category)) {
                CategoryFilterSelectionContent(
                    selectedCategories = filter.categories,
                    selectedTransactionType = TransactionType.ALL,
                    isAllSelected = filter.categories.isEmpty(),
                    onSelectionChanged = { selected, isAll ->
                        onFilterChanged(filter.copy(categories = if (isAll) emptySet() else selected))
                    }
                )
            }

            AssetFilterSection(title = stringResource(Res.string.persons)) {
                PersonFilterSelectionContent(
                    selectedPersons = filter.persons,
                    isAllSelected = filter.persons.isEmpty(),
                    onSelectionChanged = { selected, isAll ->
                        onFilterChanged(filter.copy(persons = if (isAll) emptySet() else selected))
                    }
                )
            }

            AssetFilterSection(title = stringResource(Res.string.tags)) {
                TagFilterSelectionContent(
                    selectedTags = filter.tags,
                    isAllSelected = filter.tags.isEmpty(),
                    onSelectionChanged = { selected, isAll ->
                        onFilterChanged(filter.copy(tags = if (isAll) emptySet() else selected))
                    }
                )
            }
        }
    }
}

internal fun Double.formatAssetQuantity(): String {
    val rounded =
        if (this % 1.0 == 0.0) toLong().toString() else toString().trimEnd('0').trimEnd('.')
    return rounded.toPersianDigits()
}

internal fun Double.formatOneDecimal(): String {
    val scaled = kotlin.math.round(this * 10.0).toLong()
    val sign = if (scaled < 0L) "-" else ""
    val absScaled = kotlin.math.abs(scaled)
    val whole = absScaled / 10L
    val frac = absScaled % 10L
    return "$sign$whole.$frac"
}

@Composable
private fun AssetFilterSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        com.kazemieh.designsystem.component.FintrackLabelMediumText(title)
        content()
    }
}

@Composable
private fun AssetComposition(
    composition: Map<AssetType, Double>,
    hidden: Boolean,
    currency: String,
    showProfit: Boolean,
    profit: Long,
    onToggle: () -> Unit
) {
    if (composition.isEmpty()) return
    val colors = LocalFintrackColors.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AssetCompositionBar(composition, Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().clickable(enabled = !hidden, onClick = onToggle),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FintrackBodyMediumText(stringResource(Res.string.asset_mix))
                if (!hidden) Icon(if (showProfit) DesignIcons.ChevronUp else DesignIcons.ChevronDown,
                    stringResource(Res.string.label_asset_profit_loss_short), tint = colors.accent)
            }
            FintrackBodyMediumText(currency, color = colors.accent)
        }
        if (showProfit && !hidden) {
            FintrackBodyMediumText(
                listOf(stringResource(Res.string.label_asset_profit_loss_short),
                    localizedDigits(profit.toSignedPersianPrice()), currency).joinToString(" "),
                color = if (profit >= 0) FintrackGreen else FintrackRed
            )
        }
    }
}

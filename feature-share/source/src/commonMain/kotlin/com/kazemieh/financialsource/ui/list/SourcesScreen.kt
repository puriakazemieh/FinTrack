package com.kazemieh.financialsource.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Source
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.designsystem.component.surface.ReorderableEntityScaffold
import com.kazemieh.financialsource.ui.add.AddSourceBottomSheet
import com.kazemieh.financialsource.ui.delete.DeleteSourceBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SourcesScreen(
    onBack: () -> Unit,
    onNavigateToTransactions: ((Source) -> Unit)? = null,
    onNavigateToDetail: ((Source) -> Unit)? = null,
    viewModel: SourceViewModel = koinViewModel()
) {
    LaunchedEffect(Unit) { viewModel.onIntent(SourceIntent.LoadAllSource) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var reorderedList by remember(state.sources) { mutableStateOf(state.sources) }

    val visible = reorderedList.filter {
        it.name.contains(state.searchQuery, ignoreCase = true) ||
            it.description?.contains(state.searchQuery, ignoreCase = true) == true
    }
    var managing by remember { mutableStateOf(false) }
    ReorderableEntityScaffold(
        title = stringResource(Res.string.backup_stats_sources),
        onBack = onBack,
        isReorderMode = state.isReorderShow,
        menuIcon = DesignIcons.Ellipsis,
        onManage = { managing = true },
        onStartReorder = { viewModel.onIntent(SourceIntent.OnToggleReorder) },
        onConfirmReorder = {
            val positions = reorderedList.mapIndexed { index, source ->
                source.id!! to index
            }.toMap()
            viewModel.onIntent(SourceIntent.UpdatePositions(positions))
            viewModel.onIntent(SourceIntent.OnToggleReorder)
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EntityList(
                afterSearch = { SourceBalancesHeader(state.balancesByCurrency) },
                addLabel = stringResource(Res.string.label_new_source),
                dockAddButton = true,
                compactActions = true,
                onReorder = { viewModel.onIntent(SourceIntent.OnToggleReorder) },
                title = stringResource(Res.string.backup_stats_sources),
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(SourceIntent.UpdateSearchQuery(it)) },
                showActions = !state.isReorderShow,
                isReorderMode = state.isReorderShow,
                onMove = { from, to ->
                    val moved = visible.toMutableList().apply { add(to, removeAt(from)) }.iterator()
                    val visibleIds = visible.mapTo(mutableSetOf()) { it.id }
                    reorderedList = reorderedList.map { if (it.id in visibleIds) moved.next() else it }
                },
                items = visible.map { source ->
                    EntityItem(
                        id = source.id ?: 0L,
                        name = source.name,
                        sub = if (state.balancesByCurrency.size > 1) sourceCurrency(source.currencyCode).symbol
                            else stringResource(Res.string.label_balance),
                        badge = if (LocalHideBalance.current) "••••••" else localizedDigits(source.balance.toPersianPrice()).withLRM(),
                        color = if (source.balance < 0) MaterialTheme.colorScheme.error else LocalFintrackColors.current.text,
                        symbol = source.walletSymbol(),
                        iconId = source.iconId,
                        colorId = source.colorId,
                        isDefault = source.isDefault,
                        tone = if (source.isDefault) com.kazemieh.designsystem.component.surface.ToolTone.Default
                            else com.kazemieh.designsystem.component.surface.ToolTone.Insights,
                        showBadgeBackground = false
                    )
                },
                onAddClick = { viewModel.onIntent(SourceIntent.OnAddSourceClick) },
                onFilterClick = onNavigateToTransactions?.let { callback ->
                    { item ->
                        state.sources.find { it.id == item.id }?.let { callback(it) }
                    }
                },
                onEditClick = { item ->
                    state.sources.find { it.id == item.id }?.let {
                        viewModel.onIntent(SourceIntent.OnEditClick(it))
                    }
                },
                onSetDefaultClick = { item ->
                    state.sources.find { it.id == item.id }?.let {
                        viewModel.onIntent(SourceIntent.SetDefaultSource(it))
                    }
                },
                onDeleteClick = { item ->
                    state.sources.find { it.id == item.id }?.let {
                        viewModel.onIntent(SourceIntent.OnDeleteClick(it))
                    }
                },
                onItemClick = { item ->
                    state.sources.find { it.id == item.id }?.let {
                        onNavigateToDetail?.invoke(it)
                    }
                }
            )
        }

        if (managing) SourceManageBottomSheet(
            onDismiss = { managing = false },
            onNavigateToTransactions = onNavigateToTransactions
        )

        if (state.isAddShow) {
            AddSourceBottomSheet(
                selectedSource = state.selectedSources,
                onDismiss = { viewModel.onIntent(SourceIntent.ResetFlags) },
                onNavigateToTransactions = onNavigateToTransactions,
                // Management closes the form; only a picker publishes a selected source.
                setSource = { viewModel.onIntent(SourceIntent.ResetFlags) }
            )
        }

        if (state.isDeleteShow && state.selectedSources != null) {
            DeleteSourceBottomSheet(
                source = state.selectedSources!!,
                onDismiss = { viewModel.onIntent(SourceIntent.ResetFlags) },
                deleted = { viewModel.onIntent(SourceIntent.ResetFlags) }
            )
        }
    }
}

@Composable
private fun SourceBalancesHeader(balances: List<SourceCurrencyBalance>) {
    if (balances.isEmpty()) return
    val hidden = LocalHideBalance.current
    LazyRow {
        items(balances, key = { it.currency.code }) { total ->
            Box(if (balances.size == 1) Modifier.fillParentMaxWidth() else Modifier.width(260.dp)) {
                FinancialSummaryCard(
                    title = stringResource(Res.string.record_total),
                    value = if (hidden) "••••••" else total.balance?.let { localizedDigits(it.toPersianPrice()).withLRM() }
                        ?: stringResource(Res.string.source_balance_out_of_range),
                    unit = total.currency.symbol,
                    modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
                    titleIcon = { Icon(DesignIcons.Wallet, null, Modifier.size(20.dp),
                        tint = LocalFintrackColors.current.onBalance) }
                )
            }
        }
    }
}

// Preserve custom cash icons and bank logos. Legacy card records use the generic wallet.
internal fun Source.walletSymbol() = DesignIcons.Wallet.takeIf {
    (type == com.kazemieh.financialsource.ui.add.TypeSource.CREDIT.ordinal && iconId < 1000) || iconId == 1
}

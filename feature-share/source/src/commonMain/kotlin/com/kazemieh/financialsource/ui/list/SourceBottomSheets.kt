package com.kazemieh.financialsource.ui.list

import androidx.compose.foundation.layout.heightIn
import com.kazemieh.designsystem.component.surface.DesignEffects
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Source
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackBodySmallText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.LeadingIconStyle
import com.kazemieh.designsystem.component.bottomsheet.SelectableListBottomSheet
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.ScreenHeader
import com.kazemieh.designsystem.component.model.toItemUi
import com.kazemieh.designsystem.component.model.toSource
import com.kazemieh.financialsource.ui.add.AddSourceBottomSheet
import com.kazemieh.financialsource.ui.delete.DeleteSourceBottomSheet
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.label_default
import fintrack.core.designsystem.generated.resources.add_source
import fintrack.core.designsystem.generated.resources.balance
import fintrack.core.designsystem.generated.resources.cancell_
import fintrack.core.designsystem.generated.resources.currency_toman
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.financial_sources
import fintrack.core.designsystem.generated.resources.source
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceBottomSheetCore(
    keyViewmodel: String,
    isDeleteShow: Boolean,
    isEditShow: Boolean,
    clickable: Boolean,
    onSourceClick: (Source) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Source) -> Unit)? = null,
    showEditButton: Boolean = true,
    excludedSourceIds: Set<Long> = emptySet(),
    requiredCurrencyCode: String? = null,
    selectedId: Long? = null
) {
    val viewModel: SourceViewModel = koinViewModel(key = keyViewmodel)

    LaunchedEffect(Unit) { viewModel.onIntent(SourceIntent.LoadAllSource) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isEditMode by remember { mutableStateOf(isEditShow) }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SourceEffect.AddedSource -> onSourceClick(effect.source)
                SourceEffect.OnDismiss -> onDismiss()
            }
        }
    }

    // Choose the initial sheet anchor from the real list, including the empty case.
    if (!state.loaded) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val largeText = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
    val pickerHeight = when {
        !clickable || isEditMode || state.isReorderShow -> androidx.compose.ui.unit.Dp.Infinity
        largeText -> 528.dp
        state.sources.size > 2 -> 472.dp
        else -> 410.dp
    }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        onDismissRequest = {
            viewModel.onIntent(SourceIntent.ResetFlags)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = { DesignEffects.SheetHandle() }
    ) {
        Box(
            modifier = Modifier
                .heightIn(max = pickerHeight)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ScreenHeader(
                    title = stringResource(if (clickable) Res.string.record_source else Res.string.source),
                    titleMaxLines = 2,
                    trailingContent = {
                        if (state.isReorderShow || !clickable) {
                            IconButton(onClick = { viewModel.onIntent(SourceIntent.OnToggleReorder) }) {
                                Icon(if (state.isReorderShow) DesignIcons.Check else DesignIcons.Settings2,
                                    stringResource(if (state.isReorderShow) Res.string.label_done else Res.string.record_reorder),
                                    tint = LocalFintrackColors.current.accent)
                            }
                        } else if (showEditButton) {
                            var menu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { menu = true }) {
                                    Icon(DesignIcons.Ellipsis, stringResource(Res.string.record_manage),
                                        tint = LocalFintrackColors.current.text2)
                                }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem(text = {
                                        Text(stringResource(if (isEditMode) Res.string.cancell_ else Res.string.edit))
                                    }, onClick = { menu = false; isEditMode = !isEditMode })
                                    DropdownMenuItem(text = { Text(stringResource(Res.string.record_reorder)) },
                                        onClick = { menu = false; viewModel.onIntent(SourceIntent.OnToggleReorder) })
                                }
                            }
                        }
                        IconButton(onClick = {
                            viewModel.onIntent(SourceIntent.ResetFlags)
                            onDismiss()
                        }) {
                            Icon(DesignIcons.X, stringResource(Res.string.a11y_close), tint = LocalFintrackColors.current.text)
                        }
                    }
                )

                val available = state.filteredSources.filter { source ->
                    (source.id == null || source.id !in excludedSourceIds) &&
                        (requiredCurrencyCode == null || source.currencyCode == requiredCurrencyCode)
                }
                EntityList(
                    title = stringResource(Res.string.backup_stats_sources),
                    addLabel = stringResource(Res.string.label_new_source),
                    initialSelectionId = selectedId,
                    dockAddButton = true,
                    onConfirmItem = if (clickable && !isEditMode) { item ->
                        state.filteredSources.find { it.id == item.id }?.let {
                            viewModel.onIntent(SourceIntent.SelectedSource(it))
                        }
                    } else null,
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(SourceIntent.UpdateSearchQuery(it)) },
                    showActions = isEditMode && !state.isReorderShow,
                    isReorderMode = state.isReorderShow,
                    onMove = { from, to ->
                        val moved = available.toMutableList().apply { add(to, removeAt(from)) }.iterator()
                        val ids = available.mapTo(mutableSetOf()) { it.id }
                        val list = state.sources.map { if (it.id in ids) moved.next() else it }
                        val positions = list.mapIndexed { index, source ->
                            source.id!! to index
                        }.toMap()
                        viewModel.onIntent(SourceIntent.UpdatePositions(positions))
                    },
                    items = available
                        .map { source ->
                            EntityItem(
                                id = source.id ?: 0L,
                                name = source.name,
                                sub = when {
                                    com.kazemieh.designsystem.LocalHideBalance.current -> null
                                    clickable && !isEditMode -> stringResource(Res.string.label_balance)
                                    else -> source.formattedBalance + " " + sourceCurrency(source.currencyCode).symbol
                                },
                                symbol = source.walletSymbol(),
                                tone = com.kazemieh.designsystem.component.surface.ToolTone.Default,
                                iconId = source.iconId,
                                colorId = source.colorId,
                                isDefault = !clickable && source.isDefault
                            )
                        },
                    onItemClick = { item ->
                        state.sources.find { it.id == item.id }?.let {
                            viewModel.onIntent(if (isEditMode) SourceIntent.OnEditClick(it) else SourceIntent.SelectedSource(it))
                        }
                    },
                    onAddClick = { viewModel.onIntent(SourceIntent.OnAddSourceClick) },
                    onFilterClick = onNavigateToTransactions?.let { callback ->
                        { item ->
                            state.sources.find { it.id == item.id }?.let { callback(it) }
                            onDismiss()
                        }
                    },
                    onEditClick = { item ->
                        state.sources.find { it.id == item.id }?.let {
                            viewModel.onIntent(SourceIntent.OnEditClick(it))
                        }
                    },
                    onDeleteClick = { item ->
                        state.sources.find { it.id == item.id }?.let {
                            viewModel.onIntent(SourceIntent.OnDeleteClick(it))
                        }
                    },
                    onSetDefaultClick = if (!clickable) { item ->
                        state.sources.find { it.id == item.id }?.let {
                            viewModel.onIntent(SourceIntent.SetDefaultSource(it))
                        }
                    } else null
                )
            }
        }
    }

    if (state.isAddShow) {
        AddSourceBottomSheet(
            selectedSource = state.selectedSources,
            onDismiss = { viewModel.onIntent(SourceIntent.ResetFlags) },
            onNavigateToTransactions = onNavigateToTransactions?.let { navCallback ->
                { source ->
                    navCallback(source)
                    onDismiss()
                }
            },
            setSource = {
                viewModel.onIntent(if (clickable && !isEditMode) SourceIntent.SelectedSource(it) else SourceIntent.ResetFlags)
            }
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

@Composable
fun SourceManageBottomSheet(
    onDismiss: () -> Unit,
    onSourceClick: (Source) -> Unit = {},
    onNavigateToTransactions: ((Source) -> Unit)? = null,
) = SourceBottomSheetCore(
    keyViewmodel = "SourceManageBottomSheet",
    isDeleteShow = true,
    isEditShow = true,
    clickable = false,
    onSourceClick = onSourceClick,
    onDismiss = onDismiss,
    onNavigateToTransactions = onNavigateToTransactions,
    showEditButton = false
)

@Composable
fun SourcePickerBottomSheet(
    onDismiss: () -> Unit,
    onSourceClick: (Source) -> Unit = {},
    onNavigateToTransactions: ((Source) -> Unit)? = null,
    showEditButton: Boolean = true,
    excludedSourceIds: Set<Long> = emptySet(),
    requiredCurrencyCode: String? = null,
    selectedId: Long? = null
) = SourceBottomSheetCore(
    keyViewmodel = "SourcePickerBottomSheet",
    isDeleteShow = false,
    isEditShow = false,
    clickable = true,
    onSourceClick = onSourceClick,
    onDismiss = onDismiss,
    onNavigateToTransactions = onNavigateToTransactions,
    showEditButton = showEditButton,
    excludedSourceIds = excludedSourceIds,
    requiredCurrencyCode = requiredCurrencyCode,
    selectedId = selectedId
)


@Composable
fun SourceSelectionBottomSheet(
    viewModel: SourceViewModel = koinViewModel(key = "SourceSelectionBottomSheet"),
    initialSelectionPairs: Set<Source> = emptySet(),
    isAllSelected: Boolean = true,
    onConfirmPairs: (Set<Source>, isAllSelected: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onIntent(SourceIntent.LoadAllSource)
    }

    val initialSelectionIds =
        if (isAllSelected) state.items else initialSelectionPairs.map { it.toItemUi() }.toSet()

    SelectableListBottomSheet(
        title = stringResource(Res.string.source),
        items = state.items,
        initialSelection = initialSelectionIds,
        query = state.searchQuery,
        onQueryChange = { viewModel.onIntent(SourceIntent.UpdateSearchQuery(it)) },
        onConfirm = { selectedItems, isAll ->
            onConfirmPairs(selectedItems.map { it.toSource() }.toSet(), isAll)
            viewModel.onIntent(SourceIntent.OnDismiss)
        },
        onDismiss = {
            viewModel.onIntent(SourceIntent.OnDismiss)
        }
    )
}


@Composable
fun SourceList(
    viewModel: SourceViewModel = koinViewModel(),
    onAddSourceClick: () -> Unit
) {
    val space = LocalSpacing.current
    LaunchedEffect(true) {
        viewModel.onIntent(SourceIntent.LoadAllSource)
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            FintrackTitleMediumText(
                text = stringResource(Res.string.financial_sources),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(
                onClick = onAddSourceClick
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.add_source),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth()
        ) {

            items(state.sources) { source ->
                Card(
                    modifier = Modifier.padding(horizontal = space.small),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(space.large)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FinTrackLeadingIcon(
                                colorId = source.colorId,
                                iconId = source.iconId,
                                style = LeadingIconStyle.Badge,
                                size = space.extraLarge,
                                iconSize = space.large,
                            )
                            Spacer(Modifier.width(space.medium))
                            FintrackBodyMediumText(text = source.name)
                        }
                        FintrackBodySmallText(
                            text = stringResource(
                                Res.string.balance,
                                source.formattedBalance.toPersianDigits()
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

        }
    }
}



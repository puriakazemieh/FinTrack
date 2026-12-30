package com.kazemieh.financialsource.ui.list

import com.kazemieh.designsystem.component.surface.FilterActions
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.Source
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.financialsource.ui.add.AddSourceBottomSheet
import com.kazemieh.financialsource.ui.delete.DeleteSourceBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SourceFilterSelectionContent(
    viewModel: SourceViewModel = koinViewModel(key = "SourceFilterSelectionContent"),
    selectedSources: Set<Source>,
    isAllSelected: Boolean,
    onSelectionChanged: (Set<Source>, Boolean) -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(SourceIntent.LoadAllSource)
    }

    val surfaceColors = LocalFintrackColors.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterActions(
            all = isAllSelected,
            onToggleAll = {
                val all = state.sources.toSet()
                onSelectionChanged(if (isAllSelected) emptySet() else all, !isAllSelected)
            },
            onAdd = { viewModel.onIntent(SourceIntent.OnAddSourceClick) }
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.sources.forEach { source ->
                val active = !isAllSelected && selectedSources.contains(source)
                Chip(
                    active = active,
                    filledSelection = true,
                    onClick = {
                        val fullSet = state.sources.toSet()
                        val currentSelected = if (isAllSelected) fullSet else selectedSources
                        val newSet = currentSelected.toMutableSet()
                        
                        if (newSet.contains(source)) {
                            newSet.remove(source)
                        } else {
                            newSet.add(source)
                        }
                        
                        val isAllNow = newSet.size == fullSet.size
                        onSelectionChanged(if (isAllNow) emptySet() else newSet, isAllNow)
                    },
                    onLongClick = { viewModel.onIntent(SourceIntent.OnEditClick(source)) }
                ) {
                    FintrackLabelSmallText(
                        text = source.name,
                        color = if (active) surfaceColors.onAction else surfaceColors.text
                    )
                }
            }
        }
    }

    if (state.isAddShow) {
        AddSourceBottomSheet(
            selectedSource = state.selectedSources,
            onDismiss = { viewModel.onIntent(SourceIntent.OnAddSourceClick) },
            setSource = { viewModel.onIntent(SourceIntent.OnAddSourceClick) }
        )
    }

    if (state.isDeleteShow && state.selectedSources != null) {
        DeleteSourceBottomSheet(
            source = state.selectedSources!!,
            onDismiss = { viewModel.onIntent(SourceIntent.OnDeleteClick()) },
            deleted = { viewModel.onIntent(SourceIntent.OnDeleteClick()) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = { content() }
    )
}

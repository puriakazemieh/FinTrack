package com.kazemieh.financialsource.ui.list

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import com.kazemieh.domain.usecase.ObserveMostUsedSourcesUseCase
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

    val observeMostUsed = koinInject<ObserveMostUsedSourcesUseCase>()
    val mostUsed by remember(observeMostUsed) { observeMostUsed() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val available = state.sources.associateBy { it.id }
    val fullSet = state.sources.toSet()
    val currentSelection = if (isAllSelected) fullSet else selectedSources
    val onToggle: (Source) -> Unit = { item ->
        val next = if (item in currentSelection) currentSelection - item else currentSelection + item
        val all = next.size == fullSet.size
        onSelectionChanged(if (all) emptySet() else next, all)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterActions(
            all = isAllSelected,
            onToggleAll = {
                val all = state.sources.toSet()
                onSelectionChanged(if (isAllSelected) emptySet() else all, !isAllSelected)
            },
            onAdd = { viewModel.onIntent(SourceIntent.OnAddSourceClick) }
        )
        RecordQuickChoices(
            items = mostUsed.mapNotNull { available[it.id] },
            name = { it.name },
            selected = { !isAllSelected && it in selectedSources },
            onSelect = onToggle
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
                    onClick = { onToggle(source) },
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

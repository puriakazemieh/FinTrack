package com.kazemieh.tag.ui.list

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import com.kazemieh.domain.usecase.ObserveMostUsedTagsUseCase
import com.kazemieh.designsystem.component.surface.FilterActions
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.Tag
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.tag.ui.add.AddTagBottomSheet
import com.kazemieh.tag.ui.delete.DeleteTagBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TagFilterSelectionContent(
    viewModel: TagViewModel = koinViewModel(key = "TagFilterSelectionContent"),
    selectedTags: Set<Tag>,
    isAllSelected: Boolean,
    onSelectionChanged: (Set<Tag>, Boolean) -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(TagIntent.GetAllTag)
    }
    val surfaceColors = LocalFintrackColors.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    val observeMostUsed = koinInject<ObserveMostUsedTagsUseCase>()
    val mostUsed by remember(observeMostUsed) { observeMostUsed() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val available = state.tags.associateBy { it.id }
    val fullSet = state.tags.toSet()
    val currentSelection = if (isAllSelected) fullSet else selectedTags
    val onToggle: (Tag) -> Unit = { item ->
        val next = if (item in currentSelection) currentSelection - item else currentSelection + item
        val all = next.size == fullSet.size
        onSelectionChanged(if (all) emptySet() else next, all)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterActions(
            all = isAllSelected,
            onToggleAll = {
                val all = state.tags.toSet()
                onSelectionChanged(if (isAllSelected) emptySet() else all, !isAllSelected)
            },
            onAdd = { viewModel.onIntent(TagIntent.ShowAddTag) }
        )
        RecordQuickChoices(
            items = mostUsed.mapNotNull { available[it.id] },
            name = { it.name },
            selected = { !isAllSelected && it in selectedTags },
            onSelect = onToggle
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.tags.forEach { tag ->
                val active = !isAllSelected && selectedTags.contains(tag)
                Chip(
                    active = active,
                    filledSelection = true,
                    onClick = { onToggle(tag) },
                    onLongClick = { viewModel.onIntent(TagIntent.OnEditClick(tag)) }
                ) {
                    FintrackLabelSmallText(
                        text = tag.name,
                        color = if (active) surfaceColors.onAction else surfaceColors.text
                    )
                }
            }
        }
    }

    if (state.showAddTag) {
        AddTagBottomSheet(
            selectedTag = state.selectedTag,
            onDismiss = { viewModel.onIntent(TagIntent.ShowAddTag) },
            setTag = { viewModel.onIntent(TagIntent.SetSelectedTag(it)) }
        )
    }

    if (state.isDeleteShow && state.selectedTag != null) {
        DeleteTagBottomSheet(
            tag = state.selectedTag!!,
            onDismiss = { viewModel.onIntent(TagIntent.OnDeleteClick()) },
            deleted = { viewModel.onIntent(TagIntent.OnDeleteClick()) }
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

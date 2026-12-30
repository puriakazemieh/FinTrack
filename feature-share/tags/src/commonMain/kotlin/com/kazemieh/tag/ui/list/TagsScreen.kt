package com.kazemieh.tag.ui.list

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.surface.activityCurrencyCode
import com.kazemieh.designsystem.component.surface.currentActivityWindow
import fintrack.core.designsystem.generated.resources.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Tag
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.ReorderableEntityScaffold
import com.kazemieh.tag.ui.add.AddTagBottomSheet
import com.kazemieh.tag.ui.delete.DeleteTagBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TagsScreen(
    onBack: () -> Unit,
    onNavigateToTransactions: ((Tag) -> Unit)? = null,
    onNavigateToDetail: ((Tag) -> Unit)? = null,
    viewModel: TagViewModel = koinViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(TagIntent.GetAllTag)
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    var reorderedList by remember(state.tags) { mutableStateOf(state.tags) }

    val currency = activityCurrencyCode()
    val hidden = LocalHideBalance.current
    val window = currentActivityWindow()
    LaunchedEffect(viewModel, currency, window) {
        viewModel.onIntent(TagIntent.ObserveActivity(currency, window))
    }
    val incoming = stringResource(Res.string.label_income) + " " + stringResource(Res.string.this_month)
    val outgoing = stringResource(Res.string.label_expense) + " " + stringResource(Res.string.this_month)

    ReorderableEntityScaffold(
        title = stringResource(Res.string.tags),
        onBack = onBack,
        isReorderMode = state.isReorderShow,
        onStartReorder = { viewModel.onIntent(TagIntent.OnToggleReorder) },
        onConfirmReorder = {
            val positions = reorderedList.mapIndexed { index, tag ->
                tag.id!! to index
            }.toMap()
            viewModel.onIntent(TagIntent.UpdatePositions(positions))
            viewModel.onIntent(TagIntent.OnToggleReorder)
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EntityList(
                addLabel = stringResource(Res.string.title_new_tag),
                dockAddButton = true,
                onReorder = { viewModel.onIntent(TagIntent.OnToggleReorder) },
                title = stringResource(Res.string.tags),
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(TagIntent.UpdateSearchQuery(it)) },
                onAddClick = { viewModel.onIntent(TagIntent.ShowAddTag) },
                showActions = !state.isReorderShow,
                isReorderMode = state.isReorderShow,
                onMove = { from, to ->
                    reorderedList = reorderedList.toMutableList().apply {
                        add(to, removeAt(from))
                    }
                },
                onFilterClick = onNavigateToTransactions?.let { callback ->
                    { item ->
                        state.tags.find { it.id == item.id }?.let { callback(it) }
                    }
                },
                items = reorderedList.filter {
                    it.name.contains(state.searchQuery, ignoreCase = true) ||
                            it.description?.contains(state.searchQuery, ignoreCase = true) == true
                }.map {
                    val total = state.activity[it.id]
                    EntityItem(
                        id = it.id ?: 0,
                        name = it.name,
                        sub = total?.let { row -> if (row.incoming) incoming else outgoing } ?: it.description,
                        badge = total?.let { row -> if (hidden) "••••••" else row.amount?.toPersianPrice() ?: "—" },
                        tone = com.kazemieh.designsystem.component.surface.ToolTone.Insights,
                        showBadgeBackground = false,
                        iconId = it.iconId,
                        colorId = it.colorId
                    )
                },
                onEditClick = { item ->
                    state.tags.find { it.id == item.id }?.let {
                        viewModel.onIntent(TagIntent.OnEditClick(it))
                    }
                },
                onDeleteClick = { item ->
                    state.tags.find { it.id == item.id }?.let {
                        viewModel.onIntent(TagIntent.OnDeleteClick(it))
                    }
                },
                onItemClick = { item ->
                    state.tags.find { it.id == item.id }?.let {
                        onNavigateToDetail?.invoke(it)
                    }
                }
            )
        }

        if (state.showAddTag) {
            AddTagBottomSheet(
                selectedTag = state.selectedTag,
                onDismiss = { viewModel.onIntent(TagIntent.ResetFlags) },
                onNavigateToTransactions = onNavigateToTransactions,
                setTag = { viewModel.onIntent(TagIntent.SetSelectedTag(it)) }
            )
        }

        if (state.isDeleteShow && state.selectedTag != null) {
            DeleteTagBottomSheet(
                tag = state.selectedTag!!,
                onDismiss = { viewModel.onIntent(TagIntent.ResetFlags) },
                deleted = { viewModel.onIntent(TagIntent.ResetFlags) }
            )
        }
    }
}

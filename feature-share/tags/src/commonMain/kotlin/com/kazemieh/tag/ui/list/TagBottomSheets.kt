package com.kazemieh.tag.ui.list

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.kazemieh.designsystem.component.surface.DesignEffects
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Tag
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackText2
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.bottomsheet.SelectableFlowRowBottomSheet
import com.kazemieh.designsystem.component.bottomsheet.SelectableListBottomSheet
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.ScreenHeader
import com.kazemieh.designsystem.component.surface.currentActivityWindow
import com.kazemieh.designsystem.component.surface.activityMonthLabel
import com.kazemieh.designsystem.component.model.toItemUi
import com.kazemieh.designsystem.component.model.toTag
import com.kazemieh.tag.ui.add.AddTagBottomSheet
import com.kazemieh.tag.ui.delete.DeleteTagBottomSheet
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.cancell_
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.tags
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TagPickerBottomSheet(
    viewModel: TagViewModel = koinViewModel(key = "TagPickerBottomSheet"),
    selectedTags: Set<Tag>?,
    onSubmitClick: (Set<Tag>?) -> Unit,
    onDismiss: () -> Unit,
    isEditShow: Boolean = false,
    showEditButton: Boolean = true
) {
    LaunchedEffect(Unit) { viewModel.onIntent(TagIntent.GetAllTag) }

    LaunchedEffect(selectedTags) { viewModel.onIntent(TagIntent.SetAllSelectedTags(selectedTags)) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val month = activityMonthLabel(currentActivityWindow().first)
    val initialSelection = state.items.filter { item -> selectedTags?.any { it.id == item.id } == true }.toSet()

    SelectableFlowRowBottomSheet(
        title = stringResource(Res.string.record_tag),
        addLabel = stringResource(Res.string.title_new_tag),
        tagSubtitle = stringResource(Res.string.expense_widget) + " " + month,
        searchTitle = stringResource(Res.string.tags),
        items = state.items,
        initialSelection = initialSelection,
        onConfirm = { selection ->
            val ids = selection.mapTo(mutableSetOf()) { it.id }
            onSubmitClick(state.tags.filterTo(linkedSetOf()) { it.id in ids })
        },
        onAddClick = { viewModel.onIntent(TagIntent.ShowAddTag) },
        onDismiss = onDismiss,
        isEditShow = isEditShow,
        showEditButton = showEditButton,
        onEditClick = { item ->
            state.tags.find { it.id == item.id }?.let {
                viewModel.onIntent(TagIntent.OnEditClick(it))
            }
        },
        onDeleteClick = { item ->
            state.tags.find { it.id == item.id }?.let {
                viewModel.onIntent(TagIntent.OnDeleteClick(it))
            }
        }
    )

    if (state.showAddTag) {
        AddTagBottomSheet(
            selectedTag = state.selectedTag,
            onDismiss = { viewModel.onIntent(TagIntent.ResetFlags) },
            onNavigateToTransactions = null,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagPickerSingleBottomSheet(
    viewModel: TagViewModel = koinViewModel(key = "TagPickerSingleBottomSheet"),
    onTagClick: (Tag) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Tag) -> Unit)? = null,
    isEditShow: Boolean = false,
    showEditButton: Boolean = true
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(TagIntent.GetAllTag)
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    var isEditMode by remember { mutableStateOf(isEditShow) }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is TagEffect.OnTagSelected -> onTagClick(effect.tag)
                TagEffect.OnDismiss -> onDismiss()
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        onDismissRequest = {
            viewModel.onIntent(TagIntent.ResetFlags)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = { DesignEffects.SheetHandle() }
    ) {
        Box(
            modifier = Modifier
                .heightIn(max = 472.dp)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ScreenHeader(
                    title = stringResource(if (isEditShow) Res.string.tags else Res.string.record_tag),
                    onClose = {
                        viewModel.onIntent(TagIntent.ResetFlags)
                        onDismiss()
                    },
                    trailingContent = {
                            IconButton(onClick = { viewModel.onIntent(TagIntent.OnToggleReorder) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = null,
                                    tint = if (state.isReorderShow) FintrackGreen else LocalFintrackColors.current.text2
                                )
                            }
                            if (showEditButton) {
                                TextButton(onClick = { isEditMode = !isEditMode }) {
                                    FintrackLabelMediumText(
                                        text = if (isEditMode) stringResource(Res.string.cancell_) else stringResource(Res.string.edit)
                                    )
                                }
                            }
                    }
                )

                EntityList(
                    addLabel = stringResource(Res.string.title_new_tag),
                    dockAddButton = true,
                    onConfirmItem = if (!isEditMode) { item ->
                        state.tags.find { it.id == item.id }?.let(onTagClick)
                    } else null,
                    title = stringResource(Res.string.tags),
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(TagIntent.UpdateSearchQuery(it)) },
                    onAddClick = { viewModel.onIntent(TagIntent.ShowAddTag) },
                    showActions = isEditMode && !state.isReorderShow,
                    isReorderMode = state.isReorderShow,
                    onMove = { from, to ->
                        val visible = state.filteredTags.toMutableList()
                        visible.add(to, visible.removeAt(from))
                        val ids = visible.mapTo(mutableSetOf()) { it.id }
                        val ordered = visible.iterator()
                        val positions = state.tags.mapIndexed { index, tag ->
                            val row = if (tag.id in ids) ordered.next() else tag
                            requireNotNull(row.id) to index
                        }.toMap()
                        viewModel.onIntent(TagIntent.UpdatePositions(positions))
                    },
                    onFilterClick = onNavigateToTransactions?.let { callback ->
                        { item ->
                            state.tags.find { it.id == item.id }?.let { callback(it) }
                            onDismiss()
                        }
                    },
                    items = state.filteredTags.map {
                        EntityItem(
                            id = it.id ?: 0,
                            name = it.name,
                            sub = it.description,
                            symbol = com.kazemieh.designsystem.DesignIcons.Tag,
                            tone = com.kazemieh.designsystem.component.surface.ToolTone.Default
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
                            if (isEditMode) viewModel.onIntent(TagIntent.OnEditClick(it)) else onTagClick(it)
                        }
                    }
                )
            }
        }
    }

    if (state.showAddTag) {
        AddTagBottomSheet(
            selectedTag = state.selectedTag,
            onDismiss = { viewModel.onIntent(TagIntent.ResetFlags) },
            onNavigateToTransactions = onNavigateToTransactions?.let { navCallback ->
                { tag ->
                    navCallback(tag)
                    onDismiss()
                }
            },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagManageBottomSheet(
    keyViewmodel: String = "TagManageBottomSheet",
    viewModel: TagViewModel = koinViewModel(key = keyViewmodel),
    isDeleteShow: Boolean = true,
    isEditShow: Boolean = true,
    clickable: Boolean = false,
    onTagClick: (Tag) -> Unit = {},
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Tag) -> Unit)? = null
) = TagPickerSingleBottomSheet(
    viewModel = viewModel,
    onTagClick = onTagClick,
    onDismiss = onDismiss,
    onNavigateToTransactions = onNavigateToTransactions,
    isEditShow = isEditShow,
    showEditButton = false
)

@Composable
fun TagSelectionBottomSheet(
    viewModel: TagViewModel = koinViewModel(key = "TagSelectionBottomSheet"),
    initialSelectionPairs: Set<Tag> = emptySet(),
    isAllSelected: Boolean = true,
    onConfirmPairs: (Set<Tag>, isAllSelected: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()


    LaunchedEffect(Unit) { viewModel.onIntent(TagIntent.GetAllTag) }

    val initialSelectionIds =
        if (isAllSelected) state.items else initialSelectionPairs.map { it.toItemUi() }.toSet()

    SelectableListBottomSheet(
        title = stringResource(Res.string.tags),
        items = state.items,
        initialSelection = initialSelectionIds,
        query = state.searchQuery,
        onQueryChange = { viewModel.onIntent(TagIntent.UpdateSearchQuery(it)) },
        onConfirm = { selectedItems, isAll ->
            onConfirmPairs(selectedItems.map { it.toTag() }.toSet(), isAll)
            viewModel.onIntent(TagIntent.OnDismiss)
        },
        onDismiss = {
            viewModel.onIntent(TagIntent.OnDismiss)
        }
    )
}

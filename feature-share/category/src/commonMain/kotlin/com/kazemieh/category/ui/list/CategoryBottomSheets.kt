package com.kazemieh.category.ui.list

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.category.ui.add.AddCategoryBottomSheet
import com.kazemieh.category.ui.delete.DeleteCategoryBottomSheet
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.bottomsheet.SelectableListBottomSheet
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.ScreenHeader
import com.kazemieh.designsystem.component.model.toCategory
import com.kazemieh.designsystem.component.model.toItemUi
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_default
import fintrack.core.designsystem.generated.resources.cancell_
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.label_expense
import fintrack.core.designsystem.generated.resources.label_income
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerBottomSheet(
    viewModel: CategoryViewModel = koinViewModel(key = "CategoryPickerBottomSheet"),
    transactionType: TransactionType,
    onCategoryClick: (Category) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Category) -> Unit)? = null,
    showEditButton: Boolean = true,
    excludedCategoryIds: Set<Long> = emptySet()
) {
    LaunchedEffect(transactionType) {
        viewModel.onIntent(
            CategoryIntent.LoadCategoryByType(
                transactionType,
                isHierarchical = true
            )
        )
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    var isEditMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is CategoryEffect.AddedCategory -> {
                    onCategoryClick(effect.category)
                }

                CategoryEffect.OnDismiss -> onDismiss()
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val surfaceColors = LocalFintrackColors.current

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = {
            viewModel.onIntent(CategoryIntent.ResetFlags)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ScreenHeader(
                    title = stringResource(Res.string.category),
                    onClose = {
                        viewModel.onIntent(CategoryIntent.ResetFlags)
                        onDismiss()
                    },
                    trailingContent = {
                        if (showEditButton) {
                            Row {
                                IconButton(onClick = { viewModel.onIntent(CategoryIntent.OnToggleReorder) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = null,
                                        tint = if (state.isReorderShow) FintrackGreen else LocalFintrackColors.current.text2
                                    )
                                }
                                TextButton(onClick = { isEditMode = !isEditMode }) {
                                    FintrackLabelMediumText(
                                        text = if (isEditMode) stringResource(Res.string.cancell_)
                                        else stringResource(Res.string.edit)
                                    )
                                }
                            }
                        }
                    }
                )

                val entityItems =
                    remember(state.categories, state.expandedCategoryIds, state.allCategories, excludedCategoryIds) {
                        state.categories
                            .filter { it.id == null || (it.id !in excludedCategoryIds && it.parentId !in excludedCategoryIds) }
                            .map {
                                val hasChildren =
                                    state.allCategories.any { child -> child.parentId == it.id && child.id !in excludedCategoryIds }
                                val isExpanded = state.expandedCategoryIds.contains(it.id)
                                EntityItem(
                                    id = it.id ?: 0,
                                    name = it.name,
                                    iconId = it.iconId,
                                    colorId = it.colorId,
                                    parentId = it.parentId,
                                    badge = if (hasChildren && it.parentId == null) (if (isExpanded) "−" else "+") else null,
                                    isDefault = false
                                )
                            }
                    }

                EntityList(
                    title = stringResource(Res.string.category),
                    query = state.query,
                    onQueryChange = { viewModel.onIntent(CategoryIntent.SetQuery(it)) },
                    onAddClick = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) },
                    items = entityItems,
                    showActions = isEditMode && !state.isReorderShow,
                    isReorderMode = state.isReorderShow,
                    indentSubCategories = true,
                    onFilterClick = onNavigateToTransactions?.let { callback ->
                        { item ->
                            state.categories.find { it.id == item.id }?.let { callback(it) }
                            onDismiss()
                        }
                    },
                    onEditClick = { viewModel.onIntent(CategoryIntent.OnEditClick(state.categories.find { c -> c.id == it.id })) },
                    onSetDefaultClick = { item ->
                        state.categories.find { c -> c.id == item.id }?.let { category ->
                            viewModel.onIntent(CategoryIntent.SetDefaultCategory(category))
                        }
                    },
                    onDeleteClick = { viewModel.onIntent(CategoryIntent.OnDeleteClick(state.categories.find { c -> c.id == it.id })) },
                    onExpandClick = { item ->
                        viewModel.onIntent(CategoryIntent.ToggleExpand(item.id))
                    },
                    onItemClick = { item ->
                        val category = state.categories.find { it.id == item.id }
                        val hasChildren = state.allCategories.any { it.parentId == item.id }
                        if (hasChildren && category?.parentId == null) {
                            viewModel.onIntent(CategoryIntent.ToggleExpand(item.id))
                        } else if (category != null) {
                            onCategoryClick(category)
                        }
                    }
                )
            }
        }
    }

    if (state.isAddShow) {
        AddCategoryBottomSheet(
            transactionType = transactionType,
            selectedCategory = state.selectedCategory,
            onDismiss = { viewModel.onIntent(CategoryIntent.ResetFlags) },
            onNavigateToTransactions = onNavigateToTransactions,
            setCategory = {
                viewModel.onIntent(CategoryIntent.SelectedCategory(it))
            }
        )
    }

    if (state.isDeleteShow && state.selectedCategory != null) {
        DeleteCategoryBottomSheet(
            category = state.selectedCategory!!,
            onDismiss = { viewModel.onIntent(CategoryIntent.ResetFlags) },
            deleted = { viewModel.onIntent(CategoryIntent.ResetFlags) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManageBottomSheet(
    viewModel: CategoryViewModel = koinViewModel(key = "CategoryManageBottomSheet"),
    onDismiss: () -> Unit,
    onNavigateToTransactions: ((Category) -> Unit)? = null
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(
            CategoryIntent.LoadCategoryByType(
                TransactionType.INCOME,
                isHierarchical = true
            )
        )
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    var isEditMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                CategoryEffect.OnDismiss -> onDismiss()
                else -> {}
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val surfaceColors = LocalFintrackColors.current

    ModalBottomSheet(
        scrimColor = androidx.compose.ui.graphics.Color.Transparent,
        onDismissRequest = { viewModel.onIntent(CategoryIntent.OnDismiss) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ScreenHeader(
                    title = stringResource(Res.string.category),
                    onClose = { viewModel.onIntent(CategoryIntent.OnDismiss) },
                    trailingContent = {
                        IconButton(onClick = { viewModel.onIntent(CategoryIntent.OnToggleReorder) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = if (state.isReorderShow) FintrackGreen else LocalFintrackColors.current.text2
                            )
                        }
                    }
                )

                TypeSwitcher(
                    selectedType = state.type,
                    onTypeSelected = {
                        viewModel.onIntent(
                            CategoryIntent.LoadCategoryByType(
                                it,
                                isHierarchical = true
                            )
                        )
                    }
                )

                val entityItems =
                    remember(state.categories, state.expandedCategoryIds, state.allCategories) {
                        state.categories.map {
                            val hasChildren =
                                state.allCategories.any { child -> child.parentId == it.id }
                            val isExpanded = state.expandedCategoryIds.contains(it.id)
                            EntityItem(
                                id = it.id ?: 0,
                                name = it.name,
                                iconId = it.iconId,
                                colorId = it.colorId,
                                parentId = it.parentId,
                                badge = if (hasChildren && it.parentId == null) (if (isExpanded) "−" else "+") else null,
                                isDefault = it.isDefault
                            )
                        }
                    }

                EntityList(
                    title = stringResource(Res.string.category),
                    query = state.query,
                    onQueryChange = { viewModel.onIntent(CategoryIntent.SetQuery(it)) },
                    onAddClick = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) },
                    items = entityItems,
                    showActions = !state.isReorderShow,
                    isReorderMode = state.isReorderShow,
                    indentSubCategories = true,
                    onMove = { from, to ->
                        val list = state.categories.toMutableList()
                        list.add(to, list.removeAt(from))
                        val positions = list.mapIndexed { index, category ->
                            category.id!! to index
                        }.toMap()
                        viewModel.onIntent(CategoryIntent.UpdatePositions(positions))
                    },
                    onFilterClick = onNavigateToTransactions?.let { callback ->
                        { item ->
                            state.categories.find { it.id == item.id }?.let { callback(it) }
                            onDismiss()
                        }
                    },
                    onEditClick = { viewModel.onIntent(CategoryIntent.OnEditClick(state.categories.find { c -> c.id == it.id })) },
                    onSetDefaultClick = { item ->
                        state.categories.find { c -> c.id == item.id }?.let { category ->
                            viewModel.onIntent(CategoryIntent.SetDefaultCategory(category))
                        }
                    },
                    onDeleteClick = { viewModel.onIntent(CategoryIntent.OnDeleteClick(state.categories.find { c -> c.id == it.id })) },
                    onExpandClick = { item ->
                        viewModel.onIntent(CategoryIntent.ToggleExpand(item.id))
                    },
                    onItemClick = { item ->
                        val category = state.categories.find { it.id == item.id }
                        val hasChildren = state.allCategories.any { it.parentId == item.id }
                        if (hasChildren && category?.parentId == null) {
                            viewModel.onIntent(CategoryIntent.ToggleExpand(item.id))
                        } else if (category != null) {
                            viewModel.onIntent(CategoryIntent.SelectedCategory(category))
                        }
                    }
                )
            }
        }
    }

    if (state.isAddShow) {
        AddCategoryBottomSheet(
            transactionType = if (state.type == TransactionType.ALL) TransactionType.EXPENSE else state.type,
            selectedCategory = state.selectedCategory,
            onDismiss = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) },
            onNavigateToTransactions = onNavigateToTransactions?.let { navCallback ->
                { category ->
                    navCallback(category)
                    onDismiss()
                }
            },
            setCategory = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) }
        )
    }

    if (state.isDeleteShow && state.selectedCategory != null) {
        DeleteCategoryBottomSheet(
            category = state.selectedCategory!!,
            onDismiss = { viewModel.onIntent(CategoryIntent.OnDeleteClick()) },
            deleted = { viewModel.onIntent(CategoryIntent.OnDeleteClick()) },
        )
    }
}

@Composable
fun TypeSwitcher(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit
) {
    val types = listOf(
        TransactionType.EXPENSE to stringResource(Res.string.label_expense),
        TransactionType.INCOME to stringResource(Res.string.label_income)
    )

    FintrackCard(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        padding = 4.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            types.forEach { (type, label) ->
                val active =
                    if (selectedType == TransactionType.ALL) type == TransactionType.EXPENSE else type == selectedType
                val color = if (type == TransactionType.INCOME) FintrackGreen else FintrackRed

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .then(
                            if (active) Modifier.border(
                                1.dp,
                                color,
                                CircleShape
                            )
                            else Modifier
                        )
                        .clickable { onTypeSelected(type) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FintrackLabelMediumText(
                        text = label,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) color else LocalFintrackColors.current.text3
                    )
                }
            }
        }
    }
}


@Composable
fun CategorySelectionBottomSheet(
    viewModel: CategoryViewModel = koinViewModel(key = "CategorySelectionBottomSheet"),
    initialSelectionPairs: Set<Category> = emptySet(),
    isAllSelected: Boolean = true,
    onConfirmPairs: (Set<Category>, isAllSelected: Boolean) -> Unit,
    selectedTransactionType: TransactionType,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()


    LaunchedEffect(selectedTransactionType) {
        viewModel.onIntent(CategoryIntent.LoadCategoryByType(selectedTransactionType))
    }

    val initialSelectionIds =
        if (isAllSelected) state.items else initialSelectionPairs.map { it.toItemUi() }.toSet()

    SelectableListBottomSheet(
        title = stringResource(Res.string.category),
        items = state.items,
        initialSelection = initialSelectionIds,
        query = state.query,
        onQueryChange = { viewModel.onIntent(CategoryIntent.SetQuery(it)) },
        onConfirm = { selectedItems, isAll ->
            onConfirmPairs(selectedItems.map { it.toCategory() }.toSet(), isAll)
            viewModel.onIntent(CategoryIntent.OnDismiss)
        },
        onDismiss = {
            viewModel.onIntent(CategoryIntent.OnDismiss)
        }
    )
}



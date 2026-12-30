package com.kazemieh.category.ui.list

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
import com.kazemieh.category.ui.add.AddCategoryBottomSheet
import com.kazemieh.category.ui.delete.DeleteCategoryBottomSheet
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.ReorderableEntityScaffold
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.category
import fintrack.core.designsystem.generated.resources.entity_categories
import fintrack.core.designsystem.generated.resources.entity_new_category
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    onNavigateToTransactions: ((com.kazemieh.common.model.Category) -> Unit)? = null,
    onNavigateToDetail: ((com.kazemieh.common.model.Category) -> Unit)? = null,
    viewModel: CategoryViewModel = koinViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(
            CategoryIntent.LoadCategoryByType(
                TransactionType.EXPENSE,
                isHierarchical = true
            )
        )
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    var reorderedList by remember(state.categories) { mutableStateOf(state.categories) }

    val currency = activityCurrencyCode()
    val hidden = LocalHideBalance.current
    val window = currentActivityWindow()
    LaunchedEffect(viewModel, currency, window) {
        viewModel.onIntent(CategoryIntent.ObserveActivity(currency, window))
    }
    val incoming = stringResource(Res.string.label_income) + " " + stringResource(Res.string.this_month)
    val outgoing = stringResource(Res.string.label_expense) + " " + stringResource(Res.string.this_month)

    ReorderableEntityScaffold(
        title = stringResource(Res.string.entity_categories),
        onBack = onBack,
        isReorderMode = state.isReorderShow,
        onStartReorder = { viewModel.onIntent(CategoryIntent.OnToggleReorder) },
        onConfirmReorder = {
            val positions = reorderedList.mapIndexed { index, category ->
                category.id!! to index
            }.toMap()
            viewModel.onIntent(CategoryIntent.UpdatePositions(positions))
            viewModel.onIntent(CategoryIntent.OnToggleReorder)
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val entityItems =
                remember(reorderedList, state.expandedCategoryIds, state.allCategories, state.activity, hidden, incoming, outgoing) {
                    reorderedList.map {
                        val hasChildren =
                            state.allCategories.any { child -> child.parentId == it.id }
                        val isExpanded = state.expandedCategoryIds.contains(it.id)
                        val total = state.activity[it.id]
                        EntityItem(
                            id = it.id ?: 0,
                            name = it.name,
                            sub = total?.let { row -> if (row.incoming) incoming else outgoing },
                            badge = total?.let { row -> if (hidden) "••••••" else row.amount?.toPersianPrice() ?: "—" },
                            tone = com.kazemieh.designsystem.component.surface.ToolTone.Debt,
                            showBadgeBackground = false,
                            iconId = it.iconId,
                            colorId = it.colorId,
                            parentId = it.parentId,
                            isExpandable = hasChildren && it.parentId == null,
                            isExpanded = isExpanded,
                            isDefault = it.isDefault
                        )
                    }
                }

            EntityList(
                afterSearch = {
                    TypeSwitcher(selectedType = state.type) {
                        viewModel.onIntent(CategoryIntent.LoadCategoryByType(it, isHierarchical = true))
                    }
                },
                addLabel = stringResource(Res.string.entity_new_category),
                dockAddButton = true,
                onReorder = { viewModel.onIntent(CategoryIntent.OnToggleReorder) },
                title = stringResource(Res.string.entity_categories),
                query = state.query,
                onQueryChange = { viewModel.onIntent(CategoryIntent.SetQuery(it)) },
                onAddClick = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) },
                items = entityItems,
                showActions = !state.isReorderShow,
                isReorderMode = state.isReorderShow,
                indentSubCategories = true,
                onMove = { from, to ->
                    reorderedList = reorderedList.toMutableList().apply {
                        add(to, removeAt(from))
                    }
                },
                onFilterClick = onNavigateToTransactions?.let { callback ->
                    { item ->
                        state.categories.find { it.id == item.id }?.let { callback(it) }
                    }
                },
                onEditClick = { viewModel.onIntent(CategoryIntent.OnEditClick(state.categories.find { c -> c.id == it.id })) },
                onDeleteClick = { viewModel.onIntent(CategoryIntent.OnDeleteClick(state.categories.find { c -> c.id == it.id })) },
                onSetDefaultClick = { item ->
                    state.categories.find { c -> c.id == item.id }?.let {
                        viewModel.onIntent(CategoryIntent.SetDefaultCategory(it))
                    }
                },
                onExpandClick = { item ->
                    viewModel.onIntent(CategoryIntent.ToggleExpand(item.id))
                },
                onItemClick = { item ->
                    state.categories.find { it.id == item.id }?.let { category ->
                        onNavigateToDetail?.invoke(category)
                    }
                }
            )
        }

        if (state.isAddShow) {
            AddCategoryBottomSheet(
                transactionType = if (state.type == TransactionType.ALL) TransactionType.EXPENSE else state.type,
                selectedCategory = state.selectedCategory,
                onDismiss = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) },
                onNavigateToTransactions = onNavigateToTransactions,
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
}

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
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.designsystem.component.surface.activityMonthLabel
import com.kazemieh.designsystem.component.localizedDigits
import fintrack.core.designsystem.generated.resources.expense_widget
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
    var managing by remember { mutableStateOf(false) }
    val month = activityMonthLabel(window.first)
    val incoming = stringResource(Res.string.label_income) + " " + month
    val outgoing = stringResource(Res.string.expense_widget) + " " + month

    ReorderableEntityScaffold(
        title = stringResource(Res.string.entity_categories),
        onBack = onBack,
        isReorderMode = state.isReorderShow,
        menuIcon = DesignIcons.Ellipsis,
        onManage = { managing = true },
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
            val parents = remember(state.allCategories) { state.allCategories.mapNotNull { it.parentId }.toSet() }
            val entityItems = reorderedList.mapIndexed { index, category ->
                val total = state.activity[category.id]
                EntityItem(
                    id = category.id ?: 0,
                    name = category.name,
                    sub = if (state.type == TransactionType.INCOME) incoming else outgoing,
                    badge = when {
                        hidden -> "••••••"
                        total == null -> localizedDigits("0")
                        else -> total.amount?.let { localizedDigits(it.toPersianPrice()) } ?: "—"
                    },
                    tone = if (index % 2 == 0) ToolTone.Default else ToolTone.Insights,
                    showBadgeBackground = false,
                    iconId = category.iconId,
                    colorId = category.colorId,
                    parentId = category.parentId,
                    isExpandable = category.id in parents && category.parentId == null,
                    isExpanded = category.id in state.expandedCategoryIds,
                    isDefault = category.isDefault
                )
            }

            EntityList(
                afterSearch = {
                    TypeSwitcher(selectedType = state.type) {
                        viewModel.onIntent(CategoryIntent.LoadCategoryByType(it, isHierarchical = true))
                    }
                },
                addLabel = stringResource(Res.string.entity_new_category),
                dockAddButton = true,
                compactActions = true,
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

        if (managing) CategoryManageBottomSheet(
            initialType = state.type,
            onDismiss = { managing = false },
            onNavigateToTransactions = onNavigateToTransactions
        )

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

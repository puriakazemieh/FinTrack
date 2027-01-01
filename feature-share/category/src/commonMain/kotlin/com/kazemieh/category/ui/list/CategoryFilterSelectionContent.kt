package com.kazemieh.category.ui.list

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import com.kazemieh.domain.usecase.ObserveMostUsedCategoriesUseCase
import com.kazemieh.designsystem.component.surface.FilterActions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.category.ui.add.AddCategoryBottomSheet
import com.kazemieh.category.ui.delete.DeleteCategoryBottomSheet
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.Chip
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.all
import fintrack.core.designsystem.generated.resources.type_expense
import fintrack.core.designsystem.generated.resources.type_income
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CategoryFilterSelectionContent(
    viewModel: CategoryViewModel = koinViewModel(key = "CategoryFilterSelectionContent"),
    selectedCategories: Set<Category>,
    selectedTransactionType: TransactionType,
    isAllSelected: Boolean,
    onSelectionChanged: (Set<Category>, Boolean) -> Unit
) {
    if (selectedTransactionType == TransactionType.TRANSFER) return

    val surfaceColors = LocalFintrackColors.current

    LaunchedEffect(Unit) {
        viewModel.onIntent(CategoryIntent.LoadCategoryByType(TransactionType.ALL))
    }

    val state by viewModel.state.collectAsStateWithLifecycle()

    val showIncome =
        selectedTransactionType == TransactionType.ALL || selectedTransactionType == TransactionType.INCOME
    val showExpense =
        selectedTransactionType == TransactionType.ALL || selectedTransactionType == TransactionType.EXPENSE

    val incomeCategories =
        if (showIncome) state.categories.filter { it.type == TransactionType.INCOME } else emptyList()
    val expenseCategories =
        if (showExpense) state.categories.filter { it.type == TransactionType.EXPENSE } else emptyList()

    val observeMostUsed = koinInject<ObserveMostUsedCategoriesUseCase>()
    val categoryType = selectedTransactionType.takeUnless { it == TransactionType.ALL }
    val mostUsed by remember(observeMostUsed, categoryType) { observeMostUsed(categoryType) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val available = (incomeCategories + expenseCategories).associateBy { it.id }
    val fullSet = state.categories.toSet()
    val currentSelection = if (isAllSelected) fullSet else selectedCategories
    val onToggle: (Category) -> Unit = { item ->
        val next = if (item in currentSelection) currentSelection - item else currentSelection + item
        val all = next.size == fullSet.size
        onSelectionChanged(if (all) emptySet() else next, all)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterActions(
            all = isAllSelected,
            onToggleAll = {
                val all = state.categories.toSet()
                onSelectionChanged(if (isAllSelected) emptySet() else all, !isAllSelected)
            },
            onAdd = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) }
        )
        RecordQuickChoices(
            items = mostUsed.mapNotNull { available[it.id] },
            name = { it.name },
            selected = { !isAllSelected && it in selectedCategories },
            onSelect = onToggle
        )

        if (incomeCategories.isNotEmpty()) {
            FintrackLabelSmallText(text = stringResource(Res.string.type_income))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                incomeCategories.forEach { category ->
                    val active = !isAllSelected && selectedCategories.contains(category)
                    Chip(
                        active = active,
                        filledSelection = true,
                        onClick = { onToggle(category) },
                        onLongClick = { viewModel.onIntent(CategoryIntent.OnEditClick(category)) }
                    ) {
                        FintrackLabelSmallText(
                            text = category.name,
                            color = if (active) surfaceColors.onAction else surfaceColors.text
                        )
                    }
                }
            }
        }

        if (expenseCategories.isNotEmpty()) {
            FintrackLabelSmallText(text = stringResource(Res.string.type_expense))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                expenseCategories.forEach { category ->
                    val active = !isAllSelected && selectedCategories.contains(category)
                    Chip(
                        active = active,
                        filledSelection = true,
                        onClick = { onToggle(category) },
                        onLongClick = { viewModel.onIntent(CategoryIntent.OnEditClick(category)) }
                    ) {
                        FintrackLabelSmallText(
                            text = category.name,
                            color = if (active) surfaceColors.onAction else surfaceColors.text
                        )
                    }
                }
            }
        }
    }

    if (state.isAddShow) {
        AddCategoryBottomSheet(
            transactionType = if (state.type == TransactionType.ALL) TransactionType.EXPENSE else state.type,
            selectedCategory = state.selectedCategory,
            onDismiss = { viewModel.onIntent(CategoryIntent.OnAddCategoryClick) },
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

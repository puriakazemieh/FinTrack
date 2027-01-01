package com.kazemieh.category.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CategoryDetailScreen(
    categoryId: Long,
    onBack: () -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit = {},
    onDebtClick: (Long) -> Unit = {},
    onInstallmentClick: (Long) -> Unit = {},
    onCheckClick: (Long) -> Unit = {},
    onFixedExpenseClick: (Long) -> Unit = {},
    onShoppingClick: (Long) -> Unit = {},
    onBudgetClick: (Long) -> Unit = {},
    onViewAllTransactions: (com.kazemieh.common.model.Category) -> Unit,
    transactionSheet: @Composable (com.kazemieh.common.model.Category, () -> Unit) -> Unit,
    viewModel: CategoryDetailViewModel = koinViewModel { parametersOf(categoryId) }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tabs = listOf(
        stringResource(Res.string.navigation_debts),
        stringResource(Res.string.navigation_installment),
        stringResource(Res.string.tool_short_title_check_management),
        stringResource(Res.string.title_fixed_expense_management),
        stringResource(Res.string.shopping_list),
        stringResource(Res.string.label_budgets)
    )

    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        val record = state.category
        if (record == null) {
            FintrackScreen(onBack = onBack) {
                if (state.isLoading) androidx.compose.material3.CircularProgressIndicator(
                    Modifier.align(androidx.compose.ui.Alignment.Center)
                ) else EmptyList()
            }
        } else {
            RecordDetail(
                name = record.name,
                description = record.description,
                onBack = onBack,
                transactions = state.transactions,
                onTransactionClick = onTransactionClick,
                onEdit = { editing = true },
                onViewAllTransactions = { onViewAllTransactions(record) },
                onDelete = if (record.isDefault) null else ({ deleting = true }),
                onAdd = { adding = true },
                relatedTitles = tabs,
                monthlyHistory = true,

                summary = {
                    MonthlyActivityCard(
                        items = state.transactions,
                        type = record.type,
                        categoryIcon = record.iconId,
                        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp)
                    )
                }
            ) { section ->
                when (section) {
                    0 -> RelatedRecordList(state.debts, { it.debt.id }) { item ->
                        DebtRecordCard(item) { onDebtClick(item.debt.id) }
                    }
                    1 -> RelatedRecordList(state.installments, { it.installment.id }) { item ->
                        InstallmentCommitmentCard(item.installment) { onInstallmentClick(item.installment.id) }
                    }
                    2 -> RelatedRecordList(state.checks, { it.id }) { item ->
                        CheckRecordCard(item) { onCheckClick(item.id) }
                    }
                    3 -> RelatedRecordList(state.fixedExpenses, { it.id }) { item ->
                        FixedExpenseCard(item, showFrequency = true) { onFixedExpenseClick(item.id) }
                    }
                    4 -> RelatedRecordList(state.shoppingItems, { it.id }) { item ->
                        ShoppingCommitmentCard(item) { onShoppingClick(item.id) }
                    }
                    else -> RelatedRecordList(state.budgets) { item ->
                        val id = item.budget.id?.takeIf { it > 0 }
                        BudgetCommitmentCard(item, onOpen = id?.let { { onBudgetClick(it) } })
                    }
                }
            }
            if (editing) com.kazemieh.category.ui.add.AddCategoryBottomSheet(
                selectedCategory = record, transactionType = record.type,
                onDismiss = { editing = false },
                onDeleted = onBack,
                onNavigateToTransactions = onViewAllTransactions,
                setCategory = { viewModel.onIntent(CategoryDetailIntent.Edited(it)); editing = false }
            )
            if (deleting) com.kazemieh.category.ui.delete.DeleteCategoryBottomSheet(
                category = record, onDismiss = { deleting = false }, deleted = onBack
            )
            if (adding) transactionSheet(record) { adding = false }

        }
    }
}

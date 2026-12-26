package com.kazemieh.category.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.GlassGreen
import com.kazemieh.designsystem.LocalGlassColors
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.TxRow
import com.kazemieh.designsystem.component.glass.EntityItem
import com.kazemieh.designsystem.component.glass.EntityList
import com.kazemieh.designsystem.component.glass.FintrackScreen
import com.kazemieh.designsystem.component.glass.ScrollableGlassTabs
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
    viewModel: CategoryDetailViewModel = koinViewModel { parametersOf(categoryId) }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf(
        stringResource(Res.string.recent_transactions),
        stringResource(Res.string.navigation_debts),
        stringResource(Res.string.navigation_installment),
        stringResource(Res.string.title_check_management),
        stringResource(Res.string.title_fixed_expense_management),
        stringResource(Res.string.shopping_list),
        stringResource(Res.string.label_budgets)
    )

    FintrackScreen(
        title = state.category?.name ?: "",
        sub = stringResource(Res.string.title_category_management),
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableGlassTabs(
                tabs = tabs,
                active = selectedTabIndex,
                onChange = { selectedTabIndex = it }
            )

            when (selectedTabIndex) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.transactions.isEmpty()) {
                        item { EmptyList(stringResource(Res.string.msg_empty_list)) }
                    } else {
                        items(state.transactions, key = { it.transaction.id }) { transaction ->
                            TxRow(item = transaction, onClick = onTransactionClick)
                        }
                    }
                }
                1 -> DetailEntityList(
                    stringResource(Res.string.navigation_debts),
                    state.debts.map { debt ->
                        EntityItem(
                            id = debt.debt.id,
                            name = debt.debt.description ?: debt.person.name,
                            sub = debt.person.name,
                            badge = debt.debt.amount.toPersianPrice(),
                            color = if (debt.debt.isSettled) LocalGlassColors.current.text3 else GlassGreen
                        )
                    },
                    onItemClick = { onDebtClick(it.id) }
                )
                2 -> DetailEntityList(
                    stringResource(Res.string.navigation_installment),
                    state.installments.map { installment ->
                        EntityItem(
                            id = installment.installment.id,
                            name = installment.installment.title,
                            sub = installment.source?.name,
                            badge = installment.installment.installmentAmount.toPersianPrice(),
                            color = if (installment.installment.isCompleted) LocalGlassColors.current.text3 else GlassGreen
                        )
                    },
                    onItemClick = { onInstallmentClick(it.id) }
                )
                3 -> DetailEntityList(
                    stringResource(Res.string.title_check_management),
                    state.checks.map { check ->
                        val status = when (check.status) {
                            CheckStatus.PENDING -> stringResource(Res.string.label_check_status_ongoing)
                            CheckStatus.PASSED -> stringResource(Res.string.label_check_status_passed)
                            CheckStatus.REJECTED -> stringResource(Res.string.label_check_status_returned)
                            CheckStatus.CANCELLED -> stringResource(Res.string.label_check_status_cancelled)
                        }
                        EntityItem(
                            id = check.id,
                            name = check.description ?: check.personName.orEmpty(),
                            sub = status,
                            badge = check.amount.toPersianPrice(),
                            color = if (check.status == CheckStatus.REJECTED) MaterialTheme.colorScheme.error else GlassGreen
                        )
                    },
                    onItemClick = { onCheckClick(it.id) }
                )
                4 -> DetailEntityList(
                    stringResource(Res.string.title_fixed_expense_management),
                    state.fixedExpenses.map { expense ->
                        EntityItem(
                            id = expense.id,
                            name = expense.title,
                            sub = expense.description ?: expense.sourceName,
                            badge = expense.amount.toPersianPrice(),
                            color = if (expense.isActive) GlassGreen else LocalGlassColors.current.text3
                        )
                    },
                    onItemClick = { onFixedExpenseClick(it.id) }
                )
                5 -> DetailEntityList(
                    stringResource(Res.string.shopping_list),
                    state.shoppingItems.map { item ->
                        EntityItem(
                            id = item.id,
                            name = item.name,
                            sub = item.note,
                            badge = item.estimatedPrice.toLong().toPersianPrice(),
                            color = if (item.isChecked) LocalGlassColors.current.text3 else GlassGreen
                        )
                    },
                    onItemClick = { onShoppingClick(it.id) }
                )
                else -> DetailEntityList(
                    stringResource(Res.string.label_budgets),
                    state.budgets.map { budget ->
                        EntityItem(
                            id = budget.budget.id ?: 0L,
                            name = budget.category?.name ?: stringResource(Res.string.label_budgets),
                            badge = budget.budget.amount.toPersianPrice(),
                            color = GlassGreen
                        )
                    },
                    onItemClick = { item -> if (item.id > 0L) onBudgetClick(item.id) }
                )
            }
        }
    }
}

@Composable
private fun DetailEntityList(
    title: String,
    items: List<EntityItem>,
    onItemClick: (EntityItem) -> Unit = {}
) {
    EntityList(
        title = title,
        query = "",
        onQueryChange = {},
        onAddClick = {},
        items = items,
        onItemClick = onItemClick,
        onEditClick = {},
        onDeleteClick = {},
        showActions = false,
        showAddFab = false
    )
}

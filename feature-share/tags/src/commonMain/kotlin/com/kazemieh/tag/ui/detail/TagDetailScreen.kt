package com.kazemieh.tag.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianPrice
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import com.kazemieh.designsystem.GlassGreen
import com.kazemieh.designsystem.LocalGlassColors
import com.kazemieh.designsystem.component.TxRow
import com.kazemieh.designsystem.component.glass.FintrackScreen
import com.kazemieh.designsystem.component.glass.EntityList
import com.kazemieh.designsystem.component.glass.EntityItem
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun TagDetailScreen(
    tagId: Long,
    onBack: () -> Unit,
    onNavigateToNoteEdit: (Long) -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit = {},
    onShoppingClick: (Long) -> Unit = {},
    onDebtClick: (Long) -> Unit = {},
    onInstallmentClick: (Long) -> Unit = {},
    onCheckClick: (Long) -> Unit = {},
    onFixedExpenseClick: (Long) -> Unit = {},
    onBudgetClick: (Long) -> Unit = {},
    viewModel: TagDetailViewModel = koinViewModel { parametersOf(tagId) }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf(
        stringResource(Res.string.recent_transactions),
        stringResource(Res.string.notes),
        stringResource(Res.string.shopping_list),
        stringResource(Res.string.navigation_debts),
        stringResource(Res.string.navigation_installment),
        stringResource(Res.string.title_check_management),
        stringResource(Res.string.title_fixed_expense_management),
        stringResource(Res.string.label_budgets)
    )

    FintrackScreen(
        title = state.tag?.name ?: "",
        sub = stringResource(Res.string.title_tag_management),
        onBack = onBack
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) }
                    )
                }
            }
            
            if (selectedTabIndex == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.transactions, key = { it.transaction.id }) { twr ->
                        TxRow(item = twr, onClick = onTransactionClick)
                    }
                }
            } else if (selectedTabIndex == 1) {
                EntityList(
                    title = stringResource(Res.string.notes),
                    query = "",
                    onQueryChange = {},
                    items = state.notes.map { note ->
                        EntityItem(
                            id = note.id,
                            name = note.title,
                            sub = note.content.take(30),
                            iconId = 1,
                            colorId = 1
                        )
                    },
                    onItemClick = { item -> onNavigateToNoteEdit(item.id) }, onEditClick = { }, onDeleteClick = { },
                    onAddClick = { },
                    showActions = false,
                    showAddFab = false
                )
            } else if (selectedTabIndex == 2) {
                EntityList(
                    title = stringResource(Res.string.shopping_list),
                    query = "",
                    onQueryChange = {},
                    items = state.shoppingItems.map { item ->
                        EntityItem(
                            id = item.id,
                            name = item.name,
                            sub = item.note,
                            iconId = 1,
                            colorId = 1
                        )
                    },
                    onItemClick = { onShoppingClick(it.id) }, onEditClick = {}, onDeleteClick = {},
                    onAddClick = {},
                    showActions = false,
                    showAddFab = false
                )
            } else if (selectedTabIndex == 3) {
                TagDetailEntityList(
                    title = stringResource(Res.string.navigation_debts),
                    items = state.debts.map { debt ->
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
            } else if (selectedTabIndex == 4) {
                TagDetailEntityList(
                    title = stringResource(Res.string.navigation_installment),
                    items = state.installments.map { installment ->
                        EntityItem(
                            id = installment.installment.id,
                            name = installment.installment.title,
                            sub = installment.category?.name,
                            badge = installment.installment.installmentAmount.toPersianPrice(),
                            color = if (installment.installment.isCompleted) LocalGlassColors.current.text3 else GlassGreen
                        )
                    },
                    onItemClick = { onInstallmentClick(it.id) }
                )
            } else if (selectedTabIndex == 5) {
                TagDetailEntityList(
                    title = stringResource(Res.string.title_check_management),
                    items = state.checks.map { check ->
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
            } else if (selectedTabIndex == 6) {
                TagDetailEntityList(
                    title = stringResource(Res.string.title_fixed_expense_management),
                    items = state.fixedExpenses.map { expense ->
                        EntityItem(
                            id = expense.id,
                            name = expense.title,
                            sub = expense.description ?: expense.categoryName,
                            badge = expense.amount.toPersianPrice(),
                            color = if (expense.isActive) GlassGreen else LocalGlassColors.current.text3
                        )
                    },
                    onItemClick = { onFixedExpenseClick(it.id) }
                )
            } else {
                TagDetailEntityList(
                    title = stringResource(Res.string.label_budgets),
                    items = state.budgets.map { budget ->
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
private fun TagDetailEntityList(title: String, items: List<EntityItem>, onItemClick: (EntityItem) -> Unit = {}) {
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



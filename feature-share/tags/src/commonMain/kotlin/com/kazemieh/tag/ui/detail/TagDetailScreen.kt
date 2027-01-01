package com.kazemieh.tag.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.MonthlyActivityCard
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
    onViewAllTransactions: (com.kazemieh.common.model.Tag) -> Unit,
    transactionSheet: @Composable (com.kazemieh.common.model.Tag, () -> Unit) -> Unit,
    viewModel: TagDetailViewModel = koinViewModel { parametersOf(tagId) }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tabs = listOf(
        stringResource(Res.string.notes),
        stringResource(Res.string.shopping_list),
        stringResource(Res.string.navigation_debts),
        stringResource(Res.string.navigation_installment),
        stringResource(Res.string.title_check_management),
        stringResource(Res.string.title_fixed_expense_management),
        stringResource(Res.string.label_budgets)
    )

    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        val record = state.tag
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
                onDelete = { deleting = true },
                onAdd = { adding = true },
                relatedTitles = tabs,

                monthlyHistory = true,
                summary = {
                    MonthlyActivityCard(
                        items = state.transactions,
                        type = TransactionType.EXPENSE,
                        symbol = com.kazemieh.designsystem.DesignIcons.Tag,
                        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp)
                    )
                }
            ) { section ->
                val selectedTabIndex = section + 1
                if (selectedTabIndex == 1) {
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
                                color = if (debt.debt.isSettled) LocalFintrackColors.current.text3 else FintrackGreen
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
                                color = if (installment.installment.isCompleted) LocalFintrackColors.current.text3 else FintrackGreen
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
                                color = if (check.status == CheckStatus.REJECTED) MaterialTheme.colorScheme.error else FintrackGreen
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
                                color = if (expense.isActive) FintrackGreen else LocalFintrackColors.current.text3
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
                                color = FintrackGreen
                            )
                        },
                        onItemClick = { item -> if (item.id > 0L) onBudgetClick(item.id) }
                    )
                }
            }
            if (editing) com.kazemieh.tag.ui.add.AddTagBottomSheet(
                selectedTag = record,
                onDismiss = { editing = false },
                onDeleted = onBack,
                onNavigateToTransactions = onViewAllTransactions,
                setTag = { editing = false }
            )
            if (deleting) com.kazemieh.tag.ui.delete.DeleteTagBottomSheet(
                tag = record, onDismiss = { deleting = false }, deleted = onBack
            )
            if (adding) transactionSheet(record) { adding = false }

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

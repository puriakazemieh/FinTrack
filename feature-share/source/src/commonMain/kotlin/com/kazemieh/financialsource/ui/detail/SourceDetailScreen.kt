package com.kazemieh.financialsource.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.kazemieh.designsystem.DesignIcons
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SourceDetailScreen(
    sourceId: Long,
    onBack: () -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit = {},
    onDebtClick: (Long) -> Unit = {},
    onInstallmentClick: (Long) -> Unit = {},
    onCheckClick: (Long) -> Unit = {},
    onFixedExpenseClick: (Long) -> Unit = {},
    onBudgetClick: (Long) -> Unit = {},
    onViewAllTransactions: (com.kazemieh.common.model.Source) -> Unit,
    transactionSheet: @Composable (com.kazemieh.common.model.Source, () -> Unit) -> Unit,
    viewModel: SourceDetailViewModel = koinViewModel { parametersOf(sourceId) }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tabs = listOf(
        stringResource(Res.string.navigation_debts),
        stringResource(Res.string.navigation_installment),
        stringResource(Res.string.tool_short_title_check_management),
        stringResource(Res.string.title_fixed_expense_management),
        stringResource(Res.string.label_budgets)
    )

    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        val record = state.source
        if (record == null) {
            FintrackScreen(onBack = onBack) {
                if (state.isLoading) androidx.compose.material3.CircularProgressIndicator(
                    Modifier.align(androidx.compose.ui.Alignment.Center)
                ) else EmptyList()
            }
        } else {
            RecordDetail(
                name = record.name,
                monthlyHistory = true,
                description = null,
                onBack = onBack,
                transactions = state.transactions,
                onTransactionClick = onTransactionClick,
                onEdit = { editing = true },
                onViewAllTransactions = { onViewAllTransactions(record) },
                onDelete = if (record.isDefault) null else ({ deleting = true }),
                onAdd = { adding = true },
                relatedTitles = tabs,
                showBasicInformation = false,
                information = { SourceInformation(record, state.isSavingInformation, viewModel) },
                summary = {
                    FinancialSummaryCard(
                        title = stringResource(Res.string.label_balance),
                        titleIcon = {
                            androidx.compose.material3.Icon(DesignIcons.Wallet, null,
                                tint = LocalFintrackColors.current.onBalance)
                        },
                        value = if (LocalHideBalance.current) "••••••" else record.balance.toPersianPrice().withLRM(),
                        unit = com.kazemieh.financialsource.ui.list.sourceCurrency(record.currencyCode).symbol,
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
                    else -> RelatedRecordList(state.budgets) { item ->
                        val id = item.budget.id?.takeIf { it > 0 }
                        BudgetCommitmentCard(item, onOpen = id?.let { { onBudgetClick(it) } })
                    }
                }
            }
            if (editing) com.kazemieh.financialsource.ui.add.AddSourceBottomSheet(
                selectedSource = record,
                onDismiss = { editing = false },
                onDeleted = onBack,
                onNavigateToTransactions = onViewAllTransactions,
                setSource = { editing = false }
            )
            if (deleting) com.kazemieh.financialsource.ui.delete.DeleteSourceBottomSheet(
                source = record, onDismiss = { deleting = false }, deleted = onBack
            )
            if (adding) transactionSheet(record) { adding = false }

        }
    }
}

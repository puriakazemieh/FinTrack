package com.kazemieh.person.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.ContentText
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(
    personId: Long,
    onBack: () -> Unit,
    addDebtSheet: @Composable (personId: Long, debtId: Long?, onDismiss: () -> Unit) -> Unit,
    onTransactionClick: (TransactionWithRelations) -> Unit = {},
    onInstallmentClick: (Long) -> Unit = {},
    onCheckClick: (Long) -> Unit = {},
    onFixedExpenseClick: (Long) -> Unit = {},
    onBudgetClick: (Long) -> Unit = {},
    onViewAllTransactions: (com.kazemieh.common.model.Person) -> Unit,
    transactionSheet: @Composable (com.kazemieh.common.model.Person, () -> Unit) -> Unit,
    viewModel: PersonDetailViewModel = koinViewModel { parametersOf(personId) }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency = LocalCurrency.current.code
    val hidden = LocalHideBalance.current
    val palette = LocalFintrackColors.current
    var pendingSettlement by rememberSaveable(personId) { mutableStateOf<Long?>(null) }
    val open = state.debts.filter { !it.debt.isSettled && it.debt.currencyCode == currency }
    val balance = open.sumOf { if (it.debt.type == DebtType.OWED_TO_ME) it.debt.amount else -it.debt.amount }
    val payable = balance < 0
    val nextDebt = open.firstOrNull { (it.debt.type == DebtType.OWED_BY_ME) == payable }
    val debt = nextDebt?.debt
    val pending = state.debts.firstOrNull { !it.debt.isSettled && it.debt.id == pendingSettlement }?.debt
    val nextCheck = state.checks.filter { it.currencyCode == currency && it.status == CheckStatus.PENDING }
        .minByOrNull { it.dueDate }
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingSettlement = null },
            title = { Text(stringResource(Res.string.settle_debt_desc, state.person?.name.orEmpty())) },
            text = {
                Column {
                    ContentText(pending.description.orEmpty(), Modifier.fillMaxWidth())
                    if (!hidden) Text(localizedDigits(pending.amount.toPersianPrice()) + " " + pending.currencyCode)
                    Text(stringResource(Res.string.debt_settle_confirm))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingSettlement = null
                    viewModel.onIntent(PersonDetailIntent.SettleDebt(pending.id, ""))
                }) { Text(stringResource(Res.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSettlement = null }) { Text(stringResource(Res.string.cancell_)) }
            }
        )
    }

    var showAddDebt by remember { mutableStateOf(false) }
    var selectedDebtId by remember { mutableStateOf<Long?>(null) }
    var debtToDelete by remember { mutableStateOf<Long?>(null) }
    fun editDebt(id: Long?) {
        selectedDebtId = id
        showAddDebt = true
    }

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
        val record = state.person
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
                information = {
                    record.phone?.let { phone ->
                        RecordRow(stringResource(Res.string.person_phone), { editing = true }) { Text(phone) }
                    }
                    record.relationship?.let { relation ->
                        RecordRow(stringResource(Res.string.person_relationship), { editing = true }) { Text(relation) }
                    }
                },
                commitmentPreview = { showAll ->
                    val calendar = LocalCalendarSystem.current
                    val due = debt?.let { it.dueDate ?: it.date } ?: nextCheck?.dueDate
                    val date = due?.let { formatCalendarDate(it, calendar) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(date?.substringAfter(" / ")?.replace(" / ", " ") ?: stringResource(Res.string.record_commitments),
                            Modifier.weight(1f), color = palette.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        TextButton(onClick = showAll) {
                            Text(stringResource(Res.string.view_all), color = palette.accent, fontSize = 13.sp)
                        }
                    }
                    if (nextDebt != null) {
                        DebtRecordCard(
                            nextDebt,
                            compactPersonPreview = true,
                            onOpen = { editDebt(nextDebt.debt.id) }
                        )
                    } else if (nextCheck != null) {
                        CheckRecordCard(nextCheck) { onCheckClick(nextCheck.id) }
                    } else EmptyList()
                },
                commitmentAction = debt?.let {
                    stringResource(if (payable) Res.string.person_settle else Res.string.person_collect)
                },
                onCommitmentAction = { pendingSettlement = debt?.id },
                onAddDebt = { editDebt(null) },
                summary = {
                    FinancialSummaryCard(
                        title = stringResource(when {
                            payable -> Res.string.person_owed
                            balance > 0 -> Res.string.person_credit
                            else -> Res.string.person_balanced
                        }),
                        titleIcon = { Icon(DesignIcons.User, null, tint = palette.onBalance) },
                        value = if (hidden) "••••••" else localizedDigits(kotlin.math.abs(balance).toPersianPrice()),
                        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 4.dp)
                    )
                }
            ) { section ->
                when (section) {
                    0 -> RelatedRecordList(
                        records = state.filteredDebts,
                        id = { it.debt.id },
                        header = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SearchBar(state.searchQuery, onQueryChange = { query ->
                                    viewModel.onIntent(PersonDetailIntent.UpdateSearchQuery(query))
                                })
                                RecordGroup {
                                    WidgetSummary(stringResource(Res.string.total_credits), widgetAmount(state.totalCredits, currency))
                                    WidgetSummary(stringResource(Res.string.total_debts), widgetAmount(state.totalDebts, currency))
                                }
                            }
                        }
                    ) { item ->
                        DebtRecordCard(item, actions = {
                            HeaderActionMenu(stringResource(Res.string.entity_actions, item.person.name)) { dismiss ->
                                if (!item.debt.isSettled) {
                                    ActionMenuItem(stringResource(Res.string.settle_debt), DesignIcons.Check) {
                                        dismiss()
                                        pendingSettlement = item.debt.id
                                    }
                                }
                                ActionMenuItem(stringResource(Res.string.edit), DesignIcons.Pencil) {
                                    dismiss()
                                    editDebt(item.debt.id)
                                }
                                ActionMenuItem(stringResource(Res.string.delete), DesignIcons.Trash2, destructive = true) {
                                    dismiss()
                                    debtToDelete = item.debt.id
                                }
                            }
                        }) { editDebt(item.debt.id) }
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
            if (editing) com.kazemieh.person.ui.add.AddPersonBottomSheet(
                selectedPerson = record,
                onDismiss = { editing = false },
                onDeleted = onBack,
                onNavigateToTransactions = onViewAllTransactions,
                setPerson = { editing = false }
            )
            if (deleting) com.kazemieh.person.ui.delete.DeletePersonBottomSheet(
                person = record, onDismiss = { deleting = false }, deleted = onBack
            )
            if (adding) transactionSheet(record) { adding = false }
            if (showAddDebt) addDebtSheet(personId, selectedDebtId) { showAddDebt = false }
            debtToDelete?.let { id ->
                DeleteBottomSheet(
                    title = stringResource(Res.string.delete),
                    dismissClicked = { debtToDelete = null },
                    confirmClicked = {
                        debtToDelete = null
                        viewModel.onIntent(PersonDetailIntent.DeleteDebt(id))
                    }
                )
            }
        }
    }
}

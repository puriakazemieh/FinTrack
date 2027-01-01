package com.kazemieh.domain.usecase

import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

enum class DueKind { CHECK, DEBT, INSTALLMENT, FIXED }

data class ScheduledAmount(
    val timestamp: Long,
    val account: Long?,
    val currency: String,
    val title: String,
    val change: Long,
    val incomingCheckId: Long? = null,
    val kind: DueKind = DueKind.CHECK,
    val recordId: Long = 0
)

data class BalanceSchedule(val sources: List<Source>, val entries: List<ScheduledAmount>)

/** Reads live, outstanding obligations. The upper bound is exclusive (local midnight). */
class ObserveBalanceSchedule(
    private val ledger: TransactionRepository,
    private val checks: CheckRepository,
    private val debts: DebtRepository,
    private val loans: InstallmentRepository,
    private val fixed: FixedExpenseRepository
) {
    operator fun invoke(start: Long, end: Long) = combine(
        ledger.observeSources(), checks.observeAllChecks(), debts.observeAllDebts(),
        loans.observeInstallments(), fixed.observeAllFixedExpenses()
    ) { accounts, allChecks, allDebts, installments, expenses ->
        val entries = buildList {
            for (item in allChecks) {
                if (item.status != CheckStatus.PENDING || item.dueDate !in start until end) continue
                add(ScheduledAmount(item.dueDate, item.sourceId, item.currencyCode,
                    item.description?.takeIf(String::isNotBlank) ?: item.personName.orEmpty(),
                    if (item.isIncoming) item.amount else -item.amount, item.id.takeIf { item.isIncoming }, recordId = item.id))
            }
            for ((debt, person) in allDebts) {
                val date = debt.dueDate ?: continue
                if (debt.isSettled || date !in start until end) continue
                add(ScheduledAmount(date, debt.sourceId, debt.currencyCode, person.name,
                    if (debt.type == DebtType.OWED_TO_ME) debt.amount else -debt.amount, kind = DueKind.DEBT, recordId = debt.id))
            }
            for ((loan) in installments) {
                if (loan.isCompleted) continue
                var due = loan.nextDueDate
                for (number in loan.paidInstallments until loan.totalInstallments) {
                    if (due <= 0 || due >= end) break
                    if (due >= start) add(ScheduledAmount(due, loan.sourceId, loan.currencyCode,
                        loan.title, -loan.installmentAmount, kind = DueKind.INSTALLMENT, recordId = loan.id))
                    if (number == loan.totalInstallments - 1) break
                    due = nextInstallmentDueDate(due, loan.frequency).takeIf { it > due } ?: break
                }
            }
            for (item in expenses) {
                if (!item.isActive) continue
                var due = item.nextDueDate
                while (due > 0 && due < end && due <= (item.endDate ?: Long.MAX_VALUE)) {
                    if (due >= start) add(ScheduledAmount(due, item.sourceId, item.currencyCode, item.title, -item.amount,
                        kind = DueKind.FIXED, recordId = item.id))
                    val (next, active) = nextFixedExpenseOccurrence(item.copy(nextDueDate = due))
                    if (!active || next <= due) break
                    due = next
                }
            }
        }
        BalanceSchedule(accounts, entries.sortedBy { it.timestamp })
    }.flowOn(Dispatchers.Default)
}

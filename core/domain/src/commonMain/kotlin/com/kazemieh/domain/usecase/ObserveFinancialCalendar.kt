package com.kazemieh.domain.usecase

import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*

enum class CalendarKind {
    INCOME, EXPENSE, TRANSFER, NOTE, LOCKED_NOTE, SHOPPING, CHECK, DEBT, CREDIT, INSTALLMENT, FIXED
}

data class CalendarEntry(
    val timestamp: Long,
    val kind: CalendarKind,
    val title: String,
    val amount: Long? = null,
    val currency: String? = null
)

/** The upper bound is exclusive, matching the ledger query and local midnight boundaries. */
class ObserveFinancialCalendar(
    private val transactions: TransactionRepository,
    private val notes: NoteRepository,
    private val shopping: ShoppingRepository,
    private val checks: CheckRepository,
    private val debts: DebtRepository,
    private val installments: InstallmentRepository,
    private val expenses: FixedExpenseRepository
) {
    operator fun invoke(start: Long, end: Long): Flow<List<CalendarEntry>> {
        val ledger = transactions.observeTransactions(
            TransactionFilterParams(fromTimestamp = start, toTimestamp = end),
            PageRequest(limit = Int.MAX_VALUE, offset = 0)
        ).map { page ->
            page.items.map { item ->
                val tx = item.transaction
                val kind = when (tx.type) {
                    TransactionType.TRANSFER -> CalendarKind.TRANSFER
                    TransactionType.INCOME -> CalendarKind.INCOME
                    else -> CalendarKind.EXPENSE
                }
                CalendarEntry(tx.timeStamp, kind, tx.description?.takeIf { it.isNotBlank() } ?: item.category.name,
                    tx.amount, tx.currencyCode)
            }
        }
        val reminders = combine(notes.observeNotes(), shopping.observeShoppingItems()) { allNotes, purchases ->
            buildList {
                for (note in allNotes) {
                    val date = note.reminderTime ?: note.updatedAt
                    if (date !in start until end) continue
                    add(if (note.isLocked) CalendarEntry(date, CalendarKind.LOCKED_NOTE, "")
                        else CalendarEntry(date, CalendarKind.NOTE, note.title.ifBlank { note.content.take(100) }))
                }
                for (item in purchases) {
                    val date = item.reminderTime ?: item.updatedAt
                    if (date in start until end) add(CalendarEntry(date, CalendarKind.SHOPPING, item.name))
                }
            }
        }
        val dues = combine(checks.observeAllChecks(), debts.observeAllDebts()) { allChecks, allDebts ->
            buildList {
                for (check in allChecks) {
                    if (check.dueDate !in start until end || check.status == CheckStatus.CANCELLED) continue
                    add(CalendarEntry(check.dueDate, CalendarKind.CHECK, check.personName ?: check.description.orEmpty(),
                        check.amount, check.currencyCode))
                }
                for (item in allDebts) {
                    val debt = item.debt
                    val date = debt.dueDate ?: continue
                    if (debt.isSettled || date !in start until end) continue
                    val kind = if (debt.type == DebtType.OWED_TO_ME) CalendarKind.CREDIT else CalendarKind.DEBT
                    add(CalendarEntry(date, kind, item.person.name, debt.amount, debt.currencyCode))
                }
            }
        }
        val recurring = combine(installments.observeInstallments(), expenses.observeAllFixedExpenses()) { loans, costs ->
            buildList {
                for ((loan) in loans) {
                    if (loan.isCompleted) continue
                    var due = loan.nextDueDate
                    for (number in loan.paidInstallments until loan.totalInstallments) {
                        if (due >= end || due <= 0L) break
                        if (due >= start) add(CalendarEntry(due, CalendarKind.INSTALLMENT, loan.title,
                            loan.installmentAmount, loan.currencyCode))
                        if (number + 1 == loan.totalInstallments) break
                        due = nextInstallmentDueDate(due, loan.frequency).takeIf { it > due } ?: break
                    }
                }
                for (expense in costs) {
                    if (!expense.isActive) continue
                    var due = expense.nextDueDate
                    while (due > 0 && due < end && due <= (expense.endDate ?: Long.MAX_VALUE)) {
                        if (due >= start) add(CalendarEntry(due, CalendarKind.FIXED, expense.title,
                            expense.amount, expense.currencyCode))
                        val (next, active) = nextFixedExpenseOccurrence(expense.copy(nextDueDate = due))
                        if (!active || next <= due) break
                        due = next
                    }
                }
            }
        }
        return combine(ledger, reminders, dues, recurring) { a, b, c, d ->
            (a + b + c + d).sortedBy { it.timestamp }
        }.flowOn(Dispatchers.Default)
    }
}

package com.kazemieh.domain.usecase

import com.kazemieh.common.analytics.CrashReporter
import com.kazemieh.common.analytics.NoOpCrashReporter
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtSettlementResult
import com.kazemieh.common.model.DebtType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class DebtSettlementPostCommitTest {
    @Test
    fun committedPaymentRemainsSuccessfulWhenReminderCancellationFails() = runTest {
        val debts = FakeDebtRepository()
        val transactions = FakeTransactionRepository()
        val id = debts.insertDebt(Debt(id = 1L, amount = 5000L, personId = 1L,
            type = DebtType.OWED_BY_ME, categoryId = 1L, sourceId = 10L, date = 0L))
        var committedPayments = 0
        var balance = 10000L
        transactions.debtSettlement = { debtId, _, _, _, _, _ ->
            if (debts.getDebtById(debtId)!!.isSettled) {
                DebtSettlementResult.AlreadySettledOrNotFound
            } else {
                committedPayments++
                balance -= 5000L
                debts.settleDebt(debtId)
                DebtSettlementResult.Settled(42L)
            }
        }
        val failure = IllegalStateException("scheduler unavailable")
        var cancellationCalls = 0
        val scheduler = object : FakeNotificationManager() {
            override fun cancelReminder(id: String) {
                cancellationCalls++
                throw failure
            }
        }
        val errors = mutableListOf<Throwable>()
        val reporter = object : CrashReporter by NoOpCrashReporter() {
            override fun recordException(error: Throwable, safeMessage: String?) { errors += error }
        }
        val settle = SettleDebtUseCase(debts, transactions, scheduler, reporter)

        assertEquals(42L, assertIs<DebtSettlementResult.Settled>(settle(id, "Pay", true)).transactionId)
        assertEquals(1, committedPayments)
        assertEquals(5000L, balance)
        assertSame(failure, errors.single())
        assertEquals(DebtSettlementResult.AlreadySettledOrNotFound, settle(id, "Retry", true))
        assertEquals(1, committedPayments)
        assertEquals(1, cancellationCalls)
        assertEquals(5000L, balance)
    }
}

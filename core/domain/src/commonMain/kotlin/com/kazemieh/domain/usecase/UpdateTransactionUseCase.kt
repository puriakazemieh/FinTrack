package com.kazemieh.domain.usecase

import com.kazemieh.common.analytics.CrashReporter
import com.kazemieh.common.analytics.NoOpCrashReporter
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.util.balanceImpact
import kotlinx.coroutines.CancellationException

class UpdateTransactionUseCase(
    private val repository: TransactionRepository,
    private val budgetRepository: BudgetRepository? = null,
    private val notificationManager: NotificationManager? = null,
    private val crashReporter: CrashReporter = NoOpCrashReporter()
) {
    suspend operator fun invoke(
        oldTransaction: Transaction,
        newTransaction: Transaction,
        tagIds: List<Long>,
        personIds: List<Long>,
    ): Long {
        if (newTransaction.type == TransactionType.TRANSFER && newTransaction.sourceId == newTransaction.sourceEndId) {
            throw IllegalArgumentException("Cannot transfer to the same account")
        }

        val oldImpact = oldTransaction.balanceImpact()
        val newImpact = newTransaction.balanceImpact()

        val allSourceIds = (oldImpact.keys + newImpact.keys).toSet()
        val deltas = buildMap {
            allSourceIds.forEach { sourceId ->
                val delta = (newImpact[sourceId] ?: 0L) - (oldImpact[sourceId] ?: 0L)
                if (delta != 0L) put(sourceId, delta)
            }
        }

        val resultId = repository.updateTransactionWithBalance(newTransaction, tagIds, personIds, deltas)
        if (resultId > 0L && newTransaction.type == TransactionType.EXPENSE &&
            budgetRepository != null && notificationManager != null
        ) {
            try {
                triggerMatchingBudgetAlerts(
                    budgetRepository = budgetRepository,
                    notificationManager = notificationManager,
                    transaction = newTransaction,
                    tagIds = tagIds,
                    personIds = personIds
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                runCatching { crashReporter.recordException(e, "transaction_budget_check_failed") }
            }
        }
        return resultId
    }
}


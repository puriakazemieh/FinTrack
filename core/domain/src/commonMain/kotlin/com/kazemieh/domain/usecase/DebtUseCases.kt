package com.kazemieh.domain.usecase

import com.kazemieh.common.model.Debt
import com.kazemieh.common.analytics.CrashReporter
import com.kazemieh.common.analytics.NoOpCrashReporter
import kotlinx.coroutines.CancellationException
import com.kazemieh.common.model.DebtSettlementResult
import com.kazemieh.common.model.DebtWithRelations
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.DebtRepository
import com.kazemieh.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class DebtUseCaseGroup(
    val addDebtUseCase: AddDebtUseCase,
    val observeDebtsUseCase: ObserveDebtsUseCase,
    val observeDebtsByPersonUseCase: ObserveDebtsByPersonUseCase,
    val settleDebtUseCase: SettleDebtUseCase,
    val deleteDebtUseCase: DeleteDebtUseCase,
    val updateDebtUseCase: UpdateDebtUseCase,
    val getDebtByIdUseCase: GetDebtByIdUseCase,
    val getDebtWithRelationsUseCase: GetDebtWithRelationsUseCase,
    val getPersonByIdUseCase: GetPersonByIdUseCase,
    val getSourceByIdUseCase: GetSourceByIdUseCase
)

class GetDebtByIdUseCase(private val repository: DebtRepository) {
    suspend operator fun invoke(id: Long) = repository.getDebtById(id)
}

class GetDebtWithRelationsUseCase(private val repository: DebtRepository) {
    suspend operator fun invoke(id: Long): DebtWithRelations? = repository.observeAllDebts()
        .map { it.find { d -> d.debt.id == id } }
        .firstOrNull()
}
// Note: Alternatively, add a direct query for it in DebtRepository.
// For now, let's keep it simple or check if DebtRepository has it.

class AddDebtUseCase(
    private val repository: DebtRepository,
    private val notificationScheduler: com.kazemieh.domain.notification.NotificationScheduler
) {
    suspend operator fun invoke(debt: Debt, tagIds: List<Long> = emptyList()): Long {
        val id = repository.insertDebt(debt, tagIds)
        if (debt.reminderEnabled && debt.dueDate != null && !debt.isSettled) {
            notificationScheduler.scheduleReminder(
                id = "debt_$id",
                title = debt.personName ?: "",
                message = debt.description ?: "",
                scheduledTime = kotlinx.datetime.Instant.fromEpochMilliseconds(debt.dueDate!!)
                    .toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()),
                channelId = NotificationManager.CHANNEL_DEBT,
                extraId = id
            )
        }
        return id
    }
}

class UpdateDebtUseCase(
    private val repository: DebtRepository,
    private val notificationScheduler: com.kazemieh.domain.notification.NotificationScheduler
) {
    suspend operator fun invoke(debt: Debt, tagIds: List<Long> = emptyList()): Int {
        val result = repository.updateDebt(debt, tagIds)
        if (debt.reminderEnabled && debt.dueDate != null && !debt.isSettled) {
            notificationScheduler.scheduleReminder(
                id = "debt_${debt.id}",
                title = debt.personName ?: "",
                message = debt.description ?: "",
                scheduledTime = kotlinx.datetime.Instant.fromEpochMilliseconds(debt.dueDate!!)
                    .toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()),
                channelId = NotificationManager.CHANNEL_DEBT,
                extraId = debt.id
            )
        } else {
            notificationScheduler.cancelReminder("debt_${debt.id}")
        }
        return result
    }
}

class ObserveDebtsUseCase(private val repository: DebtRepository) {
    operator fun invoke(): Flow<List<DebtWithRelations>> = repository.observeAllDebts()
}

class ObserveDebtsByPersonUseCase(private val repository: DebtRepository) {
    operator fun invoke(personId: Long): Flow<List<DebtWithRelations>> =
        repository.observeDebtsByPerson(personId)
}

class DeleteDebtUseCase(
    private val repository: DebtRepository,
    private val notificationScheduler: com.kazemieh.domain.notification.NotificationScheduler? = null
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteDebt(id)
        notificationScheduler?.cancelReminder("debt_$id")
    }
}

class SettleDebtUseCase(
    private val debtRepository: DebtRepository,
    private val transactionRepository: TransactionRepository,
    private val notificationScheduler: com.kazemieh.domain.notification.NotificationScheduler? = null,
    private val crashReporter: CrashReporter = NoOpCrashReporter()
) {
    suspend operator fun invoke(
        debtId: Long,
        description: String,
        postAsTransaction: Boolean = false,
        sourceId: Long? = null,
        categoryId: Long? = null,
        settlementAmount: Long? = null,
        expectedDebt: Debt? = null
    ): DebtSettlementResult {
        val resolvedSourceId: Long?
        val resolvedCategoryId: Long?
        if (postAsTransaction) {
            val existingDebt = debtRepository.getDebtById(debtId)
                ?: return DebtSettlementResult.AlreadySettledOrNotFound
            if (existingDebt.isSettled) {
                return DebtSettlementResult.AlreadySettledOrNotFound
            }
            resolvedSourceId = sourceId ?: existingDebt.sourceId
                ?: return DebtSettlementResult.MissingSource
            resolvedCategoryId = categoryId ?: existingDebt.categoryId
                ?: return DebtSettlementResult.MissingCategory
        } else {
            resolvedSourceId = null
            resolvedCategoryId = null
        }

        val result = transactionRepository.settleDebtAtomically(
            debtId = debtId,
            postAsTransaction = postAsTransaction,
            sourceId = resolvedSourceId,
            categoryId = resolvedCategoryId,
            description = description,
            timeStamp = Clock.System.now().toEpochMilliseconds(),
            settlementAmount = settlementAmount,
            expectedDebt = expectedDebt
        )
        if (result is DebtSettlementResult.Settled) {
            try {
                notificationScheduler?.cancelReminder("debt_$debtId")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The financial operation has committed; cleanup failure must not report payment failure.
                runCatching { crashReporter.recordException(e, "debt_settlement_reminder_cancel_failed") }
            }
        }
        return result
    }
}

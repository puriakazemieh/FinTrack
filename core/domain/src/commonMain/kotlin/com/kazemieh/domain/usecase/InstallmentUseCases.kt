package com.kazemieh.domain.usecase

import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentPaymentRequest
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.model.InstallmentWithRelations
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.common.persiandatetime.extensions.plus
import com.kazemieh.common.persiandatetime.extensions.toEpochMilliseconds
import com.kazemieh.domain.notification.NotificationScheduler
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.repository.InstallmentRepository
import com.kazemieh.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class InstallmentUseCaseGroup(
    val addInstallmentUseCase: AddInstallmentUseCase,
    val observeInstallmentsUseCase: ObserveInstallmentsUseCase,
    val markInstallmentAsPaidUseCase: MarkInstallmentAsPaidUseCase,
    val deleteInstallmentUseCase: DeleteInstallmentUseCase,
    val getInstallmentUseCase: GetInstallmentUseCase,
    val updateInstallmentUseCase: UpdateInstallmentUseCase
)

class GetInstallmentUseCase(private val repository: InstallmentRepository) {
    suspend operator fun invoke(id: Long): InstallmentWithRelations? = repository.getInstallmentWithRelations(id)
}

class UpdateInstallmentUseCase(
    private val repository: InstallmentRepository,
    private val notificationScheduler: NotificationScheduler
) {
    suspend operator fun invoke(
        installment: Installment,
        tagIds: List<Long>,
        personIds: List<Long>,
        reminderTitle: String,
        reminderMessage: String
    ) {
        repository.updateInstallment(installment, tagIds, personIds)
        if (!installment.isCompleted && installment.reminderEnabled) {
            val nextDueInstant = Instant.fromEpochMilliseconds(installment.nextDueDate)
            notificationScheduler.scheduleReminder(
                id = "installment_${installment.id}",
                title = reminderTitle,
                message = reminderMessage,
                scheduledTime = nextDueInstant.toLocalDateTime(TimeZone.currentSystemDefault()),
                channelId = NotificationManager.CHANNEL_INSTALLMENT,
                extraId = installment.id
            )
        } else {
            notificationScheduler.cancelReminder("installment_${installment.id}")
        }
    }
}

class AddInstallmentUseCase(
    private val repository: InstallmentRepository,
    private val notificationScheduler: NotificationScheduler
) {
    suspend operator fun invoke(
        installment: Installment,
        tagIds: List<Long>,
        personIds: List<Long>,
        reminderTitle: String,
        reminderMessage: String
    ) {
        val id = repository.insertInstallment(installment, tagIds, personIds)
        if (installment.reminderEnabled) {
            scheduleReminder(installment.copy(id = id), reminderTitle, reminderMessage)
        }
    }

    private fun scheduleReminder(
        installment: Installment,
        reminderTitle: String,
        reminderMessage: String
    ) {
        val nextDueInstant = Instant.fromEpochMilliseconds(installment.nextDueDate)
        notificationScheduler.scheduleReminder(
            id = "installment_${installment.id}",
            title = reminderTitle,
            message = reminderMessage,
            scheduledTime = nextDueInstant.toLocalDateTime(TimeZone.currentSystemDefault()),
            channelId = NotificationManager.CHANNEL_INSTALLMENT,
            extraId = installment.id
        )
    }
}

class ObserveInstallmentsUseCase(private val repository: InstallmentRepository) {
    operator fun invoke(): Flow<List<InstallmentWithRelations>> = repository.observeInstallments()
}

class DeleteInstallmentUseCase(
    private val repository: InstallmentRepository,
    private val notificationScheduler: NotificationScheduler
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteInstallment(id)
        notificationScheduler.cancelReminder("installment_$id")
    }
}

sealed interface InstallmentPaymentResult {
    data object NotApplied : InstallmentPaymentResult
    data class Applied(val reminderFailure: Exception? = null) : InstallmentPaymentResult
}

class MarkInstallmentAsPaidUseCase(
    private val installmentRepository: InstallmentRepository,
    private val transactionRepository: TransactionRepository,
    private val notificationScheduler: NotificationScheduler
) {
    suspend operator fun invoke(
        installmentId: Long,
        transactionDescription: String,
        reminderTitle: String,
        reminderMessage: String,
        expectedInstallment: Installment? = null
    ): InstallmentPaymentResult {
        val installment = installmentRepository.getInstallmentById(installmentId)
            ?: return InstallmentPaymentResult.NotApplied
        if ((expectedInstallment != null && expectedInstallment != installment) || installment.isCompleted ||
            installment.id <= 0 || installment.totalInstallments <= 0 || installment.paidInstallments < 0 ||
            installment.paidInstallments >= installment.totalInstallments || installment.installmentAmount <= 0)
            return InstallmentPaymentResult.NotApplied

        val paidInstallments = installment.paidInstallments + 1
        val isCompleted = paidInstallments >= installment.totalInstallments

        // 1. Create Transaction
        val transaction = Transaction(
            id = 0,
            amount = installment.installmentAmount,
            categoryId = installment.categoryId,
            sourceId = installment.sourceId,
            description = transactionDescription,
            type = TransactionType.EXPENSE,
            currencyCode = installment.currencyCode,
            timeStamp = Clock.System.now().toEpochMilliseconds()
        )

        // 2. Calculate next due date
        val nextDueDate = if (!isCompleted) {
            calculateNextDueDate(installment.nextDueDate, installment.frequency)
        } else {
            installment.nextDueDate
        }

        val updatedInstallment = installment.copy(
            paidInstallments = paidInstallments,
            isCompleted = isCompleted,
            nextDueDate = nextDueDate
        )

        // Storage owns the version check, money, relations and period as one atomic write.
        if (!transactionRepository.completeInstallmentPayment(
                InstallmentPaymentRequest(installment, nextDueDate),
                transaction.takeIf { installment.postAsTransaction }
            )) return InstallmentPaymentResult.NotApplied

        // A scheduler failure cannot turn an already committed payment into a failed payment.
        val reminderFailure = try {
            if (!isCompleted && updatedInstallment.reminderEnabled) {
                scheduleReminder(updatedInstallment, reminderTitle, reminderMessage)
            } else {
                notificationScheduler.cancelReminder("installment_${installment.id}")
            }
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            error
        }
        return InstallmentPaymentResult.Applied(reminderFailure)
    }

    private fun scheduleReminder(
        installment: Installment,
        reminderTitle: String,
        reminderMessage: String
    ) {
        val nextDueInstant = Instant.fromEpochMilliseconds(installment.nextDueDate)
        notificationScheduler.scheduleReminder(
            id = "installment_${installment.id}",
            title = reminderTitle,
            message = reminderMessage,
            scheduledTime = nextDueInstant.toLocalDateTime(TimeZone.currentSystemDefault()),
            channelId = NotificationManager.CHANNEL_INSTALLMENT,
            extraId = installment.id
        )
    }

    private fun calculateNextDueDate(currentDueDate: Long, frequency: InstallmentFrequency): Long {
        val dateTime = PersianDateTime.parse(currentDueDate, TimeZone.currentSystemDefault())
        val next = when (frequency) {
            InstallmentFrequency.DAILY -> dateTime.plus(1, DateTimeUnit.DAY)
            InstallmentFrequency.WEEKLY -> dateTime.plus(7, DateTimeUnit.DAY)
            InstallmentFrequency.MONTHLY -> dateTime.plus(1, DateTimeUnit.MONTH)
            InstallmentFrequency.YEARLY -> dateTime.plus(1, DateTimeUnit.YEAR)
        }
        return next.toEpochMilliseconds(TimeZone.currentSystemDefault()) + ((currentDueDate % 1000 + 1000) % 1000)
    }
}

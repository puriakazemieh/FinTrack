package com.kazemieh.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.kazemieh.common.model.DebtType
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.domain.notification.resolveCheckReminder
import com.kazemieh.domain.notification.resolveDebtReminder
import com.kazemieh.domain.notification.resolveFixedExpenseReminder
import com.kazemieh.domain.notification.resolveInstallmentReminder
import com.kazemieh.domain.notification.resolveNoteReminder
import com.kazemieh.domain.notification.resolveShoppingReminder
import com.kazemieh.domain.repository.CheckRepository
import com.kazemieh.domain.repository.DebtRepository
import com.kazemieh.domain.repository.FixedExpenseRepository
import com.kazemieh.domain.repository.InstallmentRepository
import com.kazemieh.domain.repository.NoteRepository
import com.kazemieh.domain.repository.ShoppingRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.money.Currency
import com.kazemieh.money.CurrencyProvider
import com.kazemieh.money.MoneyFormatter
import com.kazemieh.preferences.FinTrackPreferences
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.msg_notif_check_paid
import fintrack.core.designsystem.generated.resources.msg_notif_check_received
import fintrack.core.designsystem.generated.resources.msg_notif_fixed_expense_due
import fintrack.core.designsystem.generated.resources.notes
import fintrack.core.designsystem.generated.resources.notif_check_desc_amount
import fintrack.core.designsystem.generated.resources.notif_check_due_title
import fintrack.core.designsystem.generated.resources.notif_debt_collect_title
import fintrack.core.designsystem.generated.resources.notif_debt_desc
import fintrack.core.designsystem.generated.resources.notif_debt_desc_amount
import fintrack.core.designsystem.generated.resources.notif_debt_pay_title
import fintrack.core.designsystem.generated.resources.notif_fixed_expense_label
import fintrack.core.designsystem.generated.resources.notif_installment_desc
import fintrack.core.designsystem.generated.resources.notif_installment_title
import fintrack.core.designsystem.generated.resources.notif_note_private
import fintrack.core.designsystem.generated.resources.shopping_list
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class NotificationWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams), KoinComponent {

    private val notificationManager: NotificationManager by inject()
    private val noteRepository: NoteRepository by inject()
    private val fixedExpenseRepository: FixedExpenseRepository by inject()
    private val installmentRepository: InstallmentRepository by inject()
    private val checkRepository: CheckRepository by inject()
    private val debtRepository: DebtRepository by inject()
    private val shoppingRepository: ShoppingRepository by inject()
    private val transactionRepository: TransactionRepository by inject()
    private val preferenceUseCases: PreferenceUseCases by inject()

    override suspend fun doWork(): Result {
        val deliveryPrefs = applicationContext.getSharedPreferences(
            AndroidNotificationManager.DELIVERY_PREFERENCES,
            Context.MODE_PRIVATE
        )
        val deliveryKey = "delivered_work_${id}"
        if (runAttemptCount > 0 && deliveryPrefs.getBoolean(deliveryKey, false)) {
            return Result.success()
        }

        var title = inputData.getString(KEY_TITLE) ?: return Result.failure()
        var message = inputData.getString(KEY_MESSAGE) ?: return Result.failure()
        val savedChannelId = inputData.getString(KEY_CHANNEL_ID) ?: return Result.failure()
        val channelId = if (savedChannelId == "installment_reminders") {
            NotificationManager.CHANNEL_INSTALLMENT
        } else {
            savedChannelId
        }
        val notificationId = inputData.getInt(KEY_NOTIFICATION_ID, 0)
        var extraId = inputData.getLong(KEY_EXTRA_ID, -1L)
        val hideBalance = preferenceUseCases.getStringPreference(
            FinTrackPreferences.PREF_HIDE_BALANCE,
            "false"
        ).toBoolean()

        if (channelId == NotificationManager.CHANNEL_INSTALLMENT) {
            val recordId = extraId.takeIf { inputData.keyValueMap.containsKey(KEY_EXTRA_ID) }
            val candidates = if (recordId == null) installmentRepository.observeInstallments().first().map { it.installment }
                else listOfNotNull(installmentRepository.getInstallmentById(recordId))
            val scheduled = if (inputData.keyValueMap.containsKey(KEY_SCHEDULED_TIME))
                inputData.getLong(KEY_SCHEDULED_TIME, -1L) else null
            val installment = resolveInstallmentReminder(candidates, recordId, notificationId, scheduled, System.currentTimeMillis())
                ?: return Result.success()
            val currency = CurrencyProvider.allCurrencies.firstOrNull { it.code == installment.currencyCode }
                ?: Currency(installment.currencyCode, installment.currencyCode, installment.currencyCode)
            val descParam = if (hideBalance) {
                installment.title
            } else {
                "${installment.title} · ${MoneyFormatter.format(installment.installmentAmount, currency)}"
            }
            // The publisher synchronously reads the payment snapshot on Dispatchers.Default.
            // Concurrent workers must leave that dispatcher free to service the reads.
            withContext(Dispatchers.IO) {
                notificationManager.showInstallmentNotification(
                    notificationId,
                    getString(Res.string.notif_installment_title),
                    getString(Res.string.notif_installment_desc, descParam),
                    installment.id
                )
            }
            deliveryPrefs.edit().putBoolean(deliveryKey, true).apply()
            return Result.success()
        }

        if (channelId == NotificationManager.CHANNEL_NOTE) {
            val recordId = extraId.takeIf { inputData.keyValueMap.containsKey(KEY_EXTRA_ID) }
            val candidates = if (recordId == null) noteRepository.observeNotes().first()
                else listOfNotNull(noteRepository.getNoteById(recordId))
            val scheduled = if (inputData.keyValueMap.containsKey(KEY_SCHEDULED_TIME))
                inputData.getLong(KEY_SCHEDULED_TIME, -1) else null
            val note = resolveNoteReminder(candidates, recordId, notificationId, scheduled, System.currentTimeMillis())
                ?: return Result.success()
            extraId = note.id
            title = getString(Res.string.notes)
            message = if (note.isLocked) getString(Res.string.notif_note_private)
                else note.title.ifBlank { note.content }
        }

        if (channelId == NotificationManager.CHANNEL_FIXED_EXPENSE) {
            val recordId = extraId.takeIf { inputData.keyValueMap.containsKey(KEY_EXTRA_ID) }
            val candidates = if (recordId == null) fixedExpenseRepository.observeAllFixedExpenses().first()
                else listOfNotNull(fixedExpenseRepository.getFixedExpenseById(recordId))
            val scheduled = if (inputData.keyValueMap.containsKey(KEY_SCHEDULED_TIME))
                inputData.getLong(KEY_SCHEDULED_TIME, -1L) else null
            val expense = resolveFixedExpenseReminder(candidates, recordId, notificationId, scheduled, System.currentTimeMillis())
                ?: return Result.success()
            extraId = expense.id
            title = getString(Res.string.notif_fixed_expense_label)
            val currency = CurrencyProvider.allCurrencies.firstOrNull { it.code == expense.currencyCode }
                ?: Currency(expense.currencyCode, expense.currencyCode, expense.currencyCode)
            val descParam = if (hideBalance) {
                expense.title
            } else {
                "${expense.title} · ${MoneyFormatter.format(expense.amount, currency)}"
            }
            message = getString(Res.string.msg_notif_fixed_expense_due, descParam)
        }

        if (channelId == NotificationManager.CHANNEL_CHEQUE) {
            val recordId = extraId.takeIf { inputData.keyValueMap.containsKey(KEY_EXTRA_ID) }
            val candidates = if (recordId == null) checkRepository.observeAllChecks().first()
                else listOfNotNull(checkRepository.getCheckById(recordId))
            val scheduled = if (inputData.keyValueMap.containsKey(KEY_SCHEDULED_TIME))
                inputData.getLong(KEY_SCHEDULED_TIME, -1L) else null
            val check = resolveCheckReminder(candidates, recordId, notificationId, scheduled, System.currentTimeMillis())
                ?: return Result.success()
            extraId = check.id
            val personName = check.personName?.takeIf { it.isNotBlank() }
                ?: transactionRepository.getPersonById(check.personId)?.name.orEmpty()
            title = getString(Res.string.notif_check_due_title)
            val baseDesc = if (check.isIncoming) {
                getString(Res.string.msg_notif_check_received, personName)
            } else {
                getString(Res.string.msg_notif_check_paid, personName)
            }
            val currency = CurrencyProvider.allCurrencies.firstOrNull { it.code == check.currencyCode }
                ?: Currency(check.currencyCode, check.currencyCode, check.currencyCode)
            message = if (hideBalance) {
                baseDesc
            } else {
                getString(Res.string.notif_check_desc_amount, baseDesc, MoneyFormatter.format(check.amount, currency))
            }
        }

        if (channelId == NotificationManager.CHANNEL_DEBT) {
            val recordId = extraId.takeIf { inputData.keyValueMap.containsKey(KEY_EXTRA_ID) }
            val candidates = if (recordId == null) debtRepository.observeAllDebts().first().map { it.debt }
                else listOfNotNull(debtRepository.getDebtById(recordId))
            val scheduled = if (inputData.keyValueMap.containsKey(KEY_SCHEDULED_TIME))
                inputData.getLong(KEY_SCHEDULED_TIME, -1L) else null
            val debt = resolveDebtReminder(candidates, recordId, notificationId, scheduled, System.currentTimeMillis())
                ?: return Result.success()
            extraId = debt.id
            val personName = debt.personName?.takeIf { it.isNotBlank() }
                ?: transactionRepository.getPersonById(debt.personId)?.name.orEmpty()
            title = if (debt.type == DebtType.OWED_TO_ME) {
                getString(Res.string.notif_debt_collect_title)
            } else {
                getString(Res.string.notif_debt_pay_title)
            }
            val currency = CurrencyProvider.allCurrencies.firstOrNull { it.code == debt.currencyCode }
                ?: Currency(debt.currencyCode, debt.currencyCode, debt.currencyCode)
            message = if (hideBalance) {
                getString(Res.string.notif_debt_desc, personName)
            } else {
                getString(Res.string.notif_debt_desc_amount, personName, MoneyFormatter.format(debt.amount, currency))
            }
        }

        if (channelId == NotificationManager.CHANNEL_SHOPPING) {
            val recordId = extraId.takeIf { inputData.keyValueMap.containsKey(KEY_EXTRA_ID) }
            val candidates = if (recordId == null) shoppingRepository.observeShoppingItems().first()
                else listOfNotNull(shoppingRepository.getShoppingItemById(recordId))
            val scheduled = if (inputData.keyValueMap.containsKey(KEY_SCHEDULED_TIME))
                inputData.getLong(KEY_SCHEDULED_TIME, -1L) else null
            val item = resolveShoppingReminder(candidates, recordId, notificationId, scheduled, System.currentTimeMillis())
                ?: return Result.success()
            extraId = item.id
            title = getString(Res.string.shopping_list)
            message = item.name
        }

        notificationManager.showNotification(notificationId, title, message, channelId, extraId)
        deliveryPrefs.edit().putBoolean(deliveryKey, true).apply()

        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_MESSAGE = "message"
        const val KEY_CHANNEL_ID = "channelId"
        const val KEY_NOTIFICATION_ID = "notificationId"
        const val KEY_EXTRA_ID = "extraId"
        const val KEY_SCHEDULED_TIME = "scheduledTimeMillis"

        fun createInputData(title: String, message: String, channelId: String, notificationId: Int, extraId: Long? = null, scheduledTimeMillis: Long? = null): Data {
            return Data.Builder()
                .putString(KEY_TITLE, title)
                .putString(KEY_MESSAGE, message)
                .putString(KEY_CHANNEL_ID, channelId)
                .putInt(KEY_NOTIFICATION_ID, notificationId)
                .apply {
                    extraId?.let { putLong(KEY_EXTRA_ID, it) }
                    scheduledTimeMillis?.let { putLong(KEY_SCHEDULED_TIME, it) }
                }
                .build()
        }
    }
}

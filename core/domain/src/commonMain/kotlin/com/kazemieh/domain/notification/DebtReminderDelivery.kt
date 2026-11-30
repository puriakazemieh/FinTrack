package com.kazemieh.domain.notification

import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.SyncStatus

/** Resolve debt reminders against the persisted record so settled/deleted/rescheduled debts never alert. */
fun resolveDebtReminder(
    debts: List<Debt>,
    recordId: Long?,
    notificationId: Int,
    scheduledTimeMillis: Long?,
    nowMillis: Long
): Debt? {
    if (recordId != null && recordId <= 0) return null
    val active = debts.filter {
        it.id > 0 &&
            it.syncStatus != SyncStatus.DELETED &&
            it.reminderEnabled &&
            !it.isSettled
    }
    val debt = if (recordId != null) active.singleOrNull { it.id == recordId }
    else active.singleOrNull { "debt_${it.id}".hashCode() == notificationId }
    val due = debt?.dueDate ?: return null
    if (due > nowMillis || (scheduledTimeMillis != null && due != scheduledTimeMillis)) return null
    return debt
}

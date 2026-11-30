package com.kazemieh.domain.notification

import com.kazemieh.common.model.Check
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.SyncStatus

/** Resolve check reminders against the persisted record so cancelled/settled/rescheduled checks never alert. */
fun resolveCheckReminder(
    checks: List<Check>,
    recordId: Long?,
    notificationId: Int,
    scheduledTimeMillis: Long?,
    nowMillis: Long
): Check? {
    if (recordId != null && recordId <= 0) return null
    val active = checks.filter {
        it.id > 0 &&
            it.syncStatus != SyncStatus.DELETED &&
            it.reminderEnabled &&
            it.status == CheckStatus.PENDING
    }
    val check = if (recordId != null) active.singleOrNull { it.id == recordId }
    else active.singleOrNull { "check_${it.id}".hashCode() == notificationId }
    val due = check?.dueDate ?: return null
    if (due > nowMillis || (scheduledTimeMillis != null && due != scheduledTimeMillis)) return null
    return check
}

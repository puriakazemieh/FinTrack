package com.kazemieh.domain.notification

import com.kazemieh.common.model.ShoppingItem
import com.kazemieh.common.model.SyncStatus

/** Resolve shopping reminders against the persisted record so purchased/deleted/rescheduled items never alert. */
fun resolveShoppingReminder(
    items: List<ShoppingItem>,
    recordId: Long?,
    notificationId: Int,
    scheduledTimeMillis: Long?,
    nowMillis: Long
): ShoppingItem? {
    if (recordId != null && recordId <= 0) return null
    val active = items.filter {
        it.id > 0 &&
            it.syncStatus != SyncStatus.DELETED &&
            !it.isChecked &&
            it.reminderTime != null
    }
    val item = if (recordId != null) active.singleOrNull { it.id == recordId }
    else active.singleOrNull { "shopping_${it.id}".hashCode() == notificationId }
    val due = item?.reminderTime ?: return null
    if (due > nowMillis || (scheduledTimeMillis != null && due != scheduledTimeMillis)) return null
    return item
}

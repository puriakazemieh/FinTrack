package com.kazemieh.domain.notification

import com.kazemieh.common.model.Check
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtType
import com.kazemieh.common.model.ShoppingItem
import com.kazemieh.common.model.SyncStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CheckDebtShoppingReminderDeliveryTest {

    private val check = Check(
        id = 17L,
        amount = 500_000L,
        date = 500L,
        dueDate = 1_000L,
        status = CheckStatus.PENDING,
        personId = 1L,
        reminderEnabled = true,
        personName = "Ali"
    )

    private val debt = Debt(
        id = 23L,
        personId = 2L,
        amount = 250_000L,
        date = 500L,
        dueDate = 1_000L,
        type = DebtType.OWED_BY_ME,
        isSettled = false,
        reminderEnabled = true,
        personName = "Sara"
    )

    private val shopping = ShoppingItem(
        id = 31L,
        name = "Milk",
        isChecked = false,
        reminderTime = 1_000L
    )

    @Test
    fun checkReminderDeliversOnlyActivePendingDueRecord() {
        assertEquals(check, resolveCheckReminder(listOf(check), 17L, "check_17".hashCode(), 1_000L, 2_000L))
        assertNull(resolveCheckReminder(listOf(check.copy(status = CheckStatus.PASSED)), 17L, "check_17".hashCode(), 1_000L, 2_000L))
        assertNull(resolveCheckReminder(listOf(check.copy(status = CheckStatus.CANCELLED)), 17L, "check_17".hashCode(), 1_000L, 2_000L))
        assertNull(resolveCheckReminder(listOf(check.copy(reminderEnabled = false)), 17L, "check_17".hashCode(), 1_000L, 2_000L))
        assertNull(resolveCheckReminder(listOf(check.copy(syncStatus = SyncStatus.DELETED)), 17L, "check_17".hashCode(), 1_000L, 2_000L))
        assertNull(resolveCheckReminder(listOf(check.copy(dueDate = 5_000L)), 17L, "check_17".hashCode(), 1_000L, 2_000L))
        assertNull(resolveCheckReminder(listOf(check), 17L, "check_17".hashCode(), 1_000L, 999L))
    }

    @Test
    fun debtReminderDeliversOnlyActiveUnsettledDueRecord() {
        assertEquals(debt, resolveDebtReminder(listOf(debt), 23L, "debt_23".hashCode(), 1_000L, 2_000L))
        assertNull(resolveDebtReminder(listOf(debt.copy(isSettled = true)), 23L, "debt_23".hashCode(), 1_000L, 2_000L))
        assertNull(resolveDebtReminder(listOf(debt.copy(reminderEnabled = false)), 23L, "debt_23".hashCode(), 1_000L, 2_000L))
        assertNull(resolveDebtReminder(listOf(debt.copy(syncStatus = SyncStatus.DELETED)), 23L, "debt_23".hashCode(), 1_000L, 2_000L))
        assertNull(resolveDebtReminder(listOf(debt.copy(dueDate = null)), 23L, "debt_23".hashCode(), 1_000L, 2_000L))
        assertNull(resolveDebtReminder(listOf(debt.copy(dueDate = 5_000L)), 23L, "debt_23".hashCode(), 1_000L, 2_000L))
    }

    @Test
    fun shoppingReminderDeliversOnlyActiveUnpurchasedDueRecord() {
        assertEquals(shopping, resolveShoppingReminder(listOf(shopping), 31L, "shopping_31".hashCode(), 1_000L, 2_000L))
        assertNull(resolveShoppingReminder(listOf(shopping.copy(isChecked = true)), 31L, "shopping_31".hashCode(), 1_000L, 2_000L))
        assertNull(resolveShoppingReminder(listOf(shopping.copy(reminderTime = null)), 31L, "shopping_31".hashCode(), 1_000L, 2_000L))
        assertNull(resolveShoppingReminder(listOf(shopping.copy(syncStatus = SyncStatus.DELETED)), 31L, "shopping_31".hashCode(), 1_000L, 2_000L))
        assertNull(resolveShoppingReminder(listOf(shopping.copy(reminderTime = 5_000L)), 31L, "shopping_31".hashCode(), 1_000L, 2_000L))
    }

    @Test
    fun invalidAndWrongIdsDoNotMatchFallbackHash() {
        assertNull(resolveCheckReminder(listOf(check), 0L, "check_17".hashCode(), null, 2_000L))
        assertNull(resolveDebtReminder(listOf(debt), -1L, "debt_23".hashCode(), null, 2_000L))
        assertNull(resolveShoppingReminder(listOf(shopping), 99L, "shopping_31".hashCode(), null, 2_000L))
    }
}

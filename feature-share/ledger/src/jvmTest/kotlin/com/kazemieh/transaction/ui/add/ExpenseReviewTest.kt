package com.kazemieh.transaction.ui.add

import com.kazemieh.common.model.Source
import com.kazemieh.common.model.TransactionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExpenseReviewTest {
    private val source = Source(1, "A", 13_330_000, colorId = 1, iconId = 1)
    private val draft = AddTransactionState(source = source, amount = "480000")

    @Test
    fun usesAccountBalanceAndAllowsNegativeResults() {
        assertEquals(12_850_000L, draft.balanceAfterExpense("IRT"))
        assertEquals(-480_000L, draft.copy(source = source.copy(balance = 0)).balanceAfterExpense("IRT"))
        assertEquals(13_330_000L, source.balance)
    }

    @Test
    fun avoidsInvalidAndAmbiguousPreviews() {
        assertNull(draft.balanceAfterExpense("IRR"))
        assertNull(draft.copy(transactionType = TransactionType.TRANSFER).balanceAfterExpense("IRT"))
        assertNull(draft.copy(source = null).balanceAfterExpense("IRT"))
        assertNull(draft.copy(source = source.copy(balance = Long.MIN_VALUE)).balanceAfterExpense("IRT"))
        listOf("", "bad", "0", "-1").forEach { assertNull(draft.copy(amount = it).balanceAfterExpense("IRT")) }
    }
}

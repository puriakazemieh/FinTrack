package com.kazemieh.goals.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoalContributionTest {
    @Test
    fun rejectsMissingAndNonPositiveAmounts() {
        for (input in listOf(null, 0L, -1L, Long.MIN_VALUE)) {
            assertNull(balanceAfterContribution(22_000_000L, input))
        }
    }

    @Test
    fun preservesExactBalanceAndRejectsOverflow() {
        assertEquals(23_000_000L, balanceAfterContribution(22_000_000L, 1_000_000L))
        assertEquals(Long.MAX_VALUE, balanceAfterContribution(Long.MAX_VALUE - 1, 1L))
        assertNull(balanceAfterContribution(Long.MAX_VALUE - 1, 2L))
    }
}

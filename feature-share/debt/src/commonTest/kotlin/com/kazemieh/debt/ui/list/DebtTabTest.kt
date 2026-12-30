package com.kazemieh.debt.ui.list

import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtType
import kotlin.test.Test
import kotlin.test.assertEquals

class DebtTabTest {
    @Test
    fun settledDebtsOfEitherTypeLeaveOpenTabsAndRemainInAll() {
        for (type in DebtType.entries) {
            val debt = Debt(personId = 1, amount = 100, type = type)
            val open = if (type == DebtType.OWED_BY_ME) DebtTab.PAYABLE else DebtTab.RECEIVABLE
            assertEquals(listOf(DebtTab.ALL, open), DebtTab.entries.filter { it.accepts(debt) })
            assertEquals(
                listOf(DebtTab.ALL, DebtTab.SETTLED),
                DebtTab.entries.filter { it.accepts(debt.copy(isSettled = true)) }
            )
        }
    }
}

package com.kazemieh.designsystem

import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.component.surface.monthWindow
import com.kazemieh.designsystem.component.surface.monthlyTotal
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class MonthlyActivityTest {
    @Test
    fun bothCalendarsRollOverAtMidnight() {
        val gregorian = monthWindow(Instant.parse("2026-12-30T12:00:00Z"), CalendarSystem.GREGORIAN, TimeZone.UTC)
        assertEquals(Instant.parse("2027-01-01T00:00:00Z").toEpochMilliseconds(), gregorian.last + 1)
        val jalali = monthWindow(Instant.parse("2025-03-19T12:00:00Z"), CalendarSystem.JALALI, TimeZone.UTC)
        assertEquals(Instant.parse("2025-03-21T00:00:00Z").toEpochMilliseconds(), jalali.last + 1)
    }

    @Test
    fun onlySelectedCurrencyTypeAndMonthContribute() {
        val expense = Transaction(id = 1, amount = 100, sourceId = 1, categoryId = 6, type = TransactionType.EXPENSE, timeStamp = 10)
        val rows = sequenceOf(expense, expense.copy(timeStamp = 9), expense.copy(timeStamp = 20),
            expense.copy(type = TransactionType.INCOME), expense.copy(currencyCode = "IRR"))
        assertEquals(100L, monthlyTotal(rows, TransactionType.EXPENSE, "IRT", 10L..19L))
        assertNull(monthlyTotal(sequenceOf(expense, expense.copy(amount = Long.MAX_VALUE)), TransactionType.EXPENSE, "IRT", 10L..19L))
    }
}

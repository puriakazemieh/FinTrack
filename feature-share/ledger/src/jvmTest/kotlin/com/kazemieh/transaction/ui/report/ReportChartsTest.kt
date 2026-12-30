package com.kazemieh.transaction.ui.report

import kotlinx.coroutines.test.runTest
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.domain.usecase.MonthlyCashflow
import com.kazemieh.domain.usecase.MonthlyTrendPoint
import kotlin.test.Test
import kotlin.test.assertEquals

class ReportChartsTest {
    private val timestamp = 1_755_000_000_000L
    private val date = PersianDateTime.parse(timestamp)
    private val months = (1..12).map { MonthlyTrendPoint(date.year, it, it.toString(), 500, 300) }
    private val calendar = MonthlyCashflow(date.year, date.month, "", 31, 0, mapOf(1 to 200L))

    @Test
    fun filteredSeriesExcludesTransfersAndIncludesRowsBeyondFirstPage() = runTest {
        val expense = Transaction(
            id = 1, amount = 10, categoryId = 1, sourceId = 1,
            timeStamp = timestamp, type = TransactionType.EXPENSE
        )
        val rows = List(25) { expense.copy(id = it.toLong()) } + listOf(
            expense.copy(id = 30, amount = 450, type = TransactionType.INCOME),
            expense.copy(id = 31, amount = 600, type = TransactionType.TRANSFER)
        )
        val offsets = mutableListOf<Int>()
        val result = accumulateReportCharts(months, calendar, 9) { offset ->
            offsets.add(offset)
            rows.drop(offset).take(9)
        }
        assertEquals(listOf(0, 9, 18, 27), offsets)
        assertEquals(12, result.trend.size)
        assertEquals(450L, result.trend.sumOf { it.income })
        assertEquals(250L, result.trend.sumOf { it.expense })
        assertEquals(mapOf(date.day to 200L), result.calendar?.netByDay)
    }

    @Test
    fun emptyResultClearsAllPriorChartValues() = runTest {
        val result = accumulateReportCharts(months, calendar, 9) { emptyList() }
        assertEquals(0L, result.trend.sumOf { it.income + it.expense })
        assertEquals(emptyMap(), result.calendar?.netByDay)
    }
}

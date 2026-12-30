package com.kazemieh.transaction.ui.report

import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.domain.usecase.MonthlyCashflow
import com.kazemieh.domain.usecase.MonthlyTrendPoint

internal data class ReportCharts(
    val trend: List<MonthlyTrendPoint> = emptyList(),
    val calendar: MonthlyCashflow? = null
)

/** Keep the domain calendar and its zero-activity months, replacing totals with the filtered series. */
internal suspend fun accumulateReportCharts(
    months: List<MonthlyTrendPoint>,
    calendar: MonthlyCashflow,
    batchSize: Int,
    readBatch: suspend (offset: Int) -> List<Transaction>
): ReportCharts {
    require(batchSize > 0)
    val income = mutableMapOf<Pair<Int, Int>, Long>()
    val expenses = mutableMapOf<Pair<Int, Int>, Long>()
    val days = mutableMapOf<Int, Long>()
    var offset = 0
    while (true) {
        val transactions = readBatch(offset)
        for (transaction in transactions) {
            val totals = when (transaction.type) {
                TransactionType.INCOME -> income
                TransactionType.EXPENSE -> expenses
                else -> continue
            }
            val date = PersianDateTime.parse(transaction.timeStamp)
            val key = date.year to date.month
            totals[key] = totals.getOrElse(key) { 0L } + transaction.amount
            if (date.year == calendar.year && date.month == calendar.month) {
                val delta = if (transaction.type == TransactionType.INCOME) transaction.amount else -transaction.amount
                days[date.day] = days.getOrElse(date.day) { 0L } + delta
            }
        }
        if (transactions.size < batchSize) break
        offset += transactions.size
    }
    return ReportCharts(
        trend = months.map {
            val key = it.year to it.month
            it.copy(income = income[key] ?: 0L, expense = expenses[key] ?: 0L)
        },
        calendar = calendar.copy(netByDay = days)
    )
}

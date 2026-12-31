package com.kazemieh.installment.ui

import com.kazemieh.common.model.Installment
import com.kazemieh.common.model.InstallmentFrequency
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.common.persiandatetime.extensions.plus
import com.kazemieh.common.persiandatetime.extensions.toEpochMilliseconds
import com.kazemieh.common.toPersianPrice
import com.kazemieh.money.CurrencyProvider
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone

data class InstallmentDisplayInfo(
    val paidCount: Int,
    val remainingCount: Int,
    val progress: Float,
    val percentage: Int,
    val currencySymbol: String,
    val installmentAmount: Long
) {
    /** Formats at the display site so live changes to [com.kazemieh.common.MoneyPrivacy.maskAmounts] apply immediately. */
    fun formattedAmount(): String = "${installmentAmount.toPersianPrice()} $currencySymbol"
}

data class InstallmentCurrencyTotal(
    val currencyCode: String,
    val currencySymbol: String,
    val totalAmount: Long
) {
    /** Formats at the display site so live changes to [com.kazemieh.common.MoneyPrivacy.maskAmounts] apply immediately. */
    fun formattedTotal(): String = totalAmount.toPersianPrice()
}

internal fun resolveInstallmentCurrencySymbol(currencyCode: String): String =
    CurrencyProvider.allCurrencies
        .firstOrNull { it.code.equals(currencyCode, ignoreCase = true) }
        ?.symbol
        ?: currencyCode

internal fun summarizeInstallmentTotalsByCurrency(
    installments: List<Installment>
): List<InstallmentCurrencyTotal> {
    if (installments.isEmpty()) return emptyList()
    return installments
        .distinctBy { it.id }
        .groupBy { it.currencyCode.uppercase() }
        .map { (code, group) ->
            val sum = group.sumOf { it.totalAmount }
            val symbol = resolveInstallmentCurrencySymbol(code)
            InstallmentCurrencyTotal(
                currencyCode = code,
                currencySymbol = symbol,
                totalAmount = sum
            )
        }
}

internal val Installment.remainingLoanBalance: Long
    get() = (totalAmount - paidInstallments.toLong() * installmentAmount).coerceAtLeast(0L)

internal fun Installment.toDisplayInfo(): InstallmentDisplayInfo {
    val total = totalInstallments.coerceAtLeast(0)
    val paid = if (isCompleted) total else paidInstallments.coerceIn(0, total)
    val remaining = (total - paid).coerceAtLeast(0)
    val progress = if (total > 0) (paid.toFloat() / total).coerceIn(0f, 1f) else 0f
    val percentage = (progress * 100).toInt()
    val symbol = resolveInstallmentCurrencySymbol(currencyCode)

    return InstallmentDisplayInfo(
        paidCount = paid,
        remainingCount = remaining,
        progress = progress,
        percentage = percentage,
        currencySymbol = symbol,
        installmentAmount = installmentAmount
    )
}

internal enum class ScheduleRowStatus {
    PAID,
    PAYABLE,
    UPCOMING
}

internal data class InstallmentScheduleRow(
    val number: Int,
    val dueDate: Long,
    val amount: Long,
    val status: ScheduleRowStatus
)

internal fun buildFullInstallmentSchedule(
    installment: Installment,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): List<InstallmentScheduleRow> {
    val total = installment.totalInstallments.coerceAtLeast(0)
    if (total == 0) return emptyList()
    val paid = if (installment.isCompleted) total else installment.paidInstallments.coerceIn(0, total)
    var historicalDate = installment.startDate
    var upcomingDate = installment.nextDueDate

    fun advance(date: Long): Long {
        val parsed = PersianDateTime.parse(date, timeZone)
        val next = when (installment.frequency) {
            InstallmentFrequency.DAILY -> parsed.plus(1, DateTimeUnit.DAY)
            InstallmentFrequency.WEEKLY -> parsed.plus(7, DateTimeUnit.DAY)
            InstallmentFrequency.MONTHLY -> parsed.plus(1, DateTimeUnit.MONTH)
            InstallmentFrequency.YEARLY -> parsed.plus(1, DateTimeUnit.YEAR)
        }
        return next.toEpochMilliseconds(timeZone)
    }

    return List(total) { index ->
        val number = index + 1
        val status = when {
            index < paid -> ScheduleRowStatus.PAID
            index == paid && !installment.isCompleted -> ScheduleRowStatus.PAYABLE
            else -> ScheduleRowStatus.UPCOMING
        }
        val rowDate = if (index < paid) {
            val d = historicalDate
            historicalDate = advance(historicalDate)
            d
        } else {
            val d = upcomingDate
            upcomingDate = advance(upcomingDate)
            d
        }
        InstallmentScheduleRow(
            number = number,
            dueDate = rowDate,
            amount = installment.installmentAmount,
            status = status
        )
    }
}

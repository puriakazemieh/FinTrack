package com.kazemieh.installment.ui

import com.kazemieh.common.model.Installment
import com.kazemieh.common.toPersianPrice
import com.kazemieh.money.CurrencyProvider

data class InstallmentDisplayInfo(
    val paidCount: Int,
    val remainingCount: Int,
    val progress: Float,
    val percentage: Int,
    val currencySymbol: String,
    val formattedAmount: String
)

data class InstallmentCurrencyTotal(
    val currencyCode: String,
    val currencySymbol: String,
    val totalAmount: Long,
    val formattedTotal: String
)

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
                totalAmount = sum,
                formattedTotal = sum.toPersianPrice()
            )
        }
}

internal fun Installment.toDisplayInfo(): InstallmentDisplayInfo {
    val total = totalInstallments.coerceAtLeast(0)
    val paid = if (isCompleted) total else paidInstallments.coerceIn(0, total)
    val remaining = (total - paid).coerceAtLeast(0)
    val progress = if (total > 0) (paid.toFloat() / total).coerceIn(0f, 1f) else 0f
    val percentage = (progress * 100).toInt()
    val symbol = resolveInstallmentCurrencySymbol(currencyCode)
    val formattedAmount = "${installmentAmount.toPersianPrice()} $symbol"

    return InstallmentDisplayInfo(
        paidCount = paid,
        remainingCount = remaining,
        progress = progress,
        percentage = percentage,
        currencySymbol = symbol,
        formattedAmount = formattedAmount
    )
}

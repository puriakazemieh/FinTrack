package com.kazemieh.designsystem.component

import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.currency_toman_full
import fintrack.core.designsystem.generated.resources.currency_rial_full
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.number_digits
import org.jetbrains.compose.resources.stringResource

val LocalPersianDigits = androidx.compose.runtime.staticCompositionLocalOf<Boolean?> { null }

/** Counts follow the same resource locale as their surrounding labels. */
@Composable
fun localizedInteger(value: Int): String = localizedDigits(value.toString())

@Composable
fun localizedDigits(value: String): String {
    val digits = when (LocalPersianDigits.current) {
        true -> "۰۱۲۳۴۵۶۷۸۹"
        false -> "0123456789"
        null -> stringResource(Res.string.number_digits).takeIf { it.length == 10 } ?: "0123456789"
    }
    return buildString(value.length) {
        for (char in value) {
            val index = char.digitToIntOrNull()
            append(if (index == null) char else digits[index])
        }
    }
}

@Composable
fun localizedCurrencyUnit(currency: Currency = LocalCurrency.current): String = when (currency.code) {
    Currency.TOMAN.code -> stringResource(Res.string.currency_toman_full)
    Currency.RIAL.code -> stringResource(Res.string.currency_rial_full)
    else -> currency.symbol
}

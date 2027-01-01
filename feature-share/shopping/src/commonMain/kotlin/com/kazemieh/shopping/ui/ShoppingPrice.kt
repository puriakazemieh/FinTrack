package com.kazemieh.shopping.ui

import androidx.compose.runtime.Composable
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.PersianNumberTransformation
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.money.Currency

internal fun shoppingDecimalInput(input: String, maxWholeDigits: Int, maxFractionDigits: Int): String? {
    val normalized = buildString {
        for (character in input) {
            when {
                character.isDigit() -> append(character.digitToInt())
                character == '.' || character == '٫' -> append('.')
                character == ',' || character == '٬' -> Unit
                else -> return null
            }
        }
    }
    if (normalized.count { it == '.' } > 1 || normalized.substringBefore('.').length > maxWholeDigits ||
        normalized.substringAfter('.', "").length > maxFractionDigits) return null
    return normalized
}

internal fun shoppingPriceTransformation(text: String) =
    if ('.' in text) PersianNumberTransformation() else NumberCommaTransformation()

internal fun Double.toEntryText(): String {
    val number = toString()
    val mantissa = number.substringBefore('E').substringBefore('e')
    val exponent = number.substringAfter('E', number.substringAfter('e', "0")).toIntOrNull() ?: 0
    if (exponent == 0) return mantissa.removeSuffix(".0")
    val unsigned = mantissa.removePrefix("-")
    val digits = unsigned.replace(".", "")
    val decimalPoint = unsigned.substringBefore('.').length + exponent
    val plain = when {
        decimalPoint <= 0 -> "0." + "0".repeat(-decimalPoint) + digits
        decimalPoint >= digits.length -> digits.padEnd(decimalPoint, '0')
        else -> digits.take(decimalPoint) + "." + digits.drop(decimalPoint)
    }
    val trimmed = if ('.' in plain) plain.trimEnd('0').trimEnd('.') else plain
    return if (mantissa.startsWith('-')) "-$trimmed" else trimmed
}

@Composable
internal fun shoppingNumber(value: Double): String {
    val entry = value.toEntryText()
    val whole = entry.substringBefore('.')
    val grouped = whole.toLongOrNull()?.toPersianPrice() ?: whole
    val fraction = entry.substringAfter('.', "").take(8).trimEnd('0')
    return localizedDigits(if (fraction.isEmpty()) grouped else "$grouped.$fraction")
}

@Composable
internal fun shoppingMoney(value: Double, currencyCode: String): String {
    if (LocalHideBalance.current) return "••••••"
    return shoppingNumber(value) + " " + localizedCurrencyUnit(Currency.valueOf(currencyCode))
}

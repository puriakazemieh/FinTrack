package com.kazemieh.common

/**
 * Extension for Left-to-Right Mark to fix layout issues with RTL languages and symbols.
 */
fun String.withLRM(): String = "\u200E$this"

/**
 * Converts English digits to Persian digits.
 */
fun String.toPersianDigits(): String = this.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
fun Long.toPersianDigits(): String = toString().toPersianDigits()
fun Int.toPersianDigits(): String = toLong().toPersianDigits()

/**
 * Converts Persian/Arabic digits to English digits.
 */
fun String.toEnglishDigits(): String {
    var result = this
    val persianDigits = arrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val arabicDigits = arrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    for (i in 0..9) {
        result = result.replace(persianDigits[i], '0' + i)
        result = result.replace(arabicDigits[i], '0' + i)
    }
    return result
}

/**
 * Formats a number with comma separators every 3 digits.
 * Example: 1250000 -> 1,250,000
 */
fun String.separateWithCommas(): String {
    val sign = firstOrNull()?.takeIf { it == '-' || it == '+' || it == '−' }?.toString().orEmpty()
    val magnitude = drop(sign.length)
    val integer = magnitude.substringBefore('.')
    return sign + integer.reversed().chunked(3).joinToString(",").reversed() + magnitude.drop(integer.length)
}
fun Long.separateWithCommas(): String = toString().separateWithCommas()
fun Int.separateWithCommas(): String = toString().separateWithCommas()

/**
 * Formats a value as a currency/price with Persian digits and comma separators.
 * Example: 1250000 -> ۱,۲۵۰,۰۰۰
 */
fun Long.toPersianPrice(): String =
    if (MoneyPrivacy.maskAmounts) "••••••" else separateWithCommas().toPersianDigits()
fun Int.toPersianPrice(): String = toLong().toPersianPrice()
fun String.toPersianPrice(): String = separateWithCommas().toPersianDigits()

/**
 * Formats a value with a sign (+/-), Persian digits, and comma separators.
 * Useful for displaying transaction amounts or balance changes.
 */
fun Long.toSignedPersianPrice(): String {
    if (this == 0L) return "۰"
    val magnitude = if (MoneyPrivacy.maskAmounts) "••••••" else toString().removePrefix("-").toPersianPrice()
    val sign = if (this < 0) "-" else "+"
    return "$sign $magnitude".withLRM()
}
fun Int.toSignedPersianPrice(): String = toLong().toSignedPersianPrice()

/**
 * Helper to safely unwrap two nullable objects.
 */
inline fun <T1 : Any, T2 : Any, R : Any> safeLet(p1: T1?, p2: T2?, block: (T1, T2) -> R?): R? {
    return if (p1 != null && p2 != null) block(p1, p2) else null
}

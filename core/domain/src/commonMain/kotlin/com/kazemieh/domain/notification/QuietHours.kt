package com.kazemieh.domain.notification

import com.kazemieh.common.toEnglishDigits

/** Parses an `HH:mm` clock string (ASCII or Persian/Arabic digits) into minutes since midnight. */
fun parseQuietHourMinutes(value: String): Int? {
    val parts = value.toEnglishDigits().trim().split(':')
    if (parts.size != 2) return null
    val hour = parts[0].trim().toIntOrNull() ?: return null
    val minute = parts[1].trim().toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

/** Returns true when quiet hours are enabled and [currentMinuteOfDay] falls in `[startHm, endHm)`. */
fun isWithinQuietHours(
    enabled: Boolean,
    startHm: String,
    endHm: String,
    currentMinuteOfDay: Int
): Boolean {
    if (!enabled || currentMinuteOfDay !in 0 until 24 * 60) return false
    val start = parseQuietHourMinutes(startHm) ?: return false
    val end = parseQuietHourMinutes(endHm) ?: return false
    if (start == end) return false
    return if (start < end) {
        currentMinuteOfDay in start until end
    } else {
        currentMinuteOfDay >= start || currentMinuteOfDay < end
    }
}

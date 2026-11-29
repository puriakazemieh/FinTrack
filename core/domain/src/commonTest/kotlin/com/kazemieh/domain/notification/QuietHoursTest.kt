package com.kazemieh.domain.notification

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuietHoursTest {
    @Test
    fun parsesAsciiAndPersianHours() {
        assertEquals(22 * 60, parseQuietHourMinutes("22:00"))
        assertEquals(8 * 60 + 5, parseQuietHourMinutes("۰۸:۰۵"))
        assertNull(parseQuietHourMinutes("25:00"))
        assertNull(parseQuietHourMinutes("invalid"))
    }

    @Test
    fun disabledQuietHoursNeverSuppress() {
        assertFalse(isWithinQuietHours(false, "22:00", "08:00", 23 * 60))
        assertFalse(isWithinQuietHours(false, "00:00", "23:59", 12 * 60))
    }

    @Test
    fun overnightQuietHoursRespectWrapAroundBoundaries() {
        assertTrue(isWithinQuietHours(true, "22:00", "08:00", 22 * 60))
        assertTrue(isWithinQuietHours(true, "22:00", "08:00", 23 * 60 + 59))
        assertTrue(isWithinQuietHours(true, "22:00", "08:00", 0))
        assertTrue(isWithinQuietHours(true, "22:00", "08:00", 7 * 60 + 59))
        assertFalse(isWithinQuietHours(true, "22:00", "08:00", 8 * 60))
        assertFalse(isWithinQuietHours(true, "22:00", "08:00", 15 * 60))
    }

    @Test
    fun sameDayQuietHoursRespectHalfOpenRangeAndInvalidInputs() {
        assertTrue(isWithinQuietHours(true, "09:00", "17:00", 9 * 60))
        assertTrue(isWithinQuietHours(true, "09:00", "17:00", 16 * 60 + 59))
        assertFalse(isWithinQuietHours(true, "09:00", "17:00", 17 * 60))
        assertFalse(isWithinQuietHours(true, "09:00", "17:00", 8 * 60 + 59))
        assertFalse(isWithinQuietHours(true, "22:00", "22:00", 22 * 60))
        assertFalse(isWithinQuietHours(true, "bad", "08:00", 2 * 60))
    }
}

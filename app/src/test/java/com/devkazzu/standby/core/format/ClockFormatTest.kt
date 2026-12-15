package com.devkazzu.standby.core.format

import com.devkazzu.standby.domain.model.StandbySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class ClockFormatTest {
    private val sample = ZonedDateTime.of(2026, 12, 14, 0, 5, 9, 0, ZoneId.of("UTC"))

    @Test
    fun formatsTwelveHourTimeWithMeridiem() {
        assertEquals("12:05 AM", formatClockTime(sample, use24Hour = false, showSeconds = false, locale = Locale.US))
        assertEquals("12:05:09 AM", formatClockTime(sample, use24Hour = false, showSeconds = true, locale = Locale.US))
    }

    @Test
    fun formatsTwentyFourHourTimeAndSeconds() {
        assertEquals("00:05", formatClockTime(sample, use24Hour = true, showSeconds = false, locale = Locale.US))
        assertEquals("00:05:09", formatClockTime(sample, use24Hour = true, showSeconds = true, locale = Locale.US))
    }

    @Test
    fun formatsDateFromTheRequestedZonedTime() {
        assertEquals("Monday, 14 December", formatClockDate(sample, Locale.US))
    }

    @Test
    fun supportsNightWindowsThatCrossMidnight() {
        assertTrue(isWithinNightWindow(currentMinute = 23 * 60, startMinute = 22 * 60, endMinute = 7 * 60))
        assertTrue(isWithinNightWindow(currentMinute = 6 * 60 + 59, startMinute = 22 * 60, endMinute = 7 * 60))
        assertFalse(isWithinNightWindow(currentMinute = 12 * 60, startMinute = 22 * 60, endMinute = 7 * 60))
    }

    @Test
    fun equalNightTimesAreTreatedAsDisabledWindow() {
        assertFalse(isWithinNightWindow(currentMinute = 22 * 60, startMinute = 22 * 60, endMinute = 22 * 60))
    }

    @Test
    fun nightModeRespectsTheEnabledSetting() {
        val enabled = StandbySettings(nightModeEnabled = true)
        val disabled = enabled.copy(nightModeEnabled = false)
        assertTrue(isNightModeActive(enabled, sample))
        assertFalse(isNightModeActive(disabled, sample))
    }
}

package com.devkazzu.standby.core.format

import com.devkazzu.standby.domain.model.StandbySettings
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun resolveZone(zoneId: String): ZoneId = try {
    if (zoneId == "system") ZoneId.systemDefault() else ZoneId.of(zoneId)
} catch (_: Exception) {
    ZoneId.systemDefault()
}

fun nowInZone(zoneId: String, instant: Instant = Instant.now()): ZonedDateTime =
    instant.atZone(resolveZone(zoneId))

fun formatClockTime(
    time: ZonedDateTime,
    use24Hour: Boolean,
    showSeconds: Boolean,
    locale: Locale = Locale.getDefault(),
): String {
    val pattern = when {
        use24Hour && showSeconds -> "HH:mm:ss"
        use24Hour -> "HH:mm"
        showSeconds -> "h:mm:ss a"
        else -> "h:mm a"
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(time)
}

fun formatClockDate(time: ZonedDateTime, locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern("EEEE, d MMMM", locale).format(time)

fun isWithinNightWindow(currentMinute: Int, startMinute: Int, endMinute: Int): Boolean {
    val now = currentMinute.coerceIn(0, 1439)
    val start = startMinute.coerceIn(0, 1439)
    val end = endMinute.coerceIn(0, 1439)
    if (start == end) return false
    return if (start < end) now in start until end else now >= start || now < end
}

fun isNightModeActive(settings: StandbySettings, time: ZonedDateTime): Boolean {
    if (!settings.nightModeEnabled) return false
    return isWithinNightWindow(
        currentMinute = time.hour * 60 + time.minute,
        startMinute = settings.nightStartMinutes,
        endMinute = settings.nightEndMinutes,
    )
}

/** Time until the next whole second/minute boundary, avoiding a fixed-rate drift loop. */
fun delayToNextClockTick(time: ZonedDateTime, showSeconds: Boolean): Long {
    val millisIntoMinute = time.second * 1_000L + time.nano / 1_000_000L
    return if (showSeconds) {
        (1_000L - time.nano / 1_000_000L).coerceAtLeast(50L)
    } else {
        (60_000L - millisIntoMinute).coerceAtLeast(100L)
    }
}

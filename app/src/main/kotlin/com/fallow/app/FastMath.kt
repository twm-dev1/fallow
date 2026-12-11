package com.fallow.app

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Elapsed time is always a difference of timestamps. Nothing here schedules work. */
object FastMath {
    fun elapsedMillis(start: Long, end: Long): Long = (end - start).coerceAtLeast(0L)

    fun currentDryMillis(start: Long, now: Long, sipTimes: List<Long>): Long {
        val end = maxOf(now, start)
        val anchor = sipTimes.filter { it in start..end }.maxOrNull() ?: start
        return (end - anchor).coerceAtLeast(0L)
    }

    fun longestDryMillis(start: Long, end: Long, sipTimes: List<Long>): Long {
        if (end <= start) return 0L
        val cuts = sipTimes.filter { it in start until end }.distinct().sorted()
        var longest = 0L
        var cursor = start
        for (cut in cuts) {
            longest = maxOf(longest, cut - cursor)
            cursor = cut
        }
        longest = maxOf(longest, end - cursor)
        return longest
    }

    fun formatElapsed(millis: Long): String {
        val totalSeconds = millis.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return "%02d:%02d:%02d".format(hours, minutes, seconds)
    }

    fun formatHoursMinutes(millis: Long): String {
        val totalSeconds = millis.coerceAtLeast(0L) / 1000L
        if (totalSeconds < 60L) return "${totalSeconds}s"
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        return when {
            hours > 0L && minutes == 0L -> "${hours}h"
            hours > 0L -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    fun spokenElapsed(millis: Long): String {
        val totalMinutes = millis.coerceAtLeast(0L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return "$hours hours $minutes minutes"
    }

    fun parseKilogramsToGrams(text: String): Int? {
        val normalized = text.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized.count { it == '.' } > 1) return null
        val value = normalized.toDoubleOrNull() ?: return null
        if (value !in 20.0..400.0) return null
        return (value * 1000.0).roundToInt()
    }

    fun formatKilograms(grams: Int): String {
        val tenths = (grams + 50) / 100
        return "${tenths / 10}.${tenths % 10}"
    }

    fun formatClock(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(CLOCK)

    fun formatDay(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(DAY)

    private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")
    private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM")
}

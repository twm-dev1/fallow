package com.fallow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FastMathTest {
    private val hour = 3_600_000L

    @Test
    fun dryFastWithNoWaterIsTheWholeFast() {
        val start = 0L
        val now = 14 * hour
        assertEquals(now, FastMath.currentDryMillis(start, now, emptyList()))
        assertEquals(now, FastMath.longestDryMillis(start, now, emptyList()))
    }

    @Test
    fun waterEndsTheCurrentDryStretchAndKeepsTheEarlierOne() {
        val start = 0L
        val sip = 10 * hour
        val now = 12 * hour
        assertEquals(2 * hour, FastMath.currentDryMillis(start, now, listOf(sip)))
        assertEquals(10 * hour, FastMath.longestDryMillis(start, now, listOf(sip)))
    }

    @Test
    fun sipsOutsideTheFastAreIgnored() {
        val start = 5 * hour
        val now = 8 * hour
        val sips = listOf(hour, 6 * hour, 20 * hour)
        assertEquals(2 * hour, FastMath.currentDryMillis(start, now, sips))
        assertEquals(2 * hour, FastMath.longestDryMillis(start, now, sips))
    }

    @Test
    fun elapsedFormatCountsPastTwentyFourHours() {
        assertEquals("00:00:00", FastMath.formatElapsed(0))
        assertEquals("00:01:01", FastMath.formatElapsed(61_000))
        assertEquals("36:00:00", FastMath.formatElapsed(36 * hour))
        assertEquals("16h 4m", FastMath.formatHoursMinutes(16 * hour + 4 * 60_000))
        assertEquals("16h", FastMath.formatHoursMinutes(16 * hour))
        assertEquals("22s", FastMath.formatHoursMinutes(22_000))
    }

    @Test
    fun weightParsingStaysInAHumanRange() {
        assertEquals(72_400, FastMath.parseKilogramsToGrams("72.4"))
        assertEquals(72_400, FastMath.parseKilogramsToGrams("72,4"))
        assertEquals(72_000, FastMath.parseKilogramsToGrams("72"))
        assertNull(FastMath.parseKilogramsToGrams(""))
        assertNull(FastMath.parseKilogramsToGrams("10"))
        assertNull(FastMath.parseKilogramsToGrams("500"))
        assertEquals("72.4", FastMath.formatKilograms(72_400))
        assertEquals("72.5", FastMath.formatKilograms(72_450))
    }
}

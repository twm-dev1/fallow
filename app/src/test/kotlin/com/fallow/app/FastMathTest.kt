package com.fallow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FastMathTest {
    private val hour = 3_600_000L

    @Test
    fun noDryIntervalMeansNotDry() {
        val now = 14 * hour
        assertEquals(0L, FastMath.currentDryMillis(emptyList(), now))
        assertEquals(0L, FastMath.longestDryMillis(emptyList(), now))
    }

    @Test
    fun openDryIntervalCountsUntilNow() {
        val intervals = listOf(DryInterval(2 * hour, null))
        val now = 10 * hour
        assertEquals(8 * hour, FastMath.currentDryMillis(intervals, now))
        assertEquals(8 * hour, FastMath.longestDryMillis(intervals, now))
    }

    @Test
    fun longestClosedIntervalWinsAndAFinishedDryHasNoCurrentTime() {
        val intervals = listOf(
            DryInterval(0L, 5 * hour),
            DryInterval(6 * hour, 8 * hour),
        )
        val now = 10 * hour
        assertEquals(0L, FastMath.currentDryMillis(intervals, now))
        assertEquals(5 * hour, FastMath.longestDryMillis(intervals, now))
    }

    @Test
    fun openIntervalAfterALongerStretchShowsOnlyTheOpenOneAsCurrent() {
        val intervals = listOf(
            DryInterval(0L, 5 * hour),
            DryInterval(9 * hour, null),
        )
        val now = 10 * hour
        assertEquals(hour, FastMath.currentDryMillis(intervals, now))
        assertEquals(5 * hour, FastMath.longestDryMillis(intervals, now))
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
        assertEquals(72_400, FastMath.parseWeightToGrams("72.4", WeightUnit.Metric))
        assertEquals(72_400, FastMath.parseWeightToGrams("72,4", WeightUnit.Metric))
        assertEquals(72_000, FastMath.parseWeightToGrams("72", WeightUnit.Metric))
        assertNull(FastMath.parseWeightToGrams("", WeightUnit.Metric))
        assertNull(FastMath.parseWeightToGrams("10", WeightUnit.Metric))
        assertNull(FastMath.parseWeightToGrams("500", WeightUnit.Metric))
        assertEquals("72.4", FastMath.formatWeight(72_400, WeightUnit.Metric))
        assertEquals("72.5", FastMath.formatWeight(72_450, WeightUnit.Metric))
    }

    @Test
    fun imperialWeightConvertsThroughGrams() {
        val grams = FastMath.parseWeightToGrams("150", WeightUnit.Imperial)
        assertEquals(68_039, grams)
        assertEquals("150.0", FastMath.formatWeight(grams!!, WeightUnit.Imperial))
        assertEquals("159.6", FastMath.formatWeight(72_400, WeightUnit.Imperial))
        assertNull(FastMath.parseWeightToGrams("10", WeightUnit.Imperial))
        assertNull(FastMath.parseWeightToGrams("1000", WeightUnit.Imperial))
    }
}

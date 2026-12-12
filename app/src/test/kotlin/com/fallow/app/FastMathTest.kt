package com.fallow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class FastMathTest {
    private val hour = 3_600_000L

    @Test
    fun noDryIntervalMeansNotDry() {
        val now = 14 * hour
        assertEquals(0L, FastMath.currentDryMillis(emptyList(), now))
        assertEquals(0L, FastMath.longestDryMillis(emptyList(), now))
    }

    @Test
    fun openDryStartIsTheRunningInterval() {
        val closed = DryInterval(0L, 5 * hour)
        val open = DryInterval(6 * hour, null)
        assertEquals(6 * hour, FastMath.openDryStartedAt(listOf(closed, open)))
        assertNull(FastMath.openDryStartedAt(listOf(closed)))
        assertNull(FastMath.openDryStartedAt(emptyList()))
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
    fun stageFollowsTheClockInFourBroadSteps() {
        assertEquals(FastStage.Anabolic, FastMath.stage(0))
        assertEquals(FastStage.Anabolic, FastMath.stage(4 * hour - 1))
        assertEquals(FastStage.Catabolic, FastMath.stage(4 * hour))
        assertEquals(FastStage.Catabolic, FastMath.stage(16 * hour - 1))
        assertEquals(FastStage.Ketogenic, FastMath.stage(16 * hour))
        assertEquals(FastStage.Ketogenic, FastMath.stage(24 * hour - 1))
        assertEquals(FastStage.DeepKetogenic, FastMath.stage(24 * hour))
        assertEquals(FastStage.DeepKetogenic, FastMath.stage(72 * hour))
        assertEquals(4 * hour, FastMath.millisUntilNextStage(0))
        assertEquals(hour, FastMath.millisUntilNextStage(15 * hour))
        assertEquals(hour, FastMath.millisUntilNextStage(23 * hour))
        assertNull(FastMath.millisUntilNextStage(24 * hour))
        assertEquals(4 * hour, FastMath.millisUntilNextStage(-1))
        assertEquals(FastStage.Anabolic, FastMath.stage(-1))
    }

    @Test
    fun analogClockHandsFollowElapsedTimeOnATwelveHourFace() {
        assertHands(FastMath.clockHands(0), 0f, 0f, 0f)
        assertHands(FastMath.clockHands(-1_000), 0f, 0f, 0f)
        assertHands(FastMath.clockHands(30_000), 0.25f, 3f, 180f)
        assertHands(FastMath.clockHands(15 * 60_000), 7.5f, 90f, 0f)
        assertHands(FastMath.clockHands(3 * hour), 90f, 0f, 0f)
        assertHands(FastMath.clockHands(12 * hour), 0f, 0f, 0f)
        assertHands(FastMath.clockHands(14 * hour), 60f, 0f, 0f)
        assertHands(
            FastMath.clockHands(15 * hour + 30 * 60_000 + 30_000),
            105.25f,
            183f,
            180f,
        )
        assertEquals("14:00:00", FastMath.formatElapsed(14 * hour))
    }

    @Test
    fun completedFastsPlotOldestFirst() {
        val newer = FastSummary(2, 20 * hour, 50 * hour, 0L, 0L)
        val older = FastSummary(1, 0L, 10 * hour, 0L, 0L)
        assertEquals(
            listOf(10 * hour, 30 * hour),
            FastMath.completedFastMillisOldestFirst(listOf(newer, older)),
        )
        assertEquals(emptyList<Long>(), FastMath.completedFastMillisOldestFirst(emptyList()))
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
    fun weightDayDropsTheClock() {
        val zone = ZoneId.of("America/New_York")
        val afternoon = ZonedDateTime.of(2026, 12, 10, 21, 39, 0, 0, zone).toInstant().toEpochMilli()
        val midnight = ZonedDateTime.of(2026, 12, 10, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(midnight, FastMath.startOfDay(afternoon, zone))
        assertEquals(midnight, FastMath.startOfDay(midnight, zone))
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

    @Test
    fun activeStartCannotOverlapOrRunIntoTheFuture() {
        val now = 10 * hour
        val completed = listOf(0L to 4 * hour)
        assertFalse(FastMath.isValidActiveStart(11 * hour, now, completed))
        assertFalse(FastMath.isValidActiveStart(2 * hour, now, completed))
        assertTrue(FastMath.isValidActiveStart(4 * hour, now, completed))
        assertTrue(FastMath.isValidActiveStart(5 * hour, now, completed))
    }

    @Test
    fun pastFastMustEndAfterItStartsAndMissOtherFasts() {
        val now = 20 * hour
        val existing = listOf(10 * hour to 12 * hour)
        assertFalse(FastMath.isValidPastFast(11 * hour, 13 * hour, now, existing))
        assertFalse(FastMath.isValidPastFast(8 * hour, 8 * hour, now, existing))
        assertFalse(FastMath.isValidPastFast(1 * hour, 21 * hour, now, existing))
        assertTrue(FastMath.isValidPastFast(1 * hour, 9 * hour, now, existing))
        assertTrue(FastMath.isValidDryInside(1 * hour, 9 * hour, 2 * hour, 4 * hour))
        assertFalse(FastMath.isValidDryInside(1 * hour, 9 * hour, 0L, 2 * hour))
    }

    @Test
    fun statsUseCompletedFastsAndATwentyFourHourStreak() {
        val first = FastSummary(1, 0L, 16 * hour, 0L, 0L)
        val second = FastSummary(2, 20 * hour, 40 * hour, 0L, 0L)
        val third = FastSummary(3, 64 * hour, 80 * hour, 0L, 0L)
        val history = listOf(third, second, first)
        val during = FastMath.fastStats(history, null, 81 * hour)
        assertEquals(3, during.completedCount)
        assertEquals(20 * hour, during.longestMillis)
        assertEquals((16 + 20 + 16) * hour / 3, during.averageMillis)
        assertEquals(1, during.currentStreak)
        assertEquals(2, during.longestStreak)
        val lapsed = FastMath.fastStats(history, null, 80 * hour + 24 * hour)
        assertEquals(0, lapsed.currentStreak)
        assertEquals(2, lapsed.longestStreak)
        val open = FastRecord(4, 82 * hour, 16 * hour)
        val running = FastMath.fastStats(history, open, 87 * hour)
        assertEquals(3, running.completedCount)
        assertEquals(2, running.currentStreak)
        val onlyOpen = FastMath.fastStats(emptyList(), FastRecord(1, 0L, 0L), 5 * hour)
        assertEquals(0, onlyOpen.completedCount)
        assertEquals(0L, onlyOpen.averageMillis)
        assertEquals(1, onlyOpen.currentStreak)
        assertEquals(1, onlyOpen.longestStreak)
    }

    @Test
    fun ringFollowsTheGoalOrTheFirstDay() {
        assertEquals(0.5f, FastMath.ringFraction(12 * hour, 0L), 0.001f)
        assertEquals(1f, FastMath.ringFraction(30 * hour, 0L), 0.001f)
        assertEquals(0.5f, FastMath.ringFraction(8 * hour, 16 * hour), 0.001f)
        assertNull(FastMath.millisUntilGoal(8 * hour, 0L))
        assertEquals(8 * hour, FastMath.millisUntilGoal(8 * hour, 16 * hour))
        assertTrue(FastMath.millisUntilGoal(17 * hour, 16 * hour)!! < 0L)
        assertEquals(0L, FastPresets.orZero(12 * hour))
        assertEquals(16 * hour, FastPresets.orZero(16 * hour))
    }

    @Test
    fun monthMarksDaysAFastTouchesAndSkipsATouchingMidnight() {
        val zone = ZoneId.of("America/New_York")
        val start = ZonedDateTime.of(2026, 12, 10, 22, 0, 0, 0, zone).toInstant().toEpochMilli()
        val end = ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val midnight = ZonedDateTime.of(2026, 12, 12, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
        val evening = ZonedDateTime.of(2026, 12, 11, 22, 0, 0, 0, zone).toInstant().toEpochMilli()
        val today = ZonedDateTime.of(2026, 12, 12, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
        val cells = FastMath.monthCells(
            2026,
            12,
            listOf(start to end, evening to midnight),
            today,
            zone,
            DayOfWeek.MONDAY,
        )
        assertEquals(0, cells.first().day)
        assertEquals(1, cells[1].day)
        assertTrue(cells.first { it.day == 10 }.inFast)
        assertTrue(cells.first { it.day == 11 }.inFast)
        assertFalse(cells.first { it.day == 12 }.inFast)
        assertTrue(cells.first { it.day == 12 }.today)
        assertFalse(cells.first { it.day == 9 }.inFast)
        val window = FastMath.spanStart(today, 7, zone)
        val sixth = ZonedDateTime.of(2026, 12, 6, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(sixth, window)
    }

    private fun assertHands(hands: ClockHands, hourDegrees: Float, minute: Float, second: Float) {
        assertEquals(hourDegrees, hands.hourDegrees, 0.01f)
        assertEquals(minute, hands.minuteDegrees, 0.01f)
        assertEquals(second, hands.secondDegrees, 0.01f)
    }
}

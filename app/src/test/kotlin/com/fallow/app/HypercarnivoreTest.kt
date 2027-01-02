package com.fallow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class HypercarnivoreTest {
    private val zone = ZoneId.of("America/New_York")
    private val hour = FastPresets.HOUR

    private fun epoch(year: Int, month: Int, day: Int, h: Int = 0, m: Int = 0): Long =
        ZonedDateTime.of(year, month, day, h, m, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun schedulesMatchExpectedEatingAndFastingDays() {
        val three = HypercarnivoreSchedule.ThreePerWeek
        assertEquals(3, three.weeklyTarget)
        assertEquals(
            setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            three.eatingDays,
        )
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            three.fastingDays,
        )

        val two = HypercarnivoreSchedule.TwoPerWeek
        assertEquals(2, two.weeklyTarget)
        assertEquals(
            setOf(
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY,
                DayOfWeek.MONDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.FRIDAY,
            ),
            two.eatingDays,
        )
        assertEquals(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            two.fastingDays,
        )
    }

    @Test
    fun fortyFourHourPresetIsRegisteredAndQualifying() {
        assertTrue(FastPresets.isPreset(44 * hour))
        assertFalse(HypercarnivoreMath.isQualifyingFast(0L, 43 * hour + 59 * 60_000L))
        assertTrue(HypercarnivoreMath.isQualifyingFast(0L, 44 * hour))
        assertTrue(HypercarnivoreMath.isQualifyingFast(0L, 48 * hour))
    }

    @Test
    fun threePerWeekCountsThree44hFastsEndingWithinMondayToSunday() {
        // Week of Mon 2027-01-04 .. Sun 2027-01-10
        // Fast 1: Sun Jan 3 18:00 -> Tue Jan 5 14:00 (44h, covers Mon Jan 4)
        // Fast 2: Tue Jan 5 18:00 -> Thu Jan 7 14:00 (44h, covers Wed Jan 6)
        // Fast 3: Thu Jan 7 18:00 -> Sat Jan 9 14:00 (44h, covers Fri Jan 8)
        val f1 = FastSummary(1, epoch(2027, 1, 3, 18), epoch(2027, 1, 5, 14), 44 * hour, 0L)
        val f2 = FastSummary(2, epoch(2027, 1, 5, 18), epoch(2027, 1, 7, 14), 44 * hour, 0L)
        val f3 = FastSummary(3, epoch(2027, 1, 7, 18), epoch(2027, 1, 9, 14), 44 * hour, 0L)
        // Non-qualifying short fast on Sunday (16h)
        val shortFast = FastSummary(4, epoch(2027, 1, 9, 20), epoch(2027, 1, 10, 12), 16 * hour, 0L)

        val config = HypercarnivoreConfig(
            enabled = true,
            schedule = HypercarnivoreSchedule.ThreePerWeek,
            startedAt = epoch(2027, 1, 4, 0),
            targetWeeks = 4,
        )
        val now = epoch(2027, 1, 10, 16)
        val summary = HypercarnivoreMath.summarize(
            config = config,
            history = listOf(shortFast, f3, f2, f1),
            active = null,
            checkIns = listOf(
                CarnivoreCheckIn("2027-01-05", true),
                CarnivoreCheckIn("2027-01-07", true),
                CarnivoreCheckIn("2027-01-09", true),
                CarnivoreCheckIn("2027-01-10", true),
            ),
            now = now,
            zone = zone,
        )

        assertEquals(1, summary.weekNumber)
        assertEquals(3, summary.currentWeek.completed44hCount)
        assertTrue(summary.currentWeek.weekMet)
        assertEquals(1, summary.weeksWon)
        assertEquals(3, summary.totalQualifyingFasts)
        assertEquals(4, summary.strictCarnivoreDays)
        assertEquals(4, summary.loggedDietDays)
        assertEquals(100, summary.strictAdherencePercent)
        // Sun(strict), Sat(strict), Fri(44h fast), Thu(strict), Wed(44h fast), Tue(strict), Mon(44h fast) = 7 days!
        assertEquals(7, summary.strictDietStreak)

        val daysByDow = summary.currentWeek.days.associateBy { it.dayOfWeek }
        assertTrue(daysByDow[DayOfWeek.MONDAY]!!.fastCompleted44h)
        assertTrue(daysByDow[DayOfWeek.WEDNESDAY]!!.fastCompleted44h)
        assertTrue(daysByDow[DayOfWeek.FRIDAY]!!.fastCompleted44h)
        assertTrue(daysByDow[DayOfWeek.SATURDAY]!!.plannedEatingDay)
        assertFalse(daysByDow[DayOfWeek.MONDAY]!!.plannedEatingDay)
    }

    @Test
    fun twoPerWeekTracksTueThuFastsAndActivePast44hAndOffPlanBreaksStreak() {
        // Week of Mon 2027-01-04 .. Sun 2027-01-10
        // Fast 1: Mon Jan 4 18:00 -> Wed Jan 6 14:00 (44h, covers Tue Jan 5)
        val f1 = FastSummary(1, epoch(2027, 1, 4, 18), epoch(2027, 1, 6, 14), 44 * hour, 0L)
        // Active Fast 2: Wed Jan 6 18:00 -> currently Fri Jan 8 15:00 (45h active!)
        val active = FastRecord(2, epoch(2027, 1, 6, 18), 44 * hour)
        val now = epoch(2027, 1, 8, 15)

        val config = HypercarnivoreConfig(
            enabled = true,
            schedule = HypercarnivoreSchedule.TwoPerWeek,
            startedAt = epoch(2027, 1, 4, 0),
            targetWeeks = 8,
        )
        val summary = HypercarnivoreMath.summarize(
            config = config,
            history = listOf(f1),
            active = active,
            checkIns = listOf(
                CarnivoreCheckIn("2027-01-04", true),
                CarnivoreCheckIn("2027-01-06", false),
            ),
            now = now,
            zone = zone,
        )

        assertEquals(1, summary.currentWeek.completed44hCount)
        assertTrue(summary.currentWeek.activeReached44h)
        assertEquals(2, summary.currentWeek.effectiveCount)
        assertFalse(summary.currentWeek.weekMet)
        assertEquals(50, summary.strictAdherencePercent)
        assertTrue(summary.todayIsEatingDay) // Friday is an eating day in TwoPerWeek
        assertNull(summary.todayCarnivoreStatus)
        // Thursday was covered by active fast (>=16h), Wednesday was explicitly off-plan -> streak is 1 (Thu)
        assertEquals(1, summary.strictDietStreak)
    }

    @Test
    fun multiWeekCountsWeeksWonAcrossChallenge() {
        // Week 1: Mon Dec 28 2026 .. Sun Jan 3 2027 (2 fasts -> met for TwoPerWeek)
        // Week 2: Mon Jan 4 2027 .. Sun Jan 10 2027 (1 fast -> not met yet)
        val w1f1 = FastSummary(1, epoch(2026, 12, 28, 18), epoch(2026, 12, 30, 14), 44 * hour, 0L)
        val w1f2 = FastSummary(2, epoch(2026, 12, 30, 18), epoch(2027, 1, 1, 14), 44 * hour, 0L)
        val w2f1 = FastSummary(3, epoch(2027, 1, 4, 18), epoch(2027, 1, 6, 14), 44 * hour, 0L)

        val config = HypercarnivoreConfig(
            enabled = true,
            schedule = HypercarnivoreSchedule.TwoPerWeek,
            startedAt = epoch(2026, 12, 28, 0),
            targetWeeks = 4,
        )
        val summary = HypercarnivoreMath.summarize(
            config = config,
            history = listOf(w2f1, w1f2, w1f1),
            active = null,
            checkIns = emptyList(),
            now = epoch(2027, 1, 7, 12),
            zone = zone,
        )

        assertEquals(2, summary.weekNumber)
        assertEquals(1, summary.weeksWon)
        assertEquals(3, summary.totalQualifyingFasts)
        assertEquals(4, summary.recentWeeks.size)
        assertEquals(2, summary.recentWeeks[2].completed44hCount)
        assertEquals(1, summary.recentWeeks[3].completed44hCount)
    }
}

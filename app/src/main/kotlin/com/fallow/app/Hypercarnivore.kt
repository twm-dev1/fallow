package com.fallow.app

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * Weekly rhythm for the Hypercarnivore 44h fasting challenge.
 * Every schedule pairs multiple 44-hour fasts per week with a strict carnivore diet.
 */
enum class HypercarnivoreSchedule(
    val weeklyTarget: Int,
    val eatingDays: Set<DayOfWeek>,
    val fastingDays: Set<DayOfWeek>,
) {
    ThreePerWeek(
        weeklyTarget = 3,
        eatingDays = setOf(
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.THURSDAY,
        ),
        fastingDays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.FRIDAY,
        ),
    ),
    TwoPerWeek(
        weeklyTarget = 2,
        eatingDays = setOf(
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.FRIDAY,
        ),
        fastingDays = setOf(
            DayOfWeek.TUESDAY,
            DayOfWeek.THURSDAY,
        ),
    ),
    ;

    fun isEatingDay(day: DayOfWeek): Boolean = day in eatingDays

    fun isFastingDay(day: DayOfWeek): Boolean = day in fastingDays
}

data class HypercarnivoreConfig(
    val enabled: Boolean = false,
    val schedule: HypercarnivoreSchedule = HypercarnivoreSchedule.ThreePerWeek,
    val startedAt: Long = 0L,
    val targetWeeks: Int = 4,
) {
    companion object {
        val TARGET_WEEK_CHOICES = intArrayOf(4, 8, 12, 0)

        fun sanitizeTargetWeeks(weeks: Int): Int =
            if (weeks in TARGET_WEEK_CHOICES) weeks else 4
    }
}

/** Strict carnivore daily check-in keyed by ISO local date (YYYY-MM-DD). */
data class CarnivoreCheckIn(
    val day: String,
    val strict: Boolean,
)

data class ChallengeDayState(
    val date: LocalDate,
    val dayKey: String,
    val dayOfWeek: DayOfWeek,
    val plannedEatingDay: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val fastCompleted44h: Boolean,
    val inActiveFast: Boolean,
    val carnivoreStatus: Boolean?,
)

data class WeekChallengeProgress(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val completed44hCount: Int,
    val activeReached44h: Boolean,
    val targetCount: Int,
    val days: List<ChallengeDayState>,
) {
    val weekMet: Boolean get() = completed44hCount >= targetCount
    val effectiveCount: Int get() = completed44hCount + if (activeReached44h) 1 else 0
}

data class HypercarnivoreSummary(
    val config: HypercarnivoreConfig,
    val currentWeek: WeekChallengeProgress,
    val recentWeeks: List<WeekChallengeProgress>,
    val weekNumber: Int,
    val weeksWon: Int,
    val totalQualifyingFasts: Int,
    val strictCarnivoreDays: Int,
    val loggedDietDays: Int,
    val strictDietStreak: Int,
    val todayIsEatingDay: Boolean,
    val todayDayKey: String,
    val todayCarnivoreStatus: Boolean?,
) {
    val strictAdherencePercent: Int?
        get() = if (loggedDietDays <= 0) null else ((strictCarnivoreDays * 100.0) / loggedDietDays).roundToInt()

    val isChallengeComplete: Boolean
        get() = config.targetWeeks > 0 && weeksWon >= config.targetWeeks
}

/** Pure-Kotlin challenge calculations for Hypercarnivore 44h fasting mode. */
object HypercarnivoreMath {
    const val QUALIFYING_MILLIS: Long = 44 * FastPresets.HOUR
    private const val MIN_FAST_DAY_OVERLAP_MILLIS: Long = 12 * FastPresets.HOUR
    private const val FULL_FAST_DAY_OVERLAP_MILLIS: Long = 20 * FastPresets.HOUR

    fun isQualifyingFast(startedAt: Long, endedAt: Long): Boolean =
        FastMath.elapsedMillis(startedAt, endedAt) >= QUALIFYING_MILLIS

    fun isQualifyingFast(fast: FastSummary): Boolean =
        isQualifyingFast(fast.startedAt, fast.endedAt)

    fun dayKey(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()

    fun parseDayKey(day: String): LocalDate? = try {
        LocalDate.parse(day)
    } catch (_: Exception) {
        null
    }

    fun mondayOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun summarize(
        config: HypercarnivoreConfig,
        history: List<FastSummary>,
        active: FastRecord?,
        checkIns: List<CarnivoreCheckIn>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): HypercarnivoreSummary {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val currentMonday = mondayOf(today)
        val startDate = if (config.startedAt > 0L) {
            Instant.ofEpochMilli(config.startedAt).atZone(zone).toLocalDate()
        } else {
            today
        }
        val challengeStartMonday = mondayOf(startDate)
        val effectiveStartMonday = if (challengeStartMonday.isAfter(currentMonday)) {
            currentMonday
        } else {
            challengeStartMonday
        }

        val checkInMap = HashMap<LocalDate, Boolean>(checkIns.size)
        for (entry in checkIns) {
            val parsed = parseDayKey(entry.day) ?: continue
            checkInMap[parsed] = entry.strict
        }

        val qualifyingFasts = history.filter { isQualifyingFast(it) }

        val currentWeek = buildWeekProgress(
            weekStart = currentMonday,
            today = today,
            schedule = config.schedule,
            qualifyingFasts = qualifyingFasts,
            active = active,
            checkInMap = checkInMap,
            now = now,
            zone = zone,
        )

        val weekCountSinceStart =
            ChronoUnit.WEEKS.between(effectiveStartMonday, currentMonday).toInt().coerceAtLeast(0) + 1

        var weeksWon = 0
        var totalQualifyingInChallenge = 0
        val challengeStartMillis = effectiveStartMonday.atStartOfDay(zone).toInstant().toEpochMilli()
        for (fast in qualifyingFasts) {
            if (fast.endedAt >= challengeStartMillis) {
                totalQualifyingInChallenge++
            }
        }

        for (offset in 0 until weekCountSinceStart) {
            val wkStart = effectiveStartMonday.plusWeeks(offset.toLong())
            val wkEnd = wkStart.plusDays(6)
            val count = countQualifyingInWeek(qualifyingFasts, wkStart, wkEnd, zone)
            if (count >= config.schedule.weeklyTarget) {
                weeksWon++
            }
        }

        val recentWeeks = (3 downTo 0).map { weeksBack ->
            val wkStart = currentMonday.minusWeeks(weeksBack.toLong())
            if (wkStart == currentMonday) {
                currentWeek
            } else {
                buildWeekProgress(
                    weekStart = wkStart,
                    today = today,
                    schedule = config.schedule,
                    qualifyingFasts = qualifyingFasts,
                    active = null,
                    checkInMap = checkInMap,
                    now = now,
                    zone = zone,
                )
            }
        }

        var strictDays = 0
        var loggedDays = 0
        for ((date, strict) in checkInMap) {
            if (!date.isBefore(effectiveStartMonday) && !date.isAfter(today)) {
                loggedDays++
                if (strict) strictDays++
            }
        }

        val strictStreak = computeStrictDietStreak(
            today = today,
            schedule = config.schedule,
            checkInMap = checkInMap,
            qualifyingFasts = qualifyingFasts,
            active = active,
            now = now,
            zone = zone,
        )

        return HypercarnivoreSummary(
            config = config,
            currentWeek = currentWeek,
            recentWeeks = recentWeeks,
            weekNumber = weekCountSinceStart,
            weeksWon = weeksWon,
            totalQualifyingFasts = totalQualifyingInChallenge,
            strictCarnivoreDays = strictDays,
            loggedDietDays = loggedDays,
            strictDietStreak = strictStreak,
            todayIsEatingDay = config.schedule.isEatingDay(today.dayOfWeek),
            todayDayKey = today.toString(),
            todayCarnivoreStatus = checkInMap[today],
        )
    }

    private fun buildWeekProgress(
        weekStart: LocalDate,
        today: LocalDate,
        schedule: HypercarnivoreSchedule,
        qualifyingFasts: List<FastSummary>,
        active: FastRecord?,
        checkInMap: Map<LocalDate, Boolean>,
        now: Long,
        zone: ZoneId,
    ): WeekChallengeProgress {
        val weekEnd = weekStart.plusDays(6)
        val completedCount = countQualifyingInWeek(qualifyingFasts, weekStart, weekEnd, zone)
        val activeReached44h = if (active != null) {
            val elapsed = FastMath.elapsedMillis(active.startedAt, now)
            val nowDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            elapsed >= QUALIFYING_MILLIS && !nowDate.isBefore(weekStart) && !nowDate.isAfter(weekEnd)
        } else {
            false
        }

        val days = (0L..6L).map { offset ->
            val date = weekStart.plusDays(offset)
            val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val completedOnDay = qualifyingFasts.any { fast ->
                overlapMillis(fast.startedAt, fast.endedAt, dayStart, dayEnd) >= MIN_FAST_DAY_OVERLAP_MILLIS
            }
            val inActive = active != null &&
                FastMath.rangesOverlap(active.startedAt, now, dayStart, dayEnd) &&
                !date.isAfter(today)
            ChallengeDayState(
                date = date,
                dayKey = date.toString(),
                dayOfWeek = date.dayOfWeek,
                plannedEatingDay = schedule.isEatingDay(date.dayOfWeek),
                isToday = date == today,
                isFuture = date.isAfter(today),
                fastCompleted44h = completedOnDay,
                inActiveFast = inActive,
                carnivoreStatus = checkInMap[date],
            )
        }

        return WeekChallengeProgress(
            weekStart = weekStart,
            weekEnd = weekEnd,
            completed44hCount = completedCount,
            activeReached44h = activeReached44h,
            targetCount = schedule.weeklyTarget,
            days = days,
        )
    }

    private fun countQualifyingInWeek(
        qualifyingFasts: List<FastSummary>,
        weekStart: LocalDate,
        weekEnd: LocalDate,
        zone: ZoneId,
    ): Int {
        var count = 0
        for (fast in qualifyingFasts) {
            val endDate = Instant.ofEpochMilli(fast.endedAt).atZone(zone).toLocalDate()
            if (!endDate.isBefore(weekStart) && !endDate.isAfter(weekEnd)) {
                count++
            }
        }
        return count
    }

    private fun computeStrictDietStreak(
        today: LocalDate,
        schedule: HypercarnivoreSchedule,
        checkInMap: Map<LocalDate, Boolean>,
        qualifyingFasts: List<FastSummary>,
        active: FastRecord?,
        now: Long,
        zone: ZoneId,
    ): Int {
        fun isDayStrict(date: LocalDate): Boolean {
            val logged = checkInMap[date]
            if (logged != null) return logged
            val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val threshold = if (schedule.isFastingDay(date.dayOfWeek)) {
                MIN_FAST_DAY_OVERLAP_MILLIS
            } else {
                FULL_FAST_DAY_OVERLAP_MILLIS
            }
            if (qualifyingFasts.any { overlapMillis(it.startedAt, it.endedAt, dayStart, dayEnd) >= threshold }) {
                return true
            }
            if (active != null && FastMath.elapsedMillis(active.startedAt, now) >= FastMath.CATABOLIC_END) {
                if (overlapMillis(active.startedAt, now, dayStart, dayEnd) >= threshold) {
                    return true
                }
            }
            return false
        }

        // If today is explicitly off-plan, streak is 0.
        if (checkInMap[today] == false) return 0
        var cursor = if (isDayStrict(today)) today else today.minusDays(1)
        var streak = 0
        // Cap lookback to 3650 days (~10 years) to stay bounded.
        repeat(3650) {
            if (!isDayStrict(cursor)) return streak
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun overlapMillis(startA: Long, endA: Long, startB: Long, endB: Long): Long {
        val start = maxOf(startA, startB)
        val end = minOf(endA, endB)
        return (end - start).coerceAtLeast(0L)
    }
}

package com.fallow.app

import java.time.DayOfWeek
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class WeightUnit { Metric, Imperial }

/** Clock-only guide. Anabolic to 4h, catabolic to 16h, ketogenic to 24h, then deep ketogenic. */
enum class FastStage { Anabolic, Catabolic, Ketogenic, DeepKetogenic }

/** How the hero timer draws the open fast. The preference stores [name]. */
enum class ClockStyle { Ring, Digital, Analog }

/** Optional post-fast check-in mood stored as an integer 1..5 in SQLite. */
enum class FastMood(val level: Int) {
    Struggled(1),
    Tough(2),
    Okay(3),
    Good(4),
    Great(5),
    ;

    companion object {
        fun fromLevel(level: Int?): FastMood? = entries.firstOrNull { it.level == level }
    }
}

/** Optional lengths. Zero means the fast has no set end. Custom lengths accept 1..168 hours. */
object FastPresets {
    const val HOUR = 3_600_000L
    const val MIN_CUSTOM_HOURS = 1
    const val MAX_CUSTOM_HOURS = 168

    val choices: LongArray = longArrayOf(
        13 * HOUR,
        16 * HOUR,
        18 * HOUR,
        20 * HOUR,
        36 * HOUR,
        44 * HOUR,
        0L,
    )

    fun isPreset(goalMillis: Long): Boolean = choices.contains(goalMillis)

    fun sanitize(goalMillis: Long): Long {
        if (goalMillis <= 0L) return 0L
        val max = MAX_CUSTOM_HOURS * HOUR
        if (goalMillis < HOUR || goalMillis > max) return 0L
        return (goalMillis / HOUR) * HOUR
    }

    fun orZero(goalMillis: Long): Long = sanitize(goalMillis)
}

data class FastStats(
    val completedCount: Int,
    val averageMillis: Long,
    val longestMillis: Long,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalFastedMillis: Long = 0L,
    val goalMetCount: Int = 0,
    val goalTrackedCount: Int = 0,
    val ketosisTotalMillis: Long = 0L,
)

/** One cell in a month grid. A day of 0 is a blank before the first of the month. */
data class MonthCell(
    val day: Int,
    val inFast: Boolean,
    val today: Boolean,
    val goalMet: Boolean = false,
)

/** Fast span for calendar rendering, carrying whether its goal was reached. */
data class CalendarFastSpan(
    val start: Long,
    val end: Long,
    val goalMet: Boolean,
)

enum class AlarmKind { Stage, Goal }

data class NextAlarm(val delayMillis: Long, val kind: AlarmKind)

/**
 * Hands on a 12-hour face, degrees clockwise from 12.
 * A fast longer than 12 hours uses the same face again. The full elapsed text stays beside it.
 */
data class ClockHands(val hourDegrees: Float, val minuteDegrees: Float, val secondDegrees: Float)

/** Elapsed time is always a difference of timestamps. Nothing here schedules work. */
object FastMath {
    private const val GRAMS_PER_POUND = 453.59237
    private const val MIN_GRAMS = 20_000
    private const val MAX_GRAMS = 400_000
    private const val HOUR_MILLIS = 3_600_000L
    const val ANABOLIC_END = 4 * HOUR_MILLIS
    const val CATABOLIC_END = 16 * HOUR_MILLIS
    const val KETOGENIC_END = 24 * HOUR_MILLIS

    fun elapsedMillis(start: Long, end: Long): Long = (end - start).coerceAtLeast(0L)

    /** Completed fasts, oldest first. [history] arrives newest first. */
    fun completedFastMillisOldestFirst(history: List<FastSummary>): List<Long> =
        history.asReversed().map { elapsedMillis(it.startedAt, it.endedAt) }

    /**
     * [history] is newest first, so the average is the recent seven.
     * Completed fasts only, for the counts. The open fast counts in the streak.
     * A streak continues when the next fast starts less than 24 hours after the previous one ends.
     * It lapses once 24 hours have passed since the last end.
     */
    fun fastStats(history: List<FastSummary>, active: FastRecord?, now: Long): FastStats {
        val recent = history.take(7)
        val average = if (recent.isEmpty()) {
            0L
        } else {
            recent.sumOf { elapsedMillis(it.startedAt, it.endedAt) } / recent.size
        }
        val longest = history.maxOfOrNull { elapsedMillis(it.startedAt, it.endedAt) } ?: 0L
        var totalFasted = 0L
        var goalTracked = 0
        var goalMet = 0
        var ketosisTotal = 0L
        for (fast in history) {
            val length = elapsedMillis(fast.startedAt, fast.endedAt)
            totalFasted += length
            if (fast.goalMillis > 0L) {
                goalTracked++
                if (length >= fast.goalMillis) goalMet++
            }
            if (length > CATABOLIC_END) {
                ketosisTotal += (length - CATABOLIC_END)
            }
        }
        val spans = ArrayList<StreakSpan>(history.size + 1)
        history.forEach { spans.add(StreakSpan(it.startedAt, it.endedAt, false)) }
        if (active != null) spans.add(StreakSpan(active.startedAt, now, true))
        spans.sortBy { it.start }
        var run = 0
        var best = 0
        var previousEnd: Long? = null
        for (span in spans) {
            val gap = previousEnd?.let { span.start - it }
            run = if (gap == null || gap < STREAK_GAP) run + 1 else 1
            best = maxOf(best, run)
            previousEnd = span.end
        }
        val last = spans.lastOrNull()
        val current = when {
            last == null -> 0
            last.open -> run
            now - last.end < STREAK_GAP -> run
            else -> 0
        }
        return FastStats(
            completedCount = history.size,
            averageMillis = average,
            longestMillis = longest,
            currentStreak = current,
            longestStreak = best,
            totalFastedMillis = totalFasted,
            goalMetCount = goalMet,
            goalTrackedCount = goalTracked,
            ketosisTotalMillis = ketosisTotal,
        )
    }

    fun goalHitRatePercent(stats: FastStats): Int? {
        if (stats.goalTrackedCount <= 0) return null
        return ((stats.goalMetCount * 100.0) / stats.goalTrackedCount).roundToInt()
    }

    /** When no fast is active, elapsed time since the most recent completed fast ended. */
    fun eatingWindowMillis(history: List<FastSummary>, active: FastRecord?, now: Long): Long? {
        if (active != null) return null
        val latest = history.maxOfOrNull { it.endedAt } ?: return null
        if (now < latest) return 0L
        return now - latest
    }

    /** Share of the ring to fill. A goal uses that length. Otherwise the first 24 hours. */
    fun ringFraction(elapsedMillis: Long, goalMillis: Long): Float {
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        val span = if (goalMillis > 0L) goalMillis else KETOGENIC_END
        if (span <= 0L) return 0f
        return (elapsed.toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    /** Millis until the goal. Negative once it has passed. Null when the fast has no goal. */
    fun millisUntilGoal(elapsedMillis: Long, goalMillis: Long): Long? {
        if (goalMillis <= 0L) return null
        return goalMillis - elapsedMillis.coerceAtLeast(0L)
    }

    /**
     * Soonest upcoming notification boundary: either the next metabolic stage or the goal target.
     * Keeps Fallow to a single inexact AlarmManager entry.
     */
    fun nextAlarm(elapsedMillis: Long, goalMillis: Long): NextAlarm? {
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        val untilStage = millisUntilNextStage(elapsed)?.takeIf { it > 0L }
        val untilGoal = millisUntilGoal(elapsed, goalMillis)?.takeIf { it > 0L }
        return when {
            untilStage == null && untilGoal == null -> null
            untilStage == null -> NextAlarm(untilGoal!!, AlarmKind.Goal)
            untilGoal == null -> NextAlarm(untilStage, AlarmKind.Stage)
            untilGoal <= untilStage -> NextAlarm(untilGoal, AlarmKind.Goal)
            else -> NextAlarm(untilStage, AlarmKind.Stage)
        }
    }

    fun stageStartMillis(stage: FastStage): Long = when (stage) {
        FastStage.Anabolic -> 0L
        FastStage.Catabolic -> ANABOLIC_END
        FastStage.Ketogenic -> CATABOLIC_END
        FastStage.DeepKetogenic -> KETOGENIC_END
    }

    fun stageEndMillis(stage: FastStage): Long? = when (stage) {
        FastStage.Anabolic -> ANABOLIC_END
        FastStage.Catabolic -> CATABOLIC_END
        FastStage.Ketogenic -> KETOGENIC_END
        FastStage.DeepKetogenic -> null
    }

    fun stageProgress(elapsedMillis: Long, stage: FastStage): Float {
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        val start = stageStartMillis(stage)
        val end = stageEndMillis(stage)
        if (elapsed <= start) return 0f
        if (end == null) return 1f
        if (elapsed >= end) return 1f
        return ((elapsed - start).toFloat() / (end - start).toFloat()).coerceIn(0f, 1f)
    }

    /** Local start of a window of [days] ending today. */
    fun spanStart(now: Long, days: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return date.minusDays((days - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun monthCells(
        year: Int,
        month: Int,
        fasts: List<Pair<Long, Long>>,
        todayMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        weekStart: DayOfWeek = DayOfWeek.MONDAY,
    ): List<MonthCell> = monthCellsWithGoals(
        year = year,
        month = month,
        fasts = fasts.map { CalendarFastSpan(it.first, it.second, goalMet = false) },
        todayMillis = todayMillis,
        zone = zone,
        weekStart = weekStart,
    )

    fun monthCellsWithGoals(
        year: Int,
        month: Int,
        fasts: List<CalendarFastSpan>,
        todayMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        weekStart: DayOfWeek = DayOfWeek.MONDAY,
    ): List<MonthCell> {
        val shown = YearMonth.of(year, month)
        val today = Instant.ofEpochMilli(todayMillis).atZone(zone).toLocalDate()
        val first = shown.atDay(1)
        val pad = (first.dayOfWeek.value - weekStart.value + 7) % 7
        val cells = ArrayList<MonthCell>(pad + shown.lengthOfMonth())
        repeat(pad) { cells.add(MonthCell(0, false, false, false)) }
        for (day in 1..shown.lengthOfMonth()) {
            val date = shown.atDay(day)
            val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val overlapping = fasts.filter { rangesOverlap(it.start, it.end, start, end) }
            val marked = overlapping.isNotEmpty()
            val goalMet = overlapping.any { it.goalMet }
            cells.add(MonthCell(day, marked, date == today, goalMet))
        }
        return cells
    }

    fun dayRange(year: Int, month: Int, day: Int, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
        val date = YearMonth.of(year, month).atDay(day)
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun clockHands(elapsedMillis: Long): ClockHands {
        val totalSeconds = elapsedMillis.coerceAtLeast(0L) / 1000L
        val seconds = (totalSeconds % 60L).toFloat()
        val minutes = ((totalSeconds / 60L) % 60L).toFloat()
        val hourOnFace = ((totalSeconds / 3600L) % 12L).toFloat()
        return ClockHands(
            hourDegrees = (hourOnFace + minutes / 60f + seconds / 3600f) / 12f * 360f,
            minuteDegrees = (minutes + seconds / 60f) / 60f * 360f,
            secondDegrees = seconds / 60f * 360f,
        )
    }

    fun stage(elapsedMillis: Long): FastStage {
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        return when {
            elapsed < ANABOLIC_END -> FastStage.Anabolic
            elapsed < CATABOLIC_END -> FastStage.Catabolic
            elapsed < KETOGENIC_END -> FastStage.Ketogenic
            else -> FastStage.DeepKetogenic
        }
    }

    /** Time left until the next stage. Null once the fast is deep ketogenic. */
    fun millisUntilNextStage(elapsedMillis: Long): Long? {
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        val boundary = when (stage(elapsed)) {
            FastStage.Anabolic -> ANABOLIC_END
            FastStage.Catabolic -> CATABOLIC_END
            FastStage.Ketogenic -> KETOGENIC_END
            FastStage.DeepKetogenic -> return null
        }
        return (boundary - elapsed).coerceAtLeast(0L)
    }

    /** An open interval has a null end. Dry time is only what the user started. */
    fun openDryStartedAt(intervals: List<DryInterval>): Long? =
        intervals.lastOrNull { it.endedAt == null }?.startedAt

    fun currentDryMillis(intervals: List<DryInterval>, now: Long): Long {
        val startedAt = openDryStartedAt(intervals) ?: return 0L
        return (now - startedAt).coerceAtLeast(0L)
    }

    fun longestDryMillis(intervals: List<DryInterval>, endCap: Long): Long {
        var longest = 0L
        for (interval in intervals) {
            val end = minOf(interval.endedAt ?: endCap, endCap)
            if (end > interval.startedAt) {
                longest = maxOf(longest, end - interval.startedAt)
            }
        }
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

    fun formatTotalHours(millis: Long): String {
        val hours = (millis.coerceAtLeast(0L) / HOUR_MILLIS)
        return "${hours}h"
    }

    fun spokenElapsed(millis: Long): String {
        val totalMinutes = millis.coerceAtLeast(0L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return "$hours hours $minutes minutes"
    }

    /** Stored weight is always grams. The unit only changes entry and display. */
    fun parseWeightToGrams(text: String, unit: WeightUnit): Int? {
        val normalized = text.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized.count { it == '.' } > 1) return null
        val value = normalized.toDoubleOrNull() ?: return null
        val grams = when (unit) {
            WeightUnit.Metric -> value * 1000.0
            WeightUnit.Imperial -> value * GRAMS_PER_POUND
        }.roundToInt()
        if (grams !in MIN_GRAMS..MAX_GRAMS) return null
        return grams
    }

    fun formatWeight(grams: Int, unit: WeightUnit): String {
        val exact = when (unit) {
            WeightUnit.Metric -> grams / 1000.0
            WeightUnit.Imperial -> grams / GRAMS_PER_POUND
        }
        val tenths = (exact * 10.0).roundToInt()
        val absolute = kotlin.math.abs(tenths)
        val sign = if (tenths < 0) "-" else ""
        return "$sign${absolute / 10}.${absolute % 10}"
    }

    fun formatWeightDelta(deltaGrams: Int, unit: WeightUnit): String {
        val formatted = formatWeight(kotlin.math.abs(deltaGrams), unit)
        return when {
            deltaGrams > 0 -> "+$formatted"
            deltaGrams < 0 -> "-$formatted"
            else -> "0.0"
        }
    }

    fun rangesOverlap(start: Long, end: Long, otherStart: Long, otherEnd: Long): Boolean =
        start < otherEnd && end > otherStart

    fun isValidActiveStart(start: Long, now: Long, completed: List<Pair<Long, Long>>): Boolean {
        if (start > now) return false
        return completed.none { rangesOverlap(start, now, it.first, it.second) }
    }

    fun isValidPastFast(start: Long, end: Long, now: Long, existing: List<Pair<Long, Long>>): Boolean {
        if (start >= end || end > now) return false
        return existing.none { rangesOverlap(start, end, it.first, it.second) }
    }

    fun isValidDryInside(fastStart: Long, fastEnd: Long, dryStart: Long, dryEnd: Long): Boolean =
        dryStart >= fastStart && dryEnd <= fastEnd && dryStart < dryEnd

    fun formatClock(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(CLOCK)

    fun formatDateTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(DATE_TIME)

    fun formatShortDateTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(SHORT_DATE_TIME)

    fun formatDay(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(DAY)

    /** Weight is a day, so the stored instant is local midnight. */
    fun startOfDay(millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    private data class StreakSpan(val start: Long, val end: Long, val open: Boolean)

    private const val STREAK_GAP = 24 * 3_600_000L

    private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")
    private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM")
    private val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM, H:mm")
    private val SHORT_DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, H:mm")
}

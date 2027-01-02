package com.fallow.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
internal fun HistoryScreen(
    snapshot: FallowSnapshot,
    now: Long,
    hypercarnivoreEnabled: Boolean = false,
    onAddFast: () -> Unit,
    onEditFast: (FastSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = ZoneId.systemDefault()
    val currentMonth = YearMonth.now(zone)
    var year by rememberSaveable { mutableIntStateOf(currentMonth.year) }
    var month by rememberSaveable { mutableIntStateOf(currentMonth.monthValue) }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) }

    val calendarSpans = buildList {
        snapshot.history.forEach { f ->
            val len = FastMath.elapsedMillis(f.startedAt, f.endedAt)
            add(CalendarFastSpan(f.startedAt, f.endedAt, goalMet = f.goalMillis > 0L && len >= f.goalMillis))
        }
        snapshot.active?.let { a ->
            val len = FastMath.elapsedMillis(a.startedAt, now)
            add(CalendarFastSpan(a.startedAt, now, goalMet = a.goalMillis > 0L && len >= a.goalMillis))
        }
    }

    val filteredHistory = if (selectedDay > 0) {
        val (dayStart, dayEnd) = FastMath.dayRange(year, month, selectedDay, zone)
        snapshot.history.filter { FastMath.rangesOverlap(it.startedAt, it.endedAt, dayStart, dayEnd) }
    } else {
        snapshot.history
    }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        InteractiveMonthCalendarCard(
            year = year,
            month = month,
            selectedDay = selectedDay,
            fasts = calendarSpans,
            todayMillis = now,
            onMonthChange = { y, m ->
                year = y
                month = m
                selectedDay = 0
            },
            onSelectDay = { day ->
                selectedDay = if (selectedDay == day) 0 else day
            },
        )

        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel(stringResource(R.string.completed_fasts_title))
            Button(
                onClick = onAddFast,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.add_fast), style = MaterialTheme.typography.labelMedium)
            }
        }

        if (selectedDay > 0) {
            val (dayStart, _) = FastMath.dayRange(year, month, selectedDay, zone)
            Surface(
                onClick = { selectedDay = 0 },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.filter_day_label, FastMath.formatDay(dayStart)),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.clear_filter), modifier = Modifier.size(15.dp))
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            EditorialCard(Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(
                        if (selectedDay > 0) R.string.day_empty else R.string.history_empty,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        if (selectedDay > 0) R.string.day_empty_body else R.string.history_empty_body,
                    ),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            filteredHistory.forEach { fast ->
                FastHistoryCard(
                    fast = fast,
                    hypercarnivoreEnabled = hypercarnivoreEnabled,
                    onClick = { onEditFast(fast) },
                )
            }
        }
    }
}

@Composable
private fun InteractiveMonthCalendarCard(
    year: Int,
    month: Int,
    selectedDay: Int,
    fasts: List<CalendarFastSpan>,
    todayMillis: Long,
    onMonthChange: (Int, Int) -> Unit,
    onSelectDay: (Int) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val current = YearMonth.now(zone)
    val shown = YearMonth.of(year, month)
    val weekStart = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    val cells = FastMath.monthCellsWithGoals(
        year = year,
        month = month,
        fasts = fasts,
        todayMillis = todayMillis,
        zone = zone,
        weekStart = weekStart,
    )
    val title = shown.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()) + " " + shown.year

    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    val prev = shown.minusMonths(1)
                    onMonthChange(prev.year, prev.monthValue)
                },
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.calendar_previous),
                )
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(
                onClick = {
                    val next = shown.plusMonths(1)
                    onMonthChange(next.year, next.monthValue)
                },
                enabled = shown < current,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.calendar_next),
                )
            }
        }

        Row(Modifier.padding(top = 4.dp)) {
            repeat(7) { offset ->
                val day = weekStart.plus(offset.toLong())
                Text(
                    text = day.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val padded = ArrayList(cells)
        while (padded.size % 7 != 0) padded.add(MonthCell(0, false, false, false))
        padded.chunked(7).forEach { week ->
            Row(Modifier.padding(top = 4.dp)) {
                week.forEach { cell ->
                    Box(
                        Modifier.weight(1f).height(38.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (cell.day > 0) {
                            val isSelected = cell.day == selectedDay
                            val bg = when {
                                cell.goalMet -> MaterialTheme.colorScheme.secondary
                                cell.inFast -> MaterialTheme.colorScheme.primaryContainer
                                else -> Color.Transparent
                            }
                            val fg = when {
                                cell.goalMet -> MaterialTheme.colorScheme.onSecondary
                                cell.inFast -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val ringColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                cell.today -> MaterialTheme.colorScheme.outline
                                else -> Color.Transparent
                            }
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .background(bg, CircleShape)
                                    .then(
                                        if (ringColor != Color.Transparent) {
                                            Modifier.border(
                                                BorderStroke(if (isSelected) 2.dp else 1.2.dp, ringColor),
                                                CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectDay(cell.day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cell.day.toString(),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            Modifier.padding(top = 12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarLegendItem(MaterialTheme.colorScheme.secondary, stringResource(R.string.legend_goal_met))
            CalendarLegendItem(MaterialTheme.colorScheme.primaryContainer, stringResource(R.string.legend_fasted))
        }
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FastHistoryCard(
    fast: FastSummary,
    hypercarnivoreEnabled: Boolean,
    onClick: () -> Unit,
) {
    val length = FastMath.elapsedMillis(fast.startedAt, fast.endedAt)
    val stage = FastMath.stage(length)
    val goalMet = fast.goalMillis > 0L && length >= fast.goalMillis
    val qualifyingHyper = HypercarnivoreMath.isQualifyingFast(fast) &&
        (hypercarnivoreEnabled || fast.goalMillis == HypercarnivoreMath.QUALIFYING_MILLIS)

    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = FastMath.formatHoursMinutes(length),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "${FastMath.formatShortDateTime(fast.startedAt)} → ${FastMath.formatShortDateTime(fast.endedAt)}",
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StageBadge(stage)
        }

        FlowRow(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (fast.goalMillis > 0L) {
                PillTag(
                    text = if (goalMet) {
                        stringResource(R.string.goal_met_short, FastMath.formatHoursMinutes(fast.goalMillis))
                    } else {
                        stringResource(R.string.goal_short, FastMath.formatHoursMinutes(fast.goalMillis))
                    },
                    containerColor = if (goalMet) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (goalMet) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    icon = if (goalMet) Icons.Outlined.CheckCircle else null,
                )
            }
            if (qualifyingHyper) {
                PillTag(
                    text = stringResource(R.string.hyper_fast_badge),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    icon = Icons.Outlined.LocalFireDepartment,
                )
            }
            if (fast.longestDryMillis > 0L) {
                PillTag(
                    text = stringResource(R.string.log_dry, FastMath.formatHoursMinutes(fast.longestDryMillis)),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    icon = Icons.Outlined.WaterDrop,
                )
            }
            if (fast.mood != null) {
                PillTag(
                    text = stringResource(StageText.moodLabel(fast.mood)),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    icon = moodIcon(fast.mood),
                )
            }
        }

        if (!fast.note.isNullOrBlank()) {
            Text(
                text = fast.note,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

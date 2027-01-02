package com.fallow.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private enum class FastRange(val label: Int) {
    Seven(R.string.range_seven),
    Month(R.string.range_month),
    All(R.string.range_all),
}

private enum class WeightRange(val label: Int) {
    Week(R.string.range_week),
    Month(R.string.range_month),
    All(R.string.range_all),
}

@Composable
internal fun InsightsScreen(
    snapshot: FallowSnapshot,
    now: Long,
    unit: WeightUnit,
    weightGoal: Int,
    hypercarnivore: HypercarnivoreConfig,
    onOpenHypercarnivore: () -> Unit,
    onLogWeight: () -> Unit,
    onEditWeightGoal: () -> Unit,
    onDeleteWeight: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = FastMath.fastStats(snapshot.history, snapshot.active, now)
    var fastRange by rememberSaveable { mutableStateOf(FastRange.Seven) }
    var weightRange by rememberSaveable { mutableStateOf(WeightRange.Month) }
    var showAllWeights by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteWeightId by rememberSaveable { mutableLongStateOf(-1L) }

    val oldestFasts = snapshot.history.asReversed()
    val shownFasts = when (fastRange) {
        FastRange.Seven -> oldestFasts.takeLast(7)
        FastRange.Month -> oldestFasts.filter { it.endedAt >= FastMath.spanStart(now, 30) }
        FastRange.All -> oldestFasts
    }
    val shownWeights = when (weightRange) {
        WeightRange.Week -> snapshot.weights.filter { it.at >= FastMath.spanStart(now, 7) }
        WeightRange.Month -> snapshot.weights.filter { it.at >= FastMath.spanStart(now, 30) }
        WeightRange.All -> snapshot.weights
    }
    val unitLabel = stringResource(if (unit == WeightUnit.Imperial) R.string.unit_lb else R.string.unit_kg)

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        KpiBentoGrid(stats)
        HypercarnivoreInsightsCard(
            config = hypercarnivore,
            snapshot = snapshot,
            now = now,
            onConfigure = onOpenHypercarnivore,
        )
        FastingTrendCard(
            fasts = shownFasts,
            hasAnyHistory = snapshot.history.isNotEmpty(),
            range = fastRange,
            onRange = { fastRange = it },
        )
        WeightInsightsCard(
            allWeights = snapshot.weights,
            shownWeights = shownWeights,
            unit = unit,
            unitLabel = unitLabel,
            weightGoal = weightGoal,
            range = weightRange,
            onRange = { weightRange = it },
            showAll = showAllWeights,
            onToggleShowAll = { showAllWeights = !showAllWeights },
            onLogWeight = onLogWeight,
            onEditWeightGoal = onEditWeightGoal,
            onRequestDelete = { pendingDeleteWeightId = it },
        )
        MoodBreakdownCard(history = snapshot.history)
    }

    val pendingWeight = snapshot.weights.firstOrNull { it.id == pendingDeleteWeightId }
    if (pendingWeight != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteWeightId = -1L },
            title = { Text(stringResource(R.string.delete_weight_title)) },
            text = {
                Text(
                    stringResource(R.string.delete_weight_body) +
                        "\n\n" +
                        "${FastMath.formatWeight(pendingWeight.grams, unit)} $unitLabel · ${FastMath.formatDay(pendingWeight.at)}",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteWeightId = -1L
                        onDeleteWeight(pendingWeight.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWeightId = -1L }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun KpiBentoGrid(stats: FastStats) {
    val hitRate = FastMath.goalHitRatePercent(stats)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(
                label = stringResource(R.string.kpi_streak),
                value = "${stats.currentStreak}",
                detail = stringResource(R.string.stats_best, stats.longestStreak),
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            KpiTile(
                label = stringResource(R.string.kpi_avg_7),
                value = if (stats.averageMillis > 0L) FastMath.formatHoursMinutes(stats.averageMillis) else "—",
                detail = if (stats.longestMillis > 0L) {
                    stringResource(R.string.stats_longest, FastMath.formatHoursMinutes(stats.longestMillis))
                } else {
                    stringResource(R.string.no_data_yet)
                },
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(
                label = stringResource(R.string.kpi_total_hours),
                value = FastMath.formatTotalHours(stats.totalFastedMillis),
                detail = pluralStringResource(R.plurals.stats_fasts, stats.completedCount, stats.completedCount),
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            KpiTile(
                label = stringResource(R.string.kpi_goal_rate),
                value = if (hitRate != null) "$hitRate%" else "—",
                detail = stringResource(R.string.kpi_ketosis_hours, FastMath.formatTotalHours(stats.ketosisTotalMillis)),
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Column(Modifier.padding(16.dp)) {
            SectionLabel(label)
            Text(
                text = value,
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                color = accent,
            )
            Text(
                text = detail,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FastingTrendCard(
    fasts: List<FastSummary>,
    hasAnyHistory: Boolean,
    range: FastRange,
    onRange: (FastRange) -> Unit,
) {
    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(stringResource(R.string.trend_fasts))
            CompactPillRange(
                options = FastRange.entries.map { stringResource(it.label) },
                selected = range.ordinal,
                onSelect = { onRange(FastRange.entries[it]) },
            )
        }

        if (fasts.isEmpty()) {
            Text(
                text = stringResource(if (hasAnyHistory) R.string.range_empty else R.string.history_empty_body),
                modifier = Modifier.padding(top = 14.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@EditorialCard
        }

        val durations = fasts.map { FastMath.elapsedMillis(it.startedAt, it.endedAt) }
        val avg = durations.sum() / durations.size
        val newest = fasts.last()
        val newestLength = durations.last()

        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    text = FastMath.formatHoursMinutes(newestLength),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = stringResource(R.string.latest_on_day, FastMath.formatDay(newest.endedAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.stats_average, FastMath.formatHoursMinutes(avg)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (range == FastRange.Seven) {
            FastingBarChart(
                fasts = fasts,
                modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
            )
        } else {
            AreaTrendChart(
                values = durations.map { it.toFloat() },
                lineColor = MaterialTheme.colorScheme.primary,
                startLabel = FastMath.formatHoursMinutes(durations.first()),
                endLabel = FastMath.formatHoursMinutes(newestLength),
            )
        }
    }
}

@Composable
private fun FastingBarChart(
    fasts: List<FastSummary>,
    modifier: Modifier = Modifier,
) {
    val lengths = fasts.map { FastMath.elapsedMillis(it.startedAt, it.endedAt) }
    val max = lengths.maxOf { it }.coerceAtLeast(1L)
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        fasts.forEachIndexed { idx, fast ->
            val length = lengths[idx]
            val fraction = length.toFloat() / max.toFloat()
            val met = fast.goalMillis > 0L && length >= fast.goalMillis
            val barColor = if (met) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = FastMath.formatHoursMinutes(length),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(Dp(maxOf(8f, 92f * fraction)))
                        .background(barColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                )
            }
        }
    }
}

@Composable
private fun WeightInsightsCard(
    allWeights: List<WeightRecord>,
    shownWeights: List<WeightRecord>,
    unit: WeightUnit,
    unitLabel: String,
    weightGoal: Int,
    range: WeightRange,
    onRange: (WeightRange) -> Unit,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onLogWeight: () -> Unit,
    onEditWeightGoal: () -> Unit,
    onRequestDelete: (Long) -> Unit,
) {
    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(stringResource(R.string.nav_weight))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEditWeightGoal,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.weight_goal), style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onLogWeight,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.log_weight_short), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (allWeights.isEmpty()) {
            Text(
                text = stringResource(R.string.no_weight_body),
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@EditorialCard
        }

        val latest = allWeights.last()
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "${FastMath.formatWeight(latest.grams, unit)} $unitLabel",
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = FastMath.formatDay(latest.at),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (shownWeights.size >= 2) {
                val delta = shownWeights.last().grams - shownWeights.first().grams
                PillTag(
                    text = "${FastMath.formatWeightDelta(delta, unit)} $unitLabel",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (delta <= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (weightGoal > 0) {
            val diff = latest.grams - weightGoal
            Text(
                text = stringResource(
                    R.string.weight_goal_summary,
                    FastMath.formatWeight(weightGoal, unit),
                    unitLabel,
                    FastMath.formatWeightDelta(diff, unit),
                ),
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        Box(Modifier.padding(top = 12.dp)) {
            CompactPillRange(
                options = WeightRange.entries.map { stringResource(it.label) },
                selected = range.ordinal,
                onSelect = { onRange(WeightRange.entries[it]) },
            )
        }

        if (shownWeights.size >= 2) {
            AreaTrendChart(
                values = shownWeights.map { it.grams.toFloat() },
                lineColor = MaterialTheme.colorScheme.secondary,
                startLabel = "${FastMath.formatWeight(shownWeights.first().grams, unit)} $unitLabel",
                endLabel = "${FastMath.formatWeight(shownWeights.last().grams, unit)} $unitLabel",
                goal = if (weightGoal > 0) weightGoal.toFloat() else null,
                goalColor = MaterialTheme.colorScheme.tertiary,
            )
        } else if (shownWeights.isEmpty()) {
            Text(
                text = stringResource(R.string.range_empty),
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val recent = allWeights.asReversed()
        val visible = if (showAll) recent else recent.take(4)
        Spacer(Modifier.height(12.dp))
        visible.forEach { entry ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${FastMath.formatWeight(entry.grams, unit)} $unitLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = FastMath.formatDay(entry.at),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = { onRequestDelete(entry.id) },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (recent.size > 4) {
            TextButton(
                onClick = onToggleShowAll,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    stringResource(
                        if (showAll) R.string.show_less else R.string.show_all_count,
                        recent.size,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MoodBreakdownCard(history: List<FastSummary>) {
    val withMood = history.filter { it.mood != null }
    if (withMood.isEmpty()) return
    val counts = FastMood.entries.reversed().map { mood ->
        mood to withMood.count { it.mood == mood }
    }.filter { it.second > 0 }
    val total = withMood.size.toFloat()

    EditorialCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.mood_breakdown_title))
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            counts.forEach { (mood, count) ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = moodIcon(mood),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(StageText.moodLabel(mood)),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(80.dp),
                    )
                    LinearProgressIndicator(
                        progress = { count / total },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPillRange(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == selected
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AreaTrendChart(
    values: List<Float>,
    lineColor: Color,
    startLabel: String,
    endLabel: String,
    goal: Float? = null,
    goalColor: Color = lineColor,
) {
    if (values.size < 2) return
    Canvas(
        Modifier
            .padding(top = 14.dp)
            .fillMaxWidth()
            .height(112.dp),
    ) {
        val min = minOf(values.min(), goal ?: values.min())
        val max = maxOf(values.max(), goal ?: values.max())
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val pad = 8.dp.toPx()

        fun yFor(v: Float): Float = if (max == min) {
            size.height / 2f
        } else {
            size.height - pad - ((v - min) / span) * (size.height - pad * 2f)
        }

        if (goal != null) {
            val goalY = yFor(goal)
            drawLine(
                color = goalColor.copy(alpha = 0.85f),
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
        }

        val linePath = Path()
        val fillPath = Path()
        values.forEachIndexed { index, value ->
            val x = index / values.lastIndex.toFloat() * size.width
            val y = yFor(value)
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(
            color = lineColor,
            radius = 4.dp.toPx(),
            center = Offset(size.width, yFor(values.last())),
        )
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(startLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(endLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

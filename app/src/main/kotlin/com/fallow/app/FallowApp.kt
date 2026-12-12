package com.fallow.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import kotlin.math.cos
import kotlin.math.sin
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Calendar
import java.util.Locale

private enum class Dest(val label: Int, val icon: ImageVector) {
    Home(R.string.nav_home, Icons.Filled.Home),
    Today(R.string.nav_today, Icons.Filled.Timer),
    Weight(R.string.nav_weight, Icons.Filled.MonitorWeight),
    Log(R.string.nav_log, Icons.Filled.History),
}

@Composable
fun FallowApp(model: FallowViewModel) {
    val snapshot by model.state.collectAsStateWithLifecycle()
    val unit by model.weightUnit.collectAsStateWithLifecycle()
    val theme by model.themeMode.collectAsStateWithLifecycle()
    val clock by model.clockStyle.collectAsStateWithLifecycle()
    val fastGoal by model.fastGoal.collectAsStateWithLifecycle()
    val weightGoal by model.weightGoal.collectAsStateWithLifecycle()
    var dest by rememberSaveable { mutableStateOf(Dest.Home) }
    val clockVisible = dest == Dest.Home || dest == Dest.Today
    val now = rememberNow(running = clockVisible && snapshot.active != null)
    FallowTheme(theme) {
        FallowScaffold(
            dest = dest,
            snapshot = snapshot,
            now = now,
            unit = unit,
            theme = theme,
            onDest = { dest = it },
            onStart = model::startFast,
            fastGoal = fastGoal,
            onFastGoal = model::selectFastGoal,
            weightGoal = weightGoal,
            onWeightGoal = model::setWeightGoal,
            onStartDry = model::startDry,
            onEndDry = model::endDry,
            onEnd = model::endFast,
            onEditStart = { at ->
                val ok = FastMath.isValidActiveStart(
                    at,
                    System.currentTimeMillis(),
                    snapshot.history.map { it.startedAt to it.endedAt },
                )
                if (ok) model.setFastStart(at)
                ok
            },
            onWeight = model::addWeight,
            onAddPast = model::addPastFast,
            onDeleteFast = model::deleteFast,
            onDeleteWeight = model::deleteWeight,
            onUnit = model::setWeightUnit,
            onTheme = model::setThemeMode,
            clockStyle = clock,
            onClockStyle = model::setClockStyle,
        )
    }
}

/**
 * The clock is the difference between now and the fast's start.
 * This loop runs only while Home or Today is visible and the activity is at least started.
 */
@Composable
private fun rememberNow(running: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(running, lifecycleOwner) {
        if (!running) {
            now = System.currentTimeMillis()
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1_000)
            }
        }
    }
    return now
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FallowScaffold(
    dest: Dest,
    snapshot: FallowSnapshot,
    now: Long,
    unit: WeightUnit,
    theme: ThemeMode,
    onDest: (Dest) -> Unit,
    onStart: (Long) -> Unit,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
    onEnd: () -> Unit,
    onEditStart: (Long) -> Boolean,
    onWeight: (Int, Long) -> Unit,
    onAddPast: (Long, Long, Long?, Long?) -> Unit,
    onDeleteFast: (Long) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onUnit: (WeightUnit) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    clockStyle: ClockStyle = ClockStyle.Digital,
    onClockStyle: (ClockStyle) -> Unit = {},
    fastGoal: Long = 0L,
    onFastGoal: (Long) -> Unit = {},
    weightGoal: Int = 0,
    onWeightGoal: (Int) -> Unit = {},
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val fasting = snapshot.ready && snapshot.active != null &&
        (dest == Dest.Home || dest == Dest.Today)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Dest.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == dest,
                        onClick = { onDest(item) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (snapshot.ready) {
                when (dest) {
                    Dest.Home -> HomeScreen(
                        snapshot = snapshot,
                        now = now,
                        unit = unit,
                        clockStyle = clockStyle,
                        onClockStyle = onClockStyle,
                        fastGoal = fastGoal,
                        onFastGoal = onFastGoal,
                        weightGoal = weightGoal,
                        onStart = onStart,
                        modifier = Modifier.weight(1f),
                    )
                    Dest.Today -> {
                        val active = snapshot.active
                        if (active == null) {
                            IdleFast(fastGoal, onFastGoal, onStart, Modifier.weight(1f))
                        } else {
                            RunningFast(
                                fast = active,
                                dry = snapshot.dry,
                                now = now,
                                onStartDry = onStartDry,
                                onEndDry = onEndDry,
                                onEditStart = onEditStart,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Dest.Weight -> WeightScreen(
                        weights = snapshot.weights,
                        unit = unit,
                        goalGrams = weightGoal,
                        onSave = onWeight,
                        onGoal = onWeightGoal,
                        onDelete = onDeleteWeight,
                        modifier = Modifier.weight(1f),
                    )
                    Dest.Log -> LogScreen(
                        history = snapshot.history,
                        occupied = occupiedRanges(snapshot, System.currentTimeMillis()),
                        onAddPast = onAddPast,
                        onDelete = onDeleteFast,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (fasting) {
                Button(
                    onClick = { confirming = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.end_fast))
                }
            }
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.end_confirm)) },
            text = { Text(stringResource(R.string.end_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onEnd()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.end_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(R.string.keep_going))
                }
            },
        )
    }
    if (showSettings) {
        SettingsDialog(unit, theme, onUnit, onTheme) { showSettings = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    snapshot: FallowSnapshot,
    now: Long,
    unit: WeightUnit,
    clockStyle: ClockStyle,
    onClockStyle: (ClockStyle) -> Unit,
    fastGoal: Long,
    onFastGoal: (Long) -> Unit,
    weightGoal: Int,
    onStart: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = snapshot.active
    var fastRange by rememberSaveable { mutableStateOf(FastRange.Seven) }
    var weightRange by rememberSaveable { mutableStateOf(WeightRange.Week) }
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
    val stats = FastMath.fastStats(snapshot.history, active, now)
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.elapsed),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ClockStyleToggle(
                    style = clockStyle,
                    onStyle = onClockStyle,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (active == null) {
                    Text(
                        text = stringResource(R.string.idle_title),
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = stringResource(R.string.idle_body),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PresetPicker(fastGoal, onFastGoal, Modifier.padding(top = 12.dp))
                    Button(
                        onClick = { onStart(fastGoal) },
                        modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.start))
                    }
                } else {
                    val elapsed = FastMath.elapsedMillis(active.startedAt, now)
                    val spoken = stringResource(R.string.elapsed) + ", " + FastMath.spokenElapsed(elapsed)
                    when (clockStyle) {
                        ClockStyle.Analog -> Column(
                            Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth()
                                .clearAndSetSemantics { contentDescription = spoken },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AnalogFastClock(
                                elapsed = elapsed,
                                modifier = Modifier.fillMaxWidth().height(240.dp),
                            )
                            Text(
                                text = FastMath.formatElapsed(elapsed),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                        ClockStyle.Ring -> StageRing(
                            elapsed = elapsed,
                            goalMillis = active.goalMillis,
                            spoken = spoken,
                            modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(240.dp),
                        )
                        ClockStyle.Digital -> Text(
                            text = FastMath.formatElapsed(elapsed),
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .clearAndSetSemantics { contentDescription = spoken },
                            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    Text(
                        text = stringResource(StageText.title(FastMath.stage(elapsed))),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    GoalStatus(elapsed, active.goalMillis)
                    Text(
                        text = stringResource(R.string.started_at, FastMath.formatDateTime(active.startedAt)),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val drying = snapshot.dry.any { it.endedAt == null }
                    if (drying) {
                        Text(
                            text = stringResource(R.string.dry_title) +
                                " " +
                                FastMath.formatElapsed(FastMath.currentDryMillis(snapshot.dry, now)),
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        StatsCard(stats, Modifier.padding(top = 16.dp).fillMaxWidth())
        TrendCard(
            title = stringResource(R.string.trend_fasts),
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
        ) {
            RangeChoice(
                options = FastRange.entries.map { stringResource(it.label) },
                selected = fastRange.ordinal,
                onSelect = { fastRange = FastRange.entries[it] },
            )
            if (shownFasts.isEmpty()) {
                Text(
                    text = stringResource(
                        if (snapshot.history.isEmpty()) R.string.history_empty_body else R.string.range_empty,
                    ),
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val newest = shownFasts.last()
                val newestLength = FastMath.elapsedMillis(newest.startedAt, newest.endedAt)
                Text(
                    text = FastMath.formatHoursMinutes(newestLength),
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = FastMath.formatDay(newest.endedAt),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (fastRange == FastRange.Seven) {
                    LengthBars(
                        shownFasts.map { FastMath.elapsedMillis(it.startedAt, it.endedAt) },
                        Modifier.padding(top = 12.dp).fillMaxWidth(),
                    )
                } else {
                    TrendLine(
                        values = shownFasts.map { FastMath.elapsedMillis(it.startedAt, it.endedAt).toFloat() },
                        startLabel = FastMath.formatHoursMinutes(
                            FastMath.elapsedMillis(shownFasts.first().startedAt, shownFasts.first().endedAt),
                        ),
                        endLabel = FastMath.formatHoursMinutes(newestLength),
                    )
                }
            }
        }
        TrendCard(
            title = stringResource(R.string.nav_weight),
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
        ) {
            RangeChoice(
                options = WeightRange.entries.map { stringResource(it.label) },
                selected = weightRange.ordinal,
                onSelect = { weightRange = WeightRange.entries[it] },
            )
            if (shownWeights.isEmpty()) {
                Text(
                    text = stringResource(
                        if (snapshot.weights.isEmpty()) R.string.no_weight else R.string.range_empty,
                    ),
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val latest = shownWeights.last()
                val unitLabel = stringResource(
                    if (unit == WeightUnit.Imperial) R.string.unit_lb else R.string.unit_kg,
                )
                Text(
                    text = "${FastMath.formatWeight(latest.grams, unit)} $unitLabel",
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = FastMath.formatDay(latest.at),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (weightGoal > 0) {
                    Text(
                        text = stringResource(R.string.weight_goal) +
                            " " +
                            FastMath.formatWeight(weightGoal, unit) +
                            " " +
                            unitLabel,
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                TrendLine(
                    values = shownWeights.map { it.grams.toFloat() },
                    startLabel = FastMath.formatWeight(shownWeights.first().grams, unit),
                    endLabel = FastMath.formatWeight(latest.grams, unit),
                    goal = if (weightGoal > 0) weightGoal.toFloat() else null,
                )
            }
        }
    }
}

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
private fun TrendCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.padding(top = 8.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun TrendLine(
    values: List<Float>,
    startLabel: String,
    endLabel: String,
    goal: Float? = null,
) {
    if (values.size < 2) return
    Sparkline(
        values,
        MaterialTheme.colorScheme.primary,
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .height(96.dp)
            .clearAndSetSemantics {},
        goal = goal,
        goalColor = MaterialTheme.colorScheme.tertiary,
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = startLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = endLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Text(
        text = stringResource(R.string.trend_order),
        modifier = Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClockStyleToggle(style: ClockStyle, onStyle: (ClockStyle) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        ClockStyle.entries.forEachIndexed { index, item ->
            SegmentedButton(
                selected = style == item,
                onClick = { onStyle(item) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ClockStyle.entries.size),
            ) {
                Text(
                    stringResource(
                        when (item) {
                            ClockStyle.Digital -> R.string.clock_digital
                            ClockStyle.Analog -> R.string.clock_analog
                            ClockStyle.Ring -> R.string.clock_ring
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun AnalogFastClock(elapsed: Long, modifier: Modifier = Modifier) {
    val hands = FastMath.clockHands(elapsed)
    val ring = MaterialTheme.colorScheme.outline
    val tick = MaterialTheme.colorScheme.onSurfaceVariant
    val hand = MaterialTheme.colorScheme.onSurface
    val second = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val radius = size.minDimension / 2f - 2.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        fun point(degrees: Float, length: Float): Offset {
            val radians = Math.toRadians(degrees.toDouble() - 90.0)
            return Offset(
                center.x + cos(radians).toFloat() * length,
                center.y + sin(radians).toFloat() * length,
            )
        }
        drawCircle(
            color = ring,
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        for (index in 0 until 12) {
            val outer = radius - 8.dp.toPx()
            val inner = outer - if (index % 3 == 0) 14.dp.toPx() else 8.dp.toPx()
            drawLine(
                color = tick,
                start = point(index * 30f, inner),
                end = point(index * 30f, outer),
                strokeWidth = if (index % 3 == 0) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        drawLine(
            color = hand,
            start = center,
            end = point(hands.hourDegrees, radius * 0.48f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = hand,
            start = center,
            end = point(hands.minuteDegrees, radius * 0.70f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = second,
            start = center,
            end = point(hands.secondDegrees, radius * 0.78f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(color = second, radius = 4.dp.toPx(), center = center)
    }
}

@Composable
private fun StatsCard(stats: FastStats, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.stats_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (stats.completedCount == 0 && stats.currentStreak == 0) {
                Text(
                    text = stringResource(R.string.history_empty_body),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = pluralStringResource(R.plurals.stats_fasts, stats.completedCount, stats.completedCount),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (stats.completedCount > 0) {
                    Text(
                        text = stringResource(R.string.stats_average, FastMath.formatHoursMinutes(stats.averageMillis)) +
                            " · " +
                            stringResource(R.string.stats_longest, FastMath.formatHoursMinutes(stats.longestMillis)),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Text(
                    text = stringResource(R.string.stats_streak, stats.currentStreak) +
                        " · " +
                        stringResource(R.string.stats_best, stats.longestStreak),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.stats_streak_detail),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeChoice(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selected,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun LengthBars(lengths: List<Long>, modifier: Modifier = Modifier) {
    val max = lengths.maxOf { it }.coerceAtLeast(1L)
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        lengths.forEach { length ->
            val fraction = length.toFloat() / max.toFloat()
            Column(
                Modifier.weight(1f).padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = FastMath.formatHoursMinutes(length),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .height(Dp(maxOf(4f, 72f * fraction)))
                        .background(
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetPicker(selected: Long, onSelect: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = stringResource(R.string.length),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FastPresets.choices.forEach { goal ->
                FilterChip(
                    selected = goal == selected,
                    onClick = { onSelect(goal) },
                    label = { Text(stringResource(presetLabel(goal))) },
                )
            }
        }
        Text(
            text = stringResource(presetDetail(selected)),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GoalStatus(elapsed: Long, goalMillis: Long) {
    val until = FastMath.millisUntilGoal(elapsed, goalMillis) ?: return
    val goal = FastMath.formatHoursMinutes(goalMillis)
    val text = if (until > 0L) {
        stringResource(R.string.goal_left, FastMath.formatHoursMinutes(until), goal)
    } else {
        stringResource(R.string.goal_past, goal)
    }
    Text(
        text = text,
        modifier = Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StageRing(
    elapsed: Long,
    goalMillis: Long,
    spoken: String,
    modifier: Modifier = Modifier,
) {
    val untilStage = FastMath.millisUntilNextStage(elapsed)
    val untilGoal = FastMath.millisUntilGoal(elapsed, goalMillis)
    val options = ArrayList<Int>(3)
    options.add(R.string.elapsed)
    if (untilStage != null) options.add(R.string.readout_next)
    if (untilGoal != null) options.add(R.string.readout_goal)
    var index by rememberSaveable { mutableIntStateOf(0) }
    val shown = options[index % options.size]
    val value = when (shown) {
        R.string.readout_next -> FastMath.formatHoursMinutes(untilStage ?: 0L)
        R.string.readout_goal -> if (untilGoal != null && untilGoal > 0L) {
            FastMath.formatHoursMinutes(untilGoal)
        } else {
            stringResource(R.string.goal_past_short)
        }
        else -> FastMath.formatElapsed(elapsed)
    }
    val fraction = FastMath.ringFraction(elapsed, goalMillis)
    val progress = when (FastMath.stage(elapsed)) {
        FastStage.Anabolic -> MaterialTheme.colorScheme.primary
        FastStage.Catabolic -> MaterialTheme.colorScheme.tertiary
        FastStage.Ketogenic -> MaterialTheme.colorScheme.secondary
        FastStage.DeepKetogenic -> MaterialTheme.colorScheme.primary
    }
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier
            .clickable { index = (index + 1) % options.size }
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arc = Size(diameter, diameter)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arc,
                style = Stroke(width = stroke),
            )
            if (fraction > 0f) {
                drawArc(
                    color = progress,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arc,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(shown),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun presetLabel(goalMillis: Long): Int = when (goalMillis) {
    13 * 3_600_000L -> R.string.preset_13
    16 * 3_600_000L -> R.string.preset_16
    20 * 3_600_000L -> R.string.preset_20
    36 * 3_600_000L -> R.string.preset_36
    else -> R.string.preset_open
}

private fun presetDetail(goalMillis: Long): Int = when (goalMillis) {
    13 * 3_600_000L -> R.string.preset_13_detail
    16 * 3_600_000L -> R.string.preset_16_detail
    20 * 3_600_000L -> R.string.preset_20_detail
    36 * 3_600_000L -> R.string.preset_36_detail
    else -> R.string.preset_open_detail
}

@Composable
private fun IdleFast(
    fastGoal: Long,
    onFastGoal: (Long) -> Unit,
    onStart: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.idle_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.idle_body),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PresetPicker(fastGoal, onFastGoal, Modifier.padding(top = 16.dp).fillMaxWidth())
        Button(
            onClick = { onStart(fastGoal) },
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth(),
        ) {
            Text(stringResource(R.string.start))
        }
    }
}

@Composable
private fun RunningFast(
    fast: FastRecord,
    dry: List<DryInterval>,
    now: Long,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
    onEditStart: (Long) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var startRejected by rememberSaveable { mutableStateOf(false) }
    val elapsed = FastMath.elapsedMillis(fast.startedAt, now)
    val dryNow = FastMath.currentDryMillis(dry, now)
    val drying = dry.any { it.endedAt == null }
    val spoken = stringResource(R.string.elapsed) + ", " + FastMath.spokenElapsed(elapsed)
    val timer = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.elapsed),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = FastMath.formatElapsed(elapsed),
            modifier = Modifier
                .padding(top = 4.dp)
                .clearAndSetSemantics { contentDescription = spoken },
            style = timer,
        )
        GoalStatus(elapsed, fast.goalMillis)
        TextButton(
            onClick = {
                pickDateTime(context, fast.startedAt) { picked ->
                    startRejected = !onEditStart(picked)
                }
            },
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text(stringResource(R.string.started_at, FastMath.formatDateTime(fast.startedAt)))
        }
        if (startRejected) {
            Text(
                text = stringResource(R.string.start_invalid),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        StageCard(elapsed, Modifier.padding(top = 16.dp).fillMaxWidth())
        Card(Modifier.padding(top = 16.dp).fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(if (drying) R.string.dry_title else R.string.not_dry),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (drying) {
                    Text(
                        text = FastMath.formatElapsed(dryNow),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.dry_body),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (drying) {
                    OutlinedButton(
                        onClick = onEndDry,
                        modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.end_dry))
                    }
                } else {
                    Button(
                        onClick = onStartDry,
                        modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.start_dry))
                    }
                }
            }
        }
    }
}

@Composable
private fun StageCard(elapsed: Long, modifier: Modifier = Modifier) {
    val stage = FastMath.stage(elapsed)
    val title = StageText.title(stage)
    val body = StageText.body(stage)
    val range = when (stage) {
        FastStage.Anabolic -> R.string.stage_range_anabolic
        FastStage.Catabolic -> R.string.stage_range_catabolic
        FastStage.Ketogenic -> R.string.stage_range_ketogenic
        FastStage.DeepKetogenic -> R.string.stage_range_deep
    }
    val untilNext = FastMath.millisUntilNextStage(elapsed)
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(body),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(range),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (untilNext != null) {
                Text(
                    text = stringResource(R.string.stage_next, FastMath.formatHoursMinutes(untilNext)),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StageTrack(stage, Modifier.padding(top = 12.dp).fillMaxWidth())
            Text(
                text = stringResource(R.string.stage_guide),
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StageTrack(stage: FastStage, modifier: Modifier = Modifier) {
    val current = FastStage.entries.indexOf(stage)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FastStage.entries.forEachIndexed { index, _ ->
            val color = if (index <= current) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(color, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun WeightScreen(
    weights: List<WeightRecord>,
    unit: WeightUnit,
    goalGrams: Int,
    onSave: (Int, Long) -> Unit,
    onGoal: (Int) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var goalText by rememberSaveable { mutableStateOf("") }
    var whenAt by rememberSaveable { mutableLongStateOf(FastMath.startOfDay(System.currentTimeMillis())) }
    val grams = FastMath.parseWeightToGrams(text, unit)
    val goalParsed = FastMath.parseWeightToGrams(goalText, unit)
    val unitLabel = stringResource(if (unit == WeightUnit.Imperial) R.string.unit_lb else R.string.unit_kg)
    val fieldLabel = stringResource(if (unit == WeightUnit.Imperial) R.string.weight_lb else R.string.weight_kg)
    var pendingId by rememberSaveable { mutableLongStateOf(-1L) }
    val pending = weights.firstOrNull { it.id == pendingId }
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.latest),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (weights.isEmpty()) {
            Text(
                text = stringResource(R.string.no_weight),
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
        } else {
            val latest = weights.last()
            Text(
                text = "${FastMath.formatWeight(latest.grams, unit)} $unitLabel",
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = FastMath.formatDay(latest.at),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (weights.size >= 2) {
            val line = MaterialTheme.colorScheme.primary
            Sparkline(
                weights.map { it.grams.toFloat() },
                line,
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .height(96.dp),
                goal = if (goalGrams > 0) goalGrams.toFloat() else null,
                goalColor = MaterialTheme.colorScheme.tertiary,
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    FastMath.formatWeight(weights.first().grams, unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    FastMath.formatWeight(weights.last().grams, unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (weights.isNotEmpty()) {
            weights.asReversed().forEach { weight ->
                HorizontalDivider(Modifier.padding(top = 12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${FastMath.formatWeight(weight.grams, unit)} $unitLabel",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = FastMath.formatDay(weight.at),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { pendingId = weight.id }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.delete),
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.weight_goal),
            modifier = Modifier.padding(top = 24.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (goalGrams > 0) {
                "${FastMath.formatWeight(goalGrams, unit)} $unitLabel"
            } else {
                stringResource(R.string.weight_goal_none)
            },
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
        )
        OutlinedTextField(
            value = goalText,
            onValueChange = { next ->
                if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) goalText = next
            },
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
            label = { Text(stringResource(R.string.weight_goal)) },
            suffix = { Text(unitLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (goalParsed != null) {
                        onGoal(goalParsed)
                        goalText = ""
                    }
                },
                enabled = goalParsed != null,
            ) {
                Text(stringResource(R.string.save_goal))
            }
            if (goalGrams > 0) {
                TextButton(onClick = { onGoal(0) }) {
                    Text(stringResource(R.string.clear_goal))
                }
            }
        }
        Text(
            text = stringResource(R.string.when_label),
            modifier = Modifier.padding(top = 24.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = { pickDate(context, whenAt) { whenAt = it } },
        ) {
            Text(FastMath.formatDay(whenAt))
        }
        OutlinedTextField(
            value = text,
            onValueChange = { next ->
                if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) text = next
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(fieldLabel) },
            suffix = { Text(unitLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        Button(
            onClick = {
                if (grams != null) {
                    onSave(grams, whenAt)
                    text = ""
                    whenAt = FastMath.startOfDay(System.currentTimeMillis())
                }
            },
            enabled = grams != null,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text(stringResource(R.string.save_weight))
        }
    }
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingId = -1L },
            title = { Text(stringResource(R.string.delete_weight_title)) },
            text = {
                Text(
                    stringResource(R.string.delete_weight_body) +
                        "\n\n" +
                        "${FastMath.formatWeight(pending.grams, unit)} $unitLabel" +
                        "\n" +
                        FastMath.formatDay(pending.at),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingId = -1L
                        onDelete(pending.id)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingId = -1L }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun Sparkline(
    values: List<Float>,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    goal: Float? = null,
    goalColor: androidx.compose.ui.graphics.Color = color,
) {
    Canvas(modifier) {
        val min = minOf(values.min(), goal ?: values.min())
        val max = maxOf(values.max(), goal ?: values.max())
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val pad = 4.dp.toPx()
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = if (values.size == 1) 0f else index / (values.lastIndex).toFloat() * size.width
            val y = if (max == min) {
                size.height / 2f
            } else {
                size.height - pad - ((value - min) / span) * (size.height - pad * 2f)
            }
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
        val last = values.last()
        val lastY = if (max == min) {
            size.height / 2f
        } else {
            size.height - pad - ((last - min) / span) * (size.height - pad * 2f)
        }
        drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(size.width, lastY))
        if (goal != null) {
            val goalY = if (max == min) {
                size.height / 2f
            } else {
                size.height - pad - ((goal - min) / span) * (size.height - pad * 2f)
            }
            drawLine(
                color = goalColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
    }
}

@Composable
private fun MonthCalendar(fasts: List<Pair<Long, Long>>, modifier: Modifier = Modifier) {
    val zone = ZoneId.systemDefault()
    val current = YearMonth.now(zone)
    var year by rememberSaveable { mutableIntStateOf(current.year) }
    var month by rememberSaveable { mutableIntStateOf(current.monthValue) }
    val shown = YearMonth.of(year, month)
    val weekStart = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    val cells = FastMath.monthCells(
        year,
        month,
        fasts,
        System.currentTimeMillis(),
        zone,
        weekStart,
    )
    val title = shown.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()) + " " + shown.year
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    val previous = shown.minusMonths(1)
                    year = previous.year
                    month = previous.monthValue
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
                    year = next.year
                    month = next.monthValue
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
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val weeks = ArrayList(cells)
        while (weeks.size % 7 != 0) weeks.add(MonthCell(0, false, false))
        weeks.chunked(7).forEach { week ->
            Row(Modifier.padding(top = 4.dp)) {
                week.forEach { cell ->
                    Box(
                        Modifier.weight(1f).height(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (cell.day > 0) {
                            val marked = cell.inFast
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .background(
                                        when {
                                            marked -> MaterialTheme.colorScheme.primary
                                            cell.today -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        },
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cell.day.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (marked) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogScreen(
    history: List<FastSummary>,
    occupied: List<Pair<Long, Long>>,
    onAddPast: (Long, Long, Long?, Long?) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var pendingId by rememberSaveable { mutableLongStateOf(-1L) }
    val pending = history.firstOrNull { it.id == pendingId }
    Column(modifier) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            MonthCalendar(occupied, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_empty),
                    modifier = Modifier.padding(horizontal = 24.dp).padding(top = 24.dp).fillMaxWidth(),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.history_empty_body),
                    modifier = Modifier.padding(horizontal = 24.dp).padding(top = 8.dp).fillMaxWidth(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            history.forEachIndexed { index, fast ->
                    if (index > 0) HorizontalDivider()
                    val detail = if (fast.longestDryMillis > 0L) {
                        stringResource(R.string.log_dry, FastMath.formatHoursMinutes(fast.longestDryMillis))
                    } else {
                        stringResource(R.string.log_no_dry)
                    }
                    val reached = stringResource(
                        StageText.title(FastMath.stage(FastMath.elapsedMillis(fast.startedAt, fast.endedAt))),
                    )
                    ListItem(
                        overlineContent = {
                            Text(stringResource(R.string.started_at, FastMath.formatDateTime(fast.startedAt)))
                        },
                        headlineContent = {
                            Text(
                                text = FastMath.formatElapsed(FastMath.elapsedMillis(fast.startedAt, fast.endedAt)),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        },
                        supportingContent = {
                            Text(
                                reached + " · " +
                                    stringResource(R.string.ended_at, FastMath.formatDateTime(fast.endedAt)) +
                                    " · " + detail,
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { pendingId = fast.id }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.delete),
                                )
                            }
                        },
                    )
            }
        }
        Button(
            onClick = { adding = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.add_fast))
        }
    }
    if (adding) {
        PastFastDialog(
            occupied = occupied,
            onSave = { start, end, dryStart, dryEnd ->
                onAddPast(start, end, dryStart, dryEnd)
                adding = false
            },
            onDismiss = { adding = false },
        )
    }
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingId = -1L },
            title = { Text(stringResource(R.string.delete_fast_title)) },
            text = {
                Text(
                    stringResource(R.string.delete_fast_body) +
                        "\n\n" +
                        stringResource(R.string.started_at, FastMath.formatDateTime(pending.startedAt)) +
                        "\n" +
                        stringResource(R.string.ended_at, FastMath.formatDateTime(pending.endedAt)),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingId = -1L
                        onDelete(pending.id)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingId = -1L }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsDialog(
    unit: WeightUnit,
    theme: ThemeMode,
    onUnit: (WeightUnit) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.theme),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SettingsChoice(R.string.theme_system, R.string.theme_system_detail, theme == ThemeMode.System) {
                    onTheme(ThemeMode.System)
                }
                SettingsChoice(R.string.theme_light, R.string.theme_light_detail, theme == ThemeMode.Light) {
                    onTheme(ThemeMode.Light)
                }
                SettingsChoice(R.string.theme_dark, R.string.theme_dark_detail, theme == ThemeMode.Dark) {
                    onTheme(ThemeMode.Dark)
                }
                Text(
                    text = stringResource(R.string.units),
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SettingsChoice(R.string.unit_metric, R.string.unit_metric_detail, unit == WeightUnit.Metric) {
                    onUnit(WeightUnit.Metric)
                }
                SettingsChoice(R.string.unit_imperial, R.string.unit_imperial_detail, unit == WeightUnit.Imperial) {
                    onUnit(WeightUnit.Imperial)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
        },
    )
}

@Composable
private fun PastFastDialog(
    occupied: List<Pair<Long, Long>>,
    onSave: (Long, Long, Long?, Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val openedAt = remember { System.currentTimeMillis() }
    var start by rememberSaveable { mutableLongStateOf(openedAt - 3_600_000L) }
    var end by rememberSaveable { mutableLongStateOf(openedAt) }
    var includeDry by rememberSaveable { mutableStateOf(false) }
    var dryStart by rememberSaveable { mutableLongStateOf(openedAt - 3_600_000L) }
    var dryEnd by rememberSaveable { mutableLongStateOf(openedAt) }
    val now = System.currentTimeMillis()
    val orderOk = start < end && end <= now
    val overlaps = orderOk && occupied.any { FastMath.rangesOverlap(start, end, it.first, it.second) }
    val dryOk = !includeDry || FastMath.isValidDryInside(start, end, dryStart, dryEnd)
    val canSave = orderOk && !overlaps && dryOk
    val problem = when {
        !orderOk -> stringResource(R.string.time_order_error)
        overlaps -> stringResource(R.string.overlap_error)
        !dryOk -> stringResource(R.string.dry_inside_error)
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_fast)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DateTimeField(R.string.started_label, start) {
                    pickDateTime(context, start) { start = it }
                }
                DateTimeField(R.string.ended_label, end) {
                    pickDateTime(context, end) { end = it }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.dry_switch),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(
                        checked = includeDry,
                        onCheckedChange = { checked ->
                            includeDry = checked
                            if (checked) {
                                dryStart = start
                                dryEnd = end
                            }
                        },
                    )
                }
                if (includeDry) {
                    DateTimeField(R.string.dry_started, dryStart) {
                        pickDateTime(context, dryStart) { dryStart = it }
                    }
                    DateTimeField(R.string.dry_ended, dryEnd) {
                        pickDateTime(context, dryEnd) { dryEnd = it }
                    }
                }
                if (problem != null) {
                    Text(
                        text = problem,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(start, end, if (includeDry) dryStart else null, if (includeDry) dryEnd else null)
                },
                enabled = canSave,
            ) {
                Text(stringResource(R.string.save_weight))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun DateTimeField(label: Int, at: Long, onClick: () -> Unit) {
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = FastMath.formatDateTime(at),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun SettingsChoice(title: Int, detail: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun occupiedRanges(snapshot: FallowSnapshot, now: Long): List<Pair<Long, Long>> {
    val ranges = ArrayList<Pair<Long, Long>>()
    snapshot.history.forEach { ranges.add(it.startedAt to it.endedAt) }
    snapshot.active?.let { ranges.add(it.startedAt to now) }
    return ranges
}

private fun pickDate(context: android.content.Context, initial: Long, onPicked: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initial }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            val picked = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            onPicked(FastMath.startOfDay(picked.coerceAtMost(System.currentTimeMillis())))
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH),
    ).apply {
        datePicker.maxDate = System.currentTimeMillis()
    }.show()
}

private fun pickDateTime(context: android.content.Context, initial: Long, onPicked: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initial }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val picked = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    onPicked(picked.coerceAtMost(System.currentTimeMillis()))
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                DateFormat.is24HourFormat(context),
            ).show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH),
    ).apply {
        datePicker.maxDate = System.currentTimeMillis()
    }.show()
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomePreview() {
    val start = 1_700_000_000_000L
    val end = start + 18 * 3_600_000L
    FallowTheme {
        FallowScaffold(
            dest = Dest.Home,
            snapshot = FallowSnapshot(
                ready = true,
                active = FastRecord(3, end, 0L),
                dry = listOf(DryInterval(end + 2 * 3_600_000L, null)),
                history = listOf(
                    FastSummary(2, start + 86_400_000L, start + 86_400_000L + 20 * 3_600_000L, 0L, 0L),
                    FastSummary(1, start, end, 0L, 0L),
                ),
                weights = listOf(
                    WeightRecord(1, start, 73_200),
                    WeightRecord(2, start + 86_400_000L, 72_600),
                    WeightRecord(3, start + 2 * 86_400_000L, 72_400),
                ),
            ),
            now = end + 14 * 3_600_000L + 22 * 60_000L,
            unit = WeightUnit.Metric,
            onDest = {},
            onStart = { _ -> },
            onStartDry = {},
            onEndDry = {},
            theme = ThemeMode.System,
            onEnd = {},
            onEditStart = { true },
            onWeight = { _, _ -> },
            onAddPast = { _, _, _, _ -> },
            onDeleteFast = {},
            onDeleteWeight = {},
            onUnit = {},
            onTheme = {},
            clockStyle = ClockStyle.Analog,
            onClockStyle = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun IdlePreview() {
    FallowTheme {
        FallowScaffold(
            dest = Dest.Today,
            snapshot = FallowSnapshot(true, null, emptyList(), emptyList(), emptyList()),
            now = 0L,
            unit = WeightUnit.Metric,
            onDest = {},
            onStart = { _ -> },
            onStartDry = {},
            onEndDry = {},
            theme = ThemeMode.System,
            onEnd = {},
            onEditStart = { true },
            onWeight = { _, _ -> },
            onAddPast = { _, _, _, _ -> },
            onDeleteFast = {},
            onDeleteWeight = {},
            onUnit = {},
            onTheme = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun RunningPreview() {
    val start = 1_700_000_000_000L
    FallowTheme {
        FallowScaffold(
            dest = Dest.Today,
            snapshot = FallowSnapshot(
                ready = true,
                active = FastRecord(1, start, 0L),
                dry = listOf(
                    DryInterval(start, start + 3 * 3_600_000L),
                    DryInterval(start + 10 * 3_600_000L, null),
                ),
                history = emptyList(),
                weights = emptyList(),
            ),
            now = start + 14 * 3_600_000L + 22 * 60_000L,
            unit = WeightUnit.Metric,
            onDest = {},
            onStart = { _ -> },
            onStartDry = {},
            onEndDry = {},
            theme = ThemeMode.System,
            onEnd = {},
            onEditStart = { true },
            onWeight = { _, _ -> },
            onAddPast = { _, _, _, _ -> },
            onDeleteFast = {},
            onDeleteWeight = {},
            onUnit = {},
            onTheme = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun WeightPreview() {
    val start = 1_700_000_000_000L
    FallowTheme {
        FallowScaffold(
            dest = Dest.Weight,
            snapshot = FallowSnapshot(
                ready = true,
                active = null,
                dry = emptyList(),
                history = emptyList(),
                weights = listOf(
                    WeightRecord(1, start, 73_200),
                    WeightRecord(2, start + 86_400_000L, 72_600),
                    WeightRecord(3, start + 2 * 86_400_000L, 72_400),
                ),
            ),
            now = start,
            unit = WeightUnit.Imperial,
            onDest = {},
            onStart = { _ -> },
            onStartDry = {},
            onEndDry = {},
            theme = ThemeMode.System,
            onEnd = {},
            onEditStart = { true },
            onWeight = { _, _ -> },
            onAddPast = { _, _, _, _ -> },
            onDeleteFast = {},
            onDeleteWeight = {},
            onUnit = {},
            onTheme = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LogPreview() {
    val end = 1_700_200_000_000L
    FallowTheme {
        FallowScaffold(
            dest = Dest.Log,
            snapshot = FallowSnapshot(
                ready = true,
                active = null,
                dry = emptyList(),
                history = listOf(
                    FastSummary(1, end - 18 * 3_600_000L, end, 0L, 3 * 3_600_000L),
                    FastSummary(2, end - 40 * 3_600_000L, end - 22 * 3_600_000L, 0L, 0L),
                ),
                weights = emptyList(),
            ),
            now = end,
            unit = WeightUnit.Metric,
            onDest = {},
            onStart = { _ -> },
            onStartDry = {},
            onEndDry = {},
            theme = ThemeMode.System,
            onEnd = {},
            onEditStart = { true },
            onWeight = { _, _ -> },
            onAddPast = { _, _, _, _ -> },
            onDeleteFast = {},
            onDeleteWeight = {},
            onUnit = {},
            onTheme = {},
        )
    }
}

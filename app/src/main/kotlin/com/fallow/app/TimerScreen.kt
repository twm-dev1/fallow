package com.fallow.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun TimerScreen(
    snapshot: FallowSnapshot,
    now: Long,
    clockStyle: ClockStyle,
    onClockStyle: (ClockStyle) -> Unit,
    fastGoal: Long,
    hypercarnivore: HypercarnivoreConfig,
    onSelectGoal: (Long) -> Unit,
    onOpenGoalPicker: () -> Unit,
    onOpenHypercarnivore: () -> Unit,
    onOpenHypercarnivoreScience: () -> Unit,
    onSetCarnivoreDay: (String, Boolean?) -> Unit,
    onStart: (Long, Long?) -> Unit,
    onRequestEnd: () -> Unit,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
    onEditStart: (Long) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val active = snapshot.active
    val stats = FastMath.fastStats(snapshot.history, active, now)
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (active == null) {
            IdleTimerCard(
                snapshot = snapshot,
                now = now,
                fastGoal = fastGoal,
                onSelectGoal = onSelectGoal,
                onOpenGoalPicker = onOpenGoalPicker,
                onStart = onStart,
            )
            HypercarnivoreTimerCard(
                config = hypercarnivore,
                snapshot = snapshot,
                now = now,
                onConfigure = onOpenHypercarnivore,
                onOpenScience = onOpenHypercarnivoreScience,
                onSetCarnivoreDay = onSetCarnivoreDay,
            )
            MomentumStrip(stats)
            ZonesOverviewCard(elapsed = null)
        } else {
            ActiveTimerCard(
                fast = active,
                now = now,
                clockStyle = clockStyle,
                onClockStyle = onClockStyle,
                onEditStart = onEditStart,
                onOpenGoalPicker = onOpenGoalPicker,
                onRequestEnd = onRequestEnd,
            )
            if (hypercarnivore.enabled) {
                HypercarnivoreTimerCard(
                    config = hypercarnivore,
                    snapshot = snapshot,
                    now = now,
                    onConfigure = onOpenHypercarnivore,
                    onOpenScience = onOpenHypercarnivoreScience,
                    onSetCarnivoreDay = onSetCarnivoreDay,
                )
            }
            DryFastCard(
                dry = snapshot.dry,
                now = now,
                onStartDry = onStartDry,
                onEndDry = onEndDry,
            )
            ZonesOverviewCard(elapsed = FastMath.elapsedMillis(active.startedAt, now))
        }
    }
}

@Composable
private fun ActiveTimerCard(
    fast: FastRecord,
    now: Long,
    clockStyle: ClockStyle,
    onClockStyle: (ClockStyle) -> Unit,
    onEditStart: (Long) -> Boolean,
    onOpenGoalPicker: () -> Unit,
    onRequestEnd: () -> Unit,
) {
    val context = LocalContext.current
    var startRejected by rememberSaveable { mutableStateOf(false) }
    val elapsed = FastMath.elapsedMillis(fast.startedAt, now)
    val stage = FastMath.stage(elapsed)
    val spoken = stringResource(R.string.elapsed) + ", " + FastMath.spokenElapsed(elapsed)

    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StageBadge(stage)
            CompactClockToggle(style = clockStyle, onStyle = onClockStyle)
        }

        Spacer(Modifier.height(14.dp))

        when (clockStyle) {
            ClockStyle.Ring -> HeroStageRing(
                elapsed = elapsed,
                goalMillis = fast.goalMillis,
                stage = stage,
                spoken = spoken,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(258.dp),
            )
            ClockStyle.Digital -> HeroDigitalDisplay(
                elapsed = elapsed,
                goalMillis = fast.goalMillis,
                stage = stage,
                spoken = spoken,
                modifier = Modifier.fillMaxWidth(),
            )
            ClockStyle.Analog -> Column(
                Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = spoken },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnalogFastClock(
                    elapsed = elapsed,
                    stage = stage,
                    modifier = Modifier.fillMaxWidth().height(228.dp),
                )
                Text(
                    text = FastMath.formatElapsed(elapsed),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TimerMetaTile(
                label = stringResource(R.string.started_label),
                value = FastMath.formatShortDateTime(fast.startedAt),
                icon = Icons.Outlined.Edit,
                onClick = {
                    pickDateTime(context, fast.startedAt) { picked ->
                        startRejected = !onEditStart(picked)
                    }
                },
                modifier = Modifier.weight(1f),
            )
            val targetText = if (fast.goalMillis > 0L) {
                FastMath.formatShortDateTime(fast.startedAt + fast.goalMillis)
            } else {
                stringResource(R.string.preset_open)
            }
            val goalLabel = if (fast.goalMillis > 0L) {
                stringResource(R.string.goal_target_label, formatPresetShort(fast.goalMillis))
            } else {
                stringResource(R.string.readout_goal)
            }
            TimerMetaTile(
                label = goalLabel,
                value = targetText,
                icon = Icons.Outlined.Flag,
                onClick = onOpenGoalPicker,
                modifier = Modifier.weight(1f),
            )
        }

        if (startRejected) {
            Text(
                text = stringResource(R.string.start_invalid),
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = onRequestEnd,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
            ),
        ) {
            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.end_fast), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun TimerMetaTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = value,
                modifier = Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactClockToggle(
    style: ClockStyle,
    onStyle: (ClockStyle) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            ClockStyle.entries.forEach { item ->
                val selected = item == style
                val label = when (item) {
                    ClockStyle.Ring -> stringResource(R.string.clock_ring)
                    ClockStyle.Digital -> stringResource(R.string.clock_digital)
                    ClockStyle.Analog -> stringResource(R.string.clock_analog)
                }
                Surface(
                    onClick = { onStyle(item) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) {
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
private fun HeroStageRing(
    elapsed: Long,
    goalMillis: Long,
    stage: FastStage,
    spoken: String,
    modifier: Modifier = Modifier,
) {
    val dark = LocalFallowDark.current
    val untilStage = FastMath.millisUntilNextStage(elapsed)
    val untilGoal = FastMath.millisUntilGoal(elapsed, goalMillis)
    val options = ArrayList<Int>(3)
    options.add(R.string.elapsed)
    if (untilGoal != null) options.add(R.string.readout_remaining)
    if (untilStage != null) options.add(R.string.readout_next)
    var index by rememberSaveable { mutableIntStateOf(0) }
    val shown = options[index % options.size]

    val fraction = FastMath.ringFraction(elapsed, goalMillis)
    val percent = (fraction * 100f).roundToInt()
    val goalReached = untilGoal != null && untilGoal <= 0L

    val mainValue = when (shown) {
        R.string.readout_next -> FastMath.formatHoursMinutes(untilStage ?: 0L)
        R.string.readout_remaining -> if (untilGoal != null && untilGoal > 0L) {
            FastMath.formatElapsed(untilGoal)
        } else {
            "+${FastMath.formatHoursMinutes(-(untilGoal ?: 0L))}"
        }
        else -> FastMath.formatElapsed(elapsed)
    }

    val topCaption = when (shown) {
        R.string.readout_next -> stringResource(R.string.readout_next).uppercase()
        R.string.readout_remaining -> if (goalReached) {
            stringResource(R.string.goal_past_short).uppercase()
        } else {
            stringResource(R.string.readout_remaining).uppercase()
        }
        else -> if (goalMillis > 0L) {
            "${stringResource(R.string.elapsed).uppercase()} · $percent%"
        } else {
            stringResource(R.string.elapsed).uppercase()
        }
    }

    val bottomCaption = when {
        goalReached -> stringResource(R.string.goal_reached_badge, FastMath.formatHoursMinutes(goalMillis))
        goalMillis > 0L -> stringResource(R.string.goal_of_target, FastMath.formatHoursMinutes(goalMillis))
        untilStage != null -> stringResource(R.string.stage_next_short, FastMath.formatHoursMinutes(untilStage))
        else -> stringResource(R.string.stage_deep)
    }

    val stageColor = StageColors.color(stage, dark)
    val startColor = StageColors.color(FastStage.Anabolic, dark)
    val goalColor = MaterialTheme.colorScheme.secondary
    val activeColor = if (goalReached) goalColor else stageColor
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.surface
    val spanMillis = if (goalMillis > 0L) goalMillis else FastMath.KETOGENIC_END

    Box(
        modifier
            .clickable { index = (index + 1) % options.size }
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val inset = stroke / 2f + 6.dp.toPx()
            val diameter = size.minDimension - inset * 2f
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = diameter / 2f

            // Background track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )

            // Active sweep with warm gradient
            if (fraction > 0f) {
                val sweep = (360f * fraction).coerceAtLeast(3f)
                val brush = Brush.sweepGradient(
                    0f to activeColor,
                    0.25f to startColor,
                    0.65f to stageColor,
                    1f to activeColor,
                    center = center,
                )
                drawArc(
                    brush = brush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )

                // Subtle highlight dot at arc head
                val headAngleRad = Math.toRadians((-90f + sweep).toDouble())
                val headOffset = Offset(
                    center.x + cos(headAngleRad).toFloat() * radius,
                    center.y + sin(headAngleRad).toFloat() * radius,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 4.dp.toPx(),
                    center = headOffset,
                )
            }

            // Zone boundary markers on the track (4h, 16h, 24h)
            val milestones = longArrayOf(FastMath.ANABOLIC_END, FastMath.CATABOLIC_END, FastMath.KETOGENIC_END)
            for (boundary in milestones) {
                if (boundary < spanMillis) {
                    val f = boundary.toFloat() / spanMillis.toFloat()
                    val rad = Math.toRadians((-90f + 360f * f).toDouble())
                    val inner = radius - stroke / 2f + 2.dp.toPx()
                    val outer = radius + stroke / 2f - 2.dp.toPx()
                    drawLine(
                        color = tickColor.copy(alpha = 0.7f),
                        start = Offset(center.x + cos(rad).toFloat() * inner, center.y + sin(rad).toFloat() * inner),
                        end = Offset(center.x + cos(rad).toFloat() * outer, center.y + sin(rad).toFloat() * outer),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = topCaption,
                style = MaterialTheme.typography.labelSmall,
                color = if (goalReached) goalColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = mainValue,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                ),
                textAlign = TextAlign.Center,
            )
            Text(
                text = bottomCaption,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = if (goalReached) goalColor else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HeroDigitalDisplay(
    elapsed: Long,
    goalMillis: Long,
    stage: FastStage,
    spoken: String,
    modifier: Modifier = Modifier,
) {
    val dark = LocalFallowDark.current
    val stageColor = StageColors.color(stage, dark)
    val fraction = FastMath.ringFraction(elapsed, goalMillis)
    val untilGoal = FastMath.millisUntilGoal(elapsed, goalMillis)
    val goalReached = untilGoal != null && untilGoal <= 0L

    Column(
        modifier
            .padding(vertical = 20.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.elapsed).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = FastMath.formatElapsed(elapsed),
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
        )
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = if (goalReached) MaterialTheme.colorScheme.secondary else stageColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        if (untilGoal != null) {
            val status = if (untilGoal > 0L) {
                stringResource(R.string.goal_left, FastMath.formatHoursMinutes(untilGoal), FastMath.formatHoursMinutes(goalMillis))
            } else {
                stringResource(R.string.goal_reached_badge, FastMath.formatHoursMinutes(goalMillis))
            }
            Text(
                text = status,
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (goalReached) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AnalogFastClock(
    elapsed: Long,
    stage: FastStage,
    modifier: Modifier = Modifier,
) {
    val dark = LocalFallowDark.current
    val hands = FastMath.clockHands(elapsed)
    val ring = MaterialTheme.colorScheme.outlineVariant
    val tick = MaterialTheme.colorScheme.onSurfaceVariant
    val hand = MaterialTheme.colorScheme.onSurface
    val second = StageColors.color(stage, dark)
    val dialFill = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier) {
        val radius = size.minDimension / 2f - 4.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        fun point(degrees: Float, length: Float): Offset {
            val radians = Math.toRadians(degrees.toDouble() - 90.0)
            return Offset(
                center.x + cos(radians).toFloat() * length,
                center.y + sin(radians).toFloat() * length,
            )
        }
        drawCircle(color = dialFill, radius = radius, center = center)
        drawCircle(
            color = ring,
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        for (index in 0 until 12) {
            val outer = radius - 8.dp.toPx()
            val inner = outer - if (index % 3 == 0) 13.dp.toPx() else 7.dp.toPx()
            drawLine(
                color = if (index % 3 == 0) hand.copy(alpha = 0.7f) else tick.copy(alpha = 0.5f),
                start = point(index * 30f, inner),
                end = point(index * 30f, outer),
                strokeWidth = if (index % 3 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        drawLine(
            color = hand,
            start = center,
            end = point(hands.hourDegrees, radius * 0.46f),
            strokeWidth = 4.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = hand,
            start = center,
            end = point(hands.minuteDegrees, radius * 0.68f),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = second,
            start = center,
            end = point(hands.secondDegrees, radius * 0.78f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(color = second, radius = 4.5.dp.toPx(), center = center)
    }
}

@Composable
private fun IdleTimerCard(
    snapshot: FallowSnapshot,
    now: Long,
    fastGoal: Long,
    onSelectGoal: (Long) -> Unit,
    onOpenGoalPicker: () -> Unit,
    onStart: (Long, Long?) -> Unit,
) {
    val context = LocalContext.current
    val eatingMillis = FastMath.eatingWindowMillis(snapshot.history, null, now)
    val lastFast = snapshot.history.firstOrNull()
    var backdateRejected by rememberSaveable { mutableStateOf(false) }

    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PillTag(
                text = stringResource(if (eatingMillis != null) R.string.eating_window else R.string.ready_to_fast),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary,
            )
            if (lastFast != null) {
                val lastDuration = FastMath.elapsedMillis(lastFast.startedAt, lastFast.endedAt)
                Text(
                    text = stringResource(R.string.last_fast_short, FastMath.formatHoursMinutes(lastDuration)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (eatingMillis != null) {
            Text(
                text = FastMath.formatHoursMinutes(eatingMillis),
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = stringResource(R.string.since_last_fast),
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(R.string.idle_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.idle_body),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(stringResource(R.string.choose_protocol))
            Text(
                text = formatPresetSubtitle(fastGoal),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FastPresets.choices.forEach { goal ->
                val selected = goal == fastGoal
                ProtocolPill(
                    label = formatPresetShort(goal),
                    selected = selected,
                    onClick = { onSelectGoal(goal) },
                )
            }
            val isCustom = fastGoal > 0L && !FastPresets.isPreset(fastGoal)
            ProtocolPill(
                label = if (isCustom) "${fastGoal / FastPresets.HOUR}h" else stringResource(R.string.preset_custom),
                selected = isCustom,
                icon = Icons.Outlined.Tune,
                onClick = onOpenGoalPicker,
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { onStart(fastGoal, null) },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            val startLabel = if (fastGoal > 0L) {
                stringResource(R.string.start_with_goal, formatPresetShort(fastGoal))
            } else {
                stringResource(R.string.start)
            }
            Text(startLabel, style = MaterialTheme.typography.labelLarge)
        }

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(
                onClick = {
                    val nowMs = System.currentTimeMillis()
                    pickDateTime(context, nowMs - 3_600_000L) { picked ->
                        val ok = FastMath.isValidActiveStart(
                            picked,
                            System.currentTimeMillis(),
                            snapshot.history.map { it.startedAt to it.endedAt },
                        )
                        backdateRejected = !ok
                        if (ok) onStart(fastGoal, picked)
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.started_earlier), style = MaterialTheme.typography.labelMedium)
            }
        }

        if (backdateRejected) {
            Text(
                text = stringResource(R.string.start_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ProtocolPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MomentumStrip(stats: FastStats) {
    if (stats.completedCount == 0 && stats.currentStreak == 0) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MiniStatPill(
            label = stringResource(R.string.kpi_streak),
            value = "${stats.currentStreak}",
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        MiniStatPill(
            label = stringResource(R.string.kpi_avg_7),
            value = if (stats.averageMillis > 0L) FastMath.formatHoursMinutes(stats.averageMillis) else "—",
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
        )
        MiniStatPill(
            label = stringResource(R.string.kpi_total_fasts),
            value = "${stats.completedCount}",
            accent = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DryFastCard(
    dry: List<DryInterval>,
    now: Long,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
) {
    val drying = dry.any { it.endedAt == null }
    val dryNow = FastMath.currentDryMillis(dry, now)
    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (drying) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        tint = if (drying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (drying) R.string.dry_title else R.string.dry_optional),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (drying) {
                    Text(
                        text = FastMath.formatElapsed(dryNow),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.dry_body_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (drying) {
                OutlinedButton(
                    onClick = onEndDry,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.end_dry_short), style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Button(
                    onClick = onStartDry,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text(stringResource(R.string.start_dry_short), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ZonesOverviewCard(elapsed: Long?) {
    val dark = LocalFallowDark.current
    val currentStage = elapsed?.let { FastMath.stage(it) }
    var expandedStage by rememberSaveable { mutableStateOf<FastStage?>(null) }
    val activeExpanded = expandedStage ?: currentStage

    EditorialCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                SectionLabel(stringResource(R.string.zones_title))
            }
            if (elapsed != null) {
                val untilNext = FastMath.millisUntilNextStage(elapsed)
                if (untilNext != null) {
                    Text(
                        text = stringResource(R.string.stage_next_short, FastMath.formatHoursMinutes(untilNext)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        FastStage.entries.forEachIndexed { idx, stage ->
            val progress = elapsed?.let { FastMath.stageProgress(it, stage) } ?: 0f
            val isCurrent = stage == currentStage
            val isDone = currentStage != null && stage.ordinal < currentStage.ordinal
            val isExpanded = activeExpanded == stage
            val zoneColor = StageColors.color(stage, dark)
            val zoneBg = StageColors.container(stage, dark)

            Surface(
                onClick = {
                    expandedStage = if (isExpanded) null else stage
                },
                shape = RoundedCornerShape(14.dp),
                color = if (isCurrent) zoneBg.copy(alpha = 0.45f) else Color.Transparent,
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .background(
                                    color = when {
                                        isDone -> zoneColor
                                        isCurrent -> zoneBg
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isDone -> Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                isCurrent -> Box(Modifier.size(10.dp).background(zoneColor, CircleShape))
                                else -> Box(
                                    Modifier.size(7.dp).background(
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        CircleShape,
                                    ),
                                )
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(StageText.title(stage)),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent || isDone) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                Text(
                                    text = stringResource(StageText.range(stage)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isCurrent && FastMath.stageEndMillis(stage) != null) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = zoneColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }

                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = stringResource(StageText.body(stage)),
                            modifier = Modifier.padding(start = 38.dp, top = 6.dp, end = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (idx < FastStage.entries.lastIndex) {
                Spacer(Modifier.height(4.dp))
            }
        }

        Text(
            text = stringResource(R.string.stage_guide),
            modifier = Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

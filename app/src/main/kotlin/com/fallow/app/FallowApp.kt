package com.fallow.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

private enum class Dest(val label: Int, val icon: ImageVector) {
    Today(R.string.nav_today, Icons.Filled.Timer),
    Weight(R.string.nav_weight, Icons.Filled.MonitorWeight),
    Log(R.string.nav_log, Icons.Filled.History),
}

private val Drinks = listOf(150, 250, 500)

@Composable
fun FallowApp(model: FallowViewModel) {
    val snapshot by model.state.collectAsStateWithLifecycle()
    var dest by rememberSaveable { mutableStateOf(Dest.Today) }
    val now = rememberNow(running = dest == Dest.Today && snapshot.active != null)
    FallowTheme {
        FallowScaffold(
            dest = dest,
            snapshot = snapshot,
            now = now,
            onDest = { dest = it },
            onStart = model::startFast,
            onStartDry = model::startDry,
            onEndDry = model::endDry,
            onWater = model::addWater,
            onEnd = model::endFast,
            onWeight = model::addWeight,
        )
    }
}

/**
 * The clock is the difference between now and the fast's start.
 * This loop runs only while Today is visible and the activity is at least started.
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
    onDest: (Dest) -> Unit,
    onStart: () -> Unit,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
    onWater: (Int) -> Unit,
    onEnd: () -> Unit,
    onWeight: (Int) -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val fasting = snapshot.ready && snapshot.active != null && dest == Dest.Today
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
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
                    Dest.Today -> {
                        val active = snapshot.active
                        if (active == null) {
                            IdleFast(onStart, Modifier.weight(1f))
                        } else {
                            RunningFast(
                                fast = active,
                                sips = snapshot.sips,
                                dry = snapshot.dry,
                                now = now,
                                onStartDry = onStartDry,
                                onEndDry = onEndDry,
                                onWater = onWater,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Dest.Weight -> WeightScreen(snapshot.weights, onWeight, Modifier.weight(1f))
                    Dest.Log -> LogScreen(snapshot.history, Modifier.weight(1f))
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
}

@Composable
private fun IdleFast(onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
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
        Button(
            onClick = onStart,
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth(),
        ) {
            Text(stringResource(R.string.start))
        }
        OnDeviceNote(Modifier.padding(top = 24.dp))
    }
}

@Composable
private fun RunningFast(
    fast: FastRecord,
    sips: List<SipRecord>,
    dry: List<DryInterval>,
    now: Long,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
    onWater: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val elapsed = FastMath.elapsedMillis(fast.startedAt, now)
    val dryNow = FastMath.currentDryMillis(dry, now)
    val longest = FastMath.longestDryMillis(dry, now)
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
        Text(
            text = stringResource(R.string.started_at, FastMath.formatClock(fast.startedAt)),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
                if (longest > 0L) {
                    Text(
                        text = stringResource(R.string.longest_dry, FastMath.formatHoursMinutes(longest)),
                        modifier = Modifier.padding(top = 8.dp),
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
        Text(
            text = stringResource(R.string.water),
            modifier = Modifier.padding(top = 24.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.water_hint),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.padding(top = 12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Drinks.forEach { ml ->
                FilledTonalButton(
                    onClick = { onWater(ml) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.milliliters, ml))
                }
            }
        }
        sips.takeLast(4).asReversed().forEach { sip ->
            ListItem(
                headlineContent = { Text(stringResource(R.string.milliliters, sip.milliliters)) },
                supportingContent = { Text(FastMath.formatClock(sip.at)) },
            )
        }
        OnDeviceNote(Modifier.padding(top = 16.dp, bottom = 8.dp))
    }
}

@Composable
private fun WeightScreen(
    weights: List<WeightRecord>,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val grams = FastMath.parseKilogramsToGrams(text)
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
                text = stringResource(R.string.kg_unit).let { unit ->
                    "${FastMath.formatKilograms(latest.grams)} $unit"
                },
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
                weights.map { it.grams },
                line,
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .height(96.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    FastMath.formatKilograms(weights.first().grams),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    FastMath.formatKilograms(weights.last().grams),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { next ->
                if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) text = next
            },
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth(),
            label = { Text(stringResource(R.string.weight_hint)) },
            suffix = { Text(stringResource(R.string.kg_unit)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        Button(
            onClick = {
                if (grams != null) {
                    onSave(grams)
                    text = ""
                }
            },
            enabled = grams != null,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text(stringResource(R.string.save_weight))
        }
        OnDeviceNote(Modifier.padding(top = 24.dp, bottom = 16.dp))
    }
}

@Composable
private fun Sparkline(
    grams: List<Int>,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val min = grams.min().toFloat()
        val max = grams.max().toFloat()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val pad = 4.dp.toPx()
        val path = Path()
        grams.forEachIndexed { index, value ->
            val x = if (grams.size == 1) 0f else index / (grams.lastIndex).toFloat() * size.width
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
        val last = grams.last().toFloat()
        val lastY = if (max == min) {
            size.height / 2f
        } else {
            size.height - pad - ((last - min) / span) * (size.height - pad * 2f)
        }
        drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(size.width, lastY))
    }
}

@Composable
private fun LogScreen(history: List<FastSummary>, modifier: Modifier = Modifier) {
    if (history.isEmpty()) {
        Column(
            modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.history_empty),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.history_empty_body),
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OnDeviceNote(Modifier.padding(top = 24.dp))
        }
        return
    }
    Column(modifier.verticalScroll(rememberScrollState())) {
        history.forEachIndexed { index, fast ->
            if (index > 0) HorizontalDivider()
            val detail = logDetail(fast)
            ListItem(
                overlineContent = { Text(FastMath.formatDay(fast.endedAt)) },
                headlineContent = {
                    Text(
                        text = FastMath.formatElapsed(FastMath.elapsedMillis(fast.startedAt, fast.endedAt)),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    )
                },
                supportingContent = { Text(detail) },
            )
        }
        OnDeviceNote(Modifier.padding(16.dp))
    }
}

@Composable
private fun logDetail(fast: FastSummary): String {
    val dry = if (fast.longestDryMillis > 0L) {
        stringResource(R.string.log_dry, FastMath.formatHoursMinutes(fast.longestDryMillis))
    } else {
        stringResource(R.string.log_no_dry)
    }
    return if (fast.totalMl > 0) {
        dry + " · " + stringResource(R.string.log_water, fast.totalMl)
    } else {
        dry
    }
}

@Composable
private fun OnDeviceNote(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.on_device),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun IdlePreview() {
    FallowTheme {
        FallowScaffold(
            dest = Dest.Today,
            snapshot = FallowSnapshot(true, null, emptyList(), emptyList(), emptyList(), emptyList()),
            now = 0L,
            onDest = {},
            onStart = {},
            onStartDry = {},
            onEndDry = {},
            onWater = {},
            onEnd = {},
            onWeight = {},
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
                sips = listOf(SipRecord(start + 4 * 3_600_000L, 250)),
                dry = listOf(
                    DryInterval(start, start + 3 * 3_600_000L),
                    DryInterval(start + 10 * 3_600_000L, null),
                ),
                history = emptyList(),
                weights = emptyList(),
            ),
            now = start + 14 * 3_600_000L + 22 * 60_000L,
            onDest = {},
            onStart = {},
            onStartDry = {},
            onEndDry = {},
            onWater = {},
            onEnd = {},
            onWeight = {},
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
                sips = emptyList(),
                dry = emptyList(),
                history = emptyList(),
                weights = listOf(
                    WeightRecord(start, 73_200),
                    WeightRecord(start + 86_400_000L, 72_600),
                    WeightRecord(start + 2 * 86_400_000L, 72_400),
                ),
            ),
            now = start,
            onDest = {},
            onStart = {},
            onStartDry = {},
            onEndDry = {},
            onWater = {},
            onEnd = {},
            onWeight = {},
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
                sips = emptyList(),
                dry = emptyList(),
                history = listOf(
                    FastSummary(1, end - 18 * 3_600_000L, end, 0L, 500, 3 * 3_600_000L),
                    FastSummary(2, end - 40 * 3_600_000L, end - 22 * 3_600_000L, 0L, 0, 0L),
                ),
                weights = emptyList(),
            ),
            now = end,
            onDest = {},
            onStart = {},
            onStartDry = {},
            onEndDry = {},
            onWater = {},
            onEnd = {},
            onWeight = {},
        )
    }
}

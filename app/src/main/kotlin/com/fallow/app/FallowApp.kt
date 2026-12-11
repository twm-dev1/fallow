package com.fallow.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

private enum class Dest(val label: Int) {
    Today(R.string.nav_today),
    Weight(R.string.nav_weight),
    Log(R.string.nav_log),
}

private val Goals = listOf(16, 18, 20, 24, 36)
private val Drinks = listOf(150, 250, 500)

@Composable
fun FallowApp(model: FallowViewModel) {
    val snapshot by model.state.collectAsStateWithLifecycle()
    var dest by rememberSaveable { mutableStateOf(Dest.Today) }
    val now = rememberNow(running = dest == Dest.Today && snapshot.active != null)
    FallowTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(Ink)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp),
        ) {
            Masthead(dest) { dest = it }
            if (!snapshot.ready) return@Column
            when (dest) {
                Dest.Today -> TodayScreen(
                    snapshot = snapshot,
                    now = now,
                    onStart = model::startFast,
                    onWater = model::addWater,
                    onEnd = model::endFast,
                )
                Dest.Weight -> WeightScreen(snapshot.weights, model::addWeight)
                Dest.Log -> LogScreen(snapshot.history)
            }
        }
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

@Composable
private fun Masthead(dest: Dest, onSelect: (Dest) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 28.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            fontFamily = Serif,
            fontSize = 28.sp,
            color = Paper,
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Dest.entries.forEach { item ->
                val selected = item == dest
                Column(
                    Modifier.quietClick { onSelect(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(item.label),
                        fontFamily = Sans,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 14.sp,
                        color = if (selected) Paper else Faint,
                    )
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .height(1.dp)
                            .width(if (selected) 18.dp else 0.dp)
                            .background(Apricot),
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(
    snapshot: FallowSnapshot,
    now: Long,
    onStart: (Int) -> Unit,
    onWater: (Int) -> Unit,
    onEnd: () -> Unit,
) {
    val active = snapshot.active
    if (active == null) {
        IdleFast(onStart)
    } else {
        RunningFast(active, snapshot.sips, now, onWater, onEnd)
    }
}

@Composable
private fun IdleFast(onStart: (Int) -> Unit) {
    var hours by rememberSaveable { mutableStateOf(16) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            text = stringResource(R.string.idle_title),
            fontFamily = Serif,
            fontSize = 40.sp,
            lineHeight = 46.sp,
            color = Paper,
        )
        FlowRow(
            Modifier.padding(top = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Goals.forEach { goal ->
                QuietChip("${goal}h", selected = goal == hours) { hours = goal }
            }
        }
        Spacer(Modifier.height(28.dp))
        PaperButton(stringResource(R.string.start)) { onStart(hours) }
        Footer()
    }
}

@Composable
private fun RunningFast(
    fast: FastRecord,
    sips: List<SipRecord>,
    now: Long,
    onWater: (Int) -> Unit,
    onEnd: () -> Unit,
) {
    val elapsed = FastMath.elapsedMillis(fast.startedAt, now)
    val sipTimes = sips.map { it.at }
    val dry = FastMath.currentDryMillis(fast.startedAt, now, sipTimes)
    val longest = FastMath.longestDryMillis(fast.startedAt, now, sipTimes)
    val fraction = (elapsed.toFloat() / fast.goalMillis.toFloat()).coerceIn(0f, 1f)
    val goalHours = (fast.goalMillis / 3_600_000L).toInt()
    val past = elapsed >= fast.goalMillis
    var confirming by rememberSaveable { mutableStateOf(false) }
    val spoken = stringResource(R.string.elapsed) + " " + FastMath.spokenElapsed(elapsed)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            text = stringResource(R.string.elapsed).uppercase(),
            fontFamily = Sans,
            fontSize = 11.sp,
            letterSpacing = 2.2.sp,
            color = Faint,
        )
        Text(
            text = FastMath.formatElapsed(elapsed),
            modifier = Modifier
                .padding(top = 6.dp)
                .clearAndSetSemantics { contentDescription = spoken },
            style = TextStyle(
                fontFamily = Serif,
                fontSize = 68.sp,
                letterSpacing = (-1).sp,
                color = Paper,
                fontFeatureSettings = "tnum",
            ),
        )
        Box(
            Modifier
                .padding(top = 18.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(Line),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(Apricot),
            )
        }
        Text(
            text = stringResource(if (past) R.string.past_goal else R.string.goal_label, goalHours),
            modifier = Modifier.padding(top = 8.dp),
            fontFamily = Sans,
            fontSize = 13.sp,
            color = if (past) Apricot else Dim,
        )
        Spacer(Modifier.height(32.dp))
        Stat(stringResource(R.string.dry_now), FastMath.formatElapsed(dry), Moss)
        Hairline()
        Stat(stringResource(R.string.longest_dry), FastMath.formatHoursMinutes(longest), Paper)
        Hairline()
        Stat(stringResource(R.string.water), stringResource(R.string.milliliters, sips.sumOf { it.milliliters }), Water)
        Text(
            text = stringResource(R.string.water_hint),
            modifier = Modifier.padding(top = 14.dp),
            fontFamily = Sans,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = Faint,
        )
        FlowRow(
            Modifier.padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Drinks.forEach { ml ->
                QuietChip(stringResource(R.string.milliliters, ml), selected = false) { onWater(ml) }
            }
        }
        if (sips.isNotEmpty()) {
            Column(Modifier.padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sips.takeLast(4).asReversed().forEach { sip ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(FastMath.formatClock(sip.at), fontFamily = Sans, fontSize = 13.sp, color = Faint)
                        Text(
                            stringResource(R.string.milliliters, sip.milliliters),
                            fontFamily = Sans,
                            fontSize = 13.sp,
                            color = Dim,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(36.dp))
        if (confirming) {
            Text(
                stringResource(R.string.end_confirm),
                fontFamily = Serif,
                fontSize = 22.sp,
                color = Paper,
            )
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(
                    stringResource(R.string.keep_going),
                    modifier = Modifier.quietClick { confirming = false },
                    fontFamily = Sans,
                    fontSize = 15.sp,
                    color = Paper,
                )
                Text(
                    stringResource(R.string.end_yes),
                    modifier = Modifier.quietClick {
                        confirming = false
                        onEnd()
                    },
                    fontFamily = Sans,
                    fontSize = 15.sp,
                    color = Apricot,
                )
            }
        } else {
            Text(
                stringResource(R.string.end_fast),
                modifier = Modifier.quietClick { confirming = true },
                fontFamily = Sans,
                fontSize = 15.sp,
                color = Faint,
            )
        }
        Footer()
    }
}

@Composable
private fun WeightScreen(weights: List<WeightRecord>, onSave: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val grams = FastMath.parseKilogramsToGrams(text)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding(),
    ) {
        Text(
            stringResource(R.string.latest).uppercase(),
            fontFamily = Sans,
            fontSize = 11.sp,
            letterSpacing = 2.2.sp,
            color = Faint,
        )
        if (weights.isEmpty()) {
            Text(
                stringResource(R.string.no_weight),
                modifier = Modifier.padding(top = 12.dp),
                fontFamily = Serif,
                fontSize = 36.sp,
                color = Paper,
            )
        } else {
            val latest = weights.last()
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    FastMath.formatKilograms(latest.grams),
                    style = TextStyle(
                        fontFamily = Serif,
                        fontSize = 64.sp,
                        color = Paper,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    stringResource(R.string.kg_unit),
                    modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
                    fontFamily = Sans,
                    fontSize = 16.sp,
                    color = Dim,
                )
            }
            Text(
                FastMath.formatDay(latest.at),
                modifier = Modifier.padding(top = 4.dp),
                fontFamily = Sans,
                fontSize = 13.sp,
                color = Faint,
            )
        }
        if (weights.size >= 2) {
            Sparkline(
                weights.map { it.grams },
                Modifier
                    .padding(top = 28.dp)
                    .fillMaxWidth()
                    .height(96.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(FastMath.formatKilograms(weights.first().grams), fontFamily = Sans, fontSize = 12.sp, color = Faint)
                Text(FastMath.formatKilograms(weights.last().grams), fontFamily = Sans, fontSize = 12.sp, color = Faint)
            }
        }
        Spacer(Modifier.height(36.dp))
        Text(
            stringResource(R.string.weight_hint).uppercase(),
            fontFamily = Sans,
            fontSize = 11.sp,
            letterSpacing = 2.2.sp,
            color = Faint,
        )
        Row(
            Modifier.padding(top = 10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { next ->
                    if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) text = next
                },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(
                    fontFamily = Serif,
                    fontSize = 32.sp,
                    color = Paper,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(Apricot),
                singleLine = true,
                decorationBox = { inner ->
                    Column {
                        Box {
                            if (text.isEmpty()) {
                                Text("0.0", fontFamily = Serif, fontSize = 32.sp, color = Faint)
                            }
                            inner()
                        }
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Line),
                        )
                    }
                },
            )
            Text(
                stringResource(R.string.save_weight),
                modifier = Modifier
                    .padding(start = 18.dp)
                    .quietClick(enabled = grams != null) {
                        if (grams != null) {
                            onSave(grams)
                            text = ""
                        }
                    },
                fontFamily = Sans,
                fontSize = 16.sp,
                color = if (grams != null) Apricot else Faint,
            )
        }
        Footer()
    }
}

@Composable
private fun Sparkline(grams: List<Int>, modifier: Modifier) {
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
            color = Apricot,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
        )
        val last = grams.last().toFloat()
        val lastX = size.width
        val lastY = if (max == min) size.height / 2f else size.height - pad - ((last - min) / span) * (size.height - pad * 2f)
        drawCircle(color = Apricot, radius = 2.5.dp.toPx(), center = Offset(lastX, lastY))
    }
}

@Composable
private fun LogScreen(history: List<FastSummary>) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (history.isEmpty()) {
            Text(
                stringResource(R.string.history_empty),
                fontFamily = Serif,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                color = Paper,
            )
        } else {
            history.forEachIndexed { index, fast ->
                if (index > 0) Hairline()
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    Text(FastMath.formatDay(fast.endedAt), fontFamily = Sans, fontSize = 13.sp, color = Faint)
                    Text(
                        FastMath.formatElapsed(FastMath.elapsedMillis(fast.startedAt, fast.endedAt)),
                        modifier = Modifier.padding(top = 4.dp),
                        style = TextStyle(
                            fontFamily = Serif,
                            fontSize = 28.sp,
                            color = Paper,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    val detail = if (fast.totalMl > 0) {
                        stringResource(
                            R.string.dry_and_water,
                            FastMath.formatHoursMinutes(fast.longestDryMillis),
                            fast.totalMl,
                        )
                    } else {
                        stringResource(R.string.dry_only, FastMath.formatHoursMinutes(fast.longestDryMillis))
                    }
                    Text(
                        detail,
                        modifier = Modifier.padding(top = 4.dp),
                        fontFamily = Sans,
                        fontSize = 13.sp,
                        color = Dim,
                    )
                }
            }
        }
        Footer()
    }
}

@Composable
private fun Stat(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(label, fontFamily = Sans, fontSize = 15.sp, color = Dim)
        Text(
            value,
            style = TextStyle(
                fontFamily = Serif,
                fontSize = 22.sp,
                color = valueColor,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun Hairline() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
}

@Composable
private fun QuietChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        modifier = Modifier
            .border(1.dp, if (selected) Apricot else Line)
            .quietClick(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        fontFamily = Sans,
        fontSize = 14.sp,
        color = if (selected) Paper else Dim,
    )
}

@Composable
private fun PaperButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(Paper)
            .quietClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = Sans, fontSize = 16.sp, color = Ink)
    }
}

@Composable
private fun Footer() {
    Text(
        text = stringResource(R.string.on_device),
        modifier = Modifier.padding(top = 48.dp, bottom = 28.dp),
        fontFamily = Sans,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = Faint,
    )
}

@Composable
private fun Modifier.quietClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        onClick = onClick,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF12110F, widthDp = 390, heightDp = 844)
@Composable
private fun IdlePreview() {
    PreviewFrame {
        Masthead(Dest.Today) {}
        IdleFast {}
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF12110F, widthDp = 390, heightDp = 844)
@Composable
private fun RunningPreview() {
    val start = 1_700_000_000_000L
    PreviewFrame {
        Masthead(Dest.Today) {}
        RunningFast(
            fast = FastRecord(1, start, 16 * 3_600_000L),
            sips = listOf(SipRecord(start + 4 * 3_600_000L, 250)),
            now = start + 14 * 3_600_000L + 22 * 60_000L,
            onWater = {},
            onEnd = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF12110F, widthDp = 390, heightDp = 844)
@Composable
private fun WeightPreview() {
    val start = 1_700_000_000_000L
    PreviewFrame {
        Masthead(Dest.Weight) {}
        WeightScreen(
            weights = listOf(
                WeightRecord(start, 73_200),
                WeightRecord(start + 86_400_000L, 72_600),
                WeightRecord(start + 2 * 86_400_000L, 72_400),
            ),
            onSave = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF12110F, widthDp = 390, heightDp = 844)
@Composable
private fun LogPreview() {
    val end = 1_700_200_000_000L
    PreviewFrame {
        Masthead(Dest.Log) {}
        LogScreen(
            history = listOf(
                FastSummary(1, end - 18 * 3_600_000L, end, 18 * 3_600_000L, 500, 16 * 3_600_000L),
                FastSummary(2, end - 40 * 3_600_000L, end - 22 * 3_600_000L, 16 * 3_600_000L, 0, 18 * 3_600_000L),
            ),
        )
    }
}

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    FallowTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(Ink)
                .padding(horizontal = 28.dp)
                .padding(top = 24.dp),
        ) {
            content()
        }
    }
}

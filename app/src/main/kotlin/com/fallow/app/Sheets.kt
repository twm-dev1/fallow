package com.fallow.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoalPickerSheet(
    currentGoalMillis: Long,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMillis by rememberSaveable { mutableLongStateOf(currentGoalMillis) }
    var customHours by rememberSaveable {
        mutableIntStateOf(
            if (currentGoalMillis > 0L) (currentGoalMillis / FastPresets.HOUR).toInt().coerceIn(1, 168) else 16,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.goal_picker_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.goal_picker_subtitle),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.presets_label))
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FastPresets.choices.forEach { goal ->
                    val isSelected = selectedMillis == goal
                    Surface(
                        onClick = {
                            selectedMillis = goal
                            if (goal > 0L) customHours = (goal / FastPresets.HOUR).toInt()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = formatPresetShort(goal),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = formatPresetSubtitle(goal),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel(stringResource(R.string.custom_hours_label))
            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = {
                                customHours = (customHours - 1).coerceAtLeast(FastPresets.MIN_CUSTOM_HOURS)
                                selectedMillis = customHours * FastPresets.HOUR
                            },
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = null)
                        }
                        Text(
                            text = "${customHours}h",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(
                            onClick = {
                                customHours = (customHours + 1).coerceAtMost(FastPresets.MAX_CUSTOM_HOURS)
                                selectedMillis = customHours * FastPresets.HOUR
                            },
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                        }
                    }
                    Slider(
                        value = customHours.coerceAtMost(72).toFloat(),
                        onValueChange = {
                            customHours = it.roundToInt().coerceIn(1, 72)
                            selectedMillis = customHours * FastPresets.HOUR
                        },
                        valueRange = 1f..72f,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(14, 24, 48, 72, 96, 120).forEach { hrs ->
                            Surface(
                                onClick = {
                                    customHours = hrs
                                    selectedMillis = hrs * FastPresets.HOUR
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedMillis == hrs * FastPresets.HOUR) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            ) {
                                Text(
                                    text = "${hrs}h",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    onSelect(selectedMillis)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.apply_goal), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EndFastSheet(
    fast: FastRecord,
    hypercarnivoreEnabled: Boolean = false,
    onConfirm: (endedAt: Long, mood: FastMood?, note: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var endedAt by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedMood by rememberSaveable { mutableStateOf<FastMood?>(null) }
    var note by rememberSaveable { mutableStateOf("") }

    val now = System.currentTimeMillis()
    val validEnd = endedAt > fast.startedAt && endedAt <= now + 60_000L
    val duration = FastMath.elapsedMillis(fast.startedAt, endedAt)
    val goalMet = fast.goalMillis > 0L && duration >= fast.goalMillis
    val hyperQualifying = hypercarnivoreEnabled && duration >= HypercarnivoreMath.QUALIFYING_MILLIS

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.end_sheet_title), style = MaterialTheme.typography.headlineSmall)

            Surface(
                modifier = Modifier.padding(top = 14.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = FastMath.formatHoursMinutes(duration),
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                    )
                    if (goalMet) {
                        Spacer(Modifier.height(6.dp))
                        PillTag(
                            text = stringResource(R.string.goal_reached_badge, FastMath.formatHoursMinutes(fast.goalMillis)),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Outlined.CheckCircle,
                        )
                    }
                    if (hyperQualifying) {
                        Spacer(Modifier.height(6.dp))
                        PillTag(
                            text = stringResource(R.string.hyper_fast_badge),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Outlined.LocalFireDepartment,
                        )
                    }
                    if (hypercarnivoreEnabled) {
                        Text(
                            text = stringResource(R.string.hyper_refeed_hint),
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SheetDateRow(
                label = stringResource(R.string.ended_label),
                value = FastMath.formatDateTime(endedAt),
                onClick = { pickDateTime(context, endedAt) { endedAt = it } },
            )
            if (!validEnd) {
                Text(
                    text = stringResource(R.string.end_after_start_error),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.how_did_it_feel))
            Spacer(Modifier.height(8.dp))
            MoodPickerRow(selected = selectedMood, onSelect = { selectedMood = if (selectedMood == it) null else it })

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 500) note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.note_label)) },
                placeholder = { Text(stringResource(R.string.note_placeholder)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onConfirm(endedAt, selectedMood, note.trim().ifEmpty { null }) },
                enabled = validEnd,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.save_fast), style = MaterialTheme.typography.labelLarge)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                Text(stringResource(R.string.keep_going))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FastEditorSheet(
    existing: FastSummary?,
    occupied: List<Pair<Long, Long>>,
    onSave: (
        startedAt: Long,
        endedAt: Long,
        goalMillis: Long,
        mood: FastMood?,
        note: String?,
        dryStart: Long?,
        dryEnd: Long?,
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val openedAt = remember { System.currentTimeMillis() }
    val existingDry = existing?.dryIntervals?.firstOrNull { it.endedAt != null }

    var start by rememberSaveable { mutableLongStateOf(existing?.startedAt ?: (openedAt - 16 * FastPresets.HOUR)) }
    var end by rememberSaveable { mutableLongStateOf(existing?.endedAt ?: openedAt) }
    var goalMillis by rememberSaveable { mutableLongStateOf(existing?.goalMillis ?: 0L) }
    var mood by rememberSaveable { mutableStateOf(existing?.mood) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var includeDry by rememberSaveable { mutableStateOf(existingDry != null) }
    var dryStart by rememberSaveable { mutableLongStateOf(existingDry?.startedAt ?: start) }
    var dryEnd by rememberSaveable { mutableLongStateOf(existingDry?.endedAt ?: end) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val orderOk = start < end && end <= now + 60_000L
    val overlaps = orderOk && occupied.any { FastMath.rangesOverlap(start, end, it.first, it.second) }
    val dryOk = !includeDry || FastMath.isValidDryInside(start, end, dryStart, dryEnd)
    val canSave = orderOk && !overlaps && dryOk
    val problem = when {
        !orderOk -> stringResource(R.string.time_order_error)
        overlaps -> stringResource(R.string.overlap_error)
        !dryOk -> stringResource(R.string.dry_inside_error)
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(if (existing == null) R.string.add_fast else R.string.edit_fast),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (orderOk) {
                    Text(
                        text = FastMath.formatHoursMinutes(FastMath.elapsedMillis(start, end)),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SheetDateRow(
                label = stringResource(R.string.started_label),
                value = FastMath.formatDateTime(start),
                onClick = { pickDateTime(context, start) { start = it } },
            )
            Spacer(Modifier.height(8.dp))
            SheetDateRow(
                label = stringResource(R.string.ended_label),
                value = FastMath.formatDateTime(end),
                onClick = { pickDateTime(context, end) { end = it } },
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.readout_goal))
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FastPresets.choices.forEach { preset ->
                    val selected = goalMillis == preset
                    Surface(
                        onClick = { goalMillis = preset },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (selected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                    ) {
                        Text(
                            text = formatPresetShort(preset),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.how_did_it_feel))
            Spacer(Modifier.height(8.dp))
            MoodPickerRow(selected = mood, onSelect = { mood = if (mood == it) null else it })

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 500) note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.note_label)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
            )

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.dry_switch),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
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
                Spacer(Modifier.height(6.dp))
                SheetDateRow(
                    label = stringResource(R.string.dry_started),
                    value = FastMath.formatDateTime(dryStart),
                    onClick = { pickDateTime(context, dryStart) { dryStart = it } },
                )
                Spacer(Modifier.height(8.dp))
                SheetDateRow(
                    label = stringResource(R.string.dry_ended),
                    value = FastMath.formatDateTime(dryEnd),
                    onClick = { pickDateTime(context, dryEnd) { dryEnd = it } },
                )
            }

            if (problem != null) {
                Text(
                    text = problem,
                    modifier = Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(
                        start,
                        end,
                        goalMillis,
                        mood,
                        note.trim().ifEmpty { null },
                        if (includeDry) dryStart else null,
                        if (includeDry) dryEnd else null,
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.save_weight), style = MaterialTheme.typography.labelLarge)
            }

            if (existing != null && onDelete != null) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete_fast_action))
                }
            }
        }
    }

    if (confirmDelete && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_fast_title)) },
            text = { Text(stringResource(R.string.delete_fast_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightLogSheet(
    unit: WeightUnit,
    onSave: (grams: Int, at: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by rememberSaveable { mutableStateOf("") }
    var whenAt by rememberSaveable { mutableLongStateOf(FastMath.startOfDay(System.currentTimeMillis())) }
    val grams = FastMath.parseWeightToGrams(text, unit)
    val unitLabel = stringResource(if (unit == WeightUnit.Imperial) R.string.unit_lb else R.string.unit_kg)
    val fieldLabel = stringResource(if (unit == WeightUnit.Imperial) R.string.weight_lb else R.string.weight_kg)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.log_weight_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(14.dp))
            SheetDateRow(
                label = stringResource(R.string.when_label),
                value = FastMath.formatDay(whenAt),
                onClick = { pickDate(context, whenAt) { whenAt = it } },
            )
            Spacer(Modifier.height(12.dp))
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
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (grams != null) {
                        onSave(grams, whenAt)
                        onDismiss()
                    }
                },
                enabled = grams != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.save_weight), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightGoalSheet(
    currentGrams: Int,
    unit: WeightUnit,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by rememberSaveable {
        mutableStateOf(if (currentGrams > 0) FastMath.formatWeight(currentGrams, unit) else "")
    }
    val parsed = FastMath.parseWeightToGrams(text, unit)
    val unitLabel = stringResource(if (unit == WeightUnit.Imperial) R.string.unit_lb else R.string.unit_kg)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.weight_goal_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { next ->
                    if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) text = next
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.weight_goal)) },
                suffix = { Text(unitLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (parsed != null) {
                        onSave(parsed)
                        onDismiss()
                    }
                },
                enabled = parsed != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.save_goal), style = MaterialTheme.typography.labelLarge)
            }
            if (currentGrams > 0) {
                TextButton(
                    onClick = {
                        onSave(0)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.clear_goal))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheet(
    unit: WeightUnit,
    theme: ThemeMode,
    palette: ColorPalette,
    hypercarnivore: HypercarnivoreConfig,
    backupStatus: String?,
    onUnit: (WeightUnit) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onPalette: (ColorPalette) -> Unit,
    onOpenHypercarnivore: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)

            Spacer(Modifier.height(16.dp))
            Surface(
                onClick = {
                    onDismiss()
                    onOpenHypercarnivore()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (hypercarnivore.enabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.hyper_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (hypercarnivore.enabled) {
                                stringResource(R.string.hyper_settings_active, scheduleShortLabel(hypercarnivore.schedule))
                            } else {
                                stringResource(R.string.hyper_settings_off)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.palette_label))
            SettingsChoiceRow(R.string.palette_editorial, R.string.palette_editorial_detail, palette == ColorPalette.Editorial) {
                onPalette(ColorPalette.Editorial)
            }
            SettingsChoiceRow(R.string.palette_dynamic, R.string.palette_dynamic_detail, palette == ColorPalette.Dynamic) {
                onPalette(ColorPalette.Dynamic)
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SectionLabel(stringResource(R.string.theme))
            SettingsChoiceRow(R.string.theme_system, R.string.theme_system_detail, theme == ThemeMode.System) {
                onTheme(ThemeMode.System)
            }
            SettingsChoiceRow(R.string.theme_light, R.string.theme_light_detail, theme == ThemeMode.Light) {
                onTheme(ThemeMode.Light)
            }
            SettingsChoiceRow(R.string.theme_dark, R.string.theme_dark_detail, theme == ThemeMode.Dark) {
                onTheme(ThemeMode.Dark)
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SectionLabel(stringResource(R.string.units))
            SettingsChoiceRow(R.string.unit_metric, R.string.unit_metric_detail, unit == WeightUnit.Metric) {
                onUnit(WeightUnit.Metric)
            }
            SettingsChoiceRow(R.string.unit_imperial, R.string.unit_imperial_detail, unit == WeightUnit.Imperial) {
                onUnit(WeightUnit.Imperial)
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SectionLabel(stringResource(R.string.backup_title))
            Text(
                text = stringResource(R.string.backup_subtitle),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.backup_export))
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.backup_import))
                }
            }
            if (backupStatus != null) {
                Text(
                    text = backupStatus,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = stringResource(R.string.privacy_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodPickerRow(
    selected: FastMood?,
    onSelect: (FastMood) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FastMood.entries.forEach { mood ->
            val isSelected = mood == selected
            Surface(
                onClick = { onSelect(mood) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Column(
                    Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = moodIcon(mood),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(StageText.moodLabel(mood)),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetDateRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, modifier = Modifier.padding(top = 2.dp), style = MaterialTheme.typography.titleSmall)
            }
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsChoiceRow(
    title: Int,
    detail: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

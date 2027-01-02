package com.fallow.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.Calendar

@Composable
internal fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
        ) {
            Column(Modifier.padding(18.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
        ) {
            Column(Modifier.padding(18.dp), content = content)
        }
    }
}

@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun StageBadge(stage: FastStage, modifier: Modifier = Modifier) {
    val dark = LocalFallowDark.current
    val fg = StageColors.color(stage, dark)
    val bg = StageColors.container(stage, dark)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(7.dp).background(fg, CircleShape))
            Text(
                text = stringResource(StageText.title(stage)),
                style = MaterialTheme.typography.labelMedium,
                color = fg,
            )
        }
    }
}

@Composable
internal fun PillTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = contentColor)
        }
    }
}

internal fun moodIcon(mood: FastMood): ImageVector = when (mood) {
    FastMood.Struggled -> Icons.Outlined.SentimentVeryDissatisfied
    FastMood.Tough -> Icons.Outlined.SentimentDissatisfied
    FastMood.Okay -> Icons.Outlined.SentimentNeutral
    FastMood.Good -> Icons.Outlined.SentimentSatisfied
    FastMood.Great -> Icons.Outlined.SentimentVerySatisfied
}

@Composable
internal fun formatPresetShort(goalMillis: Long): String = when (goalMillis) {
    0L -> stringResource(R.string.preset_open)
    13 * FastPresets.HOUR -> stringResource(R.string.preset_13)
    16 * FastPresets.HOUR -> stringResource(R.string.preset_16)
    18 * FastPresets.HOUR -> stringResource(R.string.preset_18)
    20 * FastPresets.HOUR -> stringResource(R.string.preset_20)
    36 * FastPresets.HOUR -> stringResource(R.string.preset_36)
    44 * FastPresets.HOUR -> stringResource(R.string.preset_44)
    else -> "${goalMillis / FastPresets.HOUR}h"
}

@Composable
internal fun formatPresetSubtitle(goalMillis: Long): String = when (goalMillis) {
    0L -> stringResource(R.string.preset_open_detail)
    13 * FastPresets.HOUR -> stringResource(R.string.preset_13_detail)
    16 * FastPresets.HOUR -> stringResource(R.string.preset_16_detail)
    18 * FastPresets.HOUR -> stringResource(R.string.preset_18_detail)
    20 * FastPresets.HOUR -> stringResource(R.string.preset_20_detail)
    36 * FastPresets.HOUR -> stringResource(R.string.preset_36_detail)
    44 * FastPresets.HOUR -> stringResource(R.string.preset_44_detail)
    else -> stringResource(R.string.preset_custom_detail)
}

internal fun occupiedRanges(snapshot: FallowSnapshot, now: Long, excludeId: Long? = null): List<Pair<Long, Long>> {
    val ranges = ArrayList<Pair<Long, Long>>()
    snapshot.history.forEach {
        if (it.id != excludeId) ranges.add(it.startedAt to it.endedAt)
    }
    snapshot.active?.let {
        if (it.id != excludeId) ranges.add(it.startedAt to now)
    }
    return ranges
}

internal fun pickDate(context: Context, initial: Long, onPicked: (Long) -> Unit) {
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

internal fun pickDateTime(context: Context, initial: Long, onPicked: (Long) -> Unit) {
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

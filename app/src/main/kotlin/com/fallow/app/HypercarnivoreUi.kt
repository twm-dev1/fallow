package com.fallow.app

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val WEEK_SHORT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

internal enum class HyperSheetTab { Challenge, Science }

private data class ScienceEvidenceItem(
    val id: String,
    val titleRes: Int,
    val tagRes: Int,
    val bodyRes: Int,
    val icon: ImageVector,
)

private val FASTING_SYNERGY_ITEMS = listOf(
    ScienceEvidenceItem(
        id = "rhythm",
        titleRes = R.string.hyper_ev_rhythm_title,
        tagRes = R.string.hyper_ev_rhythm_tag,
        bodyRes = R.string.hyper_ev_rhythm_body,
        icon = Icons.Outlined.LocalFireDepartment,
    ),
    ScienceEvidenceItem(
        id = "ketosis",
        titleRes = R.string.hyper_ev_ketosis_title,
        tagRes = R.string.hyper_ev_ketosis_tag,
        bodyRes = R.string.hyper_ev_ketosis_body,
        icon = Icons.Outlined.AutoAwesome,
    ),
    ScienceEvidenceItem(
        id = "fuel",
        titleRes = R.string.hyper_ev_fuel_title,
        tagRes = R.string.hyper_ev_fuel_tag,
        bodyRes = R.string.hyper_ev_fuel_body,
        icon = Icons.Outlined.WaterDrop,
    ),
)

private val EVOLUTION_EVIDENCE_ITEMS = listOf(
    ScienceEvidenceItem(
        id = "isotopes",
        titleRes = R.string.hyper_ev_isotopes_title,
        tagRes = R.string.hyper_ev_isotopes_tag,
        bodyRes = R.string.hyper_ev_isotopes_body,
        icon = Icons.Outlined.Science,
    ),
    ScienceEvidenceItem(
        id = "acid",
        titleRes = R.string.hyper_ev_acid_title,
        tagRes = R.string.hyper_ev_acid_tag,
        bodyRes = R.string.hyper_ev_acid_body,
        icon = Icons.Outlined.Biotech,
    ),
    ScienceEvidenceItem(
        id = "gut",
        titleRes = R.string.hyper_ev_gut_title,
        tagRes = R.string.hyper_ev_gut_tag,
        bodyRes = R.string.hyper_ev_gut_body,
        icon = Icons.Outlined.Restaurant,
    ),
    ScienceEvidenceItem(
        id = "brain",
        titleRes = R.string.hyper_ev_brain_title,
        tagRes = R.string.hyper_ev_brain_tag,
        bodyRes = R.string.hyper_ev_brain_body,
        icon = Icons.Outlined.Psychology,
    ),
    ScienceEvidenceItem(
        id = "fatcells",
        titleRes = R.string.hyper_ev_fatcells_title,
        tagRes = R.string.hyper_ev_fatcells_tag,
        bodyRes = R.string.hyper_ev_fatcells_body,
        icon = Icons.Outlined.LocalFireDepartment,
    ),
    ScienceEvidenceItem(
        id = "biochem",
        titleRes = R.string.hyper_ev_biochem_title,
        tagRes = R.string.hyper_ev_biochem_tag,
        bodyRes = R.string.hyper_ev_biochem_body,
        icon = Icons.Outlined.Biotech,
    ),
    ScienceEvidenceItem(
        id = "hunting",
        titleRes = R.string.hyper_ev_hunting_title,
        tagRes = R.string.hyper_ev_hunting_tag,
        bodyRes = R.string.hyper_ev_hunting_body,
        icon = Icons.AutoMirrored.Outlined.DirectionsRun,
    ),
    ScienceEvidenceItem(
        id = "teeth",
        titleRes = R.string.hyper_ev_teeth_title,
        tagRes = R.string.hyper_ev_teeth_tag,
        bodyRes = R.string.hyper_ev_teeth_body,
        icon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
)

@Composable
internal fun HypercarnivoreTimerCard(
    config: HypercarnivoreConfig,
    snapshot: FallowSnapshot,
    now: Long,
    onConfigure: () -> Unit,
    onOpenScience: () -> Unit,
    onSetCarnivoreDay: (dayKey: String, strict: Boolean?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!config.enabled) {
        HypercarnivorePromoCard(
            onConfigure = onConfigure,
            onOpenScience = onOpenScience,
            modifier = modifier,
        )
        return
    }

    val summary = HypercarnivoreMath.summarize(
        config = config,
        history = snapshot.history,
        active = snapshot.active,
        checkIns = snapshot.carnivoreCheckIns,
        now = now,
    )
    val week = summary.currentWeek
    val progressFraction = (week.effectiveCount.toFloat() / week.targetCount.toFloat()).coerceIn(0f, 1f)

    EditorialCard(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PillTag(
                text = stringResource(R.string.hyper_badge),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Outlined.LocalFireDepartment,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenScience,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = stringResource(R.string.hyper_tab_science),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onConfigure,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.hyper_configure),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        val weekLabel = if (config.targetWeeks > 0) {
            stringResource(R.string.hyper_week_of, summary.weekNumber, config.targetWeeks)
        } else {
            stringResource(R.string.hyper_week_num, summary.weekNumber)
        }
        Text(
            text = "${scheduleShortLabel(config.schedule)} · $weekLabel",
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${week.completed44hCount}/${week.targetCount}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (week.weekMet) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.hyper_44h_this_week),
                        modifier = Modifier.padding(bottom = 3.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                week.weekMet -> PillTag(
                    text = stringResource(R.string.hyper_week_met),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.secondary,
                    icon = Icons.Outlined.CheckCircle,
                )
                week.activeReached44h -> PillTag(
                    text = stringResource(R.string.hyper_active_past_44h),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.secondary,
                )
                else -> {
                    val left = (week.targetCount - week.completed44hCount).coerceAtLeast(0)
                    Text(
                        text = stringResource(R.string.hyper_left_count, left),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .padding(top = 10.dp)
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = if (week.weekMet || week.activeReached44h) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.primary
            },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        Spacer(Modifier.height(14.dp))

        WeeklyRhythmStrip(
            days = week.days,
            onToggleDay = { day ->
                if (!day.isFuture) {
                    val next = when (day.carnivoreStatus) {
                        null -> true
                        true -> false
                        false -> null
                    }
                    onSetCarnivoreDay(day.dayKey, next)
                }
            },
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(Modifier.height(12.dp))

        Column(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(
                    if (summary.todayIsEatingDay) R.string.hyper_today_eat else R.string.hyper_today_fast,
                ),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    if (summary.todayIsEatingDay) R.string.hyper_today_eat_detail else R.string.hyper_today_fast_detail,
                ),
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val strictSelected = summary.todayCarnivoreStatus == true
                val offPlanSelected = summary.todayCarnivoreStatus == false
                Surface(
                    onClick = {
                        onSetCarnivoreDay(summary.todayDayKey, if (strictSelected) null else true)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (strictSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (strictSelected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary)
                    } else {
                        null
                    },
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (strictSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.hyper_strict_short),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (strictSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    onClick = {
                        onSetCarnivoreDay(summary.todayDayKey, if (offPlanSelected) null else false)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (offPlanSelected) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (offPlanSelected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.error)
                    } else {
                        null
                    },
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (offPlanSelected) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.hyper_offplan_short),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (offPlanSelected) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HypercarnivorePromoCard(
    onConfigure: () -> Unit,
    onOpenScience: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EditorialCard(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.hyper_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.hyper_promo_body),
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onOpenScience,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.hyper_tab_science),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
            Button(
                onClick = onConfigure,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.hyper_start_short),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WeeklyRhythmStrip(
    days: List<ChallengeDayState>,
    onToggleDay: (ChallengeDayState) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        days.forEach { day ->
            val letter = day.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.getDefault())
            val isFastDay = !day.plannedEatingDay

            val circleBg = when {
                day.carnivoreStatus == false -> MaterialTheme.colorScheme.errorContainer
                isFastDay && day.fastCompleted44h -> MaterialTheme.colorScheme.secondary
                day.carnivoreStatus == true -> MaterialTheme.colorScheme.secondaryContainer
                isFastDay && day.inActiveFast -> MaterialTheme.colorScheme.primaryContainer
                isFastDay -> MaterialTheme.colorScheme.surfaceContainerHighest
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val borderColor = when {
                day.isToday -> MaterialTheme.colorScheme.primary
                isFastDay && day.inActiveFast -> MaterialTheme.colorScheme.primary
                day.carnivoreStatus == true -> MaterialTheme.colorScheme.secondary
                day.carnivoreStatus == false -> MaterialTheme.colorScheme.error
                else -> Color.Transparent
            }
            val contentTint = when {
                day.carnivoreStatus == false -> MaterialTheme.colorScheme.error
                isFastDay && day.fastCompleted44h -> MaterialTheme.colorScheme.onSecondary
                day.carnivoreStatus == true -> MaterialTheme.colorScheme.secondary
                isFastDay && day.inActiveFast -> MaterialTheme.colorScheme.primary
                day.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !day.isFuture) { onToggleDay(day) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(circleBg, CircleShape)
                        .then(
                            if (borderColor != Color.Transparent) {
                                Modifier.border(BorderStroke(if (day.isToday) 1.8.dp else 1.2.dp, borderColor), CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        day.carnivoreStatus == false -> Icon(
                            Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentTint,
                        )
                        (isFastDay && day.fastCompleted44h) || day.carnivoreStatus == true -> Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentTint,
                        )
                        isFastDay && day.inActiveFast -> Icon(
                            Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentTint,
                        )
                        isFastDay -> Text(
                            text = "44",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = contentTint,
                        )
                        else -> Icon(
                            Icons.Outlined.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = contentTint,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(if (isFastDay) R.string.hyper_day_fast else R.string.hyper_day_eat),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFastDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun HypercarnivoreInsightsCard(
    config: HypercarnivoreConfig,
    snapshot: FallowSnapshot,
    now: Long,
    onConfigure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!config.enabled) return
    val summary = HypercarnivoreMath.summarize(
        config = config,
        history = snapshot.history,
        active = snapshot.active,
        checkIns = snapshot.carnivoreCheckIns,
        now = now,
    )

    EditorialCard(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                SectionLabel(stringResource(R.string.hyper_title))
            }
            TextButton(
                onClick = onConfigure,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(scheduleShortLabel(config.schedule), style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChallengeStatCell(
                label = stringResource(R.string.hyper_stat_weeks),
                value = if (config.targetWeeks > 0) "${summary.weeksWon}/${config.targetWeeks}" else "${summary.weeksWon}",
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
            ChallengeStatCell(
                label = stringResource(R.string.hyper_stat_fasts),
                value = "${summary.totalQualifyingFasts}",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            val adherence = summary.strictAdherencePercent
            ChallengeStatCell(
                label = stringResource(R.string.hyper_stat_strict),
                value = if (adherence != null) "$adherence%" else "${summary.strictDietStreak}d",
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(14.dp))
        SectionLabel(stringResource(R.string.hyper_recent_weeks))
        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            summary.recentWeeks.forEach { wk ->
                val frac = (wk.completed44hCount.toFloat() / wk.targetCount.toFloat()).coerceIn(0f, 1f)
                val barColor = when {
                    wk.weekMet -> MaterialTheme.colorScheme.secondary
                    wk.completed44hCount > 0 -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${wk.completed44hCount}/${wk.targetCount}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (wk.weekMet) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        )
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Text(
                            text = wk.weekStart.format(WEEK_SHORT_DATE),
                            modifier = Modifier.padding(top = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HypercarnivoreSheet(
    current: HypercarnivoreConfig,
    initialTab: HyperSheetTab = HyperSheetTab.Challenge,
    onSave: (config: HypercarnivoreConfig, apply44hGoal: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var schedule by rememberSaveable { mutableStateOf(current.schedule) }
    var targetWeeks by rememberSaveable { mutableIntStateOf(current.targetWeeks) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(stringResource(R.string.hyper_title), style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = stringResource(
                    if (activeTab == HyperSheetTab.Challenge) R.string.hyper_sheet_subtitle else R.string.hyper_science_intro,
                ),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HyperSheetTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val labelRes = if (tab == HyperSheetTab.Challenge) {
                            R.string.hyper_tab_challenge
                        } else {
                            R.string.hyper_tab_science
                        }
                        Surface(
                            onClick = { activeTab = tab },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            if (activeTab == HyperSheetTab.Science) {
                Spacer(Modifier.height(18.dp))
                HypercarnivoreScienceTabContent(
                    challengeEnabled = current.enabled,
                    onGoToChallenge = { activeTab = HyperSheetTab.Challenge },
                )
                return@Column
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.hyper_schedule_label))
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScheduleOptionCard(
                    schedule = HypercarnivoreSchedule.ThreePerWeek,
                    title = stringResource(R.string.hyper_sched_3_title),
                    eatingDaysText = stringResource(R.string.hyper_sched_3_eat),
                    fastingDaysText = stringResource(R.string.hyper_sched_3_fast),
                    selected = schedule == HypercarnivoreSchedule.ThreePerWeek,
                    onClick = { schedule = HypercarnivoreSchedule.ThreePerWeek },
                )
                ScheduleOptionCard(
                    schedule = HypercarnivoreSchedule.TwoPerWeek,
                    title = stringResource(R.string.hyper_sched_2_title),
                    eatingDaysText = stringResource(R.string.hyper_sched_2_eat),
                    fastingDaysText = stringResource(R.string.hyper_sched_2_fast),
                    selected = schedule == HypercarnivoreSchedule.TwoPerWeek,
                    onClick = { schedule = HypercarnivoreSchedule.TwoPerWeek },
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.hyper_duration_label))
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HypercarnivoreConfig.TARGET_WEEK_CHOICES.forEach { weeks ->
                    val isSelected = targetWeeks == weeks
                    Surface(
                        onClick = { targetWeeks = weeks },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                    ) {
                        Text(
                            text = if (weeks == 0) {
                                stringResource(R.string.hyper_duration_ongoing)
                            } else {
                                stringResource(R.string.hyper_duration_weeks, weeks)
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.hyper_rules_label))
            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RuleBullet(
                        title = stringResource(R.string.hyper_rule_eat_title),
                        body = stringResource(R.string.hyper_rule_eat_body),
                    )
                    RuleBullet(
                        title = stringResource(R.string.hyper_rule_avoid_title),
                        body = stringResource(R.string.hyper_rule_avoid_body),
                    )
                    RuleBullet(
                        title = stringResource(R.string.hyper_rule_fast_title),
                        body = stringResource(R.string.hyper_rule_fast_body),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    val startedAt = if (current.enabled && current.startedAt > 0L) {
                        current.startedAt
                    } else {
                        FastMath.startOfDay(System.currentTimeMillis())
                    }
                    onSave(
                        HypercarnivoreConfig(
                            enabled = true,
                            schedule = schedule,
                            startedAt = startedAt,
                            targetWeeks = targetWeeks,
                        ),
                        !current.enabled,
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = stringResource(if (current.enabled) R.string.hyper_save_cta else R.string.hyper_start_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (current.enabled) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onSave(
                                HypercarnivoreConfig(
                                    enabled = true,
                                    schedule = schedule,
                                    startedAt = FastMath.startOfDay(System.currentTimeMillis()),
                                    targetWeeks = targetWeeks,
                                ),
                                true,
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 11.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.hyper_restart))
                    }
                    TextButton(
                        onClick = {
                            onSave(
                                current.copy(
                                    enabled = false,
                                    schedule = schedule,
                                    targetWeeks = targetWeeks,
                                ),
                                false,
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(R.string.hyper_disable))
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleOptionCard(
    schedule: HypercarnivoreSchedule,
    title: String,
    eatingDaysText: String,
    fastingDaysText: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (selected) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = eatingDaysText,
                modifier = Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = fastingDaysText,
                modifier = Modifier.padding(top = 1.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { dow ->
                    val isFast = schedule.isFastingDay(dow)
                    val letter = dow.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.getDefault())
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isFast) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Column(
                            Modifier.padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isFast) "44h" else "Eat",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleBullet(title: String, body: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = body,
            modifier = Modifier.padding(top = 1.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HypercarnivoreScienceTabContent(
    challengeEnabled: Boolean,
    onGoToChallenge: () -> Unit,
) {
    var expandedId by rememberSaveable { mutableStateOf<String?>("rhythm") }

    SectionLabel(stringResource(R.string.hyper_science_fasting_heading))
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FASTING_SYNERGY_ITEMS.forEach { item ->
            EvidenceAccordionRow(
                item = item,
                expanded = expandedId == item.id,
                accent = MaterialTheme.colorScheme.primary,
                accentBg = MaterialTheme.colorScheme.primaryContainer,
                onToggle = { expandedId = if (expandedId == item.id) null else item.id },
            )
        }
    }

    Spacer(Modifier.height(18.dp))
    SectionLabel(stringResource(R.string.hyper_science_evolution_heading))
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EVOLUTION_EVIDENCE_ITEMS.forEach { item ->
            EvidenceAccordionRow(
                item = item,
                expanded = expandedId == item.id,
                accent = MaterialTheme.colorScheme.secondary,
                accentBg = MaterialTheme.colorScheme.secondaryContainer,
                onToggle = { expandedId = if (expandedId == item.id) null else item.id },
            )
        }
    }

    if (!challengeEnabled) {
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onGoToChallenge,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(stringResource(R.string.hyper_start_cta), style = MaterialTheme.typography.labelLarge)
        }
    }

    Spacer(Modifier.height(14.dp))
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
                Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.hyper_science_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EvidenceAccordionRow(
    item: ScienceEvidenceItem,
    expanded: Boolean,
    accent: Color,
    accentBg: Color,
    onToggle: () -> Unit,
) {
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (expanded) accentBg.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (expanded) BorderStroke(1.dp, accent.copy(alpha = 0.45f)) else null,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (expanded) accentBg else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (expanded) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(item.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(item.tagRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (expanded) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = stringResource(item.bodyRes),
                    modifier = Modifier.padding(start = 40.dp, top = 8.dp, end = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun scheduleShortLabel(schedule: HypercarnivoreSchedule): String = when (schedule) {
    HypercarnivoreSchedule.ThreePerWeek -> stringResource(R.string.hyper_sched_3_short)
    HypercarnivoreSchedule.TwoPerWeek -> stringResource(R.string.hyper_sched_2_short)
}

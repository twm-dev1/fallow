package com.fallow.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.LocalDate

private enum class Dest(val label: Int, val icon: ImageVector) {
    Timer(R.string.nav_timer, Icons.Filled.Timer),
    History(R.string.nav_history, Icons.Filled.CalendarMonth),
    Insights(R.string.nav_insights, Icons.Filled.BarChart),
}

@Composable
fun FallowApp(model: FallowViewModel) {
    val context = LocalContext.current
    val snapshot by model.state.collectAsStateWithLifecycle()
    val unit by model.weightUnit.collectAsStateWithLifecycle()
    val theme by model.themeMode.collectAsStateWithLifecycle()
    val palette by model.colorPalette.collectAsStateWithLifecycle()
    val clock by model.clockStyle.collectAsStateWithLifecycle()
    val fastGoal by model.fastGoal.collectAsStateWithLifecycle()
    val weightGoal by model.weightGoal.collectAsStateWithLifecycle()
    val hypercarnivore by model.hypercarnivore.collectAsStateWithLifecycle()

    var dest by rememberSaveable { mutableStateOf(Dest.Timer) }
    var backupStatus by rememberSaveable { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            model.exportToUri(uri) { ok ->
                backupStatus = context.getString(if (ok) R.string.backup_export_ok else R.string.backup_export_fail)
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            model.importFromUri(uri) { ok ->
                backupStatus = context.getString(if (ok) R.string.backup_import_ok else R.string.backup_import_fail)
            }
        }
    }

    val tickSeconds = dest == Dest.Timer && snapshot.active != null
    val tickMinutes = dest == Dest.Timer && snapshot.active == null && snapshot.history.isNotEmpty()
    val now = rememberNow(fastTick = tickSeconds, slowTick = tickMinutes)

    FallowTheme(mode = theme, palette = palette) {
        FallowScaffold(
            dest = dest,
            snapshot = snapshot,
            now = now,
            unit = unit,
            theme = theme,
            palette = palette,
            clockStyle = clock,
            fastGoal = fastGoal,
            weightGoal = weightGoal,
            hypercarnivore = hypercarnivore,
            backupStatus = backupStatus,
            onDest = { dest = it },
            onStart = model::startFast,
            onSelectGoal = model::selectFastGoal,
            onUpdateActiveGoal = model::updateActiveGoal,
            onSaveHypercarnivore = model::saveHypercarnivore,
            onSetCarnivoreDay = model::setCarnivoreDay,
            onEnd = model::endFast,
            onStartDry = model::startDry,
            onEndDry = model::endDry,
            onEditStart = { at ->
                val ok = FastMath.isValidActiveStart(
                    at,
                    System.currentTimeMillis(),
                    snapshot.history.map { it.startedAt to it.endedAt },
                )
                if (ok) model.setFastStart(at)
                ok
            },
            onAddPast = model::addPastFast,
            onUpdateFast = model::updateFast,
            onDeleteFast = model::deleteFast,
            onWeight = model::addWeight,
            onWeightGoal = model::setWeightGoal,
            onDeleteWeight = model::deleteWeight,
            onUnit = model::setWeightUnit,
            onTheme = model::setThemeMode,
            onPalette = model::setColorPalette,
            onClockStyle = model::setClockStyle,
            onExportBackup = {
                backupStatus = null
                exportLauncher.launch("fallow-backup-${LocalDate.now()}.json")
            },
            onImportBackup = {
                backupStatus = null
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onClearBackupStatus = { backupStatus = null },
        )
    }
}

/**
 * The clock is the difference between now and the fast's start.
 * Ticks every second only while Timer is open with an active fast,
 * or once a minute when displaying the idle eating window.
 */
@Composable
private fun rememberNow(fastTick: Boolean, slowTick: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(fastTick, slowTick, lifecycleOwner) {
        if (!fastTick && !slowTick) {
            now = System.currentTimeMillis()
            return@LaunchedEffect
        }
        val interval = if (fastTick) 1_000L else 60_000L
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(interval)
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
    palette: ColorPalette,
    clockStyle: ClockStyle,
    fastGoal: Long,
    weightGoal: Int,
    hypercarnivore: HypercarnivoreConfig,
    backupStatus: String?,
    onDest: (Dest) -> Unit,
    onStart: (Long, Long?) -> Unit,
    onSelectGoal: (Long) -> Unit,
    onUpdateActiveGoal: (Long) -> Unit,
    onSaveHypercarnivore: (HypercarnivoreConfig, Boolean) -> Unit,
    onSetCarnivoreDay: (String, Boolean?) -> Unit,
    onEnd: (Long?, FastMood?, String?) -> Unit,
    onStartDry: () -> Unit,
    onEndDry: () -> Unit,
    onEditStart: (Long) -> Boolean,
    onAddPast: (Long, Long, Long, FastMood?, String?, Long?, Long?) -> Unit,
    onUpdateFast: (Long, Long, Long, Long, FastMood?, String?, Long?, Long?) -> Unit,
    onDeleteFast: (Long) -> Unit,
    onWeight: (Int, Long) -> Unit,
    onWeightGoal: (Int) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onUnit: (WeightUnit) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onPalette: (ColorPalette) -> Unit,
    onClockStyle: (ClockStyle) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearBackupStatus: () -> Unit,
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showGoalPicker by rememberSaveable { mutableStateOf(false) }
    var hyperSheetTab by rememberSaveable { mutableStateOf<HyperSheetTab?>(null) }
    var showEndSheet by rememberSaveable { mutableStateOf(false) }
    var showAddFast by rememberSaveable { mutableStateOf(false) }
    var editingFastId by rememberSaveable { mutableLongStateOf(-1L) }
    var showWeightLog by rememberSaveable { mutableStateOf(false) }
    var showWeightGoal by rememberSaveable { mutableStateOf(false) }

    val editingFast = snapshot.history.firstOrNull { it.id == editingFastId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            when (dest) {
                                Dest.Timer -> R.string.app_name
                                Dest.History -> R.string.nav_history
                                Dest.Insights -> R.string.nav_insights
                            },
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                actions = {
                    IconButton(
                        onClick = {
                            onClearBackupStatus()
                            showSettings = true
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                Dest.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == dest,
                        onClick = { onDest(item) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.label), style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (snapshot.ready) {
                when (dest) {
                    Dest.Timer -> TimerScreen(
                        snapshot = snapshot,
                        now = now,
                        clockStyle = clockStyle,
                        onClockStyle = onClockStyle,
                        fastGoal = fastGoal,
                        hypercarnivore = hypercarnivore,
                        onSelectGoal = onSelectGoal,
                        onOpenGoalPicker = { showGoalPicker = true },
                        onOpenHypercarnivore = { hyperSheetTab = HyperSheetTab.Challenge },
                        onOpenHypercarnivoreScience = { hyperSheetTab = HyperSheetTab.Science },
                        onSetCarnivoreDay = onSetCarnivoreDay,
                        onStart = onStart,
                        onRequestEnd = { showEndSheet = true },
                        onStartDry = onStartDry,
                        onEndDry = onEndDry,
                        onEditStart = onEditStart,
                        modifier = Modifier.weight(1f),
                    )
                    Dest.History -> HistoryScreen(
                        snapshot = snapshot,
                        now = now,
                        hypercarnivoreEnabled = hypercarnivore.enabled,
                        onAddFast = { showAddFast = true },
                        onEditFast = { editingFastId = it.id },
                        modifier = Modifier.weight(1f),
                    )
                    Dest.Insights -> InsightsScreen(
                        snapshot = snapshot,
                        now = now,
                        unit = unit,
                        weightGoal = weightGoal,
                        hypercarnivore = hypercarnivore,
                        onOpenHypercarnivore = { hyperSheetTab = HyperSheetTab.Challenge },
                        onLogWeight = { showWeightLog = true },
                        onEditWeightGoal = { showWeightGoal = true },
                        onDeleteWeight = onDeleteWeight,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }

    if (showGoalPicker) {
        val currentGoal = snapshot.active?.goalMillis ?: fastGoal
        GoalPickerSheet(
            currentGoalMillis = currentGoal,
            onSelect = { chosen ->
                if (snapshot.active != null) onUpdateActiveGoal(chosen) else onSelectGoal(chosen)
            },
            onDismiss = { showGoalPicker = false },
        )
    }

    val openHyperTab = hyperSheetTab
    if (openHyperTab != null) {
        HypercarnivoreSheet(
            current = hypercarnivore,
            initialTab = openHyperTab,
            onSave = onSaveHypercarnivore,
            onDismiss = { hyperSheetTab = null },
        )
    }

    val activeFast = snapshot.active
    if (showEndSheet && activeFast != null) {
        EndFastSheet(
            fast = activeFast,
            hypercarnivoreEnabled = hypercarnivore.enabled,
            onConfirm = { endedAt, mood, note ->
                showEndSheet = false
                onEnd(endedAt, mood, note)
            },
            onDismiss = { showEndSheet = false },
        )
    }

    if (showAddFast) {
        FastEditorSheet(
            existing = null,
            occupied = occupiedRanges(snapshot, System.currentTimeMillis()),
            onSave = { start, end, goal, mood, note, dryStart, dryEnd ->
                showAddFast = false
                onAddPast(start, end, goal, mood, note, dryStart, dryEnd)
            },
            onDelete = null,
            onDismiss = { showAddFast = false },
        )
    }

    if (editingFast != null) {
        FastEditorSheet(
            existing = editingFast,
            occupied = occupiedRanges(snapshot, System.currentTimeMillis(), excludeId = editingFast.id),
            onSave = { start, end, goal, mood, note, dryStart, dryEnd ->
                editingFastId = -1L
                onUpdateFast(editingFast.id, start, end, goal, mood, note, dryStart, dryEnd)
            },
            onDelete = {
                editingFastId = -1L
                onDeleteFast(editingFast.id)
            },
            onDismiss = { editingFastId = -1L },
        )
    }

    if (showWeightLog) {
        WeightLogSheet(
            unit = unit,
            onSave = onWeight,
            onDismiss = { showWeightLog = false },
        )
    }

    if (showWeightGoal) {
        WeightGoalSheet(
            currentGrams = weightGoal,
            unit = unit,
            onSave = onWeightGoal,
            onDismiss = { showWeightGoal = false },
        )
    }

    if (showSettings) {
        SettingsSheet(
            unit = unit,
            theme = theme,
            palette = palette,
            hypercarnivore = hypercarnivore,
            backupStatus = backupStatus,
            onUnit = onUnit,
            onTheme = onTheme,
            onPalette = onPalette,
            onOpenHypercarnivore = { hyperSheetTab = HyperSheetTab.Challenge },
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onDismiss = { showSettings = false },
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun TimerActivePreview() {
    val start = 1_700_000_000_000L
    val end = start + 18 * 3_600_000L
    FallowTheme(mode = ThemeMode.Dark, palette = ColorPalette.Editorial) {
        FallowScaffold(
            dest = Dest.Timer,
            snapshot = FallowSnapshot(
                ready = true,
                active = FastRecord(3, end, 16 * FastPresets.HOUR),
                dry = listOf(DryInterval(end + 2 * 3_600_000L, null)),
                history = listOf(
                    FastSummary(2, start + 86_400_000L, start + 86_400_000L + 18 * 3_600_000L, 16 * FastPresets.HOUR, 0L, FastMood.Great, "Felt focused."),
                    FastSummary(1, start, end, 16 * FastPresets.HOUR, 0L, FastMood.Good, null),
                ),
                weights = listOf(
                    WeightRecord(1, start, 73_200),
                    WeightRecord(2, start + 86_400_000L, 72_600),
                ),
            ),
            now = end + 14 * 3_600_000L + 22 * 60_000L,
            unit = WeightUnit.Metric,
            theme = ThemeMode.Dark,
            palette = ColorPalette.Editorial,
            clockStyle = ClockStyle.Ring,
            fastGoal = 16 * FastPresets.HOUR,
            weightGoal = 70_000,
            hypercarnivore = HypercarnivoreConfig(),
            backupStatus = null,
            onDest = {},
            onStart = { _, _ -> },
            onSelectGoal = {},
            onUpdateActiveGoal = {},
            onSaveHypercarnivore = { _, _ -> },
            onSetCarnivoreDay = { _, _ -> },
            onEnd = { _, _, _ -> },
            onStartDry = {},
            onEndDry = {},
            onEditStart = { true },
            onAddPast = { _, _, _, _, _, _, _ -> },
            onUpdateFast = { _, _, _, _, _, _, _, _ -> },
            onDeleteFast = {},
            onWeight = { _, _ -> },
            onWeightGoal = {},
            onDeleteWeight = {},
            onUnit = {},
            onTheme = {},
            onPalette = {},
            onClockStyle = {},
            onExportBackup = {},
            onImportBackup = {},
            onClearBackupStatus = {},
        )
    }
}

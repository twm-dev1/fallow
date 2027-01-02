package com.fallow.app

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread

class FallowViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FallowRepository(app)
    private val prefs = app.getSharedPreferences(FallowPrefs.NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val units: MutableStateFlow<WeightUnit> = MutableStateFlow(FallowPrefs.weightUnit(app))
    private val themes: MutableStateFlow<ThemeMode> = MutableStateFlow(FallowPrefs.themeMode(app))
    private val palettes: MutableStateFlow<ColorPalette> = MutableStateFlow(FallowPrefs.colorPalette(app))
    private val clocks: MutableStateFlow<ClockStyle> = MutableStateFlow(FallowPrefs.clockStyle(app))
    private val fastGoals: MutableStateFlow<Long> = MutableStateFlow(FallowPrefs.fastGoal(app))
    private val weightGoals: MutableStateFlow<Int> = MutableStateFlow(FallowPrefs.weightGoalGrams(app))
    private val hypercarnivores: MutableStateFlow<HypercarnivoreConfig> =
        MutableStateFlow(FallowPrefs.hypercarnivoreConfig(app))

    val state: StateFlow<FallowSnapshot> = repository.state
    val weightUnit: StateFlow<WeightUnit> = units.asStateFlow()
    val themeMode: StateFlow<ThemeMode> = themes.asStateFlow()
    val colorPalette: StateFlow<ColorPalette> = palettes.asStateFlow()
    val clockStyle: StateFlow<ClockStyle> = clocks.asStateFlow()
    val fastGoal: StateFlow<Long> = fastGoals.asStateFlow()
    val weightGoal: StateFlow<Int> = weightGoals.asStateFlow()
    val hypercarnivore: StateFlow<HypercarnivoreConfig> = hypercarnivores.asStateFlow()

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(FallowPrefs.UNIT, unit.name).apply()
        units.value = unit
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(FallowPrefs.THEME, mode.name).apply()
        themes.value = mode
        refreshWidget()
    }

    fun setColorPalette(palette: ColorPalette) {
        prefs.edit().putString(FallowPrefs.PALETTE, palette.name).apply()
        palettes.value = palette
        refreshWidget()
    }

    fun setClockStyle(style: ClockStyle) {
        prefs.edit().putString(FallowPrefs.CLOCK, style.name).apply()
        clocks.value = style
    }

    fun selectFastGoal(goalMillis: Long) {
        val goal = FastPresets.sanitize(goalMillis)
        prefs.edit().putLong(FallowPrefs.FAST_GOAL, goal).apply()
        fastGoals.value = goal
    }

    fun updateActiveGoal(goalMillis: Long) {
        val goal = FastPresets.sanitize(goalMillis)
        prefs.edit().putLong(FallowPrefs.FAST_GOAL, goal).apply()
        fastGoals.value = goal
        repository.setFastGoal(goal)
    }

    fun setWeightGoal(grams: Int) {
        val stored = if (grams in 20_000..400_000) grams else 0
        prefs.edit().putInt(FallowPrefs.WEIGHT_GOAL, stored).apply()
        weightGoals.value = stored
    }

    fun startFast(goalMillis: Long, startedAt: Long? = null) {
        val goal = FastPresets.sanitize(goalMillis)
        prefs.edit().putLong(FallowPrefs.FAST_GOAL, goal).apply()
        fastGoals.value = goal
        repository.startFast(goal, startedAt)
    }

    fun endFast(endedAt: Long? = null, mood: FastMood? = null, note: String? = null) {
        repository.endFast(endedAt, mood, note)
    }

    fun startDry() = repository.startDry()

    fun endDry() = repository.endDry()

    fun setFastStart(at: Long) = repository.setFastStart(at)

    fun addWeight(grams: Int, at: Long) = repository.addWeight(grams, at)

    fun addPastFast(
        startedAt: Long,
        endedAt: Long,
        goalMillis: Long,
        mood: FastMood?,
        note: String?,
        dryStart: Long?,
        dryEnd: Long?,
    ) {
        repository.addPastFast(startedAt, endedAt, goalMillis, mood, note, dryStart, dryEnd)
    }

    fun updateFast(
        id: Long,
        startedAt: Long,
        endedAt: Long,
        goalMillis: Long,
        mood: FastMood?,
        note: String?,
        dryStart: Long?,
        dryEnd: Long?,
    ) {
        repository.updateFast(id, startedAt, endedAt, goalMillis, mood, note, dryStart, dryEnd)
    }

    fun deleteFast(id: Long) = repository.deleteFast(id)

    fun deleteWeight(id: Long) = repository.deleteWeight(id)

    fun saveHypercarnivore(config: HypercarnivoreConfig, apply44hGoal: Boolean = false) {
        val sanitized = config.copy(
            startedAt = if (config.enabled && config.startedAt <= 0L) {
                FastMath.startOfDay(System.currentTimeMillis())
            } else {
                config.startedAt.coerceAtLeast(0L)
            },
            targetWeeks = HypercarnivoreConfig.sanitizeTargetWeeks(config.targetWeeks),
        )
        val editor = prefs.edit()
            .putBoolean(FallowPrefs.HYPER_ENABLED, sanitized.enabled)
            .putString(FallowPrefs.HYPER_SCHEDULE, sanitized.schedule.name)
            .putLong(FallowPrefs.HYPER_STARTED_AT, sanitized.startedAt)
            .putInt(FallowPrefs.HYPER_TARGET_WEEKS, sanitized.targetWeeks)
        if (apply44hGoal && sanitized.enabled) {
            editor.putLong(FallowPrefs.FAST_GOAL, HypercarnivoreMath.QUALIFYING_MILLIS)
            fastGoals.value = HypercarnivoreMath.QUALIFYING_MILLIS
        }
        editor.apply()
        hypercarnivores.value = sanitized
    }

    fun setCarnivoreDay(dayKey: String, strict: Boolean?) {
        repository.setCarnivoreDay(dayKey, strict)
    }

    fun exportToUri(uri: Uri, onResult: (Boolean) -> Unit) {
        val app = getApplication<Application>()
        val backupPrefs = BackupPrefs(
            unit = units.value,
            theme = themes.value,
            palette = palettes.value,
            clockStyle = clocks.value,
            fastGoalMillis = fastGoals.value,
            weightGoalGrams = weightGoals.value,
            hypercarnivore = hypercarnivores.value,
        )
        repository.exportBackup(backupPrefs) { json ->
            val ok = try {
                app.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                } != null
            } catch (_: Exception) {
                false
            }
            mainHandler.post { onResult(ok) }
        }
    }

    fun importFromUri(uri: Uri, onResult: (Boolean) -> Unit) {
        val app = getApplication<Application>()
        thread(name = "fallow-import", isDaemon = true) {
            val json = try {
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                }
            } catch (_: Exception) {
                null
            }
            if (json == null) {
                mainHandler.post { onResult(false) }
                return@thread
            }
            repository.importBackup(json) { payload ->
                if (payload?.prefs != null) {
                    val p = payload.prefs
                    val hc = p.hypercarnivore
                    prefs.edit()
                        .putString(FallowPrefs.UNIT, p.unit.name)
                        .putString(FallowPrefs.THEME, p.theme.name)
                        .putString(FallowPrefs.PALETTE, p.palette.name)
                        .putString(FallowPrefs.CLOCK, p.clockStyle.name)
                        .putLong(FallowPrefs.FAST_GOAL, p.fastGoalMillis)
                        .putInt(FallowPrefs.WEIGHT_GOAL, p.weightGoalGrams)
                        .putBoolean(FallowPrefs.HYPER_ENABLED, hc.enabled)
                        .putString(FallowPrefs.HYPER_SCHEDULE, hc.schedule.name)
                        .putLong(FallowPrefs.HYPER_STARTED_AT, hc.startedAt)
                        .putInt(FallowPrefs.HYPER_TARGET_WEEKS, hc.targetWeeks)
                        .apply()
                    units.value = p.unit
                    themes.value = p.theme
                    palettes.value = p.palette
                    clocks.value = p.clockStyle
                    fastGoals.value = p.fastGoalMillis
                    weightGoals.value = p.weightGoalGrams
                    hypercarnivores.value = hc
                    refreshWidget()
                }
                mainHandler.post { onResult(payload != null) }
            }
        }
    }

    override fun onCleared() {
        repository.close()
    }

    private fun refreshWidget() {
        val application = getApplication<Application>()
        thread(name = "fallow-milestone", isDaemon = true) {
            MilestoneSync.refresh(application)
        }
    }
}

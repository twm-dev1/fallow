package com.fallow.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread

class FallowViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FallowRepository(app)
    private val prefs = app.getSharedPreferences(FallowPrefs.NAME, Context.MODE_PRIVATE)
    private val units = MutableStateFlow(readUnit())
    private val themes = MutableStateFlow(readTheme())
    private val clocks = MutableStateFlow(readClock())
    private val fastGoals = MutableStateFlow(readFastGoal())
    private val weightGoals = MutableStateFlow(readWeightGoal())

    val state = repository.state
    val weightUnit = units.asStateFlow()
    val themeMode = themes.asStateFlow()
    val clockStyle = clocks.asStateFlow()
    val fastGoal = fastGoals.asStateFlow()
    val weightGoal = weightGoals.asStateFlow()

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(FallowPrefs.UNIT, unit.name).apply()
        units.value = unit
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(FallowPrefs.THEME, mode.name).apply()
        themes.value = mode
        val application = getApplication<Application>()
        thread(name = "fallow-milestone", isDaemon = true) {
            MilestoneSync.refresh(application)
        }
    }

    fun setClockStyle(style: ClockStyle) {
        prefs.edit().putString(FallowPrefs.CLOCK, style.name).apply()
        clocks.value = style
    }

    fun selectFastGoal(goalMillis: Long) {
        val goal = FastPresets.orZero(goalMillis)
        prefs.edit().putLong(FallowPrefs.FAST_GOAL, goal).apply()
        fastGoals.value = goal
    }

    fun setWeightGoal(grams: Int) {
        val stored = if (grams in 20_000..400_000) grams else 0
        prefs.edit().putInt(FallowPrefs.WEIGHT_GOAL, stored).apply()
        weightGoals.value = stored
    }

    fun startFast(goalMillis: Long) {
        val goal = FastPresets.orZero(goalMillis)
        prefs.edit().putLong(FallowPrefs.FAST_GOAL, goal).apply()
        fastGoals.value = goal
        repository.startFast(goal)
    }

    fun endFast() = repository.endFast()

    fun startDry() = repository.startDry()

    fun endDry() = repository.endDry()

    fun setFastStart(at: Long) = repository.setFastStart(at)

    fun addWeight(grams: Int, at: Long) = repository.addWeight(grams, at)

    fun addPastFast(startedAt: Long, endedAt: Long, dryStart: Long?, dryEnd: Long?) {
        repository.addPastFast(startedAt, endedAt, dryStart, dryEnd)
    }

    fun deleteFast(id: Long) = repository.deleteFast(id)

    fun deleteWeight(id: Long) = repository.deleteWeight(id)

    override fun onCleared() {
        repository.close()
    }

    private fun readUnit(): WeightUnit {
        return when (prefs.getString(FallowPrefs.UNIT, WeightUnit.Metric.name)) {
            WeightUnit.Imperial.name -> WeightUnit.Imperial
            else -> WeightUnit.Metric
        }
    }

    private fun readTheme(): ThemeMode = FallowPrefs.themeMode(getApplication())

    private fun readClock(): ClockStyle = FallowPrefs.clockStyle(getApplication())

    private fun readFastGoal(): Long = FallowPrefs.fastGoal(getApplication())

    private fun readWeightGoal(): Int = FallowPrefs.weightGoalGrams(getApplication())
}

package com.fallow.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FallowViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FallowRepository(app)
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val units = MutableStateFlow(readUnit())
    private val themes = MutableStateFlow(readTheme())

    val state = repository.state
    val weightUnit = units.asStateFlow()
    val themeMode = themes.asStateFlow()

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(UNIT_KEY, unit.name).apply()
        units.value = unit
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(THEME_KEY, mode.name).apply()
        themes.value = mode
    }

    fun startFast() = repository.startFast()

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
        return when (prefs.getString(UNIT_KEY, WeightUnit.Metric.name)) {
            WeightUnit.Imperial.name -> WeightUnit.Imperial
            else -> WeightUnit.Metric
        }
    }

    private fun readTheme(): ThemeMode {
        return when (prefs.getString(THEME_KEY, ThemeMode.System.name)) {
            ThemeMode.Light.name -> ThemeMode.Light
            ThemeMode.Dark.name -> ThemeMode.Dark
            else -> ThemeMode.System
        }
    }

    private companion object {
        const val PREFS = "fallow"
        const val UNIT_KEY = "weight_unit"
        const val THEME_KEY = "theme_mode"
    }
}

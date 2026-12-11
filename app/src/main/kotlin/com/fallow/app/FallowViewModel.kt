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

    val state = repository.state
    val weightUnit = units.asStateFlow()

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(UNIT_KEY, unit.name).apply()
        units.value = unit
    }

    fun startFast() = repository.startFast()

    fun endFast() = repository.endFast()

    fun startDry() = repository.startDry()

    fun endDry() = repository.endDry()

    fun addWeight(grams: Int) = repository.addWeight(grams)

    override fun onCleared() {
        repository.close()
    }

    private fun readUnit(): WeightUnit {
        return when (prefs.getString(UNIT_KEY, WeightUnit.Metric.name)) {
            WeightUnit.Imperial.name -> WeightUnit.Imperial
            else -> WeightUnit.Metric
        }
    }

    private companion object {
        const val PREFS = "fallow"
        const val UNIT_KEY = "weight_unit"
    }
}

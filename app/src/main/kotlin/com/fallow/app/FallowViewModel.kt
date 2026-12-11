package com.fallow.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel

class FallowViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FallowRepository(app)

    val state = repository.state

    fun startFast(hours: Int) {
        repository.startFast(hours * 3_600_000L)
    }

    fun endFast() = repository.endFast()

    fun addWater(milliliters: Int) = repository.addWater(milliliters)

    fun addWeight(grams: Int) = repository.addWeight(grams)

    override fun onCleared() {
        repository.close()
    }
}

package com.fallow.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel

class FallowViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FallowRepository(app)

    val state = repository.state

    fun startFast() = repository.startFast()

    fun endFast() = repository.endFast()

    fun startDry() = repository.startDry()

    fun endDry() = repository.endDry()

    fun addWater(milliliters: Int) = repository.addWater(milliliters)

    fun addWeight(grams: Int) = repository.addWeight(grams)

    override fun onCleared() {
        repository.close()
    }
}

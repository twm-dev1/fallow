package com.fallow.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

/** Writes stay on one daemon thread. The UI never waits on a timer service. */
class FallowRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = FallowDb(appContext)
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "fallow-db").apply { isDaemon = true }
    }
    private val snapshot = MutableStateFlow(FallowSnapshot.Loading)
    val state: StateFlow<FallowSnapshot> = snapshot.asStateFlow()

    init {
        submit {}
    }

    fun startFast(goalMillis: Long) {
        val goal = FastPresets.orZero(goalMillis)
        submit { db.startFast(System.currentTimeMillis(), goal) }
    }

    fun endFast() {
        submit { db.endFast(System.currentTimeMillis()) }
    }

    fun startDry() {
        submit { db.startDry(System.currentTimeMillis()) }
    }

    fun endDry() {
        submit { db.endDry(System.currentTimeMillis()) }
    }

    fun setFastStart(at: Long) {
        submit { db.setFastStart(at, System.currentTimeMillis()) }
    }

    fun addWeight(grams: Int, at: Long) {
        if (grams !in 20_000..400_000) return
        submit { db.addWeight(at, grams, System.currentTimeMillis()) }
    }

    fun addPastFast(startedAt: Long, endedAt: Long, dryStart: Long?, dryEnd: Long?) {
        submit { db.addPastFast(startedAt, endedAt, dryStart, dryEnd, System.currentTimeMillis()) }
    }

    fun deleteFast(id: Long) {
        submit { db.deleteFast(id) }
    }

    fun deleteWeight(id: Long) {
        submit { db.deleteWeight(id) }
    }

    fun close() {
        executor.shutdown()
    }

    private fun submit(block: () -> Unit) {
        executor.execute {
            block()
            val loaded = db.load()
            snapshot.value = loaded
            MilestoneAlarm.sync(appContext, loaded.active)
            FastWidget.render(appContext, loaded.active, loaded.dry)
        }
    }
}

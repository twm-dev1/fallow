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

    fun startFast(goalMillis: Long, startedAt: Long? = null) {
        val goal = FastPresets.sanitize(goalMillis)
        submit {
            val now = System.currentTimeMillis()
            db.startFast(startedAt ?: now, goal, now)
        }
    }

    fun setFastGoal(goalMillis: Long) {
        val goal = FastPresets.sanitize(goalMillis)
        submit { db.setFastGoal(goal) }
    }

    fun endFast(endedAt: Long? = null, mood: FastMood? = null, note: String? = null) {
        submit {
            val now = System.currentTimeMillis()
            db.endFast(endedAt ?: now, mood, note, now)
        }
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

    fun addPastFast(
        startedAt: Long,
        endedAt: Long,
        goalMillis: Long,
        mood: FastMood?,
        note: String?,
        dryStart: Long?,
        dryEnd: Long?,
    ) {
        submit {
            db.addPastFast(
                startedAt = startedAt,
                endedAt = endedAt,
                goalMillis = goalMillis,
                mood = mood,
                note = note,
                dryStart = dryStart,
                dryEnd = dryEnd,
                now = System.currentTimeMillis(),
            )
        }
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
        submit {
            db.updateFast(
                id = id,
                startedAt = startedAt,
                endedAt = endedAt,
                goalMillis = goalMillis,
                mood = mood,
                note = note,
                dryStart = dryStart,
                dryEnd = dryEnd,
                now = System.currentTimeMillis(),
            )
        }
    }

    fun deleteFast(id: Long) {
        submit { db.deleteFast(id) }
    }

    fun deleteWeight(id: Long) {
        submit { db.deleteWeight(id) }
    }

    fun setCarnivoreDay(dayKey: String, strict: Boolean?) {
        submit { db.setCarnivoreDay(dayKey, strict) }
    }

    fun exportBackup(prefs: BackupPrefs, onDone: (String) -> Unit) {
        executor.execute {
            val payload = BackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                fasts = db.exportAllFasts(),
                weights = db.exportAllWeights(),
                prefs = prefs,
                carnivoreDays = db.exportAllCarnivoreDays(),
            )
            onDone(FallowBackup.encode(payload))
        }
    }

    fun importBackup(json: String, onDone: (BackupPayload?) -> Unit) {
        executor.execute {
            val payload = FallowBackup.decode(json)
            if (payload != null) {
                db.replaceAll(payload.fasts, payload.weights, payload.carnivoreDays)
                val loaded = db.load()
                snapshot.value = loaded
                MilestoneAlarm.sync(appContext, loaded.active)
                FastWidget.render(appContext, loaded.active, loaded.dry)
            }
            onDone(payload)
        }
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

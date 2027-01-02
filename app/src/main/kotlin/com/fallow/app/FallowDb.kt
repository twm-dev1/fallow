package com.fallow.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class DryInterval(val startedAt: Long, val endedAt: Long?)

data class FastRecord(val id: Long, val startedAt: Long, val goalMillis: Long)

data class WeightRecord(val id: Long, val at: Long, val grams: Int)

data class FastSummary(
    val id: Long,
    val startedAt: Long,
    val endedAt: Long,
    val goalMillis: Long,
    val longestDryMillis: Long,
    val mood: FastMood? = null,
    val note: String? = null,
    val dryIntervals: List<DryInterval> = emptyList(),
)

data class FallowSnapshot(
    val ready: Boolean,
    val active: FastRecord?,
    val dry: List<DryInterval>,
    val history: List<FastSummary>,
    val weights: List<WeightRecord>,
    val carnivoreCheckIns: List<CarnivoreCheckIn> = emptyList(),
) {
    companion object {
        val Loading = FallowSnapshot(false, null, emptyList(), emptyList(), emptyList(), emptyList())
    }
}

/** Private SQLite file. Callers stay on one background thread. */
class FallowDb(context: Context) : SQLiteOpenHelper(context, "fallow.db", null, 4) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE fast (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                started_at INTEGER NOT NULL,
                ended_at INTEGER,
                goal_millis INTEGER NOT NULL,
                mood INTEGER,
                note TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE sip (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fast_id INTEGER NOT NULL REFERENCES fast(id) ON DELETE CASCADE,
                at INTEGER NOT NULL,
                milliliters INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX sip_fast ON sip(fast_id)")
        createDryTable(db)
        db.execSQL(
            """
            CREATE TABLE weight (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                at INTEGER NOT NULL,
                grams INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        createCarnivoreTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createDryTable(db)
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE fast ADD COLUMN mood INTEGER")
            db.execSQL("ALTER TABLE fast ADD COLUMN note TEXT")
        }
        if (oldVersion < 4) createCarnivoreTable(db)
    }

    fun load(): FallowSnapshot {
        val db = readableDatabase
        val active = db.rawQuery(
            "SELECT id, started_at, goal_millis FROM fast WHERE ended_at IS NULL ORDER BY id DESC LIMIT 1",
            null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) {
                null
            } else {
                FastRecord(cursor.getLong(0), cursor.getLong(1), cursor.getLong(2))
            }
        }
        val dry = if (active == null) emptyList() else dryFor(db, active.id)
        return FallowSnapshot(
            ready = true,
            active = active,
            dry = dry,
            history = history(db),
            weights = weights(db),
            carnivoreCheckIns = carnivoreDays(db),
        )
    }

    fun startFast(startedAt: Long, goalMillis: Long, now: Long = startedAt) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (openFastId(db) == null) {
                val start = startedAt.coerceAtMost(now)
                val valid = FastMath.isValidActiveStart(start, now, fastRanges(db, now, excludeId = null))
                if (valid) {
                    db.execSQL(
                        "INSERT INTO fast (started_at, ended_at, goal_millis, mood, note) VALUES (?, NULL, ?, NULL, NULL)",
                        arrayOf<Any>(start, FastPresets.sanitize(goalMillis)),
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setFastGoal(goalMillis: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val fastId = openFastId(db)
            if (fastId != null) {
                db.execSQL(
                    "UPDATE fast SET goal_millis = ? WHERE id = ?",
                    arrayOf<Any>(FastPresets.sanitize(goalMillis), fastId),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun endFast(endedAt: Long, mood: FastMood? = null, note: String? = null, now: Long = endedAt) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val open = openFast(db)
            if (open != null) {
                val clampedEnd = endedAt.coerceAtMost(now)
                if (clampedEnd > open.startedAt) {
                    closeOpenDry(db, open.id, clampedEnd)
                    // Drop any dry intervals that would end up invalid if endedAt was backdated.
                    db.execSQL(
                        "DELETE FROM dry WHERE fast_id = ? AND started_at >= ?",
                        arrayOf<Any>(open.id, clampedEnd),
                    )
                    db.execSQL(
                        "UPDATE dry SET ended_at = ? WHERE fast_id = ? AND ended_at > ?",
                        arrayOf<Any>(clampedEnd, open.id, clampedEnd),
                    )
                    val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
                    db.execSQL(
                        "UPDATE fast SET ended_at = ?, mood = ?, note = ? WHERE id = ?",
                        arrayOf<Any?>(clampedEnd, mood?.level, cleanNote, open.id),
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun startDry(now: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val fastId = openFastId(db)
            if (fastId != null && !hasOpenDry(db, fastId)) {
                db.execSQL(
                    "INSERT INTO dry (fast_id, started_at, ended_at) VALUES (?, ?, NULL)",
                    arrayOf<Any>(fastId, now),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun endDry(now: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val fastId = openFastId(db)
            if (fastId != null) closeOpenDry(db, fastId, now)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setFastStart(at: Long, now: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val fastId = openFastId(db)
            if (fastId != null && FastMath.isValidActiveStart(at, now, fastRanges(db, now, fastId))) {
                db.execSQL(
                    "UPDATE fast SET started_at = ? WHERE id = ?",
                    arrayOf<Any>(at, fastId),
                )
                db.execSQL(
                    "DELETE FROM dry WHERE fast_id = ? AND ended_at IS NOT NULL AND ended_at <= ?",
                    arrayOf<Any>(fastId, at),
                )
                db.execSQL(
                    "UPDATE dry SET started_at = ? WHERE fast_id = ? AND started_at < ?",
                    arrayOf<Any>(at, fastId, at),
                )
                db.execSQL(
                    "DELETE FROM dry WHERE fast_id = ? AND ended_at IS NOT NULL AND started_at >= ended_at",
                    arrayOf<Any>(fastId),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun addWeight(at: Long, grams: Int, now: Long) {
        if (at > now) return
        writableDatabase.execSQL(
            "INSERT INTO weight (at, grams) VALUES (?, ?)",
            arrayOf<Any>(at, grams),
        )
    }

    fun addPastFast(
        startedAt: Long,
        endedAt: Long,
        goalMillis: Long = 0L,
        mood: FastMood? = null,
        note: String? = null,
        dryStart: Long? = null,
        dryEnd: Long? = null,
        now: Long = System.currentTimeMillis(),
    ) {
        val dry = if (dryStart != null && dryEnd != null) dryStart to dryEnd else null
        if (dry != null && !FastMath.isValidDryInside(startedAt, endedAt, dry.first, dry.second)) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val ranges = fastRanges(db, now, excludeId = null)
            if (FastMath.isValidPastFast(startedAt, endedAt, now, ranges)) {
                val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
                db.execSQL(
                    "INSERT INTO fast (started_at, ended_at, goal_millis, mood, note) VALUES (?, ?, ?, ?, ?)",
                    arrayOf<Any?>(startedAt, endedAt, FastPresets.sanitize(goalMillis), mood?.level, cleanNote),
                )
                if (dry != null) {
                    val fastId = db.rawQuery("SELECT last_insert_rowid()", null).use { cursor ->
                        cursor.moveToFirst()
                        cursor.getLong(0)
                    }
                    db.execSQL(
                        "INSERT INTO dry (fast_id, started_at, ended_at) VALUES (?, ?, ?)",
                        arrayOf<Any>(fastId, dry.first, dry.second),
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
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
        now: Long,
    ) {
        val dry = if (dryStart != null && dryEnd != null) dryStart to dryEnd else null
        if (dry != null && !FastMath.isValidDryInside(startedAt, endedAt, dry.first, dry.second)) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val ranges = fastRanges(db, now, excludeId = id)
            if (FastMath.isValidPastFast(startedAt, endedAt, now, ranges)) {
                val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
                db.execSQL(
                    "UPDATE fast SET started_at = ?, ended_at = ?, goal_millis = ?, mood = ?, note = ? WHERE id = ? AND ended_at IS NOT NULL",
                    arrayOf<Any?>(startedAt, endedAt, FastPresets.sanitize(goalMillis), mood?.level, cleanNote, id),
                )
                db.execSQL("DELETE FROM dry WHERE fast_id = ?", arrayOf<Any>(id))
                if (dry != null) {
                    db.execSQL(
                        "INSERT INTO dry (fast_id, started_at, ended_at) VALUES (?, ?, ?)",
                        arrayOf<Any>(id, dry.first, dry.second),
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Completed fasts only. An open fast stays until the user ends it. Dry rows cascade. */
    fun deleteFast(id: Long) {
        writableDatabase.execSQL(
            "DELETE FROM fast WHERE id = ? AND ended_at IS NOT NULL",
            arrayOf<Any>(id),
        )
    }

    fun deleteWeight(id: Long) {
        writableDatabase.execSQL(
            "DELETE FROM weight WHERE id = ?",
            arrayOf<Any>(id),
        )
    }

    fun setCarnivoreDay(dayKey: String, strict: Boolean?) {
        if (HypercarnivoreMath.parseDayKey(dayKey) == null) return
        val db = writableDatabase
        if (strict == null) {
            db.execSQL("DELETE FROM carnivore_day WHERE day_key = ?", arrayOf<Any>(dayKey))
        } else {
            db.execSQL(
                "INSERT OR REPLACE INTO carnivore_day (day_key, strict) VALUES (?, ?)",
                arrayOf<Any>(dayKey, if (strict) 1 else 0),
            )
        }
    }

    fun exportAllCarnivoreDays(): List<CarnivoreCheckIn> {
        val db = readableDatabase
        val rows = ArrayList<CarnivoreCheckIn>()
        db.rawQuery("SELECT day_key, strict FROM carnivore_day ORDER BY day_key ASC", null).use { c ->
            while (c.moveToNext()) {
                rows.add(CarnivoreCheckIn(day = c.getString(0), strict = c.getInt(1) != 0))
            }
        }
        return rows
    }

    fun exportAllFasts(): List<BackupFast> {
        val db = readableDatabase
        val rows = ArrayList<BackupFast>()
        val dryByFast = HashMap<Long, MutableList<DryInterval>>()
        db.rawQuery("SELECT fast_id, started_at, ended_at FROM dry ORDER BY started_at ASC", null).use { c ->
            while (c.moveToNext()) {
                val ended = if (c.isNull(2)) null else c.getLong(2)
                dryByFast.getOrPut(c.getLong(0)) { ArrayList() }.add(DryInterval(c.getLong(1), ended))
            }
        }
        db.rawQuery(
            "SELECT id, started_at, ended_at, goal_millis, mood, note FROM fast ORDER BY started_at ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val ended = if (c.isNull(2)) null else c.getLong(2)
                val mood = if (c.isNull(4)) null else FastMood.fromLevel(c.getInt(4))
                val note = if (c.isNull(5)) null else c.getString(5)
                rows.add(
                    BackupFast(
                        startedAt = c.getLong(1),
                        endedAt = ended,
                        goalMillis = c.getLong(3),
                        mood = mood,
                        note = note,
                        dry = dryByFast[id].orEmpty(),
                    ),
                )
            }
        }
        return rows
    }

    fun exportAllWeights(): List<BackupWeight> {
        val db = readableDatabase
        val rows = ArrayList<BackupWeight>()
        db.rawQuery("SELECT at, grams FROM weight ORDER BY at ASC, id ASC", null).use { c ->
            while (c.moveToNext()) {
                rows.add(BackupWeight(at = c.getLong(0), grams = c.getInt(1)))
            }
        }
        return rows
    }

    fun replaceAll(
        fasts: List<BackupFast>,
        weights: List<BackupWeight>,
        carnivoreDays: List<CarnivoreCheckIn> = emptyList(),
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM dry")
            db.execSQL("DELETE FROM sip")
            db.execSQL("DELETE FROM fast")
            db.execSQL("DELETE FROM weight")
            db.execSQL("DELETE FROM carnivore_day")
            var hasActive = false
            for (fast in fasts) {
                if (fast.startedAt <= 0L) continue
                if (fast.endedAt == null) {
                    if (hasActive) continue
                    hasActive = true
                } else if (fast.endedAt <= fast.startedAt) {
                    continue
                }
                val cleanNote = fast.note?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
                db.execSQL(
                    "INSERT INTO fast (started_at, ended_at, goal_millis, mood, note) VALUES (?, ?, ?, ?, ?)",
                    arrayOf<Any?>(
                        fast.startedAt,
                        fast.endedAt,
                        FastPresets.sanitize(fast.goalMillis),
                        fast.mood?.level,
                        cleanNote,
                    ),
                )
                val fastId = db.rawQuery("SELECT last_insert_rowid()", null).use { c ->
                    c.moveToFirst()
                    c.getLong(0)
                }
                for (interval in fast.dry) {
                    if (interval.startedAt < fast.startedAt) continue
                    if (interval.endedAt != null && interval.endedAt <= interval.startedAt) continue
                    if (fast.endedAt != null && interval.endedAt == null) continue
                    db.execSQL(
                        "INSERT INTO dry (fast_id, started_at, ended_at) VALUES (?, ?, ?)",
                        arrayOf<Any?>(fastId, interval.startedAt, interval.endedAt),
                    )
                }
            }
            for (w in weights) {
                if (w.grams !in 20_000..400_000) continue
                db.execSQL(
                    "INSERT INTO weight (at, grams) VALUES (?, ?)",
                    arrayOf<Any>(w.at, w.grams),
                )
            }
            for (day in carnivoreDays) {
                if (HypercarnivoreMath.parseDayKey(day.day) == null) continue
                db.execSQL(
                    "INSERT OR REPLACE INTO carnivore_day (day_key, strict) VALUES (?, ?)",
                    arrayOf<Any>(day.day, if (day.strict) 1 else 0),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun createCarnivoreTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS carnivore_day (
                day_key TEXT PRIMARY KEY,
                strict INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    private fun carnivoreDays(db: SQLiteDatabase): List<CarnivoreCheckIn> {
        val rows = ArrayList<CarnivoreCheckIn>()
        db.rawQuery(
            "SELECT day_key, strict FROM carnivore_day ORDER BY day_key DESC LIMIT 1000",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(CarnivoreCheckIn(day = cursor.getString(0), strict = cursor.getInt(1) != 0))
            }
        }
        return rows
    }

    private fun createDryTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS dry (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fast_id INTEGER NOT NULL REFERENCES fast(id) ON DELETE CASCADE,
                started_at INTEGER NOT NULL,
                ended_at INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS dry_fast ON dry(fast_id)")
    }

    private fun fastRanges(db: SQLiteDatabase, now: Long, excludeId: Long?): List<Pair<Long, Long>> {
        val rows = ArrayList<Pair<Long, Long>>()
        db.rawQuery("SELECT id, started_at, ended_at FROM fast", null).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                if (id == excludeId) continue
                val end = if (cursor.isNull(2)) now else cursor.getLong(2)
                rows.add(cursor.getLong(1) to end)
            }
        }
        return rows
    }

    private fun openFast(db: SQLiteDatabase): FastRecord? {
        return db.rawQuery(
            "SELECT id, started_at, goal_millis FROM fast WHERE ended_at IS NULL ORDER BY id DESC LIMIT 1",
            null,
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                FastRecord(cursor.getLong(0), cursor.getLong(1), cursor.getLong(2))
            } else {
                null
            }
        }
    }

    private fun openFastId(db: SQLiteDatabase): Long? = openFast(db)?.id

    private fun hasOpenDry(db: SQLiteDatabase, fastId: Long): Boolean {
        return db.rawQuery(
            "SELECT id FROM dry WHERE fast_id = ? AND ended_at IS NULL LIMIT 1",
            arrayOf(fastId.toString()),
        ).use { it.moveToFirst() }
    }

    private fun closeOpenDry(db: SQLiteDatabase, fastId: Long, now: Long) {
        db.execSQL(
            "UPDATE dry SET ended_at = ? WHERE fast_id = ? AND ended_at IS NULL",
            arrayOf<Any>(now, fastId),
        )
    }

    private fun dryFor(db: SQLiteDatabase, fastId: Long): List<DryInterval> {
        val rows = ArrayList<DryInterval>()
        db.rawQuery(
            "SELECT started_at, ended_at FROM dry WHERE fast_id = ? ORDER BY started_at ASC",
            arrayOf(fastId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ended = if (cursor.isNull(1)) null else cursor.getLong(1)
                rows.add(DryInterval(cursor.getLong(0), ended))
            }
        }
        return rows
    }

    private fun history(db: SQLiteDatabase): List<FastSummary> {
        data class Row(
            val id: Long,
            val startedAt: Long,
            val endedAt: Long,
            val goalMillis: Long,
            val mood: FastMood?,
            val note: String?,
        )
        val fasts = ArrayList<Row>()
        db.rawQuery(
            """
            SELECT id, started_at, ended_at, goal_millis, mood, note
            FROM fast
            WHERE ended_at IS NOT NULL
            ORDER BY ended_at DESC
            LIMIT 1000
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val mood = if (cursor.isNull(4)) null else FastMood.fromLevel(cursor.getInt(4))
                val note = if (cursor.isNull(5)) null else cursor.getString(5)
                fasts.add(
                    Row(
                        id = cursor.getLong(0),
                        startedAt = cursor.getLong(1),
                        endedAt = cursor.getLong(2),
                        goalMillis = cursor.getLong(3),
                        mood = mood,
                        note = note,
                    ),
                )
            }
        }
        if (fasts.isEmpty()) return emptyList()
        val dryByFast = HashMap<Long, MutableList<DryInterval>>()
        val ids = fasts.joinToString(",") { it.id.toString() }
        db.rawQuery(
            "SELECT fast_id, started_at, ended_at FROM dry WHERE fast_id IN ($ids) ORDER BY started_at ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ended = if (cursor.isNull(2)) null else cursor.getLong(2)
                dryByFast.getOrPut(cursor.getLong(0)) { ArrayList() }
                    .add(DryInterval(cursor.getLong(1), ended))
            }
        }
        return fasts.map { row ->
            val intervals = dryByFast[row.id].orEmpty()
            FastSummary(
                id = row.id,
                startedAt = row.startedAt,
                endedAt = row.endedAt,
                goalMillis = row.goalMillis,
                longestDryMillis = FastMath.longestDryMillis(intervals, row.endedAt),
                mood = row.mood,
                note = row.note,
                dryIntervals = intervals,
            )
        }
    }

    private fun weights(db: SQLiteDatabase): List<WeightRecord> {
        val rows = ArrayList<WeightRecord>()
        db.rawQuery(
            "SELECT id, at, grams FROM weight ORDER BY at ASC, id ASC LIMIT 1000",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(WeightRecord(cursor.getLong(0), cursor.getLong(1), cursor.getInt(2)))
            }
        }
        return rows
    }
}

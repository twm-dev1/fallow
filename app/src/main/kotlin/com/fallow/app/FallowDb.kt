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
)

data class FallowSnapshot(
    val ready: Boolean,
    val active: FastRecord?,
    val dry: List<DryInterval>,
    val history: List<FastSummary>,
    val weights: List<WeightRecord>,
) {
    companion object {
        val Loading = FallowSnapshot(false, null, emptyList(), emptyList(), emptyList())
    }
}

/** Private SQLite file. Callers stay on one background thread. */
class FallowDb(context: Context) : SQLiteOpenHelper(context, "fallow.db", null, 2) {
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
                goal_millis INTEGER NOT NULL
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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createDryTable(db)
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
        )
    }

    fun startFast(now: Long, goalMillis: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (openFastId(db) == null) {
                db.execSQL(
                    "INSERT INTO fast (started_at, ended_at, goal_millis) VALUES (?, NULL, ?)",
                    arrayOf<Any>(now, FastPresets.orZero(goalMillis)),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun endFast(now: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val fastId = openFastId(db)
            if (fastId != null) {
                closeOpenDry(db, fastId, now)
                db.execSQL(
                    "UPDATE fast SET ended_at = ? WHERE id = ?",
                    arrayOf<Any>(now, fastId),
                )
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

    fun addPastFast(startedAt: Long, endedAt: Long, dryStart: Long?, dryEnd: Long?, now: Long) {
        val dry = if (dryStart != null && dryEnd != null) dryStart to dryEnd else null
        if (dry != null && !FastMath.isValidDryInside(startedAt, endedAt, dry.first, dry.second)) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val ranges = fastRanges(db, now, excludeId = null)
            if (FastMath.isValidPastFast(startedAt, endedAt, now, ranges)) {
                db.execSQL(
                    "INSERT INTO fast (started_at, ended_at, goal_millis) VALUES (?, ?, 0)",
                    arrayOf<Any>(startedAt, endedAt),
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

    private fun openFastId(db: SQLiteDatabase): Long? {
        return db.rawQuery(
            "SELECT id FROM fast WHERE ended_at IS NULL ORDER BY id DESC LIMIT 1",
            null,
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
    }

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
        data class Row(val id: Long, val startedAt: Long, val endedAt: Long, val goalMillis: Long)
        val fasts = ArrayList<Row>()
        db.rawQuery(
            """
            SELECT id, started_at, ended_at, goal_millis
            FROM fast
            WHERE ended_at IS NOT NULL
            ORDER BY ended_at DESC
            LIMIT 200
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                fasts.add(Row(cursor.getLong(0), cursor.getLong(1), cursor.getLong(2), cursor.getLong(3)))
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
            FastSummary(
                id = row.id,
                startedAt = row.startedAt,
                endedAt = row.endedAt,
                goalMillis = row.goalMillis,
                longestDryMillis = FastMath.longestDryMillis(dryByFast[row.id].orEmpty(), row.endedAt),
            )
        }
    }

    private fun weights(db: SQLiteDatabase): List<WeightRecord> {
        val rows = ArrayList<WeightRecord>()
        db.rawQuery(
            "SELECT id, at, grams FROM weight ORDER BY at ASC, id ASC LIMIT 180",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(WeightRecord(cursor.getLong(0), cursor.getLong(1), cursor.getInt(2)))
            }
        }
        return rows
    }
}

package com.fallow.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SipRecord(val at: Long, val milliliters: Int)

data class DryInterval(val startedAt: Long, val endedAt: Long?)

data class FastRecord(val id: Long, val startedAt: Long, val goalMillis: Long)

data class WeightRecord(val at: Long, val grams: Int)

data class FastSummary(
    val id: Long,
    val startedAt: Long,
    val endedAt: Long,
    val goalMillis: Long,
    val totalMl: Int,
    val longestDryMillis: Long,
)

data class FallowSnapshot(
    val ready: Boolean,
    val active: FastRecord?,
    val sips: List<SipRecord>,
    val dry: List<DryInterval>,
    val history: List<FastSummary>,
    val weights: List<WeightRecord>,
) {
    companion object {
        val Loading = FallowSnapshot(false, null, emptyList(), emptyList(), emptyList(), emptyList())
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
        val sips = if (active == null) emptyList() else sipsFor(db, active.id)
        val dry = if (active == null) emptyList() else dryFor(db, active.id)
        return FallowSnapshot(
            ready = true,
            active = active,
            sips = sips,
            dry = dry,
            history = history(db),
            weights = weights(db),
        )
    }

    fun startFast(now: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (openFastId(db) == null) {
                db.execSQL(
                    "INSERT INTO fast (started_at, ended_at, goal_millis) VALUES (?, NULL, 0)",
                    arrayOf<Any>(now),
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

    fun addSip(now: Long, milliliters: Int) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val fastId = openFastId(db)
            if (fastId != null) {
                closeOpenDry(db, fastId, now)
                db.execSQL(
                    "INSERT INTO sip (fast_id, at, milliliters) VALUES (?, ?, ?)",
                    arrayOf<Any>(fastId, now, milliliters),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun addWeight(now: Long, grams: Int) {
        writableDatabase.execSQL(
            "INSERT INTO weight (at, grams) VALUES (?, ?)",
            arrayOf<Any>(now, grams),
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

    private fun sipsFor(db: SQLiteDatabase, fastId: Long): List<SipRecord> {
        val rows = ArrayList<SipRecord>()
        db.rawQuery(
            "SELECT at, milliliters FROM sip WHERE fast_id = ? ORDER BY at ASC",
            arrayOf(fastId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(SipRecord(cursor.getLong(0), cursor.getInt(1)))
            }
        }
        return rows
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
            LIMIT 40
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                fasts.add(Row(cursor.getLong(0), cursor.getLong(1), cursor.getLong(2), cursor.getLong(3)))
            }
        }
        if (fasts.isEmpty()) return emptyList()
        val sipsByFast = HashMap<Long, MutableList<SipRecord>>()
        val dryByFast = HashMap<Long, MutableList<DryInterval>>()
        val ids = fasts.joinToString(",") { it.id.toString() }
        db.rawQuery(
            "SELECT fast_id, at, milliliters FROM sip WHERE fast_id IN ($ids) ORDER BY at ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                sipsByFast.getOrPut(cursor.getLong(0)) { ArrayList() }
                    .add(SipRecord(cursor.getLong(1), cursor.getInt(2)))
            }
        }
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
            val sips = sipsByFast[row.id].orEmpty()
            FastSummary(
                id = row.id,
                startedAt = row.startedAt,
                endedAt = row.endedAt,
                goalMillis = row.goalMillis,
                totalMl = sips.sumOf { it.milliliters },
                longestDryMillis = FastMath.longestDryMillis(dryByFast[row.id].orEmpty(), row.endedAt),
            )
        }
    }

    private fun weights(db: SQLiteDatabase): List<WeightRecord> {
        val rows = ArrayList<WeightRecord>()
        db.rawQuery(
            "SELECT at, grams FROM weight ORDER BY at ASC LIMIT 180",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(WeightRecord(cursor.getLong(0), cursor.getInt(1)))
            }
        }
        return rows
    }
}

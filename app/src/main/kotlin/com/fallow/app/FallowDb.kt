package com.fallow.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SipRecord(val at: Long, val milliliters: Int)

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
    val history: List<FastSummary>,
    val weights: List<WeightRecord>,
) {
    companion object {
        val Loading = FallowSnapshot(false, null, emptyList(), emptyList(), emptyList())
    }
}

/** Private SQLite file. Callers stay on one background thread. */
class FallowDb(context: Context) : SQLiteOpenHelper(context, "fallow.db", null, 1) {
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

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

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
        return FallowSnapshot(
            ready = true,
            active = active,
            sips = sips,
            history = history(db),
            weights = weights(db),
        )
    }

    fun startFast(now: Long, goalMillis: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val already = db.rawQuery("SELECT id FROM fast WHERE ended_at IS NULL LIMIT 1", null).use { it.moveToFirst() }
            if (!already) {
                db.execSQL(
                    "INSERT INTO fast (started_at, ended_at, goal_millis) VALUES (?, NULL, ?)",
                    arrayOf<Any>(now, goalMillis),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun endFast(now: Long) {
        writableDatabase.execSQL(
            "UPDATE fast SET ended_at = ? WHERE ended_at IS NULL",
            arrayOf<Any>(now),
        )
    }

    fun addSip(now: Long, milliliters: Int) {
        val db = writableDatabase
        val fastId = db.rawQuery(
            "SELECT id FROM fast WHERE ended_at IS NULL ORDER BY id DESC LIMIT 1",
            null,
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null } ?: return
        db.execSQL(
            "INSERT INTO sip (fast_id, at, milliliters) VALUES (?, ?, ?)",
            arrayOf<Any>(fastId, now, milliliters),
        )
    }

    fun addWeight(now: Long, grams: Int) {
        writableDatabase.execSQL(
            "INSERT INTO weight (at, grams) VALUES (?, ?)",
            arrayOf<Any>(now, grams),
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
        return fasts.map { row ->
            val sips = sipsByFast[row.id].orEmpty()
            FastSummary(
                id = row.id,
                startedAt = row.startedAt,
                endedAt = row.endedAt,
                goalMillis = row.goalMillis,
                totalMl = sips.sumOf { it.milliliters },
                longestDryMillis = FastMath.longestDryMillis(row.startedAt, row.endedAt, sips.map { it.at }),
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

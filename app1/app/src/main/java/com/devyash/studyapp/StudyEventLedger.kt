package com.devyash.studyapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

data class StudyEvent(
    val id: Long,
    val type: String,
    val occurredAt: Long,
    val payload: String
)

/**
 * Append-only local event ledger. It stores event metadata, not prompts, API keys,
 * page contents or full website URLs. Existing domain stores remain authoritative
 * for their records; this ledger captures the history of user-visible mutations.
 */
object StudyEventLedger {
    private const val DB_NAME = "vigil_event_ledger.db"
    private const val DB_VERSION = 1

    private class Helper(context: Context) :
        SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE events (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "event_type TEXT NOT NULL," +
                    "occurred_at INTEGER NOT NULL," +
                    "payload TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX events_time_idx ON events(occurred_at DESC)")
            db.execSQL("CREATE INDEX events_type_idx ON events(event_type)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    fun record(context: Context, type: String, payload: JSONObject = JSONObject()) {
        if (type.isBlank()) return
        runCatching {
            val helper = Helper(context)
            try {
                val values = ContentValues().apply {
                    put("event_type", type.take(80))
                    put("occurred_at", System.currentTimeMillis())
                    put("payload", payload.toString().take(4000))
                }
                helper.writableDatabase.insert("events", null, values)
            } finally {
                helper.close()
            }
        }
    }

    fun recent(context: Context, limit: Int = 100): List<StudyEvent> = runCatching {
        val helper = Helper(context)
        try {
            helper.readableDatabase.query(
                "events", arrayOf("id", "event_type", "occurred_at", "payload"),
                null, null, null, null, "occurred_at DESC", limit.coerceIn(1, 500).toString()
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(StudyEvent(
                            id = cursor.getLong(0),
                            type = cursor.getString(1),
                            occurredAt = cursor.getLong(2),
                            payload = cursor.getString(3)
                        ))
                    }
                }
            }
        } finally {
            helper.close()
        }
    }.getOrDefault(emptyList())

    fun prune(context: Context, retentionDays: Int = 180) {
        val cutoff = System.currentTimeMillis() - retentionDays.coerceIn(30, 365).toLong() * 86_400_000L
        runCatching {
            val helper = Helper(context)
            try {
                helper.writableDatabase.delete("events", "occurred_at < ?", arrayOf(cutoff.toString()))
            } finally {
                helper.close()
            }
        }
    }
}

data class AiReportEntry(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: Long
)

/** Local history of generated AI outputs; no automatic network activity is performed here. */
object AiReportHistory {
    private const val PREFS = "vigil_ai_report_history"
    private const val KEY = "items"
    private const val MAX_REPORTS = 30

    fun save(context: Context, title: String, body: String) {
        if (body.isBlank()) return
        val existing = recent(context, MAX_REPORTS)
        val next = JSONArray()
        next.put(JSONObject()
            .put("id", java.util.UUID.randomUUID().toString())
            .put("title", title.take(100))
            .put("body", body.take(12000))
            .put("createdAt", System.currentTimeMillis()))
        existing.forEach { item ->
            next.put(JSONObject()
                .put("id", item.id)
                .put("title", item.title)
                .put("body", item.body)
                .put("createdAt", item.createdAt))
        }
        val trimmed = JSONArray()
        for (i in 0 until minOf(next.length(), MAX_REPORTS)) trimmed.put(next.getJSONObject(i))
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY, trimmed.toString()).apply()
        StudyEventLedger.record(context, "ai_report_saved", JSONObject().put("title", title.take(100)))
    }

    fun recent(context: Context, limit: Int = 20): List<AiReportEntry> {
        val raw = context.getSharedPreferences(PREFS, 0).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until minOf(array.length(), limit.coerceIn(1, MAX_REPORTS))).mapNotNull { i ->
                array.optJSONObject(i)?.let { item ->
                    AiReportEntry(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        body = item.optString("body"),
                        createdAt = item.optLong("createdAt")
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

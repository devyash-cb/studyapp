package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class StudyBacklogItem(
    val id: String,
    val title: String,
    val type: String,
    val subject: String = "",
    val chapter: String = "",
    val note: String = "",
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** Six explicit academic backlog lanes, stored locally and included in study backups. */
object StudyBacklogStore {
    val types = linkedMapOf(
        "deferred" to "Deferred Tasks",
        "lecture" to "Lectures / Theory",
        "notes" to "Notes & Revision",
        "practice" to "DPPs / Modules / PYQs",
        "test_doubts" to "Test Analysis & Doubts",
        "chapter_debt" to "Chapter Debt"
    )
    private const val PREFS = "vigil_six_type_backlog"
    private const val KEY = "items"

    fun all(context: Context): List<StudyBacklogItem> = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString(KEY, "[]"))
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            StudyBacklogItem(o.optString("id"), o.optString("title"), o.optString("type"),
                o.optString("subject"), o.optString("chapter"), o.optString("note"),
                o.optBoolean("done"), o.optLong("createdAt"))
        }.filter { it.type in types.keys && it.title.isNotBlank() }
            .sortedWith(compareBy<StudyBacklogItem> { it.done }.thenByDescending { it.createdAt })
    }.getOrDefault(emptyList())

    private fun save(context: Context, items: List<StudyBacklogItem>) {
        val array = JSONArray()
        items.distinctBy { it.id }.take(1000).forEach { item ->
            array.put(JSONObject().put("id", item.id).put("title", item.title)
                .put("type", item.type).put("subject", item.subject).put("chapter", item.chapter)
                .put("note", item.note).put("done", item.done).put("createdAt", item.createdAt))
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, title: String, type: String, subject: String, chapter: String, note: String) {
        require(type in types.keys) { "Choose one of the six backlog categories." }
        val clean = title.trim()
        require(clean.isNotEmpty() && clean.length <= 120) { "Enter a title up to 120 characters." }
        val items = all(context)
        require(items.size < 1000) { "Backlog limit reached." }
        save(context, items + StudyBacklogItem(UUID.randomUUID().toString(), clean, type,
            subject.trim().take(60), chapter.trim().take(100), note.trim().take(500)))
        StudyEventLedger.record(context, "backlog_item_added", JSONObject().put("type", type))
    }

    fun setDone(context: Context, id: String, done: Boolean) {
        val items = all(context)
        val item = items.firstOrNull { it.id == id } ?: return
        save(context, items.map { if (it.id == id) it.copy(done = done) else it })
        StudyEventLedger.record(context, if (done) "backlog_item_completed" else "backlog_item_reopened",
            JSONObject().put("type", item.type))
    }

    fun remove(context: Context, id: String) {
        val item = all(context).firstOrNull { it.id == id } ?: return
        save(context, all(context).filterNot { it.id == id })
        StudyEventLedger.record(context, "backlog_item_deleted", JSONObject().put("type", item.type))
    }

    fun exportJson(context: Context): String = JSONArray().also { a ->
        all(context).forEach { item ->
            a.put(JSONObject().put("id", item.id).put("title", item.title).put("type", item.type)
                .put("subject", item.subject).put("chapter", item.chapter).put("note", item.note)
                .put("done", item.done).put("createdAt", item.createdAt))
        }
    }.toString()

    fun importJson(context: Context, raw: String) {
        val input = JSONArray(raw)
        require(input.length() <= 1000) { "Backlog backup exceeds 1,000 items." }
        val parsed = (0 until input.length()).map { i ->
            val o = input.getJSONObject(i)
            val type = o.optString("type")
            val title = o.optString("title").trim()
            require(type in types.keys && title.isNotBlank() && title.length <= 120) { "Invalid backlog item at row ${i + 1}." }
            StudyBacklogItem(UUID.randomUUID().toString(), title, type, o.optString("subject").take(60),
                o.optString("chapter").take(100), o.optString("note").take(500), o.optBoolean("done"))
        }
        save(context, all(context) + parsed)
    }
}

package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class StudyBacklogItem(
    val id: String,
    val title: String,
    val type: String,
    val subject: String = "",
    val chapter: String = "",
    val note: String = "",
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sourceTaskId: String? = null,
    val rolledCopyTaskId: String? = null,
    val chapterId: String? = null,
    val topicId: String? = null,
    val taskType: String? = null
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

    private fun norm(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    fun laneForTask(task: StudyTask): String = when (task.taskType.ifBlank { task.category }) {
        "lecture" -> "lecture"
        "notes", "short_notes", "revision" -> "notes"
        "practice", "question_practice" -> "practice"
        "test", "analysis" -> "test_doubts"
        "chapter_mastery" -> "chapter_debt"
        else -> "deferred"
    }

    fun all(context: Context): List<StudyBacklogItem> = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString(KEY, "[]"))
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            StudyBacklogItem(
                id = o.optString("id"),
                title = o.optString("title"),
                type = o.optString("type"),
                subject = o.optString("subject"),
                chapter = o.optString("chapter"),
                note = o.optString("note"),
                done = o.optBoolean("done"),
                createdAt = o.optLong("createdAt"),
                sourceTaskId = o.optString("sourceTaskId").takeIf { it.isNotBlank() && it != "null" },
                rolledCopyTaskId = o.optString("rolledCopyTaskId").takeIf { it.isNotBlank() && it != "null" },
                chapterId = o.optString("chapterId").takeIf { it.isNotBlank() && it != "null" },
                topicId = o.optString("topicId").takeIf { it.isNotBlank() && it != "null" },
                taskType = o.optString("taskType").takeIf { it.isNotBlank() && it != "null" }
            )
        }.filter { it.type in types.keys && it.title.isNotBlank() }
            .sortedWith(compareBy<StudyBacklogItem> { it.done }.thenByDescending { it.createdAt })
    }.getOrDefault(emptyList())

    private fun save(context: Context, items: List<StudyBacklogItem>) {
        val array = JSONArray()
        items.distinctBy { it.id }.take(1000).forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id).put("title", item.title)
                    .put("type", item.type).put("subject", item.subject).put("chapter", item.chapter)
                    .put("note", item.note).put("done", item.done).put("createdAt", item.createdAt)
                    .put("sourceTaskId", item.sourceTaskId ?: JSONObject.NULL)
                    .put("rolledCopyTaskId", item.rolledCopyTaskId ?: JSONObject.NULL)
                    .put("chapterId", item.chapterId ?: JSONObject.NULL)
                    .put("topicId", item.topicId ?: JSONObject.NULL)
                    .put("taskType", item.taskType ?: JSONObject.NULL)
            )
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

    fun addFromRollover(context: Context, original: StudyTask, copy: StudyTask) {
        val items = all(context)
        if (items.size >= 1000) return
        if (items.any { it.sourceTaskId == original.id || it.rolledCopyTaskId == copy.id }) return
        val lane = laneForTask(original)
        val note = "Unfinished on ${original.plannedDate} · copied to ${copy.plannedDate}"
        val entry = StudyBacklogItem(
            id = UUID.randomUUID().toString(),
            title = original.title.trim().take(120),
            type = lane,
            subject = original.subject.trim().take(60),
            chapter = original.chapter.trim().take(100),
            note = note,
            done = false,
            createdAt = System.currentTimeMillis(),
            sourceTaskId = original.id,
            rolledCopyTaskId = copy.id,
            chapterId = original.chapterId,
            topicId = original.topicId,
            taskType = original.taskType
        )
        save(context, items + entry)
        StudyEventLedger.record(context, "backlog_rollover_item_created",
            JSONObject().put("type", lane).put("sourceTaskId", original.id))
    }

    private fun matchesTask(item: StudyBacklogItem, task: StudyTask): Boolean {
        if (item.sourceTaskId == task.id || item.rolledCopyTaskId == task.id) return true
        val taskLane = laneForTask(task)
        if (!task.topicId.isNullOrBlank() && item.topicId == task.topicId) {
            if (item.taskType.isNullOrBlank() || item.taskType == task.taskType || item.type == taskLane || item.type == "deferred") {
                return true
            }
        }
        val titleMatch = norm(item.title) == norm(task.title) && norm(task.title).isNotBlank()
        val subjectCompatible = item.subject.isBlank() || task.subject.isBlank() || item.subject.equals(task.subject, true)
        val chapterCompatible = item.chapter.isBlank() || task.chapter.isBlank() || item.chapter.equals(task.chapter, true)
        if (titleMatch && subjectCompatible && chapterCompatible) return true

        val sameChapter = (!task.chapterId.isNullOrBlank() && item.chapterId == task.chapterId) ||
            (task.subject.isNotBlank() && task.chapter.isNotBlank() &&
                item.subject.equals(task.subject, true) && item.chapter.equals(task.chapter, true))
        if (sameChapter) {
            if (task.taskType == "chapter_mastery") return true
            if (item.topicId.isNullOrBlank() && (item.type == taskLane || item.type == "deferred")) return true
        }
        return false
    }

    /** Dynamically removes backlog items addressed by a completed task. */
    fun clearMatchingBacklogs(context: Context, task: StudyTask): Int {
        val items = all(context)
        if (items.isEmpty()) return 0
        val remaining = items.filterNot { matchesTask(it, task) }
        val removed = items.size - remaining.size
        if (removed > 0) {
            save(context, remaining)
            StudyEventLedger.record(context, "backlog_auto_cleared",
                JSONObject().put("taskId", task.id).put("removed", removed))
        }
        return removed
    }

    fun reconcileWithCompletedTasks(context: Context): Int {
        val completed = PlannerStore.all(context).filter { it.status == "completed" }
        if (completed.isEmpty()) return 0
        val items = all(context)
        if (items.isEmpty()) return 0
        val remaining = items.filterNot { item -> completed.any { task -> matchesTask(item, task) } }
        val removed = items.size - remaining.size
        if (removed > 0) {
            save(context, remaining)
            StudyEventLedger.record(context, "backlog_reconciled", JSONObject().put("removed", removed))
        }
        return removed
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

    fun replaceAll(context: Context, items: List<StudyBacklogItem>) = save(context, items)

    fun exportJson(context: Context): String = JSONArray().also { a ->
        all(context).forEach { item ->
            a.put(JSONObject().put("id", item.id).put("title", item.title).put("type", item.type)
                .put("subject", item.subject).put("chapter", item.chapter).put("note", item.note)
                .put("done", item.done).put("createdAt", item.createdAt)
                .put("sourceTaskId", item.sourceTaskId ?: JSONObject.NULL)
                .put("rolledCopyTaskId", item.rolledCopyTaskId ?: JSONObject.NULL)
                .put("chapterId", item.chapterId ?: JSONObject.NULL)
                .put("topicId", item.topicId ?: JSONObject.NULL)
                .put("taskType", item.taskType ?: JSONObject.NULL))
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
            StudyBacklogItem(
                id = UUID.randomUUID().toString(),
                title = title,
                type = type,
                subject = o.optString("subject").take(60),
                chapter = o.optString("chapter").take(100),
                note = o.optString("note").take(500),
                done = o.optBoolean("done"),
                sourceTaskId = o.optString("sourceTaskId").takeIf { it.isNotBlank() && it != "null" },
                rolledCopyTaskId = o.optString("rolledCopyTaskId").takeIf { it.isNotBlank() && it != "null" },
                chapterId = o.optString("chapterId").takeIf { it.isNotBlank() && it != "null" },
                topicId = o.optString("topicId").takeIf { it.isNotBlank() && it != "null" },
                taskType = o.optString("taskType").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        save(context, all(context) + parsed)
    }
}

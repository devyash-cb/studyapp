package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Validates and stages AI-proposed syllabus/topic/backlog changes.
 * No local record is changed until the user explicitly approves the staged JSON.
 */
object AiStudyStructureDraftStore {
    private const val PREFS = "vigil_ai_structure_draft"
    private const val KEY = "pending_json"
    private val progressParts = listOf("lecture", "notes", "practice", "chapter_test", "revision", "mastery")
    private val progressValues = setOf("not_started", "done", "backlog")
    private val chapterStates = setOf("not_started", "learning", "revision", "mastered")

    private data class Plan(
        val chapters: List<SyllabusChapter>,
        val topics: List<StudyTopic>,
        val backlogs: List<StudyBacklogItem>,
        val summary: List<String>
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, 0)

    fun capture(context: Context, response: String): String {
        val wrapper = Regex(
            """<vigil_structure_update\s*>([\s\S]*?)</vigil_structure_update>""",
            RegexOption.IGNORE_CASE
        ).find(response)
        val progressMarker = Regex(
            """["']schema["']\s*:\s*["']vigil\.syllabus-progress\.v1["']""",
            RegexOption.IGNORE_CASE
        ).find(response)

        val sourceRange: IntRange
        val sourceJson: String
        if (wrapper != null) {
            sourceRange = wrapper.range
            sourceJson = wrapper.groupValues[1].trim()
        } else {
            val marker = progressMarker ?: return response
            val objectStart = response.lastIndexOf('{', marker.range.first)
            require(objectStart >= 0) { "The syllabus progress proposal has no JSON object." }
            val objectEnd = findJsonObjectEnd(response, objectStart)
            require(objectEnd > objectStart) { "The syllabus progress proposal contains incomplete JSON." }
            var blockStart = objectStart
            var blockEnd = objectEnd + 1
            val fence = 96.toChar().toString().repeat(3)
            val fenceStart = response.lastIndexOf(fence, objectStart)
            val fenceEnd = response.indexOf(fence, blockEnd)
            if (fenceStart >= 0 && fenceEnd >= 0 &&
                response.substring(fenceStart, objectStart).trim().matches(Regex(fence + "(?:json)?", RegexOption.IGNORE_CASE))
            ) {
                blockStart = fenceStart
                blockEnd = fenceEnd + fence.length
            }
            sourceRange = blockStart until blockEnd
            sourceJson = response.substring(objectStart, objectEnd + 1)
        }

        val incoming = JSONObject(sourceJson)
        val normalized = when (incoming.optString("schema")) {
            "vigil.study-structure.v1" -> incoming
            "vigil.syllabus-progress.v1" -> JSONObject()
                .put("schema", "vigil.study-structure.v1")
                .put("chapters", incoming.optJSONArray("chapters") ?: JSONArray())
                .put("topics", incoming.optJSONArray("topics") ?: JSONArray())
                .put("backlogs", JSONArray())
            else -> error("Unsupported syllabus update schema. Ask Coach to retrieve the correct Tier 2 schema.")
        }
        val raw = normalized.toString()
        val plan = buildPlan(context, raw)
        prefs(context).edit().putString(KEY, raw).apply()
        val hidden = response.replaceRange(sourceRange, "").trim()
        return (hidden + "\n\n## Syllabus and study-structure changes ready for review\n\n" +
            plan.summary.take(30).joinToString("\n") { "- $it" } +
            "\n\n**Nothing has changed yet.** Review the preview and explicitly approve to update your syllabus, topics or backlog.")
    }

    private fun findJsonObjectEnd(source: String, start: Int): Int {
        var depth = 0
        var quoted = false
        var escaped = false
        for (index in start until source.length) {
            val ch = source[index]
            if (quoted) {
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') quoted = false
            } else {
                when (ch) {
                    '"' -> quoted = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return index
                    }
                }
            }
        }
        return -1
    }

    fun pendingSummary(context: Context): List<String> {
        val raw = prefs(context).getString(KEY, null) ?: return emptyList()
        return runCatching { buildPlan(context, raw).summary }.getOrDefault(listOf("The saved change set needs validation. Reject it and ask the Coach to regenerate it."))
    }

    fun hasPending(context: Context) = prefs(context).getString(KEY, null).orEmpty().isNotBlank()

    fun reject(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    fun apply(context: Context): Int {
        val raw = prefs(context).getString(KEY, null) ?: error("There is no pending study-structure update.")
        val plan = buildPlan(context, raw)
        StudyPlanningStore.replaceChapters(context, plan.chapters)
        StudyTopicStore.replaceAll(context, plan.topics)
        StudyBacklogStore.replaceAll(context, plan.backlogs)
        prefs(context).edit().remove(KEY).apply()
        StudyEventLedger.record(context, "ai_study_structure_update_approved",
            JSONObject().put("changes", plan.summary.size).put("summary", JSONArray(plan.summary)))
        return plan.summary.size
    }

    private fun buildPlan(context: Context, raw: String): Plan {
        val root = JSONObject(raw)
        require(root.optString("schema") == "vigil.study-structure.v1") {
            "Unsupported study-structure schema. Ask Coach to retrieve study_structure_change_schema."
        }
        val chapterOps = root.optJSONArray("chapters") ?: JSONArray()
        val topicOps = root.optJSONArray("topics") ?: JSONArray()
        val backlogOps = root.optJSONArray("backlogs") ?: JSONArray()
        require(chapterOps.length() <= 300 && topicOps.length() <= 5000 && backlogOps.length() <= 1000) {
            "The proposed study-structure update exceeds the supported size."
        }

        var chapters = StudyPlanningStore.chapters(context).toMutableList()
        var topics = StudyTopicStore.all(context).toMutableList()
        var backlogs = StudyBacklogStore.all(context).toMutableList()
        val summary = mutableListOf<String>()

        for (i in 0 until chapterOps.length()) {
            val row = chapterOps.getJSONObject(i)
            val action = row.optString("action", "upsert").lowercase()
            require(action in setOf("upsert", "delete")) { "Invalid chapter action at row ${i + 1}." }
            val subject = row.optString("subject").trim().take(60)
            val name = row.optString("chapter").trim().take(120)
            val matchSubject = row.optString("matchSubject", subject).trim()
            val matchName = row.optString("matchChapter", name).trim()
            require(subject.isNotBlank() && name.isNotBlank()) { "Chapter row ${i + 1} needs subject and chapter." }
            val existing = chapters.firstOrNull {
                (!row.optString("id").isBlank() && it.id == row.optString("id")) ||
                    (it.subject.equals(matchSubject, true) && it.chapter.equals(matchName, true))
            }
            if (action == "delete") {
                require(existing != null) { "Cannot delete missing chapter: $matchSubject / $matchName." }
                chapters.removeAll { it.id == existing.id }
                topics.removeAll { it.chapterId == existing.id }
                summary.add("Delete chapter · ${existing.subject} / ${existing.chapter} and its topics")
            } else {
                val state = row.optString("status", existing?.status?.lowercase()?.replace(" ", "_") ?: "not_started").lowercase().replace(" ", "_")
                require(state in chapterStates) { "Invalid chapter status at row ${i + 1}." }
                val classLevel = row.optInt("classLevel", existing?.classLevel ?: 0).takeIf { it in 11..12 } ?: 0
                val weight = if (row.has("weightage") && !row.isNull("weightage")) row.optDouble("weightage", -1.0) else existing?.weightage
                require(weight == null || weight in 0.0..100.0) { "Invalid chapter weightage at row ${i + 1}." }
                val updated = if (existing == null) {
                    SyllabusChapter(UUID.randomUUID().toString(), subject, name, state.toUiChapterState(), weight, classLevel)
                } else {
                    existing.copy(subject = subject, chapter = name, status = state.toUiChapterState(), weightage = weight, classLevel = classLevel)
                }
                require(chapters.none { it.id != updated.id && it.subject.equals(subject, true) && it.chapter.equals(name, true) }) {
                    "Duplicate chapter: $subject / $name."
                }
                chapters.removeAll { it.id == updated.id }
                chapters.add(updated)
                if (existing != null && (existing.subject != subject || existing.chapter != name)) {
                    topics = topics.map { if (it.chapterId == existing.id) it.copy(subject = subject, chapter = name) else it }.toMutableList()
                }
                summary.add((if (existing == null) "Add chapter" else "Update chapter") + " · $subject / $name")
            }
        }

        for (i in 0 until topicOps.length()) {
            val row = topicOps.getJSONObject(i)
            val action = row.optString("action", "upsert").lowercase()
            require(action in setOf("upsert", "delete")) { "Invalid topic action at row ${i + 1}." }
            val subject = row.optString("subject").trim().take(60)
            val chapterName = row.optString("chapter").trim().take(120)
            val title = row.optString("topic").trim().take(120)
            val matchTitle = row.optString("matchTopic", title).trim()
            require(subject.isNotBlank() && chapterName.isNotBlank() && title.isNotBlank()) {
                "Topic row ${i + 1} needs subject, chapter and topic."
            }
            val chapter = chapters.firstOrNull { it.subject.equals(subject, true) && it.chapter.equals(chapterName, true) }
                ?: error("Topic references a missing chapter: $subject / $chapterName.")
            val existing = topics.firstOrNull {
                (!row.optString("id").isBlank() && it.id == row.optString("id")) ||
                    (it.chapterId == chapter.id && it.title.equals(matchTitle, true))
            }
            if (action == "delete") {
                require(existing != null) { "Cannot delete missing topic: $chapterName / $matchTitle." }
                topics.removeAll { it.id == existing.id }
                summary.add("Delete topic · $chapterName / ${existing.title}")
            } else {
                val progress = row.optJSONObject("progress") ?: JSONObject()
                for (part in progressParts) if (progress.has(part)) {
                    require(progress.optString(part).lowercase() in progressValues) {
                        "Invalid $part state for $chapterName / $title."
                    }
                }
                val base = existing ?: StudyTopic(
                    UUID.randomUUID().toString(), chapter.id, subject, chapterName, title, "Not started", "", false
                )
                val backlogParts = base.backlogParts.toMutableSet()
                fun state(part: String, old: String) = progress.optString(part, old).lowercase()
                val lecture = state("lecture", base.lectureStatus)
                val notes = state("notes", base.notesStatus)
                val practice = state("practice", base.practiceStatus)
                val chapterTest = state("chapter_test", base.chapterTestStatus)
                val revision = state("revision", base.revisionStatus)
                val mastery = state("mastery", base.masteryStatus)
                mapOf("lecture" to lecture, "notes" to notes, "practice" to practice,
                    "chapter_test" to chapterTest, "revision" to revision, "mastery" to mastery).forEach { (part, value) ->
                    if (value == "backlog") backlogParts.add(part) else backlogParts.remove(part)
                }
                val updated = base.copy(
                    chapterId = chapter.id, subject = subject, chapter = chapterName, title = title,
                    lectureDone = lecture == "done", lectureStatus = lecture, notesStatus = notes,
                    practiceStatus = practice, chapterTestStatus = chapterTest, revisionStatus = revision,
                    masteryStatus = mastery,
                    status = if (mastery == "done") "Mastered" else if (base.status == "Mastered") "Learning" else base.status,
                    backlogParts = backlogParts
                )
                require(topics.none { it.id != updated.id && it.chapterId == chapter.id && it.title.equals(title, true) }) {
                    "Duplicate topic: $chapterName / $title."
                }
                topics.removeAll { it.id == updated.id }
                topics.add(updated)
                summary.add((if (existing == null) "Add topic" else "Update topic") + " · $chapterName / $title")
            }
        }

        for (i in 0 until backlogOps.length()) {
            val row = backlogOps.getJSONObject(i)
            val action = row.optString("action", "upsert").lowercase()
            require(action in setOf("upsert", "delete")) { "Invalid backlog action at row ${i + 1}." }
            val id = row.optString("id")
            val type = row.optString("type", "deferred")
            val title = row.optString("title").trim().take(120)
            val subject = row.optString("subject").trim().take(60)
            val chapter = row.optString("chapter").trim().take(100)
            val matchTitle = row.optString("matchTitle", title).trim()
            val existing = backlogs.firstOrNull {
                (id.isNotBlank() && it.id == id) ||
                    (it.type == type && it.title.equals(matchTitle, true) &&
                        it.subject.equals(subject, true) && it.chapter.equals(chapter, true))
            }
            if (action == "delete") {
                require(existing != null) { "Cannot delete missing backlog item: $matchTitle." }
                backlogs.removeAll { it.id == existing.id }
                summary.add("Delete backlog · ${existing.title}")
            } else {
                require(type in StudyBacklogStore.types.keys && title.isNotBlank()) { "Backlog row ${i + 1} has an invalid type or title." }
                val updated = StudyBacklogItem(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    title = title, type = type, subject = subject, chapter = chapter,
                    note = row.optString("note", existing?.note.orEmpty()).trim().take(500),
                    done = row.optBoolean("done", existing?.done ?: false),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    sourceTaskId = existing?.sourceTaskId, rolledCopyTaskId = existing?.rolledCopyTaskId,
                    chapterId = existing?.chapterId, topicId = existing?.topicId, taskType = existing?.taskType
                )
                backlogs.removeAll { it.id == updated.id }
                backlogs.add(updated)
                summary.add((if (existing == null) "Add backlog" else "Update backlog") + " · ${updated.title} (${StudyBacklogStore.types[type]})")
            }
        }

        // A chapter is marked Mastered only when every linked topic's mastery
        // component is explicitly done. Never let a chapter-level flag bypass topic evidence.
        chapters = chapters.map { chapter ->
            val linkedTopics = topics.filter { it.chapterId == chapter.id }
            if (linkedTopics.isEmpty()) chapter
            else if (linkedTopics.all { it.masteryStatus == "done" }) {
                if (!chapter.status.equals("Mastered", true)) {
                    summary.add("Mark chapter mastered · " + chapter.subject + " / " + chapter.chapter + " (all linked topic mastery components are done)")
                }
                chapter.copy(status = "Mastered")
            } else if (chapter.status.equals("Mastered", true)) {
                summary.add("Keep chapter in Learning · " + chapter.subject + " / " + chapter.chapter + " (some linked topic mastery components remain unfinished)")
                chapter.copy(status = "Learning")
            } else chapter
        }.toMutableList()

        require(summary.isNotEmpty()) { "The AI returned an empty study-structure change set." }
        require(chapters.size <= 500 && topics.size <= 10000 && backlogs.size <= 1000) {
            "The resulting study structure exceeds app storage limits."
        }
        return Plan(chapters, topics, backlogs, summary)
    }

    private fun String.toUiChapterState(): String = when (this) {
        "not_started" -> "Not started"
        "learning" -> "Learning"
        "revision" -> "Revision"
        else -> "Mastered"
    }
}
